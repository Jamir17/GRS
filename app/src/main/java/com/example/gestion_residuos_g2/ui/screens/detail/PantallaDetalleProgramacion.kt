package com.example.gestion_residuos_g2.ui.screens.detail

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.gestion_residuos_g2.data.model.DetalleProgramacionMovil
import com.example.gestion_residuos_g2.data.network.ApiConductor
import com.example.gestion_residuos_g2.ui.components.EstadoCentrado
import com.example.gestion_residuos_g2.ui.components.EstadoProgramacion
import com.example.gestion_residuos_g2.ui.components.EtiquetaDato
import com.example.gestion_residuos_g2.ui.theme.Gestion_residuos_g2Theme
import com.example.gestion_residuos_g2.util.fechaLegible
import com.example.gestion_residuos_g2.util.horas
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun PantallaDetalleProgramacion(
    token: String,
    id: Long,
    alVolver: () -> Unit,
    alIniciarRecorrido: (Long) -> Unit = {}
) {
    var detalle by remember(token, id) { mutableStateOf<DetalleProgramacionMovil?>(null) }
    var cargando by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf("") }
    var recarga by remember { mutableIntStateOf(0) }
    var mostrarModalAsistencia by remember { mutableStateOf(false) }

    LaunchedEffect(token, id, recarga) {
        cargando = true
        error = ""
        try {
            detalle = withContext(Dispatchers.IO) { ApiConductor.consultarDetalle(token, id) }
        } catch (excepcion: Exception) {
            error = ApiConductor.mensajeDeError(excepcion)
        } finally {
            cargando = false
        }
    }

    if (mostrarModalAsistencia) {
        AlertDialog(
            onDismissRequest = { mostrarModalAsistencia = false },
            title = {
                Text(
                    "¡Todo el personal ha asistido!",
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            text = {
                Text(
                    "Puede iniciar el recorrido.",
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        mostrarModalAsistencia = false
                        alIniciarRecorrido(id)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Aceptar")
                }
            }
        )
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Surface(shadowElevation = 3.dp, color = MaterialTheme.colorScheme.surface) {
                Row(
                    Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = alVolver) { Text("‹ Volver") }
                    Text(
                        if (detalle?.esHoy == true) "Programación de Hoy" else "Detalle de Programación",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            when {
                cargando -> EstadoCentrado("Cargando detalle...", mostrandoCarga = true)
                error.isNotBlank() -> {
                    Column(
                        Modifier.fillMaxSize().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(error, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = { recarga++ }) { Text("Reintentar") }
                    }
                }
                detalle != null -> {
                    val info = detalle!!
                    val p = info.resumen
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)
                    ) {
                        Text(fechaLegible(p.fecha), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        EstadoProgramacion(p.estado)
                        Spacer(Modifier.height(16.dp))

                        Card(shape = RoundedCornerShape(16.dp)) {
                            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                                Text("Datos de la programación", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(10.dp))
                                EtiquetaDato("Grupo de personal", p.grupo)
                                EtiquetaDato("Zona asignada", p.zona)
                                EtiquetaDato("Turno", p.turno)
                                EtiquetaDato("Horario", horas(p.horaInicio, p.horaFin))
                                EtiquetaDato("Vehículo", p.vehiculo)
                                EtiquetaDato("Observaciones", p.observaciones)
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        Card(shape = RoundedCornerShape(16.dp)) {
                            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                                Text("Estado de asistencia del personal", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(10.dp))

                                FilaAsistencia(nombre = "Conductor (Tú)", presente = info.conductorPresente)

                                if (info.ayudantes.isEmpty()) {
                                    Text(
                                        "No hay ayudantes registrados para esta programación.",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(top = 6.dp)
                                    )
                                } else {
                                    info.ayudantes.forEach { ayudante ->
                                        FilaAsistencia(nombre = ayudante.nombre, presente = ayudante.presente)
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(20.dp))

                        Button(
                            onClick = {
                                if (info.recorridoActual?.estado == "en_curso") {
                                    alIniciarRecorrido(id)
                                } else {
                                    mostrarModalAsistencia = true
                                }
                            },
                            enabled = info.puedeIniciarRecorrido,
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = if (info.recorridoActual?.estado == "en_curso") "CONTINUAR RECORRIDO" else "INICIAR RECORRIDO",
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (!info.puedeIniciarRecorrido) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = when {
                                    !info.esHoy -> "El recorrido solo puede iniciarse en la fecha programada."
                                    !info.todosAsistieron -> "El botón se habilitará cuando todo el personal registre asistencia presente."
                                    else -> "Este recorrido ya fue completado."
                                },
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilaAsistencia(nombre: String, presente: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(nombre, style = MaterialTheme.typography.bodyMedium)
        Text(
            text = if (presente) "✓ Presente" else "✕ Ausente",
            color = if (presente) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun PreviewPantallaDetalleProgramacion() {
    Gestion_residuos_g2Theme {
        PantallaDetalleProgramacion(token = "demo", id = 1L, alVolver = {})
    }
}