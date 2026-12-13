package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.MistakeEvaluation
import com.example.ui.MistakeCheckUiState
import com.example.ui.theme.CyberAmber
import com.example.ui.theme.CyberCrimson
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.MetallicSilver
import com.example.ui.theme.MetallicSilverDim

@Composable
fun MistakeCorrectionCard(
    state: MistakeCheckUiState,
    onSpeak: (String) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (state) {
        MistakeCheckUiState.Idle -> Unit
        MistakeCheckUiState.Evaluating -> {
            AurionGlassCard(modifier = modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = ElectricBlueBright,
                        strokeWidth = 2.dp
                    )
                    Text(
                        text = "AURION AI is evaluating your answer...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MetallicSilver
                    )
                }
            }
        }
        is MistakeCheckUiState.Error -> {
            Surface(
                modifier = modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = CyberCrimson.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, CyberCrimson.copy(alpha = 0.5f))
            ) {
                Text(
                    text = state.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MetallicSilver,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
        is MistakeCheckUiState.Evaluated -> {
            val eval = state.evaluation
            val accent = when {
                eval.isCorrect -> CyberEmerald
                eval.isPartiallyCorrect -> CyberAmber
                else -> CyberCrimson
            }
            val headerLabel = when {
                eval.isCorrect -> "Verified Correct"
                eval.isPartiallyCorrect -> "Partially Correct — Guided Correction"
                else -> "Mistake Identified — Step-by-Step Correction"
            }

            AurionGlassCard(
                modifier = modifier.fillMaxWidth(),
                accentColor = accent
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (eval.isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                            contentDescription = headerLabel,
                            tint = accent,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = headerLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = accent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(
                        onClick = {
                            val spoken = buildString {
                                append("$headerLabel. ")
                                if (!eval.isCorrect) {
                                    append("Mistake: ${eval.identifiedMistake}. ")
                                    append("Why: ${eval.whyWrong}. ")
                                }
                                append("Correct answer: ${eval.correctAnswer}. ")
                                append("Reasoning: ${eval.correctReasoning}. ")
                                append("Tip to avoid mistake: ${eval.howToAvoid}.")
                            }
                            onSpeak(spoken)
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Read correction aloud",
                            tint = ElectricBlueBright
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (!eval.isCorrect) {
                    CorrectionStep("1. Identified Mistake", eval.identifiedMistake, accent)
                    CorrectionStep("2. Why It Is Wrong", eval.whyWrong, MetallicSilverDim)
                }
                CorrectionStep("3. Correct Answer", eval.correctAnswer, CyberEmerald)
                CorrectionStep("4. Correct Reasoning", eval.correctReasoning, MetallicSilver)
                CorrectionStep("5. Practical Example", eval.example, ElectricBlueBright)
                CorrectionStep("6. How to Avoid This Mistake", eval.howToAvoid, CyberAmber)

                if (eval.alternativeValidNote.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lightbulb,
                            contentDescription = null,
                            tint = CyberAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = eval.alternativeValidNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MetallicSilverDim
                        )
                    }
                }

                if (!eval.isCorrect) {
                    Spacer(modifier = Modifier.height(12.dp))
                    AurionOutlinedActionButton(
                        text = "Try Another Attempt",
                        icon = Icons.Rounded.Refresh,
                        accentColor = ElectricBlueBright,
                        onClick = onRetry,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun CorrectionStep(
    title: String,
    body: String,
    titleColor: androidx.compose.ui.graphics.Color
) {
    if (body.isBlank()) return
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = titleColor,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MetallicSilver
        )
    }
}
