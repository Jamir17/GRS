package com.example.gestion_residuos_g2.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.gestion_residuos_g2.data.model.ProgramacionMovil
import com.example.gestion_residuos_g2.util.estadoLegible
import com.example.gestion_residuos_g2.util.horas

@Composable
fun TarjetaProgramacion(programacion: ProgramacionMovil, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    programacion.grupo,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                EstadoProgramacion(programacion.estado)
            }
            Spacer(Modifier.height(10.dp))
            EtiquetaDato("Zona", programacion.zona)
            EtiquetaDato("Turno", "${programacion.turno} (${horas(programacion.horaInicio, programacion.horaFin)})")
            EtiquetaDato("Vehículo", programacion.vehiculo)
            EtiquetaDato("Ayudantes", "${programacion.cantidadAyudantes} asignado(s)")
            Spacer(Modifier.height(8.dp))
            Text(
                "Tocar para ver detalles",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}

@Composable
fun EstadoProgramacion(estado: String) {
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
fun EtiquetaDato(etiqueta: String, valor: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(etiqueta, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(valor, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun EstadoCentrado(mensaje: String, mostrandoCarga: Boolean) {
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