package com.example.gestion_residuos_g2.data.model

data class SesionConductor(
    val token: String,
    val nombre: String,
    val dni: String = ""
)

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

data class AyudanteAsistencia(
    val id: Long,
    val nombre: String,
    val presente: Boolean
)

data class RecorridoActivoResumen(
    val id: Long,
    val estado: String,
    val fechaHoraInicio: String
)

data class DetalleProgramacionMovil(
    val resumen: ProgramacionMovil,
    val esHoy: Boolean,
    val conductorPresente: Boolean,
    val ayudantes: List<AyudanteAsistencia>,
    val todosAsistieron: Boolean,
    val puedeIniciarRecorrido: Boolean,
    val recorridoActual: RecorridoActivoResumen?
)

data class PuntoCoordenada(
    val latitud: Double,
    val longitud: Double,
    val hora: String = ""
)

data class RecorridoMovil(
    val id: Long,
    val programacionId: Long,
    val fecha: String,
    val horaInicio: String,
    val horaFin: String?,
    val fechaHoraInicioIso: String,
    val estado: String, // "en_curso" | "completado"
    val zona: String,
    val vehiculo: String,
    val turno: String,
    val ayudantes: List<String>,
    val observacion: String,
    val coordenadas: List<PuntoCoordenada> = emptyList()
)