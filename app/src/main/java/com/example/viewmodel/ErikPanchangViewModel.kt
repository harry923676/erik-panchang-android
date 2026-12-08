package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alarms.PanchangAlarmScheduler
import com.example.data.firebase.AlarmCategory
import com.example.data.firebase.AppThemeMode
import com.example.data.firebase.DevotionalBookmarkDoc
import com.example.data.firebase.LunarTradition
import com.example.data.firebase.PanchangAlarmDoc
import com.example.data.firebase.PanchangCloudRepository
import com.example.data.firebase.SavedKundaliDoc
import com.example.data.firebase.SavedLocationDoc
import com.example.domain.devotional.DevotionalText
import com.example.domain.panchang.CalendarDayCell
import com.example.domain.panchang.CityLocation
import com.example.domain.panchang.DailyPanchang
import com.example.domain.panchang.EventMuhuratItem
import com.example.domain.panchang.FestivalItem
import com.example.domain.panchang.KundaliChart
import com.example.domain.panchang.UpcomingTransition
import com.example.domain.panchang.VedicAstronomyEngine
import com.example.domain.panchang.VedicConstants
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.hypot

data class ErikPanchangUiState(
    val selectedYear: Int,
    val selectedMonth: Int,
    val selectedDay: Int,
    val calendarYear: Int,
    val calendarMonth: Int,
    val activeCity: CityLocation = VedicConstants.DEFAULT_CITY,
    val tradition: LunarTradition = LunarTradition.PURNIMANTA,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val dailyPanchang: DailyPanchang,
    val monthGridCells: List<CalendarDayCell> = emptyList(),
    val monthFestivals: List<FestivalItem> = emptyList(),
    val upcomingTransitions: List<UpcomingTransition> = emptyList(),
    val eventMuhurats: List<EventMuhuratItem> = emptyList(),
    val alarms: List<PanchangAlarmDoc> = emptyList(),
    val savedLocations: List<SavedLocationDoc> = emptyList(),
    val savedKundalis: List<SavedKundaliDoc> = emptyList(),
    val bookmarks: List<DevotionalBookmarkDoc> = emptyList(),
    val isComputing: Boolean = false,
    val syncError: String? = null,
    val snackbarMessage: String? = null
) {
    val bookmarkedItemIds: Set<String>
        get() = bookmarks.map { it.itemId }.toSet()
}

