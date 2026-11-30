package com.mymangalite.data.db

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.mymangalite.data.db.Contrato.Categorias
import com.mymangalite.data.db.Contrato.ObraCategoria
import com.mymangalite.data.db.Contrato.Obras
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Crea la base de datos mymanga.db y gestiona sus versiones (Paso 2 del tema de SQLite).
 * El fichero queda en /data/data/com.mymangalite/databases/mymanga.db, privado de la app,
 * y se puede ver en vivo con App Inspection › Database Inspector.
 *
 * [nombre] = null crea la BD solo en memoria: la usan los tests para no tocar la de verdad.
 */
class MyMangaDbHelper(
    context: Context,
    nombre: String? = NOMBRE,
) : SQLiteOpenHelper(context, nombre, null, VERSION) {

    /**
     * Contador que sube con cada escritura. Los repositorios lo observan para volver a leer
     * y avisar a la interfaz (lo que en el tema se hacía a mano llamando a cargarLista()).
     */
    private val _cambios = MutableStateFlow(0L)
    val cambios: StateFlow<Long> = _cambios.asStateFlow()

    fun notificarCambio() = _cambios.update { it + 1 }

    /** SQLite trae las claves ajenas desactivadas: sin esto, ON DELETE CASCADE no haría nada. */
    override fun onConfigure(db: SQLiteDatabase) {
        db.setForeignKeyConstraintsEnabled(true)
    }

    /** Se ejecuta una sola vez: cuando el fichero .db todavía no existe. */
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(CREAR_OBRAS)
        db.execSQL(CREAR_CATEGORIAS)
        db.execSQL(CREAR_OBRA_CATEGORIA)
        db.execSQL(CREAR_INDICE_CATEGORIA)
    }

    /**
     * Se llama al subir [VERSION]. Aquí NO se hace DROP TABLE: el usuario perdería su biblioteca.
     * Cada versión nueva añade su paso, por ejemplo:
     *   if (anterior < 2) db.execSQL("ALTER TABLE obras ADD COLUMN ...")
     */
    override fun onUpgrade(db: SQLiteDatabase, anterior: Int, nueva: Int) {
        // Versión 1: todavía no hay migraciones.
    }

    /**
     * Ejecuta [bloque] como una transacción: o se aplican todos los cambios o ninguno (ACID).
     * Se usa cuando una operación toca varias filas, como reordenar las categorías.
     */
    fun <T> enTransaccion(bloque: (SQLiteDatabase) -> T): T {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val resultado = bloque(db)
            db.setTransactionSuccessful()
            return resultado
        } finally {
            db.endTransaction()
        }
    }

    companion object {
        const val NOMBRE = "mymanga.db"
        const val VERSION = 1

        private val CREAR_OBRAS = """
            CREATE TABLE ${Obras.TABLA} (
                ${Obras.ID} INTEGER PRIMARY KEY AUTOINCREMENT,
                ${Obras.TITULO} TEXT NOT NULL,
                ${Obras.AUTOR} TEXT,
                ${Obras.URI} TEXT NOT NULL UNIQUE,
                ${Obras.FORMATO} TEXT NOT NULL CHECK (${Obras.FORMATO} IN ('PDF', 'CBZ', 'EPUB')),
                ${Obras.PORTADA} TEXT,
                ${Obras.PORTADA_PROPIA} INTEGER NOT NULL DEFAULT 0,
                ${Obras.ULTIMA_PAGINA} INTEGER NOT NULL DEFAULT 0,
                ${Obras.TOTAL_PAGINAS} INTEGER NOT NULL DEFAULT 0,
                ${Obras.VALORACION} INTEGER CHECK (${Obras.VALORACION} BETWEEN 1 AND 10),
                ${Obras.FECHA_ALTA} INTEGER NOT NULL
            )
        """.trimIndent()

        // COLLATE NOCASE: «Shonen» y «shonen» cuentan como el mismo nombre y no se pueden repetir.
        private val CREAR_CATEGORIAS = """
            CREATE TABLE ${Categorias.TABLA} (
                ${Categorias.ID} INTEGER PRIMARY KEY AUTOINCREMENT,
                ${Categorias.NOMBRE} TEXT NOT NULL UNIQUE COLLATE NOCASE,
                ${Categorias.ORDEN} INTEGER NOT NULL DEFAULT 0
            )
        """.trimIndent()

        // Clave primaria compuesta: una obra no puede estar dos veces en la misma categoría.
        // ON DELETE CASCADE: al borrar una obra o una categoría se borran sus filas aquí,
        // pero borrar una categoría nunca borra las obras.
        private val CREAR_OBRA_CATEGORIA = """
            CREATE TABLE ${ObraCategoria.TABLA} (
                ${ObraCategoria.OBRA_ID} INTEGER NOT NULL
                    REFERENCES ${Obras.TABLA}(${Obras.ID}) ON DELETE CASCADE,
                ${ObraCategoria.CATEGORIA_ID} INTEGER NOT NULL
                    REFERENCES ${Categorias.TABLA}(${Categorias.ID}) ON DELETE CASCADE,
                PRIMARY KEY (${ObraCategoria.OBRA_ID}, ${ObraCategoria.CATEGORIA_ID})
            )
        """.trimIndent()

        // La clave primaria ya sirve para buscar por obra; este índice acelera buscar por categoría
        // (cada pestaña de la biblioteca pide las obras de una categoría).
        private val CREAR_INDICE_CATEGORIA =
            "CREATE INDEX idx_obra_categoria_categoria ON ${ObraCategoria.TABLA}(${ObraCategoria.CATEGORIA_ID})"
    }
}
