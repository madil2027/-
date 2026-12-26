package com.example.domain

import androidx.annotation.RawRes
import com.example.R

enum class PrayerType(
    val arabicName: String,
    val shortName: String,
    val isObligatory: Boolean,
    val defaultSoundId: String
) {
    FAJR("الفجر", "الفجر", true, "adhan_fajr_salah"),
    SUNRISE("الشروق", "الشروق", false, "adhan_takbir_short"),
    DHUHR("الظهر", "الظهر", true, "adhan_makkah_hijaz"),
    ASR("العصر", "العصر", true, "adhan_cairo_bayati"),
    MAGHRIB("المغرب", "المغرب", true, "adhan_madinah_rast"),
    ISHA("العشاء", "العشاء", true, "adhan_quds_saba")
}

enum class CalculationMethod(
    val arabicName: String,
    val shortName: String,
    val region: String,
    val fajrAngle: Double,
    val ishaAngle: Double,
    val ishaIntervalMinutes: Int? = null,
    val maghribOffsetMinutes: Double = 0.0
) {
    EGYPT(
        arabicName = "الهيئة المصرية العامة للمساحة",
        shortName = "المصرية للمساحة",
        region = "مصر وشمال أفريقيا",
        fajrAngle = 19.5,
        ishaAngle = 17.5
    ),
    UMM_AL_QURA(
        arabicName = "جامعة أم القرى (مكة المكرمة)",
        shortName = "أم القرى",
        region = "السعودية والخليج",
        fajrAngle = 18.5,
        ishaAngle = 0.0,
        ishaIntervalMinutes = 90
    ),
    MWL(
        arabicName = "رابطة العالم الإسلامي",
        shortName = "رابطة العالم الإسلامي",
        region = "أوروبا والعالم",
        fajrAngle = 18.0,
        ishaAngle = 17.0
    ),
    KARACHI(
        arabicName = "جامعة العلوم الإسلامية بكراتشي",
        shortName = "كراتشي",
        region = "باكستان وجنوب آسيا",
        fajrAngle = 18.0,
        ishaAngle = 18.0
    ),
    ISNA(
        arabicName = "الجمعية الإسلامية لأمريكا الشمالية",
        shortName = "ISNA",
        region = "أمريكا الشمالية",
        fajrAngle = 15.0,
        ishaAngle = 15.0
    ),
    DUBAI(
        arabicName = "دائرة الشؤون الإسلامية بدبي",
        shortName = "دبي",
        region = "الإمارات العربية المتحدة",
        fajrAngle = 18.2,
        ishaAngle = 18.2
    ),
    KUWAIT(
        arabicName = "وزارة الأوقاف الكويتية",
        shortName = "الكويت",
        region = "الكويت",
        fajrAngle = 18.0,
        ishaAngle = 17.5
    ),
    QATAR(
        arabicName = "التقويم القطري",
        shortName = "قطر",
        region = "قطر",
        fajrAngle = 18.0,
        ishaAngle = 0.0,
        ishaIntervalMinutes = 90
    ),
    TURKEY(
        arabicName = "رئاسة الشؤون الدينية التركية",
        shortName = "ديانت تركيا",
        region = "تركيا",
        fajrAngle = 18.0,
        ishaAngle = 17.0
    ),
    CUSTOM(
        arabicName = "حساب فلكي مخصص",
        shortName = "مخصص",
        region = "زوايا فلكية يدوية",
        fajrAngle = 18.0,
        ishaAngle = 17.0
    )
}

enum class AsrMethod(val arabicName: String, val subtitle: String, val shadowFactor: Int) {
    STANDARD("الجمهور (الشافعي والمالكي والحنبلي)", "طول الظل = مثل طول الشيء", 1),
    HANAFI("المذهب الحنفي", "طول الظل = مثلي طول الشيء", 2)
}

enum class HighLatitudeRule(val arabicName: String, val description: String) {
    MIDDLE_OF_NIGHT("منتصف الليل", "تقدير الفجر والعشاء عند منتصف الليل كحد أقصى"),
    SEVENTH_OF_NIGHT("سُبع الليل", "تخصيص 1/7 من الليل للفجر والعشاء"),
    ANGLE_BASED("مبني على الزاوية", "تقسيم الليل بنسبة زاوية الصلاة إلى 60°")
}

