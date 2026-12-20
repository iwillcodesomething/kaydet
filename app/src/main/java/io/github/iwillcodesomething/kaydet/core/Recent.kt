package io.github.iwillcodesomething.kaydet.core

/** Son kaydedilenler listesindeki bir kayıt. */
data class RecentEntry(
    val name: String,
    val uri: String,
    val mime: String,
    val location: String,
    val time: Long,
    /** "ms" (İndirilenler), "tree" (seçilen klasör) ya da "doc" (her seferinde sorulan tek dosya). */
    val kind: String,
)

/** Listeyi düz metin olarak saklar (satır başına bir kayıt, alanlar sekmeyle ayrılır). */
object RecentCodec {
    private fun esc(s: String) = s.replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n")

    private fun unesc(s: String): String {
        val sb = StringBuilder()
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (c == '\\' && i + 1 < s.length) {
                when (s[i + 1]) {
                    't' -> sb.append('\t'); 'n' -> sb.append('\n'); else -> sb.append(s[i + 1])
                }
                i += 2
            } else {
                sb.append(c); i++
            }
        }
        return sb.toString()
    }

    fun encode(list: List<RecentEntry>): String = list.joinToString("\n") { e ->
        listOf(e.name, e.uri, e.mime, e.location, e.time.toString(), e.kind).joinToString("\t") { esc(it) }
    }

    fun decode(text: String?): List<RecentEntry> {
        if (text.isNullOrEmpty()) return emptyList()
        return text.split('\n').mapNotNull { line ->
            val f = line.split('\t').map { unesc(it) }
            if (f.size < 6) return@mapNotNull null
            val time = f[4].toLongOrNull() ?: return@mapNotNull null
            RecentEntry(f[0], f[1], f[2], f[3], time, f[5])
        }
    }

    /** Yeni kayıtları başa ekler, [max]'ı aşanları atar. Atılanları da döner (izinleri bırakmak için). */
    fun add(old: List<RecentEntry>, new: List<RecentEntry>, max: Int = 30): Pair<List<RecentEntry>, List<RecentEntry>> {
        val newUris = new.map { it.uri }.toSet()
        val merged = new.reversed() + old.filter { it.uri !in newUris }
        return merged.take(max) to merged.drop(max)
    }
}
