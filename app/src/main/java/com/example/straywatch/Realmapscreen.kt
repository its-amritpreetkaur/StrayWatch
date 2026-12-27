package com.example.straywatch

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.straywatch.ui.theme.*
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.firebase.firestore.FirebaseFirestore
import com.google.maps.android.compose.*
import com.google.maps.android.heatmaps.HeatmapTileProvider
import com.google.maps.android.heatmaps.WeightedLatLng

private data class MapPin(
    val id: String, val position: LatLng, val title: String,
    val status: String, val weight: Double
)

/**
 * Real Google Map with a heatmap layer.
 * - Zoomed out: glowing heatmap shows where reports cluster.
 * - Zoomed in (zoom >= 14): tappable markers appear on top of the heatmap, over real roads/buildings.
 */
@Composable
fun RealMapScreen(
    onBackClick: () -> Unit = {},
    onHotspotClick: (String) -> Unit = {},
    onAddReportClick: () -> Unit = {}
) {
    val context = LocalContext.current

    // Google Maps crashes the whole app if the API key is missing from the manifest.
    // Check first, and fall back to the stylized globe instead of closing the app.
    val hasApiKey = remember {
        try {
            val meta = context.packageManager
                .getApplicationInfo(context.packageName, PackageManager.GET_META_DATA).metaData
            val key = meta?.getString("com.google.android.geo.API_KEY")
            !key.isNullOrBlank() && key != "YOUR_KEY_HERE"
        } catch (e: Exception) {
            false
        }
    }
    if (!hasApiKey) {
        Box(Modifier.fillMaxSize()) {
            FullHeatmapScreen(onBackClick, onHotspotClick, onAddReportClick)
            Box(
                Modifier.align(Alignment.BottomStart).padding(16.dp).widthIn(max = 250.dp)
                    .background(Color(0xCC000000), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    "Showing the stylized globe. Add a Google Maps API key to enable the real map.",
                    color = Color.White, fontSize = 11.sp
                )
            }
        }
        return
    }

    val db = FirebaseFirestore.getInstance()
    var pins by remember { mutableStateOf<List<MapPin>>(emptyList()) }

    var hasLocation by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { hasLocation = it }
    LaunchedEffect(Unit) { if (!hasLocation) permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION) }

    // Live Firestore feed: only reports that actually have coordinates
    DisposableEffect(Unit) {
        val listener = db.collection("reports").addSnapshotListener { snap, _ ->
            if (snap != null) pins = snap.documents.mapNotNull { d ->
                val lat = d.getDouble("latitude") ?: return@mapNotNull null
                val lng = d.getDouble("longitude") ?: return@mapNotNull null
                val status = effectiveStatus(d.getString("status") ?: "Reported", d.getLong("timestamp") ?: System.currentTimeMillis())
                val votes = (d.getLong("confirmCount") ?: 0L) + (d.getLong("resolveWeight") ?: 0L)
                MapPin(d.id, LatLng(lat, lng), d.getString("hazardType") ?: "Hazard", status, 1.0 + votes)
            }
        }
        onDispose { listener.remove() }
    }

    val cameraState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(30.9010, 75.8573), 11f)
    }

    // Once reports load, fly to the first one so the demo starts on real data
    var centered by remember { mutableStateOf(false) }
    LaunchedEffect(pins) {
        if (!centered && pins.isNotEmpty()) {
            cameraState.animate(CameraUpdateFactory.newLatLngZoom(pins.first().position, 13f))
            centered = true
        }
    }

    // Heatmap layer: active reports only, weighted by community activity
    val heatProvider = remember(pins) {
        val points = pins.filter { it.status != "Resolved" }.map { WeightedLatLng(it.position, it.weight) }
        if (points.isEmpty()) null
        else HeatmapTileProvider.Builder().weightedData(points).radius(45).build()
    }

    val showMarkers = cameraState.position.zoom >= 14f

    Box(Modifier.fillMaxSize()) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraState,
            properties = MapProperties(isMyLocationEnabled = hasLocation),
            uiSettings = MapUiSettings(
                zoomControlsEnabled = true,
                myLocationButtonEnabled = hasLocation,
                compassEnabled = true,
                zoomGesturesEnabled = true,
                scrollGesturesEnabled = true,
                tiltGesturesEnabled = true,
                rotationGesturesEnabled = true
            )
        ) {
            heatProvider?.let { TileOverlay(tileProvider = it, fadeIn = true) }

            if (showMarkers) pins.forEach { pin ->
                val hue = when (pin.status) {
                    "Resolved" -> BitmapDescriptorFactory.HUE_GREEN
                    "Stale" -> BitmapDescriptorFactory.HUE_RED
                    else -> BitmapDescriptorFactory.HUE_ORANGE
                }
                Marker(
                    state = rememberMarkerState(key = pin.id, position = pin.position),
                    title = pin.title,
                    snippet = pin.status,
                    icon = BitmapDescriptorFactory.defaultMarker(hue),
                    onClick = { onHotspotClick(pin.id); true }
                )
            }
        }

        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBackClick, modifier = Modifier.background(Color(0xAA000000), CircleShape)) {
                Icon(Icons.Default.ArrowBack, "Back", tint = Color.White)
            }
            Spacer(Modifier.width(12.dp))
            Box(Modifier.background(Color(0xAA000000), RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 8.dp)) {
                Text("Live hazard map", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }

        if (!showMarkers && pins.isNotEmpty()) {
            Box(
                Modifier.align(Alignment.BottomStart).padding(16.dp)
                    .background(Color(0xAA000000), RoundedCornerShape(10.dp)).padding(horizontal = 10.dp, vertical = 6.dp)
            ) { Text("Zoom in to see individual reports", color = Color.White, fontSize = 12.sp) }
        }

        FloatingActionButton(
            onClick = onAddReportClick, containerColor = Primary,
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
        ) { Icon(Icons.Default.Add, "Add report", tint = Color.White) }
    }
}