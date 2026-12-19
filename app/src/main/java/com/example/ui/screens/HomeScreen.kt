package com.example.ui.screens

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AdhkarCategory
import com.example.data.model.AppSettings
import com.example.data.model.BookmarkSlot
import com.example.data.model.DAILY_INSPIRATIONS
import com.example.data.model.DhikrReminderConfig
import com.example.data.model.DhikrReminderEngine
import com.example.data.model.KhatmahCalculator
import com.example.data.model.KhatmahPlan
import com.example.data.model.KhatmahWirdAyahSpan
import com.example.data.model.MultiBookmarksState
import com.example.data.model.ShareCardPayload
import com.example.data.model.formatJuzHizbRubSummary
import com.example.data.model.toArabicDigits
import com.example.domain.HijriCalendarHelper
import com.example.radio.RadioPlayerState
import com.example.ui.PrayerUiState
import com.example.ui.components.AppRoutes
import com.example.ui.components.IslamicEightPointStar
import com.example.ui.components.PillButton
import com.example.ui.components.ShareCardPreviewSheetContent
import com.example.ui.components.floatingNavBottomPadding
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.AmiriQuranFontFamily
import com.example.ui.theme.LocalAlDanafColors
import com.example.widget.PrayerTimesWidgetReceiver
import java.util.Calendar

