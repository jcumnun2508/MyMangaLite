package com.mymangalite.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MenuDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.mymangalite.ui.theme.LocalAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Opción de menú con el color de iconos elegido en Ajustes, como en la 1.0. */
@Composable
fun AppMenuItem(
    text: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: @Composable (() -> Unit)? = null,
    enabled: Boolean = true,
) {
    val accent = LocalAccent.current
    DropdownMenuItem(
        text = text,
        onClick = onClick,
        modifier = modifier,
        leadingIcon = leadingIcon,
        enabled = enabled,
        colors = if (accent == null) {
            MenuDefaults.itemColors()
        } else {
            MenuDefaults.itemColors(textColor = accent, leadingIconColor = accent)
        },
    )
}

/**
 * Portadas ya decodificadas, por ruta. Sin caché, cada vez que una portada vuelve a la
 * pantalla al hacer scroll se leería y decodificaría el JPG otra vez (y el scroll iría a tirones).
 * LruCache (incluida en Android) tira las menos usadas al llenarse; el tope es 1/8 de la memoria de la app.
 */
private val cachePortadas = object : LruCache<String, Bitmap>((Runtime.getRuntime().maxMemory() / 8).toInt()) {
    override fun sizeOf(key: String, value: Bitmap) = value.byteCount
}

/** Imagen de una portada guardada en [ruta]. Se lee en segundo plano; mientras tanto no se dibuja nada. */
@Composable
fun ImagenPortada(ruta: String, modifier: Modifier = Modifier) {
    val imagen by produceState(cachePortadas.get(ruta), ruta) {
        if (value == null) {
            value = withContext(Dispatchers.IO) { BitmapFactory.decodeFile(ruta) }?.also { cachePortadas.put(ruta, it) }
        }
    }
    imagen?.let {
        Image(it.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier)
    }
}
