package com.gestrometro.animal.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gestrometro.animal.data.Animal
import com.gestrometro.animal.domain.Especies
import com.gestrometro.animal.domain.aFecha
import com.gestrometro.animal.domain.corto
import java.time.LocalDate
import java.time.temporal.ChronoUnit

private data class Tarea(val fecha: LocalDate, val titulo: String, val animal: String, val emoji: String)

/** Tareas calculadas offline a partir de los animales en gestación: hitos veterinarios y fecha de parto. */
@Composable
fun TareasScreen(animales: List<Animal>, modifier: Modifier = Modifier) {
    val hoy = remember { LocalDate.now() }
    val tareas = remember(animales) {
        animales.filter { it.estadoGestacion }.flatMap { a ->
            val monta = a.fechaMonta.aFecha()
            val parto = a.fechaProbableParto.aFecha()
            val promedio = ChronoUnit.DAYS.between(monta, parto).toInt()
            val emoji = Especies.emojiDe(a.especie)
            Especies.hitosDe(a.especie, promedio).map {
                Tarea(it.fecha(monta, parto), it.nombre, a.titulo, emoji)
            } + Tarea(parto, "Fecha probable de parto", a.titulo, emoji)
        }.filter { !it.fecha.isBefore(hoy) }.sortedBy { it.fecha }
    }

    if (tareas.isEmpty()) {
        Box(modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
            Text(
                "No hay tareas pendientes. Registra una hembra en gestación y aquí verás sus hitos veterinarios y su fecha de parto.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(tareas) { t ->
            val dias = ChronoUnit.DAYS.between(hoy, t.fecha)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(t.emoji, style = MaterialTheme.typography.headlineSmall)
                    Column(Modifier.weight(1f)) {
                        Text(t.titulo, fontWeight = FontWeight.SemiBold)
                        Text("${t.animal} · ${t.fecha.corto()}", style = MaterialTheme.typography.bodySmall)
                    }
                    Text(
                        when (dias) {
                            0L -> "Hoy"
                            1L -> "Mañana"
                            else -> "En $dias d"
                        },
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
