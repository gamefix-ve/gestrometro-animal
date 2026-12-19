package com.gestrometro.animal

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.isSystemInDarkTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

// ---------------------------------------------------------------------------
// Datos de gestación (valores promedio y rangos habituales, en días)
// ---------------------------------------------------------------------------

data class Especie(
    val nombre: String,
    val emoji: String,
    val promedio: Int,
    val minimo: Int,
    val maximo: Int
)

val ESPECIES = listOf(
    Especie("Vaca", "🐄", 283, 279, 290),
    Especie("Cerda", "🐖", 114, 110, 120),
    Especie("Perra", "🐕", 63, 58, 68),
    Especie("Gata", "🐈", 65, 58, 70),
    Especie("Yegua", "🐎", 340, 320, 360),
    Especie("Cabra", "🐐", 150, 145, 155),
    Especie("Oveja", "🐑", 147, 142, 152),
    Especie("Coneja", "🐇", 31, 28, 33),
    Especie("Burra", "🐴", 365, 340, 395),
    Especie("Búfala", "🐃", 310, 300, 320),
    Especie("Cuy", "🐹", 68, 59, 72),
    Especie("Alpaca", "🦙", 345, 335, 360)
)

// ---------------------------------------------------------------------------
// Lógica de cálculo
// ---------------------------------------------------------------------------

data class Resultado(
    val fechaPromedio: LocalDate,
    val fechaMinima: LocalDate,
    val fechaMaxima: LocalDate,
    val diasRestantes: Long,
    val diasTranscurridos: Long,
    val progreso: Float,
    val superaMaximo: Boolean
)

fun calcular(especie: Especie, servicio: LocalDate, hoy: LocalDate): Resultado {
    val promedio = servicio.plusDays(especie.promedio.toLong())
    val minima = servicio.plusDays(especie.minimo.toLong())
    val maxima = servicio.plusDays(especie.maximo.toLong())
    val transcurridos = ChronoUnit.DAYS.between(servicio, hoy)
    val restantes = ChronoUnit.DAYS.between(hoy, promedio)
    val progreso = (transcurridos.toFloat() / especie.promedio).coerceIn(0f, 1f)
    return Resultado(
        fechaPromedio = promedio,
        fechaMinima = minima,
        fechaMaxima = maxima,
        diasRestantes = restantes,
        diasTranscurridos = transcurridos,
        progreso = progreso,
        superaMaximo = hoy.isAfter(maxima)
    )
}

private val LOCALE_ES: Locale = Locale.forLanguageTag("es")
private val FORMATO_LARGO = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'de' yyyy", LOCALE_ES)
private val FORMATO_CORTO = DateTimeFormatter.ofPattern("d MMM yyyy", LOCALE_ES)

fun LocalDate.largo(): String =
    format(FORMATO_LARGO).replaceFirstChar { it.titlecase(LOCALE_ES) }

fun LocalDate.corto(): String = format(FORMATO_CORTO)

fun textoDias(n: Long): String = if (n == 1L) "1 día" else "$n días"

// ---------------------------------------------------------------------------
// Actividad y tema
// ---------------------------------------------------------------------------

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            GestrometroTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    GestrometroApp()
                }
            }
        }
    }
}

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

// ---------------------------------------------------------------------------
// Pantalla principal
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GestrometroApp() {
    val hoy = remember { LocalDate.now() }

    var especieIdx by rememberSaveable { mutableIntStateOf(0) }
    var servicioEpochDay by rememberSaveable { mutableLongStateOf(hoy.toEpochDay()) }
    var menuAbierto by remember { mutableStateOf(false) }
    var mostrarCalendario by remember { mutableStateOf(false) }

    val especie = ESPECIES[especieIdx]
    val fechaServicio = LocalDate.ofEpochDay(servicioEpochDay)
    val resultado = calcular(especie, fechaServicio, hoy)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Gestrómetro Animal", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ---- Entradas ----
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Datos de la hembra", style = MaterialTheme.typography.titleMedium)

                    ExposedDropdownMenuBox(
                        expanded = menuAbierto,
                        onExpandedChange = { menuAbierto = it }
                    ) {
                        OutlinedTextField(
                            value = "${especie.emoji}  ${especie.nombre}",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Especie") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuAbierto) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = menuAbierto,
                            onDismissRequest = { menuAbierto = false }
                        ) {
                            ESPECIES.forEachIndexed { i, e ->
                                DropdownMenuItem(
                                    text = { Text("${e.emoji}  ${e.nombre}") },
                                    onClick = {
                                        especieIdx = i
                                        menuAbierto = false
                                    }
                                )
                            }
                        }
                    }

                    Text(
                        "Fecha de monta, servicio o inseminación",
                        style = MaterialTheme.typography.labelLarge
                    )
                    OutlinedButton(
                        onClick = { mostrarCalendario = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("📅  ${fechaServicio.largo()}")
                    }

                    Text(
                        "Gestación de ${especie.nombre.lowercase(LOCALE_ES)}: " +
                            "${especie.promedio} días en promedio " +
                            "(rango ${especie.minimo}–${especie.maximo}).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // ---- Resultado ----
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
                    Text("Fecha probable de parto", style = MaterialTheme.typography.labelLarge)
                    Text(
                        resultado.fechaPromedio.largo(),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text("(fecha promedio)", style = MaterialTheme.typography.bodySmall)

                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        FechaRango("Mínima", resultado.fechaMinima)
                        FechaRango("Máxima", resultado.fechaMaxima)
                    }

                    Spacer(Modifier.height(8.dp))

                    val textoRestante = when {
                        resultado.diasRestantes > 0 -> "Faltan ${textoDias(resultado.diasRestantes)}"
                        resultado.diasRestantes == 0L -> "¡Hoy es la fecha probable de parto!"
                        else -> "Pasaron ${textoDias(-resultado.diasRestantes)} de la fecha promedio"
                    }
                    Text(
                        textoRestante,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )

                    LinearProgressIndicator(
                        progress = { resultado.progreso },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.15f),
                        strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
                    )
                    Text(
                        "Gestación al ${(resultado.progreso * 100).toInt()}%  ·  " +
                            "día ${resultado.diasTranscurridos.coerceAtLeast(0)} de ${especie.promedio}",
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
                }
            }

            Text(
                "Los datos son promedios de referencia. La duración real varía según la raza, " +
                    "la edad, el número de crías y la salud de la hembra. Ante cualquier duda, " +
                    "consulta con un veterinario.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (mostrarCalendario) {
        val limiteMillis = hoy.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() - 1
        val estado = rememberDatePickerState(
            initialSelectedDateMillis = fechaServicio.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis <= limiteMillis
            }
        )
        DatePickerDialog(
            onDismissRequest = { mostrarCalendario = false },
            confirmButton = {
                TextButton(onClick = {
                    estado.selectedDateMillis?.let { ms ->
                        servicioEpochDay = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()
                    }
                    mostrarCalendario = false
                }) { Text("Aceptar") }
            },
            dismissButton = {
                TextButton(onClick = { mostrarCalendario = false }) { Text("Cancelar") }
            }
        ) {
            DatePicker(state = estado)
        }
    }
}

@Composable
private fun FechaRango(titulo: String, fecha: LocalDate) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(titulo, style = MaterialTheme.typography.labelMedium)
        Text(fecha.corto(), fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}
