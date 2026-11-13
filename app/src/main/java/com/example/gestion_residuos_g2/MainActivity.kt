package com.example.gestion_residuos_g2

import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.gestion_residuos_g2.ui.theme.Gestion_residuos_g2Theme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

// URL exclusivamente para el emulador Android durante el desarrollo.
private const val API_BASE = "http://10.0.2.2:8000/api/conductor"
private const val PERMISO_RED_LOCAL = "android.permission.ACCESS_LOCAL_NETWORK"

data class SesionConductor(val token: String, val nombre: String)

data class ProgramacionMovil(
    val id: Long,
    val fecha: String,
    val estado: String,
    val grupo: String,
    val zona: String,
    val turno: String,
    val horaInicio: String,
    val horaFin: String,
    val vehiculo: String,
    val cantidadAyudantes: Int,
    val observaciones: String
)

data class DetalleProgramacionMovil(
    val resumen: ProgramacionMovil,
    val ayudantes: List<String>
)

private class ErrorApi(val codigo: Int, mensaje: String) : Exception(mensaje)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            Gestion_residuos_g2Theme {
                var sesion by remember { mutableStateOf<SesionConductor?>(null) }
                var programacionSeleccionada by remember { mutableStateOf<Long?>(null) }

                val actual = sesion
                when {
                    actual == null -> PantallaLogin(
                        onLoginCorrecto = { nuevaSesion ->
                            sesion = nuevaSesion
                            programacionSeleccionada = null
                        }
                    )
                    programacionSeleccionada != null -> PantallaDetalleProgramacion(
                        token = actual.token,
                        id = programacionSeleccionada!!,
                        alVolver = { programacionSeleccionada = null }
                    )
                    else -> PantallaMisProgramaciones(
                        sesion = actual,
                        alAbrirDetalle = { id -> programacionSeleccionada = id },
                        alCerrarSesion = {
                            programacionSeleccionada = null
                            sesion = null
                        }
                    )
                }
            }
        }
    }
}

