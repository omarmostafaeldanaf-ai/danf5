package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AdhkarCatalog
import com.example.data.model.AdhkarCategory
import com.example.data.model.DhikrItem
import com.example.data.model.DhikrReminderEngine
import com.example.data.model.TASBEEH_PHRASES
import com.example.data.model.toArabicDigits
import com.example.ui.MainViewModel
import com.example.ui.components.OutlinedPillButton
import com.example.ui.components.PillButton
import com.example.ui.components.RealisticMovingBeadsSabha
import com.example.ui.components.SabhaMaterialStyle
import com.example.ui.components.floatingNavBottomPadding
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.HadithFontFamily
import com.example.ui.theme.LocalAlDanafColors
import com.example.ui.theme.UthmanicHafsFontFamily

private fun isQuranicDhikr(dhikr: DhikrItem): Boolean {
    val t = dhikr.titleAr
    val s = dhikr.sourceAr
    return t.contains("آية الكرسي") ||
        t.contains("سورة ") ||
        t.contains("الإخلاص") ||
        t.contains("الفلق") ||
        t.contains("الناس") ||
        s.contains("القرآن الكريم") ||
        s.contains("سورة ")
}

@Composable
fun AdhkarScreen(
    viewModel: MainViewModel,
    initialCategory: AdhkarCategory = AdhkarCategory.MORNING,
    onOpenDhikrReminder: () -> Unit = {}
) {
    val adhkarProgress by viewModel.adhkarProgress.collectAsStateWithLifecycle()
    val tasbeehState by viewModel.tasbeehState.collectAsStateWithLifecycle()
    val dhikrReminderConfig by viewModel.dhikrReminderConfig.collectAsStateWithLifecycle()

    var activeSection by remember { mutableIntStateOf(0) } // 0 = الأذكار, 1 = المسبحة
    var selectedCategory by remember(initialCategory) { mutableStateOf(initialCategory) }
    var searchQuery by remember { mutableStateOf("") }
    var textSizeSp by remember { mutableFloatStateOf(21f) }
    val fontScale = LocalDensity.current.fontScale

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val stackTabs = maxWidth < 330.dp || fontScale >= 1.55f

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
            ) {
        // Header + Font size controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "الأذكار والتسابيح",
                    fontFamily = AmiriFontFamily,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "حصن المسلم اليومي ومسبحة الذكر",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (activeSection == 0) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { textSizeSp = (textSizeSp - 2f).coerceAtLeast(16f) }
                            .testTag("adhkar_font_decrease")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Remove,
                                contentDescription = "تصغير خط الأذكار",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { textSizeSp = (textSizeSp + 2f).coerceAtMost(32f) }
                            .testTag("adhkar_font_increase")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "تكبير خط الأذكار",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Top Segmented Pill Switch (الأذكار / المسبحة الإلكترونية)
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            val sectionTabPill: @Composable (Int, String, Modifier) -> Unit = { idx, label, mod ->
                val selected = activeSection == idx
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                    modifier = mod
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .clickable { activeSection = idx }
                        .testTag(if (idx == 0) "adhkar_tab_categories" else "adhkar_tab_tasbeeh")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = if (idx == 0) Icons.Default.MenuBook else Icons.Default.TouchApp,
                            contentDescription = label,
                            tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (stackTabs) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("الأذكار اليومية", "المسبحة الإلكترونية").forEachIndexed { idx, label ->
                        sectionTabPill(idx, label, Modifier.fillMaxWidth())
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("الأذكار اليومية", "المسبحة الإلكترونية").forEachIndexed { idx, label ->
                        sectionTabPill(idx, label, Modifier.weight(1f))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Quick-access card for Customizable Periodic Dhikr Reminders
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = if (dhikrReminderConfig.isEnabled) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.surface
            },
            border = BorderStroke(
                1.dp,
                if (dhikrReminderConfig.isEnabled) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                } else {
                    LocalAlDanafColors.current.goldAccent.copy(alpha = 0.35f)
                }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(20.dp))
                .clickable(onClick = onOpenDhikrReminder)
                .testTag("adhkar_open_dhikr_reminder_button")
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
                        contentDescription = "تذكير الأذكار الدوري",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (dhikrReminderConfig.isEnabled) {
                                "التذكير الدوري مفعّل (${DhikrReminderEngine.formatIntervalAr(dhikrReminderConfig.safeIntervalMinutes)})"
                            } else {
                                "تذكير الأذكار الدوري"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (dhikrReminderConfig.isEnabled) {
                                "${dhikrReminderConfig.mode.labelAr} • القادم: ${dhikrReminderConfig.currentDueStepAndPhrase().second.shortTitleAr}"
                            } else {
                                "اضبط تذكيراً كل ربع ساعة أو مدة مخصصة بذكر ثابت أو متتابع"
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
                    text = "إعداد ←",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (activeSection == 0) {
            AdhkarCategoriesAndListContent(
                viewModel = viewModel,
                selectedCategory = selectedCategory,
                onSelectCategory = {
                    selectedCategory = it
                    searchQuery = ""
                },
                searchQuery = searchQuery,
                onSearchChange = { searchQuery = it },
                adhkarProgress = adhkarProgress,
                textSizeSp = textSizeSp
            )
        } else {
            DigitalTasbeehContent(
                phraseId = tasbeehState.first,
                currentCount = tasbeehState.second,
                totalToday = tasbeehState.third,
                onSelectPhrase = { viewModel.selectTasbeehPhrase(it) },
                onTapTasbeeh = { viewModel.incrementTasbeeh() },
                onResetCurrent = { viewModel.resetCurrentTasbeeh() }
            )
        }
            }
        }
    }
}

