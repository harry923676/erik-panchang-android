package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.devotional.DevotionalText
import com.example.domain.panchang.KundaliChart
import com.example.ui.components.PillChip
import com.example.viewmodel.ErikPanchangUiState

private enum class ExploreHubMode(val label: String) {
    KUNDALI("Vedic Kundali"),
    DEVOTIONAL("Aarti & Mantras")
}

@Composable
fun ExploreScreen(
    uiState: ErikPanchangUiState,
    onSaveKundali: (KundaliChart) -> Unit,
    onDeleteKundali: (String) -> Unit,
    onToggleBookmark: (DevotionalText) -> Unit
) {
    var mode by remember { mutableStateOf(ExploreHubMode.KUNDALI) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                text = "JYOTISH & SACRED LIBRARY",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = if (mode == ExploreHubMode.KUNDALI) "Kundali & Matchmaking" else "Aarti, Chalisa & Mantras",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillChip(
                    label = ExploreHubMode.KUNDALI.label,
                    selected = mode == ExploreHubMode.KUNDALI,
                    onClick = { mode = ExploreHubMode.KUNDALI },
                    leadingIcon = Icons.Outlined.AutoAwesome,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("explore_mode_kundali")
                )
                PillChip(
                    label = ExploreHubMode.DEVOTIONAL.label,
                    selected = mode == ExploreHubMode.DEVOTIONAL,
                    onClick = { mode = ExploreHubMode.DEVOTIONAL },
                    leadingIcon = Icons.Outlined.MenuBook,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("explore_mode_devotional")
                )
            }
        }

        when (mode) {
            ExploreHubMode.KUNDALI -> KundaliSection(
                uiState = uiState,
                onSaveKundali = onSaveKundali,
                onDeleteKundali = onDeleteKundali
            )
            ExploreHubMode.DEVOTIONAL -> DevotionalSection(
                uiState = uiState,
                onToggleBookmark = onToggleBookmark
            )
        }
    }
}
