package io.github.iwillcodesomething.kaydet

import android.content.ContentResolver
import android.content.ContentValues
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import io.github.iwillcodesomething.kaydet.core.Destination
import io.github.iwillcodesomething.kaydet.core.MimeTable
import io.github.iwillcodesomething.kaydet.core.PendingTarget
import io.github.iwillcodesomething.kaydet.core.Saved
import io.github.iwillcodesomething.kaydet.core.SourceFile
import io.github.iwillcodesomething.kaydet.core.SourceInfo
import java.io.File
import java.io.FileInputStream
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
            // Bazı sağlayıcılar SIZE sütununu tanımayınca sorgunun tamamını reddeder; o yüzden
            // önce ikisini, olmazsa yalnızca adı, olmazsa tüm sütunları (projeksiyonsuz) deniyoruz.
            val attempts = listOf(
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
            )
            for (projection in attempts) {
                val ok = try {
                    resolver.query(uri, projection, null, null, null)?.use { c ->
                        if (c.moveToFirst()) {
                            val ni = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            if (ni >= 0 && !c.isNull(ni)) name = c.getString(ni)
                            val si = c.getColumnIndex(OpenableColumns.SIZE)
                            // 0 ya da eksi boyut çoğu sağlayıcıda "bilinmiyor" demektir.
                            if (si >= 0 && !c.isNull(si)) size = c.getLong(si).takeIf { it > 0 }
                        }
                        true
                    } ?: false
                } catch (_: Exception) {
                    false
                }
                if (ok && (name != null || projection == null)) break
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
    /** Kullanıcıya gösterilen kök ad ("İndirilenler/" ya da "Downloads/"). */
    private val displayRoot: String = "İndirilenler/",
) : Destination {

    private val collection: Uri = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)

    override fun describe(savedName: String) = displayRoot + relativePath.removePrefix("Download/") + savedName

    /** Akıllı klasörleme için alt klasör: Download/Kaydet/Resimler/ gibi. MediaStore klasörü kendisi açar. */
    fun sub(folder: String?): DownloadsDestination =
        if (folder == null) this else DownloadsDestination(resolver, relativePath + folder + "/", displayRoot)

    companion object {
        /** Bir saatten eski, yarıda kalmış (IS_PENDING) kendi dosyalarımızı siler. Android 11+. */
        fun cleanupStalePending(resolver: ContentResolver, relativePath: String = "Download/Kaydet/") {
            if (Build.VERSION.SDK_INT < 30) return
            try {
                val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                val cutoffSec = System.currentTimeMillis() / 1000 - 3600
                val args = Bundle().apply {
                    putInt(MediaStore.QUERY_ARG_MATCH_PENDING, MediaStore.MATCH_ONLY)
                    putString(
                        ContentResolver.QUERY_ARG_SQL_SELECTION,
                        "${MediaStore.MediaColumns.RELATIVE_PATH}=? AND ${MediaStore.MediaColumns.DATE_ADDED}<?",
                    )
                    putStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS, arrayOf(relativePath, cutoffSec.toString()))
                }
                val stale = mutableListOf<Uri>()
                resolver.query(collection, arrayOf(MediaStore.MediaColumns._ID), args, null)?.use { c ->
                    while (c.moveToNext()) stale.add(android.content.ContentUris.withAppendedId(collection, c.getLong(0)))
                }
                stale.forEach { resolver.delete(it, null, null) }
            } catch (_: Exception) {
            }
        }
    }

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

/** Paylaşılan metin: önce uygulamanın geçici klasöründe bir dosyaya yazılır. */
class TextFileSource(private val file: File, private val name: String) : SourceFile {
    override fun info() = SourceInfo(name, file.length(), "text/plain")
    override fun open(): InputStream = FileInputStream(file)
}