@Composable
private fun AdhkarCategoriesAndListContent(
    viewModel: MainViewModel,
    selectedCategory: AdhkarCategory,
    onSelectCategory: (AdhkarCategory) -> Unit,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    adhkarProgress: Map<String, Int>,
    textSizeSp: Float
) {
    val haptic = LocalHapticFeedback.current
    val itemsToShow = remember(selectedCategory, searchQuery) {
        if (searchQuery.isNotBlank()) {
            AdhkarCatalog.search(searchQuery)
        } else {
            AdhkarCatalog.byCategory(selectedCategory)
        }
    }

    val categoryItems = remember(selectedCategory) { AdhkarCatalog.byCategory(selectedCategory) }
    val completedCount = categoryItems.count { (adhkarProgress[it.id] ?: 0) >= it.targetCount }
    val progressFraction = if (categoryItems.isEmpty()) 0f else completedCount.toFloat() / categoryItems.size.toFloat()

    val bottomPadding = floatingNavBottomPadding(108.dp)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("ابحث في الأذكار والأدعية...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Default.Close, contentDescription = "مسح البحث")
                        }
                    }
                },
                singleLine = true,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("adhkar_search_input")
            )
        }

        // Category pills carousel
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(AdhkarCategory.entries) { cat ->
                    val selected = searchQuery.isBlank() && selectedCategory == cat
                    val catList = AdhkarCatalog.byCategory(cat)
                    val catDone = catList.count { (adhkarProgress[it.id] ?: 0) >= it.targetCount }
                    val allDone = catList.isNotEmpty() && catDone == catList.size

                    Surface(
                        shape = CircleShape,
                        color = when {
                            selected -> MaterialTheme.colorScheme.primary
                            allDone -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                            else -> MaterialTheme.colorScheme.surface
                        },
                        border = if (selected) null else BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(CircleShape)
                            .clickable { onSelectCategory(cat) }
                            .testTag("adhkar_cat_${cat.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = categoryIcon(cat),
                                contentDescription = cat.titleAr,
                                tint = when {
                                    selected -> MaterialTheme.colorScheme.onPrimary
                                    else -> MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = cat.titleAr,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                            if (allDone && !selected) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "مكتمل",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Category Progress Card when browsing a category
        if (searchQuery.isBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, LocalAlDanafColors.current.mushafFrame.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = selectedCategory.titleAr,
                                    fontFamily = AmiriFontFamily,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${selectedCategory.subtitleAr} • أُنجز ${completedCount.toArabicDigits()} من ${categoryItems.size.toArabicDigits()}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        viewModel.resetAdhkarCategory(categoryItems.map { it.id })
                                    }
                                    .testTag("adhkar_reset_category")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = "إعادة ضبط القسم",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "تصفير",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        LinearProgressIndicator(
                            progress = { progressFraction },
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                        )
                    }
                }
            }
        }

        if (itemsToShow.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "لم يتم العثور على ذكر مطابق للبحث",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(itemsToShow, key = { it.id }) { dhikr ->
                val doneCount = adhkarProgress[dhikr.id] ?: 0
                DhikrInteractiveCard(
                    dhikr = dhikr,
                    doneCount = doneCount,
                    textSizeSp = textSizeSp,
                    onTapCount = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.incrementDhikr(dhikr.id, dhikr.targetCount)
                    },
                    onReset = { viewModel.resetDhikr(dhikr.id) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DhikrInteractiveCard(
    dhikr: DhikrItem,
    doneCount: Int,
    textSizeSp: Float,
    onTapCount: () -> Unit,
    onReset: () -> Unit
) {
    val completed = doneCount >= dhikr.targetCount
    val remaining = (dhikr.targetCount - doneCount).coerceAtLeast(0)
    val colors = LocalAlDanafColors.current

    val cardBg by animateColorAsState(
        targetValue = if (completed) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        label = "dhikrCardBg"
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cardBg,
        border = BorderStroke(
            width = if (completed) 1.5.dp else 1.dp,
            color = if (completed) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
            } else {
                colors.mushafFrame.copy(alpha = 0.28f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(enabled = !completed) { onTapCount() }
            .testTag("dhikr_card_${dhikr.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = dhikr.titleAr,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (doneCount > 0) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .clickable { onReset() }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "إعادة العدد",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = if (completed) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            colors.goldAccent.copy(alpha = 0.18f)
                        }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            if (completed) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "مكتمل",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "تم",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Text(
                                    text = "المتبقي ${remaining.toArabicDigits()} / ${dhikr.targetCount.toArabicDigits()}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.mushafPaper,
                border = BorderStroke(1.dp, colors.mushafFrame.copy(alpha = 0.2f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                val dhikrIsQuran = remember(dhikr.id) { isQuranicDhikr(dhikr) }
                Text(
                    text = dhikr.textAr,
                    fontFamily = if (dhikrIsQuran) UthmanicHafsFontFamily else HadithFontFamily,
                    fontSize = (if (dhikrIsQuran) textSizeSp else textSizeSp + 2f).sp,
                    lineHeight = (textSizeSp * if (dhikrIsQuran) 1.78f else 1.82f).sp,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.padding(14.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = dhikr.sourceAr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                if (!completed) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "اضغط للتسبيح",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun DigitalTasbeehContent(
    phraseId: String,
    currentCount: Int,
    totalToday: Int,
    onSelectPhrase: (String) -> Unit,
    onTapTasbeeh: () -> Unit,
    onResetCurrent: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val activePhrase = TASBEEH_PHRASES.firstOrNull { it.id == phraseId } ?: TASBEEH_PHRASES.first()
    val colors = LocalAlDanafColors.current
    var materialStyle by remember { mutableStateOf(SabhaMaterialStyle.EMERALD_JADE) }
    val bottomPadding = floatingNavBottomPadding(108.dp)
    val fontScale = LocalDensity.current.fontScale

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val stackButtons = maxWidth < 340.dp || fontScale >= 1.45f

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = bottomPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(TASBEEH_PHRASES) { phrase ->
                    val selected = phrase.id == activePhrase.id
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        border = if (selected) null else BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .clickable { onSelectPhrase(phrase.id) }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = phrase.textAr,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = colors.mushafPaper,
                border = BorderStroke(1.2.dp, colors.mushafFrame.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = activePhrase.textAr,
                        fontFamily = HadithFontFamily,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "الدورة المقترحة: ${activePhrase.defaultTarget.toArabicDigits()} • الإجمالي اليوم: ${totalToday.toArabicDigits()} تسبيحة",
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            RealisticMovingBeadsSabha(
                currentCount = currentCount,
                targetPerCycle = activePhrase.defaultTarget,
                materialStyle = materialStyle,
                onSelectMaterial = { materialStyle = it },
                onAdvanceBead = onTapTasbeeh
            )

            if (stackButtons) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PillButton(
                        text = "تسبيحة (+١)",
                        icon = Icons.Default.Add,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTapTasbeeh()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedPillButton(
                        text = "تصفير العداد",
                        icon = Icons.Default.Refresh,
                        onClick = onResetCurrent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tasbeeh_reset_button")
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedPillButton(
                        text = "تصفير العداد",
                        icon = Icons.Default.Refresh,
                        onClick = onResetCurrent,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tasbeeh_reset_button")
                    )
                    PillButton(
                        text = "تسبيحة (+١)",
                        icon = Icons.Default.Add,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTapTasbeeh()
                        },
                        modifier = Modifier.weight(1.2f)
                    )
                }
            }
        }
    }
}

private fun categoryIcon(category: AdhkarCategory): ImageVector = when (category) {
    AdhkarCategory.MORNING -> Icons.Default.WbSunny
    AdhkarCategory.EVENING -> Icons.Default.NightsStay
    AdhkarCategory.SLEEP -> Icons.Default.Bedtime
    AdhkarCategory.WAKE_UP -> Icons.Default.WbTwilight
    AdhkarCategory.AFTER_PRAYER -> Icons.Default.AutoAwesome
    AdhkarCategory.MOSQUE_HOME -> Icons.Default.Mosque
    AdhkarCategory.COMPREHENSIVE_DUA -> Icons.Default.MenuBook
    AdhkarCategory.TRAVEL_RELIEF -> Icons.Default.Explore
}
