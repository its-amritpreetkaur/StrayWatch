package com.example.straywatch

import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.straywatch.ui.components.AppCard
import com.example.straywatch.ui.components.StatusBadge
import com.example.straywatch.ui.theme.*
import com.google.firebase.firestore.FirebaseFirestore

data class VetNgoContact(
    val name: String,
    val type: String, // "Vet Hospital" or "Rescue NGO"
    val address: String,
    val phone: String,
    val hours: String,
    val distance: String
)

@Composable
fun VetNgoScreen(onEmergencyClick: () -> Unit = {}) {
    val context = LocalContext.current
    val db = FirebaseFirestore.getInstance()
    var emergencies by remember { mutableStateOf<List<AdminReport>>(emptyList()) }

    val contacts = remember {
        listOf(
            VetNgoContact("City 24/7 Animal Hospital", "Vet Hospital", "Civil Lines, Main Road", "+19876543210", "Open 24/7", "1.2 km away"),
            VetNgoContact("Paws & Claws Rescue NGO", "Rescue NGO", "Model Town, Sector 4", "+19876543211", "9:00 AM - 8:00 PM", "2.5 km away"),
            VetNgoContact("Municipal Veterinary Clinic", "Vet Hospital", "GT Road Bypass", "+19876543212", "8:00 AM - 6:00 PM", "3.8 km away"),
            VetNgoContact("SafeHaven Animal Welfare", "Rescue NGO", "Central Market Lane", "+19876543213", "Open 24/7", "4.1 km away")
        )
    }

    LaunchedEffect(Unit) {
        db.collection("reports").whereEqualTo("isEmergency", true).addSnapshotListener { snap, _ ->
            if (snap != null) {
                emergencies = snap.documents.map { doc ->
                    AdminReport(
                        id = doc.id,
                        type = doc.getString("hazardType") ?: "Emergency",
                        status = doc.getString("status") ?: "Reported",
                        locationDetail = doc.getString("locationDetail") ?: "",
                        authorName = doc.getString("authorName") ?: "Citizen",
                        isEmergency = true,
                        timestamp = doc.getLong("timestamp") ?: System.currentTimeMillis()
                    )
                }
            }
        }
    }

    Column(Modifier.fillMaxSize().background(Background).padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("Vets & Rescue NGOs", color = TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                Text("Emergency contacts & active dispatches", color = TextSecondary, fontSize = 12.sp)
            }
            IconButton(
                onClick = onEmergencyClick,
                modifier = Modifier.background(Danger.copy(alpha = 0.2f), CircleShape)
            ) {
                Icon(Icons.Default.LocalHospital, "Emergency SOS", tint = Danger)
            }
        }
        Spacer(Modifier.height(16.dp))

        if (emergencies.isNotEmpty()) {
            Text("🚨 Active Emergency Dispatches", color = Danger, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 180.dp)) {
                items(emergencies) { em ->
                    AppCard(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(em.type, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text(em.locationDetail, color = TextSecondary, fontSize = 12.sp)
                            }
                            StatusBadge(em.status)
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        Text("Verified Nearby Contacts", color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
            items(contacts) { contact ->
                AppCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(contact.name, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                    StatusBadge(contact.type)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(contact.address, color = TextSecondary, fontSize = 13.sp)
                                Text("${contact.hours} • ${contact.distance}", color = TextSecondary, fontSize = 12.sp)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${contact.phone}"))
                                try {
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Could not launch dialer", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(42.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Primary)
                        ) {
                            Icon(Icons.Default.Phone, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Call Now (${contact.phone})", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}
