package com.mymangalite.ui.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mymangalite.domain.model.Categoria

/** Guarda un conjunto de ids al girar la pantalla (rememberSaveable no sabe guardar un Set solo). */
val IdSetSaver = Saver<Set<Long>, LongArray>(
    save = { it.toLongArray() },
    restore = { it.toSet() },
)

internal fun Set<Long>.toggle(id: Long) = if (id in this) this - id else this + id

/** Título de sección de los diálogos («Categorías», «Portada»). */
@Composable
fun DialogSection(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
}

/** Fila con casilla de tres estados (marcada, vacía o a medias) y el nombre de la categoría. */
@Composable
fun CategoryCheckRow(name: String, state: ToggleableState, onToggle: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onToggle),
    ) {
        TriStateCheckbox(state = state, onClick = onToggle)
        Text(
            name,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

/** Crear una categoría sin salir del diálogo. */
@Composable
fun NewCategoryField(onCreate: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            placeholder = { Text("Nueva categoría") },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = { onCreate(name); name = "" }, enabled = name.isNotBlank()) {
            Icon(Icons.Default.Add, contentDescription = "Crear categoría")
        }
    }
}

/**
 * Elegir las categorías de las obras recién importadas.
 * Empieza sin ninguna marcada; «Ahora no» las deja en «Sin categoría».
 */
@Composable
fun CategoryPickerDialog(
    title: String,
    subtitle: String?,
    categories: List<Categoria>,
    onCreate: (String) -> Unit,
    onSave: (Set<Long>) -> Unit,
    onDismiss: () -> Unit,
) {
    var selected by rememberSaveable(stateSaver = IdSetSaver) { mutableStateOf<Set<Long>>(emptySet()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        textContentColor = MaterialTheme.colorScheme.onSurface,
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                subtitle?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                DialogSection("Categorías")
                Column {
                    categories.forEach { cat ->
                        CategoryCheckRow(
                            cat.nombre,
                            if (cat.id in selected) ToggleableState.On else ToggleableState.Off,
                        ) { selected = selected.toggle(cat.id) }
                    }
                }
                NewCategoryField(onCreate)
            }
        },
        confirmButton = { TextButton(onClick = { onSave(selected) }) { Text("Guardar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Ahora no") } },
    )
}

/**
 * Categorías de varias obras a la vez. Casilla marcada = todas están en la categoría,
 * vacía = ninguna, guion = solo algunas (si no se toca, se queda como está).
 */
@Composable
fun BulkCategoriesDialog(
    count: Int,
    categories: List<Categoria>,
    loadCounts: suspend () -> Map<Long, Int>,
    onCreate: (String) -> Unit,
    onSave: (checked: Set<Long>, unchecked: Set<Long>) -> Unit,
    onDismiss: () -> Unit,
) {
    var checked by rememberSaveable(stateSaver = IdSetSaver) { mutableStateOf<Set<Long>>(emptySet()) }
    var mixed by rememberSaveable(stateSaver = IdSetSaver) { mutableStateOf<Set<Long>>(emptySet()) }
    // Al girar la pantalla se conservan las marcas en lugar de volver a leerlas de la BD.
    var loaded by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!loaded) {
            val counts = loadCounts()
            checked = counts.filterValues { it >= count }.keys
            mixed = counts.filterValues { it in 1 until count }.keys
            loaded = true
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (count == 1) "Categorías" else "Categorías de $count obras") },
        textContentColor = MaterialTheme.colorScheme.onSurface,
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                categories.forEach { cat ->
                    CategoryCheckRow(
                        cat.nombre,
                        when (cat.id) {
                            in mixed -> ToggleableState.Indeterminate
                            in checked -> ToggleableState.On
                            else -> ToggleableState.Off
                        },
                    ) {
                        mixed = mixed - cat.id
                        checked = checked.toggle(cat.id)
                    }
                }
                NewCategoryField(onCreate)
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val ids = categories.mapTo(mutableSetOf()) { it.id }
                    onSave(checked intersect ids, ids - checked - mixed)
                },
                enabled = loaded,
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
fun ConfirmDeleteDialog(count: Int, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("¿Quitar $count obra(s)?") },
        text = { Text("Se quitan de la biblioteca con sus categorías y portada propia. Los archivos originales no se borran.") },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Quitar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

/** Nota del 1 al 10, solo en el móvil (columna valoracion). */
@Composable
fun RatingDialog(current: Int?, onRate: (Int?) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tu nota") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(1..5, 6..10).forEach { range ->
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        range.forEach { n ->
                            FilterChip(selected = current == n, onClick = { onRate(n) }, label = { Text("$n") })
                        }
                    }
                }
                TextButton(onClick = { onRate(null) }) { Text("Quitar nota") }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } },
    )
}
