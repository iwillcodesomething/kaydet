package io.github.iwillcodesomething.kaydet.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.InputStream

/** 1.0.1 bağımsız denetim: istenen durumların her CI koşusunda sınanması. */
class KapsamTest {
    private fun engine(dest: Destination) = SaveEngine(dest, MimeTable::extFor, MimeTable::mimeFor)

    /** Boyutu bildirilmeyen, 2 GB'tan büyük akış: bellek dolmadan, bayt kaybı olmadan kopyalanır. */
    @Test fun ikiGbUstuBoyutsuzAkisTamKopyalanir() {
        val size = 2L * 1024 * 1024 * 1024 + 12345 // Int sınırının üstü
        val big = BigSource(size)
        val sizeless = object : SourceFile {
            override fun info() = SourceInfo("buyuk-video.mp4", null, "video/mp4")
            override fun open(): InputStream = big.open()
        }
        val dest = CountingDestination()
        val r = engine(dest).saveAll(listOf(sizeless)).single() as SaveResult.Success
        assertEquals(size, dest.bytes)
        assertEquals(size, r.bytes)
    }

    /** Tek paylaşımda farklı türler, adsız öğeler ve okunamayan bir öğe bir arada. */
    @Test fun karisikCokluPaylasim() {
        val dest = FakeDestination()
        val r = engine(dest).saveAll(
            listOf(
                FakeSource("rapor.pdf", byteArrayOf(1), "application/pdf"),
                FakeSource(null, byteArrayOf(2), "image/jpeg"),
                FakeSource(null, byteArrayOf(3), "image/jpeg"),
                FakeSource("not", byteArrayOf(4), "text/plain"),
                FakeSource("gizli.docx", byteArrayOf(), openError = SecurityException("Permission Denial")),
                FakeSource("rapor.pdf", byteArrayOf(5), "application/pdf"),
            ),
        )
        assertEquals(5, r.count { it is SaveResult.Success })
        assertTrue(r[4] is SaveResult.Failure)
        val names = r.filterIsInstance<SaveResult.Success>().map { it.saved.name }
        assertEquals(names.size, names.toSet().size) // hiçbiri ötekinin üstüne yazılmaz
        assertEquals("rapor.pdf", names[0])
        assertTrue(names[1].endsWith(".jpg") && names[2].endsWith(".jpg"))
        assertEquals("not.txt", names[3])
        assertEquals("rapor (1).pdf", names[4])
    }
}
