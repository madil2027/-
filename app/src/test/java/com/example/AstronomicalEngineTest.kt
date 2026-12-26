package com.example

import com.example.domain.AppSettings
import com.example.domain.AsrMethod
import com.example.domain.AstronomicalEngine
import com.example.domain.CalculationMethod
import com.example.domain.GeoLocation
import com.example.domain.PrayerType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AstronomicalEngineTest {

    @Test
    fun qiblaBearing_knownCitiesAreAccurate() {
        // Cairo to Makkah ≈ 136.1°
        val cairo = AstronomicalEngine.calculateQiblaBearing(30.0444, 31.2357)
        assertEquals(136.1, cairo, 1.0)

        // London to Makkah ≈ 118.9°
        val london = AstronomicalEngine.calculateQiblaBearing(51.5072, -0.1276)
        assertEquals(118.9, london, 1.0)

        // New York to Makkah ≈ 58.5°
        val nyc = AstronomicalEngine.calculateQiblaBearing(40.7128, -74.0060)
        assertEquals(58.5, nyc, 1.0)
    }

    @Test
    fun distanceToKaaba_cairoIsApprox1280km() {
        val dist = AstronomicalEngine.calculateDistanceToKaabaKm(30.0444, 31.2357)
        assertEquals(1285.0, dist, 20.0)
    }

    @Test
    fun prayerTimes_areChronologicallyOrderedAndReasonable() {
        val settings = AppSettings(
            location = GeoLocation("القاهرة", "مصر", 30.0444, 31.2357, 23.0, "Africa/Cairo"),
            calculationMethod = CalculationMethod.EGYPT,
            asrMethod = AsrMethod.STANDARD
        )
        val sched = AstronomicalEngine.calculateDailySchedule(2026, 12, 26, settings)
        val fajr = sched.entries.getValue(PrayerType.FAJR).timeMinutesFromMidnight
        val sunrise = sched.entries.getValue(PrayerType.SUNRISE).timeMinutesFromMidnight
        val dhuhr = sched.entries.getValue(PrayerType.DHUHR).timeMinutesFromMidnight
        val asr = sched.entries.getValue(PrayerType.ASR).timeMinutesFromMidnight
        val maghrib = sched.entries.getValue(PrayerType.MAGHRIB).timeMinutesFromMidnight
        val isha = sched.entries.getValue(PrayerType.ISHA).timeMinutesFromMidnight

        assertTrue("Fajr < Sunrise", fajr < sunrise)
        assertTrue("Sunrise < Dhuhr", sunrise < dhuhr)
        assertTrue("Dhuhr < Asr", dhuhr < asr)
        assertTrue("Asr < Maghrib", asr < maghrib)
        assertTrue("Maghrib < Isha", maghrib < isha)

        // Cairo winter Fajr around 05:15 (315m), Dhuhr around 11:55 (715m), Maghrib around 17:02 (1022m)
        assertEquals(315.0, fajr, 15.0)
        assertEquals(715.0, dhuhr, 15.0)
        assertEquals(1022.0, maghrib, 15.0)
    }

    @Test
    fun ummAlQura_ishaIsExactly90MinAfterMaghribOutsideRamadan() {
        val settings = AppSettings(
            location = GeoLocation("مكة", "السعودية", 21.4225, 39.8262, 277.0, "Asia/Riyadh"),
            calculationMethod = CalculationMethod.UMM_AL_QURA,
            ramadanIshaPlus30 = false
        )
        val sched = AstronomicalEngine.calculateDailySchedule(2026, 12, 26, settings)
        val maghrib = sched.entries.getValue(PrayerType.MAGHRIB).timeMinutesFromMidnight
        val isha = sched.entries.getValue(PrayerType.ISHA).timeMinutesFromMidnight
        assertEquals(90.0, isha - maghrib, 1.0)
    }

    @Test
    fun hanafiAsr_isLaterThanStandardAsr() {
        val loc = GeoLocation("القاهرة", "مصر", 30.0444, 31.2357, 23.0, "Africa/Cairo")
        val std = AstronomicalEngine.calculateDailySchedule(
            2026, 6, 21, AppSettings(location = loc, asrMethod = AsrMethod.STANDARD)
        ).entries.getValue(PrayerType.ASR).timeMinutesFromMidnight
        val hanafi = AstronomicalEngine.calculateDailySchedule(
            2026, 6, 21, AppSettings(location = loc, asrMethod = AsrMethod.HANAFI)
        ).entries.getValue(PrayerType.ASR).timeMinutesFromMidnight
        assertTrue("Hanafi Asr ($hanafi) should be later than Standard Asr ($std)", hanafi > std + 30.0)
    }
}
