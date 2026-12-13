package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.data.curriculum.AurionCurriculum
import com.example.data.curriculum.VideoTheoryLesson
import com.example.ui.AurionViewModel
import com.example.ui.components.AurionGlassCard
import com.example.ui.components.AurionOutlinedActionButton
import com.example.ui.components.AurionPrimaryButton
import com.example.ui.theme.CyberAmber
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.MetallicSilver
import com.example.ui.theme.MetallicSilverDim
import kotlinx.coroutines.delay

@Composable
fun VideoTheoryScreen(
    viewModel: AurionViewModel,
    initialVideoId: String? = null,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val progressList by viewModel.progressList.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    var selectedCategory by remember { mutableStateOf("All") }
    var activeLesson by remember {
        mutableStateOf(
            initialVideoId?.let { id -> AurionCurriculum.videoLessons.firstOrNull { it.id == id } }
        )
    }

    val categories = listOf("All", "Foundations", "Networking", "Systems", "Governance", "AppSec", "Cryptography", "Defense", "DFIR")

    if (activeLesson == null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onBack != null) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = MetallicSilver)
                    }
                }
                Column {
                    Text("Video Theory", style = MaterialTheme.typography.headlineMedium, color = MetallicSilver)
                    Text("14 cyber modules • Offline transcripts & AI Tutor", style = MaterialTheme.typography.bodySmall, color = MetallicSilverDim)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val filtered = AurionCurriculum.videoLessons.filter {
                selectedCategory == "All" || it.category == selectedCategory
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                filtered.forEach { lesson ->
                    val progress = progressList.firstOrNull { it.itemId == lesson.id && it.itemType == "VIDEO" }
                    val isBookmarked = bookmarks.any { it.itemId == lesson.id && it.itemType == "VIDEO" }
                    AurionGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            viewModel.clearVideoAiState()
                            activeLesson = lesson
                        },
                        accentColor = if (progress?.completed == true) CyberEmerald else ElectricBlue
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${lesson.category} • ${lesson.durationLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricBlueBright
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = lesson.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MetallicSilver
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = lesson.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MetallicSilverDim,
                                    maxLines = 2
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                if (progress?.completed == true) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Completed", tint = CyberEmerald)
                                } else {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Play Video", tint = ElectricBlueBright)
                                }
                                if (isBookmarked) {
                                    Icon(Icons.Rounded.Bookmark, contentDescription = "Bookmarked", tint = CyberAmber, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    } else {
        VideoPlayerDetailView(
            lesson = activeLesson!!,
            savedPositionMs = progressList.firstOrNull { it.itemId == activeLesson!!.id && it.itemType == "VIDEO" }?.lastPositionMs ?: 0L,
            isBookmarked = bookmarks.any { it.itemId == activeLesson!!.id && it.itemType == "VIDEO" },
            captionsEnabled = settings.captionsEnabled,
            qualityLabel = settings.preferredVideoQuality,
            viewModel = viewModel,
            onBack = {
                viewModel.clearVideoAiState()
                activeLesson = null
            }
        )
    }
}

@Composable
private fun VideoPlayerDetailView(
    lesson: VideoTheoryLesson,
    savedPositionMs: Long,
    isBookmarked: Boolean,
    captionsEnabled: Boolean,
    qualityLabel: String,
    viewModel: AurionViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val studyPack by viewModel.videoStudyPack.collectAsStateWithLifecycle()
    val videoAiBusy by viewModel.videoAiBusy.collectAsStateWithLifecycle()
    val videoAiAnswer by viewModel.videoAiAnswer.collectAsStateWithLifecycle()

    var isFullscreen by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableStateOf(1.0f) }
    var showSpeedMenu by remember { mutableStateOf(false) }
    var showQualityMenu by remember { mutableStateOf(false) }
    var currentPositionMs by remember { mutableLongStateOf(savedPositionMs) }
    var isPlaying by remember { mutableStateOf(false) }
    var playerErrorText by remember { mutableStateOf<String?>(null) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var aiQuestion by remember { mutableStateOf("") }
    var selectedOfflineQuizOption by remember { mutableIntStateOf(-1) }
    var quizFeedback by remember { mutableStateOf<String?>(null) }

    val exoPlayer = remember(lesson.id) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(lesson.streamUrl))
            prepare()
            if (savedPositionMs > 0L) seekTo(savedPositionMs)
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlayerError(error: PlaybackException) {
                playerErrorText = "Streaming offline or unavailable (${error.errorCodeName}). Offline transcript, chapters & AI study tools remain active below."
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            val pos = exoPlayer.currentPosition
            val dur = exoPlayer.duration
            val completed = dur > 0 && pos >= (dur * 0.85)
            viewModel.saveVideoPosition(lesson.id, pos, completed)
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    LaunchedEffect(exoPlayer, isPlaying) {
        while (true) {
            currentPositionMs = exoPlayer.currentPosition
            if (isPlaying) {
                val dur = exoPlayer.duration
                val completed = dur > 0 && currentPositionMs >= (dur * 0.85)
                viewModel.saveVideoPosition(lesson.id, currentPositionMs, completed)
            }
            delay(1500L)
        }
    }

    val activeCaption = remember(currentPositionMs, captionsEnabled, lesson.id) {
        if (!captionsEnabled) null
        else lesson.captions.firstOrNull { currentPositionMs in it.startMs..it.endMs }?.text
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = if (isFullscreen) 4.dp else 16.dp)
    ) {
        if (!isFullscreen) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = MetallicSilver)
                    }
                    Text(lesson.title, style = MaterialTheme.typography.titleMedium, color = MetallicSilver, maxLines = 1)
                }
                IconButton(
                    onClick = { viewModel.toggleBookmark(lesson.id, "VIDEO", lesson.title, lesson.category) }
                ) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = "Bookmark Video",
                        tint = ElectricBlueBright
                    )
                }
            }
        }

        // Video Player Container
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.Black,
            border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(if (isFullscreen) 16f / 10f else 16f / 9f)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = exoPlayer
                            useController = true
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
                if (activeCaption != null) {
                    Surface(
                        color = Color(0xB8000000),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 38.dp, start = 12.dp, end = 12.dp)
                    ) {
                        Text(
                            text = activeCaption,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        if (playerErrorText != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CyberAmber.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, CyberAmber.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = playerErrorText.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MetallicSilver,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        // Player Controls Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
            }) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = "Play or Pause",
                    tint = ElectricBlueBright
                )
            }
            IconButton(onClick = {
                exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L))
            }) {
                Icon(Icons.Rounded.Replay10, contentDescription = "Replay 10s", tint = MetallicSilver)
            }
            Box {
                TextButton(onClick = { showSpeedMenu = true }) {
                    Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(16.dp), tint = ElectricBlueBright)
                    Spacer(Modifier.width(4.dp))
                    Text("${playbackSpeed}x", color = MetallicSilver)
                }
                DropdownMenu(expanded = showSpeedMenu, onDismissRequest = { showSpeedMenu = false }) {
                    listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                        DropdownMenuItem(
                            text = { Text("${spd}x") },
                            onClick = {
                                playbackSpeed = spd
                                exoPlayer.setPlaybackSpeed(spd)
                                showSpeedMenu = false
                            }
                        )
                    }
                }
            }
            IconButton(onClick = { viewModel.setCaptionsEnabled(!captionsEnabled) }) {
                Icon(
                    Icons.Rounded.ClosedCaption,
                    contentDescription = "Toggle Captions",
                    tint = if (captionsEnabled) ElectricBlueBright else MetallicSilverDim
                )
            }
            Box {
                TextButton(onClick = { showQualityMenu = true }) {
                    Icon(Icons.Rounded.HighQuality, contentDescription = null, modifier = Modifier.size(16.dp), tint = MetallicSilverDim)
                    Spacer(Modifier.width(4.dp))
                    Text(qualityLabel, color = MetallicSilverDim, style = MaterialTheme.typography.labelMedium)
                }
                DropdownMenu(expanded = showQualityMenu, onDismissRequest = { showQualityMenu = false }) {
                    listOf("Auto (HD)", "720p", "480p", "Data Saver").forEach { q ->
                        DropdownMenuItem(
                            text = { Text(q) },
                            onClick = {
                                viewModel.setVideoQuality(q)
                                showQualityMenu = false
                            }
                        )
                    }
                }
            }
            IconButton(onClick = { isFullscreen = !isFullscreen }) {
                Icon(
                    imageVector = if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                    contentDescription = "Fullscreen",
                    tint = MetallicSilver
                )
            }
        }

        // Pause & Ask AI Tutor
        AurionGlassCard(modifier = Modifier.fillMaxWidth(), accentColor = ElectricBlue) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.SmartToy, contentDescription = null, tint = ElectricBlueBright)
                Text("Pause & Ask AI Tutor", style = MaterialTheme.typography.titleSmall, color = MetallicSilver)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = aiQuestion,
                    onValueChange = { aiQuestion = it },
                    label = { Text("Ask about this video lesson...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        exoPlayer.pause()
                        val q = aiQuestion
                        aiQuestion = ""
                        viewModel.askAiAboutVideo(lesson.title, lesson.transcript, q)
                    }
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Ask AI", tint = ElectricBlueBright)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            AurionOutlinedActionButton(
                text = if (videoAiBusy) "Generating Study Pack..." else "Generate AI Summary, Examples & Quiz",
                icon = Icons.Rounded.AutoAwesome,
                enabled = !videoAiBusy,
                onClick = { viewModel.generateStudyPackForVideo(lesson.id) },
                modifier = Modifier.fillMaxWidth()
            )

            if (videoAiBusy && videoAiAnswer.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = ElectricBlueBright, strokeWidth = 2.dp)
            }
            if (!videoAiAnswer.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(videoAiAnswer.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MetallicSilver)
            }
            if (studyPack != null) {
                Spacer(Modifier.height(10.dp))
                Text("AI Summary", style = MaterialTheme.typography.labelLarge, color = ElectricBlueBright)
                Text(studyPack!!.summary, style = MaterialTheme.typography.bodySmall, color = MetallicSilver)
                Spacer(Modifier.height(6.dp))
                studyPack!!.keyPoints.forEach { pt ->
                    Text("• $pt", style = MaterialTheme.typography.bodySmall, color = MetallicSilverDim)
                }
                Spacer(Modifier.height(6.dp))
                Text("Real-World Example: ${studyPack!!.realWorldExample}", style = MaterialTheme.typography.bodySmall, color = CyberEmerald)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Chapters, Transcript & Revision Quiz Tabs
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Chapters") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Transcript") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Quiz") })
        }

        Spacer(modifier = Modifier.height(10.dp))

        when (selectedTab) {
            0 -> {
                lesson.chapters.forEach { ch ->
                    AurionGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        onClick = {
                            exoPlayer.seekTo(ch.timestampMs)
                            exoPlayer.play()
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(ch.title, style = MaterialTheme.typography.bodyMedium, color = MetallicSilver)
                            Text(ch.durationLabel, style = MaterialTheme.typography.labelMedium, color = ElectricBlueBright)
                        }
                    }
                }
            }
            1 -> {
                AurionGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(lesson.summary, style = MaterialTheme.typography.titleSmall, color = ElectricBlueBright)
                    Spacer(Modifier.height(8.dp))
                    Text(lesson.transcript, style = MaterialTheme.typography.bodyMedium, color = MetallicSilver)
                }
            }
            2 -> {
                val q = studyPack?.quiz?.firstOrNull()?.let {
                    com.example.data.curriculum.OfflineQuizItem(it.question, it.options, it.correctIndex, it.explanation)
                } ?: lesson.offlineQuiz.first()

                AurionGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(q.question, style = MaterialTheme.typography.titleSmall, color = MetallicSilver)
                    Spacer(Modifier.height(8.dp))
                    q.options.forEachIndexed { idx, opt ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedOfflineQuizOption = idx }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedOfflineQuizOption == idx,
                                onClick = { selectedOfflineQuizOption = idx }
                            )
                            Text(opt, style = MaterialTheme.typography.bodyMedium, color = MetallicSilver)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    AurionPrimaryButton(
                        text = "Submit Quiz Answer",
                        enabled = selectedOfflineQuizOption >= 0,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            val correct = selectedOfflineQuizOption == q.correctIndex
                            quizFeedback = if (correct) {
                                viewModel.completeLessonOrLab(lesson.id, "VIDEO", 100)
                                "Correct! ${q.explanation}"
                            } else {
                                "Incorrect. Correct answer: '${q.options[q.correctIndex]}'. ${q.explanation}"
                            }
                            viewModel.speakText(quizFeedback.orEmpty())
                        }
                    )
                    if (quizFeedback != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = quizFeedback.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (quizFeedback!!.startsWith("Correct")) CyberEmerald else CyberAmber
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}
