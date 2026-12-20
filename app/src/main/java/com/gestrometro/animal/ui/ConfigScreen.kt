package com.gestrometro.animal.ui

import android.app.AlarmManager
import android.content.Intent
import android.net.Uri
import android.os.Build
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gestrometro.animal.data.Preferencias

@Composable
fun ConfigScreen(onReprogramar: () -> Unit, modifier: Modifier = Modifier) {
    val contexto = LocalContext.current
    var dias by remember { mutableIntStateOf(Preferencias.diasAnticipacion(contexto)) }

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
        Tarjeta("Alertas de parto") {
            Text("Días de anticipación para nuevos registros", style = MaterialTheme.typography.bodyMedium)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedButton(onClick = { cambiarDias(dias - 1) }) { Text("−") }
                Text("$dias días", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                OutlinedButton(onClick = { cambiarDias(dias + 1) }) { Text("+") }
            }
            Text(
                "El aviso se lanza a las 08:00 de ese día. Cada animal puede tener su propio valor en el formulario.",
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
                    contexto.startActivity(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, contexto.packageName)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Ajustes de notificaciones del teléfono") }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                !contexto.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
            ) {
                Text(
                    "Para que el aviso llegue exactamente a las 08:00 permite las «alarmas y recordatorios». " +
                        "Si no, Android puede retrasarlo unos minutos.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedButton(
                    onClick = {
                        contexto.startActivity(
                            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${contexto.packageName}"))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Permitir alarmas exactas") }
            }
        }

        val creditos = remember {
            try {
                contexto.assets.open("creditos_fotos.txt").bufferedReader().use { it.readText() }
            } catch (e: Exception) {
                ""
            }
        }
        Tarjeta("Fotos referenciales") {
            Text(
                if (creditos.isBlank()) {
                    "Esta versión no incluye fotos referenciales; se muestran emojis en su lugar."
                } else {
                    "Las fotos son de dominio público o CC0 (Wikimedia Commons). Créditos:"
                },
                style = MaterialTheme.typography.bodySmall
            )
            if (creditos.isNotBlank()) Text(creditos, style = MaterialTheme.typography.bodySmall)
        }

        Tarjeta("Acerca de") {
            Text("Gestrómetro Animal 2.1", fontWeight = FontWeight.SemiBold)
            Text(
                "Funciona 100% sin internet: los registros se guardan en tu teléfono (Room/SQLite) " +
                    "y las alertas se programan localmente.",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun Tarjeta(titulo: String, contenido: @Composable () -> Unit) {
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
