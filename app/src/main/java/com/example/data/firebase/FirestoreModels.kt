package com.example.data.firebase

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class LunarTradition(val label: String, val shortLabel: String) {
    PURNIMANTA("North Indian (Purnimanta)", "Purnimanta"),
    AMANTA("South Indian (Amanta)", "Amanta");

    companion object {
        fun fromRaw(raw: String?): LunarTradition =
            entries.firstOrNull { it.name == raw } ?: PURNIMANTA
    }
}

enum class AppThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Cream Light"),
    DARK("Espresso Dark");

    companion object {
        fun fromRaw(raw: String?): AppThemeMode =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

enum class AlarmCategory(val label: String) {
    NAKSHATRA("Nakshatra"),
    RASHI("Rashi"),
    KARANA("Karana");

    companion object {
        fun fromRaw(raw: String?): AlarmCategory =
            entries.firstOrNull { it.name == raw } ?: NAKSHATRA
    }
}

@Keep
@IgnoreExtraProperties
data class UserPreferencesDoc(
    val userId: String = "",
    val cityName: String = "New Delhi",
    val region: String = "Delhi, India",
    val latitude: Double = 28.6139,
    val longitude: Double = 77.2090,
    val timeZoneId: String = "Asia/Kolkata",
    val tradition: String = LunarTradition.PURNIMANTA.name,
    val themeMode: String = AppThemeMode.SYSTEM.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PanchangAlarmDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = AlarmCategory.NAKSHATRA.name,
    val targetIndex: Int = 0,
    val targetName: String = "",
    val leadMinutes: Int = 15,
    val triggerEpochMillis: Long = 0L,
    val transitionEpochMillis: Long = 0L,
    val enabled: Boolean = true,
    val repeatNext: Boolean = false,
    val cityName: String = "New Delhi",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: AlarmCategory
        get() = AlarmCategory.fromRaw(category)
}

@Keep
@IgnoreExtraProperties
data class SavedLocationDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val cityName: String = "",
    val region: String = "",
    val latitude: Double = 28.6139,
    val longitude: Double = 77.2090,
    val timeZoneId: String = "Asia/Kolkata",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedKundaliDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val personName: String = "",
    val birthEpochMillis: Long = 0L,
    val birthTimeZoneId: String = "Asia/Kolkata",
    val cityName: String = "",
    val latitude: Double = 28.6139,
    val longitude: Double = 77.2090,
    val lagnaSign: String = "",
    val moonSign: String = "",
    val nakshatraName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DevotionalBookmarkDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val itemId: String = "",
    val category: String = "AARTI",
    val title: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
