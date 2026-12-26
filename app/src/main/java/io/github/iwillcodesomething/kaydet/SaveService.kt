package io.github.iwillcodesomething.kaydet

import android.app.Service
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.widget.Toast
import io.github.iwillcodesomething.kaydet.core.Category
import io.github.iwillcodesomething.kaydet.core.Destination
import io.github.iwillcodesomething.kaydet.core.FailReason
import io.github.iwillcodesomething.kaydet.core.Progress
import io.github.iwillcodesomething.kaydet.core.RecentEntry
import io.github.iwillcodesomething.kaydet.core.RoutedDestination
import io.github.iwillcodesomething.kaydet.core.SmartFolders
import io.github.iwillcodesomething.kaydet.core.SmartMode
import io.github.iwillcodesomething.kaydet.core.SaveEngine
import io.github.iwillcodesomething.kaydet.core.SaveResult
import io.github.iwillcodesomething.kaydet.core.SourceFile
import java.io.File
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Kopyalamayı arka planda yapan ön plan servisi. Paylaşım aktivitesi hemen kapandığı
 * için dosyaya erişim izni (URI izni) bu servise devredilir; servis çalıştığı sürece geçerlidir.
 */
class SaveService : Service() {

    private val main = Handler(Looper.getMainLooper())
    private lateinit var executor: ExecutorService
    private lateinit var notifier: Notifier

    private var pendingJobs = 0
    private var lastStartId = 0
    @Volatile private var cancelRequested = false

    private data class Job(val uris: List<Uri>, val mime: String?, val dest: DestSpec, val text: TextSpec?)

    override fun onCreate() {
        super.onCreate()
        executor = Executors.newSingleThreadExecutor()
        notifier = Notifier(this)
        // Önceki bir kopyalama yarıda kaldıysa (telefon kapandı, uygulama öldürüldü) kalan yarım dosyaları temizle.
        executor.execute { DownloadsDestination.cleanupStalePending(contentResolver) }
    }

    /** Android 15: dataSync servislerinin günlük süresi dolunca sistem bunu çağırır; hemen durmalıyız. */
    override fun onTimeout(startId: Int, fgsType: Int) {
        cancelRequested = true
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        lastStartId = startId
        if (intent?.action == ACTION_CANCEL) {
            // Bildirimdeki "İptal" düğmesi: o anki kopyalamayı durdur.
            cancelRequested = true
            stopIfIdle()
            return START_NOT_STICKY
        }

        // startForegroundService ile başlatıldığımız için hemen ön plana geçmeliyiz.
        startForeground(
            Notifier.PROGRESS_ID,
            notifier.progress(null, cancelIntent()),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
        )

        val uris = intent?.clipData?.let { clip -> (0 until clip.itemCount).mapNotNull { clip.getItemAt(it).uri } }
            .orEmpty()
        val text = intent?.getStringExtra(EXTRA_TEXT_PATH)?.let { TextSpec(it, intent.getStringExtra(EXTRA_TEXT_NAME) ?: "metin.txt") }
        if (intent == null || (uris.isEmpty() && text == null)) {
            stopIfIdle()
            return START_NOT_STICKY
        }
        val dest = DestSpec(
            intent.getStringExtra(EXTRA_DEST_MODE) ?: DestSpec.DOWNLOADS,
            intent.getStringExtra(EXTRA_DEST_URI)?.let(Uri::parse),
            runCatching { SmartMode.valueOf(intent.getStringExtra(EXTRA_SMART) ?: "OFF") }.getOrDefault(SmartMode.OFF),
            intent.getStringExtra(EXTRA_SOURCE_APP),
        )
        pendingJobs++
        val job = Job(uris, intent.getStringExtra(EXTRA_MIME), dest, text)
        executor.execute { runJob(job) }
        return START_NOT_STICKY
    }

