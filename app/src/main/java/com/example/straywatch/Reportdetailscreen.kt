package com.example.straywatch

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.straywatch.ui.components.*
import com.example.straywatch.ui.theme.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

data class DetailReport(
    val id: String = "", val type: String = "", val status: String = "Reported",
    val location: String = "", val imageUrl: String = "", val userId: String = "",
    val latitude: Double = 0.0, val longitude: Double = 0.0,
    val resolveWeight: Int = 0, val confirmCount: Int = 0, val fakeFlagCount: Int = 0,
    val timestamp: Long = 0L,
    val voters: List<String> = emptyList()
)

@Composable
fun ReportDetailScreen(reportId: String? = null, onBackClick: () -> Unit = {}) {
    val db = FirebaseFirestore.getInstance()
    val auth = FirebaseAuth.getInstance()
    val context = LocalContext.current

    var report by remember { mutableStateOf<DetailReport?>(null) }
    var comments by remember { mutableStateOf<List<Comment>>(emptyList()) }
    var newComment by remember { mutableStateOf("") }
    var myTrustScore by remember { mutableStateOf(50) }
    var myAnonHandle by remember { mutableStateOf("Citizen_" + (auth.currentUser?.uid?.take(4)?.uppercase() ?: "XXXX")) }

    val currentUserId = auth.currentUser?.uid ?: "unknown"
    val hasVoted = report?.voters?.contains(currentUserId) == true

    LaunchedEffect(reportId) {
        if (reportId == null) return@LaunchedEffect

        db.collection("reports").document(reportId).addSnapshotListener { doc, _ ->
            if (doc != null && doc.exists()) {
                report = DetailReport(
                    id = doc.id,
                    type = doc.getString("hazardType") ?: "Unknown hazard",
                    status = doc.getString("status") ?: "Reported",
                    location = doc.getString("locationDetail") ?: "",
                    imageUrl = doc.getString("imageUrl") ?: "",
                    userId = doc.getString("userId") ?: "",
                    latitude = doc.getDouble("latitude") ?: 0.0,
                    longitude = doc.getDouble("longitude") ?: 0.0,
                    resolveWeight = (doc.getLong("resolveWeight") ?: 0L).toInt(),
                    confirmCount = (doc.getLong("confirmCount") ?: 0L).toInt(),
                    fakeFlagCount = (doc.getLong("fakeFlagCount") ?: 0L).toInt(),
                    timestamp = doc.getLong("timestamp") ?: System.currentTimeMillis(),
                    voters = (doc.get("voters") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
                )
            }
        }

        db.collection("reports").document(reportId).collection("comments")
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .addSnapshotListener { snap, _ ->
                if (snap != null) comments = snap.documents.map {
                    Comment(id = it.id, text = it.getString("text") ?: "", handle = it.getString("handle") ?: "Anonymous")
                }
            }

        auth.currentUser?.uid?.let { uid ->
            db.collection("users").document(uid).get().addOnSuccessListener { doc ->
                doc.getString("anonHandle")?.let { myAnonHandle = it }
                myTrustScore = (doc.getLong("trustScore") ?: 50L).toInt()
            }
        }
    }

    // Strict single vote per user ID (either resolved or still there)
    fun castResolveVote() {
        val r = report ?: return
        if (r.voters.contains(currentUserId)) {
            Toast.makeText(context, "You have already voted on this report", Toast.LENGTH_SHORT).show()
            return
        }
        val weight = UserRepo.getTrustWeight(myTrustScore)
        val ref = db.collection("reports").document(r.id)
        db.runTransaction { t ->
            val votersList = (t.get(ref).get("voters") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
            if (votersList.contains(currentUserId)) return@runTransaction
            val current = (t.get(ref).getLong("resolveWeight") ?: 0L) + weight
            t.update(ref, "resolveWeight", current)
            t.update(ref, "voters", FieldValue.arrayUnion(currentUserId))
            if (current >= 5) t.update(ref, "status", "Resolved")
            null
        }.addOnSuccessListener { Toast.makeText(context, "Vote counted (+$weight weight)", Toast.LENGTH_SHORT).show() }
    }

    fun castStillThereVote() {
        val r = report ?: return
        if (r.voters.contains(currentUserId)) {
            Toast.makeText(context, "You have already voted on this report", Toast.LENGTH_SHORT).show()
            return
        }
        val ref = db.collection("reports").document(r.id)
        db.runTransaction { t ->
            val votersList = (t.get(ref).get("voters") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
            if (votersList.contains(currentUserId)) return@runTransaction
            val current = t.get(ref).getLong("confirmCount") ?: 0L
            t.update(ref, "confirmCount", current + 1)
            t.update(ref, "voters", FieldValue.arrayUnion(currentUserId))
            null
        }.addOnSuccessListener { Toast.makeText(context, "Confirmation recorded!", Toast.LENGTH_SHORT).show() }
    }

    fun flagAsFake() {
        val r = report ?: return
        db.collection("reports").document(r.id).update("fakeFlagCount", FieldValue.increment(1))
        UserRepo.flagReportAuthor(r.userId)
        Toast.makeText(context, "Reported. Thanks for keeping the map accurate.", Toast.LENGTH_SHORT).show()
    }

    Column(Modifier.fillMaxSize().background(Background)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp)) {
            IconButton(onClick = onBackClick, modifier = Modifier.background(SurfaceDark, CircleShape)) {
                Icon(Icons.Default.ArrowBack, "Back", tint = TextPrimary)
            }
            Spacer(Modifier.height(12.dp))

            AppCard(Modifier.fillMaxWidth().height(220.dp)) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (report?.imageUrl?.isNotEmpty() == true)
                        Base64Image(report!!.imageUrl, "Hazard photo", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    else Icon(Icons.Filled.Image, "No image", tint = TextSecondary, modifier = Modifier.size(44.dp))
                    report?.let {
                        val displayStatus = effectiveStatus(it.status, it.timestamp)
                        StatusBadge(displayStatus, Modifier.align(Alignment.TopEnd).padding(10.dp))
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Text(report?.type ?: "Loading...", color = TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
            Text(report?.location ?: "", color = TextSecondary, fontSize = 15.sp)
            Spacer(Modifier.height(16.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = { castStillThereVote() },
                    modifier = Modifier.weight(1f).height(48.dp),
                    enabled = !hasVoted
                ) {
                    Text("Still there (${report?.confirmCount ?: 0})", fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = { castResolveVote() },
                    modifier = Modifier.weight(1f).height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Success),
                    enabled = !hasVoted
                ) { Text("Resolved (${report?.resolveWeight ?: 0}/5)", color = Color.White, fontWeight = FontWeight.Bold) }
            }
            if (hasVoted) {
                Spacer(Modifier.height(6.dp))
                Text("✓ You have already voted on this report", color = Success, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = { flagAsFake() }) {
                Icon(Icons.Default.Flag, null, tint = Danger, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Flag as fake report", color = Danger, fontSize = 13.sp)
            }

            Spacer(Modifier.height(24.dp))
            Text("Community discussion", color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            if (comments.isEmpty()) Text("No updates yet. Be the first to verify this hazard.", color = TextSecondary, fontSize = 13.sp)
            else comments.forEach { c ->
                AppCard(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                    Column(Modifier.padding(12.dp)) {
                        Text(c.handle, color = Primary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(3.dp))
                        Text(c.text, color = TextPrimary, fontSize = 14.sp)
                    }
                }
            }
        }

        if (reportId != null) Row(
            Modifier.fillMaxWidth().background(SurfaceDark).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = newComment, onValueChange = { newComment = it },
                placeholder = { Text("Add anonymous update...") }, modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(24.dp)
            )
            Spacer(Modifier.width(10.dp))
            IconButton(
                onClick = {
                    if (newComment.isNotBlank()) {
                        db.collection("reports").document(reportId).collection("comments")
                            .add(hashMapOf("text" to newComment, "handle" to myAnonHandle, "timestamp" to System.currentTimeMillis()))
                        newComment = ""
                    }
                },
                modifier = Modifier.background(Primary, CircleShape).size(48.dp)
            ) { Icon(Icons.Default.Send, "Send", tint = Color.White) }
        }
    }
}
