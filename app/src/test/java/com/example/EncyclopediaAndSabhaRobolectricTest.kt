package com.example

import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.HadithRepository
import com.example.data.model.AYAH_RECITERS
import com.example.data.model.Ayah
import com.example.data.model.AyahTafsirResult
import com.example.data.model.HadithAuthenticity
import com.example.data.model.HadithCollection
import com.example.data.model.TafsirBook
import com.example.data.model.classifyHadithAuthenticity
import com.example.data.model.splitSanadAndMatn
import com.example.ui.AyahAudioUiState
import com.example.ui.AyahTafsirUiState
import com.example.ui.components.AyahDetailSheetContent
import com.example.ui.components.RealisticMovingBeadsSabha
import com.example.ui.components.SabhaMaterialStyle
import com.example.ui.theme.AlDanafTheme
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EncyclopediaAndSabhaRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `splitSanadAndMatn separates chain from prophetic text`() {
        val raw = "حدثنا الحميدي قال حدثنا سفيان قال سمعت عمر بن الخطاب يقول: \"إنما الأعمال بالنيات وإنما لكل امرئ ما نوى\""
        val (sanad, matn) = splitSanadAndMatn(raw)
        assertTrue(sanad.contains("الحميدي"))
        assertTrue(matn.startsWith("إنما الأعمال بالنيات"))
    }

    @Test
    fun `classifyHadithAuthenticity handles Arabic gradings accurately`() {
        assertEquals(HadithAuthenticity.SAHIH, classifyHadithAuthenticity("صحيح (متفق عليه)"))
        assertEquals(HadithAuthenticity.HASAN, classifyHadithAuthenticity("حديث حسن غريب"))
        assertEquals(HadithAuthenticity.DAIF, classifyHadithAuthenticity("إسناده ضعيف"))
    }

    @Test
    fun `hadith repository search returns multi-narrator cluster from seed when offline`() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val repo = HadithRepository(ctx)
        val instant = repo.searchInstantLocal("الأعمال بالنيات", HadithCollection.ALL)
        assertTrue(instant.clusters.isNotEmpty())
        val result = repo.searchHadiths("الأعمال بالنيات", HadithCollection.ALL)
        assertTrue(result.clusters.isNotEmpty())
        val niyyah = result.clusters.first()
        assertTrue(niyyah.narrations.size >= 4)
        assertTrue(niyyah.narrations.any { it.collectionId == "bukhari" && it.isnadChainAr.isNotBlank() })
        assertTrue(niyyah.narrations.any { it.collectionId == "muslim" && it.rulingAr.contains("صحيح") })
        assertTrue(niyyah.explanationAr.isNotBlank())
    }

    @Test
    fun `tafsir models and ayah reciter URLs format correctly`() {
        assertEquals(6, TafsirBook.entries.size)
        val alafasy = AYAH_RECITERS.first()
        assertEquals(
            "https://everyayah.com/data/Alafasy_128kbps/002255.mp3",
            alafasy.buildPrimaryUrl(2, 255)
        )
        assertEquals(
            "https://cdn.islamic.network/quran/audio/128/ar.alafasy/262.mp3",
            alafasy.buildBackupUrl(262)
        )
    }

    @Test
    fun `realistic moving beads sabha advances count and switches material`() {
        var count = 3
        var selectedStyle = SabhaMaterialStyle.EMERALD_JADE

        composeRule.setContent {
            AlDanafTheme {
                RealisticMovingBeadsSabha(
                    currentCount = count,
                    targetPerCycle = 33,
                    materialStyle = selectedStyle,
                    onSelectMaterial = { selectedStyle = it },
                    onAdvanceBead = { count++ }
                )
            }
        }

        composeRule.onNodeWithTag("tasbeeh_tap_circle").performClick()
        assertEquals(4, count)

        composeRule.onNodeWithTag("sabha_material_wood").performClick()
        assertEquals(SabhaMaterialStyle.OLIVE_WOOD, selectedStyle)
    }

    @Test
    fun `ayah detail sheet exposes audio, tafsir switcher, and explicit bookmark button`() {
        val sampleAyah = Ayah(
            globalNumber = 1,
            numberInSurah = 1,
            surahId = 1,
            surahName = "سورة الفاتحة",
            text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
            normalizedText = "بسم الله الرحمن الرحيم",
            page = 1,
            juz = 1,
            hizbQuarter = 1,
            hasSajda = false,
            showBasmalahBefore = false
        )

        var bookmarked = false
        var playedAudio = false
        var chosenBook = TafsirBook.IBN_KATHIR

        composeRule.setContent {
            AlDanafTheme {
                AyahDetailSheetContent(
                    ayah = sampleAyah,
                    isBookmarked = bookmarked,
                    selectedTafsirBook = chosenBook,
                    tafsirUiState = AyahTafsirUiState(
                        isLoading = false,
                        result = AyahTafsirResult(
                            book = TafsirBook.IBN_KATHIR,
                            surahId = 1,
                            ayahNumber = 1,
                            text = "تفسير الآية الكريمة من ابن كثير"
                        )
                    ),
                    selectedReciter = AYAH_RECITERS.first(),
                    audioUiState = AyahAudioUiState(),
                    onSelectTafsirBook = { chosenBook = it },
                    onRetryTafsir = {},
                    onSelectReciter = {},
                    onToggleAudio = { playedAudio = true },
                    onBookmarkAyah = { bookmarked = true },
                    onCopiedFeedback = {},
                    onClose = {}
                )
            }
        }

        composeRule.onNodeWithTag("ayah_sheet_bookmark_button").performClick()
        assertTrue(bookmarked)

        composeRule.onNodeWithTag("ayah_sheet_play_audio_button").performClick()
        assertTrue(playedAudio)

        composeRule.onNodeWithTag("tafsir_book_ar-tafseer-al-saddi").performClick()
        assertEquals(TafsirBook.SAADI, chosenBook)
    }
}
