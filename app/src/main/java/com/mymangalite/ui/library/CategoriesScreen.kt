package com.mymangalite.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mymangalite.domain.model.Categoria
import com.mymangalite.ui.AppTopBar

private val ROW_SPACING = 4.dp

/** Pestaña Categorías de la barra de abajo: crear, renombrar, reordenar y borrar categorías. */
@Composable
fun CategoriesScreen(vm: LibraryViewModel = viewModel(factory = LibraryViewModel.Factory)) {
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = { AppTopBar("Categorías") },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (state.categorias.isEmpty()) Text("Aún no hay categorías.")
            CategoriesEditor(
                categories = state.categorias,
                onRename = vm::renameCategory,
                onReorder = vm::reorderCategories,
                onDelete = vm::deleteCategory,
            )
            NewCategoryField(vm::addCategory)
        }
    }
}

/** Lista de categorías para renombrar, reordenar arrastrando y borrar. */
@Composable
private fun CategoriesEditor(
    categories: List<Categoria>,
    onRename: (Categoria, String) -> Unit,
    onReorder: (List<Categoria>) -> Unit,
    onDelete: (Categoria) -> Unit,
) {
    var renaming by remember { mutableStateOf<Categoria?>(null) }
    var deleting by remember { mutableStateOf<Categoria?>(null) }

    // Orden local mientras se arrastra; se guarda en la BD (una transacción) al soltar.
    val order = remember { mutableStateListOf(*categories.toTypedArray()) }
    var draggingId by remember { mutableStateOf<Long?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val heights = remember { mutableStateMapOf<Long, Int>() }
    val spacing = with(LocalDensity.current) { ROW_SPACING.toPx() }
    val latestCategories by rememberUpdatedState(categories)
    val latestOnReorder by rememberUpdatedState(onReorder)

    LaunchedEffect(categories) {
        if (draggingId == null) {
            order.clear()
            order.addAll(categories)
        }
    }

    fun startDrag(id: Long) {
        draggingId = id
        dragOffset = 0f
    }

    fun drag(dy: Float) {
        val id = draggingId ?: return
        dragOffset += dy
        val i = order.indexOfFirst { it.id == id }
        if (i < 0) return
        // Al pasar media fila, la categoría cambia de sitio con la vecina.
        if (dragOffset > 0 && i < order.lastIndex) {
            val step = (heights[order[i + 1].id] ?: 0) + spacing
            if (dragOffset > step / 2) {
                order.add(i + 1, order.removeAt(i))
                dragOffset -= step
            }
        } else if (dragOffset < 0 && i > 0) {
            val step = (heights[order[i - 1].id] ?: 0) + spacing
            if (-dragOffset > step / 2) {
                order.add(i - 1, order.removeAt(i))
                dragOffset += step
            }
        }
    }

    fun endDrag() {
        draggingId = null
        dragOffset = 0f
        if (order.map { it.id } != latestCategories.map { it.id }) latestOnReorder(order.toList())
    }

    Column(verticalArrangement = Arrangement.spacedBy(ROW_SPACING)) {
        if (order.size > 1) {
            Text("Mantén pulsada una categoría o arrastra ≡ para cambiar el orden.", style = MaterialTheme.typography.bodySmall)
        }
        order.forEach { cat ->
            key(cat.id) {
                if (renaming?.id == cat.id) {
                    RenameRow(cat, onSave = { onRename(cat, it); renaming = null }, onCancel = { renaming = null })
                } else {
                    val dragging = draggingId == cat.id
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .onSizeChanged { heights[cat.id] = it.height }
                            .zIndex(if (dragging) 1f else 0f)
                            .graphicsLayer { translationY = if (dragging) dragOffset else 0f }
                            .background(
                                if (dragging) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent,
                                RoundedCornerShape(8.dp),
                            )
                            .pointerInput(cat.id) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = { _: Offset -> startDrag(cat.id) },
                                    onDragEnd = ::endDrag,
                                    onDragCancel = ::endDrag,
                                    onDrag = { change, amount -> change.consume(); drag(amount.y) },
                                )
                            },
                    ) {
                        Icon(
                            Icons.Default.Menu,
                            contentDescription = "Arrastrar",
                            modifier = Modifier
                                .padding(8.dp)
                                .pointerInput(cat.id) {
                                    detectDragGestures(
                                        onDragStart = { _: Offset -> startDrag(cat.id) },
                                        onDragEnd = ::endDrag,
                                        onDragCancel = ::endDrag,
                                        onDrag = { change, amount -> change.consume(); drag(amount.y) },
                                    )
                                },
                        )
                        Text(cat.nombre, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        IconButton(onClick = { renaming = cat }) {
                            Icon(Icons.Default.Edit, contentDescription = "Renombrar")
                        }
                        IconButton(onClick = { deleting = cat }) {
                            Icon(Icons.Default.Delete, contentDescription = "Borrar")
                        }
                    }
                }
            }
        }
    }

    deleting?.let { cat ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("¿Borrar «${cat.nombre}»?") },
            text = { Text("Las obras no se borran; solo salen de esta categoría.") },
            confirmButton = { TextButton(onClick = { onDelete(cat); deleting = null }) { Text("Borrar") } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun RenameRow(category: Categoria, onSave: (String) -> Unit, onCancel: () -> Unit) {
    var text by remember(category.id) { mutableStateOf(category.nombre) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = { onSave(text) }, enabled = text.isNotBlank()) {
            Icon(Icons.Default.Check, contentDescription = "Guardar")
        }
        IconButton(onClick = onCancel) {
            Icon(Icons.Default.Close, contentDescription = "Cancelar")
        }
    }
}
