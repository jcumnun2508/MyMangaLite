package com.mymangalite.domain.usecase

import com.mymangalite.domain.repository.ObraRepository
import com.mymangalite.domain.source.MangaSource
import com.mymangalite.domain.source.Portadas

/** [ids]: las obras añadidas, para ofrecer después ponerlas en categorías. */
data class ResultadoImportacion(
    val anadidas: Int,
    val repetidas: Int,
    val noValidas: Int,
    val ids: List<Long> = emptyList(),
)

/**
 * Importa varios archivos a la vez: los lee con [fuente], los guarda con [obras]
 * y les genera la portada con [portadas].
 */
class ImportarObras(
    private val fuente: MangaSource,
    private val obras: ObraRepository,
    private val portadas: Portadas,
) {
    suspend operator fun invoke(uris: List<String>): ResultadoImportacion {
        val ids = mutableListOf<Long>()
        var repetidas = 0
        var noValidas = 0
        for (uri in uris) {
            if (obras.buscarPorUri(uri) != null) {
                repetidas++
                continue
            }
            val obra = fuente.leer(uri)
            if (obra == null) {
                noValidas++
                continue
            }
            val id = obras.anadir(obra)
            if (id == null) {
                repetidas++
                continue
            }
            ids += id
            // La portada se nombra con el id, así que va después de insertar la fila.
            portadas.generar(obra.copy(id = id))?.let { ruta ->
                obras.actualizar(obra.copy(id = id, portada = ruta))
            }
        }
        return ResultadoImportacion(ids.size, repetidas, noValidas, ids)
    }
}
