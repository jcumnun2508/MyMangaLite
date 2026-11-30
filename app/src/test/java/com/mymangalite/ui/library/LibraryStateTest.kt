package com.mymangalite.ui.library

import com.mymangalite.domain.model.Asignacion
import com.mymangalite.domain.model.Categoria
import com.mymangalite.domain.model.Formato
import com.mymangalite.domain.model.Obra
import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryStateTest {

    private fun obra(id: Long) = Obra(id = id, titulo = "Obra $id", uri = "content://$id", formato = Formato.CBZ)

    private val leyendo = Categoria(id = 10, nombre = "Leyendo", orden = 0)
    private val acabados = Categoria(id = 20, nombre = "Acabados", orden = 1)

    @Test
    fun sinCategoriasHayUnaSolaPestana() {
        val state = buildLibraryState(listOf(obra(1), obra(2)), emptyList(), emptyList())

        assertEquals(listOf("Sin categoría"), state.tabs.map { it.title })
        assertEquals(listOf(1L, 2L), state.tabs[0].obras.map { it.id })
    }

    @Test
    fun sinCategoriaVaPrimeroSoloSiHayObrasSinCategoria() {
        val obras = listOf(obra(1), obra(2))
        val conUnaSuelta = buildLibraryState(obras, listOf(leyendo, acabados), listOf(Asignacion(1, 10)))
        assertEquals(listOf("Sin categoría", "Leyendo", "Acabados"), conUnaSuelta.tabs.map { it.title })
        assertEquals(listOf(2L), conUnaSuelta.tabs[0].obras.map { it.id })

        val todasColocadas = buildLibraryState(obras, listOf(leyendo, acabados), listOf(Asignacion(1, 10), Asignacion(2, 20)))
        assertEquals(listOf("Leyendo", "Acabados"), todasColocadas.tabs.map { it.title })
    }

    @Test
    fun unaObraPuedeEstarEnVariasPestanas() {
        val state = buildLibraryState(
            listOf(obra(1)),
            listOf(leyendo, acabados),
            listOf(Asignacion(1, 10), Asignacion(1, 20)),
        )

        assertEquals(listOf(listOf(1L), listOf(1L)), state.tabs.map { tab -> tab.obras.map { it.id } })
    }

    @Test
    fun lasPestanasSiguenElOrdenDeLasCategorias() {
        val state = buildLibraryState(listOf(obra(1)), listOf(acabados, leyendo), listOf(Asignacion(1, 10)))

        assertEquals(listOf("Acabados", "Leyendo"), state.tabs.map { it.title })
        assertEquals(listOf(20L, 10L), state.tabs.map { it.key })
    }
}
