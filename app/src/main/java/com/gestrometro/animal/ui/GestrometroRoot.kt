package com.gestrometro.animal.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gestrometro.animal.Estadisticas
import com.gestrometro.animal.MainViewModel
import com.gestrometro.animal.R
import kotlinx.coroutines.launch

enum class Pantalla(val titulo: String) {
    CALCULADORA("Calculadora de gestación"),
    ANIMALES("Todos los animales"),
    TAREAS("Tareas de la granja"),
    CONFIG("Configuración"),
    FORMULARIO("Agregar nuevo animal"),
    LEGAL("Acerca de / Legal")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GestrometroRoot(vm: MainViewModel = viewModel()) {
    var pantalla by rememberSaveable { mutableStateOf(Pantalla.CALCULADORA) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val alcance = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    val calc by vm.calc.collectAsStateWithLifecycle()
    val animales by vm.animales.collectAsStateWithLifecycle()
    val estadisticas by vm.estadisticas.collectAsStateWithLifecycle()
    var filtroLista by rememberSaveable { mutableStateOf(FiltroAnimales.TODOS) }
    val colorTema by vm.colorTema.collectAsStateWithLifecycle()
    val ocupado by vm.ocupado.collectAsStateWithLifecycle()
    val editando by vm.editando.collectAsStateWithLifecycle()
    val calcEdicion by vm.calcEdicion.collectAsStateWithLifecycle()

    // Sale del formulario: si se estaba editando vuelve a la lista, si no a la calculadora.
    fun salirDelFormulario() {
        if (editando != null) {
            vm.terminarEdicion()
            pantalla = Pantalla.ANIMALES
        } else {
            pantalla = Pantalla.CALCULADORA
        }
    }

    BackHandler(enabled = drawerState.isOpen) { alcance.launch { drawerState.close() } }
    BackHandler(enabled = pantalla == Pantalla.FORMULARIO && drawerState.isClosed) { salirDelFormulario() }
    BackHandler(enabled = pantalla == Pantalla.LEGAL && drawerState.isClosed) { pantalla = Pantalla.CONFIG }
    BackHandler(
        enabled = pantalla != Pantalla.CALCULADORA && pantalla != Pantalla.FORMULARIO &&
            pantalla != Pantalla.LEGAL && drawerState.isClosed
    ) {
        pantalla = Pantalla.CALCULADORA
    }

    fun ir(destino: Pantalla) {
        pantalla = destino
        alcance.launch { drawerState.close() }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = pantalla != Pantalla.FORMULARIO && pantalla != Pantalla.LEGAL,
        drawerContent = {
            ModalDrawerSheet {
                CabeceraMenu(estadisticas) { filtro ->
                    filtroLista = filtro
                    ir(Pantalla.ANIMALES)
                }
                Spacer(Modifier.height(8.dp))
                listOf(Pantalla.CALCULADORA, Pantalla.ANIMALES, Pantalla.TAREAS, Pantalla.CONFIG).forEach { p ->
                    NavigationDrawerItem(
                        label = { Text(p.titulo) },
                        selected = pantalla == p,
                        onClick = {
                            if (p == Pantalla.ANIMALES) filtroLista = FiltroAnimales.TODOS
                            ir(p)
                        },
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }
        }
    ) {
        Scaffold(
            // Respeta barras del sistema, recortes de pantalla y teclado (sin solapamientos).
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbar) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            if (pantalla == Pantalla.FORMULARIO && editando != null) "Editar animal" else pantalla.titulo,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        if (pantalla == Pantalla.FORMULARIO || pantalla == Pantalla.LEGAL) {
                            IconButton(onClick = {
                                if (pantalla == Pantalla.LEGAL) pantalla = Pantalla.CONFIG else salirDelFormulario()
                            }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                            }
                        } else {
                            IconButton(onClick = { alcance.launch { drawerState.open() } }) {
                                Icon(Icons.Filled.Menu, contentDescription = "Abrir menú")
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        titleContentColor = MaterialTheme.colorScheme.onPrimary,
                        navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
        ) { padding ->
            val modificador = Modifier.padding(padding)
            when (pantalla) {
                Pantalla.CALCULADORA -> CalculadoraScreen(
                    calc = calc,
                    animales = animales,
                    onCambioCalc = vm::actualizarCalc,
                    onGuardarEnRebano = { pantalla = Pantalla.FORMULARIO },
                    onRegistroRapido = vm::registrarRapido,
                    onAlternarRecordatorio = vm::alternarRecordatorio,
                    modifier = modificador
                )

                Pantalla.FORMULARIO -> FormularioScreen(
                    calc = if (editando != null) calcEdicion else calc,
                    onCambioCalc = if (editando != null) vm::actualizarCalcEdicion else vm::actualizarCalc,
                    editar = editando,
                    onGuardar = { animal ->
                        if (editando != null) {
                            vm.actualizarAnimal(animal) {
                                pantalla = Pantalla.ANIMALES
                                alcance.launch { snackbar.showSnackbar("Cambios guardados") }
                            }
                        } else {
                            vm.guardarAnimal(animal) {
                                pantalla = Pantalla.ANIMALES
                                alcance.launch { snackbar.showSnackbar("Animal guardado y alerta programada") }
                            }
                        }
                    },
                    modifier = modificador
                )

                Pantalla.ANIMALES -> AnimalesScreen(
                    animales = animales,
                    filtro = filtroLista,
                    onFiltro = { filtroLista = it },
                    onAlternarRecordatorio = vm::alternarRecordatorio,
                    onMarcarParida = vm::marcarParida,
                    onEliminar = vm::eliminar,
                    onEditar = { animal ->
                        vm.iniciarEdicion(animal)
                        pantalla = Pantalla.FORMULARIO
                    },
                    modifier = modificador
                )

                Pantalla.TAREAS -> TareasScreen(animales, modificador)
                Pantalla.CONFIG -> ConfigScreen(
                    onReprogramar = vm::reprogramarAlertas,
                    onAbrirLegal = { pantalla = Pantalla.LEGAL },
                    colorActual = colorTema,
                    onCambiarColor = vm::cambiarColorTema,
                    ocupado = ocupado,
                    onExportar = vm::exportarExcel,
                    onImportar = vm::importarExcel,
                    modifier = modificador
                )

                Pantalla.LEGAL -> LegalScreen(onBorrarTodo = vm::borrarTodosLosRegistros, modifier = modificador)
            }
        }
    }
}

@Composable
private fun CabeceraMenu(estadisticas: Estadisticas, onEstadistica: (FiltroAnimales) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primary)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Image(
                painter = painterResource(R.drawable.logo_gestrometro),
                contentDescription = "Logo de Gestrómetro Animal",
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
            Text(
                "Gestrómetro Animal",
                color = MaterialTheme.colorScheme.onPrimary,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Estadistica("Animales", estadisticas.total) { onEstadistica(FiltroAnimales.TODOS) }
            Estadistica("En gestación", estadisticas.enGestacion) { onEstadistica(FiltroAnimales.GESTANDO) }
            Estadistica("Paridas", estadisticas.paridas) { onEstadistica(FiltroAnimales.PARIDAS) }
        }
    }
}

@Composable
private fun Estadistica(etiqueta: String, valor: Int, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClickLabel = "Ver $etiqueta", onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(
            "$valor",
            color = MaterialTheme.colorScheme.onPrimary,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(etiqueta, color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelMedium)
    }
}
