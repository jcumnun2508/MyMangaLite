package com.mymangalite.ui.theme

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

val presetColors: List<Pair<String, Color?>> = listOf(
    "Predeterminado" to null,
    "Blanco" to Color(0xFFFFFFFF),
    "Gris" to Color(0xFF9E9E9E),
    "Negro" to Color(0xFF000000),
    "Rojo" to Color(0xFFFF1744),
    "Naranja" to Color(0xFFFF6D00),
    "Amarillo" to Color(0xFFFFEA00),
    "Verde" to Color(0xFF00E676),
    "Turquesa" to Color(0xFF00E5FF),
    "Azul" to Color(0xFF2979FF),
    "Morado" to Color(0xFFD500F9),
    "Rosa" to Color(0xFFF50057),
)

data class Appearance(
    val textColor: Color? = null,
    val iconColor: Color? = null,
)

class AppearancePrefs private constructor(context: Context) {
    private val prefs = context.getSharedPreferences("appearance", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(load())
    val state: StateFlow<Appearance> = _state.asStateFlow()

    fun setTextColor(color: Color?) = update { it.copy(textColor = color) }

    fun setIconColor(color: Color?) = update { it.copy(iconColor = color) }

    private fun update(change: (Appearance) -> Appearance) {
        val nueva = change(_state.value)
        prefs.edit()
            .putColor(KEY_TEXT, nueva.textColor)
            .putColor(KEY_ICON, nueva.iconColor)
            .apply()
        _state.value = nueva
    }

    private fun load() = Appearance(
        textColor = prefs.color(KEY_TEXT),
        iconColor = prefs.color(KEY_ICON),
    )

    private fun SharedPreferences.Editor.putColor(key: String, color: Color?) =
        if (color == null) remove(key) else putInt(key, color.toArgb())

    private fun SharedPreferences.color(key: String): Color? =
        if (contains(key)) Color(getInt(key, 0)) else null

    companion object {
        private const val KEY_TEXT = "text_color"
        private const val KEY_ICON = "icon_color"

        @Volatile private var instance: AppearancePrefs? = null

        fun get(context: Context): AppearancePrefs =
            instance ?: synchronized(this) {
                instance ?: AppearancePrefs(context.applicationContext).also { instance = it }
            }
    }
}