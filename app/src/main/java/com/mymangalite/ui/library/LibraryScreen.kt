package com.mymangalite.ui.library

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mymangalite.domain.model.Categoria
import com.mymangalite.domain.model.Formato
import com.mymangalite.domain.model.Obra
import com.mymangalite.ui.AppTopBar
import com.mymangalite.ui.ImagenPortada
import com.mymangalite.ui.settings.LibraryColumns
import com.mymangalite.ui.theme.LocalAccent

/** Ancho mínimo de una pestaña de categoría antes de pasar a pestañas desplazables. */
private val MIN_TAB_WIDTH = 112.dp

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LibraryScreen(vm: LibraryViewModel = viewModel(factory = LibraryViewModel.Factory)) {
    val state by vm.state.collectAsStateWithLifecycle()
    val columns by LibraryColumns.get(LocalContext.current).columns.collectAsStateWithLifecycle()
    // La pestaña se guarda por id de categoría: si aparece o desaparece "Sin categoría" no salta a otra.
    var selectedKey by rememberSaveable { mutableLongStateOf(UNCATEGORIZED_KEY) }
    val tabIndex = state.tabs.indexOfFirst { it.key == selectedKey }.takeIf { it >= 0 } ?: 0
    val tab = state.tabs[tabIndex]

    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    val snackbar = remember { SnackbarHostState() }

    // Multiselección: pulsación larga selecciona; con algo seleccionado, un toque marca o desmarca.
    // Se guarda al girar la pantalla, igual que los diálogos abiertos.
    var selection by rememberSaveable(stateSaver = IdSetSaver) { mutableStateOf<Set<Long>>(emptySet()) }
    var bulkCategories by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var ratingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var coverFor by rememberSaveable { mutableStateOf<Long?>(null) }
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val id = coverFor
        if (uri != null && id != null) {
            vm.setCover(id, uri)
            selection = emptySet()
        }
        coverFor = null
    }
    // Si se quita una obra seleccionada (o la borra otra pantalla), sale sola de la selección.
    val selectedItems = state.todas.filter { it.id in selection }
    val tabIds = tab.obras.map { it.id }
    BackHandler(enabled = selection.isNotEmpty()) { selection = emptySet() }

    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            if (selection.isNotEmpty()) {
                LibrarySelectionBar(
                    count = selectedItems.size,
                    onClose = { selection = emptySet() },
                    onSelectAll = { selection = selection + tabIds },
                    onInvert = { selection = (selection - tabIds.toSet()) + tabIds.filter { it !in selection } },
                    onSelectLibrary = { selection = state.todas.mapTo(mutableSetOf()) { it.id } },
                    onImage = selectedItems.singleOrNull()?.let { obra ->
                        {
                            coverFor = obra.id
                            coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    },
                    onRate = selectedItems.singleOrNull()?.let { obra -> { ratingId = obra.id } },
                    // Con una sola obra, el diálogo completo: categorías arriba y portada abajo.
                    onCategories = {
                        val single = selectedItems.singleOrNull()
                        if (single != null) editingId = single.id else bulkCategories = true
                    },
                    onEdit = selectedItems.singleOrNull()?.let { obra -> { editingId = obra.id } },
                    onDelete = { confirmDelete = true },
                )
            } else {
                AppTopBar("Biblioteca")
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (state.tabs.size > 1) {
                CategoryTabs(state.tabs, tabIndex, onSelect = { selectedKey = state.tabs[it].key })
            }
            if (tab.obras.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text("Importa un CBZ, PDF o EPUB desde Ajustes", style = MaterialTheme.typography.bodyLarge)
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    modifier = Modifier.fillMaxSize(),
                    // contentPadding en vez de padding: el borde de selección de los bordes de la cuadrícula no se recorta.
                    contentPadding = PaddingValues(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(tab.obras, key = { it.id }) { obra ->
                        val isSelected = obra.id in selection
                        val selectionColor = MaterialTheme.colorScheme.primary
                        LibraryCard(
                            obra = obra,
                            modifier = Modifier
                                .combinedClickable(
                                    onClick = {
                                        if (selection.isEmpty()) vm.open(obra) else selection = selection.toggle(obra.id)
                                    },
                                    onLongClick = { selection = selection.toggle(obra.id) },
                                )
                                // El borde de selección se dibuja por fuera de la tarjeta, en el hueco entre portadas:
                                // no tapa la portada ni el título y no cambia el tamaño de la cuadrícula.
                                .drawWithContent {
                                    drawContent()
                                    if (isSelected) {
                                        val stroke = 3.dp.toPx()
                                        val out = 1.dp.toPx() + stroke / 2
                                        drawRoundRect(
                                            color = selectionColor,
                                            topLeft = Offset(-out, -out),
                                            size = Size(size.width + 2 * out, size.height + 2 * out),
                                            cornerRadius = CornerRadius(12.dp.toPx()),
                                            style = Stroke(stroke),
                                        )
                                    }
                                },
                        )
                    }
                }
            }
        }
    }

    if (bulkCategories) {
        val ids = selectedItems.mapTo(mutableSetOf()) { it.id }
        BulkCategoriesDialog(
            count = ids.size,
            categories = state.categorias,
            loadCounts = { vm.categoryCounts(ids) },
            onCreate = vm::addCategory,
            onSave = { on, off -> vm.applyCategories(ids, on, off); bulkCategories = false; selection = emptySet() },
            onDismiss = { bulkCategories = false },
        )
    }
    if (confirmDelete) {
        ConfirmDeleteDialog(
            count = selectedItems.size,
            onConfirm = {
                vm.deleteItems(selectedItems.mapTo(mutableSetOf()) { it.id })
                confirmDelete = false
                selection = emptySet()
            },
            onDismiss = { confirmDelete = false },
        )
    }
    ratingId?.let { id -> state.todas.firstOrNull { it.id == id } }?.let { obra ->
        RatingDialog(
            current = obra.valoracion,
            onRate = { nota -> vm.rate(obra.id, nota); ratingId = null; selection = emptySet() },
            onDismiss = { ratingId = null; selection = emptySet() },
        )
    }
    // Versión más reciente de la obra, por si cambia la portada con el diálogo abierto.
    editingId?.let { id -> state.todas.firstOrNull { it.id == id } }?.let { obra ->
        ItemDialog(
            obra = obra,
            categories = state.categorias,
            loadSelected = { vm.categoryIdsFor(obra.id) },
            onCreateCategory = vm::addCategory,
            onSave = { ids -> vm.setCategories(obra.id, ids); editingId = null; selection = emptySet() },
            onPickCover = { uri -> vm.setCover(obra.id, uri) },
            onResetCover = { vm.resetCover(obra.id) },
            onDismiss = { editingId = null },
        )
    }
}

