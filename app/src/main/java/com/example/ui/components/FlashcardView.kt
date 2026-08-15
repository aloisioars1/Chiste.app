package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Flashcard
import com.example.ui.theme.*

@Composable
fun FlashcardView(
    card: Flashcard,
    currentIndex: Int,
    totalCards: Int,
    isFlipped: Boolean,
    onFlip: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onShuffle: () -> Unit,
    onToggleMastered: () -> Unit,
    onSpeak: (String, Boolean) -> Unit,
    onOpenDictionary: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val rotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
        label = "CardFlipAnim"
    )

    val genderColor = Color(card.genderColorHex)
    val genderBg = when {
        card.genderColorHex == 0xFF2563EB -> GenderMasculineBg
        card.genderColorHex == 0xFFEC4899 -> GenderFeminineBg
        card.genderColorHex == 0xFF16A34A -> GenderNeuterBg
        else -> GenderOtherBg
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 320.dp)
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 14f * density
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFlip
            )
            .testTag("flashcard_container")
    ) {
        if (rotation <= 90f) {
            // FRONT FACE
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(10.dp, RoundedCornerShape(28.dp), ambientColor = VibrantShadow, spotColor = VibrantShadow)
                    .background(VibrantSurface, RoundedCornerShape(28.dp))
                    .border(2.dp, genderColor.copy(alpha = 0.5f), RoundedCornerShape(28.dp))
                    .padding(22.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Top Bar (Gender Badge, Level, Index, Mastery)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Gender Tag
                        Box(
                            modifier = Modifier
                                .background(genderBg, RoundedCornerShape(12.dp))
                                .border(1.dp, genderColor.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = card.genderLabel,
                                color = genderColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }

                        // Right: Level & Mastery
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .background(VibrantSecondaryContainer, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "${card.level} · ${currentIndex + 1}/$totalCards",
                                    color = VibrantOnSecondaryContainer,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                            }

                            IconButton(
                                onClick = onToggleMastered,
                                modifier = Modifier.size(34.dp).testTag("btn_toggle_mastery")
                            ) {
                                Icon(
                                    imageVector = if (card.isMastered) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
                                    contentDescription = "Dominado",
                                    tint = if (card.isMastered) MasteryYellow else VibrantBorderOutline,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(28.dp))

                    // Greek Word & Emoji
                    Text(
                        text = "${card.emoji} ${card.el}",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Black,
                        color = VibrantTextPrimary,
                        textAlign = TextAlign.Center,
                        lineHeight = 38.sp
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Word Type Tag
                    Text(
                        text = "Categoria: ${card.type}",
                        fontSize = 12.sp,
                        color = VibrantTextSecondary,
                        fontWeight = FontWeight.Medium
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    // Action Buttons Row: Audio & Dicionario
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { onSpeak(card.el, false) },
                            colors = ButtonDefaults.buttonColors(containerColor = VibrantPrimaryContainer),
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("btn_speak_word")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "Ouvir Pronúncia",
                                tint = VibrantPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Ouvir",
                                color = VibrantPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }

                        if (onOpenDictionary != null) {
                            Button(
                                onClick = { onOpenDictionary(card.el) },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                shape = RoundedCornerShape(16.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier.testTag("btn_open_dict_front")
                            ) {
                                Text(text = "📖", fontSize = 14.sp)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Dicionário",
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Text(
                        text = "Toque para ver tradução e frase 🔄",
                        fontSize = 11.sp,
                        color = VibrantTextSecondary
                    )
                }
            }
        } else {
            // BACK FACE
            Box(
                modifier = Modifier
                    .graphicsLayer { rotationY = 180f }
                    .fillMaxWidth()
                    .shadow(10.dp, RoundedCornerShape(28.dp), ambientColor = VibrantShadow, spotColor = VibrantShadow)
                    .background(VibrantSurface, RoundedCornerShape(28.dp))
                    .border(2.dp, VibrantPrimary.copy(alpha = 0.5f), RoundedCornerShape(28.dp))
                    .padding(22.dp)
            ) {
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
                        Box(
                            modifier = Modifier
                                .background(VibrantPrimaryContainer, RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "Português",
                                color = VibrantPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }

                        IconButton(
                            onClick = onToggleMastered,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = if (card.isMastered) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
                                contentDescription = "Dominado",
                                tint = if (card.isMastered) MasteryYellow else VibrantBorderOutline,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Portuguese Translation
                    Text(
                        text = card.pt,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black,
                        color = VibrantTextPrimary,
                        textAlign = TextAlign.Center
                    )

                    // Example Sentence
                    if (card.fraseEl.isNotBlank()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(VibrantSurfaceVariant, RoundedCornerShape(16.dp))
                                .border(1.dp, VibrantBorderLight, RoundedCornerShape(16.dp))
                                .padding(12.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = card.fraseEl,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = VibrantTextPrimary,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    IconButton(
                                        onClick = { onSpeak(card.fraseEl, true) },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = "Ouvir Exemplo",
                                            tint = VibrantPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                if (card.frasePt.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = card.frasePt,
                                        fontSize = 11.sp,
                                        fontStyle = FontStyle.Italic,
                                        color = VibrantTextSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (onOpenDictionary != null) {
                        Button(
                            onClick = { onOpenDictionary(card.el) },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("btn_open_dict_back")
                        ) {
                            Text(text = "📖", fontSize = 14.sp)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Ver no Dicionário Google",
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    Text(
                        text = "Toque para voltar ao grego 🔄",
                        fontSize = 11.sp,
                        color = VibrantTextSecondary
                    )
                }
            }
        }
    }
}
