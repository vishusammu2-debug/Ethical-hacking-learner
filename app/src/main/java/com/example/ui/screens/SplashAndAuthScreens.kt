package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.isValidIndianMobile
import com.example.auth.onGoogleSignInClicked
import com.example.auth.startIndianPhoneOtpVerification
import com.example.auth.submitIndianOtpCredential
import com.example.ui.components.AurionAtmosphereBackground
import com.example.ui.components.AurionGlassCard
import com.example.ui.components.AurionOutlinedActionButton
import com.example.ui.components.AurionPrimaryButton
import com.example.ui.components.MadeInIndiaBadge
import com.example.ui.theme.CyberAmber
import com.example.ui.theme.CyberCrimson
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.MetallicSilver
import com.example.ui.theme.MetallicSilverDim
import com.google.firebase.Firebase
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@Composable
fun AurionSplashScreen(
    statusText: String = "Initializing AURION..."
) {
    AurionAtmosphereBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.widthIn(max = 460.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.aurion_shield_icon),
                    contentDescription = "AURION Shield Logo",
                    modifier = Modifier
                        .size(164.dp)
                        .clip(RoundedCornerShape(32.dp)),
                    contentScale = ContentScale.Fit
                )

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "AURION",
                    style = MaterialTheme.typography.displayLarge,
                    color = MetallicSilver
                )

                Spacer(modifier = Modifier.height(10.dp))

                MadeInIndiaBadge()

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = stringResource(R.string.brand_tagline),
                    style = MaterialTheme.typography.titleLarge,
                    color = ElectricBlueBright,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = stringResource(R.string.brand_subtitle),
                    style = MaterialTheme.typography.labelMedium,
                    color = MetallicSilverDim,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(36.dp))

                CircularProgressIndicator(
                    modifier = Modifier.size(32.dp),
                    color = ElectricBlueBright,
                    strokeWidth = 2.5.dp
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MetallicSilverDim
                )
            }
        }
    }
}