// Esta función solo se usa cuando el emulador tiene Android 17+ con targetSdk 37+.
private fun necesitaPermisoRedLocal(contexto: android.content.Context): Boolean {
    val depuracion = (contexto.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    return depuracion &&
            Build.VERSION.SDK_INT >= 37 &&
            contexto.applicationInfo.targetSdkVersion >= 37 &&
            contexto.checkSelfPermission(PERMISO_RED_LOCAL) != PackageManager.PERMISSION_GRANTED
}

// Cliente HTTP sencillo. Todas las llamadas se realizan con Dispatchers.IO.
private fun pedirApi(
    ruta: String,
    metodo: String = "GET",
    token: String? = null,
    cuerpo: JSONObject? = null
): JSONObject {
    val conexion = URL("$API_BASE$ruta").openConnection() as HttpURLConnection
    try {
        conexion.requestMethod = metodo
        conexion.connectTimeout = 10000
        conexion.readTimeout = 10000
        // No seguir redirecciones silenciosamente: algunas devuelven HTML
        // (por ejemplo, una pantalla de inicio de sesión web).
        conexion.instanceFollowRedirects = false
        conexion.setRequestProperty("Accept", "application/json")
        if (token != null) {
            conexion.setRequestProperty("Authorization", "Bearer $token")
        }
        if (cuerpo != null) {
            conexion.doOutput = true
            conexion.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            conexion.outputStream.use { flujo ->
                flujo.write(cuerpo.toString().toByteArray(Charsets.UTF_8))
            }
        }

        val codigo = conexion.responseCode
        val tipo = conexion.contentType ?: "no indicado"
        val flujo = if (codigo in 200..299) conexion.inputStream else conexion.errorStream
        val texto = flujo?.bufferedReader()?.use { it.readText() }.orEmpty()

        // Solo registramos metadatos, nunca credenciales, tokens ni el cuerpo HTTP.
        android.util.Log.i(
            "RSU_API",
            "Ruta=$ruta, HTTP=$codigo, Content-Type=$tipo, caracteres=${texto.length}"
        )

        if (codigo in 300..399) {
            throw ErrorApi(
                codigo,
                "Laravel redirigió /api/conductor$ruta (HTTP $codigo), " +
                        "en vez de responder con JSON. Revise las rutas y los middlewares."
            )
        }

        val json = try {
            JSONObject(texto)
        } catch (excepcion: org.json.JSONException) {
            // Nunca registramos el HTML completo: podría contener información privada.
            // Solo obtenemos el título de la página para identificar su origen.
            val tituloHtml = Regex("(?is)<title[^>]*>(.*?)</title>")
                .find(texto)?.groupValues?.getOrNull(1)
                ?.replace(Regex("\\s+"), " ")
                ?.trim()?.take(100)
                ?: "(sin título HTML)"
            val servidor = conexion.getHeaderField("Server") ?: "no indicado"
            android.util.Log.e(
                "RSU_API",
                "Respuesta no JSON. URL=${conexion.url}, HTTP=$codigo, " +
                        "Content-Type=$tipo, Server=$servidor, titulo=$tituloHtml",
                excepcion
            )
            throw ErrorApi(
                codigo,
                "El servidor respondió HTTP $codigo ($tipo). " +
                        "Página recibida: $tituloHtml. " +
                        "Se esperaba JSON de /api/conductor$ruta."
            )
        }

        if (codigo !in 200..299) {
            throw ErrorApi(
                codigo,
                campo(json, "message", "La solicitud falló (HTTP $codigo).")
            )
        }
        return json
    } finally {
        conexion.disconnect()
    }
}

private fun campo(objeto: JSONObject?, nombre: String, defecto: String = "-"): String {
    if (objeto == null || !objeto.has(nombre) || objeto.isNull(nombre)) return defecto
    return objeto.optString(nombre).takeIf { it.isNotBlank() && it != "null" } ?: defecto
}

private fun iniciarSesion(correo: String, clave: String): SesionConductor {
    val datos = JSONObject().apply {
        put("email", correo)
        put("password", clave)
        put("device_name", "RSU Android")
    }
    val respuesta = pedirApi("/login", metodo = "POST", cuerpo = datos)
    val token = campo(respuesta, "token", "")
    val usuario = respuesta.optJSONObject("usuario")
    if (token.isBlank() || usuario == null) {
        throw IllegalStateException("Laravel devolvió una sesión incompleta.")
    }
    val nombre = listOf(
        campo(usuario, "nombre", ""),
        campo(usuario, "apellidos", "")
    ).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "Conductor" }
    return SesionConductor(token, nombre)
}

private fun parsearProgramacion(json: JSONObject): ProgramacionMovil {
    val horario = json.optJSONObject("horario")
    val vehiculo = json.optJSONObject("vehiculo")
    val placa = campo(vehiculo, "placa", "")
    val nombreVehiculo = campo(vehiculo, "nombre", "")
    val descripcionVehiculo = listOf(placa, nombreVehiculo)
        .filter { it.isNotBlank() }.joinToString(" - ").ifBlank { "Sin vehículo" }

    return ProgramacionMovil(
        id = json.optLong("id"),
        fecha = campo(json, "fecha"),
        estado = campo(json, "estado"),
        grupo = campo(json, "grupo", "Sin grupo"),
        zona = campo(json, "zona", "Sin zona"),
        turno = campo(json, "turno", "Sin turno"),
        horaInicio = campo(horario, "inicio", ""),
        horaFin = campo(horario, "fin", ""),
        vehiculo = descripcionVehiculo,
        cantidadAyudantes = json.optInt("cantidad_ayudantes", 0),
        observaciones = campo(json, "observaciones", "Sin observaciones")
    )
}

private fun consultarProgramaciones(token: String): List<ProgramacionMovil> {
    val respuesta = pedirApi("/programaciones", token = token)
    val registros = respuesta.optJSONArray("programaciones")
        ?: throw IllegalStateException("Laravel no envió la lista de programaciones.")
    return (0 until registros.length()).mapNotNull { posicion ->
        registros.optJSONObject(posicion)?.let(::parsearProgramacion)
    }.sortedWith(compareBy<ProgramacionMovil> { it.fecha }.thenBy { it.id })
}

