package com.example.straywatch

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.straywatch.ui.components.*
import com.example.straywatch.ui.theme.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import android.util.Base64
import java.io.ByteArrayOutputStream

// ---------------------------------------------------------------------------
// Shared pieces
// ---------------------------------------------------------------------------

/** Text field with every color pinned for both themes, so typed text is always visible. */
@Composable
fun FormTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = modifier,
        singleLine = singleLine,
        minLines = minLines,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = SurfaceDark,
            unfocusedContainerColor = SurfaceDark,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary,
            cursorColor = Primary,
            focusedBorderColor = Primary,
            unfocusedBorderColor = BorderColor,
            focusedLabelColor = Primary,
            unfocusedLabelColor = TextSecondary
        )
    )
}

data class UserProfile(
    val name: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val trustScore: Int = 50
)

/** Live profile: starts from the Firebase login, then follows the users/{uid} document in real time. */
@Composable
fun rememberUserProfile(): UserProfile {
    val user = FirebaseAuth.getInstance().currentUser
    var profile by remember {
        mutableStateOf(
            UserProfile(
                name = user?.displayName ?: "StrayWatch User",
                email = user?.email ?: "",
                photoUrl = user?.photoUrl?.toString() ?: ""
            )
        )
    }
    DisposableEffect(user?.uid) {
        val uid = user?.uid
        val registration = if (uid != null) {
            FirebaseFirestore.getInstance().collection("users").document(uid)
                .addSnapshotListener { doc, _ ->
                    if (doc != null && doc.exists()) {
                        profile = profile.copy(
                            name = doc.getString("name") ?: profile.name,
                            photoUrl = doc.getString("photoUrl") ?: profile.photoUrl,
                            trustScore = (doc.getLong("trustScore") ?: 50L).toInt()
                        )
                    }
                }
        } else null
        onDispose { registration?.remove() }
    }
    return profile
}

/** Round avatar: shows a just-picked bitmap, else the saved photo, else the user's initials. */
@Composable
fun Avatar(name: String, photoUrl: String, size: Dp, modifier: Modifier = Modifier, bitmap: Bitmap? = null) {
    val initials = name.trim().split(" ").filter { it.isNotBlank() }.take(2)
        .joinToString("") { it.first().uppercase() }
    Box(
        modifier.size(size).clip(CircleShape).background(Primary),
        contentAlignment = Alignment.Center
    ) {
        when {
            bitmap != null -> Image(
                bitmap.asImageBitmap(), "Profile photo",
                Modifier.fillMaxSize(), contentScale = ContentScale.Crop
            )
            photoUrl.isNotEmpty() -> Base64Image(
                model = photoUrl, contentDescription = "Profile photo",
                modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop
            )
            else -> Text(
                initials.ifEmpty { "?" }, color = Color.White,
                fontSize = (size.value * 0.36f).sp, fontWeight = FontWeight.Bold
            )
        }
    }
}

/** Reads a picked photo, shrinks it, and fixes sideways phone photos (EXIF rotation). */
fun decodeScaledBitmap(context: Context, uri: Uri, maxSide: Int = 512): Bitmap? {
    return try {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (bounds.outWidth / sample > maxSide * 2 || bounds.outHeight / sample > maxSide * 2) sample *= 2

        val raw = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return null

        val rotation = resolver.openInputStream(uri)?.use { stream ->
            when (ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f

        val scale = minOf(1f, maxSide.toFloat() / maxOf(raw.width, raw.height))
        val matrix = Matrix().apply { postScale(scale, scale); postRotate(rotation) }
        Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
    } catch (e: Exception) {
        null
    }
}

// ---------------------------------------------------------------------------
// Saving a profile: upload photo -> update login profile -> update Firestore
// ---------------------------------------------------------------------------

private fun saveProfile(user: FirebaseUser, name: String, photo: Bitmap?, done: (String?) -> Unit) {
    if (photo == null) {
        applyProfile(user, name, null, done)
        return
    }
    try {
        val bytes = ByteArrayOutputStream().also { photo.compress(Bitmap.CompressFormat.JPEG, 75, it) }.toByteArray()
        val base64Image = "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.DEFAULT)
        applyProfile(user, name, base64Image, done)
    } catch (e: Exception) {
        done(e.message ?: "Photo processing failed")
    }
}

private fun applyProfile(user: FirebaseUser, name: String, photoStr: String?, done: (String?) -> Unit) {
    val request = UserProfileChangeRequest.Builder().setDisplayName(name)
    // NOTE: Firebase Auth profile photoUri only accepts HTTP/HTTPS URLs.
    // Base64 string images are safely stored in Firestore users collection.
    user.updateProfile(request.build()).addOnSuccessListener {
        val data = hashMapOf<String, Any>("name" to name)
        if (photoStr != null) data["photoUrl"] = photoStr
        // merge = also works for accounts that don't have a users document yet
        FirebaseFirestore.getInstance().collection("users").document(user.uid)
            .set(data, SetOptions.merge())
            .addOnSuccessListener { done(null) }
            .addOnFailureListener { e -> done(e.message ?: "Couldn't save profile") }
    }.addOnFailureListener { e -> done(e.message ?: "Couldn't update profile") }
}

// ---------------------------------------------------------------------------
// Profile screen
// ---------------------------------------------------------------------------

@Composable
private fun ProfileRow(icon: ImageVector, title: String, onClick: () -> Unit) {
    AppCard(Modifier.fillMaxWidth().clickable { onClick() }) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = Primary)
            Spacer(Modifier.width(16.dp))
            Text(title, color = TextPrimary, fontSize = 16.sp, modifier = Modifier.weight(1f))
            Icon(Icons.Default.ChevronRight, null, tint = TextSecondary)
        }
    }
}

