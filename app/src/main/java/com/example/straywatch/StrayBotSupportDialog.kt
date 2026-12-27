package com.example.straywatch

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.straywatch.ui.components.AppCard
import com.example.straywatch.ui.theme.*

data class SupportFaq(val question: String, val answer: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

@Composable
fun StrayBotSupportDialog(onDismiss: () -> Unit) {
    val faqs = remember {
        listOf(
            SupportFaq(
                "How do I report a stray animal hazard?",
                "Tap 'Report hazard' on the home screen, take a live photo or upload from gallery, enter the hazard type, and confirm your GPS or manual location.",
                Icons.Default.CameraAlt
            ),
            SupportFaq(
                "What should I do for an injured animal?",
                "Tap the red '🚨 Emergency Vet / NGO SOS' button on the home screen to instantly broadcast an emergency dispatch alert to nearby vet hospitals and rescue NGOs.",
                Icons.Default.LocalHospital
            ),
            SupportFaq(
                "How do I track my submitted reports?",
                "Go to the 'Reports' tab at the bottom to view all your submissions, tap any report to open its details, and check its progress.",
                Icons.Default.List
            ),
            SupportFaq(
                "How do community votes work?",
                "Anyone can tap 'Still there' to confirm a report or 'Resolved' when a hazard is fixed. Once 5 resolve votes are reached, the status automatically updates to Resolved.",
                Icons.Default.CheckCircle
            ),
            SupportFaq(
                "How do I access the Municipal Admin Portal?",
                "Go to the Login screen, tap 'Municipal Corp. Admin Portal', and log in using the admin username and password.",
                Icons.Default.AdminPanelSettings
            )
        )
    }

    var expandedQuestion by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(36.dp).background(Primary, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.SupportAgent, "Support", tint = Color.White, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("StrayBot Help & Support", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("Instant answers & guidance", color = TextSecondary, fontSize = 11.sp)
                }
            }
        },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 350.dp)) {
                items(faqs) { faq ->
                    val isExpanded = expandedQuestion == faq.question
                    AppCard(
                        Modifier.fillMaxWidth().clickable {
                            expandedQuestion = if (isExpanded) null else faq.question
                        }
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(faq.icon, null, tint = Primary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    faq.question,
                                    color = TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    null, tint = TextSecondary, modifier = Modifier.size(18.dp)
                                )
                            }
                            if (isExpanded) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    faq.answer,
                                    color = TextSecondary,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(start = 28.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = Primary, fontWeight = FontWeight.Bold)
            }
        }
    )
}
