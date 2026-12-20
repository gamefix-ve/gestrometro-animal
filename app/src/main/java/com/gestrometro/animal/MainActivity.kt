package com.gestrometro.animal

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.graphics.Color as ComposeColor
import com.gestrometro.animal.ui.GestrometroRoot
import com.gestrometro.animal.ui.theme.GestrometroTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Pantalla completa de borde a borde (obligatoria desde Android 15). La barra de estado queda
        // transparente con iconos claros porque la barra superior de la app es verde oscuro.
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        super.onCreate(savedInstanceState)
        setContent {
            val vm: MainViewModel = viewModel()
            val colorTema by vm.colorTema.collectAsStateWithLifecycle()
            GestrometroTheme(semilla = colorTema?.let { ComposeColor(it) }) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    GestrometroRoot()
                }
            }
        }
    }
}
