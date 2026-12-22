package io.github.iwillcodesomething.kaydet.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

class DuplicatesTest {
    private fun engine(dest: Destination, index: DuplicateIndex, policy: DuplicatePolicy) =
        SaveEngine(dest, MimeTable::extFor, MimeTable::mimeFor, duplicates = index, policy = policy)

    private val pdf = "aynı içerik".toByteArray()

    @Test fun kaydetKurali_eskiDavranis() {
        val dest = FakeDestination(); val idx = MemoryDuplicateIndex()
        val e = engine(dest, idx, DuplicatePolicy.SAVE)
        e.saveAll(listOf(FakeSource("a.pdf", pdf)))
        val r = e.saveAll(listOf(FakeSource("a.pdf", pdf))).single() as SaveResult.Success
        assertEquals("a (1).pdf", r.saved.name)
        assertNull(r.duplicateOf)
    }

    @Test fun atlaKurali_kaydetmez_yarimDosyaKalmaz() {
        val dest = FakeDestination(); val idx = MemoryDuplicateIndex()
        val e = engine(dest, idx, DuplicatePolicy.SKIP)
        e.saveAll(listOf(FakeSource("a.pdf", pdf)))
        val r = e.saveAll(listOf(FakeSource("başka ad.pdf", pdf))).single() as SaveResult.Skipped
        assertEquals("a.pdf", r.existing.name)
        assertEquals(setOf("a.pdf"), dest.files.keys)
        assertEquals(1, dest.aborted)
    }

    @Test fun sorKurali_kaydederVeOncekiniBildirir() {
        val dest = FakeDestination(); val idx = MemoryDuplicateIndex()
        val e = engine(dest, idx, DuplicatePolicy.ASK)
        e.saveAll(listOf(FakeSource("a.pdf", pdf)))
        val r = e.saveAll(listOf(FakeSource("a.pdf", pdf))).single() as SaveResult.Success
        assertEquals("a (1).pdf", r.saved.name)
        assertEquals("a.pdf", r.duplicateOf!!.name)
    }

    @Test fun ayniBoyutFarkliIcerikYinelenenSayilmaz() {
        val dest = FakeDestination(); val idx = MemoryDuplicateIndex()
        val e = engine(dest, idx, DuplicatePolicy.SKIP)
        e.saveAll(listOf(FakeSource("a.bin", byteArrayOf(1, 2, 3))))
        val r = e.saveAll(listOf(FakeSource("b.bin", byteArrayOf(3, 2, 1)))).single()
        assertTrue(r is SaveResult.Success)
    }

    @Test fun ayniTopluPaylasimdakiIkizYakalanir() {
        val dest = FakeDestination(); val idx = MemoryDuplicateIndex()
        val r = engine(dest, idx, DuplicatePolicy.SKIP).saveAll(listOf(FakeSource("x.jpg", pdf), FakeSource("y.jpg", pdf)))
        assertTrue(r[0] is SaveResult.Success)
        assertTrue(r[1] is SaveResult.Skipped)
    }

    @Test fun ozetDogru() {
        val idx = MemoryDuplicateIndex()
        engine(FakeDestination(), idx, DuplicatePolicy.SAVE).saveAll(listOf(FakeSource("bos.txt", ByteArray(0))))
        // Boş içeriğin bilinen SHA-256 değeri.
        assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855", idx.files.single().sha256)
    }

    @Test fun dizinKodlamaVeSinir() {
        val files = (1..5).map { KnownFile(it.toLong(), "h$it", "f$it", "content://x/$it", "K/f$it") }
        assertEquals(files, DuplicateCodec.decode(DuplicateCodec.encode(files)))
        var list = emptyList<KnownFile>()
        files.forEach { list = DuplicateCodec.add(list, it, max = 3) }
        assertEquals(listOf("f5", "f4", "f3"), list.map { it.name })
        list = DuplicateCodec.add(list, files[3].copy(name = "yeni"), max = 3)
        assertEquals(listOf("yeni", "f5", "f3"), list.map { it.name })
    }

    /**
     * Ölçüm: 500 MB'ı özetli ve özetsiz kopyalamanın süre farkı. Yalnızca KAYDET_BENCH=1 ile çalışır.
     * Sonuç test raporunun çıktısında görünür.
     */
    @Test fun olcum500Mb() {
        assumeTrue(System.getProperty("kaydet.bench") != null)
        val size = 500L * 1024 * 1024
        fun run(index: DuplicateIndex?): Long {
            val t = System.nanoTime()
            SaveEngine(CountingDestination(), MimeTable::extFor, MimeTable::mimeFor, duplicates = index).saveAll(listOf(BigSource(size)))
            return (System.nanoTime() - t) / 1_000_000
        }
        run(null); run(MemoryDuplicateIndex()) // ısınma
        val without = (1..3).map { run(null) }.min()
        val with = (1..3).map { run(MemoryDuplicateIndex()) }.min()
        println("OLCUM 500MB: ozetsiz=${without}ms ozetli=${with}ms ek=${with - without}ms")
    }
}
