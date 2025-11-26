package com.example.charityfinder

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.util.Patterns
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// --- 2. Branding & Design System ---
val DonAidTeal = Color(0xFF009688) // Primary
val DonAidOrange = Color(0xFFFF7043) // Accent
val DonAidBackground = Color(0xFFF8FAFC)
val DonAidSurface = Color(0xFFFFFFFF)
val TextDark = Color(0xFF1E293B)
val TextLight = Color(0xFF64748B)

// --- Data Models ---
enum class NeedPriority { NORMAL, URGENT }
enum class DonationType { ITEMS, MONEY }

data class DonorUser(
    val name: String,
    val email: String,
    val phone: String,
    val password: String
)

data class CharityNeed(
    val id: Int,
    val item: String,
    val category: String,
    val priority: NeedPriority
)

data class Charity(
    val id: String,
    val name: String,
    val city: String,
    val address: String,
    val description: String,
    val lat: Float,
    val lng: Float,
    val phone: String,
    val upiId: String,
    val qrImageUri: String? = null,
    val email: String = "",
    val password: String = "",
    val needs: List<CharityNeed>
)

data class DonationRecord(
    val id: String,
    val charityName: String,
    val type: DonationType,
    val detail: String,
    val date: String,
    val status: String = "Planned"
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = DonAidTeal,
                    secondary = DonAidOrange,
                    background = DonAidBackground,
                    surface = DonAidSurface
                )
            ) {
                DonAidApp()
            }
        }
    }
}

// --- Navigation Enum ---
enum class NavState { SPLASH, LOGIN, SIGNUP_DONOR, SIGNUP_CHARITY, DONOR_HOME, CHARITY_DASHBOARD, NOTIFICATIONS, SETTINGS, HELP }

