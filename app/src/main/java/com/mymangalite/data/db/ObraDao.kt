package com.mymangalite.data.db

import android.content.ContentValues
import android.database.Cursor
import com.mymangalite.data.db.Contrato.Obras
import com.mymangalite.domain.model.Formato
import com.mymangalite.domain.model.Obra

/**
 * CRUD de la tabla obras con la API de SQLiteDatabase (pasos 3 a 5 del tema):
 * insert() con ContentValues, rawQuery() con un Cursor, update() y delete() con parámetros «?».
 *
 * Diferencia con el tema: aquí no se llama a db.close() tras cada operación. El helper es único
 * en toda la app y lo usan varias corrutinas a la vez; si una cerrara la BD, la consulta de otra
 * fallaría. Android la cierra al terminar el proceso. Los Cursor sí se cierran siempre, con use {}.
 *
 * Las funciones son normales (no suspend): las llama el repositorio desde un hilo de fondo.
 */
class ObraDao(private val helper: MyMangaDbHelper) {

    /** INSERT INTO obras (...) VALUES (...). Devuelve el id nuevo, o -1 si falla (p. ej. uri repetida). */
    fun insertar(obra: Obra): Long =
        helper.writableDatabase.insert(Obras.TABLA, null, obra.aValores())

    /** SELECT * FROM obras ORDER BY titulo. */
    fun listar(): List<Obra> =
        consultar("SELECT * FROM ${Obras.TABLA} ORDER BY ${Obras.TITULO} COLLATE NOCASE")

    fun obtener(id: Long): Obra? =
        consultar("SELECT * FROM ${Obras.TABLA} WHERE ${Obras.ID} = ?", id.toString()).firstOrNull()

    /** Para no importar dos veces el mismo archivo. */
    fun buscarPorUri(uri: String): Obra? =
        consultar("SELECT * FROM ${Obras.TABLA} WHERE ${Obras.URI} = ?", uri).firstOrNull()

    /** UPDATE de todas las columnas de una obra. Devuelve las filas cambiadas (0 = no existía). */
    fun actualizar(obra: Obra): Int =
        helper.writableDatabase.update(Obras.TABLA, obra.aValores(), "${Obras.ID} = ?", arrayOf(obra.id.toString()))

    /** El lector lo llama en cada cambio de página, así que solo toca dos columnas. */
    fun actualizarProgreso(id: Long, pagina: Int, total: Int): Int {
        val valores = ContentValues().apply {
            put(Obras.ULTIMA_PAGINA, pagina)
            put(Obras.TOTAL_PAGINAS, total)
        }
        return helper.writableDatabase.update(Obras.TABLA, valores, "${Obras.ID} = ?", arrayOf(id.toString()))
    }

    /** [nota] null quita la valoración (NULL en la columna). */
    fun actualizarValoracion(id: Long, nota: Int?): Int {
        val valores = ContentValues().apply {
            if (nota == null) putNull(Obras.VALORACION) else put(Obras.VALORACION, nota)
        }
        return helper.writableDatabase.update(Obras.TABLA, valores, "${Obras.ID} = ?", arrayOf(id.toString()))
    }

    /**
     * DELETE de varias obras en una transacción: o se borran todas o ninguna.
     * Sus filas de obra_categoria desaparecen solas por el ON DELETE CASCADE.
     */
    fun eliminar(ids: Collection<Long>): Int = helper.enTransaccion { db ->
        ids.sumOf { id -> db.delete(Obras.TABLA, "${Obras.ID} = ?", arrayOf(id.toString())) }
    }

    /** rawQuery con parámetros «?» (nunca se concatena texto en el SQL) y cada fila → una Obra. */
    private fun consultar(sql: String, vararg argumentos: String): List<Obra> =
        helper.readableDatabase.rawQuery(sql, argumentos).use { c ->
            buildList { while (c.moveToNext()) add(c.aObra()) }
        }

    /** Obra → ContentValues (mapa columna → valor). El id no se pone: lo genera AUTOINCREMENT. */
    private fun Obra.aValores() = ContentValues().apply {
        put(Obras.TITULO, titulo)
        put(Obras.AUTOR, autor)
        put(Obras.URI, uri)
        put(Obras.FORMATO, formato.name)
        put(Obras.PORTADA, portada)
        put(Obras.PORTADA_PROPIA, if (portadaPropia) 1 else 0)
        put(Obras.ULTIMA_PAGINA, ultimaPagina)
        put(Obras.TOTAL_PAGINAS, totalPaginas)
        put(Obras.VALORACION, valoracion)
        put(Obras.FECHA_ALTA, fechaAlta)
    }

    /**
     * Fila del Cursor → Obra. Se busca cada columna por su nombre (getColumnIndexOrThrow) en vez de
     * por posición como getInt(0): con SELECT * es más seguro si un día cambia el orden de columnas.
     */
    private fun Cursor.aObra() = Obra(
        id = getLong(getColumnIndexOrThrow(Obras.ID)),
        titulo = getString(getColumnIndexOrThrow(Obras.TITULO)),
        autor = textoONulo(Obras.AUTOR),
        uri = getString(getColumnIndexOrThrow(Obras.URI)),
        formato = Formato.valueOf(getString(getColumnIndexOrThrow(Obras.FORMATO))),
        portada = textoONulo(Obras.PORTADA),
        portadaPropia = getInt(getColumnIndexOrThrow(Obras.PORTADA_PROPIA)) == 1,
        ultimaPagina = getInt(getColumnIndexOrThrow(Obras.ULTIMA_PAGINA)),
        totalPaginas = getInt(getColumnIndexOrThrow(Obras.TOTAL_PAGINAS)),
        valoracion = getColumnIndexOrThrow(Obras.VALORACION).let { if (isNull(it)) null else getInt(it) },
        fechaAlta = getLong(getColumnIndexOrThrow(Obras.FECHA_ALTA)),
    )

    private fun Cursor.textoONulo(columna: String): String? =
        getColumnIndexOrThrow(columna).let { if (isNull(it)) null else getString(it) }
}
