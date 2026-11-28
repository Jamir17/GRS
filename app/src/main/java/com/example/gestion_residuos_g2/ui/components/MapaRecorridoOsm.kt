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
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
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

    remember {
        val config = Configuration.getInstance()
        config.load(contexto, PreferenceManager.getDefaultSharedPreferences(contexto))
        config.userAgentValue = "GestionResiduosConductor/1.0"
        true
    }

    // Proveedor Esri World Street Map (gratuito, sin API Key y sin bloqueo en Android)
    // Nota: Esri usa el orden /{z}/{y}/{x} en su URL
    val fuenteMapaEsri: OnlineTileSourceBase = remember {
        object : XYTileSource(
            "EsriWorldStreetMap",
            0, 19, 256, ".jpg",
            arrayOf("https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/")
        ) {
            override fun getTileURLString(pMapTileIndex: Long): String {
                val zoom = MapTileIndex.getZoom(pMapTileIndex)
                val x = MapTileIndex.getX(pMapTileIndex)
                val y = MapTileIndex.getY(pMapTileIndex)
                return "$baseUrl$zoom/$y/$x"
            }
        }
    }

    val mapView = remember {
        MapView(contexto).apply {
            setTileSource(fuenteMapaEsri)
            setMultiTouchControls(true)
            controller.setZoom(16.0)
            // Coordenada inicial en Chiclayo / José Leonardo Ortiz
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

                val linea = Polyline().apply {
                    setPoints(geoPoints)
                    outlinePaint.color = Color.parseColor("#0D6EFD")
                    outlinePaint.strokeWidth = 10f
                }
                mapa.overlays.add(linea)

                val marcadorInicio = Marker(mapa).apply {
                    position = geoPoints.first()
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    title = "Inicio del recorrido"
                }
                mapa.overlays.add(marcadorInicio)

                if (geoPoints.size > 1) {
                    val marcadorFin = Marker(mapa).apply {
                        position = geoPoints.last()
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        title = if (modoEnVivo) "Ubicación actual" else "Fin del recorrido"
                    }
                    mapa.overlays.add(marcadorFin)
                }

                mapa.controller.animateTo(geoPoints.last())
            }

            mapa.invalidate()
        }
    )
}