@Composable
fun DonAidApp() {
    var navState by remember { mutableStateOf(NavState.SPLASH) }
    var currentTab by remember { mutableStateOf(0) }
    val context = LocalContext.current

    // --- GLOBAL STATE ---
    val allCharities = remember { mutableStateListOf<Charity>() }
    val registeredDonors = remember { mutableStateListOf<DonorUser>() }
    val donationHistory = remember { mutableStateListOf<DonationRecord>() }

    var currentUserCharityId by remember { mutableStateOf<String?>(null) }

    when (navState) {
        NavState.SPLASH -> SplashScreen(onComplete = { navState = NavState.LOGIN })

        NavState.LOGIN -> LoginScreen(
            onDonorLogin = { navState = NavState.DONOR_HOME },
            onCharityLogin = { charityId ->
                currentUserCharityId = charityId
                navState = NavState.CHARITY_DASHBOARD
            },
            onSignUpDonor = { navState = NavState.SIGNUP_DONOR },
            onSignUpCharity = { navState = NavState.SIGNUP_CHARITY },
            existingCharities = allCharities,
            existingDonors = registeredDonors
        )

        NavState.SIGNUP_DONOR -> SignUpDonorScreen(
            onSuccess = { newDonor ->
                registeredDonors.add(newDonor)
                Toast.makeText(context, "Registration Successful! Please Login.", Toast.LENGTH_LONG).show()
                navState = NavState.LOGIN
            },
            onBack = { navState = NavState.LOGIN }
        )

        NavState.SIGNUP_CHARITY -> SignUpCharityScreen(
            onSuccess = { newCharity ->
                allCharities.add(newCharity)
                Toast.makeText(context, "Location Registered! Please Login.", Toast.LENGTH_LONG).show()
                navState = NavState.LOGIN
            },
            onBack = { navState = NavState.LOGIN }
        )

        NavState.NOTIFICATIONS -> NotificationsScreen(onBack = { navState = NavState.DONOR_HOME })
        NavState.SETTINGS -> SettingsScreen(onBack = { navState = NavState.DONOR_HOME })
        NavState.HELP -> HelpScreen(onBack = { navState = NavState.DONOR_HOME })

        NavState.DONOR_HOME -> {
            Scaffold(
                bottomBar = {
                    DonorBottomBar(currentTab) { currentTab = it }
                }
            ) { padding ->
                Box(modifier = Modifier.padding(padding).fillMaxSize().background(DonAidBackground)) {
                    when (currentTab) {
                        0 -> DonorHomeScreen(
                            charities = allCharities,
                            onDonateRecord = { record ->
                                donationHistory.add(0, record)
                                currentTab = 1
                            }
                        )
                        1 -> HistoryScreen(history = donationHistory)
                        2 -> ProfileScreen(
                            onOptionSelected = { option ->
                                when(option) {
                                    "Notifications" -> navState = NavState.NOTIFICATIONS
                                    "Settings" -> navState = NavState.SETTINGS
                                    "Help" -> navState = NavState.HELP
                                    "Logout" -> {
                                        currentTab = 0
                                        navState = NavState.LOGIN
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }

        NavState.CHARITY_DASHBOARD -> {
            val myCharity = allCharities.find { it.id == currentUserCharityId }
            CharityDashboardScreen(
                charity = myCharity,
                onLogout = { navState = NavState.LOGIN },
                donationHistory = donationHistory
            )
        }
    }
}

// ---------------- SCREENS ----------------

// Removed DonAidLogoCanvas

@Composable
fun SplashScreen(onComplete: () -> Unit) {
    var startAnimation by remember { mutableStateOf(false) }

    // Animate scale and alpha for a nice entrance effect
    val scale by animateFloatAsState(
        targetValue = if (startAnimation) 1.0f else 0.8f,
        animationSpec = tween(durationMillis = 1000, easing = EaseOutElastic), label = "logoScale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (startAnimation) 1.0f else 0.0f,
        animationSpec = tween(durationMillis = 500), label = "logoAlpha"
    )

    LaunchedEffect(Unit) {
        startAnimation = true
        kotlinx.coroutines.delay(2000) // Hold for 2 seconds
        onComplete()
    }

    Box(modifier = Modifier.fillMaxSize().background(DonAidTeal), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {

            Image(
                painter = painterResource(id = R.drawable.logo),
                contentDescription = "DonAid Logo",
                modifier = Modifier
                    .size(150.dp)
                    .scale(scale)
                    .alpha(alpha),
                contentScale = ContentScale.Fit
            )

            Spacer(modifier = Modifier.height(24.dp))
            Text("DonAid", fontSize = 48.sp, fontWeight = FontWeight.ExtraBold, color = Color.White.copy(alpha = alpha))
            Text("Give Hope. Build Community.", color = Color.White.copy(alpha = alpha * 0.8f))
        }
    }
}

@Composable
fun LoginScreen(
    onDonorLogin: () -> Unit,
    onCharityLogin: (String?) -> Unit,
    onSignUpDonor: () -> Unit,
    onSignUpCharity: () -> Unit,
    existingCharities: List<Charity>,
    existingDonors: List<DonorUser>
) {
    var isDonor by remember { mutableStateOf(true) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    val context = LocalContext.current // Get Context for Toasts

    Box(modifier = Modifier.fillMaxSize().background(DonAidBackground)) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Load logo.png for header icon
            Image(
                painter = painterResource(id = R.drawable.logo),
                contentDescription = "DonAid Logo",
                modifier = Modifier.size(64.dp)
            )

            Text(if (isDonor) "Donor Login" else "Charity Portal", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = TextDark)
            Spacer(modifier = Modifier.height(24.dp))

            // User Type Toggle
            Row(modifier = Modifier.fillMaxWidth().background(Color.LightGray.copy(0.2f), CircleShape).padding(4.dp)) {
                Box(modifier = Modifier.weight(1f).clip(CircleShape).background(if (isDonor) DonAidSurface else Color.Transparent).clickable { isDonor = true }.padding(12.dp), contentAlignment = Alignment.Center) {
                    Text("I want to Donate", fontWeight = if(isDonor) FontWeight.Bold else FontWeight.Normal, color = if(isDonor) DonAidTeal else TextLight)
                }
                Box(modifier = Modifier.weight(1f).clip(CircleShape).background(if (!isDonor) DonAidSurface else Color.Transparent).clickable { isDonor = false }.padding(12.dp), contentAlignment = Alignment.Center) {
                    Text("I am a Charity", fontWeight = if(!isDonor) FontWeight.Bold else FontWeight.Normal, color = if(!isDonor) DonAidTeal else TextLight)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Card(colors = CardDefaults.cardColors(containerColor = DonAidSurface), elevation = CardDefaults.cardElevation(4.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    OutlinedTextField(
                        value = email, onValueChange = { email = it; error = "" },
                        label = { Text("Email") }, modifier = Modifier.fillMaxWidth(),
                        isError = error.contains("Email") || error == "Invalid Credentials"
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = password, onValueChange = { password = it; error = "" },
                        label = { Text("Password") }, modifier = Modifier.fillMaxWidth(),
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        isError = error.contains("Password") || error == "Invalid Credentials"
                    )

                    if (error.isNotEmpty()) {
                        Text(error, color = Color.Red, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = {
                            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                                error = "Invalid Email Format"
                            } else if (password.length < 6) {
                                error = "Password must be at least 6 characters"
                            } else {
                                if (isDonor) {
                                    val user = existingDonors.find { it.email == email && it.password == password }
                                    if (user != null) {
                                        // --- NOTIFICATION ADDED HERE ---
                                        Toast.makeText(context, "Congratulations! You are now a Donor.", Toast.LENGTH_LONG).show()
                                        onDonorLogin()
                                    } else {
                                        error = "Invalid Credentials"
                                    }
                                } else {
                                    val charity = existingCharities.find { it.email == email && it.password == password }
                                    if (charity != null) {
                                        // --- NOTIFICATION ADDED HERE ---
                                        Toast.makeText(context, "Congratulations! You are logged in as a Charity.", Toast.LENGTH_LONG).show()
                                        onCharityLogin(charity.id)
                                    } else {
                                        error = "Invalid Credentials"
                                    }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DonAidTeal)
                    ) {
                        Text("Login", fontSize = 16.sp)
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            TextButton(onClick = { if (isDonor) onSignUpDonor() else onSignUpCharity() }) {
                Text(if (isDonor) "New Donor? Create Account" else "Register New Charity Location", color = DonAidTeal)
            }
        }
    }
}

// ---------------- REGISTRATION SCREENS ----------------

@Composable
fun SignUpDonorScreen(onSuccess: (DonorUser) -> Unit, onBack: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    Box(modifier = Modifier.fillMaxSize().background(DonAidBackground)) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("Donor Registration", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = TextDark)
            Text("Join our community of givers", color = TextLight)
            Spacer(modifier = Modifier.height(24.dp))

            Card(colors = CardDefaults.cardColors(containerColor = DonAidSurface), elevation = CardDefaults.cardElevation(4.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    OutlinedTextField(
                        value = name, onValueChange = { name = it },
                        label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = email, onValueChange = { email = it },
                        label = { Text("Email") }, modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = phone, onValueChange = { if (it.length <= 10 && it.all { char -> char.isDigit() }) phone = it },
                        label = { Text("Phone Number") }, modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = password, onValueChange = { password = it },
                        label = { Text("Password") }, modifier = Modifier.fillMaxWidth(),
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = confirmPassword, onValueChange = { confirmPassword = it },
                        label = { Text("Confirm Password") }, modifier = Modifier.fillMaxWidth(),
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                    )

                    if (error.isNotEmpty()) {
                        Text(error, color = Color.Red, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = {
                            if (name.isBlank() || email.isBlank() || phone.isBlank() || password.isBlank()) {
                                error = "All fields are required"
                            } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                                error = "Invalid Email Format"
                            } else if (phone.length != 10) {
                                error = "Phone number must be 10 digits"
                            } else if (password.length < 6) {
                                error = "Password must be at least 6 characters"
                            } else if (password != confirmPassword) {
                                error = "Passwords do not match"
                            } else {
                                onSuccess(DonorUser(name, email, phone, password))
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DonAidTeal)
                    ) {
                        Text("Create Account", fontSize = 16.sp)
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            TextButton(onClick = onBack) {
                Text("Back to Login", color = DonAidTeal)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignUpCharityScreen(onSuccess: (Charity) -> Unit, onBack: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var upiId by remember { mutableStateOf("") }
    var isQrUploaded by remember { mutableStateOf(false) }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    // Needs Management
    var newItemName by remember { mutableStateOf("") }
    var isNewItemUrgent by remember { mutableStateOf(false) }
    val addedNeeds = remember { mutableStateListOf<CharityNeed>() }

    var error by remember { mutableStateOf("") }

    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedImageUri = uri
            isQrUploaded = true
            upiId = "Verified via QR"
            Toast.makeText(context, "QR Code Image Selected!", Toast.LENGTH_SHORT).show()
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(DonAidBackground)) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Register Charity Location", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = TextDark)
            Text("Add details to appear on the map", color = TextLight)
            Spacer(modifier = Modifier.height(24.dp))

            Card(colors = CardDefaults.cardColors(containerColor = DonAidSurface), elevation = CardDefaults.cardElevation(4.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Organization Details", fontWeight = FontWeight.Bold, color = DonAidTeal)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Charity Name") }, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Full Address") }, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = phone, onValueChange = { if(it.length <= 10 && it.all { char -> char.isDigit() }) phone = it }, label = { Text("Contact Phone") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone))

                    Spacer(modifier = Modifier.height(16.dp))
                    Text("What Do You Need?", fontWeight = FontWeight.Bold, color = DonAidTeal)
                    Text("Request items from donors", fontSize = 12.sp, color = TextLight)
                    Spacer(modifier = Modifier.height(8.dp))

                    // --- ADD NEEDS SECTION ---
                    Card(
                        colors = CardDefaults.cardColors(containerColor = DonAidBackground),
                        border = BorderStroke(1.dp, Color.LightGray)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            OutlinedTextField(
                                value = newItemName,
                                onValueChange = { newItemName = it },
                                label = { Text("Item Name (e.g. Rice, Blankets)") },
                                modifier = Modifier.fillMaxWidth().height(56.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Urgent?", modifier = Modifier.padding(end = 8.dp))
                                Switch(
                                    checked = isNewItemUrgent,
                                    onCheckedChange = { isNewItemUrgent = it },
                                    colors = SwitchDefaults.colors(checkedTrackColor = DonAidOrange)
                                )
                                Spacer(modifier = Modifier.weight(1f))
                                Button(
                                    onClick = {
                                        if (newItemName.isNotBlank()) {
                                            addedNeeds.add(
                                                CharityNeed(
                                                    id = System.currentTimeMillis().toInt(),
                                                    item = newItemName,
                                                    category = "General", // Simplified for now
                                                    priority = if(isNewItemUrgent) NeedPriority.URGENT else NeedPriority.NORMAL
                                                )
                                            )
                                            newItemName = ""
                                            isNewItemUrgent = false
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = DonAidTeal),
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Text("Add")
                                }
                            }
                        }
                    }

                    // List of Added Needs
                    if (addedNeeds.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Column {
                            addedNeeds.forEach { need ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        if (need.priority == NeedPriority.URGENT) Icons.Default.Warning else Icons.Default.CheckCircle,
                                        null,
                                        tint = if (need.priority == NeedPriority.URGENT) DonAidOrange else DonAidTeal,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(need.item, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                    Spacer(modifier = Modifier.weight(1f))
                                    IconButton(
                                        onClick = { addedNeeds.remove(need) },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(Icons.Default.Close, null, tint = Color.Gray)
                                    }
                                }
                            }
                        }
                    } else {
                        Text("No items requested yet.", fontSize = 12.sp, color = TextLight, modifier = Modifier.padding(top = 4.dp))
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Payment QR Code (Image)", fontWeight = FontWeight.Bold, color = DonAidTeal)
                    Spacer(modifier = Modifier.height(8.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .border(
                                width = 1.dp,
                                color = if (isQrUploaded) DonAidTeal else Color.Gray,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White)
                            .clickable {
                                // Launch System Gallery
                                launcher.launch("image/*")
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isQrUploaded) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.CheckCircle, null, tint = DonAidTeal, modifier = Modifier.size(48.dp))
                                Text("Image Selected", color = DonAidTeal, fontWeight = FontWeight.Bold)
                                Text(selectedImageUri?.lastPathSegment ?: "file.jpg", fontSize = 10.sp, color = TextLight)
                            }
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.Add, null, tint = Color.Gray, modifier = Modifier.size(32.dp))
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Tap to Upload QR Image", color = Color.Gray)
                                Text("( JPG / PNG )", color = Color.Gray, fontSize = 10.sp)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(value = upiId, onValueChange = { upiId = it }, label = { Text("UPI ID") }, placeholder = { Text("e.g. charity@okhdfc") }, modifier = Modifier.fillMaxWidth())

                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Account Credentials", fontWeight = FontWeight.Bold, color = DonAidTeal)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Official Email") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Password") }, modifier = Modifier.fillMaxWidth(), visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = confirmPassword, onValueChange = { confirmPassword = it }, label = { Text("Confirm Password") }, modifier = Modifier.fillMaxWidth(), visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))

                    if (error.isNotEmpty()) {
                        Text(error, color = Color.Red, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = {
                            if (name.isBlank() || city.isBlank() || address.isBlank() || phone.isBlank() || upiId.isBlank() || email.isBlank() || password.isBlank()) {
                                error = "All fields are required"
                            } else if (addedNeeds.isEmpty()) {
                                error = "Please request at least one item (Need)"
                            } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                                error = "Invalid Email Format"
                            } else if (phone.length != 10) {
                                error = "Phone number must be 10 digits"
                            } else if (password.length < 6) {
                                error = "Password must be at least 6 characters"
                            } else if (password != confirmPassword) {
                                error = "Passwords do not match"
                            } else {
                                val newCharity = Charity(
                                    id = System.currentTimeMillis().toString(),
                                    name = name,
                                    city = city,
                                    address = address,
                                    description = "Newly registered charity location.",
                                    lat = 0.5f,
                                    lng = 0.5f,
                                    phone = phone,
                                    upiId = upiId,
                                    qrImageUri = selectedImageUri?.toString(),
                                    email = email,
                                    password = password,
                                    // Pass the dynamic list here
                                    needs = addedNeeds.toList()
                                )
                                onSuccess(newCharity)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DonAidTeal)
                    ) {
                        Text("Register & Publish Location", fontSize = 16.sp)
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            TextButton(onClick = onBack) {
                Text("Back to Login", color = DonAidTeal)
            }
        }
    }
}

// ---------------- CHARITY DASHBOARD ----------------
@Composable
fun CharityDashboardScreen(charity: Charity?, onLogout: () -> Unit, donationHistory: List<DonationRecord>) { // <-- Updated signature

    val incomingDonations = remember(donationHistory, charity?.name) {
        if (charity == null) emptyList()
        else donationHistory.filter { it.charityName == charity.name }
    }

    Column(modifier = Modifier.fillMaxSize().background(DonAidBackground).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("Charity Dashboard", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = DonAidTeal)
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = onLogout) { Icon(Icons.Filled.Close, null, tint = Color.Red) } // Fixed Icon
        }
        Spacer(modifier = Modifier.height(16.dp))

        if (charity == null) {
            Text("No Charity Profile Selected. Please register again.", color = Color.Red)
        } else {
            Card(colors = CardDefaults.cardColors(containerColor = DonAidSurface), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(charity.name, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text(charity.city, color = TextLight)
                    Spacer(modifier = Modifier.height(16.dp))

                    // Display Active Needs
                    Text("Active Requests", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = DonAidTeal)
                    Spacer(modifier = Modifier.height(8.dp))
                    if (charity.needs.isEmpty()) {
                        Text("No active requests.", fontSize = 12.sp)
                    } else {
                        charity.needs.forEach { need ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                // Replaced Icons.Default.Circle with Box shape
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if(need.priority == NeedPriority.URGENT) DonAidOrange else DonAidTeal)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(need.item, fontSize = 14.sp)
                                if(need.priority == NeedPriority.URGENT) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("URGENT", fontSize = 10.sp, color = DonAidOrange, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Payment QR Code Data:", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(charity.upiId, color = DonAidTeal, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, modifier = Modifier.background(Color.LightGray.copy(0.2f)).padding(4.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("This location is now visible to Donors.", fontSize = 12.sp, color = DonAidOrange)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            Text("Incoming Donations (${incomingDonations.size})", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(modifier = Modifier.height(8.dp))

            if (incomingDonations.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().height(200.dp).border(1.dp, Color.LightGray, RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                    Text("No donations yet", color = TextLight)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(200.dp).border(1.dp, Color.LightGray, RoundedCornerShape(8.dp)).clip(RoundedCornerShape(8.dp)),
                    contentPadding = PaddingValues(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(incomingDonations) { record ->
                        Row(
                            modifier = Modifier.fillMaxWidth().background(DonAidBackground, RoundedCornerShape(4.dp)).padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                if(record.type == DonationType.MONEY) Icons.Filled.Star else Icons.Filled.ShoppingCart,
                                null,
                                tint = if(record.type == DonationType.MONEY) DonAidTeal else DonAidOrange,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(record.detail, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                                Text(record.type.name, fontSize = 12.sp, color = TextLight)
                            }
                            Text(record.date.split(",")[0], fontSize = 12.sp, color = TextLight)
                        }
                    }
                }
            }
        }
    }
}


// ---------------- DONOR HOME (With Dynamic Data) ----------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DonorHomeScreen(charities: List<Charity>, onDonateRecord: (DonationRecord) -> Unit) {
    var searchQuery by remember { mutableStateOf("") }
    var viewMode by remember { mutableStateOf("LIST") }
    var selectedCharity by remember { mutableStateOf<Charity?>(null) }
    var showDonationDialog by remember { mutableStateOf(false) }

    val filteredList = remember(charities, searchQuery) {
        if (searchQuery.isEmpty()) charities
        else charities.filter {
            it.city.contains(searchQuery, ignoreCase = true) ||
                    it.name.contains(searchQuery, ignoreCase = true)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header
        Column(modifier = Modifier.background(DonAidTeal).padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("Find a Cause", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                IconButton(onClick = { viewMode = if (viewMode == "LIST") "MAP" else "LIST" }) {
                    Icon(if (viewMode == "LIST") Icons.Filled.Place else Icons.Filled.List, null, tint = Color.White)
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            TextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search City or Name...") },
                leadingIcon = { Icon(Icons.Filled.Search, null, tint = DonAidTeal) },
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = DonAidSurface,
                    unfocusedContainerColor = DonAidSurface,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                )
            )
        }

        // Content
        if (charities.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    // Fixed Icon from LocationOff to Info
                    Icon(Icons.Filled.Info, null, tint = TextLight, modifier = Modifier.size(64.dp))
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("No Charities Registered Yet", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextDark)
                    Text("Tell your local charity to join DonAid!", color = TextLight)
                }
            }
        } else if (viewMode == "LIST") {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(filteredList) { charity ->
                    CharityCard(charity, onClick = { selectedCharity = charity })
                }
            }
        } else {
            // Simulated Map
            Box(modifier = Modifier.fillMaxSize().background(Color(0xFFE0E7FF))) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = 50.dp.toPx()
                    for (i in 0..size.width.toInt() step step.toInt()) drawLine(Color.White.copy(0.5f), start = Offset(i.toFloat(), 0f), end = Offset(i.toFloat(), size.height), strokeWidth = 1f)
                }
                filteredList.forEach { charity ->
                    Box(modifier = Modifier.align(Alignment.Center).clickable { selectedCharity = charity }) {
                        Icon(Icons.Filled.LocationOn, null, tint = DonAidOrange, modifier = Modifier.size(48.dp))
                    }
                }
            }
        }
    }

    if (selectedCharity != null) {
        CharityDetailsDialog(
            charity = selectedCharity!!,
            onDismiss = { selectedCharity = null },
            onDonate = { showDonationDialog = true }
        )
    }

    if (showDonationDialog && selectedCharity != null) {
        DonationFlowDialog(
            charity = selectedCharity!!,
            onDismiss = { showDonationDialog = false },
            onConfirm = { type, detail ->
                val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
                val record = DonationRecord(
                    id = System.currentTimeMillis().toString(),
                    charityName = selectedCharity!!.name,
                    type = type,
                    detail = detail,
                    date = sdf.format(Date())
                )
                onDonateRecord(record)
                showDonationDialog = false
                selectedCharity = null
            }
        )
    }
}

// Reuse previously defined components with slight mods for Dynamic Data support
@Composable
fun CharityCard(charity: Charity, onClick: () -> Unit) {
    Card(onClick = onClick, colors = CardDefaults.cardColors(containerColor = DonAidSurface), elevation = CardDefaults.cardElevation(2.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = DonAidTeal.copy(0.1f), modifier = Modifier.size(40.dp)) {
                    Box(contentAlignment = Alignment.Center) { Text(charity.city.take(1), color = DonAidTeal, fontWeight = FontWeight.Bold) }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(charity.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextDark)
                    Text(charity.city, fontSize = 12.sp, color = TextLight)
                }
            }
            // Show needs preview
            Spacer(modifier = Modifier.height(8.dp))
            if (charity.needs.isNotEmpty()) {
                Row {
                    charity.needs.take(2).forEach { need ->
                        Text("• ${need.item}", fontSize = 12.sp, color = TextLight, modifier = Modifier.padding(end = 8.dp))
                    }
                    if (charity.needs.size > 2) Text("+${charity.needs.size - 2} more", fontSize = 12.sp, color = TextLight)
                }
            }
        }
    }
}

@Composable
fun CharityDetailsDialog(charity: Charity, onDismiss: () -> Unit, onDonate: () -> Unit) {
    val context = LocalContext.current
    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = DonAidSurface), modifier = Modifier.fillMaxWidth().fillMaxHeight(0.85f)) {
            Column {
                Box(modifier = Modifier.height(100.dp).fillMaxWidth().background(DonAidTeal)) {
                    IconButton(onClick = onDismiss, modifier = Modifier.align(Alignment.TopEnd)) { Icon(Icons.Filled.Close, null, tint = Color.White) }
                    Text(charity.name, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.BottomStart).padding(16.dp))
                }
                Column(modifier = Modifier.padding(16.dp).weight(1f).verticalScroll(rememberScrollState())) {
                    Text("About", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text(charity.description, color = TextLight)

                    Spacer(modifier = Modifier.height(16.dp))

                    // --- ADDED: Google Maps Button ---
                    OutlinedButton(
                        onClick = {
                            val gmmIntentUri = Uri.parse("geo:0,0?q=${Uri.encode(charity.address)}")
                            val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri)
                            mapIntent.setPackage("com.google.android.apps.maps")
                            try {
                                context.startActivity(mapIntent)
                            } catch (e: Exception) {
                                val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/search/?api=1&query=${Uri.encode(charity.address)}"))
                                context.startActivity(browserIntent)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.LocationOn, null, tint = DonAidTeal)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Get Directions via Google Maps", color = DonAidTeal)
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                    Text("Current Needs", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Spacer(modifier = Modifier.height(8.dp))

                    charity.needs.forEach { need ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                            Icon(
                                if(need.priority == NeedPriority.URGENT) Icons.Default.Warning else Icons.Default.CheckCircle,
                                null,
                                tint = if(need.priority == NeedPriority.URGENT) DonAidOrange else DonAidTeal,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(need.item, fontWeight = FontWeight.Medium)
                            if(need.priority == NeedPriority.URGENT) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("URGENT", fontSize = 10.sp, color = DonAidOrange, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Divider()
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Verified Payment ID:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = TextDark)
                    Text(charity.upiId, color = DonAidTeal, fontSize = 12.sp)
                }
                Button(onClick = onDonate, colors = ButtonDefaults.buttonColors(containerColor = DonAidOrange), modifier = Modifier.fillMaxWidth().padding(16.dp).height(50.dp)) { Text("Donate Now") }
            }
        }
    }
}

@Composable
fun DonationFlowDialog(charity: Charity, onDismiss: () -> Unit, onConfirm: (DonationType, String) -> Unit) {
    var step by remember { mutableStateOf(0) }
    var type by remember { mutableStateOf(DonationType.ITEMS) }
    var details by remember { mutableStateOf("") }

    // Logic to decode the Image from the stored URI string
    val context = LocalContext.current
    val qrBitmap = remember(charity.qrImageUri) {
        if (charity.qrImageUri != null) {
            try {
                val uri = Uri.parse(charity.qrImageUri)
                val inputStream = context.contentResolver.openInputStream(uri)
                BitmapFactory.decodeStream(inputStream)?.asImageBitmap()
            } catch (e: Exception) {
                null
            }
        } else null
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = DonAidSurface)) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(if(step == 2) "Payment Details" else "Donate to ${charity.name}", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                Spacer(modifier = Modifier.height(16.dp))

                if (step == 0) {
                    OutlinedButton(onClick = { type = DonationType.ITEMS; step = 1 }, modifier = Modifier.fillMaxWidth().height(60.dp)) { Text("Donate Items") }
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = { type = DonationType.MONEY; step = 1 }, colors = ButtonDefaults.buttonColors(containerColor = DonAidTeal), modifier = Modifier.fillMaxWidth().height(60.dp)) { Text("Donate Money") }
                } else if (step == 1) {
                    Text(if (type == DonationType.ITEMS) "What are you donating?" else "Enter Amount (INR)")
                    OutlinedTextField(value = details, onValueChange = { details = it }, modifier = Modifier.fillMaxWidth())

                    if (type == DonationType.MONEY) {
                        Spacer(modifier = Modifier.height(16.dp))
                        // If money, show "Show QR" button
                        // FIXED: Used standard icon `Info` as fallback since QrCode might be missing in core
                        OutlinedButton(onClick = { step = 2 }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Filled.Info, null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Show Charity QR Code")
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(onClick = { onConfirm(type, details) }, enabled = details.isNotEmpty(), modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = DonAidOrange)) { Text("Confirm") }
                } else {
                    // --- DISPLAY QR CODE HERE ---
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(300.dp)
                            .background(Color.White)
                            .border(1.dp, Color.LightGray, RoundedCornerShape(12.dp))
                            .clip(RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (qrBitmap != null) {
                            Image(
                                bitmap = qrBitmap,
                                contentDescription = "Charity QR Code",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit
                            )
                        } else {
                            // Fallback if image load fails or no image
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                // FIXED: Used standard `Warning` icon
                                Icon(Icons.Filled.Warning, null, tint = Color.Gray, modifier = Modifier.size(48.dp))
                                Text("QR Code Image Not Available", color = Color.Gray)
                                Text("UPI ID: ${charity.upiId}", fontWeight = FontWeight.Bold, color = DonAidTeal)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Scan this code with your payment app", fontSize = 12.sp, color = TextLight, modifier = Modifier.align(Alignment.CenterHorizontally))
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = { onConfirm(type, "$details (Via QR)") }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = DonAidTeal)) { Text("Payment Completed") }
                }
            }
        }
    }
}

@Composable
fun DonorBottomBar(currentTab: Int, onTabSelected: (Int) -> Unit) {
    NavigationBar(containerColor = DonAidSurface, tonalElevation = 8.dp) {
        NavigationBarItem(icon = { Icon(Icons.Filled.Home, "Home") }, label = { Text("Explore") }, selected = currentTab == 0, onClick = { onTabSelected(0) }, colors = NavigationBarItemDefaults.colors(selectedIconColor = DonAidTeal, indicatorColor = DonAidTeal.copy(alpha = 0.1f)))
        NavigationBarItem(icon = { Icon(Icons.Filled.DateRange, "History") }, label = { Text("History") }, selected = currentTab == 1, onClick = { onTabSelected(1) }, colors = NavigationBarItemDefaults.colors(selectedIconColor = DonAidTeal, indicatorColor = DonAidTeal.copy(alpha = 0.1f)))
        NavigationBarItem(icon = { Icon(Icons.Filled.Person, "Profile") }, label = { Text("Profile") }, selected = currentTab == 2, onClick = { onTabSelected(2) }, colors = NavigationBarItemDefaults.colors(selectedIconColor = DonAidTeal, indicatorColor = DonAidTeal.copy(alpha = 0.1f)))
    }
}

// ---------------- PROFILE SUB-SCREENS ----------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(onBack: () -> Unit) {
    var urgent by remember { mutableStateOf(true) }
    var updates by remember { mutableStateOf(true) }
    var news by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Notifications") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, null) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DonAidSurface)
            )
        }
    ) { p ->
        Column(modifier = Modifier.padding(p).padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Urgent Needs Alerts", fontSize = 16.sp)
                Switch(checked = urgent, onCheckedChange = { urgent = it }, colors = SwitchDefaults.colors(checkedTrackColor = DonAidTeal))
            }
            Divider(modifier = Modifier.padding(vertical = 12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Donation Updates", fontSize = 16.sp)
                Switch(checked = updates, onCheckedChange = { updates = it }, colors = SwitchDefaults.colors(checkedTrackColor = DonAidTeal))
            }
            Divider(modifier = Modifier.padding(vertical = 12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Community News", fontSize = 16.sp)
                Switch(checked = news, onCheckedChange = { news = it }, colors = SwitchDefaults.colors(checkedTrackColor = DonAidTeal))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = { TopAppBar(title = { Text("Settings") }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, null) } }) }
    ) { p ->
        Column(modifier = Modifier.padding(p).padding(16.dp)) {
            Text("General", fontWeight = FontWeight.Bold, color = DonAidTeal)
            Spacer(modifier = Modifier.height(16.dp))
            Text("Change Password", fontSize = 16.sp, modifier = Modifier.padding(vertical = 8.dp))
            Divider()
            Text("Privacy Policy", fontSize = 16.sp, modifier = Modifier.padding(vertical = 8.dp))
            Divider()
            Text("App Version: 1.0.0", color = TextLight, fontSize = 14.sp, modifier = Modifier.padding(top = 24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = { TopAppBar(title = { Text("Help & Support") }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, null) } }) }
    ) { p ->
        Column(modifier = Modifier.padding(p).padding(16.dp)) {
            Text("Contact Us", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Text("Email: support@donaid.org")
            Text("Phone: +91 800 123 4567")

            Spacer(modifier = Modifier.height(24.dp))
            Text("FAQ", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Text("Q: How do I verify a charity?", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text("A: All charities listed are pre-verified by our team.", fontSize = 14.sp, color = TextLight)
            Spacer(modifier = Modifier.height(8.dp))
            Text("Q: Is my payment secure?", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text("A: Yes, we use industry standard encryption.", fontSize = 14.sp, color = TextLight)
        }
    }
}

@Composable
fun HistoryScreen(history: List<DonationRecord>) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Your Impact", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = DonAidTeal)
        Spacer(modifier = Modifier.height(16.dp))

        if (history.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No donations yet. Start today!", color = TextLight)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(history) { record ->
                    Card(colors = CardDefaults.cardColors(containerColor = DonAidSurface), elevation = CardDefaults.cardElevation(1.dp)) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (record.type == DonationType.MONEY) Icons.Filled.Star else Icons.Filled.ShoppingCart,
                                null,
                                tint = if (record.type == DonationType.MONEY) DonAidTeal else DonAidOrange,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                Text(record.charityName, fontWeight = FontWeight.Bold)
                                Text("${if(record.type == DonationType.MONEY) "₹" else ""}${record.detail}", color = TextLight)
                                Text(record.date, fontSize = 12.sp, color = TextLight.copy(0.7f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileScreen(onOptionSelected: (String) -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.size(100.dp).clip(CircleShape).background(DonAidTeal.copy(0.1f)), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Person, null, tint = DonAidTeal, modifier = Modifier.size(50.dp))
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text("Kind Donor", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text("donor@karnataka.org", color = TextLight)
        Spacer(modifier = Modifier.height(32.dp))

        ProfileOption(icon = Icons.Filled.Notifications, title = "Notifications", onClick = { onOptionSelected("Notifications") })
        ProfileOption(icon = Icons.Filled.Settings, title = "Settings", onClick = { onOptionSelected("Settings") })
        ProfileOption(icon = Icons.Filled.Info, title = "Help & Support", onClick = { onOptionSelected("Help") })

        Spacer(modifier = Modifier.weight(1f))

        OutlinedButton(
            onClick = { onOptionSelected("Logout") },
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Log Out")
        }
    }
}

@Composable
fun ProfileOption(icon: ImageVector, title: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp).clickable { onClick() },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = TextLight)
        Spacer(modifier = Modifier.width(16.dp))
        Text(title, fontSize = 16.sp, color = TextDark)
        Spacer(modifier = Modifier.weight(1f))
        // Fixed Icon from KeyboardArrowRight to ArrowForward
        Icon(Icons.Filled.ArrowForward, null, tint = TextLight)
    }
}