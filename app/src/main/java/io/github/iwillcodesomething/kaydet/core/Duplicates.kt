package io.github.iwillcodesomething.kaydet.core

/** Aynı dosya zaten kayıtlıysa ne yapılacağı. */
enum class DuplicatePolicy {
    /** Yine kaydet ("ad (1)"); önceki sürümlerin davranışı, varsayılan. */
    SAVE,
    /** Kaydetme, haber ver. */
    SKIP,
    /** Kaydet, ama bildirimde "yeni kopyayı sil" seçeneği sun. */
    ASK,
}

/** Daha önce kaydedilmiş bir dosya. [handle] Android'de content:// adresidir. */
data class KnownFile(val size: Long, val sha256: String, val name: String, val handle: Any?, val location: String)

/** Kaydet'in kaydettiği dosyaların boyut + SHA-256 dizini. */
interface DuplicateIndex {
    /** Aynı boyut ve özette, hâlâ duran bir dosya varsa onu döner. */
    fun find(size: Long, sha256: String): KnownFile?
    fun record(file: KnownFile)
}

/** Dizin satırlarını saklama ve sınırlama (Android'den bağımsız, test edilir). */
object DuplicateCodec {
    fun encode(list: List<KnownFile>): String = list.joinToString("\n") {
        listOf(it.size.toString(), it.sha256, it.handle?.toString() ?: "", it.name, it.location)
            .joinToString("\t") { f -> f.replace('\t', ' ').replace('\n', ' ') }
    }

    fun decode(text: String?): List<KnownFile> = text.orEmpty().lineSequence().mapNotNull { line ->
        val f = line.split('\t')
        if (f.size < 5) return@mapNotNull null
        val size = f[0].toLongOrNull() ?: return@mapNotNull null
        KnownFile(size, f[1], f[3], f[2].ifEmpty { null }, f[4])
    }.toList()

    /** Yeniyi başa ekler, aynı adresin eski kaydını çıkarır, en fazla [max] kayıt tutar. */
    fun add(list: List<KnownFile>, file: KnownFile, max: Int = 1000): List<KnownFile> =
        (listOf(file) + list.filter { it.handle?.toString() != file.handle?.toString() }).take(max)
}

/** Bellekte dizin: testlerde kullanılır. */
class MemoryDuplicateIndex : DuplicateIndex {
    val files = mutableListOf<KnownFile>()
    override fun find(size: Long, sha256: String) = files.firstOrNull { it.size == size && it.sha256 == sha256 }
    override fun record(file: KnownFile) { files.add(0, file) }
}
