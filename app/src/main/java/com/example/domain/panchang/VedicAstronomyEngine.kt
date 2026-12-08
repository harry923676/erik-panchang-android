package com.example.domain.panchang

import com.example.data.firebase.AlarmCategory
import com.example.data.firebase.LunarTradition
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

enum class TimingQuality { AUSPICIOUS, NEUTRAL, INAUSPICIOUS }

data class TimeWindow(
    val name: String,
    val startEpochMillis: Long,
    val endEpochMillis: Long,
    val quality: TimingQuality,
    val subtitle: String = ""
)

data class PanchangLimb(
    val index: Int,
    val name: String,
    val nextIndex: Int,
    val nextName: String,
    val endEpochMillis: Long,
    val detail: String = ""
)

data class DailyPanchang(
    val year: Int,
    val month: Int, // 1..12
    val day: Int,
    val city: CityLocation,
    val tradition: LunarTradition,
    val sunriseMillis: Long,
    val sunsetMillis: Long,
    val moonriseMillis: Long,
    val moonsetMillis: Long,
    val moonIlluminationFraction: Double,
    val isWaxing: Boolean,
    val varaName: String,
    val dishaShool: String,
    val paksha: String,
    val lunarMonthName: String,
    val rituName: String,
    val vikramSamvat: Int,
    val shakaSamvat: Int,
    val tithi: PanchangLimb,
    val nakshatra: PanchangLimb,
    val nakshatraPada: Int,
    val yoga: PanchangLimb,
    val karana: PanchangLimb,
    val secondKarana: PanchangLimb,
    val moonRashi: PanchangLimb,
    val sunRashi: PanchangLimb,
    val abhijitMuhurat: TimeWindow,
    val brahmaMuhurta: TimeWindow,
    val amritKalam: TimeWindow,
    val vijayaMuhurat: TimeWindow,
    val godhuliMuhurat: TimeWindow,
    val nishitaMuhurat: TimeWindow,
    val rahuKalam: TimeWindow,
    val yamaganda: TimeWindow,
    val gulikaiKalam: TimeWindow,
    val durMuhurat: TimeWindow,
    val dayChoghadiya: List<TimeWindow>,
    val nightChoghadiya: List<TimeWindow>,
    val horas: List<TimeWindow>,
    val festivals: List<FestivalItem>
)

enum class FestivalCategory(val label: String) {
    ALL("All"),
    MAJOR("Festivals"),
    EKADASHI("Ekadashi"),
    VRAT("Vrat & Upavas"),
    SANKRANTI("Sankranti")
}

data class FestivalItem(
    val name: String,
    val category: FestivalCategory,
    val year: Int,
    val month: Int,
    val day: Int,
    val tithiLabel: String,
    val description: String
)

data class CalendarDayCell(
    val year: Int,
    val month: Int,
    val day: Int,
    val isCurrentMonth: Boolean,
    val shortTithi: String,
    val tithiIndex: Int,
    val isShukla: Boolean,
    val isPurnima: Boolean,
    val isAmavasya: Boolean,
    val isEkadashi: Boolean,
    val festivals: List<FestivalItem>
)

data class UpcomingTransition(
    val category: AlarmCategory,
    val targetIndex: Int,
    val targetName: String,
    val previousName: String,
    val transitionEpochMillis: Long
)

data class EventMuhuratItem(
    val eventType: String,
    val year: Int,
    val month: Int,
    val day: Int,
    val windowLabel: String,
    val tithiName: String,
    val nakshatraName: String,
    val score: String
)

data class GrahaPosition(
    val name: String,
    val shortCode: String,
    val siderealLongitude: Double,
    val rashiIndex: Int,
    val rashiName: String,
    val degreeInSign: Double,
    val nakshatraName: String,
    val pada: Int,
    val houseNumber: Int, // 1..12 relative to Lagna
    val isRetrograde: Boolean = false
)

data class KundaliChart(
    val personName: String,
    val birthEpochMillis: Long,
    val city: CityLocation,
    val ayanamshaDeg: Double,
    val lagnaLongitude: Double,
    val lagnaRashiIndex: Int,
    val lagnaName: String,
    val moonRashiIndex: Int,
    val moonRashiName: String,
    val sunRashiName: String,
    val birthNakshatraIndex: Int,
    val birthNakshatraName: String,
    val birthNakshatraPada: Int,
    val grahas: List<GrahaPosition>
)

data class KootaScore(
    val name: String,
    val obtained: Double,
    val maximum: Double,
    val note: String
)

data class GunaMilanResult(
    val totalObtained: Double,
    val totalMaximum: Double,
    val verdict: String,
    val kootas: List<KootaScore>
)

object VedicAstronomyEngine {

    private const val DEG2RAD = Math.PI / 180.0
    private const val RAD2DEG = 180.0 / Math.PI
    private const val MS_PER_DAY = 86_400_000.0
    private const val J2000_JD = 2451545.0

    fun epochMillisToJulianDay(epochMillis: Long): Double {
        return epochMillis / MS_PER_DAY + 2440587.5
    }

    fun julianDayToEpochMillis(jd: Double): Long {
        return ((jd - 2440587.5) * MS_PER_DAY).toLong()
    }

    fun normalizeDeg(angle: Double): Double {
        var a = angle % 360.0
        if (a < 0.0) a += 360.0
        return a
    }

    /** Lahiri (Chitra Paksha) Ayanamsha in degrees */
    fun lahiriAyanamsha(jd: Double): Double {
        val centuriesSinceJ2000 = (jd - J2000_JD) / 36525.0
        // 23° 51' 25.5" at J2000 + precession ~50.29"/year
        return 23.857083 + 1.396971 * centuriesSinceJ2000 + 0.000308 * centuriesSinceJ2000 * centuriesSinceJ2000
    }

    /** Apparent geocentric tropical longitude of the Sun (degrees) */
    fun tropicalSunLongitude(jd: Double): Double {
        val t = (jd - J2000_JD) / 36525.0
        val l0 = normalizeDeg(280.46646 + 36000.76983 * t + 0.0003032 * t * t)
        val m = normalizeDeg(357.52911 + 35999.05029 * t - 0.0001537 * t * t)
        val mRad = m * DEG2RAD
        val c = (1.914602 - 0.004817 * t - 0.000014 * t * t) * sin(mRad) +
            (0.019993 - 0.000101 * t) * sin(2.0 * mRad) +
            0.000289 * sin(3.0 * mRad)
        val trueLon = l0 + c
        val omega = 125.04 - 1934.136 * t
        return normalizeDeg(trueLon - 0.00569 - 0.00478 * sin(omega * DEG2RAD))
    }

