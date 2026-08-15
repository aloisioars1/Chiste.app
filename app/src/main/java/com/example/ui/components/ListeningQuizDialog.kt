package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.Flashcard
import com.example.ui.theme.*

@Composable
fun ListeningQuizDialog(
    cards: List<Flashcard>,
    onSpeak: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var quizIndex by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var selectedAnswer by remember { mutableStateOf<String?>(null) }
    var isAnswerSubmitted by remember { mutableStateOf(false) }

    val validCards = remember(cards) { cards.filter { it.el.isNotBlank() && it.pt.isNotBlank() }.shuffled().take(10) }
    val currentQuizCard = validCards.getOrNull(quizIndex)

    val options = remember(currentQuizCard, validCards) {
        if (currentQuizCard != null) {
            val wrongOptions = validCards
                .filter { it.id != currentQuizCard.id }
                .map { it.pt }
                .distinct()
                .shuffled()
                .take(3)
            (wrongOptions + currentQuizCard.pt).shuffled()
        } else {
            emptyList()
        }
    }

    LaunchedEffect(currentQuizCard) {
        currentQuizCard?.let {
            onSpeak(it.el)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(VibrantSurface, RoundedCornerShape(32.dp))
                .border(1.5.dp, VibrantBorderLight, RoundedCornerShape(32.dp))
                .padding(20.dp)
        ) {
            if (validCards.isEmpty() || currentQuizCard == null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("🎉", fontSize = 48.sp)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Quiz Finalizado!",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        color = VibrantTextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Pontuação final: $score / ${validCards.size.coerceAtLeast(1)}",
                        fontSize = 14.sp,
                        color = VibrantTextSecondary
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = VibrantPrimary)
                    ) {
                        Text("Concluir", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(VibrantSecondaryContainer, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("🎧", fontSize = 18.sp)
                            }
                            Text(
                                text = "Quiz Auditivo",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = VibrantTextPrimary
                            )
                        }

                        IconButton(onClick = onDismiss) {
                            Text("✕", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = VibrantTextSecondary)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Pergunta ${quizIndex + 1} de ${validCards.size}",
                        fontSize = 11.sp,
                        color = VibrantTextSecondary,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Audio Button Prompt
                    FilledTonalButton(
                        onClick = { onSpeak(currentQuizCard.el) },
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(containerColor = VibrantPrimaryContainer),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Ouvir Novamente",
                            tint = VibrantPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Toque para ouvir a palavra",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = VibrantPrimary
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Text(
                        text = "Qual é o significado correto?",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = VibrantTextPrimary
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Options List
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        options.forEach { option ->
                            val isCorrect = option == currentQuizCard.pt
                            val isSelected = option == selectedAnswer

                            val containerColor = when {
                                !isAnswerSubmitted -> if (isSelected) VibrantPrimaryContainer else VibrantSurfaceVariant
                                isCorrect -> Color(0xFFDCFCE7) // Green
                                isSelected -> Color(0xFFFEE2E2) // Red
                                else -> VibrantSurfaceVariant
                            }

                            val borderColor = when {
                                !isAnswerSubmitted -> if (isSelected) VibrantPrimary else VibrantBorderLight
                                isCorrect -> Color(0xFF16A34A)
                                isSelected -> Color(0xFFDC2626)
                                else -> VibrantBorderLight
                            }

                            Button(
                                onClick = {
                                    if (!isAnswerSubmitted) {
                                        selectedAnswer = option
                                        isAnswerSubmitted = true
                                        if (isCorrect) score++
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = containerColor,
                                    contentColor = VibrantTextPrimary
                                ),
                                border = ButtonDefaults.outlinedButtonBorder.copy(
                                    brush = androidx.compose.ui.graphics.SolidColor(borderColor)
                                )
                            ) {
                                Text(
                                    text = option,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    if (isAnswerSubmitted) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = {
                                isAnswerSubmitted = false
                                selectedAnswer = null
                                quizIndex++
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = VibrantPrimary)
                        ) {
                            Text("Próxima Pergunta ➔", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}
