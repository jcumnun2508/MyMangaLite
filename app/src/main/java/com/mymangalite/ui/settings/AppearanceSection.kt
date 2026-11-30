package com.mymangalite.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mymangalite.ui.theme.AppearancePrefs
import com.mymangalite.ui.theme.presetColors
import kotlin.math.roundToInt

/**
 * Colores de texto y de iconos. Al pulsar un círculo se guarda en AppearancePrefs y, como el tema
 * observa ese StateFlow, toda la app cambia de color al momento.
 */
@Composable
fun AppearanceSection() {
    val prefs = AppearancePrefs.get(LocalContext.current)
    val appearance by prefs.state.collectAsStateWithLifecycle()

    Text("Color del texto", style = MaterialTheme.typography.bodyMedium)
    ColorPicker(appearance.textColor, prefs::setTextColor)
    Text("Color de iconos, botones, menús, títulos y búsqueda", style = MaterialTheme.typography.bodyMedium)
    ColorPicker(appearance.iconColor, prefs::setIconColor)
    Text(
        "Si un color apenas se ve sobre el fondo del tema, se oscurece o aclara un poco.",
        style = MaterialTheme.typography.bodySmall,
    )
}

/**
 * Fila de círculos de color que salta de línea cuando no cabe (FlowRow).
 * El último círculo abre la paleta RGB para elegir cualquier otro color.
 */
@Composable
private fun ColorPicker(selected: Color?, onSelect: (Color?) -> Unit) {
    // rememberSaveable: si giras el móvil con la paleta abierta, sigue abierta.
    var customOpen by rememberSaveable { mutableStateOf(false) }
    // Color propio elegido con la paleta (no es ninguno de los predefinidos).
    val custom = selected?.takeIf { s -> presetColors.none { it.second == s } }

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        presetColors.forEach { (name, color) ->
            ColorCircle(
                color = color ?: MaterialTheme.colorScheme.surfaceVariant,
                selected = color == selected,
                label = name,
                onClick = { onSelect(color) },
            ) {
                // «A» marca el color del tema, que cambia con el modo claro u oscuro.
                if (color == null) Text("A", style = MaterialTheme.typography.labelLarge)
            }
        }
        // Paleta RGB: el círculo muestra el color propio si hay uno elegido.
        ColorCircle(
            color = custom ?: MaterialTheme.colorScheme.surfaceVariant,
            selected = custom != null,
            label = "Elegir color RGB",
            onClick = { customOpen = true },
        ) {
            if (custom == null) Text("RGB", style = MaterialTheme.typography.labelSmall)
        }
    }

    if (customOpen) {
        RgbColorDialog(
            initial = selected ?: Color(0xFF00E5FF),
            onPick = { onSelect(it); customOpen = false },
            onDismiss = { customOpen = false },
        )
    }
}

/** Paleta RGB: muestra del color, una barra por canal (rojo, verde, azul) y su código hexadecimal. */
@Composable
private fun RgbColorDialog(initial: Color, onPick: (Color) -> Unit, onDismiss: () -> Unit) {
    // Color guarda cada canal como 0..1; para las barras usamos 0..255, como en el código #RRGGBB.
    var r by rememberSaveable { mutableIntStateOf((initial.red * 255).roundToInt()) }
    var g by rememberSaveable { mutableIntStateOf((initial.green * 255).roundToInt()) }
    var b by rememberSaveable { mutableIntStateOf((initial.blue * 255).roundToInt()) }
    var hex by rememberSaveable { mutableStateOf(toHex(r, g, b)) }
    val color = Color(r, g, b)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Color RGB") },
        textContentColor = MaterialTheme.colorScheme.onSurface,
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    color = color,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {}
                // Al mover una barra se actualiza también el código, y al revés.
                ChannelSlider("R", r, Color(0xFFFF1744)) { r = it; hex = toHex(r, g, b) }
                ChannelSlider("G", g, Color(0xFF00E676)) { g = it; hex = toHex(r, g, b) }
                ChannelSlider("B", b, Color(0xFF2979FF)) { b = it; hex = toHex(r, g, b) }
                OutlinedTextField(
                    value = hex,
                    onValueChange = { text ->
                        hex = text
                        // Mientras el código esté a medio escribir no es válido y no se toca nada.
                        parseHex(text)?.let { (nr, ng, nb) -> r = nr; g = ng; b = nb }
                    },
                    label = { Text("Código (#RRGGBB)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = { TextButton(onClick = { onPick(color) }) { Text("Usar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
private fun ChannelSlider(label: String, value: Int, tint: Color, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.width(20.dp))
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.roundToInt()) },
            valueRange = 0f..255f,
            colors = SliderDefaults.colors(thumbColor = tint, activeTrackColor = tint),
            modifier = Modifier.weight(1f),
        )
        Text(value.toString(), modifier = Modifier.width(36.dp).padding(start = 8.dp))
    }
}

/** (255, 23, 68) → «#FF1744». */
internal fun toHex(r: Int, g: Int, b: Int) = "#%02X%02X%02X".format(r, g, b)

/** «#12AB34» o «12ab34» → (r, g, b); null si no es un color válido. */
internal fun parseHex(text: String): Triple<Int, Int, Int>? {
    val clean = text.trim().removePrefix("#")
    if (clean.length != 6) return null
    val value = clean.toIntOrNull(16) ?: return null
    // Cada canal son 8 bits: se desplazan y se quedan solo los 8 de abajo (and 0xFF).
    return Triple(value shr 16 and 0xFF, value shr 8 and 0xFF, value and 0xFF)
}

/** Un círculo de 36 dp; el elegido lleva un borde más grueso en el color de iconos. */
@Composable
internal fun ColorCircle(
    color: Color,
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit = {},
) {
    Surface(
        shape = CircleShape,
        color = color,
        border = BorderStroke(
            if (selected) 3.dp else 1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        ),
        modifier = Modifier.size(36.dp).clickable(onClickLabel = label, onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) { content() }
    }
}
