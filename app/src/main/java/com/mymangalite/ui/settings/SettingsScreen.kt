package com.mymangalite.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mymangalite.BuildConfig
import com.mymangalite.ui.AppTopBar
import com.mymangalite.ui.library.CategoryPickerDialog

/**
 * Pestaña Ajustes. Cada sección es un título y su contenido, en una columna que se desplaza
 * (verticalScroll) porque en móviles pequeños no cabe todo.
 */
@Composable
fun SettingsScreen(vm: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory)) {
    val importando by vm.importando.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { vm.mensajes.collect { snackbar.showSnackbar(it) } }

    // Tras importar, si hay categorías, se ofrece ponerlas ya en alguna (como en la 1.0).
    val categorias by vm.categorias.collectAsStateWithLifecycle()
    val importadas by vm.importadas.collectAsStateWithLifecycle()
    if (importadas.isNotEmpty()) {
        CategoryPickerDialog(
            title = if (importadas.size == 1) "Obra importada" else "${importadas.size} obras importadas",
            subtitle = "¿En qué categorías las pongo?",
            categories = categorias,
            onCreate = vm::crearCategoria,
            onSave = vm::guardarCategoriasImportadas,
            onDismiss = vm::descartarImportadas,
        )
    }

    // Abre el selector de archivos del sistema; al volver, llama al lambda con lo elegido.
    val selector = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) vm.importar(uris)
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = { AppTopBar("Ajustes") },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Section("Apariencia")
            AppearanceSection()

            HorizontalDivider()
            Section("Biblioteca")
            LibraryColumnsSection()

            HorizontalDivider()
            Section("Extensiones")
            Proximamente()

            HorizontalDivider()
            Section("Copia de seguridad")
            Proximamente()

            HorizontalDivider()
            Section("Importar archivos")
            Text(
                "Añade a la biblioteca cómics y libros de tu móvil (CBZ, ZIP, PDF o EPUB).",
                style = MaterialTheme.typography.bodySmall,
            )
            OutlinedButton(enabled = !importando, onClick = { selector.launch(TIPOS_IMPORTABLES) }) {
                Text("+ Importar")
            }

            HorizontalDivider()
            Section("Importar de Mihon")
            Proximamente()

            HorizontalDivider()
            Section("MyAnimeList")
            Proximamente()

            HorizontalDivider()
            // BuildConfig lo genera Gradle con los datos de defaultConfig (versionName).
            Text("MyManga Lite ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.labelMedium)
        }
    }
}

/**
 * Tipos MIME que deja elegir el selector. Muchos móviles dan los CBZ como octet-stream
 * (tipo desconocido), por eso va también; luego LocalSource descarta lo que no reconozca.
 */
private val TIPOS_IMPORTABLES = arrayOf(
    "application/pdf",
    "application/epub+zip",
    "application/zip",
    "application/x-zip-compressed",
    "application/vnd.comicbook+zip",
    "application/x-cbz",
    "application/octet-stream",
)

/** Funciones de la 1.0 que aún no tiene la Lite: se ve la sección, pero sin nada detrás. */
@Composable
private fun Proximamente() {
    Text("Próximamente", style = MaterialTheme.typography.bodySmall)
}

/** Título de sección: grande y en el color de iconos (primary), como en la 1.0. */
@Composable
internal fun Section(title: String) {
    Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
}
