package com.mymangalite.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FormatoTest {
    @Test
    fun reconoceLasExtensionesSinMirarMayusculas() {
        assertEquals(Formato.PDF, Formato.deNombre("Libro.PDF"))
        assertEquals(Formato.CBZ, Formato.deNombre("Tomo 1.cbz"))
        assertEquals(Formato.CBZ, Formato.deNombre("Tomo 2.zip"))
        assertEquals(Formato.EPUB, Formato.deNombre("novela.v2.epub"))
    }

    @Test
    fun devuelveNullSiNoLoSabeAbrir() {
        assertNull(Formato.deNombre("foto.jpg"))
        assertNull(Formato.deNombre("sin_extension"))
    }
}
