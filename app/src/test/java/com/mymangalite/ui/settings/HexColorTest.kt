package com.mymangalite.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Test unitario: se ejecuta en el PC, sin móvil, porque toHex y parseHex son Kotlin puro.
 * Clic derecho sobre la clase › Run 'HexColorTest'.
 */
class HexColorTest {

    @Test
    fun convierteAHexEnMayusculas() {
        assertEquals("#FF1744", toHex(255, 23, 68))
        assertEquals("#000000", toHex(0, 0, 0))
    }

    @Test
    fun leeConYSinAlmohadilla() {
        assertEquals(Triple(18, 171, 52), parseHex("#12AB34"))
        assertEquals(Triple(18, 171, 52), parseHex("12ab34"))
    }

    @Test
    fun ida_y_vuelta_da_el_mismo_color() {
        assertEquals(Triple(255, 23, 68), parseHex(toHex(255, 23, 68)))
    }

    @Test
    fun rechazaCodigosNoValidos() {
        assertNull(parseHex("#12AB3"))   // le falta un dígito: aún se está escribiendo
        assertNull(parseHex("#12AB3Z"))  // Z no es hexadecimal
        assertNull(parseHex(""))
    }
}
