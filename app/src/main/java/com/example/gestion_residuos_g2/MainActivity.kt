package com.example.gestion_residuos_g2

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import com.example.gestion_residuos_g2.data.model.RecorridoMovil
import com.example.gestion_residuos_g2.data.model.SesionConductor
import com.example.gestion_residuos_g2.ui.screens.detail.PantallaDetalleProgramacion
import com.example.gestion_residuos_g2.ui.screens.history.PantallaDetalleRecorrido
import com.example.gestion_residuos_g2.ui.screens.history.PantallaHistorialRecorridos
import com.example.gestion_residuos_g2.ui.screens.home.PantallaMisProgramaciones
import com.example.gestion_residuos_g2.ui.screens.login.PantallaLogin
import com.example.gestion_residuos_g2.ui.screens.tracking.PantallaFinalizarRecorrido
import com.example.gestion_residuos_g2.ui.screens.tracking.PantallaRecorridoEnCurso
import com.example.gestion_residuos_g2.ui.theme.Gestion_residuos_g2Theme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            Gestion_residuos_g2Theme {
                var sesion by remember { mutableStateOf<SesionConductor?>(null) }
                var pantallaActual by remember { mutableStateOf("home") }
                var programacionId by remember { mutableStateOf<Long?>(null) }
                var recorridoEnCurso by remember { mutableStateOf<RecorridoMovil?>(null) }
                var recorridoHistorialId by remember { mutableStateOf<Long?>(null) }

                val actual = sesion
                if (actual == null) {
                    PantallaLogin(
                        onLoginCorrecto = { nuevaSesion ->
                            sesion = nuevaSesion
                            pantallaActual = "home"
                        }
                    )
                } else {
                    when (pantallaActual) {
                        "detail" -> PantallaDetalleProgramacion(
                            token = actual.token,
                            id = programacionId!!,
                            alVolver = { pantallaActual = "home" },
                            alIniciarRecorrido = { id ->
                                programacionId = id
                                pantallaActual = "tracking"
                            }
                        )
                        "tracking" -> PantallaRecorridoEnCurso(
                            token = actual.token,
                            programacionId = programacionId!!,
                            alVolver = { pantallaActual = "detail" },
                            alIrAFinalizar = { rec ->
                                recorridoEnCurso = rec
                                pantallaActual = "finish"
                            }
                        )
                        "finish" -> PantallaFinalizarRecorrido(
                            token = actual.token,
                            recorrido = recorridoEnCurso!!,
                            alVolver = { pantallaActual = "tracking" },
                            alFinalizarExitoso = {
                                recorridoEnCurso = null
                                pantallaActual = "history"
                            }
                        )
                        "history" -> PantallaHistorialRecorridos(
                            token = actual.token,
                            alVolver = { pantallaActual = "home" },
                            alAbrirDetalleRecorrido = { recId ->
                                recorridoHistorialId = recId
                                pantallaActual = "history_detail"
                            }
                        )
                        "history_detail" -> PantallaDetalleRecorrido(
                            token = actual.token,
                            recorridoId = recorridoHistorialId!!,
                            alVolver = { pantallaActual = "history" }
                        )
                        else -> PantallaMisProgramaciones(
                            sesion = actual,
                            alAbrirDetalle = { id ->
                                programacionId = id
                                pantallaActual = "detail"
                            },
                            alAbrirHistorial = { pantallaActual = "history" },
                            alCerrarSesion = {
                                sesion = null
                                pantallaActual = "home"
                            }
                        )
                    }
                }
            }
        }
    }
}