package com.example.straywatch

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.straywatch.ui.components.AppCard
import com.example.straywatch.ui.components.StatusBadge
import com.example.straywatch.ui.theme.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

data class AdminReport(
    val id: String = "",
    val type: String = "",
    val status: String = "Reported",
    val locationDetail: String = "",
    val authorName: String = "",
    val imageUrl: String = "",
    val isEmergency: Boolean = false,
    val timestamp: Long = 0L
)

@Composable
fun AdminDashboardScreen(onLogoutClick: () -> Unit = {}) {
    val db = FirebaseFirestore.getInstance()
    val auth = FirebaseAuth.getInstance()
    var reports by remember { mutableStateOf<List<AdminReport>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var filterStatus by remember { mutableStateOf("All") }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        db.collection("reports").addSnapshotListener { snap, _ ->
            if (snap != null) {
                reports = snap.documents.map { doc ->
                    AdminReport(
                        id = doc.id,
                        type = doc.getString("hazardType") ?: "Hazard",
                        status = doc.getString("status") ?: "Reported",
                        locationDetail = doc.getString("locationDetail") ?: "",
                        authorName = doc.getString("authorName") ?: "Citizen",
                        imageUrl = doc.getString("imageUrl") ?: "",
                        isEmergency = doc.getBoolean("isEmergency") == true,
                        timestamp = doc.getLong("timestamp") ?: System.currentTimeMillis()
                    )
                }
                isLoading = false
            }
        }
    }

    val filteredReports = reports.filter {
        when (filterStatus) {
            "Emergency" -> it.isEmergency
            "Reported" -> it.status == "Reported"
            "In Progress" -> it.status == "In Progress"
            "Resolved" -> it.status == "Resolved"
            else -> true
        }
    }

    Column(Modifier.fillMaxSize().background(Background).padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("Municipal Corp. Admin", color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                Text("Manage & Resolve Incidents", color = TextSecondary, fontSize = 12.sp)
            }
            IconButton(onClick = {
                auth.signOut()
                onLogoutClick()
            }, modifier = Modifier.background(SurfaceDark, CircleShape)) {
                Icon(Icons.Default.Logout, "Log out", tint = Danger)
            }
        }
        Spacer(Modifier.height(16.dp))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("All", "Emergency", "Reported", "In Progress", "Resolved").forEach { status ->
                FilterChip(
                    selected = filterStatus == status,
                    onClick = { filterStatus = status },
                    label = { Text(status, fontSize = 11.sp) }
                )
            }
        }
        Spacer(Modifier.height(16.dp))

        when {
            isLoading -> CircularProgressIndicator(color = Primary, modifier = Modifier.align(Alignment.CenterHorizontally))
            filteredReports.isEmpty() -> Text("No reports matching filter.", color = TextSecondary, modifier = Modifier.align(Alignment.CenterHorizontally))
            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                items(filteredReports) { report ->
                    AppCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(report.type, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                        if (report.isEmergency) {
                                            StatusBadge("EMERGENCY")
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text("Location: ${report.locationDetail}", color = TextSecondary, fontSize = 13.sp)
                                    Text("Reported by: ${report.authorName}", color = TextSecondary, fontSize = 12.sp)
                                }
                                StatusBadge(report.status)
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        db.collection("reports").document(report.id).update("status", "In Progress")
                                            .addOnSuccessListener { Toast.makeText(context, "Marked In Progress", Toast.LENGTH_SHORT).show() }
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Warning)
                                ) { Text("Mark In Progress", fontSize = 11.sp) }

                                Button(
                                    onClick = {
                                        db.collection("reports").document(report.id).update("status", "Resolved", "resolveWeight", 5)
                                            .addOnSuccessListener { Toast.makeText(context, "Marked Done / Resolved", Toast.LENGTH_SHORT).show() }
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = Success)
                                ) { Text("Mark Done", fontSize = 11.sp) }
                            }
                        }
                    }
                }
            }
        }
    }
}
