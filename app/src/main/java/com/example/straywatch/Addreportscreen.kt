package com.example.straywatch

import android.Manifest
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
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.straywatch.ui.components.*
import com.example.straywatch.ui.theme.*
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.io.ByteArrayOutputStream
import android.util.Base64

@SuppressLint("MissingPermission")
@Composable
fun AddReportScreen(onSubmitClick: () -> Unit = {}, onBackClick: () -> Unit = {}) {
    var hazardType by remember { mutableStateOf("") }
    var locationDetail by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var imageBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var lat by remember { mutableStateOf<Double?>(null) }
    var lng by remember { mutableStateOf<Double?>(null) }
    var locating by remember { mutableStateOf(false) }

    // Manual location state
    var isManual by remember { mutableStateOf(false) }
    var latInput by remember { mutableStateOf("") }
    var lngInput by remember { mutableStateOf("") }
    var locationConfirmed by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val db = FirebaseFirestore.getInstance()
    val auth = FirebaseAuth.getInstance()

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val bitmap = decodeScaledBitmap(context, uri)
            if (bitmap != null) imageBitmap = bitmap
            else Toast.makeText(context, "Couldn't read image", Toast.LENGTH_SHORT).show()
        }
    }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        if (bitmap != null) imageBitmap = bitmap
    }

    fun fetchGpsLocation() {
        locating = true
        LocationServices.getFusedLocationProviderClient(context)
            .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
            .addOnSuccessListener { loc ->
                locating = false
                if (loc != null) {
                    lat = loc.latitude
                    lng = loc.longitude
                    latInput = loc.latitude.toString()
                    lngInput = loc.longitude.toString()
                    Toast.makeText(context, "GPS location acquired successfully", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Could not get GPS location. Try manual entry.", Toast.LENGTH_LONG).show()
                }
            }
            .addOnFailureListener {
                locating = false
                Toast.makeText(context, "GPS failed. Please use manual entry.", Toast.LENGTH_SHORT).show()
            }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) fetchGpsLocation() else {
            locating = false
            Toast.makeText(context, "Location permission denied. Please use manual entry.", Toast.LENGTH_LONG).show()
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(Background).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBackClick) { Icon(Icons.Default.ArrowBack, "Back", tint = LightText) }
            Text("New live report", color = LightText, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(16.dp))

        Box(
            modifier = Modifier.fillMaxWidth().height(180.dp)
                .background(SurfaceDark, RoundedCornerShape(14.dp))
                .clickable { cameraLauncher.launch(null) },
            contentAlignment = Alignment.Center
        ) {
            if (imageBitmap != null) {
                Image(imageBitmap!!.asImageBitmap(), "Captured photo", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                Box(Modifier.fillMaxSize().background(Color(0x55000000)))
                Icon(Icons.Default.Refresh, "Retake", tint = Color.White, modifier = Modifier.size(32.dp))
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.CameraAlt, "Capture", tint = TextSecondary, modifier = Modifier.size(40.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("Tap to capture live photo", color = TextSecondary, fontWeight = FontWeight.Medium)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.PhotoLibrary, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Gallery")
            }
            OutlinedButton(
                onClick = { cameraLauncher.launch(null) },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.CameraAlt, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Camera")
            }
        }
        Spacer(Modifier.height(12.dp))

        // Location selection card with explicit OK / Confirm buttons
        AppCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocationOn, null, tint = if (locationConfirmed) Success else Warning)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (locationConfirmed) "Location confirmed (%.4f, %.4f)".format(if (isManual) latInput.toDoubleOrNull() ?: 0.0 else lat ?: 0.0, if (isManual) lngInput.toDoubleOrNull() ?: 0.0 else lng ?: 0.0)
                        else "Choose location method",
                        color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f)
                    )
                    if (locationConfirmed) {
                        TextButton(onClick = { locationConfirmed = false }) {
                            Text("Change", color = Primary)
                        }
                    }
                }

                if (!locationConfirmed) {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                isManual = false
                                permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Primary)
                        ) {
                            Text(if (locating) "Getting GPS..." else "Use GPS")
                        }
                        OutlinedButton(
                            onClick = { isManual = true },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Primary)
                        ) {
                            Text("Manual Entry")
                        }
                    }

                    if (isManual) {
                        Spacer(Modifier.height(10.dp))
                        Text("Enter exact coordinates (e.g. from Google Maps):", color = TextSecondary, fontSize = 11.sp)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = latInput,
                                onValueChange = { latInput = it },
                                label = { Text("Latitude") },
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = lngInput,
                                onValueChange = { lngInput = it },
                                label = { Text("Longitude") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else if (lat != null && lng != null) {
                        Spacer(Modifier.height(8.dp))
                        Text("Detected GPS: $lat, $lng", color = TextSecondary, fontSize = 12.sp)
                    }

                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            val targetLat = if (isManual) latInput.toDoubleOrNull() else lat
                            val targetLng = if (isManual) lngInput.toDoubleOrNull() else lng
                            if (targetLat == null || targetLng == null) {
                                Toast.makeText(context, "Please acquire GPS or enter valid coordinates first", Toast.LENGTH_SHORT).show()
                            } else {
                                locationConfirmed = true
                                Toast.makeText(context, "Location confirmed!", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(42.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Primary)
                    ) {
                        Icon(Icons.Default.CheckCircle, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Confirm Location OK", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = hazardType, onValueChange = { hazardType = it },
            label = { Text("Hazard type (e.g. Cattle, Dogs)") }, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = locationDetail, onValueChange = { locationDetail = it },
            label = { Text("Location note (e.g. GT Road bypass)") }, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.weight(1f))

        PrimaryActionButton(text = "Submit report", loading = isLoading) {
            val finalLat = if (isManual) latInput.toDoubleOrNull() else lat
            val finalLng = if (isManual) lngInput.toDoubleOrNull() else lng

            if (hazardType.isBlank() || locationDetail.isBlank() || imageBitmap == null) {
                Toast.makeText(context, "Photo, hazard type and location note are required", Toast.LENGTH_SHORT).show()
                return@PrimaryActionButton
            }
            if (!locationConfirmed || finalLat == null || finalLng == null) {
                Toast.makeText(context, "Please confirm your incident location before submitting", Toast.LENGTH_LONG).show()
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
                    "hazardType" to hazardType,
                    "locationDetail" to locationDetail,
                    "imageUrl" to base64Image,
                    "status" to "Reported",
                    "latitude" to finalLat,
                    "longitude" to finalLng,
                    "confirmCount" to 0,
                    "resolveWeight" to 0,
                    "fakeFlagCount" to 0,
                    "timestamp" to System.currentTimeMillis()
                )
                db.collection("reports").add(report).addOnSuccessListener {
                    isLoading = false
                    Toast.makeText(context, "Report broadcasted successfully", Toast.LENGTH_SHORT).show()
                    onSubmitClick()
                }.addOnFailureListener { e ->
                    isLoading = false
                    Toast.makeText(context, "Failed to save: ${e.message}", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                isLoading = false
                Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
}
