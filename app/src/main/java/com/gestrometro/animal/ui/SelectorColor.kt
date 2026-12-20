package com.gestrometro.animal.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.gestrometro.animal.ui.theme.VerdePredeterminado

private class ColorPreset(val nombre: String, val color: Color, val predeterminado: Boolean = false)

private val PRESETS = listOf(
    ColorPreset("Verde (predeterminado)", VerdePredeterminado, predeterminado = true),
    ColorPreset("Negro", Color(0xFF212121)),
    ColorPreset("Amarillo", Color(0xFFFDD835)),
    ColorPreset("Rojo", Color(0xFFC62828)),
    ColorPreset("Azul", Color(0xFF1565C0)),
    ColorPreset("Morado", Color(0xFF6A1B9A)),
    ColorPreset("Naranja", Color(0xFFEF6C00)),
    ColorPreset("Rosa", Color(0xFFD81B60))
)

/** Contenido de la tarjeta «Color de la aplicación». [colorActual] null = verde predeterminado. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SelectorColorApp(colorActual: Int?, onCambiar: (Int?) -> Unit) {
    Text(
        "Elige el color principal de la aplicación. Se guarda en tu teléfono.",
        style = MaterialTheme.typography.bodyMedium
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PRESETS.forEach { p ->
            val seleccionado = if (p.predeterminado) colorActual == null else colorActual == p.color.toArgb()
            Muestra(
                color = p.color,
                seleccionado = seleccionado,
                descripcion = "Color ${p.nombre}",
                onClick = { onCambiar(if (p.predeterminado) null else p.color.toArgb()) }
            )
        }
    }

    // Color personalizado (tono, saturación y brillo)
    val hsvInicial = remember(colorActual) {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV((colorActual ?: VerdePredeterminado.toArgb()), hsv)
        hsv
    }
    var tono by remember(colorActual) { mutableFloatStateOf(hsvInicial[0]) }
    var saturacion by remember(colorActual) { mutableFloatStateOf(hsvInicial[1]) }
    var brillo by remember(colorActual) { mutableFloatStateOf(hsvInicial[2]) }
    val personalizado = Color.hsv(tono, saturacion.coerceIn(0f, 1f), brillo.coerceIn(0f, 1f))

    Text("Color personalizado", style = MaterialTheme.typography.titleSmall)
    Box(
        Modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(personalizado)
            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outline), RoundedCornerShape(12.dp))
    )
    Column {
        Text("Tono", style = MaterialTheme.typography.labelMedium)
        Slider(value = tono, onValueChange = { tono = it }, valueRange = 0f..360f)
        Text("Saturación", style = MaterialTheme.typography.labelMedium)
        Slider(value = saturacion, onValueChange = { saturacion = it }, valueRange = 0f..1f)
        Text("Brillo", style = MaterialTheme.typography.labelMedium)
        Slider(value = brillo, onValueChange = { brillo = it }, valueRange = 0.15f..1f)
    }
    Button(onClick = { onCambiar(personalizado.toArgb()) }, modifier = Modifier.fillMaxWidth()) {
        Text("Aplicar este color")
    }
    OutlinedButton(
        onClick = { onCambiar(null) },
        enabled = colorActual != null,
        modifier = Modifier.fillMaxWidth()
    ) { Text("Volver al verde predeterminado") }
}

@Composable
private fun Muestra(color: Color, seleccionado: Boolean, descripcion: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (seleccionado) 3.dp else 1.dp,
                color = if (seleccionado) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
                shape = CircleShape
            )
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = descripcion },
        contentAlignment = Alignment.Center
    ) {
        if (seleccionado) {
            Icon(
                Icons.Filled.Check,
                contentDescription = null,
                tint = if (color.luminance() > 0.5f) Color.Black else Color.White
            )
        }
    }
}
