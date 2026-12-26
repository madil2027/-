package com.example.domain

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * High-precision astronomical solar ephemeris and spherical trigonometry engine
 * implementing Jean Meeus ("Astronomical Algorithms") equations for prayer times,
 * sun position (altitude & azimuth), Qibla bearing, and Hijri calendar conversion.
 */
object AstronomicalEngine {

    const val KAABA_LAT = 21.422487
    const val KAABA_LON = 39.826206
    private const val EARTH_RADIUS_KM = 6371.0088

    val WORLD_CITIES: List<CityPreset> = listOf(
        CityPreset("cairo", "القاهرة", "مصر", 30.0444, 31.2357, 23.0, "Africa/Cairo", CalculationMethod.EGYPT),
        CityPreset("alex", "الإسكندرية", "مصر", 31.2001, 29.9187, 5.0, "Africa/Cairo", CalculationMethod.EGYPT),
        CityPreset("makkah", "مكة المكرمة", "السعودية", 21.4225, 39.8262, 277.0, "Asia/Riyadh", CalculationMethod.UMM_AL_QURA),
        CityPreset("madinah", "المدينة المنورة", "السعودية", 24.4672, 39.6112, 608.0, "Asia/Riyadh", CalculationMethod.UMM_AL_QURA),
        CityPreset("riyadh", "الرياض", "السعودية", 24.7136, 46.6753, 612.0, "Asia/Riyadh", CalculationMethod.UMM_AL_QURA),
        CityPreset("jeddah", "جدة", "السعودية", 21.4858, 39.1925, 12.0, "Asia/Riyadh", CalculationMethod.UMM_AL_QURA),
        CityPreset("dubai", "دبي", "الإمارات", 25.2048, 55.2708, 5.0, "Asia/Dubai", CalculationMethod.DUBAI),
        CityPreset("abudhabi", "أبوظبي", "الإمارات", 24.4539, 54.3773, 13.0, "Asia/Dubai", CalculationMethod.DUBAI),
        CityPreset("doha", "الدوحة", "قطر", 25.2854, 51.5310, 10.0, "Asia/Qatar", CalculationMethod.QATAR),
        CityPreset("kuwait", "مدينة الكويت", "الكويت", 29.3759, 47.9774, 16.0, "Asia/Kuwait", CalculationMethod.KUWAIT),
        CityPreset("amman", "عمّان", "الأردن", 31.9454, 35.9284, 777.0, "Asia/Amman", CalculationMethod.EGYPT),
        CityPreset("jerusalem", "القدس", "فلسطين", 31.7683, 35.2137, 754.0, "Asia/Jerusalem", CalculationMethod.EGYPT),
        CityPreset("beirut", "بيروت", "لبنان", 33.8938, 35.5018, 40.0, "Asia/Beirut", CalculationMethod.EGYPT),
        CityPreset("baghdad", "بغداد", "العراق", 33.3152, 44.3661, 34.0, "Asia/Baghdad", CalculationMethod.MWL),
        CityPreset("casablanca", "الدار البيضاء", "المغرب", 33.5731, -7.5898, 50.0, "Africa/Casablanca", CalculationMethod.MWL),
        CityPreset("algiers", "الجزائر", "الجزائر", 36.7538, 3.0588, 25.0, "Africa/Algiers", CalculationMethod.MWL),
        CityPreset("tunis", "تونس", "تونس", 36.8065, 10.1815, 4.0, "Africa/Tunis", CalculationMethod.MWL),
        CityPreset("khartoum", "الخرطوم", "السودان", 15.5007, 32.5599, 385.0, "Africa/Khartoum", CalculationMethod.EGYPT),
        CityPreset("istanbul", "إسطنبول", "تركيا", 41.0082, 28.9784, 40.0, "Europe/Istanbul", CalculationMethod.TURKEY),
        CityPreset("london", "لندن", "المملكة المتحدة", 51.5072, -0.1276, 11.0, "Europe/London", CalculationMethod.MWL),
        CityPreset("paris", "باريس", "فرنسا", 48.8566, 2.3522, 35.0, "Europe/Paris", CalculationMethod.MWL),
        CityPreset("berlin", "برلين", "ألمانيا", 52.5200, 13.4050, 34.0, "Europe/Berlin", CalculationMethod.MWL),
        CityPreset("newyork", "نيويورك", "الولايات المتحدة", 40.7128, -74.0060, 10.0, "America/New_York", CalculationMethod.ISNA),
        CityPreset("kualalumpur", "كوالالمبور", "ماليزيا", 3.1390, 101.6869, 66.0, "Asia/Kuala_Lumpur", CalculationMethod.MWL),
        CityPreset("jakarta", "جاكرتا", "إندونيسيا", -6.2088, 106.8456, 8.0, "Asia/Jakarta", CalculationMethod.MWL)
    )

