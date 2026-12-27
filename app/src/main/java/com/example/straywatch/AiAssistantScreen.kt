package com.example.straywatch

import androidx.compose.foundation.background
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.straywatch.ui.theme.*
import com.google.ai.client.generativeai.GenerativeModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ChatMessage(val sender: String, val text: String, val isAi: Boolean)

@Composable
fun AiAssistantScreen(onEmergencyClick: () -> Unit = {}) {
    var query by remember { mutableStateOf("") }
    var isThinking by remember { mutableStateOf(false) }
    var messages by remember {
        mutableStateOf(
            listOf(
                ChatMessage("StrayBot", "Hello! I am your AI Rescue & Hazard Assistant powered by Google Gemini. Ask me about stray animal safety, first aid for injured animals, municipal reporting guidelines, or emergency rescue steps.", true)
            )
        )
    }

    val scope = rememberCoroutineScope()
    // Initialize Gemini Generative Model (gemini-1.5-flash)
    val generativeModel = remember {
        try {
            GenerativeModel(
                modelName = "gemini-1.5-flash",
                apiKey = "AIzaSy_Gemini_ApiKey_Placeholder" // Replace with actual Gemini API key if desired
            )
        } catch (e: Exception) {
            null
        }
    }

    fun getSmartFallback(userText: String): String {
        val lower = userText.lowercase()
        return when {
            lower.contains("injur") || lower.contains("hurt") || lower.contains("blood") || lower.contains("accident") ->
                "⚠️ This sounds like an emergency! Please use our 'Emergency Vet / NGO SOS' button immediately to dispatch rescue teams."
            lower.contains("dog") || lower.contains("bite") || lower.contains("aggressive") ->
                "🐕 For aggressive stray dogs: Do not run or make sudden movements. Stand still, avoid eye contact, and report the exact location via StrayWatch so municipal animal control can intervene safely."
            lower.contains("cattle") || lower.contains("cow") || lower.contains("bull") ->
                "🐄 Stray cattle on roads can cause traffic hazards. Keep a safe distance, report the road name / landmark, and municipal authorities will relocate them."
            lower.contains("ngo") || lower.contains("vet") || lower.contains("hospital") ->
                "🏥 We partner with local animal rescue NGOs and municipal veterinary clinics. Tap 'Emergency Vet SOS' to alert them instantly with your GPS location."
            else ->
                "🤖 Thanks for asking! StrayWatch tracks community reports in real time. Make sure to take a clear photo, add a precise location note, and verify nearby reports when within 200m."
        }
    }

    fun handleQuery(userText: String) {
        if (userText.isBlank() || isThinking) return
        val newMsgs = messages.toMutableList()
        newMsgs.add(ChatMessage("You", userText, false))
        messages = newMsgs
        query = ""
        isThinking = true

        scope.launch(Dispatchers.IO) {
            var reply = ""
            try {
                if (generativeModel != null && !generativeModel.apiKey.contains("Placeholder")) {
                    val prompt = "You are StrayBot, a helpful and compassionate AI assistant for StrayWatch (a community stray animal hazard tracking and rescue app). Give concise, practical advice on animal safety, first aid, and reporting: $userText"
                    val response = generativeModel.generateContent(prompt)
                    reply = response.text ?: getSmartFallback(userText)
                } else {
                    reply = getSmartFallback(userText)
                }
            } catch (e: Exception) {
                reply = getSmartFallback(userText)
            }

            withContext(Dispatchers.Main) {
                val updated = messages.toMutableList()
                updated.add(ChatMessage("StrayBot AI", reply, true))
                messages = updated
                isThinking = false
            }
        }
    }

    Column(Modifier.fillMaxSize().background(Background).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(38.dp).background(Primary, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.SmartToy, "AI", tint = Color.White, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("StrayBot AI Assistant", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("Powered by Google Gemini AI", color = TextSecondary, fontSize = 11.sp)
                }
            }
            IconButton(onClick = onEmergencyClick) {
                Icon(Icons.Default.LocalHospital, "Emergency SOS", tint = Danger)
            }
        }
        Spacer(Modifier.height(16.dp))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Injured Animal?", "Aggressive Dog", "Cattle on Road", "NGO Help").forEach { prompt ->
                AssistChip(
                    onClick = { handleQuery(prompt) },
                    label = { Text(prompt, fontSize = 11.sp) }
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
            items(messages) { msg ->
                val alignment = if (msg.isAi) Alignment.Start else Alignment.End
                val bubbleColor = if (msg.isAi) SurfaceDark else Primary
                val textColor = if (msg.isAi) TextPrimary else Color.White

                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = alignment) {
                    Text(msg.sender, color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .widthIn(max = 280.dp)
                            .background(bubbleColor, RoundedCornerShape(16.dp))
                            .padding(12.dp)
                    ) {
                        Text(msg.text, color = textColor, fontSize = 14.sp)
                    }
                }
            }
            if (isThinking) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(color = Primary, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text("StrayBot is thinking...", color = TextSecondary, fontSize = 12.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                placeholder = { Text("Ask StrayBot anything...") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(24.dp),
                enabled = !isThinking
            )
            Spacer(Modifier.width(10.dp))
            IconButton(
                onClick = { handleQuery(query) },
                modifier = Modifier.background(Primary, CircleShape).size(48.dp),
                enabled = !isThinking
            ) { Icon(Icons.Default.Send, "Send", tint = Color.White) }
        }
    }
}
