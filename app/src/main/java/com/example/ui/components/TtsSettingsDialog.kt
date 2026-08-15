package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.*
import com.example.util.TtsLanguageOption

@Composable
fun TtsSettingsDialog(
    supportedLanguages: List<TtsLanguageOption>,
    currentLanguageCode: String,
    currentSpeed: Float,
    currentPitch: Float,
    availableVoices: List<String>,
    currentVoiceName: String?,
    onSelectLanguage: (String) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onPitchChange: (Float) -> Unit,
    onSelectVoice: (String) -> Unit,
    onTestSpeak: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var speed by remember { mutableStateOf(currentSpeed) }
    var pitch by remember { mutableStateOf(currentPitch) }
    var selectedLangCode by remember { mutableStateOf(currentLanguageCode) }
    var selectedVoice by remember { mutableStateOf(currentVoiceName) }

    val currentLangObj = supportedLanguages.find { it.code.equals(selectedLangCode, ignoreCase = true) }
        ?: supportedLanguages.first()

    val testPhrase = when (currentLangObj.code.take(2)) {
        "el" -> "Γειά σας! Αυτή είναι η προφορά στα ελληνικά."
        "pt" -> "Olá! Esta é a pronúncia em português."
        "en" -> "Hello! This is the English voice sample."
        "es" -> "¡Hola! Esta es la voz en español."
        "fr" -> "Bonjour! Ceci est la voix en français."
        "de" -> "Hallo! Dies ist die deutsche Sprachausgabe."
        "it" -> "Ciao! Questa è la voce in italiano."
        "ru" -> "Привет! Это пример русского голоса."
        else -> "Γειά σου! Chiste Greek TTS."
    }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), RoundedCornerShape(24.dp))
                .padding(20.dp)
                .testTag("tts_settings_dialog")
        ) {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(text = "🎙️", fontSize = 24.sp)
                        Column {
                            Text(
                                text = "Configuração de Voz TTS",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Idiomas, vozes e velocidade",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                            .clickable { onDismiss() }
                            .testTag("close_tts_dialog_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Fechar",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Idioma da Pronúncia:",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Language Chips Grid / List
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 160.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(supportedLanguages) { lang ->
                        val isSelected = lang.code.equals(selectedLangCode, ignoreCase = true)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    RoundedCornerShape(12.dp)
                                )
                                .border(
                                    1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    selectedLangCode = lang.code
                                    onSelectLanguage(lang.code)
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(text = lang.flagEmoji, fontSize = 18.sp)
                                Text(
                                    text = lang.displayName,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selecionado",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Speed Slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Velocidade: ${String.format(java.util.Locale.US, "%.2fx", speed)}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (speed < 0.8f) "Lento" else if (speed > 1.1f) "Rápido" else "Normal",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Slider(
                    value = speed,
                    onValueChange = {
                        speed = it
                        onSpeedChange(it)
                    },
                    valueRange = 0.5f..1.5f,
                    steps = 10,
                    modifier = Modifier.fillMaxWidth().testTag("tts_speed_slider")
                )

                // Pitch Slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Tom da Voz: ${String.format(java.util.Locale.US, "%.2fx", pitch)}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (pitch < 0.9f) "Grave" else if (pitch > 1.1f) "Agudo" else "Padrão",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Slider(
                    value = pitch,
                    onValueChange = {
                        pitch = it
                        onPitchChange(it)
                    },
                    valueRange = 0.7f..1.3f,
                    steps = 6,
                    modifier = Modifier.fillMaxWidth().testTag("tts_pitch_slider")
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Test Voice Button
                Button(
                    onClick = {
                        onTestSpeak(testPhrase, selectedLangCode)
                    },
                    modifier = Modifier.fillMaxWidth().height(44.dp).testTag("test_tts_voice_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Ouvir Exemplo",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "🔊 Ouvir Teste de Voz (${currentLangObj.flagEmoji})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}