/** Kullanıcının SAF ile seçtiği klasör. */
class TreeDestination(
    private val resolver: ContentResolver,
    private val tree: Uri,
    private val label: String,
    private val parent: Uri = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree)),
) : Destination {

    private val childrenUri: Uri = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getDocumentId(parent))

    /** Akıllı klasörleme için alt klasör: varsa onu kullanır, yoksa oluşturur. */
    fun sub(folder: String?): TreeDestination {
        if (folder == null) return this
        var dir: Uri? = null
        try {
            resolver.query(
                childrenUri,
                arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME, DocumentsContract.Document.COLUMN_MIME_TYPE),
                null, null, null,
            )?.use { c ->
                while (c.moveToNext()) {
                    if (c.getString(1) == folder && c.getString(2) == DocumentsContract.Document.MIME_TYPE_DIR) {
                        dir = DocumentsContract.buildDocumentUriUsingTree(tree, c.getString(0)); break
                    }
                }
            }
        } catch (_: Exception) {
        }
        // Alt klasör açılamazsa (izin, yer, sağlayıcı hatası) dosya ana klasöre gider; iş durmaz.
        val target = dir ?: try {
            DocumentsContract.createDocument(resolver, parent, DocumentsContract.Document.MIME_TYPE_DIR, folder)
        } catch (_: Exception) {
            null
        } ?: return this
        return TreeDestination(resolver, tree, "$label/$folder", target)
    }

    companion object {
        /** Seçilen klasör hâlâ duruyor ve okunabiliyor mu? (Silinmiş klasörde izin kaydı kalabilir.) */
        fun isReachable(resolver: ContentResolver, tree: Uri): Boolean = try {
            val doc = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
            resolver.query(doc, arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID), null, null, null)
                ?.use { it.moveToFirst() } ?: false
        } catch (_: Exception) {
            false
        }
    }

    /** Klasördeki adlar bir kez okunur; bu oturumda oluşturduklarımız eklenir. */
    private val names: MutableSet<String> by lazy {
        val set = mutableSetOf<String>()
        try {
            resolver.query(childrenUri, arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)
                ?.use { c -> while (c.moveToNext()) c.getString(0)?.let(set::add) }
        } catch (_: Exception) {
        }
        set
    }

    override fun exists(name: String) = name in names

    override fun describe(savedName: String) = "$label/$savedName"

    override fun create(name: String, mime: String): PendingTarget {
        val doc = DocumentsContract.createDocument(resolver, parent, mime, name)
            ?: throw IllegalStateException("Klasörde dosya oluşturulamadı")
        names.add(name)
        return DocumentTarget(resolver, doc, name, deleteOnAbort = true, folder = parent)
    }
}

/** "Her seferinde sor"da tek dosya için kullanıcının oluşturduğu belge. */
class DocumentDestination(
    private val resolver: ContentResolver,
    private val doc: Uri,
) : Destination {
    override fun exists(name: String) = false
    override fun create(name: String, mime: String): PendingTarget =
        DocumentTarget(resolver, doc, name, deleteOnAbort = true)
}

private class DocumentTarget(
    private val resolver: ContentResolver,
    private val doc: Uri,
    private val requestedName: String,
    private val deleteOnAbort: Boolean,
    private val folder: Uri? = null,
) : PendingTarget {
    override fun openOutput(): OutputStream {
        // "wt" mevcut içeriği siler; bazı sağlayıcılar yalnızca "w" kabul eder.
        val out = try {
            resolver.openOutputStream(doc, "wt")
        } catch (_: IllegalArgumentException) {
            resolver.openOutputStream(doc, "w")
        } catch (_: UnsupportedOperationException) {
            resolver.openOutputStream(doc, "w")
        }
        return out ?: throw FileNotFoundException("openOutputStream null döndü")
    }

    override fun commit(): Saved {
        val finalName = try {
            resolver.query(doc, arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)
                ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
        } catch (_: Exception) {
            null
        } ?: requestedName
        return Saved(finalName, doc, folder)
    }

    override fun abort() {
        if (deleteOnAbort) DocumentsContract.deleteDocument(resolver, doc)
    }
}
