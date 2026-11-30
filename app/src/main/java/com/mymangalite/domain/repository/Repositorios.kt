package com.mymangalite.domain.repository

import com.mymangalite.domain.model.Asignacion
import com.mymangalite.domain.model.Categoria
import com.mymangalite.domain.model.Obra
import kotlinx.coroutines.flow.Flow

/*
 * Lo que la interfaz puede pedir sobre los datos, sin saber que detrás hay SQLite.
 * Si mañana se cambia SQLiteOpenHelper por Room, solo cambia la implementación (capa data);
 * los ViewModels siguen usando estas mismas interfaces.
 *
 * Las funciones suspend se ejecutan fuera del hilo principal (el tema lo pide: nada de
 * consultas en el hilo principal). Las que devuelven Flow vuelven a emitir tras cada cambio.
 */

interface ObraRepository {
    /** Todas las obras por título; se actualiza sola al añadir, cambiar o borrar. */
    fun observarObras(): Flow<List<Obra>>

    suspend fun obtener(id: Long): Obra?

    suspend fun buscarPorUri(uri: String): Obra?

    /** Devuelve el id nuevo, o null si no se pudo guardar (por ejemplo, el archivo ya estaba). */
    suspend fun anadir(obra: Obra): Long?

    suspend fun actualizar(obra: Obra)

    suspend fun guardarProgreso(id: Long, pagina: Int, total: Int)

    /** [nota] del 1 al 10, o null para quitarla. */
    suspend fun valorar(id: Long, nota: Int?)

    suspend fun eliminar(ids: Collection<Long>)
}

interface CategoriaRepository {
    /** En el orden de las pestañas. */
    fun observarCategorias(): Flow<List<Categoria>>

    /** Qué obra está en qué categoría. */
    fun observarAsignaciones(): Flow<List<Asignacion>>

    /** Devuelve el id nuevo, o null si ya hay una categoría con ese nombre. */
    suspend fun crear(nombre: String): Long?

    /** false si el nombre ya lo usa otra categoría. */
    suspend fun renombrar(id: Long, nombre: String): Boolean

    suspend fun reordenar(idsEnOrden: List<Long>)

    suspend fun eliminar(id: Long)

    suspend fun categoriasDe(obraId: Long): Set<Long>

    suspend fun asignar(obraId: Long, categoriaIds: Set<Long>)

    suspend fun aplicar(obraIds: Set<Long>, anadir: Set<Long>, quitar: Set<Long>)
}