enum class AlertMode(val arabicName: String, val shortLabel: String) {
    ADHAN("صوت أذان كامل", "أذان"),
    CHIME("إشعار بنغمة هادئة", "نغمة"),
    SILENT("إشعار صامت", "صامت"),
    OFF("إيقاف التنبيه", "مغلق")
}

enum class ThemeMode(val arabicName: String) {
    DARK("ليلي سماوي"),
    LIGHT("نهاري عاجي"),
    SYSTEM("تلقائي")
}

data class AdhanSoundOption(
    val id: String,
    val arabicName: String,
    val maqamSubtitle: String,
    @RawRes val rawResId: Int? = null,
    val isSystemDefault: Boolean = false,
    val isCustomUri: Boolean = false
) {
    companion object {
        val BUILT_IN: List<AdhanSoundOption> = listOf(
            AdhanSoundOption(
                id = "adhan_makkah_hijaz",
                arabicName = "أذان مكة المكرمة",
                maqamSubtitle = "مقام الحجاز المهيب",
                rawResId = R.raw.adhan_makkah_hijaz
            ),
            AdhanSoundOption(
                id = "adhan_madinah_rast",
                arabicName = "أذان المسجد النبوي",
                maqamSubtitle = "مقام الراست الهادئ",
                rawResId = R.raw.adhan_madinah_rast
            ),
            AdhanSoundOption(
                id = "adhan_cairo_bayati",
                arabicName = "أذان القاهرة",
                maqamSubtitle = "مقام البياتي الأصيل",
                rawResId = R.raw.adhan_cairo_bayati
            ),
            AdhanSoundOption(
                id = "adhan_quds_saba",
                arabicName = "أذان المسجد الأقصى",
                maqamSubtitle = "مقام الصبا الخاشع",
                rawResId = R.raw.adhan_quds_saba
            ),
            AdhanSoundOption(
                id = "adhan_fajr_salah",
                arabicName = "أذان الفجر الروحاني",
                maqamSubtitle = "نغمة فجر هادئة متصاعدة",
                rawResId = R.raw.adhan_fajr_salah
            ),
            AdhanSoundOption(
                id = "adhan_takbir_short",
                arabicName = "تكبيرة مختصرة",
                maqamSubtitle = "رنين ذهبي سريع",
                rawResId = R.raw.adhan_takbir_short
            ),
            AdhanSoundOption(
                id = "alert_pre_prayer",
                arabicName = "جرس التنبيه الهادئ",
                maqamSubtitle = "نغمة رقيقة للتذكير",
                rawResId = R.raw.alert_pre_prayer
            ),
            AdhanSoundOption(
                id = "system_alarm",
                arabicName = "نغمة المنبه الافتراضية",
                maqamSubtitle = "من أصوات النظام",
                rawResId = null,
                isSystemDefault = true
            )
        )

        const val CUSTOM_URI_ID = "custom_uri"

        fun findById(id: String): AdhanSoundOption {
            if (id == CUSTOM_URI_ID) {
                return AdhanSoundOption(
                    id = CUSTOM_URI_ID,
                    arabicName = "نغمة مخصصة من الجهاز",
                    maqamSubtitle = "ملف صوتي مختار يدوياً",
                    isCustomUri = true
                )
            }
            return BUILT_IN.firstOrNull { it.id == id } ?: BUILT_IN.first()
        }
    }
}