@Composable
fun AurionAuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isGoogleLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var showPhoneOtpPanel by remember { mutableStateOf(false) }
    var showRecoveryDialog by remember { mutableStateOf(false) }

    var phoneDigits by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var verificationId by remember { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var isOtpBusy by remember { mutableStateOf(false) }
    var otpInfoMessage by remember { mutableStateOf<String?>(null) }

    AurionAtmosphereBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(id = R.drawable.aurion_shield_icon),
                    contentDescription = "AURION Cyber Shield",
                    modifier = Modifier
                        .size(116.dp)
                        .clip(RoundedCornerShape(24.dp)),
                    contentScale = ContentScale.Fit
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "AURION",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MetallicSilver
                )
                Text(
                    text = stringResource(R.string.brand_tagline),
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricBlueBright
                )

                Spacer(modifier = Modifier.height(22.dp))

                Text(
                    text = stringResource(R.string.auth_welcome_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MetallicSilver
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.auth_welcome_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MetallicSilverDim,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(24.dp))

                AurionGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentColor = ElectricBlue
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = CyberEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Zero-Password Google & Indian +91 Auth",
                            style = MaterialTheme.typography.titleSmall,
                            color = MetallicSilver
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    AurionPrimaryButton(
                        text = if (isGoogleLoading) "Signing in..." else stringResource(R.string.auth_google_cta),
                        icon = Icons.Rounded.AccountCircle,
                        enabled = !isGoogleLoading && !isOtpBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("google_sign_in_button"),
                        onClick = {
                            authError = null
                            isGoogleLoading = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isGoogleLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isGoogleLoading = false
                                    authError = msg
                                },
                                scope = scope,
                                onAuthCancelled = {
                                    isGoogleLoading = false
                                }
                            )
                        }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    AurionOutlinedActionButton(
                        text = stringResource(R.string.auth_otp_cta),
                        icon = Icons.Rounded.PhoneAndroid,
                        enabled = !isGoogleLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("toggle_indian_otp_button"),
                        onClick = {
                            showPhoneOtpPanel = !showPhoneOtpPanel
                            authError = null
                        }
                    )

                    AnimatedVisibility(visible = showPhoneOtpPanel) {
                        Column(modifier = Modifier.padding(top = 16.dp)) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                            Spacer(modifier = Modifier.height(14.dp))

                            Text(
                                text = "Indian Mobile Verification (+91)",
                                style = MaterialTheme.typography.titleSmall,
                                color = ElectricBlueBright
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Real Firebase SMS OTP. Never generates simulated codes.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MetallicSilverDim
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            OutlinedTextField(
                                value = phoneDigits,
                                onValueChange = { input ->
                                    phoneDigits = input.filter { it.isDigit() }.take(10)
                                },
                                label = { Text("10-digit Mobile Number") },
                                prefix = {
                                    Text(
                                        text = "+91 ",
                                        fontWeight = FontWeight.Bold,
                                        color = ElectricBlueBright
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("indian_phone_input")
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            AurionOutlinedActionButton(
                                text = if (isOtpBusy) "Sending OTP..." else if (verificationId == null) "Send +91 SMS OTP" else "Resend OTP",
                                icon = Icons.Rounded.Sms,
                                enabled = !isOtpBusy && isValidIndianMobile(phoneDigits),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("send_otp_button"),
                                onClick = {
                                    authError = null
                                    otpInfoMessage = null
                                    isOtpBusy = true
                                    startIndianPhoneOtpVerification(
                                        context = context,
                                        tenDigits = phoneDigits,
                                        resendToken = resendToken,
                                        onCodeSent = { vId, token ->
                                            isOtpBusy = false
                                            verificationId = vId
                                            resendToken = token
                                            otpInfoMessage = "OTP sent to +91 $phoneDigits via Firebase Auth."
                                        },
                                        onInstantVerified = { cred ->
                                            scope.launch {
                                                try {
                                                    Firebase.auth.signInWithCredential(cred).await()
                                                    isOtpBusy = false
                                                    onAuthSuccess()
                                                } catch (e: Exception) {
                                                    isOtpBusy = false
                                                    authError = e.localizedMessage ?: "Verification failed."
                                                }
                                            }
                                        },
                                        onVerificationFailed = { msg ->
                                            isOtpBusy = false
                                            authError = msg
                                        }
                                    )
                                }
                            )

                            if (verificationId != null) {
                                Spacer(modifier = Modifier.height(12.dp))
                                OutlinedTextField(
                                    value = otpCode,
                                    onValueChange = { input ->
                                        otpCode = input.filter { it.isDigit() }.take(6)
                                    },
                                    label = { Text("6-digit OTP") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("otp_code_input")
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                AurionPrimaryButton(
                                    text = if (isOtpBusy) "Verifying..." else "Verify OTP & Continue",
                                    icon = Icons.Rounded.Lock,
                                    enabled = !isOtpBusy && otpCode.length == 6,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("verify_otp_button"),
                                    onClick = {
                                        val vId = verificationId ?: return@AurionPrimaryButton
                                        authError = null
                                        isOtpBusy = true
                                        scope.launch {
                                            val result = submitIndianOtpCredential(vId, otpCode)
                                            isOtpBusy = false
                                            result.onSuccess {
                                                onAuthSuccess()
                                            }.onFailure { err ->
                                                authError = err.localizedMessage ?: "Invalid or expired OTP."
                                            }
                                        }
                                    }
                                )
                            }

                            if (otpInfoMessage != null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = otpInfoMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CyberEmerald
                                )
                            }
                        }
                    }

                    if (authError != null) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Surface(
                            color = CyberCrimson.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CyberCrimson.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = authError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MetallicSilver,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                TextButton(
                    onClick = { showRecoveryDialog = true },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                        contentDescription = null,
                        tint = ElectricBlueBright,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Account Recovery & Security Help",
                        color = ElectricBlueBright
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                MadeInIndiaBadge()
            }
        }
    }

    if (showRecoveryDialog) {
        AlertDialog(
            onDismissRequest = { showRecoveryDialog = false },
            title = {
                Text("Account Recovery — AURION", style = MaterialTheme.typography.titleLarge)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "1. AURION never stores your Google password locally or on our servers.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "2. To recover access, sign in with the same Google account (accounts.google.com/signin/recovery) and your cloud-synced progress will restore automatically.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "3. You can also link or re-verify your Indian +91 mobile number anytime inside Profile -> Security.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showRecoveryDialog = false }) {
                    Text("Got it", color = ElectricBlueBright)
                }
            }
        )
    }
}
