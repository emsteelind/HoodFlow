package com.example.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.domain.CountryJurisdiction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

data class CountryDetectionOutcome(
    val jurisdiction: CountryJurisdiction,
    val isoCountryCode: String,
    val detectedFromGps: Boolean,
    val sourceDescription: String
)

object CountryLocationResolver {

    fun hasCoarseLocationPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun detectJurisdiction(context: Context): CountryDetectionOutcome {
        val hasPerm = hasCoarseLocationPermission(context)
        if (hasPerm) {
            val location = getBestLastKnownLocation(context)
            if (location != null) {
                val iso = reverseGeocodeIsoCountry(context, location.latitude, location.longitude)
                if (!iso.isNullOrBlank()) {
                    val mapped = mapIsoToJurisdiction(iso)
                    return CountryDetectionOutcome(
                        jurisdiction = mapped,
                        isoCountryCode = iso.uppercase(Locale.US),
                        detectedFromGps = true,
                        sourceDescription = "GPS Location (${iso.uppercase(Locale.US)})"
                    )
                }
            }
        }

        // Graceful fallback when GPS fix / Geocoder / permission is unavailable
        val localeIso = Locale.getDefault().country.takeIf { it.length == 2 } ?: "US"
        val mapped = mapIsoToJurisdiction(localeIso)
        val reason = if (hasPerm) {
            "Device Region Fallback ($localeIso — awaiting GPS fix)"
        } else {
            "Device Region Fallback ($localeIso — location permission declined)"
        }
        return CountryDetectionOutcome(
            jurisdiction = mapped,
            isoCountryCode = localeIso.uppercase(Locale.US),
            detectedFromGps = false,
            sourceDescription = reason
        )
    }

    @SuppressLint("MissingPermission")
    private fun getBestLastKnownLocation(context: Context): Location? {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return null
        val providers = listOf(
            LocationManager.NETWORK_PROVIDER,
            LocationManager.GPS_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        var best: Location? = null
        for (provider in providers) {
            val candidate = runCatching {
                if (manager.isProviderEnabled(provider)) {
                    manager.getLastKnownLocation(provider)
                } else {
                    null
                }
            }.getOrNull() ?: continue
            if (best == null || candidate.time > best.time) {
                best = candidate
            }
        }
        return best
    }

    private suspend fun reverseGeocodeIsoCountry(
        context: Context,
        latitude: Double,
        longitude: Double
    ): String? = withContext(Dispatchers.IO) {
        if (!Geocoder.isPresent()) return@withContext null
        val geocoder = Geocoder(context, Locale.US)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { cont ->
                runCatching {
                    geocoder.getFromLocation(latitude, longitude, 1) { addresses ->
                        if (cont.isActive) {
                            cont.resume(addresses.firstOrNull()?.countryCode)
                        }
                    }
                }.onFailure {
                    if (cont.isActive) cont.resume(null)
                }
            }
        } else {
            @Suppress("DEPRECATION")
            runCatching {
                geocoder.getFromLocation(latitude, longitude, 1)?.firstOrNull()?.countryCode
            }.getOrNull()
        }
    }

    fun mapIsoToJurisdiction(isoCode: String?): CountryJurisdiction {
        val code = isoCode?.trim()?.uppercase(Locale.US).orEmpty()
        return when (code) {
            "US", "PR", "VI", "GU" -> CountryJurisdiction.UNITED_STATES
            "CA" -> CountryJurisdiction.CANADA
            "CN" -> CountryJurisdiction.CHINA
            "RU", "BY", "KZ" -> CountryJurisdiction.RUSSIA
            "IN" -> CountryJurisdiction.INDIA
            "BR" -> CountryJurisdiction.BRAZIL
            "ZA", "NA", "BW", "ZM", "ZW" -> CountryJurisdiction.SOUTH_AFRICA
            "KE", "UG", "TZ", "RW", "ET", "BI" -> CountryJurisdiction.KENYA_EAST_AFRICA
            "AE", "SA", "QA", "KW", "BH", "OM" -> CountryJurisdiction.GCC
            "GB", "UK", "JE", "GG", "IM" -> CountryJurisdiction.UNITED_KINGDOM
            "AU" -> CountryJurisdiction.AUSTRALIA
            "NZ" -> CountryJurisdiction.NEW_ZEALAND
            "SG" -> CountryJurisdiction.SINGAPORE
            "DE" -> CountryJurisdiction.GERMANY
            "FR", "MC", "LU" -> CountryJurisdiction.FRANCE
            "IT", "SM" -> CountryJurisdiction.ITALY
            "ES", "AD" -> CountryJurisdiction.SPAIN
            "NL", "BE" -> CountryJurisdiction.NETHERLANDS
            "CH", "LI" -> CountryJurisdiction.SWITZERLAND
            "SE", "NO", "FI", "DK", "IS" -> CountryJurisdiction.NORDICS
            "TR" -> CountryJurisdiction.TURKEY
            "JP" -> CountryJurisdiction.JAPAN
            "KR" -> CountryJurisdiction.SOUTH_KOREA
            "HK", "MO" -> CountryJurisdiction.HONG_KONG
            "TW" -> CountryJurisdiction.TAIWAN
            "MY", "BN" -> CountryJurisdiction.MALAYSIA
            "ID" -> CountryJurisdiction.INDONESIA
            "TH" -> CountryJurisdiction.THAILAND
            "PH" -> CountryJurisdiction.PHILIPPINES
            "VN", "LA", "KH" -> CountryJurisdiction.VIETNAM
            "MX" -> CountryJurisdiction.MEXICO
            "CL", "CO", "PE", "EC", "AR", "UY" -> CountryJurisdiction.CHILE_ANDEAN
            "EG", "JO", "LB", "IQ", "MA", "TN" -> CountryJurisdiction.EGYPT_LEVANT
            "IL" -> CountryJurisdiction.ISRAEL
            "PK", "BD", "LK" -> CountryJurisdiction.PAKISTAN
            "AT", "PL", "PT", "GR", "IE", "CZ", "HU", "RO", "BG", "HR", "SK", "SI", "EE", "LV", "LT", "CY", "MT" ->
                CountryJurisdiction.EUROPEAN_UNION
            "NG", "GH", "SN", "CI", "CM", "DZ", "AO", "MZ" -> CountryJurisdiction.OTHER_AFRICA
            else -> CountryJurisdiction.UNITED_STATES
        }
    }
}
