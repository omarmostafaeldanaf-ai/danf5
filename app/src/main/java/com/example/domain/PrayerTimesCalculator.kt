package com.example.domain

import com.example.data.model.CalculationMethod
import com.example.data.model.Madhab
import com.example.data.model.PRESET_CITIES
import com.example.data.model.PrayerTimeEntry
import com.example.data.model.PrayerType
import com.example.data.model.UserLocation
import com.example.data.model.toArabicDigits
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

object PrayerTimesCalculator {

    private const val KAABA_LAT = 21.422487
    private const val KAABA_LON = 39.826206

    fun resolveTimeZone(location: UserLocation): TimeZone {
        val id = location.timeZoneId.takeIf { it.isNotBlank() }
            ?: PRESET_CITIES.firstOrNull { it.nameAr == location.cityName }?.timeZoneId
        if (!id.isNullOrBlank()) {
            val tz = TimeZone.getTimeZone(id)
            if (tz.id == id) return tz
        }
        if (!location.isGpsResolved) {
            val nearest = PRESET_CITIES.minByOrNull { city ->
                val dLat = city.latitude - location.latitude
                val dLon = city.longitude - location.longitude
                dLat * dLat + dLon * dLon
            }
            if (nearest != null) {
                val dLat = nearest.latitude - location.latitude
                val dLon = nearest.longitude - location.longitude
                if (dLat * dLat + dLon * dLon < 1.0) {
                    return TimeZone.getTimeZone(nearest.timeZoneId)
                }
            }
        }
        return TimeZone.getDefault()
    }

    fun formatCityClock12h(timeZone: TimeZone, nowMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val period = if (hour < 12) "ص" else "م"
        val h12 = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        val minText = minute.toString().padStart(2, '0').map {
            if (it in '0'..'9') ('٠' + (it - '0')) else it
        }.joinToString("")
        return "${h12.toArabicDigits()}:$minText $period"
    }

    fun calculateDayPrayers(
        latitude: Double,
        longitude: Double,
        method: CalculationMethod,
        madhab: Madhab,
        calendar: Calendar = Calendar.getInstance(),
        nowMillis: Long = System.currentTimeMillis()
    ): List<PrayerTimeEntry> {
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH) + 1
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        val tzOffsetHours = calendar.timeZone.getOffset(calendar.timeInMillis) / 3_600_000.0

        val jd = julianDate(year, month, day) - longitude / 360.0
        val (decl, eqTime) = sunPosition(jd)

        val dhuhrHours = 12.0 + tzOffsetHours - longitude / 15.0 - eqTime
        val sunriseHours = dhuhrHours - sunHourAngle(latitude, decl, -0.8333) / 15.0
        val maghribHours = dhuhrHours + sunHourAngle(latitude, decl, -0.8333) / 15.0
        val fajrHours = dhuhrHours - sunHourAngle(latitude, decl, -method.fajrAngle) / 15.0

        val asrElevation = Math.toDegrees(
            atan2(1.0, madhab.shadowFactor.toDouble() + tan(Math.toRadians(kotlin.math.abs(latitude - decl))))
        )
        val asrHours = dhuhrHours + sunHourAngle(latitude, decl, asrElevation) / 15.0

        val ishaHours = if (method.ishaMinutesAfterMaghrib != null) {
            maghribHours + method.ishaMinutesAfterMaghrib / 60.0
        } else {
            dhuhrHours + sunHourAngle(latitude, decl, -method.ishaAngle) / 15.0
        }

        val rawEntries = listOf(
            PrayerType.FAJR to fajrHours,
            PrayerType.SUNRISE to sunriseHours,
            PrayerType.DHUHR to dhuhrHours,
            PrayerType.ASR to asrHours,
            PrayerType.MAGHRIB to maghribHours,
            PrayerType.ISHA to ishaHours
        ).map { (type, hours) ->
            hoursToEntry(type, hours, calendar)
        }

