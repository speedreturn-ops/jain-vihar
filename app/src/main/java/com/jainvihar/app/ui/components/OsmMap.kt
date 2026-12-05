package com.jainvihar.app.ui.components

import android.graphics.Paint
import android.graphics.drawable.Drawable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.jainvihar.app.R
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline

enum class PinKind { MONK_VERIFIED, MONK_PENDING, TIRTH, ME, LIVE }

data class MapPin(
    val key: String,
    val lat: Double,
    val lng: Double,
    val kind: PinKind,
    val onClick: (() -> Unit)? = null,
)

val IndiaCenter = GeoPoint(22.5, 78.5)

/**
 * OpenStreetMap view (osmdroid) wrapped for Compose.
 *
 * @param focus when this changes, the map animates to it.
 * @param onTap if set, tapping the map reports the tapped point (used for GPS pinning).
 */
@Composable
fun OsmMap(
    modifier: Modifier = Modifier,
    pins: List<MapPin> = emptyList(),
    path: List<GeoPoint> = emptyList(),
    initialCenter: GeoPoint = IndiaCenter,
    initialZoom: Double = 5.0,
    focus: GeoPoint? = null,
    focusZoom: Double? = null,
    onTap: ((GeoPoint) -> Unit)? = null,
) {
    val context = LocalContext.current
    val currentOnTap by rememberUpdatedState(onTap)

    val icons: Map<PinKind, Drawable?> = remember {
        mapOf(
            PinKind.MONK_VERIFIED to ContextCompat.getDrawable(context, R.drawable.pin_monk),
            PinKind.MONK_PENDING to ContextCompat.getDrawable(context, R.drawable.pin_pending),
            PinKind.TIRTH to ContextCompat.getDrawable(context, R.drawable.pin_tirth),
            PinKind.ME to ContextCompat.getDrawable(context, R.drawable.pin_me),
            PinKind.LIVE to ContextCompat.getDrawable(context, R.drawable.pin_live),
        )
    }

    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            isTilesScaledToDpi = true
            minZoomLevel = 3.0
            maxZoomLevel = 19.0
            controller.setZoom(initialZoom)
            controller.setCenter(initialCenter)
            val receiver = object : MapEventsReceiver {
                override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                    val cb = currentOnTap ?: return false
                    if (p != null) cb(p)
                    return true
                }

                override fun longPressHelper(p: GeoPoint?): Boolean = false
            }
            overlays.add(0, MapEventsOverlay(receiver))
            // Let the map keep its gestures when placed inside a scrolling screen.
            setOnTouchListener { v, _ ->
                v.parent?.requestDisallowInterceptTouchEvent(true)
                false
            }
        }
    }

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    LaunchedEffect(focus, focusZoom) {
        if (focus != null) {
            if (focusZoom != null) mapView.controller.setZoom(focusZoom)
            mapView.controller.animateTo(focus)
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { mapView },
        update = { mv ->
            mv.overlays.removeAll { it is Marker || it is Polyline }
            if (path.size >= 2) {
                val line = Polyline()
                line.setPoints(path)
                line.outlinePaint.color = 0xFFD9731A.toInt()
                line.outlinePaint.strokeWidth = 9f
                line.outlinePaint.strokeCap = Paint.Cap.ROUND
                mv.overlays.add(line)
            }
            pins.forEach { p ->
                val marker = Marker(mv)
                marker.position = GeoPoint(p.lat, p.lng)
                icons[p.kind]?.let { marker.icon = it }
                if (p.kind == PinKind.ME) {
                    marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                } else {
                    marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                }
                val cb = p.onClick
                marker.setOnMarkerClickListener { _, _ ->
                    cb?.invoke()
                    true
                }
                mv.overlays.add(marker)
            }
            mv.invalidate()
        },
    )
}
