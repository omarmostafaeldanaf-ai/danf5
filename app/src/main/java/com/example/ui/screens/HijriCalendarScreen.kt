package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.HijriCalendarDayCell
import com.example.data.model.toArabicDigits
import com.example.domain.HijriCalendarHelper
import com.example.ui.MainViewModel
import com.example.ui.components.floatingNavBottomPadding
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalAlDanafColors
import java.util.Calendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HijriCalendarScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val todayCal = remember { Calendar.getInstance() }
    val todayHijri = remember(settings.hijriDayOffset) {
        HijriCalendarHelper.getHijriDate(todayCal, settings.hijriDayOffset)
    }

    var displayedYear by remember(todayHijri.year) { mutableIntStateOf(todayHijri.year) }
    var displayedMonth by remember(todayHijri.month) { mutableIntStateOf(todayHijri.month) }

    val monthModel = remember(displayedYear, displayedMonth, settings.hijriDayOffset) {
        HijriCalendarHelper.buildHijriMonth(
            hijriYear = displayedYear,
            hijriMonth = displayedMonth,
            todayCalendar = todayCal,
            dayOffset = settings.hijriDayOffset
        )
    }
    var selectedCell by remember(monthModel) {
        mutableStateOf(
            monthModel.days.firstOrNull { it.isToday } ?: monthModel.days.firstOrNull()
        )
    }
    val upcomingEvents = remember(settings.hijriDayOffset) {
        HijriCalendarHelper.getUpcomingEvents(todayCal, settings.hijriDayOffset, limit = 7)
    }

    val extendedColors = LocalAlDanafColors.current
    val bottomPad = floatingNavBottomPadding(108.dp)
    val density = LocalDensity.current
    val cellMinHeight = (48f * density.fontScale.coerceIn(1f, 1.45f)).dp

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        val isCramped = maxWidth < 340.dp || density.fontScale >= 1.55f

        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 10.dp, bottom = bottomPad),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBack)
                    .testTag("calendar_back_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "العودة",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "التقويم الهجري والمناسبات",
                    fontFamily = AmiriFontFamily,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "تقويم أم القرى والأيام البيض وصيام السنة والعد التنازلي",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (displayedYear != todayHijri.year || displayedMonth != todayHijri.month) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            displayedYear = todayHijri.year
                            displayedMonth = todayHijri.month
                        }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Today,
                            contentDescription = "اليوم",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "اليوم",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        // Month Header & Grid Card
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, extendedColors.goldAccent.copy(alpha = 0.4f)),
            tonalElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("hijri_calendar_grid_card")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Month Stepper
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable {
                                val (ny, nm) = HijriCalendarHelper.stepHijriMonth(displayedYear, displayedMonth, -1)
                                displayedYear = ny
                                displayedMonth = nm
                            }
                            .testTag("calendar_prev_month")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "الشهر السابق"
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 6.dp)
                    ) {
                        Text(
                            text = "${monthModel.monthNameAr} ${monthModel.hijriYear.toArabicDigits()} هـ",
                            fontFamily = AmiriFontFamily,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = monthModel.gregorianSpanLabelAr,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable {
                                val (ny, nm) = HijriCalendarHelper.stepHijriMonth(displayedYear, displayedMonth, 1)
                                displayedYear = ny
                                displayedMonth = nm
                            }
                            .testTag("calendar_next_month")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "الشهر التالي"
                            )
                        }
                    }
                }

                // Weekday Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    HijriCalendarHelper.WEEK_DAY_HEADERS_AR.forEach { dayName ->
                        Text(
                            text = dayName,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (dayName == "الجمعة") {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Calendar Matrix (7 columns)
                val totalSlots = monthModel.leadingEmptyCells + monthModel.days.size
                val rows = (totalSlots + 6) / 7
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    for (r in 0 until rows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            for (c in 0 until 7) {
                                val slotIdx = r * 7 + c
                                val dayIdx = slotIdx - monthModel.leadingEmptyCells
                                val cell = monthModel.days.getOrNull(dayIdx)
                                if (cell == null) {
                                    Spacer(modifier = Modifier.weight(1f).heightIn(min = cellMinHeight))
                                } else {
                                    CalendarDayCellView(
                                        cell = cell,
                                        isSelected = selectedCell?.hijriDay == cell.hijriDay,
                                        goldAccent = extendedColors.goldAccent,
                                        onClick = { selectedCell = cell },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = cellMinHeight)
                                    )
                                }
                            }
                        }
                    }
                }

                // Legend row
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LegendDot(color = MaterialTheme.colorScheme.primary, label = "اليوم")
                    LegendDot(color = extendedColors.goldAccent, label = "الأيام البيض")
                    LegendDot(color = Color(0xFF0E7490), label = "صيام الإثنين/الخميس")
                    LegendDot(color = Color(0xFFB45309), label = "مناسبة")
                }
            }
        }

        // Selected Day Info Card
        selectedCell?.let { cell ->
            val hMonthName = HijriCalendarHelper.HIJRI_MONTH_NAMES.getOrElse(cell.hijriMonth - 1) { "" }
            val gMonthName = HijriCalendarHelper.GREGORIAN_MONTH_NAMES.getOrElse(cell.gregorianMonth - 1) { "" }
            val dayName = HijriCalendarHelper.WEEK_DAY_HEADERS_AR.getOrElse(cell.dayOfWeekIndex) { "" }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$dayName، ${cell.hijriDay.toArabicDigits()} $hMonthName ${cell.hijriYear.toArabicDigits()} هـ",
                                fontFamily = AmiriFontFamily,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "الموافق ${cell.gregorianDay.toArabicDigits()} $gMonthName ${cell.gregorianYear.toArabicDigits()} م",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (cell.isToday) {
                            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary) {
                                Text(
                                    text = "اليوم",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (cell.isWhiteDay) {
                            DayTagChip(text = "من الأيام البيض", color = extendedColors.goldAccent)
                        }
                        if (cell.isSunnahFastingDay) {
                            DayTagChip(text = "سنة صيام الإثنين والخميس", color = Color(0xFF0E7490))
                        }
                        if (cell.isFriday) {
                            DayTagChip(text = "يوم الجمعة • سورة الكهف", color = MaterialTheme.colorScheme.primary)
                        }
                    }

                    cell.event?.let { ev ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = extendedColors.goldAccent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, extendedColors.goldAccent.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = ev.titleAr,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = ev.descriptionAr,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Countdown to Upcoming Islamic Events
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Celebration,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = "العدّاد التنازلي للمناسبات الإسلامية القادمة",
                fontFamily = AmiriFontFamily,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        upcomingEvents.forEach { item ->
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.24f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("upcoming_event_${item.event.hijriMonth}_${item.event.hijriDay}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = item.event.titleAr,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${item.hijriDateLabelAr} • ${item.gregorianDateLabelAr}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = item.event.descriptionAr,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (item.daysRemaining <= 7) {
                            extendedColors.goldAccent.copy(alpha = 0.24f)
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        },
                        modifier = Modifier.widthIn(min = 74.dp, max = 108.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)
                        ) {
                            Text(
                                text = if (item.daysRemaining == 0) {
                                    "اليوم"
                                } else {
                                    item.daysRemaining.toArabicDigits()
                                },
                                fontFamily = AmiriFontFamily,
                                fontSize = if (item.daysRemaining == 0) 18.sp else 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1
                            )
                            if (item.daysRemaining > 0) {
                                Text(
                                    text = if (item.daysRemaining in 3..10) "أيام" else "يوماً",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun CalendarDayCellView(
    cell: HijriCalendarDayCell,
    isSelected: Boolean,
    goldAccent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = when {
        cell.isToday -> MaterialTheme.colorScheme.primary
        isSelected -> MaterialTheme.colorScheme.primaryContainer
        cell.event != null -> goldAccent.copy(alpha = 0.16f)
        cell.isWhiteDay -> goldAccent.copy(alpha = 0.09f)
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val borderColor = when {
        cell.isToday -> MaterialTheme.colorScheme.primary
        isSelected -> MaterialTheme.colorScheme.primary
        cell.event != null -> goldAccent.copy(alpha = 0.65f)
        cell.isWhiteDay -> goldAccent.copy(alpha = 0.35f)
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.14f)
    }
    val textColor = when {
        cell.isToday -> MaterialTheme.colorScheme.onPrimary
        isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    val scaledSubSp = (10f * fontScale.coerceAtMost(1.25f) / fontScale).sp

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(if (isSelected || cell.isToday) 1.5.dp else 0.8.dp, borderColor),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp, horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = cell.hijriDay.toArabicDigits(),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = textColor,
                fontSize = (14f * fontScale.coerceAtMost(1.35f) / fontScale).sp,
                maxLines = 1
            )
            Text(
                text = cell.gregorianDay.toArabicDigits(),
                style = MaterialTheme.typography.labelSmall,
                fontSize = scaledSubSp,
                color = textColor.copy(alpha = 0.72f),
                maxLines = 1
            )
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                if (cell.event != null) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(if (cell.isToday) MaterialTheme.colorScheme.onPrimary else Color(0xFFB45309))
                    )
                }
                if (cell.isWhiteDay) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(if (cell.isToday) MaterialTheme.colorScheme.onPrimary else goldAccent)
                    )
                }
                if (cell.isSunnahFastingDay) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(if (cell.isToday) MaterialTheme.colorScheme.onPrimary else Color(0xFF0E7490))
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 10.sp
        )
    }
}

@Composable
private fun DayTagChip(text: String, color: Color) {
    Surface(
        shape = CircleShape,
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(0.8.dp, color.copy(alpha = 0.4f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
