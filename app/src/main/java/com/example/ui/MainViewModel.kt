package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SettingsRepository
import com.example.domain.AlertMode
import com.example.domain.AppSettings
import com.example.domain.AsrMethod
import com.example.domain.AstronomicalEngine
import com.example.domain.CalculationMethod
import com.example.domain.CityPreset
import com.example.domain.DailyPrayerSchedule
import com.example.domain.GeoLocation
import com.example.domain.HighLatitudeRule
import com.example.domain.PrayerAlertConfig
import com.example.domain.PrayerType
import com.example.domain.QiblaInfo
import com.example.domain.SolarTelemetry
import com.example.domain.ThemeMode
import com.example.location.CompassReading
import com.example.location.CompassSensorManager
import com.example.location.LocationHelper
import com.example.notifications.AdhanAlarmScheduler
import com.example.notifications.AdhanAudioPlayer
import com.example.notifications.AdhanNotificationHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.TimeZone

data class NextPrayerState(
    val nextPrayer: PrayerType,
    val previousPrayer: PrayerType,
    val nextPrayerEpochMillis: Long,
    val remainingMillis: Long,
    val segmentProgress: Float,
    val isNextDay: Boolean
)

data class MihrabUiState(
    val settings: AppSettings = AppSettings(),
    val nowMillis: Long = System.currentTimeMillis(),
    val todaySchedule: DailyPrayerSchedule? = null,
    val nextPrayerState: NextPrayerState? = null,
    val solarTelemetry: SolarTelemetry? = null,
    val qiblaInfo: QiblaInfo? = null,
    val compassReading: CompassReading = CompassReading(),
    val selectedMonthYear: Pair<Int, Int> = run {
        val c = Calendar.getInstance()
        (c.get(Calendar.MONTH) + 1) to c.get(Calendar.YEAR)
    },
    val monthSchedules: List<DailyPrayerSchedule> = emptyList(),
    val methodComparisons: List<DailyPrayerSchedule> = emptyList(),
    val isLocatingGps: Boolean = false,
    val statusMessage: String? = null,
    val exactAlarmGranted: Boolean = true,
    val notificationPermissionGranted: Boolean = true,
    val playingSoundKey: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = SettingsRepository(application)
    private val _uiState = MutableStateFlow(MihrabUiState())
    val uiState: StateFlow<MihrabUiState> = _uiState.asStateFlow()

    private val compassManager = CompassSensorManager(application) { reading ->
        _uiState.update { it.copy(compassReading = reading) }
    }

    init {
        AdhanNotificationHelper.ensureChannels(application)
        refreshPermissionFlags()

        viewModelScope.launch {
            repo.settingsFlow.collect { settings ->
                compassManager.updateLocation(settings.location)
                _uiState.update { current ->
                    computeDerivedState(current.copy(settings = settings), System.currentTimeMillis())
                }
                AdhanAlarmScheduler.rescheduleAll(getApplication(), settings)
            }
        }

        viewModelScope.launch {
            AdhanAudioPlayer.playingSoundKey.collect { key ->
                _uiState.update { it.copy(playingSoundKey = key) }
            }
        }

        // High-precision 1-second ticker for live countdown & solar arc
        viewModelScope.launch {
            while (true) {
                val now = System.currentTimeMillis()
                _uiState.update { state ->
                    if (state.todaySchedule == null) state else updateLiveClock(state, now)
                }
                delay(1000L)
            }
        }
    }

    fun startCompass() {
        compassManager.start()
    }

    fun stopCompass() {
        compassManager.stop()
    }

    fun refreshPermissionFlags() {
        val ctx = getApplication<Application>()
        _uiState.update {
            it.copy(
                exactAlarmGranted = AdhanAlarmScheduler.canScheduleExactAlarms(ctx),
                notificationPermissionGranted = AdhanNotificationHelper.hasNotificationPermission(ctx)
            )
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    private fun computeDerivedState(base: MihrabUiState, nowMillis: Long): MihrabUiState {
        val settings = base.settings
        val tz = TimeZone.getTimeZone(settings.location.timeZoneId)
        val cal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)

        val today = AstronomicalEngine.calculateDailySchedule(y, m, d, settings)
        val (selMonth, selYear) = base.selectedMonthYear
        val monthList = AstronomicalEngine.calculateMonthSchedules(selYear, selMonth, settings)
        val comparisons = AstronomicalEngine.compareMethodsForDate(y, m, d, settings)

        return updateLiveClock(
            base.copy(
                todaySchedule = today,
                monthSchedules = monthList,
                methodComparisons = comparisons
            ),
            nowMillis
        )
    }

    private fun updateLiveClock(state: MihrabUiState, nowMillis: Long): MihrabUiState {
        val settings = state.settings
        val tz = TimeZone.getTimeZone(settings.location.timeZoneId)
        val cal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)

        // Recalculate automatically at midnight rollover
        val today = if (state.todaySchedule != null &&
            state.todaySchedule.year == y &&
            state.todaySchedule.month == m &&
            state.todaySchedule.day == d
        ) {
            state.todaySchedule
        } else {
            AstronomicalEngine.calculateDailySchedule(y, m, d, settings)
        }

        val ordered = PrayerType.entries.map { today.entries.getValue(it) }
        val nextEntry = ordered.firstOrNull { it.epochMillis > nowMillis }

        val nextState = if (nextEntry != null) {
            val prevEntry = ordered.lastOrNull { it.epochMillis <= nowMillis }
                ?: run {
                    val yCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -1) }
                    AstronomicalEngine.calculateDailySchedule(
                        yCal.get(Calendar.YEAR),
                        yCal.get(Calendar.MONTH) + 1,
                        yCal.get(Calendar.DAY_OF_MONTH),
                        settings
                    ).entries.getValue(PrayerType.ISHA)
                }
            val span = (nextEntry.epochMillis - prevEntry.epochMillis).coerceAtLeast(1L)
            val progress = ((nowMillis - prevEntry.epochMillis).toFloat() / span).coerceIn(0f, 1f)
            NextPrayerState(
                nextPrayer = nextEntry.prayer,
                previousPrayer = prevEntry.prayer,
                nextPrayerEpochMillis = nextEntry.epochMillis,
                remainingMillis = (nextEntry.epochMillis - nowMillis).coerceAtLeast(0L),
                segmentProgress = progress,
                isNextDay = false
            )
        } else {
            val tCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }
            val tomorrowFajr = AstronomicalEngine.calculateDailySchedule(
                tCal.get(Calendar.YEAR),
                tCal.get(Calendar.MONTH) + 1,
                tCal.get(Calendar.DAY_OF_MONTH),
                settings
            ).entries.getValue(PrayerType.FAJR)
            val ishaToday = today.entries.getValue(PrayerType.ISHA)
            val span = (tomorrowFajr.epochMillis - ishaToday.epochMillis).coerceAtLeast(1L)
            val progress = ((nowMillis - ishaToday.epochMillis).toFloat() / span).coerceIn(0f, 1f)
            NextPrayerState(
                nextPrayer = PrayerType.FAJR,
                previousPrayer = PrayerType.ISHA,
                nextPrayerEpochMillis = tomorrowFajr.epochMillis,
                remainingMillis = (tomorrowFajr.epochMillis - nowMillis).coerceAtLeast(0L),
                segmentProgress = progress,
                isNextDay = true
            )
        }

        val solar = AstronomicalEngine.computeSolarTelemetry(nowMillis, settings.location, today)
        val qiblaBearing = AstronomicalEngine.calculateQiblaBearing(
            settings.location.latitude,
            settings.location.longitude
        )
        val distanceKm = AstronomicalEngine.calculateDistanceToKaabaKm(
            settings.location.latitude,
            settings.location.longitude
        )
        val qibla = QiblaInfo(
            trueBearingDeg = qiblaBearing,
            distanceKm = distanceKm,
            magneticDeclinationDeg = state.compassReading.magneticDeclinationDeg,
            sunAzimuthDeg = solar.currentAzimuthDeg,
            sunQiblaDeltaDeg = AstronomicalEngine.smallestAngularDifference(qiblaBearing, solar.currentAzimuthDeg)
        )

        return state.copy(
            nowMillis = nowMillis,
            todaySchedule = today,
            nextPrayerState = nextState,
            solarTelemetry = solar,
            qiblaInfo = qibla
        )
    }

    fun requestGpsLocation() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLocatingGps = true, statusMessage = null) }
            val result = LocationHelper.fetchCurrentGeoLocation(getApplication())
            result.onSuccess { loc ->
                repo.updateLocation(loc)
                _uiState.update {
                    it.copy(
                        isLocatingGps = false,
                        statusMessage = "تم تحديث الإحداثيات بدقة: ${loc.name}"
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLocatingGps = false,
                        statusMessage = err.message ?: "تعذر تحديد الموقع تلقائياً"
                    )
                }
            }
        }
    }

    fun selectCityPreset(city: CityPreset) {
        viewModelScope.launch {
            repo.updateLocation(
                GeoLocation(
                    name = city.name,
                    country = city.country,
                    latitude = city.latitude,
                    longitude = city.longitude,
                    elevationMeters = city.elevationMeters,
                    timeZoneId = city.timeZoneId,
                    isFromGps = false
                ),
                suggestedMethod = city.recommendedMethod
            )
            _uiState.update {
                it.copy(statusMessage = "تم اختيار ${city.name} مع طريقة ${city.recommendedMethod.shortName}")
            }
        }
    }

    fun saveManualCoordinates(
        name: String,
        latitude: Double,
        longitude: Double,
        elevationMeters: Double,
        timeZoneId: String
    ) {
        viewModelScope.launch {
            repo.updateLocation(
                GeoLocation(
                    name = name.ifBlank { "إحداثيات مخصصة" },
                    country = "إدخال يدوي",
                    latitude = latitude.coerceIn(-89.9, 89.9),
                    longitude = longitude.coerceIn(-180.0, 180.0),
                    elevationMeters = elevationMeters.coerceIn(0.0, 9000.0),
                    timeZoneId = timeZoneId.ifBlank { TimeZone.getDefault().id },
                    isFromGps = false
                )
            )
            _uiState.update { it.copy(statusMessage = "تم حفظ الإحداثيات الجغرافية بنجاح") }
        }
    }

    fun setCalculationMethod(method: CalculationMethod) {
        viewModelScope.launch { repo.updateCalculationMethod(method) }
    }

    fun setAsrMethod(method: AsrMethod) {
        viewModelScope.launch { repo.updateAsrMethod(method) }
    }

    fun setHighLatitudeRule(rule: HighLatitudeRule) {
        viewModelScope.launch { repo.updateHighLatitudeRule(rule) }
    }

    fun setCustomAngles(fajrAngle: Double, ishaAngle: Double) {
        viewModelScope.launch { repo.updateCustomAngles(fajrAngle, ishaAngle) }
    }

    fun setRamadanPlus30(enabled: Boolean) {
        viewModelScope.launch { repo.updateRamadanPlus30(enabled) }
    }

    fun setPrayerOffset(prayer: PrayerType, offsetMinutes: Int) {
        viewModelScope.launch { repo.updatePrayerOffset(prayer, offsetMinutes) }
    }

    fun updatePrayerAlertConfig(config: PrayerAlertConfig) {
        viewModelScope.launch { repo.updatePrayerAlert(config) }
    }

    fun cyclePrayerQuickAlert(prayer: PrayerType) {
        val current = _uiState.value.settings.prayerAlerts[prayer] ?: PrayerAlertConfig(prayer)
        val nextMode = when (current.mode) {
            AlertMode.ADHAN -> AlertMode.CHIME
            AlertMode.CHIME -> AlertMode.SILENT
            AlertMode.SILENT -> AlertMode.OFF
            AlertMode.OFF -> AlertMode.ADHAN
        }
        updatePrayerAlertConfig(current.copy(mode = nextMode))
        _uiState.update {
            it.copy(statusMessage = "تنبيه ${prayer.arabicName}: ${nextMode.arabicName}")
        }
    }

    fun applySoundToAllObligatory(soundId: String, customUri: String? = null, customTitle: String? = null) {
        viewModelScope.launch {
            repo.applySoundToAllObligatory(soundId, customUri, customTitle)
            _uiState.update { it.copy(statusMessage = "تم تطبيق الصوت المختار على الصلوات الخمس") }
        }
    }

    fun applyPreAlertToAllObligatory(enabled: Boolean, minutes: Int) {
        viewModelScope.launch {
            repo.applyPreAlertToAllObligatory(enabled, minutes)
            _uiState.update {
                it.copy(
                    statusMessage = if (enabled) {
                        "تم ضبط التنبيه المسبق قبل الصلوات بـ $minutes دقيقة"
                    } else {
                        "تم إيقاف التنبيه المسبق لجميع الصلوات"
                    }
                )
            }
        }
    }

    fun togglePreviewSound(
        soundId: String,
        customUri: String? = null,
        volumePercent: Int = 90,
        overrideSilent: Boolean = true,
        tagKey: String = soundId
    ) {
        if (_uiState.value.playingSoundKey == tagKey) {
            AdhanAudioPlayer.stop()
        } else {
            AdhanAudioPlayer.play(
                context = getApplication(),
                soundId = soundId,
                customUriString = customUri,
                volumePercent = volumePercent,
                overrideSilentMode = overrideSilent,
                tagKey = tagKey
            )
        }
    }

    fun stopPreviewSound() {
        AdhanAudioPlayer.stop()
    }

    fun testPrayerAdhanNotification(prayer: PrayerType) {
        val state = _uiState.value
        val config = state.settings.prayerAlerts[prayer] ?: PrayerAlertConfig(prayer)
        val entry = state.todaySchedule?.entries?.get(prayer)
        val timeStr = entry?.let {
            AstronomicalEngine.formatMinutes(it.timeMinutesFromMidnight, state.settings.use24HourFormat)
        } ?: "--:--"

        AdhanNotificationHelper.showAdhanNotification(
            getApplication(),
            prayer,
            config.copy(mode = if (config.mode == AlertMode.OFF) AlertMode.ADHAN else config.mode),
            timeStr,
            state.settings.location.name
        )
        if (config.vibrate) {
            AdhanAudioPlayer.vibratePattern(getApplication(), isPreAlert = false)
        }
        AdhanAudioPlayer.play(
            context = getApplication(),
            soundId = config.soundId,
            customUriString = config.customSoundUri,
            volumePercent = config.volumePercent,
            overrideSilentMode = config.overrideSilentMode,
            tagKey = "test_${prayer.name}"
        )
        _uiState.update { it.copy(statusMessage = "تم إرسال تجربة أذان ${prayer.arabicName} (${config.activeSoundLabel})") }
    }

    fun testPreAlertNotification(prayer: PrayerType) {
        val state = _uiState.value
        val config = state.settings.prayerAlerts[prayer] ?: PrayerAlertConfig(prayer)
        val entry = state.todaySchedule?.entries?.get(prayer)
        val timeStr = entry?.let {
            AstronomicalEngine.formatMinutes(it.timeMinutesFromMidnight, state.settings.use24HourFormat)
        } ?: "--:--"

        AdhanNotificationHelper.showPreAlertNotification(
            getApplication(),
            prayer,
            config.preAlertMinutes,
            timeStr,
            state.settings.location.name
        )
        if (config.vibrate) {
            AdhanAudioPlayer.vibratePattern(getApplication(), isPreAlert = true)
        }
        AdhanAudioPlayer.play(
            context = getApplication(),
            soundId = config.preAlertSoundId,
            volumePercent = (config.volumePercent * 0.85f).toInt().coerceIn(20, 100),
            overrideSilentMode = false,
            tagKey = "test_pre_${prayer.name}"
        )
        _uiState.update {
            it.copy(statusMessage = "تم إرسال تجربة التنبيه المسبق قبل ${prayer.arabicName} بـ ${config.preAlertMinutes} دقيقة")
        }
    }

    fun shiftMonth(delta: Int) {
        _uiState.update { state ->
            val cal = Calendar.getInstance().apply {
                set(state.selectedMonthYear.second, state.selectedMonthYear.first - 1, 1)
                add(Calendar.MONTH, delta)
            }
            val newMonth = cal.get(Calendar.MONTH) + 1
            val newYear = cal.get(Calendar.YEAR)
            val schedules = AstronomicalEngine.calculateMonthSchedules(newYear, newMonth, state.settings)
            state.copy(selectedMonthYear = newMonth to newYear, monthSchedules = schedules)
        }
    }

    fun setUse24HourFormat(use24: Boolean) {
        viewModelScope.launch { repo.updateUse24HourFormat(use24) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repo.updateThemeMode(mode) }
    }

    fun setUseTrueNorth(enabled: Boolean) {
        viewModelScope.launch { repo.updateUseTrueNorth(enabled) }
    }

    fun setHijriAdjustment(days: Int) {
        viewModelScope.launch { repo.updateHijriAdjustment(days) }
    }

    override fun onCleared() {
        super.onCleared()
        compassManager.stop()
        AdhanAudioPlayer.stop()
    }
}
