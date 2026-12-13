package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import java.util.Locale
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.curriculum.AurionCurriculum
import com.example.ui.AiGenerationState
import com.example.ui.AurionViewModel
import com.example.ui.components.AurionGlassCard
import com.example.ui.components.AurionOutlinedActionButton
import com.example.ui.components.AurionPrimaryButton
import com.example.ui.components.MistakeCorrectionCard
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.MetallicSilver
import com.example.ui.theme.MetallicSilverDim
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun Tutor4DScreen(
    viewModel: AurionViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val tutorAiState by viewModel.tutorAiState.collectAsStateWithLifecycle()
    val mistakeState by viewModel.mistakeCheckState.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()

    val subjects = AurionCurriculum.tutorSubjects
    var selectedSubjectIndex by remember { mutableIntStateOf(0) }
    var stepIndex by remember { mutableIntStateOf(0) }
    var questionInput by remember { mutableStateOf("") }
    var checkAnswerInput by remember { mutableStateOf("") }

    var yawDegrees by remember { mutableFloatStateOf(20f) }
    var pitchDegrees by remember { mutableFloatStateOf(15f) }

    val subject = subjects[selectedSubjectIndex]
    val step = subject.steps[stepIndex.coerceIn(0, subject.steps.lastIndex)]
    val isBookmarked = bookmarks.any { it.itemId == subject.id && it.itemType == "TUTOR" }

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.voiceEngine.startVoiceRecognition(
                languageCode = settings.selectedLanguageCode,
                onResult = { spoken ->
                    viewModel.askTutor(subject.title, step.title, spoken, speakOutLoud = true)
                },
                onError = { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("4D AI Tutors", style = MaterialTheme.typography.headlineMedium, color = MetallicSilver)
                Text(
                    "Interactive 3D holographic cyber stage + spoken mentor",
                    style = MaterialTheme.typography.bodySmall,
                    color = MetallicSilverDim
                )
            }
            IconButton(
                onClick = {
                    viewModel.toggleBookmark(subject.id, "TUTOR", "4D Tutor: ${subject.title}", subject.subtitle)
                }
            ) {
                Icon(
                    imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = "Bookmark Subject",
                    tint = ElectricBlueBright
                )
            }
        }

        // 8 Subject Selector Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            subjects.forEachIndexed { index, item ->
                FilterChip(
                    selected = index == selectedSubjectIndex,
                    onClick = {
                        selectedSubjectIndex = index
                        stepIndex = 0
                        viewModel.resetMistakeCheck()
                    },
                    label = { Text(item.title) }
                )
            }
        }

        // Interactive 3D-Perspective Holographic Stage (Drag to orbit)
        AurionGlassCard(
            modifier = Modifier.fillMaxWidth(),
            accentColor = ElectricBlueBright
        ) {
            Text(
                text = "${subject.title} • ${step.title}",
                style = MaterialTheme.typography.titleSmall,
                color = ElectricBlueBright
            )
            Text(
                text = "Drag stage to rotate 3D topology",
                style = MaterialTheme.typography.bodySmall,
                color = MetallicSilverDim
            )

            Spacer(modifier = Modifier.height(10.dp))

            Holographic4DStage(
                nodes = step.diagramNodes,
                yawDegrees = yawDegrees,
                pitchDegrees = pitchDegrees,
                onDrag = { dx, dy ->
                    yawDegrees = (yawDegrees + dx * 0.45f) % 360f
                    pitchDegrees = (pitchDegrees + dy * 0.35f).coerceIn(-60f, 60f)
                }
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = step.explanation,
                style = MaterialTheme.typography.bodyMedium,
                color = MetallicSilver
            )

            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CyberEmerald.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, CyberEmerald.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Key Takeaway: ${step.keyTakeaway}",
                    style = MaterialTheme.typography.bodySmall,
                    color = CyberEmerald,
                    modifier = Modifier.padding(10.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Step Navigation & Voice Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AurionOutlinedActionButton(
                    text = "Prev",
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    enabled = stepIndex > 0,
                    onClick = { stepIndex = (stepIndex - 1).coerceAtLeast(0) }
                )
                Text(
                    text = "Step ${stepIndex + 1} / ${subject.steps.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MetallicSilver
                )
                AurionPrimaryButton(
                    text = if (stepIndex < subject.steps.lastIndex) "Next" else "Done",
                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                    onClick = {
                        if (stepIndex < subject.steps.lastIndex) {
                            stepIndex++
                        } else {
                            viewModel.completeLessonOrLab(subject.id, "LESSON", 100)
                            Toast.makeText(context, "${subject.title} 4D Lesson Completed!", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }
        }

        // Speech Speed & AI Tutor Action Controls
        AurionGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Speed, contentDescription = null, tint = ElectricBlueBright, modifier = Modifier.size(18.dp))
                    Text("Speech Speed: ${String.format(Locale.US, "%.2fx", settings.speechRate)}", style = MaterialTheme.typography.labelMedium, color = MetallicSilver)
                }
                TextButtonRow(
                    onSpeakStep = { viewModel.speakText("${step.title}. ${step.explanation}. Key takeaway: ${step.keyTakeaway}") },
                    onStopSpeech = { viewModel.voiceEngine.stopSpeaking() }
                )
            }
            Slider(
                value = settings.speechRate,
                onValueChange = { viewModel.setSpeechRate(it) },
                valueRange = 0.6f..1.5f
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AurionOutlinedActionButton(
                    text = "Repeat",
                    icon = Icons.Rounded.Replay,
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.speakText(step.explanation) }
                )
                AurionOutlinedActionButton(
                    text = "Simplify with AI",
                    icon = Icons.Rounded.Lightbulb,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        viewModel.askTutor(
                            subject.title,
                            step.title,
                            "Explain '${step.title}' in ultra-simple beginner words with an everyday Indian analogy."
                        )
                    }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = questionInput,
                    onValueChange = { questionInput = it },
                    label = { Text("Ask 4D Tutor anytime...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                        if (hasMic) {
                            viewModel.voiceEngine.startVoiceRecognition(
                                languageCode = settings.selectedLanguageCode,
                                onResult = { viewModel.askTutor(subject.title, step.title, it, true) },
                                onError = { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
                            )
                        } else {
                            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                ) {
                    Icon(Icons.Rounded.Mic, contentDescription = "Ask with voice", tint = ElectricBlueBright)
                }
                IconButton(
                    onClick = {
                        if (questionInput.isNotBlank()) {
                            val q = questionInput
                            questionInput = ""
                            viewModel.askTutor(subject.title, step.title, q, speakOutLoud = true)
                        }
                    }
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Ask Tutor", tint = ElectricBlueBright)
                }
            }

            when (val ai = tutorAiState) {
                AiGenerationState.Loading -> {
                    Spacer(Modifier.height(8.dp))
                    Text("4D AI Tutor preparing explanation...", style = MaterialTheme.typography.bodySmall, color = ElectricBlueBright)
                }
                is AiGenerationState.Streaming -> {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ElectricBlue.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, ElectricBlueBright.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = ai.text,
                            style = MaterialTheme.typography.bodySmall,
                            color = MetallicSilver,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                is AiGenerationState.Error -> {
                    Spacer(Modifier.height(8.dp))
                    Text(ai.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                AiGenerationState.Idle -> Unit
            }
        }

        // Automatic Mistake Correction Practice Check
        AurionGlassCard(modifier = Modifier.fillMaxWidth(), accentColor = ElectricBlue) {
            Text(
                text = "Concept Check (Auto Mistake Correction)",
                style = MaterialTheme.typography.titleSmall,
                color = ElectricBlueBright
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subject.checkQuestion,
                style = MaterialTheme.typography.bodyMedium,
                color = MetallicSilver,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = checkAnswerInput,
                onValueChange = { checkAnswerInput = it },
                label = { Text("Your answer") },
                minLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tutor_check_answer_input")
            )
            Spacer(modifier = Modifier.height(10.dp))
            AurionPrimaryButton(
                text = "Check & Speak Feedback",
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tutor_check_submit_button"),
                onClick = {
                    viewModel.evaluateStudentMistake(
                        topic = subject.title,
                        question = subject.checkQuestion,
                        expectedConcept = subject.expectedConcept,
                        studentAnswer = checkAnswerInput,
                        itemIdForProgress = subject.id,
                        itemTypeForProgress = "LESSON",
                        speakFeedback = true
                    )
                }
            )
        }

        MistakeCorrectionCard(
            state = mistakeState,
            onSpeak = { viewModel.speakText(it) },
            onRetry = {
                checkAnswerInput = ""
                viewModel.resetMistakeCheck()
            }
        )

        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
private fun TextButtonRow(onSpeakStep: () -> Unit, onStopSpeech: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        IconButton(onClick = onSpeakStep) {
            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Speak Step", tint = ElectricBlueBright)
        }
        IconButton(onClick = onStopSpeech) {
            Icon(Icons.Rounded.Replay, contentDescription = "Stop Voice", tint = MetallicSilverDim)
        }
    }
}

@Composable
private fun Holographic4DStage(
    nodes: List<String>,
    yawDegrees: Float,
    pitchDegrees: Float,
    onDrag: (Float, Float) -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "4dPulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseVal"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(185.dp)
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    onDrag(dragAmount.x, dragAmount.y)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val rx = size.width * 0.36f
            val ry = size.height * 0.28f

            // Orbital cyber rings
            drawOval(
                brush = Brush.sweepGradient(
                    listOf(ElectricBlue.copy(alpha = 0.2f), ElectricBlueBright.copy(alpha = 0.7f), ElectricBlue.copy(alpha = 0.2f))
                ),
                topLeft = Offset(cx - rx, cy - ry),
                size = androidx.compose.ui.geometry.Size(rx * 2f, ry * 2f),
                style = Stroke(width = 2.dp.toPx())
            )

            val yawRad = Math.toRadians(yawDegrees.toDouble())
            val pitchRad = Math.toRadians(pitchDegrees.toDouble())

            val projected = nodes.mapIndexed { index, _ ->
                val angle = (2.0 * Math.PI * index / nodes.size.coerceAtLeast(1)) + yawRad
                val x3d = cos(angle) * rx
                val z3d = sin(angle) * rx
                val y3d = sin(pitchRad) * z3d * 0.45 + (index - nodes.size / 2f) * 8f
                val depthScale = (0.75 + 0.25 * (z3d / rx.coerceAtLeast(1f))).toFloat()
                Triple(Offset(cx + x3d.toFloat(), cy + y3d.toFloat()), depthScale, index)
            }.sortedBy { it.second }

            // Draw connecting edges
            for (i in 0 until projected.size - 1) {
                drawLine(
                    color = ElectricBlueBright.copy(alpha = 0.45f),
                    start = projected[i].first,
                    end = projected[i + 1].first,
                    strokeWidth = 2.dp.toPx()
                )
            }

            // Moving packet pulse along first edge
            if (projected.size >= 2) {
                val p0 = projected.first().first
                val p1 = projected.last().first
                val packet = Offset(
                    p0.x + (p1.x - p0.x) * pulse,
                    p0.y + (p1.y - p0.y) * pulse
                )
                drawCircle(color = CyberEmerald, radius = 5.dp.toPx(), center = packet)
            }

            // Draw 3D projected nodes
            projected.forEach { (pos, depthScale, _) ->
                val radius = (11f * depthScale).dp.toPx()
                drawCircle(
                    color = ElectricBlue.copy(alpha = 0.25f),
                    radius = radius * 1.55f,
                    center = pos
                )
                drawCircle(
                    color = ElectricBlueBright,
                    radius = radius,
                    center = pos
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.85f),
                    radius = radius * 0.45f,
                    center = pos
                )
            }
        }

        // Node labels strip at bottom of stage
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            nodes.forEachIndexed { i, label ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xCC0A101D),
                    border = BorderStroke(1.dp, ElectricBlueBright.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = "${i + 1}. $label",
                        style = MaterialTheme.typography.labelSmall,
                        color = MetallicSilver,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}
