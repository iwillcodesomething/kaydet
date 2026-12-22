package io.github.iwillcodesomething.kaydet.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SmartFoldersTest {
    @Test fun turler() {
        assertEquals(Category.IMAGES, SmartFolders.categoryFor("a.jpg", null))
        assertEquals(Category.VIDEOS, SmartFolders.categoryFor("a.mp4", "video/mp4"))
        assertEquals(Category.AUDIO, SmartFolders.categoryFor("kayit.opus", null))
        assertEquals(Category.DOCUMENTS, SmartFolders.categoryFor("fatura.pdf", null))
        assertEquals(Category.DOCUMENTS, SmartFolders.categoryFor("tablo.xlsx", null))
        assertEquals(Category.DOCUMENTS, SmartFolders.categoryFor("not.txt", "text/plain"))
        assertEquals(Category.ARCHIVES, SmartFolders.categoryFor("yedek.zip", null))
        assertEquals(Category.APPS, SmartFolders.categoryFor("oyun.apk", null))
        assertEquals(Category.OTHER, SmartFolders.categoryFor("rota.gpx", "application/octet-stream"))
        assertEquals(Category.OTHER, SmartFolders.categoryFor("uzantisiz", null))
    }

    @Test fun uygulamaAdiKlasorOlur() {
        assertEquals("WhatsApp", SmartFolders.appFolder("WhatsApp"))
        assertEquals("Samsung Internet", SmartFolders.appFolder("Samsung Internet"))
        assertEquals("com ornek uygulama", SmartFolders.appFolder("com.ornek.uygulama"))
        assertNull(SmartFolders.appFolder(null))
        assertNull(SmartFolders.appFolder("   "))
    }

    private fun engine(dest: Destination) = SaveEngine(dest, MimeTable::extFor, MimeTable::mimeFor)

    @Test fun tureGoreAyrilir_cakismaKlasorIcindeAranir() {
        val subs = mutableMapOf<String?, FakeDestination>()
        // IMAGES'te "rapor.pdf" yok ama DOCUMENTS'ta var: yalnız oradaki çakışma sayılmalı.
        subs["DOCUMENTS"] = FakeDestination(listOf("rapor.pdf"))
        val routed = RoutedDestination({ n, m -> SmartFolders.categoryFor(n, m).name }, MimeTable::mimeFor) { sub ->
            subs.getOrPut(sub) { FakeDestination() }
        }
        val r = engine(routed).saveAll(
            listOf(FakeSource("foto.jpg", byteArrayOf(1), "image/jpeg"), FakeSource("rapor.pdf", byteArrayOf(2), "application/pdf"))
        )
        val names = r.map { (it as SaveResult.Success).saved.name }
        assertEquals(listOf("foto.jpg", "rapor (1).pdf"), names)
        assertEquals(setOf("foto.jpg"), subs["IMAGES"]!!.files.keys)
        assertEquals(setOf("rapor.pdf", "rapor (1).pdf"), subs["DOCUMENTS"]!!.files.keys)
    }

    @Test fun konumAltKlasoruGosterir() {
        val routed = RoutedDestination({ _, _ -> "Resimler" }, MimeTable::mimeFor) { sub ->
            object : Destination by FakeDestination() {
                override fun describe(savedName: String) = "Kaydet/${sub ?: ""}/$savedName"
            }
        }
        val r = engine(routed).saveAll(listOf(FakeSource("a.png", byteArrayOf(1)))).single() as SaveResult.Success
        assertEquals("Kaydet/Resimler/a.png", routed.describe(r.saved.name))
    }
}
