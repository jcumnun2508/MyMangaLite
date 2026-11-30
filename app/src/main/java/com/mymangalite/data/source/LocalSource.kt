package com.mymangalite.data.source

import android.content.Context
import android.content.Intent
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.OpenableColumns
import com.mymangalite.domain.model.Formato
import com.mymangalite.domain.model.Obra
import com.mymangalite.domain.source.MangaSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Obras que son archivos del móvil, elegidos con el selector del sistema. */
class LocalSource(private val context: Context) : MangaSource {

    override suspend fun leer(uri: String): Obra? = withContext(Dispatchers.IO) {
        val archivo = Uri.parse(uri)
        val nombre = nombreVisible(archivo) ?: archivo.lastPathSegment ?: return@withContext null
        val formato = Formato.deNombre(nombre) ?: return@withContext null

        // Sin esto, el permiso para leer el archivo caduca al cerrar la app.
        runCatching {
            context.contentResolver.takePersistableUriPermission(archivo, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val obra = Obra(titulo = nombre.substringBeforeLast('.'), uri = uri, formato = formato)
        // Si el archivo está dañado se importa igual, con lo que se sabe por el nombre.
        runCatching { completar(obra, archivo) }.getOrDefault(obra)
    }

    /** Lo que solo se sabe abriendo el archivo: páginas (PDF, CBZ) o título y autor (EPUB). */
    private fun completar(obra: Obra, uri: Uri): Obra = when (obra.formato) {
        Formato.PDF -> context.contentResolver.openFileDescriptor(uri, "r")?.use { fd ->
            PdfRenderer(fd).use { obra.copy(totalPaginas = it.pageCount) }
        } ?: obra
        Formato.CBZ -> obra.copy(totalPaginas = ArchivoZip.imagenesEnOrden(ArchivoZip(context, uri).nombres()).size)
        Formato.EPUB -> Epub.leer(ArchivoZip(context, uri)).let { datos ->
            obra.copy(titulo = datos.titulo ?: obra.titulo, autor = datos.autor)
        }
    }

    /** El nombre real del archivo ("Tomo 1.cbz"); la uri content:// no lo trae. */
    private fun nombreVisible(uri: Uri): String? =
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        }
}
