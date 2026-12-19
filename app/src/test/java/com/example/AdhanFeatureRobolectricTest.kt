package com.example

import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.adhan.AdhanAlarmReceiver
import com.example.adhan.AdhanAlarmScheduler
import com.example.adhan.AdhanAlertActivity
import com.example.adhan.AdhanAudioEngine
import com.example.adhan.AdhanPlaybackService
import com.example.adhan.AdhanStopReceiver
import com.example.data.model.AppSettings
import com.example.ui.MainViewModel
import com.example.ui.PrayerUiState
import com.example.ui.screens.AdhanScreen
import com.example.ui.theme.AlDanafTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowMediaPlayer

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdhanFeatureRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @After
    fun tearDown() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        AdhanPlaybackService.stopAdhan(context)
        context.getSharedPreferences("aldanaf_adhan_sync", Context.MODE_PRIVATE)
            .edit().clear().commit()
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
    }

    @Test
    fun famousSheikhs_allHaveDistinctLocalRawResourcesAndUrls() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val rawIds = com.example.data.model.FAMOUS_SHEIKHS.map { it.localRawResId }
        val audioUrls = com.example.data.model.FAMOUS_SHEIKHS.map { it.audioUrl }

        assertEquals(7, com.example.data.model.FAMOUS_SHEIKHS.size)
        assertEquals(rawIds.size, rawIds.toSet().size)
        assertEquals(audioUrls.size, audioUrls.toSet().size)
        com.example.data.model.FAMOUS_SHEIKHS.forEach { sheikh ->
            assertTrue(sheikh.localRawResId != R.raw.adhan_fallback)
            val afd = context.resources.openRawResourceFd(sheikh.localRawResId)
            assertNotNull(afd)
            assertTrue(afd.length > 0L)
            afd.close()
        }
    }

    @Test
    fun audioEngine_switchesVoicePerSelectedSheikhAndReceiverPrefersSyncedSheikh() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        ShadowMediaPlayer.setCreateListener { _, shadow ->
            shadow.setState(ShadowMediaPlayer.State.INITIALIZED)
        }

        AdhanAudioEngine.play(context, "afasy")
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        assertEquals("afasy", AdhanAudioEngine.currentPlayingSheikhId)

        AdhanAudioEngine.play(context, "abdulbasit")
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        assertEquals("abdulbasit", AdhanAudioEngine.currentPlayingSheikhId)

        AdhanAudioEngine.stop(context)
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()

        // Even if the alarm PendingIntent carries a stale extra ("mulla"), synced selection wins
        com.example.data.local.SettingsRepository.syncSelectedSheikhId(context, "qatami")
        val staleIntent = Intent(context, AdhanAlarmReceiver::class.java).apply {
            putExtra(AdhanAlarmReceiver.EXTRA_PRAYER_ID, "dhuhr")
            putExtra(AdhanAlarmReceiver.EXTRA_PRAYER_NAME, "الظهر")
            putExtra(AdhanAlarmReceiver.EXTRA_PRAYER_TIME_TEXT, "١٢:٠٠ م")
            putExtra(AdhanAlarmReceiver.EXTRA_SHEIKH_ID, "mulla")
            putExtra(AdhanAlarmReceiver.EXTRA_FULL_SCREEN, true)
            putExtra(AdhanAlarmReceiver.EXTRA_IS_TEST, true)
        }
        val appShadow = Shadows.shadowOf(context)
        appShadow.clearStartedServices()
        AdhanAlarmReceiver().onReceive(context, staleIntent)
        val startedServiceIntent = appShadow.nextStartedService
        assertNotNull(startedServiceIntent)
        assertEquals("qatami", startedServiceIntent.getStringExtra(AdhanPlaybackService.EXTRA_SHEIKH_ID))

        val service = Robolectric.buildService(AdhanPlaybackService::class.java).create().get()
        service.onStartCommand(startedServiceIntent, 0, 10)
        assertEquals("qatami", AdhanAudioEngine.currentPlayingSheikhId)
        assertEquals(R.raw.adhan_qatami, AdhanAudioEngine.currentPlayingRawResId)
    }

    @Test
    fun scheduler_schedulesNextPrayerAnd10SecondTestAlarm() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val settings = AppSettings()

        val scheduledNext = AdhanAlarmScheduler.scheduleNextPrayerAlarm(context, settings)
        assertTrue(scheduledNext)

        val scheduledTest = AdhanAlarmScheduler.scheduleTestAlarmInSeconds(context, settings, 10)
        assertTrue(scheduledTest)

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAm = Shadows.shadowOf(alarmManager)
        assertTrue(shadowAm.scheduledAlarms.isNotEmpty())
    }

    @Test
    fun alarmReceiver_postsHighPriorityFullScreenNotificationAndStartsAudio() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val intent = Intent(context, AdhanAlarmReceiver::class.java).apply {
            putExtra(AdhanAlarmReceiver.EXTRA_PRAYER_ID, "test")
            putExtra(AdhanAlarmReceiver.EXTRA_PRAYER_NAME, "الفجر")
            putExtra(AdhanAlarmReceiver.EXTRA_PRAYER_TIME_TEXT, "٠٤:٣٠ ص")
            putExtra(AdhanAlarmReceiver.EXTRA_SHEIKH_ID, "mulla")
            putExtra(AdhanAlarmReceiver.EXTRA_FULL_SCREEN, true)
            putExtra(AdhanAlarmReceiver.EXTRA_IS_TEST, true)
        }

        AdhanAlarmReceiver().onReceive(context, intent)
        assertTrue(AdhanAudioEngine.isSessionActive)

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val shadowNm = Shadows.shadowOf(nm)
        val alertNotification = shadowNm.getNotification(AdhanAlarmReceiver.ALERT_NOTIFICATION_ID)
        assertNotNull(alertNotification)
        assertNotNull(alertNotification.fullScreenIntent)

        // Stop receiver must cleanly stop Adhan session & remove notification
        AdhanStopReceiver().onReceive(context, Intent(context, AdhanStopReceiver::class.java))
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        assertFalse(AdhanAudioEngine.isSessionActive)
    }

    @Test
    fun playbackService_handlesPlayStopAndNullIntentSafely() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val controller = Robolectric.buildService(AdhanPlaybackService::class.java).create()
        val service = controller.get()

        // Null intent must not crash
        val nullResult = service.onStartCommand(null, 0, 1)
        assertEquals(Service.START_NOT_STICKY, nullResult)

        // Play intent must activate session cleanly
        AdhanAudioEngine.markSessionStarting()
        val playIntent = Intent(context, AdhanPlaybackService::class.java).apply {
            action = AdhanPlaybackService.ACTION_PLAY
            putExtra(AdhanPlaybackService.EXTRA_SHEIKH_ID, "afasy")
            putExtra(AdhanPlaybackService.EXTRA_PRAYER_NAME, "الظهر")
        }
        val playResult = service.onStartCommand(playIntent, 0, 2)
        assertEquals(Service.START_NOT_STICKY, playResult)
        assertTrue(AdhanAudioEngine.isSessionActive)

        // Stop intent must deactivate session cleanly
        val stopIntent = Intent(context, AdhanPlaybackService::class.java).apply {
            action = AdhanPlaybackService.ACTION_STOP
        }
        service.onStartCommand(stopIntent, 0, 3)
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        assertFalse(AdhanAudioEngine.isSessionActive)
    }

    @Test
    fun alertActivity_launchesOnLockScreenAndHandlesNewIntent() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        ShadowMediaPlayer.setCreateListener { _, shadow ->
            shadow.setState(ShadowMediaPlayer.State.INITIALIZED)
        }

        val intent = Intent(context, AdhanAlertActivity::class.java).apply {
            putExtra(AdhanAlertActivity.EXTRA_PRAYER_NAME, "العصر")
            putExtra(AdhanAlertActivity.EXTRA_PRAYER_TIME, "٠٣:٢٥ م")
            putExtra(AdhanAlertActivity.EXTRA_SHEIKH_ID, "abdulbasit")
            putExtra(AdhanAlertActivity.EXTRA_IS_TEST, true)
        }

        val controller = Robolectric.buildActivity(AdhanAlertActivity::class.java, intent).setup()
        val activity = controller.get()
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()

        assertFalse(activity.isFinishing)

        // Delivering onNewIntent must also be crash-free
        val newIntent = Intent(context, AdhanAlertActivity::class.java).apply {
            putExtra(AdhanAlertActivity.EXTRA_PRAYER_NAME, "المغرب")
            putExtra(AdhanAlertActivity.EXTRA_PRAYER_TIME, "٠٦:١٠ م")
            putExtra(AdhanAlertActivity.EXTRA_SHEIKH_ID, "mulla")
            putExtra(AdhanAlertActivity.EXTRA_IS_TEST, false)
        }
        controller.newIntent(newIntent)
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()

        assertFalse(activity.isFinishing)
        controller.pause().stop().destroy()
    }

    @Test
    fun adhanScreen_triggersImmediateAndDelayedTestsWithoutCrashing() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = MainViewModel(app)

        composeRule.setContent {
            AlDanafTheme {
                AdhanScreen(
                    viewModel = viewModel,
                    settings = AppSettings(),
                    prayerUiState = PrayerUiState(),
                    isRefreshingLocation = false,
                    previewingSheikhId = null,
                    bufferingSheikhId = null
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("test_adhan_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()

        val startedIntent = Shadows.shadowOf(app).nextStartedActivity
        assertNotNull(startedIntent)
        assertEquals(AdhanAlertActivity::class.java.name, startedIntent.component?.className)
        assertTrue(AdhanAudioEngine.isSessionActive)

        composeRule.onNodeWithTag("test_delayed_adhan_button")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("sheikh_preview_mulla")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        viewModel.stopSheikhPreview()

        val scheduled = viewModel.scheduleDelayedTestAdhan(10)
        assertTrue(scheduled)
    }

    @Test
    fun alertActivityUi_rendersAndRespondsToMuteAndStop() {
        val intent = Intent(
            ApplicationProvider.getApplicationContext(),
            AdhanAlertActivity::class.java
        ).apply {
            putExtra(AdhanAlertActivity.EXTRA_PRAYER_NAME, "الفجر")
            putExtra(AdhanAlertActivity.EXTRA_PRAYER_TIME, "٠٤:٤٥ ص")
            putExtra(AdhanAlertActivity.EXTRA_SHEIKH_ID, "mulla")
            putExtra(AdhanAlertActivity.EXTRA_IS_TEST, true)
        }

        val scenario = androidx.test.core.app.ActivityScenario.launch<AdhanAlertActivity>(intent)
        scenario.onActivity { activity ->
            assertFalse(activity.isFinishing)
        }
        composeRule.onNodeWithText("حان الآن موعد أذان الفجر").assertIsDisplayed()
        composeRule.onNodeWithTag("adhan_alert_mute_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertFalse(AdhanAudioEngine.isSessionActive)

        composeRule.onNodeWithTag("adhan_alert_stop_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        scenario.close()
    }
}
