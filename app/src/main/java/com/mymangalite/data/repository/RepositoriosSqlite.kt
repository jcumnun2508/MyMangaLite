package com.mymangalite.data.repository

import com.mymangalite.data.db.CategoriaDao
import com.mymangalite.data.db.MyMangaDbHelper
import com.mymangalite.data.db.ObraDao
import com.mymangalite.domain.model.Asignacion
import com.mymangalite.domain.model.Categoria
import com.mymangalite.domain.model.Obra
import com.mymangalite.domain.repository.CategoriaRepository
import com.mymangalite.domain.repository.ObraRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/*
 * Implementaciones de los repositorios con SQLite. Hacen tres cosas que el DAO no hace:
 *   1. Pasar cada acceso a la BD a un hilo de fondo (Dispatchers.IO).
 *   2. Avisar de cada escritura (helper.notificarCambio()), para que los Flow vuelvan a leer.
 *   3. Traducir los códigos de SQLite (-1, 0 filas) a algo más claro (null, false).
 */

class ObraRepositorySqlite(
    private val dao: ObraDao,
    private val helper: MyMangaDbHelper,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : ObraRepository {

    // Cada vez que sube el contador de cambios, se vuelve a hacer el SELECT.
    override fun observarObras(): Flow<List<Obra>> =
        helper.cambios.map { dao.listar() }.flowOn(io)

    override suspend fun obtener(id: Long) = withContext(io) { dao.obtener(id) }

    override suspend fun buscarPorUri(uri: String) = withContext(io) { dao.buscarPorUri(uri) }

    override suspend fun anadir(obra: Obra): Long? = escribir { dao.insertar(obra).takeIf { it != -1L } }

    override suspend fun actualizar(obra: Obra) {
        escribir { dao.actualizar(obra) }
    }

    override suspend fun guardarProgreso(id: Long, pagina: Int, total: Int) {
        escribir { dao.actualizarProgreso(id, pagina, total) }
    }

    override suspend fun valorar(id: Long, nota: Int?) {
        require(nota == null || nota in 1..10) { "La nota va del 1 al 10" }
        escribir { dao.actualizarValoracion(id, nota) }
    }

    override suspend fun eliminar(ids: Collection<Long>) {
        escribir { dao.eliminar(ids) }
    }

    private suspend fun <T> escribir(operacion: () -> T): T = withContext(io) {
        operacion().also { helper.notificarCambio() }
    }
}

class CategoriaRepositorySqlite(
    private val dao: CategoriaDao,
    private val helper: MyMangaDbHelper,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : CategoriaRepository {

    override fun observarCategorias(): Flow<List<Categoria>> =
        helper.cambios.map { dao.listar() }.flowOn(io)

    override fun observarAsignaciones(): Flow<List<Asignacion>> =
        helper.cambios.map { dao.asignaciones() }.flowOn(io)

    override suspend fun crear(nombre: String): Long? =
        escribir { dao.insertar(nombre.trim()).takeIf { it != -1L } }

    override suspend fun renombrar(id: Long, nombre: String): Boolean =
        escribir { dao.renombrar(id, nombre.trim()) > 0 }

    override suspend fun reordenar(idsEnOrden: List<Long>) = escribir { dao.reordenar(idsEnOrden) }

    override suspend fun eliminar(id: Long) {
        escribir { dao.eliminar(id) }
    }

    override suspend fun categoriasDe(obraId: Long) = withContext(io) { dao.categoriasDe(obraId) }

    override suspend fun asignar(obraId: Long, categoriaIds: Set<Long>) =
        escribir { dao.asignar(obraId, categoriaIds) }

    override suspend fun aplicar(obraIds: Set<Long>, anadir: Set<Long>, quitar: Set<Long>) =
        escribir { dao.aplicar(obraIds, anadir, quitar) }

    private suspend fun <T> escribir(operacion: () -> T): T = withContext(io) {
        operacion().also { helper.notificarCambio() }
    }
}
