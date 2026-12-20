package io.github.iwillcodesomething.kaydet

import android.app.Activity
import android.content.ClipData
import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Parcelable
import android.widget.Toast

/**
 * Paylaşım menüsünde "Kaydet" olarak görünen, ekranı olmayan aktivite.
 * Gelen dosyaları alır, kopyalama işini SaveService'e verir ve hemen kapanır.
 */
class ShareActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            handle(intent)
        } finally {
            finish()
        }
    }

    private fun handle(intent: Intent?) {
        if (intent == null) return
        val uris = extractUris(intent).filter { isAcceptable(it) }.distinct()
        if (uris.isEmpty()) {
            val msg = if (intent.hasExtra(Intent.EXTRA_TEXT)) {
                getString(R.string.share_no_file_text)
            } else {
                getString(R.string.share_no_file)
            }
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
            return
        }
        SaveService.start(this, uris, intent.type)
        // Doğrudan paylaşım satırındaki kısayolu güncel tut ve kullanımını bildir.
        DirectShare.publish(this)
    }

    /** Paylaşan uygulamalar dosyayı EXTRA_STREAM'e, ClipData'ya ya da ikisine birden koyar. */
    private fun extractUris(intent: Intent): List<Uri> {
        val result = mutableListOf<Uri>()
        when (intent.action) {
            Intent.ACTION_SEND -> streamExtra(intent)?.let(result::add)
            Intent.ACTION_SEND_MULTIPLE -> result.addAll(streamListExtra(intent))
        }
        intent.clipData?.let { clip -> clip.uris().forEach { if (it !in result) result.add(it) } }
        return result
    }

    private fun ClipData.uris(): List<Uri> = (0 until itemCount).mapNotNull { getItemAt(it).uri }

    private fun streamExtra(intent: Intent): Uri? =
        if (Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra<Parcelable>(Intent.EXTRA_STREAM) as? Uri
        }

    private fun streamListExtra(intent: Intent): List<Uri> =
        if (Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableArrayListExtra<Parcelable>(Intent.EXTRA_STREAM).orEmpty().filterIsInstance<Uri>()
        }

    /**
     * Güvenlik: yalnızca başka uygulamaların content:// URI'lerini kabul ediyoruz.
     * file:// ya da kendi uygulamamıza ait URI'ler, uygulamanın özel dosyalarının
     * İndirilenler'e kopyalanması için kötüye kullanılabilir.
     */
    private fun isAcceptable(uri: Uri): Boolean {
        if (uri.scheme != ContentResolver.SCHEME_CONTENT) return false
        val authority = uri.authority ?: return false
        return !authority.startsWith(packageName)
    }
}
