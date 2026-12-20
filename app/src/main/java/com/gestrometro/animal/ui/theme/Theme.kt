package com.gestrometro.animal.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun GestrometroTheme(content: @Composable () -> Unit) {
    val colores = if (isSystemInDarkTheme()) {
        darkColorScheme(
            primary = Color(0xFF81C784),
            onPrimary = Color(0xFF003910),
            primaryContainer = Color(0xFF1B5E20),
            onPrimaryContainer = Color(0xFFC8E6C9),
            background = Color(0xFF111411),
            surface = Color(0xFF111411)
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF2E7D32),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFC8E6C9),
            onPrimaryContainer = Color(0xFF0B3D10),
            background = Color(0xFFF7FAF6),
            surface = Color(0xFFF7FAF6)
        )
    }
    MaterialTheme(colorScheme = colores, content = content)
}
