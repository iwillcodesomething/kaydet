package io.github.iwillcodesomething.kaydet

import android.content.Context
import android.net.Uri
import io.github.iwillcodesomething.kaydet.core.DuplicateCodec
import io.github.iwillcodesomething.kaydet.core.DuplicateIndex
import io.github.iwillcodesomething.kaydet.core.KnownFile
import java.io.File

/**
 * Kaydet'in kaydettiği dosyaların boyut + SHA-256 dizini (uygulamanın özel klasöründe).
 * Bulunan eşleşmenin hâlâ durduğu ve adı kontrol edilir; silinmişse eşleşme sayılmaz.
 */
class HashIndex(private val context: Context) : DuplicateIndex {
    private val file = File(context.filesDir, "hashes.tsv")

    private fun load(): List<KnownFile> = if (file.exists()) DuplicateCodec.decode(file.readText()) else emptyList()

    @Synchronized
    override fun find(size: Long, sha256: String): KnownFile? {
        val list = load()
        val candidates = list.filter { it.size == size && it.sha256 == sha256 }
        if (candidates.isEmpty()) return null
        val gone = mutableListOf<KnownFile>()
        var found: KnownFile? = null
        for (c in candidates) {
            val name = (c.handle as? String)?.let { currentName(Uri.parse(it)) }
            if (name == null) gone.add(c) else { found = c.copy(name = name, handle = Uri.parse(c.handle as String)); break }
        }
        if (gone.isNotEmpty()) {
            val goneUris = gone.map { it.handle?.toString() }.toSet()
            file.writeText(DuplicateCodec.encode(list.filter { it.handle?.toString() !in goneUris }))
        }
        return found
    }

    @Synchronized
    override fun record(file: KnownFile) {
        val normalized = file.copy(handle = file.handle?.toString())
        this.file.writeText(DuplicateCodec.encode(DuplicateCodec.add(load(), normalized)))
    }

    /** Dosya hâlâ duruyorsa güncel adı; silinmiş ya da erişilemiyorsa null. */
    private fun currentName(uri: Uri): String? = try {
        context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
    } catch (_: Exception) {
        null
    }
}