    /** Hedefi kurar; seçilen klasöre ulaşılamıyorsa İndirilenler'e dönüp gerçek hedefi de döner. */
    private fun buildDestination(requested: DestSpec): Pair<Destination, DestSpec> {
        val settings = Settings(this)
        if (requested.mode == DestSpec.DOCUMENT && requested.uri != null) {
            return DocumentDestination(contentResolver, requested.uri) to requested
        }
        // Seçilen klasör silinmişse izin kaydı yine de durabilir; o zaman her dosya hata verirdi.
        // Dosya kaybolmasın diye İndirilenler/Kaydet'e kaydedip kullanıcıya söylüyoruz.
        val spec = if (requested.mode == DestSpec.TREE && requested.uri != null &&
            !TreeDestination.isReachable(contentResolver, requested.uri)
        ) {
            main.post { Toast.makeText(applicationContext, R.string.folder_lost, Toast.LENGTH_LONG).show() }
            requested.copy(mode = DestSpec.DOWNLOADS, uri = null)
        } else {
            requested
        }
        val subOf: (String?) -> Destination = if (spec.mode == DestSpec.TREE && spec.uri != null) {
            val root = TreeDestination(contentResolver, spec.uri, settings.folderLabel(spec.uri) ?: getString(R.string.folder_generic));
            { sub -> root.sub(sub) }
        } else {
            val root = DownloadsDestination(contentResolver, displayRoot = getString(R.string.downloads_root));
            { sub -> root.sub(sub) }
        }
        val destination = when (spec.smart) {
            // Kapalıyken davranış öncekiyle birebir aynı: doğrudan ana klasör.
            SmartMode.OFF -> subOf(null)
            SmartMode.BY_TYPE -> RoutedDestination({ n, m -> categoryFolder(SmartFolders.categoryFor(n, m)) }, Mime::mimeFor, subOf)
            SmartMode.BY_APP -> {
                val folder = SmartFolders.appFolder(spec.sourceApp)
                if (folder == null) subOf(null) else subOf(folder)
            }
        }
        return destination to spec
    }

    /** Tür klasörünün dile göre adı. */
    private fun categoryFolder(c: Category): String = getString(
        when (c) {
            Category.IMAGES -> R.string.cat_images
            Category.VIDEOS -> R.string.cat_videos
            Category.AUDIO -> R.string.cat_audio
            Category.DOCUMENTS -> R.string.cat_documents
            Category.ARCHIVES -> R.string.cat_archives
            Category.APPS -> R.string.cat_apps
            Category.OTHER -> R.string.cat_other
        }
    )

