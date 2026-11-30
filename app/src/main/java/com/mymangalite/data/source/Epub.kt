package com.mymangalite.data.source

import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.net.URLDecoder

/**
 * Datos de un EPUB sin descomprimirlo entero. Un EPUB es un ZIP con:
 *   META-INF/container.xml → dice dónde está el archivo .opf
 *   el .opf               → título (dc:title), autor (dc:creator) y la lista de archivos (manifest)
 * La portada es el item del manifest con properties="cover-image" (EPUB 3)
 * o el que señala <meta name="cover" content="id"> (EPUB 2).
 */
internal object Epub {

    /** [portada] es la ruta de la imagen dentro del ZIP. */
    data class Datos(val titulo: String?, val autor: String?, val portada: String?)

    fun leer(zip: ArchivoZip): Datos {
        val container = zip.leer("META-INF/container.xml") ?: error("EPUB no válido: falta container.xml")
        val rutaOpf = rutaOpf(container) ?: error("EPUB no válido: no indica el archivo .opf")
        val opf = zip.leer(rutaOpf) ?: error("EPUB no válido: falta $rutaOpf")
        return leerOpf(opf, carpeta = rutaOpf.substringBeforeLast('/', ""))
    }

    private fun parser(xml: ByteArray): XmlPullParser = Xml.newPullParser().apply {
        // Con espacios de nombres, parser.name da "title" en lugar de "dc:title".
        setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
        setInput(xml.inputStream(), null)
    }

    private fun rutaOpf(xml: ByteArray): String? {
        val p = parser(xml)
        while (p.next() != XmlPullParser.END_DOCUMENT) {
            if (p.eventType == XmlPullParser.START_TAG && p.name == "rootfile") {
                return p.getAttributeValue(null, "full-path")
            }
        }
        return null
    }

    private fun leerOpf(xml: ByteArray, carpeta: String): Datos {
        var titulo: String? = null
        var autor: String? = null
        var idPortada: String? = null
        var hrefPortada: String? = null
        val manifest = mutableMapOf<String, String>()

        val p = parser(xml)
        while (p.next() != XmlPullParser.END_DOCUMENT) {
            if (p.eventType != XmlPullParser.START_TAG) continue
            when (p.name) {
                "title" -> if (titulo == null) titulo = p.nextText().trim().ifEmpty { null }
                "creator" -> if (autor == null) autor = p.nextText().trim().ifEmpty { null }
                "meta" -> if (p.getAttributeValue(null, "name") == "cover") idPortada = p.getAttributeValue(null, "content")
                "item" -> {
                    val id = p.getAttributeValue(null, "id") ?: continue
                    val href = p.getAttributeValue(null, "href") ?: continue
                    manifest[id] = href
                    val propiedades = p.getAttributeValue(null, "properties")?.split(' ').orEmpty()
                    if ("cover-image" in propiedades) hrefPortada = href
                }
            }
        }
        val portada = (hrefPortada ?: idPortada?.let(manifest::get))?.let { resolverRuta(carpeta, it) }
        return Datos(titulo, autor, portada)
    }
}

/**
 * Une la carpeta del .opf con un href relativo y quita los "." y "..":
 * ("OEBPS/texto", "../img/portada%201.jpg") → "OEBPS/img/portada 1.jpg".
 */
internal fun resolverRuta(carpeta: String, href: String): String {
    val partes = ArrayDeque<String>()
    // URLDecoder convertiría un "+" en espacio, pero en un href "+" es un "+" de verdad.
    val decodificado = URLDecoder.decode(href.substringBefore('#').replace("+", "%2B"), "UTF-8")
    for (parte in (carpeta.split('/') + decodificado.split('/'))) {
        when (parte) {
            "", "." -> Unit
            ".." -> partes.removeLastOrNull()
            else -> partes.addLast(parte)
        }
    }
    return partes.joinToString("/")
}
