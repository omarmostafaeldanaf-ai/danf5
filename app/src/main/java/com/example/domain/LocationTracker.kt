package com.example.domain

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import com.example.data.model.UserLocation
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

class LocationTracker(private val context: Context) {

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentLocation(): UserLocation? = withContext(Dispatchers.IO) {
        val fused = LocationServices.getFusedLocationProviderClient(context)
        val location: Location? = suspendCancellableCoroutine { cont ->
            val cts = CancellationTokenSource()
            cont.invokeOnCancellation { cts.cancel() }
            fused.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token)
                .addOnSuccessListener { loc ->
                    if (loc != null) {
                        cont.resume(loc)
                    } else {
                        fused.lastLocation
                            .addOnSuccessListener { last -> cont.resume(last ?: fallbackSystemLocation()) }
                            .addOnFailureListener { cont.resume(fallbackSystemLocation()) }
                    }
                }
                .addOnFailureListener {
                    cont.resume(fallbackSystemLocation())
                }
        }

        location?.let { loc ->
            val (cityName, tzId) = resolveCityAndTimeZone(loc.latitude, loc.longitude)
            UserLocation(
                latitude = loc.latitude,
                longitude = loc.longitude,
                cityName = cityName,
                isGpsResolved = true,
                timeZoneId = tzId
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun fallbackSystemLocation(): Location? {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        for (p in providers) {
            val loc = runCatching { lm.getLastKnownLocation(p) }.getOrNull()
            if (loc != null) return loc
        }
        return null
    }

    @Suppress("DEPRECATION")
    private fun resolveCityAndTimeZone(lat: Double, lon: Double): Pair<String, String> {
        return runCatching {
            val geocoder = Geocoder(context, Locale("ar"))
            val addresses = geocoder.getFromLocation(lat, lon, 1)
            val addr = addresses?.firstOrNull()
            val city = addr?.locality ?: addr?.subAdminArea ?: addr?.adminArea
            val country = addr?.countryName
            val name = when {
                !city.isNullOrBlank() && !country.isNullOrBlank() -> "$city، $country"
                !city.isNullOrBlank() -> city
                !country.isNullOrBlank() -> country
                else -> "الموقع الحالي"
            }
            val tzId = countryCodeToTimeZone(addr?.countryCode)
                ?: java.util.TimeZone.getDefault().id
            name to tzId
        }.getOrDefault("الموقع الحالي" to java.util.TimeZone.getDefault().id)
    }

    private fun countryCodeToTimeZone(code: String?): String? = when (code?.uppercase(Locale.US)) {
        "EG" -> "Africa/Cairo"
        "SY" -> "Asia/Damascus"
        "SA" -> "Asia/Riyadh"
        "AE" -> "Asia/Dubai"
        "JO" -> "Asia/Amman"
        "PS" -> "Asia/Jerusalem"
        "LB" -> "Asia/Beirut"
        "QA" -> "Asia/Qatar"
        "KW" -> "Asia/Kuwait"
        "BH" -> "Asia/Bahrain"
        "OM" -> "Asia/Muscat"
        "IQ" -> "Asia/Baghdad"
        "YE" -> "Asia/Aden"
        "SD" -> "Africa/Khartoum"
        "LY" -> "Africa/Tripoli"
        "TN" -> "Africa/Tunis"
        "DZ" -> "Africa/Algiers"
        "MA" -> "Africa/Casablanca"
        "TR" -> "Europe/Istanbul"
        "GB" -> "Europe/London"
        "FR" -> "Europe/Paris"
        "DE" -> "Europe/Berlin"
        "MY" -> "Asia/Kuala_Lumpur"
        else -> null
    }
}
