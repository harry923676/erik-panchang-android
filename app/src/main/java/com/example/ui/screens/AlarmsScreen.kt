package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddAlert
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.firebase.AlarmCategory
import com.example.data.firebase.PanchangAlarmDoc
import com.example.domain.panchang.UpcomingTransition
import com.example.domain.panchang.VedicAstronomyEngine
import com.example.domain.panchang.VedicConstants
import com.example.ui.components.EditorialCard
import com.example.ui.components.PillChip
import com.example.ui.components.SectionHeader
import com.example.viewmodel.ErikPanchangUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmsScreen(
    uiState: ErikPanchangUiState,
    onScheduleAlarm: (
        category: AlarmCategory,
        targetIndex: Int,
        targetName: String,
        leadMinutes: Int,
        repeatNext: Boolean,
        note: String,
        explicitTransitionMillis: Long?
    ) -> Unit,
    onToggleAlarm: (PanchangAlarmDoc) -> Unit,
    onDeleteAlarm: (String) -> Unit
) {
    val context = LocalContext.current
    val tzId = uiState.activeCity.timeZoneId
    var selectedFilter by remember { mutableStateOf<AlarmCategory?>(null) }
    var showComposerSheet by remember { mutableStateOf(false) }

    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Proceed with scheduling even if user denies notification banner (alarm remains synced in Firestore)
        pendingAction?.invoke()
        pendingAction = null
    }

    fun executeWithNotificationPermission(action: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                pendingAction = action
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        action()
    }

    val filteredAlarms = remember(uiState.alarms, selectedFilter) {
        uiState.alarms.filter { selectedFilter == null || it.categoryEnum == selectedFilter }
    }

    val filteredUpcoming = remember(uiState.upcomingTransitions, selectedFilter) {
        uiState.upcomingTransitions.filter { selectedFilter == null || it.category == selectedFilter }
    }

    if (showComposerSheet) {
        AlarmComposerSheet(
            tzId = tzId,
            onDismiss = { showComposerSheet = false },
            onConfirm = { cat, idx, name, lead, repeat, note, transitionMs ->
                showComposerSheet = false
                executeWithNotificationPermission {
                    onScheduleAlarm(cat, idx, name, lead, repeat, note, transitionMs)
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SMART TRANSITION ALERTS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Panchang Alarms",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Upcoming Nakshatra, Rashi & Karana alerts synced to cloud",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Button(
                onClick = { showComposerSheet = true },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("create_custom_alarm_button")
            ) {
                Icon(Icons.Outlined.AddAlert, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Set Custom Nakshatra, Rashi or Karana Alarm",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        // Filter Pills
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PillChip(
                    label = "All (${uiState.alarms.size})",
                    selected = selectedFilter == null,
                    onClick = { selectedFilter = null }
                )
                AlarmCategory.entries.forEach { cat ->
                    PillChip(
                        label = cat.label,
                        selected = selectedFilter == cat,
                        onClick = { selectedFilter = cat },
                        modifier = Modifier.testTag("alarm_filter_${cat.name.lowercase()}")
                    )
                }
            }
        }

        // Your Active Synced Alarms
        item {
            SectionHeader(
                title = "Your Synced Alarms",
                subtitle = if (filteredAlarms.isEmpty()) "No alarms armed yet" else "${filteredAlarms.count { it.enabled }} active"
            )
        }

        if (filteredAlarms.isEmpty()) {
            item {
                EditorialCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.NotificationsNone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Stay ahead of every celestial shift",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Tap 'Arm Alert' on any upcoming Nakshatra, Rashi, or Karana below, or create a custom alert above.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        } else {
            items(filteredAlarms, key = { it.id }) { alarm ->
                SavedAlarmCard(
                    alarm = alarm,
                    tzId = tzId,
                    onToggle = { onToggleAlarm(alarm) },
                    onDelete = { onDeleteAlarm(alarm.id) }
                )
            }
        }

        // Upcoming 6-Day Astronomical Transitions Feed
        item {
            Spacer(Modifier.height(4.dp))
            SectionHeader(
                title = "Upcoming Transitions (Next 6 Days)",
                subtitle = "Live Lahiri sidereal schedule • One tap to arm"
            )
        }

        items(
            filteredUpcoming,
            key = { "${it.category.name}-${it.targetIndex}-${it.transitionEpochMillis}" }
        ) { transition ->
            val alreadyArmed = uiState.alarms.any {
                it.categoryEnum == transition.category &&
                    it.targetIndex == transition.targetIndex &&
                    kotlin.math.abs(it.transitionEpochMillis - transition.transitionEpochMillis) < 120_000L
            }
            UpcomingTransitionRow(
                transition = transition,
                tzId = tzId,
                alreadyArmed = alreadyArmed,
                onArm = {
                    executeWithNotificationPermission {
                        onScheduleAlarm(
                            transition.category,
                            transition.targetIndex,
                            transition.targetName,
                            15,
                            false,
                            "Upcoming ${transition.category.label} transition",
                            transition.transitionEpochMillis
                        )
                    }
                }
            )
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun SavedAlarmCard(
    alarm: PanchangAlarmDoc,
    tzId: String,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    EditorialCard(
        borderColor = if (alarm.enabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
        else MaterialTheme.colorScheme.outlineVariant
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
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = alarm.categoryEnum.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = if (alarm.leadMinutes == 0) "At exact start" else "${alarm.leadMinutes}m before",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = alarm.targetName,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Alert: ${VedicAstronomyEngine.formatDateTime(alarm.triggerEpochMillis, tzId)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Starts: ${VedicAstronomyEngine.formatDateTime(alarm.transitionEpochMillis, tzId)} • ${alarm.cityName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (alarm.note.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = alarm.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Switch(
                    checked = alarm.enabled,
                    onCheckedChange = { onToggle() },
                    modifier = Modifier.testTag("toggle_alarm_${alarm.id}")
                )
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_alarm_${alarm.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete alarm for ${alarm.targetName}",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun UpcomingTransitionRow(
    transition: UpcomingTransition,
    tzId: String,
    alreadyArmed: Boolean,
    onArm: () -> Unit
) {
    EditorialCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "UPCOMING ${transition.category.label.uppercase()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = transition.targetName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "From ${transition.previousName} • ${VedicAstronomyEngine.formatDateTime(transition.transitionEpochMillis, tzId)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(10.dp))
            if (alreadyArmed) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(100.dp))
                        .background(MaterialTheme.colorScheme.tertiaryContainer)
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.NotificationsActive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Armed",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            } else {
                OutlinedButton(
                    onClick = onArm,
                    shape = RoundedCornerShape(100.dp),
                    modifier = Modifier.testTag("arm_upcoming_${transition.category.name.lowercase()}_${transition.targetIndex}")
                ) {
                    Text("Arm 15m", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AlarmComposerSheet(
    tzId: String,
    onDismiss: () -> Unit,
    onConfirm: (
        category: AlarmCategory,
        targetIndex: Int,
        targetName: String,
        leadMinutes: Int,
        repeatNext: Boolean,
        note: String,
        transitionMillis: Long
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedCategory by remember { mutableStateOf(AlarmCategory.NAKSHATRA) }
    var selectedTargetIndex by remember { mutableIntStateOf(0) }
    var selectedLeadMinutes by remember { mutableIntStateOf(15) }
    var repeatNext by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }

    val options: List<String> = when (selectedCategory) {
        AlarmCategory.NAKSHATRA -> VedicConstants.NAKSHATRAS.map { it.name }
        AlarmCategory.RASHI -> VedicConstants.RASHIS.map { "${it.sanskritName} (${it.englishName})" }
        AlarmCategory.KARANA -> VedicConstants.KARANA_NAMES
    }
    val safeIndex = selectedTargetIndex.coerceIn(0, options.lastIndex)
    val selectedLabel = when (selectedCategory) {
        AlarmCategory.NAKSHATRA -> VedicConstants.NAKSHATRAS[safeIndex].name
        AlarmCategory.RASHI -> VedicConstants.RASHIS[safeIndex].sanskritName
        AlarmCategory.KARANA -> VedicConstants.KARANA_NAMES[safeIndex]
    }

    val nextTransitionMillis = remember(selectedCategory, safeIndex) {
        VedicAstronomyEngine.findNextTransition(
            category = selectedCategory,
            targetIndex = safeIndex,
            fromEpochMillis = System.currentTimeMillis()
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Create Panchang Alarm",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            // Category Switcher
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AlarmCategory.entries.forEach { cat ->
                    PillChip(
                        label = cat.label,
                        selected = selectedCategory == cat,
                        onClick = {
                            selectedCategory = cat
                            selectedTargetIndex = 0
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("composer_cat_${cat.name.lowercase()}")
                    )
                }
            }

            // Target Picker Grid
            Text(
                text = "Select Upcoming ${selectedCategory.label}",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                options.forEachIndexed { idx, label ->
                    PillChip(
                        label = label,
                        selected = safeIndex == idx,
                        onClick = { selectedTargetIndex = idx }
                    )
                }
            }

            // Live Preview Card
            EditorialCard(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            ) {
                Text(
                    text = "NEXT CALCULATED ONSET",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "$selectedLabel ${selectedCategory.label}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = VedicAstronomyEngine.formatDateTime(nextTransitionMillis, tzId),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Lead time pills
            Text(
                text = "Notify Me",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0 to "At start", 15 to "15m prior", 30 to "30m prior", 60 to "1h prior").forEach { (min, lbl) ->
                    PillChip(
                        label = lbl,
                        selected = selectedLeadMinutes == min,
                        onClick = { selectedLeadMinutes = min },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { if (it.length <= 160) note = it },
                label = { Text("Optional Reminder Note") },
                placeholder = { Text("e.g., Sankalpa, Puja, or Muhurat start") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("alarm_note_input")
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Checkbox(
                    checked = repeatNext,
                    onCheckedChange = { repeatNext = it }
                )
                Text(
                    text = "Mark as recurring preference for future cycles",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Button(
                onClick = {
                    onConfirm(
                        selectedCategory,
                        safeIndex,
                        selectedLabel,
                        selectedLeadMinutes,
                        repeatNext,
                        note,
                        nextTransitionMillis
                    )
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_save_alarm_button")
            ) {
                Text("Schedule & Sync Alarm", style = MaterialTheme.typography.titleMedium)
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
