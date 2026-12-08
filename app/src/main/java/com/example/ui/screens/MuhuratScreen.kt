package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import com.example.domain.panchang.TimeWindow
import com.example.domain.panchang.VedicAstronomyEngine
import com.example.ui.components.EditorialCard
import com.example.ui.components.PillChip
import com.example.ui.components.QualityBadge
import com.example.ui.components.SectionHeader
import com.example.viewmodel.ErikPanchangUiState

private enum class MuhuratTab(val label: String) {
    CHOGHADIYA("Choghadiya"),
    HORA("Shubha Hora"),
    EVENTS("Event Dates"),
    RAHU("Rahu & Kaal")
}

@Composable
fun MuhuratScreen(
    uiState: ErikPanchangUiState,
    onOpenDateInPanchang: (Int, Int, Int) -> Unit
) {
    var activeTab by remember { mutableStateOf(MuhuratTab.CHOGHADIYA) }
    var showNightChoghadiya by remember { mutableStateOf(false) }
    var selectedEventType by remember { mutableStateOf("All") }

    val panchang = uiState.dailyPanchang
    val tzId = panchang.city.timeZoneId
    val now = System.currentTimeMillis()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "AUSPICIOUS TIMINGS • ${panchang.city.name.uppercase()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Muhurat & Choghadiya",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = VedicAstronomyEngine.formatFullDate(panchang.year, panchang.month, panchang.day),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Sub-navigation pills
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MuhuratTab.entries.forEach { tab ->
                    PillChip(
                        label = tab.label,
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        modifier = Modifier.testTag("muhurat_tab_${tab.name.lowercase()}")
                    )
                }
            }
        }

        when (activeTab) {
            MuhuratTab.CHOGHADIYA -> {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PillChip(
                            label = "Day Choghadiya (8)",
                            selected = !showNightChoghadiya,
                            onClick = { showNightChoghadiya = false },
                            modifier = Modifier.weight(1f)
                        )
                        PillChip(
                            label = "Night Choghadiya (8)",
                            selected = showNightChoghadiya,
                            onClick = { showNightChoghadiya = true },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                val slots = if (showNightChoghadiya) panchang.nightChoghadiya else panchang.dayChoghadiya
                items(slots) { slot ->
                    MuhuratSlotCard(slot = slot, tzId = tzId, nowMillis = now)
                }
            }

            MuhuratTab.HORA -> {
                item {
                    SectionHeader(
                        title = "24 Planetary Horas",
                        subtitle = "Chaldean planetary hours beginning at Sunrise (${VedicAstronomyEngine.formatTime(panchang.sunriseMillis, tzId)})"
                    )
                }
                items(panchang.horas) { hora ->
                    MuhuratSlotCard(slot = hora, tzId = tzId, nowMillis = now)
                }
            }

            MuhuratTab.EVENTS -> {
                item {
                    val types = listOf("All", "Vivah (Marriage)", "Griha Pravesh", "Vehicle & Property")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        types.forEach { type ->
                            PillChip(
                                label = type,
                                selected = selectedEventType == type,
                                onClick = { selectedEventType = type }
                            )
                        }
                    }
                }
                val filteredEvents = uiState.eventMuhurats.filter {
                    selectedEventType == "All" || it.eventType == selectedEventType
                }
                if (filteredEvents.isEmpty()) {
                    item {
                        EditorialCard {
                            Text(
                                text = "No matching auspicious windows found in the next 35 days.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(filteredEvents) { ev ->
                        EditorialCard(
                            onClick = { onOpenDateInPanchang(ev.year, ev.month, ev.day) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ev.eventType.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = VedicAstronomyEngine.formatFullDate(ev.year, ev.month, ev.day),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "${ev.tithiName} • ${ev.nakshatraName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "Window: ${ev.windowLabel}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                QualityBadge(
                                    quality = com.example.domain.panchang.TimingQuality.AUSPICIOUS,
                                    label = ev.score
                                )
                            }
                        }
                    }
                }
            }

            MuhuratTab.RAHU -> {
                item {
                    SectionHeader(
                        title = "Inauspicious Kalam",
                        subtitle = "Avoid launching new commitments during these periods"
                    )
                }
                item {
                    EditorialCard {
                        val cautionList = listOf(
                            panchang.rahuKalam,
                            panchang.yamaganda,
                            panchang.gulikaiKalam,
                            panchang.durMuhurat
                        )
                        cautionList.forEachIndexed { idx, w ->
                            if (idx > 0) HorizontalDivider(
                                modifier = Modifier.padding(vertical = 10.dp),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                            MuhuratInlineRow(w, tzId)
                        }
                    }
                }
                item {
                    SectionHeader(
                        title = "Shubh Counter-Windows",
                        subtitle = "Universally auspicious periods for today"
                    )
                }
                item {
                    EditorialCard {
                        val goodList = listOf(
                            panchang.brahmaMuhurta,
                            panchang.abhijitMuhurat,
                            panchang.amritKalam,
                            panchang.vijayaMuhurat,
                            panchang.godhuliMuhurat,
                            panchang.nishitaMuhurat
                        )
                        goodList.forEachIndexed { idx, w ->
                            if (idx > 0) HorizontalDivider(
                                modifier = Modifier.padding(vertical = 10.dp),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                            MuhuratInlineRow(w, tzId)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun MuhuratSlotCard(
    slot: TimeWindow,
    tzId: String,
    nowMillis: Long
) {
    val isActive = nowMillis in slot.startEpochMillis..slot.endEpochMillis
    val remainingMin = if (isActive) ((slot.endEpochMillis - nowMillis) / 60_000L).coerceAtLeast(1L) else 0L

    EditorialCard(
        containerColor = if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
        else MaterialTheme.colorScheme.surfaceContainerLow,
        borderColor = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = slot.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    QualityBadge(quality = slot.quality)
                    if (isActive) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(100.dp))
                                .background(MaterialTheme.colorScheme.primary)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "NOW • ${remainingMin}m left",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = slot.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = "${VedicAstronomyEngine.formatTime(slot.startEpochMillis, tzId)}\n${VedicAstronomyEngine.formatTime(slot.endEpochMillis, tzId)}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun MuhuratInlineRow(w: TimeWindow, tzId: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(w.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                QualityBadge(quality = w.quality)
            }
            Text(w.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = "${VedicAstronomyEngine.formatTime(w.startEpochMillis, tzId)} – ${VedicAstronomyEngine.formatTime(w.endEpochMillis, tzId)}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
