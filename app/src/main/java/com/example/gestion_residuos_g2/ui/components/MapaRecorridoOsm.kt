package com.example.gestion_residuos_g2.ui.components

import android.graphics.Color
import android.preference.PreferenceManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.example.gestion_residuos_g2.data.model.PuntoCoordenada
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline

@Composable
fun MapaRecorridoOsm(
    puntos: List<PuntoCoordenada>,
    modifier: Modifier = Modifier,
    modoEnVivo: Boolean = false
) {
    val contexto = LocalContext.current

    // Inicializar configuración de caché de osmdroid una vez
    remember {
        Configuration.getInstance().load(
            contexto,
            PreferenceManager.getDefaultSharedPreferences(contexto)
        )
        Configuration.getInstance().userAgentValue = contexto.packageName
        true
    }

    val mapView = remember {
        MapView(contexto).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            controller.setZoom(16.0)
            // Coordenada por defecto (José Leonardo Ortiz / Chiclayo)
            controller.setCenter(GeoPoint(-6.7625, -79.8444))
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            mapView.onDetach()
        }
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier,
        update = { mapa ->
            mapa.overlays.clear()

            if (puntos.isNotEmpty()) {
                val geoPoints = puntos.map { GeoPoint(it.latitud, it.longitud) }

                // Dibujar la línea azul de la ruta
                val linea = Polyline().apply {
                    setPoints(geoPoints)
                    outlinePaint.color = Color.parseColor("#0D6EFD")
                    outlinePaint.strokeWidth = 10f
                }
                mapa.overlays.add(linea)

                // Marcador de inicio
                val marcadorInicio = Marker(mapa).apply {
                    position = geoPoints.first()
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    title = "Inicio del recorrido"
                }
                mapa.overlays.add(marcadorInicio)

                // Marcador final o actual
                if (geoPoints.size > 1) {
                    val marcadorFin = Marker(mapa).apply {
                        position = geoPoints.last()
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        title = if (modoEnVivo) "Ubicación actual" else "Fin del recorrido"
                    }
                    mapa.overlays.add(marcadorFin)
                }

                // Centrar cámara en el último punto registrado
                mapa.controller.animateTo(geoPoints.last())
            }

            mapa.invalidate()
        }
    )
}