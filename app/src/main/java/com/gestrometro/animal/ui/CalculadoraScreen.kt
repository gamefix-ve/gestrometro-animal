package com.gestrometro.animal.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.gestrometro.animal.CalcState
import com.gestrometro.animal.data.Animal
import com.gestrometro.animal.data.Preferencias
import com.gestrometro.animal.domain.Especies
import com.gestrometro.animal.domain.PerfilGestacion
import com.gestrometro.animal.domain.Resultado
import com.gestrometro.animal.domain.calcular
import com.gestrometro.animal.domain.corto
import com.gestrometro.animal.domain.largo
import com.gestrometro.animal.domain.textoDias
import java.time.LocalDate

@Composable
fun CalculadoraScreen(
    calc: CalcState,
    animales: List<Animal>,
    onCambioCalc: ((CalcState) -> CalcState) -> Unit,
    onGuardarEnRebano: () -> Unit,
    onRegistroRapido: (arete: String, alerta: Boolean, perfil: PerfilGestacion, resultado: Resultado) -> Unit,
    onAlternarRecordatorio: (Animal) -> Unit,
    modifier: Modifier = Modifier
) {
    val contexto = LocalContext.current
    val hoy = remember { LocalDate.now() }
    val perfil = calc.perfil()
    val resultado = perfil?.let { calcular(it, calc.monta, hoy) }
    val registrado = animales.firstOrNull { it.id == calc.animalRegistradoId }

    var mostrarDialogo by remember { mutableStateOf(false) }
    var accionPendiente by remember { mutableStateOf<(() -> Unit)?>(null) }

    val pedirPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        if (!concedido) {
            Toast.makeText(
                contexto,
                "Sin el permiso de notificaciones no se mostrarán las alertas de parto.",
                Toast.LENGTH_LONG
            ).show()
        }
        accionPendiente?.invoke()
        accionPendiente = null
    }

    fun alPulsarCampanita() {
        val accion: () -> Unit = {
            if (registrado != null) {
                onAlternarRecordatorio(registrado)
            } else {
                mostrarDialogo = true
            }
        }
        val necesitaPermiso = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(contexto, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        if (necesitaPermiso) {
            accionPendiente = accion
            pedirPermiso.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            accion()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // ---------- Entradas ----------
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Datos de la hembra", style = MaterialTheme.typography.titleMedium)
                val especieElegida = Especies.porId(calc.especieId)
                FotoEspecie(
                    especieId = especieElegida.id,
                    emoji = especieElegida.emoji,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp),
                    tamanoEmoji = 72.sp
                )
                Text(
                    "Foto referencial: ${especieElegida.nombre}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                EspecieSelector(calc, onCambioCalc)
                Text("Fecha de monta, servicio o inseminación", style = MaterialTheme.typography.labelLarge)
                SelectorFecha(
                    fecha = calc.monta,
                    hoy = hoy,
                    onFecha = { f -> onCambioCalc { it.copy(montaEpochDay = f.toEpochDay()) } }
                )
                if (perfil != null) {
                    Text(
                        "Gestación de ${perfil.nombre.lowercase()}: ${perfil.promedio} días en promedio " +
                            "(rango ${perfil.minimo}–${perfil.maximo}).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (perfil == null || resultado == null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Text(
                    "Completa el nombre y los días de gestación de la especie personalizada " +
                        "(el mínimo no puede superar al promedio, ni el máximo ser menor).",
                    modifier = Modifier.padding(20.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            TarjetaResultado(
                perfil = perfil,
                resultado = resultado,
                recordatorioActivo = registrado?.recordatorioActivo == true,
                onCampanita = ::alPulsarCampanita,
                onGuardarEnRebano = onGuardarEnRebano
            )
            HitosSugeridos(perfil, calc.monta, resultado, hoy)
        }

        Text(
            "Referencia: los tiempos de gestación son promedios publicados para cada especie y " +
                "pueden variar según la raza, la edad, el número de crías, la nutrición y la salud " +
                "de la hembra. Las fechas y los hitos de esta aplicación son orientativos y no " +
                "sustituyen el diagnóstico ni las indicaciones de un médico veterinario. Ante " +
                "cualquier duda o signo de complicación, consulta con un profesional.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(32.dp))
    }

    if (mostrarDialogo && perfil != null && resultado != null) {
        DialogoRegistroRapido(
            diasAnticipacion = Preferencias.diasAnticipacion(contexto),
            onCancelar = { mostrarDialogo = false },
            onGuardar = { arete, alerta ->
                onRegistroRapido(arete, alerta, perfil, resultado)
                mostrarDialogo = false
            }
        )
    }
}

@Composable
private fun TarjetaResultado(
    perfil: PerfilGestacion,
    resultado: Resultado,
    recordatorioActivo: Boolean,
    onCampanita: () -> Unit,
    onGuardarEnRebano: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(
            modifier = Modifier
                .padding(20.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Fecha probable de parto",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onCampanita) {
                    Icon(
                        imageVector = if (recordatorioActivo) Icons.Filled.NotificationsActive else Icons.Filled.Notifications,
                        contentDescription = if (recordatorioActivo) "Desactivar recordatorio de parto" else "Activar recordatorio de parto",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Text(
                resultado.fechaPromedio.largo(),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Text(
                "Mínima: ${resultado.fechaMinima.corto()} · Máxima: ${resultado.fechaMaxima.corto()}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            Text(
                "Ventana de ${perfil.minimo}–${perfil.maximo} días " +
                    "(−${perfil.promedio - perfil.minimo} / +${perfil.maximo - perfil.promedio} días del promedio)",
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(4.dp))

            val textoRestante = when {
                resultado.diasRestantes > 0 -> "Faltan ${textoDias(resultado.diasRestantes)}"
                resultado.diasRestantes == 0L -> "¡Hoy es la fecha probable de parto!"
                else -> "Pasaron ${textoDias(-resultado.diasRestantes)} de la fecha promedio"
            }
            Text(
                textoRestante,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center
            )

            LinearProgressIndicator(
                progress = { resultado.progreso },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.15f),
                strokeCap = StrokeCap.Round
            )
            Text(
                "Día ${resultado.diaActual} de ${perfil.promedio} · Gestación al ${(resultado.progreso * 100).toInt()}%",
                style = MaterialTheme.typography.bodyMedium
            )

            if (resultado.superaMaximo) {
                Text(
                    "⚠️ Ya superó la fecha máxima del rango. Consulta con un veterinario.",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(Modifier.height(4.dp))

            Button(onClick = onGuardarEnRebano, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Save, contentDescription = null)
                Spacer(Modifier.padding(horizontal = 4.dp))
                Text("Guardar en Rebaño")
            }
        }
    }
}

@Composable
private fun HitosSugeridos(perfil: PerfilGestacion, monta: LocalDate, resultado: Resultado, hoy: LocalDate) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Hitos Veterinarios Sugeridos", style = MaterialTheme.typography.titleMedium)
            Text(
                "Para ${perfil.nombre.lowercase()}, calculados desde la fecha de monta:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            perfil.hitos
                .map { it to it.fecha(monta, resultado.fechaPromedio) }
                .sortedBy { it.second }
                .forEach { (hito, fecha) ->
                    val pasado = !fecha.isAfter(hoy)
                    Row(verticalAlignment = Alignment.Top) {
                        Text(if (pasado) "✅" else "🗓️", modifier = Modifier.padding(end = 8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(hito.nombre, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${hito.descripcion()} · ${fecha.corto()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
        }
    }
}

@Composable
private fun DialogoRegistroRapido(
    diasAnticipacion: Int,
    onCancelar: () -> Unit,
    onGuardar: (arete: String, alerta: Boolean) -> Unit
) {
    var arete by remember { mutableStateOf("") }
    var alerta by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text("Registrar hembra y activar alerta") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = arete,
                    onValueChange = { arete = it },
                    label = { Text("Arete / Nombre") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Alerta de parto", fontWeight = FontWeight.SemiBold)
                        Text(
                            "Aviso $diasAnticipacion días antes, a las 08:00",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Switch(checked = alerta, onCheckedChange = { alerta = it })
                }
                Icon(
                    imageVector = if (alerta) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onGuardar(arete, alerta) }, enabled = arete.isNotBlank()) {
                Text("Guardar")
            }
        },
        dismissButton = { TextButton(onClick = onCancelar) { Text("Cancelar") } }
    )
}
