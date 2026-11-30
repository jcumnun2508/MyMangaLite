package com.mymangalite.ui.library

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.mymangalite.ui.AppMenuItem

/**
 * Barra superior mientras hay obras seleccionadas (pulsación larga en la biblioteca).
 * Arriba solo Imagen (portada) y Valorar, que van con una obra; el resto, en el menú.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibrarySelectionBar(
    count: Int,
    onClose: () -> Unit,
    onSelectAll: () -> Unit,
    onInvert: () -> Unit,
    onSelectLibrary: () -> Unit,
    onImage: (() -> Unit)?,
    onRate: (() -> Unit)?,
    onCategories: () -> Unit,
    onEdit: (() -> Unit)?,
    onDelete: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    TopAppBar(
        title = { Text("$count", maxLines = 1) },
        navigationIcon = {
            IconButton(onClick = onClose) { Icon(Icons.Default.Close, contentDescription = "Cancelar selección") }
        },
        actions = {
            // Imagen y Valorar siempre ocupan su sitio (desactivados con varias obras) para que no se muevan.
            TextButton(onClick = { onImage?.invoke() }, enabled = onImage != null) { Text("Imagen") }
            TextButton(onClick = { onRate?.invoke() }, enabled = onRate != null) { Text("Valorar") }
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, contentDescription = "Más") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    AppMenuItem(text = { Text("Categorías") }, onClick = { onCategories(); menu = false })
                    if (onEdit != null) {
                        AppMenuItem(text = { Text("Editar") }, onClick = { onEdit(); menu = false })
                    }
                    AppMenuItem(text = { Text("Quitar") }, onClick = { onDelete(); menu = false })
                    HorizontalDivider()
                    AppMenuItem(text = { Text("Seleccionar todo") }, onClick = { onSelectAll(); menu = false })
                    AppMenuItem(text = { Text("Invertir selección") }, onClick = { onInvert(); menu = false })
                    AppMenuItem(
                        text = { Text("Seleccionar toda la biblioteca") },
                        onClick = { onSelectLibrary(); menu = false },
                    )
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        windowInsets = WindowInsets(0),
    )
}
