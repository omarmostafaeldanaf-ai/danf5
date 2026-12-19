package com.example.domain

import android.os.Build
import com.example.data.model.HijriCalendarDayCell
import com.example.data.model.HijriDateInfo
import com.example.data.model.HijriMonthModel
import com.example.data.model.IslamicEvent
import com.example.data.model.IslamicEventCategory
import com.example.data.model.UpcomingIslamicEvent
import com.example.data.model.toArabicDigits
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.TimeUnit

object HijriCalendarHelper {

    val HIJRI_MONTH_NAMES = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
        "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
        "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )

    val GREGORIAN_MONTH_NAMES = listOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )

    val WEEK_DAY_HEADERS_AR = listOf(
        "السبت", "الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة"
    )

    val ISLAMIC_EVENTS_CATALOG = listOf(
        IslamicEvent(
            hijriMonth = 1,
            hijriDay = 1,
            titleAr = "رأس السنة الهجرية",
            descriptionAr = "بداية العام الهجري الجديد وذكرى هجرة النبي ﷺ إلى المدينة المنورة",
            category = IslamicEventCategory.HISTORICAL
        ),
        IslamicEvent(
            hijriMonth = 1,
            hijriDay = 9,
            titleAr = "يوم تاسوعاء",
            descriptionAr = "يُستحب صيامه مع يوم عاشوراء اقتداءً بسنة النبي ﷺ",
            category = IslamicEventCategory.FASTING_VIRTUE,
            highlightInCountdown = false
        ),
        IslamicEvent(
            hijriMonth = 1,
            hijriDay = 10,
            titleAr = "يوم عاشوراء",
            descriptionAr = "صيامه يكفّر السنة الماضية كما صح عن النبي ﷺ",
            category = IslamicEventCategory.FASTING_VIRTUE
        ),
        IslamicEvent(
            hijriMonth = 3,
            hijriDay = 12,
            titleAr = "ذكرى المولد النبوي الشريف",
            descriptionAr = "مولد خير الأنام سيدنا محمد ﷺ",
            category = IslamicEventCategory.HISTORICAL
        ),
        IslamicEvent(
            hijriMonth = 7,
            hijriDay = 27,
            titleAr = "ذكرى الإسراء والمعراج",
            descriptionAr = "رحلة النبي ﷺ من المسجد الحرام إلى المسجد الأقصى ثم السماوات العلى",
            category = IslamicEventCategory.HISTORICAL
        ),
        IslamicEvent(
            hijriMonth = 8,
            hijriDay = 15,
            titleAr = "ليلة النصف من شعبان",
            descriptionAr = "من الأيام المباركة التي يُستحب فيها الدعاء وصيام الأيام البيض",
            category = IslamicEventCategory.FASTING_VIRTUE
        ),
        IslamicEvent(
            hijriMonth = 9,
            hijriDay = 1,
            titleAr = "غرة شهر رمضان المبارك",
            descriptionAr = "بداية شهر الصيام والقيام والقرآن وتفتح فيه أبواب الجنة",
            category = IslamicEventCategory.MAJOR_EID
        ),
        IslamicEvent(
            hijriMonth = 9,
            hijriDay = 17,
            titleAr = "ذكرى غزوة بدر الكبرى",
            descriptionAr = "يوم الفرقان الذي أعزّ الله فيه الإسلام والمسلمين",
            category = IslamicEventCategory.HISTORICAL,
            highlightInCountdown = false
        ),
        IslamicEvent(
            hijriMonth = 9,
            hijriDay = 21,
            titleAr = "بداية العشر الأواخر من رمضان",
            descriptionAr = "ليالي تحرّي ليلة القدر التي هي خير من ألف شهر",
            category = IslamicEventCategory.FASTING_VIRTUE,
            highlightInCountdown = false
        ),
        IslamicEvent(
            hijriMonth = 9,
            hijriDay = 27,
            titleAr = "ليلة ٢٧ رمضان (تحرّي ليلة القدر)",
            descriptionAr = "من أرجى ليالي الوتر في العشر الأواخر لليلة القدر",
            category = IslamicEventCategory.MAJOR_EID
        ),
        IslamicEvent(
            hijriMonth = 10,
            hijriDay = 1,
            titleAr = "عيد الفطر المبارك",
            descriptionAr = "أول أيام شوال وفرحة المسلمين بإتمام صيام شهر رمضان",
            category = IslamicEventCategory.MAJOR_EID
        ),
        IslamicEvent(
            hijriMonth = 12,
            hijriDay = 1,
            titleAr = "بداية عشر ذي الحجة",
            descriptionAr = "أفضل أيام الدنيا؛ العمل الصالح فيها أحب إلى الله من غيرها",
            category = IslamicEventCategory.FASTING_VIRTUE
        ),
        IslamicEvent(
            hijriMonth = 12,
            hijriDay = 9,
            titleAr = "يوم عرفة المبارك",
            descriptionAr = "صيامه لغير الحاج يكفّر سنتين، وهو خير يوم طلعت عليه الشمس",
            category = IslamicEventCategory.MAJOR_EID
        ),
        IslamicEvent(
            hijriMonth = 12,
            hijriDay = 10,
            titleAr = "عيد الأضحى المبارك",
            descriptionAr = "يوم النحر الأكبر وفرحة الحجاج والمسلمين في مشارق الأرض ومغاربها",
            category = IslamicEventCategory.MAJOR_EID
        ),
        IslamicEvent(
            hijriMonth = 12,
            hijriDay = 11,
            titleAr = "أيام التشريق",
            descriptionAr = "أيام أكل وشرب وذكر لله عز وجل (١١ و١٢ و١٣ ذو الحجة)",
            category = IslamicEventCategory.FASTING_VIRTUE,
            highlightInCountdown = false
        )
    )

    fun getHijriDate(
        calendar: Calendar = Calendar.getInstance(),
        dayOffset: Int = 0
    ): HijriDateInfo {
        val noonCal = normalizedNoonCalendar(calendar, dayOffset)
        val (y, m, d) = resolveHijriYmd(noonCal)
        val name = HIJRI_MONTH_NAMES.getOrElse(m - 1) { "محرم" }
        return HijriDateInfo(year = y, month = m, day = d, monthNameAr = name)
    }

    fun buildHijriMonth(
        hijriYear: Int,
        hijriMonth: Int,
        todayCalendar: Calendar = Calendar.getInstance(),
        dayOffset: Int = 0
    ): HijriMonthModel {
        val safeMonth = hijriMonth.coerceIn(1, 12)
        val safeYear = hijriYear.coerceIn(1350, 1550)
        val todayInfo = getHijriDate(todayCalendar, dayOffset)

        val firstDayCal = hijriToGregorianNoon(
            hijriYear = safeYear,
            hijriMonth = safeMonth,
            hijriDay = 1,
            timeZone = todayCalendar.timeZone,
            dayOffset = dayOffset
        )

        val days = mutableListOf<HijriCalendarDayCell>()
        val probeCal = firstDayCal.clone() as Calendar
        for (i in 0 until 30) {
            val checkInfo = getHijriDate(probeCal, dayOffset)
            if (checkInfo.year != safeYear || checkInfo.month != safeMonth) {
                break
            }
            val dowCal = probeCal.get(Calendar.DAY_OF_WEEK) // 1=Sun .. 7=Sat
            val dowSatZero = calendarDowToSaturdayZero(dowCal)
            val isMonday = dowCal == Calendar.MONDAY
            val isThursday = dowCal == Calendar.THURSDAY
            val isFriday = dowCal == Calendar.FRIDAY
            val hDay = checkInfo.day
            val event = ISLAMIC_EVENTS_CATALOG.firstOrNull {
                it.hijriMonth == safeMonth && it.hijriDay == hDay
            }
            val isToday = checkInfo.year == todayInfo.year &&
                checkInfo.month == todayInfo.month &&
                checkInfo.day == todayInfo.day

            days.add(
                HijriCalendarDayCell(
                    hijriYear = safeYear,
                    hijriMonth = safeMonth,
                    hijriDay = hDay,
                    gregorianYear = probeCal.get(Calendar.YEAR),
                    gregorianMonth = probeCal.get(Calendar.MONTH) + 1,
                    gregorianDay = probeCal.get(Calendar.DAY_OF_MONTH),
                    dayOfWeekIndex = dowSatZero,
                    isToday = isToday,
                    isWhiteDay = hDay in 13..15,
                    isSunnahFastingDay = isMonday || isThursday,
                    isFriday = isFriday,
                    event = event
                )
            )
            probeCal.add(Calendar.DAY_OF_MONTH, 1)
        }

        val leadingEmpty = days.firstOrNull()?.dayOfWeekIndex ?: 0
        val gregorianSpanLabel = buildGregorianSpanLabel(days)
        val monthEvents = ISLAMIC_EVENTS_CATALOG.filter { it.hijriMonth == safeMonth }

        return HijriMonthModel(
            hijriYear = safeYear,
            hijriMonth = safeMonth,
            monthNameAr = HIJRI_MONTH_NAMES.getOrElse(safeMonth - 1) { "محرم" },
            gregorianSpanLabelAr = gregorianSpanLabel,
            leadingEmptyCells = leadingEmpty,
            days = days,
            monthEvents = monthEvents
        )
    }

    fun getUpcomingEvents(
        todayCalendar: Calendar = Calendar.getInstance(),
        dayOffset: Int = 0,
        limit: Int = 6
    ): List<UpcomingIslamicEvent> {
        val todayNoon = normalizedNoonCalendar(todayCalendar, 0)
        val todayHijri = getHijriDate(todayNoon, dayOffset)
        val todayMs = todayNoon.timeInMillis

        return ISLAMIC_EVENTS_CATALOG
            .filter { it.highlightInCountdown }
            .map { event ->
                val isPassedThisYear = (todayHijri.month > event.hijriMonth) ||
                    (todayHijri.month == event.hijriMonth && todayHijri.day > event.hijriDay)
                val targetYear = if (isPassedThisYear) todayHijri.year + 1 else todayHijri.year
                val eventCal = hijriToGregorianNoon(
                    hijriYear = targetYear,
                    hijriMonth = event.hijriMonth,
                    hijriDay = event.hijriDay,
                    timeZone = todayCalendar.timeZone,
                    dayOffset = dayOffset
                )
                val diffDays = TimeUnit.MILLISECONDS
                    .toDays(eventCal.timeInMillis - todayMs)
                    .toInt()
                    .coerceAtLeast(0)

                val hMonthName = HIJRI_MONTH_NAMES.getOrElse(event.hijriMonth - 1) { "محرم" }
                val gMonthName = GREGORIAN_MONTH_NAMES.getOrElse(eventCal.get(Calendar.MONTH)) { "" }
                val gDay = eventCal.get(Calendar.DAY_OF_MONTH).toArabicDigits()
                val gYear = eventCal.get(Calendar.YEAR).toArabicDigits()

                UpcomingIslamicEvent(
                    event = event,
                    hijriYear = targetYear,
                    hijriDateLabelAr = "${event.hijriDay.toArabicDigits()} $hMonthName ${targetYear.toArabicDigits()} هـ",
                    gregorianDateLabelAr = "$gDay $gMonthName $gYear م",
                    daysRemaining = diffDays
                )
            }
            .sortedBy { it.daysRemaining }
            .take(limit)
    }

    fun stepHijriMonth(year: Int, month: Int, deltaMonths: Int): Pair<Int, Int> {
        val total = year * 12 + (month - 1) + deltaMonths
        val newYear = total / 12
        val newMonth = (total % 12 + 12) % 12 + 1
        return newYear to newMonth
    }

    private fun hijriToGregorianNoon(
        hijriYear: Int,
        hijriMonth: Int,
        hijriDay: Int,
        timeZone: TimeZone,
        dayOffset: Int
    ): Calendar {
        // Use ICU IslamicCalendar or HijrahDate to find exact Gregorian noon, then subtract offset
        val approxMillis = runCatching {
            val icu = android.icu.util.IslamicCalendar(
                android.icu.util.TimeZone.getTimeZone(timeZone.id),
                android.icu.util.ULocale("ar_SA@calendar=islamic-umalqura")
            ).apply {
                calculationType = android.icu.util.IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
                set(android.icu.util.Calendar.YEAR, hijriYear)
                set(android.icu.util.Calendar.MONTH, hijriMonth - 1)
                set(android.icu.util.Calendar.DAY_OF_MONTH, hijriDay)
                set(android.icu.util.Calendar.HOUR_OF_DAY, 12)
                set(android.icu.util.Calendar.MINUTE, 0)
                set(android.icu.util.Calendar.SECOND, 0)
                set(android.icu.util.Calendar.MILLISECOND, 0)
            }
            icu.timeInMillis
        }.getOrNull() ?: runCatching {
            if (Build.VERSION.SDK_INT >= 26 || Build.VERSION.SDK_INT == 0) {
                val hijrah = java.time.chrono.HijrahChronology.INSTANCE.date(hijriYear, hijriMonth, hijriDay)
                val localDate = java.time.LocalDate.from(hijrah)
                Calendar.getInstance(timeZone).apply {
                    set(localDate.year, localDate.monthValue - 1, localDate.dayOfMonth, 12, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
            } else {
                null
            }
        }.getOrNull() ?: run {
            // Tabular fallback approx
            val jd = ((11 * hijriYear + 3) / 30) + 354 * hijriYear + 30 * hijriMonth -
                ((hijriMonth - 1) / 2) + hijriDay + 1948440 - 385
            val gCal = julianToGregorian(jd, timeZone)
            gCal.timeInMillis
        }

        return Calendar.getInstance(timeZone).apply {
            timeInMillis = approxMillis
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (dayOffset != 0) {
                add(Calendar.DAY_OF_MONTH, -dayOffset.coerceIn(-2, 2))
            }
        }
    }

    private fun normalizedNoonCalendar(calendar: Calendar, dayOffset: Int): Calendar {
        return (calendar.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (dayOffset != 0) {
                add(Calendar.DAY_OF_MONTH, dayOffset.coerceIn(-2, 2))
            }
        }
    }

    private fun resolveHijriYmd(noonCal: Calendar): Triple<Int, Int, Int> {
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

        if (icuResult != null) return icuResult

        val hijrahResult = runCatching {
            if (Build.VERSION.SDK_INT >= 26 || Build.VERSION.SDK_INT == 0) {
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
        }.getOrNull()

        if (hijrahResult != null) return hijrahResult

        val y = noonCal.get(Calendar.YEAR)
        val m = noonCal.get(Calendar.MONTH) + 1
        val d = noonCal.get(Calendar.DAY_OF_MONTH)
        val jd = ((1461 * (y + 4800 + (m - 14) / 12)) / 4 +
            (367 * (m - 2 - 12 * ((m - 14) / 12))) / 12 -
            (3 * ((y + 4900 + (m - 14) / 12) / 100)) / 4 + d - 32075)
        val l = jd - 1948440 + 10632
        val n = (l - 1) / 10631
        val l2 = l - 10631 * n + 354
        val j = ((10985 - l2) / 5316) * ((50 * l2) / 17719) + (l2 / 5670) * ((43 * l2) / 15238)
        val l3 = l2 - ((30 - j) / 15) * ((17719 * j) / 50) - (j / 16) * ((15238 * j) / 43) + 29
        val hm = (24 * l3) / 709
        val hd = l3 - (709 * hm) / 24
        val hy = 30 * n + j - 30
        return Triple(hy, hm, hd)
    }

    private fun julianToGregorian(jd: Int, timeZone: TimeZone): Calendar {
        var l = jd + 68569
        val n = (4 * l) / 146097
        l -= (146097 * n + 3) / 4
        val i = (4000 * (l + 1)) / 1461001
        l = l - (1461 * i) / 4 + 31
        val j = (80 * l) / 2447
        val day = l - (2447 * j) / 80
        l = j / 11
        val month = j + 2 - 12 * l
        val year = 100 * (n - 49) + i + l
        return Calendar.getInstance(timeZone).apply {
            set(year, month - 1, day, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    private fun calendarDowToSaturdayZero(calDow: Int): Int {
        // Calendar.SATURDAY == 7 -> 0, SUNDAY == 1 -> 1, MONDAY == 2 -> 2, ..., FRIDAY == 6 -> 6
        return when (calDow) {
            Calendar.SATURDAY -> 0
            Calendar.SUNDAY -> 1
            Calendar.MONDAY -> 2
            Calendar.TUESDAY -> 3
            Calendar.WEDNESDAY -> 4
            Calendar.THURSDAY -> 5
            else -> 6
        }
    }

    private fun buildGregorianSpanLabel(days: List<HijriCalendarDayCell>): String {
        val first = days.firstOrNull() ?: return ""
        val last = days.lastOrNull() ?: return ""
        val m1 = GREGORIAN_MONTH_NAMES.getOrElse(first.gregorianMonth - 1) { "" }
        val m2 = GREGORIAN_MONTH_NAMES.getOrElse(last.gregorianMonth - 1) { "" }
        return if (first.gregorianYear == last.gregorianYear && first.gregorianMonth == last.gregorianMonth) {
            "$m1 ${first.gregorianYear.toArabicDigits()} م"
        } else if (first.gregorianYear == last.gregorianYear) {
            "$m1 - $m2 ${first.gregorianYear.toArabicDigits()} م"
        } else {
            "$m1 ${first.gregorianYear.toArabicDigits()} - $m2 ${last.gregorianYear.toArabicDigits()} م"
        }
    }
}