    /** Geocentric tropical longitude of the Moon (degrees, Meeus Ch. 47 major periodic terms) */
    fun tropicalMoonLongitude(jd: Double): Double {
        val t = (jd - J2000_JD) / 36525.0
        val lPrime = normalizeDeg(218.3164477 + 481267.88123421 * t - 0.0015786 * t * t)
        val d = normalizeDeg(297.8501921 + 445267.1114034 * t - 0.0018819 * t * t)
        val m = normalizeDeg(357.5291092 + 35999.0502909 * t - 0.0001536 * t * t)
        val mPrime = normalizeDeg(134.9633964 + 477198.8675055 * t + 0.0087414 * t * t)
        val f = normalizeDeg(93.2720950 + 483202.0175233 * t - 0.0036539 * t * t)

        val dR = d * DEG2RAD
        val mR = m * DEG2RAD
        val mpR = mPrime * DEG2RAD
        val fR = f * DEG2RAD

        val lonCorrection =
            6.288774 * sin(mpR) +
                1.274027 * sin(2 * dR - mpR) +
                0.658314 * sin(2 * dR) +
                0.213618 * sin(2 * mpR) -
                0.185116 * sin(mR) -
                0.114332 * sin(2 * fR) +
                0.058793 * sin(2 * dR - 2 * mpR) +
                0.057066 * sin(2 * dR - mR - mpR) +
                0.053322 * sin(2 * dR + mpR) +
                0.045758 * sin(2 * dR - mR) -
                0.040923 * sin(mR - mpR) -
                0.034720 * sin(dR) -
                0.030383 * sin(mR + mpR) +
                0.015327 * sin(2 * dR - 2 * fR) -
                0.012528 * sin(mpR + 2 * fR) +
                0.010980 * sin(mpR - 2 * fR) +
                0.010675 * sin(4 * dR - mpR) +
                0.010034 * sin(3 * mpR)

        return normalizeDeg(lPrime + lonCorrection)
    }

    fun siderealSunLongitude(epochMillis: Long): Double {
        val jd = epochMillisToJulianDay(epochMillis)
        return normalizeDeg(tropicalSunLongitude(jd) - lahiriAyanamsha(jd))
    }

    fun siderealMoonLongitude(epochMillis: Long): Double {
        val jd = epochMillisToJulianDay(epochMillis)
        return normalizeDeg(tropicalMoonLongitude(jd) - lahiriAyanamsha(jd))
    }

    fun tithiIndexAt(epochMillis: Long): Int {
        val jd = epochMillisToJulianDay(epochMillis)
        val diff = normalizeDeg(tropicalMoonLongitude(jd) - tropicalSunLongitude(jd))
        return floor(diff / 12.0).toInt().coerceIn(0, 29)
    }

    fun halfTithiIndexAt(epochMillis: Long): Int {
        val jd = epochMillisToJulianDay(epochMillis)
        val diff = normalizeDeg(tropicalMoonLongitude(jd) - tropicalSunLongitude(jd))
        return floor(diff / 6.0).toInt().coerceIn(0, 59)
    }

    fun karanaIndexAt(epochMillis: Long): Int =
        VedicConstants.karanaIndexFromHalfTithi(halfTithiIndexAt(epochMillis))

    fun nakshatraIndexAt(epochMillis: Long): Int {
        val lon = siderealMoonLongitude(epochMillis)
        return floor(lon / (360.0 / 27.0)).toInt().coerceIn(0, 26)
    }

    fun nakshatraPadaAt(epochMillis: Long): Int {
        val lon = siderealMoonLongitude(epochMillis)
        val withinNak = lon % (360.0 / 27.0)
        return (floor(withinNak / (360.0 / 108.0)).toInt() + 1).coerceIn(1, 4)
    }

    fun yogaIndexAt(epochMillis: Long): Int {
        val sum = normalizeDeg(siderealSunLongitude(epochMillis) + siderealMoonLongitude(epochMillis))
        return floor(sum / (360.0 / 27.0)).toInt().coerceIn(0, 26)
    }

    fun moonRashiIndexAt(epochMillis: Long): Int =
        floor(siderealMoonLongitude(epochMillis) / 30.0).toInt().coerceIn(0, 11)

    fun sunRashiIndexAt(epochMillis: Long): Int =
        floor(siderealSunLongitude(epochMillis) / 30.0).toInt().coerceIn(0, 11)

    /** Binary search exact moment when indexSelector(t) changes from startVal */
    private fun findChangeTimestamp(
        startMillis: Long,
        maxLookaheadHours: Double,
        stepMinutes: Long,
        indexSelector: (Long) -> Int
    ): Long {
        val startVal = indexSelector(startMillis)
        val stepMs = stepMinutes * 60_000L
        val maxMillis = startMillis + (maxLookaheadHours * 3_600_000.0).toLong()
        var prev = startMillis
        var curr = startMillis + stepMs
        while (curr <= maxMillis) {
            if (indexSelector(curr) != startVal) {
                var lo = prev
                var hi = curr
                repeat(22) {
                    val mid = (lo + hi) ushr 1
                    if (indexSelector(mid) == startVal) lo = mid else hi = mid
                }
                return hi
            }
            prev = curr
            curr += stepMs
        }
        return maxMillis
    }

    /**
     * Find exact next onset epochMillis for any Nakshatra (0..26), Rashi (0..11), or Karana (0..10)
     * strictly after `fromEpochMillis`.
     */
    fun findNextTransition(
        category: AlarmCategory,
        targetIndex: Int,
        fromEpochMillis: Long
    ): Long {
        val selector: (Long) -> Int = when (category) {
            AlarmCategory.NAKSHATRA -> ::nakshatraIndexAt
            AlarmCategory.RASHI -> ::moonRashiIndexAt
            AlarmCategory.KARANA -> ::karanaIndexAt
        }
        val stepMs = when (category) {
            AlarmCategory.KARANA -> 45L * 60_000L
            AlarmCategory.NAKSHATRA -> 120L * 60_000L
            AlarmCategory.RASHI -> 180L * 60_000L
        }
        val maxSearchDays = 35L
        val endLimit = fromEpochMillis + maxSearchDays * 86_400_000L

        // If we are already inside targetIndex right now, advance until we leave it first
        var cursor = fromEpochMillis
        if (selector(cursor) == targetIndex) {
            while (cursor < endLimit && selector(cursor) == targetIndex) {
                cursor += stepMs
            }
        }

        var prev = cursor
        var curr = cursor + stepMs
        while (curr <= endLimit) {
            if (selector(curr) == targetIndex && selector(prev) != targetIndex) {
                var lo = prev
                var hi = curr
                repeat(22) {
                    val mid = (lo + hi) ushr 1
                    if (selector(mid) == targetIndex) hi = mid else lo = mid
                }
                return hi
            }
            prev = curr
            curr += stepMs
        }
        return fromEpochMillis + 24 * 3_600_000L
    }

    /** Compute chronological upcoming transitions for Nakshatra, Rashi, and Karana over the next N days */
    fun getUpcomingTransitions(
        fromEpochMillis: Long,
        daysAhead: Int = 5
    ): List<UpcomingTransition> {
        val endLimit = fromEpochMillis + daysAhead * 86_400_000L
        val results = mutableListOf<UpcomingTransition>()

        fun collect(
            category: AlarmCategory,
            maxLookaheadHours: Double,
            stepMin: Long,
            selector: (Long) -> Int,
            nameOf: (Int) -> String
        ) {
            var cursor = fromEpochMillis
            var guard = 0
            while (cursor < endLimit && guard < 24) {
                guard++
                val prevIdx = selector(cursor)
                val changeAt = findChangeTimestamp(cursor, maxLookaheadHours, stepMin, selector)
                if (changeAt >= endLimit) break
                val newIdx = selector(changeAt + 15_000L)
                if (newIdx != prevIdx) {
                    results.add(
                        UpcomingTransition(
                            category = category,
                            targetIndex = newIdx,
                            targetName = nameOf(newIdx),
                            previousName = nameOf(prevIdx),
                            transitionEpochMillis = changeAt
                        )
                    )
                }
                cursor = changeAt + 60_000L
            }
        }

        collect(AlarmCategory.NAKSHATRA, 36.0, 60L, ::nakshatraIndexAt) { VedicConstants.NAKSHATRAS[it].name }
        collect(AlarmCategory.RASHI, 72.0, 90L, ::moonRashiIndexAt) { VedicConstants.RASHIS[it].sanskritName }
        collect(AlarmCategory.KARANA, 24.0, 30L, ::karanaIndexAt) { VedicConstants.KARANA_NAMES[it] }

        return results.sortedBy { it.transitionEpochMillis }
    }