        val nextIndex = rawEntries.indexOfFirst { it.epochMillis > nowMillis }
        return rawEntries.mapIndexed { idx, entry ->
            entry.copy(isNext = idx == nextIndex)
        }
    }

    fun calculateQiblaBearing(latitude: Double, longitude: Double): Double {
        val lat1 = Math.toRadians(latitude)
        val lon1 = Math.toRadians(longitude)
        val lat2 = Math.toRadians(KAABA_LAT)
        val lon2 = Math.toRadians(KAABA_LON)
        val dLon = lon2 - lon1
        val y = sin(dLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
        val bearing = Math.toDegrees(atan2(y, x))
        return (bearing + 360.0) % 360.0
    }

    fun distanceToKaabaKm(latitude: Double, longitude: Double): Int {
        val r = 6371.0
        val dLat = Math.toRadians(KAABA_LAT - latitude)
        val dLon = Math.toRadians(KAABA_LON - longitude)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(latitude)) * cos(Math.toRadians(KAABA_LAT)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return (r * c).toInt()
    }

    fun formatArabicHijriDate(
        calendar: Calendar = Calendar.getInstance(),
        dayOffset: Int = 0
    ): String {
        val noonCal = (calendar.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (dayOffset != 0) {
                add(Calendar.DAY_OF_MONTH, dayOffset.coerceIn(-2, 2))
            }
        }
        val monthNames = listOf(
            "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
            "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
            "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
        )

        // 1. Official Umm al-Qura calendar via Android ICU (API 24+)
        val icuResult = runCatching {
            val icuCal = android.icu.util.IslamicCalendar(
                android.icu.util.TimeZone.getTimeZone(noonCal.timeZone.id),
                android.icu.util.ULocale("ar_SA@calendar=islamic-umalqura")
            ).apply {
                calculationType = android.icu.util.IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
                timeInMillis = noonCal.timeInMillis
            }
            Triple(
                icuCal.get(android.icu.util.Calendar.YEAR),
                icuCal.get(android.icu.util.Calendar.MONTH) + 1,
                icuCal.get(android.icu.util.Calendar.DAY_OF_MONTH)
            )
        }.getOrNull()

        val (hijriYear, hijriMonth, hijriDay) = icuResult ?: run {
            // 2. Java HijrahDate (Umm al-Qura) on API 26+ or JVM tests
            runCatching {
                if (android.os.Build.VERSION.SDK_INT >= 26 || android.os.Build.VERSION.SDK_INT == 0) {
                    val localDate = java.time.LocalDate.of(
                        noonCal.get(Calendar.YEAR),
                        noonCal.get(Calendar.MONTH) + 1,
                        noonCal.get(Calendar.DAY_OF_MONTH)
                    )
                    val hijrah = java.time.chrono.HijrahDate.from(localDate)
                    Triple(
                        hijrah.get(java.time.temporal.ChronoField.YEAR),
                        hijrah.get(java.time.temporal.ChronoField.MONTH_OF_YEAR),
                        hijrah.get(java.time.temporal.ChronoField.DAY_OF_MONTH)
                    )
                } else {
                    null
                }
            }.getOrNull() ?: run {
                // 3. Fallback tabular calculation
                val y = noonCal.get(Calendar.YEAR)
                val m = noonCal.get(Calendar.MONTH) + 1
                val d = noonCal.get(Calendar.DAY_OF_MONTH)
                val jd = julianDateInt(y, m, d)
                val l = jd - 1948440 + 10632
                val n = (l - 1) / 10631
                val l2 = l - 10631 * n + 354
                val j = ((10985 - l2) / 5316) * ((50 * l2) / 17719) + (l2 / 5670) * ((43 * l2) / 15238)
                val l3 = l2 - ((30 - j) / 15) * ((17719 * j) / 50) - (j / 16) * ((15238 * j) / 43) + 29
                val hm = (24 * l3) / 709
                val hd = l3 - (709 * hm) / 24
                val hy = 30 * n + j - 30
                Triple(hy, hm, hd)
            }
        }

        val mName = monthNames.getOrElse(hijriMonth - 1) { "محرم" }
        return "${hijriDay.toArabicDigits()} $mName ${hijriYear.toArabicDigits()} هـ"
    }

    fun formatArabicGregorianDate(calendar: Calendar = Calendar.getInstance()): String {
        val dayNames = listOf(
            "الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت"
        )
        val monthNames = listOf(
            "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
            "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
        )
        val dow = dayNames.getOrElse(calendar.get(Calendar.DAY_OF_WEEK) - 1) { "" }
        val day = calendar.get(Calendar.DAY_OF_MONTH).toArabicDigits()
        val month = monthNames.getOrElse(calendar.get(Calendar.MONTH)) { "" }
        val year = calendar.get(Calendar.YEAR).toArabicDigits()
        return "$dow، $day $month $year م"
    }

    private fun hoursToEntry(type: PrayerType, rawHours: Double, baseCal: Calendar): PrayerTimeEntry {
        val normalized = ((rawHours % 24.0) + 24.0) % 24.0
        val totalMinutes = kotlin.math.round(normalized * 60.0).toInt() % (24 * 60)
        val hour = totalMinutes / 60
        val minute = totalMinutes % 60
        val cal = (baseCal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return PrayerTimeEntry(
            type = type,
            hour = hour,
            minute = minute,
            epochMillis = cal.timeInMillis
        )
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun julianDateInt(y: Int, m: Int, d: Int): Int {
        return ((1461 * (y + 4800 + (m - 14) / 12)) / 4 +
            (367 * (m - 2 - 12 * ((m - 14) / 12))) / 12 -
            (3 * ((y + 4900 + (m - 14) / 12) / 100)) / 4 + d - 32075)
    }

    private fun sunPosition(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sin(Math.toRadians(g)) + 0.020 * sin(Math.toRadians(2 * g)))
        val e = 23.439 - 0.00000036 * d
        val ra = Math.toDegrees(
            atan2(
                cos(Math.toRadians(e)) * sin(Math.toRadians(l)),
                cos(Math.toRadians(l))
            )
        ) / 15.0
        val decl = Math.toDegrees(asin(sin(Math.toRadians(e)) * sin(Math.toRadians(l))))
        val eqTime = q / 15.0 - fixHour(ra)
        return decl to eqTime
    }

    private fun sunHourAngle(lat: Double, decl: Double, elevation: Double): Double {
        val latRad = Math.toRadians(lat)
        val declRad = Math.toRadians(decl)
        val elevRad = Math.toRadians(elevation)
        val cosH = (sin(elevRad) - sin(latRad) * sin(declRad)) / (cos(latRad) * cos(declRad))
        val clamped = cosH.coerceIn(-0.9999, 0.9999)
        return Math.toDegrees(acos(clamped))
    }

    private fun fixAngle(a: Double): Double = ((a % 360.0) + 360.0) % 360.0
    private fun fixHour(a: Double): Double = ((a % 24.0) + 24.0) % 24.0
}
