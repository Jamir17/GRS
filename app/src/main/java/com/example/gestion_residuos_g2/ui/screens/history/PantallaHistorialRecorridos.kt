package com.example.gestion_residuos_g2.ui.screens.history

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.gestion_residuos_g2.data.model.RecorridoMovil
import com.example.gestion_residuos_g2.data.network.ApiConductor
import com.example.gestion_residuos_g2.ui.components.EstadoCentrado
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun PantallaHistorialRecorridos(
    token: String,
    alVolver: () -> Unit,
    alAbrirDetalleRecorrido: (Long) -> Unit
) {
    var recorridos by remember { mutableStateOf<List<RecorridoMovil>>(emptyList()) }
    var cargando by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf("") }

    LaunchedEffect(token) {
        cargando = true
        error = ""
        try {
            recorridos = withContext(Dispatchers.IO) { ApiConductor.consultarHistorialRecorridos(token) }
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
                    Text("Historial de recorridos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }

            when {
                cargando -> EstadoCentrado("Cargando historial...", mostrandoCarga = true)
                error.isNotBlank() -> {
                    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Text(error, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                    }
                }
                recorridos.isEmpty() -> EstadoCentrado("Aún no tienes recorridos registrados.", mostrandoCarga = false)
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(recorridos, key = { it.id }) { item ->
                            Card(
                                onClick = { alAbrirDetalleRecorrido(item.id) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(item.fecha, fontWeight = FontWeight.Bold)
                                        Text("${item.horaInicio} - ${item.horaFin ?: "En curso"}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text("${item.zona}  |  ${item.vehiculo}", style = MaterialTheme.typography.bodyMedium)
                                    Spacer(Modifier.height(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            if (item.estado == "completado") "✓ Completado" else "En curso",
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}