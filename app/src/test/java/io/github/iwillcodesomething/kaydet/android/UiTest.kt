package io.github.iwillcodesomething.kaydet.android

import android.app.Application
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import io.github.iwillcodesomething.kaydet.MainActivity
import io.github.iwillcodesomething.kaydet.R
import io.github.iwillcodesomething.kaydet.Settings
import io.github.iwillcodesomething.kaydet.core.RecentEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UiTest {
    private val app: Application = RuntimeEnvironment.getApplication()

    private fun all(v: View): List<View> = if (v is ViewGroup) listOf(v) + (0 until v.childCount).flatMap { all(v.getChildAt(it)) } else listOf(v)

    @Test fun ingilizceMetinlerVeCogul() {
        assertEquals("Saved", app.getString(R.string.saved_one))
        assertEquals("1 file saved", app.resources.getQuantityString(R.plurals.saved_many, 1, 1))
        assertEquals("3 files saved", app.resources.getQuantityString(R.plurals.saved_many, 3, 3))
        assertEquals("Images", app.getString(R.string.cat_images))
    }

    @Test @Config(qualifiers = "tr")
    fun turkceMetinler() {
        assertEquals("Kaydedildi", app.getString(R.string.saved_one))
        assertEquals("3 dosya kaydedildi", app.resources.getQuantityString(R.plurals.saved_many, 3, 3))
        assertEquals("Resimler", app.getString(R.string.cat_images))
        assertEquals("İndirilenler/", app.getString(R.string.downloads_root))
    }

    @Test fun basliklarErisilebilirlikBasligi() {
        val a = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        val headings = all(a.window.decorView).filterIsInstance<TextView>().filter { it.isAccessibilityHeading }
        assertTrue("en az 5 başlık", headings.size >= 5)
        assertTrue(headings.any { it.text == app.getString(R.string.recent_title) })
    }

    @Test fun dugmeler48dp() {
        val a = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        val minPx = (48 * a.resources.displayMetrics.density).toInt()
        all(a.window.decorView).filterIsInstance<Button>().forEach {
            assertTrue("${it.text} en az 48 dp", it.minHeight >= minPx)
        }
    }

    @Test fun sonKaydedilenSatiriTalkBackIcinAciklamali() {
        Settings(app).addRecent(listOf(RecentEntry("fatura.pdf", "content://media/1", "application/pdf", "Downloads/Kaydet/fatura.pdf", System.currentTimeMillis(), "ms")))
        val a = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        val row = all(a.window.decorView).firstOrNull { it.contentDescription?.startsWith("fatura.pdf") == true }
        assertNotNull(row)
        assertTrue(row!!.isClickable && row.isFocusable)
    }

    @Test fun buyukYazidaAcilir() {
        RuntimeEnvironment.setFontScale(2.0f)
        val a = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        assertTrue(all(a.window.decorView).size > 10)
    }
}
