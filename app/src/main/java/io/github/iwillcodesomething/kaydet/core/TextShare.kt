package io.github.iwillcodesomething.kaydet.core

import java.util.Date

/** Paylaşılan düz metin için .txt dosya adı üretir. */
object TextShare {
    private const val MAX_BASE = 50

    fun fileName(subject: String?, text: String?, now: Date): String {
        val fromSubject = subject?.let(::firstLine)
        val fromText = text?.let(::firstLine)
        val base = listOfNotNull(fromSubject, fromText)
            .map { cleanBase(it) }
            .firstOrNull { !it.isNullOrEmpty() }
        if (base == null) {
            return FileNames.fallbackName(now, 0, "txt").replaceFirst("kaydet_", "metin_")
        }
        return "$base.txt"
    }

    private fun firstLine(s: String): String? = s.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() }

    private fun cleanBase(s: String): String? {
        // Bağlantılarda "https://" kısmı ad için anlamsız; alan adı ve yol kalsın.
        val noScheme = s.replace(Regex("^[a-zA-Z][a-zA-Z0-9+.-]*://"), "")
        var cleaned = FileNames.sanitize(noScheme.replace('/', ' ')) ?: return null
        cleaned = cleaned.replace(Regex("\\s+"), " ")
        if (cleaned.length > MAX_BASE) cleaned = cleaned.take(MAX_BASE).trimEnd()
        // "Dr. Ali" gibi adlarda nokta sonrası uzantı sanılmasın: sona .txt eklenecek.
        return cleaned.trimEnd('.', ' ').ifEmpty { null }
    }
}
