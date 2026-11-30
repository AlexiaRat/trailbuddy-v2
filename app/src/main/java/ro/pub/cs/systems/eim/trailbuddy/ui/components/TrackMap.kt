package ro.pub.cs.systems.eim.trailbuddy.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.CameraMoveStartedReason
import com.google.maps.android.compose.Circle
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapType
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import ro.pub.cs.systems.eim.trailbuddy.BuildConfig
import ro.pub.cs.systems.eim.trailbuddy.domain.model.TrackPoint
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.SafeGreen
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.AlertRed
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TrailOrange

private const val CLOSE_ZOOM = 15.5f

@Composable
fun TrackMap(
    points: List<TrackPoint>,
    modifier: Modifier = Modifier,
    follow: Boolean = false,
    showMyLocation: Boolean = false,
    marker: LatLng? = null,
    progress: Float = 1f,

    contentPadding: PaddingValues = PaddingValues(),
    markerTitle: String? = null,
    markerSnippet: String? = null,
    startLabel: String? = null,
    endLabel: String? = null,

    showEndpoints: Boolean = !follow,

    mapType: MapType = MapType.TERRAIN,

    myPosition: LatLng? = null,

    followUser: Boolean = true,

    recenterRequest: Int = 0,

    onUserMovedMap: (() -> Unit)? = null,

    showMyLocationButton: Boolean = showMyLocation,

    pulseUserPosition: Boolean = false,
) {
    if (!BuildConfig.HAS_MAPS_KEY) {
        Box(modifier) {
            if (follow && points.size < 2) {
                Box(Modifier.fillMaxSize().topoLines(MaterialTheme.colorScheme.outlineVariant))
            } else {
                TrackCanvas(points, Modifier.fillMaxSize(), progress = progress)
            }
            Text(
                "Harta simplificata",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(contentPadding)
                    .padding(4.dp),
            )
        }
        return
    }

    val latLngs = remember(points) { points.map { LatLng(it.latitude, it.longitude) } }
    val initial = latLngs.lastOrNull() ?: marker ?: myPosition ?: LatLng(45.9432, 24.9668)
    val cameraState = rememberCameraPositionState {
        val known = latLngs.isNotEmpty() || marker != null || myPosition != null
        position = CameraPosition.fromLatLngZoom(initial, if (known) 15f else 6f)
    }
    var mapLoaded by remember { mutableStateOf(false) }

    LaunchedEffect(mapLoaded, latLngs.size, follow, followUser, myPosition, recenterRequest) {
        if (!mapLoaded) return@LaunchedEffect
        if (follow) {
            if (!followUser) return@LaunchedEffect
            val target = latLngs.lastOrNull() ?: myPosition ?: return@LaunchedEffect

            val update = if (cameraState.position.zoom < CLOSE_ZOOM - 3f) {
                CameraUpdateFactory.newLatLngZoom(target, CLOSE_ZOOM)
            } else {
                CameraUpdateFactory.newLatLng(target)
            }
            cameraState.animate(update, 600)
        } else {
            val all = latLngs + listOfNotNull(marker)
            if (all.size >= 2) {
                val bounds = LatLngBounds.builder().apply { all.forEach { include(it) } }.build()
                cameraState.animate(CameraUpdateFactory.newLatLngBounds(bounds, 80), 800)
            } else if (all.size == 1) {
                cameraState.animate(CameraUpdateFactory.newLatLngZoom(all[0], 15f), 800)
            }
        }
    }

    val currentOnUserMoved by rememberUpdatedState(onUserMovedMap)
    LaunchedEffect(cameraState) {
        snapshotFlow { cameraState.isMoving && cameraState.cameraMoveStartedReason == CameraMoveStartedReason.GESTURE }
            .collect { byGesture -> if (byGesture) currentOnUserMoved?.invoke() }
    }

    val properties = remember(mapType, showMyLocation) {
        MapProperties(mapType = mapType, isMyLocationEnabled = showMyLocation)
    }
    val uiSettings = remember(showMyLocationButton) {
        MapUiSettings(zoomControlsEnabled = false, myLocationButtonEnabled = showMyLocationButton)
    }

    val visible = if (progress >= 1f) latLngs else latLngs.take((latLngs.size * progress).toInt().coerceAtLeast(2))
    Box(modifier) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraState,
            contentPadding = contentPadding,
            properties = properties,
            uiSettings = uiSettings,
            onMapLoaded = { mapLoaded = true },
        ) {
            if (visible.size >= 2) {
                Polyline(points = visible, color = TrailOrange, width = 12f)
            }
            val start = latLngs.firstOrNull()
            if (showEndpoints && start != null) {
                val startState = remember(start) { MarkerState(position = start) }
                Marker(
                    state = startState,
                    title = "Start",
                    snippet = startLabel,
                    icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN),
                )
                val end = latLngs.last()

                if (latLngs.size >= 2 && progress >= 1f && end != start) {
                    val endState = remember(end) { MarkerState(position = end) }
                    Marker(
                        state = endState,
                        title = "Sosire",
                        snippet = endLabel,
                        icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED),
                    )
                }
            } else if (start != null) {
                Circle(center = start, radius = 8.0, fillColor = SafeGreen, strokeColor = SafeGreen, strokeWidth = 2f)
            }
            marker?.let {
                Circle(center = it, radius = 40.0, fillColor = AlertRed.copy(alpha = 0.35f), strokeColor = AlertRed, strokeWidth = 4f)
                if (markerTitle != null) {
                    val alertState = remember(it) { MarkerState(position = it) }
                    Marker(
                        state = alertState,
                        title = markerTitle,
                        snippet = markerSnippet,
                        icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED),
                    )
                }
            }
        }

        if (pulseUserPosition && follow) {
            UserPulseOverlay(
                active = followUser && latLngs.isNotEmpty(),
                contentPadding = contentPadding,
                isUserPanning = { cameraState.isMoving && cameraState.cameraMoveStartedReason == CameraMoveStartedReason.GESTURE },
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}

@Composable
private fun UserPulseOverlay(
    active: Boolean,
    contentPadding: PaddingValues,
    isUserPanning: () -> Boolean,
    modifier: Modifier = Modifier,
) {
    val reduced = rememberReducedMotion()
    val color = MaterialTheme.colorScheme.primary
    val wave: State<Float>? = if (active && !reduced) {
        rememberInfiniteTransition(label = "userPulse").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1_800, easing = LinearEasing)),
            label = "userPulseWave",
        )
    } else {
        null
    }
    Box(
        modifier.drawBehind {
            if (!active || isUserPanning()) return@drawBehind
            val left = contentPadding.calculateLeftPadding(layoutDirection).toPx()
            val right = contentPadding.calculateRightPadding(layoutDirection).toPx()
            val top = contentPadding.calculateTopPadding().toPx()
            val bottom = contentPadding.calculateBottomPadding().toPx()
            val center = Offset(
                x = left + (size.width - left - right) / 2f,
                y = top + (size.height - top - bottom) / 2f,
            )
            val base = 11.dp.toPx()
            val reach = 34.dp.toPx()
            val p = wave?.value
            if (p == null) {
                drawCircle(color.copy(alpha = 0.18f), radius = base + reach * 0.35f, center = center)
                return@drawBehind
            }

            for (shift in floatArrayOf(0f, 0.5f)) {
                val t = (p + shift) % 1f
                val radius = base + reach * t
                drawCircle(color.copy(alpha = 0.22f * (1f - t)), radius = radius, center = center)
                drawCircle(
                    color = color.copy(alpha = 0.55f * (1f - t)),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx()),
                )
            }
        },
    )
}
