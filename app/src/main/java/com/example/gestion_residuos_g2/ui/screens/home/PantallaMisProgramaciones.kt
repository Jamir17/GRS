package com.example.gestion_residuos_g2.ui.screens.home

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.gestion_residuos_g2.data.model.ProgramacionMovil
import com.example.gestion_residuos_g2.data.model.SesionConductor
import com.example.gestion_residuos_g2.data.network.ApiConductor
import com.example.gestion_residuos_g2.ui.components.EstadoCentrado
import com.example.gestion_residuos_g2.ui.components.TarjetaProgramacion
import com.example.gestion_residuos_g2.ui.theme.Gestion_residuos_g2Theme
import com.example.gestion_residuos_g2.util.fechaLegible
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PantallaMisProgramaciones(
    sesion: SesionConductor,
    alAbrirDetalle: (Long) -> Unit,
    alAbrirHistorial: () -> Unit = {},
    alCerrarSesion: () -> Unit
) {
    var programaciones by remember(sesion.token) { mutableStateOf<List<ProgramacionMovil>>(emptyList()) }
    var cargando by remember { mutableStateOf(true) }
    var cerrando by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var recarga by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(sesion.token, recarga) {
        cargando = true
        error = ""
        try {
            programaciones = withContext(Dispatchers.IO) {
                ApiConductor.consultarProgramaciones(sesion.token)
            }
        } catch (excepcion: Exception) {
            error = ApiConductor.mensajeDeError(excepcion)
        } finally {
            cargando = false
        }
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Surface(shadowElevation = 3.dp, color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp)) {
                    Text("RSU CONDUCTOR", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text("Mis Programaciones", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("Hola, ${sesion.nombre}", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { recarga++ }, enabled = !cargando && !cerrando) {
                            Text("Actualizar")
                        }
                        OutlinedButton(onClick = alAbrirHistorial, enabled = !cargando && !cerrando) {
                            Text("Historial")
                        }
                        TextButton(
                            onClick = {
                                if (!cerrando) {
                                    cerrando = true
                                    scope.launch {
                                        try {
                                            withContext(Dispatchers.IO) { ApiConductor.cerrarSesion(sesion.token) }
                                            alCerrarSesion()
                                        } catch (excepcion: Exception) {
                                            error = ApiConductor.mensajeDeError(excepcion)
                                        } finally {
                                            cerrando = false
                                        }
                                    }
                                }
                            },
                            enabled = !cerrando
                        ) {
                            Text(if (cerrando) "Cerrando..." else "Cerrar sesión")
                        }
                    }
                }
            }

            when {
                cargando -> EstadoCentrado("Cargando tus programaciones...", mostrandoCarga = true)
                error.isNotEmpty() -> {
                    Column(
                        Modifier.fillMaxSize().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(error, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = { recarga++ }) { Text("Intentar nuevamente") }
                    }
                }
                programaciones.isEmpty() -> {
                    Column(
                        Modifier.fillMaxSize().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("Sin programaciones próximas", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Todavía no tienes programaciones asignadas para próximas fechas. Cuando el administrador te asigne una, aparecerá aquí.",
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(20.dp))
                        Button(onClick = { recarga++ }) { Text("Actualizar programaciones") }
                    }
                }
                else -> {
                    val gruposPorFecha = programaciones.groupBy { it.fecha }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Text(
                                "${programaciones.size} programación(es) próxima(s)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        gruposPorFecha.forEach { (fecha, registros) ->
                            item(key = "fecha_$fecha") {
                                Text(
                                    fechaLegible(fecha),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            items(registros, key = { it.id }) { programacion ->
                                TarjetaProgramacion(
                                    programacion = programacion,
                                    onClick = { alAbrirDetalle(programacion.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun PreviewPantallaMisProgramaciones() {
    Gestion_residuos_g2Theme {
        PantallaMisProgramaciones(
            sesion = SesionConductor("demo", "Carlos Mendoza"),
            alAbrirDetalle = {},
            alAbrirHistorial = {},
            alCerrarSesion = {}
        )
    }
}