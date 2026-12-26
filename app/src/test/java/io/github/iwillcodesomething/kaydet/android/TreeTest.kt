package io.github.iwillcodesomething.kaydet.android

import android.app.Application
import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.provider.DocumentsContract
import io.github.iwillcodesomething.kaydet.TreeDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Kök klasörü olan ama yeni klasör oluşturmayı reddeden belge sağlayıcısı taklidi. */
class RootOnlyDocsProvider : ContentProvider() {
    override fun onCreate() = true
    override fun query(uri: Uri, p: Array<out String>?, s: String?, a: Array<out String>?, o: String?): Cursor =
        MatrixCursor(arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE)).apply {
            if (!uri.toString().contains("/children")) addRow(arrayOf<Any?>("primary:Kaydet", "Kaydet", DocumentsContract.Document.MIME_TYPE_DIR))
        }
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, s: String?, a: Array<out String>?) = 0
    override fun update(uri: Uri, v: ContentValues?, s: String?, a: Array<out String>?) = 0
    override fun call(method: String, arg: String?, extras: android.os.Bundle?): android.os.Bundle? =
        throw SecurityException("Permission Denial: createDocument")
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TreeTest {
    private val app: Application = RuntimeEnvironment.getApplication()
    private val tree = DocumentsContract.buildTreeDocumentUri("com.ornek.belgeler", "primary:Kaydet")

    @Test fun silinmisKlasorUlasilamazSayilir() {
        val gone = DocumentsContract.buildTreeDocumentUri("yok.boyle.saglayici", "primary:Silindi")
        assertFalse(TreeDestination.isReachable(app.contentResolver, gone))
    }

    @Test fun duranKlasorUlasilabilir() {
        Robolectric.buildContentProvider(RootOnlyDocsProvider::class.java).create("com.ornek.belgeler")
        assertTrue(TreeDestination.isReachable(app.contentResolver, tree))
    }

    // Alt klasör açılamazsa uygulama çökmesin, dosya ana klasöre gitsin.
    @Test fun altKlasorAcilamazsaAnaKlasorKullanilir() {
        Robolectric.buildContentProvider(RootOnlyDocsProvider::class.java).create("com.ornek.belgeler")
        val root = TreeDestination(app.contentResolver, tree, "Kaydet")
        val sub = root.sub("Resimler")
        assertEquals("Kaydet/a.jpg", sub.describe("a.jpg"))
    }
}
