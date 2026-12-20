package com.gestrometro.animal.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.gestrometro.animal.CalcState
import com.gestrometro.animal.domain.Especies
import com.gestrometro.animal.domain.largo
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** Selector de especie (con emojis) y, si es "Personalizada", los campos manuales. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EspecieSelector(calc: CalcState, onCambio: ((CalcState) -> CalcState) -> Unit) {
    var abierto by remember { mutableStateOf(false) }
    val actual = Especies.porId(calc.especieId)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ExposedDropdownMenuBox(expanded = abierto, onExpandedChange = { abierto = it }) {
            OutlinedTextField(
                value = actual.nombre,
                onValueChange = {},
                readOnly = true,
                label = { Text("Especie") },
                leadingIcon = { FotoEspecie(actual.id, actual.emoji, Modifier.size(36.dp)) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = abierto) },
                modifier = Modifier
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth()
            )
            ExposedDropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
                Especies.opciones.forEach { e ->
                    DropdownMenuItem(
                        text = { Text(e.nombre) },
                        leadingIcon = { FotoEspecie(e.id, e.emoji, Modifier.size(36.dp)) },
                        onClick = {
                            onCambio { it.copy(especieId = e.id) }
                            abierto = false
                        }
                    )
                }
            }
        }

        if (calc.especieId == Especies.ID_PERSONALIZADA) {
            OutlinedTextField(
                value = calc.customNombre,
                onValueChange = { v -> onCambio { it.copy(customNombre = v) } },
                label = { Text("Nombre de la especie") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CampoDias("Promedio", calc.customPromedio, Modifier.weight(1f)) { v ->
                    onCambio { it.copy(customPromedio = v) }
                }
                CampoDias("Mínimo", calc.customMin, Modifier.weight(1f)) { v ->
                    onCambio { it.copy(customMin = v) }
                }
                CampoDias("Máximo", calc.customMax, Modifier.weight(1f)) { v ->
                    onCambio { it.copy(customMax = v) }
                }
            }
            Text(
                "Días de gestación. Si dejas mínimo o máximo vacío, se usa el promedio.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CampoDias(etiqueta: String, valor: String, modifier: Modifier, onValor: (String) -> Unit) {
    OutlinedTextField(
        value = valor,
        onValueChange = { v -> onValor(v.filter { it.isDigit() }.take(4)) },
        label = { Text(etiqueta) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier
    )
}

/** Botón que muestra la fecha y abre un calendario (DatePickerDialog). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectorFecha(
    fecha: LocalDate,
    hoy: LocalDate,
    onFecha: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    var mostrar by remember { mutableStateOf(false) }

    OutlinedButton(onClick = { mostrar = true }, modifier = modifier.fillMaxWidth()) {
        Text("📅  ${fecha.largo()}")
    }

    if (mostrar) {
        val limite = hoy.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() - 1
        val estado = rememberDatePickerState(
            initialSelectedDateMillis = fecha.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= limite
            }
        )
        DatePickerDialog(
            onDismissRequest = { mostrar = false },
            confirmButton = {
                TextButton(onClick = {
                    estado.selectedDateMillis?.let { ms ->
                        onFecha(Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                    mostrar = false
                }) { Text("Aceptar") }
            },
            dismissButton = { TextButton(onClick = { mostrar = false }) { Text("Cancelar") } }
        ) {
            DatePicker(state = estado)
        }
    }
}

/** Menú desplegable simple de texto. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Desplegable(
    etiqueta: String,
    opciones: List<String>,
    seleccionada: String,
    onSeleccion: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var abierto by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = abierto, onExpandedChange = { abierto = it }, modifier = modifier) {
        OutlinedTextField(
            value = seleccionada,
            onValueChange = {},
            readOnly = true,
            label = { Text(etiqueta) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = abierto) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            opciones.forEach { o ->
                DropdownMenuItem(text = { Text(o) }, onClick = { onSeleccion(o); abierto = false })
            }
        }
    }
}

@Composable
fun EtiquetaValor(etiqueta: String, valor: String) {
    Row(Modifier.padding(vertical = 2.dp)) {
        Text("$etiqueta: ", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(valor, style = MaterialTheme.typography.bodyMedium)
    }
}
