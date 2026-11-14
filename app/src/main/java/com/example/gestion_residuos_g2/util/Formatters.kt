package com.example.gestion_residuos_g2.util

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

fun fechaLegible(fecha: String): String = runCatching {
    LocalDate.parse(fecha)
        .format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM 'de' yyyy", Locale("es", "PE")))
        .replaceFirstChar { caracter -> caracter.titlecase(Locale("es", "PE")) }
}.getOrDefault(fecha)

fun horas(inicio: String, fin: String): String {
    if (inicio.isBlank() || fin.isBlank()) return "Horario no disponible"
    return "${inicio.take(5)} - ${fin.take(5)}"
}

fun estadoLegible(estado: String): String = when (estado.lowercase()) {
    "programado" -> "Programado"
    "reprogramado" -> "Reprogramado"
    "realizado" -> "Realizado"
    "cancelado" -> "Cancelado"
    else -> estado.replaceFirstChar { it.uppercase() }
}