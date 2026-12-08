package com.example

import com.example.data.firebase.AlarmCategory
import com.example.data.firebase.LunarTradition
import com.example.domain.panchang.VedicAstronomyEngine
import com.example.domain.panchang.VedicConstants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class VedicAstronomyEngineTest {

    @Test
    fun dailyPanchangComputesValidSunMoonAndLimbs() {
        val panchang = VedicAstronomyEngine.computeDailyPanchang(
            year = 2026,
            month = 12,
            day = 8,
            city = VedicConstants.DEFAULT_CITY,
            tradition = LunarTradition.PURNIMANTA
        )
        assertTrue("Sunrise must be before sunset", panchang.sunriseMillis < panchang.sunsetMillis)
        assertEquals(8, panchang.dayChoghadiya.size)
        assertEquals(8, panchang.nightChoghadiya.size)
        assertEquals(24, panchang.horas.size)
        assertTrue(panchang.nakshatraPada in 1..4)
        assertTrue(panchang.tithi.endEpochMillis > panchang.sunriseMillis)
        assertTrue(panchang.nakshatra.endEpochMillis > panchang.sunriseMillis)
        assertTrue(panchang.karana.endEpochMillis > panchang.sunriseMillis)
    }

    @Test
    fun findNextTransitionLocatesExactNakshatraRashiAndKaranaOnsets() {
        val start = Calendar.getInstance(TimeZone.getTimeZone("Asia/Kolkata")).apply {
            set(2026, Calendar.DECEMBER, 8, 9, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val nextRohini = VedicAstronomyEngine.findNextTransition(AlarmCategory.NAKSHATRA, 3, start)
        assertTrue(nextRohini > start)
        assertEquals(3, VedicAstronomyEngine.nakshatraIndexAt(nextRohini + 60_000L))

        val nextVrishabha = VedicAstronomyEngine.findNextTransition(AlarmCategory.RASHI, 1, start)
        assertTrue(nextVrishabha > start)
        assertEquals(1, VedicAstronomyEngine.moonRashiIndexAt(nextVrishabha + 60_000L))

        val nextBava = VedicAstronomyEngine.findNextTransition(AlarmCategory.KARANA, 0, start)
        assertTrue(nextBava > start)
        assertEquals(0, VedicAstronomyEngine.karanaIndexAt(nextBava + 60_000L))
    }

    @Test
    fun kundaliAndGunaMilanProduceValidScores() {
        val cal1 = Calendar.getInstance(TimeZone.getTimeZone("Asia/Kolkata")).apply {
            set(1996, Calendar.AUGUST, 15, 10, 30, 0)
        }
        val cal2 = Calendar.getInstance(TimeZone.getTimeZone("Asia/Kolkata")).apply {
            set(1997, Calendar.NOVEMBER, 20, 14, 15, 0)
        }
        val chart1 = VedicAstronomyEngine.computeKundali("Person A", cal1.timeInMillis, VedicConstants.DEFAULT_CITY)
        val chart2 = VedicAstronomyEngine.computeKundali("Person B", cal2.timeInMillis, VedicConstants.DEFAULT_CITY)

        assertEquals(9, chart1.grahas.size)
        assertTrue(chart1.lagnaRashiIndex in 0..11)
        val milan = VedicAstronomyEngine.computeGunaMilan(chart1, chart2)
        assertEquals(8, milan.kootas.size)
        assertTrue(milan.totalObtained in 0.0..36.0)
    }
}
