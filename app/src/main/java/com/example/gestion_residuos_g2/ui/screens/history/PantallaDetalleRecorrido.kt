package com.example.gestion_residuos_g2.ui.screens.history

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.gestion_residuos_g2.data.model.RecorridoMovil
import com.example.gestion_residuos_g2.data.network.ApiConductor
import com.example.gestion_residuos_g2.ui.components.EstadoCentrado
import com.example.gestion_residuos_g2.ui.components.EtiquetaDato
import com.example.gestion_residuos_g2.ui.components.MapaRecorridoOsm
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun PantallaDetalleRecorrido(
    token: String,
    recorridoId: Long,
    alVolver: () -> Unit
) {
    var recorrido by remember { mutableStateOf<RecorridoMovil?>(null) }
    var cargando by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf("") }

    LaunchedEffect(token, recorridoId) {
        cargando = true
        try {
            recorrido = withContext(Dispatchers.IO) { ApiConductor.consultarDetalleRecorrido(token, recorridoId) }
        } catch (ex: Exception) {
            error = ApiConductor.mensajeDeError(ex)
        } finally {
            cargando = false
        }
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Surface(shadowElevation = 3.dp, color = MaterialTheme.colorScheme.surface) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = alVolver) { Text("‹ Volver") }
                    Text("Detalle del recorrido", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }

            when {
                cargando -> EstadoCentrado("Cargando trayectoria...", mostrandoCarga = true)
                error.isNotBlank() -> EstadoCentrado(error, mostrandoCarga = false)
                recorrido != null -> {
                    val rec = recorrido!!
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
                        Card(shape = RoundedCornerShape(14.dp)) {
                            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                                Text("${rec.fecha}   ${rec.horaInicio} - ${rec.horaFin ?: ""}", fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(4.dp))
                                Text("${rec.zona}  |  ${rec.vehiculo}", style = MaterialTheme.typography.bodyMedium)
                                if (rec.ayudantes.isNotEmpty()) {
                                    Text(rec.ayudantes.joinToString(", "), style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        Card(shape = RoundedCornerShape(14.dp)) {
                            MapaRecorridoOsm(
                                puntos = rec.coordenadas,
                                modoEnVivo = false,
                                modifier = Modifier.fillMaxWidth().height(320.dp)
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        Card(shape = RoundedCornerShape(14.dp)) {
                            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                                Row(Modifier.fillMaxWidth()) {
                                    Box(Modifier.weight(1f)) {
                                        EtiquetaDato("Inicio", rec.horaInicio)
                                    }
                                    Box(Modifier.weight(1f)) {
                                        EtiquetaDato("Fin", rec.horaFin ?: "-")
                                    }
                                }
                                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                                EtiquetaDato("Observación", rec.observacion)
                            }
                        }
                    }
                }
            }
        }
    }
}