package com.mymangalite.ui.library

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mymangalite.domain.model.Asignacion
import com.mymangalite.domain.model.Categoria
import com.mymangalite.domain.model.Obra
import com.mymangalite.domain.repository.CategoriaRepository
import com.mymangalite.domain.repository.ObraRepository
import com.mymangalite.domain.usecase.GestionarPortada
import com.mymangalite.domain.usecase.QuitarObras
import com.mymangalite.ui.container
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Pestaña de la biblioteca: una categoría, o null para las obras sin categoría. */
data class LibraryTab(val categoria: Categoria?, val obras: List<Obra>) {
    val title: String get() = categoria?.nombre ?: "Sin categoría"

    /** Clave estable (id de la categoría): si aparece o desaparece "Sin categoría", no se salta de pestaña. */
    val key: Long get() = categoria?.id ?: UNCATEGORIZED_KEY
}

const val UNCATEGORIZED_KEY = -1L

data class LibraryState(
    val tabs: List<LibraryTab> = listOf(LibraryTab(null, emptyList())),
    val categorias: List<Categoria> = emptyList(),
    /** Todas las obras, estén o no en una categoría. */
    val todas: List<Obra> = emptyList(),
)

/**
 * ViewModel de la Biblioteca y de la pestaña Categorías. Junta los tres Flow de los repositorios
 * (obras, categorías y asignaciones) en un solo estado: cada vez que se escribe en la BD,
 * los tres vuelven a leer y la pantalla se redibuja sola.
 */
class LibraryViewModel(
    private val obras: ObraRepository,
    private val categorias: CategoriaRepository,
    private val gestionarPortada: GestionarPortada,
    private val quitarObras: QuitarObras,
) : ViewModel() {

    val state: StateFlow<LibraryState> =
        combine(obras.observarObras(), categorias.observarCategorias(), categorias.observarAsignaciones(), ::buildLibraryState)
            // WhileSubscribed(5_000): deja de leer la BD 5 s después de que nadie mire (y aguanta un giro de pantalla).
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryState())

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    private fun avisar(texto: String) {
        viewModelScope.launch { _messages.send(texto) }
    }

    /** El lector es la Fase 4; mientras, tocar una obra solo lo avisa. */
    @Suppress("UNUSED_PARAMETER")
    fun open(obra: Obra) = avisar("Lector: próximamente")

    fun addCategory(nombre: String) {
        if (nombre.isBlank()) return
        viewModelScope.launch {
            // La BD rechaza el nombre repetido (UNIQUE COLLATE NOCASE) y el repositorio devuelve null.
            if (categorias.crear(nombre) == null) _messages.send("Ya hay una categoría «${nombre.trim()}»")
        }
    }

    fun renameCategory(categoria: Categoria, nombre: String) {
        if (nombre.isBlank()) return
        viewModelScope.launch {
            if (!categorias.renombrar(categoria.id, nombre)) _messages.send("Ya hay una categoría «${nombre.trim()}»")
        }
    }

    fun reorderCategories(enOrden: List<Categoria>) {
        viewModelScope.launch { categorias.reordenar(enOrden.map { it.id }) }
    }

    fun deleteCategory(categoria: Categoria) {
        viewModelScope.launch { categorias.eliminar(categoria.id) }
    }

    suspend fun categoryIdsFor(obraId: Long): Set<Long> = categorias.categoriasDe(obraId)

    fun setCategories(obraId: Long, ids: Set<Long>) {
        viewModelScope.launch { categorias.asignar(obraId, ids) }
    }

    /** Varias obras a la vez: [marcadas] se ponen a todas, [desmarcadas] se quitan; las que quedan a medias no se tocan. */
    fun applyCategories(obraIds: Set<Long>, marcadas: Set<Long>, desmarcadas: Set<Long>) {
        viewModelScope.launch { categorias.aplicar(obraIds, marcadas, desmarcadas) }
    }

    /** En cuántas de las obras está cada categoría, para marcar las casillas (todas, ninguna o algunas). */
    suspend fun categoryCounts(obraIds: Set<Long>): Map<Long, Int> =
        obraIds.flatMap { categorias.categoriasDe(it) }.groupingBy { it }.eachCount()

    fun deleteItems(ids: Set<Long>) {
        viewModelScope.launch {
            quitarObras(ids)
            _messages.send("${ids.size} obra(s) quitadas de la biblioteca")
        }
    }

    fun setCover(obraId: Long, imagen: Uri) {
        viewModelScope.launch {
            if (!gestionarPortada.cambiar(obraId, imagen.toString())) _messages.send("No se pudo cambiar la portada")
        }
    }

    fun resetCover(obraId: Long) {
        viewModelScope.launch { gestionarPortada.restaurar(obraId) }
    }

    /** [nota] del 1 al 10, o null para quitarla. */
    fun rate(obraId: Long, nota: Int?) {
        viewModelScope.launch { obras.valorar(obraId, nota) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val c = container()
                LibraryViewModel(c.obras, c.categorias, c.gestionarPortada, c.quitarObras)
            }
        }
    }
}

/**
 * Reparte las obras en pestañas. Está fuera del ViewModel para poder probarlo sin Android.
 * "Sin categoría" va siempre la primera y solo sale si hay obras sin categoría
 * (o si aún no hay ninguna categoría, para que la biblioteca tenga al menos una pestaña).
 */
internal fun buildLibraryState(
    obras: List<Obra>,
    categorias: List<Categoria>,
    asignaciones: List<Asignacion>,
): LibraryState {
    val porCategoria = asignaciones.groupBy({ it.categoriaId }, { it.obraId })
    val conCategoria = asignaciones.mapTo(HashSet()) { it.obraId }
    val sinCategoria = obras.filter { it.id !in conCategoria }
    val primera = LibraryTab(null, sinCategoria).takeIf { categorias.isEmpty() || sinCategoria.isNotEmpty() }
    val tabs = listOfNotNull(primera) + categorias.map { cat ->
        val ids = porCategoria[cat.id].orEmpty().toSet()
        LibraryTab(cat, obras.filter { it.id in ids })
    }
    return LibraryState(tabs, categorias, obras)
}
