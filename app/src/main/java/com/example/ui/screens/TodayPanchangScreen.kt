package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AlarmAdd
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.firebase.AlarmCategory
import com.example.data.firebase.LunarTradition
import com.example.domain.panchang.DailyPanchang
import com.example.domain.panchang.PanchangLimb
import com.example.domain.panchang.TimeWindow
import com.example.domain.panchang.VedicAstronomyEngine
import com.example.ui.components.CircularIconAction
import com.example.ui.components.EditorialCard
import com.example.ui.components.QualityBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.LocalPanchangColors
import com.example.viewmodel.ErikPanchangUiState
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayPanchangScreen(
    uiState: ErikPanchangUiState,
    onStepDay: (Int) -> Unit,
    onGoToToday: () -> Unit,
    onSelectDate: (Int, Int, Int) -> Unit,
    onOpenLocationPicker: () -> Unit,
    onToggleTradition: () -> Unit,
    onOpenSettings: () -> Unit,
    onQuickAlarm: (category: AlarmCategory, targetIndex: Int, targetName: String, transitionMillis: Long) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val panchang = uiState.dailyPanchang
    val tzId = panchang.city.timeZoneId
    var showDatePicker by remember { mutableStateOf(false) }

    if (showDatePicker) {
        val initMillis = remember(uiState.selectedYear, uiState.selectedMonth, uiState.selectedDay) {
            Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                set(uiState.selectedYear, uiState.selectedMonth - 1, uiState.selectedDay, 12, 0, 0)
            }.timeInMillis
        }
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val c = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = millis }
                            onSelectDate(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))
                        }
                        showDatePicker = false
                    }
                ) { Text("Select") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Editorial Top Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ERIK-PANCHANG",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onOpenLocationPicker)
                            .padding(vertical = 2.dp)
                            .testTag("location_picker_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = "Active city",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = panchang.city.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .clip(RoundedCornerShape(100.dp))
                            .clickable(onClick = onToggleTradition)
                            .testTag("tradition_switcher_pill")
                    ) {
                        Text(
                            text = uiState.tradition.shortLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }

                    CircularIconAction(
                        icon = Icons.Outlined.Settings,
                        contentDescription = "Settings and account",
                        onClick = onOpenSettings,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("open_settings_button")
                    )
                }
            }
        }

        // Date Stepper Bar
        item {
            EditorialCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    CircularIconAction(
                        icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous day",
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onStepDay(-1)
                        },
                        modifier = Modifier.testTag("prev_day_button")
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showDatePicker = true }
                            .padding(vertical = 4.dp)
                            .testTag("date_picker_trigger")
                    ) {
                        Text(
                            text = VedicAstronomyEngine.formatFullDate(
                                panchang.year,
                                panchang.month,
                                panchang.day
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${panchang.lunarMonthName} • ${panchang.paksha}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Today",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(100.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                                    .clickable(onClick = onGoToToday)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                                    .testTag("jump_today_pill")
                            )
                        }
                    }

                    CircularIconAction(
                        icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next day",
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onStepDay(1)
                        },
                        modifier = Modifier.testTag("next_day_button")
                    )
                }
            }
        }

        // Hero Solar & Lunar Celestial Card
        item {
            SunMoonHeroCard(panchang = panchang)
        }

        // Festivals happening today (if any)
        if (panchang.festivals.isNotEmpty()) {
            item {
                EditorialCard(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                ) {
                    Text(
                        text = "OBSERVANCES TODAY",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(8.dp))
                    panchang.festivals.forEachIndexed { idx, fest ->
                        if (idx > 0) HorizontalDivider(
                            modifier = Modifier.padding(vertical = 8.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        Text(
                            text = fest.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = fest.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Core Panchang Limbs with One-Tap Alarm Triggers
        item {
            SectionHeader(
                title = "Panchang Limbs",
                subtitle = "Tap the bell icon on Nakshatra, Rashi, or Karana to arm an alarm"
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LimbCard(
                    label = "TITHI",
                    limb = panchang.tithi,
                    tzId = tzId,
                    modifier = Modifier.weight(1f)
                )
                LimbCard(
                    label = "NAKSHATRA",
                    limb = panchang.nakshatra,
                    tzId = tzId,
                    onAlarmClick = {
                        onQuickAlarm(
                            AlarmCategory.NAKSHATRA,
                            panchang.nakshatra.nextIndex,
                            panchang.nakshatra.nextName,
                            panchang.nakshatra.endEpochMillis
                        )
                    },
                    alarmTag = "quick_alarm_nakshatra",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LimbCard(
                    label = "MOON RASHI",
                    limb = panchang.moonRashi,
                    tzId = tzId,
                    onAlarmClick = {
                        onQuickAlarm(
                            AlarmCategory.RASHI,
                            panchang.moonRashi.nextIndex,
                            panchang.moonRashi.nextName,
                            panchang.moonRashi.endEpochMillis
                        )
                    },
                    alarmTag = "quick_alarm_rashi",
                    modifier = Modifier.weight(1f)
                )
                LimbCard(
                    label = "KARANA",
                    limb = panchang.karana,
                    tzId = tzId,
                    extraLine = "Then ${panchang.secondKarana.name} till ${VedicAstronomyEngine.formatTime(panchang.secondKarana.endEpochMillis, tzId)}",
                    onAlarmClick = {
                        onQuickAlarm(
                            AlarmCategory.KARANA,
                            panchang.karana.nextIndex,
                            panchang.karana.nextName,
                            panchang.karana.endEpochMillis
                        )
                    },
                    alarmTag = "quick_alarm_karana",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LimbCard(
                    label = "YOGA",
                    limb = panchang.yoga,
                    tzId = tzId,
                    modifier = Modifier.weight(1f)
                )
                EditorialCard(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SURYA & VARA",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = panchang.sunRashi.name,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Sun Sign • ${panchang.sunRashi.detail}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "${panchang.varaName} • Shool: ${panchang.dishaShool}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Auspicious & Inauspicious Windows
        item {
            Spacer(Modifier.height(2.dp))
            SectionHeader(
                title = "Auspicious & Caution Windows",
                subtitle = "Calculated for ${panchang.city.name} solar day"
            )
        }

        item {
            EditorialCard {
                val windows = listOf(
                    panchang.brahmaMuhurta,
                    panchang.abhijitMuhurat,
                    panchang.amritKalam,
                    panchang.vijayaMuhurat,
                    panchang.godhuliMuhurat,
                    panchang.rahuKalam,
                    panchang.yamaganda,
                    panchang.gulikaiKalam,
                    panchang.durMuhurat
                )
                windows.forEachIndexed { idx, w ->
                    if (idx > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 10.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                    }
                    TimingRow(window = w, tzId = tzId)
                }
            }
        }

        // Samvat & Calendar Metadata Card
        item {
            EditorialCard(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MetaCell("Vikram Samvat", "${panchang.vikramSamvat}", Modifier.weight(1f))
                    MetaCell("Shaka Samvat", "${panchang.shakaSamvat}", Modifier.weight(1f))
                    MetaCell("Ritu", panchang.rituName.substringBefore(" "), Modifier.weight(1f))
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun SunMoonHeroCard(panchang: DailyPanchang) {
    val tzId = panchang.city.timeZoneId
    val now = System.currentTimeMillis()
    val rawProgress = if (panchang.sunsetMillis > panchang.sunriseMillis) {
        ((now - panchang.sunriseMillis).toFloat() / (panchang.sunsetMillis - panchang.sunriseMillis).toFloat())
            .coerceIn(0f, 1f)
    } else 0.5f
    val animProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(durationMillis = 600),
        label = "sunProgress"
    )
    val primaryColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.outlineVariant
    val goldColor = LocalPanchangColors.current.goldAccent

    EditorialCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = panchang.tithi.name,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${panchang.nakshatra.name} (${panchang.nakshatra.detail})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            // Lunar phase badge
            Column(horizontalAlignment = Alignment.End) {
                val illumPct = (panchang.moonIlluminationFraction * 100).toInt()
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.NightsStay,
                        contentDescription = "Moon phase $illumPct percent",
                        tint = goldColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${if (panchang.isWaxing) "Waxing" else "Waning"} $illumPct%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // Solar Horizon Arc Canvas
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(78.dp)
        ) {
            val padX = 24.dp.toPx()
            val arcWidth = size.width - padX * 2
            val arcRadius = (arcWidth / 2f).coerceAtMost(size.height - 14.dp.toPx())
            val centerX = size.width / 2f
            val baseY = size.height - 10.dp.toPx()

            // Horizon line
            drawLine(
                color = trackColor,
                start = Offset(padX - 8.dp.toPx(), baseY),
                end = Offset(size.width - padX + 8.dp.toPx(), baseY),
                strokeWidth = 1.5.dp.toPx()
            )

            // Full track semicircle
            val topLeft = Offset(centerX - arcRadius, baseY - arcRadius)
            val arcSize = Size(arcRadius * 2, arcRadius * 2)
            drawArc(
                color = trackColor,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )

            // Elapsed terracotta arc
            drawArc(
                color = primaryColor,
                startAngle = 180f,
                sweepAngle = 180f * animProgress,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
            )

            // Sun position dot
            val theta = PI * (1.0 - animProgress)
            val sunX = centerX + (arcRadius * cos(theta)).toFloat()
            val sunY = baseY - (arcRadius * sin(theta)).toFloat()
            drawCircle(
                color = primaryColor.copy(alpha = 0.22f),
                radius = 11.dp.toPx(),
                center = Offset(sunX, sunY)
            )
            drawCircle(
                color = primaryColor,
                radius = 6.dp.toPx(),
                center = Offset(sunX, sunY)
            )
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            SunMoonTimeStat(
                icon = Icons.Outlined.WbSunny,
                label = "Sunrise",
                value = VedicAstronomyEngine.formatTime(panchang.sunriseMillis, tzId)
            )
            SunMoonTimeStat(
                icon = Icons.Outlined.WbSunny,
                label = "Sunset",
                value = VedicAstronomyEngine.formatTime(panchang.sunsetMillis, tzId)
            )
            SunMoonTimeStat(
                icon = Icons.Outlined.NightsStay,
                label = "Moonrise",
                value = VedicAstronomyEngine.formatTime(panchang.moonriseMillis, tzId)
            )
            SunMoonTimeStat(
                icon = Icons.Outlined.NightsStay,
                label = "Moonset",
                value = VedicAstronomyEngine.formatTime(panchang.moonsetMillis, tzId)
            )
        }
    }
}

@Composable
private fun SunMoonTimeStat(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(14.dp)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun LimbCard(
    label: String,
    limb: PanchangLimb,
    tzId: String,
    modifier: Modifier = Modifier,
    extraLine: String? = null,
    onAlarmClick: (() -> Unit)? = null,
    alarmTag: String = ""
) {
    EditorialCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
            if (onAlarmClick != null) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f))
                        .clickable(onClick = onAlarmClick)
                        .testTag(alarmTag),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AlarmAdd,
                        contentDescription = "Set alarm for upcoming ${limb.nextName}",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = limb.name,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (limb.detail.isNotBlank()) {
            Text(
                text = limb.detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Upto ${VedicAstronomyEngine.formatTime(limb.endEpochMillis, tzId)}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Next: ${limb.nextName}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!extraLine.isNullOrBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = extraLine,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TimingRow(window: TimeWindow, tzId: String) {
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
                    text = window.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                QualityBadge(quality = window.quality)
            }
            if (window.subtitle.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = window.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = "${VedicAstronomyEngine.formatTime(window.startEpochMillis, tzId)}\n${VedicAstronomyEngine.formatTime(window.endEpochMillis, tzId)}",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun MetaCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
