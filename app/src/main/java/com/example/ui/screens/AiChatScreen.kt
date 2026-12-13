package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.AiConnectionStatus
import com.example.ai.IndianLanguages
import com.example.ai.SpeechPlaybackState
import com.example.data.local.ChatMessageEntity
import com.example.ui.AiGenerationState
import com.example.ui.AurionViewModel
import com.example.ui.components.AurionGlassCard
import com.example.ui.theme.CyberAmber
import com.example.ui.theme.CyberCrimson
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.MetallicSilver
import com.example.ui.theme.MetallicSilverDim

@Composable
fun AiChatScreen(
    viewModel: AurionViewModel,
    onOpenLanguagePicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val messages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val aiState by viewModel.chatAiState.collectAsStateWithLifecycle()
    val aiStatus by viewModel.aiStatus.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val sessionIds by viewModel.chatSessionIds.collectAsStateWithLifecycle()

    var inputText by remember { mutableStateOf("") }
    var showHistoryMenu by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.voiceEngine.startVoiceRecognition(
                languageCode = settings.selectedLanguageCode,
                onResult = { spoken ->
                    inputText = spoken
                    viewModel.sendChatMessage(spoken)
                    inputText = ""
                },
                onError = { err ->
                    Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                }
            )
        } else {
            Toast.makeText(
                context,
                "Microphone access denied. You can still type questions anytime.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    LaunchedEffect(messages.size, aiState) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    val currentLang = IndianLanguages.byCode(settings.selectedLanguageCode)

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        // Header bar with AI Brain Status, History, New Chat, Clear
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "AURION AI Mentor",
                    style = MaterialTheme.typography.titleLarge,
                    color = MetallicSilver
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val statusColor = when (aiStatus) {
                        AiConnectionStatus.READY -> CyberEmerald
                        AiConnectionStatus.THINKING -> ElectricBlueBright
                        AiConnectionStatus.OFFLINE -> CyberAmber
                        AiConnectionStatus.RATE_LIMITED -> CyberAmber
                        AiConnectionStatus.PROVIDER_ERROR -> CyberCrimson
                    }
                    Text(
                        text = aiStatus.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = statusColor
                    )
                    Text(
                        text = "• ${currentLang.nativeName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricBlueBright
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onOpenLanguagePicker) {
                    Icon(
                        imageVector = Icons.Rounded.Translate,
                        contentDescription = "Select Language",
                        tint = ElectricBlueBright
                    )
                }
                Box {
                    IconButton(onClick = { showHistoryMenu = true }) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = "Conversation History",
                            tint = MetallicSilver
                        )
                    }
                    DropdownMenu(
                        expanded = showHistoryMenu,
                        onDismissRequest = { showHistoryMenu = false }
                    ) {
                        sessionIds.ifEmpty { listOf("default_session") }.forEachIndexed { idx, sid ->
                            DropdownMenuItem(
                                text = { Text("Session #${idx + 1}") },
                                onClick = {
                                    viewModel.selectChatSession(sid)
                                    showHistoryMenu = false
                                }
                            )
                        }
                    }
                }
                IconButton(
                    onClick = { viewModel.startNewChatSession() },
                    modifier = Modifier.testTag("new_chat_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddComment,
                        contentDescription = "New Chat",
                        tint = ElectricBlueBright
                    )
                }
                IconButton(
                    onClick = { viewModel.clearCurrentChat() },
                    modifier = Modifier.testTag("clear_chat_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteSweep,
                        contentDescription = "Clear Chat",
                        tint = MetallicSilverDim
                    )
                }
            }
        }

        // Speech transport bar when active
        if (voiceState.playbackState != SpeechPlaybackState.IDLE || voiceState.isListening) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                shape = RoundedCornerShape(12.dp),
                color = ElectricBlue.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, ElectricBlueBright.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = ElectricBlueBright
                        )
                        Text(
                            text = voiceState.statusNotice
                                ?: if (voiceState.playbackState == SpeechPlaybackState.PAUSED) "Speech Paused"
                                else "Speaking Answer...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MetallicSilver
                        )
                    }
                    Row {
                        if (voiceState.playbackState == SpeechPlaybackState.SPEAKING) {
                            IconButton(onClick = { viewModel.voiceEngine.pause() }) {
                                Icon(Icons.Rounded.Pause, contentDescription = "Pause Speech", tint = MetallicSilver)
                            }
                        } else if (voiceState.playbackState == SpeechPlaybackState.PAUSED) {
                            IconButton(onClick = { viewModel.voiceEngine.resume() }) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Resume Speech", tint = CyberEmerald)
                            }
                        }
                        IconButton(onClick = {
                            viewModel.voiceEngine.stopSpeaking()
                            viewModel.voiceEngine.stopListening()
                        }) {
                            Icon(Icons.Rounded.Stop, contentDescription = "Stop Speech", tint = CyberCrimson)
                        }
                    }
                }
            }
        }

        // Chat message stream
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty() && aiState is AiGenerationState.Idle) {
                item {
                    AurionGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        accentColor = ElectricBlue
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SmartToy,
                                contentDescription = null,
                                tint = ElectricBlueBright,
                                modifier = Modifier.size(28.dp)
                            )
                            Column {
                                Text(
                                    text = "Namaste! I am AURION AI Mentor",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MetallicSilver
                                )
                                Text(
                                    text = "Ask cybersecurity questions via text or voice in English, Hindi, Hinglish, or any of the 22 Indian languages.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MetallicSilverDim
                                )
                            }
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                ChatBubbleItem(
                    message = msg,
                    onCopy = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("AURION Answer", msg.text))
                        Toast.makeText(context, "Answer copied", Toast.LENGTH_SHORT).show()
                    },
                    onReadAloud = { viewModel.speakText(msg.text) },
                    onTranslate = {
                        viewModel.translateTextInApp(msg.text, settings.selectedLanguageCode) { translated ->
                            viewModel.sendChatMessage("Show this explanation clearly in ${currentLang.englishName}: $translated")
                        }
                    }
                )
            }

            when (val currentAi = aiState) {
                AiGenerationState.Loading -> {
                    item {
                        AurionGlassCard(modifier = Modifier.fillMaxWidth(0.85f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = ElectricBlueBright,
                                    strokeWidth = 2.dp
                                )
                                Text("AURION is thinking...", style = MaterialTheme.typography.bodySmall, color = MetallicSilverDim)
                            }
                        }
                    }
                }
                is AiGenerationState.Streaming -> {
                    item {
                        AurionGlassCard(
                            modifier = Modifier.fillMaxWidth(0.92f),
                            accentColor = ElectricBlueBright
                        ) {
                            Text(
                                text = currentAi.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MetallicSilver
                            )
                        }
                    }
                }
                is AiGenerationState.Error -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CyberCrimson.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, CyberCrimson.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = currentAi.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MetallicSilver,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { viewModel.retryLastChatMessage() }) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Retry", color = ElectricBlueBright)
                                }
                            }
                        }
                    }
                }
                AiGenerationState.Idle -> Unit
            }
        }

        // Follow-up quick prompt chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "Explain more" to "Explain the previous cybersecurity concept in deeper detail.",
                "Give example" to "Give a real-world defensive example of this concept.",
                "In simple words" to "Explain that in very simple beginner-friendly words.",
                "What is a firewall?" to "What is a firewall and how does it protect a network?"
            ).forEach { (label, prompt) ->
                AssistChip(
                    onClick = { viewModel.sendChatMessage(prompt) },
                    label = { Text(label, style = MaterialTheme.typography.labelMedium) }
                )
            }
        }

        // Input Composer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text("Ask AURION anything...") },
                maxLines = 3,
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_input_field"),
                shape = RoundedCornerShape(16.dp)
            )

            Surface(
                shape = CircleShape,
                color = if (voiceState.isListening) CyberCrimson.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, ElectricBlueBright.copy(alpha = 0.5f))
            ) {
                IconButton(
                    onClick = {
                        val hasMic = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasMic) {
                            viewModel.voiceEngine.startVoiceRecognition(
                                languageCode = settings.selectedLanguageCode,
                                onResult = { spoken ->
                                    viewModel.sendChatMessage(spoken)
                                },
                                onError = { err ->
                                    Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                }
                            )
                        } else {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = "Voice Question",
                        tint = if (voiceState.isListening) CyberCrimson else ElectricBlueBright
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = ElectricBlue
            ) {
                IconButton(
                    onClick = {
                        if (inputText.isNotBlank()) {
                            val msg = inputText
                            inputText = ""
                            viewModel.sendChatMessage(msg)
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("send_chat_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send Question",
                        tint = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatBubbleItem(
    message: ChatMessageEntity,
    onCopy: () -> Unit,
    onReadAloud: () -> Unit,
    onTranslate: () -> Unit
) {
    val isUser = message.role == "user"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 330.dp),
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isUser) 16.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 16.dp
            ),
            color = if (isUser) ElectricBlue.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(
                1.dp,
                if (isUser) ElectricBlueBright.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline
            )
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MetallicSilver
                )
                if (!isUser) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onReadAloud, modifier = Modifier.size(34.dp)) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Read Aloud",
                                tint = ElectricBlueBright,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = onCopy, modifier = Modifier.size(34.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy Answer",
                                tint = MetallicSilverDim,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        IconButton(onClick = onTranslate, modifier = Modifier.size(34.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Translate,
                                contentDescription = "Translate Answer",
                                tint = MetallicSilverDim,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
