package io.github.iwillcodesomething.kaydet.android

import android.app.AlertDialog
import android.app.Application
import android.app.DownloadManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import io.github.iwillcodesomething.kaydet.ClipboardSaveActivity
import io.github.iwillcodesomething.kaydet.MainActivity
import io.github.iwillcodesomething.kaydet.R
import io.github.iwillcodesomething.kaydet.SaveService
import io.github.iwillcodesomething.kaydet.SaveTileService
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
import org.robolectric.shadows.ShadowAlertDialog
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class QuickAccessTest {
    private val app: Application = RuntimeEnvironment.getApplication()
    private fun clipboard() = app.getSystemService(ClipboardManager::class.java)

    @Test fun kutucukPanoPenceresiniAcar() {
        val tile = Robolectric.buildService(SaveTileService::class.java).create().get()
        tile.onClick()
        val next = shadowOf(app).nextStartedActivity
        assertEquals(ClipboardSaveActivity::class.java.name, next.component?.className)
    }

    @Test fun panoMetniOnaylanincaKaydedilir() {
        clipboard().setPrimaryClip(ClipData.newPlainText("x", "alışveriş listesi\nsüt"))
        val c = Robolectric.buildActivity(ClipboardSaveActivity::class.java).setup()
        // Onaydan önce hiçbir şey kaydedilmez.
        c.get().onWindowFocusChanged(true)
        assertNull(shadowOf(app).nextStartedService)
        val dialog = ShadowAlertDialog.getLatestDialog() as AlertDialog
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        shadowOf(android.os.Looper.getMainLooper()).idle()
        val started = shadowOf(app).nextStartedService
        assertEquals(SaveService::class.java.name, started.component?.className)
        assertEquals("alışveriş listesi.txt", started.getStringExtra("text_name"))
        assertEquals("alışveriş listesi\nsüt", File(started.getStringExtra("text_path")!!).readText())
    }

    @Test fun vazgecilinceKaydedilmez() {
        clipboard().setPrimaryClip(ClipData.newPlainText("x", "gizli"))
        val c = Robolectric.buildActivity(ClipboardSaveActivity::class.java).setup()
        c.get().onWindowFocusChanged(true)
        (ShadowAlertDialog.getLatestDialog() as AlertDialog).getButton(AlertDialog.BUTTON_NEGATIVE).performClick()
        shadowOf(android.os.Looper.getMainLooper()).idle()
        assertNull(shadowOf(app).nextStartedService)
        assertTrue(c.get().isFinishing)
    }

    @Test fun odakYokkenPanoOkunmaz() {
        clipboard().setPrimaryClip(ClipData.newPlainText("x", "metin"))
        Robolectric.buildActivity(ClipboardSaveActivity::class.java).setup().get().onWindowFocusChanged(false)
        assertNull(ShadowAlertDialog.getLatestDialog())
    }

    @Test fun bosPanodaKapanir() {
        clipboard().clearPrimaryClip()
        val a = Robolectric.buildActivity(ClipboardSaveActivity::class.java).setup().get()
        a.onWindowFocusChanged(true)
        assertTrue(a.isFinishing)
        assertNull(shadowOf(app).nextStartedService)
    }

    @Test fun kisayolIndirilenleriAcar() {
        Robolectric.buildActivity(MainActivity::class.java, Intent(MainActivity.ACTION_OPEN_DOWNLOADS)).create()
        assertEquals(DownloadManager.ACTION_VIEW_DOWNLOADS, shadowOf(app).nextStartedActivity.action)
    }

    @Test @Config(qualifiers = "w900dp-h1400dp")
    fun tablettaIkiSutun() {
        val a = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        assertNotNull(a.findViewById(R.id.two_pane))
    }

    @Test @Config(qualifiers = "w411dp-h891dp")
    fun telefondaTekSutun() {
        val a = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        assertNull(a.findViewById(R.id.two_pane))
    }
}