private fun consultarDetalle(token: String, id: Long): DetalleProgramacionMovil {
    val respuesta = pedirApi("/programaciones/$id", token = token)
    val programacion = respuesta.optJSONObject("programacion")
        ?: throw IllegalStateException("Laravel no envió el detalle solicitado.")
    val lista = programacion.optJSONArray("ayudantes") ?: JSONArray()
    val ayudantes = (0 until lista.length()).mapNotNull { i ->
        lista.optJSONObject(i)?.let { campo(it, "nombre", "") }
    }.filter { it.isNotBlank() }
    return DetalleProgramacionMovil(parsearProgramacion(programacion), ayudantes)
}

private fun cerrarSesion(token: String) {
    pedirApi("/logout", metodo = "POST", token = token)
}

private fun mensajeDeError(error: Exception): String = when (error) {
    is ErrorApi -> when (error.codigo) {
        401 -> "Credenciales incorrectas o sesión vencida. ${error.message.orEmpty()}"
        403 -> "No tienes autorización para esta operación. ${error.message.orEmpty()}"
        404 -> "Ruta no encontrada en Laravel (HTTP 404). ${error.message.orEmpty()}"
        419 -> "Laravel rechazó la solicitud (HTTP 419). ${error.message.orEmpty()}"
        429 -> "Demasiados intentos de acceso. Espera un minuto antes de volver a probar."
        500 -> "Laravel devolvió un error interno (HTTP 500). ${error.message.orEmpty()}"
        else -> error.message ?: "Error del servidor."
    }
    is SocketTimeoutException -> "La conexión tardó demasiado. Verifica que Laravel esté encendido."
    else -> "No se pudo comunicar con Laravel. Comprueba la conexión y vuelve a intentarlo."
}

private fun fechaLegible(fecha: String): String = runCatching {
    LocalDate.parse(fecha)
        .format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM 'de' yyyy", Locale("es", "PE")))
        .replaceFirstChar { caracter -> caracter.titlecase(Locale("es", "PE")) }
}.getOrDefault(fecha)

private fun horas(inicio: String, fin: String): String {
    if (inicio.isBlank() || fin.isBlank()) return "Horario no disponible"
    return "${inicio.take(5)} - ${fin.take(5)}"
}

private fun estadoLegible(estado: String): String = when (estado.lowercase()) {
    "programado" -> "Programado"
    "reprogramado" -> "Reprogramado"
    "realizado" -> "Realizado"
    "cancelado" -> "Cancelado"
    else -> estado.replaceFirstChar { it.uppercase() }
}

