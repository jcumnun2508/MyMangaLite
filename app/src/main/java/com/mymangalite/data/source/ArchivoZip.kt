package com.mymangalite.data.source

import android.content.Context
import android.net.Uri
import java.util.zip.ZipInputStream

/**
 * Lectura de un CBZ o EPUB (los dos son archivos ZIP) directamente desde su uri content://.
 * ZipInputStream lee el ZIP de principio a fin, sin copiarlo: cada consulta lo recorre otra vez,
 * que para sacar una portada (dos o tres pasadas) sale más barato que copiar un CBZ de 100 MB.
 */
internal class ArchivoZip(private val context: Context, private val uri: Uri) {

    private fun <T> recorrer(bloque: (ZipInputStream) -> T): T {
        val entrada = context.contentResolver.openInputStream(uri)
            ?: error("No se puede abrir el archivo. Revisa que siga en su sitio.")
        return entrada.use { ZipInputStream(it.buffered()).use(bloque) }
    }

    /** Rutas de todos los archivos del ZIP, en el orden en que están guardados. */
    fun nombres(): List<String> = recorrer { zip ->
        generateSequence { zip.nextEntry }.filter { !it.isDirectory }.map { it.name }.toList()
    }

    /** Contenido de un archivo del ZIP, o null si no está. */
    fun leer(nombre: String): ByteArray? = recorrer { zip ->
        generateSequence { zip.nextEntry }.firstOrNull { it.name == nombre }?.let { zip.readBytes() }
    }

    companion object {
        private val EXTENSIONES_IMAGEN = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp")

        /**
         * Las imágenes de un CBZ en orden de lectura ("pag2" antes que "pag10").
         * Se ignoran la carpeta __MACOSX que añade el compresor de Mac y lo que no sea imagen.
         */
        fun imagenesEnOrden(nombres: List<String>): List<String> = nombres
            .filter { it.substringAfterLast('.', "").lowercase() in EXTENSIONES_IMAGEN }
            .filterNot { it.startsWith("__MACOSX") }
            .sortedWith(compareBy(OrdenNatural) { it.replace('\\', '/') })
    }
}

/** Compara textos con los números por su valor: "pag2" < "pag10" (el orden normal diría lo contrario). */
internal object OrdenNatural : Comparator<String> {
    private val trozo = Regex("\\d+|\\D+")

    override fun compare(a: String, b: String): Int {
        val ta = trozo.findAll(a.lowercase()).map { it.value }.toList()
        val tb = trozo.findAll(b.lowercase()).map { it.value }.toList()
        for (i in 0 until minOf(ta.size, tb.size)) {
            val x = ta[i]
            val y = tb[i]
            val cmp = if (x[0].isDigit() && y[0].isDigit()) {
                val nx = x.trimStart('0')
                val ny = y.trimStart('0')
                nx.length.compareTo(ny.length).takeIf { it != 0 } ?: nx.compareTo(ny)
            } else {
                x.compareTo(y)
            }
            if (cmp != 0) return cmp
        }
        return ta.size.compareTo(tb.size)
    }
}
