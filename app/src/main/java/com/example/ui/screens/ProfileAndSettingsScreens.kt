package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ai.IndianLanguages
import com.example.auth.isValidIndianMobile
import com.example.auth.signOut
import com.example.auth.startIndianPhoneOtpVerification
import com.example.auth.submitIndianOtpCredential
import com.example.ui.AurionViewModel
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProfileScreen(
    viewModel: AurionViewModel,
    onOpenSettings: () -> Unit,
    onOpenCertificates: () -> Unit,
    onOpenLanguagePicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val syncMessage by viewModel.syncMessage.collectAsStateWithLifecycle()

    var showEditNameDialog by remember { mutableStateOf(false) }
    var showPhoneVerifyDialog by remember { mutableStateOf(false) }

    val currentUser = Firebase.auth.currentUser
    val lang = IndianLanguages.byCode(settings.selectedLanguageCode)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("My Profile", style = MaterialTheme.typography.headlineMedium, color = MetallicSilver)

        AurionGlassCard(modifier = Modifier.fillMaxWidth(), accentColor = ElectricBlueBright) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(id = R.drawable.aurion_shield_icon),
                    contentDescription = "AURION Profile Badge",
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = profile?.displayName ?: currentUser?.displayName ?: "AURION Learner",
                        style = MaterialTheme.typography.titleLarge,
                        color = MetallicSilver
                    )
                    Icon(Icons.Rounded.Verified, contentDescription = "Verified", tint = ElectricBlueBright, modifier = Modifier.size(18.dp))
                }

                Spacer(Modifier.height(6.dp))

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Email, contentDescription = null, tint = MetallicSilverDim, modifier = Modifier.size(16.dp))
                    Text(
                        text = profile?.email?.ifBlank { currentUser?.email ?: "Google Verified" } ?: "Google Verified",
                        style = MaterialTheme.typography.bodySmall,
                        color = MetallicSilverDim
                    )
                }

                Spacer(Modifier.height(4.dp))

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        Icons.Rounded.PhoneAndroid,
                        contentDescription = null,
                        tint = if (profile?.phoneVerified == true) CyberEmerald else CyberAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (profile?.phoneVerified == true && !profile?.phoneNumber.isNullOrBlank()) {
                            "${profile?.phoneNumber} (Verified)"
                        } else {
                            "Indian +91 Mobile Not Verified"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (profile?.phoneVerified == true) CyberEmerald else CyberAmber
                    )
                }

                Spacer(Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AurionOutlinedActionButton(
                        text = "Edit Name",
                        icon = Icons.Rounded.Edit,
                        onClick = { showEditNameDialog = true }
                    )
                    AurionOutlinedActionButton(
                        text = if (profile?.phoneVerified == true) "Update +91" else "Verify +91",
                        icon = Icons.Rounded.PhoneAndroid,
                        onClick = { showPhoneVerifyDialog = true }
                    )
                }
            }
        }

        // Quick Actions
        AurionGlassCard(modifier = Modifier.fillMaxWidth()) {
            AurionOutlinedActionButton(
                text = "Language: ${lang.englishName} (${lang.nativeName})",
                icon = Icons.Rounded.Translate,
                onClick = onOpenLanguagePicker,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            AurionOutlinedActionButton(
                text = "My Educational Certificates",
                icon = Icons.Rounded.Verified,
                accentColor = CyberEmerald,
                onClick = onOpenCertificates,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            AurionOutlinedActionButton(
                text = if (isSyncing) "Syncing with Cloud..." else "Safe Cloud Sync Now",
                icon = Icons.Rounded.CloudSync,
                enabled = !isSyncing,
                onClick = { viewModel.triggerCloudSync() },
                modifier = Modifier.fillMaxWidth()
            )
            if (syncMessage != null) {
                Spacer(Modifier.height(6.dp))
                Text(syncMessage.orEmpty(), style = MaterialTheme.typography.bodySmall, color = ElectricBlueBright)
            }
            Spacer(Modifier.height(8.dp))
            AurionOutlinedActionButton(
                text = "App Settings & Data Backup Info",
                icon = Icons.Rounded.Settings,
                onClick = onOpenSettings,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Logout button (does NOT erase Room progress!)
        AurionOutlinedActionButton(
            text = "Secure Logout",
            icon = Icons.AutoMirrored.Rounded.Logout,
            accentColor = CyberCrimson,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("logout_button"),
            onClick = {
                viewModel.voiceEngine.stopSpeaking()
                signOut(credentialManager, scope) {
                    Toast.makeText(context, "Signed out securely. Local progress preserved.", Toast.LENGTH_SHORT).show()
                }
            }
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            MadeInIndiaBadge()
        }
        Spacer(Modifier.height(20.dp))
    }

    if (showEditNameDialog) {
        var nameDraft by remember { mutableStateOf(profile?.displayName ?: "") }
        AlertDialog(
            onDismissRequest = { showEditNameDialog = false },
            title = { Text("Edit Display Name") },
            text = {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it },
                    label = { Text("Learner Name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.updateDisplayName(nameDraft)
                    showEditNameDialog = false
                }) { Text("Save", color = ElectricBlueBright) }
            },
            dismissButton = {
                TextButton(onClick = { showEditNameDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showPhoneVerifyDialog) {
        IndianPhoneLinkDialog(
            onDismiss = { showPhoneVerifyDialog = false },
            onVerified = { formatted ->
                viewModel.markPhoneVerified(formatted)
                showPhoneVerifyDialog = false
                Toast.makeText(context, "Indian mobile $formatted verified!", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

@Composable
private fun IndianPhoneLinkDialog(
    onDismiss: () -> Unit,
    onVerified: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var phoneDigits by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var verificationId by remember { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var busy by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Verify Indian Mobile (+91)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Uses real Firebase Phone Auth SMS OTP. Never generates fake OTPs.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = phoneDigits,
                    onValueChange = { phoneDigits = it.filter { ch -> ch.isDigit() }.take(10) },
                    label = { Text("10-digit Mobile") },
                    prefix = { Text("+91 ", fontWeight = FontWeight.Bold) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                )
                if (verificationId != null) {
                    OutlinedTextField(
                        value = otpCode,
                        onValueChange = { otpCode = it.filter { ch -> ch.isDigit() }.take(6) },
                        label = { Text("6-digit OTP") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                    )
                }
                if (errorMsg != null) {
                    Text(errorMsg.orEmpty(), style = MaterialTheme.typography.bodySmall, color = CyberCrimson)
                }
            }
        },
        confirmButton = {
            if (verificationId == null) {
                TextButton(
                    enabled = !busy && isValidIndianMobile(phoneDigits),
                    onClick = {
                        busy = true
                        errorMsg = null
                        startIndianPhoneOtpVerification(
                            context = context,
                            tenDigits = phoneDigits,
                            resendToken = resendToken,
                            onCodeSent = { vId, tok ->
                                busy = false
                                verificationId = vId
                                resendToken = tok
                            },
                            onInstantVerified = { cred ->
                                scope.launch {
                                    try {
                                        Firebase.auth.currentUser?.updatePhoneNumber(cred)?.await()
                                        busy = false
                                        onVerified("+91$phoneDigits")
                                    } catch (e: Exception) {
                                        busy = false
                                        errorMsg = e.localizedMessage
                                    }
                                }
                            },
                            onVerificationFailed = { msg ->
                                busy = false
                                errorMsg = msg
                            }
                        )
                    }
                ) { Text(if (busy) "Sending..." else "Send OTP", color = ElectricBlueBright) }
            } else {
                TextButton(
                    enabled = !busy && otpCode.length == 6,
                    onClick = {
                        val vId = verificationId ?: return@TextButton
                        busy = true
                        errorMsg = null
                        scope.launch {
                            val res = submitIndianOtpCredential(vId, otpCode)
                            busy = false
                            res.onSuccess { onVerified("+91$phoneDigits") }
                                .onFailure { errorMsg = it.localizedMessage }
                        }
                    }
                ) { Text(if (busy) "Verifying..." else "Verify OTP", color = CyberEmerald) }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun SettingsScreen(
    viewModel: AurionViewModel,
    onBack: () -> Unit,
    onOpenLanguagePicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val lang = IndianLanguages.byCode(settings.selectedLanguageCode)
    val lastSyncLabel = if (settings.lastCloudSyncMs > 0L) {
        SimpleDateFormat("dd MMM, hh:mm a", Locale.ENGLISH).format(Date(settings.lastCloudSyncMs))
    } else "Not synced yet"

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = MetallicSilver)
            }
            Text("AURION Settings", style = MaterialTheme.typography.headlineMedium, color = MetallicSilver)
        }

        AurionGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Language & Voice", style = MaterialTheme.typography.titleSmall, color = ElectricBlueBright)
            Spacer(Modifier.height(8.dp))
            AurionOutlinedActionButton(
                text = "App & AI Language: ${lang.englishName} (${lang.nativeName})",
                icon = Icons.Rounded.Translate,
                onClick = onOpenLanguagePicker,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            SettingToggleRow(
                title = "Auto-Detect Question Language",
                subtitle = "Detect Hindi, Hinglish & regional scripts automatically",
                checked = settings.autoDetectLanguage,
                onCheckedChange = { viewModel.setAutoDetectLanguage(it) }
            )
            SettingToggleRow(
                title = "Auto-Speak AI Answers",
                subtitle = "Read AI Mentor replies aloud automatically",
                checked = settings.autoSpeakAi,
                onCheckedChange = { viewModel.setAutoSpeakAi(it) }
            )
            SettingToggleRow(
                title = "Video Captions / Subtitles",
                subtitle = "Show synchronized captions during Video Theory",
                checked = settings.captionsEnabled,
                onCheckedChange = { viewModel.setCaptionsEnabled(it) }
            )
            Text("Speech Speed: ${String.format(Locale.US, "%.2fx", settings.speechRate)}", style = MaterialTheme.typography.bodySmall, color = MetallicSilver)
            Slider(
                value = settings.speechRate,
                onValueChange = { viewModel.setSpeechRate(it) },
                valueRange = 0.6f..1.5f
            )
        }

        AurionGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Appearance", style = MaterialTheme.typography.titleSmall, color = ElectricBlueBright)
            SettingToggleRow(
                title = "Luxury Dark Mode",
                subtitle = "Deep black & electric blue theme (Recommended)",
                checked = settings.darkThemeEnabled,
                onCheckedChange = { viewModel.setDarkThemeEnabled(it) }
            )
        }

        AurionGlassCard(modifier = Modifier.fillMaxWidth(), accentColor = CyberAmber) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Info, contentDescription = null, tint = CyberAmber)
                Text("Data Management & Backup Limits", style = MaterialTheme.typography.titleSmall, color = CyberAmber)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.local_backup_notice),
                style = MaterialTheme.typography.bodySmall,
                color = MetallicSilver
            )
            Spacer(Modifier.height(4.dp))
            Text("Last Cloud Sync: $lastSyncLabel", style = MaterialTheme.typography.labelMedium, color = ElectricBlueBright)
        }

        AurionGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("About AURION", style = MaterialTheme.typography.titleSmall, color = MetallicSilver)
            Text("AURION v1.0.0 • MADE IN INDIA 🇮🇳", style = MaterialTheme.typography.bodySmall, color = ElectricBlueBright)
            Text("LEARN. DEFEND. PROTECT.", style = MaterialTheme.typography.labelSmall, color = MetallicSilverDim)
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = MetallicSilver)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MetallicSilverDim)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun LanguageSelectorScreen(
    viewModel: AurionViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var search by remember { mutableStateOf("") }
    val filtered = remember(search) {
        IndianLanguages.all.filter {
            search.isBlank() ||
                it.englishName.contains(search, ignoreCase = true) ||
                it.nativeName.contains(search, ignoreCase = true)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = MetallicSilver)
            }
            Column {
                Text("Select Language", style = MaterialTheme.typography.headlineMedium, color = MetallicSilver)
                Text("English + All 22 Scheduled Indian Languages", style = MaterialTheme.typography.bodySmall, color = MetallicSilverDim)
            }
        }

        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            label = { Text("Search language...") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 155.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(filtered, key = { it.code }) { lang ->
                val selected = settings.selectedLanguageCode == lang.code
                val ttsSupported = remember(lang.code) {
                    viewModel.voiceEngine.isLanguageSpeechSupported(lang.code)
                }
                AurionGlassCard(
                    accentColor = if (selected) ElectricBlueBright else MaterialTheme.colorScheme.outline,
                    onClick = {
                        viewModel.setLanguage(lang.code)
                        onBack()
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(lang.nativeName, style = MaterialTheme.typography.titleMedium, color = MetallicSilver)
                        if (selected) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = ElectricBlueBright, modifier = Modifier.size(18.dp))
                        }
                    }
                    Text(lang.englishName, style = MaterialTheme.typography.bodySmall, color = MetallicSilverDim)
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(
                            imageVector = if (ttsSupported) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = null,
                            tint = if (ttsSupported) CyberEmerald else CyberAmber,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (ttsSupported) "Text & Voice" else "Text Only (No Device Voice)",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (ttsSupported) CyberEmerald else CyberAmber
                        )
                    }
                }
            }
        }
    }
}
