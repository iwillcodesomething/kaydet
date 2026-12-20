package io.github.iwillcodesomething.kaydet

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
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

    fun showResult(results: List<SaveResult>, describe: (String) -> String, opensDownloads: Boolean) {
        val ok = results.filterIsInstance<SaveResult.Success>()
        val failed = results.filterIsInstance<SaveResult.Failure>()
        if (ok.isEmpty() && failed.all { it.reason == FailReason.CANCELLED }) {
            toast(context.getString(R.string.cancelled))
            return
        }
        val id = BASE_RESULT_ID + counter.incrementAndGet()
        val b = Notification.Builder(context, CH_RESULT)
            .setSmallIcon(R.drawable.ic_stat_save)
            .setAutoCancel(true)

        val title: String
        val text: String
        when {
            failed.isEmpty() && ok.size == 1 -> {
                val s = ok.first()
                title = context.getString(R.string.saved_one)
                text = describe(s.saved.name)
                val open = openIntent(id, s.saved.handle as? Uri, s.mime)
                b.setContentIntent(open)
                b.addAction(Notification.Action.Builder(null, context.getString(R.string.open), open).build())
            }
            failed.isEmpty() -> {
                title = context.getString(R.string.saved_many, ok.size)
                text = ok.joinToString(", ") { it.saved.name }
                val folder = folderIntent(id, opensDownloads)
                b.setContentIntent(folder)
                b.addAction(Notification.Action.Builder(null, folderLabel(opensDownloads), folder).build())
            }
            ok.isEmpty() -> {
                title = context.getString(R.string.failed_title)
                text = failed.joinToString("\n") { describe(it) }
            }
            else -> {
                title = context.getString(R.string.saved_partial, ok.size, results.size)
                text = failed.joinToString("\n") { describe(it) }
                val folder = folderIntent(id, opensDownloads)
                b.setContentIntent(folder)
                b.addAction(Notification.Action.Builder(null, folderLabel(opensDownloads), folder).build())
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
        (f.nameHint?.let { "$it: " } ?: "") + f.reason.message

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
