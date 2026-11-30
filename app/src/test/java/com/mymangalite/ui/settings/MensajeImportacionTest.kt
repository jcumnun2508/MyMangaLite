package com.mymangalite.ui.settings

import com.mymangalite.domain.usecase.ResultadoImportacion
import org.junit.Assert.assertEquals
import org.junit.Test

class MensajeImportacionTest {
    @Test
    fun soloAnadidas() {
        assertEquals("Importados 3 archivo(s) a la biblioteca", mensajeDe(ResultadoImportacion(3, 0, 0)))
    }

    @Test
    fun conRepetidasYNoValidas() {
        assertEquals(
            "Importados 1 archivo(s) a la biblioteca. 2 ya estaba(n). 1 no válido(s) (CBZ, ZIP, PDF o EPUB)",
            mensajeDe(ResultadoImportacion(1, 2, 1)),
        )
    }
}
