package com.example.straywatch

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.straywatch.ui.components.AppCard
import com.example.straywatch.ui.theme.*
import com.google.firebase.firestore.FirebaseFirestore
import kotlin.math.abs

@Composable
private fun HomeStat(value: Int, label: String, color: Color, modifier: Modifier = Modifier) {
    AppCard(modifier) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value.toString(), color = color, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
            Text(label, color = TextSecondary, fontSize = 12.sp)
        }
    }
}

@Composable
fun HomeMapScreen(
    onMapClick: () -> Unit = {},
    onReportClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onEmergencyClick: () -> Unit = {}
) {
    // Live counts shown under the map card
    var active by remember { mutableStateOf(0) }
    var resolved by remember { mutableStateOf(0) }
    var stale by remember { mutableStateOf(0) }
    var showSupport by remember { mutableStateOf(false) }

    if (showSupport) {
        StrayBotSupportDialog(onDismiss = { showSupport = false })
    }

    DisposableEffect(Unit) {
        val registration = FirebaseFirestore.getInstance().collection("reports")
            .addSnapshotListener { snap, _ ->
                if (snap != null) {
                    var a = 0; var r = 0; var s = 0
                    snap.documents.forEach { d ->
                        val status = effectiveStatus(
                            d.getString("status") ?: "Reported",
                            d.getLong("timestamp") ?: System.currentTimeMillis()
                        )
                        when (status) {
                            "Resolved" -> r++
                            "Stale" -> s++
                            else -> a++
                        }
                    }
                    active = a; resolved = r; stale = s
                }
            }
        onDispose { registration.remove() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        // ---- Header ----
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.straywatch_logo), "StrayWatch logo", Modifier.size(40.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("StrayWatch", color = TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                Text("Report. Alert. Track.", color = TextSecondary, fontSize = 12.sp)
            }
            IconButton(onClick = { showSupport = true }) {
                Icon(Icons.Default.SupportAgent, "Support", tint = TextPrimary, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.width(4.dp))
            IconButton(onClick = onProfileClick) {
                Icon(Icons.Default.AccountCircle, "Profile", tint = TextPrimary, modifier = Modifier.size(30.dp))
            }
        }
        Spacer(Modifier.height(20.dp))

        // ---- Compact map preview card ----
        Box(
            Modifier.fillMaxWidth().height(190.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(SurfaceDark)
                .clickable { onMapClick() }
        ) {
            // Decorative mini-map: faint "streets" with glowing hotspots
            Canvas(Modifier.fillMaxSize()) {
                val road = TextSecondary.copy(alpha = 0.14f)
                val step = size.width / 6f
                for (i in 1..5) {
                    drawLine(road, Offset(step * i, 0f), Offset(step * i - 40f, size.height), strokeWidth = 3f)
                }
                for (j in 1..3) {
                    drawLine(road, Offset(0f, size.height * j / 4f), Offset(size.width, size.height * j / 4f + 20f), strokeWidth = 3f)
                }
                listOf(
                    Offset(0.72f, 0.30f) to 90f,
                    Offset(0.46f, 0.48f) to 60f,
                    Offset(0.22f, 0.26f) to 50f,
                    Offset(0.86f, 0.62f) to 45f
                ).forEach { (pos, radius) ->
                    val center = Offset(size.width * pos.x, size.height * pos.y)
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Primary.copy(alpha = 0.55f), Color.Transparent),
                            center = center, radius = radius
                        ),
                        radius = radius, center = center
                    )
                }
            }

            // LIVE chip
            Row(
                Modifier.align(Alignment.TopStart).padding(12.dp)
                    .background(SurfaceElevated, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(8.dp).background(Success, CircleShape))
                Spacer(Modifier.width(6.dp))
                Text("LIVE", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }

            Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                Text("Live hazard map", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text("Tap to explore reports near you", color = TextSecondary, fontSize = 12.sp)
            }

            Box(
                Modifier.align(Alignment.BottomEnd).padding(12.dp).size(40.dp).background(Primary, CircleShape),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Default.Map, "Open map", tint = Color.White, modifier = Modifier.size(22.dp)) }
        }

        Spacer(Modifier.height(16.dp))

        // ---- Actions ----
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = onMapClick,
                modifier = Modifier.weight(1f).height(52.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Primary)
            ) {
                Icon(Icons.Default.Map, null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Open live map", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            OutlinedButton(
                onClick = onReportClick,
                modifier = Modifier.weight(1f).height(52.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, Primary),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Primary)
            ) {
                Icon(Icons.Default.CameraAlt, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Report hazard", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = onEmergencyClick,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Danger)
        ) {
            Icon(Icons.Default.LocalHospital, null, tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("🚨 Emergency Vet / NGO SOS", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }

        // ---- Live stats ----
        Spacer(Modifier.height(24.dp))
        Text("Right now", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HomeStat(active, "Active", Warning, Modifier.weight(1f))
            HomeStat(resolved, "Resolved", Success, Modifier.weight(1f))
            HomeStat(stale, "Stale", Danger, Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "Counts update live as the community reports and verifies hazards.",
            color = TextSecondary, fontSize = 12.sp
        )
        Spacer(Modifier.height(16.dp))
    }
}

private data class HeatDot(val id: String, val offset: Offset, val radiusPx: Float, val color: Color)

/**
 * Fully interactive 2D Heatmap Screen with roads, building blocks, pinch-to-zoom, and panning.
 */
@Composable
fun FullHeatmapScreen(onBackClick: () -> Unit = {}, onHotspotClick: (String) -> Unit = {}, onAddReportClick: () -> Unit = {}) {
    var liveReports by remember { mutableStateOf<List<Map<String, Any>>>(emptyList()) }
    val db = FirebaseFirestore.getInstance()

    LaunchedEffect(Unit) {
        db.collection("reports").addSnapshotListener { snapshot, _ ->
            if (snapshot != null) liveReports = snapshot.documents.mapNotNull { doc ->
                doc.data?.toMutableMap()?.apply { put("id", doc.id) }
            }
        }
    }

    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    val density = LocalDensity.current

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF090C14))) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(0.5f, 6f)
                        offset += pan
                    }
                }
        ) {
            val wPx = with(density) { maxWidth.toPx() }
            val hPx = with(density) { maxHeight.toPx() }
            val centerX = wPx / 2f + offset.x
            val centerY = hPx / 2f + offset.y
            val mapRadius = minOf(wPx, hPx) * 0.45f * scale

            val dots = remember(liveReports, scale, offset, wPx, hPx) {
                liveReports.mapNotNull { report ->
                    val id = report["id"] as? String ?: return@mapNotNull null
                    val status = report["status"] as? String ?: "Reported"
                    val timestamp = (report["timestamp"] as? Long) ?: System.currentTimeMillis()
                    val weight = ((report["resolveWeight"] as? Long) ?: 0L) + ((report["confirmCount"] as? Long) ?: 0L)
                    val display = effectiveStatus(status, timestamp)
                    val dotColor = when (display) { "Resolved" -> Success; "Stale" -> Danger; else -> Warning }

                    val hashX = ((abs(id.hashCode()) % 1000) / 500f - 1f) * mapRadius * 1.2f
                    val hashY = (((abs(id.hashCode()) / 1000) % 1000) / 500f - 1f) * mapRadius * 1.2f

                    val x = centerX + hashX
                    val y = centerY + hashY
                    val sz = (14f + weight * 4f).coerceAtMost(36f) * scale

                    HeatDot(id, Offset(x, y), sz, dotColor)
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(dots) {
                        detectTapGestures { tap ->
                            val hit = dots.minByOrNull { (it.offset - tap).getDistance() }
                            if (hit != null && (hit.offset - tap).getDistance() < hit.radiusPx + 35f) {
                                onHotspotClick(hit.id)
                            }
                        }
                    }
            ) {
                // 1. Draw procedural city building / house blocks
                val blockSpacing = 160f * scale
                val blockWidth = 110f * scale
                val blockHeight = 70f * scale
                val startX = (offset.x % blockSpacing)
                val startY = (offset.y % blockSpacing)

                var bx = startX - blockSpacing
                while (bx < size.width + blockSpacing) {
                    var by = startY - blockSpacing
                    while (by < size.height + blockSpacing) {
                        drawRect(
                            color = Color(0xFF131826),
                            topLeft = Offset(bx + 8f, by + 8f),
                            size = androidx.compose.ui.geometry.Size(blockWidth - 16f, blockHeight - 16f)
                        )
                        by += blockSpacing
                    }
                    bx += blockSpacing
                }

                // 2. Draw road and street grid layout
                var rx = startX
                while (rx < size.width) {
                    drawLine(Color(0xFF222B45), Offset(rx, 0f), Offset(rx, size.height), strokeWidth = 12f * scale.coerceAtMost(2f))
                    rx += blockSpacing
                }
                var ry = startY
                while (ry < size.height) {
                    drawLine(Color(0xFF222B45), Offset(0f, ry), Offset(size.width, ry), strokeWidth = 12f * scale.coerceAtMost(2f))
                    ry += blockSpacing
                }

                // 3. Draw heatmap glow halos & report hotspot pins on top
                dots.forEach { dot ->
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(dot.color.copy(alpha = 0.5f), Color.Transparent),
                            center = dot.offset,
                            radius = dot.radiusPx * 4f
                        ),
                        radius = dot.radiusPx * 4f,
                        center = dot.offset
                    )
                    drawCircle(
                        color = dot.color,
                        radius = dot.radiusPx * 0.8f,
                        center = dot.offset
                    )
                }
            }
        }

        // Top bar
        Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBackClick, modifier = Modifier.background(Color(0x88000000), CircleShape)) {
                Icon(Icons.Default.ArrowBack, "Back", tint = Color.White)
            }
            Spacer(modifier = Modifier.width(16.dp))
            Text("Interactive Street Heatmap", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }

        // Zoom controls (+ / - / reset buttons)
        Column(
            modifier = Modifier.align(Alignment.CenterEnd).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FloatingActionButton(
                onClick = { scale = (scale * 1.3f).coerceAtMost(6f) },
                containerColor = SurfaceDark,
                modifier = Modifier.size(44.dp)
            ) { Icon(Icons.Default.Add, "Zoom in", tint = Color.White) }

            FloatingActionButton(
                onClick = { scale = (scale / 1.3f).coerceAtLeast(0.5f) },
                containerColor = SurfaceDark,
                modifier = Modifier.size(44.dp)
            ) { Icon(Icons.Default.Remove, "Zoom out", tint = Color.White) }

            FloatingActionButton(
                onClick = { scale = 1f; offset = Offset.Zero },
                containerColor = SurfaceDark,
                modifier = Modifier.size(44.dp)
            ) { Icon(Icons.Default.Refresh, "Reset zoom", tint = Color.White) }
        }

        FloatingActionButton(
            onClick = onAddReportClick,
            containerColor = Primary,
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
        ) { Icon(Icons.Default.Add, "Add report", tint = Color.White) }
    }
}
