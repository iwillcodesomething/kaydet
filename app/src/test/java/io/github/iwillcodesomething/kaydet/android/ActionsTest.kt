package io.github.iwillcodesomething.kaydet.android

import android.app.Application
import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.provider.DocumentsContract
import io.github.iwillcodesomething.kaydet.SavedItems
import io.github.iwillcodesomething.kaydet.Settings
import io.github.iwillcodesomething.kaydet.core.RecentEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Silinenleri kaydeden sahte belge sağlayıcısı. */
class RecordingDocsProvider : ContentProvider() {
    companion object { val deleted = mutableListOf<Uri>() }
    override fun onCreate() = true
    override fun query(uri: Uri, p: Array<out String>?, s: String?, a: Array<out String>?, o: String?): Cursor =
        MatrixCursor(arrayOf("_display_name"))
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, s: String?, a: Array<out String>?): Int { deleted.add(uri); return 1 }
    override fun update(uri: Uri, v: ContentValues?, s: String?, a: Array<out String>?) = 0
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ActionsTest {
    private val app: Application = RuntimeEnvironment.getApplication()

    private fun remember(uri: Uri) = Settings(app).addRecent(listOf(RecentEntry("a.pdf", uri.toString(), "application/pdf", "İndirilenler/Kaydet/a.pdf", 1, "ms")))

    @Test fun geriAlYalnizcaKendiKaydimiziSiler() {
        RecordingDocsProvider.deleted.clear()
        Robolectric.buildContentProvider(RecordingDocsProvider::class.java).create("com.ornek.medya")
        val ours = Uri.parse("content://com.ornek.medya/1")
        val notOurs = Uri.parse("content://com.ornek.medya/2")
        remember(ours)
        val n = SavedItems.delete(app, listOf(ours, notOurs), "ms")
        assertEquals(1, n)
        assertEquals(listOf(ours), RecordingDocsProvider.deleted)
        assertTrue(Settings(app).recent().isEmpty())
    }

    @Test fun listedeOlmayanAdresKendiDegildir() {
        assertFalse(SavedItems.isOurs(app, Uri.parse("content://media/external/downloads/99")))
    }

    @Test fun yenidenAdlandirmaListedeOlmayaniReddeder() {
        val r = runCatching { SavedItems.rename(app, Uri.parse("content://media/external/downloads/5"), "ms", "b.pdf") }
        assertTrue(r.isFailure)
    }

    @Test fun kayitYenidenAdlandirilincaListeGuncellenir() {
        val u = Uri.parse("content://media/external/downloads/7")
        remember(u)
        Settings(app).replaceRecent(u, "fatura.pdf", u)
        val e = Settings(app).recent().single()
        assertEquals("fatura.pdf", e.name)
        assertEquals("İndirilenler/Kaydet/fatura.pdf", e.location)
    }
}