/** Pestañas a todo el ancho si caben; desplazables si hay muchas categorías. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryTabs(tabs: List<LibraryTab>, selected: Int, onSelect: (Int) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val content: @Composable () -> Unit = {
            tabs.forEachIndexed { i, t ->
                Tab(
                    selected = i == selected,
                    onClick = { onSelect(i) },
                    // Nombre de la categoría en el color de texto; la raya de la elegida, en el de botones.
                    selectedContentColor = MaterialTheme.colorScheme.onSurface,
                    unselectedContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    text = { Text(t.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }
        }
        if (maxWidth >= MIN_TAB_WIDTH * tabs.size) {
            PrimaryTabRow(selectedTabIndex = selected) { content() }
        } else {
            PrimaryScrollableTabRow(selectedTabIndex = selected, edgePadding = 0.dp) { content() }
        }
    }
}

/** Progreso de la obra: fracción y texto ("12/20 págs"). Los EPUB aún no tienen total (se sabrá con el lector). */
private fun Obra.progress(): Pair<Float, String>? {
    if (totalPaginas <= 0) return null
    val leidas = ultimaPagina + 1
    val unidad = if (formato == Formato.EPUB) "caps" else "págs"
    return leidas.toFloat() / totalPaginas to "$leidas/$totalPaginas $unidad"
}

@Composable
private fun LibraryCard(obra: Obra, modifier: Modifier = Modifier) {
    val progress = obra.progress()
    Column(modifier) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            val portada = obra.portada
            if (portada != null) {
                ImagenPortada(portada, Modifier.fillMaxSize())
            } else {
                Text(obra.formato.name, style = MaterialTheme.typography.titleMedium)
            }
            progress?.let { (_, label) -> ProgressBadge(label, Modifier.align(Alignment.TopStart)) }
            obra.valoracion?.let { Badge("★ $it", Modifier.align(Alignment.TopEnd)) }
            progress?.let { (fraction, _) ->
                LinearProgressIndicator(
                    progress = { fraction.coerceIn(0f, 1f) },
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                )
            }
        }
        Text(
            obra.titulo,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
private fun Badge(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        modifier = modifier
            .padding(4.dp)
            .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(4.dp))
            .padding(horizontal = 4.dp),
    )
}

/** Contador de páginas: fondo en el color de iconos y texto blanco o negro según lo que se lea mejor. */
@Composable
private fun ProgressBadge(text: String, modifier: Modifier = Modifier) {
    val accent = LocalAccent.current
    val background = accent ?: MaterialTheme.colorScheme.primaryContainer
    val content = when {
        accent == null -> MaterialTheme.colorScheme.onPrimaryContainer
        accent.luminance() > 0.4f -> Color.Black
        else -> Color.White
    }
    Text(
        text,
        color = content,
        style = MaterialTheme.typography.labelSmall,
        modifier = modifier
            .padding(4.dp)
            .background(background, RoundedCornerShape(4.dp))
            .padding(horizontal = 4.dp),
    )
}

/** «Editar» con una sola obra: sus categorías y su portada. */
@Composable
private fun ItemDialog(
    obra: Obra,
    categories: List<Categoria>,
    loadSelected: suspend () -> Set<Long>,
    onCreateCategory: (String) -> Unit,
    onSave: (Set<Long>) -> Unit,
    onPickCover: (android.net.Uri) -> Unit,
    onResetCover: () -> Unit,
    onDismiss: () -> Unit,
) {
    var selected by rememberSaveable(stateSaver = IdSetSaver) { mutableStateOf<Set<Long>>(emptySet()) }
    // Al girar la pantalla se conservan las marcas en lugar de volver a leerlas de la BD.
    var loaded by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(obra.id) {
        if (!loaded) {
            selected = loadSelected()
            loaded = true
        }
    }
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickCover(uri)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(obra.titulo, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        textContentColor = MaterialTheme.colorScheme.onSurface,
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                obra.autor?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                DialogSection("Categorías")
                Column {
                    categories.forEach { cat ->
                        CategoryCheckRow(
                            cat.nombre,
                            if (cat.id in selected) ToggleableState.On else ToggleableState.Off,
                        ) { selected = selected.toggle(cat.id) }
                    }
                }
                NewCategoryField(onCreateCategory)
                HorizontalDivider()
                DialogSection("Portada")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) { Text("Cambiar") }
                    if (obra.portadaPropia) {
                        TextButton(onClick = onResetCover) { Text("Restaurar") }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(selected) }, enabled = loaded) { Text("Guardar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
