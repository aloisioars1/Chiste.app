package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Flashcard
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LevelStatsScreen(
    cards: List<Flashcard>,
    isDarkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    onSpeak: (String) -> Unit,
    onToggleMastered: (Flashcard) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val levels = listOf("A1", "A2", "B1", "B2", "C1", "C2")
    val levelColors = mapOf(
        "A1" to LevelA1Color,
        "A2" to LevelA2Color,
        "B1" to LevelB1Color,
        "B2" to LevelB2Color,
        "C1" to LevelC1Color,
        "C2" to LevelC2Color
    )

    var selectedLevel by remember { mutableStateOf("TODOS") }
    var selectedTheme by remember { mutableStateOf<String?>(null) }

    // Aggregate level counts
    val totalCount = cards.size
    val masteredCount = cards.count { it.isMastered }
    val masteryRate = if (totalCount > 0) (masteredCount * 100) / totalCount else 0

    val levelStats = remember(cards) {
        levels.associateWith { lvl ->
            val lvlCards = cards.filter { it.level.equals(lvl, ignoreCase = true) }
            val masteredInLvl = lvlCards.count { it.isMastered }
            val themesMap = lvlCards.groupBy { it.type.ifBlank { "geral" }.lowercase() }
                .mapValues { it.value.size }
            Triple(lvlCards.size, masteredInLvl, themesMap)
        }
    }

    val maxLevelCount = remember(levelStats) {
        levelStats.values.maxOfOrNull { it.first }?.coerceAtLeast(1) ?: 1
    }

    // Filtered list of cards for detail viewer
    val displayedCards = remember(cards, selectedLevel, selectedTheme) {
        cards.filter { card ->
            val matchLevel = selectedLevel == "TODOS" || card.level.equals(selectedLevel, ignoreCase = true)
            val matchTheme = selectedTheme == null || card.type.equals(selectedTheme, ignoreCase = true)
            matchLevel && matchTheme
        }
    }

    // Themes aggregate for selected level or all
    val themeCounts = remember(cards, selectedLevel) {
        val subset = if (selectedLevel == "TODOS") cards else cards.filter { it.level.equals(selectedLevel, ignoreCase = true) }
        subset.groupBy { it.type.ifBlank { "geral" }.lowercase() }
            .mapValues { it.value.size }
            .toList()
            .sortedByDescending { it.second }
    }
    val maxThemeCount = remember(themeCounts) {
        themeCounts.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Estatísticas & Níveis",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Distribuição A1 a C2 e Temas",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("stats_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Voltar",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onToggleDarkMode,
                        modifier = Modifier.testTag("theme_toggle_stats_button")
                    ) {
                        Icon(
                            imageVector = if (isDarkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "Alternar Tema",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Summary KPI Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SummaryKpiCard(
                    title = "Total de Cartas",
                    value = "$totalCount",
                    subtitle = "$masteredCount dominadas",
                    icon = "📚",
                    color = VibrantPrimary,
                    modifier = Modifier.weight(1f)
                )

                SummaryKpiCard(
                    title = "Taxa de Domínio",
                    value = "$masteryRate%",
                    subtitle = "Progresso geral",
                    icon = "⭐",
                    color = MasteryYellow,
                    modifier = Modifier.weight(1f)
                )

                SummaryKpiCard(
                    title = "Temas Ativos",
                    value = "${themeCounts.size}",
                    subtitle = "Categorias",
                    icon = "🏷️",
                    color = VibrantSecondary,
                    modifier = Modifier.weight(1f)
                )
            }

            // SECTION 1: Level Bar Chart (A1 to C2)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("level_bar_chart_card"),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "📊 Cartas por Nível (A1 a C2)",
                                fontWeight = FontWeight.Black,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Toque em uma coluna para filtrar temas e cartas",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (selectedLevel != "TODOS") {
                            TextButton(
                                onClick = {
                                    selectedLevel = "TODOS"
                                    selectedTheme = null
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text("Limpar Filtro", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Vertical Bar Chart Columns
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        levels.forEach { lvl ->
                            val stats = levelStats[lvl] ?: Triple(0, 0, emptyMap())
                            val count = stats.first
                            val isSelected = selectedLevel == lvl
                            val barColor = levelColors[lvl] ?: VibrantPrimary
                            val heightFraction = if (maxLevelCount > 0) count.toFloat() / maxLevelCount else 0f

                            val animatedFraction by animateFloatAsState(
                                targetValue = heightFraction.coerceIn(0.06f, 1f),
                                animationSpec = tween(durationMillis = 600),
                                label = "BarAnim_$lvl"
                            )

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clickable {
                                        selectedLevel = if (selectedLevel == lvl) "TODOS" else lvl
                                        selectedTheme = null
                                    }
                                    .padding(horizontal = 4.dp)
                                    .testTag("bar_level_$lvl")
                            ) {
                                // Count Badge on top of bar
                                Text(
                                    text = "$count",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) barColor else MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                // The Bar itself
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .fillMaxHeight(animatedFraction * 0.78f)
                                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                        .background(
                                            if (count > 0) {
                                                Brush.verticalGradient(
                                                    listOf(
                                                        barColor,
                                                        barColor.copy(alpha = if (isSelected || selectedLevel == "TODOS") 0.85f else 0.35f)
                                                    )
                                                )
                                            } else {
                                                Brush.verticalGradient(
                                                    listOf(
                                                        MaterialTheme.colorScheme.surfaceVariant,
                                                        MaterialTheme.colorScheme.surfaceVariant
                                                    )
                                                )
                                            }
                                        )
                                        .border(
                                            if (isSelected) 2.dp else 0.dp,
                                            if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                            RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)
                                        )
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                // Level Label below
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(
                                            if (isSelected) barColor else MaterialTheme.colorScheme.surfaceVariant
                                        )
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = lvl,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // SECTION 2: Categorized by Themes Bar Chart
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("themes_bar_chart_card"),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "🏷️ Distribuição por Temas",
                                fontWeight = FontWeight.Black,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (selectedLevel == "TODOS") "Em todos os níveis" else "Filtrado pelo nível $selectedLevel",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        if (selectedTheme != null) {
                            TextButton(
                                onClick = { selectedTheme = null },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text("Ver todos temas", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (themeCounts.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Nenhum tema encontrado para este filtro.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            themeCounts.take(8).forEach { (themeName, count) ->
                                val isSelected = selectedTheme == themeName
                                val fraction = count.toFloat() / maxThemeCount
                                val animatedFraction by animateFloatAsState(
                                    targetValue = fraction,
                                    animationSpec = tween(durationMillis = 500),
                                    label = "ThemeBar_$themeName"
                                )

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            selectedTheme = if (selectedTheme == themeName) null else themeName
                                        }
                                        .padding(vertical = 4.dp, horizontal = 6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = themeName.replaceFirstChar { it.uppercase() },
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Black else FontWeight.Bold,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "$count cartas (${if (totalCount > 0) (count * 100) / totalCount else 0}%)",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(4.dp))

                                    // Horizontal Progress Bar
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(10.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(animatedFraction)
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(
                                                    Brush.horizontalGradient(
                                                        listOf(VibrantSecondary, VibrantPrimary)
                                                    )
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // SECTION 3: Cards List Explorer in current filter
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("filtered_cards_list_card"),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
                        .padding(18.dp)
                ) {
                    Text(
                        text = "📖 Explorar Cartas (${displayedCards.size})",
                        fontWeight = FontWeight.Black,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Filtro: ${if (selectedLevel == "TODOS") "Todos Níveis" else "Nível $selectedLevel"}${if (selectedTheme != null) " • Tema: $selectedTheme" else ""}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    if (displayedCards.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Nenhuma carta com este filtro.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                        }
                    } else {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            displayedCards.take(15).forEach { card ->
                                val genderColor = Color(card.genderColorHex)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                        .padding(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .width(4.dp)
                                                    .height(28.dp)
                                                    .clip(RoundedCornerShape(2.dp))
                                                    .background(genderColor)
                                            )

                                            Column {
                                                Text(
                                                    text = "${card.emoji} ${card.el}",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "${card.pt} • ${card.level} • ${card.type}",
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            IconButton(
                                                onClick = { onSpeak(card.el) },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                    contentDescription = "Ouvir",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }

                                            IconButton(
                                                onClick = { onToggleMastered(card) },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (card.isMastered) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
                                                    contentDescription = "Dominado",
                                                    tint = if (card.isMastered) MasteryYellow else MaterialTheme.colorScheme.outlineVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (displayedCards.size > 15) {
                                Text(
                                    text = "+ ${displayedCards.size - 15} outras cartas no baralho...",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryKpiCard(
    title: String,
    value: String,
    subtitle: String,
    icon: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = icon, fontSize = 16.sp)
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(color)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = title,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = subtitle,
                fontSize = 9.sp,
                color = color
            )
        }
    }
}
