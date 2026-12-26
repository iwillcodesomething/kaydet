package io.github.iwillcodesomething.kaydet.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FileNamesTest {
    @Test fun yasakKarakterlerTemizlenir() = assertEquals("a_b_c.pdf", FileNames.sanitize("a:b*c.pdf"))
    @Test fun bosAdNull() = assertNull(FileNames.sanitize("   "))
    @Test fun noktaIleBaslayanGizliDosyaOlmaz() = assertEquals("profile", FileNames.sanitize(".profile"))
    @Test fun sayac() = assertEquals("foto (1).jpg", FileNames.withCounter("foto.jpg", 1))
    @Test fun uzantisizSayac() = assertEquals("not (2)", FileNames.withCounter("not", 2))
    @Test fun cokNoktaliAd() = assertEquals("arsiv.tar (1).gz", FileNames.withCounter("arsiv.tar.gz", 1))
    @Test fun bosluklu_sahteUzanti() = assertEquals("Dr. Ali notları" to null, FileNames.split("Dr. Ali notları"))
    @Test fun uzunAdKisaltilirUzantiKalir() {
        val s = FileNames.sanitize("a".repeat(500) + ".pdf")!!
        assertEquals(FileNames.MAX_NAME_BYTES, s.length) // ASCII: 1 karakter = 1 bayt
        assertEquals("pdf", FileNames.extensionOf(s))
    }
    @Test fun mevcutUzantiyaDokunulmaz() =
        assertEquals("x.heic", FileNames.ensureExtension("x.heic", "image/jpeg", MimeTable::extFor))
}
