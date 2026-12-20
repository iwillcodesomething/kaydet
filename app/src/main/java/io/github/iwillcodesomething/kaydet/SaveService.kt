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
import android.os.SystemClock
import io.github.iwillcodesomething.kaydet.core.Progress
import io.github.iwillcodesomething.kaydet.core.SaveEngine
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

    override fun onCreate() {
        super.onCreate()
        executor = Executors.newSingleThreadExecutor()
        notifier = Notifier(this)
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
        if (uris.isNullOrEmpty()) {
            stopIfIdle()
            return START_NOT_STICKY
        }
        val mime = intent.getStringExtra(EXTRA_MIME)
        pendingJobs++
        executor.execute { runJob(uris, mime) }
        return START_NOT_STICKY
    }

    private fun runJob(uris: List<Uri>, mime: String?) {
        cancelRequested = false
        val engine = SaveEngine(
            destination = DownloadsDestination(contentResolver),
            extForMime = Mime::extFor,
            mimeForExt = Mime::mimeFor,
        )
        val sources = uris.map { UriSource(contentResolver, it, mime) }
        var lastUpdate = 0L
        val results = engine.saveAll(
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
        notifier.showResult(results)
        main.post {
            pendingJobs--
            stopIfIdle()
        }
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

        fun start(context: Context, uris: List<Uri>, mime: String?) {
            val clip = ClipData.newRawUri("kaydet", uris.first())
            uris.drop(1).forEach { clip.addItem(ClipData.Item(it)) }
            val intent = Intent(context, SaveService::class.java)
                .setAction(ACTION_SAVE)
                .putExtra(EXTRA_MIME, mime)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            intent.clipData = clip
            context.startForegroundService(intent)
        }
    }
}
