package io.github.iwillcodesomething.kaydet

import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.MediaStore
import io.github.iwillcodesomething.kaydet.core.FileNames

/**
 * Kaydet'in kendi kaydettiği dosyalar üzerinde işlemler (yeniden adlandır, geri al).
 * Güvenlik: yalnızca "son kaydedilenler" listesindeki, yani bu uygulamanın kendi
 * oluşturduğu adreslere dokunulur.
 */
object SavedItems {

    fun isOurs(context: Context, uri: Uri): Boolean =
        Settings(context).recent().any { it.uri == uri.toString() }

    /** Yeni adı uygular ve gerçekte verilen adı ve (değiştiyse) yeni adresi döner. */
    fun rename(context: Context, uri: Uri, kind: String, newName: String): Pair<String, Uri> {
        require(isOurs(context, uri)) { "Bu dosya Kaydet'e ait değil" }
        val r = context.contentResolver
        return if (kind == "ms") {
            val path = queryString(r, uri, MediaStore.MediaColumns.RELATIVE_PATH)
            val name = if (path != null) {
                FileNames.unique(newName) { DownloadsDestination(r, path).exists(it) }
            } else {
                newName
            }
            val n = r.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.DISPLAY_NAME, name) }, null, null)
            check(n > 0) { "Ad değiştirilemedi" }
            val final = queryString(r, uri, MediaStore.MediaColumns.DISPLAY_NAME) ?: name
            Settings(context).replaceRecent(uri, final, uri)
            final to uri
        } else {
            val newUri = DocumentsContract.renameDocument(r, uri, newName) ?: uri
            val final = queryString(r, newUri, DocumentsContract.Document.COLUMN_DISPLAY_NAME) ?: newName
            Settings(context).replaceRecent(uri, final, newUri)
            final to newUri
        }
    }

    /** Geri al: dosyaları siler, silinen sayısını döner. Listede olmayana dokunmaz. */
    fun delete(context: Context, uris: List<Uri>, kind: String): Int {
        val r = context.contentResolver
        var deleted = 0
        uris.filter { isOurs(context, it) }.forEach { uri ->
            val ok = try {
                if (kind == "ms") r.delete(uri, null, null) > 0 else DocumentsContract.deleteDocument(r, uri)
            } catch (_: Exception) {
                false
            }
            if (ok) deleted++
        }
        Settings(context).removeRecent(uris)
        return deleted
    }

    private fun queryString(r: ContentResolver, uri: Uri, column: String): String? = try {
        r.query(uri, arrayOf(column), null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
    } catch (_: Exception) {
        null
    }
}
