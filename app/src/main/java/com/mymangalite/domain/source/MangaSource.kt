package com.mymangalite.domain.source

import com.mymangalite.domain.model.Obra

/** De dónde salen las obras. Hoy solo hay archivos del móvil (LocalSource). */
interface MangaSource {
    /** Lee el archivo [uri] y devuelve la obra lista para guardar, o null si no es PDF, CBZ ni EPUB. */
    suspend fun leer(uri: String): Obra?
}
