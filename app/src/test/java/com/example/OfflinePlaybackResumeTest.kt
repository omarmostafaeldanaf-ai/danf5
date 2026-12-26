package com.example

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.OfflineRecitationRepository
import com.example.data.local.formatAudioDurationAr
import com.example.data.model.AppThemeStyle
import com.example.ui.OfflineSurahPlaybackState
import com.example.ui.screens.OfflineSurahPlayerContent
import com.example.ui.theme.AlDanafTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xhdpi")
class OfflinePlaybackResumeTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun savedPlaybackPosition_persistsAcrossRepoRecreation() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo1 = OfflineRecitationRepository(app)
        repo1.savePlaybackPosition("alafasy", 2, positionMs = 125_000L, durationMs = 600_000L)

        val repo2 = OfflineRecitationRepository(app)
        assertEquals(125_000L, repo2.getSavedPlaybackPosition("alafasy", 2))
        assertEquals(0L, repo2.getSavedPlaybackPosition("husary", 2))

        // Cleanup
        repo2.clearPlaybackPosition("alafasy", 2)
    }

    @Test
    fun savedPlaybackPosition_ignoresStartAndClearsNearEnd() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = OfflineRecitationRepository(app)

        repo.savePlaybackPosition("alafasy", 18, positionMs = 1_500L, durationMs = 300_000L)
        assertEquals(0L, repo.getSavedPlaybackPosition("alafasy", 18))

        repo.savePlaybackPosition("alafasy", 18, positionMs = 95_000L, durationMs = 300_000L)
        assertEquals(95_000L, repo.getSavedPlaybackPosition("alafasy", 18))

        repo.savePlaybackPosition("alafasy", 18, positionMs = 298_500L, durationMs = 300_000L)
        assertEquals(0L, repo.getSavedPlaybackPosition("alafasy", 18))
    }

    @Test
    fun deleteSurahAndReciter_clearsSavedPositions() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = OfflineRecitationRepository(app)
        repo.savePlaybackPosition("minshawi", 1, positionMs = 45_000L, durationMs = 120_000L)
        repo.savePlaybackPosition("minshawi", 36, positionMs = 80_000L, durationMs = 900_000L)

        repo.deleteSurah("minshawi", 1)
        assertEquals(0L, repo.getSavedPlaybackPosition("minshawi", 1))
        assertEquals(80_000L, repo.getSavedPlaybackPosition("minshawi", 36))

        repo.deleteAllForReciter("minshawi")
        assertEquals(0L, repo.getSavedPlaybackPosition("minshawi", 36))
    }

    @Test
    fun formatAudioDurationAr_formatsMinutesAndHoursInArabicDigits() {
        assertEquals("٠٠:٠٠", formatAudioDurationAr(0L))
        assertEquals("٠٢:٠٥", formatAudioDurationAr(125_000L))
        assertEquals("١:٠٢:٠٥", formatAudioDurationAr(3_725_000L))
    }

    @Test
    fun offlineSurahPlayerContent_displaysMetadataTimelineAndTriggersControls() {
        var playPauseClicks = 0
        var backClicks = 0
        val state = OfflineSurahPlaybackState(
            reciterId = "alafasy",
            surahId = 18,
            surahName = "سُورَةُ الكَهْفِ",
            reciterName = "مشاري العفاسي",
            revelationTypeAr = "مكية",
            ayahCount = 110,
            isOfflineFile = true,
            isPlaying = true,
            positionMs = 185_000L,
            durationMs = 2_400_000L,
            isResumedFromSaved = true
        )

        composeRule.setContent {
            AlDanafTheme(themeStyle = AppThemeStyle.BEIGE_OLIVE) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Box(modifier = Modifier.size(width = 390.dp, height = 844.dp)) {
                        OfflineSurahPlayerContent(
                            state = state,
                            onBack = { backClicks++ },
                            onTogglePlayPause = { playPauseClicks++ },
                            onSeekTo = {},
                            onSkipBack = {},
                            onSkipForward = {},
                            onRestart = {},
                            onStop = {}
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("offline_player_surah_name").assertIsDisplayed()
        composeRule.onNodeWithTag("offline_player_reciter_name").assertIsDisplayed()
        composeRule.onNodeWithTag("offline_player_resumed_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("offline_player_timeline").assertIsDisplayed()
        composeRule.onNodeWithTag("offline_player_play_pause").performClick()
        composeRule.onNodeWithTag("offline_player_back_button").performClick()

        assertEquals(1, playPauseClicks)
        assertEquals(1, backClicks)
    }
}
