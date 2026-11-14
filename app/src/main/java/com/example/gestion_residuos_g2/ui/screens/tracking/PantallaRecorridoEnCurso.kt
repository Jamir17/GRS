package com.example.gestion_residuos_g2.ui.screens.tracking

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.gestion_residuos_g2.data.model.PuntoCoordenada
import com.example.gestion_residuos_g2.data.model.RecorridoMovil
import com.example.gestion_residuos_g2.data.network.ApiConductor
import com.example.gestion_residuos_g2.ui.components.EstadoCentrado
import com.example.gestion_residuos_g2.ui.components.MapaRecorridoOsm
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
fun PantallaRecorridoEnCurso(
    token: String,
    programacionId: Long,
    alVolver: () -> Unit,
    alIrAFinalizar: (RecorridoMovil) -> Unit
) {
    val contexto = LocalContext.current
    var recorrido by remember { mutableStateOf<RecorridoMovil?>(null) }
    var puntos by remember { mutableStateOf<List<PuntoCoordenada>>(emptyList()) }
    var cargando by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf("") }
    var segundosTranscurridos by remember { mutableLongStateOf(0L) }
    var tienePermisoGps by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(contexto, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permisoGpsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permisos ->
        tienePermisoGps = permisos[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permisos[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (!tienePermisoGps) {
            error = "Se requiere permiso de ubicación GPS para registrar el recorrido."
            cargando = false
        }
    }

    // 1. Solicitar permiso e iniciar recorrido
    LaunchedEffect(tienePermisoGps) {
        if (!tienePermisoGps) {
            permisoGpsLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
            return@LaunchedEffect
        }

        cargando = true
        error = ""
        try {
            val ubicacionInicial = obtenerUbicacionActual(contexto)
            val recIniciado = withContext(Dispatchers.IO) {
                ApiConductor.iniciarRecorrido(
                    token = token,
                    programacionId = programacionId,
                    lat = ubicacionInicial?.first,
                    lng = ubicacionInicial?.second
                )
            }
            recorrido = recIniciado
            if (ubicacionInicial != null) {
                puntos = listOf(PuntoCoordenada(ubicacionInicial.first, ubicacionInicial.second))
            }
        } catch (ex: Exception) {
            error = ApiConductor.mensajeDeError(ex)
        } finally {
            cargando = false
        }
    }

    // 2. Cronómetro cada 1 segundo
    LaunchedEffect(recorrido?.id) {
        if (recorrido == null) return@LaunchedEffect
        while (true) {
            delay(1000L)
            segundosTranscurridos++
        }
    }

    // 3. Envío de coordenadas GPS cada 5 segundos
    LaunchedEffect(recorrido?.id, tienePermisoGps) {
        val recActual = recorrido ?: return@LaunchedEffect
        if (!tienePermisoGps) return@LaunchedEffect

        while (true) {
            delay(5000L)
            val coords = obtenerUbicacionActual(contexto)
            if (coords != null) {
                val nuevoPunto = PuntoCoordenada(coords.first, coords.second)
                puntos = puntos + nuevoPunto
                runCatching {
                    withContext(Dispatchers.IO) {
                        ApiConductor.registrarCoordenada(token, recActual.id, coords.first, coords.second)
                    }
                }
            }
        }
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Surface(shadowElevation = 3.dp, color = MaterialTheme.colorScheme.surface) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = alVolver) { Text("‹ Volver") }
                        Text("Recorrido en curso", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    if (recorrido != null) {
                        Button(
                            onClick = { alIrAFinalizar(recorrido!!) },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Detener", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            when {
                cargando -> EstadoCentrado("Iniciando recorrido y conectando GPS...", mostrandoCarga = true)
                error.isNotBlank() -> {
                    Column(
                        Modifier.fillMaxSize().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(error, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = alVolver) { Text("Volver") }
                    }
                }
                recorrido != null -> {
                    val rec = recorrido!!
                    Column(Modifier.fillMaxSize()) {
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Zona: ${rec.zona}", fontWeight = FontWeight.Bold)
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            "● En ruta",
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text("Vehículo: ${rec.vehiculo}", style = MaterialTheme.typography.bodySmall)
                                if (rec.ayudantes.isNotEmpty()) {
                                    Text("Ayudantes: ${rec.ayudantes.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }

                        // Mapa OpenStreetMap en vivo
                        MapaRecorridoOsm(
                            puntos = puntos,
                            modoEnVivo = true,
                            modifier = Modifier.fillMaxWidth().weight(1f)
                        )

                        Surface(shadowElevation = 6.dp, color = MaterialTheme.colorScheme.surface) {
                            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                                Text(
                                    "● Registrando ubicación cada 5 segundos...",
                                    color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(10.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column {
                                        val ultima = puntos.lastOrNull()
                                        Text(
                                            text = if (ultima != null) String.format(Locale.US, "%.4f, %.4f", ultima.latitud, ultima.longitud) else "Obteniendo GPS...",
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text("Coordenadas actuales", style = MaterialTheme.typography.labelSmall)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(formatearCronometro(segundosTranscurridos), fontWeight = FontWeight.Bold)
                                        Text("Tiempo transcurrido", style = MaterialTheme.typography.labelSmall)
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

@SuppressLint("MissingPermission")
private suspend fun obtenerUbicacionActual(contexto: Context): Pair<Double, Double>? = runCatching {
    val cliente = LocationServices.getFusedLocationProviderClient(contexto)
    val loc = cliente.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, CancellationTokenSource().token).await()
        ?: cliente.lastLocation.await()
    if (loc != null) Pair(loc.latitude, loc.longitude) else null
}.getOrNull()

private fun formatearCronometro(segundos: Long): String {
    val h = segundos / 3600
    val m = (segundos % 3600) / 60
    val s = segundos % 60
    return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
}