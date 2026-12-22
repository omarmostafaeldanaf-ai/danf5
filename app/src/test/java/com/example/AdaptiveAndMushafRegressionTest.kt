package com.example

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.adhan.AdhanFullScreenContent
import com.example.data.local.MushafPageCacheManager
import com.example.data.model.AppSettings
import com.example.data.model.AppThemeStyle
import com.example.ui.MainViewModel
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.AlDanafTheme
import com.example.ui.theme.resolveThemePaletteSpec
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdaptiveAndMushafRegressionTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun mushafPageCacheManager_loadsPageOneAndCachedPagesUnderArabicLocale() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prevLocale = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("ar-EG"))
            val cacheDir = java.io.File(app.filesDir, "mushaf_cache").apply { mkdirs() }
            val bundledP1 = app.assets.open("p1.ttf").use { it.readBytes() }
            val pagesToCheck = listOf(1, 2, 3, 51, 101, 120, 121, 532, 533, 534, 567, 568, 569, 570, 596, 600, 604)
            pagesToCheck.filter { it != 1 }.forEach { p ->
                java.io.File(cacheDir, "p$p.ttf").writeBytes(bundledP1)
            }
            val manager = MushafPageCacheManager(app)
            runBlocking {
                for (page in pagesToCheck) {
                    val data = manager.getOrLoadPage(page)
                    assertNotNull("Expected page $page data to load under ar-EG locale", data)
                    assertTrue(
                        "Expected page $page to have lines",
                        data!!.lines.isNotEmpty()
                    )
                    assertNotNull("Expected page $page fontFamily", data.fontFamily)
                    if (page == 120) {
                        val allWords = data.lines.values.flatten()
                        assertTrue("Expected 5:77 on v2_page 120", allWords.any { it.surahId == 5 && it.ayahNumber == 77 })
                    }
                    if (page == 121) {
                        val allWords = data.lines.values.flatten()
                        assertTrue("Expected 5:77 NOT on page 121", allWords.none { it.surahId == 5 && it.ayahNumber == 77 })
                    }
                    if (page == 533) {
                        val allWords = data.lines.values.flatten()
                        assertTrue("Expected 55:68 on v2_page 533", allWords.any { it.surahId == 55 && it.ayahNumber == 68 })
                    }
                    if (page == 569) {
                        val allWords = data.lines.values.flatten()
                        assertTrue("Expected 70:40 on v2_page 569", allWords.any { it.surahId == 70 && it.ayahNumber == 40 })
                    }
                }
            }
        } finally {
            Locale.setDefault(prevLocale)
        }
    }

    @Test
    fun adhanFullScreenContent_showsAndClicksBottomButtonsUnderCrampedDisplayAndHighFontScale() {
        var stopClicks = 0
        var muteClicks = 0

        composeRule.setContent {
            AlDanafTheme(darkTheme = true) {
                CompositionLocalProvider(
                    LocalLayoutDirection provides LayoutDirection.Rtl,
                    LocalDensity provides Density(density = 2f, fontScale = 1.85f)
                ) {
                    Box(modifier = Modifier.size(width = 320.dp, height = 560.dp)) {
                        AdhanFullScreenContent(
                            prayerName = "الفجر",
                            prayerTime = "٠٤:٤٥ ص",
                            sheikhName = "الشيخ علي أحمد ملا",
                            isTest = false,
                            isMuted = false,
                            onStop = { stopClicks++ },
                            onMuteOnly = { muteClicks++ }
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        val stopNode = composeRule.onNodeWithTag("adhan_alert_stop_button")
        val muteNode = composeRule.onNodeWithTag("adhan_alert_mute_button")

        stopNode.assertIsDisplayed()
        muteNode.assertIsDisplayed()

        val stopBounds = stopNode.getUnclippedBoundsInRoot()
        val muteBounds = muteNode.getUnclippedBoundsInRoot()
        assertTrue(
            "Stop and Mute buttons must not overlap when stacked: stop=$stopBounds mute=$muteBounds",
            stopBounds.bottom <= muteBounds.top || muteBounds.bottom <= stopBounds.top ||
                stopBounds.right <= muteBounds.left || muteBounds.right <= stopBounds.left
        )
        assertTrue("Stop button height >= 48dp", (stopBounds.bottom - stopBounds.top) >= 48.dp)
        assertTrue("Mute button height >= 48dp", (muteBounds.bottom - muteBounds.top) >= 48.dp)

        muteNode.performClick()
        stopNode.performClick()
        composeRule.waitForIdle()

        assertEquals(1, muteClicks)
        assertEquals(1, stopClicks)
    }

    @Test
    fun settingsScreen_scrollsAndInteractsCleanlyUnderHighFontScaleAndSmallWidth() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = MainViewModel(app)
        var navigatedRoute: String? = null

        composeRule.setContent {
            AlDanafTheme(themeStyle = AppThemeStyle.BEIGE_OLIVE) {
                CompositionLocalProvider(
                    LocalLayoutDirection provides LayoutDirection.Rtl,
                    LocalDensity provides Density(density = 2f, fontScale = 1.8f)
                ) {
                    Box(modifier = Modifier.size(width = 320.dp, height = 640.dp)) {
                        SettingsScreen(
                            viewModel = viewModel,
                            settings = AppSettings(),
                            onNavigate = { navigatedRoute = it }
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("settings_title").assertIsDisplayed()
        composeRule.onNodeWithTag("theme_dark_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeRule.onNodeWithTag("theme_option_${AppThemeStyle.BLACK_EMERALD.id}")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeRule.onNodeWithTag("settings_open_adhan_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()

        assertEquals("adhan", navigatedRoute)
    }

    @Test
    fun mushafPageView_rendersWahyOrnamentsExactLinesAndZoomedContinuousFlow() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val page556 = com.example.data.model.MushafPage(
            pageNumber = 556,
            ayahs = listOf(
                com.example.data.model.Ayah(
                    globalNumber = 5200,
                    numberInSurah = 1,
                    surahId = 64,
                    surahName = "سُورَةُ التَّغَابُنِ",
                    text = "يُسَبِّحُ لِلَّهِ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ",
                    normalizedText = "يسبح لله ما في السماوات وما في الارض",
                    page = 556,
                    juz = 28,
                    hizbQuarter = 222,
                    hasSajda = false,
                    showBasmalahBefore = true
                )
            ),
            primarySurahName = "سُورَةُ التَّغَابُنِ",
            primarySurahId = 64,
            juz = 28,
            hizbQuarter = 222
        )
        val cacheDir = java.io.File(app.filesDir, "mushaf_cache").apply { mkdirs() }
        val bundledP1 = app.assets.open("p1.ttf").use { it.readBytes() }
        java.io.File(cacheDir, "p556.ttf").writeBytes(bundledP1)
        val qcfData = runBlocking { MushafPageCacheManager(app).getOrLoadPage(556) }
        assertNotNull("Expected QCF page 556 data to load", qcfData)
        val readyState = com.example.ui.screens.QcfPageLoadState.Ready(qcfData!!)

        var fontSize by androidx.compose.runtime.mutableStateOf(22f)

        composeRule.setContent {
            AlDanafTheme(themeStyle = AppThemeStyle.BEIGE_OLIVE) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Box(modifier = Modifier.size(width = 390.dp, height = 780.dp)) {
                        com.example.ui.screens.MushafPageView(
                            page = page556,
                            qcfLoadState = readyState,
                            basmalahQcfFont = null,
                            baseFontSizeSp = fontSize,
                            effectiveFontSizeSp = fontSize,
                            isLandscape = false,
                            isTopBarVisible = true,
                            bookmark = com.example.data.model.QuranBookmark(),
                            activeWirdSpan = null,
                            surahResolver = { "سُورَةُ التَّغَابُنِ" },
                            onAyahTapped = {},
                            onWordTapped = { _, _ -> }
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("mushaf_exact_lines_column").assertIsDisplayed()
        composeRule.onNodeWithTag("surah_banner_64").assertIsDisplayed()
        val ornamentNode = composeRule.onNodeWithTag("mushaf_page_number_ornament")
        ornamentNode.performScrollTo().assertIsDisplayed()
        val pageTextNode = composeRule.onNodeWithTag("mushaf_page_number_text", useUnmergedTree = true)
        pageTextNode.assertIsDisplayed()
        pageTextNode.assertTextEquals("٥٥٦")
        val ornamentBounds = ornamentNode.getUnclippedBoundsInRoot()
        val textBounds = pageTextNode.getUnclippedBoundsInRoot()
        val ornamentCenter = (ornamentBounds.left + ornamentBounds.right) / 2f
        val textCenter = (textBounds.left + textBounds.right) / 2f
        assertTrue(
            "Page number text must sit in the left parchment capsule (textCenter=$textCenter, ornamentCenter=$ornamentCenter)",
            textCenter < ornamentCenter
        )

        // Switch to zoomed mode (> 22.5f) and verify continuous side-by-side RTL FlowRow block renders
        fontSize = 30f
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("mushaf_zoomed_continuous_column").assertIsDisplayed()
        composeRule.onNodeWithTag("mushaf_zoomed_continuous_flow").assertIsDisplayed()
    }

    @Test
    fun quranSettingsSheet_resetExactMushafButtonMeetsTouchTargetAndResetsState() {
        var resetCalled = 0
        var selectedWeight: com.example.data.model.QuranFontWeight? = null
        val zoomedSettings = AppSettings(
            quranReadMode = com.example.data.model.QuranReadMode.AYAT_LIST,
            quranFontSizeSp = 32f
        )

        composeRule.setContent {
            AlDanafTheme(themeStyle = AppThemeStyle.BEIGE_OLIVE) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    com.example.ui.screens.QuranSettingsSheetContent(
                        settings = zoomedSettings,
                        onSelectMode = {},
                        onFontSizeChange = {},
                        onFontWeightChange = { selectedWeight = it },
                        onResetExactMushaf = { resetCalled++ },
                        onClose = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        val resetButton = composeRule.onNodeWithTag("quran_reset_exact_mushaf_button")
        resetButton.performScrollTo().assertIsDisplayed()
        val bounds = resetButton.getUnclippedBoundsInRoot()
        assertTrue("Reset button height >= 48dp", (bounds.bottom - bounds.top) >= 48.dp)

        resetButton.performClick()
        composeRule.waitForIdle()
        assertEquals(1, resetCalled)

        val boldWeightButton = composeRule.onNodeWithTag("quran_font_weight_bold")
        boldWeightButton.performScrollTo().assertIsDisplayed()
        val weightBounds = boldWeightButton.getUnclippedBoundsInRoot()
        assertTrue("Font weight button height >= 48dp", (weightBounds.bottom - weightBounds.top) >= 48.dp)
        boldWeightButton.performClick()
        composeRule.waitForIdle()
        assertEquals(com.example.data.model.QuranFontWeight.BOLD, selectedWeight)
    }

    @Test
    fun mushafPageView_pageOneFatiha_usesUnifiedBasmalah() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val page1 = com.example.data.model.MushafPage(
            pageNumber = 1,
            ayahs = listOf(
                com.example.data.model.Ayah(
                    globalNumber = 1,
                    numberInSurah = 1,
                    surahId = 1,
                    surahName = "سُورَةُ ٱلْفَاتِحَةِ",
                    text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
                    normalizedText = "بسم الله الرحمن الرحيم",
                    page = 1,
                    juz = 1,
                    hizbQuarter = 1,
                    hasSajda = false,
                    showBasmalahBefore = false
                )
            ),
            primarySurahName = "سُورَةُ ٱلْفَاتِحَةِ",
            primarySurahId = 1,
            juz = 1,
            hizbQuarter = 1
        )
        val qcfData = runBlocking { MushafPageCacheManager(app).getOrLoadPage(1) }
        assertNotNull("Expected QCF page 1 data to load", qcfData)
        val readyState = com.example.ui.screens.QcfPageLoadState.Ready(qcfData!!)

        composeRule.setContent {
            AlDanafTheme(themeStyle = AppThemeStyle.BEIGE_OLIVE) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Box(modifier = Modifier.size(width = 390.dp, height = 780.dp)) {
                        com.example.ui.screens.MushafPageView(
                            page = page1,
                            qcfLoadState = readyState,
                            basmalahQcfFont = qcfData.fontFamily,
                            baseFontSizeSp = 22f,
                            effectiveFontSizeSp = 22f,
                            isLandscape = false,
                            isTopBarVisible = true,
                            bookmark = com.example.data.model.QuranBookmark(),
                            activeWirdSpan = null,
                            surahResolver = { "سُورَةُ ٱلْفَاتِحَةِ" },
                            onAyahTapped = {},
                            onWordTapped = { _, _ -> },
                            basmalahQcfTypeface = qcfData.androidTypeface
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("qcf_fatiha_basmalah_joined").assertIsDisplayed()
    }

    @Test
    fun allThemes_haveDistinctAndReadableQuranHighlightPalettes() {
        for (style in AppThemeStyle.entries) {
            val qh = resolveThemePaletteSpec(style).extendedColors.quranHighlights
            val bgs = listOf(qh.playingBg, qh.bookmarkBg, qh.wirdEdgeBg, qh.wirdPageBg)
            assertEquals("Expected 4 distinct highlight backgrounds for $style", 4, bgs.toSet().size)
            val accents = listOf(qh.playingAccent, qh.bookmarkAccent, qh.wirdEdgeAccent)
            assertEquals("Expected 3 distinct highlight accents for $style", 3, accents.toSet().size)
            assertNotEquals("Playing and bookmark must differ for $style", qh.playingBg, qh.bookmarkBg)
            for (bg in bgs) {
                assertTrue(
                    "Highlight alpha must stay gentle for reading in $style (got ${bg.alpha})",
                    bg.alpha in 0.05f..0.25f
                )
            }
        }
    }
}
