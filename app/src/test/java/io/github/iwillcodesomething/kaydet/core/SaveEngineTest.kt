package io.github.iwillcodesomething.kaydet.core

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.FileNotFoundException
import java.util.Date

class SaveEngineTest {

    private val fixedTime = Date(1_797_000_000_000L) // sabit saat: testler tekrarlanabilir olsun

    private fun engine(dest: Destination) =
        SaveEngine(dest, MimeTable::extFor, MimeTable::mimeFor, now = { fixedTime }, bufferSize = 64 * 1024)

    private fun names(results: List<SaveResult>) =
        results.map { (it as SaveResult.Success).saved.name }

    @Test
    fun tekDosya_adVeIcerikKorunur() {
        val dest = FakeDestination()
        val data = "merhaba".toByteArray()
        val r = engine(dest).saveAll(listOf(FakeSource("Fatura Aralık.pdf", data, "application/pdf")))
        assertEquals(listOf("Fatura Aralık.pdf"), names(r))
        assertArrayEquals(data, dest.files["Fatura Aralık.pdf"])
        assertEquals("application/pdf", dest.mimes["Fatura Aralık.pdf"])
    }

    @Test
    fun cokluDosya_hepsiKaydedilir() {
        val dest = FakeDestination()
        val r = engine(dest).saveAll(
            listOf(
                FakeSource("a.jpg", byteArrayOf(1), "image/jpeg"),
                FakeSource("b.png", byteArrayOf(2), "image/png"),
                FakeSource("c.mp4", byteArrayOf(3), "video/mp4"),
            )
        )
        assertEquals(listOf("a.jpg", "b.png", "c.mp4"), names(r))
        assertEquals(3, dest.files.size)
    }

    @Test
    fun adsizUri_mimedenUzantiAlir() {
        val dest = FakeDestination()
        val r = engine(dest).saveAll(
            listOf(FakeSource(null, byteArrayOf(1), "image/jpeg"), FakeSource(null, byteArrayOf(2), "application/pdf"))
        )
        val n = names(r)
        assertTrue(n[0], n[0].matches(Regex("kaydet_\\d{8}_\\d{6}\\.jpg")))
        assertTrue(n[1], n[1].matches(Regex("kaydet_\\d{8}_\\d{6}_2\\.pdf")))
    }

    @Test
    fun adsizVeMimesiz_uzantisizKaydedilir() {
        val r = engine(FakeDestination()).saveAll(listOf(FakeSource(null, byteArrayOf(1), null)))
        val n = names(r).single()
        assertTrue(n, n.matches(Regex("kaydet_\\d{8}_\\d{6}")))
    }

    @Test
    fun uzantisizAd_mimedenUzantiEklenir() {
        val r = engine(FakeDestination()).saveAll(listOf(FakeSource("Sözleşme", byteArrayOf(1), "application/pdf")))
        assertEquals(listOf("Sözleşme.pdf"), names(r))
    }

    @Test
    fun ayniAd_sayacEklenir() {
        val dest = FakeDestination(preExisting = listOf("rapor.pdf", "rapor (1).pdf"))
        val r = engine(dest).saveAll(
            listOf(FakeSource("rapor.pdf", byteArrayOf(1)), FakeSource("rapor.pdf", byteArrayOf(2)))
        )
        assertEquals(listOf("rapor (2).pdf", "rapor (3).pdf"), names(r))
    }

    @Test
    fun buyukDosya_tamKopyalanir_ilerlemeBildirilir() {
        val size = 300L * 1024 * 1024 // 300 MB, belleğe alınmadan akıtılır
        val dest = CountingDestination()
        var lastProgress: Progress? = null
        var calls = 0
        val r = engine(dest).saveAll(listOf(BigSource(size)), onProgress = { lastProgress = it; calls++ })
        val s = r.single() as SaveResult.Success
        assertEquals(size, s.bytes)
        assertEquals(size, dest.bytes)
        assertEquals(size, lastProgress!!.copied)
        assertEquals(size, lastProgress!!.total)
        assertTrue(calls > 100)
    }

    @Test
    fun iptal_yarimDosyaSilinir() {
        val dest = FakeDestination()
        var n = 0
        val r = engine(dest).saveAll(
            listOf(FakeSource("x.bin", ByteArray(1_000_000))),
            isCancelled = { n++ > 3 },
        )
        val f = r.single() as SaveResult.Failure
        assertEquals(FailReason.CANCELLED, f.reason)
        assertEquals(1, dest.aborted)
        assertTrue(dest.files.isEmpty())
    }

