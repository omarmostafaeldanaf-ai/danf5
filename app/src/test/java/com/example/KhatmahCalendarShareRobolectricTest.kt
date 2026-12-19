package com.example

import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.OfflineRecitationRepository
import com.example.data.model.AYAH_RECITERS
import com.example.data.model.Ayah
import com.example.data.model.AyahTafsirResult
import com.example.data.model.BookmarkSlot
import com.example.data.model.KhatmahCalculator
import com.example.data.model.KhatmahPlan
import com.example.data.model.OFFLINE_RECITERS
import com.example.data.model.ShareCardPayload
import com.example.data.model.ShareCardTheme
import com.example.data.model.TafsirBook
import com.example.domain.HijriCalendarHelper
import com.example.ui.AyahAudioUiState
import com.example.ui.AyahTafsirUiState
import com.example.ui.components.AyahDetailSheetContent
import com.example.ui.components.ShareCardRenderer
import com.example.ui.theme.AlDanafTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KhatmahCalendarShareRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `khatmah calculator computes pages quarters and completion accurately`() {
        val plan30 = KhatmahPlan(
            isActive = true,
            targetDays = 30,
            currentPage = 1,
            completedDaysCount = 0
        )
        val summary30 = KhatmahCalculator.computeDailyTarget(plan30, "2026-12-15")
        assertEquals(1, summary30.todayFromPage)
        assertEquals(21, summary30.todayToPage)
        assertEquals(21, summary30.dailyPagesCount)
        assertEquals(8, summary30.dailyQuartersCount)
        assertEquals(604, summary30.remainingPages)
        assertEquals(0, summary30.progressPercent)

        val midPlan = KhatmahPlan(
            isActive = true,
            targetDays = 15,
            currentPage = 303,
            completedDaysCount = 7,
            lastCompletedDayKey = "2026-12-15"
        )
        val midSummary = KhatmahCalculator.computeDailyTarget(midPlan, "2026-12-15")
        assertEquals(303, midSummary.todayFromPage)
        assertEquals(343, midSummary.todayToPage)
        assertTrue(midSummary.isTodayDone)
        assertEquals(50, midSummary.progressPercent)
    }

    @Test
    fun `hijri calendar helper generates month grid with white days and upcoming events`() {
        val ramadan = HijriCalendarHelper.buildHijriMonth(
            hijriYear = 1448,
            hijriMonth = 9,
            todayCalendar = Calendar.getInstance(),
            dayOffset = 0
        )
        assertEquals("رمضان", ramadan.monthNameAr)
        assertTrue(ramadan.days.size in 29..30)
        assertEquals(3, ramadan.days.count { it.isWhiteDay })
        assertNotNull(ramadan.days.firstOrNull { it.hijriDay == 1 }?.event)
        assertNotNull(ramadan.days.firstOrNull { it.hijriDay == 27 }?.event)

        val upcoming = HijriCalendarHelper.getUpcomingEvents(Calendar.getInstance(), 0, limit = 6)
        assertTrue(upcoming.isNotEmpty())
        for (i in 1 until upcoming.size) {
            assertTrue(upcoming[i].daysRemaining >= upcoming[i - 1].daysRemaining)
        }
    }

    @Test
    fun `share card renderer produces valid bitmaps for ayah and hadith`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()

        val ayahBmp = ShareCardRenderer.renderCardBitmap(
            context = ctx,
            payload = ShareCardPayload.AyahCard(
                surahName = "سُورَةُ الرَّعْدِ",
                ayahNumber = 28,
                ayahText = "أَلَا بِذِكْرِ ٱللَّهِ تَطْمَئِنُّ ٱلْقُلُوبُ",
                juz = 13,
                page = 252,
                tafsirBookName = "السعدي",
                tafsirText = "بذكر الله تطمئن قلوب المؤمنين وتزول وحشتها"
            ),
            theme = ShareCardTheme.HERITAGE_BEIGE,
            includeSecondaryNote = true
        )
        assertEquals(1080, ayahBmp.width)
        assertTrue(ayahBmp.height >= 1120)

        val hadithBmp = ShareCardRenderer.renderCardBitmap(
            context = ctx,
            payload = ShareCardPayload.HadithCard(
                titleAr = "إنما الأعمال بالنيات",
                matnAr = "إنما الأعمال بالنيات، وإنما لكل امرئ ما نوى",
                narratorAr = "عمر بن الخطاب رضي الله عنه",
                bookAr = "صحيح البخاري",
                rulingAr = "صحيح",
                explanationAr = "النية شرط في صحة كل عمل وقبوله عند الله"
            ),
            theme = ShareCardTheme.ROYAL_EMERALD,
            includeSecondaryNote = true
        )
        assertEquals(1080, hadithBmp.width)
        assertTrue(hadithBmp.height >= 1120)
    }

    @Test
    fun `offline recitation repository formats urls and detects stored mp3s`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val reciter = OFFLINE_RECITERS.first()
        val urls = reciter.buildSurahDownloadUrls(1)
        assertTrue(urls.first().endsWith("/001.mp3"))
        assertTrue(urls.any { it.contains("cdn.islamic.network") && it.endsWith("/1.mp3") })

        val repo = OfflineRecitationRepository(ctx)
        val key = repo.keyFor(reciter.id, 114)
        assertEquals("${reciter.id}:114", key)

        val dir = File(ctx.filesDir, "offline_recitations/${reciter.id}").apply { mkdirs() }
        val dummyMp3 = File(dir, "s114.mp3")
        dummyMp3.writeBytes(ByteArray(8_192) { 1 })
        try {
            assertNotNull(repo.getDownloadedFile(reciter.id, 114))
            assertTrue(repo.countDownloadedForReciter(reciter.id) >= 1)
        } finally {
            repo.deleteSurah(reciter.id, 114)
        }
    }

    @Test
    fun `ayah detail sheet supports share card and multi bookmark slots`() {
        val sampleAyah = Ayah(
            globalNumber = 7,
            numberInSurah = 7,
            surahId = 1,
            surahName = "سورة الفاتحة",
            text = "صِرَٰطَ ٱلَّذِينَ أَنْعَمْتَ عَلَيْهِمْ",
            normalizedText = "صراط الذين انعمت عليهم",
            page = 1,
            juz = 1,
            hizbQuarter = 1,
            hasSajda = false,
            showBasmalahBefore = false
        )

        var sharedTriggered = false
        var selectedSlot: BookmarkSlot? = null

        composeRule.setContent {
            AlDanafTheme {
                AyahDetailSheetContent(
                    ayah = sampleAyah,
                    isBookmarked = false,
                    selectedTafsirBook = TafsirBook.IBN_KATHIR,
                    tafsirUiState = AyahTafsirUiState(
                        result = AyahTafsirResult(
                            book = TafsirBook.IBN_KATHIR,
                            surahId = 1,
                            ayahNumber = 7,
                            text = "صراط المنعم عليهم من النبيين والصديقين"
                        )
                    ),
                    selectedReciter = AYAH_RECITERS.first(),
                    audioUiState = AyahAudioUiState(),
                    onSelectTafsirBook = {},
                    onRetryTafsir = {},
                    onSelectReciter = {},
                    onToggleAudio = {},
                    onBookmarkAyah = {},
                    onBookmarkSlot = { selectedSlot = it },
                    onShareAsCard = { sharedTriggered = true },
                    onCopiedFeedback = {},
                    onClose = {}
                )
            }
        }

        composeRule.onNodeWithTag("ayah_sheet_share_card_button").performClick()
        assertTrue(sharedTriggered)

        composeRule.onNodeWithTag("ayah_slot_wird").performClick()
        assertEquals(BookmarkSlot.WIRD, selectedSlot)
    }

    @Test
    fun `quran repository resolves exact wird ayah boundaries and counts`() = kotlinx.coroutines.runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val repo = com.example.data.local.QuranRepository(ctx)
        repo.ensureLoaded()

        val span = repo.resolveWirdAyahSpan(1, 5)
        assertNotNull(span)
        span!!
        assertEquals(1, span.startSurahId)
        assertEquals(1, span.startAyahNumber)
        assertEquals(2, span.endSurahId)
        assertTrue(span.endAyahNumber >= 20)
        assertTrue(span.totalAyahsCount >= 25)
        assertTrue(span.isWirdStartAyah(1, 1))
        assertTrue(span.isWirdEndAyah(span.endSurahId, span.endAyahNumber))
        assertTrue(span.isAyahInWird(2, 1, 2))
        assertTrue(!span.isAyahInWird(3, 1, 50))
    }

    private fun waitForCondition(timeoutMs: Long = 10_000L, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            if (condition()) return
            Thread.sleep(25)
        }
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        assertTrue("Condition timed out after ${timeoutMs}ms", condition())
    }

    @Test
    fun `khatmah screen displays wird ayahs and supports canceling active khatmah`() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val store = androidx.lifecycle.ViewModelStore()
        val viewModel = androidx.lifecycle.ViewModelProvider(
            store,
            androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.getInstance(app)
        )[com.example.ui.MainViewModel::class.java]

        try {
            viewModel.startKhatmahPlan(30, 1)

            waitForCondition(15_000) {
                viewModel.khatmahPlan.value.isActive && viewModel.isQuranLoaded.value
            }

            composeRule.setContent {
                AlDanafTheme {
                    com.example.ui.screens.KhatmahScreen(
                        viewModel = viewModel,
                        onOpenQuranPage = {},
                        onBack = {}
                    )
                }
            }
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("khatmah_wird_ayahs_box").assertExists()
            composeRule.onNodeWithTag("khatmah_cancel_button").performScrollTo().assertExists().performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("khatmah_confirm_cancel_button").assertExists().performClick()
            waitForCondition(10_000) { !viewModel.khatmahPlan.value.isActive }
            assertTrue(!viewModel.khatmahPlan.value.isActive)
        } finally {
            store.clear()
        }
    }

    @Test
    fun `settings screen shows all six theme palettes and applies selected theme`() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val store = androidx.lifecycle.ViewModelStore()
        val viewModel = androidx.lifecycle.ViewModelProvider(
            store,
            androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.getInstance(app)
        )[com.example.ui.MainViewModel::class.java]

        try {
            val specs = com.example.data.model.AppThemeStyle.entries.map {
                com.example.ui.theme.resolveThemePaletteSpec(it)
            }
            assertEquals(6, specs.size)
            assertEquals(3, specs.count { !it.style.isDark })
            assertEquals(3, specs.count { it.style.isDark })
            assertEquals(6, specs.map { it.colorScheme.primary }.toSet().size)

            composeRule.setContent {
                val currentSettings = com.example.data.model.AppSettings(
                    themeStyle = com.example.data.model.AppThemeStyle.ROYAL_NAVY_GOLD,
                    isDarkMode = true
                )
                AlDanafTheme(themeStyle = currentSettings.themeStyle) {
                    com.example.ui.screens.SettingsScreen(
                        viewModel = viewModel,
                        settings = currentSettings,
                        onNavigate = {}
                    )
                }
            }
            composeRule.waitForIdle()

            com.example.data.model.AppThemeStyle.entries.forEach { style ->
                composeRule.onNodeWithTag("theme_option_${style.id}").assertExists()
            }
            composeRule.onNodeWithTag("theme_option_mecca_burgundy").performScrollTo().performClick()
            waitForCondition(10_000) {
                viewModel.settings.value.themeStyle == com.example.data.model.AppThemeStyle.MECCA_BURGUNDY
            }
        } finally {
            store.clear()
        }
    }
}
