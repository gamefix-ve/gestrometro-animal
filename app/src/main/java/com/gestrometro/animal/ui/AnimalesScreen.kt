package com.gestrometro.animal.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.gestrometro.animal.data.Animal
import com.gestrometro.animal.domain.Especies
import com.gestrometro.animal.domain.aFecha
import com.gestrometro.animal.domain.corto
import com.gestrometro.animal.domain.textoDias
import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class FiltroAnimales(val texto: String) { TODOS("Todos"), GESTANDO("En gestación"), PARIDAS("Paridas") }

@Composable
fun AnimalesScreen(
    animales: List<Animal>,
    filtro: FiltroAnimales,
    onFiltro: (FiltroAnimales) -> Unit,
    onAlternarRecordatorio: (Animal) -> Unit,
    onMarcarParida: (Animal, Boolean) -> Unit,
    onEliminar: (Animal) -> Unit,
    onEditar: (Animal) -> Unit,
    modifier: Modifier = Modifier
) {
    var busqueda by rememberSaveable { mutableStateOf("") }
    var porEliminar by remember { mutableStateOf<Animal?>(null) }

    val visibles = animales.filter { a ->
        val coincide = busqueda.isBlank() || listOfNotNull(a.areteIdNombre, a.nombre, a.especie, a.corralNumero, a.etiquetas)
            .any { it.contains(busqueda.trim(), ignoreCase = true) }
        val estado = when (filtro) {
            FiltroAnimales.TODOS -> true
            FiltroAnimales.GESTANDO -> a.estadoGestacion
            FiltroAnimales.PARIDAS -> !a.estadoGestacion
        }
        coincide && estado
    }

    Column(modifier.fillMaxSize()) {
        OutlinedTextField(
            value = busqueda,
            onValueChange = { busqueda = it },
            label = { Text("Buscar por arete, nombre, especie o corral") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp)
        )
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FiltroAnimales.entries.forEach { f ->
                FilterChip(selected = filtro == f, onClick = { onFiltro(f) }, label = { Text(f.texto) })
            }
        }

        if (visibles.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Text(
                    when {
                        animales.isEmpty() -> "Aún no hay animales registrados. Calcula una fecha de parto y pulsa «Guardar en Rebaño»."
                        busqueda.isNotBlank() -> "Ningún animal coincide con la búsqueda."
                        filtro == FiltroAnimales.GESTANDO -> "No hay animales en gestación."
                        filtro == FiltroAnimales.PARIDAS -> "No hay animales paridos."
                        else -> "No hay animales para mostrar."
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(visibles, key = { it.id }) { animal ->
                    TarjetaAnimal(
                        animal = animal,
                        onAlternarRecordatorio = { onAlternarRecordatorio(animal) },
                        onMarcarParida = { onMarcarParida(animal, animal.estadoGestacion) },
                        onEditar = { onEditar(animal) },
                        onEliminar = { porEliminar = animal }
                    )
                }
            }
        }
    }

    porEliminar?.let { animal ->
        AlertDialog(
            onDismissRequest = { porEliminar = null },
            title = { Text("Eliminar ${animal.titulo}") },
            text = { Text("Se borrará el registro y su alerta de parto. Esta acción no se puede deshacer.") },
            confirmButton = {
                TextButton(onClick = { onEliminar(animal); porEliminar = null }) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { porEliminar = null }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun TarjetaAnimal(
    animal: Animal,
    onAlternarRecordatorio: () -> Unit,
    onMarcarParida: () -> Unit,
    onEditar: () -> Unit,
    onEliminar: () -> Unit
) {
    val hoy = LocalDate.now()
    val parto = animal.fechaProbableParto.aFecha()
    val restantes = ChronoUnit.DAYS.between(hoy, parto)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    if (animal.fotoUri != null) {
                        AsyncImage(
                            model = animal.fotoUri,
                            contentDescription = "Foto de ${animal.titulo}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        FotoEspecie(
                            especieId = Especies.porNombre(animal.especie)?.id,
                            emoji = Especies.emojiDe(animal.especie),
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(animal.titulo, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Text(
                        animal.especie + (animal.corralNumero?.let { " · Corral $it" } ?: ""),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (animal.estadoGestacion) {
                        Text(
                            "Parto probable: ${parto.corto()} · " + when {
                                restantes > 0 -> "faltan ${textoDias(restantes)}"
                                restantes == 0L -> "¡hoy!"
                                else -> "pasaron ${textoDias(-restantes)}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    } else {
                        Text("Parida · parto probable fue ${parto.corto()}", style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (animal.estadoGestacion) {
                    IconButton(onClick = onAlternarRecordatorio) {
                        Icon(
                            imageVector = if (animal.recordatorioActivo) Icons.Filled.NotificationsActive else Icons.Filled.Notifications,
                            contentDescription = if (animal.recordatorioActivo) "Desactivar recordatorio" else "Activar recordatorio",
                            tint = if (animal.recordatorioActivo) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            val detalles = listOfNotNull(
                animal.tipoServicio.takeIf { it != Animal.TIPO_NO_ESPECIFICADO },
                animal.peso?.let { "Peso: $it kg" },
                animal.condicionCorporal?.let { "Condición corporal: $it/5" },
                animal.etiquetas?.let { "Etiquetas: $it" }
            )
            if (detalles.isNotEmpty()) {
                Text(detalles.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
            }
            animal.notas?.let { Text("Notas: $it", style = MaterialTheme.typography.bodySmall) }
            animal.complicaciones?.let { Text("Complicaciones: $it", style = MaterialTheme.typography.bodySmall) }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onMarcarParida) {
                    Text(if (animal.estadoGestacion) "Marcar como parida" else "Volver a gestación")
                }
                IconButton(onClick = onEditar) {
                    Icon(Icons.Filled.Edit, contentDescription = "Editar ${animal.titulo}")
                }
                IconButton(onClick = onEliminar) {
                    Icon(Icons.Filled.Delete, contentDescription = "Eliminar ${animal.titulo}")
                }
            }
        }
    }
}