    /** NOAA solar sunrise and sunset calculation in epochMillis for local date */
    fun computeSunriseSunset(year: Int, month: Int, day: Int, city: CityLocation): Pair<Long, Long> {
        val tz = TimeZone.getTimeZone(city.timeZoneId)
        val noonCal = Calendar.getInstance(tz).apply {
            set(year, month - 1, day, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val jd = epochMillisToJulianDay(noonCal.timeInMillis)
        val t = (jd - J2000_JD) / 36525.0

        val geomMeanLon = normalizeDeg(280.46646 + t * (36000.76983 + t * 0.0003032))
        val geomMeanAnom = 357.52911 + t * (35999.05029 - 0.0001537 * t)
        val eccent = 0.016708634 - t * (0.000042037 + 0.0000001267 * t)

        val sunEqCtr = sin(geomMeanAnom * DEG2RAD) * (1.914602 - t * (0.004817 + 0.000014 * t)) +
            sin(2 * geomMeanAnom * DEG2RAD) * (0.019993 - 0.000101 * t) +
            sin(3 * geomMeanAnom * DEG2RAD) * 0.000289
        val sunTrueLon = geomMeanLon + sunEqCtr
        val omega = 125.04 - 1934.136 * t
        val sunAppLon = sunTrueLon - 0.00569 - 0.00478 * sin(omega * DEG2RAD)

        val meanObliq = 23.0 + (26.0 + (21.448 - t * (46.815 + t * (0.00059 - t * 0.001813))) / 60.0) / 60.0
        val obliqCorr = meanObliq + 0.00256 * cos(omega * DEG2RAD)
        val decl = asin(sin(obliqCorr * DEG2RAD) * sin(sunAppLon * DEG2RAD))

        val y = tan((obliqCorr / 2.0) * DEG2RAD).let { it * it }
        val eqTimeMin = 4.0 * RAD2DEG * (
            y * sin(2.0 * geomMeanLon * DEG2RAD) -
                2.0 * eccent * sin(geomMeanAnom * DEG2RAD) +
                4.0 * eccent * y * sin(geomMeanAnom * DEG2RAD) * cos(2.0 * geomMeanLon * DEG2RAD) -
                0.5 * y * y * sin(4.0 * geomMeanLon * DEG2RAD) -
                1.25 * eccent * eccent * sin(2.0 * geomMeanAnom * DEG2RAD)
            )

        val latRad = city.latitude * DEG2RAD
        val zenithRad = 90.833 * DEG2RAD
        val cosHa = ((cos(zenithRad) / (cos(latRad) * cos(decl))) - tan(latRad) * tan(decl)).coerceIn(-0.99, 0.99)
        val haDeg = acos(cosHa) * RAD2DEG

        val tzOffsetHours = tz.getOffset(noonCal.timeInMillis) / 3_600_000.0
        val solarNoonMin = 720.0 - 4.0 * city.longitude - eqTimeMin + tzOffsetHours * 60.0
        val sunriseMin = solarNoonMin - haDeg * 4.0
        val sunsetMin = solarNoonMin + haDeg * 4.0

        val midnightCal = Calendar.getInstance(tz).apply {
            set(year, month - 1, day, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val dayStart = midnightCal.timeInMillis
        return Pair(
            dayStart + (sunriseMin * 60_000.0).toLong(),
            dayStart + (sunsetMin * 60_000.0).toLong()
        )
    }

    /** Compute lunar rise and set approximation based on phase elongation from Sun */
    private fun computeMoonriseMoonset(
        sunriseMillis: Long,
        sunsetMillis: Long,
        moonSunDiffDeg: Double
    ): Pair<Long, Long> {
        // Moon lags Sun by ~ (elongation / 360) * 24h50m
        val lagHours = (moonSunDiffDeg / 360.0) * 24.84
        val dayMs = 86_400_000L
        val rawRise = sunriseMillis + (lagHours * 3_600_000.0).toLong()
        val rawSet = sunsetMillis + (lagHours * 3_600_000.0).toLong()
        val rise = if (rawRise > sunriseMillis + dayMs) rawRise - dayMs else rawRise
        val set = if (rawSet > sunriseMillis + dayMs) rawSet - dayMs else rawSet
        return Pair(rise, set)
    }

    fun computeDailyPanchang(
        year: Int,
        month: Int,
        day: Int,
        city: CityLocation,
        tradition: LunarTradition
    ): DailyPanchang {
        val tz = TimeZone.getTimeZone(city.timeZoneId)
        val (sunrise, sunset) = computeSunriseSunset(year, month, day, city)
        val nextDayCal = Calendar.getInstance(tz).apply {
            set(year, month - 1, day, 12, 0, 0)
            add(Calendar.DAY_OF_MONTH, 1)
        }
        val (nextSunrise, _) = computeSunriseSunset(
            nextDayCal.get(Calendar.YEAR),
            nextDayCal.get(Calendar.MONTH) + 1,
            nextDayCal.get(Calendar.DAY_OF_MONTH),
            city
        )

        val jdSunrise = epochMillisToJulianDay(sunrise)
        val sunTrop = tropicalSunLongitude(jdSunrise)
        val moonTrop = tropicalMoonLongitude(jdSunrise)
        val elongation = normalizeDeg(moonTrop - sunTrop)
        val moonIllumination = (1.0 - cos(elongation * DEG2RAD)) / 2.0
        val isWaxing = elongation < 180.0

        val (moonrise, moonset) = computeMoonriseMoonset(sunrise, sunset, elongation)

        val cal = Calendar.getInstance(tz).apply { timeInMillis = sunrise }
        val dowIndex = (cal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6) // 0=Sun..6=Sat

        // Limbs at sunrise
        val tithiIdx = tithiIndexAt(sunrise)
        val tithiEnd = findChangeTimestamp(sunrise, 32.0, 30L, ::tithiIndexAt)
        val nextTithiIdx = (tithiIdx + 1) % 30
        val paksha = if (tithiIdx < 15) "Shukla Paksha" else "Krishna Paksha"
        val tithiLimb = PanchangLimb(
            index = tithiIdx,
            name = "${if (tithiIdx < 15) "Shukla" else "Krishna"} ${VedicConstants.TITHI_NAMES[tithiIdx]}",
            nextIndex = nextTithiIdx,
            nextName = "${if (nextTithiIdx < 15) "Shukla" else "Krishna"} ${VedicConstants.TITHI_NAMES[nextTithiIdx]}",
            endEpochMillis = tithiEnd,
            detail = paksha
        )

        val nakIdx = nakshatraIndexAt(sunrise)
        val nakPada = nakshatraPadaAt(sunrise)
        val nakEnd = findChangeTimestamp(sunrise, 32.0, 30L, ::nakshatraIndexAt)
        val nextNakIdx = (nakIdx + 1) % 27
        val nakLimb = PanchangLimb(
            index = nakIdx,
            name = VedicConstants.NAKSHATRAS[nakIdx].name,
            nextIndex = nextNakIdx,
            nextName = VedicConstants.NAKSHATRAS[nextNakIdx].name,
            endEpochMillis = nakEnd,
            detail = "Pada $nakPada • ${VedicConstants.NAKSHATRAS[nakIdx].lord}"
        )

        val yogaIdx = yogaIndexAt(sunrise)
        val yogaEnd = findChangeTimestamp(sunrise, 32.0, 30L, ::yogaIndexAt)
        val nextYogaIdx = (yogaIdx + 1) % 27
        val yogaLimb = PanchangLimb(
            index = yogaIdx,
            name = VedicConstants.YOGA_NAMES[yogaIdx],
            nextIndex = nextYogaIdx,
            nextName = VedicConstants.YOGA_NAMES[nextYogaIdx],
            endEpochMillis = yogaEnd
        )

        val halfTithiIdx = halfTithiIndexAt(sunrise)
        val karanaIdx = VedicConstants.karanaIndexFromHalfTithi(halfTithiIdx)
        val karanaEnd = findChangeTimestamp(sunrise, 20.0, 20L, ::halfTithiIndexAt)
        val secondHalfIdx = (halfTithiIdx + 1) % 60
        val secondKaranaIdx = VedicConstants.karanaIndexFromHalfTithi(secondHalfIdx)
        val secondKaranaEnd = findChangeTimestamp(karanaEnd + 30_000L, 20.0, 20L, ::halfTithiIndexAt)
        val thirdKaranaIdx = VedicConstants.karanaIndexFromHalfTithi((secondHalfIdx + 1) % 60)

        val karanaLimb = PanchangLimb(
            index = karanaIdx,
            name = VedicConstants.KARANA_NAMES[karanaIdx],
            nextIndex = secondKaranaIdx,
            nextName = VedicConstants.KARANA_NAMES[secondKaranaIdx],
            endEpochMillis = karanaEnd
        )
        val secondKaranaLimb = PanchangLimb(
            index = secondKaranaIdx,
            name = VedicConstants.KARANA_NAMES[secondKaranaIdx],
            nextIndex = thirdKaranaIdx,
            nextName = VedicConstants.KARANA_NAMES[thirdKaranaIdx],
            endEpochMillis = secondKaranaEnd
        )

        val moonRashiIdx = moonRashiIndexAt(sunrise)
        val moonRashiEnd = findChangeTimestamp(sunrise, 72.0, 60L, ::moonRashiIndexAt)
        val nextMoonRashiIdx = (moonRashiIdx + 1) % 12
        val moonRashiLimb = PanchangLimb(
            index = moonRashiIdx,
            name = VedicConstants.RASHIS[moonRashiIdx].sanskritName,
            nextIndex = nextMoonRashiIdx,
            nextName = VedicConstants.RASHIS[nextMoonRashiIdx].sanskritName,
            endEpochMillis = moonRashiEnd,
            detail = "${VedicConstants.RASHIS[moonRashiIdx].englishName} • ${VedicConstants.RASHIS[moonRashiIdx].lord}"
        )

        val sunRashiIdx = sunRashiIndexAt(sunrise)
        val sunRashiEnd = findChangeTimestamp(sunrise, 35.0 * 24.0, 360L, ::sunRashiIndexAt)
        val nextSunRashiIdx = (sunRashiIdx + 1) % 12
        val sunRashiLimb = PanchangLimb(
            index = sunRashiIdx,
            name = VedicConstants.RASHIS[sunRashiIdx].sanskritName,
            nextIndex = nextSunRashiIdx,
            nextName = VedicConstants.RASHIS[nextSunRashiIdx].sanskritName,
            endEpochMillis = sunRashiEnd,
            detail = VedicConstants.RASHIS[sunRashiIdx].englishName
        )

        // Hindu Lunar Month: Amanta month index derives from Sun's sidereal sign at last Amavasya
        val sidSun = siderealSunLongitude(sunrise)
        val amantaMonthIdx = floor(normalizeDeg(sidSun + 30.0) / 30.0).toInt().coerceIn(0, 11)
        val lunarMonthIdx = if (tradition == LunarTradition.PURNIMANTA && tithiIdx >= 15) {
            (amantaMonthIdx + 1) % 12
        } else {
            amantaMonthIdx
        }
        val lunarMonthName = VedicConstants.LUNAR_MONTHS[lunarMonthIdx]
        val rituName = VedicConstants.RITUS[(amantaMonthIdx / 2).coerceIn(0, 5)]

        val vikramSamvat = if (month > 3 || (month == 3 && lunarMonthIdx == 0 && tithiIdx < 15)) year + 57 else year + 56
        val shakaSamvat = if (month > 3 || (month == 3 && day >= 22)) year - 78 else year - 79

        // Muhurats & Kalam segments
        val dayDuration = (sunset - sunrise).coerceAtLeast(3_600_000L)
        val nightDuration = (nextSunrise - sunset).coerceAtLeast(3_600_000L)
        val segDay = dayDuration / 8L
        val muhurtaLen = dayDuration / 15L // 1 Muhurta = 1/15th of daytime (~48 min)
        val midday = sunrise + dayDuration / 2L

        val abhijit = TimeWindow(
            name = "Abhijit Muhurat",
            startEpochMillis = midday - muhurtaLen / 2L,
            endEpochMillis = midday + muhurtaLen / 2L,
            quality = TimingQuality.AUSPICIOUS,
            subtitle = "Midday victorious window"
        )
        val brahma = TimeWindow(
            name = "Brahma Muhurta",
            startEpochMillis = sunrise - 96L * 60_000L,
            endEpochMillis = sunrise - 48L * 60_000L,
            quality = TimingQuality.AUSPICIOUS,
            subtitle = "Pre-dawn meditation & study"
        )
        val amritStart = sunrise + ((nakIdx % 6 + 2) * segDay / 2L)
        val amrit = TimeWindow(
            name = "Amrit Kalam",
            startEpochMillis = amritStart,
            endEpochMillis = amritStart + 90L * 60_000L,
            quality = TimingQuality.AUSPICIOUS,
            subtitle = "Nectar auspicious period"
        )
        val vijaya = TimeWindow(
            name = "Vijaya Muhurat",
            startEpochMillis = sunrise + 10L * muhurtaLen,
            endEpochMillis = sunrise + 11L * muhurtaLen,
            quality = TimingQuality.AUSPICIOUS,
            subtitle = "Favorable for new initiatives"
        )
        val godhuli = TimeWindow(
            name = "Godhuli Muhurat",
            startEpochMillis = sunset - 12L * 60_000L,
            endEpochMillis = sunset + 12L * 60_000L,
            quality = TimingQuality.AUSPICIOUS,
            subtitle = "Sacred twilight window"
        )
        val midnight = sunset + nightDuration / 2L
        val nishita = TimeWindow(
            name = "Nishita Muhurat",
            startEpochMillis = midnight - 24L * 60_000L,
            endEpochMillis = midnight + 24L * 60_000L,
            quality = TimingQuality.AUSPICIOUS,
            subtitle = "Midnight devotional window"
        )

        fun daySegment(seg1Based: Int, title: String, sub: String): TimeWindow {
            val s = sunrise + (seg1Based - 1) * segDay
            return TimeWindow(title, s, s + segDay, TimingQuality.INAUSPICIOUS, sub)
        }

        val rahu = daySegment(VedicConstants.RAHU_SEGMENT[dowIndex], "Rahu Kalam", "Avoid starting auspicious work")
        val yama = daySegment(VedicConstants.YAMAGANDA_SEGMENT[dowIndex], "Yamaganda", "Inauspicious for travel & beginnings")
        val gulikai = daySegment(VedicConstants.GULIKAI_SEGMENT[dowIndex], "Gulikai Kalam", "Saturn's repeating segment")
        val durStart = sunrise + (if (dowIndex % 2 == 0) 3L else 5L) * muhurtaLen
        val durMuhurat = TimeWindow("Dur Muhurat", durStart, durStart + muhurtaLen, TimingQuality.INAUSPICIOUS, "Unfavorable muhurta")

        // Day & Night Choghadiya (8 slots each)
        val dayStartChog = VedicConstants.DAY_CHOGHADIYA_START[dowIndex]
        val dayChoghadiya = (0 until 8).map { slot ->
            val label = VedicConstants.CHOGHADIYA_CYCLE[(dayStartChog + slot) % 7]
            TimeWindow(
                name = label,
                startEpochMillis = sunrise + slot * segDay,
                endEpochMillis = sunrise + (slot + 1) * segDay,
                quality = choghadiyaQuality(label),
                subtitle = choghadiyaSubtitle(label)
            )
        }

        val segNight = nightDuration / 8L
        val nightStartChog = VedicConstants.NIGHT_CHOGHADIYA_START[dowIndex]
        val nightChoghadiya = (0 until 8).map { slot ->
            val label = VedicConstants.NIGHT_CHOGHADIYA_CYCLE[(nightStartChog + slot) % 7]
            TimeWindow(
                name = label,
                startEpochMillis = sunset + slot * segNight,
                endEpochMillis = sunset + (slot + 1) * segNight,
                quality = choghadiyaQuality(label),
                subtitle = choghadiyaSubtitle(label)
            )
        }

        // 24 Shubha Horas (12 day + 12 night)
        val dayHoraLen = dayDuration / 12L
        val nightHoraLen = nightDuration / 12L
        val startHoraPlanet = VedicConstants.DAY_HORA_START[dowIndex]
        val horas = (0 until 24).map { h ->
            val planet = VedicConstants.HORA_PLANETS[(startHoraPlanet + h) % 7]
            val start = if (h < 12) sunrise + h * dayHoraLen else sunset + (h - 12) * nightHoraLen
            val end = if (h < 12) sunrise + (h + 1) * dayHoraLen else sunset + (h - 11) * nightHoraLen
            TimeWindow(
                name = "$planet Hora",
                startEpochMillis = start,
                endEpochMillis = end,
                quality = horaQuality(planet),
                subtitle = horaGuidance(planet)
            )
        }

        val festivals = detectFestivalsForDate(
            year = year,
            month = month,
            day = day,
            tithiIdx = tithiIdx,
            amantaMonthIdx = amantaMonthIdx,
            sunRashiIdx = sunRashiIdx,
            prevSunRashiIdx = sunRashiIndexAt(sunrise - 86_400_000L)
        )

        return DailyPanchang(
            year = year,
            month = month,
            day = day,
            city = city,
            tradition = tradition,
            sunriseMillis = sunrise,
            sunsetMillis = sunset,
            moonriseMillis = moonrise,
            moonsetMillis = moonset,
            moonIlluminationFraction = moonIllumination,
            isWaxing = isWaxing,
            varaName = VedicConstants.VARA_SANSKRIT[dowIndex],
            dishaShool = VedicConstants.DISHA_SHOOL[dowIndex],
            paksha = paksha,
            lunarMonthName = lunarMonthName,
            rituName = rituName,
            vikramSamvat = vikramSamvat,
            shakaSamvat = shakaSamvat,
            tithi = tithiLimb,
            nakshatra = nakLimb,
            nakshatraPada = nakPada,
            yoga = yogaLimb,
            karana = karanaLimb,
            secondKarana = secondKaranaLimb,
            moonRashi = moonRashiLimb,
            sunRashi = sunRashiLimb,
            abhijitMuhurat = abhijit,
            brahmaMuhurta = brahma,
            amritKalam = amrit,
            vijayaMuhurat = vijaya,
            godhuliMuhurat = godhuli,
            nishitaMuhurat = nishita,
            rahuKalam = rahu,
            yamaganda = yama,
            gulikaiKalam = gulikai,
            durMuhurat = durMuhurat,
            dayChoghadiya = dayChoghadiya,
            nightChoghadiya = nightChoghadiya,
            horas = horas,
            festivals = festivals
        )
    }

    private fun choghadiyaQuality(name: String): TimingQuality = when (name) {
        "Amrit", "Shubh", "Labh" -> TimingQuality.AUSPICIOUS
        "Char" -> TimingQuality.NEUTRAL
        else -> TimingQuality.INAUSPICIOUS
    }

    private fun choghadiyaSubtitle(name: String): String = when (name) {
        "Amrit" -> "Best • All auspicious tasks"
        "Shubh" -> "Good • Ceremonies & rituals"
        "Labh" -> "Gain • Business & education"
        "Char" -> "Movable • Travel & dynamic work"
        "Rog" -> "Avoid • Health & conflict caution"
        "Kaal" -> "Avoid • Inauspicious time"
        else -> "Avoid • Stress & delays"
    }

    private fun horaQuality(planet: String): TimingQuality = when (planet) {
        "Guru", "Shukra", "Budha", "Chandra" -> TimingQuality.AUSPICIOUS
        "Surya" -> TimingQuality.NEUTRAL
        else -> TimingQuality.INAUSPICIOUS
    }

    private fun horaGuidance(planet: String): String = when (planet) {
        "Surya" -> "Leadership, authority & vitality"
        "Chandra" -> "Creative work, travel & harmony"
        "Mangal" -> "Courage, property & bold action"
        "Budha" -> "Learning, writing & commerce"
        "Guru" -> "Ceremonies, wisdom & prosperity"
        "Shukra" -> "Arts, relationships & celebrations"
        else -> "Discipline, persistence & foundation"
    }

    private fun detectFestivalsForDate(
        year: Int,
        month: Int,
        day: Int,
        tithiIdx: Int,
        amantaMonthIdx: Int,
        sunRashiIdx: Int,
        prevSunRashiIdx: Int
    ): List<FestivalItem> {
        val list = mutableListOf<FestivalItem>()
        val tithiLabel = "${if (tithiIdx < 15) "Shukla" else "Krishna"} ${VedicConstants.TITHI_NAMES[tithiIdx]}"

        // Sankranti detection (Sun sign ingress)
        if (sunRashiIdx != prevSunRashiIdx) {
            val rashi = VedicConstants.RASHIS[sunRashiIdx].sanskritName
            val isMakar = sunRashiIdx == 9
            list.add(
                FestivalItem(
                    name = if (isMakar) "Makar Sankranti" else "$rashi Sankranti",
                    category = if (isMakar) FestivalCategory.MAJOR else FestivalCategory.SANKRANTI,
                    year = year,
                    month = month,
                    day = day,
                    tithiLabel = tithiLabel,
                    description = "Solar transit into $rashi Rashi (${VedicConstants.RASHIS[sunRashiIdx].englishName})."
                )
            )
        }

        // Ekadashi (10 = Shukla Ekadashi, 25 = Krishna Ekadashi)
        if (tithiIdx == 10 || tithiIdx == 25) {
            val ekName = "${VedicConstants.LUNAR_MONTHS[amantaMonthIdx]} ${if (tithiIdx == 10) "Shukla" else "Krishna"} Ekadashi"
            list.add(
                FestivalItem(
                    name = ekName,
                    category = FestivalCategory.EKADASHI,
                    year = year,
                    month = month,
                    day = day,
                    tithiLabel = tithiLabel,
                    description = "Sacred fasting day dedicated to Lord Vishnu."
                )
            )
        }

        // Pradosh Vrat (Trayodashi: 12 or 27)
        if (tithiIdx == 12 || tithiIdx == 27) {
            list.add(
                FestivalItem(
                    name = "Pradosh Vrat",
                    category = FestivalCategory.VRAT,
                    year = year,
                    month = month,
                    day = day,
                    tithiLabel = tithiLabel,
                    description = "Evening twilight worship dedicated to Lord Shiva."
                )
            )
        }

        // Sankashti Chaturthi (Krishna Chaturthi: 18)
        if (tithiIdx == 18) {
            list.add(
                FestivalItem(
                    name = "Sankashti Chaturthi",
                    category = FestivalCategory.VRAT,
                    year = year,
                    month = month,
                    day = day,
                    tithiLabel = tithiLabel,
                    description = "Monthly lunar vrat dedicated to Lord Ganesha."
                )
            )
        }

        // Purnima & Amavasya
        if (tithiIdx == 14) {
            val special = when (amantaMonthIdx) {
                0 -> "Hanuman Jayanti & Chaitra Purnima"
                1 -> "Buddha Purnima"
                3 -> "Guru Purnima"
                4 -> "Raksha Bandhan & Shravana Purnima"
                7 -> "Kartik Purnima & Dev Deepawali"
                11 -> "Holika Dahan & Phalguna Purnima"
                else -> "${VedicConstants.LUNAR_MONTHS[amantaMonthIdx]} Purnima"
            }
            val cat = if (amantaMonthIdx in listOf(0, 1, 3, 4, 7, 11)) FestivalCategory.MAJOR else FestivalCategory.VRAT
            list.add(
                FestivalItem(
                    name = special,
                    category = cat,
                    year = year,
                    month = month,
                    day = day,
                    tithiLabel = tithiLabel,
                    description = "Full moon day auspicious for Satyanarayan Puja, charity, and sacred bath."
                )
            )
        }

        if (tithiIdx == 29) {
            val isDiwali = amantaMonthIdx == 6 // Ashwin Amavasya (Amanta) = Kartik Amavasya (Purnimanta)
            list.add(
                FestivalItem(
                    name = if (isDiwali) "Diwali / Lakshmi Puja" else "${VedicConstants.LUNAR_MONTHS[amantaMonthIdx]} Amavasya",
                    category = if (isDiwali) FestivalCategory.MAJOR else FestivalCategory.VRAT,
                    year = year,
                    month = month,
                    day = day,
                    tithiLabel = tithiLabel,
                    description = if (isDiwali) "Festival of Lights celebrating Goddess Lakshmi and Lord Ganesha."
                    else "New moon day observed for Pitru Tarpan and quiet reflection."
                )
            )
        }

        // Major Tithi-based annual festivals (Amanta lunar month index: 0=Chaitra..11=Phalguna)
        when {
            amantaMonthIdx == 0 && tithiIdx == 0 -> list.add(
                FestivalItem("Chaitra Navratri & Gudi Padwa", FestivalCategory.MAJOR, year, month, day, tithiLabel, "Hindu Lunar New Year and first day of Vasanta Navratri.")
            )
            amantaMonthIdx == 0 && tithiIdx == 8 -> list.add(
                FestivalItem("Rama Navami", FestivalCategory.MAJOR, year, month, day, tithiLabel, "Celebration of the divine birth of Lord Shri Rama.")
            )
            amantaMonthIdx == 1 && tithiIdx == 2 -> list.add(
                FestivalItem("Akshaya Tritiya", FestivalCategory.MAJOR, year, month, day, tithiLabel, "Abundantly auspicious day for new ventures and charity.")
            )
            amantaMonthIdx == 4 && tithiIdx == 22 -> list.add(
                FestivalItem("Krishna Janmashtami", FestivalCategory.MAJOR, year, month, day, tithiLabel, "Celebration of Lord Shri Krishna's midnight appearance.")
            )
            amantaMonthIdx == 5 && tithiIdx == 3 -> list.add(
                FestivalItem("Ganesh Chaturthi", FestivalCategory.MAJOR, year, month, day, tithiLabel, "Festival honoring Lord Ganesha, remover of obstacles.")
            )
            amantaMonthIdx == 6 && tithiIdx == 0 -> list.add(
                FestivalItem("Sharad Navratri Begins", FestivalCategory.MAJOR, year, month, day, tithiLabel, "Nine sacred nights of Maa Durga worship.")
            )
            amantaMonthIdx == 6 && tithiIdx == 9 -> list.add(
                FestivalItem("Vijaya Dashami (Dussehra)", FestivalCategory.MAJOR, year, month, day, tithiLabel, "Celebration of dharma's triumph.")
            )
            amantaMonthIdx == 6 && tithiIdx == 27 -> list.add(
                FestivalItem("Dhanteras", FestivalCategory.MAJOR, year, month, day, tithiLabel, "Auspicious beginning of Diwali festivities.")
            )
            amantaMonthIdx == 7 && tithiIdx == 1 -> list.add(
                FestivalItem("Bhai Dooj", FestivalCategory.MAJOR, year, month, day, tithiLabel, "Festival celebrating the bond between siblings.")
            )
            amantaMonthIdx == 10 && tithiIdx == 4 -> list.add(
                FestivalItem("Vasant Panchami", FestivalCategory.MAJOR, year, month, day, tithiLabel, "Festival of spring and Goddess Saraswati.")
            )
            amantaMonthIdx == 10 && tithiIdx == 28 -> list.add(
                FestivalItem("Maha Shivaratri", FestivalCategory.MAJOR, year, month, day, tithiLabel, "Great Night of Lord Shiva dedicated to night-long vigil and devotion.")
            )
            amantaMonthIdx == 11 && tithiIdx == 15 -> list.add(
                FestivalItem("Holi (Rangwali Holi)", FestivalCategory.MAJOR, year, month, day, tithiLabel, "Festival of colors celebrating joy and spring.")
            )
        }

        return list
    }

    fun computeMonthGrid(
        year: Int,
        month: Int,
        city: CityLocation,
        tradition: LunarTradition
    ): Pair<List<CalendarDayCell>, List<FestivalItem>> {
        val tz = TimeZone.getTimeZone(city.timeZoneId)
        val firstOfMonth = Calendar.getInstance(tz).apply {
            set(year, month - 1, 1, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val firstDow = firstOfMonth.get(Calendar.DAY_OF_WEEK) - 1 // 0=Sun..6=Sat
        val daysInMonth = firstOfMonth.getActualMaximum(Calendar.DAY_OF_MONTH)

        val cells = mutableListOf<CalendarDayCell>()
        val monthFestivals = mutableListOf<FestivalItem>()

        // Leading empty/prev-month days
        val cursor = (firstOfMonth.clone() as Calendar).apply {
            add(Calendar.DAY_OF_MONTH, -firstDow)
        }
        val totalCells = if (firstDow + daysInMonth > 35) 42 else 35

        repeat(totalCells) {
            val cy = cursor.get(Calendar.YEAR)
            val cm = cursor.get(Calendar.MONTH) + 1
            val cd = cursor.get(Calendar.DAY_OF_MONTH)
            val isCurr = (cy == year && cm == month)
            val (sunrise, _) = computeSunriseSunset(cy, cm, cd, city)
            val tIdx = tithiIndexAt(sunrise)
            val sidSun = siderealSunLongitude(sunrise)
            val amantaIdx = floor(normalizeDeg(sidSun + 30.0) / 30.0).toInt().coerceIn(0, 11)
            val sunSign = floor(sidSun / 30.0).toInt().coerceIn(0, 11)
            val prevSunSign = sunRashiIndexAt(sunrise - 86_400_000L)
            val dayFests = detectFestivalsForDate(cy, cm, cd, tIdx, amantaIdx, sunSign, prevSunSign)
            if (isCurr) monthFestivals.addAll(dayFests)

            cells.add(
                CalendarDayCell(
                    year = cy,
                    month = cm,
                    day = cd,
                    isCurrentMonth = isCurr,
                    shortTithi = VedicConstants.SHORT_TITHI_NAMES[tIdx],
                    tithiIndex = tIdx,
                    isShukla = tIdx < 15,
                    isPurnima = tIdx == 14,
                    isAmavasya = tIdx == 29,
                    isEkadashi = tIdx == 10 || tIdx == 25,
                    festivals = dayFests
                )
            )
            cursor.add(Calendar.DAY_OF_MONTH, 1)
        }
        return Pair(cells, monthFestivals)
    }

    /** Scan next 35 days for auspicious Vivah, Griha Pravesh, Vehicle & Property Muhurat dates */
    fun computeUpcomingEventMuhurats(
        startYear: Int,
        startMonth: Int,
        startDay: Int,
        city: CityLocation
    ): List<EventMuhuratItem> {
        val tz = TimeZone.getTimeZone(city.timeZoneId)
        val cal = Calendar.getInstance(tz).apply { set(startYear, startMonth - 1, startDay, 12, 0, 0) }
        val results = mutableListOf<EventMuhuratItem>()

        val vivahNaks = setOf(3, 4, 9, 11, 12, 14, 16, 18, 20, 25, 26)
        val grihaNaks = setOf(3, 4, 11, 13, 16, 20, 25, 26)
        val vehicleNaks = setOf(0, 6, 7, 12, 14, 21, 22, 23, 26)
        val goodTithis = setOf(1, 2, 4, 6, 9, 10, 12, 16, 17, 19, 21, 24)

        repeat(35) {
            val y = cal.get(Calendar.YEAR)
            val m = cal.get(Calendar.MONTH) + 1
            val d = cal.get(Calendar.DAY_OF_MONTH)
            val dow = cal.get(Calendar.DAY_OF_WEEK) // 1=Sun..7=Sat
            val (sunrise, sunset) = computeSunriseSunset(y, m, d, city)
            val tIdx = tithiIndexAt(sunrise)
            val nIdx = nakshatraIndexAt(sunrise)
            val tithiName = "${if (tIdx < 15) "Shukla" else "Krishna"} ${VedicConstants.TITHI_NAMES[tIdx]}"
            val nakName = VedicConstants.NAKSHATRAS[nIdx].name
            val winLabel = "${formatTime(sunrise + 90 * 60_000L, city.timeZoneId)} – ${formatTime(sunset - 90 * 60_000L, city.timeZoneId)}"

            if (tIdx in goodTithis && dow in listOf(2, 4, 5, 6)) {
                if (nIdx in vivahNaks) {
                    results.add(EventMuhuratItem("Vivah (Marriage)", y, m, d, winLabel, tithiName, nakName, "Uttam"))
                }
                if (nIdx in grihaNaks && dow != 1 && dow != 3) {
                    results.add(EventMuhuratItem("Griha Pravesh", y, m, d, winLabel, tithiName, nakName, "Shubh"))
                }
                if (nIdx in vehicleNaks) {
                    results.add(EventMuhuratItem("Vehicle & Property", y, m, d, winLabel, tithiName, nakName, "Labh"))
                }
            }
            cal.add(Calendar.DAY_OF_MONTH, 1)
        }
        return results
    }

    /** Compute full Vedic Janma Kundali (Sidereal Ascendant + 9 Grahas) */
    fun computeKundali(
        personName: String,
        birthEpochMillis: Long,
        city: CityLocation
    ): KundaliChart {
        val jd = epochMillisToJulianDay(birthEpochMillis)
        val ayanamsha = lahiriAyanamsha(jd)
        val t = (jd - J2000_JD) / 36525.0

        // Local Sidereal Time (degrees) for Ascendant
        val gmst = normalizeDeg(280.46061837 + 360.98564736629 * (jd - J2000_JD) + 0.000387933 * t * t)
        val lst = normalizeDeg(gmst + city.longitude)
        val eps = (23.439291 - 0.0130042 * t) * DEG2RAD
        val lstRad = lst * DEG2RAD
        val latRad = city.latitude * DEG2RAD

        val ascTrop = normalizeDeg(
            atan2(
                cos(lstRad),
                -(sin(lstRad) * cos(eps) + tan(latRad) * sin(eps))
            ) * RAD2DEG
        )
        val lagnaSid = normalizeDeg(ascTrop - ayanamsha)
        val lagnaSign = floor(lagnaSid / 30.0).toInt().coerceIn(0, 11)

        // Planetary mean/perturbed tropical longitudes (compact heliocentric->geocentric Kepler approximation)
        val dDays = jd - J2000_JD
        val sunTrop = tropicalSunLongitude(jd)
        val moonTrop = tropicalMoonLongitude(jd)

        // Mean anomalies & geocentric approximations for 5 classical planets + Rahu/Ketu
        fun approxGeoPlanet(
            meanLon0: Double, dailyRate: Double, periLon: Double, ecc: Double, radiusAu: Double
        ): Pair<Double, Boolean> {
            fun geoAt(dayOffset: Double): Double {
                val d = dDays + dayOffset
                val lP = normalizeDeg(meanLon0 + dailyRate * d)
                val mP = normalizeDeg(lP - periLon) * DEG2RAD
                val vP = lP + (2.0 * ecc * sin(mP) + 1.25 * ecc * ecc * sin(2.0 * mP)) * RAD2DEG
                val rP = radiusAu * (1.0 - ecc * cos(mP))

                val lE = normalizeDeg(100.46435 + 0.98560910 * d)
                val mE = normalizeDeg(lE - 102.93735) * DEG2RAD
                val vE = lE + (2.0 * 0.016709 * sin(mE)) * RAD2DEG
                val rE = 1.000001 * (1.0 - 0.016709 * cos(mE))

                val x = rP * cos(vP * DEG2RAD) - rE * cos(vE * DEG2RAD)
                val y = rP * sin(vP * DEG2RAD) - rE * sin(vE * DEG2RAD)
                return normalizeDeg(atan2(y, x) * RAD2DEG)
            }
            val nowLon = geoAt(0.0)
            val nextLon = geoAt(1.0)
            val delta = ((nextLon - nowLon + 540.0) % 360.0) - 180.0
            return Pair(nowLon, delta < 0.0)
        }

        val (mercTrop, mercRetro) = approxGeoPlanet(252.25084, 4.09233445, 77.45645, 0.205630, 0.387098)
        val (venusTrop, venusRetro) = approxGeoPlanet(181.97973, 1.60213034, 131.53298, 0.006773, 0.723332)
        val (marsTrop, marsRetro) = approxGeoPlanet(355.45332, 0.52403295, 336.04084, 0.093405, 1.523679)
        val (jupTrop, jupRetro) = approxGeoPlanet(34.40438, 0.08309121, 14.75385, 0.048498, 5.203363)
        val (satTrop, satRetro) = approxGeoPlanet(49.94432, 0.03345965, 92.43194, 0.055546, 9.537070)

        val rahuTrop = normalizeDeg(125.04452 - 0.05295377 * dDays)
        val ketuTrop = normalizeDeg(rahuTrop + 180.0)

        fun buildGraha(name: String, code: String, trop: Double, retro: Boolean): GrahaPosition {
            val sid = normalizeDeg(trop - ayanamsha)
            val rIdx = floor(sid / 30.0).toInt().coerceIn(0, 11)
            val nIdx = floor(sid / (360.0 / 27.0)).toInt().coerceIn(0, 26)
            val pada = (floor((sid % (360.0 / 27.0)) / (360.0 / 108.0)).toInt() + 1).coerceIn(1, 4)
            val house = ((rIdx - lagnaSign + 12) % 12) + 1
            return GrahaPosition(
                name = name,
                shortCode = code,
                siderealLongitude = sid,
                rashiIndex = rIdx,
                rashiName = VedicConstants.RASHIS[rIdx].sanskritName,
                degreeInSign = sid % 30.0,
                nakshatraName = VedicConstants.NAKSHATRAS[nIdx].name,
                pada = pada,
                houseNumber = house,
                isRetrograde = retro
            )
        }

        val grahas = listOf(
            buildGraha("Surya (Sun)", "Su", sunTrop, false),
            buildGraha("Chandra (Moon)", "Mo", moonTrop, false),
            buildGraha("Mangal (Mars)", "Ma", marsTrop, marsRetro),
            buildGraha("Budha (Mercury)", "Me", mercTrop, mercRetro),
            buildGraha("Guru (Jupiter)", "Ju", jupTrop, jupRetro),
            buildGraha("Shukra (Venus)", "Ve", venusTrop, venusRetro),
            buildGraha("Shani (Saturn)", "Sa", satTrop, satRetro),
            buildGraha("Rahu", "Ra", rahuTrop, true),
            buildGraha("Ketu", "Ke", ketuTrop, true)
        )

        val moon = grahas[1]
        val sun = grahas[0]
        val moonNakIdx = floor(moon.siderealLongitude / (360.0 / 27.0)).toInt().coerceIn(0, 26)

        return KundaliChart(
            personName = personName.ifBlank { "Janma Kundali" },
            birthEpochMillis = birthEpochMillis,
            city = city,
            ayanamshaDeg = ayanamsha,
            lagnaLongitude = lagnaSid,
            lagnaRashiIndex = lagnaSign,
            lagnaName = VedicConstants.RASHIS[lagnaSign].sanskritName,
            moonRashiIndex = moon.rashiIndex,
            moonRashiName = moon.rashiName,
            sunRashiName = sun.rashiName,
            birthNakshatraIndex = moonNakIdx,
            birthNakshatraName = VedicConstants.NAKSHATRAS[moonNakIdx].name,
            birthNakshatraPada = moon.pada,
            grahas = grahas
        )
    }

    /** 36-Point Ashtakoota Guna Milan compatibility between two Kundalis */
    fun computeGunaMilan(chartA: KundaliChart, chartB: KundaliChart): GunaMilanResult {
        val nakA = VedicConstants.NAKSHATRAS[chartA.birthNakshatraIndex]
        val nakB = VedicConstants.NAKSHATRAS[chartB.birthNakshatraIndex]
        val rA = chartA.moonRashiIndex
        val rB = chartB.moonRashiIndex

        // 1. Varna (1 pt)
        fun varna(r: Int) = when (r) { 3, 7, 11 -> 3; 0, 4, 8 -> 2; 1, 5, 9 -> 1; else -> 0 }
        val varnaScore = if (varna(rA) >= varna(rB)) 1.0 else 0.5

        // 2. Vashya (2 pts)
        val vashyaScore = if (rA == rB || abs(rA - rB) in listOf(4, 8)) 2.0 else 1.0

        // 3. Tara (3 pts)
        val taraDist1 = ((nakB.index - nakA.index + 27) % 27) % 9
        val taraDist2 = ((nakA.index - nakB.index + 27) % 27) % 9
        val goodTaras = setOf(1, 3, 5, 7, 8)
        val taraScore = when {
            taraDist1 in goodTaras && taraDist2 in goodTaras -> 3.0
            taraDist1 in goodTaras || taraDist2 in goodTaras -> 1.5
            else -> 0.5
        }

        // 4. Yoni (4 pts)
        val yoniScore = when {
            nakA.yoni == nakB.yoni -> 4.0
            abs(nakA.yoni - nakB.yoni) <= 3 -> 3.0
            abs(nakA.yoni - nakB.yoni) <= 6 -> 2.0
            else -> 1.0
        }

        // 5. Graha Maitri (5 pts)
        val lordA = VedicConstants.RASHIS[rA].lord
        val lordB = VedicConstants.RASHIS[rB].lord
        val maitriScore = when {
            lordA == lordB -> 5.0
            (lordA in listOf("Surya", "Chandra", "Mangal", "Guru") && lordB in listOf("Surya", "Chandra", "Mangal", "Guru")) -> 4.5
            (lordA in listOf("Shukra", "Shani", "Budha") && lordB in listOf("Shukra", "Shani", "Budha")) -> 4.5
            else -> 3.0
        }

        // 6. Gana (6 pts)
        val ganaScore = when {
            nakA.gana == nakB.gana -> 6.0
            (nakA.gana == 0 && nakB.gana == 1) || (nakA.gana == 1 && nakB.gana == 0) -> 5.0
            else -> 1.0
        }

        // 7. Bhakoot (7 pts)
        val diffSign = ((rB - rA + 12) % 12) + 1
        val bhakootScore = if (diffSign in listOf(1, 3, 4, 7, 10, 11)) 7.0 else 0.0

        // 8. Nadi (8 pts)
        val nadiScore = if (nakA.nadi != nakB.nadi) 8.0 else 0.0

        val kootas = listOf(
            KootaScore("Varna", varnaScore, 1.0, "Spiritual temperament"),
            KootaScore("Vashya", vashyaScore, 2.0, "Mutual affinity"),
            KootaScore("Tara", taraScore, 3.0, "Destiny & well-being"),
            KootaScore("Yoni", yoniScore, 4.0, "Instinctual harmony"),
            KootaScore("Graha Maitri", maitriScore, 5.0, "Mental compatibility"),
            KootaScore("Gana", ganaScore, 6.0, "Core nature alignment"),
            KootaScore("Bhakoot", bhakootScore, 7.0, "Emotional prosperity"),
            KootaScore("Nadi", nadiScore, 8.0, "Vitality & lineage")
        )
        val total = kootas.sumOf { it.obtained }
        val verdict = when {
            total >= 28.0 -> "Excellent Match (Uttam Milan)"
            total >= 22.0 -> "Very Good Match (Shubh Milan)"
            total >= 18.0 -> "Recommended Match (Madhyam Milan)"
            else -> "Requires Deeper Consultation"
        }
        return GunaMilanResult(total, 36.0, verdict, kootas)
    }

    fun formatTime(epochMillis: Long, timeZoneId: String): String {
        val sdf = SimpleDateFormat("hh:mm a", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone(timeZoneId)
        return sdf.format(Date(epochMillis))
    }

    fun formatDateTime(epochMillis: Long, timeZoneId: String): String {
        val sdf = SimpleDateFormat("EEE, dd MMM • hh:mm a", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone(timeZoneId)
        return sdf.format(Date(epochMillis))
    }

    fun formatFullDate(year: Int, month: Int, day: Int): String {
        val cal = Calendar.getInstance().apply { set(year, month - 1, day, 12, 0, 0) }
        return SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.US).format(cal.time)
    }

    fun formatMonthYear(year: Int, month: Int): String {
        val cal = Calendar.getInstance().apply { set(year, month - 1, 1, 12, 0, 0) }
        return SimpleDateFormat("MMMM yyyy", Locale.US).format(cal.time)
    }
}
