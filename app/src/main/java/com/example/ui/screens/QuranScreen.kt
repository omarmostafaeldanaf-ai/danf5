package com.example.ui.screens

import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.QcfMushafPageData
import com.example.data.local.QcfSurahHeader
import com.example.data.local.QcfWord
import com.example.data.model.AppSettings
import com.example.data.model.Ayah
import com.example.data.model.BookmarkSlot
import com.example.data.model.EXACT_MUSHAF_FONT_SIZE_SP
import com.example.data.model.KhatmahCalculator
import com.example.data.model.KhatmahWirdAyahSpan
import com.example.data.model.MushafPage
import com.example.data.model.QuranBookmark
import com.example.data.model.QuranFontWeight
import com.example.data.model.QuranReadMode
import com.example.data.model.ShareCardPayload
import com.example.data.model.formatHizbAndRub
import com.example.data.model.formatJuzOrdinalAr
import com.example.data.model.formatSurahHeaderCornerName
import com.example.data.model.surahCalligraphyGlyphs
import com.example.data.model.toArabicDigits
import com.example.ui.MainViewModel
import com.example.ui.components.AyahDetailSheetContent
import com.example.ui.components.BookPageCurlView
import com.example.ui.components.PillButton
import com.example.ui.components.QcfGlyphBitmapCache
import com.example.ui.components.QuranFontWeightSelector
import com.example.ui.components.QuranRecitationMiniBar
import com.example.ui.components.ReciterPickerBottomSheet
import com.example.ui.components.ShareCardPreviewSheetContent
import com.example.ui.components.SoftwareQcfBasmalahImage
import com.example.ui.components.SoftwareQcfGlyphImage
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.LocalAlDanafColors
import com.example.ui.theme.SurahNamesFontFamily
import com.example.ui.theme.UthmanicHafsFontFamily
import kotlinx.coroutines.delay
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranScreen(
    viewModel: MainViewModel,
    settings: AppSettings,
    isQuranLoaded: Boolean,
    initialPage: Int,
    onBackHome: () -> Unit
) {
    BackHandler { onBackHome() }

    var currentPageNumber by rememberSaveable { mutableIntStateOf(initialPage.coerceIn(1, 604)) }
    var lastAppliedInitialPage by rememberSaveable { mutableIntStateOf(initialPage.coerceIn(1, 604)) }
    var isTopBarVisible by rememberSaveable { mutableStateOf(true) }

    LaunchedEffect(initialPage) {
        val clamped = initialPage.coerceIn(1, 604)
        if (clamped != lastAppliedInitialPage) {
            lastAppliedInitialPage = clamped
            currentPageNumber = clamped
        }
    }

    var showSettingsSheet by remember { mutableStateOf(false) }
    var showSearchSheet by remember { mutableStateOf(false) }
    var showReciterPickerSheet by remember { mutableStateOf(false) }
    var selectedAyahForDetail by remember { mutableStateOf<Ayah?>(null) }
    var sharePayload by remember { mutableStateOf<ShareCardPayload.AyahCard?>(null) }
    var bookmarkNotice by remember { mutableStateOf<String?>(null) }

    val selectedTafsirBook by viewModel.selectedTafsirBook.collectAsStateWithLifecycle()
    val ayahTafsirUiState by viewModel.ayahTafsirUiState.collectAsStateWithLifecycle()
    val selectedAyahReciter by viewModel.selectedAyahReciter.collectAsStateWithLifecycle()
    val ayahAudioUiState by viewModel.ayahAudioUiState.collectAsStateWithLifecycle()
    val recitationPlayerState by viewModel.recitationPlayerState.collectAsStateWithLifecycle()
    val downloadStatuses by viewModel.downloadStatuses.collectAsStateWithLifecycle()
    val multiBookmarks by viewModel.multiBookmarks.collectAsStateWithLifecycle()
    val khatmahPlan by viewModel.khatmahPlan.collectAsStateWithLifecycle()
    val mushafFontState by viewModel.mushafFontDownloadState.collectAsStateWithLifecycle()
    val todayKey = remember { viewModel.todayDayKey() }
    val activeWirdSpan = remember(khatmahPlan, isQuranLoaded, todayKey) {
        if (khatmahPlan.isActive && !khatmahPlan.isCompleted && isQuranLoaded) {
            val daily = KhatmahCalculator.computeDailyTarget(khatmahPlan, todayKey)
            viewModel.resolveWirdAyahSpan(daily.todayFromPage, daily.todayToPage)
        } else {
            null
        }
    }
    val activePlayingAyahKey: Pair<Int, Int>? = remember(
        recitationPlayerState.isActive,
        recitationPlayerState.surahId,
        recitationPlayerState.currentAyahNumber
    ) {
        if (recitationPlayerState.isActive && recitationPlayerState.currentAyahNumber > 0) {
            recitationPlayerState.surahId to recitationPlayerState.currentAyahNumber
        } else {
            null
        }
    }

    LaunchedEffect(
        recitationPlayerState.isActive,
        recitationPlayerState.currentPageNumber,
        recitationPlayerState.isPlaying
    ) {
        if (recitationPlayerState.isActive && recitationPlayerState.isPlaying) {
            val targetPage = recitationPlayerState.currentPageNumber.coerceIn(1, 604)
            if (targetPage != currentPageNumber) {
                currentPageNumber = targetPage
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.stopSingleAyahAudio()
        }
    }

    LaunchedEffect(bookmarkNotice) {
        if (bookmarkNotice != null) {
            delay(2200L)
            bookmarkNotice = null
        }
    }

    LaunchedEffect(currentPageNumber, isQuranLoaded) {
        if (isQuranLoaded) {
            viewModel.prefetchMushafPages(currentPageNumber)
        }
    }

    val currentPageData = remember(currentPageNumber, isQuranLoaded) {
        if (isQuranLoaded) viewModel.getPage(currentPageNumber) else null
    }

    val extendedColors = LocalAlDanafColors.current
    val screenBackground = if (isQuranLoaded) {
        extendedColors.mushafPaper
    } else {
        MaterialTheme.colorScheme.background
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(screenBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            AnimatedVisibility(
                visible = isTopBarVisible,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column {
                    QuranMinimalTopBar(
                        currentPage = currentPageNumber,
                        pageData = currentPageData,
                        isRecitationActive = recitationPlayerState.isActive && recitationPlayerState.isPlaying,
                        onBackHome = onBackHome,
                        onToggleListen = {
                            if (recitationPlayerState.isActive) {
                                viewModel.toggleQuranRecitationPlayPause()
                            } else {
                                val firstAyah = currentPageData?.ayahs?.firstOrNull()
                                if (firstAyah != null) {
                                    viewModel.startQuranRecitation(
                                        surahId = firstAyah.surahId,
                                        startAyahNumber = firstAyah.numberInSurah
                                    )
                                }
                            }
                        },
                        onOpenSearch = { showSearchSheet = true },
                        onOpenSettings = { showSettingsSheet = true },
                        onHideTopBar = { isTopBarVisible = false }
                    )
                    if (activeWirdSpan != null &&
                        currentPageNumber in activeWirdSpan.fromPage..activeWirdSpan.toPage
                    ) {
                        val qhBanner = extendedColors.quranHighlights
                        Surface(
                            shape = CircleShape,
                            color = qhBanner.wirdEdgeBg,
                            border = BorderStroke(0.8.dp, qhBanner.wirdEdgeAccent.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 2.dp)
                                .testTag("quran_active_wird_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "ورد اليوم: ${activeWirdSpan.formattedRangeAr()}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = qhBanner.wirdEdgeAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable {
                                            viewModel.completeTodayWird()
                                            bookmarkNotice = "تقبل الله، تم تسجيل إتمام ورد اليوم"
                                        }
                                        .testTag("quran_complete_wird_pill")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "إتمام الورد",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "أتممت الورد",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (!isQuranLoaded) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "جاري تجهيز المصحف الشريف...",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    val isLandscape = maxWidth > maxHeight && maxWidth >= 500.dp
                    val innerHorizontalPadDp = if (isLandscape) 10f else 12f
                    val availableInnerWidthDp =
                        (maxWidth.value - innerHorizontalPadDp * 2f)
                            .coerceAtLeast(240f)
                    val landscapeScale = if (isLandscape) {
                        (availableInnerWidthDp / 360f).coerceIn(1.35f, 2.35f)
                    } else {
                        1f
                    }
                    val effectiveMushafFontSizeSp = if (isLandscape) {
                        (settings.quranFontSizeSp * landscapeScale).coerceAtMost(56f)
                    } else {
                        settings.quranFontSizeSp
                    }
                    val effectiveAyatFontSizeSp = if (isLandscape) {
                        (settings.quranFontSizeSp * (maxWidth.value / 430f).coerceIn(1.3f, 1.85f))
                            .coerceAtMost(46f)
                    } else {
                        settings.quranFontSizeSp
                    }

                    BookPageCurlView(
                        currentPage = currentPageNumber,
                        pageCount = 604,
                        paperColor = extendedColors.mushafPaper,
                        frameAccentColor = extendedColors.mushafFrame,
                        onPageChanged = { newPage -> currentPageNumber = newPage },
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("quran_pager")
                    ) { pageNum ->
                        val page = remember(pageNum) { viewModel.getPage(pageNum) }
                        val cachedQcf = remember(pageNum, mushafFontState.isComplete) {
                            viewModel.getCachedQcfMushafPage(pageNum)
                        }
                        val qcfLoadState by produceState<QcfPageLoadState>(
                            initialValue = cachedQcf?.let { QcfPageLoadState.Ready(it) }
                                ?: QcfPageLoadState.Loading,
                            key1 = pageNum,
                            key2 = mushafFontState.isComplete
                        ) {
                            val loaded = cachedQcf ?: viewModel.loadQcfMushafPage(pageNum)
                            value = if (loaded != null) {
                                QcfPageLoadState.Ready(loaded)
                            } else {
                                QcfPageLoadState.Fallback
                            }
                        }

                        if (page != null) {
                            val basmalahQcfFont = remember { viewModel.getBasmalahQcfFont() }
                            val basmalahQcfTypeface = remember { viewModel.getBasmalahQcfTypeface() }
                            if (settings.quranReadMode == QuranReadMode.MUSHAF) {
                                MushafPageView(
                                    page = page,
                                    qcfLoadState = qcfLoadState,
                                    basmalahQcfFont = basmalahQcfFont,
                                    baseFontSizeSp = settings.quranFontSizeSp,
                                    effectiveFontSizeSp = effectiveMushafFontSizeSp,
                                    isLandscape = isLandscape,
                                    isTopBarVisible = isTopBarVisible,
                                    bookmark = settings.bookmark,
                                    activeWirdSpan = activeWirdSpan,
                                    activePlayingAyahKey = activePlayingAyahKey,
                                    surahResolver = { sId -> viewModel.getSurah(sId)?.name ?: page.primarySurahName },
                                    onAyahTapped = { ayah ->
                                        selectedAyahForDetail = ayah
                                        viewModel.loadAyahTafsir(ayah)
                                    },
                                    onWordTapped = { surahId, ayahNum ->
                                        val tapped = viewModel.resolveAyah(surahId, ayahNum)
                                        if (tapped != null) {
                                            selectedAyahForDetail = tapped
                                            viewModel.loadAyahTafsir(tapped)
                                        }
                                    },
                                    basmalahQcfTypeface = basmalahQcfTypeface,
                                    quranFontWeight = settings.quranFontWeight
                                )
                            } else {
                                AyatListPageView(
                                    page = page,
                                    qcfLoadState = qcfLoadState,
                                    basmalahQcfFont = basmalahQcfFont,
                                    fontSizeSp = effectiveAyatFontSizeSp,
                                    isLandscape = isLandscape,
                                    isTopBarVisible = isTopBarVisible,
                                    bookmark = settings.bookmark,
                                    activeWirdSpan = activeWirdSpan,
                                    activePlayingAyahKey = activePlayingAyahKey,
                                    onOpenAyahDetail = { ayah ->
                                        selectedAyahForDetail = ayah
                                        viewModel.loadAyahTafsir(ayah)
                                    },
                                    onBookmarkAyah = { ayah ->
                                        viewModel.markAyahAsBookmark(ayah)
                                        bookmarkNotice = "تم حفظ العلامة عند ${ayah.surahName} - آية ${ayah.numberInSurah.toArabicDigits()}"
                                    },
                                    basmalahQcfTypeface = basmalahQcfTypeface,
                                    quranFontWeight = settings.quranFontWeight
                                )
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = !isTopBarVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 2.dp)
        ) {
            Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { isTopBarVisible = true }
                    .testTag("quran_show_topbar_button")
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.86f),
                    border = BorderStroke(0.8.dp, extendedColors.mushafFrame.copy(alpha = 0.45f)),
                    shadowElevation = 2.dp
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Menu,
                            contentDescription = "فتح القائمة العلوية",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            tint = extendedColors.mushafFrame,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }

        if (recitationPlayerState.isActive) {
            QuranRecitationMiniBar(
                state = recitationPlayerState,
                onTogglePlayPause = { viewModel.toggleQuranRecitationPlayPause() },
                onNextAyah = { viewModel.skipToNextRecitedAyah() },
                onPrevAyah = { viewModel.skipToPrevRecitedAyah() },
                onStop = { viewModel.stopQuranRecitation() },
                onOpenReciterPicker = { showReciterPickerSheet = true },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            )
        }

        if (bookmarkNotice != null) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(
                        start = 20.dp,
                        end = 20.dp,
                        bottom = if (recitationPlayerState.isActive) 128.dp else 18.dp
                    )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bookmark,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = bookmarkNotice.orEmpty(),
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }

    if (showSettingsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSettingsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            QuranSettingsSheetContent(
                settings = settings,
                onSelectMode = { mode -> viewModel.setQuranReadMode(mode) },
                onFontSizeChange = { size -> viewModel.setQuranFontSize(size) },
                onFontWeightChange = { weight -> viewModel.setQuranFontWeight(weight) },
                onResetExactMushaf = { viewModel.resetExactMushafLayout() },
                onClose = { showSettingsSheet = false }
            )
        }
    }

    if (showSearchSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSearchSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            QuranSearchAndIndexSheetContent(
                viewModel = viewModel,
                onNavigateToPage = { targetPage, _ ->
                    showSearchSheet = false
                    currentPageNumber = targetPage.coerceIn(1, 604)
                }
            )
        }
    }

    val activeDetailAyah = selectedAyahForDetail
    if (activeDetailAyah != null) {
        ModalBottomSheet(
            onDismissRequest = {
                viewModel.stopSingleAyahAudio()
                selectedAyahForDetail = null
            },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            val isBookmarked =
                settings.bookmark.surahId == activeDetailAyah.surahId &&
                    settings.bookmark.ayahNumberInSurah == activeDetailAyah.numberInSurah

            AyahDetailSheetContent(
                ayah = activeDetailAyah,
                isBookmarked = isBookmarked,
                multiBookmarks = multiBookmarks,
                selectedTafsirBook = selectedTafsirBook,
                tafsirUiState = ayahTafsirUiState,
                selectedReciter = selectedAyahReciter,
                audioUiState = ayahAudioUiState,
                onSelectTafsirBook = { book -> viewModel.loadAyahTafsir(activeDetailAyah, book) },
                onRetryTafsir = { viewModel.loadAyahTafsir(activeDetailAyah, selectedTafsirBook) },
                onSelectReciter = { reciter -> viewModel.selectAyahReciter(reciter, activeDetailAyah) },
                onToggleAudio = { viewModel.toggleSingleAyahAudio(activeDetailAyah) },
                onBookmarkAyah = {
                    viewModel.markAyahAsBookmark(activeDetailAyah)
                    bookmarkNotice = "تم حفظ العلامة عند ${activeDetailAyah.surahName} - آية ${activeDetailAyah.numberInSurah.toArabicDigits()}"
                },
                onBookmarkSlot = { slot ->
                    viewModel.markAyahForSlot(activeDetailAyah, slot)
                    bookmarkNotice = "تم حفظ ${slot.labelAr} عند ${activeDetailAyah.surahName} - آية ${activeDetailAyah.numberInSurah.toArabicDigits()}"
                },
                onShareAsCard = {
                    val tafsir = ayahTafsirUiState.result
                    sharePayload = ShareCardPayload.AyahCard(
                        surahName = activeDetailAyah.surahName,
                        ayahNumber = activeDetailAyah.numberInSurah,
                        ayahText = activeDetailAyah.text,
                        juz = activeDetailAyah.juz,
                        page = activeDetailAyah.page,
                        tafsirBookName = tafsir?.book?.titleAr,
                        tafsirText = tafsir?.text
                    )
                },
                onCopiedFeedback = {
                    bookmarkNotice = "تم نسخ الآية والتفسير"
                },
                onClose = {
                    viewModel.stopSingleAyahAudio()
                    selectedAyahForDetail = null
                }
            )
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
                onShared = {
                    sharePayload = null
                    bookmarkNotice = "تم تجهيز بطاقة الآية للمشاركة"
                },
                onClose = { sharePayload = null }
            )
        }
    }

    if (showReciterPickerSheet) {
        ReciterPickerBottomSheet(
            selectedReciterId = recitationPlayerState.reciter.id,
            currentSurahId = recitationPlayerState.surahId,
            downloadStatuses = downloadStatuses,
            keyFor = { recId, sId -> viewModel.offlineRecitationRepo.keyFor(recId, sId) },
            onSelectReciter = { reciter -> viewModel.changeQuranRecitationReciter(reciter) },
            onDismiss = { showReciterPickerSheet = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuranMinimalTopBar(
    currentPage: Int,
    pageData: MushafPage?,
    isRecitationActive: Boolean,
    onBackHome: () -> Unit,
    onToggleListen: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onHideTopBar: () -> Unit
) {
    val juz = pageData?.juz ?: 1
    val hizbQuarter = pageData?.hizbQuarter ?: 1
    val (hizb, rubLabel) = formatHizbAndRub(hizbQuarter)
    val fontScale = LocalDensity.current.fontScale
    val extendedColors = LocalAlDanafColors.current
    val playingAccent = extendedColors.quranHighlights.playingAccent
    val playingOnAccent = if (extendedColors.isDark) extendedColors.mushafPaper else Color.White

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val isCramped = maxWidth < 360.dp || fontScale >= 1.3f
        if (isCramped) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onBackHome)
                            .testTag("quran_back_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "العودة للصفحة الرئيسية",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = if (isRecitationActive) {
                                playingAccent
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onToggleListen)
                                .testTag("quran_listen_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Headphones,
                                    contentDescription = if (isRecitationActive) "إيقاف التلاوة مؤقتاً" else "الاستماع للسورة مع تظليل الآيات",
                                    tint = if (isRecitationActive) {
                                        playingOnAccent
                                    } else {
                                        playingAccent
                                    },
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onOpenSearch)
                                .testTag("quran_search_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "بحث السور والآيات والأجزاء",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onOpenSettings)
                                .testTag("quran_settings_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = "إعدادات المصحف",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onHideTopBar)
                                .testTag("quran_hide_topbar_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowUp,
                                    contentDescription = "إخفاء القائمة العلوية",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .clickable(onClick = onOpenSearch)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${pageData?.primarySurahName ?: ""} • ص ${currentPage.toArabicDigits()}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ج ${juz.toArabicDigits()} • ح ${hizb.toArabicDigits()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onBackHome)
                        .testTag("quran_back_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "العودة للصفحة الرئيسية",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenSearch)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "${pageData?.primarySurahName ?: ""}  •  صفحة ${currentPage.toArabicDigits()}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "الجزء ${juz.toArabicDigits()} • الحزب ${hizb.toArabicDigits()} • $rubLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = if (isRecitationActive) {
                            playingAccent
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onToggleListen)
                            .testTag("quran_listen_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Headphones,
                                contentDescription = if (isRecitationActive) "إيقاف التلاوة مؤقتاً" else "الاستماع للسورة مع تظليل الآيات",
                                tint = if (isRecitationActive) {
                                    playingOnAccent
                                } else {
                                    playingAccent
                                },
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onOpenSearch)
                            .testTag("quran_search_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "بحث السور والآيات والأجزاء",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onOpenSettings)
                            .testTag("quran_settings_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = "إعدادات المصحف",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onHideTopBar)
                            .testTag("quran_hide_topbar_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowUp,
                                contentDescription = "إخفاء القائمة العلوية",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

internal sealed interface QcfPageLoadState {
    data object Loading : QcfPageLoadState
    data class Ready(val data: QcfMushafPageData) : QcfPageLoadState
    data object Fallback : QcfPageLoadState
}

private sealed interface MushafZoomBlock {
    data class SurahHeader(val header: QcfSurahHeader) : MushafZoomBlock
    data object Basmalah : MushafZoomBlock
    data class Words(val tokens: List<QcfWord>) : MushafZoomBlock
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MushafPageView(
    page: MushafPage,
    qcfLoadState: QcfPageLoadState,
    basmalahQcfFont: FontFamily?,
    baseFontSizeSp: Float,
    effectiveFontSizeSp: Float,
    isLandscape: Boolean,
    isTopBarVisible: Boolean,
    bookmark: QuranBookmark,
    activeWirdSpan: KhatmahWirdAyahSpan?,
    activePlayingAyahKey: Pair<Int, Int>? = null,
    surahResolver: (Int) -> String,
    onAyahTapped: (Ayah) -> Unit,
    onWordTapped: (surahId: Int, ayahNumber: Int) -> Unit,
    basmalahQcfTypeface: Typeface? = null,
    quranFontWeight: QuranFontWeight = QuranFontWeight.NORMAL
) {
    val extendedColors = LocalAlDanafColors.current
    val paperColor = extendedColors.mushafPaper
    val frameColor = extendedColors.mushafFrame
    val highlightColor = extendedColors.mushafHighlight
    val primaryColor = MaterialTheme.colorScheme.primary
    val textColor = MaterialTheme.colorScheme.onBackground
    val scrollState = rememberScrollState()

    val isSpecialCenteredPage = page.pageNumber == 1 || page.pageNumber == 2
    val isZoomedContinuousFlow = baseFontSizeSp > EXACT_MUSHAF_FONT_SIZE_SP + 0.5f

    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(paperColor)
    ) {
        val viewportHeight = maxHeight
        val horizontalPad = if (isLandscape) 10.dp else 12.dp
        val availableLineWidthPx = with(density) {
            (maxWidth - horizontalPad * 2).toPx().coerceAtLeast(100f)
        }
        val topPad = when {
            !isTopBarVisible -> 26.dp
            isLandscape -> 8.dp
            else -> 10.dp
        }
        val bottomPad = when {
            !isTopBarVisible -> 20.dp
            isLandscape -> 8.dp
            else -> 10.dp
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = viewportHeight)
                    .padding(
                        start = horizontalPad,
                        end = horizontalPad,
                        top = topPad,
                        bottom = bottomPad
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = if ((!isTopBarVisible || isSpecialCenteredPage) && !isZoomedContinuousFlow) {
                    Arrangement.Center
                } else {
                    Arrangement.Top
                }
            ) {
                // Top inner header matching Wahy style: Juz ordinal on right, Surah name on left
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formatJuzOrdinalAr(page.juz),
                            fontFamily = AmiriFontFamily,
                            fontSize = if (isLandscape) 18.sp else 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = textColor.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = formatSurahHeaderCornerName(page.primarySurahName),
                            fontFamily = AmiriFontFamily,
                            fontSize = if (isLandscape) 18.sp else 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = textColor.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.End
                        )
                    }
                }

                HorizontalDivider(
                    color = frameColor.copy(alpha = 0.22f),
                    thickness = 0.7.dp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                when (qcfLoadState) {
                    is QcfPageLoadState.Ready -> {
                        val qcfPageData = qcfLoadState.data
                        val qcfFont = qcfPageData.fontFamily
                        val qcfTypeface = qcfPageData.androidTypeface
                        if (qcfFont != null) {
                            val headersByLine = remember(qcfPageData) {
                                qcfPageData.surahHeaders.groupBy { it.headerLine }
                            }
                            val basmalahLines = remember(qcfPageData) {
                                qcfPageData.surahHeaders.mapNotNull { it.basmalahLine }.toSet()
                            }
                            val maxLine = if (page.pageNumber == 1 || page.pageNumber == 2) 8 else 15

                            // Exact mode fits all 15 lines cleanly on single rows matching Madinah Mushaf;
                            // Zoomed mode enlarges glyphs freely and flows words side-by-side RTL across screen width.
                            val fittedQcfFontSizeSp = remember(
                                qcfPageData,
                                availableLineWidthPx,
                                effectiveFontSizeSp,
                                baseFontSizeSp,
                                isZoomedContinuousFlow,
                                density.fontScale,
                                density.density,
                                isLandscape,
                                quranFontWeight
                            ) {
                                val probeSp = 20f
                                val probeStyle = TextStyle(fontFamily = qcfFont, fontSize = probeSp.sp)
                                val minGapPx = with(density) { (if (isLandscape) 2.dp else 1.dp).toPx() }
                                val targetUsable = availableLineWidthPx * 0.99f
                                if (qcfTypeface != null) {
                                    val probePx = probeSp * density.fontScale * density.density
                                    if (!isZoomedContinuousFlow) {
                                        var maxRequiredSp = effectiveFontSizeSp.coerceAtLeast(24f)
                                        qcfPageData.lines.values.forEach { words ->
                                            if (words.isNotEmpty()) {
                                                val gapSum = (words.size - 1).coerceAtLeast(0) * minGapPx
                                                val measuredTotal = if (isFatihaBasmalahWords(words)) {
                                                    val basmW = QcfGlyphBitmapCache.measureBasmalahWidthPx(
                                                        typeface = basmalahQcfTypeface ?: qcfTypeface,
                                                        fontSizePx = probePx,
                                                        fontWeight = quranFontWeight
                                                    )
                                                    val restW = QcfGlyphBitmapCache.measureQcfLineWidthPx(
                                                        typeface = qcfTypeface,
                                                        words = words.drop(4).map { it.codeV2 },
                                                        fontSizePx = probePx,
                                                        gapPx = 0f,
                                                        fontWeight = quranFontWeight
                                                    )
                                                    (basmW + restW).coerceAtLeast(1f)
                                                } else {
                                                    QcfGlyphBitmapCache.measureQcfLineWidthPx(
                                                        typeface = qcfTypeface,
                                                        words = words.map { it.codeV2 },
                                                        fontSizePx = probePx,
                                                        gapPx = 0f,
                                                        fontWeight = quranFontWeight
                                                    ).coerceAtLeast(1f)
                                                }
                                                val usableWidth = (targetUsable - gapSum).coerceAtLeast(40f)
                                                val lineMaxSp = probeSp * (usableWidth / measuredTotal)
                                                if (lineMaxSp < maxRequiredSp) {
                                                    maxRequiredSp = lineMaxSp
                                                }
                                            }
                                        }
                                        val targetCap = if (baseFontSizeSp < EXACT_MUSHAF_FONT_SIZE_SP) {
                                            effectiveFontSizeSp
                                        } else {
                                            maxRequiredSp
                                        }
                                        var candidateSp = maxRequiredSp.coerceIn(8.5f, targetCap.coerceAtLeast(8.5f))
                                        repeat(3) {
                                            val candPx = candidateSp * density.fontScale * density.density
                                            var worstWidth = 0f
                                            qcfPageData.lines.values.forEach { words ->
                                                if (words.isNotEmpty()) {
                                                    val lineGapPx = if (isSpecialCenteredPage || words.size <= 4) {
                                                        with(density) { (if (isLandscape) 10.dp else 5.dp).toPx() }
                                                    } else {
                                                        minGapPx
                                                    }
                                                    val lineWidth = if (isFatihaBasmalahWords(words)) {
                                                        val basmW = QcfGlyphBitmapCache.measureBasmalahWidthPx(
                                                            typeface = basmalahQcfTypeface ?: qcfTypeface,
                                                            fontSizePx = candPx,
                                                            fontWeight = quranFontWeight
                                                        )
                                                        val rest = words.drop(4)
                                                        val restW = QcfGlyphBitmapCache.measureQcfLineWidthPx(
                                                            typeface = qcfTypeface,
                                                            words = rest.map { it.codeV2 },
                                                            fontSizePx = candPx,
                                                            gapPx = lineGapPx,
                                                            fontWeight = quranFontWeight
                                                        )
                                                        basmW + restW + if (rest.isNotEmpty()) lineGapPx else 0f
                                                    } else {
                                                        QcfGlyphBitmapCache.measureQcfLineWidthPx(
                                                            typeface = qcfTypeface,
                                                            words = words.map { it.codeV2 },
                                                            fontSizePx = candPx,
                                                            gapPx = lineGapPx,
                                                            fontWeight = quranFontWeight
                                                        )
                                                    }
                                                    if (lineWidth > worstWidth) worstWidth = lineWidth
                                                }
                                            }
                                            if (worstWidth > targetUsable && worstWidth > 1f) {
                                                candidateSp = (candidateSp * (targetUsable / worstWidth) * 0.995f).coerceAtLeast(8.5f)
                                            } else {
                                                return@repeat
                                            }
                                        }
                                        candidateSp
                                    } else {
                                        var maxWordScaleSp = effectiveFontSizeSp
                                        qcfPageData.lines.values.flatten().forEach { word ->
                                            val wPx = QcfGlyphBitmapCache.measureQcfWordWidthPx(
                                                typeface = qcfTypeface,
                                                text = word.codeV2,
                                                fontSizePx = probePx,
                                                fontWeight = quranFontWeight
                                            ).coerceAtLeast(1f)
                                            val wordMaxSp = probeSp * ((availableLineWidthPx * 0.95f) / wPx)
                                            if (wordMaxSp < maxWordScaleSp) {
                                                maxWordScaleSp = wordMaxSp
                                            }
                                        }
                                        maxWordScaleSp.coerceIn(10f, effectiveFontSizeSp)
                                    }
                                } else {
                                    if (!isZoomedContinuousFlow) {
                                        var maxRequiredSp = effectiveFontSizeSp.coerceAtLeast(24f)
                                        qcfPageData.lines.values.forEach { words ->
                                            if (words.isNotEmpty()) {
                                                val joined = words.joinToString(separator = "") { it.codeV2 }
                                                val measuredWidth = textMeasurer.measure(
                                                    text = joined,
                                                    style = probeStyle,
                                                    maxLines = 1,
                                                    softWrap = false
                                                ).size.width.toFloat().coerceAtLeast(1f)
                                                val gapSum = (words.size - 1).coerceAtLeast(0) * minGapPx
                                                val usableWidth = (targetUsable - gapSum).coerceAtLeast(40f)
                                                val lineMaxSp = probeSp * (usableWidth / measuredWidth)
                                                if (lineMaxSp < maxRequiredSp) {
                                                    maxRequiredSp = lineMaxSp
                                                }
                                            }
                                        }
                                        val targetCap = if (baseFontSizeSp < EXACT_MUSHAF_FONT_SIZE_SP) {
                                            effectiveFontSizeSp
                                        } else {
                                            maxRequiredSp
                                        }
                                        maxRequiredSp.coerceIn(8.5f, targetCap.coerceAtLeast(8.5f))
                                    } else {
                                        var maxWordScaleSp = effectiveFontSizeSp
                                        qcfPageData.lines.values.flatten().forEach { word ->
                                            val wPx = textMeasurer.measure(
                                                text = word.codeV2,
                                                style = probeStyle,
                                                maxLines = 1,
                                                softWrap = false
                                            ).size.width.toFloat().coerceAtLeast(1f)
                                            val wordMaxSp = probeSp * ((availableLineWidthPx * 0.95f) / wPx)
                                            if (wordMaxSp < maxWordScaleSp) {
                                                maxWordScaleSp = wordMaxSp
                                            }
                                        }
                                        maxWordScaleSp.coerceIn(10f, effectiveFontSizeSp)
                                    }
                                }
                            }

                            if (isZoomedContinuousFlow) {
                                val zoomBlocks = remember(qcfPageData, maxLine) {
                                    val blocks = mutableListOf<MushafZoomBlock>()
                                    val pendingWords = mutableListOf<QcfWord>()
                                    fun flushWords() {
                                        if (pendingWords.isNotEmpty()) {
                                            blocks.add(MushafZoomBlock.Words(pendingWords.toList()))
                                            pendingWords.clear()
                                        }
                                    }
                                    for (lineNum in 0..maxLine) {
                                        headersByLine[lineNum]?.forEach { header ->
                                            flushWords()
                                            blocks.add(MushafZoomBlock.SurahHeader(header))
                                        }
                                        if (basmalahLines.contains(lineNum)) {
                                            flushWords()
                                            blocks.add(MushafZoomBlock.Basmalah)
                                        }
                                        if (lineNum >= 1) {
                                            val lineWords = qcfPageData.lines[lineNum].orEmpty()
                                            if (lineWords.isNotEmpty()) {
                                                pendingWords.addAll(lineWords)
                                            }
                                        }
                                    }
                                    flushWords()
                                    blocks
                                }

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("mushaf_zoomed_continuous_column"),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    zoomBlocks.forEach { block ->
                                        when (block) {
                                            is MushafZoomBlock.SurahHeader -> {
                                                SurahBannerCartouche(
                                                    surahId = block.header.surahId,
                                                    surahName = surahResolver(block.header.surahId),
                                                    frameColor = frameColor,
                                                    accentColor = primaryColor,
                                                    isLandscape = isLandscape
                                                )
                                            }
                                            MushafZoomBlock.Basmalah -> {
                                                QcfBasmalahRow(
                                                    basmalahQcfFont = basmalahQcfFont,
                                                    fontSizeSp = fittedQcfFontSizeSp,
                                                    textColor = textColor,
                                                    isLandscape = isLandscape,
                                                    basmalahQcfTypeface = basmalahQcfTypeface,
                                                    fontWeight = quranFontWeight
                                                )
                                            }
                                            is MushafZoomBlock.Words -> {
                                                val hasFatihaBasmalah = isFatihaBasmalahWords(block.tokens)
                                                val remainingTokens = if (hasFatihaBasmalah) {
                                                    block.tokens.drop(5)
                                                } else {
                                                    block.tokens
                                                }
                                                if (hasFatihaBasmalah) {
                                                    FatihaBasmalahAyahRow(
                                                        basmalahWords = block.tokens.take(4),
                                                        verseEndWord = block.tokens.getOrNull(4),
                                                        qcfFont = qcfFont,
                                                        qcfTypeface = qcfTypeface,
                                                        basmalahQcfTypeface = basmalahQcfTypeface,
                                                        fontSizeSp = fittedQcfFontSizeSp,
                                                        pageNumber = page.pageNumber,
                                                        bookmark = bookmark,
                                                        activeWirdSpan = activeWirdSpan,
                                                        activePlayingAyahKey = activePlayingAyahKey,
                                                        highlightColor = highlightColor,
                                                        goldAccent = extendedColors.goldAccent,
                                                        primaryColor = primaryColor,
                                                        frameColor = frameColor,
                                                        textColor = textColor,
                                                        isLandscape = isLandscape,
                                                        fontWeight = quranFontWeight,
                                                        onWordTapped = onWordTapped
                                                    )
                                                }
                                                if (remainingTokens.isNotEmpty()) {
                                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                                        FlowRow(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .testTag("mushaf_zoomed_continuous_flow"),
                                                            horizontalArrangement = if (isSpecialCenteredPage) {
                                                                Arrangement.spacedBy(
                                                                    if (isLandscape) 10.dp else 5.dp,
                                                                    Alignment.CenterHorizontally
                                                                )
                                                            } else {
                                                                Arrangement.spacedBy(
                                                                    if (isLandscape) 8.dp else 4.dp,
                                                                    Alignment.Start
                                                                )
                                                            },
                                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                                        ) {
                                                            remainingTokens.forEach { word ->
                                                                QcfWordGlyph(
                                                                    word = word,
                                                                    qcfFont = qcfFont,
                                                                    qcfTypeface = qcfTypeface,
                                                                    fontSizeSp = fittedQcfFontSizeSp,
                                                                    pageNumber = page.pageNumber,
                                                                    bookmark = bookmark,
                                                                    activeWirdSpan = activeWirdSpan,
                                                                    activePlayingAyahKey = activePlayingAyahKey,
                                                                    highlightColor = highlightColor,
                                                                    goldAccent = extendedColors.goldAccent,
                                                                    primaryColor = primaryColor,
                                                                    frameColor = frameColor,
                                                                    textColor = textColor,
                                                                    onWordTapped = onWordTapped,
                                                                    fontWeight = quranFontWeight
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("mushaf_exact_lines_column"),
                                    verticalArrangement = Arrangement.spacedBy(if (isLandscape) 6.dp else 2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    for (lineNum in 0..maxLine) {
                                        headersByLine[lineNum]?.forEach { header ->
                                            SurahBannerCartouche(
                                                surahId = header.surahId,
                                                surahName = surahResolver(header.surahId),
                                                frameColor = frameColor,
                                                accentColor = primaryColor,
                                                isLandscape = isLandscape
                                            )
                                        }
                                        if (basmalahLines.contains(lineNum)) {
                                            QcfBasmalahRow(
                                                basmalahQcfFont = basmalahQcfFont,
                                                fontSizeSp = fittedQcfFontSizeSp,
                                                textColor = textColor,
                                                isLandscape = isLandscape,
                                                basmalahQcfTypeface = basmalahQcfTypeface,
                                                fontWeight = quranFontWeight
                                            )
                                        }
                                        if (lineNum >= 1) {
                                            val lineWords = qcfPageData.lines[lineNum].orEmpty()
                                            if (lineWords.isNotEmpty()) {
                                                if (isFatihaBasmalahWords(lineWords)) {
                                                    FatihaBasmalahAyahRow(
                                                        basmalahWords = lineWords.take(4),
                                                        verseEndWord = lineWords.getOrNull(4),
                                                        qcfFont = qcfFont,
                                                        qcfTypeface = qcfTypeface,
                                                        basmalahQcfTypeface = basmalahQcfTypeface,
                                                        fontSizeSp = fittedQcfFontSizeSp,
                                                        pageNumber = page.pageNumber,
                                                        bookmark = bookmark,
                                                        activeWirdSpan = activeWirdSpan,
                                                        activePlayingAyahKey = activePlayingAyahKey,
                                                        highlightColor = highlightColor,
                                                        goldAccent = extendedColors.goldAccent,
                                                        primaryColor = primaryColor,
                                                        frameColor = frameColor,
                                                        textColor = textColor,
                                                        isLandscape = isLandscape,
                                                        fontWeight = quranFontWeight,
                                                        onWordTapped = onWordTapped,
                                                        modifier = Modifier.testTag("mushaf_exact_line_$lineNum")
                                                    )
                                                } else {
                                                    val useCentered = isSpecialCenteredPage || lineWords.size <= 4
                                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .testTag("mushaf_exact_line_$lineNum"),
                                                            horizontalArrangement = if (useCentered) {
                                                                Arrangement.spacedBy(
                                                                    if (isLandscape) 10.dp else 5.dp,
                                                                    Alignment.CenterHorizontally
                                                                )
                                                            } else {
                                                                Arrangement.SpaceBetween
                                                            },
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            lineWords.forEach { word ->
                                                                QcfWordGlyph(
                                                                    word = word,
                                                                    qcfFont = qcfFont,
                                                                    qcfTypeface = qcfTypeface,
                                                                    fontSizeSp = fittedQcfFontSizeSp,
                                                                    pageNumber = page.pageNumber,
                                                                    bookmark = bookmark,
                                                                    activeWirdSpan = activeWirdSpan,
                                                                    activePlayingAyahKey = activePlayingAyahKey,
                                                                    highlightColor = highlightColor,
                                                                    goldAccent = extendedColors.goldAccent,
                                                                    primaryColor = primaryColor,
                                                                    frameColor = frameColor,
                                                                    textColor = textColor,
                                                                    onWordTapped = onWordTapped,
                                                                    fontWeight = quranFontWeight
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
                        } else {
                            MushafUthmanicFallbackBody(
                                page = page,
                                fontSizeSp = effectiveFontSizeSp,
                                isZoomedContinuousFlow = isZoomedContinuousFlow,
                                bookmark = bookmark,
                                activeWirdSpan = activeWirdSpan,
                                activePlayingAyahKey = activePlayingAyahKey,
                                goldAccent = extendedColors.goldAccent,
                                isSpecialCenteredPage = isSpecialCenteredPage,
                                isLandscape = isLandscape,
                                frameColor = frameColor,
                                primaryColor = primaryColor,
                                highlightColor = highlightColor,
                                textColor = textColor,
                                onAyahTapped = onAyahTapped,
                                quranFontWeight = quranFontWeight
                            )
                        }
                    }

                    QcfPageLoadState.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = if (isLandscape) 260.dp else 480.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = frameColor,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(30.dp)
                                )
                                Text(
                                    text = "جاري تجهيز صفحة المصحف...",
                                    fontFamily = AmiriFontFamily,
                                    fontSize = 16.sp,
                                    color = frameColor
                                )
                            }
                        }
                    }

                    QcfPageLoadState.Fallback -> {
                        MushafUthmanicFallbackBody(
                            page = page,
                            fontSizeSp = effectiveFontSizeSp,
                            isZoomedContinuousFlow = isZoomedContinuousFlow,
                            bookmark = bookmark,
                            activeWirdSpan = activeWirdSpan,
                            activePlayingAyahKey = activePlayingAyahKey,
                            goldAccent = extendedColors.goldAccent,
                            isSpecialCenteredPage = isSpecialCenteredPage,
                            isLandscape = isLandscape,
                            frameColor = frameColor,
                            primaryColor = primaryColor,
                            highlightColor = highlightColor,
                            textColor = textColor,
                            onAyahTapped = onAyahTapped,
                            quranFontWeight = quranFontWeight
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Bottom Wahy-style footer: Hizb/Rub info on right, ornate floral page number pill on left
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val (hizb, rubLabel) = formatHizbAndRub(page.hizbQuarter)
                        Text(
                            text = "الحزب ${hizb.toArabicDigits()} • $rubLabel",
                            style = if (isLandscape) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        WahyPageNumberOrnament(
                            pageNumber = page.pageNumber,
                            isDark = extendedColors.isDark,
                            isLandscape = isLandscape
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "اضغط على أي آية لعرض التفسير وسماعها ووضع علامة",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun QcfWordGlyph(
    word: QcfWord,
    qcfFont: FontFamily,
    qcfTypeface: Typeface?,
    fontSizeSp: Float,
    pageNumber: Int,
    bookmark: QuranBookmark,
    activeWirdSpan: KhatmahWirdAyahSpan?,
    activePlayingAyahKey: Pair<Int, Int>? = null,
    highlightColor: Color,
    goldAccent: Color,
    primaryColor: Color,
    frameColor: Color,
    textColor: Color,
    onWordTapped: (surahId: Int, ayahNumber: Int) -> Unit,
    fontWeight: QuranFontWeight = QuranFontWeight.NORMAL
) {
    val isPlayingAyah =
        activePlayingAyahKey?.first == word.surahId &&
            activePlayingAyahKey.second == word.ayahNumber
    val isBookmarked =
        bookmark.surahId == word.surahId &&
            bookmark.ayahNumberInSurah == word.ayahNumber
    val isInWirdPage = activeWirdSpan != null &&
        pageNumber in activeWirdSpan.fromPage..activeWirdSpan.toPage
    val isWirdEdge = activeWirdSpan != null && (
        activeWirdSpan.isWirdStartAyah(word.surahId, word.ayahNumber) ||
            activeWirdSpan.isWirdEndAyah(word.surahId, word.ayahNumber)
        )
    val qh = LocalAlDanafColors.current.quranHighlights
    val wordBgColor = when {
        isPlayingAyah -> qh.playingBg
        isBookmarked -> qh.bookmarkBg
        isWirdEdge -> qh.wirdEdgeBg
        isInWirdPage -> qh.wirdPageBg
        else -> Color.Transparent
    }
    val glyphColor = if (word.isVerseEnd) {
        when {
            isPlayingAyah -> qh.playingAccent
            isBookmarked -> qh.bookmarkAccent
            isWirdEdge -> qh.wirdEdgeAccent
            else -> frameColor
        }
    } else {
        textColor
    }
    val wordModifier = Modifier
        .background(
            color = wordBgColor,
            shape = RoundedCornerShape(4.dp)
        )
        .clickable {
            onWordTapped(word.surahId, word.ayahNumber)
        }

    if (qcfTypeface != null) {
        SoftwareQcfGlyphImage(
            pageNumber = pageNumber,
            typeface = qcfTypeface,
            text = word.codeV2,
            fontSizeSp = fontSizeSp,
            color = glyphColor,
            fontWeight = fontWeight,
            modifier = wordModifier
        )
    } else {
        Text(
            text = word.codeV2,
            fontFamily = qcfFont,
            fontSize = fontSizeSp.sp,
            lineHeight = (fontSizeSp * 1.58f).sp,
            fontWeight = fontWeight.composeWeight,
            color = glyphColor,
            modifier = wordModifier
        )
    }
}

@Composable
internal fun WahyPageNumberOrnament(
    pageNumber: Int,
    isDark: Boolean,
    isLandscape: Boolean,
    modifier: Modifier = Modifier
) {
    val resId = if (isDark) {
        R.drawable.bg_page_number_ornament_dark
    } else {
        R.drawable.bg_page_number_ornament_light
    }
    val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    val badgeScale = fontScale.coerceIn(1f, 1.35f)
    val badgeWidth = (if (isLandscape) 144f else 118f).dp * badgeScale
    val badgeHeight = (if (isLandscape) 38f else 32f).dp * badgeScale
    val inkColor = if (isDark) Color(0xFFF3F6F0) else Color(0xFF1A2219)
    val pageText = remember(pageNumber) { pageNumber.toArabicDigits() }
    val density = LocalDensity.current
    val fontFamilyResolver = LocalFontFamilyResolver.current
    val resolvedTypeface = remember(fontFamilyResolver) {
        runCatching {
            fontFamilyResolver.resolve(
                fontFamily = CairoFontFamily,
                fontWeight = FontWeight.Bold
            ).value as? Typeface
        }.getOrNull()
    }
    val (numberFontSp, inkCenterFromBaselinePx) = remember(
        pageText,
        badgeWidth,
        badgeHeight,
        density.density,
        fontScale,
        badgeScale,
        resolvedTypeface
    ) {
        // Inner plaque of 260x64 vector spans y=14.75..49.25 (34.5 height) and x=24..156 (132 safe width)
        val innerHeightPx = with(density) { (badgeHeight * (34.5f / 64f)).toPx() }
        val innerWidthPx = with(density) { (badgeWidth * (132f / 260f)).toPx() }
        val targetHeightPx = innerHeightPx * 0.84f
        val targetWidthPx = innerWidthPx * 0.90f
        val sampleSizePx = 100f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = sampleSizePx
            typeface = resolvedTypeface ?: Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isFakeBoldText = resolvedTypeface == null
        }
        val refBounds = Rect()
        paint.getTextBounds("١٢٣٤٥٦٧٨٩", 0, 9, refBounds)
        val textBounds = Rect()
        paint.getTextBounds(pageText, 0, pageText.length, textBounds)
        val refHeight = refBounds.height().toFloat().takeIf { it > 0f } ?: (sampleSizePx * 0.58f)
        val measuredTextHeight = textBounds.height().toFloat()
        val effectiveHeight = maxOf(refHeight, measuredTextHeight)
        val measuredWidth = textBounds.width().toFloat().takeIf { it > 0f } ?: (pageText.length * sampleSizePx * 0.54f)
        val optimalPx = minOf(
            targetHeightPx * sampleSizePx / effectiveHeight,
            targetWidthPx * sampleSizePx / measuredWidth
        )
        val optimalSp = (optimalPx / (density.density * fontScale))
            .coerceIn(14f / fontScale, (36f * badgeScale) / fontScale)
        val actualPx = optimalSp * density.density * fontScale
        val inkCenterOffset = if (measuredTextHeight > 0f) {
            ((textBounds.top + textBounds.bottom) / 2f) * (actualPx / sampleSizePx)
        } else {
            ((refBounds.top + refBounds.bottom) / 2f) * (actualPx / sampleSizePx)
        }
        optimalSp to inkCenterOffset
    }
    var verticalShiftPx by remember(pageText, numberFontSp) { mutableFloatStateOf(0f) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .size(width = badgeWidth, height = badgeHeight)
                .testTag("mushaf_page_number_ornament")
        ) {
            Image(
                painter = painterResource(resId),
                contentDescription = "صفحة $pageText",
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.matchParentSize()
            )
            // Center the inner text box exactly over the scalloped plaque (x=20..160 of 260, center at 90/260)
            Row(modifier = Modifier.matchParentSize()) {
                Spacer(modifier = Modifier.weight(0.077f))
                Box(
                    modifier = Modifier
                        .weight(0.538f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = pageText,
                        style = TextStyle(
                            fontFamily = CairoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = numberFontSp.sp,
                            lineHeight = (numberFontSp * 1.15f).sp,
                            color = inkColor,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Visible,
                        textAlign = TextAlign.Center,
                        onTextLayout = { layoutResult ->
                            val boxCenterY = layoutResult.size.height / 2f
                            val inkCenterY = layoutResult.firstBaseline + inkCenterFromBaselinePx
                            verticalShiftPx = boxCenterY - inkCenterY
                        },
                        modifier = Modifier
                            .wrapContentHeight(unbounded = true)
                            .graphicsLayer { translationY = verticalShiftPx }
                            .testTag("mushaf_page_number_text")
                    )
                }
                Spacer(modifier = Modifier.weight(0.385f))
            }
        }
    }
}

@Composable
private fun MushafUthmanicFallbackBody(
    page: MushafPage,
    fontSizeSp: Float,
    isZoomedContinuousFlow: Boolean,
    bookmark: QuranBookmark,
    activeWirdSpan: KhatmahWirdAyahSpan?,
    activePlayingAyahKey: Pair<Int, Int>? = null,
    goldAccent: Color,
    isSpecialCenteredPage: Boolean,
    isLandscape: Boolean,
    frameColor: Color,
    primaryColor: Color,
    highlightColor: Color,
    textColor: Color,
    onAyahTapped: (Ayah) -> Unit,
    quranFontWeight: QuranFontWeight = QuranFontWeight.NORMAL
) {
    val lineHeightSp = (fontSizeSp * 1.82f).sp
    val surahSegments = remember(page) {
        val segments = mutableListOf<Pair<Ayah, List<Ayah>>>()
        var currentList = mutableListOf<Ayah>()
        var currentFirst: Ayah? = null
        for (a in page.ayahs) {
            if (currentFirst == null || currentFirst.surahId != a.surahId) {
                if (currentFirst != null && currentList.isNotEmpty()) {
                    segments.add(currentFirst to currentList)
                }
                currentFirst = a
                currentList = mutableListOf(a)
            } else {
                currentList.add(a)
            }
        }
        if (currentFirst != null && currentList.isNotEmpty()) {
            segments.add(currentFirst to currentList)
        }
        segments
    }

    surahSegments.forEach { (firstAyahInSegment, segmentAyahs) ->
        if (firstAyahInSegment.numberInSurah == 1) {
            SurahBannerCartouche(
                surahId = firstAyahInSegment.surahId,
                surahName = firstAyahInSegment.surahName,
                frameColor = frameColor,
                accentColor = primaryColor,
                isLandscape = isLandscape
            )
            if (firstAyahInSegment.showBasmalahBefore) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
                    fontFamily = UthmanicHafsFontFamily,
                    fontSize = (fontSizeSp * 1.05f).sp,
                    fontWeight = quranFontWeight.composeWeight,
                    color = textColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
        }

        val qh = LocalAlDanafColors.current.quranHighlights
        val annotatedSegment = remember(segmentAyahs, bookmark, activeWirdSpan, activePlayingAyahKey, textColor, frameColor, qh) {
            buildAnnotatedString {
                segmentAyahs.forEachIndexed { idx, ayah ->
                    val isPlayingAyah =
                        activePlayingAyahKey?.first == ayah.surahId &&
                            activePlayingAyahKey.second == ayah.numberInSurah
                    val isBookmarked =
                        bookmark.surahId == ayah.surahId && bookmark.ayahNumberInSurah == ayah.numberInSurah
                    val isInWird = activeWirdSpan?.isAyahInWird(ayah.surahId, ayah.numberInSurah, ayah.page) == true
                    val isWirdEdge = activeWirdSpan != null && (
                        activeWirdSpan.isWirdStartAyah(ayah.surahId, ayah.numberInSurah) ||
                            activeWirdSpan.isWirdEndAyah(ayah.surahId, ayah.numberInSurah)
                        )
                    val ayahBg = when {
                        isPlayingAyah -> qh.playingBg
                        isBookmarked -> qh.bookmarkBg
                        isWirdEdge -> qh.wirdEdgeBg
                        isInWird -> qh.wirdPageBg
                        else -> Color.Transparent
                    }
                    val endGlyphColor = when {
                        isPlayingAyah -> qh.playingAccent
                        isBookmarked -> qh.bookmarkAccent
                        isWirdEdge -> qh.wirdEdgeAccent
                        else -> frameColor
                    }
                    val tagValue = "${ayah.surahId}:${ayah.numberInSurah}"
                    pushStringAnnotation(tag = "AYAH", annotation = tagValue)
                    withStyle(
                        SpanStyle(
                            color = textColor,
                            background = ayahBg
                        )
                    ) {
                        append(ayah.text)
                    }
                    if (ayah.hasSajda) {
                        withStyle(SpanStyle(color = frameColor, fontWeight = FontWeight.Bold)) {
                            append(" ۩")
                        }
                    }
                    withStyle(
                        SpanStyle(
                            color = endGlyphColor,
                            fontWeight = FontWeight.Bold,
                            background = ayahBg
                        )
                    ) {
                        append(" \uFD3F${ayah.numberInSurah.toArabicDigits()}\uFD3E")
                    }
                    pop()
                    if (idx < segmentAyahs.lastIndex) append(" ")
                }
            }
        }

        var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Text(
                text = annotatedSegment,
                style = TextStyle(
                    fontFamily = UthmanicHafsFontFamily,
                    fontSize = fontSizeSp.sp,
                    fontWeight = quranFontWeight.composeWeight,
                    lineHeight = lineHeightSp,
                    textAlign = when {
                        isSpecialCenteredPage -> TextAlign.Center
                        isZoomedContinuousFlow -> TextAlign.Start
                        else -> TextAlign.Justify
                    }
                ),
                onTextLayout = { layoutResult = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .pointerInput(segmentAyahs) {
                        detectTapGestures { offset ->
                            val lr = layoutResult ?: return@detectTapGestures
                            val pos = lr.getOffsetForPosition(offset)
                            val ann = annotatedSegment
                                .getStringAnnotations(tag = "AYAH", start = pos, end = pos)
                                .firstOrNull()
                            if (ann != null) {
                                val parts = ann.item.split(":")
                                if (parts.size == 2) {
                                    val sId = parts[0].toIntOrNull()
                                    val aNum = parts[1].toIntOrNull()
                                    val tapped = segmentAyahs.firstOrNull {
                                        it.surahId == sId && it.numberInSurah == aNum
                                    }
                                    if (tapped != null) onAyahTapped(tapped)
                                }
                            }
                        }
                    }
            )
        }
    }
}

@Composable
private fun QcfBasmalahRow(
    basmalahQcfFont: FontFamily?,
    fontSizeSp: Float,
    textColor: Color,
    isLandscape: Boolean,
    basmalahQcfTypeface: Typeface? = null,
    fontWeight: QuranFontWeight = QuranFontWeight.NORMAL
) {
    if (basmalahQcfTypeface != null) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .testTag("qcf_basmalah_joined"),
            contentAlignment = Alignment.Center
        ) {
            val density = LocalDensity.current
            val maxWidthPx = with(density) { maxWidth.toPx().coerceAtLeast(60f) }
            val desiredFontSizeSp = fontSizeSp * 1.02f
            val desiredFontSizePx = desiredFontSizeSp * density.fontScale * density.density
            val measuredWidthPx = remember(basmalahQcfTypeface, desiredFontSizePx, fontWeight) {
                QcfGlyphBitmapCache.measureBasmalahWidthPx(
                    typeface = basmalahQcfTypeface,
                    fontSizePx = desiredFontSizePx,
                    fontWeight = fontWeight
                )
            }
            val fitFontSizeSp = if (measuredWidthPx > maxWidthPx * 0.96f && measuredWidthPx > 1f) {
                desiredFontSizeSp * ((maxWidthPx * 0.96f) / measuredWidthPx)
            } else {
                desiredFontSizeSp
            }
            SoftwareQcfBasmalahImage(
                typeface = basmalahQcfTypeface,
                fontSizeSp = fitFontSizeSp,
                color = textColor,
                fontWeight = fontWeight
            )
        }
    } else if (basmalahQcfFont != null) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .testTag("qcf_basmalah_joined"),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "\uFC41",
                    fontFamily = basmalahQcfFont,
                    fontSize = (fontSizeSp * 1.02f).sp,
                    fontWeight = fontWeight.composeWeight,
                    color = textColor,
                    maxLines = 1,
                    softWrap = false
                )
                Spacer(modifier = Modifier.width(if (isLandscape) 4.dp else 2.5.dp))
                Text(
                    text = "\uFC42",
                    fontFamily = basmalahQcfFont,
                    fontSize = (fontSizeSp * 1.02f).sp,
                    fontWeight = fontWeight.composeWeight,
                    color = textColor,
                    maxLines = 1,
                    softWrap = false
                )
                Spacer(modifier = Modifier.width(if (isLandscape) 1.5.dp else 1.dp))
                Text(
                    text = "\uFC43\uFC44",
                    fontFamily = basmalahQcfFont,
                    fontSize = (fontSizeSp * 1.02f).sp,
                    fontWeight = fontWeight.composeWeight,
                    color = textColor,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    } else {
        Text(
            text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
            fontFamily = UthmanicHafsFontFamily,
            fontSize = (fontSizeSp * 1.05f).sp,
            fontWeight = fontWeight.composeWeight,
            color = textColor,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        )
    }
}

private fun isFatihaBasmalahWords(words: List<QcfWord>): Boolean =
    words.size >= 4 &&
        words[0].surahId == 1 &&
        words[0].ayahNumber == 1 &&
        words[0].codeV2 == "\uFC41" &&
        words[1].codeV2 == "\uFC42" &&
        words[2].codeV2 == "\uFC43" &&
        words[3].codeV2 == "\uFC44"

@Composable
private fun FatihaBasmalahAyahRow(
    basmalahWords: List<QcfWord>,
    verseEndWord: QcfWord?,
    qcfFont: FontFamily,
    qcfTypeface: Typeface?,
    basmalahQcfTypeface: Typeface?,
    fontSizeSp: Float,
    pageNumber: Int,
    bookmark: QuranBookmark,
    activeWirdSpan: KhatmahWirdAyahSpan?,
    activePlayingAyahKey: Pair<Int, Int>? = null,
    highlightColor: Color,
    goldAccent: Color,
    primaryColor: Color,
    frameColor: Color,
    textColor: Color,
    isLandscape: Boolean,
    fontWeight: QuranFontWeight = QuranFontWeight.NORMAL,
    onWordTapped: (surahId: Int, ayahNumber: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeTypeface = basmalahQcfTypeface ?: qcfTypeface
    val isPlayingAyah = activePlayingAyahKey?.first == 1 && activePlayingAyahKey.second == 1
    val isBookmarked = bookmark.surahId == 1 && bookmark.ayahNumberInSurah == 1
    val isInWirdPage = activeWirdSpan != null &&
        pageNumber in activeWirdSpan.fromPage..activeWirdSpan.toPage
    val isWirdEdge = activeWirdSpan != null && (
        activeWirdSpan.isWirdStartAyah(1, 1) ||
            activeWirdSpan.isWirdEndAyah(1, 1)
        )
    val qh = LocalAlDanafColors.current.quranHighlights
    val wordBgColor = when {
        isPlayingAyah -> qh.playingBg
        isBookmarked -> qh.bookmarkBg
        isWirdEdge -> qh.wirdEdgeBg
        isInWirdPage -> qh.wirdPageBg
        else -> Color.Transparent
    }
    val gapDp = if (isLandscape) 6.dp else 4.dp

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        val density = LocalDensity.current
        val maxWidthPx = with(density) { maxWidth.toPx().coerceAtLeast(60f) }
        val gapPx = with(density) { gapDp.toPx() }
        val desiredFontSizePx = fontSizeSp * density.fontScale * density.density
        val fitFontSizeSp = if (activeTypeface != null) {
            val totalWidthPx = remember(activeTypeface, qcfTypeface, verseEndWord, desiredFontSizePx, gapPx, fontWeight) {
                val basmW = QcfGlyphBitmapCache.measureBasmalahWidthPx(
                    typeface = activeTypeface,
                    fontSizePx = desiredFontSizePx,
                    fontWeight = fontWeight
                )
                val endW = if (verseEndWord != null && qcfTypeface != null) {
                    gapPx + QcfGlyphBitmapCache.measureQcfWordWidthPx(
                        typeface = qcfTypeface,
                        text = verseEndWord.codeV2,
                        fontSizePx = desiredFontSizePx,
                        fontWeight = fontWeight
                    )
                } else {
                    0f
                }
                basmW + endW
            }
            if (totalWidthPx > maxWidthPx * 0.98f && totalWidthPx > 1f) {
                fontSizeSp * ((maxWidthPx * 0.98f) / totalWidthPx)
            } else {
                fontSizeSp
            }
        } else {
            fontSizeSp
        }

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Row(
                modifier = Modifier.testTag("qcf_fatiha_basmalah_joined"),
                horizontalArrangement = Arrangement.spacedBy(gapDp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (activeTypeface != null) {
                    SoftwareQcfBasmalahImage(
                        typeface = activeTypeface,
                        fontSizeSp = fitFontSizeSp,
                        color = textColor,
                        fontWeight = fontWeight,
                        modifier = Modifier
                            .background(color = wordBgColor, shape = RoundedCornerShape(4.dp))
                            .clickable { onWordTapped(1, 1) }
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .background(color = wordBgColor, shape = RoundedCornerShape(4.dp))
                            .clickable { onWordTapped(1, 1) }
                    ) {
                        Text(
                            text = basmalahWords[0].codeV2,
                            fontFamily = qcfFont,
                            fontSize = fitFontSizeSp.sp,
                            fontWeight = fontWeight.composeWeight,
                            color = textColor,
                            maxLines = 1,
                            softWrap = false
                        )
                        Spacer(modifier = Modifier.width(if (isLandscape) 4.dp else 2.5.dp))
                        Text(
                            text = basmalahWords[1].codeV2,
                            fontFamily = qcfFont,
                            fontSize = fitFontSizeSp.sp,
                            fontWeight = fontWeight.composeWeight,
                            color = textColor,
                            maxLines = 1,
                            softWrap = false
                        )
                        Spacer(modifier = Modifier.width(if (isLandscape) 1.5.dp else 1.dp))
                        Text(
                            text = basmalahWords[2].codeV2 + basmalahWords[3].codeV2,
                            fontFamily = qcfFont,
                            fontSize = fitFontSizeSp.sp,
                            fontWeight = fontWeight.composeWeight,
                            color = textColor,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                if (verseEndWord != null) {
                    QcfWordGlyph(
                        word = verseEndWord,
                        qcfFont = qcfFont,
                        qcfTypeface = qcfTypeface,
                        fontSizeSp = fitFontSizeSp,
                        pageNumber = pageNumber,
                        bookmark = bookmark,
                        activeWirdSpan = activeWirdSpan,
                        activePlayingAyahKey = activePlayingAyahKey,
                        highlightColor = highlightColor,
                        goldAccent = goldAccent,
                        primaryColor = primaryColor,
                        frameColor = frameColor,
                        textColor = textColor,
                        onWordTapped = onWordTapped,
                        fontWeight = fontWeight
                    )
                }
            }
        }
    }
}

@Composable
internal fun SurahBannerCartouche(
    surahId: Int,
    surahName: String,
    frameColor: Color,
    accentColor: Color,
    isLandscape: Boolean = false
) {
    val isDark = LocalAlDanafColors.current.isDark
    val bannerRes = if (isDark) R.drawable.bg_surah_banner_dark else R.drawable.bg_surah_banner_light
    val glyphs = remember(surahId) { surahCalligraphyGlyphs(surahId) }
    val cleanTitle = remember(surahName) {
        surahName.trim().ifEmpty { "سُورَةٌ" }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .heightIn(
                min = if (isLandscape) 48.dp else 40.dp,
                max = if (isLandscape) 72.dp else 56.dp
            )
            .aspectRatio(8.72674f, matchHeightConstraintsFirst = false)
            .testTag("surah_banner_$surahId"),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(bannerRes),
            contentDescription = cleanTitle,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.matchParentSize()
        )
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth(0.45f)
                .fillMaxHeight(0.88f),
            contentAlignment = Alignment.Center
        ) {
            val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
            if (glyphs != null) {
                val calligraphySizeSp = remember(maxWidth, maxHeight, isLandscape, fontScale) {
                    val byHeight = maxHeight.value * 0.96f
                    val byWidth = maxWidth.value * 0.22f
                    (minOf(byHeight, byWidth).coerceIn(16f, if (isLandscape) 42f else 34f)) / fontScale
                }
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = glyphs.first,
                            fontFamily = SurahNamesFontFamily,
                            fontSize = calligraphySizeSp.sp,
                            lineHeight = (calligraphySizeSp * 1.05f).sp,
                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            softWrap = false
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = glyphs.second,
                            fontFamily = SurahNamesFontFamily,
                            fontSize = calligraphySizeSp.sp,
                            lineHeight = (calligraphySizeSp * 1.05f).sp,
                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            } else {
                val fallbackSp = (if (isLandscape) 26f else 21f) / fontScale
                Text(
                    text = cleanTitle,
                    fontFamily = UthmanicHafsFontFamily,
                    fontSize = fallbackSp.sp,
                    lineHeight = (fallbackSp * 1.08f).sp,
                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AyatListPageView(
    page: MushafPage,
    qcfLoadState: QcfPageLoadState,
    basmalahQcfFont: FontFamily?,
    fontSizeSp: Float,
    isLandscape: Boolean,
    isTopBarVisible: Boolean,
    bookmark: QuranBookmark,
    activeWirdSpan: KhatmahWirdAyahSpan?,
    activePlayingAyahKey: Pair<Int, Int>? = null,
    onOpenAyahDetail: (Ayah) -> Unit,
    onBookmarkAyah: (Ayah) -> Unit,
    basmalahQcfTypeface: Typeface? = null,
    quranFontWeight: QuranFontWeight = QuranFontWeight.NORMAL
) {
    val extendedColors = LocalAlDanafColors.current
    val frameColor = extendedColors.mushafFrame
    val primaryColor = MaterialTheme.colorScheme.primary
    val textColor = MaterialTheme.colorScheme.onBackground

    val qcfReady = qcfLoadState as? QcfPageLoadState.Ready
    val qcfPageData = qcfReady?.data
    val qcfFont = qcfPageData?.fontFamily
    val qcfTypeface = qcfPageData?.androidTypeface
    val wordsByAyahKey = remember(qcfPageData) {
        if (qcfPageData == null) {
            emptyMap()
        } else {
            qcfPageData.lines.entries
                .sortedBy { it.key }
                .flatMap { it.value }
                .groupBy { it.surahId to it.ayahNumber }
        }
    }

    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(extendedColors.mushafPaper),
        contentPadding = PaddingValues(
            start = if (isLandscape) 12.dp else 14.dp,
            end = if (isLandscape) 12.dp else 14.dp,
            top = when {
                !isTopBarVisible -> 30.dp
                isLandscape -> 8.dp
                else -> 10.dp
            },
            bottom = 16.dp + bottomInset
        ),
        verticalArrangement = if (!isTopBarVisible) {
            Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
        } else {
            Arrangement.spacedBy(10.dp)
        }
    ) {
        items(page.ayahs, key = { it.globalNumber }) { ayah ->
            val isPlayingAyah =
                activePlayingAyahKey?.first == ayah.surahId &&
                    activePlayingAyahKey.second == ayah.numberInSurah
            val isBookmarked =
                bookmark.surahId == ayah.surahId && bookmark.ayahNumberInSurah == ayah.numberInSurah
            val isInWird = activeWirdSpan?.isAyahInWird(ayah.surahId, ayah.numberInSurah, ayah.page) == true
            val isWirdStart = activeWirdSpan?.isWirdStartAyah(ayah.surahId, ayah.numberInSurah) == true
            val isWirdEnd = activeWirdSpan?.isWirdEndAyah(ayah.surahId, ayah.numberInSurah) == true

            if (ayah.numberInSurah == 1) {
                SurahBannerCartouche(
                    surahId = ayah.surahId,
                    surahName = ayah.surahName,
                    frameColor = frameColor,
                    accentColor = primaryColor,
                    isLandscape = isLandscape
                )
                if (ayah.showBasmalahBefore) {
                    QcfBasmalahRow(
                        basmalahQcfFont = basmalahQcfFont,
                        fontSizeSp = fontSizeSp,
                        textColor = textColor,
                        isLandscape = isLandscape,
                        basmalahQcfTypeface = basmalahQcfTypeface,
                        fontWeight = quranFontWeight
                    )
                }
            }

            val qh = extendedColors.quranHighlights
            val onAccentText = if (extendedColors.isDark) extendedColors.mushafPaper else Color.White
            val cardBgColor = when {
                isPlayingAyah -> qh.playingBg
                isBookmarked -> qh.bookmarkBg
                isWirdStart || isWirdEnd -> qh.wirdEdgeBg
                isInWird -> qh.wirdPageBg
                else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
            }
            val cardBorderColor = when {
                isPlayingAyah -> qh.playingAccent
                isBookmarked -> qh.bookmarkAccent
                isWirdStart || isWirdEnd -> qh.wirdEdgeAccent
                isInWird -> qh.wirdEdgeAccent.copy(alpha = 0.45f)
                else -> frameColor.copy(alpha = 0.28f)
            }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = cardBgColor,
                border = BorderStroke(
                    width = when {
                        isPlayingAyah -> 2.dp
                        isBookmarked || isWirdStart || isWirdEnd -> 1.5.dp
                        else -> 0.8.dp
                    },
                    color = cardBorderColor
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onOpenAyahDetail(ayah) }
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (isPlayingAyah) {
                                    qh.playingAccent.copy(alpha = 0.20f)
                                } else {
                                    primaryColor.copy(alpha = 0.14f)
                                }
                            ) {
                                Text(
                                    text = "آية ${ayah.numberInSurah.toArabicDigits()}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isPlayingAyah) qh.playingAccent else primaryColor,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                            if (isWirdStart || isWirdEnd || isInWird) {
                                Surface(
                                    shape = CircleShape,
                                    color = qh.wirdEdgeBg
                                ) {
                                    Text(
                                        text = when {
                                            isWirdStart -> "بداية الورد"
                                            isWirdEnd -> "نهاية الورد"
                                            else -> "ضمن الورد"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = qh.wirdEdgeAccent,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = if (isBookmarked) {
                                qh.bookmarkAccent
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onBookmarkAyah(ayah) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                    contentDescription = "حفظ العلامة",
                                    tint = if (isBookmarked) onAccentText else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isBookmarked) "آخر قراءة" else "وضع علامة",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isBookmarked) onAccentText else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val ayahQcfWords = wordsByAyahKey[ayah.surahId to ayah.numberInSurah]
                    val canRenderQcf = qcfFont != null &&
                        !ayahQcfWords.isNullOrEmpty() &&
                        ayahQcfWords.any { it.isVerseEnd }

                    if (canRenderQcf && qcfFont != null && ayahQcfWords != null) {
                        if (isFatihaBasmalahWords(ayahQcfWords)) {
                            val activeTypeface = basmalahQcfTypeface ?: qcfTypeface
                            val verseEndWord = ayahQcfWords.getOrNull(4)
                            val gapDp = if (isLandscape) 6.dp else 4.dp
                            BoxWithConstraints(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("qcf_fatiha_basmalah_joined"),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                val density = LocalDensity.current
                                val maxWidthPx = with(density) { maxWidth.toPx().coerceAtLeast(60f) }
                                val gapPx = with(density) { gapDp.toPx() }
                                val desiredPx = fontSizeSp * density.fontScale * density.density
                                val fitFontSizeSp = if (activeTypeface != null) {
                                    val totalWidthPx = remember(activeTypeface, qcfTypeface, verseEndWord, desiredPx, gapPx, quranFontWeight) {
                                        val basmW = QcfGlyphBitmapCache.measureBasmalahWidthPx(
                                            typeface = activeTypeface,
                                            fontSizePx = desiredPx,
                                            fontWeight = quranFontWeight
                                        )
                                        val endW = if (verseEndWord != null && qcfTypeface != null) {
                                            gapPx + QcfGlyphBitmapCache.measureQcfWordWidthPx(
                                                typeface = qcfTypeface,
                                                text = verseEndWord.codeV2,
                                                fontSizePx = desiredPx,
                                                fontWeight = quranFontWeight
                                            )
                                        } else {
                                            0f
                                        }
                                        basmW + endW
                                    }
                                    if (totalWidthPx > maxWidthPx * 0.98f && totalWidthPx > 1f) {
                                        fontSizeSp * ((maxWidthPx * 0.98f) / totalWidthPx)
                                    } else {
                                        fontSizeSp
                                    }
                                } else {
                                    fontSizeSp
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(gapDp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (activeTypeface != null) {
                                        SoftwareQcfBasmalahImage(
                                            typeface = activeTypeface,
                                            fontSizeSp = fitFontSizeSp,
                                            color = textColor,
                                            fontWeight = quranFontWeight
                                        )
                                    } else {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = ayahQcfWords[0].codeV2,
                                                fontFamily = qcfFont,
                                                fontSize = fitFontSizeSp.sp,
                                                fontWeight = quranFontWeight.composeWeight,
                                                color = textColor,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                            Spacer(modifier = Modifier.width(if (isLandscape) 4.dp else 2.5.dp))
                                            Text(
                                                text = ayahQcfWords[1].codeV2,
                                                fontFamily = qcfFont,
                                                fontSize = fitFontSizeSp.sp,
                                                fontWeight = quranFontWeight.composeWeight,
                                                color = textColor,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                            Spacer(modifier = Modifier.width(if (isLandscape) 1.5.dp else 1.dp))
                                            Text(
                                                text = ayahQcfWords[2].codeV2 + ayahQcfWords[3].codeV2,
                                                fontFamily = qcfFont,
                                                fontSize = fitFontSizeSp.sp,
                                                fontWeight = quranFontWeight.composeWeight,
                                                color = textColor,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                    if (verseEndWord != null) {
                                        val endColor = when {
                                            isPlayingAyah -> qh.playingAccent
                                            isBookmarked -> qh.bookmarkAccent
                                            isWirdStart || isWirdEnd -> qh.wirdEdgeAccent
                                            else -> frameColor
                                        }
                                        if (qcfTypeface != null) {
                                            SoftwareQcfGlyphImage(
                                                pageNumber = page.pageNumber,
                                                typeface = qcfTypeface,
                                                text = verseEndWord.codeV2,
                                                fontSizeSp = fitFontSizeSp,
                                                color = endColor,
                                                fontWeight = quranFontWeight
                                            )
                                        } else {
                                            Text(
                                                text = verseEndWord.codeV2,
                                                fontFamily = qcfFont,
                                                fontSize = fitFontSizeSp.sp,
                                                fontWeight = quranFontWeight.composeWeight,
                                                lineHeight = (fitFontSizeSp * 1.62f).sp,
                                                color = endColor
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(
                                    if (isLandscape) 8.dp else 4.dp,
                                    Alignment.Start
                                ),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                ayahQcfWords.forEach { word ->
                                    val glyphColor = if (word.isVerseEnd) {
                                        when {
                                            isPlayingAyah -> qh.playingAccent
                                            isBookmarked -> qh.bookmarkAccent
                                            isWirdStart || isWirdEnd -> qh.wirdEdgeAccent
                                            else -> frameColor
                                        }
                                    } else {
                                        textColor
                                    }
                                    if (qcfTypeface != null) {
                                        SoftwareQcfGlyphImage(
                                            pageNumber = page.pageNumber,
                                            typeface = qcfTypeface,
                                            text = word.codeV2,
                                            fontSizeSp = fontSizeSp,
                                            color = glyphColor,
                                            fontWeight = quranFontWeight
                                        )
                                    } else {
                                        Text(
                                            text = word.codeV2,
                                            fontFamily = qcfFont,
                                            fontSize = fontSizeSp.sp,
                                            fontWeight = quranFontWeight.composeWeight,
                                            lineHeight = (fontSizeSp * 1.62f).sp,
                                            color = glyphColor
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "${ayah.text} \uFD3F${ayah.numberInSurah.toArabicDigits()}\uFD3E",
                            fontFamily = UthmanicHafsFontFamily,
                            fontSize = fontSizeSp.sp,
                            fontWeight = quranFontWeight.composeWeight,
                            lineHeight = (fontSizeSp * 1.85f).sp,
                            color = textColor,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun QuranSettingsSheetContent(
    settings: AppSettings,
    onSelectMode: (QuranReadMode) -> Unit,
    onFontSizeChange: (Float) -> Unit,
    onFontWeightChange: (QuranFontWeight) -> Unit = {},
    onResetExactMushaf: () -> Unit,
    onClose: () -> Unit
) {
    val fontScale = LocalDensity.current.fontScale
    val isExactMushafActive =
        settings.quranReadMode == QuranReadMode.MUSHAF &&
            abs(settings.quranFontSizeSp - EXACT_MUSHAF_FONT_SIZE_SP) < 0.5f
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val stackModes = maxWidth < 340.dp || fontScale >= 1.35f
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "إعدادات القراءة",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onClose) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "إغلاق")
                }
            }

            Text(
                text = "اختر وضع العرض",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (stackModes) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuranReadMode.entries.forEach { mode ->
                        QuranModePill(
                            mode = mode,
                            selected = settings.quranReadMode == mode,
                            onClick = { onSelectMode(mode) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuranReadMode.entries.forEach { mode ->
                        QuranModePill(
                            mode = mode,
                            selected = settings.quranReadMode == mode,
                            onClick = { onSelectMode(mode) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "حجم الخط (لتكبير الصفحة لضعاف البصر)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = if (isExactMushafActive) {
                            "المصحف الأصلي (${EXACT_MUSHAF_FONT_SIZE_SP.toInt().toArabicDigits()})"
                        } else {
                            "${settings.quranFontSizeSp.toInt().toArabicDigits()} نقطة"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onFontSizeChange((settings.quranFontSizeSp - 2f).coerceAtLeast(16f)) }
                        .testTag("quran_font_decrease_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(imageVector = Icons.Default.Remove, contentDescription = "تصغير الخط")
                    }
                }

                Slider(
                    value = settings.quranFontSizeSp,
                    onValueChange = onFontSizeChange,
                    valueRange = 16f..34f,
                    modifier = Modifier.weight(1f)
                )

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onFontSizeChange((settings.quranFontSizeSp + 2f).coerceAtMost(34f)) }
                        .testTag("quran_font_increase_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = "تكبير الخط")
                    }
                }
            }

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
                    .clickable(onClick = onResetExactMushaf)
                    .testTag("quran_reset_exact_mushaf_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MenuBook,
                        contentDescription = "إرجاع شكل المصحف بالضبط",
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
                            "وضع المصحف المطابق للورقي مفعّل (١٥ سطراً)"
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

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "وزن وسماكة خط المصحف",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = settings.quranFontWeight.labelAr,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }

            QuranFontWeightSelector(
                selectedWeight = settings.quranFontWeight,
                onSelectWeight = onFontWeightChange,
                testTagPrefix = "quran_font_weight"
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = LocalAlDanafColors.current.mushafPaper,
                border = BorderStroke(1.dp, LocalAlDanafColors.current.mushafFrame.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "ٱلْحَمْدُ لِلَّهِ رَبِّ ٱلْعَٰلَمِينَ \uFD3F٢\uFD3E",
                        fontFamily = UthmanicHafsFontFamily,
                        fontSize = settings.quranFontSizeSp.sp,
                        fontWeight = settings.quranFontWeight.composeWeight,
                        lineHeight = (settings.quranFontSizeSp * 1.75f).sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = if (settings.quranFontSizeSp > EXACT_MUSHAF_FONT_SIZE_SP + 0.5f) {
                            "وضع التكبير: الآيات متصلة بجانب بعضها من اليمين لليسار مع تمرير عمودي"
                        } else {
                            "وضع المصحف الأصلي: نفس سطور وترتيب كلمات مصحف المدينة"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "مصحف المدينة المنورة الكامل (يعمل بدون إنترنت)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "٦٠٤ / ٦٠٤",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun QuranModePill(
    mode: QuranReadMode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
        modifier = modifier
            .heightIn(min = 50.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("mode_${mode.id}")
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
                maxLines = 2,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuranSearchAndIndexSheetContent(
    viewModel: MainViewModel,
    onNavigateToPage: (page: Int, ayahNumber: Int?) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    val fontScale = LocalDensity.current.fontScale

    val allSurahs = remember { viewModel.getAllSurahs() }
    val allJuz = remember { viewModel.getJuzList() }
    val searchResults = remember(query) { viewModel.searchQuran(query) }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val tabCols = if (maxWidth < 360.dp || fontScale >= 1.35f) 2 else 4
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.84f)
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = "الفهرس والبحث في القرآن الكريم",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 10.dp)
            )

            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    if (it.trim().length >= 2 && selectedTab == 1) {
                        selectedTab = 2
                    }
                },
                placeholder = { Text("ابحث عن سورة أو جزء أو كلمة من آية...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "مسح البحث")
                        }
                    }
                },
                singleLine = true,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quran_search_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            val tabs = listOf("السور", "الأجزاء", "الآيات", "العلامات")
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                tabs.withIndex().chunked(tabCols).forEach { rowTabs ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rowTabs.forEach { (idx, title) ->
                            val isSelected = selectedTab == idx
                            Surface(
                                shape = CircleShape,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 44.dp)
                                    .clip(CircleShape)
                                    .clickable { selectedTab = idx }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

        Spacer(modifier = Modifier.height(10.dp))

        when (selectedTab) {
            0 -> {
                val list = if (query.isBlank()) allSurahs else searchResults.surahs
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(list, key = { it.id }) { surah ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onNavigateToPage(surah.startPage, 1) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = surah.id.toArabicDigits(),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = surah.name,
                                            fontFamily = AmiriFontFamily,
                                            fontSize = 19.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${surah.revelationTypeAr} • ${surah.ayahs.size.toArabicDigits()} آية",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = "ص ${surah.startPage.toArabicDigits()}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            1 -> {
                val filteredJuz = if (query.isBlank()) {
                    allJuz
                } else {
                    allJuz.filter {
                        it.nameAr.contains(query) || it.number.toString() == query.trim()
                    }
                }
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(filteredJuz, key = { it.number }) { juz ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onNavigateToPage(juz.startPage, juz.startAyahNumber) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = juz.number.toArabicDigits(),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onPrimary
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "الجزء ${juz.number.toArabicDigits()} — ${juz.nameAr}",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = "يبدأ من ${juz.startSurahName} آية ${juz.startAyahNumber.toArabicDigits()}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = "ص ${juz.startPage.toArabicDigits()}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            2 -> {
                if (query.trim().length < 2) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "اكتب كلمتين أو حرفين على الأقل للبحث في الآيات",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else if (searchResults.ayahs.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "لم يتم العثور على آيات مطابقة",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(searchResults.ayahs, key = { it.globalNumber }) { ayah ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { onNavigateToPage(ayah.page, ayah.numberInSurah) }
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${ayah.surahName} • آية ${ayah.numberInSurah.toArabicDigits()}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "ص ${ayah.page.toArabicDigits()}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = ayah.text,
                                        fontFamily = UthmanicHafsFontFamily,
                                        fontSize = 18.sp,
                                        lineHeight = 30.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                val multiBm by viewModel.multiBookmarks.collectAsStateWithLifecycle()
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(BookmarkSlot.entries, key = { it.id }) { slot ->
                        val bm = multiBm.get(slot)
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable(enabled = bm != null) {
                                    if (bm != null) {
                                        onNavigateToPage(bm.page, bm.ayahNumberInSurah)
                                    }
                                }
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = slot.labelAr,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (bm != null) {
                                        Text(
                                            text = "ص ${bm.page.toArabicDigits()}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                if (bm != null) {
                                    Text(
                                        text = "${bm.surahName} • آية ${bm.ayahNumberInSurah.toArabicDigits()}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (bm.snippet.isNotBlank()) {
                                        Text(
                                            text = bm.snippet,
                                            fontFamily = UthmanicHafsFontFamily,
                                            fontSize = 17.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "غير محفوظة بعد — اضغط على أي آية لحفظها هنا",
                                        style = MaterialTheme.typography.bodySmall,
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
}
