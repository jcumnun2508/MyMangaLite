package com.mymangalite.domain.source

import com.mymangalite.domain.model.Obra

/**
 * Dónde y cómo se guardan las portadas. La BD solo guarda la ruta (columna portada);
 * la imagen es un JPG en la memoria privada de la app, porque guardar imágenes dentro
 * de SQLite haría la BD enorme y lenta.
 */
interface Portadas {
    /** Portada sacada del propio archivo (primera página o imagen de portada del EPUB). Devuelve la ruta o null. */
    suspend fun generar(obra: Obra): String?

    /** Copia una imagen elegida por el usuario (content://) como portada de la obra. Devuelve la ruta o null. */
    suspend fun guardarPropia(obraId: Long, imagenUri: String): String?

    suspend fun borrar(ruta: String)
}
