package com.mymangalite.data.db

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.mymangalite.domain.model.Formato
import com.mymangalite.domain.model.Obra
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Test instrumentado: se ejecuta en un móvil o emulador porque SQLite es parte de Android.
 * Usa una BD en memoria (nombre null), así que no toca la biblioteca de verdad.
 * Para lanzarlo: clic derecho sobre la clase › Run 'MyMangaDbTest' con el móvil conectado.
 */
@RunWith(AndroidJUnit4::class)
class MyMangaDbTest {

    private lateinit var helper: MyMangaDbHelper
    private lateinit var obras: ObraDao
    private lateinit var categorias: CategoriaDao

    @Before
    fun crearBd() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        helper = MyMangaDbHelper(context, nombre = null)
        obras = ObraDao(helper)
        categorias = CategoriaDao(helper)
    }

    @After
    fun cerrarBd() = helper.close()

    private fun obra(titulo: String, uri: String = "content://test/$titulo") =
        Obra(titulo = titulo, uri = uri, formato = Formato.PDF)

    @Test
    fun insertaYListaPorTitulo() {
        obras.insertar(obra("Zeta"))
        obras.insertar(obra("alfa"))
        assertEquals(listOf("alfa", "Zeta"), obras.listar().map { it.titulo })
    }

    @Test
    fun noSeImportaDosVecesElMismoArchivo() {
        assertTrue(obras.insertar(obra("Uno", uri = "content://x")) > 0)
        assertEquals(-1L, obras.insertar(obra("Otro", uri = "content://x")))
    }

    @Test
    fun guardaElProgresoYLaValoracion() {
        val id = obras.insertar(obra("Libro"))
        obras.actualizarProgreso(id, pagina = 4, total = 20)
        obras.actualizarValoracion(id, 8)
        val leida = obras.obtener(id)!!
        assertEquals(4, leida.ultimaPagina)
        assertEquals(20, leida.totalPaginas)
        assertEquals(8, leida.valoracion)

        obras.actualizarValoracion(id, null)
        assertNull(obras.obtener(id)!!.valoracion)
    }

    @Test
    fun laCategoriaNoSeRepiteAunqueCambienLasMayusculas() {
        assertTrue(categorias.insertar("Shonen") > 0)
        assertEquals(-1L, categorias.insertar("shonen"))
    }

    @Test
    fun lasCategoriasNuevasVanAlFinalYSePuedenReordenar() {
        val a = categorias.insertar("A")
        val b = categorias.insertar("B")
        assertEquals(listOf("A", "B"), categorias.listar().map { it.nombre })

        categorias.reordenar(listOf(b, a))
        assertEquals(listOf("B", "A"), categorias.listar().map { it.nombre })
    }

    @Test
    fun borrarUnaCategoriaNoBorraSusObras() {
        val obraId = obras.insertar(obra("Manga"))
        val cat = categorias.insertar("Leyendo")
        categorias.asignar(obraId, setOf(cat))
        assertEquals(setOf(cat), categorias.categoriasDe(obraId))

        categorias.eliminar(cat)
        assertTrue(categorias.categoriasDe(obraId).isEmpty())
        assertEquals(1, obras.listar().size)
    }

    @Test
    fun borrarUnaObraBorraSusAsignaciones() {
        val obraId = obras.insertar(obra("Manga"))
        val cat = categorias.insertar("Leyendo")
        categorias.asignar(obraId, setOf(cat))

        obras.eliminar(listOf(obraId))
        assertTrue(categorias.asignaciones().isEmpty())
    }

    @Test
    fun aplicarAnadeYQuitaSinTocarElResto() {
        val o1 = obras.insertar(obra("Uno"))
        val o2 = obras.insertar(obra("Dos"))
        val leyendo = categorias.insertar("Leyendo")
        val acabados = categorias.insertar("Acabados")
        val favoritos = categorias.insertar("Favoritos")
        categorias.asignar(o1, setOf(leyendo, favoritos))

        categorias.aplicar(setOf(o1, o2), anadir = setOf(acabados), quitar = setOf(leyendo))

        assertEquals(setOf(acabados, favoritos), categorias.categoriasDe(o1))
        assertEquals(setOf(acabados), categorias.categoriasDe(o2))
    }

    @Test
    fun renombrarANombreOcupadoNoCambiaNada() {
        categorias.insertar("Leyendo")
        val otra = categorias.insertar("Pendientes")
        assertEquals(0, categorias.renombrar(otra, "LEYENDO"))
        assertEquals(1, categorias.renombrar(otra, "Por leer"))
    }
}