@Composable
fun ProfileScreen(
    onSettingsClick: () -> Unit = {},
    onMyReportsClick: () -> Unit = {},
    onEditProfileClick: () -> Unit = {},
    onHelpClick: () -> Unit = {}
) {
    val db = FirebaseFirestore.getInstance()
    val uid = FirebaseAuth.getInstance().currentUser?.uid
    val profile = rememberUserProfile()
    var reportCount by remember { mutableStateOf(0) }
    var resolvedCount by remember { mutableStateOf(0) }

    LaunchedEffect(uid) {
        if (uid != null) {
            db.collection("reports").whereEqualTo("userId", uid).get().addOnSuccessListener { docs ->
                reportCount = docs.size()
                resolvedCount = docs.count { d -> d.getString("status") == "Resolved" }
            }
        }
    }

    Column(
        Modifier.fillMaxSize().background(Background).verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(24.dp))
        Box(Modifier.size(104.dp)) {
            Avatar(profile.name, profile.photoUrl, 104.dp)
            Box(
                Modifier.align(Alignment.BottomEnd).size(34.dp)
                    .background(SurfaceElevated, CircleShape)
                    .clickable { onEditProfileClick() },
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Default.Edit, "Edit profile", tint = Primary, modifier = Modifier.size(18.dp)) }
        }
        Spacer(Modifier.height(16.dp))
        Text(profile.name, color = TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text(profile.email, color = TextSecondary, fontSize = 15.sp)
        Spacer(Modifier.height(24.dp))

        AppCard(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().padding(24.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                ProfileStat(reportCount.toString(), "Reports")
                ProfileStat(resolvedCount.toString(), "Resolved")
                ProfileStat(profile.trustScore.toString(), "Trust score")
            }
        }

        Spacer(Modifier.height(24.dp))
        ProfileRow(Icons.Default.List, "My submitted reports", onMyReportsClick)
        Spacer(Modifier.height(10.dp))
        ProfileRow(Icons.Default.Edit, "Edit profile", onEditProfileClick)
        Spacer(Modifier.height(10.dp))
        ProfileRow(Icons.Default.Settings, "App settings", onSettingsClick)
        Spacer(Modifier.height(10.dp))
        ProfileRow(Icons.Default.Info, "Help and support", onHelpClick)
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun ProfileStat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        Text(label, color = TextSecondary, fontSize = 13.sp)
    }
}

// ---------------------------------------------------------------------------
// Edit profile: change name + picture (gallery or camera)
// ---------------------------------------------------------------------------

@Composable
fun EditProfileScreen(onBackClick: () -> Unit = {}) {
    val context = LocalContext.current
    val user = FirebaseAuth.getInstance().currentUser
    val profile = rememberUserProfile()

    var name by remember(profile.name) { mutableStateOf(profile.name) }
    var newPhoto by remember { mutableStateOf<Bitmap?>(null) }
    var saving by remember { mutableStateOf(false) }

    // Gallery: the system photo picker needs no storage permission
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val bitmap = decodeScaledBitmap(context, uri)
            if (bitmap != null) newPhoto = bitmap
            else Toast.makeText(context, "Couldn't read that image", Toast.LENGTH_SHORT).show()
        }
    }
    // Camera: opens the phone's camera app, so no camera permission is needed either
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        if (bitmap != null) newPhoto = bitmap
    }

    Column(Modifier.fillMaxSize().background(Background).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 16.dp)) {
            IconButton(onClick = onBackClick, modifier = Modifier.background(SurfaceDark, CircleShape)) {
                Icon(Icons.Default.ArrowBack, "Back", tint = TextPrimary)
            }
            Spacer(Modifier.width(16.dp))
            Text("Edit profile", color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(8.dp))
            Avatar(name, profile.photoUrl, 120.dp, bitmap = newPhoto)
            Spacer(Modifier.height(16.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Primary)
                ) {
                    Icon(Icons.Default.PhotoLibrary, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Gallery")
                }
                OutlinedButton(
                    onClick = { camera.launch(null) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Primary)
                ) {
                    Icon(Icons.Default.PhotoCamera, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Take photo")
                }
            }
            if (newPhoto != null) {
                Text("New photo selected. Tap Save to apply it.", color = TextSecondary, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
            }

            Spacer(Modifier.height(24.dp))
            FormTextField(name, { name = it }, "Display name", Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            Text(
                "Signed in as ${profile.email}. Your name is never shown on reports or in discussions, which use anonymous handles.",
                color = TextSecondary, fontSize = 12.sp, modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(24.dp))
        }

        PrimaryActionButton(text = "Save changes", loading = saving) {
            val trimmed = name.trim()
            if (trimmed.isEmpty()) {
                Toast.makeText(context, "Name can't be empty", Toast.LENGTH_SHORT).show()
                return@PrimaryActionButton
            }
            if (trimmed.length > 40) {
                Toast.makeText(context, "Name is too long (max 40 characters)", Toast.LENGTH_SHORT).show()
                return@PrimaryActionButton
            }
            if (user == null) {
                Toast.makeText(context, "Please log in again", Toast.LENGTH_SHORT).show()
                return@PrimaryActionButton
            }
            saving = true
            saveProfile(user, trimmed, newPhoto) { error ->
                saving = false
                if (error == null) {
                    Toast.makeText(context, "Profile updated", Toast.LENGTH_SHORT).show()
                    onBackClick()
                } else {
                    Toast.makeText(context, "Couldn't save: $error", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}