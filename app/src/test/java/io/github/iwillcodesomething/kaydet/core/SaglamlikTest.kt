package io.github.iwillcodesomething.kaydet.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 1.0.1: cihazsız hata avında bulunan hatalar için testler. */
class SaglamlikTest {
    private fun engine(dest: Destination, idx: DuplicateIndex? = null) =
        SaveEngine(dest, MimeTable::extFor, MimeTable::mimeFor, duplicates = idx)

    private fun bytes(s: String) = s.toByteArray(Charsets.UTF_8).size
    private fun hasLoneSurrogate(s: String) = s.indices.any { i ->
        val c = s[i]
        (Character.isHighSurrogate(c) && (i + 1 >= s.length || !Character.isLowSurrogate(s[i + 1]))) ||
            (Character.isLowSurrogate(c) && (i == 0 || !Character.isHighSurrogate(s[i - 1])))
    }

    // Hata 1: 200 karakter sınırı Türkçe/emoji adlarda 255 bayt dosya adı sınırını aşıyordu
    // ve kayıt "hedef klasöre yazılamadı" diye düşüyordu.
    @Test fun uzunTurkceAdBaytSinirinaSigar() {
        val name = FileNames.sanitize("ş".repeat(190) + ".pdf")!!
        assertTrue("${bytes(name)} bayt", bytes(name) <= FileNames.MAX_NAME_BYTES)
        assertTrue(name.endsWith(".pdf"))
    }

    @Test fun emojiOrtadanBolunmez() {
        val name = FileNames.sanitize("🎉".repeat(100) + ".jpg")!!
        assertTrue(bytes(name) <= FileNames.MAX_NAME_BYTES)
        assertFalse(hasLoneSurrogate(name))
        assertTrue(name.endsWith(".jpg"))
    }

    @Test fun sayacEklenseBile255BaytiAsmaz() {
        val dest = FakeDestination()
        val e = engine(dest)
        val long = "ğ".repeat(300) + ".mp4"
        e.saveAll(listOf(FakeSource(long, byteArrayOf(1))))
        val second = (e.saveAll(listOf(FakeSource(long, byteArrayOf(2)))).single() as SaveResult.Success).saved.name
        assertTrue(second.contains(" (1)"))
        assertTrue(bytes(second) <= 255)
    }

    @Test fun uzantisizUzunAdaMimedenUzantiEklenceSinirKorunur() {
        val r = engine(FakeDestination()).saveAll(listOf(FakeSource("ü".repeat(150), byteArrayOf(1), "application/pdf")))
        val n = (r.single() as SaveResult.Success).saved.name
        assertTrue(n.endsWith(".pdf"))
        assertTrue(bytes(n) <= FileNames.MAX_NAME_BYTES)
    }

    @Test fun yenidenAdlandirmadaDaSinir() {
        val n = Rename.newName("a.pdf", "ç".repeat(400))!!
        assertTrue(n.endsWith(".pdf") && bytes(n) <= FileNames.MAX_NAME_BYTES)
    }

    // Bağımsız denetim: MediaStore yazılırken dosyayı geçici olarak ".pending-<10 hane>-<ad>"
    // (silinirken ".trashed-...") adıyla tutar; bu ~20 bayt eder. Sayaçlı ad + bu önek de
    // 255 baytı aşmamalı, yoksa kayıt bazı cihazlarda "yazılamadı" diye düşer.
    @Test fun beklemeOnekiVeSayacla255BaytiAsmaz() {
        val prefix = ".pending-1767225600-"
        for (raw in listOf("ş".repeat(400) + ".pdf", "🎉".repeat(200) + ".jpg", "a".repeat(600), "ü".repeat(300))) {
            val name = FileNames.sanitize(raw)!!
            val worst = FileNames.withCounter(name, 9999)
            assertTrue("$raw -> ${bytes(prefix + worst)} bayt", bytes(prefix + worst) <= 255)
        }
    }

    @Test fun kisaAdlaraDokunulmaz() {
        assertEquals("Fatura Aralık 🎉.pdf", FileNames.sanitize("Fatura Aralık 🎉.pdf"))
    }

    // Hata 2: hedef klasör ad kontrolünde hata verince (klasör silinmiş, izin kalkmış)
    // hata yakalanmıyor, arka plan iş parçacığı uygulamayı çökertiyordu.
    @Test fun hedefKontroluHataVerinceDigerDosyalarSurer() {
        val dest = object : Destination by FakeDestination() {
            override fun exists(name: String): Boolean {
                if (name.startsWith("bozuk")) throw SecurityException("Permission Denial")
                return false
            }
        }
        val r = engine(dest).saveAll(listOf(FakeSource("bozuk.pdf", byteArrayOf(1)), FakeSource("iyi.pdf", byteArrayOf(2))))
        assertEquals(FailReason.CANNOT_WRITE, (r[0] as SaveResult.Failure).reason)
        assertEquals("iyi.pdf", (r[1] as SaveResult.Success).saved.name)
    }

    // Hata 3: yinelenen dizinine yazılamazsa (ör. depolama tam dolu) kaydedilmiş dosya
    // geri siliniyor ve kullanıcıya "kaydedilemedi" deniyordu.
    @Test fun dizinYazilamazsaKaydedilenDosyaSilinmez() {
        val dest = FakeDestination()
        val idx = object : DuplicateIndex {
            override fun find(size: Long, sha256: String): KnownFile? = null
            override fun record(file: KnownFile) = throw java.io.IOException("write failed: ENOSPC (No space left on device)")
        }
        val r = engine(dest, idx).saveAll(listOf(FakeSource("video.mp4", ByteArray(10))))
        assertTrue(r.single() is SaveResult.Success)
        assertEquals(0, dest.aborted)
        assertEquals(setOf("video.mp4"), dest.files.keys)
    }

    @Test fun dizinOkunamazsaYineleneDegilSayilir() {
        val idx = object : DuplicateIndex {
            override fun find(size: Long, sha256: String): KnownFile? = throw java.io.IOException("okunamadı")
            override fun record(file: KnownFile) {}
        }
        val r = SaveEngine(FakeDestination(), MimeTable::extFor, MimeTable::mimeFor, duplicates = idx, policy = DuplicatePolicy.SKIP)
            .saveAll(listOf(FakeSource("a.txt", byteArrayOf(1))))
        assertTrue(r.single() is SaveResult.Success)
    }
}
