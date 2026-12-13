package com.example.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ai.AiConnectionStatus
import com.example.data.curriculum.AurionCurriculum
import com.example.labs.CyberLabCatalog
import com.example.ui.AurionViewModel
import com.example.ui.components.AurionGlassCard
import com.example.ui.components.ConnectionStatusBadge
import com.example.ui.components.MadeInIndiaBadge
import com.example.ui.theme.CyberAmber
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.MetallicSilver
import com.example.ui.theme.MetallicSilverDim

@Composable
fun DashboardScreen(
    viewModel: AurionViewModel,
    onOpenAiChat: () -> Unit,
    onOpen4DTutors: () -> Unit,
    onOpenVideoTheory: () -> Unit,
    onOpenPracticalLabs: () -> Unit,
    onOpenLanguagePicker: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val progressList by viewModel.progressList.collectAsStateWithLifecycle()
    val aiStatus by viewModel.aiStatus.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()

    val totalItems = AurionCurriculum.tutorSubjects.size + AurionCurriculum.videoLessons.size + CyberLabCatalog.allLabs.size
    val completedCount = progressList.count { it.completed }
    val masteryPercent = if (totalItems > 0) ((completedCount * 100) / totalItems).coerceIn(0, 100) else 0
    val isOnline = aiStatus != AiConnectionStatus.OFFLINE

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Spacer(modifier = Modifier.height(6.dp))

        // Top Brand + User Greeting Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.aurion_shield_icon),
                    contentDescription = "AURION Shield",
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
                Column {
                    Text(
                        text = "Hello, ${profile?.displayName?.substringBefore(" ") ?: "Learner"}",
                        style = MaterialTheme.typography.titleLarge,
                        color = MetallicSilver
                    )
                    Text(
                        text = "AURION • LEARN. DEFEND. PROTECT.",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricBlueBright
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                ConnectionStatusBadge(isOnline = isOnline, isSyncing = isSyncing)
                IconButton(onClick = onOpenLanguagePicker) {
                    Icon(Icons.Rounded.Translate, contentDescription = "Language", tint = ElectricBlueBright)
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = MetallicSilver)
                }
            }
        }

        // Overall Mastery Card
        AurionGlassCard(
            modifier = Modifier.fillMaxWidth(),
            accentColor = ElectricBlueBright
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Your Learning Progress", style = MaterialTheme.typography.labelMedium, color = MetallicSilverDim)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "$masteryPercent%",
                        style = MaterialTheme.typography.displayLarge,
                        color = MetallicSilver
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ElectricBlue.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, ElectricBlueBright.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "${profile?.xpPoints ?: 25} XP",
                            style = MaterialTheme.typography.labelLarge,
                            color = ElectricBlueBright,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "$completedCount / $totalItems modules",
                        style = MaterialTheme.typography.bodySmall,
                        color = MetallicSilverDim
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { masteryPercent / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = ElectricBlueBright,
                trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
            )
        }

        // 2x2 Primary Navigation Grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DashboardFeatureTile(
                title = "AI Chat",
                subtitle = "Ask Anything",
                icon = Icons.Rounded.SmartToy,
                accent = ElectricBlueBright,
                modifier = Modifier
                    .weight(1f)
                    .testTag("tile_ai_chat"),
                onClick = onOpenAiChat
            )
            DashboardFeatureTile(
                title = "4D Tutors",
                subtitle = "Interactive 3D",
                icon = Icons.Rounded.ViewInAr,
                accent = CyberEmerald,
                modifier = Modifier
                    .weight(1f)
                    .testTag("tile_4d_tutors"),
                onClick = onOpen4DTutors
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DashboardFeatureTile(
                title = "Video Theory",
                subtitle = "Watch & Learn",
                icon = Icons.Rounded.PlayCircle,
                accent = ElectricBlue,
                modifier = Modifier
                    .weight(1f)
                    .testTag("tile_video_theory"),
                onClick = onOpenVideoTheory
            )
            DashboardFeatureTile(
                title = "Practical Labs",
                subtitle = "14 Sandboxes",
                icon = Icons.Rounded.Science,
                accent = CyberAmber,
                modifier = Modifier
                    .weight(1f)
                    .testTag("tile_practical_labs"),
                onClick = onOpenPracticalLabs
            )
        }

        // Streak & Cyber Tip Card
        AurionGlassCard(
            modifier = Modifier.fillMaxWidth(),
            accentColor = CyberAmber
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = CyberAmber, modifier = Modifier.size(32.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "You're on a ${profile?.streakDays ?: 1} Day Streak!",
                        style = MaterialTheme.typography.titleMedium,
                        color = MetallicSilver,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Offline simulators, notes & quizzes remain ready even without internet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MetallicSilverDim
                    )
                }
            }
        }

        // Daily Defensive Tip
        AurionGlassCard(modifier = Modifier.fillMaxWidth(), accentColor = CyberEmerald) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = CyberEmerald, modifier = Modifier.size(20.dp))
                Text("Daily Defensive Principle", style = MaterialTheme.typography.titleSmall, color = CyberEmerald)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Least Privilege + Parameterized Queries + MFA/Passkeys eliminate over 80% of common application breaches.",
                style = MaterialTheme.typography.bodySmall,
                color = MetallicSilver
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            MadeInIndiaBadge()
        }
    }
}

@Composable
private fun DashboardFeatureTile(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    AurionGlassCard(
        modifier = modifier,
        accentColor = accent,
        onClick = onClick
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = accent.copy(alpha = 0.16f),
            modifier = Modifier.size(42.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.padding(9.dp)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(text = title, style = MaterialTheme.typography.titleMedium, color = MetallicSilver)
        Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MetallicSilverDim)
    }
}
