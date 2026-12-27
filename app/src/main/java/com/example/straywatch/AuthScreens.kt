package com.example.straywatch

import android.util.Patterns
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.straywatch.ui.components.PrimaryActionButton
import com.example.straywatch.ui.theme.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest

@Composable
fun authFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = SurfaceDark,
    unfocusedContainerColor = SurfaceDark,
    disabledContainerColor = SurfaceDark,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    cursorColor = Primary,
    focusedBorderColor = Primary,
    unfocusedBorderColor = BorderColor,
    focusedLabelColor = Primary,
    unfocusedLabelColor = TextSecondary,
    focusedPlaceholderColor = TextSecondary,
    unfocusedPlaceholderColor = TextSecondary
)

@Composable
fun SplashScreen() {
    Column(
        modifier = Modifier.fillMaxSize().background(Background),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(painter = painterResource(id = R.drawable.straywatch_logo), contentDescription = "Logo", modifier = Modifier.size(100.dp))
        Spacer(modifier = Modifier.height(16.dp))
        Text("StrayWatch", color = TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        Text("Report. Alert. Track.", color = TextSecondary, fontSize = 14.sp)
    }
}

@Composable
fun LoginScreen(onLoginClick: (String) -> Unit = {}, onSignupClick: () -> Unit = {}, onAdminLoginClick: () -> Unit = {}) {
    var isAdminMode by remember { mutableStateOf(false) }
    var credentialField by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val auth = FirebaseAuth.getInstance()

    Column(
        modifier = Modifier.fillMaxSize().background(Background).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(painter = painterResource(id = R.drawable.straywatch_logo), contentDescription = "Logo", modifier = Modifier.size(80.dp))
        Spacer(modifier = Modifier.height(16.dp))
        Text(if (isAdminMode) "Municipal Corp. Admin Login" else "Welcome back", color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(32.dp))

        OutlinedTextField(
            value = credentialField, onValueChange = { credentialField = it },
            label = { Text(if (isAdminMode) "Admin Username (e.g. admin)" else "Email") },
            modifier = Modifier.fillMaxWidth(), singleLine = true, colors = authFieldColors()
        )
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedTextField(
            value = password, onValueChange = { password = it },
            label = { Text(if (isAdminMode) "Admin Password" else "Password") },
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = if (passwordVisible) "Hide password" else "Show password",
                        tint = TextSecondary
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(), singleLine = true, colors = authFieldColors()
        )
        Spacer(modifier = Modifier.height(24.dp))

        PrimaryActionButton(text = if (isAdminMode) "Log in as Admin" else "Log in", loading = isLoading) {
            if (credentialField.isBlank() || password.isBlank()) {
                Toast.makeText(context, "Please fill in all fields", Toast.LENGTH_SHORT).show()
                return@PrimaryActionButton
            }

            if (isAdminMode) {
                if (credentialField.trim().lowercase() == "admin" && password == "admin123") {
                    Toast.makeText(context, "Admin login successful", Toast.LENGTH_SHORT).show()
                    onAdminLoginClick()
                } else {
                    Toast.makeText(context, "Invalid admin username or password (try admin / admin123)", Toast.LENGTH_LONG).show()
                }
                return@PrimaryActionButton
            }

            if (!Patterns.EMAIL_ADDRESS.matcher(credentialField.trim()).matches()) {
                Toast.makeText(context, "Please enter a valid email address", Toast.LENGTH_SHORT).show()
                return@PrimaryActionButton
            }
            if (password.length < 6) {
                Toast.makeText(context, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show()
                return@PrimaryActionButton
            }

            isLoading = true
            auth.signInWithEmailAndPassword(credentialField.trim(), password)
                .addOnCompleteListener { task ->
                    isLoading = false
                    if (task.isSuccessful) onLoginClick(credentialField)
                    else Toast.makeText(context, task.exception?.message ?: "Login failed", Toast.LENGTH_LONG).show()
                }
        }
        Spacer(modifier = Modifier.height(16.dp))
        if (!isAdminMode) {
            Text("New here? Create account", color = Primary, modifier = Modifier.clickable { onSignupClick() }.padding(8.dp))
        }
        Spacer(modifier = Modifier.height(8.dp))
        TextButton(onClick = {
            isAdminMode = !isAdminMode
            credentialField = ""
            password = ""
        }) {
            Icon(Icons.Default.AdminPanelSettings, null, tint = Primary, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (isAdminMode) "Switch to Citizen Login" else "Municipal Corp. Admin Portal", color = Primary, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun SignupScreen(onSignupClick: () -> Unit = {}, onLoginClick: () -> Unit = {}) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val auth = FirebaseAuth.getInstance()

    Column(
        modifier = Modifier.fillMaxSize().background(Background).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(painter = painterResource(id = R.drawable.straywatch_logo), contentDescription = "Logo", modifier = Modifier.size(80.dp))
        Spacer(modifier = Modifier.height(16.dp))
        Text("Join StrayWatch", color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(32.dp))

        OutlinedTextField(
            value = name, onValueChange = { name = it },
            label = { Text("Full name") }, modifier = Modifier.fillMaxWidth(),
            singleLine = true, colors = authFieldColors()
        )
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedTextField(
            value = email, onValueChange = { email = it },
            label = { Text("Email") }, modifier = Modifier.fillMaxWidth(),
            singleLine = true, colors = authFieldColors()
        )
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedTextField(
            value = password, onValueChange = { password = it },
            label = { Text("Password (min 6 chars)") },
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = if (passwordVisible) "Hide password" else "Show password",
                        tint = TextSecondary
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(), singleLine = true, colors = authFieldColors()
        )
        Spacer(modifier = Modifier.height(24.dp))

        PrimaryActionButton(text = "Sign up", loading = isLoading) {
            if (name.isBlank() || email.isBlank() || password.isBlank()) {
                Toast.makeText(context, "Please fill in all fields", Toast.LENGTH_SHORT).show()
                return@PrimaryActionButton
            }
            if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
                Toast.makeText(context, "Please enter a valid email address", Toast.LENGTH_SHORT).show()
                return@PrimaryActionButton
            }
            if (password.length < 6) {
                Toast.makeText(context, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show()
                return@PrimaryActionButton
            }
            isLoading = true
            auth.createUserWithEmailAndPassword(email.trim(), password)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        val user = auth.currentUser
                        val update = UserProfileChangeRequest.Builder().setDisplayName(name).build()
                        user?.updateProfile(update)?.addOnCompleteListener {
                            user.uid.let { uid -> UserRepo.createProfile(uid, name.trim(), email.trim()) }
                            isLoading = false
                            onSignupClick()
                        }
                    } else {
                        isLoading = false
                        Toast.makeText(context, task.exception?.message ?: "Signup failed", Toast.LENGTH_LONG).show()
                    }
                }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text("Already have an account? Log in", color = Primary, modifier = Modifier.clickable { onLoginClick() }.padding(8.dp))
    }
}
