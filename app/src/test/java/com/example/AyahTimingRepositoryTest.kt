package com.example

import com.example.data.local.AyahTimingRepository
import com.example.data.model.AYAH_RECITERS
import com.example.data.model.OFFLINE_RECITERS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AyahTimingRepositoryTest {

    @Test
    fun unifiedReciters_matchOfflineAndAyahLists() {
        assertEquals(9, OFFLINE_RECITERS.size)
        assertEquals(OFFLINE_RECITERS.map { it.id }, AYAH_RECITERS.map { it.id })
        OFFLINE_RECITERS.forEach { reciter ->
            assertTrue("readId must be > 0 for ${reciter.id}", reciter.mp3QuranReadId > 0)
            assertTrue(
                "stream URL must use cdn.mp3quran.net for ${reciter.id}",
                reciter.buildSurahStreamUrl(1).startsWith("https://cdn.mp3quran.net/audio/")
            )
            assertTrue(reciter.buildSurahStreamUrl(1).endsWith("/001.mp3"))
        }
        val abdulbasit = OFFLINE_RECITERS.first { it.id == "abdulbasit" }
        assertEquals(53, abdulbasit.mp3QuranReadId)
        assertTrue(abdulbasit.mp3QuranServerBase.endsWith("/r3"))

        val hatem = AYAH_RECITERS.first { it.id == "hatem_waer" }
        assertNull(hatem.buildPrimaryUrl(1, 1))
        assertNotNull(hatem.buildSurahStreamUrl(1))
    }

    @Test
    fun parseTimingsJson_filtersBasmalahZeroAndSorts() {
        val raw = """
            [
              {"ayah": 0, "start_time": 0, "end_time": 4200},
              {"ayah": 2, "start_time": 9500, "end_time": 15200},
              {"ayah": 1, "start_time": 4200, "end_time": 9500},
              {"ayah": -1, "start_time": 0, "end_time": 100}
            ]
        """.trimIndent()

        val parsed = AyahTimingRepository.parseTimingsJson(raw)
        assertEquals(2, parsed.size)
        assertEquals(1, parsed[0].ayahNumber)
        assertEquals(4200L, parsed[0].startMs)
        assertEquals(2, parsed[1].ayahNumber)
        assertEquals(9500L, parsed[1].startMs)
    }

    @Test
    fun findAyahAtPosition_handlesBoundariesAndEmpty() {
        assertNull(AyahTimingRepository.findAyahAtPosition(emptyList(), 1000L))
        val raw = """
            [
              {"ayah": 1, "start_time": 3000, "end_time": 8000},
              {"ayah": 2, "start_time": 8001, "end_time": 14000},
              {"ayah": 3, "start_time": 14001, "end_time": 20000}
            ]
        """.trimIndent()
        val segments = AyahTimingRepository.parseTimingsJson(raw)

        assertEquals(1, AyahTimingRepository.findAyahAtPosition(segments, 0L)?.ayahNumber)
        assertEquals(1, AyahTimingRepository.findAyahAtPosition(segments, 5000L)?.ayahNumber)
        assertEquals(2, AyahTimingRepository.findAyahAtPosition(segments, 8001L)?.ayahNumber)
        assertEquals(2, AyahTimingRepository.findAyahAtPosition(segments, 13999L)?.ayahNumber)
        assertEquals(3, AyahTimingRepository.findAyahAtPosition(segments, 14001L)?.ayahNumber)
        assertEquals(3, AyahTimingRepository.findAyahAtPosition(segments, 99999L)?.ayahNumber)
    }
}