data class PrayerAlertConfig(
    val prayer: PrayerType,
    val mode: AlertMode = if (prayer.isObligatory) AlertMode.ADHAN else AlertMode.OFF,
    val soundId: String = prayer.defaultSoundId,
    val customSoundUri: String? = null,
    val customSoundTitle: String? = null,
    val preAlertEnabled: Boolean = prayer.isObligatory,
    val preAlertMinutes: Int = when (prayer) {
        PrayerType.FAJR -> 20
        PrayerType.SUNRISE -> 10
        PrayerType.DHUHR -> 10
        PrayerType.ASR -> 10
        PrayerType.MAGHRIB -> 15
        PrayerType.ISHA -> 10
    },
    val preAlertSoundId: String = "alert_pre_prayer",
    val vibrate: Boolean = true,
    val volumePercent: Int = 90,
    val overrideSilentMode: Boolean = prayer.isObligatory
) {
    val activeSoundLabel: String
        get() = if (soundId == AdhanSoundOption.CUSTOM_URI_ID && !customSoundTitle.isNullOrBlank()) {
            customSoundTitle
        } else {
            AdhanSoundOption.findById(soundId).arabicName
        }
}

data class GeoLocation(
    val name: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val elevationMeters: Double = 0.0,
    val timeZoneId: String = "Africa/Cairo",
    val isFromGps: Boolean = false
) {
    val formattedCoordinates: String
        get() {
            val latDir = if (latitude >= 0) "N" else "S"
            val lonDir = if (longitude >= 0) "E" else "W"
            return String.format(java.util.Locale.US, "%.4f° %s  •  %.4f° %s", kotlin.math.abs(latitude), latDir, kotlin.math.abs(longitude), lonDir)
        }
}

data class CityPreset(
    val id: String,
    val name: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val elevationMeters: Double,
    val timeZoneId: String,
    val recommendedMethod: CalculationMethod
)

data class HijriDate(
    val day: Int,
    val month: Int,
    val year: Int,
    val monthNameArabic: String
) {
    val formattedArabic: String
        get() = "$day $monthNameArabic $year هـ"
}

data class PrayerTimeEntry(
    val prayer: PrayerType,
    val timeMinutesFromMidnight: Double, // Local clock time in minutes (0..1440)
    val epochMillis: Long
)

data class DailyPrayerSchedule(
    val year: Int,
    val month: Int, // 1..12
    val day: Int,   // 1..31
    val hijriDate: HijriDate,
    val entries: Map<PrayerType, PrayerTimeEntry>,
    val solarNoonMinutes: Double,
    val daylightDurationMinutes: Double,
    val nightDurationMinutes: Double,
    val islamicMidnightEpochMillis: Long,
    val lastThirdStartEpochMillis: Long,
    val firstThirdEndEpochMillis: Long,
    val methodUsed: CalculationMethod
)

data class SolarTelemetry(
    val julianDay: Double,
    val solarDeclinationDeg: Double,
    val equationOfTimeMinutes: Double,
    val currentAltitudeDeg: Double,
    val currentAzimuthDeg: Double,
    val sunDayProgress: Float // 0f..1f between Fajr/Sunrise and Maghrib
)

data class QiblaInfo(
    val trueBearingDeg: Double, // 0..360 clockwise from True North
    val distanceKm: Double,
    val magneticDeclinationDeg: Double,
    val sunAzimuthDeg: Double,
    val sunQiblaDeltaDeg: Double // Absolute smallest angle between Sun and Qibla
)

data class AppSettings(
    val location: GeoLocation = GeoLocation(
        name = "القاهرة",
        country = "مصر",
        latitude = 30.0444,
        longitude = 31.2357,
        elevationMeters = 23.0,
        timeZoneId = "Africa/Cairo",
        isFromGps = false
    ),
    val calculationMethod: CalculationMethod = CalculationMethod.EGYPT,
    val asrMethod: AsrMethod = AsrMethod.STANDARD,
    val highLatitudeRule: HighLatitudeRule = HighLatitudeRule.MIDDLE_OF_NIGHT,
    val customFajrAngle: Double = 18.0,
    val customIshaAngle: Double = 17.0,
    val ramadanIshaPlus30: Boolean = false,
    val prayerOffsetsMinutes: Map<PrayerType, Int> = emptyMap(),
    val prayerAlerts: Map<PrayerType, PrayerAlertConfig> = PrayerType.entries.associateWith { PrayerAlertConfig(it) },
    val use24HourFormat: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val useTrueNorthCompass: Boolean = true,
    val hijriAdjustmentDays: Int = 0
)
