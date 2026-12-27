package com.example.straywatch

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.straywatch.ui.components.AppCard
import com.example.straywatch.ui.components.PrimaryActionButton
import com.example.straywatch.ui.theme.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

// ---------------------------------------------------------------------------
// Settings
// ---------------------------------------------------------------------------

@Composable
private fun SectionLabel(text: String) {
    Text(
        text.uppercase(), color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 22.dp, bottom = 8.dp, start = 4.dp)
    )
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    tint: Color = Primary,
    titleColor: Color = TextPrimary,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit = { Icon(Icons.Default.ChevronRight, null, tint = TextSecondary) }
) {
    AppCard(Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = tint)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = titleColor, fontSize = 16.sp)
                if (subtitle != null) Text(subtitle, color = TextSecondary, fontSize = 12.sp)
            }
            trailing()
        }
    }
}

@Composable
private fun ThemeChoice(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(SurfaceDark)
            .border(2.dp, if (selected) Primary else BorderColor, RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(vertical = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, tint = if (selected) Primary else TextSecondary)
            Spacer(Modifier.height(6.dp))
            Text(label, color = if (selected) Primary else TextPrimary, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun SettingsScreen(
    onLogoutClick: () -> Unit = {},
    onBackClick: () -> Unit = {},
    onEditProfileClick: () -> Unit = {},
    onHelpClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val auth = FirebaseAuth.getInstance()
    var notificationsOn by remember { mutableStateOf(Prefs.notificationsEnabled && Notifier.hasPermission(context)) }

    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notificationsOn = granted
        Prefs.notificationsEnabled = granted
        if (!granted) {
            Toast.makeText(context, "Notifications are blocked. Allow them in your phone's app settings.", Toast.LENGTH_LONG).show()
        }
    }

    Column(Modifier.fillMaxSize().background(Background).padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)) {
            IconButton(onClick = onBackClick, modifier = Modifier.background(SurfaceDark, CircleShape)) {
                Icon(Icons.Default.ArrowBack, "Back", tint = TextPrimary)
            }
            Spacer(Modifier.width(16.dp))
            Text("Settings", color = TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {

            SectionLabel("Appearance")
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ThemeChoice("Light", Icons.Default.LightMode, selected = !AppTheme.isDark, modifier = Modifier.weight(1f)) {
                    Prefs.darkMode = false
                }
                ThemeChoice("Dark", Icons.Default.DarkMode, selected = AppTheme.isDark, modifier = Modifier.weight(1f)) {
                    Prefs.darkMode = true
                }
            }
            Spacer(Modifier.height(12.dp))
            SectionLabel("Theme Accent Color")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(
                    Triple("Classic", AppThemeStyle.ORANGE, Color(0xFFFF7A00)),
                    Triple("Pink", AppThemeStyle.PINK, Color(0xFFE91E63)),
                    Triple("Lavender", AppThemeStyle.LAVENDER, Color(0xFF7E57C2)),
                    Triple("Blue", AppThemeStyle.BLUE, Color(0xFF1976D2))
                ).forEach { (name, styleEnum, swatchColor) ->
                    val selected = AppTheme.style == styleEnum
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(SurfaceDark)
                            .border(2.dp, if (selected) swatchColor else BorderColor, RoundedCornerShape(12.dp))
                            .clickable { Prefs.themeStyle = styleEnum.name }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.size(22.dp).background(swatchColor, CircleShape))
                            Spacer(Modifier.height(6.dp))
                            Text(name, color = if (selected) swatchColor else TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            SectionLabel("Notifications")
            SettingsRow(
                icon = Icons.Default.Notifications,
                title = "Hazard alerts",
                subtitle = "Get notified about hazards reported near you",
                trailing = {
                    Switch(
                        checked = notificationsOn,
                        onCheckedChange = { wantOn ->
                            if (wantOn) {
                                if (Build.VERSION.SDK_INT >= 33 && !Notifier.hasPermission(context)) {
                                    notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    notificationsOn = true
                                    Prefs.notificationsEnabled = true
                                }
                            } else {
                                notificationsOn = false
                                Prefs.notificationsEnabled = false
                            }
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Primary)
                    )
                }
            )
            if (notificationsOn) {
                Spacer(Modifier.height(8.dp))
                SettingsRow(
                    icon = Icons.Default.Notifications,
                    title = "Send a test notification",
                    subtitle = "See what a hazard alert looks like",
                    onClick = {
                        if (Notifier.showTest(context)) {
                            Toast.makeText(context, "Test notification sent", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }

            SectionLabel("Account")
            SettingsRow(Icons.Default.Person, "Edit profile", "Change your name and picture", onClick = onEditProfileClick)
            Spacer(Modifier.height(8.dp))
            SettingsRow(
                icon = Icons.Default.Lock,
                title = "Reset password",
                subtitle = "We'll email you a reset link",
                onClick = {
                    val email = auth.currentUser?.email
                    if (email.isNullOrBlank()) {
                        Toast.makeText(context, "No email found on this account", Toast.LENGTH_SHORT).show()
                    } else {
                        auth.sendPasswordResetEmail(email)
                            .addOnSuccessListener { Toast.makeText(context, "Reset link sent to $email", Toast.LENGTH_LONG).show() }
                            .addOnFailureListener { e -> Toast.makeText(context, e.message ?: "Couldn't send reset email", Toast.LENGTH_LONG).show() }
                    }
                }
            )

            SectionLabel("Support")
            SettingsRow(Icons.Default.Help, "Help and FAQ", "Answers and a way to contact us", onClick = onHelpClick)
            Spacer(Modifier.height(8.dp))
            SettingsRow(Icons.Default.Info, "About StrayWatch", "Version 1.0", trailing = {})

            Spacer(Modifier.height(24.dp))
            SettingsRow(
                icon = Icons.Default.Logout,
                title = "Log out",
                tint = Danger,
                titleColor = Danger,
                onClick = {
                    auth.signOut()
                    onLogoutClick()
                },
                trailing = {}
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

// ---------------------------------------------------------------------------
// Help: FAQ + send a query
// ---------------------------------------------------------------------------

private data class Faq(val q: String, val a: String)

private val faqList = listOf(
    Faq(
        "How do I report a hazard?",
        "Open the Home tab and tap Report. Take a live photo, enter the hazard type and a short location note, then submit. Your GPS location is captured automatically."
    ),
    Faq(
        "Why can't I vote on a report?",
        "To stop fake votes, you can only confirm or resolve a report when you are within 200 metres of it. Move closer and the buttons will work."
    ),
    Faq(
        "Who decides a report is resolved?",
        "The community does. Each Resolved vote carries a weight based on the voter's trust score, and a report is marked Resolved once the votes add up to 5."
    ),
    Faq(
        "Why does a report show as Stale?",
        "A report that nobody has resolved after 4 hours fades to Stale, because the hazard may be gone. If it is still there, tap Still there."
    ),
    Faq(
        "What is the trust score?",
        "Every account starts at 50. Accounts with a higher score have their Resolved votes counted for more."
    ),
    Faq(
        "How do I change my name or profile picture?",
        "Go to Profile and tap the pencil icon, or open Settings and choose Edit profile. You can pick a photo from your gallery or take a new one."
    ),
    Faq(
        "Is my name shown publicly?",
        "No. Discussions use anonymous handles like Citizen_AB12, and report pages do not show who posted them."
    ),
    Faq(
        "How do I switch between dark and light mode?",
        "Open Settings and choose Light or Dark under Appearance. Your choice is remembered next time you open the app."
    ),
    Faq(
        "What if I see a fake report?",
        "Open the report and tap Flag as fake report. The flag is recorded against the account that posted it."
    )
)

@Composable
fun HelpScreen(onBackClick: () -> Unit = {}) {
    val context = LocalContext.current
    val user = FirebaseAuth.getInstance().currentUser

    var search by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf<String?>(null) }
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }

    val filtered = faqList.filter {
        search.isBlank() || it.q.contains(search, ignoreCase = true) || it.a.contains(search, ignoreCase = true)
    }

    Column(Modifier.fillMaxSize().background(Background).padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)) {
            IconButton(onClick = onBackClick, modifier = Modifier.background(SurfaceDark, CircleShape)) {
                Icon(Icons.Default.ArrowBack, "Back", tint = TextPrimary)
            }
            Spacer(Modifier.width(16.dp))
            Text("Help and FAQ", color = TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(8.dp))
            FormTextField(search, { search = it }, "Search help topics", Modifier.fillMaxWidth())

            SectionLabel("Common questions")
            if (filtered.isEmpty()) {
                Text("No matching topics. Send us a query below.", color = TextSecondary, fontSize = 14.sp)
            }
            filtered.forEach { faq ->
                val open = expanded == faq.q
                AppCard(
                    Modifier.fillMaxWidth().padding(vertical = 4.dp)
                        .clickable { expanded = if (open) null else faq.q }
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                faq.q, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                if (open) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                null, tint = TextSecondary
                            )
                        }
                        if (open) {
                            Spacer(Modifier.height(8.dp))
                            Text(faq.a, color = TextSecondary, fontSize = 14.sp)
                        }
                    }
                }
            }

            SectionLabel("Still need help?")
            AppCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Send us your question or report a problem.", color = TextSecondary, fontSize = 14.sp)
                    FormTextField(subject, { subject = it }, "Subject", Modifier.fillMaxWidth())
                    FormTextField(
                        message, { message = it }, "Your message",
                        Modifier.fillMaxWidth(), singleLine = false, minLines = 4
                    )
                    PrimaryActionButton(text = "Send query", loading = sending) {
                        if (subject.isBlank() || message.isBlank()) {
                            Toast.makeText(context, "Please add a subject and a message", Toast.LENGTH_SHORT).show()
                            return@PrimaryActionButton
                        }
                        sending = true
                        FirebaseFirestore.getInstance().collection("support_queries").add(
                            hashMapOf(
                                "userId" to (user?.uid ?: "unknown"),
                                "email" to (user?.email ?: ""),
                                "subject" to subject.trim(),
                                "message" to message.trim(),
                                "status" to "open",
                                "timestamp" to System.currentTimeMillis()
                            )
                        ).addOnSuccessListener {
                            sending = false
                            subject = ""
                            message = ""
                            Toast.makeText(context, "Query sent. Thank you!", Toast.LENGTH_LONG).show()
                        }.addOnFailureListener { e ->
                            sending = false
                            Toast.makeText(context, "Couldn't send: ${e.message}", Toast.LENGTH_LONG).show()
                        }
                    }
                }
            }

            SectionLabel("About")
            AppCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("StrayWatch 1.0", color = TextPrimary, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "A community road-safety app. Citizens report stray animals on roads, everyone sees the live map, and the community keeps it accurate.",
                        color = TextSecondary, fontSize = 13.sp
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}