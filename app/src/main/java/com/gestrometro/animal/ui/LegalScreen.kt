package com.gestrometro.animal.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gestrometro.animal.R

private const val CORREO_CONTACTO = "apps.360.ve@gmail.com"

@Composable
fun LegalScreen(onBorrarTodo: (alTerminar: () -> Unit) -> Unit, modifier: Modifier = Modifier) {
    val contexto = LocalContext.current
    val urlPolitica = stringResource(R.string.url_politica_privacidad)
    var confirmarBorrado by remember { mutableStateOf(false) }

    val version = remember {
        try {
            contexto.packageManager.getPackageInfo(contexto.packageName, 0).versionName ?: ""
        } catch (e: Exception) {
            ""
        }
    }
    val creditos = remember {
        try {
            contexto.assets.open("creditos_fotos.txt").bufferedReader().use { it.readText() }
        } catch (e: Exception) {
            ""
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TarjetaConfig("Política de privacidad") {
            Text(
                "Consulta cómo Gestrómetro Animal gestiona tu información. No recopilamos ni compartimos tus datos.",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(urlPolitica, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            Button(
                onClick = { abrirEnlace(contexto, intentWeb(urlPolitica)) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Abrir política de privacidad") }
        }

        TarjetaConfig("Almacenamiento local (sin conexión)") {
            Text(
                "Todos tus registros (especies, fechas de monta, aretes, nombres, notas, pesos, corrales, " +
                    "fotos y recordatorios) se guardan únicamente en la base de datos interna de tu teléfono " +
                    "(Room/SQLite). La aplicación funciona sin internet y no envía tu información a servidores, " +
                    "terceros, anunciantes ni plataformas de análisis. Si exportas un respaldo en Excel, el " +
                    "archivo se guarda donde tú elijas y solo tú decides con quién compartirlo.",
                style = MaterialTheme.typography.bodyMedium
            )
        }

        TarjetaConfig("Borrar todos mis registros") {
            Text(
                "Elimina de este teléfono todos los animales, sus fotos guardadas y sus alertas de parto. " +
                    "Esta acción no se puede deshacer.",
                style = MaterialTheme.typography.bodyMedium
            )
            OutlinedButton(
                onClick = { confirmarBorrado = true },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Borrar todos los registros") }
        }

        TarjetaConfig("Aviso veterinario") {
            Text(
                "Los cálculos de gestación, los rangos de parto, los hitos y las fechas sugeridas son promedios " +
                    "de referencia informativa. Varían según la raza, la edad, el número de crías y la salud de " +
                    "la hembra, y no sustituyen el diagnóstico ni la atención de un médico veterinario. Ante " +
                    "cualquier duda o signo de complicación, consulta con un profesional.",
                style = MaterialTheme.typography.bodyMedium
            )
        }

        TarjetaConfig("Acerca de") {
            Text("Gestrómetro Animal $version", fontWeight = FontWeight.SemiBold)
            Text("Desarrollada por Apps 360 Ve", style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = {
                abrirEnlace(
                    contexto,
                    Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$CORREO_CONTACTO"))
                        .putExtra(Intent.EXTRA_SUBJECT, "Gestrómetro Animal")
                )
            }) { Text(CORREO_CONTACTO) }
            if (creditos.isNotBlank()) {
                Text("Fotos referenciales (CC0 o dominio público, Wikimedia Commons):", style = MaterialTheme.typography.labelLarge)
                Text(creditos, style = MaterialTheme.typography.bodySmall)
            }
        }
        Spacer(Modifier.height(16.dp))
    }

    if (confirmarBorrado) {
        AlertDialog(
            onDismissRequest = { confirmarBorrado = false },
            title = { Text("¿Borrar todos los registros?") },
            text = {
                Text("Se eliminarán de este teléfono todos los animales, sus fotos y sus alertas. No se puede deshacer.")
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmarBorrado = false
                    onBorrarTodo {
                        Toast.makeText(contexto, "Se borraron todos los registros.", Toast.LENGTH_LONG).show()
                    }
                }) { Text("Borrar todo", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmarBorrado = false }) { Text("Cancelar") } }
        )
    }
}
