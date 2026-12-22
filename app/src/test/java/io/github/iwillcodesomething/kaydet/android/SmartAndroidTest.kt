package io.github.iwillcodesomething.kaydet.android

import android.app.Application
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.net.Uri
import io.github.iwillcodesomething.kaydet.DownloadsDestination
import io.github.iwillcodesomething.kaydet.SaveService
import io.github.iwillcodesomething.kaydet.Settings
import io.github.iwillcodesomething.kaydet.ShareActivity
import io.github.iwillcodesomething.kaydet.Shares
import io.github.iwillcodesomething.kaydet.core.SmartMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SmartAndroidTest {
    private val app: Application = RuntimeEnvironment.getApplication()
    private val other = Uri.parse("content://com.whatsapp.provider.media/item/7")

    private fun install(pkg: String, label: String) {
        val ai = ApplicationInfo().apply { packageName = pkg; nonLocalizedLabel = label }
        shadowOf(app.packageManager).installPackage(PackageInfo().apply { packageName = pkg; applicationInfo = ai })
    }

    private fun share() = Intent(Intent.ACTION_SEND).setType("application/pdf").putExtra(Intent.EXTRA_STREAM, other)

    @Test fun kapaliykenServiseAkilliBilgiGitmez() {
        assertEquals(SmartMode.OFF, Settings(app).smartMode)
        Robolectric.buildActivity(ShareActivity::class.java, share()).create()
        val started = shadowOf(app).nextStartedService
        assertFalse(started.hasExtra(SaveService.EXTRA_SMART))
        assertFalse(started.hasExtra(SaveService.EXTRA_SOURCE_APP))
    }

    @Test fun tureGoreAcikkenModGider() {
        Settings(app).smartMode = SmartMode.BY_TYPE
        Robolectric.buildActivity(ShareActivity::class.java, share()).create()
        val started = shadowOf(app).nextStartedService
        assertEquals("BY_TYPE", started.getStringExtra(SaveService.EXTRA_SMART))
    }

    @Test fun paylasanUygulamaReferrerdanBulunur() {
        install("com.whatsapp", "WhatsApp")
        assertEquals("WhatsApp", Shares.sourceAppLabel(app, Uri.parse("android-app://com.whatsapp"), emptyList()))
    }

    @Test fun paylasimMenusuReferrerSayilmaz() {
        install("com.android.intentresolver", "Paylaş")
        assertNull(Shares.sourceAppLabel(app, Uri.parse("android-app://com.android.intentresolver"), emptyList()))
    }

    @Test fun indirilenlerAltKlasorYolu() {
        val d = DownloadsDestination(app.contentResolver).sub("Resimler")
        assertEquals("İndirilenler/Kaydet/Resimler/a.jpg", d.describe("a.jpg"))
        assertEquals("İndirilenler/Kaydet/a.jpg", DownloadsDestination(app.contentResolver).sub(null).describe("a.jpg"))
    }
}
