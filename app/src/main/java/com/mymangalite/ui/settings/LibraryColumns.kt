package com.mymangalite.ui.settings

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Obras por fila en la biblioteca (1-4). Mismo patrón que AppearancePrefs: SharedPreferences
 * para que se guarde y StateFlow para que la biblioteca (Fase 3) se redibuje al cambiarlo.
 */
class LibraryColumns private constructor(context: Context) {
    private val prefs = context.getSharedPreferences("library", Context.MODE_PRIVATE)
    private val _columns = MutableStateFlow(load())
    val columns: StateFlow<Int> = _columns.asStateFlow()

    fun set(columns: Int) {
        // coerceIn: aunque llegue un 0 o un 9, se guarda un valor válido.
        val valid = columns.coerceIn(1, MAX)
        prefs.edit().putInt(KEY, valid).apply()
        _columns.value = valid
    }

    private fun load() = prefs.getInt(KEY, DEFAULT).coerceIn(1, MAX)

    companion object {
        private const val KEY = "library_columns"
        const val DEFAULT = 3
        const val MAX = 4

        @Volatile private var instance: LibraryColumns? = null

        fun get(context: Context): LibraryColumns =
            instance ?: synchronized(this) {
                instance ?: LibraryColumns(context.applicationContext).also { instance = it }
            }
    }
}

/** Selector de obras por fila para Ajustes: un chip por cada opción, marcado el elegido. */
@Composable
fun LibraryColumnsSection() {
    val prefs = LibraryColumns.get(LocalContext.current)
    val columns by prefs.columns.collectAsStateWithLifecycle()
    Text("Obras por fila en la biblioteca", style = MaterialTheme.typography.bodyMedium)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        (1..LibraryColumns.MAX).forEach { n ->
            FilterChip(selected = columns == n, onClick = { prefs.set(n) }, label = { Text("$n") })
        }
    }
}
