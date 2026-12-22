package io.github.iwillcodesomething.kaydet

import android.app.NotificationManager
import android.app.RemoteInput
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import io.github.iwillcodesomething.kaydet.core.Rename
import java.util.concurrent.Executors

/**
 * Sonuç bildirimindeki "Yeniden adlandır" ve "Geri al" düğmeleri. Dışa kapalıdır
 * (exported=false); yalnızca kendi bildirimlerimiz tetikleyebilir.
 */
class ActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        worker.execute {
            try {
                handle(context.applicationContext, intent)
            } finally {
                pending.finish()
            }
        }
    }

    private fun handle(context: Context, intent: Intent) {
        val notifId = intent.getIntExtra(EXTRA_NOTIF_ID, 0)
        val kind = intent.getStringExtra(EXTRA_KIND) ?: "ms"
        val uris = intent.getStringArrayListExtra(EXTRA_URIS).orEmpty().map(Uri::parse)
        val notifier = Notifier(context)
        when (intent.action) {
            ACTION_RENAME -> {
                val uri = uris.firstOrNull() ?: return
                val oldName = intent.getStringExtra(EXTRA_NAME) ?: return
                val typed = RemoteInput.getResultsFromIntent(intent)?.getCharSequence(KEY_NEW_NAME)?.toString()
                val newName = Rename.newName(oldName, typed)
                if (newName == null) {
                    notifier.showSimple(notifId, context.getString(R.string.rename_invalid), oldName, null, null)
                    return
                }
                try {
                    val (final, newUri) = SavedItems.rename(context, uri, kind, newName)
                    notifier.showSimple(notifId, context.getString(R.string.renamed), final, newUri, intent.getStringExtra(EXTRA_MIME))
                } catch (e: Exception) {
                    notifier.showSimple(notifId, context.getString(R.string.rename_failed), oldName, uri, intent.getStringExtra(EXTRA_MIME))
                }
            }
            ACTION_UNDO -> {
                val n = SavedItems.delete(context, uris, kind)
                if (n > 0) {
                    notifier.showSimple(notifId, context.resources.getQuantityString(R.plurals.undone, n, n), null, null, null, autoDismiss = true)
                } else {
                    notifier.showSimple(notifId, context.getString(R.string.undo_failed), null, null, null)
                }
            }
        }
    }

    companion object {
        const val ACTION_RENAME = "io.github.iwillcodesomething.kaydet.RENAME"
        const val ACTION_UNDO = "io.github.iwillcodesomething.kaydet.UNDO"
        const val EXTRA_NOTIF_ID = "notif_id"
        const val EXTRA_KIND = "kind"
        const val EXTRA_URIS = "uris"
        const val EXTRA_NAME = "name"
        const val EXTRA_MIME = "mime"
        const val KEY_NEW_NAME = "new_name"
        private val worker = Executors.newSingleThreadExecutor()
    }
}
