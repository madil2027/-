package com.example.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import com.example.domain.GeoLocation
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.TimeZone
import kotlin.coroutines.resume

object LocationHelper {

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentGeoLocation(context: Context): Result<GeoLocation> {
        return try {
            val location = getBestLocation(context)
                ?: return Result.failure(IllegalStateException("تعذر التقاط إشارة GPS حالياً. يرجى التحقق من تفعيل خدمة الموقع أو اختيار المدينة يدوياً."))

            val (city, country) = reverseGeocodeArabic(context, location.latitude, location.longitude)
            val elevation = if (location.hasAltitude()) location.altitude else 0.0
            val tzId = TimeZone.getDefault().id

            Result.success(
                GeoLocation(
                    name = city,
                    country = country,
                    latitude = location.latitude,
                    longitude = location.longitude,
                    elevationMeters = elevation,
                    timeZoneId = tzId,
                    isFromGps = true
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun getBestLocation(context: Context): Location? = withContext(Dispatchers.Main) {
        // Attempt FusedLocationProviderClient current high accuracy fix first
        val fused = runCatching {
            val client = LocationServices.getFusedLocationProviderClient(context)
            suspendCancellableCoroutine<Location?> { cont ->
                val cts = CancellationTokenSource()
                cont.invokeOnCancellation { cts.cancel() }
                client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
                    .addOnSuccessListener { loc ->
                        if (loc != null) {
                            cont.resume(loc)
                        } else {
                            client.lastLocation
                                .addOnSuccessListener { last -> cont.resume(last) }
                                .addOnFailureListener { cont.resume(null) }
                        }
                    }
                    .addOnFailureListener {
                        client.lastLocation
                            .addOnSuccessListener { last -> cont.resume(last) }
                            .addOnFailureListener { cont.resume(null) }
                    }
            }
        }.getOrNull()

        if (fused != null) return@withContext fused

        // Fallback to platform LocationManager last known GPS/Network fix
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return@withContext null
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
        providers.mapNotNull { provider ->
            runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
        }.maxByOrNull { it.time }
    }

    private suspend fun reverseGeocodeArabic(
        context: Context,
        latitude: Double,
        longitude: Double
    ): Pair<String, String> = withContext(Dispatchers.IO) {
        if (!Geocoder.isPresent()) {
            return@withContext ("موقعك الحالي" to "إحداثيات GPS")
        }
        val geocoder = Geocoder(context, Locale.forLanguageTag("ar"))
        val address: Address? = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocation(latitude, longitude, 1) { list ->
                        cont.resume(list.firstOrNull())
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(latitude, longitude, 1)?.firstOrNull()
            }
        }.getOrNull()

        val city = address?.locality
            ?: address?.subAdminArea
            ?: address?.adminArea
            ?: "موقعك الحالي"
        val country = address?.countryName ?: "إحداثيات GPS"
        city to country
    }
}
