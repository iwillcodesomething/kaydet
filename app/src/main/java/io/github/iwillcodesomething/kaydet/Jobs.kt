package io.github.iwillcodesomething.kaydet

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Parcelable
import io.github.iwillcodesomething.kaydet.core.SmartMode
import io.github.iwillcodesomething.kaydet.core.TextShare
import java.io.File
import java.util.Date
import java.util.UUID

/**
 * Kaydın nereye yapılacağı. [smart] akıllı klasörleme, [sourceApp] paylaşan uygulamanın adı
 * (yalnızca uygulamaya göre klasörlemede kullanılır).
 */
data class DestSpec(
    val mode: String,
    val uri: Uri?,
    val smart: SmartMode = SmartMode.OFF,
    val sourceApp: String? = null,
) {
    companion object {
        const val DOWNLOADS = "downloads"
        const val TREE = "tree"
        const val DOCUMENT = "document"
        val Downloads = DestSpec(DOWNLOADS, null)
    }
}

/** Paylaşılan metin, geçici bir dosyaya yazılmış hâliyle. */
data class TextSpec(val path: String, val name: String)

/** Paylaşım intent'inden dosyaları ve metni çıkaran yardımcılar. */
object Shares {

    fun uris(intent: Intent, ownPackage: String): List<Uri> {
        val result = mutableListOf<Uri>()
        when (intent.action) {
            Intent.ACTION_SEND -> streamExtra(intent)?.let(result::add)
            Intent.ACTION_SEND_MULTIPLE -> result.addAll(streamListExtra(intent))
        }
        intent.clipData?.let { clip ->
            for (i in 0 until clip.itemCount) clip.getItemAt(i).uri?.let { if (it !in result) result.add(it) }
        }
        return result.filter { isAcceptable(it, ownPackage) }.distinct()
    }

    /**
     * Güvenlik: yalnızca başka uygulamaların content:// URI'lerini kabul ediyoruz.
     * file:// ya da kendi uygulamamıza ait URI'ler, uygulamanın özel dosyalarının
     * dışarı kopyalanması için kötüye kullanılabilir.
     */
    private fun isAcceptable(uri: Uri, ownPackage: String): Boolean {
        if (uri.scheme != "content") return false
        val authority = uri.authority ?: return false
        return !authority.startsWith(ownPackage)
    }

    /**
     * Paylaşan uygulamanın görünen adı. Önce aktiviteyi başlatan uygulamaya (referrer) bakar;
     * bu paylaşım menüsünün kendisiyse dosyayı veren sağlayıcının uygulamasına bakar.
     */
    fun sourceAppLabel(context: Context, referrer: Uri?, uris: List<Uri>): String? {
        val pm = context.packageManager
        val skip = setOf(context.packageName, "android", "com.android.intentresolver", "com.android.systemui",
            "com.samsung.android.app.sharelive", "com.google.android.apps.nbu.files")
        fun label(pkg: String?): String? {
            if (pkg.isNullOrBlank() || pkg in skip) return null
            return try {
                pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
            } catch (_: Exception) {
                null
            }
        }
        val fromReferrer = referrer?.takeIf { it.scheme == "android-app" }?.host
        label(fromReferrer)?.let { return it }
        for (u in uris) {
            val pkg = u.authority?.let { a ->
                try { pm.resolveContentProvider(a, 0)?.packageName } catch (_: Exception) { null }
            }
            label(pkg)?.let { return it }
        }
        return null
    }

    /** Paylaşılan düz metni geçici dosyaya yazar. Metin yoksa null. */
    fun textToCache(context: Context, intent: Intent): TextSpec? {
        val text = intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()
        if (text.isNullOrBlank()) return null
        val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT)
        val name = TextShare.fileName(subject, text, Date())
        val dir = File(context.cacheDir, "shared-text").apply { mkdirs() }
        val file = File(dir, UUID.randomUUID().toString() + ".txt")
        file.writeText(text, Charsets.UTF_8)
        return TextSpec(file.absolutePath, name)
    }

    private fun streamExtra(intent: Intent): Uri? {
        val parcel = try {
            if (Build.VERSION.SDK_INT >= 33) {
                intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra<Parcelable>(Intent.EXTRA_STREAM) as? Uri
            }
        } catch (_: Exception) {
            null
        }
        // Bazı uygulamalar adresi Uri yerine düz metin (String) olarak koyar.
        return parcel ?: (intent.extras?.get(Intent.EXTRA_STREAM) as? String)?.let(Uri::parse)
    }

    private fun streamListExtra(intent: Intent): List<Uri> =
        if (Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableArrayListExtra<Parcelable>(Intent.EXTRA_STREAM).orEmpty().filterIsInstance<Uri>()
        }
}
