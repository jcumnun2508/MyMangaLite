package com.mymangalite.domain.usecase

import com.mymangalite.domain.model.Formato
import com.mymangalite.domain.model.Obra
import com.mymangalite.domain.repository.ObraRepository
import com.mymangalite.domain.source.MangaSource
import com.mymangalite.domain.source.Portadas
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests unitarios sin emulador: los casos de uso solo conocen interfaces, así que se les pasan
 * versiones falsas (fakes) de la fuente, del repositorio y de las portadas en lugar de Android y SQLite.
 */
class ImportarObrasTest {

    /** Fuente falsa: "sabe abrir" los nombres que acaban en .pdf; el resto no es válido. */
    private class FuenteFalsa : MangaSource {
        override suspend fun leer(uri: String): Obra? =
            if (uri.endsWith(".pdf")) Obra(titulo = uri.substringAfterLast('/'), uri = uri, formato = Formato.PDF) else null
    }

    /** Repositorio falso: guarda en una lista y, como la BD, no admite dos veces la misma uri. */
    private class RepositorioFalso : ObraRepository {
        val guardadas = mutableListOf<Obra>()

        override fun observarObras(): Flow<List<Obra>> = MutableStateFlow(guardadas.toList())
        override suspend fun obtener(id: Long) = guardadas.find { it.id == id }
        override suspend fun buscarPorUri(uri: String) = guardadas.find { it.uri == uri }
        override suspend fun anadir(obra: Obra): Long? {
            if (guardadas.any { it.uri == obra.uri }) return null
            val id = guardadas.size + 1L
            guardadas += obra.copy(id = id)
            return id
        }
        override suspend fun actualizar(obra: Obra) {
            guardadas.replaceAll { if (it.id == obra.id) obra else it }
        }
        override suspend fun guardarProgreso(id: Long, pagina: Int, total: Int) = Unit
        override suspend fun valorar(id: Long, nota: Int?) = Unit
        override suspend fun eliminar(ids: Collection<Long>) {
            guardadas.removeAll { it.id in ids }
        }
    }

    /** Portadas falsas: "generan" una ruta con el id y apuntan qué se borra. */
    private class PortadasFalsas : Portadas {
        val borradas = mutableListOf<String>()
        override suspend fun generar(obra: Obra) = "portadas/${obra.id}.jpg"
        override suspend fun guardarPropia(obraId: Long, imagenUri: String) =
            if (imagenUri.endsWith(".jpg")) "portadas/$obraId-propia.jpg" else null
        override suspend fun borrar(ruta: String) {
            borradas += ruta
        }
    }

    private val repo = RepositorioFalso()
    private val portadas = PortadasFalsas()
    private val importar = ImportarObras(FuenteFalsa(), repo, portadas)

    @Test
    fun guardaLosArchivosValidosConSuPortada() = runBlocking {
        val resultado = importar(listOf("content://a/uno.pdf", "content://a/dos.pdf"))

        assertEquals(ResultadoImportacion(anadidas = 2, repetidas = 0, noValidas = 0, ids = listOf(1L, 2L)), resultado)
        assertEquals(listOf("uno.pdf", "dos.pdf"), repo.guardadas.map { it.titulo })
        assertEquals(listOf("portadas/1.jpg", "portadas/2.jpg"), repo.guardadas.map { it.portada })
    }

    @Test
    fun noRepiteUnArchivoYaImportado() = runBlocking {
        importar(listOf("content://a/uno.pdf"))

        val resultado = importar(listOf("content://a/uno.pdf"))

        assertEquals(ResultadoImportacion(anadidas = 0, repetidas = 1, noValidas = 0), resultado)
        assertEquals(1, repo.guardadas.size)
    }

    @Test
    fun cuentaLosQueNoSabeAbrirYSigueConElResto() = runBlocking {
        val resultado = importar(listOf("content://a/foto.jpg", "content://a/uno.pdf", "content://a/uno.pdf"))

        // El mismo archivo dos veces en una sola importación: el segundo cuenta como repetido.
        assertEquals(ResultadoImportacion(anadidas = 1, repetidas = 1, noValidas = 1, ids = listOf(1L)), resultado)
        assertEquals(listOf("uno.pdf"), repo.guardadas.map { it.titulo })
    }

    @Test
    fun portadaPropiaSustituyeYRestaurarVuelveALaDelArchivo() = runBlocking {
        importar(listOf("content://a/uno.pdf"))
        val gestionar = GestionarPortada(repo, portadas)

        assertTrue(gestionar.cambiar(1, "content://fotos/mia.jpg"))
        assertEquals("portadas/1-propia.jpg", repo.guardadas[0].portada)
        assertTrue(repo.guardadas[0].portadaPropia)
        assertEquals(listOf("portadas/1.jpg"), portadas.borradas)

        gestionar.restaurar(1)
        assertEquals("portadas/1.jpg", repo.guardadas[0].portada)
        assertFalse(repo.guardadas[0].portadaPropia)
        assertEquals(listOf("portadas/1.jpg", "portadas/1-propia.jpg"), portadas.borradas)
    }

    @Test
    fun siLaImagenNoSePuedeLeerNoCambiaNada() = runBlocking {
        importar(listOf("content://a/uno.pdf"))

        assertFalse(GestionarPortada(repo, portadas).cambiar(1, "content://fotos/rota.gif"))
        assertEquals("portadas/1.jpg", repo.guardadas[0].portada)
        assertTrue(portadas.borradas.isEmpty())
    }

    @Test
    fun quitarObrasBorraLaFilaYSuPortada() = runBlocking {
        importar(listOf("content://a/uno.pdf", "content://a/dos.pdf"))

        QuitarObras(repo, portadas)(listOf(1L))

        assertEquals(listOf("dos.pdf"), repo.guardadas.map { it.titulo })
        assertEquals(listOf("portadas/1.jpg"), portadas.borradas)
    }
}
