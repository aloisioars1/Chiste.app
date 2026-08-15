package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Flashcard
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardDeckSheet(
    cards: List<Flashcard>,
    selectedFilterLevel: String,
    onFilterLevelChange: (String) -> Unit,
    onSelectCard: (Int) -> Unit,
    onDeleteCard: (Flashcard) -> Unit,
    onToggleMastered: (Flashcard) -> Unit,
    onAddCard: (pt: String, el: String, level: String, type: String, emoji: String, frasePt: String, fraseEl: String) -> Unit,
    onResetDefaults: () -> Unit,
    onSpeak: (String) -> Unit,
    onOpenImport: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var showAddCardForm by remember { mutableStateOf(false) }
    var inputPt by remember { mutableStateOf("") }
    var inputEl by remember { mutableStateOf("") }
    var inputLevel by remember { mutableStateOf("A1") }
    var inputType by remember { mutableStateOf("Vocabulário") }
    var inputEmoji by remember { mutableStateOf("⚡") }
    var inputFrasePt by remember { mutableStateOf("") }
    var inputFraseEl by remember { mutableStateOf("") }

    val filteredList = remember(cards, selectedFilterLevel) {
        if (selectedFilterLevel == "TODOS") cards
        else cards.filter { it.level.equals(selectedFilterLevel, ignoreCase = true) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = VibrantSurface,
        scrimColor = Color.Black.copy(alpha = 0.5f),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(VibrantBorderOutline)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Baralho de Cartas",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        color = VibrantTextPrimary
                    )
                    Text(
                        text = "${filteredList.size} cartas visíveis (${cards.size} total)",
                        fontSize = 11.sp,
                        color = VibrantTextSecondary
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (onOpenImport != null) {
                        FilledTonalButton(
                            onClick = onOpenImport,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text("📥", fontSize = 13.sp)
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Importar", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    FilledTonalButton(
                        onClick = { showAddCardForm = !showAddCardForm },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Icon(imageVector = Icons.Filled.Add, contentDescription = "Adicionar", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(if (showAddCardForm) "Lista" else "Criar", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = onResetDefaults,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Icon(imageVector = Icons.Filled.Refresh, contentDescription = "Restaurar", modifier = Modifier.size(16.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Filter levels row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("TODOS", "A1", "A2", "B1", "B2", "C1", "C2").forEach { lvl ->
                    val isSelected = selectedFilterLevel == lvl
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) VibrantPrimary else VibrantSurfaceVariant)
                            .clickable { onFilterLevelChange(lvl) }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = lvl,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) Color.White else VibrantTextSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (showAddCardForm) {
                // Add Card Form
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(VibrantSurfaceVariant, RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Adicionar Nova Carta", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = VibrantTextPrimary)

                    OutlinedTextField(
                        value = inputEl,
                        onValueChange = { inputEl = it },
                        label = { Text("Grego (ex: ο σκύλος)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = inputPt,
                        onValueChange = { inputPt = it },
                        label = { Text("Português (ex: o cachorro)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = inputLevel,
                            onValueChange = { inputLevel = it },
                            label = { Text("Nível (A1/A2/B/C)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = inputType,
                            onValueChange = { inputType = it },
                            label = { Text("Tema/Tipo") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }

                    Button(
                        onClick = {
                            if (inputEl.isNotBlank() && inputPt.isNotBlank()) {
                                onAddCard(inputPt, inputEl, inputLevel, inputType, inputEmoji, inputFrasePt, inputFraseEl)
                                inputEl = ""
                                inputPt = ""
                                showAddCardForm = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = VibrantPrimary)
                    ) {
                        Text("Salvar Carta", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            } else {
                // Cards list
                if (filteredList.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Nenhuma carta neste filtro.", color = VibrantTextSecondary, fontSize = 13.sp)
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxHeight(0.6f)
                    ) {
                        itemsIndexed(filteredList) { idx, card ->
                            val genderColor = Color(card.genderColorHex)

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(VibrantSurfaceVariant)
                                    .border(1.dp, VibrantBorderLight, RoundedCornerShape(16.dp))
                                    .clickable {
                                        val realIdx = cards.indexOfFirst { it.id == card.id }
                                        if (realIdx != -1) {
                                            onSelectCard(realIdx)
                                            onDismiss()
                                        }
                                    }
                                    .padding(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(4.dp)
                                                .height(32.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(genderColor)
                                        )

                                        Column {
                                            Text(
                                                text = "${card.emoji} ${card.el}",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = VibrantTextPrimary
                                            )
                                            Text(
                                                text = "${card.pt} · ${card.level}",
                                                fontSize = 11.sp,
                                                color = VibrantTextSecondary
                                            )
                                        }
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        IconButton(onClick = { onSpeak(card.el) }, modifier = Modifier.size(30.dp)) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                contentDescription = "Ouvir",
                                                tint = VibrantPrimary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }

                                        IconButton(onClick = { onToggleMastered(card) }, modifier = Modifier.size(30.dp)) {
                                            Icon(
                                                imageVector = if (card.isMastered) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
                                                contentDescription = "Dominado",
                                                tint = if (card.isMastered) MasteryYellow else VibrantBorderOutline,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }

                                        IconButton(onClick = { onDeleteCard(card) }, modifier = Modifier.size(30.dp)) {
                                            Icon(
                                                imageVector = Icons.Filled.Delete,
                                                contentDescription = "Deletar",
                                                tint = Color(0xFFEF4444),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
