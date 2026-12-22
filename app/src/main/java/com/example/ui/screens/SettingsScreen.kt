package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.BuildConfig
import com.example.data.local.AppUpdateState
import com.example.data.model.AppSettings
import com.example.data.model.AppThemeStyle
import com.example.data.model.EXACT_MUSHAF_FONT_SIZE_SP
import com.example.data.model.QuranReadMode
import com.example.data.model.toArabicDigits
import kotlin.math.abs
import com.example.ui.MainViewModel
import com.example.ui.components.AppRoutes
import com.example.ui.components.PillButton
import com.example.ui.components.QuranFontWeightSelector
import com.example.ui.components.floatingNavBottomPadding
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.ThemePaletteSpec
import com.example.ui.theme.resolveThemePaletteSpec

@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    settings: AppSettings,
    onNavigate: (String) -> Unit
) {
    val bottomPadding = floatingNavBottomPadding(108.dp)
    val fontScale = LocalDensity.current.fontScale
    val appUpdateState by viewModel.appUpdateState.collectAsStateWithLifecycle()
    val mushafFontState by viewModel.mushafFontDownloadState.collectAsStateWithLifecycle()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isCramped = maxWidth < 360.dp || fontScale >= 1.35f
        val stackHorizontalToggles = maxWidth < 330.dp || fontScale >= 1.55f

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (isCramped) 12.dp else 16.dp)
                .padding(top = 12.dp, bottom = bottomPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "إعدادات البرنامج",
                    fontFamily = AmiriFontFamily,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.testTag("settings_title")
                )

                // Multi-Theme Palette Switcher (Light & Dark Islamic Themes)
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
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
                                Icon(
                                    imageVector = Icons.Default.Palette,
                                    contentDescription = "ألوان ومظهر التطبيق",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "مظهر وألوان البرنامج",
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                    Text(
                                        text = "المظهر الحالي: ${settings.themeStyle.titleAr}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = if (settings.themeStyle.isDark) "ليلي" else "نهاري",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }

                        // Quick Light / Dark mode toggles
                        if (stackHorizontalToggles) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                QuickLightDarkPill(
                                    title = "وضع نهاري",
                                    icon = Icons.Default.LightMode,
                                    selected = !settings.themeStyle.isDark,
                                    onClick = { viewModel.setDarkMode(false) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("theme_light_button")
                                )
                                QuickLightDarkPill(
                                    title = "وضع ليلي",
                                    icon = Icons.Default.DarkMode,
                                    selected = settings.themeStyle.isDark,
                                    onClick = { viewModel.setDarkMode(true) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("theme_dark_button")
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                QuickLightDarkPill(
                                    title = "وضع نهاري",
                                    icon = Icons.Default.LightMode,
                                    selected = !settings.themeStyle.isDark,
                                    onClick = { viewModel.setDarkMode(false) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("theme_light_button")
                                )
                                QuickLightDarkPill(
                                    title = "وضع ليلي",
                                    icon = Icons.Default.DarkMode,
                                    selected = settings.themeStyle.isDark,
                                    onClick = { viewModel.setDarkMode(true) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("theme_dark_button")
                                )
                            }
                        }

                        // 6 Curated Color Themes Grid (1 or 2 columns depending on width & fontScale)
                        val columns = if (isCramped) 1 else 2
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            AppThemeStyle.entries.chunked(columns).forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowItems.forEach { style ->
                                        val spec = resolveThemePaletteSpec(style)
                                        ThemePaletteCard(
                                            spec = spec,
                                            selected = settings.themeStyle == style,
                                            onClick = { viewModel.setThemeStyle(style) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("theme_option_${style.id}")
                                        )
                                    }
                                    if (rowItems.size < columns) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }

                // Quran Display Defaults
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "إعدادات القرآن الكريم",
                            style = MaterialTheme.typography.titleLarge
                        )

                        if (stackHorizontalToggles) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                QuranReadMode.entries.forEach { mode ->
                                    QuranModeOptionPill(
                                        mode = mode,
                                        selected = settings.quranReadMode == mode,
                                        onClick = { viewModel.setQuranReadMode(mode) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                QuranReadMode.entries.forEach { mode ->
                                    QuranModeOptionPill(
                                        mode = mode,
                                        selected = settings.quranReadMode == mode,
                                        onClick = { viewModel.setQuranReadMode(mode) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "حجم خط المصحف",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${settings.quranFontSizeSp.toInt().toArabicDigits()} نقطة",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable { viewModel.setQuranFontSize((settings.quranFontSizeSp - 2f).coerceAtLeast(16f)) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(imageVector = Icons.Default.Remove, contentDescription = "تصغير")
                                }
                            }
                            Slider(
                                value = settings.quranFontSizeSp,
                                onValueChange = { viewModel.setQuranFontSize(it) },
                                valueRange = 16f..34f,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable { viewModel.setQuranFontSize((settings.quranFontSizeSp + 2f).coerceAtMost(34f)) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(imageVector = Icons.Default.Add, contentDescription = "تكبير")
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "وزن خط المصحف",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = settings.quranFontWeight.labelAr,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        QuranFontWeightSelector(
                            selectedWeight = settings.quranFontWeight,
                            onSelectWeight = { viewModel.setQuranFontWeight(it) },
                            testTagPrefix = "settings_quran_font_weight"
                        )

                        val isExactMushafActive =
                            settings.quranReadMode == QuranReadMode.MUSHAF &&
                                abs(settings.quranFontSizeSp - EXACT_MUSHAF_FONT_SIZE_SP) < 0.5f

                        Surface(
                            shape = CircleShape,
                            color = if (isExactMushafActive) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(CircleShape)
                                .clickable { viewModel.resetExactMushafLayout() }
                                .testTag("settings_reset_exact_mushaf_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MenuBook,
                                    contentDescription = "استعادة شكل المصحف بالضبط",
                                    tint = if (isExactMushafActive) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onPrimary
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isExactMushafActive) {
                                        "وضع المصحف الأصلي مفعّل (١٥ سطراً)"
                                    } else {
                                        "إرجاع لشكل المصحف بالضبط (١٥ سطراً)"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isExactMushafActive) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onPrimary
                                    },
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                // Mushaf Offline Fonts Card
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                Icon(
                                    imageVector = if (mushafFontState.isComplete) {
                                        Icons.Default.CheckCircle
                                    } else {
                                        Icons.Default.MenuBook
                                    },
                                    contentDescription = "خط مصحف المدينة",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "خط مصحف المدينة",
                                    style = MaterialTheme.typography.titleLarge
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = if (mushafFontState.isComplete) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                }
                            ) {
                                Text(
                                    text = if (mushafFontState.isComplete) {
                                        "مكتمل"
                                    } else {
                                        "${mushafFontState.percent.toArabicDigits()}٪"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (mushafFontState.isComplete) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Text(
                            text = if (mushafFontState.isComplete) {
                                "جميع خطوط مصحف المدينة (٦٠٣ صفحة) محفوظة على هاتفك وتعمل أوفلاين بالكامل."
                            } else {
                                "تم تحميل ${mushafFontState.downloadedCount.toArabicDigits()} من ${mushafFontState.totalCount.toArabicDigits()} صفحة. يمكنك استكمال التحميل في أي وقت لتعمل أوفلاين بخط مجمع الملك فهد."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (!mushafFontState.isComplete) {
                            PillButton(
                                text = if (mushafFontState.isDownloading) {
                                    "متابعة شاشة التحميل (${mushafFontState.percent.toArabicDigits()}٪)"
                                } else if (mushafFontState.downloadedCount > 0) {
                                    "استكمال تحميل خط مصحف المدينة"
                                } else {
                                    "تحميل خط مصحف المدينة"
                                },
                                icon = Icons.Default.MenuBook,
                                onClick = { onNavigate(AppRoutes.FONT_SETUP) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_open_font_setup_button")
                            )
                        }
                    }
                }

                // Adhan Quick Link
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "إعدادات الآذان والمؤذن",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "المؤذن الحالي: ${settings.selectedSheikh.nameAr}",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        PillButton(
                            text = "فتح إعدادات الآذان والشيوخ",
                            icon = Icons.Default.NotificationsActive,
                            onClick = { onNavigate(AppRoutes.ADHAN) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_open_adhan_button")
                        )
                    }
                }

                // Periodic Dhikr Reminders Quick Link
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "تذكير الأذكار الدوري",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "تذكير تلقائي بالصلاة على النبي ﷺ أو الاستغفار أو سلسلة أذكار متتابعة بالمدة التي تختارها",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        PillButton(
                            text = "إعدادات تذكير الأذكار الدوري",
                            icon = Icons.Default.Repeat,
                            onClick = { onNavigate(AppRoutes.DHIKR_REMINDER) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_open_dhikr_reminder_button")
                        )
                    }
                }

                // App Updates Card (Offline-first static version.json check)
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                Icon(
                                    imageVector = Icons.Default.SystemUpdate,
                                    contentDescription = "تحديثات البرنامج",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "تحديثات البرنامج",
                                    style = MaterialTheme.typography.titleLarge
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Text(
                                    text = "الإصدار ${BuildConfig.VERSION_NAME} (بناء ${BuildConfig.VERSION_CODE})",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        val statusText = when (val s = appUpdateState) {
                            is AppUpdateState.Idle -> "يعمل التطبيق أوفلاين بالكامل. اضغط للتحقق عند توفر الإنترنت."
                            is AppUpdateState.Checking -> "جاري التحقق من وجود تحديث جديد..."
                            is AppUpdateState.UpToDate -> "لديك أحدث إصدار متاح (${s.currentVersionName})."
                            is AppUpdateState.Available -> {
                                val verLabel = if (s.info.versionName == s.currentVersionName) {
                                    "${s.info.versionName} (بناء ${s.info.versionCode})"
                                } else {
                                    s.info.versionName
                                }
                                "يتوفر تحديث جديد: الإصدار $verLabel"
                            }
                            is AppUpdateState.Error -> s.messageAr
                        }
                        val statusColor = when (appUpdateState) {
                            is AppUpdateState.Available -> MaterialTheme.colorScheme.primary
                            is AppUpdateState.UpToDate -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = statusColor,
                            modifier = Modifier.testTag("settings_update_status_text")
                        )

                        when (appUpdateState) {
                            is AppUpdateState.Checking -> {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(18.dp),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "جاري الفحص...",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                            is AppUpdateState.Available -> {
                                PillButton(
                                    text = "عرض وتحميل التحديث الجديد",
                                    icon = Icons.Default.SystemUpdate,
                                    onClick = { viewModel.openUpdateDialogIfAvailable() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_open_update_dialog_button")
                                )
                            }
                            else -> {
                                PillButton(
                                    text = "التحقق من التحديثات",
                                    icon = Icons.Default.SystemUpdate,
                                    onClick = { viewModel.checkForAppUpdates(manual = true) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_check_updates_button")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuranModeOptionPill(
    mode: QuranReadMode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = if (mode == QuranReadMode.MUSHAF) Icons.Default.MenuBook else Icons.Default.FormatListNumbered,
                contentDescription = mode.labelAr,
                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = mode.labelAr,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickLightDarkPill(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ThemePaletteCard(
    spec: ThemePaletteSpec,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = spec.style
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
            }
        ),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 3-circle color swatch preview
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .background(spec.previewBg, CircleShape)
                            .border(1.dp, Color.Gray.copy(alpha = 0.4f), CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .background(spec.previewPrimary, CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .background(spec.previewAccent, CircleShape)
                    )
                }

                if (selected) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "مفعل",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = if (style.isDark) "ليلي" else "نهاري",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = style.titleAr,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = style.subtitleAr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
