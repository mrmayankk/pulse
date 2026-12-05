package com.pulse.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulse.app.network.*
import com.pulse.app.ui.theme.PulseTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PulseTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    PulseAppRoot()
                }
            }
        }
    }
}

@Composable
fun PulseAppRoot() {
    var loggedInPhone by remember { mutableStateOf<String?>(null) }

    if (loggedInPhone == null) {
        PulseLoginScreen(
            onLoginSuccess = { verifiedPhone ->
                loggedInPhone = verifiedPhone
            }
        )
    } else {
        PulseDashboardScreen(
            phone = loggedInPhone!!,
            onLogout = { loggedInPhone = null }
        )
    }
}

@Composable
fun PulseLoginScreen(onLoginSuccess: (String) -> Unit) {
    var phone by remember { mutableStateOf("+910000000001") }
    var otp by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("Request an OTP to login") }
    var otpRequested by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("PULSE", fontSize = 36.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(24.dp))

        OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text("Phone number") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(12.dp))

        if (otpRequested) {
            OutlinedTextField(
                value = otp,
                onValueChange = { otp = it },
                label = { Text("OTP") },
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(Modifier.height(16.dp))

        Button(
            enabled = !loading,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                scope.launch {
                    loading = true
                    try {
                        if (!otpRequested) {
                            val response = PulseApi.service.requestOtp(OtpRequest(phone))
                            otpRequested = true
                            otp = response.dev_otp ?: ""
                            message = "Development OTP: ${response.dev_otp}"
                        } else {
                            PulseApi.service.verifyOtp(OtpVerifyRequest(phone, otp))
                            onLoginSuccess(phone)
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        message = "Error: ${e.message}"
                    } finally {
                        loading = false
                    }
                }
            }
        ) {
            Text(
                if (loading) "Please wait..."
                else if (otpRequested) "Verify OTP"
                else "Request OTP"
            )
        }

        Spacer(Modifier.height(16.dp))
        Text(message)
    }
}

@Composable
fun PulseDashboardScreen(phone: String, onLogout: () -> Unit) {
    var balance by remember { mutableStateOf<Double?>(null) }
    var statusMessage by remember { mutableStateOf("Loading wallet...") }
    var busy by remember { mutableStateOf(false) }

    var activeCallId by remember { mutableStateOf<Long?>(null) }
    var listenerName by remember { mutableStateOf("Asha") }
    var elapsedSeconds by remember { mutableStateOf(0L) }
    var billedMinutes by remember { mutableStateOf(1) }

    val scope = rememberCoroutineScope()

    suspend fun refreshWallet() {
        try {
            val wallet = PulseApi.service.getWallet(phone)
            balance = wallet.balance
            statusMessage = "Ready"
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            statusMessage = "Wallet error: ${e.message}"
        }
    }

    LaunchedEffect(phone) {
        refreshWallet()
    }

    LaunchedEffect(activeCallId) {
        val currentCallId = activeCallId ?: return@LaunchedEffect
        while (activeCallId == currentCallId) {
            delay(15_000L)
            if (activeCallId != currentCallId) break
            try {
                val hb = PulseApi.service.heartbeat(currentCallId)
                balance = hb.balance
                hb.elapsedSeconds?.let { elapsedSeconds = it }
                hb.billedMinutes?.let { billedMinutes = it }

                if (hb.status == "ENDED") {
                    statusMessage = "Call ended automatically (balance reached ₹0.00)"
                    activeCallId = null
                    break
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                statusMessage = "Heartbeat error: ${e.message}"
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("PULSE", fontSize = 32.sp, fontWeight = FontWeight.Bold)
        Text("Logged in: $phone", style = MaterialTheme.typography.bodyMedium)

        Spacer(Modifier.height(20.dp))

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Wallet Balance", style = MaterialTheme.typography.labelLarge)
                Text(
                    text = if (balance != null) "₹${String.format("%.2f", balance)}" else "--",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        if (activeCallId == null) {
            Text("Mock Wallet Top-Up", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                listOf("2.00", "5.00", "10.00").forEach { amt ->
                    OutlinedButton(
                        enabled = !busy,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            scope.launch {
                                busy = true
                                try {
                                    val updated = PulseApi.service.topUp(TopUpRequest(phone, amt))
                                    balance = updated.balance
                                    statusMessage = "Added ₹$amt to wallet"
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: Exception) {
                                    statusMessage = "Top-up failed: ${e.message}"
                                } finally {
                                    busy = false
                                }
                            }
                        }
                    ) {
                        Text("+₹${amt.substringBefore(".")}")
                    }
                }
            }

            Spacer(Modifier.height(28.dp))

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Listener: Asha", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                    Text("Rate: ₹1.00 / started minute", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(12.dp))

                    Button(
                        enabled = !busy && (balance ?: 0.0) >= 1.0,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            if (busy || activeCallId != null) return@Button
                            scope.launch {
                                busy = true
                                try {
                                    val call = PulseApi.service.startCall(StartCallRequest(phone))
                                    listenerName = call.listener
                                    balance = call.balance
                                    elapsedSeconds = 0L
                                    billedMinutes = 1
                                    activeCallId = call.callId
                                    statusMessage = "Connected with ${call.listener}"
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: Exception) {
                                    statusMessage = "Cannot start call: ${e.message}"
                                } finally {
                                    busy = false
                                }
                            }
                        }
                    ) {
                        Text(if (busy) "Connecting..." else "Call Asha")
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
            TextButton(onClick = onLogout) {
                Text("Switch Account / Logout")
            }
        } else {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("IN CALL", style = MaterialTheme.typography.labelLarge)
                    Text(listenerName, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))

                    Text(
                        "Server Elapsed Time: ${elapsedSeconds}s",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        "Billed Minutes: $billedMinutes",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(16.dp))

                    Button(
                        enabled = !busy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            val callIdToEnd = activeCallId ?: return@Button
                            scope.launch {
                                busy = true
                                try {
                                    PulseApi.service.endCall(callIdToEnd)
                                    activeCallId = null
                                    statusMessage = "Call ended"
                                    refreshWallet()
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: Exception) {
                                    statusMessage = "End call error: ${e.message}"
                                } finally {
                                    busy = false
                                }
                            }
                        }
                    ) {
                        Text("End Call")
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(statusMessage)
    }
}