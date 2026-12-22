package io.github.iwillcodesomething.kaydet.android

import android.app.Application
import android.content.ClipData
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Intent
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.provider.OpenableColumns
import io.github.iwillcodesomething.kaydet.DestSpec
import io.github.iwillcodesomething.kaydet.Mime
import io.github.iwillcodesomething.kaydet.SaveMode
import io.github.iwillcodesomething.kaydet.SaveService
import io.github.iwillcodesomething.kaydet.Settings
import io.github.iwillcodesomething.kaydet.ShareActivity
import io.github.iwillcodesomething.kaydet.Shares
import io.github.iwillcodesomething.kaydet.UriSource
import io.github.iwillcodesomething.kaydet.core.RecentEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File

/** Paylaşan uygulamayı taklit eden sağlayıcı: ad ve boyut döner. */
class FakeShareProvider : ContentProvider() {
    override fun onCreate() = true
    override fun query(uri: Uri, p: Array<out String>?, s: String?, a: Array<out String>?, o: String?): Cursor {
        val c = MatrixCursor(arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE))
        if (uri.lastPathSegment != "adsiz") c.addRow(arrayOf<Any?>("Fatura Aralık.pdf", 1234L)) else c.addRow(arrayOf<Any?>(null, null))
        return c
    }
    override fun getType(uri: Uri) = "application/pdf"
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, s: String?, a: Array<out String>?) = 0
    override fun update(uri: Uri, v: ContentValues?, s: String?, a: Array<out String>?) = 0
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AndroidSideTest {

    private val app: Application = RuntimeEnvironment.getApplication()
    private val pkg = app.packageName
    private val other = Uri.parse("content://com.whatsapp.provider/belge/1")

    private fun send(uri: Uri) = Intent(Intent.ACTION_SEND).setType("application/pdf").putExtra(Intent.EXTRA_STREAM, uri)

    @Test fun tekDosyaAlinir() = assertEquals(listOf(other), Shares.uris(send(other), pkg))

    @Test fun cokluDosyaAlinir() {
        val list = arrayListOf(other, Uri.parse("content://com.google.android.apps.photos/2"))
        val i = Intent(Intent.ACTION_SEND_MULTIPLE).setType("image/*").putParcelableArrayListExtra(Intent.EXTRA_STREAM, list)
        assertEquals(list, Shares.uris(i, pkg))
    }

    @Test fun yalnizcaClipDataIleGelenAlinir() {
        val i = Intent(Intent.ACTION_SEND).setType("image/jpeg")
        i.clipData = ClipData.newRawUri("x", other)
        assertEquals(listOf(other), Shares.uris(i, pkg))
    }

    @Test fun ayniUriIkiKezSayilmaz() {
        val i = send(other)
        i.clipData = ClipData.newRawUri("x", other)
        assertEquals(1, Shares.uris(i, pkg).size)
    }

    @Test fun fileUriReddedilir() =
        assertTrue(Shares.uris(send(Uri.parse("file:///data/data/$pkg/shared_prefs/kaydet.xml")), pkg).isEmpty())

    @Test fun kendiUygulamamizinUrisiReddedilir() =
        assertTrue(Shares.uris(send(Uri.parse("content://$pkg.fileprovider/x")), pkg).isEmpty())

    @Test fun metinGeciciDosyayaYazilir() {
        val i = Intent(Intent.ACTION_SEND).setType("text/plain")
            .putExtra(Intent.EXTRA_SUBJECT, "Toplantı").putExtra(Intent.EXTRA_TEXT, "gündem")
        val spec = Shares.textToCache(app, i)!!
        assertEquals("Toplantı.txt", spec.name)
        assertEquals("gündem", File(spec.path).readText())
    }

    @Test fun bosMetinYoksayilir() =
        assertNull(Shares.textToCache(app, Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_TEXT, "   ")))

    @Test fun kaynakAdiVeBoyutuOkunur() {
        Robolectric.buildContentProvider(FakeShareProvider::class.java).create("com.ornek.paylas")
        val info = UriSource(app.contentResolver, Uri.parse("content://com.ornek.paylas/belge"), null).info()
        assertEquals("Fatura Aralık.pdf", info.displayName)
        assertEquals(1234L, info.size)
        assertEquals("application/pdf", info.mime)
    }

    @Test fun adsizKaynaktaAdNullKalir() {
        Robolectric.buildContentProvider(FakeShareProvider::class.java).create("com.ornek.paylas")
        val info = UriSource(app.contentResolver, Uri.parse("content://com.ornek.paylas/adsiz"), null).info()
        assertNull(info.displayName)
    }

    @Test fun mimeYedekTablosuCalisir() {
        assertEquals("pdf", Mime.extFor("application/pdf"))
        assertEquals("application/vnd.android.package-archive", Mime.mimeFor("APK"))
    }

    @Test fun ayarlarVarsayilanVeKalici() {
        val s = Settings(app)
        assertEquals(SaveMode.DOWNLOADS, s.mode)
        assertTrue(s.saveText)
        assertFalse(s.folderUsable())
        s.mode = SaveMode.ASK
        assertEquals(SaveMode.ASK, Settings(app).mode)
    }

    @Test fun sonKaydedilenlerEklenirVeTemizlenir() {
        val s = Settings(app)
        s.addRecent(listOf(RecentEntry("a.pdf", "content://media/1", "application/pdf", "İndirilenler/Kaydet/a.pdf", 1, "ms")))
        assertEquals("a.pdf", s.recent().single().name)
        s.clearRecent()
        assertTrue(s.recent().isEmpty())
    }

    @Test fun paylasimServisiBaslatirVeIzniDevreder() {
        val activity = Robolectric.buildActivity(ShareActivity::class.java, send(other)).create().get()
        assertTrue(activity.isFinishing)
        val started = shadowOf(app).nextStartedService
        assertNotNull(started)
        assertEquals(SaveService::class.java.name, started.component?.className)
        assertEquals(other, started.clipData!!.getItemAt(0).uri)
        assertTrue(started.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
        assertEquals(DestSpec.DOWNLOADS, started.getStringExtra("dest_mode"))
    }

    @Test fun dosyasizPaylasimdaServisBaslamaz() {
        Robolectric.buildActivity(ShareActivity::class.java, Intent(Intent.ACTION_SEND).setType("*/*")).create()
        assertNull(shadowOf(app).nextStartedService)
    }
}
