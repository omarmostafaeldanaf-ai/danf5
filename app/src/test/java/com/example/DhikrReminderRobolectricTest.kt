package com.example

import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.BUILTIN_DHIKR_REMINDER_PHRASES
import com.example.data.model.DhikrReminderCategory
import com.example.data.model.DhikrReminderConfig
import com.example.data.model.DhikrReminderEngine
import com.example.data.model.DhikrReminderMode
import com.example.data.model.DhikrReminderPhrase
import com.example.dhikr.DhikrAudioRepository
import com.example.dhikr.DhikrAudioSource
import com.example.dhikr.DhikrPlaybackService
import com.example.dhikr.DhikrReminderReceiver
import com.example.dhikr.DhikrReminderScheduler
import com.example.dhikr.DhikrReminderStore
import com.example.dhikr.DhikrVoiceSpeaker
import com.example.ui.MainViewModel
import com.example.ui.screens.DhikrReminderScreen
import com.example.ui.theme.AlDanafTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DhikrReminderRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @After
    fun tearDown() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        DhikrPlaybackService.stopSpeaking(context)
        DhikrReminderScheduler.cancel(context)
        DhikrReminderStore.clearForTests(context)
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
    }

    @Test
    fun catalog_hasRichVarietyAndUniqueIds() {
        assertTrue(BUILTIN_DHIKR_REMINDER_PHRASES.size >= 20)
        val ids = BUILTIN_DHIKR_REMINDER_PHRASES.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(ids.contains("salawat_short"))
        assertTrue(ids.contains("istighfar_azim"))
        assertTrue(ids.contains("hawqala"))
        assertTrue(ids.contains("subhan_bihamdihi_azim"))
    }

    @Test
    fun engine_singleAndSequentialRotationWorkAccurately() {
        val singleCfg = DhikrReminderConfig(
            isEnabled = true,
            intervalMinutes = 15,
            mode = DhikrReminderMode.SINGLE,
            singleDhikrId = "salawat_short"
        )
        val now = 1_000_000L
        val singleRes = DhikrReminderEngine.fireAndAdvance(singleCfg, now)
        assertEquals("salawat_short", singleRes.phraseToDisplay.id)
        assertEquals(now + 15 * 60_000L, singleRes.updatedConfig.nextTriggerAtMillis)
        assertEquals(0, singleRes.updatedConfig.nextStepIndex)

        val seqCfg = DhikrReminderConfig(
            isEnabled = true,
            intervalMinutes = 15,
            mode = DhikrReminderMode.SEQUENCE,
            sequenceDhikrIds = listOf("salawat_short", "istighfar_azim", "hawqala"),
            nextStepIndex = 0
        )
        val step1 = DhikrReminderEngine.fireAndAdvance(seqCfg, now)
        assertEquals("salawat_short", step1.phraseToDisplay.id)
        assertEquals(1, step1.updatedConfig.nextStepIndex)

        val step2 = DhikrReminderEngine.fireAndAdvance(step1.updatedConfig, now + 900_000L)
        assertEquals("istighfar_azim", step2.phraseToDisplay.id)
        assertEquals(2, step2.updatedConfig.nextStepIndex)

        val step3 = DhikrReminderEngine.fireAndAdvance(step2.updatedConfig, now + 1_800_000L)
        assertEquals("hawqala", step3.phraseToDisplay.id)
        assertEquals(0, step3.updatedConfig.nextStepIndex) // loops back cleanly
    }

    @Test
    fun receiver_postsNotificationAdvancesSequenceAndSupportsPauseAction() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val cfg = DhikrReminderStore.save(
            context,
            DhikrReminderConfig(
                isEnabled = true,
                intervalMinutes = 15,
                mode = DhikrReminderMode.SEQUENCE,
                sequenceDhikrIds = listOf("salawat_short", "istighfar_azim", "hawqala"),
                nextStepIndex = 0
            )
        )
        assertTrue(DhikrReminderScheduler.scheduleNext(context, cfg))

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        assertTrue(Shadows.shadowOf(alarmManager).scheduledAlarms.isNotEmpty())

        // Fire 1st reminder — verify notification posted AND spoken service started with normalized phrase
        val appShadow = Shadows.shadowOf(context)
        appShadow.clearStartedServices()
        DhikrReminderReceiver().onReceive(context, Intent(context, DhikrReminderReceiver::class.java))
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val firstNotif = Shadows.shadowOf(nm).getNotification(DhikrReminderReceiver.NOTIFICATION_ID)
        assertNotNull(firstNotif)
        assertEquals(1, DhikrReminderStore.load(context).nextStepIndex)
        val speakIntent = appShadow.nextStartedService
        assertNotNull(speakIntent)
        assertEquals(DhikrPlaybackService.ACTION_SPEAK, speakIntent.action)
        assertEquals("salawat_short", speakIntent.getStringExtra(DhikrPlaybackService.EXTRA_PHRASE_ID))
        assertTrue(speakIntent.getStringExtra(DhikrPlaybackService.EXTRA_TEXT).orEmpty().contains("مُحَمَّد"))

        // Fire 2nd reminder
        DhikrReminderReceiver().onReceive(context, Intent(context, DhikrReminderReceiver::class.java))
        assertEquals(2, DhikrReminderStore.load(context).nextStepIndex)

        // Disable voiceEnabled and verify scheduled firing skips speech service
        DhikrReminderStore.update(context) { it.copy(voiceEnabled = false) }
        appShadow.clearStartedServices()
        DhikrReminderReceiver().onReceive(context, Intent(context, DhikrReminderReceiver::class.java))
        val skippedVoiceIntent = appShadow.nextStartedService
        assertEquals(null, skippedVoiceIntent)

        // Trigger pause action
        val pauseIntent = Intent(context, DhikrReminderReceiver::class.java).apply {
            action = DhikrReminderReceiver.ACTION_PAUSE_DHIKR_REMINDERS
        }
        DhikrReminderReceiver().onReceive(context, pauseIntent)
        assertFalse(DhikrReminderStore.load(context).isEnabled)
    }

    @Test
    fun voiceSpeaker_normalizesArabicSymbolsAndTracksSpokenText() {
        val prepared = DhikrVoiceSpeaker.prepareTextForSpeech("الصلاة على النبي ﷺ • تسبيح ۝")
        assertTrue(prepared.contains("صلى الله عليه وسلم"))
        assertFalse(prepared.contains("ﷺ"))
        assertFalse(prepared.contains("•"))
        assertFalse(prepared.contains("۝"))
    }

    @Test
    fun audioRepository_resolvesBundledCachedRemoteAndCustomSourcesCorrectly() {
        val context = ApplicationProvider.getApplicationContext<Application>()

        // 1. Core bundled Sheikh MP3 resolves to BundledRaw
        val salawat = BUILTIN_DHIKR_REMINDER_PHRASES.first { it.id == "salawat_short" }
        val bundledSource = DhikrAudioRepository.resolvePlaybackSource(context, salawat)
        assertTrue(bundledSource is DhikrAudioSource.BundledRaw)
        assertTrue(DhikrAudioRepository.isAvailableOffline(context, salawat))

        // 2. Non-bundled Sheikh MP3 resolves to RemoteStream, then promotes to CachedFile once cached
        val sayyid = BUILTIN_DHIKR_REMINDER_PHRASES.first { it.id == "istighfar_sayyid" }
        val cacheFile = DhikrAudioRepository.cacheFileFor(context, sayyid.id)
        if (cacheFile.exists()) cacheFile.delete()
        val remoteSource = DhikrAudioRepository.resolvePlaybackSource(context, sayyid)
        assertTrue(remoteSource is DhikrAudioSource.RemoteStream)

        cacheFile.parentFile?.mkdirs()
        cacheFile.writeBytes(ByteArray(8192) { 0x55 })
        DhikrAudioRepository.refreshCachedIds(context)
        val cachedSource = DhikrAudioRepository.resolvePlaybackSource(context, sayyid)
        assertTrue(cachedSource is DhikrAudioSource.CachedFile)
        assertTrue(DhikrAudioRepository.cachedPhraseIds.value.contains(sayyid.id))
        cacheFile.delete()
        DhikrAudioRepository.refreshCachedIds(context)

        // 3. Custom phrase uses Arabic TTS fallback
        val custom = DhikrReminderPhrase(
            id = "custom_1",
            category = DhikrReminderCategory.CUSTOM,
            shortTitleAr = "ذكر خاص",
            textAr = "اللهم اغفر لي",
            isCustom = true
        )
        assertEquals(DhikrAudioSource.TtsOnly, DhikrAudioRepository.resolvePlaybackSource(context, custom))
    }

    @Test
    fun dhikrReminderScreen_allowsCustomDurationSequenceModeAndCustomPhrase() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        Shadows.shadowOf(app).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        val viewModel = MainViewModel(app)

        composeRule.setContent {
            AlDanafTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    DhikrReminderScreen(
                        viewModel = viewModel,
                        onBack = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        // Enable periodic reminders & verify voice toggle works
        composeRule.onNodeWithTag("dhikr_reminder_enable_switch").performClick()
        composeRule.waitForIdle()
        assertTrue(DhikrReminderStore.load(app).isEnabled)
        assertTrue(DhikrReminderStore.load(app).voiceEnabled)

        composeRule.onNodeWithTag("dhikr_reminder_lazy_list")
            .performScrollToNode(hasTestTag("dhikr_voice_toggle"))
        composeRule.onNodeWithTag("dhikr_voice_toggle").performClick()
        composeRule.waitForIdle()
        assertFalse(DhikrReminderStore.load(app).voiceEnabled)
        composeRule.onNodeWithTag("dhikr_voice_toggle").performClick()
        composeRule.waitForIdle()
        assertTrue(DhikrReminderStore.load(app).voiceEnabled)

        // Pick 30 minutes preset then custom 25 minutes
        composeRule.onNodeWithTag("dhikr_reminder_lazy_list")
            .performScrollToNode(hasTestTag("dhikr_preset_30"))
        composeRule.onNodeWithTag("dhikr_preset_30").performClick()
        composeRule.waitForIdle()
        assertEquals(30, DhikrReminderStore.load(app).intervalMinutes)

        composeRule.onNodeWithTag("dhikr_reminder_lazy_list")
            .performScrollToNode(hasTestTag("dhikr_custom_minutes_input"))
        composeRule.onNodeWithTag("dhikr_custom_minutes_input")
            .performTextReplacement("25")
        composeRule.waitForIdle()
        assertEquals(25, DhikrReminderStore.load(app).intervalMinutes)

        // Switch to sequential rotation mode
        composeRule.onNodeWithTag("dhikr_reminder_lazy_list")
            .performScrollToNode(hasTestTag("dhikr_mode_sequence"))
        composeRule.onNodeWithTag("dhikr_mode_sequence").performClick()
        composeRule.waitForIdle()
        assertEquals(DhikrReminderMode.SEQUENCE, DhikrReminderStore.load(app).mode)
        composeRule.onNodeWithTag("dhikr_reminder_lazy_list")
            .performScrollToNode(hasTestTag("dhikr_sequence_queue_card"))
        composeRule.onNodeWithTag("dhikr_sequence_queue_card").assertIsDisplayed()

        // Add custom phrase via dialog
        composeRule.onNodeWithTag("dhikr_reminder_lazy_list")
            .performScrollToNode(hasTestTag("dhikr_add_custom_button"))
        composeRule.onNodeWithTag("dhikr_add_custom_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dhikr_custom_title_input").performTextInput("دعاء خاص")
        composeRule.onNodeWithTag("dhikr_custom_text_input").performTextInput("اللهم اغفر لي وارحمني")
        composeRule.onNodeWithTag("dhikr_custom_save_button").performClick()
        composeRule.waitForIdle()

        val afterCustom = DhikrReminderStore.load(app)
        assertTrue(afterCustom.customPhrases.any { it.textAr == "اللهم اغفر لي وارحمني" })

        // Trigger instant test notification button
        composeRule.onNodeWithTag("dhikr_reminder_lazy_list")
            .performScrollToNode(hasTestTag("dhikr_reminder_test_button"))
        composeRule.onNodeWithTag("dhikr_reminder_test_button").performClick()
        composeRule.waitForIdle()
        val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        assertNotNull(Shadows.shadowOf(nm).getNotification(DhikrReminderReceiver.NOTIFICATION_ID))
    }
}
