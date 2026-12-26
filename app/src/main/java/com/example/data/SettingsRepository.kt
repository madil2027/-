package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.AlertMode
import com.example.domain.AppSettings
import com.example.domain.AsrMethod
import com.example.domain.CalculationMethod
import com.example.domain.GeoLocation
import com.example.domain.HighLatitudeRule
import com.example.domain.PrayerAlertConfig
import com.example.domain.PrayerType
import com.example.domain.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.mihrabDataStore: DataStore<Preferences> by preferencesDataStore(name = "mihrab_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val locName = stringPreferencesKey("loc_name")
        val locCountry = stringPreferencesKey("loc_country")
        val locLat = doublePreferencesKey("loc_lat")
        val locLon = doublePreferencesKey("loc_lon")
        val locElevation = doublePreferencesKey("loc_elevation")
        val locTz = stringPreferencesKey("loc_tz")
        val locFromGps = booleanPreferencesKey("loc_from_gps")

        val calcMethod = stringPreferencesKey("calc_method")
        val asrMethod = stringPreferencesKey("asr_method")
        val highLatRule = stringPreferencesKey("high_lat_rule")
        val customFajrAngle = doublePreferencesKey("custom_fajr_angle")
        val customIshaAngle = doublePreferencesKey("custom_isha_angle")
        val ramadanPlus30 = booleanPreferencesKey("ramadan_plus_30")
        val use24Hour = booleanPreferencesKey("use_24_hour")
        val themeMode = stringPreferencesKey("theme_mode")
        val useTrueNorth = booleanPreferencesKey("use_true_north")
        val hijriAdjust = intPreferencesKey("hijri_adjust")

        fun offset(p: PrayerType) = intPreferencesKey("offset_${p.name}")
        fun alertMode(p: PrayerType) = stringPreferencesKey("alert_mode_${p.name}")
        fun alertSound(p: PrayerType) = stringPreferencesKey("alert_sound_${p.name}")
        fun alertCustomUri(p: PrayerType) = stringPreferencesKey("alert_custom_uri_${p.name}")
        fun alertCustomTitle(p: PrayerType) = stringPreferencesKey("alert_custom_title_${p.name}")
        fun preAlertEnabled(p: PrayerType) = booleanPreferencesKey("pre_enabled_${p.name}")
        fun preAlertMinutes(p: PrayerType) = intPreferencesKey("pre_minutes_${p.name}")
        fun preAlertSound(p: PrayerType) = stringPreferencesKey("pre_sound_${p.name}")
        fun alertVibrate(p: PrayerType) = booleanPreferencesKey("alert_vibrate_${p.name}")
        fun alertVolume(p: PrayerType) = intPreferencesKey("alert_volume_${p.name}")
        fun alertOverrideSilent(p: PrayerType) = booleanPreferencesKey("alert_override_silent_${p.name}")
    }

    val settingsFlow: Flow<AppSettings> = context.mihrabDataStore.data.map { prefs ->
        val default = AppSettings()
        val loc = GeoLocation(
            name = prefs[Keys.locName] ?: default.location.name,
            country = prefs[Keys.locCountry] ?: default.location.country,
            latitude = prefs[Keys.locLat] ?: default.location.latitude,
            longitude = prefs[Keys.locLon] ?: default.location.longitude,
            elevationMeters = prefs[Keys.locElevation] ?: default.location.elevationMeters,
            timeZoneId = prefs[Keys.locTz] ?: default.location.timeZoneId,
            isFromGps = prefs[Keys.locFromGps] ?: default.location.isFromGps
        )

        val method = prefs[Keys.calcMethod]?.let {
            runCatching { CalculationMethod.valueOf(it) }.getOrNull()
        } ?: default.calculationMethod

        val asr = prefs[Keys.asrMethod]?.let {
            runCatching { AsrMethod.valueOf(it) }.getOrNull()
        } ?: default.asrMethod

        val highLat = prefs[Keys.highLatRule]?.let {
            runCatching { HighLatitudeRule.valueOf(it) }.getOrNull()
        } ?: default.highLatitudeRule

        val theme = prefs[Keys.themeMode]?.let {
            runCatching { ThemeMode.valueOf(it) }.getOrNull()
        } ?: default.themeMode

        val offsets = PrayerType.entries.associateWith { prefs[Keys.offset(it)] ?: 0 }

        val alerts = PrayerType.entries.associateWith { p ->
            val defAlert = PrayerAlertConfig(p)
            val mode = prefs[Keys.alertMode(p)]?.let {
                runCatching { AlertMode.valueOf(it) }.getOrNull()
            } ?: defAlert.mode
            PrayerAlertConfig(
                prayer = p,
                mode = mode,
                soundId = prefs[Keys.alertSound(p)] ?: defAlert.soundId,
                customSoundUri = prefs[Keys.alertCustomUri(p)],
                customSoundTitle = prefs[Keys.alertCustomTitle(p)],
                preAlertEnabled = prefs[Keys.preAlertEnabled(p)] ?: defAlert.preAlertEnabled,
                preAlertMinutes = (prefs[Keys.preAlertMinutes(p)] ?: defAlert.preAlertMinutes).coerceIn(1, 60),
                preAlertSoundId = prefs[Keys.preAlertSound(p)] ?: defAlert.preAlertSoundId,
                vibrate = prefs[Keys.alertVibrate(p)] ?: defAlert.vibrate,
                volumePercent = (prefs[Keys.alertVolume(p)] ?: defAlert.volumePercent).coerceIn(10, 100),
                overrideSilentMode = prefs[Keys.alertOverrideSilent(p)] ?: defAlert.overrideSilentMode
            )
        }

        AppSettings(
            location = loc,
            calculationMethod = method,
            asrMethod = asr,
            highLatitudeRule = highLat,
            customFajrAngle = prefs[Keys.customFajrAngle] ?: default.customFajrAngle,
            customIshaAngle = prefs[Keys.customIshaAngle] ?: default.customIshaAngle,
            ramadanIshaPlus30 = prefs[Keys.ramadanPlus30] ?: default.ramadanIshaPlus30,
            prayerOffsetsMinutes = offsets,
            prayerAlerts = alerts,
            use24HourFormat = prefs[Keys.use24Hour] ?: default.use24HourFormat,
            themeMode = theme,
            useTrueNorthCompass = prefs[Keys.useTrueNorth] ?: default.useTrueNorthCompass,
            hijriAdjustmentDays = prefs[Keys.hijriAdjust] ?: default.hijriAdjustmentDays
        )
    }

    suspend fun getSettingsOnce(): AppSettings = settingsFlow.first()

    suspend fun updateLocation(location: GeoLocation, suggestedMethod: CalculationMethod? = null) {
        context.mihrabDataStore.edit { prefs ->
            prefs[Keys.locName] = location.name
            prefs[Keys.locCountry] = location.country
            prefs[Keys.locLat] = location.latitude
            prefs[Keys.locLon] = location.longitude
            prefs[Keys.locElevation] = location.elevationMeters
            prefs[Keys.locTz] = location.timeZoneId
            prefs[Keys.locFromGps] = location.isFromGps
            if (suggestedMethod != null) {
                prefs[Keys.calcMethod] = suggestedMethod.name
            }
        }
    }

    suspend fun updateCalculationMethod(method: CalculationMethod) {
        context.mihrabDataStore.edit { it[Keys.calcMethod] = method.name }
    }

    suspend fun updateAsrMethod(method: AsrMethod) {
        context.mihrabDataStore.edit { it[Keys.asrMethod] = method.name }
    }

    suspend fun updateHighLatitudeRule(rule: HighLatitudeRule) {
        context.mihrabDataStore.edit { it[Keys.highLatRule] = rule.name }
    }

    suspend fun updateCustomAngles(fajrAngle: Double, ishaAngle: Double) {
        context.mihrabDataStore.edit {
            it[Keys.customFajrAngle] = fajrAngle.coerceIn(10.0, 24.0)
            it[Keys.customIshaAngle] = ishaAngle.coerceIn(10.0, 24.0)
            it[Keys.calcMethod] = CalculationMethod.CUSTOM.name
        }
    }

    suspend fun updateRamadanPlus30(enabled: Boolean) {
        context.mihrabDataStore.edit { it[Keys.ramadanPlus30] = enabled }
    }

    suspend fun updatePrayerOffset(prayer: PrayerType, offsetMinutes: Int) {
        context.mihrabDataStore.edit { it[Keys.offset(prayer)] = offsetMinutes.coerceIn(-30, 30) }
    }

    suspend fun updatePrayerAlert(config: PrayerAlertConfig) {
        val p = config.prayer
        context.mihrabDataStore.edit { prefs ->
            prefs[Keys.alertMode(p)] = config.mode.name
            prefs[Keys.alertSound(p)] = config.soundId
            if (config.customSoundUri != null) {
                prefs[Keys.alertCustomUri(p)] = config.customSoundUri
            } else {
                prefs.remove(Keys.alertCustomUri(p))
            }
            if (config.customSoundTitle != null) {
                prefs[Keys.alertCustomTitle(p)] = config.customSoundTitle
            } else {
                prefs.remove(Keys.alertCustomTitle(p))
            }
            prefs[Keys.preAlertEnabled(p)] = config.preAlertEnabled
            prefs[Keys.preAlertMinutes(p)] = config.preAlertMinutes.coerceIn(1, 60)
            prefs[Keys.preAlertSound(p)] = config.preAlertSoundId
            prefs[Keys.alertVibrate(p)] = config.vibrate
            prefs[Keys.alertVolume(p)] = config.volumePercent.coerceIn(10, 100)
            prefs[Keys.alertOverrideSilent(p)] = config.overrideSilentMode
        }
    }

    suspend fun applySoundToAllObligatory(soundId: String, customUri: String? = null, customTitle: String? = null) {
        context.mihrabDataStore.edit { prefs ->
            PrayerType.entries.filter { it.isObligatory }.forEach { p ->
                prefs[Keys.alertSound(p)] = soundId
                if (customUri != null) prefs[Keys.alertCustomUri(p)] = customUri else prefs.remove(Keys.alertCustomUri(p))
                if (customTitle != null) prefs[Keys.alertCustomTitle(p)] = customTitle else prefs.remove(Keys.alertCustomTitle(p))
            }
        }
    }

    suspend fun applyPreAlertToAllObligatory(enabled: Boolean, minutes: Int) {
        context.mihrabDataStore.edit { prefs ->
            PrayerType.entries.filter { it.isObligatory }.forEach { p ->
                prefs[Keys.preAlertEnabled(p)] = enabled
                prefs[Keys.preAlertMinutes(p)] = minutes.coerceIn(1, 60)
            }
        }
    }

    suspend fun updateUse24HourFormat(use24: Boolean) {
        context.mihrabDataStore.edit { it[Keys.use24Hour] = use24 }
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        context.mihrabDataStore.edit { it[Keys.themeMode] = mode.name }
    }

    suspend fun updateUseTrueNorth(enabled: Boolean) {
        context.mihrabDataStore.edit { it[Keys.useTrueNorth] = enabled }
    }

    suspend fun updateHijriAdjustment(days: Int) {
        context.mihrabDataStore.edit { it[Keys.hijriAdjust] = days.coerceIn(-2, 2) }
    }
}
