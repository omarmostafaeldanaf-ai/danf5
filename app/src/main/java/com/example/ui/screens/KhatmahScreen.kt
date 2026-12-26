package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.BookmarkSlot
import com.example.data.model.KhatmahCalculator
import com.example.data.model.QuranBookmark
import com.example.data.model.formatJuzHizbRubSummary
import com.example.data.model.toArabicDigits
import com.example.ui.MainViewModel
import com.example.ui.components.OutlinedPillButton
import com.example.ui.components.PillButton
import com.example.ui.components.floatingNavBottomPadding
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalAlDanafColors
import com.example.ui.theme.UthmanicHafsFontFamily

private val PRESET_KHATMAH_DAYS = listOf(7, 15, 30, 45, 60)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KhatmahScreen(
    viewModel: MainViewModel,
    onOpenQuranPage: (Int) -> Unit,
    onBack: () -> Unit
) {
    val plan by viewModel.khatmahPlan.collectAsStateWithLifecycle()
    val multiBookmarks by viewModel.multiBookmarks.collectAsStateWithLifecycle()
    val isQuranLoaded by viewModel.isQuranLoaded.collectAsStateWithLifecycle()
    val todayKey = remember { viewModel.todayDayKey() }
    val summary = remember(plan, todayKey) {
        KhatmahCalculator.computeDailyTarget(plan, todayKey)
    }
    val wirdSpan = remember(summary.todayFromPage, summary.todayToPage, isQuranLoaded) {
        if (isQuranLoaded) {
            viewModel.resolveWirdAyahSpan(summary.todayFromPage, summary.todayToPage)
        } else {
            null
        }
    }

    var draftDays by remember(plan.targetDays) { mutableIntStateOf(plan.targetDays) }
    var showCancelDialog by remember { mutableStateOf(false) }
    val extendedColors = LocalAlDanafColors.current
    val bottomPadding = floatingNavBottomPadding(108.dp)
    val fontScale = LocalDensity.current.fontScale

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isCramped = maxWidth < 360.dp || fontScale >= 1.35f
        val stackActionRow = maxWidth < 340.dp || fontScale >= 1.45f

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (isCramped) 12.dp else 16.dp)
                .padding(top = 10.dp, bottom = bottomPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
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
                    .testTag("khatmah_back_button")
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
                    text = "مخطط الختمة والعلامات",
                    fontFamily = AmiriFontFamily,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "تنظيم الورد اليومي وحفظ علامات الورد والقراءة والمراجعة",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Active Khatmah Progress Hero Card
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.2.dp, extendedColors.goldAccent.copy(alpha = 0.45f)),
            tonalElevation = 3.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("khatmah_progress_card")
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val ringPrimary = MaterialTheme.colorScheme.primary
                val ringTrack = MaterialTheme.colorScheme.surfaceContainerHigh
                val progressRing: @Composable () -> Unit = {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(90.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeWidth = 9.dp.toPx()
                            drawArc(
                                color = ringTrack,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = ringPrimary,
                                startAngle = -90f,
                                sweepAngle = 360f * summary.progressFraction,
                                useCenter = false,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${summary.progressPercent.toArabicDigits()}٪",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${plan.completedDaysCount.toArabicDigits()} يوم",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                val progressSummaryColumn: @Composable (Modifier) -> Unit = { mod ->
                    Column(
                        modifier = mod,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = when {
                                    summary.isCompleted -> "مبارك إتمام الختمة"
                                    plan.isActive -> "ختمة نشطة • ${summary.targetDays.toArabicDigits()} يوماً"
                                    else -> "خطة مقترحة • ${summary.targetDays.toArabicDigits()} يوماً"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = if (summary.isCompleted) {
                                "أتممت ٦٠٤ صفحات بحمد الله"
                            } else {
                                "ورد اليوم: صفحة ${summary.todayFromPage.toArabicDigits()} ← ${summary.todayToPage.toArabicDigits()}"
                            },
                            fontFamily = AmiriFontFamily,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (!summary.isCompleted && wirdSpan != null) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = extendedColors.goldAccent.copy(alpha = 0.14f),
                                border = BorderStroke(0.8.dp, extendedColors.goldAccent.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("khatmah_wird_ayahs_box")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "آيات الورد: ${wirdSpan.formattedRangeAr()}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "عدد الآيات في ورد اليوم: ${wirdSpan.totalAyahsCount.toArabicDigits()} آية",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        Text(
                            text = "${summary.dailyPagesCount.toArabicDigits()} صفحة يومياً • ${KhatmahCalculator.formatQuartersLabelAr(summary.dailyQuartersCount)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "المتبقي: ${summary.remainingPages.toArabicDigits()} صفحة (${summary.remainingDaysEstimate.toArabicDigits()} يوماً تقريباً)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (stackActionRow) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        progressRing()
                        progressSummaryColumn(Modifier.fillMaxWidth())
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        progressSummaryColumn(Modifier.weight(1f))
                        Spacer(modifier = Modifier.width(10.dp))
                        progressRing()
                    }
                }

                LinearProgressIndicator(
                    progress = { summary.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(CircleShape)
                )

                if (!summary.isCompleted) {
                    if (stackActionRow) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PillButton(
                                text = "قراءة الورد",
                                icon = Icons.Default.AutoStories,
                                onClick = { onOpenQuranPage(summary.todayFromPage) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("khatmah_open_wird_button")
                            )
                            PillButton(
                                text = if (summary.isTodayDone) "تم إنجاز ورد اليوم" else "أتممت ورد اليوم",
                                icon = Icons.Default.CheckCircle,
                                onClick = { viewModel.completeTodayWird() },
                                containerColor = if (summary.isTodayDone) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    extendedColors.goldAccent
                                },
                                contentColor = if (summary.isTodayDone) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    androidx.compose.ui.graphics.Color.White
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("khatmah_complete_wird_button")
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PillButton(
                                text = "قراءة الورد",
                                icon = Icons.Default.AutoStories,
                                onClick = { onOpenQuranPage(summary.todayFromPage) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("khatmah_open_wird_button")
                            )
                            PillButton(
                                text = if (summary.isTodayDone) "تم إنجاز ورد اليوم" else "أتممت ورد اليوم",
                                icon = Icons.Default.CheckCircle,
                                onClick = { viewModel.completeTodayWird() },
                                containerColor = if (summary.isTodayDone) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    extendedColors.goldAccent
                                },
                                contentColor = if (summary.isTodayDone) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    androidx.compose.ui.graphics.Color.White
                                },
                                modifier = Modifier
                                    .weight(1.1f)
                                    .testTag("khatmah_complete_wird_button")
                            )
                        }
                    }
                } else {
                    PillButton(
                        text = "بدء ختمة جديدة مباركة",
                        icon = Icons.Default.Refresh,
                        onClick = { viewModel.startKhatmahPlan(draftDays, 1) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (plan.isActive) {
                    OutlinedButton(
                        onClick = { showCancelDialog = true },
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("khatmah_cancel_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Cancel,
                            contentDescription = "إلغاء الختمة",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "إلغاء الختمة الحالية",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }
                }
            }
        }

        // Duration Configurator Card
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "تحديد مدة الختمة",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (plan.isActive) {
                        TextButton(onClick = { showCancelDialog = true }) {
                            Text(
                                text = "إلغاء الختمة",
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(PRESET_KHATMAH_DAYS) { days ->
                        val selected = draftDays == days
                        Surface(
                            shape = CircleShape,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .clip(CircleShape)
                                .clickable {
                                    draftDays = days
                                    if (plan.isActive) {
                                        viewModel.updateKhatmahTargetDays(days)
                                    }
                                }
                                .testTag("khatmah_preset_$days")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = "${days.toArabicDigits()} يوماً",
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

                val draftPreview = remember(draftDays, plan.currentPage, todayKey) {
                    KhatmahCalculator.computeDailyTarget(
                        plan.copy(targetDays = draftDays),
                        todayKey
                    )
                }
                val draftAyahSpan = remember(draftPreview.todayFromPage, draftPreview.todayToPage, isQuranLoaded) {
                    if (isQuranLoaded) {
                        viewModel.resolveWirdAyahSpan(draftPreview.todayFromPage, draftPreview.todayToPage)
                    } else {
                        null
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "المدة المختارة: ${draftDays.toArabicDigits()} يوماً",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${draftPreview.dailyPagesCount.toArabicDigits()} ص • ${KhatmahCalculator.formatQuartersLabelAr(draftPreview.dailyQuartersCount)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (draftAyahSpan != null) {
                    Text(
                        text = "الورد المتوقع: ${draftAyahSpan.formattedRangeAr()} (${draftAyahSpan.totalAyahsCount.toArabicDigits()} آية)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Slider(
                    value = draftDays.toFloat(),
                    onValueChange = { draftDays = it.toInt().coerceIn(5, 120) },
                    onValueChangeFinished = {
                        if (plan.isActive) {
                            viewModel.updateKhatmahTargetDays(draftDays)
                        }
                    },
                    valueRange = 5f..120f
                )

                if (!plan.isActive) {
                    PillButton(
                        text = "تفعيل خطة الختمة (${draftDays.toArabicDigits()} يوماً)",
                        icon = Icons.Default.CheckCircle,
                        onClick = { viewModel.startKhatmahPlan(draftDays, 1) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("khatmah_activate_button")
                    )
                }
            }
        }

        // Multi-Bookmarks Section (Wird, Reading, Memorization)
        Text(
            text = "العلامات المتعددة في المصحف",
            fontFamily = AmiriFontFamily,
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        BookmarkSlotCard(
            slot = BookmarkSlot.WIRD,
            bookmark = multiBookmarks.wird,
            icon = Icons.Default.AutoStories,
            onOpenPage = onOpenQuranPage,
            onClear = { viewModel.clearBookmarkSlot(BookmarkSlot.WIRD) }
        )

        BookmarkSlotCard(
            slot = BookmarkSlot.READING,
            bookmark = multiBookmarks.reading,
            icon = Icons.Default.Bookmark,
            onOpenPage = onOpenQuranPage,
            onClear = null
        )

        BookmarkSlotCard(
            slot = BookmarkSlot.MEMORIZATION,
            bookmark = multiBookmarks.memorization,
            icon = Icons.Default.School,
            onOpenPage = onOpenQuranPage,
            onClear = { viewModel.clearBookmarkSlot(BookmarkSlot.MEMORIZATION) }
        )
            }
        }
    }

    if (showCancelDialog) {
        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            title = {
                Text("إلغاء خطة الختمة", fontFamily = AmiriFontFamily, fontWeight = FontWeight.Bold)
            },
            text = {
                Text("هل تريد إلغاء الختمة الحالية وحذف تقدم الورد اليومي وعلامة الورد؟ يمكنك بدء ختمة جديدة في أي وقت.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.cancelKhatmahPlan()
                        showCancelDialog = false
                    },
                    modifier = Modifier.testTag("khatmah_confirm_cancel_button")
                ) {
                    Text("نعم، إلغاء الختمة", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelDialog = false }) {
                    Text("تراجع")
                }
            }
        )
    }
}

@Composable
private fun BookmarkSlotCard(
    slot: BookmarkSlot,
    bookmark: QuranBookmark?,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onOpenPage: (Int) -> Unit,
    onClear: (() -> Unit)?
) {
    val extendedColors = LocalAlDanafColors.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.24f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bookmark_slot_card_${slot.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = slot.labelAr,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = slot.labelAr,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (bookmark != null) {
                                "${bookmark.surahName} • آية ${bookmark.ayahNumberInSurah.toArabicDigits()} • ص ${bookmark.page.toArabicDigits()}"
                            } else {
                                slot.descriptionAr
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (bookmark != null) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }

                if (bookmark != null && onClear != null) {
                    IconButton(onClick = onClear) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "إزالة العلامة",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (bookmark != null) {
                if (bookmark.snippet.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = extendedColors.mushafPaper,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = bookmark.snippet,
                                fontFamily = UthmanicHafsFontFamily,
                                fontSize = 19.sp,
                                lineHeight = 34.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = formatJuzHizbRubSummary(bookmark.juz, bookmark.hizbQuarter),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                OutlinedPillButton(
                    text = "الانتقال إلى ${slot.shortLabelAr}",
                    icon = Icons.Default.MenuBook,
                    onClick = { onOpenPage(bookmark.page) },
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Text(
                    text = "اضغط على أي آية داخل المصحف واختر «وضع علامة» لحفظها في خانة ${slot.labelAr}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
