package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.panchang.CalendarDayCell
import com.example.domain.panchang.FestivalCategory
import com.example.domain.panchang.VedicAstronomyEngine
import com.example.ui.components.CircularIconAction
import com.example.ui.components.EditorialCard
import com.example.ui.components.PillChip
import com.example.ui.components.SectionHeader
import com.example.ui.theme.LocalPanchangColors
import com.example.viewmodel.ErikPanchangUiState

@Composable
fun CalendarScreen(
    uiState: ErikPanchangUiState,
    onStepMonth: (Int) -> Unit,
    onSelectDay: (Int, Int, Int) -> Unit,
    onOpenFullPanchang: (Int, Int, Int) -> Unit
) {
    var selectedCategory by remember { mutableStateOf(FestivalCategory.ALL) }
    var searchQuery by remember { mutableStateOf("") }

    val selectedCell = remember(uiState.monthGridCells, uiState.selectedYear, uiState.selectedMonth, uiState.selectedDay) {
        uiState.monthGridCells.firstOrNull {
            it.year == uiState.selectedYear && it.month == uiState.selectedMonth && it.day == uiState.selectedDay
        }
    }

    val filteredFestivals = remember(uiState.monthFestivals, selectedCategory, searchQuery) {
        uiState.monthFestivals.filter { fest ->
            val catMatch = selectedCategory == FestivalCategory.ALL || fest.category == selectedCategory
            val qMatch = searchQuery.isBlank() ||
                fest.name.contains(searchQuery, ignoreCase = true) ||
                fest.tithiLabel.contains(searchQuery, ignoreCase = true)
            catMatch && qMatch
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Month Header & Stepper
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "HINDU CALENDAR • ${uiState.tradition.shortLabel.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = VedicAstronomyEngine.formatMonthYear(uiState.calendarYear, uiState.calendarMonth),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    CircularIconAction(
                        icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous month",
                        onClick = { onStepMonth(-1) },
                        modifier = Modifier.testTag("prev_month_button")
                    )
                    CircularIconAction(
                        icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next month",
                        onClick = { onStepMonth(1) },
                        modifier = Modifier.testTag("next_month_button")
                    )
                }
            }
        }

        // Calendar Grid Card
        item {
            EditorialCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
                val weekdays = listOf("SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT")
                Row(modifier = Modifier.fillMaxWidth()) {
                    weekdays.forEach { day ->
                        Text(
                            text = day,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (day == "SUN") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                val weeks = uiState.monthGridCells.chunked(7)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    weeks.forEach { week ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            week.forEach { cell ->
                                val isSelected = cell.year == uiState.selectedYear &&
                                    cell.month == uiState.selectedMonth &&
                                    cell.day == uiState.selectedDay
                                CalendarCellView(
                                    cell = cell,
                                    isSelected = isSelected,
                                    onClick = { onSelectDay(cell.year, cell.month, cell.day) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                // Compact legend
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDot(color = MaterialTheme.colorScheme.primary, label = "Festival / Vrat")
                    LegendDot(color = LocalPanchangColors.current.goldAccent, label = "Purnima / Ekadashi")
                    LegendDot(color = MaterialTheme.colorScheme.onSurfaceVariant, label = "Amavasya")
                }
            }
        }

        // Selected Day Summary Card
        if (selectedCell != null) {
            item {
                EditorialCard(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = VedicAstronomyEngine.formatFullDate(
                                    selectedCell.year,
                                    selectedCell.month,
                                    selectedCell.day
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${if (selectedCell.isShukla) "Shukla" else "Krishna"} ${uiState.dailyPanchang.tithi.name.substringAfter(" ")} • ${uiState.dailyPanchang.nakshatra.name}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (selectedCell.festivals.isNotEmpty()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = selectedCell.festivals.joinToString(" • ") { it.name },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Button(
                            onClick = {
                                onOpenFullPanchang(selectedCell.year, selectedCell.month, selectedCell.day)
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier.testTag("view_selected_day_panchang")
                        ) {
                            Text("Panchang", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Festivals & Vrat Explorer
        item {
            SectionHeader(
                title = "Festivals & Vrats",
                subtitle = "${filteredFestivals.size} observances in ${VedicAstronomyEngine.formatMonthYear(uiState.calendarYear, uiState.calendarMonth)}"
            )
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search Ekadashi, Purnima, Sankranti...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("festival_search_input")
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FestivalCategory.entries.forEach { cat ->
                    PillChip(
                        label = cat.label,
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat }
                    )
                }
            }
        }

        if (filteredFestivals.isEmpty()) {
            item {
                EditorialCard {
                    Text(
                        text = "No matching festivals or vrats found for this filter.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(filteredFestivals, key = { "${it.year}-${it.month}-${it.day}-${it.name}" }) { fest ->
                EditorialCard(
                    onClick = { onOpenFullPanchang(fest.year, fest.month, fest.day) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${fest.day}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = VedicAstronomyEngine.formatMonthYear(fest.year, fest.month).take(3).uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = fest.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${fest.tithiLabel} • ${fest.category.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = fest.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun CalendarCellView(
    cell: CalendarDayCell,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sem = LocalPanchangColors.current
    val bg = when {
        isSelected -> MaterialTheme.colorScheme.primary
        cell.festivals.isNotEmpty() && cell.isCurrentMonth -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        else -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = if (cell.isCurrentMonth) 0.7f else 0.25f)
    }
    val dayColor = when {
        isSelected -> MaterialTheme.colorScheme.onPrimary
        cell.isCurrentMonth -> MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    }
    val tithiColor = when {
        isSelected -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (cell.isCurrentMonth) 0.9f else 0.4f)
    }

    Column(
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .then(
                if (cell.isPurnima || cell.isEkadashi) {
                    Modifier.border(1.dp, sem.goldAccent.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                } else Modifier
            )
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "${cell.day}",
            style = MaterialTheme.typography.labelLarge,
            color = dayColor
        )
        Text(
            text = cell.shortTithi,
            style = MaterialTheme.typography.labelSmall,
            color = tithiColor,
            maxLines = 1,
            overflow = TextOverflow.Clip
        )
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            if (cell.festivals.isNotEmpty()) {
                Box(
                    Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary)
                )
            }
            if (cell.isAmavasya) {
                Box(
                    Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
                )
            }
        }
    }
}

@Composable
private fun LegendDot(color: androidx.compose.ui.graphics.Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
