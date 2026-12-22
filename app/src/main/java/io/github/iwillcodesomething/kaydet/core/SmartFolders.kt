package io.github.iwillcodesomething.kaydet.core

/** Akıllı klasörleme: dosyaları türe ya da paylaşan uygulamaya göre alt klasörlere ayırır. */
enum class SmartMode { OFF, BY_TYPE, BY_APP }

/** Türe göre klasörler. Klasörün görünen adı Android tarafında dile göre verilir. */
enum class Category { IMAGES, VIDEOS, AUDIO, DOCUMENTS, ARCHIVES, APPS, OTHER }

object SmartFolders {

    /** Türe göre klasör. Uzantı ve MIME türünden karar verir. */
    fun categoryFor(name: String, mime: String?): Category {
        val ext = FileNames.extensionOf(name)
        val m = (mime ?: ext?.let(MimeTable::mimeFor) ?: "").lowercase()
        return when {
            ext == "apk" || m == "application/vnd.android.package-archive" -> Category.APPS
            m.startsWith("image/") -> Category.IMAGES
            m.startsWith("video/") -> Category.VIDEOS
            m.startsWith("audio/") -> Category.AUDIO
            ext in ARCHIVES || m in ARCHIVE_MIMES -> Category.ARCHIVES
            ext in DOCS || m.startsWith("text/") || m == "application/pdf" || m.contains("officedocument") ||
                m.contains("opendocument") || m == "application/msword" || m.startsWith("application/vnd.ms-") -> Category.DOCUMENTS
            else -> Category.OTHER
        }
    }

    /** Uygulama adını klasör adına çevirir; kullanılamıyorsa null (alt klasör açılmaz). */
    fun appFolder(appLabel: String?): String? {
        val cleaned = FileNames.sanitize(appLabel?.replace('.', ' ')) ?: return null
        return cleaned.replace(Regex("\\s+"), " ").take(40).trim().ifEmpty { null }
    }

    private val ARCHIVES = setOf("zip", "rar", "7z", "tar", "gz", "tgz", "bz2", "xz")
    private val ARCHIVE_MIMES = setOf(
        "application/zip", "application/x-zip-compressed", "application/vnd.rar", "application/x-rar-compressed",
        "application/x-7z-compressed", "application/x-tar", "application/gzip",
    )
    private val DOCS = setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "odt", "ods", "odp", "txt", "csv", "rtf", "epub", "md")
}

/**
 * Her dosyayı [route] ile seçilen alt klasöre yönlendiren hedef. [route] null dönerse
 * dosya ana klasöre gider. Akıllı klasörleme kapalıyken bu sınıf hiç kullanılmaz.
 */
class RoutedDestination(
    private val route: (name: String, mime: String?) -> String?,
    private val mimeForExt: (String) -> String?,
    private val destinationFor: (subfolder: String?) -> Destination,
) : Destination {
    private val cache = mutableMapOf<String?, Destination>()
    private val savedIn = mutableMapOf<String, String?>()

    private fun dest(sub: String?) = cache.getOrPut(sub) { destinationFor(sub) }
    private fun subFor(name: String, mime: String?) =
        route(name, mime ?: FileNames.extensionOf(name)?.let(mimeForExt))

    override fun exists(name: String) = dest(subFor(name, null)).exists(name)

    override fun create(name: String, mime: String): PendingTarget {
        val sub = subFor(name, mime.takeUnless { it == "application/octet-stream" })
        val inner = dest(sub).create(name, mime)
        return object : PendingTarget by inner {
            override fun commit(): Saved = inner.commit().also { savedIn[it.name] = sub }
        }
    }

    override fun describe(savedName: String): String = dest(savedIn[savedName]).describe(savedName)
}
