package com.gestrometro.animal.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import java.time.LocalDate
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gestrometro.animal.data.Preferencias

@Composable
fun ConfigScreen(
    onReprogramar: () -> Unit,
    onAbrirLegal: () -> Unit,
    colorActual: Int?,
    onCambiarColor: (Int?) -> Unit,
    ocupado: Boolean,
    onExportar: (destino: Uri, alTerminar: (String) -> Unit) -> Unit,
    onImportar: (origen: Uri, reemplazar: Boolean, alTerminar: (String) -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    val contexto = LocalContext.current
    var dias by remember { mutableIntStateOf(Preferencias.diasAnticipacion(contexto)) }
    var mensaje by remember { mutableStateOf<String?>(null) }
    var archivoPorImportar by remember { mutableStateOf<Uri?>(null) }
    var reemplazar by remember { mutableStateOf(false) }

    val crearArchivo = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(MIME_XLSX)) { uri ->
        if (uri != null) onExportar(uri) { mensaje = it }
    }
    val elegirArchivo = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            reemplazar = false
            archivoPorImportar = uri
        }
    }

    fun cambiarDias(nuevo: Int) {
        dias = nuevo.coerceIn(1, 30)
        Preferencias.guardarDiasAnticipacion(contexto, dias)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TarjetaConfig("Color de la aplicación") {
            SelectorColorApp(colorActual, onCambiarColor)
        }

        TarjetaConfig("Alertas de parto") {
            Text("Días de anticipación para nuevos registros", style = MaterialTheme.typography.bodyMedium)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedButton(onClick = { cambiarDias(dias - 1) }) { Text("−") }
                Text("$dias días", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                OutlinedButton(onClick = { cambiarDias(dias + 1) }) { Text("+") }
            }
            Text(
                "El aviso se lanza a las 08:00 de ese día (Android puede retrasarlo unos minutos para ahorrar batería). " +
                    "Cada animal puede tener su propio valor en el formulario.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = {
                    onReprogramar()
                    Toast.makeText(contexto, "Alertas reprogramadas", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Reprogramar todas las alertas") }
            OutlinedButton(
                onClick = {
                    try {
                        contexto.startActivity(
                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, contexto.packageName)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    } catch (e: Exception) {
                        Toast.makeText(contexto, "No se pudieron abrir los ajustes del teléfono.", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Ajustes de notificaciones del teléfono") }
        }

        TarjetaConfig("Respaldo en Excel") {
            Text(
                "Guarda todos tus animales (con sus fotos) en un documento Excel (.xlsx). Si se daña o cambias de " +
                    "teléfono, instala la app en el nuevo y usa «Importar» con ese archivo para recuperar todo.",
                style = MaterialTheme.typography.bodyMedium
            )
            if (ocupado) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            Button(
                onClick = { crearArchivo.launch("Gestrometro_respaldo_${LocalDate.now()}.xlsx") },
                enabled = !ocupado,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Exportar a Excel") }
            OutlinedButton(
                onClick = { elegirArchivo.launch(arrayOf("*/*")) },
                enabled = !ocupado,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Importar desde Excel") }
            Text(
                "El archivo lo guardas tú donde prefieras; la app no lo envía a ningún sitio. " +
                    "No cambies los nombres de las columnas ni la hoja «Fotos» si lo editas.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        TarjetaConfig("Acerca de / Legal") {
            Text(
                "Política de privacidad, almacenamiento local, borrado de tus datos y aviso veterinario.",
                style = MaterialTheme.typography.bodyMedium
            )
            Button(onClick = onAbrirLegal, modifier = Modifier.fillMaxWidth()) { Text("Abrir Acerca de / Legal") }
        }
    }

    archivoPorImportar?.let { uri ->
        AlertDialog(
            onDismissRequest = { archivoPorImportar = null },
            title = { Text("Importar respaldo") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OpcionImportar(
                        seleccionada = !reemplazar,
                        titulo = "Combinar con lo que ya tengo",
                        detalle = "Agrega los registros nuevos y omite los que ya existen.",
                        onClick = { reemplazar = false }
                    )
                    OpcionImportar(
                        seleccionada = reemplazar,
                        titulo = "Reemplazar todo",
                        detalle = "Borra primero todos los registros actuales y deja solo los del archivo.",
                        onClick = { reemplazar = true }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    archivoPorImportar = null
                    onImportar(uri, reemplazar) { mensaje = it }
                }) { Text(if (reemplazar) "Reemplazar e importar" else "Importar") }
            },
            dismissButton = { TextButton(onClick = { archivoPorImportar = null }) { Text("Cancelar") } }
        )
    }

    mensaje?.let { texto ->
        AlertDialog(
            onDismissRequest = { mensaje = null },
            title = { Text("Respaldo en Excel") },
            text = { Text(texto) },
            confirmButton = { TextButton(onClick = { mensaje = null }) { Text("Entendido") } }
        )
    }
}

private const val MIME_XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

@Composable
private fun OpcionImportar(seleccionada: Boolean, titulo: String, detalle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = seleccionada, onClick = onClick, role = Role.RadioButton),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = seleccionada, onClick = null)
        Column(Modifier.padding(start = 8.dp)) {
            Text(titulo, fontWeight = FontWeight.SemiBold)
            Text(detalle, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
internal fun TarjetaConfig(titulo: String, contenido: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium)
            contenido()
        }
    }
}

/** Abre un enlace o un correo; si el teléfono no tiene app para eso, avisa en español. */
internal fun abrirEnlace(contexto: android.content.Context, intent: Intent) {
    try {
        contexto.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
        Toast.makeText(contexto, "No hay una aplicación para abrir este enlace.", Toast.LENGTH_LONG).show()
    }
}

internal fun intentWeb(url: String) = Intent(Intent.ACTION_VIEW, Uri.parse(url))
