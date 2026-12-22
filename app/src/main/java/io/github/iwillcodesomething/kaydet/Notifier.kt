package io.github.iwillcodesomething.kaydet

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.text.format.Formatter
import android.widget.Toast
import io.github.iwillcodesomething.kaydet.core.FailReason
import io.github.iwillcodesomething.kaydet.core.Progress
import io.github.iwillcodesomething.kaydet.core.SaveResult
import java.util.concurrent.atomic.AtomicInteger

class Notifier(private val context: Context) {

    private val nm = context.getSystemService(NotificationManager::class.java)

    init {
        nm.createNotificationChannel(
            NotificationChannel(CH_PROGRESS, context.getString(R.string.ch_progress), NotificationManager.IMPORTANCE_LOW)
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_RESULT, context.getString(R.string.ch_result), NotificationManager.IMPORTANCE_DEFAULT)
        )
    }

    fun progress(p: Progress?, cancel: Intent): Notification {
        val b = Notification.Builder(context, CH_PROGRESS)
            .setSmallIcon(R.drawable.ic_stat_save)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentTitle(context.getString(R.string.saving))
            .addAction(
                Notification.Action.Builder(
                    null,
                    context.getString(R.string.cancel),
                    PendingIntent.getService(context, 1, cancel, PendingIntent.FLAG_IMMUTABLE),
                ).build()
            )
        if (p == null) {
            b.setProgress(0, 0, true)
        } else {
            val copied = Formatter.formatShortFileSize(context, p.copied)
            val counter = if (p.count > 1) " (${p.index + 1}/${p.count})" else ""
            if (p.total != null && p.total > 0) {
                val total = Formatter.formatShortFileSize(context, p.total)
                b.setContentText("${p.name}$counter · $copied / $total")
                val pct = ((p.copied * 100) / p.total).toInt().coerceIn(0, 100)
                b.setProgress(100, pct, false)
            } else {
                b.setContentText("${p.name}$counter · $copied")
                b.setProgress(0, 0, true)
            }
        }
        return b.build()
    }

    fun showProgress(p: Progress, cancel: Intent) {
        nm.notify(PROGRESS_ID, progress(p, cancel))
    }

    fun showResult(results: List<SaveResult>, describe: (String) -> String, opensDownloads: Boolean, kind: String = "ms") {
        val ok = results.filterIsInstance<SaveResult.Success>()
        val failed = results.filterIsInstance<SaveResult.Failure>()
        val skipped = results.filterIsInstance<SaveResult.Skipped>()
        val id = BASE_RESULT_ID + counter.incrementAndGet()
        if (ok.isEmpty() && failed.isEmpty() && skipped.isNotEmpty()) {
            // Hepsi zaten kayıtlıydı: kaydedilmedi, önceki dosyayı göster.
            val first = skipped.first().existing
            val text = skipped.joinToString("\n") { it.existing.location }
            showSimple(id, context.resources.getQuantityString(R.plurals.already_saved, skipped.size, skipped.size), text, first.handle as? Uri, null)
            return
        }
        if (ok.isEmpty() && failed.all { it.reason == FailReason.CANCELLED }) {
            toast(context.getString(R.string.cancelled))
            return
        }
        val b = Notification.Builder(context, CH_RESULT)
            .setSmallIcon(R.drawable.ic_stat_save)
            .setAutoCancel(true)

        val title: String
        val text: String
        when {
            failed.isEmpty() && ok.size == 1 -> {
                val s = ok.first()
                val uri = s.saved.handle as? Uri
                val dup = s.duplicateOf
                title = context.getString(if (dup != null) R.string.saved_duplicate else R.string.saved_one)
                text = describe(s.saved.name) + (dup?.let { "\n" + context.getString(R.string.duplicate_of, it.location) } ?: "")
                // Bildirime dokunmak dosyayı açar; düğmeler: yeniden adlandır, klasörde göster, geri al.
                b.setContentIntent(openIntent(id, uri, s.mime))
                if (uri != null && dup != null) {
                    // "Sor" kuralı: aynı dosya zaten vardı; yeni kopyayı silmek tek dokunuş.
                    b.addAction(Notification.Action.Builder(null, context.getString(R.string.open_previous),
                        openIntent(id * 10 + 4, dup.handle as? Uri, s.mime)).build())
                    b.addAction(undoAction(id, listOf(uri), kind, context.getString(R.string.delete_new_copy)))
                } else if (uri != null) {
                    b.addAction(renameAction(id, uri, s.saved.name, s.mime, kind))
                    b.addAction(Notification.Action.Builder(null, context.getString(R.string.show_in_folder),
                        showFolderIntent(id, s.saved.folder as? Uri, opensDownloads)).build())
                    b.addAction(undoAction(id, listOf(uri), kind))
                }
            }
            failed.isEmpty() -> {
                title = context.resources.getQuantityString(R.plurals.saved_many, ok.size, ok.size)
                text = ok.joinToString(", ") { it.saved.name } +
                    (if (skipped.isNotEmpty()) "\n" + context.resources.getQuantityString(R.plurals.skipped_count, skipped.size, skipped.size) else "")
                val folder = showFolderIntent(id, ok.first().saved.folder as? Uri, opensDownloads)
                b.setContentIntent(folder)
                b.addAction(Notification.Action.Builder(null, context.getString(R.string.show_in_folder), folder).build())
                b.addAction(undoAction(id, ok.mapNotNull { it.saved.handle as? Uri }, kind))
            }
            ok.isEmpty() -> {
                title = context.getString(R.string.failed_title)
                text = failed.joinToString("\n") { describe(it) }
            }
            else -> {
                title = context.resources.getQuantityString(R.plurals.saved_partial, results.size, ok.size, results.size)
                text = failed.joinToString("\n") { describe(it) }
                val folder = showFolderIntent(id, ok.first().saved.folder as? Uri, opensDownloads)
                b.setContentIntent(folder)
                b.addAction(Notification.Action.Builder(null, context.getString(R.string.show_in_folder), folder).build())
                b.addAction(undoAction(id, ok.mapNotNull { it.saved.handle as? Uri }, kind))
            }
        }
        b.setContentTitle(title).setContentText(text).setStyle(Notification.BigTextStyle().bigText(text))

        if (nm.areNotificationsEnabled()) {
            nm.notify(id, b.build())
        } else {
            // Bildirim izni yoksa en azından kısa bir mesaj göster.
            toast("$title\n$text")
        }
    }

    private fun describe(f: SaveResult.Failure): String =
        (f.nameHint?.let { "$it: " } ?: "") + reasonText(f.reason)

    /** Hata nedeninin dile göre metni. */
    private fun reasonText(r: FailReason): String = context.getString(
        when (r) {
            FailReason.NO_ACCESS -> R.string.reason_no_access
            FailReason.NOT_FOUND -> R.string.reason_not_found
            FailReason.NO_SPACE -> R.string.reason_no_space
            FailReason.CANNOT_WRITE -> R.string.reason_cannot_write
            FailReason.READ_ERROR -> R.string.reason_read_error
            FailReason.CANCELLED -> R.string.reason_cancelled
        }
    )

    private fun renameAction(id: Int, uri: Uri, name: String, mime: String, kind: String): Notification.Action {
        val i = Intent(context, ActionReceiver::class.java).setAction(ActionReceiver.ACTION_RENAME)
            .putExtra(ActionReceiver.EXTRA_NOTIF_ID, id)
            .putExtra(ActionReceiver.EXTRA_KIND, kind)
            .putExtra(ActionReceiver.EXTRA_NAME, name)
            .putExtra(ActionReceiver.EXTRA_MIME, mime)
            .putStringArrayListExtra(ActionReceiver.EXTRA_URIS, arrayListOf(uri.toString()))
        // Yazılan metni alabilmek için MUTABLE gerekir; hedef açıkça bizim alıcımız.
        val pi = PendingIntent.getBroadcast(context, id * 10 + 1, i, PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val input = RemoteInput.Builder(ActionReceiver.KEY_NEW_NAME)
            .setLabel(context.getString(R.string.rename_hint, name))
            .build()
        return Notification.Action.Builder(null, context.getString(R.string.rename), pi).addRemoteInput(input).build()
    }

    private fun undoAction(id: Int, uris: List<Uri>, kind: String, label: String = context.getString(R.string.undo)): Notification.Action {
        val i = Intent(context, ActionReceiver::class.java).setAction(ActionReceiver.ACTION_UNDO)
            .putExtra(ActionReceiver.EXTRA_NOTIF_ID, id)
            .putExtra(ActionReceiver.EXTRA_KIND, kind)
            .putStringArrayListExtra(ActionReceiver.EXTRA_URIS, ArrayList(uris.map { it.toString() }))
        val pi = PendingIntent.getBroadcast(context, id * 10 + 2, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        return Notification.Action.Builder(null, label, pi).build()
    }

    /** Seçilen klasördeyse o klasörü, İndirilenler'deyse İndirilenler'i, değilse son kaydedilenleri açar. */
    private fun showFolderIntent(requestCode: Int, folder: Uri?, opensDownloads: Boolean): PendingIntent {
        if (folder == null) return folderIntent(requestCode, opensDownloads)
        val i = Intent(context, OpenActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .setDataAndType(folder, android.provider.DocumentsContract.Document.MIME_TYPE_DIR)
        return PendingIntent.getActivity(context, requestCode * 10 + 3, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    /** Eylem sonrası kısa bildirim (yeniden adlandırıldı, geri alındı…). */
    fun showSimple(id: Int, title: String, text: String?, openUri: Uri?, mime: String?, autoDismiss: Boolean = false) {
        val b = Notification.Builder(context, CH_RESULT)
            .setSmallIcon(R.drawable.ic_stat_save)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setContentTitle(title)
        text?.let { b.setContentText(it) }
        if (openUri != null) {
            val open = openIntent(id, openUri, mime)
            b.setContentIntent(open)
            b.addAction(Notification.Action.Builder(null, context.getString(R.string.open), open).build())
        }
        if (autoDismiss) b.setTimeoutAfter(5000)
        if (nm.areNotificationsEnabled()) nm.notify(id, b.build()) else toast(listOfNotNull(title, text).joinToString("\n"))
    }

    /** İndirilenler'e kaydedildiyse onu, başka klasöre kaydedildiyse uygulamadaki son kaydedilenler listesini açar. */
    private fun folderIntent(requestCode: Int, opensDownloads: Boolean): PendingIntent {
        if (opensDownloads) return openIntent(requestCode, null, null)
        val i = Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return PendingIntent.getActivity(context, requestCode, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun folderLabel(opensDownloads: Boolean) =
        context.getString(if (opensDownloads) R.string.open_folder else R.string.open_recent)

    private fun openIntent(requestCode: Int, uri: Uri?, mime: String?): PendingIntent {
        val i = Intent(context, OpenActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (uri != null) i.setDataAndType(uri, mime)
        return PendingIntent.getActivity(
            context, requestCode, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun toast(msg: String) {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(context.applicationContext, msg, Toast.LENGTH_LONG).show()
        }
    }

    companion object {
        const val PROGRESS_ID = 1
        private const val BASE_RESULT_ID = 1000
        private const val CH_PROGRESS = "progress"
        private const val CH_RESULT = "result"
        private val counter = AtomicInteger(0)
    }
}
