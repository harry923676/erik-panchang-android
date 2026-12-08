package com.example.ui.screens

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.firebase.SavedKundaliDoc
import com.example.domain.panchang.CityLocation
import com.example.domain.panchang.KundaliChart
import com.example.domain.panchang.VedicAstronomyEngine
import com.example.domain.panchang.VedicConstants
import com.example.ui.components.EditorialCard
import com.example.ui.components.PillChip
import com.example.ui.components.SectionHeader
import com.example.viewmodel.ErikPanchangUiState
import java.util.Calendar
import java.util.TimeZone

private enum class KundaliSubTab(val label: String) {
    CHART("Birth Chart"),
    MATCH("Guna Milan"),
    SAVED("Saved")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KundaliSection(
    uiState: ErikPanchangUiState,
    onSaveKundali: (KundaliChart) -> Unit,
    onDeleteKundali: (String) -> Unit
) {
    var subTab by remember { mutableStateOf(KundaliSubTab.CHART) }
    var personName by remember { mutableStateOf("My Janma Kundali") }
    var birthYear by remember { mutableIntStateOf(1996) }
    var birthMonth by remember { mutableIntStateOf(8) }
    var birthDay by remember { mutableIntStateOf(15) }
    var birthHour by remember { mutableIntStateOf(10) }
    var birthMinute by remember { mutableIntStateOf(30) }
    var birthCity by remember { mutableStateOf(uiState.activeCity) }
    var useNorthStyle by remember { mutableStateOf(true) }

    var showBirthDatePicker by remember { mutableStateOf(false) }
    var showBirthTimePicker by remember { mutableStateOf(false) }
    var showCityMenu by remember { mutableStateOf(false) }

    // Partner defaults for Guna Milan
    var partnerName by remember { mutableStateOf("Partner") }
    var partnerYear by remember { mutableIntStateOf(1997) }
    var partnerMonth by remember { mutableIntStateOf(11) }
    var partnerDay by remember { mutableIntStateOf(20) }
    var partnerHour by remember { mutableIntStateOf(14) }
    var partnerMinute by remember { mutableIntStateOf(15) }
    var showPartnerDatePicker by remember { mutableStateOf(false) }

    val primaryChart = remember(personName, birthYear, birthMonth, birthDay, birthHour, birthMinute, birthCity) {
        val cal = Calendar.getInstance(TimeZone.getTimeZone(birthCity.timeZoneId)).apply {
            set(birthYear, birthMonth - 1, birthDay, birthHour, birthMinute, 0)
            set(Calendar.MILLISECOND, 0)
        }
        VedicAstronomyEngine.computeKundali(personName, cal.timeInMillis, birthCity)
    }

    val partnerChart = remember(partnerName, partnerYear, partnerMonth, partnerDay, partnerHour, partnerMinute, birthCity) {
        val cal = Calendar.getInstance(TimeZone.getTimeZone(birthCity.timeZoneId)).apply {
            set(partnerYear, partnerMonth - 1, partnerDay, partnerHour, partnerMinute, 0)
            set(Calendar.MILLISECOND, 0)
        }
        VedicAstronomyEngine.computeKundali(partnerName, cal.timeInMillis, birthCity)
    }

    if (showBirthDatePicker) {
        val initMillis = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(birthYear, birthMonth - 1, birthDay, 12, 0, 0)
        }.timeInMillis
        val state = rememberDatePickerState(initialSelectedDateMillis = initMillis)
        DatePickerDialog(
            onDismissRequest = { showBirthDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { ms ->
                        val c = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = ms }
                        birthYear = c.get(Calendar.YEAR)
                        birthMonth = c.get(Calendar.MONTH) + 1
                        birthDay = c.get(Calendar.DAY_OF_MONTH)
                    }
                    showBirthDatePicker = false
                }) { Text("Set Date") }
            },
            dismissButton = { TextButton(onClick = { showBirthDatePicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = state) }
    }

    if (showPartnerDatePicker) {
        val initMillis = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(partnerYear, partnerMonth - 1, partnerDay, 12, 0, 0)
        }.timeInMillis
        val state = rememberDatePickerState(initialSelectedDateMillis = initMillis)
        DatePickerDialog(
            onDismissRequest = { showPartnerDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { ms ->
                        val c = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = ms }
                        partnerYear = c.get(Calendar.YEAR)
                        partnerMonth = c.get(Calendar.MONTH) + 1
                        partnerDay = c.get(Calendar.DAY_OF_MONTH)
                    }
                    showPartnerDatePicker = false
                }) { Text("Set Date") }
            },
            dismissButton = { TextButton(onClick = { showPartnerDatePicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = state) }
    }

    if (showBirthTimePicker) {
        val timeState = rememberTimePickerState(initialHour = birthHour, initialMinute = birthMinute, is24Hour = false)
        Dialog(onDismissRequest = { showBirthTimePicker = false }) {
            EditorialCard(containerColor = MaterialTheme.colorScheme.background) {
                Text("Select Birth Time", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                TimePicker(state = timeState)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { showBirthTimePicker = false }) { Text("Cancel") }
                    TextButton(onClick = {
                        birthHour = timeState.hour
                        birthMinute = timeState.minute
                        showBirthTimePicker = false
                    }) { Text("Confirm") }
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KundaliSubTab.entries.forEach { t ->
                    PillChip(
                        label = if (t == KundaliSubTab.SAVED) "Saved (${uiState.savedKundalis.size})" else t.label,
                        selected = subTab == t,
                        onClick = { subTab = t },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kundali_tab_${t.name.lowercase()}")
                    )
                }
            }
        }

        when (subTab) {
            KundaliSubTab.CHART -> {
                item {
                    EditorialCard {
                        Text(
                            text = "BIRTH DETAILS (LAHIRI SIDEREAL)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = personName,
                            onValueChange = { if (it.length <= 80) personName = it },
                            label = { Text("Name") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("kundali_name_input")
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { showBirthDatePicker = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("kundali_date_button")
                            ) {
                                Text(String.format("%02d/%02d/%04d", birthDay, birthMonth, birthYear))
                            }
                            OutlinedButton(
                                onClick = { showBirthTimePicker = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("kundali_time_button")
                            ) {
                                val amPm = if (birthHour >= 12) "PM" else "AM"
                                val h12 = if (birthHour % 12 == 0) 12 else birthHour % 12
                                Text(String.format("%02d:%02d %s", h12, birthMinute, amPm))
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Box {
                            OutlinedButton(
                                onClick = { showCityMenu = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Place: ${birthCity.name}, ${birthCity.region}")
                            }
                            DropdownMenu(
                                expanded = showCityMenu,
                                onDismissRequest = { showCityMenu = false }
                            ) {
                                VedicConstants.CITY_CATALOG.take(20).forEach { c ->
                                    DropdownMenuItem(
                                        text = { Text("${c.name} (${c.region})") },
                                        onClick = {
                                            birthCity = c
                                            showCityMenu = false
                                        }
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { onSaveKundali(primaryChart) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_kundali_button")
                        ) {
                            Icon(Icons.Outlined.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Save Chart to Cloud")
                        }
                    }
                }

                // Chart Summary
                item {
                    EditorialCard(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            KundaliStat("Lagna", primaryChart.lagnaName, Modifier.weight(1f))
                            KundaliStat("Moon Rashi", primaryChart.moonRashiName, Modifier.weight(1f))
                            KundaliStat(
                                "Nakshatra",
                                "${primaryChart.birthNakshatraName} P${primaryChart.birthNakshatraPada}",
                                Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Interactive North / South Indian Canvas Chart
                item {
                    EditorialCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Lagna Chart", style = MaterialTheme.typography.headlineSmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                PillChip(
                                    label = "North",
                                    selected = useNorthStyle,
                                    onClick = { useNorthStyle = true }
                                )
                                PillChip(
                                    label = "South",
                                    selected = !useNorthStyle,
                                    onClick = { useNorthStyle = false }
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        if (useNorthStyle) {
                            NorthIndianKundaliCanvas(chart = primaryChart)
                        } else {
                            SouthIndianKundaliCanvas(chart = primaryChart)
                        }
                    }
                }

                // Graha Positions Table
                item {
                    SectionHeader(
                        title = "Planetary Positions (Graha)",
                        subtitle = "Ayanamsha: ${String.format("%.2f", primaryChart.ayanamshaDeg)}° Lahiri"
                    )
                }

                item {
                    EditorialCard {
                        primaryChart.grahas.forEachIndexed { idx, g ->
                            if (idx > 0) HorizontalDivider(
                                modifier = Modifier.padding(vertical = 8.dp),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${g.name}${if (g.isRetrograde) " (R)" else ""}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${g.nakshatraName} • Pada ${g.pada}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "${g.rashiName} ${String.format("%.1f", g.degreeInSign)}°",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "House ${g.houseNumber}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            KundaliSubTab.MATCH -> {
                item {
                    EditorialCard {
                        Text(
                            text = "ASHTAKOOTA GUNA MILAN (36 POINTS)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Comparing ${primaryChart.personName} (${primaryChart.moonRashiName} • ${primaryChart.birthNakshatraName}) with partner:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = partnerName,
                                onValueChange = { if (it.length <= 50) partnerName = it },
                                label = { Text("Partner Name") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = { showPartnerDatePicker = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .align(Alignment.CenterVertically)
                                    .height(54.dp)
                            ) {
                                Text(String.format("%02d/%02d/%04d", partnerDay, partnerMonth, partnerYear))
                            }
                        }
                    }
                }

                val milan = VedicAstronomyEngine.computeGunaMilan(primaryChart, partnerChart)
                item {
                    EditorialCard(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = milan.verdict,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${partnerChart.personName}: ${partnerChart.moonRashiName} • ${partnerChart.birthNakshatraName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${String.format("%.1f", milan.totalObtained)} / 36",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { (milan.totalObtained / milan.totalMaximum).toFloat().coerceIn(0f, 1f) },
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(100.dp))
                        )
                    }
                }

                item {
                    EditorialCard {
                        milan.kootas.forEachIndexed { idx, k ->
                            if (idx > 0) HorizontalDivider(
                                modifier = Modifier.padding(vertical = 8.dp),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(k.name, style = MaterialTheme.typography.titleSmall)
                                    Text(k.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    text = "${String.format("%.1f", k.obtained)} / ${k.maximum.toInt()}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            KundaliSubTab.SAVED -> {
                if (uiState.savedKundalis.isEmpty()) {
                    item {
                        EditorialCard {
                            Text(
                                text = "No saved birth charts yet. Generate a chart in the Birth Chart tab and tap 'Save Chart to Cloud'.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(uiState.savedKundalis, key = { it.id }) { saved ->
                        SavedKundaliRow(
                            doc = saved,
                            onLoad = {
                                personName = saved.personName
                                val tz = TimeZone.getTimeZone(saved.birthTimeZoneId.ifBlank { "Asia/Kolkata" })
                                val c = Calendar.getInstance(tz).apply { timeInMillis = saved.birthEpochMillis }
                                birthYear = c.get(Calendar.YEAR)
                                birthMonth = c.get(Calendar.MONTH) + 1
                                birthDay = c.get(Calendar.DAY_OF_MONTH)
                                birthHour = c.get(Calendar.HOUR_OF_DAY)
                                birthMinute = c.get(Calendar.MINUTE)
                                birthCity = CityLocation(
                                    saved.cityName,
                                    "",
                                    saved.latitude,
                                    saved.longitude,
                                    saved.birthTimeZoneId.ifBlank { "Asia/Kolkata" }
                                )
                                subTab = KundaliSubTab.CHART
                            },
                            onDelete = { onDeleteKundali(saved.id) }
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun KundaliStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun SavedKundaliRow(
    doc: SavedKundaliDoc,
    onLoad: () -> Unit,
    onDelete: () -> Unit
) {
    EditorialCard(onClick = onLoad) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(doc.personName, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Lagna: ${doc.lagnaSign} • Moon: ${doc.moonSign} • ${doc.nakshatraName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "${doc.cityName} • ${VedicAstronomyEngine.formatDateTime(doc.birthEpochMillis, doc.birthTimeZoneId.ifBlank { "Asia/Kolkata" })}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete saved chart",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun NorthIndianKundaliCanvas(chart: KundaliChart) {
    val strokeColor = MaterialTheme.colorScheme.primary
    val textColor = MaterialTheme.colorScheme.onSurface.toArgb()
    val signColor = MaterialTheme.colorScheme.primary.toArgb()
    val planetsByHouse = remember(chart) {
        chart.grahas.groupBy { it.houseNumber }.mapValues { (_, list) ->
            list.joinToString(" ") { it.shortCode }
        }
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .padding(4.dp)
    ) {
        val w = size.width
        val h = size.height
        val stroke = 2.dp.toPx()

        // Outer square
        drawLine(strokeColor, Offset(0f, 0f), Offset(w, 0f), stroke)
        drawLine(strokeColor, Offset(w, 0f), Offset(w, h), stroke)
        drawLine(strokeColor, Offset(w, h), Offset(0f, h), stroke)
        drawLine(strokeColor, Offset(0f, h), Offset(0f, 0f), stroke)

        // Diagonals
        drawLine(strokeColor, Offset(0f, 0f), Offset(w, h), stroke)
        drawLine(strokeColor, Offset(w, 0f), Offset(0f, h), stroke)

        // Inner diamond connecting midpoints
        drawLine(strokeColor, Offset(w / 2, 0f), Offset(w, h / 2), stroke)
        drawLine(strokeColor, Offset(w, h / 2), Offset(w / 2, h), stroke)
        drawLine(strokeColor, Offset(w / 2, h), Offset(0f, h / 2), stroke)
        drawLine(strokeColor, Offset(0f, h / 2), Offset(w / 2, 0f), stroke)

        // Approximate normalized centers for houses 1..12 in North Indian Diamond Chart
        val houseCenters = listOf(
            Offset(0.50f, 0.25f), // 1 (Top diamond)
            Offset(0.25f, 0.11f), // 2
            Offset(0.11f, 0.25f), // 3
            Offset(0.25f, 0.50f), // 4
            Offset(0.11f, 0.75f), // 5
            Offset(0.25f, 0.89f), // 6
            Offset(0.50f, 0.75f), // 7
            Offset(0.75f, 0.89f), // 8
            Offset(0.89f, 0.75f), // 9
            Offset(0.75f, 0.50f), // 10
            Offset(0.89f, 0.25f), // 11
            Offset(0.75f, 0.11f)  // 12
        )

        val numPaint = Paint().apply {
            isAntiAlias = true
            color = signColor
            textSize = 11.dp.toPx()
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        val planetPaint = Paint().apply {
            isAntiAlias = true
            color = textColor
            textSize = 11.dp.toPx()
            textAlign = Paint.Align.CENTER
        }

        drawIntoCanvas { canvas ->
            houseCenters.forEachIndexed { idx, frac ->
                val house = idx + 1
                val signNumber = ((chart.lagnaRashiIndex + idx) % 12) + 1
                val cx = frac.x * w
                val cy = frac.y * h
                val label = if (house == 1) "$signNumber (Asc)" else "$signNumber"
                canvas.nativeCanvas.drawText(label, cx, cy - 4.dp.toPx(), numPaint)
                val pText = planetsByHouse[house].orEmpty()
                if (pText.isNotEmpty()) {
                    canvas.nativeCanvas.drawText(pText, cx, cy + 12.dp.toPx(), planetPaint)
                }
            }
        }
    }
}

@Composable
private fun SouthIndianKundaliCanvas(chart: KundaliChart) {
    val strokeColor = MaterialTheme.colorScheme.primary
    val textColor = MaterialTheme.colorScheme.onSurface.toArgb()
    val signColor = MaterialTheme.colorScheme.primary.toArgb()
    val planetsBySign = remember(chart) {
        chart.grahas.groupBy { it.rashiIndex }.mapValues { (_, list) ->
            list.joinToString(" ") { it.shortCode }
        }
    }

    // Fixed sign positions (col, row) in 4x4 South Indian chart for rashiIndex 0(Mesha)..11(Meena)
    val signCells = listOf(
        1 to 0, // Mesha
        2 to 0, // Vrishabha
        3 to 0, // Mithuna
        3 to 1, // Karka
        3 to 2, // Simha
        3 to 3, // Kanya
        2 to 3, // Tula
        1 to 3, // Vrishchika
        0 to 3, // Dhanu
        0 to 2, // Makara
        0 to 1, // Kumbha
        0 to 0  // Meena
    )

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .padding(4.dp)
    ) {
        val w = size.width
        val h = size.height
        val cellW = w / 4f
        val cellH = h / 4f
        val stroke = 2.dp.toPx()

        // Outer box & 4x4 perimeter grid
        for (i in 0..4) {
            drawLine(strokeColor, Offset(i * cellW, 0f), Offset(i * cellW, h), stroke)
            drawLine(strokeColor, Offset(0f, i * cellH), Offset(w, i * cellH), stroke)
        }
        // Clear center 2x2 lines visually by covering inner box with background
        val signPaint = Paint().apply {
            isAntiAlias = true
            color = signColor
            textSize = 10.dp.toPx()
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        val planetPaint = Paint().apply {
            isAntiAlias = true
            color = textColor
            textSize = 11.dp.toPx()
            textAlign = Paint.Align.CENTER
        }

        drawIntoCanvas { canvas ->
            signCells.forEachIndexed { rashiIdx, (col, row) ->
                val cx = col * cellW + cellW / 2f
                val cy = row * cellH + cellH / 2f
                val shortSign = VedicConstants.RASHIS[rashiIdx].sanskritName.take(4)
                val header = if (rashiIdx == chart.lagnaRashiIndex) "$shortSign • Asc" else shortSign
                canvas.nativeCanvas.drawText(header, cx, cy - 6.dp.toPx(), signPaint)
                val pText = planetsBySign[rashiIdx].orEmpty()
                if (pText.isNotEmpty()) {
                    canvas.nativeCanvas.drawText(pText, cx, cy + 12.dp.toPx(), planetPaint)
                }
            }
            canvas.nativeCanvas.drawText("Rashi Chart", w / 2f, h / 2f - 4.dp.toPx(), signPaint)
            canvas.nativeCanvas.drawText(chart.personName.take(16), w / 2f, h / 2f + 14.dp.toPx(), planetPaint)
        }
    }
}
