package com.example.gestion_residuos_g2.data.network

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import com.example.gestion_residuos_g2.data.model.AyudanteAsistencia
import com.example.gestion_residuos_g2.data.model.DetalleProgramacionMovil
import com.example.gestion_residuos_g2.data.model.ProgramacionMovil
import com.example.gestion_residuos_g2.data.model.PuntoCoordenada
import com.example.gestion_residuos_g2.data.model.RecorridoActivoResumen
import com.example.gestion_residuos_g2.data.model.RecorridoMovil
import com.example.gestion_residuos_g2.data.model.SesionConductor
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL

object ApiConductor {
    // URL exclusivamente para el emulador Android durante el desarrollo.
    private const val API_BASE = "http://10.0.2.2:8000/api/conductor"
    const val PERMISO_RED_LOCAL = "android.permission.ACCESS_LOCAL_NETWORK"

    private class ErrorApi(val codigo: Int, mensaje: String) : Exception(mensaje)

    fun necesitaPermisoRedLocal(contexto: Context): Boolean {
        val depuracion = (contexto.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        return depuracion &&
                Build.VERSION.SDK_INT >= 37 &&
                contexto.applicationInfo.targetSdkVersion >= 37 &&
                contexto.checkSelfPermission(PERMISO_RED_LOCAL) != PackageManager.PERMISSION_GRANTED
    }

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

            Log.i("RSU_API", "Ruta=$ruta, HTTP=$codigo, Content-Type=$tipo, caracteres=${texto.length}")

            if (codigo in 300..399) {
                throw ErrorApi(
                    codigo,
                    "Laravel redirigió /api/conductor$ruta (HTTP $codigo), " +
                            "en vez de responder con JSON. Revise las rutas y los middlewares."
                )
            }

            val json = try {
                JSONObject(texto)
            } catch (excepcion: JSONException) {
                val tituloHtml = Regex("(?is)<title[^>]*>(.*?)</title>")
                    .find(texto)?.groupValues?.getOrNull(1)
                    ?.replace(Regex("\\s+"), " ")
                    ?.trim()?.take(100)
                    ?: "(sin título HTML)"
                val servidor = conexion.getHeaderField("Server") ?: "no indicado"
                Log.e(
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

    fun iniciarSesion(correo: String, clave: String): SesionConductor {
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

    fun consultarProgramaciones(token: String): List<ProgramacionMovil> {
        val respuesta = pedirApi("/programaciones", token = token)
        val registros = respuesta.optJSONArray("programaciones")
            ?: throw IllegalStateException("Laravel no envió la lista de programaciones.")
        return (0 until registros.length()).mapNotNull { posicion ->
            registros.optJSONObject(posicion)?.let(::parsearProgramacion)
        }.sortedWith(compareBy<ProgramacionMovil> { it.fecha }.thenBy { it.id })
    }

    fun consultarDetalle(token: String, id: Long): DetalleProgramacionMovil {
        val respuesta = pedirApi("/programaciones/$id", token = token)
        val prog = respuesta.optJSONObject("programacion")
            ?: throw IllegalStateException("Laravel no envió el detalle solicitado.")

        val lista = prog.optJSONArray("ayudantes") ?: JSONArray()
        val ayudantes = (0 until lista.length()).mapNotNull { i ->
            lista.optJSONObject(i)?.let { item ->
                AyudanteAsistencia(
                    id = item.optLong("id"),
                    nombre = campo(item, "nombre", ""),
                    presente = item.optBoolean("presente", false)
                )
            }
        }.filter { it.nombre.isNotBlank() }

        val recJson = prog.optJSONObject("recorrido_actual")
        val recorridoActual = if (recJson != null) {
            RecorridoActivoResumen(
                id = recJson.optLong("id"),
                estado = campo(recJson, "estado"),
                fechaHoraInicio = campo(recJson, "fecha_hora_inicio")
            )
        } else null

        return DetalleProgramacionMovil(
            resumen = parsearProgramacion(prog),
            esHoy = prog.optBoolean("es_hoy", false),
            conductorPresente = prog.optBoolean("conductor_presente", false),
            ayudantes = ayudantes,
            todosAsistieron = prog.optBoolean("todos_asistieron", false),
            puedeIniciarRecorrido = prog.optBoolean("puede_iniciar_recorrido", false),
            recorridoActual = recorridoActual
        )
    }
    // --- AGREGA ESTOS NUEVOS MÉTODOS EN ApiConductor.kt ---
    private fun parsearRecorrido(json: JSONObject): RecorridoMovil {
        val ayudantesArr = json.optJSONArray("ayudantes") ?: JSONArray()
        val ayudantes = (0 until ayudantesArr.length()).mapNotNull { i ->
            ayudantesArr.optString(i).takeIf { it.isNotBlank() }
        }

        val coordsArr = json.optJSONArray("coordenadas") ?: JSONArray()
        val coordenadas = (0 until coordsArr.length()).mapNotNull { i ->
            coordsArr.optJSONObject(i)?.let { c ->
                PuntoCoordenada(
                    latitud = c.optDouble("latitud"),
                    longitud = c.optDouble("longitud"),
                    hora = campo(c, "hora", "")
                )
            }
        }

        return RecorridoMovil(
            id = json.optLong("id"),
            programacionId = json.optLong("programacion_id"),
            fecha = campo(json, "fecha"),
            horaInicio = campo(json, "hora_inicio"),
            horaFin = json.optString("hora_fin").takeIf { it.isNotBlank() && it != "null" },
            fechaHoraInicioIso = campo(json, "fecha_hora_inicio_iso", ""),
            estado = campo(json, "estado"),
            zona = campo(json, "zona", "Sin zona"),
            vehiculo = campo(json, "vehiculo", "Sin vehículo"),
            turno = campo(json, "turno", "Sin turno"),
            ayudantes = ayudantes,
            observacion = campo(json, "observacion", "Sin incidencias."),
            coordenadas = coordenadas
        )
    }

    fun iniciarRecorrido(token: String, programacionId: Long, lat: Double?, lng: Double?): RecorridoMovil {
        val cuerpo = JSONObject().apply {
            if (lat != null && lng != null) {
                put("latitud", lat)
                put("longitud", lng)
            }
        }
        val respuesta = pedirApi(
            ruta = "/programaciones/$programacionId/iniciar-recorrido",
            metodo = "POST",
            token = token,
            cuerpo = cuerpo
        )
        val rec = respuesta.optJSONObject("recorrido")
            ?: throw IllegalStateException("No se recibió el recorrido iniciado.")
        return parsearRecorrido(rec)
    }

    fun registrarCoordenada(token: String, recorridoId: Long, lat: Double, lng: Double) {
        val cuerpo = JSONObject().apply {
            put("latitud", lat)
            put("longitud", lng)
        }
        pedirApi(
            ruta = "/recorridos/$recorridoId/coordenadas",
            metodo = "POST",
            token = token,
            cuerpo = cuerpo
        )
    }

    fun finalizarRecorrido(token: String, recorridoId: Long, observacion: String): RecorridoMovil {
        val cuerpo = JSONObject().apply {
            put("observacion", observacion)
        }
        val respuesta = pedirApi(
            ruta = "/recorridos/$recorridoId/finalizar",
            metodo = "POST",
            token = token,
            cuerpo = cuerpo
        )
        val rec = respuesta.optJSONObject("recorrido")
            ?: throw IllegalStateException("No se recibió el recorrido finalizado.")
        return parsearRecorrido(rec)
    }

    fun consultarHistorialRecorridos(token: String): List<RecorridoMovil> {
        val respuesta = pedirApi("/recorridos", token = token)
        val lista = respuesta.optJSONArray("recorridos") ?: JSONArray()
        return (0 until lista.length()).mapNotNull { i ->
            lista.optJSONObject(i)?.let(::parsearRecorrido)
        }
    }

    fun consultarDetalleRecorrido(token: String, recorridoId: Long): RecorridoMovil {
        val respuesta = pedirApi("/recorridos/$recorridoId", token = token)
        val rec = respuesta.optJSONObject("recorrido")
            ?: throw IllegalStateException("No se recibió el detalle del recorrido.")
        return parsearRecorrido(rec)
    }

    fun cerrarSesion(token: String) {
        pedirApi("/logout", metodo = "POST", token = token)
    }

    fun mensajeDeError(error: Exception): String = when (error) {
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
}