package com.mymangalite.data.db

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import com.mymangalite.data.db.Contrato.Categorias
import com.mymangalite.data.db.Contrato.ObraCategoria
import com.mymangalite.domain.model.Asignacion
import com.mymangalite.domain.model.Categoria

/**
 * CRUD de categorias y de la tabla intermedia obra_categoria (qué obra está en qué categoría).
 * Mismas reglas que ObraDao: parámetros «?», Cursor cerrado con use {} y transacciones
 * cuando una operación cambia varias filas.
 */
class CategoriaDao(private val helper: MyMangaDbHelper) {

    /**
     * Crea la categoría al final de la lista (orden = el mayor + 1).
     * Devuelve -1 si ya hay una con ese nombre: insert() captura el error del UNIQUE.
     */
    fun insertar(nombre: String): Long = helper.enTransaccion { db ->
        val siguiente = db.rawQuery(
            "SELECT COALESCE(MAX(${Categorias.ORDEN}), -1) + 1 FROM ${Categorias.TABLA}",
            null,
        ).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }
        val valores = ContentValues().apply {
            put(Categorias.NOMBRE, nombre)
            put(Categorias.ORDEN, siguiente)
        }
        db.insert(Categorias.TABLA, null, valores)
    }

    /** En el orden de las pestañas. */
    fun listar(): List<Categoria> =
        helper.readableDatabase.rawQuery(
            "SELECT ${Categorias.ID}, ${Categorias.NOMBRE}, ${Categorias.ORDEN} FROM ${Categorias.TABLA} " +
                "ORDER BY ${Categorias.ORDEN}, ${Categorias.NOMBRE} COLLATE NOCASE",
            null,
        ).use { c ->
            // Aquí sí se lee por posición, como en el tema: el SELECT nombra las columnas en este orden.
            buildList { while (c.moveToNext()) add(Categoria(c.getLong(0), c.getString(1), c.getInt(2))) }
        }

    /** Devuelve las filas cambiadas: 0 si no existe o si el nombre ya lo usa otra categoría. */
    fun renombrar(id: Long, nombre: String): Int {
        val valores = ContentValues().apply { put(Categorias.NOMBRE, nombre) }
        // CONFLICT_IGNORE: si el nombre choca con el UNIQUE no lanza excepción, solo no cambia nada.
        return helper.writableDatabase.updateWithOnConflict(
            Categorias.TABLA, valores, "${Categorias.ID} = ?", arrayOf(id.toString()),
            SQLiteDatabase.CONFLICT_IGNORE,
        )
    }

    /** Guarda el orden tras arrastrar: la posición en la lista pasa a ser su columna orden. */
    fun reordenar(idsEnOrden: List<Long>) = helper.enTransaccion { db ->
        idsEnOrden.forEachIndexed { posicion, id ->
            val valores = ContentValues().apply { put(Categorias.ORDEN, posicion) }
            db.update(Categorias.TABLA, valores, "${Categorias.ID} = ?", arrayOf(id.toString()))
        }
    }

    /** Borra la categoría. Sus obras no se borran: solo salen de ella (ON DELETE CASCADE en obra_categoria). */
    fun eliminar(id: Long): Int =
        helper.writableDatabase.delete(Categorias.TABLA, "${Categorias.ID} = ?", arrayOf(id.toString()))

    /** Toda la relación obra-categoría, para repartir las obras en pestañas. */
    fun asignaciones(): List<Asignacion> =
        helper.readableDatabase.rawQuery(
            "SELECT ${ObraCategoria.OBRA_ID}, ${ObraCategoria.CATEGORIA_ID} FROM ${ObraCategoria.TABLA}",
            null,
        ).use { c -> buildList { while (c.moveToNext()) add(Asignacion(c.getLong(0), c.getLong(1))) } }

    fun categoriasDe(obraId: Long): Set<Long> =
        helper.readableDatabase.rawQuery(
            "SELECT ${ObraCategoria.CATEGORIA_ID} FROM ${ObraCategoria.TABLA} WHERE ${ObraCategoria.OBRA_ID} = ?",
            arrayOf(obraId.toString()),
        ).use { c -> buildSet { while (c.moveToNext()) add(c.getLong(0)) } }

    /** Deja la obra exactamente en [categoriaIds]: borra las que tenía e inserta las nuevas, todo junto. */
    fun asignar(obraId: Long, categoriaIds: Set<Long>) = helper.enTransaccion { db ->
        db.delete(ObraCategoria.TABLA, "${ObraCategoria.OBRA_ID} = ?", arrayOf(obraId.toString()))
        categoriaIds.forEach { insertarEnlace(db, obraId, it) }
    }

    /**
     * Selección múltiple: añade todas las [obraIds] a [anadir] y las quita de [quitar].
     * Las categorías que no estén en ninguna de las dos listas no se tocan.
     */
    fun aplicar(obraIds: Set<Long>, anadir: Set<Long>, quitar: Set<Long>) = helper.enTransaccion { db ->
        for (obra in obraIds) {
            quitar.forEach { categoria ->
                db.delete(
                    ObraCategoria.TABLA,
                    "${ObraCategoria.OBRA_ID} = ? AND ${ObraCategoria.CATEGORIA_ID} = ?",
                    arrayOf(obra.toString(), categoria.toString()),
                )
            }
            anadir.forEach { categoria -> insertarEnlace(db, obra, categoria) }
        }
    }

    /** CONFLICT_IGNORE: si la obra ya estaba en esa categoría, no es un error, simplemente no se repite. */
    private fun insertarEnlace(db: SQLiteDatabase, obraId: Long, categoriaId: Long) {
        val valores = ContentValues().apply {
            put(ObraCategoria.OBRA_ID, obraId)
            put(ObraCategoria.CATEGORIA_ID, categoriaId)
        }
        db.insertWithOnConflict(ObraCategoria.TABLA, null, valores, SQLiteDatabase.CONFLICT_IGNORE)
    }
}
