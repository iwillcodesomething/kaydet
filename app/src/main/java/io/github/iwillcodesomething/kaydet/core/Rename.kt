package io.github.iwillcodesomething.kaydet.core

/** Bildirimden yeniden adlandırma: kullanıcının yazdığı addan geçerli bir dosya adı üretir. */
object Rename {
    /**
     * Yeni ad uzantı içermiyorsa eski uzantı korunur ("fatura" + eski "x.pdf" -> "fatura.pdf").
     * Geçersiz ya da boş girişte null döner.
     */
    fun newName(oldName: String, input: String?): String? {
        val cleaned = FileNames.sanitize(input?.trim()) ?: return null
        val oldExt = FileNames.extensionOf(oldName)
        val newExt = FileNames.extensionOf(cleaned)
        return FileNames.limitBytes(
            when {
                newExt != null -> cleaned
                oldExt != null -> "$cleaned.${FileNames.split(oldName).second}"
                else -> cleaned
            }
        )
    }
}
