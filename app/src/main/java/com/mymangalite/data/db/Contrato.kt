package com.mymangalite.data.db

/**
 * Nombres de tablas y columnas en un solo sitio (lo que Android llama «clase contrato»).
 * Así un error al escribir "titlo" en vez de "titulo" lo detecta el compilador y no salta
 * en tiempo de ejecución con una consulta que falla.
 */
object Contrato {

    object Obras {
        const val TABLA = "obras"
        const val ID = "id"
        const val TITULO = "titulo"
        const val AUTOR = "autor"
        const val URI = "uri"
        const val FORMATO = "formato"
        const val PORTADA = "portada"
        const val PORTADA_PROPIA = "portada_propia"
        const val ULTIMA_PAGINA = "ultima_pagina"
        const val TOTAL_PAGINAS = "total_paginas"
        const val VALORACION = "valoracion"
        const val FECHA_ALTA = "fecha_alta"
    }

    object Categorias {
        const val TABLA = "categorias"
        const val ID = "id"
        const val NOMBRE = "nombre"
        const val ORDEN = "orden"
    }

    /** Tabla intermedia de la relación muchos a muchos entre obras y categorías. */
    object ObraCategoria {
        const val TABLA = "obra_categoria"
        const val OBRA_ID = "obra_id"
        const val CATEGORIA_ID = "categoria_id"
    }
}
