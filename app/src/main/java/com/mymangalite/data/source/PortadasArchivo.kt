package com.mymangalite.data.source

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import com.mymangalite.domain.model.Formato
import com.mymangalite.domain.model.Obra
import com.mymangalite.domain.source.Portadas
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Portadas como JPG en files/portadas/, solo con lo que trae Android (PdfRenderer, BitmapFactory, ZIP). */
class PortadasArchivo(private val context: Context) : Portadas {

    private val carpeta: File get() = File(context.filesDir, "portadas").apply { mkdirs() }

    override suspend fun generar(obra: Obra): String? = withContext(Dispatchers.IO) {
        runCatching {
            val uri = Uri.parse(obra.uri)
            val imagen = when (obra.formato) {
                Formato.PDF -> primeraPaginaPdf(uri)
                Formato.CBZ -> {
                    val zip = ArchivoZip(context, uri)
                    ArchivoZip.imagenesEnOrden(zip.nombres()).firstOrNull()?.let(zip::leer)?.let { reducir(it, TAMANO) }
                }
                Formato.EPUB -> {
                    val zip = ArchivoZip(context, uri)
                    Epub.leer(zip).portada?.let(zip::leer)?.let { reducir(it, TAMANO) }
                }
            }
            imagen?.let { guardar(it, "${obra.id}.jpg") }
        }.getOrNull()
    }

    override suspend fun guardarPropia(obraId: Long, imagenUri: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = context.contentResolver.openInputStream(Uri.parse(imagenUri))?.use { it.readBytes() }
                ?: return@runCatching null
            val imagen = reducir(bytes, TAMANO_PROPIA) ?: return@runCatching null
            // Nombre nuevo cada vez: la imagen en caché de la anterior no se confunde con esta.
            guardar(imagen, "$obraId-${System.currentTimeMillis()}.jpg")
        }.getOrNull()
    }

    override suspend fun borrar(ruta: String) {
        withContext(Dispatchers.IO) {
            val archivo = File(ruta)
            // Solo se borra lo que esté en nuestra carpeta de portadas.
            if (archivo.parentFile?.canonicalPath == carpeta.canonicalPath) archivo.delete()
        }
    }

    /** PdfRenderer (incluido en Android) dibuja la primera página en un Bitmap blanco. */
    private fun primeraPaginaPdf(uri: Uri): Bitmap? =
        context.contentResolver.openFileDescriptor(uri, "r")?.use { fd ->
            PdfRenderer(fd).use { pdf ->
                if (pdf.pageCount == 0) return@use null
                pdf.openPage(0).use { pagina ->
                    val escala = TAMANO.toFloat() / pagina.width
                    val alto = (pagina.height * escala).toInt().coerceAtLeast(1)
                    Bitmap.createBitmap(TAMANO, alto, Bitmap.Config.ARGB_8888).also { bitmap ->
                        bitmap.eraseColor(Color.WHITE)
                        pagina.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    }
                }
            }
        }

    /**
     * Decodifica la imagen a un tamaño cercano a [ancho]: primero lee solo las medidas
     * (inJustDecodeBounds) y luego la carga reducida (inSampleSize), para no gastar memoria
     * cargando una página de 3000 px para una miniatura.
     */
    private fun reducir(bytes: ByteArray, ancho: Int): Bitmap? {
        val medidas = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, medidas)
        var muestra = 1
        while (medidas.outWidth / (muestra * 2) >= ancho) muestra *= 2
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = muestra })
    }

    private fun guardar(imagen: Bitmap, nombre: String): String {
        val archivo = File(carpeta, nombre)
        archivo.outputStream().use { imagen.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        return archivo.path
    }

    private companion object {
        const val TAMANO = 400
        const val TAMANO_PROPIA = 600
    }
}
