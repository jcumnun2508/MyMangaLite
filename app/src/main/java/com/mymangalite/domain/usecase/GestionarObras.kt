package com.mymangalite.domain.usecase

import com.mymangalite.domain.repository.ObraRepository
import com.mymangalite.domain.source.Portadas

/**
 * Portada propia: el usuario elige una imagen o vuelve a la del archivo.
 * La fila (columnas portada y portada_propia) y el JPG tienen que cambiar juntos,
 * por eso esto no lo hace la pantalla sino un caso de uso que conoce los dos.
 */
class GestionarPortada(
    private val obras: ObraRepository,
    private val portadas: Portadas,
) {
    /** false si la imagen no se pudo leer. */
    suspend fun cambiar(obraId: Long, imagenUri: String): Boolean {
        val obra = obras.obtener(obraId) ?: return false
        val nueva = portadas.guardarPropia(obraId, imagenUri) ?: return false
        obras.actualizar(obra.copy(portada = nueva, portadaPropia = true))
        obra.portada?.takeIf { it != nueva }?.let { portadas.borrar(it) }
        return true
    }

    suspend fun restaurar(obraId: Long) {
        val obra = obras.obtener(obraId) ?: return
        val anterior = obra.portada
        val original = portadas.generar(obra)
        obras.actualizar(obra.copy(portada = original, portadaPropia = false))
        anterior?.takeIf { it != original }?.let { portadas.borrar(it) }
    }
}

/** Quita obras de la biblioteca: sus filas (y, en cascada, sus categorías) y sus portadas. El archivo original no se toca. */
class QuitarObras(
    private val obras: ObraRepository,
    private val portadas: Portadas,
) {
    suspend operator fun invoke(ids: Collection<Long>) {
        val rutas = ids.mapNotNull { obras.obtener(it)?.portada }
        obras.eliminar(ids)
        rutas.forEach { portadas.borrar(it) }
    }
}