    @Test
    fun okumaIzniYok_nedeniSoylenir() {
        val r = engine(FakeDestination()).saveAll(
            listOf(FakeSource("gizli.pdf", byteArrayOf(), openError = SecurityException("Permission Denial")))
        )
        assertEquals(FailReason.NO_ACCESS, (r.single() as SaveResult.Failure).reason)
    }

    @Test
    fun dosyaYok_nedeniSoylenir() {
        val r = engine(FakeDestination()).saveAll(
            listOf(FakeSource("yok.pdf", byteArrayOf(), openError = FileNotFoundException()))
        )
        assertEquals(FailReason.NOT_FOUND, (r.single() as SaveResult.Failure).reason)
    }

    @Test
    fun yerKalmadi_yarimDosyaSilinir_digerleriDevam() {
        val dest = FakeDestination().apply { failWriteAfter = 10 }
        val r = engine(dest).saveAll(
            listOf(FakeSource("buyuk.zip", ByteArray(100)), FakeSource("kucuk.txt", ByteArray(5)))
        )
        assertEquals(FailReason.NO_SPACE, (r[0] as SaveResult.Failure).reason)
        assertEquals(1, dest.aborted)
        assertEquals("kucuk.txt", (r[1] as SaveResult.Success).saved.name)
    }

    @Test
    fun yolIcerenAd_sadeceSonParcaKullanilir() {
        val r = engine(FakeDestination()).saveAll(listOf(FakeSource("../../etc/passwd", byteArrayOf(1))))
        assertEquals(listOf("passwd"), names(r))
    }

    @Test
    fun bilinmeyenUzanti_adBozulmaz_mimeOctetStream() {
        val dest = FakeDestination()
        engine(dest).saveAll(listOf(FakeSource("rota.gpx", byteArrayOf(1), "image/jpeg")))
        assertEquals("application/octet-stream", dest.mimes["rota.gpx"])
    }
}

class SahaEngineTest {
    private val now = java.util.Date(1_797_000_000_000L)
    private fun engine(dest: Destination) = SaveEngine(dest, MimeTable::extFor, MimeTable::mimeFor, now = { now })

    /** Sağlayıcı boyutu yanlış (küçük) bildirse de dosyanın tamamı kopyalanır. */
    @Test fun yanlisBoyutTamKopyayiEngellemez() {
        val dest = FakeDestination()
        val data = ByteArray(5000) { 1 }
        val src = object : SourceFile {
            override fun info() = SourceInfo("video.mp4", 100, "video/mp4")
            override fun open() = data.inputStream()
        }
        val r = engine(dest).saveAll(listOf(src)).single() as SaveResult.Success
        org.junit.Assert.assertEquals(5000L, r.bytes)
    }

    // Google Fotoğraflar joker resim türü gönderebilir: joker türden uzantı uydurulmaz.
    @Test fun jokerMimedenUzantiEklenmez() {
        val r = engine(FakeDestination()).saveAll(listOf(FakeSource("PXL_20261220", byteArrayOf(1), "image/*")))
        org.junit.Assert.assertEquals("PXL_20261220", (r.single() as SaveResult.Success).saved.name)
    }

    // WhatsApp tür olarak "her şey" (joker) gönderse de ad ve uzantı korunur.
    @Test fun whatsappAdiKorunur() {
        val dest = FakeDestination()
        val r = engine(dest).saveAll(listOf(FakeSource("IMG-20261220-WA0001.jpg", byteArrayOf(1), "*/*")))
        org.junit.Assert.assertEquals("IMG-20261220-WA0001.jpg", (r.single() as SaveResult.Success).saved.name)
        org.junit.Assert.assertEquals("image/jpeg", dest.mimes["IMG-20261220-WA0001.jpg"])
    }

    /** Okuma sırasında akış koparsa (ör. bulut dosyası indirilemedi) yarım dosya silinir. */
    @Test fun okumaYaridaKoparsaYarimDosyaSilinir() {
        val dest = FakeDestination()
        val src = object : SourceFile {
            override fun info() = SourceInfo("bulut.mp4", null, "video/mp4")
            override fun open() = object : java.io.InputStream() {
                var n = 0
                override fun read(): Int = throw java.io.IOException("bağlantı koptu")
                override fun read(b: ByteArray, off: Int, len: Int): Int {
                    if (n++ > 2) throw java.io.IOException("bağlantı koptu")
                    return len
                }
            }
        }
        val f = engine(dest).saveAll(listOf(src)).single() as SaveResult.Failure
        org.junit.Assert.assertEquals(FailReason.READ_ERROR, f.reason)
        org.junit.Assert.assertEquals(1, dest.aborted)
    }
}