class ErikPanchangViewModel(
    private val appContext: Context,
    private val repository: PanchangCloudRepository
) : ViewModel() {

    private val initialCal = Calendar.getInstance(TimeZone.getTimeZone(VedicConstants.DEFAULT_CITY.timeZoneId))
    private val initYear = initialCal.get(Calendar.YEAR)
    private val initMonth = initialCal.get(Calendar.MONTH) + 1
    private val initDay = initialCal.get(Calendar.DAY_OF_MONTH)

    private val _uiState = MutableStateFlow(
        ErikPanchangUiState(
            selectedYear = initYear,
            selectedMonth = initMonth,
            selectedDay = initDay,
            calendarYear = initYear,
            calendarMonth = initMonth,
            dailyPanchang = VedicAstronomyEngine.computeDailyPanchang(
                initYear,
                initMonth,
                initDay,
                VedicConstants.DEFAULT_CITY,
                LunarTradition.PURNIMANTA
            )
        )
    )
    val uiState: StateFlow<ErikPanchangUiState> = _uiState.asStateFlow()

    init {
        recomputeAllDerivedData()
        observeCloudStreams()
    }

    private fun observeCloudStreams() {
        viewModelScope.launch {
            repository.observePreferences()
                .catch { error -> handleStreamException(error, "Unable to sync preferences") }
                .collect { prefs ->
                    if (prefs != null) {
                        val city = CityLocation(
                            name = prefs.cityName.ifBlank { VedicConstants.DEFAULT_CITY.name },
                            region = prefs.region,
                            latitude = prefs.latitude,
                            longitude = prefs.longitude,
                            timeZoneId = prefs.timeZoneId.ifBlank { "Asia/Kolkata" }
                        )
                        val tradition = LunarTradition.fromRaw(prefs.tradition)
                        val themeMode = AppThemeMode.fromRaw(prefs.themeMode)
                        val changed = city != _uiState.value.activeCity || tradition != _uiState.value.tradition
                        _uiState.update {
                            it.copy(
                                activeCity = city,
                                tradition = tradition,
                                themeMode = themeMode,
                                syncError = null
                            )
                        }
                        if (changed) recomputeAllDerivedData()
                    }
                }
        }

        viewModelScope.launch {
            repository.observeAlarms()
                .catch { error -> handleStreamException(error, "Unable to sync Panchang alarms") }
                .collect { alarms ->
                    _uiState.update { it.copy(alarms = alarms, syncError = null) }
                    PanchangAlarmScheduler.syncAllAlarms(appContext, alarms)
                }
        }

        viewModelScope.launch {
            repository.observeSavedLocations()
                .catch { error -> handleStreamException(error, "Unable to sync saved cities") }
                .collect { locations ->
                    _uiState.update { it.copy(savedLocations = locations) }
                }
        }

        viewModelScope.launch {
            repository.observeSavedKundalis()
                .catch { error -> handleStreamException(error, "Unable to sync saved Kundalis") }
                .collect { kundalis ->
                    _uiState.update { it.copy(savedKundalis = kundalis) }
                }
        }

        viewModelScope.launch {
            repository.observeBookmarks()
                .catch { error -> handleStreamException(error, "Unable to sync bookmarks") }
                .collect { bookmarks ->
                    _uiState.update { it.copy(bookmarks = bookmarks) }
                }
        }
    }

    private fun handleStreamException(error: Throwable, fallbackMessage: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        _uiState.update { it.copy(syncError = root.localizedMessage ?: fallbackMessage) }
    }

    private fun recomputeAllDerivedData() {
        val s = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isComputing = true) }
            val result = withContext(Dispatchers.Default) {
                val daily = VedicAstronomyEngine.computeDailyPanchang(
                    s.selectedYear,
                    s.selectedMonth,
                    s.selectedDay,
                    s.activeCity,
                    s.tradition
                )
                val (cells, fests) = VedicAstronomyEngine.computeMonthGrid(
                    s.calendarYear,
                    s.calendarMonth,
                    s.activeCity,
                    s.tradition
                )
                val transitions = VedicAstronomyEngine.getUpcomingTransitions(
                    fromEpochMillis = System.currentTimeMillis(),
                    daysAhead = 6
                )
                val muhurats = VedicAstronomyEngine.computeUpcomingEventMuhurats(
                    s.selectedYear,
                    s.selectedMonth,
                    s.selectedDay,
                    s.activeCity
                )
                Quadruple(daily, Pair(cells, fests), transitions, muhurats)
            }
            _uiState.update {
                it.copy(
                    dailyPanchang = result.first,
                    monthGridCells = result.second.first,
                    monthFestivals = result.second.second,
                    upcomingTransitions = result.third,
                    eventMuhurats = result.fourth,
                    isComputing = false
                )
            }
        }
    }

    private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    fun selectDate(year: Int, month: Int, day: Int) {
        _uiState.update {
            it.copy(
                selectedYear = year,
                selectedMonth = month,
                selectedDay = day,
                calendarYear = year,
                calendarMonth = month
            )
        }
        recomputeAllDerivedData()
    }

    fun stepDay(deltaDays: Int) {
        val s = _uiState.value
        val cal = Calendar.getInstance(TimeZone.getTimeZone(s.activeCity.timeZoneId)).apply {
            set(s.selectedYear, s.selectedMonth - 1, s.selectedDay, 12, 0, 0)
            add(Calendar.DAY_OF_MONTH, deltaDays)
        }
        selectDate(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun goToToday() {
        val tz = TimeZone.getTimeZone(_uiState.value.activeCity.timeZoneId)
        val now = Calendar.getInstance(tz)
        selectDate(
            now.get(Calendar.YEAR),
            now.get(Calendar.MONTH) + 1,
            now.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun stepCalendarMonth(deltaMonths: Int) {
        val s = _uiState.value
        val cal = Calendar.getInstance(TimeZone.getTimeZone(s.activeCity.timeZoneId)).apply {
            set(s.calendarYear, s.calendarMonth - 1, 1, 12, 0, 0)
            add(Calendar.MONTH, deltaMonths)
        }
        val newYear = cal.get(Calendar.YEAR)
        val newMonth = cal.get(Calendar.MONTH) + 1
        _uiState.update { it.copy(calendarYear = newYear, calendarMonth = newMonth) }
        viewModelScope.launch {
            val (cells, fests) = withContext(Dispatchers.Default) {
                VedicAstronomyEngine.computeMonthGrid(newYear, newMonth, s.activeCity, s.tradition)
            }
            _uiState.update { it.copy(monthGridCells = cells, monthFestivals = fests) }
        }
    }

    fun selectCity(city: CityLocation, persistToSavedList: Boolean = false) {
        _uiState.update { it.copy(activeCity = city) }
        recomputeAllDerivedData()
        viewModelScope.launch {
            val s = _uiState.value
            val res = repository.savePreferences(
                cityName = city.name,
                region = city.region,
                latitude = city.latitude,
                longitude = city.longitude,
                timeZoneId = city.timeZoneId,
                tradition = s.tradition,
                themeMode = s.themeMode
            )
            if (persistToSavedList) {
                repository.saveLocation(city.name, city.region, city.latitude, city.longitude, city.timeZoneId)
            }
            if (res.isFailure) {
                _uiState.update { it.copy(snackbarMessage = "City updated locally (sync pending)") }
            } else {
                _uiState.update { it.copy(snackbarMessage = "Location set to ${city.name}") }
            }
        }
    }

    fun applyDetectedCoordinates(latitude: Double, longitude: Double) {
        val nearest = VedicConstants.CITY_CATALOG.minByOrNull { city ->
            hypot(city.latitude - latitude, city.longitude - longitude)
        }
        val dist = nearest?.let { hypot(it.latitude - latitude, it.longitude - longitude) } ?: 99.0
        val resolved = if (nearest != null && dist < 1.2) {
            nearest
        } else {
            CityLocation(
                name = "Current GPS (${String.format("%.2f", latitude)}°, ${String.format("%.2f", longitude)}°)",
                region = "Detected Location",
                latitude = latitude,
                longitude = longitude,
                timeZoneId = TimeZone.getDefault().id
            )
        }
        selectCity(resolved, persistToSavedList = true)
    }

    fun deleteSavedLocation(locationId: String) {
        viewModelScope.launch {
            val res = repository.deleteLocation(locationId)
            if (res.isFailure) {
                _uiState.update { it.copy(snackbarMessage = "Could not remove saved city") }
            }
        }
    }

    fun setTradition(tradition: LunarTradition) {
        if (_uiState.value.tradition == tradition) return
        _uiState.update { it.copy(tradition = tradition) }
        recomputeAllDerivedData()
        viewModelScope.launch {
            val s = _uiState.value
            repository.savePreferences(
                cityName = s.activeCity.name,
                region = s.activeCity.region,
                latitude = s.activeCity.latitude,
                longitude = s.activeCity.longitude,
                timeZoneId = s.activeCity.timeZoneId,
                tradition = tradition,
                themeMode = s.themeMode
            )
            _uiState.update { it.copy(snackbarMessage = "Switched to ${tradition.label}") }
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        if (_uiState.value.themeMode == mode) return
        _uiState.update { it.copy(themeMode = mode) }
        viewModelScope.launch {
            val s = _uiState.value
            repository.savePreferences(
                cityName = s.activeCity.name,
                region = s.activeCity.region,
                latitude = s.activeCity.latitude,
                longitude = s.activeCity.longitude,
                timeZoneId = s.activeCity.timeZoneId,
                tradition = s.tradition,
                themeMode = mode
            )
        }
    }

    fun scheduleAlarm(
        category: AlarmCategory,
        targetIndex: Int,
        targetName: String,
        leadMinutes: Int,
        repeatNext: Boolean,
        note: String,
        explicitTransitionMillis: Long? = null
    ) {
        viewModelScope.launch {
            val city = _uiState.value.activeCity
            val transitionMillis = withContext(Dispatchers.Default) {
                explicitTransitionMillis?.takeIf { it > System.currentTimeMillis() }
                    ?: VedicAstronomyEngine.findNextTransition(
                        category = category,
                        targetIndex = targetIndex,
                        fromEpochMillis = System.currentTimeMillis()
                    )
            }
            val leadMs = leadMinutes * 60_000L
            val triggerMillis = (transitionMillis - leadMs).coerceAtLeast(System.currentTimeMillis() + 60_000L)

            val result = repository.createAlarm(
                category = category,
                targetIndex = targetIndex,
                targetName = targetName,
                leadMinutes = leadMinutes,
                triggerEpochMillis = triggerMillis,
                transitionEpochMillis = transitionMillis,
                repeatNext = repeatNext,
                cityName = city.name,
                note = note
            )

            result.fold(
                onSuccess = { alarmId ->
                    PanchangAlarmScheduler.scheduleSystemAlarm(
                        context = appContext,
                        alarmId = alarmId,
                        category = category.name,
                        targetName = targetName,
                        leadMinutes = leadMinutes,
                        triggerEpochMillis = triggerMillis,
                        cityName = city.name,
                        note = note
                    )
                    val formatted = VedicAstronomyEngine.formatDateTime(triggerMillis, city.timeZoneId)
                    _uiState.update {
                        it.copy(snackbarMessage = "${category.label} alarm set for $targetName • $formatted")
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(snackbarMessage = err.localizedMessage ?: "Failed to save alarm")
                    }
                }
            )
        }
    }

    fun toggleAlarm(alarm: PanchangAlarmDoc) {
        val newEnabled = !alarm.enabled
        viewModelScope.launch {
            val res = repository.setAlarmEnabled(alarm.id, newEnabled)
            res.fold(
                onSuccess = {
                    if (newEnabled) {
                        PanchangAlarmScheduler.scheduleSystemAlarm(
                            context = appContext,
                            alarmId = alarm.id,
                            category = alarm.category,
                            targetName = alarm.targetName,
                            leadMinutes = alarm.leadMinutes,
                            triggerEpochMillis = alarm.triggerEpochMillis,
                            cityName = alarm.cityName,
                            note = alarm.note
                        )
                    } else {
                        PanchangAlarmScheduler.cancelSystemAlarm(appContext, alarm.id)
                    }
                    _uiState.update {
                        it.copy(
                            snackbarMessage = if (newEnabled) "Alarm enabled for ${alarm.targetName}" else "Alarm paused"
                        )
                    }
                },
                onFailure = {
                    _uiState.update { it.copy(snackbarMessage = "Could not update alarm") }
                }
            )
        }
    }

    fun deleteAlarm(alarmId: String) {
        viewModelScope.launch {
            val res = repository.deleteAlarm(alarmId)
            res.onSuccess {
                PanchangAlarmScheduler.cancelSystemAlarm(appContext, alarmId)
                _uiState.update { it.copy(snackbarMessage = "Alarm deleted") }
            }.onFailure {
                _uiState.update { it.copy(snackbarMessage = "Failed to delete alarm") }
            }
        }
    }

    fun saveKundali(chart: KundaliChart) {
        viewModelScope.launch {
            val res = repository.saveKundali(
                personName = chart.personName,
                birthEpochMillis = chart.birthEpochMillis,
                birthTimeZoneId = chart.city.timeZoneId,
                cityName = chart.city.name,
                latitude = chart.city.latitude,
                longitude = chart.city.longitude,
                lagnaSign = chart.lagnaName,
                moonSign = chart.moonRashiName,
                nakshatraName = chart.birthNakshatraName
            )
            res.onSuccess {
                _uiState.update { it.copy(snackbarMessage = "Saved Kundali for ${chart.personName}") }
            }.onFailure {
                _uiState.update { it.copy(snackbarMessage = "Failed to save Kundali") }
            }
        }
    }

    fun deleteKundali(kundaliId: String) {
        viewModelScope.launch {
            repository.deleteKundali(kundaliId)
        }
    }

    fun toggleBookmark(item: DevotionalText) {
        val isSaved = _uiState.value.bookmarkedItemIds.contains(item.id)
        viewModelScope.launch {
            val res = repository.toggleBookmark(
                itemId = item.id,
                category = item.category.name,
                title = item.title,
                currentlyBookmarked = isSaved
            )
            res.onSuccess {
                _uiState.update {
                    it.copy(
                        snackbarMessage = if (isSaved) "Removed from favorites" else "Saved ${item.title}"
                    )
                }
            }
        }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun clearSyncError() {
        _uiState.update { it.copy(syncError = null) }
    }
}
