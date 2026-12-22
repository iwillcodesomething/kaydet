package io.github.iwillcodesomething.kaydet.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RenameTest {
    @Test fun uzantisizGiristeEskiUzantiKalir() = assertEquals("Aralık faturası.pdf", Rename.newName("IMG_1.pdf", "Aralık faturası"))
    @Test fun uzantiYazilirsaO() = assertEquals("not.txt", Rename.newName("a.md", "not.txt"))
    @Test fun bosGirisGecersiz() = assertNull(Rename.newName("a.pdf", "   "))
    @Test fun yasakKarakterTemizlenir() = assertEquals("a_b.pdf", Rename.newName("x.pdf", "a:b"))
    @Test fun eskiUzantisizsaOlduguGibi() = assertEquals("yeni", Rename.newName("eski", "yeni"))
    @Test fun buyukHarfUzantiKorunur() = assertEquals("tatil.JPG", Rename.newName("IMG.JPG", "tatil"))
}
