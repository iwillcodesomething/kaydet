package io.github.iwillcodesomething.kaydet

import android.app.Activity
import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.DocumentsContract
import android.widget.Toast

/** Bildirimdeki "Aç" düğmesi buraya gelir; dosyayı uygun uygulamayla açar. */
class OpenActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val uri: Uri? = intent.data
        try {
            if (uri == null) {
                openDownloads(this)
            } else {
                if (intent.type == DocumentsContract.Document.MIME_TYPE_DIR) {
                    // Klasörde göster: klasörü açabilen bir dosya yöneticisi yoksa İndirilenler açılır.
                    try {
                        startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, DocumentsContract.Document.MIME_TYPE_DIR)
                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
                    } catch (e: ActivityNotFoundException) {
                        openDownloads(this)
                    }
                    return
                }
                val view = Intent(Intent.ACTION_VIEW)
                    .setDataAndType(uri, intent.type ?: contentResolver.getType(uri))
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                try {
                    startActivity(view)
                } catch (e: ActivityNotFoundException) {
                    Toast.makeText(this, R.string.open_no_app, Toast.LENGTH_LONG).show()
                    openDownloads(this)
                }
            }
        } finally {
            finish()
        }
    }

    companion object {
        fun openDownloads(activity: Activity) {
            try {
                activity.startActivity(
                    Intent(DownloadManager.ACTION_VIEW_DOWNLOADS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (e: ActivityNotFoundException) {
                Toast.makeText(activity, R.string.open_downloads_failed, Toast.LENGTH_LONG).show()
            }
        }
    }
}