private data class HomeQuickDockItem(
    val title: String,
    val icon: ImageVector,
    val route: String,
    val tag: String,
    val isHighlighted: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    settings: AppSettings,
    prayerUiState: PrayerUiState,
    multiBookmarks: MultiBookmarksState,
    khatmahPlan: KhatmahPlan,
    wirdSpan: KhatmahWirdAyahSpan? = null,
    todayDayKey: String,
    downloadedSurahsCount: Int,
    dhikrReminderConfig: DhikrReminderConfig = DhikrReminderConfig(),
    radioPlayerState: RadioPlayerState,
    onContinueQuran: (page: Int) -> Unit,
    onOpenQuranFromStart: () -> Unit,
    onOpenAdhkar: (AdhkarCategory) -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onToggleRadioPlayPause: () -> Unit,
    onHijriOffsetChange: (Int) -> Unit = {},
    onNavigate: (String) -> Unit
) {
    val scrollState = rememberScrollState()
    val extendedColors = LocalAlDanafColors.current
    val nextPrayer = prayerUiState.prayers.firstOrNull { it.isNext } ?: prayerUiState.prayers.firstOrNull()
    val bookmark = multiBookmarks.reading
    var showHijriAdjustDialog by remember { mutableStateOf(false) }
    var sharePayload by remember { mutableStateOf<ShareCardPayload?>(null) }
    val bottomPadding = floatingNavBottomPadding(108.dp)
    val fontScale = LocalDensity.current.fontScale

    val khatmahSummary = remember(khatmahPlan, todayDayKey) {
        KhatmahCalculator.computeDailyTarget(khatmahPlan, todayDayKey)
    }

    val nearestEvent = remember(settings.hijriDayOffset) {
        HijriCalendarHelper.getUpcomingEvents(dayOffset = settings.hijriDayOffset, limit = 1).firstOrNull()
    }

    val dailyInspiration = remember(todayDayKey) {
        val dayIdx = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        DAILY_INSPIRATIONS[dayIdx % DAILY_INSPIRATIONS.size]
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isCramped = maxWidth < 360.dp || fontScale >= 1.35f
        val stackHorizontal = maxWidth < 330.dp || fontScale >= 1.55f

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(bottom = bottomPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
            ) {
        // 1. Atmospheric Spiritual Hero Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 290.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_home_banner),
                contentDescription = "خلفية الدنف الإسلامية",
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xBD091408),
                                Color(0x88101E0D),
                                MaterialTheme.colorScheme.background
                            )
                        )
                    )
            )
            IslamicEightPointStar(
                color = Color(0x28F6E3A6),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 46.dp, end = 12.dp)
                    .size(120.dp)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = if (isCramped) 14.dp else 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Brand + Location + Theme Toggle + Settings
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "الدنف",
                                fontFamily = AmiriFontFamily,
                                fontSize = if (isCramped) 28.sp else 32.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1
                            )
                            Text(
                                text = "القرآن والحديث والذكر والآذان",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFD5E3B3),
                                maxLines = 2
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xB3162212),
                                border = BorderStroke(1.dp, Color(0x66FFFFFF)),
                                modifier = Modifier
                                    .heightIn(min = 42.dp)
                                    .clip(CircleShape)
                                    .clickable { onNavigate(AppRoutes.ADHAN) }
                                    .testTag("home_location_chip")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LocationOn,
                                        contentDescription = "الموقع وإعدادات الصلاة",
                                        tint = Color(0xFFD5E3B3),
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = settings.location.cityName.substringBefore("،"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Surface(
                                shape = CircleShape,
                                color = Color(0xB3162212),
                                border = BorderStroke(1.dp, Color(0x66FFFFFF)),
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .clickable { onToggleDarkMode(!settings.themeStyle.isDark) }
                                    .testTag("home_theme_toggle")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (settings.themeStyle.isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                                        contentDescription = "تبديل المظهر",
                                        tint = Color(0xFFF6E3A6),
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }

                            Surface(
                                shape = CircleShape,
                                color = Color(0xB3162212),
                                border = BorderStroke(1.dp, Color(0x66FFFFFF)),
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .clickable { onNavigate(AppRoutes.SETTINGS) }
                                    .testTag("home_top_settings_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Settings,
                                        contentDescription = "إعدادات البرنامج",
                                        tint = Color(0xFFD5E3B3),
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Interactive Hijri Date Pill (opens Monthly Calendar) + Offset Tune + Gregorian Date
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xCC172814),
                                border = BorderStroke(1.dp, Color(0x99E5C467)),
                                modifier = Modifier
                                    .heightIn(min = 38.dp)
                                    .clip(CircleShape)
                                    .clickable { onNavigate(AppRoutes.HIJRI_CALENDAR) }
                                    .testTag("home_hijri_date_badge")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.NightsStay,
                                        contentDescription = "فتح التقويم الهجري",
                                        tint = Color(0xFFF6E3A6),
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = prayerUiState.hijriDate,
                                        fontFamily = AmiriFontFamily,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFF6E3A6),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Surface(
                                shape = CircleShape,
                                color = Color(0x99172814),
                                border = BorderStroke(0.8.dp, Color(0x66E5C467)),
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .clickable { showHijriAdjustDialog = true }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Tune,
                                        contentDescription = "ضبط التاريخ الهجري",
                                        tint = Color(0xFFF6E3A6),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = prayerUiState.gregorianDate,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFEBE6D5),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Next Prayer Hero Glass Card
                if (nextPrayer != null) {
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                        shadowElevation = 8.dp,
                        border = BorderStroke(1.2.dp, extendedColors.goldAccent.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(26.dp))
                            .clickable { onNavigate(AppRoutes.ADHAN) }
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "الصلاة القادمة: ${nextPrayer.type.nameAr}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "المتبقي ${prayerUiState.nextPrayerCountdownText} • الساعة ${prayerUiState.cityLocalTimeText}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary
                                ) {
                                    Text(
                                        text = nextPrayer.formatted12h(),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 15.dp, vertical = 8.dp)
                                    )
                                }
                            }

                            if (nearestEvent != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(extendedColors.goldAccent.copy(alpha = 0.14f))
                                        .clickable { onNavigate(AppRoutes.HIJRI_CALENDAR) }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CalendarMonth,
                                            contentDescription = null,
                                            tint = extendedColors.goldAccent,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "متبقي ${nearestEvent.daysRemaining.toArabicDigits()} يوماً على ${nearestEvent.event.titleAr}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "التقويم ←",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 2. Daily Prayer Times Strip
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(prayerUiState.prayers) { item ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (item.isNext) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    border = if (item.isNext) null else BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onNavigate(AppRoutes.ADHAN) }
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                    ) {
                        Text(
                            text = item.type.nameAr,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (item.isNext) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = item.formatted12h(),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (item.isNext) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 3. 8-Pillar Quick Islamic Portal Grid (4 x 2)
        val quickDock = remember {
            listOf(
                HomeQuickDockItem("المصحف", Icons.Default.MenuBook, AppRoutes.QURAN, "dock_quran", true),
                HomeQuickDockItem("الختمة", Icons.Default.TrackChanges, AppRoutes.KHATMAH, "dock_khatmah"),
                HomeQuickDockItem("الأحاديث", Icons.Default.LibraryBooks, AppRoutes.HADITH, "dock_hadith"),
                HomeQuickDockItem("التقويم", Icons.Default.CalendarMonth, AppRoutes.HIJRI_CALENDAR, "dock_calendar"),
                HomeQuickDockItem("أوفلاين", Icons.Default.CloudDownload, AppRoutes.OFFLINE_DOWNLOADS, "dock_offline"),
                HomeQuickDockItem("الأذكار", Icons.Default.AutoAwesome, AppRoutes.ADHKAR, "dock_adhkar"),
                HomeQuickDockItem("الراديو", Icons.Default.Radio, AppRoutes.RADIO, "dock_radio"),
                HomeQuickDockItem("القبلة", Icons.Default.Explore, AppRoutes.QIBLA, "dock_qibla")
            )
        }
        val dockColumns = if (isCramped) 2 else 4
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            quickDock.chunked(dockColumns).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (item.isHighlighted) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                1.dp,
                                if (item.isHighlighted) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                } else {
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 84.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { onNavigate(item.route) }
                                .testTag(item.tag)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (item.isHighlighted) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.primaryContainer
                                    },
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = item.icon,
                                            contentDescription = item.title,
                                            tint = if (item.isHighlighted) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            },
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    textAlign = TextAlign.Center,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    repeat(dockColumns - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 4. Unified Khatmah Progress & Multi-Bookmarks Continue Reading Card
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.2.dp, extendedColors.mushafFrame.copy(alpha = 0.45f)),
            tonalElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("continue_reading_card")
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Bookmark,
                                    contentDescription = "الختمة وآخر قراءة",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (khatmahPlan.isActive) {
                                    "ختمتي (${khatmahSummary.progressPercent.toArabicDigits()}٪) • الورد ص ${khatmahSummary.todayFromPage.toArabicDigits()}"
                                } else {
                                    "آخر آية وصلت إليها"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${bookmark.surahName} • آية ${bookmark.ayahNumberInSurah.toArabicDigits()} • صفحة ${bookmark.page.toArabicDigits()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = extendedColors.goldAccent.copy(alpha = 0.18f),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onNavigate(AppRoutes.KHATMAH) }
                            .testTag("home_manage_khatmah_chip")
                    ) {
                        Text(
                            text = if (khatmahPlan.isActive) "الختمة ←" else "خطط ختمة ←",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                if (khatmahPlan.isActive) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        LinearProgressIndicator(
                            progress = { khatmahSummary.progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(CircleShape)
                        )
                        Text(
                            text = "ورد اليوم: من ص ${khatmahSummary.todayFromPage.toArabicDigits()} إلى ص ${khatmahSummary.todayToPage.toArabicDigits()} (${KhatmahCalculator.formatQuartersLabelAr(khatmahSummary.dailyQuartersCount)})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (wirdSpan != null) {
                            Text(
                                text = "آيات الورد: ${wirdSpan.formattedRangeAr()} (${wirdSpan.totalAyahsCount.toArabicDigits()} آية)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Multi-Bookmark Quick Jump Chips
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BookmarkSlot.entries.forEach { slot ->
                        val bm = multiBookmarks.get(slot)
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (bm != null) {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            border = BorderStroke(
                                0.8.dp,
                                if (bm != null) extendedColors.goldAccent.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                            ),
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable {
                                    if (bm != null) {
                                        onContinueQuran(bm.page)
                                    } else {
                                        onNavigate(AppRoutes.KHATMAH)
                                    }
                                }
                                .testTag("home_bookmark_slot_${slot.id}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = if (bm != null) "${slot.shortLabelAr}: ص ${bm.page.toArabicDigits()}" else "${slot.shortLabelAr}: —",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (bm != null) FontWeight.Bold else FontWeight.Normal,
                                    color = if (bm != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = extendedColors.mushafPaper,
                    border = BorderStroke(1.dp, extendedColors.mushafFrame.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = bookmark.snippet,
                            fontFamily = AmiriQuranFontFamily,
                            fontSize = 20.sp,
                            lineHeight = 34.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = formatJuzHizbRubSummary(bookmark.juz, bookmark.hizbQuarter),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (stackHorizontal) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PillButton(
                            text = if (khatmahPlan.isActive) "متابعة الورد" else "متابعة القراءة",
                            icon = Icons.Default.AutoStories,
                            onClick = {
                                val targetPage = if (khatmahPlan.isActive) khatmahSummary.todayFromPage else bookmark.page
                                onContinueQuran(targetPage)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("continue_reading_button")
                        )
                        PillButton(
                            text = "المصحف",
                            icon = Icons.Default.MenuBook,
                            onClick = onOpenQuranFromStart,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_mushaf_button")
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PillButton(
                            text = if (khatmahPlan.isActive) "متابعة الورد" else "متابعة القراءة",
                            icon = Icons.Default.AutoStories,
                            onClick = {
                                val targetPage = if (khatmahPlan.isActive) khatmahSummary.todayFromPage else bookmark.page
                                onContinueQuran(targetPage)
                            },
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("continue_reading_button")
                        )
                        PillButton(
                            text = "المصحف",
                            icon = Icons.Default.MenuBook,
                            onClick = onOpenQuranFromStart,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .weight(0.9f)
                                .testTag("open_mushaf_button")
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 5. Daily Spiritual Inspiration ("إشراقة اليوم") with 1-Tap Card Share
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, extendedColors.goldAccent.copy(alpha = 0.48f)),
            tonalElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("home_daily_inspiration_card")
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = extendedColors.goldAccent.copy(alpha = 0.2f),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = dailyInspiration.titleAr,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = dailyInspiration.sourceAr,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .clip(CircleShape)
                            .clickable {
                                sharePayload = if (dailyInspiration.isQuran) {
                                    ShareCardPayload.AyahCard(
                                        surahName = dailyInspiration.sourceAr.substringBefore(" •"),
                                        ayahNumber = dailyInspiration.ayahNumber,
                                        ayahText = dailyInspiration.mainTextAr,
                                        juz = ((dailyInspiration.pageNumber - 1) / 20 + 1).coerceIn(1, 30),
                                        page = dailyInspiration.pageNumber,
                                        tafsirBookName = "تأمل",
                                        tafsirText = dailyInspiration.subNoteAr
                                    )
                                } else {
                                    ShareCardPayload.HadithCard(
                                        titleAr = dailyInspiration.titleAr,
                                        matnAr = dailyInspiration.mainTextAr,
                                        narratorAr = "",
                                        bookAr = dailyInspiration.sourceAr,
                                        rulingAr = "صحيح",
                                        explanationAr = dailyInspiration.subNoteAr
                                    )
                                }
                            }
                            .testTag("home_share_inspiration_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "مشاركة بطاقة",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "مشاركة بطاقة",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = extendedColors.mushafPaper,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            if (dailyInspiration.isQuran) {
                                onContinueQuran(dailyInspiration.pageNumber)
                            } else {
                                onNavigate(AppRoutes.HADITH)
                            }
                        }
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = dailyInspiration.mainTextAr,
                            fontFamily = AmiriQuranFontFamily,
                            fontSize = 21.sp,
                            lineHeight = 35.sp,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = dailyInspiration.subNoteAr,
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 6. Live Quran Radio Quick Mini-Console
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(24.dp))
                .clickable { onNavigate(AppRoutes.RADIO) }
                .testTag("home_radio_mini_card")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Radio,
                                contentDescription = "راديو القرآن الكريم",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = radioPlayerState.currentStation.nameAr,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when {
                                radioPlayerState.isPlaying -> "البث المباشر يعمل الآن"
                                radioPlayerState.isBuffering -> "جاري الاتصال بالبث..."
                                else -> "إذاعات القرآن الكريم • استمع مباشرة"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .clickable { onToggleRadioPlayPause() }
                        .testTag("home_radio_play_toggle")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (radioPlayerState.isPlaying || radioPlayerState.isBuffering) {
                                Icons.Default.Pause
                            } else {
                                Icons.Default.PlayArrow
                            },
                            contentDescription = "تشغيل أو إيقاف الراديو",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 7. Adhkar Quick-Launch Card
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, extendedColors.goldAccent.copy(alpha = 0.42f)),
            tonalElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("home_adhkar_card")
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = "الأذكار اليومية",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "الأذكار اليومية والمسبحة",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "حصن المسلم والسبحة الإلكترونية المتحركة",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                val adhkarItems = listOf(
                    AdhkarCategory.MORNING to "الصباح",
                    AdhkarCategory.EVENING to "المساء",
                    AdhkarCategory.SLEEP to "قبل النوم",
                    AdhkarCategory.AFTER_PRAYER to "بعد الصلاة"
                )
                val adhkarCols = if (isCramped) 2 else 4
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    adhkarItems.chunked(adhkarCols).forEach { rowCats ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowCats.forEach { (cat, label) ->
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 46.dp)
                                        .clip(RoundedCornerShape(22.dp))
                                        .clickable { onOpenAdhkar(cat) }
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            repeat(adhkarCols - rowCats.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                // Periodic Dhikr Reminder Quick Banner
                val duePhrase = remember(dhikrReminderConfig) {
                    dhikrReminderConfig.currentDueStepAndPhrase().second
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (dhikrReminderConfig.isEnabled) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = BorderStroke(
                        1.dp,
                        if (dhikrReminderConfig.isEnabled) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                        } else {
                            extendedColors.goldAccent.copy(alpha = 0.35f)
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onNavigate(AppRoutes.DHIKR_REMINDER) }
                        .testTag("home_dhikr_reminder_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = "تذكير الذكر الدوري",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = if (dhikrReminderConfig.isEnabled) {
                                        "تذكير الذكر الدوري • ${DhikrReminderEngine.formatIntervalAr(dhikrReminderConfig.safeIntervalMinutes)}"
                                    } else {
                                        "تذكير الأذكار الدوري (مخصص)"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (dhikrReminderConfig.isEnabled) {
                                        "القادم: ${duePhrase.shortTitleAr} (${dhikrReminderConfig.mode.labelAr})"
                                    } else {
                                        "اختر ذكرك ومدتك أو فعّل التناوب المتسلسل بين الأذكار"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ضبط ←",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 8. Secondary Services & Widgets
        val context = LocalContext.current
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HomeFeatureCard(
                title = "تلاوات القرآن بدون إنترنت",
                subtitle = if (downloadedSurahsCount > 0) {
                    "لديك ${downloadedSurahsCount.toArabicDigits()} سورة محملة جاهزة للتشغيل أوفلاين"
                } else {
                    "حمّل السور بصوت قارئك المفضل للاستماع في أي وقت"
                },
                icon = Icons.Default.CloudDownload,
                onClick = { onNavigate(AppRoutes.OFFLINE_DOWNLOADS) },
                testTag = "home_offline_downloads_card"
            )
            HomeFeatureCard(
                title = "إعدادات الصلاة والآذان",
                subtitle = "المؤذن: ${settings.selectedSheikh.nameAr} • المدينة: ${settings.location.cityName.substringBefore("،")}",
                icon = Icons.Default.NotificationsActive,
                onClick = { onNavigate(AppRoutes.ADHAN) },
                testTag = "home_adhan_card"
            )
            HomeFeatureCard(
                title = "إضافة ويدجت مواعيد الصلاة",
                subtitle = "ويدجت إسلامية فخمة للشاشة الرئيسية تتحدث يومياً تلقائياً",
                icon = Icons.Default.Widgets,
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        val awm = AppWidgetManager.getInstance(context)
                        val provider = ComponentName(context, PrayerTimesWidgetReceiver::class.java)
                        if (awm.isRequestPinAppWidgetSupported) {
                            runCatching { awm.requestPinAppWidget(provider, null, null) }
                        } else {
                            onNavigate(AppRoutes.ADHAN)
                        }
                    } else {
                        onNavigate(AppRoutes.ADHAN)
                    }
                },
                testTag = "home_pin_widget_card"
            )
        }
            }
        }
    }

    val activeSharePayload = sharePayload
    if (activeSharePayload != null) {
        ModalBottomSheet(
            onDismissRequest = { sharePayload = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            ShareCardPreviewSheetContent(
                payload = activeSharePayload,
                initialDarkTheme = settings.isDarkMode,
                onShared = { sharePayload = null },
                onClose = { sharePayload = null }
            )
        }
    }

    if (showHijriAdjustDialog) {
        AlertDialog(
            onDismissRequest = { showHijriAdjustDialog = false },
            title = {
                Text(
                    text = "ضبط التاريخ الهجري",
                    fontFamily = AmiriFontFamily,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "التاريخ الحالي: ${prayerUiState.hijriDate}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "يعتمد التطبيق على تقويم أم القرى، ويمكنك تعديل اليوم (±١ أو ±٢) لمطابقة رؤية الهلال في بلدك:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(-2, -1, 0, 1, 2).forEach { delta ->
                            val selected = settings.hijriDayOffset == delta
                            val label = when {
                                delta > 0 -> "+${delta.toArabicDigits()}"
                                delta < 0 -> "-${kotlin.math.abs(delta).toArabicDigits()}"
                                else -> "٠"
                            }
                            Surface(
                                shape = CircleShape,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 44.dp)
                                    .clip(CircleShape)
                                    .clickable { onHijriOffsetChange(delta) }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHijriAdjustDialog = false }) {
                    Text("حسناً")
                }
            }
        )
    }
}

@Composable
private fun HomeFeatureCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.24f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
