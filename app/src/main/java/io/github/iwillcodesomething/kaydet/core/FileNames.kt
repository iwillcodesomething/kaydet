package io.github.iwillcodesomething.kaydet.core

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Dosya adlarıyla ilgili saf (Android'e bağlı olmayan) yardımcılar.
 * JVM birim testleriyle sınanır.
 */
object FileNames {

    /**
     * Android'de (ext4/f2fs) bir dosya adı en fazla 255 BAYT olabilir; karakter değil.
     * Türkçe harfler 2, emoji 4 bayt tutar. Pay: sayaç eki (en kötü " (2147483647)", 13 bayt)
     * ve MediaStore'un yazma sırasında eklediği ".pending-<10 hane>-" öneki (20 bayt).
     * 220 + 13 + 20 = 253 <= 255.
     */
    const val MAX_NAME_BYTES = 220
    private val FORBIDDEN = Regex("[\\\\/:*?\"<>|\\u0000-\\u001F\\u007F]")

    /** Klasör ayırıcıları ve dosya sistemine yazılamayan karakterleri temizler. */
    fun sanitize(raw: String?): String? {
        if (raw == null) return null
        // Bazı uygulamalar adın başına yol koyar ("klasör/ad.pdf"); yalnızca son parçayı al.
        val lastPart = raw.substringAfterLast('/').substringAfterLast('\\')
        var name = lastPart.replace(FORBIDDEN, "_").trim().trimStart('.').trim()
        if (name.isEmpty() || name.all { it == '_' }) return null
        name = limitBytes(name)
        return name.ifEmpty { null }
    }

    fun utf8Length(s: String): Int = s.toByteArray(Charsets.UTF_8).size

    /**
     * Adı UTF-8 olarak [maxBytes] bayta sığdırır; uzantıyı korur ve bir emojiyi ya da
     * birleşik karakteri ortadan bölmez (kod noktası sınırında keser).
     */
    fun limitBytes(name: String, maxBytes: Int = MAX_NAME_BYTES): String {
        if (utf8Length(name) <= maxBytes) return name
        val (base, ext) = split(name)
        val suffix = if (ext != null && utf8Length(ext) <= 16) ".$ext" else ""
        val budget = maxBytes - utf8Length(suffix)
        val sb = StringBuilder()
        var used = 0
        var i = 0
        val src = if (suffix.isEmpty()) name else base
        while (i < src.length) {
            val cp = src.codePointAt(i)
            val len = utf8Length(String(Character.toChars(cp)))
            if (used + len > budget) break
            sb.appendCodePoint(cp)
            used += len
            i += Character.charCount(cp)
        }
        return sb.toString().trimEnd() + suffix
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
        return limitBytes("$name.$ext")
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
