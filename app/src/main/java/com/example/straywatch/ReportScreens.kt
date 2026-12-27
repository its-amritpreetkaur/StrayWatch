package com.example.straywatch

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.straywatch.ui.components.*
import com.example.straywatch.ui.theme.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

data class Report(
    val id: String,
    val type: String,
    val status: String,
    val timestamp: Long = 0L,
    val locationDetail: String = "",
    val imageUrl: String = "",
    val confirmCount: Int = 0
)
data class Comment(val id: String = "", val text: String = "", val handle: String = "", val timestamp: Long = 0L)

@Composable
fun MyReportsScreen(onItemClick: (String) -> Unit = {}, onEditClick: () -> Unit = {}) {
    val auth = FirebaseAuth.getInstance()
    val db = FirebaseFirestore.getInstance()
    var userReports by remember { mutableStateOf<List<Report>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        auth.currentUser?.let { user ->
            db.collection("reports").whereEqualTo("userId", user.uid).get().addOnSuccessListener { docs ->
                userReports = docs.map {
                    Report(
                        id = it.id,
                        type = it.getString("hazardType") ?: "Unknown",
                        status = it.getString("status") ?: "Reported",
                        timestamp = it.getLong("timestamp") ?: 0L,
                        locationDetail = it.getString("locationDetail") ?: "",
                        imageUrl = it.getString("imageUrl") ?: "",
                        confirmCount = (it.getLong("confirmCount") ?: 0L).toInt()
                    )
                }
                isLoading = false
            }.addOnFailureListener { isLoading = false }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(Background).padding(16.dp)) {
        Text("My reports", color = TextPrimary, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(modifier = Modifier.height(20.dp))

        when {
            isLoading -> CircularProgressIndicator(color = Primary, modifier = Modifier.align(Alignment.CenterHorizontally))
            userReports.isEmpty() -> Text("No reports found.", color = TextSecondary, modifier = Modifier.align(Alignment.CenterHorizontally))
            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(userReports) { report ->
                    AppCard(Modifier.fillMaxWidth().clickable { onItemClick(report.id) }) {
                        Row(Modifier.padding(14.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            // Thumbnail box supporting Base64 and URLs
                            Box(
                                Modifier.size(64.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(SurfaceDark),
                                contentAlignment = Alignment.Center
                            ) {
                                if (report.imageUrl.isNotBlank()) {
                                    Base64Image(
                                        model = report.imageUrl,
                                        contentDescription = "Hazard photo",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Icon(Icons.Default.Warning, null, tint = Primary, modifier = Modifier.size(28.dp))
                                }
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(report.type, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                if (report.locationDetail.isNotBlank()) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(report.locationDetail, color = TextSecondary, fontSize = 13.sp, maxLines = 1)
                                }
                                Spacer(Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StatusBadge(effectiveStatus(report.status, report.timestamp))
                                    if (report.confirmCount > 0) {
                                        Text("• ${report.confirmCount} confirms", color = TextSecondary, fontSize = 11.sp)
                                    }
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Icon(Icons.Default.ChevronRight, "View", tint = TextSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EditReportScreen(onSaveClick: () -> Unit = {}, onBackClick: () -> Unit = {}) {
    Column(modifier = Modifier.fillMaxSize().background(Background).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBackClick, modifier = Modifier.background(SurfaceDark, CircleShape)) {
                Icon(Icons.Default.ArrowBack, "Back", tint = TextPrimary)
            }
            Spacer(Modifier.width(16.dp))
            Text("Edit report", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(24.dp))

        AppCard(Modifier.fillMaxWidth()) {
            Text(
                "Editing submitted reports is locked to maintain community trust and data integrity.",
                color = TextSecondary, modifier = Modifier.padding(16.dp)
            )
        }
        Spacer(Modifier.weight(1f))

        Button(
            onClick = onBackClick, modifier = Modifier.fillMaxWidth().height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Primary)
        ) { Text("Return", color = Color.White, fontWeight = FontWeight.Bold) }
    }
}
