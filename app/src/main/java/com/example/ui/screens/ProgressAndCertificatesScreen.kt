package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.CertificateEntity
import com.example.ui.AurionViewModel
import com.example.ui.components.AurionGlassCard
import com.example.ui.components.AurionOutlinedActionButton
import com.example.ui.components.MadeInIndiaBadge
import com.example.ui.theme.CyberAmber
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.CyberGold
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.MetallicSilver
import com.example.ui.theme.MetallicSilverDim

@Composable
fun ProgressAndCertificatesScreen(
    viewModel: AurionViewModel,
    initialTab: Int = 0,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val progressList by viewModel.progressList.collectAsStateWithLifecycle()
    val achievements by viewModel.achievements.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val mistakes by viewModel.mistakes.collectAsStateWithLifecycle()
    val certificates by viewModel.certificates.collectAsStateWithLifecycle()

    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    val tabs = listOf("Overview", "Achievements", "Bookmarks", "Mistakes", "Certificates")

    val lessonsDone = progressList.count { it.itemType == "LESSON" && it.completed }
    val videosDone = progressList.count { it.itemType == "VIDEO" && it.completed }
    val labsDone = progressList.count { it.itemType == "LAB" && it.completed }
    val avgQuiz = progressList.filter { it.quizScorePercent > 0 }
        .map { it.quizScorePercent }
        .average()
        .let { if (it.isNaN()) 0 else it.toInt() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        Text("My Progress", style = MaterialTheme.typography.headlineMedium, color = MetallicSilver)
        Text("Track lessons, videos, labs, mistakes & certificates", style = MaterialTheme.typography.bodySmall, color = MetallicSilverDim)

        Spacer(modifier = Modifier.height(10.dp))

        ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 0.dp) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(label) }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    // Overview Metrics
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatMiniCard("Lessons", "$lessonsDone", ElectricBlueBright, Modifier.weight(1f))
                        StatMiniCard("Videos", "$videosDone", ElectricBlue, Modifier.weight(1f))
                        StatMiniCard("Labs", "$labsDone", CyberEmerald, Modifier.weight(1f))
                        StatMiniCard("Quiz Avg", "$avgQuiz%", CyberAmber, Modifier.weight(1f))
                    }

                    AurionGlassCard(modifier = Modifier.fillMaxWidth(), accentColor = ElectricBlue) {
                        Text("Mastery Growth Curve", style = MaterialTheme.typography.titleSmall, color = ElectricBlueBright)
                        Spacer(Modifier.height(10.dp))
                        MasteryChartCanvas(
                            points = listOf(20f, 35f, 48f, (48f + lessonsDone * 6f).coerceAtMost(95f), (55f + labsDone * 5f + videosDone * 4f).coerceAtMost(100f))
                        )
                    }

                    AurionGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Recent Activity", style = MaterialTheme.typography.titleSmall, color = MetallicSilver)
                        Spacer(Modifier.height(6.dp))
                        if (progressList.isEmpty()) {
                            Text("Complete a 4D lesson, video, or practical lab to log your first milestone!", style = MaterialTheme.typography.bodySmall, color = MetallicSilverDim)
                        } else {
                            progressList.take(5).forEach { rec ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${rec.itemType}: ${rec.itemId}", style = MaterialTheme.typography.bodySmall, color = MetallicSilver)
                                    Text(if (rec.completed) "Completed" else "In Progress", style = MaterialTheme.typography.labelSmall, color = if (rec.completed) CyberEmerald else CyberAmber)
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (achievements.isEmpty()) {
                        EmptyTabMessage("Earn badges by completing labs, quizzes, and mobile verification!")
                    } else {
                        achievements.forEach { ach ->
                            AurionGlassCard(modifier = Modifier.fillMaxWidth(), accentColor = CyberGold) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = CyberGold)
                                    Column {
                                        Text(ach.title, style = MaterialTheme.typography.titleSmall, color = MetallicSilver)
                                        Text(ach.description, style = MaterialTheme.typography.bodySmall, color = MetallicSilverDim)
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    if (bookmarks.isEmpty()) {
                        EmptyTabMessage("Bookmark any 4D Tutor, Video Theory lesson, or Practical Lab for quick access.")
                    } else {
                        bookmarks.forEach { bm ->
                            AurionGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = ElectricBlueBright)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(bm.title, style = MaterialTheme.typography.titleSmall, color = MetallicSilver)
                                        Text("${bm.itemType} • ${bm.subtitle}", style = MaterialTheme.typography.bodySmall, color = MetallicSilverDim)
                                    }
                                }
                            }
                        }
                    }
                }
                3 -> {
                    if (mistakes.isEmpty()) {
                        EmptyTabMessage("No recorded mistakes yet! Incorrect quiz or lab answers appear here with AI guidance.")
                    } else {
                        mistakes.forEach { mk ->
                            AurionGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                accentColor = if (mk.resolved) CyberEmerald else CyberAmber
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(
                                        imageVector = if (mk.resolved) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = if (mk.resolved) CyberEmerald else CyberAmber
                                    )
                                    Text(mk.topic, style = MaterialTheme.typography.titleSmall, color = MetallicSilver)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text("Q: ${mk.question}", style = MaterialTheme.typography.bodySmall, color = MetallicSilverDim)
                                Text("Your answer: ${mk.userAnswer}", style = MaterialTheme.typography.bodySmall, color = CyberAmber)
                                Spacer(Modifier.height(4.dp))
                                Text(mk.correctionSummary, style = MaterialTheme.typography.bodySmall, color = CyberEmerald)
                                if (!mk.resolved) {
                                    Spacer(Modifier.height(8.dp))
                                    AurionOutlinedActionButton(
                                        text = "Mark Reviewed (+20 XP)",
                                        onClick = { viewModel.resolveMistake(mk) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }
                4 -> {
                    if (certificates.isEmpty()) {
                        AurionGlassCard(modifier = Modifier.fillMaxWidth(), accentColor = CyberGold) {
                            Text("Unlock Your First AURION Certificate", style = MaterialTheme.typography.titleMedium, color = CyberGold)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Complete any 3 modules (4D Tutors, Video Theory, or Practical Labs) to earn your Cybersecurity Fundamentals educational certificate.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MetallicSilver
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.certificate_disclaimer),
                                style = MaterialTheme.typography.bodySmall,
                                color = MetallicSilverDim
                            )
                        }
                    } else {
                        certificates.forEach { cert ->
                            CertificateLuxuryCard(
                                cert = cert,
                                fallbackName = profile?.displayName ?: "AURION Learner",
                                onShare = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "I completed '${cert.courseTitle}' on AURION (Made in India) with ${cert.scorePercent}% mastery! LEARN. DEFEND. PROTECT."
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share AURION Certificate"))
                                }
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun StatMiniCard(title: String, value: String, color: Color, modifier: Modifier = Modifier) {
    AurionGlassCard(modifier = modifier, accentColor = color) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = color, fontWeight = FontWeight.Bold)
        Text(title, style = MaterialTheme.typography.labelSmall, color = MetallicSilverDim)
    }
}

@Composable
private fun MasteryChartCanvas(points: List<Float>) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(110.dp)
    ) {
        if (points.size < 2) return@Canvas
        val maxY = 100f
        val stepX = size.width / (points.size - 1).coerceAtLeast(1)
        val path = Path()
        points.forEachIndexed { idx, value ->
            val x = idx * stepX
            val y = size.height - (value / maxY) * (size.height - 16.dp.toPx()) - 8.dp.toPx()
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            drawCircle(color = ElectricBlueBright, radius = 4.dp.toPx(), center = Offset(x, y))
        }
        drawPath(path = path, color = ElectricBlue, style = Stroke(width = 3.dp.toPx()))
    }
}

@Composable
private fun EmptyTabMessage(message: String) {
    AurionGlassCard(modifier = Modifier.fillMaxWidth()) {
        Text(message, style = MaterialTheme.typography.bodyMedium, color = MetallicSilverDim)
    }
}

@Composable
private fun CertificateLuxuryCard(
    cert: CertificateEntity,
    fallbackName: String,
    onShare: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF090D16),
        border = BorderStroke(1.5.dp, CyberGold.copy(alpha = 0.75f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.aurion_shield_icon),
                contentDescription = "AURION Seal",
                modifier = Modifier.size(56.dp)
            )
            Spacer(Modifier.height(8.dp))
            Text("AURION", style = MaterialTheme.typography.titleLarge, color = MetallicSilver)
            Text("CERTIFICATE OF COMPLETION", style = MaterialTheme.typography.labelLarge, color = CyberGold)
            Spacer(Modifier.height(12.dp))
            Text("This certifies that", style = MaterialTheme.typography.bodySmall, color = MetallicSilverDim)
            Spacer(Modifier.height(4.dp))
            Text(
                text = cert.recipientName.ifBlank { fallbackName },
                style = MaterialTheme.typography.headlineMedium,
                color = ElectricBlueBright,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text("has completed the educational track", style = MaterialTheme.typography.bodySmall, color = MetallicSilverDim)
            Spacer(Modifier.height(4.dp))
            Text(
                text = cert.courseTitle,
                style = MaterialTheme.typography.titleMedium,
                color = CyberGold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Verified, contentDescription = null, tint = CyberEmerald, modifier = Modifier.size(16.dp))
                Text("Score: ${cert.scorePercent}% • Issued: ${cert.issuedLabel}", style = MaterialTheme.typography.labelMedium, color = MetallicSilver)
            }
            Spacer(Modifier.height(10.dp))
            MadeInIndiaBadge()
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.certificate_disclaimer),
                style = MaterialTheme.typography.bodySmall,
                color = MetallicSilverDim,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(12.dp))
            AurionOutlinedActionButton(
                text = "Share Achievement",
                icon = Icons.Rounded.Share,
                accentColor = CyberGold,
                onClick = onShare,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
