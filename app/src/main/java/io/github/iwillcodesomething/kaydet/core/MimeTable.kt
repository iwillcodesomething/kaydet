package io.github.iwillcodesomething.kaydet.core

import java.util.Locale

/**
 * Sık türler için yedek MIME ↔ uzantı tablosu. Android'in MimeTypeMap'i bir türü
 * bilmezse buraya bakılır.
 */
object MimeTable {
    private val byExt = mapOf(
        "pdf" to "application/pdf",
        "jpg" to "image/jpeg", "jpeg" to "image/jpeg", "png" to "image/png",
        "gif" to "image/gif", "webp" to "image/webp", "heic" to "image/heic", "heif" to "image/heif",
        "mp4" to "video/mp4", "mov" to "video/quicktime", "3gp" to "video/3gpp", "mkv" to "video/x-matroska",
        "webm" to "video/webm",
        "mp3" to "audio/mpeg", "m4a" to "audio/mp4", "aac" to "audio/aac", "ogg" to "audio/ogg",
        "opus" to "audio/opus", "wav" to "audio/wav", "flac" to "audio/flac", "amr" to "audio/amr",
        "txt" to "text/plain", "csv" to "text/csv", "html" to "text/html", "vcf" to "text/x-vcard",
        "json" to "application/json", "xml" to "text/xml", "ics" to "text/calendar",
        "zip" to "application/zip", "rar" to "application/vnd.rar", "7z" to "application/x-7z-compressed",
        "apk" to "application/vnd.android.package-archive",
        "doc" to "application/msword",
        "docx" to "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        "xls" to "application/vnd.ms-excel",
        "xlsx" to "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        "ppt" to "application/vnd.ms-powerpoint",
        "pptx" to "application/vnd.openxmlformats-officedocument.presentationml.presentation",
        "odt" to "application/vnd.oasis.opendocument.text",
        "epub" to "application/epub+zip",
    )

    private val byMime: Map<String, String> = buildMap {
        // İlk görülen uzantı tercih edilir (image/jpeg -> jpg).
        byExt.forEach { (ext, mime) -> if (!containsKey(mime)) put(mime, ext) }
        put("audio/x-wav", "wav")
        put("audio/mp3", "mp3")
        put("text/vcard", "vcf")
        put("application/x-zip-compressed", "zip")
    }

    fun extFor(mime: String): String? = byMime[mime.lowercase(Locale.ROOT).substringBefore(';').trim()]
    fun mimeFor(ext: String): String? = byExt[ext.lowercase(Locale.ROOT)]
}
