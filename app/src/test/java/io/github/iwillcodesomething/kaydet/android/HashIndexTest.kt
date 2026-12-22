package io.github.iwillcodesomething.kaydet.android

import android.app.Application
import io.github.iwillcodesomething.kaydet.HashIndex
import io.github.iwillcodesomething.kaydet.core.KnownFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HashIndexTest {
    private val app: Application = RuntimeEnvironment.getApplication()

    @Test fun duranDosyaBulunur_guncelAdla() {
        Robolectric.buildContentProvider(FakeShareProvider::class.java).create("com.ornek.paylas")
        val idx = HashIndex(app)
        idx.record(KnownFile(10, "abc", "eski.pdf", "content://com.ornek.paylas/belge", "İndirilenler/Kaydet/eski.pdf"))
        val m = idx.find(10, "abc")!!
        assertEquals("Fatura Aralık.pdf", m.name) // sağlayıcının bildirdiği güncel ad
    }

    @Test fun silinmisDosyaEslesmeSayilmazVeDizindenCikar() {
        val idx = HashIndex(app)
        idx.record(KnownFile(10, "abc", "a.pdf", "content://yok.boyle.bir.saglayici/1", "K/a.pdf"))
        assertNull(idx.find(10, "abc"))
        assertNull(idx.find(10, "abc"))
    }

    @Test fun farkliOzetBulunmaz() {
        Robolectric.buildContentProvider(FakeShareProvider::class.java).create("com.ornek.paylas")
        val idx = HashIndex(app)
        idx.record(KnownFile(10, "abc", "a.pdf", "content://com.ornek.paylas/belge", "K/a.pdf"))
        assertNull(idx.find(10, "xyz"))
        assertNull(idx.find(11, "abc"))
    }
}
