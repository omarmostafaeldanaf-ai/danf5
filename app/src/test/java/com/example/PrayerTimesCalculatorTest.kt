package com.example

import com.example.data.model.CalculationMethod
import com.example.data.model.Madhab
import com.example.data.model.PRESET_CITIES
import com.example.data.model.PrayerType
import com.example.data.model.UserLocation
import com.example.domain.PrayerTimesCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class PrayerTimesCalculatorTest {

    @Test
    fun damascusPrayers_areAccurateRegardlessOfDeviceTimezone() {
        val originalTz = TimeZone.getDefault()
        try {
            // Simulate device/emulator in US Pacific Time
            TimeZone.setDefault(TimeZone.getTimeZone("America/Los_Angeles"))

            val damascus = PRESET_CITIES.first { it.nameAr.contains("دمشق") }
            val loc = UserLocation(
                latitude = damascus.latitude,
                longitude = damascus.longitude,
                cityName = damascus.nameAr,
                timeZoneId = damascus.timeZoneId
            )

            val cityTz = PrayerTimesCalculator.resolveTimeZone(loc)
            assertEquals("Asia/Damascus", cityTz.id)

            // Test at 18:00 Damascus local time on Dec 11, 2026 (between Maghrib and Isha)
            val testNowCal = Calendar.getInstance(cityTz).apply {
                set(2026, Calendar.DECEMBER, 11, 18, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val nowMillis = testNowCal.timeInMillis

            val calcCal = Calendar.getInstance(cityTz).apply { timeInMillis = nowMillis }
            val prayers = PrayerTimesCalculator.calculateDayPrayers(
                latitude = loc.latitude,
                longitude = loc.longitude,
                method = CalculationMethod.EGYPTIAN,
                madhab = Madhab.SHAFI,
                calendar = calcCal,
                nowMillis = nowMillis
            )

            val dhuhr = prayers.first { it.type == PrayerType.DHUHR }
            val isha = prayers.first { it.type == PrayerType.ISHA }
            val next = prayers.firstOrNull { it.isNext }

            // Damascus Dhuhr around 12:25-12:35, Isha around 18:45-19:05
            assertTrue("Expected Damascus Dhuhr ~12:xx, got ${dhuhr.hour}:${dhuhr.minute}", dhuhr.hour == 12)
            assertTrue("Expected Damascus Isha >= 18:30, got ${isha.hour}:${isha.minute}", isha.hour >= 18)
            assertEquals(PrayerType.ISHA, next?.type)
        } finally {
            TimeZone.setDefault(originalTz)
        }
    }

    @Test
    fun hijriDate_usesUmmAlQuraAndSupportsDayOffset() {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Riyadh")).apply {
            set(2026, Calendar.DECEMBER, 13, 14, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val base = PrayerTimesCalculator.formatArabicHijriDate(cal, dayOffset = 0)
        val plusOne = PrayerTimesCalculator.formatArabicHijriDate(cal, dayOffset = 1)
        val minusOne = PrayerTimesCalculator.formatArabicHijriDate(cal, dayOffset = -1)

        assertEquals("٤ رجب ١٤٤٨ هـ", base)
        assertEquals("٥ رجب ١٤٤٨ هـ", plusOne)
        assertEquals("٣ رجب ١٤٤٨ هـ", minusOne)
    }
}