    private val HIJRI_MONTHS_ARABIC = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
        "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
        "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )

    private fun degToRad(deg: Double): Double = deg * PI / 180.0
    private fun radToDeg(rad: Double): Double = rad * 180.0 / PI

    private fun normalizeDegrees(angle: Double): Double {
        var a = angle % 360.0
        if (a < 0) a += 360.0
        return a
    }

    private fun normalizeHours(hours: Double): Double {
        var h = hours % 24.0
        if (h < 0) h += 24.0
        return h
    }

    /** Julian Day at given calendar date and fractional UTC hours. */
    fun julianDay(year: Int, month: Int, day: Int, utcHours: Double = 0.0): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2.0 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + utcHours / 24.0 + b - 1524.5
    }

    private data class SunPosition(
        val declinationDeg: Double,
        val equationOfTimeMinutes: Double,
        val rightAscensionHours: Double
    )

    /** Solar position using Jean Meeus Astronomical Algorithms Chapter 25. */
    private fun computeSunPosition(jd: Double): SunPosition {
        val d = jd - 2451545.0
        val t = d / 36525.0

        val g = normalizeDegrees(357.52911 + t * (35999.05029 - 0.0001537 * t))
        val q = normalizeDegrees(280.46646 + t * (36000.76983 + 0.0003032 * t))
        val e = 0.016708634 - t * (0.000042037 + 0.0000001267 * t)

        val c = (1.914602 - t * (0.004817 + 0.000014 * t)) * sin(degToRad(g)) +
            (0.019993 - 0.000101 * t) * sin(degToRad(2.0 * g)) +
            0.000289 * sin(degToRad(3.0 * g))

        val trueLong = q + c
        val omega = 125.04 - 1934.136 * t
        val lambda = trueLong - 0.00569 - 0.00478 * sin(degToRad(omega))

        val eps0 = 23.0 + (26.0 + (21.448 - t * (46.815 + t * (0.00059 - t * 0.001813))) / 60.0) / 60.0
        val eps = eps0 + 0.00256 * cos(degToRad(omega))

        val decl = radToDeg(asin(sin(degToRad(eps)) * sin(degToRad(lambda))))
        val raDeg = normalizeDegrees(radToDeg(atan2(cos(degToRad(eps)) * sin(degToRad(lambda)), cos(degToRad(lambda)))))
        val raHours = raDeg / 15.0

        // Equation of time in minutes
        val y = tan(degToRad(eps / 2.0)).pow(2.0)
        val l0Rad = degToRad(q)
        val gRad = degToRad(g)
        val eotRad = y * sin(2.0 * l0Rad) -
            2.0 * e * sin(gRad) +
            4.0 * e * y * sin(gRad) * cos(2.0 * l0Rad) -
            0.5 * y * y * sin(4.0 * l0Rad) -
            1.25 * e * e * sin(2.0 * gRad)
        val eotMinutes = 4.0 * radToDeg(eotRad)

        return SunPosition(decl, eotMinutes, raHours)
    }

    /** Compute local time (hours) when sun reaches given altitude angle (negative = below horizon). */
    private fun sunAngleHour(
        latitudeDeg: Double,
        declinationDeg: Double,
        altitudeDeg: Double
    ): Double? {
        val latRad = degToRad(latitudeDeg)
        val decRad = degToRad(declinationDeg)
        val cosH = (sin(degToRad(altitudeDeg)) - sin(latRad) * sin(decRad)) /
            (cos(latRad) * cos(decRad))
        if (cosH < -1.0 || cosH > 1.0 || cosH.isNaN()) return null
        return radToDeg(acos(cosH)) / 15.0
    }

    /** Compute Asr hour offset after solar noon given shadow factor (1 = Standard, 2 = Hanafi). */
    private fun asrOffsetHours(
        latitudeDeg: Double,
        declinationDeg: Double,
        shadowFactor: Int
    ): Double? {
        val latDecDiff = abs(latitudeDeg - declinationDeg)
        val angleRad = atan(1.0 / (shadowFactor + tan(degToRad(latDecDiff))))
        return sunAngleHour(latitudeDeg, declinationDeg, radToDeg(angleRad))
    }

    /** Calculate high-latitude night portion fraction. */
    private fun nightPortion(rule: HighLatitudeRule, angleDeg: Double): Double = when (rule) {
        HighLatitudeRule.MIDDLE_OF_NIGHT -> 0.5
        HighLatitudeRule.SEVENTH_OF_NIGHT -> 1.0 / 7.0
        HighLatitudeRule.ANGLE_BASED -> angleDeg / 60.0
    }

    fun calculateDailySchedule(
        year: Int,
        month: Int,
        day: Int,
        settings: AppSettings,
        methodOverride: CalculationMethod? = null
    ): DailyPrayerSchedule {
        val loc = settings.location
        val method = methodOverride ?: settings.calculationMethod
        val tz = TimeZone.getTimeZone(loc.timeZoneId)

        val noonCal = Calendar.getInstance(tz).apply {
            set(year, month - 1, day, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val tzOffsetHours = tz.getOffset(noonCal.timeInMillis) / 3600000.0
        val baseStartOfDayMillis = Calendar.getInstance(tz).apply {
            set(year, month - 1, day, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        // Iterative refinement using Julian Day at approximate prayer time
        val jdNoon = julianDay(year, month, day, 12.0 - loc.longitude / 15.0)
        val sunNoon = computeSunPosition(jdNoon)
        val transitHours = 12.0 + tzOffsetHours - loc.longitude / 15.0 - sunNoon.equationOfTimeMinutes / 60.0

        val elevationDipDeg = 0.0347 * sqrt(loc.elevationMeters.coerceAtLeast(0.0))
        val horizonAngle = -(0.833333 + elevationDipDeg)

        val fajrAngle = if (method == CalculationMethod.CUSTOM) settings.customFajrAngle else method.fajrAngle
        val ishaAngle = if (method == CalculationMethod.CUSTOM) settings.customIshaAngle else method.ishaAngle

        // Refine each event with its own solar declination & EoT
        fun refineTransit(approxLocalHours: Double): Double {
            val jd = julianDay(year, month, day, approxLocalHours - tzOffsetHours)
            val s = computeSunPosition(jd)
            return 12.0 + tzOffsetHours - loc.longitude / 15.0 - s.equationOfTimeMinutes / 60.0
        }

        val dhuhrHours = refineTransit(transitHours)

        fun refineAngleEvent(approxLocalHours: Double, altitudeDeg: Double, isMorning: Boolean): Double? {
            val jd = julianDay(year, month, day, approxLocalHours - tzOffsetHours)
            val s = computeSunPosition(jd)
            val tr = 12.0 + tzOffsetHours - loc.longitude / 15.0 - s.equationOfTimeMinutes / 60.0
            val offset = sunAngleHour(loc.latitude, s.declinationDeg, altitudeDeg) ?: return null
            return if (isMorning) tr - offset else tr + offset
        }

        val sunriseHours = refineAngleEvent(dhuhrHours - 6.0, horizonAngle, true) ?: (dhuhrHours - 6.0)
        val sunsetHours = refineAngleEvent(dhuhrHours + 6.0, horizonAngle, false) ?: (dhuhrHours + 6.0)
        val maghribHours = sunsetHours + method.maghribOffsetMinutes / 60.0

        val nightDurationHours = normalizeHours(sunriseHours + 24.0 - sunsetHours)

        // Fajr with high-latitude fallback
        val rawFajr = refineAngleEvent(sunriseHours - 1.5, -fajrAngle, true)
        val maxFajrDiff = nightPortion(settings.highLatitudeRule, fajrAngle) * nightDurationHours
        val fajrHours = if (rawFajr == null || (sunriseHours - rawFajr) > maxFajrDiff) {
            sunriseHours - maxFajrDiff
        } else {
            rawFajr
        }

        // Asr
        val asrApprox = dhuhrHours + 3.5
        val asrSun = computeSunPosition(julianDay(year, month, day, asrApprox - tzOffsetHours))
        val asrOffset = asrOffsetHours(loc.latitude, asrSun.declinationDeg, settings.asrMethod.shadowFactor) ?: 3.5
        val asrHours = refineTransit(asrApprox) + asrOffset

        // Isha (interval or angle + high-latitude fallback)
        val hijriDate = toHijriDate(year, month, day, settings.hijriAdjustmentDays)
        val ishaHours = if (method.ishaIntervalMinutes != null) {
            val extraRamadan = if (method == CalculationMethod.UMM_AL_QURA &&
                (settings.ramadanIshaPlus30 || hijriDate.month == 9)
            ) 30 else 0
            maghribHours + (method.ishaIntervalMinutes + extraRamadan) / 60.0
        } else {
            val rawIsha = refineAngleEvent(sunsetHours + 1.5, -ishaAngle, false)
            val maxIshaDiff = nightPortion(settings.highLatitudeRule, ishaAngle) * nightDurationHours
            if (rawIsha == null || (rawIsha - sunsetHours) > maxIshaDiff) {
                sunsetHours + maxIshaDiff
            } else {
                rawIsha
            }
        }

        // Apply per-prayer manual minute offsets (only when not comparing raw methods)
        fun applyOffset(prayer: PrayerType, hours: Double): PrayerTimeEntry {
            val offsetMin = if (methodOverride == null) {
                settings.prayerOffsetsMinutes[prayer] ?: 0
            } else 0
            val totalMin = (hours * 60.0 + offsetMin).let {
                // Keep within sensible day bounds (allow slight wrap display gracefully)
                ((it % 1440.0) + 1440.0) % 1440.0
            }
            val roundedMin = totalMin.roundToLong()
            val epochMillis = baseStartOfDayMillis + roundedMin * 60_000L
            return PrayerTimeEntry(
                prayer = prayer,
                timeMinutesFromMidnight = roundedMin.toDouble(),
                epochMillis = epochMillis
            )
        }

        val entries = mapOf(
            PrayerType.FAJR to applyOffset(PrayerType.FAJR, fajrHours),
            PrayerType.SUNRISE to applyOffset(PrayerType.SUNRISE, sunriseHours),
            PrayerType.DHUHR to applyOffset(PrayerType.DHUHR, dhuhrHours),
            PrayerType.ASR to applyOffset(PrayerType.ASR, asrHours),
            PrayerType.MAGHRIB to applyOffset(PrayerType.MAGHRIB, maghribHours),
            PrayerType.ISHA to applyOffset(PrayerType.ISHA, ishaHours)
        )

        // Islamic night divisions (from Maghrib to next Fajr)
        val maghribMillis = entries.getValue(PrayerType.MAGHRIB).epochMillis
        val fajrNextOffsetHours = normalizeHours(fajrHours + 24.0 - maghribHours)
        val nightDurationMillis = (fajrNextOffsetHours * 3600_000.0).roundToLong()

        val firstThirdEnd = maghribMillis + nightDurationMillis / 3L
        val islamicMidnight = maghribMillis + nightDurationMillis / 2L
        val lastThirdStart = maghribMillis + (nightDurationMillis * 2L) / 3L

        return DailyPrayerSchedule(
            year = year,
            month = month,
            day = day,
            hijriDate = hijriDate,
            entries = entries,
            solarNoonMinutes = dhuhrHours * 60.0,
            daylightDurationMinutes = (sunsetHours - sunriseHours).coerceAtLeast(0.0) * 60.0,
            nightDurationMinutes = fajrNextOffsetHours * 60.0,
            islamicMidnightEpochMillis = islamicMidnight,
            lastThirdStartEpochMillis = lastThirdStart,
            firstThirdEndEpochMillis = firstThirdEnd,
            methodUsed = method
        )
    }

    /** Compute live solar telemetry (altitude, azimuth, declination, EoT, JD) at any instant. */
    fun computeSolarTelemetry(
        epochMillis: Long,
        location: GeoLocation,
        todaySchedule: DailyPrayerSchedule
    ): SolarTelemetry {
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = epochMillis
        }
        val utcHours = utcCal.get(Calendar.HOUR_OF_DAY) +
            utcCal.get(Calendar.MINUTE) / 60.0 +
            utcCal.get(Calendar.SECOND) / 3600.0
        val jd = julianDay(
            utcCal.get(Calendar.YEAR),
            utcCal.get(Calendar.MONTH) + 1,
            utcCal.get(Calendar.DAY_OF_MONTH),
            utcHours
        )
        val sun = computeSunPosition(jd)

        // Greenwich Mean Sidereal Time in hours
        val d = jd - 2451545.0
        val t = d / 36525.0
        val gmstDeg = normalizeDegrees(
            280.46061837 + 360.98564736629 * d + 0.000387933 * t * t - t * t * t / 38710000.0
        )
        val lstHours = normalizeHours(gmstDeg / 15.0 + location.longitude / 15.0)
        val hourAngleDeg = (lstHours - sun.rightAscensionHours) * 15.0

        val latRad = degToRad(location.latitude)
        val decRad = degToRad(sun.declinationDeg)
        val haRad = degToRad(hourAngleDeg)

        val sinAlt = sin(latRad) * sin(decRad) + cos(latRad) * cos(decRad) * cos(haRad)
        val altitudeDeg = radToDeg(asin(sinAlt.coerceIn(-1.0, 1.0)))

        val y = -sin(haRad)
        val x = tan(decRad) * cos(latRad) - sin(latRad) * cos(haRad)
        val azimuthDeg = normalizeDegrees(radToDeg(atan2(y, x)))

        val sunriseMs = todaySchedule.entries.getValue(PrayerType.SUNRISE).epochMillis
        val maghribMs = todaySchedule.entries.getValue(PrayerType.MAGHRIB).epochMillis
        val progress = when {
            epochMillis <= sunriseMs -> 0f
            epochMillis >= maghribMs -> 1f
            else -> ((epochMillis - sunriseMs).toFloat() / (maghribMs - sunriseMs).coerceAtLeast(1L)).coerceIn(0f, 1f)
        }

        return SolarTelemetry(
            julianDay = jd,
            solarDeclinationDeg = sun.declinationDeg,
            equationOfTimeMinutes = sun.equationOfTimeMinutes,
            currentAltitudeDeg = altitudeDeg,
            currentAzimuthDeg = azimuthDeg,
            sunDayProgress = progress
        )
    }

    /** Great-circle bearing to Kaaba (clockwise from True North, 0..360°). */
    fun calculateQiblaBearing(latitude: Double, longitude: Double): Double {
        val lat1 = degToRad(latitude)
        val lon1 = degToRad(longitude)
        val lat2 = degToRad(KAABA_LAT)
        val lon2 = degToRad(KAABA_LON)
        val dLon = lon2 - lon1

        val y = sin(dLon)
        val x = cos(lat1) * tan(lat2) - sin(lat1) * cos(dLon)
        return normalizeDegrees(radToDeg(atan2(y, x)))
    }

    /** Haversine great-circle distance to Kaaba in kilometers. */
    fun calculateDistanceToKaabaKm(latitude: Double, longitude: Double): Double {
        val lat1 = degToRad(latitude)
        val lat2 = degToRad(KAABA_LAT)
        val dLat = degToRad(KAABA_LAT - latitude)
        val dLon = degToRad(KAABA_LON - longitude)
        val a = sin(dLat / 2).pow(2) + cos(lat1) * cos(lat2) * sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt((1 - a).coerceAtLeast(0.0)))
        return EARTH_RADIUS_KM * c
    }

    fun smallestAngularDifference(a: Double, b: Double): Double {
        val diff = ((a - b + 540.0) % 360.0) - 180.0
        return abs(diff)
    }

    fun signedAngularDifference(target: Double, current: Double): Double {
        return ((target - current + 540.0) % 360.0) - 180.0
    }

    /** Convert Gregorian date to Hijri date using Kuwaiti/astronomical tabular algorithm. */
    fun toHijriDate(year: Int, month: Int, day: Int, adjustmentDays: Int = 0): HijriDate {
        val cal = Calendar.getInstance().apply {
            set(year, month - 1, day)
            add(Calendar.DAY_OF_MONTH, adjustmentDays)
        }
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)

        val jd = julianDay(y, m, d, 12.0)
        val l0 = floor(jd + 0.5) - 1948440L + 10632L
        val n = floor((l0 - 1.0) / 10631.0)
        var l = l0 - 10631.0 * n + 354.0
        val j = (floor((10985.0 - l) / 5316.0)) * (floor((50.0 * l) / 17719.0)) +
            (floor(l / 5670.0)) * (floor((43.0 * l) / 15238.0))
        l = l - (floor((30.0 - j) / 15.0)) * (floor((17719.0 * j) / 50.0)) -
            (floor(j / 16.0)) * (floor((15238.0 * j) / 43.0)) + 29.0
        val hMonth = floor((24.0 * l) / 709.0).toInt().coerceIn(1, 12)
        val hDay = (l - floor((709.0 * hMonth) / 24.0)).toInt().coerceIn(1, 30)
        val hYear = (30.0 * n + j - 30.0).toInt()

        return HijriDate(
            day = hDay,
            month = hMonth,
            year = hYear,
            monthNameArabic = HIJRI_MONTHS_ARABIC.getOrElse(hMonth - 1) { "محرم" }
        )
    }

    /** Compare Fajr & Isha & Dhuhr times across all calculation methods for today. */
    fun compareMethodsForDate(
        year: Int,
        month: Int,
        day: Int,
        settings: AppSettings
    ): List<DailyPrayerSchedule> {
        return CalculationMethod.entries
            .filter { it != CalculationMethod.CUSTOM }
            .map { method -> calculateDailySchedule(year, month, day, settings, methodOverride = method) }
    }

    /** Calculate entire month of daily schedules for calendar & solar curve visualization. */
    fun calculateMonthSchedules(
        year: Int,
        month: Int,
        settings: AppSettings
    ): List<DailyPrayerSchedule> {
        val cal = Calendar.getInstance(TimeZone.getTimeZone(settings.location.timeZoneId)).apply {
            set(year, month - 1, 1)
        }
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        return (1..daysInMonth).map { day ->
            calculateDailySchedule(year, month, day, settings)
        }
    }

    fun formatMinutes(minutesFromMidnight: Double, use24Hour: Boolean): String {
        val total = (((minutesFromMidnight.roundToLong()) % 1440L) + 1440L) % 1440L
        val h = (total / 60L).toInt()
        val m = (total % 60L).toInt()
        return if (use24Hour) {
            String.format(java.util.Locale.US, "%02d:%02d", h, m)
        } else {
            val h12 = when {
                h == 0 -> 12
                h > 12 -> h - 12
                else -> h
            }
            val period = if (h < 12) "ص" else "م"
            String.format(java.util.Locale.US, "%d:%02d %s", h12, m, period)
        }
    }

    fun formatEpochTime(epochMillis: Long, timeZoneId: String, use24Hour: Boolean): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone(timeZoneId)).apply {
            timeInMillis = epochMillis
        }
        val h = cal.get(Calendar.HOUR_OF_DAY)
        val m = cal.get(Calendar.MINUTE)
        return if (use24Hour) {
            String.format(java.util.Locale.US, "%02d:%02d", h, m)
        } else {
            val h12 = when {
                h == 0 -> 12
                h > 12 -> h - 12
                else -> h
            }
            val period = if (h < 12) "ص" else "م"
            String.format(java.util.Locale.US, "%d:%02d %s", h12, m, period)
        }
    }

    fun formatCountdown(remainingMillis: Long): String {
        val safeSec = (remainingMillis.coerceAtLeast(0L)) / 1000L
        val h = safeSec / 3600L
        val m = (safeSec % 3600L) / 60L
        val s = safeSec % 60L
        return String.format(java.util.Locale.US, "%02d:%02d:%02d", h, m, s)
    }

    fun formatDurationArabic(minutes: Double): String {
        val total = minutes.roundToLong().coerceAtLeast(0L)
        val h = total / 60L
        val m = total % 60L
        return "${h} س و ${m} د"
    }

    fun arabicCompassDirection(degrees: Double): String {
        val d = normalizeDegrees(degrees)
        return when {
            d < 22.5 || d >= 337.5 -> "الشمال"
            d < 67.5 -> "الشمال الشرقي"
            d < 112.5 -> "الشرق"
            d < 157.5 -> "الجنوب الشرقي"
            d < 202.5 -> "الجنوب"
            d < 247.5 -> "الجنوب الغربي"
            d < 292.5 -> "الغرب"
            else -> "الشمال الغربي"
        }
    }
}
