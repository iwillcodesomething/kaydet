package io.github.iwillcodesomething.kaydet.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class TextShareTest {
    private val now = Date(1_797_000_000_000L)

    @Test fun konuVarsaKonuKullanilir() =
        assertEquals("Toplantı notları.txt", TextShare.fileName("Toplantı notları", "uzun metin", now))

    @Test fun konuYoksaIlkSatir() =
        assertEquals("Alışveriş listesi.txt", TextShare.fileName(null, "\n  Alışveriş listesi\nsüt\nekmek", now))

    @Test fun baglantidaSemaAtilir() =
        assertEquals("example.com yol sayfa.txt", TextShare.fileName(null, "https://example.com/yol/sayfa", now))

    @Test fun uzunMetinKisaltilir() {
        val n = TextShare.fileName(null, "a".repeat(300), now)
        assertTrue(n, n.length <= 54 && n.endsWith(".txt"))
    }

    @Test fun noktaylaBitenAdBozulmaz() =
        assertEquals("Dr. Ali.txt", TextShare.fileName(null, "Dr. Ali.", now))

    @Test fun bosMetinYedekAd() {
        val n = TextShare.fileName("  ", "  ", now)
        assertTrue(n, n.matches(Regex("metin_\\d{8}_\\d{6}\\.txt")))
    }

    @Test fun metinKaydi_motordanGecer() {
        val dest = FakeDestination()
        val name = TextShare.fileName(null, "merhaba dünya", now)
        val r = SaveEngine(dest, MimeTable::extFor, MimeTable::mimeFor, now = { now })
            .saveAll(listOf(FakeSource(name, "merhaba dünya".toByteArray(), "text/plain")))
        val s = r.single() as SaveResult.Success
        assertEquals("merhaba dünya.txt", s.saved.name)
        assertEquals("text/plain", s.mime)
        assertEquals("merhaba dünya", String(dest.files["merhaba dünya.txt"]!!))
    }
}

class RecentCodecTest {
    private fun e(n: String, t: Long = 1, kind: String = "ms") = RecentEntry(n, "content://x/$n", "application/pdf", "İndirilenler/Kaydet/$n", t, kind)

    @Test fun gidipDonus_ozelKarakterler() {
        val list = listOf(e("a\tb.pdf"), e("satır\natlamalı.txt"), e("ters\\bölü.pdf"))
        assertEquals(list, RecentCodec.decode(RecentCodec.encode(list)))
    }

    @Test fun bozukSatirAtlanir() =
        assertEquals(1, RecentCodec.decode("eksik\talan\n" + RecentCodec.encode(listOf(e("x.pdf")))).size)

    @Test fun yeniKayitlarBasaGelir_sinirAsilincaAtilir() {
        val old = (1..30).map { e("eski$it.pdf") }
        val (kept, dropped) = RecentCodec.add(old, listOf(e("y1.pdf"), e("y2.pdf")), max = 30)
        assertEquals(30, kept.size)
        assertEquals("y2.pdf", kept[0].name)
        assertEquals("y1.pdf", kept[1].name)
        assertEquals(listOf("eski29.pdf", "eski30.pdf"), dropped.map { it.name })
    }

    @Test fun ayniUriTekrarlanmaz() {
        val (kept, _) = RecentCodec.add(listOf(e("a.pdf"), e("b.pdf")), listOf(e("a.pdf", t = 5)))
        assertEquals(listOf("a.pdf", "b.pdf"), kept.map { it.name })
        assertEquals(5, kept[0].time)
    }
}
