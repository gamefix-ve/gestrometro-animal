package com.gestrometro.animal.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/** Verde predeterminado de la app. */
val VerdePredeterminado = Color(0xFF2E7D32)

private fun esquemaClaro(
    primary: Color, onPrimary: Color, container: Color, onContainer: Color, fondo: Color
): ColorScheme = lightColorScheme(
    primary = primary,
    onPrimary = onPrimary,
    primaryContainer = container,
    onPrimaryContainer = onContainer,
    secondary = primary,
    onSecondary = onPrimary,
    secondaryContainer = container,
    onSecondaryContainer = onContainer,
    background = fondo,
    surface = fondo,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = lerp(fondo, container, 0.15f),
    surfaceContainer = lerp(fondo, container, 0.25f),
    surfaceContainerHigh = lerp(fondo, container, 0.35f),
    surfaceContainerHighest = lerp(fondo, container, 0.45f)
)

private fun esquemaOscuro(
    primary: Color, onPrimary: Color, container: Color, onContainer: Color, fondo: Color
): ColorScheme = darkColorScheme(
    primary = primary,
    onPrimary = onPrimary,
    primaryContainer = container,
    onPrimaryContainer = onContainer,
    secondary = primary,
    onSecondary = onPrimary,
    secondaryContainer = container,
    onSecondaryContainer = onContainer,
    background = fondo,
    surface = fondo,
    surfaceContainerLowest = lerp(fondo, Color.Black, 0.4f),
    surfaceContainerLow = lerp(fondo, container, 0.15f),
    surfaceContainer = lerp(fondo, container, 0.25f),
    surfaceContainerHigh = lerp(fondo, container, 0.35f),
    surfaceContainerHighest = lerp(fondo, container, 0.45f)
)

private fun esquemaDe(semilla: Color?, oscuro: Boolean): ColorScheme {
    if (semilla == null) {
        return if (oscuro) {
            esquemaOscuro(
                Color(0xFF81C784), Color(0xFF003910), Color(0xFF1B5E20),
                Color(0xFFC8E6C9), Color(0xFF111411)
            )
        } else {
            esquemaClaro(
                VerdePredeterminado, Color.White, Color(0xFFC8E6C9),
                Color(0xFF0B3D10), Color(0xFFF7FAF6)
            )
        }
    }
    return if (oscuro) {
        val primary = if (semilla.luminance() < 0.35f) lerp(semilla, Color.White, 0.6f) else semilla
        val container = lerp(Color.Black, primary, 0.35f)
        esquemaOscuro(
            primary = primary,
            onPrimary = if (primary.luminance() > 0.4f) Color.Black else Color.White,
            container = container,
            onContainer = lerp(primary, Color.White, 0.7f),
            fondo = lerp(Color(0xFF111111), primary, 0.05f)
        )
    } else {
        esquemaClaro(
            primary = semilla,
            onPrimary = if (semilla.luminance() > 0.4f) Color.Black else Color.White,
            container = lerp(Color.White, semilla, 0.25f),
            onContainer = lerp(semilla, Color.Black, 0.6f),
            fondo = lerp(Color.White, semilla, 0.04f)
        )
    }
}

/**
 * Tema de la app. [semilla] es el color elegido por el usuario; si es null se usa el verde predeterminado.
 */
@Composable
fun GestrometroTheme(semilla: Color? = null, content: @Composable () -> Unit) {
    val oscuro = isSystemInDarkTheme()
    val colores = esquemaDe(semilla, oscuro)

    // La barra superior usa el color primario: los iconos de la barra de estado deben verse sobre él.
    val vista = LocalView.current
    if (!vista.isInEditMode) {
        val primarioClaro = colores.primary.luminance() > 0.5f
        SideEffect {
            val ventana = (vista.context as? Activity)?.window
            if (ventana != null) {
                WindowCompat.getInsetsController(ventana, vista).isAppearanceLightStatusBars = primarioClaro
            }
        }
    }
    MaterialTheme(colorScheme = colores, content = content)
}
