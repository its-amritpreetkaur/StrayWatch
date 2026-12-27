package com.example.straywatch

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.straywatch.ui.components.AppCard
import com.example.straywatch.ui.components.PrimaryActionButton
import com.example.straywatch.ui.theme.*
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.io.ByteArrayOutputStream
import android.util.Base64

@SuppressLint("MissingPermission")
@Composable
fun EmergencyDispatchScreen(onBackClick: () -> Unit = {}, onSubmitSuccess: () -> Unit = {}) {
    var injuryDetail by remember { mutableStateOf("") }
    var locationNote by remember { mutableStateOf("") }
    var imageBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var lat by remember { mutableStateOf<Double?>(null) }
    var lng by remember { mutableStateOf<Double?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val db = FirebaseFirestore.getInstance()
    val auth = FirebaseAuth.getInstance()

    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val bitmap = decodeScaledBitmap(context, uri)
            if (bitmap != null) imageBitmap = bitmap
        }
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        if (bitmap != null) imageBitmap = bitmap
    }

    LaunchedEffect(Unit) {
        LocationServices.getFusedLocationProviderClient(context)
            .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
            .addOnSuccessListener { if (it != null) { lat = it.latitude; lng = it.longitude } }
    }

    Column(Modifier.fillMaxSize().background(Background).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBackClick) { Icon(Icons.Default.ArrowBack, "Back", tint = TextPrimary) }
            Spacer(Modifier.width(16.dp))
            Text("🚨 Emergency Vet Dispatch", color = Danger, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        }
        Spacer(Modifier.height(16.dp))

        AppCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp)) {
                Text("For severely injured animals requiring urgent veterinary or NGO rescue dispatch.", color = TextSecondary, fontSize = 13.sp)
            }
        }
        Spacer(Modifier.height(14.dp))

        Box(
            modifier = Modifier.fillMaxWidth().height(160.dp)
                .background(SurfaceDark, RoundedCornerShape(14.dp))
                .clickable { camera.launch(null) },
            contentAlignment = Alignment.Center
        ) {
            if (imageBitmap != null) {
                Image(imageBitmap!!.asImageBitmap(), "Photo", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.CameraAlt, null, tint = Danger, modifier = Modifier.size(36.dp))
                    Spacer(Modifier.height(6.dp))
                    Text("Tap to capture emergency photo", color = TextSecondary)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.weight(1f)) {
                Text("Gallery")
            }
            OutlinedButton(onClick = { camera.launch(null) }, modifier = Modifier.weight(1f)) {
                Text("Camera")
            }
        }
        Spacer(Modifier.height(14.dp))

        OutlinedTextField(
            value = injuryDetail, onValueChange = { injuryDetail = it },
            label = { Text("Injury description / Emergency details") }, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = locationNote, onValueChange = { locationNote = it },
            label = { Text("Exact location / Landmark") }, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.weight(1f))

        PrimaryActionButton(text = "DISPATCH VET & NGO ALERT", loading = isLoading) {
            if (injuryDetail.isBlank() || locationNote.isBlank() || imageBitmap == null) {
                Toast.makeText(context, "Photo, injury details and location are required", Toast.LENGTH_SHORT).show()
                return@PrimaryActionButton
            }
            isLoading = true
            try {
                val baos = ByteArrayOutputStream()
                imageBitmap!!.compress(Bitmap.CompressFormat.JPEG, 70, baos)
                val base64Image = "data:image/jpeg;base64," + Base64.encodeToString(baos.toByteArray(), Base64.DEFAULT)

                val report = hashMapOf(
                    "userId" to (auth.currentUser?.uid ?: "unknown"),
                    "authorName" to (auth.currentUser?.displayName ?: "Anonymous"),
                    "hazardType" to "🚨 EMERGENCY: $injuryDetail",
                    "locationDetail" to locationNote,
                    "imageUrl" to base64Image,
                    "status" to "Reported",
                    "isEmergency" to true,
                    "latitude" to (lat ?: 30.9010),
                    "longitude" to (lng ?: 75.8573),
                    "confirmCount" to 0,
                    "resolveWeight" to 0,
                    "fakeFlagCount" to 0,
                    "timestamp" to System.currentTimeMillis()
                )
                db.collection("reports").add(report).addOnSuccessListener {
                    isLoading = false
                    Toast.makeText(context, "Emergency broadcast sent to nearby Vets & NGOs!", Toast.LENGTH_LONG).show()
                    onSubmitSuccess()
                }
            } catch (e: Exception) {
                isLoading = false
                Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
}
