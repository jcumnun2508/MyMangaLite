package com.mymangalite.ui.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mymangalite.domain.model.Categoria
import com.mymangalite.domain.repository.CategoriaRepository
import com.mymangalite.domain.usecase.ImportarObras
import com.mymangalite.domain.usecase.ResultadoImportacion
import com.mymangalite.ui.container
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Lógica de la pestaña Ajustes que necesita datos: importar archivos y ponerlos en categorías. */
class SettingsViewModel(
    private val importarObras: ImportarObras,
    private val categoriasRepo: CategoriaRepository,
) : ViewModel() {

    /** true mientras se importa: el botón se desactiva para no lanzarlo dos veces. */
    private val _importando = MutableStateFlow(false)
    val importando: StateFlow<Boolean> = _importando.asStateFlow()

    /** Avisos de una sola vez para el Snackbar (un Channel no los repite al girar la pantalla). */
    private val _mensajes = Channel<String>(Channel.BUFFERED)
    val mensajes = _mensajes.receiveAsFlow()

    val categorias: StateFlow<List<Categoria>> = categoriasRepo.observarCategorias()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Obras recién importadas: mientras no esté vacío se pregunta en qué categorías ponerlas. */
    private val _importadas = MutableStateFlow<Set<Long>>(emptySet())
    val importadas: StateFlow<Set<Long>> = _importadas.asStateFlow()

    fun importar(uris: List<Uri>) {
        viewModelScope.launch {
            _importando.value = true
            try {
                val resultado = importarObras(uris.map { it.toString() })
                _mensajes.send(mensajeDe(resultado))
                // Solo se pregunta si hay categorías donde ponerlas.
                if (resultado.ids.isNotEmpty() && categorias.value.isNotEmpty()) _importadas.value = resultado.ids.toSet()
            } finally {
                _importando.value = false
            }
        }
    }

    fun crearCategoria(nombre: String) {
        if (nombre.isBlank()) return
        viewModelScope.launch {
            if (categoriasRepo.crear(nombre) == null) _mensajes.send("Ya hay una categoría «${nombre.trim()}»")
        }
    }

    fun guardarCategoriasImportadas(ids: Set<Long>) {
        val obras = _importadas.value
        _importadas.value = emptySet()
        if (ids.isNotEmpty()) viewModelScope.launch { categoriasRepo.aplicar(obras, anadir = ids, quitar = emptySet()) }
    }

    fun descartarImportadas() {
        _importadas.value = emptySet()
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { SettingsViewModel(container().importarObras, container().categorias) }
        }
    }
}

/** "Importados 2 archivo(s) a la biblioteca. 1 ya estaba(n). 1 no válido(s) (CBZ, ZIP, PDF o EPUB)" */
internal fun mensajeDe(r: ResultadoImportacion): String = buildList {
    add("Importados ${r.anadidas} archivo(s) a la biblioteca")
    if (r.repetidas > 0) add("${r.repetidas} ya estaba(n)")
    if (r.noValidas > 0) add("${r.noValidas} no válido(s) (CBZ, ZIP, PDF o EPUB)")
}.joinToString(". ")