@Composable
fun PantallaLogin(onLoginCorrecto: (SesionConductor) -> Unit) {
    var correo by rememberSaveable { mutableStateOf("") }
    var contrasena by rememberSaveable { mutableStateOf("") }
    var cargando by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val contexto = LocalContext.current
    val scope = rememberCoroutineScope()

    val ejecutarLogin: () -> Unit = {
        if (!cargando) {
            cargando = true
            error = ""
            scope.launch {
                try {
                    val nuevaSesion = withContext(Dispatchers.IO) {
                        iniciarSesion(correo.trim(), contrasena)
                    }
                    contrasena = ""
                    onLoginCorrecto(nuevaSesion)
                } catch (excepcion: Exception) {
                    error = mensajeDeError(excepcion)
                } finally {
                    cargando = false
                }
            }
        }
    }

    val permisoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) ejecutarLogin()
        else error = "Permite el acceso a la red local para probar la conexión con Laravel."
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                "RSU CONDUCTOR",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Sistema de Gestión de Residuos Sólidos Urbanos",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(32.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Iniciar sesión", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text("Ingrese sus credenciales de acceso", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(22.dp))
                    OutlinedTextField(
                        value = correo,
                        onValueChange = { correo = it; error = "" },
                        label = { Text("Correo electrónico") },
                        singleLine = true,
                        enabled = !cargando,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(14.dp))
                    OutlinedTextField(
                        value = contrasena,
                        onValueChange = { contrasena = it; error = "" },
                        label = { Text("Contraseña") },
                        singleLine = true,
                        enabled = !cargando,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (error.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Text(error, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                    }
                    Spacer(Modifier.height(24.dp))
                    Button(
                        onClick = {
                            if (necesitaPermisoRedLocal(contexto)) {
                                permisoLauncher.launch(PERMISO_RED_LOCAL)
                            } else ejecutarLogin()
                        },
                        enabled = !cargando && correo.isNotBlank() && contrasena.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (cargando) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                        else Text("Iniciar sesión", fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(28.dp))
            Text("Municipalidad Distrital de José Leonardo Ortiz", style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text("Acceso exclusivo para personal autorizado", style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun PantallaMisProgramaciones(
    sesion: SesionConductor,
    alAbrirDetalle: (Long) -> Unit,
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
                consultarProgramaciones(sesion.token)
            }
        } catch (excepcion: Exception) {
            error = mensajeDeError(excepcion)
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
                        TextButton(
                            onClick = {
                                if (!cerrando) {
                                    cerrando = true
                                    scope.launch {
                                        try {
                                            withContext(Dispatchers.IO) { cerrarSesion(sesion.token) }
                                            alCerrarSesion()
                                        } catch (excepcion: Exception) {
                                            error = mensajeDeError(excepcion)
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

@Composable
private fun TarjetaProgramacion(programacion: ProgramacionMovil, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(programacion.grupo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                EstadoProgramacion(programacion.estado)
            }
            Spacer(Modifier.height(10.dp))
            EtiquetaDato("Zona", programacion.zona)
            EtiquetaDato("Turno", "${programacion.turno} (${horas(programacion.horaInicio, programacion.horaFin)})")
            EtiquetaDato("Vehículo", programacion.vehiculo)
            EtiquetaDato("Ayudantes", "${programacion.cantidadAyudantes} asignado(s)")
            Spacer(Modifier.height(8.dp))
            Text("Tocar para ver detalles", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun EstadoProgramacion(estado: String) {
    val reprogramado = estado == "reprogramado"
    Surface(
        shape = RoundedCornerShape(40.dp),
        color = if (reprogramado) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer
    ) {
        Text(
            estadoLegible(estado),
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelMedium
        )
    }
}

@Composable
private fun EtiquetaDato(etiqueta: String, valor: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(etiqueta, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(valor, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun EstadoCentrado(mensaje: String, mostrandoCarga: Boolean) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (mostrandoCarga) {
                CircularProgressIndicator()
                Spacer(Modifier.height(16.dp))
            }
            Text(mensaje)
        }
    }
}

@Composable
fun PantallaDetalleProgramacion(token: String, id: Long, alVolver: () -> Unit) {
    var detalle by remember(token, id) { mutableStateOf<DetalleProgramacionMovil?>(null) }
    var cargando by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf("") }
    var recarga by remember { mutableIntStateOf(0) }

    LaunchedEffect(token, id, recarga) {
        cargando = true
        error = ""
        try {
            detalle = withContext(Dispatchers.IO) { consultarDetalle(token, id) }
        } catch (excepcion: Exception) {
            error = mensajeDeError(excepcion)
        } finally {
            cargando = false
        }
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
                        "Detalle de Programación",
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
                                Text("Ayudantes asignados", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(10.dp))
                                if (info.ayudantes.isEmpty()) {
                                    Text("No hay ayudantes registrados para esta programación.")
                                } else {
                                    info.ayudantes.forEachIndexed { index, nombre ->
                                        Text("${index + 1}. $nombre", modifier = Modifier.padding(vertical = 5.dp))
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(20.dp))
                        Text(
                            "La validación de asistencia y el inicio de recorrido se incorporarán en el siguiente módulo.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}
