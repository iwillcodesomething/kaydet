package io.github.iwillcodesomething.kaydet.core

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Dosya adlarıyla ilgili saf (Android'e bağlı olmayan) yardımcılar.
 * JVM birim testleriyle sınanır.
 */
object FileNames {

    private const val MAX_NAME_LENGTH = 200
    private val FORBIDDEN = Regex("[\\\\/:*?\"<>|\\u0000-\\u001F\\u007F]")

    /** Klasör ayırıcıları ve dosya sistemine yazılamayan karakterleri temizler. */
    fun sanitize(raw: String?): String? {
        if (raw == null) return null
        // Bazı uygulamalar adın başına yol koyar ("klasör/ad.pdf"); yalnızca son parçayı al.
        val lastPart = raw.substringAfterLast('/').substringAfterLast('\\')
        var name = lastPart.replace(FORBIDDEN, "_").trim().trimStart('.').trim()
        if (name.isEmpty() || name.all { it == '_' }) return null
        if (name.length > MAX_NAME_LENGTH) {
            val (base, ext) = split(name)
            val keepExt = if (ext != null && ext.length <= 16) ".$ext" else ""
            name = base.take(MAX_NAME_LENGTH - keepExt.length).trimEnd() + keepExt
        }
        return name
    }

    /** "rapor.final.pdf" -> ("rapor.final", "pdf"); uzantı yoksa ikinci değer null. */
    fun split(name: String): Pair<String, String?> {
        val dot = name.lastIndexOf('.')
        if (dot <= 0 || dot == name.length - 1) return name to null
        val ext = name.substring(dot + 1)
        // Boşluk içeren ya da çok uzun "uzantılar" gerçek uzantı değildir ("Dr. Ali notları").
        if (ext.length > 16 || ext.any { it.isWhitespace() }) return name to null
        return name.substring(0, dot) to ext
    }

    fun extensionOf(name: String): String? = split(name).second?.lowercase(Locale.ROOT)

    /**
     * Adın uzantısı yoksa MIME türünden uzantı ekler. Uzantı varsa olduğu gibi bırakır
     * (orijinal ad ve uzantı korunur).
     */
    fun ensureExtension(name: String, mime: String?, extForMime: (String) -> String?): String {
        if (split(name).second != null) return name
        val ext = mime?.let { extForMime(it.lowercase(Locale.ROOT)) } ?: return name
        return "$name.$ext"
    }

    /** Paylaşan uygulama ad vermediğinde kullanılan ad: kaydet_20261220_143005(_2).pdf */
    fun fallbackName(now: Date, indexInBatch: Int, ext: String?): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.ROOT).format(now)
        val suffix = if (indexInBatch > 0) "_${indexInBatch + 1}" else ""
        return "kaydet_$stamp$suffix" + (ext?.let { ".$it" } ?: "")
    }

    /** "ad.pdf", 2 -> "ad (2).pdf" */
    fun withCounter(name: String, n: Int): String {
        val (base, ext) = split(name)
        return "$base ($n)" + (ext?.let { ".$it" } ?: "")
    }

    /** Aynı ad varsa "ad (1)", "ad (2)" ... biçiminde boş bir ad bulur. */
    fun unique(name: String, exists: (String) -> Boolean): String {
        if (!exists(name)) return name
        var n = 1
        while (n < 10_000) {
            val candidate = withCounter(name, n)
            if (!exists(candidate)) return candidate
            n++
        }
        return withCounter(name, System.currentTimeMillis().toInt() and 0x7fffffff)
    }
}
