package io.github.iwillcodesomething.kaydet

import android.content.ContentResolver
import android.content.ContentValues
import android.net.Uri
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import io.github.iwillcodesomething.kaydet.core.Destination
import io.github.iwillcodesomething.kaydet.core.MimeTable
import io.github.iwillcodesomething.kaydet.core.PendingTarget
import io.github.iwillcodesomething.kaydet.core.Saved
import io.github.iwillcodesomething.kaydet.core.SourceFile
import io.github.iwillcodesomething.kaydet.core.SourceInfo
import java.io.FileNotFoundException
import java.io.InputStream
import java.io.OutputStream

object Mime {
    fun extFor(mime: String): String? =
        MimeTypeMap.getSingleton().getExtensionFromMimeType(mime) ?: MimeTable.extFor(mime)

    fun mimeFor(ext: String): String? =
        MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext.lowercase()) ?: MimeTable.mimeFor(ext)
}

/** Paylaşılan bir content:// (ya da file://) URI'si. */
class UriSource(
    private val resolver: ContentResolver,
    private val uri: Uri,
    private val intentMime: String?,
) : SourceFile {

    override fun info(): SourceInfo {
        var name: String? = null
        var size: Long? = null
        if (uri.scheme == ContentResolver.SCHEME_CONTENT) {
            try {
                resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                    ?.use { c ->
                        if (c.moveToFirst()) {
                            val ni = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            if (ni >= 0 && !c.isNull(ni)) name = c.getString(ni)
                            val si = c.getColumnIndex(OpenableColumns.SIZE)
                            if (si >= 0 && !c.isNull(si)) size = c.getLong(si).takeIf { it >= 0 }
                        }
                    }
            } catch (_: Exception) {
                // Bazı uygulamalar sorguyu desteklemez; adı aşağıda başka yoldan deneriz.
            }
        }
        if (name.isNullOrBlank()) {
            // Son çare: URI'nin son parçası gerçek bir dosya adına benziyorsa kullan.
            name = uri.lastPathSegment?.takeIf { it.contains('.') && !it.contains(':') }
        }
        val mime = try {
            resolver.getType(uri)
        } catch (_: Exception) {
            null
        } ?: intentMime
        return SourceInfo(name, size, mime)
    }

    override fun open(): InputStream =
        resolver.openInputStream(uri) ?: throw FileNotFoundException("openInputStream null döndü")
}

/** İndirilenler/Kaydet klasörü (MediaStore). Depolama izni gerektirmez. */
class DownloadsDestination(
    private val resolver: ContentResolver,
    private val relativePath: String = "Download/Kaydet/",
) : Destination {

    private val collection: Uri = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)

    override fun exists(name: String): Boolean = try {
        resolver.query(
            collection,
            arrayOf(MediaStore.MediaColumns._ID),
            "${MediaStore.MediaColumns.RELATIVE_PATH}=? AND ${MediaStore.MediaColumns.DISPLAY_NAME}=?",
            arrayOf(relativePath, name),
            null,
        )?.use { it.count > 0 } ?: false
    } catch (_: Exception) {
        false
    }

    override fun create(name: String, mime: String): PendingTarget {
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, mime)
            put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = resolver.insert(collection, values)
            ?: throw IllegalStateException("MediaStore yeni dosya oluşturmadı")
        return MediaStoreTarget(resolver, uri, name)
    }
}

private class MediaStoreTarget(
    private val resolver: ContentResolver,
    private val uri: Uri,
    private val requestedName: String,
) : PendingTarget {

    override fun openOutput(): OutputStream =
        resolver.openOutputStream(uri, "w") ?: throw FileNotFoundException("openOutputStream null döndü")

    override fun commit(): Saved {
        resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
        // Aynı adda başka bir uygulamanın dosyası varsa sistem adı kendisi "ad (1)" yapar;
        // gerçekte verilen adı okuyup kullanıcıya onu gösteriyoruz.
        val finalName = try {
            resolver.query(uri, arrayOf(MediaStore.MediaColumns.DISPLAY_NAME), null, null, null)
                ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
        } catch (_: Exception) {
            null
        } ?: requestedName
        return Saved(finalName, uri)
    }

    override fun abort() {
        resolver.delete(uri, null, null)
    }
}
