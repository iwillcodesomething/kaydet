package io.github.iwillcodesomething.kaydet.android

import android.app.Application
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Intent
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.provider.OpenableColumns
import io.github.iwillcodesomething.kaydet.SaveService
import io.github.iwillcodesomething.kaydet.ShareActivity
import io.github.iwillcodesomething.kaydet.Shares
import io.github.iwillcodesomething.kaydet.StartActivity
import io.github.iwillcodesomething.kaydet.UriSource
import org.junit.After
import org.junit.Assert.assertEquals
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

/** SIZE sütununu tanımayınca sorgunun tamamını reddeden sağlayıcı (bazı dosya yöneticileri böyle). */
class PickyProvider : ContentProvider() {
    override fun onCreate() = true
    override fun query(uri: Uri, p: Array<out String>?, s: String?, a: Array<out String>?, o: String?): Cursor {
        if (p != null && OpenableColumns.SIZE in p) throw IllegalArgumentException("Invalid column _size")
        val c = MatrixCursor(arrayOf(OpenableColumns.DISPLAY_NAME))
        c.addRow(arrayOf<Any?>("ses kaydı.m4a"))
        return c
    }
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, s: String?, a: Array<out String>?) = 0
    override fun update(uri: Uri, v: ContentValues?, s: String?, a: Array<out String>?) = 0
}

/** Boyutu 0 bildiren sağlayıcı (bulutta duran fotoğraflarda görülür). */
class ZeroSizeProvider : ContentProvider() {
    override fun onCreate() = true
    override fun query(uri: Uri, p: Array<out String>?, s: String?, a: Array<out String>?, o: String?): Cursor =
        MatrixCursor(arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE)).apply { addRow(arrayOf<Any?>("PXL_1.jpg", 0L)) }
    override fun getType(uri: Uri) = "image/*"
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, s: String?, a: Array<out String>?) = 0
    override fun update(uri: Uri, v: ContentValues?, s: String?, a: Array<out String>?) = 0
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SahaTest {
    private val app: Application = RuntimeEnvironment.getApplication()
    private val other = Uri.parse("content://com.whatsapp.provider.media/item/7")
    private val defaultLauncher = SaveService.launcher

    @After fun restore() { SaveService.launcher = defaultLauncher }

    @Test fun sizeSutunuReddedilinceAdYineOkunur() {
        Robolectric.buildContentProvider(PickyProvider::class.java).create("com.ornek.secici")
        val info = UriSource(app.contentResolver, Uri.parse("content://com.ornek.secici/1"), "audio/mp4").info()
        assertEquals("ses kaydı.m4a", info.displayName)
        assertNull(info.size)
        assertEquals("audio/mp4", info.mime)
    }

    @Test fun sifirBoyutBilinmiyorSayilir() {
        Robolectric.buildContentProvider(ZeroSizeProvider::class.java).create("com.ornek.bulut")
        val info = UriSource(app.contentResolver, Uri.parse("content://com.ornek.bulut/1"), null).info()
        assertEquals("PXL_1.jpg", info.displayName)
        assertNull(info.size)
    }

    @Test fun metinOlarakGelenStreamKabulEdilir() {
        val i = Intent(Intent.ACTION_SEND).setType("*/*").putExtra(Intent.EXTRA_STREAM, other.toString())
        assertEquals(listOf(other), Shares.uris(i, app.packageName))
    }

    @Test fun servisReddedilirseGorunurAktiviteyleDenenir() {
        SaveService.launcher = { _, _ -> throw IllegalStateException("ForegroundServiceStartNotAllowed") }
        val send = Intent(Intent.ACTION_SEND).setType("application/pdf").putExtra(Intent.EXTRA_STREAM, other)
        Robolectric.buildActivity(ShareActivity::class.java, send).create()
        assertNull(shadowOf(app).nextStartedService)
        val next = shadowOf(app).nextStartedActivity
        assertNotNull(next)
        assertEquals(StartActivity::class.java.name, next.component?.className)
        assertEquals(other, next.clipData!!.getItemAt(0).uri)
        assertTrue(next.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
    }

    @Test fun yedekAktiviteServisiBaslatir() {
        val i = SaveService.buildIntent(app, listOf(other), "application/pdf",
            io.github.iwillcodesomething.kaydet.DestSpec.Downloads, null)
            .setClass(app, StartActivity::class.java).setAction(null)
        val c = Robolectric.buildActivity(StartActivity::class.java, i).setup()
        assertTrue(c.get().isFinishing)
        val started = shadowOf(app).nextStartedService
        assertEquals(SaveService::class.java.name, started.component?.className)
        assertEquals(SaveService.ACTION_SAVE, started.action)
        assertEquals(other, started.clipData!!.getItemAt(0).uri)
    }
}
