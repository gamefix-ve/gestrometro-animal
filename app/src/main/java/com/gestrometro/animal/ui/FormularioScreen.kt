package com.gestrometro.animal.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.gestrometro.animal.CalcState
import com.gestrometro.animal.data.Animal
import com.gestrometro.animal.data.Preferencias
import com.gestrometro.animal.domain.aFecha
import com.gestrometro.animal.domain.aMillis
import com.gestrometro.animal.domain.calcular
import com.gestrometro.animal.domain.corto
import com.gestrometro.animal.domain.largo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

@Composable
fun FormularioScreen(
    calc: CalcState,
    onCambioCalc: ((CalcState) -> CalcState) -> Unit,
    onGuardar: (Animal) -> Unit,
    editar: Animal? = null,
    modifier: Modifier = Modifier
) {
    val contexto = LocalContext.current
    val alcance = rememberCoroutineScope()
    val hoy = remember { LocalDate.now() }

    val k = editar?.id
    var arete by rememberSaveable(k) { mutableStateOf(editar?.areteIdNombre ?: "") }
    var nombre by rememberSaveable(k) { mutableStateOf(editar?.nombre ?: "") }
    var tipoServicio by rememberSaveable(k) { mutableStateOf(editar?.tipoServicio ?: Animal.TIPO_NO_ESPECIFICADO) }
    var corral by rememberSaveable(k) { mutableStateOf(editar?.corralNumero ?: "") }
    var peso by rememberSaveable(k) { mutableStateOf(editar?.peso?.toString() ?: "") }
    var condicion by rememberSaveable(k) { mutableStateOf(editar?.condicionCorporal) }
    var notas by rememberSaveable(k) { mutableStateOf(editar?.notas ?: "") }
    var etiquetas by rememberSaveable(k) { mutableStateOf(editar?.etiquetas ?: "") }
    var complicaciones by rememberSaveable(k) { mutableStateOf(editar?.complicaciones ?: "") }
    var recordatorio by rememberSaveable(k) { mutableStateOf(editar?.recordatorioActivo ?: true) }
    var enGestacion by rememberSaveable(k) { mutableStateOf(editar?.estadoGestacion ?: true) }
    var diasAviso by rememberSaveable(k) {
        mutableStateOf(
            (editar?.diasAnticipacionRecordatorio ?: Preferencias.diasAnticipacion(contexto)).toString()
        )
    }
    var foto by rememberSaveable(k) { mutableStateOf(editar?.fotoUri) }
    var fotoCamaraPendiente by rememberSaveable { mutableStateOf<String?>(null) }
    var intentoGuardar by rememberSaveable { mutableStateOf(false) }

    var abiertaIdentidad by rememberSaveable { mutableStateOf(true) }
    var abiertaFisico by rememberSaveable { mutableStateOf(true) }
    var abiertaNotas by rememberSaveable { mutableStateOf(true) }

    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) foto = fotoCamaraPendiente
    }
    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            alcance.launch {
                val copia = withContext(Dispatchers.IO) { Fotos.copiarDesdeGaleria(contexto, uri) }
                if (copia != null) foto = copia.toString()
            }
        }
    }

    val perfil = calc.perfil()
    val resultado = perfil?.let { calcular(it, calc.monta, hoy) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // ---------- Identidad y Registro ----------
        SeccionColapsable("Identidad y Registro", abiertaIdentidad, { abiertaIdentidad = !abiertaIdentidad }) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    if (foto != null) {
                        AsyncImage(
                            model = foto,
                            contentDescription = "Foto del animal",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        FotoEspecie(perfil?.id, perfil?.emoji ?: "🐾", Modifier.fillMaxSize(), 40.sp)
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        val archivo = Fotos.nuevoArchivo(contexto)
                        val uri = Fotos.uriDe(contexto, archivo)
                        fotoCamaraPendiente = uri.toString()
                        camara.launch(uri)
                    }) {
                        Icon(Icons.Filled.CameraAlt, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text("Cámara")
                    }
                    OutlinedButton(onClick = {
                        galeria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text("Galería")
                    }
                }
            }

            OutlinedTextField(
                value = arete,
                onValueChange = { arete = it },
                label = { Text("Arete / Identificador *") },
                isError = intentoGuardar && arete.isBlank(),
                supportingText = {
                    if (intentoGuardar && arete.isBlank()) Text("Escribe el arete o identificador")
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = nombre,
                onValueChange = { nombre = it },
                label = { Text("Nombre") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            EtiquetaValor("Fecha de registro", (editar?.fechaRegistro?.takeIf { it > 0 }?.aFecha() ?: hoy).largo())

            EspecieSelector(calc, onCambioCalc)

            Desplegable(
                etiqueta = "Tipo de servicio",
                opciones = Animal.TIPOS_SERVICIO,
                seleccionada = tipoServicio,
                onSeleccion = { tipoServicio = it }
            )

            Text("Fecha de monta, servicio o inseminación", style = MaterialTheme.typography.labelLarge)
            SelectorFecha(
                fecha = calc.monta,
                hoy = hoy,
                onFecha = { f -> onCambioCalc { it.copy(montaEpochDay = f.toEpochDay()) } }
            )

            if (resultado != null) {
                Text(
                    "Fecha probable de parto: ${resultado.fechaPromedio.largo()}",
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    "Ventana: ${resultado.fechaMinima.corto()} – ${resultado.fechaMaxima.corto()}",
                    style = MaterialTheme.typography.bodySmall
                )
            } else {
                Text(
                    "Completa los datos de la especie personalizada.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            if (editar != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("En gestación", fontWeight = FontWeight.SemiBold)
                        Text("Apágalo cuando ya haya parido", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = enGestacion, onCheckedChange = { enGestacion = it })
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Recordatorio de parto", fontWeight = FontWeight.SemiBold)
                    Text("Notificación a las 08:00", style = MaterialTheme.typography.bodySmall)
                }
                Switch(checked = recordatorio, onCheckedChange = { recordatorio = it })
            }
            if (recordatorio) {
                OutlinedTextField(
                    value = diasAviso,
                    onValueChange = { v -> diasAviso = v.filter { it.isDigit() }.take(2) },
                    label = { Text("Días de anticipación") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // ---------- Ubicación y Físico ----------
        SeccionColapsable("Ubicación y Físico", abiertaFisico, { abiertaFisico = !abiertaFisico }) {
            OutlinedTextField(
                value = corral,
                onValueChange = { corral = it },
                label = { Text("Corral / Lote") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = peso,
                onValueChange = { v -> peso = v.filter { it.isDigit() || it == '.' || it == ',' }.take(7) },
                label = { Text("Peso (kg)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )
            Text("Condición corporal (1 = muy delgada, 5 = muy gorda)", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (1..5).forEach { n ->
                    FilterChip(
                        selected = condicion == n,
                        onClick = { condicion = if (condicion == n) null else n },
                        label = { Text("$n") }
                    )
                }
            }
        }

        // ---------- Notas y Etiquetas ----------
        SeccionColapsable("Notas y Etiquetas", abiertaNotas, { abiertaNotas = !abiertaNotas }) {
            OutlinedTextField(
                value = etiquetas,
                onValueChange = { etiquetas = it },
                label = { Text("Etiquetas (separadas por coma)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = notas,
                onValueChange = { notas = it },
                label = { Text("Notas") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = complicaciones,
                onValueChange = { complicaciones = it },
                label = { Text("Complicaciones o antecedentes") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Button(
            onClick = {
                intentoGuardar = true
                if (arete.isNotBlank() && perfil != null && resultado != null) onGuardar(
                    (editar ?: Animal(areteIdNombre = "", especie = "", fechaMonta = 0, fechaProbableParto = 0)).copy(
                        areteIdNombre = arete.trim(),
                        nombre = nombre.trim().ifBlank { null },
                        especie = perfil.nombre,
                        fechaMonta = calc.monta.aMillis(),
                        fechaProbableParto = resultado.fechaPromedio.aMillis(),
                        tipoServicio = tipoServicio,
                        corralNumero = corral.trim().ifBlank { null },
                        peso = peso.replace(',', '.').toDoubleOrNull(),
                        condicionCorporal = condicion,
                        fotoUri = foto,
                        notas = notas.trim().ifBlank { null },
                        etiquetas = etiquetas.trim().ifBlank { null },
                        complicaciones = complicaciones.trim().ifBlank { null },
                        estadoGestacion = if (editar != null) enGestacion else true,
                        recordatorioActivo = recordatorio,
                        diasAnticipacionRecordatorio = (diasAviso.toIntOrNull() ?: Preferencias.DIAS_POR_DEFECTO)
                            .coerceIn(1, 60),
                        fechaRegistro = editar?.fechaRegistro ?: hoy.aMillis()
                    )
                )
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (editar != null) "Guardar cambios" else "Guardar")
        }
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun SeccionColapsable(
    titulo: String,
    abierta: Boolean,
    onAlternar: () -> Unit,
    contenido: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(titulo, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                TextButton(onClick = onAlternar) {
                    Icon(
                        if (abierta) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = if (abierta) "Contraer sección" else "Expandir sección"
                    )
                }
            }
            if (abierta) contenido()
        }
    }
}
