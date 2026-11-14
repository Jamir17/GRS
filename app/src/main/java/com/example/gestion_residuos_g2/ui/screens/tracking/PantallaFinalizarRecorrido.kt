package com.example.gestion_residuos_g2.ui.screens.tracking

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
import androidx.compose.ui.unit.dp
import com.example.gestion_residuos_g2.data.model.RecorridoMovil
import com.example.gestion_residuos_g2.data.network.ApiConductor
import com.example.gestion_residuos_g2.ui.components.EtiquetaDato
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PantallaFinalizarRecorrido(
    token: String,
    recorrido: RecorridoMovil,
    alVolver: () -> Unit,
    alFinalizarExitoso: () -> Unit
) {
    var observacion by remember { mutableStateOf("") }
    var mostrarConfirmacion by remember { mutableStateOf(false) }
    var guardando by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    if (mostrarConfirmacion) {
        AlertDialog(
            onDismissRequest = { if (!guardando) mostrarConfirmacion = false },
            title = {
                Text("¿Finalizar recorrido?", fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            },
            text = {
                Text(
                    "Una vez confirmado, se registrará la hora de finalización y se detendrá el registro de coordenadas.",
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        guardando = true
                        error = ""
                        scope.launch {
                            try {
                                withContext(Dispatchers.IO) {
                                    ApiConductor.finalizarRecorrido(token, recorrido.id, observacion.trim())
                                }
                                mostrarConfirmacion = false
                                alFinalizarExitoso()
                            } catch (ex: Exception) {
                                error = ApiConductor.mensajeDeError(ex)
                                mostrarConfirmacion = false
                            } finally {
                                guardando = false
                            }
                        }
                    },
                    enabled = !guardando,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (guardando) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    else Text("Aceptar")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { mostrarConfirmacion = false },
                    enabled = !guardando,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Cancelar")
                }
            }
        )
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Surface(shadowElevation = 3.dp, color = MaterialTheme.colorScheme.surface) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = alVolver, enabled = !guardando) { Text("‹ Volver") }
                    Text("Finalizar recorrido", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }

            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)
            ) {
                Card(shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        EtiquetaDato("Zona", recorrido.zona)
                        EtiquetaDato("Vehículo", recorrido.vehiculo)
                        EtiquetaDato("Ayudantes", recorrido.ayudantes.joinToString("\n").ifBlank { "Sin ayudantes" })
                        EtiquetaDato("Turno", recorrido.turno)
                        EtiquetaDato("Fecha y hora de inicio", "${recorrido.fecha} - ${recorrido.horaInicio}")
                    }
                }

                Spacer(Modifier.height(18.dp))

                Text("Observación del recorrido *", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = observacion,
                    onValueChange = { if (it.length <= 500) { observacion = it; error = "" } },
                    placeholder = { Text("Ingrese una observación...") },
                    minLines = 4,
                    maxLines = 6,
                    enabled = !guardando,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "${observacion.length}/500",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    textAlign = TextAlign.End
                )

                if (error.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                Spacer(Modifier.height(24.dp))

                Button(
                    onClick = { mostrarConfirmacion = true },
                    enabled = !guardando && observacion.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("FINALIZAR RECORRIDO", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}