    private fun runJob(job: Job) {
        cancelRequested = false
        // Ekran kapanınca işlemci uyumasın diye büyük kopyalarda kısa süreli uyanık tutma.
        val wake = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "kaydet:copy")
            .apply { setReferenceCounted(false); acquire(60 * 60 * 1000L) }
        var results: List<SaveResult> = emptyList()
        try {
            val (destination, effective) = buildDestination(job.dest)
            val done = job.copy(dest = effective)
            val engine = SaveEngine(
                destination, Mime::extFor, Mime::mimeFor,
                duplicates = HashIndex(this),
                policy = Settings(this).duplicatePolicy,
            )
            val sources = mutableListOf<SourceFile>()
            job.uris.mapTo(sources) { UriSource(contentResolver, it, job.mime) }
            job.text?.let { sources.add(TextFileSource(File(it.path), it.name)) }
            var lastUpdate = 0L
            results = engine.saveAll(
                sources = sources,
                isCancelled = { cancelRequested },
                onProgress = { p: Progress ->
                    val now = SystemClock.elapsedRealtime()
                    if (now - lastUpdate >= 700) {
                        lastUpdate = now
                        notifier.showProgress(p, cancelIntent())
                    }
                },
            )
            recordRecent(done, destination, results)
            notifier.showResult(
                results,
                destination::describe,
                opensDownloads = effective.mode == DestSpec.DOWNLOADS,
                kind = kindOf(effective),
            )
        } catch (e: Exception) {
            // Beklenmeyen bir hata uygulamayı çökertmesin (arka plan iş parçacığında yakalanmayan
            // hata Android'de tüm uygulamayı kapatır); kullanıcıya nedenini söyleyelim.
            try {
                notifier.showResult(
                    results.ifEmpty { listOf(SaveResult.Failure(null, FailReason.CANNOT_WRITE, e.message)) },
                    { it }, opensDownloads = true,
                )
            } catch (_: Exception) {
            }
        } finally {
            if (wake.isHeld) wake.release()
            job.text?.let { File(it.path).delete() }
            main.post {
                pendingJobs--
                stopIfIdle()
            }
        }
    }

    private fun kindOf(spec: DestSpec): String = when (spec.mode) {
        DestSpec.TREE -> "tree"; DestSpec.DOCUMENT -> "doc"; else -> "ms"
    }

    private fun recordRecent(job: Job, destination: Destination, results: List<SaveResult>) {
        val settings = Settings(this)
        val kind = kindOf(job.dest)
        val now = System.currentTimeMillis()
        val entries = results.filterIsInstance<SaveResult.Success>().mapNotNull { s ->
            val uri = s.saved.handle as? Uri ?: return@mapNotNull null
            RecentEntry(s.saved.name, uri.toString(), s.mime, destination.describe(s.saved.name), now, kind)
        }
        settings.addRecent(entries)
        // Tek dosya kaydedilemediyse (iptal, hata) o dosyanın iznini tutmaya gerek yok.
        if (job.dest.mode == DestSpec.DOCUMENT && entries.isEmpty()) job.dest.uri?.let(settings::release)
    }

    private fun stopIfIdle() {
        if (pendingJobs > 0) return
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf(lastStartId)
    }

    private fun cancelIntent(): Intent = Intent(this, SaveService::class.java).setAction(ACTION_CANCEL)

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }

    companion object {
        const val ACTION_SAVE = "io.github.iwillcodesomething.kaydet.SAVE"
        const val ACTION_CANCEL = "io.github.iwillcodesomething.kaydet.CANCEL"
        private const val EXTRA_MIME = "mime"
        private const val EXTRA_DEST_MODE = "dest_mode"
        private const val EXTRA_DEST_URI = "dest_uri"
        private const val EXTRA_TEXT_PATH = "text_path"
        private const val EXTRA_TEXT_NAME = "text_name"
        const val EXTRA_SMART = "smart_mode"
        const val EXTRA_SOURCE_APP = "source_app"

        /** Testlerde değiştirilebilir: ön plan servisini başlatan çağrı. */
        internal var launcher: (Context, Intent) -> Unit = { c, i -> c.startForegroundService(i) }

        /**
         * Servisi başlatır. Sistem arka plandan başlatmayı reddederse (Android 12+ kısıtı)
         * kısa süre görünen bir aktivite üzerinden yeniden dener.
         */
        fun start(context: Context, uris: List<Uri>, mime: String?, dest: DestSpec, text: TextSpec?) {
            val intent = buildIntent(context, uris, mime, dest, text)
            try {
                launcher(context, intent)
            } catch (e: IllegalStateException) {
                // ForegroundServiceStartNotAllowedException da bir IllegalStateException'dır.
                context.startActivity(
                    Intent(intent).setClass(context, StartActivity::class.java).setAction(null)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }

        fun buildIntent(context: Context, uris: List<Uri>, mime: String?, dest: DestSpec, text: TextSpec?): Intent {
            val intent = Intent(context, SaveService::class.java)
                .setAction(ACTION_SAVE)
                .putExtra(EXTRA_MIME, mime)
                .putExtra(EXTRA_DEST_MODE, dest.mode)
                .putExtra(EXTRA_DEST_URI, dest.uri?.toString())
            if (dest.smart != SmartMode.OFF) intent.putExtra(EXTRA_SMART, dest.smart.name)
            dest.sourceApp?.let { intent.putExtra(EXTRA_SOURCE_APP, it) }
            text?.let { intent.putExtra(EXTRA_TEXT_PATH, it.path).putExtra(EXTRA_TEXT_NAME, it.name) }
            if (uris.isNotEmpty()) {
                val clip = ClipData.newRawUri("kaydet", uris.first())
                uris.drop(1).forEach { clip.addItem(ClipData.Item(it)) }
                intent.clipData = clip
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            return intent
        }
    }
}
