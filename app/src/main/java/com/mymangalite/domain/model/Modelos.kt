package com.mymangalite.domain.model

/*
 * Capa domain: clases de Kotlin puro, sin nada de Android ni de SQLite.
 * Como en la clase Nota del tema de SQLite, cada clase es una tabla y cada atributo una columna,
 * pero aquí no saben cómo se guardan: eso es trabajo de la capa data.
 */

/** Formatos de archivo que sabe abrir la app. Se guardan en la BD como texto ("PDF", "CBZ"...). */
enum class Formato {
    PDF, CBZ, EPUB;

    companion object {
        /** Saca el formato de la extensión del nombre ("Tomo 1.cbz" → CBZ), o null si no se sabe abrir. */
        fun deNombre(nombre: String): Formato? = when (nombre.substringAfterLast('.', "").lowercase()) {
            "pdf" -> PDF
            "cbz", "zip" -> CBZ
            "epub" -> EPUB
            else -> null
        }
    }
}

/** Una obra de la biblioteca: un archivo del móvil que el usuario ha importado. */
data class Obra(
    val id: Long = 0,
    val titulo: String,
    /** content:// del archivo, tal como lo da el selector del sistema (Storage Access Framework). */
    val uri: String,
    val formato: Formato,
    val autor: String? = null,
    /** Ruta de la portada guardada en la memoria de la app; null si aún no hay. */
    val portada: String? = null,
    /** true si el usuario eligió la imagen; entonces no se sustituye por la de la primera página. */
    val portadaPropia: Boolean = false,
    /** Páginas (PDF, CBZ) o capítulos (EPUB). La primera es la 0. */
    val ultimaPagina: Int = 0,
    val totalPaginas: Int = 0,
    /** Nota del 1 al 10, o null si no tiene. */
    val valoracion: Int? = null,
    /** Milisegundos desde 1970, para ordenar por «Añadidas recientemente». */
    val fechaAlta: Long = System.currentTimeMillis(),
)

/** Categoría creada por el usuario. [orden] decide su posición en las pestañas. */
data class Categoria(
    val id: Long = 0,
    val nombre: String,
    val orden: Int = 0,
)

/** Una fila de la relación muchos a muchos: la obra [obraId] está en la categoría [categoriaId]. */
data class Asignacion(
    val obraId: Long,
    val categoriaId: Long,
)
