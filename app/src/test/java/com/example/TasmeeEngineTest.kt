package com.example

import com.example.data.model.Ayah
import com.example.data.model.normalizeArabicForSearch
import com.example.tasmee.AVAILABLE_WHISPER_OFFLINE_MODELS
import com.example.tasmee.MutashabihatCatalog
import com.example.tasmee.TasmeeAudioRecorder
import com.example.tasmee.TasmeeEngine
import com.example.tasmee.TasmeeWordStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TasmeeEngineTest {

    private fun ayah(surahId: Int, surahName: String, num: Int, text: String, page: Int = 1): Ayah = Ayah(
        globalNumber = surahId * 100 + num,
        numberInSurah = num,
        surahId = surahId,
        surahName = surahName,
        text = text,
        normalizedText = normalizeArabicForSearch(text),
        page = page,
        juz = 1,
        hizbQuarter = 1,
        hasSajda = false,
        showBasmalahBefore = false
    )

    private val sampleAyahs = listOf(
        ayah(1, "سُورَةُ ٱلْفَاتِحَةِ", 1, "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ", 1),
        ayah(1, "سُورَةُ ٱلْفَاتِحَةِ", 2, "ٱلْحَمْدُ لِلَّهِ رَبِّ ٱلْعَٰلَمِينَ", 1),
        ayah(1, "سُورَةُ ٱلْفَاتِحَةِ", 3, "ٱلرَّحْمَٰنِ ٱلرَّحِيمِ", 1),
        ayah(2, "سُورَةُ البَقَرَةِ", 2, "ذَٰلِكَ ٱلْكِتَٰبُ لَا رَيْبَ فِيهِ هُدًى لِّلْمُتَّقِينَ", 2),
        ayah(37, "سُورَةُ الصَّافَّاتِ", 182, "وَٱلْحَمْدُ لِلَّهِ رَبِّ ٱلْعَٰلَمِينَ", 452),
        ayah(10, "سُورَةُ يُونُسَ", 65, "وَلَا يَحْزُنكَ قَوْلُهُمْ", 216),
        ayah(36, "سُورَةُ يسٓ", 76, "فَلَا يَحْزُنكَ قَوْلُهُمْ", 445),
        ayah(112, "سُورَةُ الإِخۡلَاصِ", 1, "قُلْ هُوَ ٱللَّهُ أَحَدٌ", 604)
    )

    @Test
    fun wordsMatch_handlesDiacriticsAndUthmaniOrthography_whileKeepingWawVsFaStrict() {
        assertTrue(TasmeeEngine.wordsMatch("الحمد", "ٱلْحَمْدُ"))
        assertTrue(TasmeeEngine.wordsMatch("العالمين", "ٱلْعَٰلَمِينَ"))
        assertTrue(TasmeeEngine.wordsMatch("الرحمن", "ٱلرَّحْمَٰنِ"))
        assertTrue(TasmeeEngine.wordsMatch("الكتاب", "ٱلْكِتَٰبُ"))
        assertFalse("Must distinguish ولا vs فلا", TasmeeEngine.wordsMatch("ولا", "فلا"))
    }

    @Test
    fun autoDetectStart_findsCorrectSurahPageAndAyah_andSkipsLeadingBasmalah() {
        val baqarah = TasmeeEngine.autoDetectStart("ذلك الكتاب لا ريب فيه", sampleAyahs)
        assertNotNull(baqarah)
        assertEquals(2, baqarah!!.surahId)
        assertEquals(2, baqarah.startAyahNumber)
        assertEquals(2, baqarah.page)

        val ikhlasWithBasmalah = TasmeeEngine.autoDetectStart(
            "بسم الله الرحمن الرحيم قل هو الله أحد",
            sampleAyahs
        )
        assertNotNull(ikhlasWithBasmalah)
        assertEquals(112, ikhlasWithBasmalah!!.surahId)
        assertEquals(1, ikhlasWithBasmalah.startAyahNumber)
        assertEquals(604, ikhlasWithBasmalah.page)
    }

    @Test
    fun processTranscriptChunk_advancesMatchedWordsAndPausesOnMistakeWithMutashabihat() {
        val yasinAyah = listOf(sampleAyahs.first { it.surahId == 36 })
        val words = TasmeeEngine.tokenizeAyahs(yasinAyah)

        // Recite "ولا" instead of "فلا" -> classic mutashabiha mistake!
        val outcome = TasmeeEngine.processTranscriptChunk(
            words = words,
            startWordIndex = 0,
            spokenTranscript = "ولا يحزنك قولهم",
            allAyahs = sampleAyahs
        )
        assertNotNull("Expected mistake on ولا vs فلا", outcome.mistake)
        assertEquals(0, outcome.mistake!!.wordIndex)
        assertEquals(TasmeeWordStatus.MISTAKE, outcome.updatedWords[0].status)
        assertTrue("Expected mutashabihat entries for Yasin 36:76", outcome.mistake.mutashabihatCount >= 2)
        assertFalse(outcome.completed)

        // Recite correctly -> completes cleanly
        val okOutcome = TasmeeEngine.processTranscriptChunk(
            words = words,
            startWordIndex = 0,
            spokenTranscript = "فلا يحزنك قولهم",
            allAyahs = sampleAyahs
        )
        assertEquals(null, okOutcome.mistake)
        assertTrue(okOutcome.completed)
        assertTrue(okOutcome.updatedWords.all { it.status == TasmeeWordStatus.MATCHED })
    }

    @Test
    fun mutashabihatCatalog_resolvesCuratedGroupEntries() {
        val entries = MutashabihatCatalog.findForAyah(1, 2, sampleAyahs)
        assertTrue("Expected Al-Fatiha 1:2 to link to As-Saffat 37:182", entries.size >= 2)
        assertTrue(entries.any { it.isCurrent && it.ayah.surahId == 1 && it.ayah.numberInSurah == 2 })
        assertTrue(entries.any { !it.isCurrent && it.ayah.surahId == 37 && it.ayah.numberInSurah == 182 })
    }

    @Test
    fun wavEncoder_writesValidRiffWaveHeader() {
        val pcm = ByteArray(3200) { 0x11 }
        val wav = TasmeeAudioRecorder.encodePcm16ToWav(pcm)
        assertEquals(44 + pcm.size, wav.size)
        assertEquals("RIFF", String(wav, 0, 4, Charsets.US_ASCII))
        assertEquals("WAVE", String(wav, 8, 4, Charsets.US_ASCII))
        assertEquals("fmt ", String(wav, 12, 4, Charsets.US_ASCII))
        assertEquals("data", String(wav, 36, 4, Charsets.US_ASCII))
    }

    @Test
    fun offlineModels_exposeVerifiedSizesInMb() {
        assertTrue(AVAILABLE_WHISPER_OFFLINE_MODELS.isNotEmpty())
        assertTrue(AVAILABLE_WHISPER_OFFLINE_MODELS.all { it.expectedSizeBytes > 50_000_000L })
        assertTrue(AVAILABLE_WHISPER_OFFLINE_MODELS.all { it.downloadUrl.startsWith("https://huggingface.co/") })
    }
}
