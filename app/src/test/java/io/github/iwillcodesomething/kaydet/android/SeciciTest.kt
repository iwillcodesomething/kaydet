package io.github.iwillcodesomething.kaydet.android

import android.app.Activity
import android.app.Application
import android.content.Intent
import io.github.iwillcodesomething.kaydet.AskActivity
import org.junit.Assert.assertFalse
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

/** "Her seferinde sor": kullanıcı seçiciyi iptal ederse hiçbir şey kaydedilmez, iz kalmaz. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SeciciTest {
    private val app: Application = RuntimeEnvironment.getApplication()

    @Test fun seciciIptalEdilinceKaydedilmezVeGeciciDosyaSilinir() {
        val tmp = File(app.cacheDir, "paylasilan-metin.txt").apply { writeText("merhaba") }
        val i = Intent(app, AskActivity::class.java)
            .putExtra(AskActivity.EXTRA_TEXT_PATH, tmp.path)
            .putExtra(AskActivity.EXTRA_TEXT_NAME, "not.txt")
        val a = Robolectric.buildActivity(AskActivity::class.java, i).setup().get()
        val picker = shadowOf(a).nextStartedActivityForResult
        assertTrue(picker.intent.action == Intent.ACTION_CREATE_DOCUMENT)
        shadowOf(a).receiveResult(picker.intent, Activity.RESULT_CANCELED, null)
        assertTrue(a.isFinishing)
        assertFalse(tmp.exists())
        assertNull(shadowOf(app).nextStartedService)
    }

    @Test fun seciciBosSonucDonerseDeKaydedilmez() {
        val tmp = File(app.cacheDir, "paylasilan-metin2.txt").apply { writeText("merhaba") }
        val i = Intent(app, AskActivity::class.java).putExtra(AskActivity.EXTRA_TEXT_PATH, tmp.path)
        val a = Robolectric.buildActivity(AskActivity::class.java, i).setup().get()
        val picker = shadowOf(a).nextStartedActivityForResult
        shadowOf(a).receiveResult(picker.intent, Activity.RESULT_OK, Intent()) // OK ama adres yok
        assertTrue(a.isFinishing)
        assertNull(shadowOf(app).nextStartedService)
    }
}
