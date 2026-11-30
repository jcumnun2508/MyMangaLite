package com.mymangalite.data.source

import org.junit.Assert.assertEquals
import org.junit.Test

/** Partes de LocalSource y PortadasArchivo que son Kotlin puro y se prueban sin emulador. */
class ArchivosTest {

    @Test
    fun lasPaginasDelCbzVanEnOrdenNatural() {
        val nombres = listOf("tomo/pag10.jpg", "tomo/pag2.jpg", "tomo/pag1.PNG", "leeme.txt", "__MACOSX/tomo/._pag1.jpg")

        assertEquals(listOf("tomo/pag1.PNG", "tomo/pag2.jpg", "tomo/pag10.jpg"), ArchivoZip.imagenesEnOrden(nombres))
    }

    @Test
    fun ordenNaturalIgnoraCerosALaIzquierdaYMayusculas() {
        val ordenados = listOf("Cap 010", "cap 9", "Cap 1").sortedWith(OrdenNatural)

        assertEquals(listOf("Cap 1", "cap 9", "Cap 010"), ordenados)
    }

    @Test
    fun resuelveLasRutasRelativasDelEpub() {
        assertEquals("OEBPS/img/portada 1.jpg", resolverRuta("OEBPS/texto", "../img/portada%201.jpg"))
        assertEquals("cover.jpg", resolverRuta("", "./cover.jpg"))
        assertEquals("OEBPS/a+b.png", resolverRuta("OEBPS", "a+b.png#frag"))
    }
}
