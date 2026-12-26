package com.example.ui

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes as AndroidAudioAttributes
import android.media.MediaPlayer
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.BuildConfig
import com.example.R
import com.example.adhan.AdhanAlarmScheduler
import com.example.adhan.AdhanAlertActivity
import com.example.adhan.AdhanPlaybackService
import com.example.audio.ExoPlayerHelper
import android.net.Uri
import com.example.data.local.AppUpdateChecker
import com.example.data.local.AppUpdateState
import com.example.data.local.AyahTimingRepository
import com.example.data.local.AyahTimingSegment
import com.example.data.local.FullMushafBatchState
import com.example.data.local.HadithRepository
import com.example.data.local.UpdateCheckResult
import com.example.data.local.HadithSearchState
import com.example.data.local.MushafFontDownloadState
import com.example.data.local.MushafPageCacheManager
import com.example.data.local.OfflineRecitationRepository
import com.example.data.local.QcfMushafPageData
import com.example.data.local.QuranRepository
import com.example.data.local.QuranSearchResults
import com.example.data.local.RadioStationRepository
import com.example.data.local.SettingsRepository
import com.example.data.local.TafsirRepository
import com.example.data.model.AYAH_RECITERS
import com.example.data.model.AppSettings
import com.example.data.model.AppThemeStyle
import com.example.data.model.Ayah
import com.example.data.model.AyahReciter
import com.example.data.model.AyahTafsirResult
import com.example.data.model.BUILTIN_RADIO_STATIONS
import com.example.data.model.BookmarkSlot
import com.example.data.model.CalculationMethod
import com.example.data.model.CityPreset
import com.example.data.model.FAMOUS_SHEIKHS
import com.example.data.model.HadithCluster
import com.example.data.model.HadithCollection
import com.example.data.model.JuzInfo
import com.example.data.model.KhatmahCalculator
import com.example.data.model.KhatmahPlan
import com.example.data.model.KhatmahWirdAyahSpan
import com.example.data.model.Madhab
import com.example.data.model.MultiBookmarksState
import com.example.data.model.MushafPage
import com.example.data.model.OFFLINE_RECITERS
import com.example.data.model.OfflineReciter
import com.example.data.model.PrayerTimeEntry
import com.example.data.model.QuranBookmark
import com.example.data.model.QuranReadMode
import com.example.data.model.RadioStation
import com.example.data.model.Surah
import com.example.data.model.SurahDownloadStatus
import com.example.data.model.TafsirBook
import com.example.data.model.UserLocation
import com.example.data.model.DhikrReminderConfig
import com.example.data.model.DhikrReminderMode
import com.example.data.model.DhikrReminderCategory
import com.example.data.model.DhikrReminderPhrase
import com.example.dhikr.DhikrAudioRepository
import com.example.dhikr.DhikrPlaybackService
import com.example.dhikr.DhikrReminderReceiver
import com.example.dhikr.DhikrReminderScheduler
import com.example.dhikr.DhikrReminderStore
import com.example.domain.CompassState
import com.example.domain.LocationTracker
import com.example.domain.PrayerTimesCalculator
import com.example.domain.QiblaSensorManager
import com.example.radio.RadioController
import com.example.radio.RadioPlaybackService
import com.example.radio.RadioPlayerState
import com.example.update.AppUpdateCheckWorker
import com.example.widget.PrayerWidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

data class PrayerUiState(
    val prayers: List<PrayerTimeEntry> = emptyList(),
    val nextPrayerCountdownText: String = "",
    val cityLocalTimeText: String = "",
    val hijriDate: String = "",
    val gregorianDate: String = "",
    val qiblaBearing: Double = 136.0,
    val distanceToKaabaKm: Int = 1280
)

data class AyahTafsirUiState(
    val isLoading: Boolean = false,
    val result: AyahTafsirResult? = null,
    val errorMessage: String? = null
)

data class AyahAudioUiState(
    val activeAyahGlobalNumber: Int? = null,
    val isBuffering: Boolean = false,
    val isPlaying: Boolean = false,
    val errorMessage: String? = null
)

data class OfflineSurahPlaybackState(
    val reciterId: String? = null,
    val surahId: Int? = null,
    val surahName: String = "",
    val reciterName: String = "",
    val revelationTypeAr: String = "",
    val ayahCount: Int = 0,
    val isOfflineFile: Boolean = false,
    val isBuffering: Boolean = false,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isResumedFromSaved: Boolean = false,
    val hasEnded: Boolean = false,
    val errorMessage: String? = null
)

data class RecitationPlayerUiState(
    val isActive: Boolean = false,
    val reciter: OfflineReciter = OFFLINE_RECITERS.first(),
    val surahId: Int = 1,
    val surahName: String = "",
    val currentAyahNumber: Int = 1,
    val currentPageNumber: Int = 1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isOfflineFile: Boolean = false,
    val errorMessage: String? = null,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepo = SettingsRepository(application)
    val quranRepo = QuranRepository(application)
    val mushafCacheManager = MushafPageCacheManager(application)
    val mushafFontDownloadState: StateFlow<MushafFontDownloadState> = mushafCacheManager.downloadState
    private var fontDownloadJob: Job? = null
    private val tafsirRepo = TafsirRepository(application)
    private val hadithRepo = HadithRepository(application)
    val ayahTimingRepo = AyahTimingRepository(application)
    val offlineRecitationRepo = OfflineRecitationRepository(application, ayahTimingRepo)
    private val radioStationRepo = RadioStationRepository()
    private val locationTracker = LocationTracker(application)
    private val qiblaSensorManager = QiblaSensorManager(application)
    private val appUpdateChecker = AppUpdateChecker(application)

    private val _appUpdateState = MutableStateFlow<AppUpdateState>(AppUpdateState.Idle)
    val appUpdateState: StateFlow<AppUpdateState> = _appUpdateState.asStateFlow()

    private val _showUpdateDialog = MutableStateFlow(false)
    val showUpdateDialog: StateFlow<Boolean> = _showUpdateDialog.asStateFlow()

    private val _isQuranLoaded = MutableStateFlow(false)
    val isQuranLoaded: StateFlow<Boolean> = _isQuranLoaded.asStateFlow()

    private val _isRefreshingLocation = MutableStateFlow(false)
    val isRefreshingLocation: StateFlow<Boolean> = _isRefreshingLocation.asStateFlow()

    private val _previewingSheikhId = MutableStateFlow<String?>(null)
    val previewingSheikhId: StateFlow<String?> = _previewingSheikhId.asStateFlow()

    private val _bufferingSheikhId = MutableStateFlow<String?>(null)
    val bufferingSheikhId: StateFlow<String?> = _bufferingSheikhId.asStateFlow()

    private val _radioStations = MutableStateFlow(BUILTIN_RADIO_STATIONS)
    val radioStations: StateFlow<List<RadioStation>> = _radioStations.asStateFlow()

    private val _isLoadingRadioStations = MutableStateFlow(false)
    val isLoadingRadioStations: StateFlow<Boolean> = _isLoadingRadioStations.asStateFlow()

    val radioPlayerState: StateFlow<RadioPlayerState> = RadioController.state

    private val _selectedTafsirBook = MutableStateFlow(TafsirBook.IBN_KATHIR)
    val selectedTafsirBook: StateFlow<TafsirBook> = _selectedTafsirBook.asStateFlow()

    private val _selectedAyahReciter = MutableStateFlow(AYAH_RECITERS.first())
    val selectedAyahReciter: StateFlow<AyahReciter> = _selectedAyahReciter.asStateFlow()

    private val _ayahTafsirUiState = MutableStateFlow(AyahTafsirUiState())
    val ayahTafsirUiState: StateFlow<AyahTafsirUiState> = _ayahTafsirUiState.asStateFlow()

    private val _ayahAudioUiState = MutableStateFlow(AyahAudioUiState())
    val ayahAudioUiState: StateFlow<AyahAudioUiState> = _ayahAudioUiState.asStateFlow()

    private val _selectedHadithCollection = MutableStateFlow(HadithCollection.ALL)
    val selectedHadithCollection: StateFlow<HadithCollection> = _selectedHadithCollection.asStateFlow()

    private val _hadithQuery = MutableStateFlow("")
    val hadithQuery: StateFlow<String> = _hadithQuery.asStateFlow()

    private val _hadithSearchState = MutableStateFlow(HadithSearchState())
    val hadithSearchState: StateFlow<HadithSearchState> = _hadithSearchState.asStateFlow()

    private val _isLoadingHadiths = MutableStateFlow(false)
    val isLoadingHadiths: StateFlow<Boolean> = _isLoadingHadiths.asStateFlow()

    private val _selectedHadithDetail = MutableStateFlow<HadithCluster?>(null)
    val selectedHadithDetail: StateFlow<HadithCluster?> = _selectedHadithDetail.asStateFlow()

    private val _isLoadingHadithDetail = MutableStateFlow(false)
    val isLoadingHadithDetail: StateFlow<Boolean> = _isLoadingHadithDetail.asStateFlow()

    private var previewExoPlayer: ExoPlayer? = null
    private var previewFallbackPlayer: MediaPlayer? = null
    private var previewWatchdogJob: Job? = null
    private var ayahExoPlayer: ExoPlayer? = null
    private var ayahClipMonitorJob: Job? = null
    private var offlineSurahExoPlayer: ExoPlayer? = null
    private var offlinePlaybackTickerJob: Job? = null
    private var recitationExoPlayer: ExoPlayer? = null
    private var recitationPollJob: Job? = null
    private var recitationTimingsJob: Job? = null
    @Volatile
    private var currentRecitationTimings: List<AyahTimingSegment> = emptyList()
    private var tafsirLoadJob: Job? = null
    private var hadithSearchJob: Job? = null

    @Volatile
    private var instantSelectedSheikhId: String? = null

    private val _offlinePlaybackState = MutableStateFlow(OfflineSurahPlaybackState())
    val offlinePlaybackState: StateFlow<OfflineSurahPlaybackState> = _offlinePlaybackState.asStateFlow()

    private val _recitationPlayerState = MutableStateFlow(RecitationPlayerUiState())
    val recitationPlayerState: StateFlow<RecitationPlayerUiState> = _recitationPlayerState.asStateFlow()

    val downloadStatuses: StateFlow<Map<String, SurahDownloadStatus>> = offlineRecitationRepo.statuses
    val fullMushafBatchState: StateFlow<FullMushafBatchState> = offlineRecitationRepo.batchState
    val savedOfflinePositions: StateFlow<Map<String, Long>> = offlineRecitationRepo.savedPositions

    val settings: StateFlow<AppSettings> = settingsRepo.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = AppSettings()
    )

    val multiBookmarks: StateFlow<MultiBookmarksState> = settingsRepo.multiBookmarksFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = MultiBookmarksState()
    )

    val khatmahPlan: StateFlow<KhatmahPlan> = settingsRepo.khatmahPlanFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = KhatmahPlan()
    )

    val selectedOfflineReciterId: StateFlow<String> = settingsRepo.selectedOfflineReciterIdFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = OFFLINE_RECITERS.first().id
    )

    val adhkarProgress: StateFlow<Map<String, Int>> = settingsRepo.adhkarProgressFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = emptyMap()
    )

    val tasbeehState: StateFlow<Triple<String, Int, Int>> = settingsRepo.tasbeehStateFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = Triple("subhanallah", 0, 0)
    )

    val dhikrReminderConfig: StateFlow<DhikrReminderConfig> =
        DhikrReminderStore.observe(application)

    val cachedDhikrAudioIds: StateFlow<Set<String>> =
        DhikrAudioRepository.cachedPhraseIds

    private val _dhikrAudioDownloadProgress = MutableStateFlow<String?>(null)
    val dhikrAudioDownloadProgress: StateFlow<String?> = _dhikrAudioDownloadProgress.asStateFlow()

    val compassState: StateFlow<CompassState> = qiblaSensorManager.compassState

    private val tickerFlow = MutableStateFlow(System.currentTimeMillis())

    val prayerUiState: StateFlow<PrayerUiState> = combine(settings, tickerFlow) { currentSettings, now ->
        val cityTz = PrayerTimesCalculator.resolveTimeZone(currentSettings.location)
        val cal = Calendar.getInstance(cityTz).apply { timeInMillis = now }
        val prayers = PrayerTimesCalculator.calculateDayPrayers(
            latitude = currentSettings.location.latitude,
            longitude = currentSettings.location.longitude,
            method = currentSettings.calculationMethod,
            madhab = currentSettings.madhab,
            calendar = cal,
            nowMillis = now
        )
        val nextPrayer = prayers.firstOrNull { it.isNext }
        val countdown = if (nextPrayer != null) {
            formatCountdown(nextPrayer.epochMillis - now)
        } else {
            val tomorrow = Calendar.getInstance(cityTz).apply {
                timeInMillis = now
                add(Calendar.DAY_OF_YEAR, 1)
            }
            val tomorrowFajr = PrayerTimesCalculator.calculateDayPrayers(
                latitude = currentSettings.location.latitude,
                longitude = currentSettings.location.longitude,
                method = currentSettings.calculationMethod,
                madhab = currentSettings.madhab,
                calendar = tomorrow,
                nowMillis = now
            ).first()
            formatCountdown(tomorrowFajr.epochMillis - now)
        }
        PrayerUiState(
            prayers = prayers,
            nextPrayerCountdownText = countdown,
            cityLocalTimeText = PrayerTimesCalculator.formatCityClock12h(cityTz, now),
            hijriDate = PrayerTimesCalculator.formatArabicHijriDate(cal, currentSettings.hijriDayOffset),
            gregorianDate = PrayerTimesCalculator.formatArabicGregorianDate(cal),
            qiblaBearing = PrayerTimesCalculator.calculateQiblaBearing(
                currentSettings.location.latitude,
                currentSettings.location.longitude
            ),
            distanceToKaabaKm = PrayerTimesCalculator.distanceToKaabaKm(
                currentSettings.location.latitude,
                currentSettings.location.longitude
            )
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = PrayerUiState()
    )

    init {
        viewModelScope.launch {
            quranRepo.ensureLoaded()
            _isQuranLoaded.value = true
            val initialBookmarkPage = settings.value.bookmark.page
            launch { mushafCacheManager.prefetchAround(1) }
            if (initialBookmarkPage > 2) {
                launch { mushafCacheManager.prefetchAround(initialBookmarkPage) }
            }
            launch { mushafCacheManager.warmupAllFontsInBackground() }
        }
        viewModelScope.launch {
            while (true) {
                tickerFlow.value = System.currentTimeMillis()
                delay(15_000L)
            }
        }
        PrayerWidgetUpdater.scheduleDailyUpdates(getApplication())
        refreshRadioStations()
        loadInitialHadiths()
        runCatching {
            DhikrAudioRepository.refreshCachedIds(getApplication())
            val reminder = DhikrReminderStore.load(getApplication())
            if (reminder.isEnabled && reminder.nextTriggerAtMillis <= System.currentTimeMillis()) {
                DhikrReminderScheduler.scheduleNext(getApplication(), reminder)
            }
            if (reminder.isEnabled && reminder.voiceEnabled) {
                DhikrAudioRepository.prefetchActiveConfig(getApplication(), reminder)
            }
        }
        viewModelScope.launch {
            settings.collect { s ->
                SettingsRepository.syncSelectedSheikhId(getApplication(), s.selectedSheikhId)
                AdhanAlarmScheduler.scheduleNextPrayerAlarm(getApplication(), s)
                PrayerWidgetUpdater.updateAllWidgets(getApplication())
            }
        }
        viewModelScope.launch {
            selectedOfflineReciterId.collect { recId ->
                val matched = AYAH_RECITERS.firstOrNull { it.id == recId } ?: AYAH_RECITERS.first()
                if (_selectedAyahReciter.value.id != matched.id) {
                    _selectedAyahReciter.value = matched
                }
                val offlineRec = OFFLINE_RECITERS.firstOrNull { it.id == recId } ?: OFFLINE_RECITERS.first()
                if (!_recitationPlayerState.value.isActive && _recitationPlayerState.value.reciter.id != offlineRec.id) {
                    _recitationPlayerState.value = _recitationPlayerState.value.copy(reciter = offlineRec)
                }
            }
        }
        AppUpdateCheckWorker.schedule(getApplication())
        viewModelScope.launch {
            delay(800L)
            checkForAppUpdates(manual = false)
        }
    }

    private var lastAutoCheckRequestMs: Long = 0L

    fun checkForAppUpdates(manual: Boolean = true) {
        if (_appUpdateState.value is AppUpdateState.Checking) return
        val now = System.currentTimeMillis()
        if (!manual) {
            // Tiny guard to avoid firing duplicate requests during screen rotation or rapid resume
            if (now - lastAutoCheckRequestMs < 10_000L) return
            lastAutoCheckRequestMs = now
        }
        if (manual) {
            _appUpdateState.value = AppUpdateState.Checking
        }
        val installedVersionName = appUpdateChecker.getInstalledVersionName()
        viewModelScope.launch {
            when (val result = appUpdateChecker.checkForUpdate()) {
                is UpdateCheckResult.UpdateAvailable -> {
                    val info = result.info
                    _appUpdateState.value = AppUpdateState.Available(
                        info = info,
                        currentVersionName = installedVersionName
                    )
                    val shouldShow = manual || info.forceUpdate || !appUpdateChecker.isVersionDismissed(info.versionCode)
                    if (shouldShow) {
                        _showUpdateDialog.value = true
                    }
                }
                is UpdateCheckResult.UpToDate -> {
                    _appUpdateState.value = if (manual) {
                        AppUpdateState.UpToDate(installedVersionName)
                    } else {
                        AppUpdateState.Idle
                    }
                }
                is UpdateCheckResult.Failed -> {
                    _appUpdateState.value = if (manual) {
                        AppUpdateState.Error(result.messageAr)
                    } else {
                        AppUpdateState.Idle
                    }
                }
            }
        }
    }

    fun openUpdateDialogIfAvailable() {
        if (_appUpdateState.value is AppUpdateState.Available) {
            _showUpdateDialog.value = true
        }
    }

    fun dismissUpdateDialog(rememberForVersion: Boolean = true) {
        val current = _appUpdateState.value
        if (current is AppUpdateState.Available && current.info.forceUpdate) return
        if (rememberForVersion && current is AppUpdateState.Available) {
            appUpdateChecker.dismissVersion(current.info.versionCode)
        }
        _showUpdateDialog.value = false
    }

    fun openUpdateDownloadUrl() {
        val current = _appUpdateState.value as? AppUpdateState.Available ?: return
        appUpdateChecker.openDownloadUrl(current.info.preferredUrl)
    }

    fun startMushafFontsDownload() {
        if (fontDownloadJob?.isActive == true) return
        fontDownloadJob = viewModelScope.launch {
            mushafCacheManager.downloadAllFonts()
        }
    }

    fun pauseMushafFontsDownload() {
        mushafCacheManager.requestPauseDownload()
    }

    fun getBasmalahQcfFont() = mushafCacheManager.getBasmalahQcfFont()

    fun getBasmalahQcfTypeface() = mushafCacheManager.getBasmalahQcfTypeface()

    fun getCachedQcfMushafPage(pageNumber: Int): QcfMushafPageData? {
        return mushafCacheManager.getCachedPage(pageNumber)
    }

    fun prefetchMushafPages(pageNumber: Int) {
        viewModelScope.launch {
            mushafCacheManager.prefetchAround(pageNumber)
        }
    }

    suspend fun loadQcfMushafPage(pageNumber: Int): QcfMushafPageData? {
        val data = mushafCacheManager.getOrLoadPage(pageNumber)
        viewModelScope.launch {
            mushafCacheManager.prefetchAround(pageNumber)
        }
        return data
    }

    fun startQiblaCompass() = qiblaSensorManager.start()
    fun stopQiblaCompass() = qiblaSensorManager.stop()

    fun refreshLocationFromGps() {
        viewModelScope.launch {
            _isRefreshingLocation.value = true
            val loc = locationTracker.fetchCurrentLocation()
            if (loc != null) {
                settingsRepo.setLocation(loc)
            }
            _isRefreshingLocation.value = false
        }
    }

    fun selectPresetCity(city: CityPreset) {
        viewModelScope.launch {
            settingsRepo.setLocation(
                UserLocation(
                    latitude = city.latitude,
                    longitude = city.longitude,
                    cityName = city.nameAr,
                    isGpsResolved = false,
                    timeZoneId = city.timeZoneId
                )
            )
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setDarkMode(enabled) }
    }

    fun setThemeStyle(style: AppThemeStyle) {
        viewModelScope.launch { settingsRepo.setThemeStyle(style) }
    }

    fun setQuranReadMode(mode: QuranReadMode) {
        viewModelScope.launch { settingsRepo.setQuranReadMode(mode) }
    }

    fun setQuranFontSize(sizeSp: Float) {
        viewModelScope.launch { settingsRepo.setQuranFontSize(sizeSp) }
    }

    fun setQuranFontWeight(weight: com.example.data.model.QuranFontWeight) {
        viewModelScope.launch { settingsRepo.setQuranFontWeight(weight) }
    }

    fun resetExactMushafLayout() {
        viewModelScope.launch { settingsRepo.resetExactMushafLayout() }
    }

    fun selectSheikh(sheikhId: String) {
        instantSelectedSheikhId = sheikhId
        SettingsRepository.syncSelectedSheikhId(getApplication(), sheikhId)
        val updatedSettings = settings.value.copy(selectedSheikhId = sheikhId)
        AdhanAlarmScheduler.scheduleNextPrayerAlarm(getApplication(), updatedSettings)
        viewModelScope.launch { settingsRepo.setSelectedSheikh(sheikhId) }
    }

    fun setCalculationMethod(method: CalculationMethod) {
        viewModelScope.launch { settingsRepo.setCalculationMethod(method) }
    }

    fun setMadhab(madhab: Madhab) {
        viewModelScope.launch { settingsRepo.setMadhab(madhab) }
    }

    fun togglePrayerAdhan(prayerId: String, enabled: Boolean) {
        viewModelScope.launch { settingsRepo.togglePrayerAdhan(prayerId, enabled) }
    }

    fun setFullScreenAdhan(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setFullScreenAdhan(enabled) }
    }

    fun markAyahAsBookmark(ayah: Ayah) {
        viewModelScope.launch {
            val snippetWords = ayah.text.split(" ").take(10).joinToString(" ")
            settingsRepo.saveBookmark(
                QuranBookmark(
                    surahId = ayah.surahId,
                    surahName = ayah.surahName,
                    ayahNumberInSurah = ayah.numberInSurah,
                    page = ayah.page,
                    juz = ayah.juz,
                    hizbQuarter = ayah.hizbQuarter,
                    snippet = snippetWords
                )
            )
        }
    }

    fun markAyahBySurahAndNumber(surahId: Int, ayahNumber: Int): Ayah? {
        val ayah = quranRepo.getAyah(surahId, ayahNumber)
        if (ayah != null) {
            markAyahAsBookmark(ayah)
        }
        return ayah
    }

    fun toggleSheikhPreview(sheikhId: String) {
        if (_previewingSheikhId.value == sheikhId) {
            stopSheikhPreview()
            return
        }
        stopSheikhPreview()
        val radioState = RadioController.state.value
        if (radioState.isPlaying || radioState.isBuffering) {
            runCatching { RadioPlaybackService.stopRadio(getApplication()) }
        }

        val sheikh = FAMOUS_SHEIKHS.firstOrNull { it.id == sheikhId } ?: return
        _previewingSheikhId.value = sheikhId
        _bufferingSheikhId.value = null

        playLocalPreviewResource(sheikhId, sheikh.localRawResId)
    }

    private fun playLocalPreviewResource(sheikhId: String, rawResId: Int) {
        if (_previewingSheikhId.value != sheikhId) return
        previewWatchdogJob?.cancel()
        runCatching {
            previewExoPlayer?.stop()
            previewExoPlayer?.release()
        }
        previewExoPlayer = null
        runCatching {
            previewFallbackPlayer?.stop()
            previewFallbackPlayer?.release()
        }
        previewFallbackPlayer = null

        val startedMp = runCatching {
            val appCtx = getApplication<Application>()
            val afd = appCtx.resources.openRawResourceFd(rawResId) ?: return@runCatching false
            val mp = MediaPlayer()
            try {
                mp.setAudioAttributes(
                    AndroidAudioAttributes.Builder()
                        .setUsage(AndroidAudioAttributes.USAGE_MEDIA)
                        .setContentType(AndroidAudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            } finally {
                runCatching { afd.close() }
            }
            mp.setOnCompletionListener { stopSheikhPreview() }
            mp.setOnErrorListener { _, _, _ ->
                if (rawResId != R.raw.adhan_fallback) {
                    playLocalPreviewResource(sheikhId, R.raw.adhan_fallback)
                } else {
                    stopSheikhPreview()
                }
                true
            }
            mp.prepare()
            mp.start()
            previewFallbackPlayer = mp
            _bufferingSheikhId.value = null
            true
        }.getOrDefault(false)

        if (!startedMp) {
            val startedExo = runCatching {
                val player = ExoPlayerHelper.buildAudioPlayer(
                    context = getApplication(),
                    usage = C.USAGE_MEDIA,
                    handleAudioFocus = true
                )
                previewExoPlayer = player
                player.addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_ENDED) stopSheikhPreview()
                    }
                    override fun onPlayerError(error: PlaybackException) {
                        stopSheikhPreview()
                    }
                })
                player.setMediaItem(MediaItem.fromUri(ExoPlayerHelper.rawResourceUri(rawResId)))
                player.prepare()
                player.playWhenReady = true
                true
            }.getOrDefault(false)

            if (!startedExo) {
                stopSheikhPreview()
            }
        }
    }

    private fun isNetworkConnected(context: Context): Boolean {
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val net = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(net) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(false)
    }

    fun stopSheikhPreview() {
        previewWatchdogJob?.cancel()
        previewWatchdogJob = null
        runCatching {
            previewExoPlayer?.stop()
            previewExoPlayer?.release()
        }
        previewExoPlayer = null
        runCatching {
            if (previewFallbackPlayer?.isPlaying == true) {
                previewFallbackPlayer?.stop()
            }
            previewFallbackPlayer?.release()
        }
        previewFallbackPlayer = null
        _previewingSheikhId.value = null
        _bufferingSheikhId.value = null
    }

    fun refreshRadioStations() {
        viewModelScope.launch {
            _isLoadingRadioStations.value = true
            val loaded = radioStationRepo.loadStations()
            if (loaded.isNotEmpty()) {
                _radioStations.value = loaded
            }
            _isLoadingRadioStations.value = false
        }
    }

    fun playRadioStation(station: RadioStation) {
        stopSheikhPreview()
        RadioPlaybackService.playStation(getApplication(), station)
    }

    fun toggleRadioPlayPause() {
        val state = radioPlayerState.value
        if (state.isPlaying || state.isBuffering) {
            RadioPlaybackService.togglePauseResume(getApplication(), currentlyPlaying = true)
        } else {
            stopSheikhPreview()
            RadioPlaybackService.playStation(getApplication(), state.currentStation)
        }
    }

    fun stopRadio() {
        RadioPlaybackService.stopRadio(getApplication())
    }

    fun setRadioSleepTimer(minutes: Int) {
        RadioPlaybackService.setSleepTimer(getApplication(), minutes)
    }

    fun toggleFavoriteRadio(stationId: String) {
        viewModelScope.launch { settingsRepo.toggleFavoriteRadio(stationId) }
    }

    fun setHijriDayOffset(offset: Int) {
        viewModelScope.launch { settingsRepo.setHijriDayOffset(offset) }
    }

    fun stepRadioStation(forward: Boolean) {
        val list = _radioStations.value
        if (list.isEmpty()) return
        val currentId = radioPlayerState.value.currentStation.id
        val currentIdx = list.indexOfFirst { it.id == currentId }.takeIf { it >= 0 } ?: 0
        val nextIdx = if (forward) {
            (currentIdx + 1) % list.size
        } else {
            (currentIdx - 1 + list.size) % list.size
        }
        playRadioStation(list[nextIdx])
    }

    fun testFullScreenAdhan(callerContext: Context = getApplication()) {
        stopSheikhPreview()
        val current = settings.value
        val activeSheikhId = instantSelectedSheikhId ?: current.selectedSheikhId
        val prayers = prayerUiState.value.prayers
        val nextPrayer = prayers.firstOrNull { it.isNext && it.type.isAdhanPrayer }
            ?: prayers.firstOrNull { it.type.isAdhanPrayer }
        val prayerName = nextPrayer?.type?.nameAr ?: "الفجر"
        val prayerTime = nextPrayer?.formatted12h() ?: ""

        val appCtx = getApplication<Application>()
        AdhanPlaybackService.startAdhan(appCtx, activeSheikhId, prayerName)

        val intent = Intent(callerContext, AdhanAlertActivity::class.java).apply {
            if (callerContext !is Activity) {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            } else {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            putExtra(AdhanAlertActivity.EXTRA_PRAYER_NAME, prayerName)
            putExtra(AdhanAlertActivity.EXTRA_PRAYER_TIME, prayerTime)
            putExtra(AdhanAlertActivity.EXTRA_SHEIKH_ID, activeSheikhId)
            putExtra(AdhanAlertActivity.EXTRA_IS_TEST, true)
        }
        runCatching {
            callerContext.startActivity(intent)
        }.onFailure {
            val fallbackIntent = Intent(appCtx, AdhanAlertActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(AdhanAlertActivity.EXTRA_PRAYER_NAME, prayerName)
                putExtra(AdhanAlertActivity.EXTRA_PRAYER_TIME, prayerTime)
                putExtra(AdhanAlertActivity.EXTRA_SHEIKH_ID, activeSheikhId)
                putExtra(AdhanAlertActivity.EXTRA_IS_TEST, true)
            }
            runCatching { appCtx.startActivity(fallbackIntent) }
        }
    }

    fun scheduleDelayedTestAdhan(seconds: Int = 10): Boolean {
        stopSheikhPreview()
        val activeSheikhId = instantSelectedSheikhId ?: settings.value.selectedSheikhId
        return AdhanAlarmScheduler.scheduleTestAlarmInSeconds(
            getApplication(),
            settings.value.copy(selectedSheikhId = activeSheikhId),
            seconds
        )
    }

    fun rescheduleAdhanAlarms() {
        val activeSheikhId = instantSelectedSheikhId ?: settings.value.selectedSheikhId
        AdhanAlarmScheduler.scheduleNextPrayerAlarm(
            getApplication(),
            settings.value.copy(selectedSheikhId = activeSheikhId)
        )
    }

    fun incrementDhikr(dhikrId: String, targetCount: Int) {
        viewModelScope.launch { settingsRepo.incrementDhikrCount(dhikrId, targetCount) }
    }

    fun resetDhikr(dhikrId: String) {
        viewModelScope.launch { settingsRepo.resetDhikrCount(dhikrId) }
    }

    fun resetAdhkarCategory(dhikrIds: List<String>) {
        viewModelScope.launch { settingsRepo.resetDhikrCategory(dhikrIds) }
    }

    fun selectTasbeehPhrase(phraseId: String) {
        viewModelScope.launch { settingsRepo.selectTasbeehPhrase(phraseId) }
    }

    fun incrementTasbeeh() {
        viewModelScope.launch { settingsRepo.incrementTasbeeh() }
    }

    fun resetCurrentTasbeeh() {
        viewModelScope.launch { settingsRepo.resetCurrentTasbeeh() }
    }

    fun setDhikrReminderEnabled(enabled: Boolean) {
        val appCtx = getApplication<Application>()
        val updated = DhikrReminderStore.update(appCtx) { it.copy(isEnabled = enabled) }
        if (enabled) {
            DhikrReminderScheduler.scheduleNext(appCtx, updated)
            if (updated.voiceEnabled) {
                DhikrAudioRepository.prefetchActiveConfig(appCtx, updated)
            }
        } else {
            DhikrPlaybackService.stopSpeaking(appCtx)
            DhikrReminderScheduler.cancel(appCtx)
        }
    }

    fun setDhikrReminderInterval(minutes: Int) {
        val appCtx = getApplication<Application>()
        val clamped = minutes.coerceIn(
            DhikrReminderConfig.MIN_INTERVAL_MINUTES,
            DhikrReminderConfig.MAX_INTERVAL_MINUTES
        )
        val updated = DhikrReminderStore.update(appCtx) { it.copy(intervalMinutes = clamped) }
        if (updated.isEnabled) {
            DhikrReminderScheduler.scheduleNext(appCtx, updated)
        }
    }

    fun setDhikrReminderMode(mode: DhikrReminderMode) {
        val appCtx = getApplication<Application>()
        val updated = DhikrReminderStore.update(appCtx) { current ->
            current.copy(
                mode = mode,
                nextStepIndex = if (mode == DhikrReminderMode.SINGLE) 0 else current.nextStepIndex
            )
        }
        if (updated.isEnabled) {
            DhikrReminderScheduler.scheduleNext(appCtx, updated)
        }
        if (updated.voiceEnabled) {
            DhikrAudioRepository.prefetchActiveConfig(appCtx, updated)
        }
    }

    fun selectSingleDhikrReminder(phraseId: String) {
        val appCtx = getApplication<Application>()
        val updated = DhikrReminderStore.update(appCtx) { current ->
            current.copy(singleDhikrId = phraseId)
        }
        if (updated.isEnabled && updated.mode == DhikrReminderMode.SINGLE) {
            DhikrReminderScheduler.scheduleNext(appCtx, updated)
        }
        if (updated.voiceEnabled) {
            DhikrAudioRepository.prefetchActiveConfig(appCtx, updated)
        }
    }

    fun toggleDhikrInSequence(phraseId: String) {
        val appCtx = getApplication<Application>()
        val updated = DhikrReminderStore.update(appCtx) { current ->
            val list = current.sequenceDhikrIds.toMutableList()
            if (phraseId in list) {
                if (list.size > 1) {
                    list.removeAll { it == phraseId }
                }
            } else {
                list.add(phraseId)
            }
            current.copy(
                sequenceDhikrIds = list,
                nextStepIndex = current.nextStepIndex.coerceIn(0, (list.size - 1).coerceAtLeast(0))
            )
        }
        if (updated.voiceEnabled) {
            DhikrAudioRepository.prefetchActiveConfig(appCtx, updated)
        }
    }

    fun appendDhikrToSequence(phraseId: String) {
        val appCtx = getApplication<Application>()
        val updated = DhikrReminderStore.update(appCtx) { current ->
            val list = current.sequenceDhikrIds + phraseId
            current.copy(sequenceDhikrIds = list)
        }
        if (updated.voiceEnabled) {
            DhikrAudioRepository.prefetchActiveConfig(appCtx, updated)
        }
    }

    fun removeDhikrFromSequenceAt(index: Int) {
        val appCtx = getApplication<Application>()
        DhikrReminderStore.update(appCtx) { current ->
            if (current.sequenceDhikrIds.size <= 1 || index !in current.sequenceDhikrIds.indices) {
                return@update current
            }
            val list = current.sequenceDhikrIds.toMutableList().apply { removeAt(index) }
            val adjustedNext = when {
                current.nextStepIndex > index -> current.nextStepIndex - 1
                current.nextStepIndex >= list.size -> 0
                else -> current.nextStepIndex
            }
            current.copy(sequenceDhikrIds = list, nextStepIndex = adjustedNext)
        }
    }

    fun moveDhikrInSequence(fromIndex: Int, toIndex: Int) {
        val appCtx = getApplication<Application>()
        DhikrReminderStore.update(appCtx) { current ->
            val list = current.sequenceDhikrIds.toMutableList()
            if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) {
                return@update current
            }
            val item = list.removeAt(fromIndex)
            list.add(toIndex, item)
            current.copy(sequenceDhikrIds = list)
        }
    }

    fun setDhikrSequenceNextStep(stepIndex: Int) {
        val appCtx = getApplication<Application>()
        DhikrReminderStore.update(appCtx) { current ->
            val safeIdx = stepIndex.coerceIn(0, (current.sequenceDhikrIds.size - 1).coerceAtLeast(0))
            current.copy(nextStepIndex = safeIdx)
        }
    }

    fun addCustomDhikrReminderPhrase(shortTitle: String, text: String, virtue: String = "") {
        val cleanText = text.trim()
        if (cleanText.isBlank()) return
        val cleanTitle = shortTitle.trim().ifBlank { cleanText.take(28) }
        val newPhrase = DhikrReminderPhrase(
            id = "custom_${System.currentTimeMillis()}",
            category = DhikrReminderCategory.CUSTOM,
            shortTitleAr = cleanTitle,
            textAr = cleanText,
            virtueAr = virtue.trim(),
            isCustom = true
        )
        val appCtx = getApplication<Application>()
        val updated = DhikrReminderStore.update(appCtx) { current ->
            val updatedCustom = current.customPhrases + newPhrase
            if (current.mode == DhikrReminderMode.SINGLE) {
                current.copy(customPhrases = updatedCustom, singleDhikrId = newPhrase.id)
            } else {
                current.copy(
                    customPhrases = updatedCustom,
                    sequenceDhikrIds = current.sequenceDhikrIds + newPhrase.id
                )
            }
        }
        if (updated.isEnabled) {
            DhikrReminderScheduler.scheduleNext(appCtx, updated)
        }
    }

    fun deleteCustomDhikrReminderPhrase(phraseId: String) {
        val appCtx = getApplication<Application>()
        val updated = DhikrReminderStore.update(appCtx) { current ->
            val remainingCustom = current.customPhrases.filterNot { it.id == phraseId }
            val fallbackId = "salawat_short"
            val updatedSingle = if (current.singleDhikrId == phraseId) fallbackId else current.singleDhikrId
            val updatedSeq = current.sequenceDhikrIds.filterNot { it == phraseId }.ifEmpty { listOf(updatedSingle) }
            current.copy(
                customPhrases = remainingCustom,
                singleDhikrId = updatedSingle,
                sequenceDhikrIds = updatedSeq,
                nextStepIndex = current.nextStepIndex.coerceIn(0, (updatedSeq.size - 1).coerceAtLeast(0))
            )
        }
        if (updated.isEnabled) {
            DhikrReminderScheduler.scheduleNext(appCtx, updated)
        }
    }

    fun setDhikrReminderSoundEnabled(enabled: Boolean) {
        val appCtx = getApplication<Application>()
        DhikrReminderStore.update(appCtx) { it.copy(soundEnabled = enabled) }
    }

    fun setDhikrReminderVoiceEnabled(enabled: Boolean) {
        val appCtx = getApplication<Application>()
        DhikrReminderStore.update(appCtx) { it.copy(voiceEnabled = enabled) }
        if (!enabled) {
            DhikrPlaybackService.stopSpeaking(appCtx)
        }
    }

    fun setDhikrReminderQuietHours(enabled: Boolean) {
        val appCtx = getApplication<Application>()
        DhikrReminderStore.update(appCtx) { it.copy(quietHoursEnabled = enabled) }
    }

    fun previewCurrentDhikrVoice() {
        val appCtx = getApplication<Application>()
        val config = DhikrReminderStore.load(appCtx)
        val phrase = config.currentDueStepAndPhrase().second
        previewDhikrPhraseVoice(phrase)
    }

    fun previewDhikrPhraseVoice(phrase: DhikrReminderPhrase) {
        val appCtx = getApplication<Application>()
        DhikrPlaybackService.startSpeaking(
            context = appCtx,
            phraseId = phrase.id,
            phraseTitle = phrase.shortTitleAr,
            phraseText = phrase.textAr,
            delayMillis = 0L
        )
    }

    fun downloadAllSheikhDhikrAudio() {
        val appCtx = getApplication<Application>()
        val all = DhikrReminderStore.load(appCtx).allAvailablePhrases()
        val pendingCount = all.count { it.audioUrls.isNotEmpty() && !DhikrAudioRepository.isAvailableOffline(appCtx, it) }
        if (pendingCount == 0) {
            _dhikrAudioDownloadProgress.value = "جميع أصوات الشيوخ محفوظة بالفعل للعمل بدون إنترنت ✓"
            return
        }
        _dhikrAudioDownloadProgress.value = "جاري تحميل أصوات الشيوخ (0/$pendingCount)..."
        DhikrAudioRepository.prefetchAllSheikhAudio(appCtx, all) { done, total ->
            if (done >= total) {
                _dhikrAudioDownloadProgress.value = "تم حفظ جميع أصوات الشيوخ على جهازك للعمل بدون إنترنت ✓"
            } else {
                _dhikrAudioDownloadProgress.value = "جاري تحميل أصوات الشيوخ ($done/$total)..."
            }
        }
    }

    fun stopDhikrVoice() {
        DhikrPlaybackService.stopSpeaking(getApplication())
    }

    fun sendTestDhikrReminderNow() {
        DhikrReminderReceiver.triggerReminderInternal(
            context = getApplication(),
            isManualPreview = true
        )
    }

    fun resolveAyah(surahId: Int, ayahNumber: Int): Ayah? = quranRepo.getAyah(surahId, ayahNumber)

    fun loadAyahTafsir(ayah: Ayah, book: TafsirBook = _selectedTafsirBook.value) {
        _selectedTafsirBook.value = book
        tafsirLoadJob?.cancel()
        tafsirLoadJob = viewModelScope.launch {
            _ayahTafsirUiState.value = AyahTafsirUiState(isLoading = true)
            val res = tafsirRepo.getAyahTafsir(book, ayah.surahId, ayah.numberInSurah)
            _ayahTafsirUiState.value = res.fold(
                onSuccess = { AyahTafsirUiState(isLoading = false, result = it) },
                onFailure = {
                    AyahTafsirUiState(
                        isLoading = false,
                        errorMessage = it.message ?: "تعذر تحميل التفسير حالياً"
                    )
                }
            )
        }
    }

    fun selectAyahReciter(reciter: AyahReciter, activeAyah: Ayah?) {
        _selectedAyahReciter.value = reciter
        viewModelScope.launch { settingsRepo.setSelectedOfflineReciter(reciter.id) }
        val currentlyActive = _ayahAudioUiState.value
        if (activeAyah != null &&
            currentlyActive.activeAyahGlobalNumber == activeAyah.globalNumber &&
            (currentlyActive.isPlaying || currentlyActive.isBuffering)
        ) {
            playSingleAyah(activeAyah, reciter)
        }
    }

    fun toggleSingleAyahAudio(ayah: Ayah) {
        val current = _ayahAudioUiState.value
        if (current.activeAyahGlobalNumber == ayah.globalNumber && (current.isPlaying || current.isBuffering)) {
            stopSingleAyahAudio()
            return
        }
        playSingleAyah(ayah, _selectedAyahReciter.value)
    }

    private fun playSingleAyah(ayah: Ayah, reciter: AyahReciter) {
        stopSingleAyahAudio()
        stopQuranRecitation()
        stopOfflineSurahPlayback()
        stopSheikhPreview()
        val radioState = RadioController.state.value
        if (radioState.isPlaying || radioState.isBuffering) {
            runCatching { RadioPlaybackService.stopRadio(getApplication()) }
        }

        val perAyahUrls = listOfNotNull(
            reciter.buildPrimaryUrl(ayah.surahId, ayah.numberInSurah),
            reciter.buildBackupUrl(ayah.globalNumber)
        ).distinct()

        // If this reciter lacks per-ayah EveryAyah clips (e.g. Hatem Waer / Hassan Saleh)
        // OR the surah is already downloaded offline, play the exact ayah range via MP3Quran timing.
        val localFile = offlineRecitationRepo.getDownloadedFile(reciter.id, ayah.surahId)
        if (perAyahUrls.isEmpty() || localFile != null) {
            playSingleAyahFromSurahTiming(ayah, reciter, localFile)
            return
        }

        if (!isNetworkConnected(getApplication())) {
            _ayahAudioUiState.value = AyahAudioUiState(
                activeAyahGlobalNumber = ayah.globalNumber,
                errorMessage = "الرجاء الاتصال بالإنترنت لسماع تلاوة الآية"
            )
            return
        }

        _ayahAudioUiState.value = AyahAudioUiState(
            activeAyahGlobalNumber = ayah.globalNumber,
            isBuffering = true,
            isPlaying = false
        )

        val started = runCatching {
            var urlIndex = 0
            val player = ExoPlayerHelper.buildAudioPlayer(
                context = getApplication(),
                usage = C.USAGE_MEDIA,
                handleAudioFocus = true
            )
            ayahExoPlayer = player
            player.addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    when (playbackState) {
                        Player.STATE_BUFFERING -> {
                            _ayahAudioUiState.value = _ayahAudioUiState.value.copy(isBuffering = true)
                        }
                        Player.STATE_READY -> {
                            _ayahAudioUiState.value = _ayahAudioUiState.value.copy(
                                isBuffering = false,
                                isPlaying = true,
                                errorMessage = null
                            )
                        }
                        Player.STATE_ENDED -> stopSingleAyahAudio()
                        Player.STATE_IDLE -> Unit
                    }
                }

                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    if (_ayahAudioUiState.value.activeAyahGlobalNumber == ayah.globalNumber) {
                        _ayahAudioUiState.value = _ayahAudioUiState.value.copy(
                            isPlaying = isPlaying,
                            isBuffering = if (isPlaying) false else _ayahAudioUiState.value.isBuffering
                        )
                    }
                }

                override fun onPlayerError(error: PlaybackException) {
                    urlIndex++
                    if (urlIndex < perAyahUrls.size) {
                        runCatching {
                            player.setMediaItem(MediaItem.fromUri(perAyahUrls[urlIndex]))
                            player.prepare()
                            player.playWhenReady = true
                        }.onFailure {
                            playSingleAyahFromSurahTiming(ayah, reciter, localFile)
                        }
                    } else {
                        playSingleAyahFromSurahTiming(ayah, reciter, localFile)
                    }
                }
            })

            player.setMediaItem(MediaItem.fromUri(perAyahUrls.first()))
            player.prepare()
            player.playWhenReady = true
            true
        }.getOrDefault(false)

        if (!started) {
            _ayahAudioUiState.value = AyahAudioUiState(
                activeAyahGlobalNumber = ayah.globalNumber,
                errorMessage = "تعذر تهيئة مشغل التلاوة"
            )
        }
    }

    private fun playSingleAyahFromSurahTiming(ayah: Ayah, reciter: AyahReciter, localFile: java.io.File?) {
        val uri = when {
            localFile != null -> Uri.fromFile(localFile)
            else -> {
                if (!isNetworkConnected(getApplication())) {
                    _ayahAudioUiState.value = AyahAudioUiState(
                        activeAyahGlobalNumber = ayah.globalNumber,
                        errorMessage = "قم بتحميل السورة أولاً أو اتصل بالإنترنت لسماع الآية"
                    )
                    return
                }
                val streamUrl = reciter.buildSurahStreamUrl(ayah.surahId) ?: run {
                    _ayahAudioUiState.value = AyahAudioUiState(
                        activeAyahGlobalNumber = ayah.globalNumber,
                        errorMessage = "تعذر تشغيل صوت الآية لهذا القارئ حالياً"
                    )
                    return
                }
                Uri.parse(streamUrl)
            }
        }

        _ayahAudioUiState.value = AyahAudioUiState(
            activeAyahGlobalNumber = ayah.globalNumber,
            isBuffering = true,
            isPlaying = false
        )

        ayahClipMonitorJob?.cancel()
        ayahClipMonitorJob = viewModelScope.launch {
            val timings = ayahTimingRepo.getSurahTimings(reciter.mp3QuranReadId, ayah.surahId)
            val seg = AyahTimingRepository.findSegmentForAyah(timings, ayah.numberInSurah)
            if (seg == null) {
                _ayahAudioUiState.value = AyahAudioUiState(
                    activeAyahGlobalNumber = ayah.globalNumber,
                    errorMessage = "تعذر تحديد توقيت هذه الآية، جرب التشغيل المستمر للسورة"
                )
                return@launch
            }

            runCatching {
                ayahExoPlayer?.release()
                val player = ExoPlayerHelper.buildAudioPlayer(
                    context = getApplication(),
                    usage = C.USAGE_MEDIA,
                    handleAudioFocus = true
                )
                ayahExoPlayer = player
                player.addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        when (playbackState) {
                            Player.STATE_BUFFERING -> {
                                _ayahAudioUiState.value = _ayahAudioUiState.value.copy(isBuffering = true)
                            }
                            Player.STATE_READY -> {
                                _ayahAudioUiState.value = _ayahAudioUiState.value.copy(
                                    isBuffering = false,
                                    isPlaying = true,
                                    errorMessage = null
                                )
                            }
                            Player.STATE_ENDED -> stopSingleAyahAudio()
                            Player.STATE_IDLE -> Unit
                        }
                    }

                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        if (_ayahAudioUiState.value.activeAyahGlobalNumber == ayah.globalNumber) {
                            _ayahAudioUiState.value = _ayahAudioUiState.value.copy(
                                isPlaying = isPlaying,
                                isBuffering = if (isPlaying) false else _ayahAudioUiState.value.isBuffering
                            )
                        }
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        _ayahAudioUiState.value = AyahAudioUiState(
                            activeAyahGlobalNumber = ayah.globalNumber,
                            errorMessage = "تعذر تشغيل صوت الآية حالياً"
                        )
                    }
                })
                player.setMediaItem(MediaItem.fromUri(uri))
                player.prepare()
                player.seekTo(seg.startMs)
                player.playWhenReady = true

                while (ayahExoPlayer === player) {
                    delay(120L)
                    if (player.isPlaying && player.currentPosition >= seg.endMs) {
                        stopSingleAyahAudio()
                        break
                    }
                }
            }.onFailure {
                _ayahAudioUiState.value = AyahAudioUiState(
                    activeAyahGlobalNumber = ayah.globalNumber,
                    errorMessage = "تعذر تهيئة مشغل التلاوة"
                )
            }
        }
    }

    fun stopSingleAyahAudio() {
        ayahClipMonitorJob?.cancel()
        ayahClipMonitorJob = null
        runCatching {
            ayahExoPlayer?.stop()
            ayahExoPlayer?.release()
        }
        ayahExoPlayer = null
        _ayahAudioUiState.value = AyahAudioUiState()
    }

    private fun loadInitialHadiths() {
        hadithSearchJob?.cancel()
        hadithSearchJob = viewModelScope.launch {
            _isLoadingHadiths.value = true
            hadithRepo.browseFlow(_selectedHadithCollection.value).collect { state ->
                _hadithSearchState.value = state
                _isLoadingHadiths.value = false
            }
        }
    }

    fun selectHadithCollection(collection: HadithCollection) {
        _selectedHadithCollection.value = collection
        executeHadithSearch(_hadithQuery.value, collection, debounce = false)
    }

    fun updateHadithQuery(query: String) {
        _hadithQuery.value = query
        executeHadithSearch(query, _selectedHadithCollection.value, debounce = true)
    }

    fun submitHadithSearch(query: String = _hadithQuery.value) {
        _hadithQuery.value = query
        executeHadithSearch(query, _selectedHadithCollection.value, debounce = false)
    }

    private fun executeHadithSearch(
        query: String,
        collection: HadithCollection,
        debounce: Boolean = false
    ) {
        hadithSearchJob?.cancel()
        hadithSearchJob = viewModelScope.launch {
            val trimmed = query.trim()
            if (trimmed.length < 2) {
                var first = true
                hadithRepo.browseFlow(collection).collect { state ->
                    _hadithSearchState.value = state
                    if (first) {
                        first = false
                        _isLoadingHadiths.value = false
                    }
                }
                _isLoadingHadiths.value = false
                return@launch
            }

            val instantState = withContext(Dispatchers.Default) {
                hadithRepo.searchInstantLocal(trimmed, collection)
            }
            _hadithSearchState.value = instantState

            if (debounce) {
                delay(550L)
            }
            _isLoadingHadiths.value = true
            val remoteState = hadithRepo.searchRemoteAndCached(trimmed, collection)
            _hadithSearchState.value = remoteState
            _isLoadingHadiths.value = false
        }
    }

    fun openHadithDetail(cluster: HadithCluster) {
        _selectedHadithDetail.value = cluster
        if (cluster.externalHadeethEncId != null) {
            viewModelScope.launch {
                _isLoadingHadithDetail.value = true
                val enriched = hadithRepo.enrichClusterDetail(cluster)
                if (_selectedHadithDetail.value?.id == cluster.id) {
                    _selectedHadithDetail.value = enriched
                }
                _isLoadingHadithDetail.value = false
            }
        }
    }

    fun closeHadithDetail() {
        _selectedHadithDetail.value = null
        _isLoadingHadithDetail.value = false
    }

    fun getAllSurahs(): List<Surah> = quranRepo.getAllSurahs()
    fun getJuzList(): List<JuzInfo> = quranRepo.getJuzList()
    fun getPage(pageNumber: Int): MushafPage? = quranRepo.getPage(pageNumber)
    fun getSurah(surahId: Int): Surah? = quranRepo.getSurah(surahId)
    fun searchQuran(query: String): QuranSearchResults = quranRepo.search(query)

    fun todayDayKey(): String = settingsRepo.todayDayKey()

    fun markAyahForSlot(ayah: Ayah, slot: BookmarkSlot) {
        viewModelScope.launch {
            val snippetWords = ayah.text.split(" ").take(10).joinToString(" ")
            val bm = QuranBookmark(
                surahId = ayah.surahId,
                surahName = ayah.surahName,
                ayahNumberInSurah = ayah.numberInSurah,
                page = ayah.page,
                juz = ayah.juz,
                hizbQuarter = ayah.hizbQuarter,
                snippet = snippetWords
            )
            settingsRepo.saveBookmarkForSlot(slot, bm)
        }
    }

    fun clearBookmarkSlot(slot: BookmarkSlot) {
        viewModelScope.launch { settingsRepo.clearBookmarkSlot(slot) }
    }

    fun startKhatmahPlan(targetDays: Int, startPage: Int = 1) {
        viewModelScope.launch {
            settingsRepo.startKhatmahPlan(targetDays, startPage)
            val firstAyah = quranRepo.getPage(startPage)?.ayahs?.firstOrNull()
            if (firstAyah != null) {
                markAyahForSlot(firstAyah, BookmarkSlot.WIRD)
            }
        }
    }

    fun updateKhatmahTargetDays(targetDays: Int) {
        viewModelScope.launch { settingsRepo.updateKhatmahTargetDays(targetDays) }
    }

    fun completeTodayWird() {
        val plan = khatmahPlan.value
        val summary = KhatmahCalculator.computeDailyTarget(plan, settingsRepo.todayDayKey())
        val nextPage = summary.todayToPage + 1
        viewModelScope.launch {
            settingsRepo.advanceKhatmahProgress(nextPage = nextPage, markTodayCompleted = true)
            val clampedPage = nextPage.coerceIn(1, 604)
            val ayah = quranRepo.getPage(clampedPage)?.ayahs?.firstOrNull()
            if (ayah != null) {
                markAyahForSlot(ayah, BookmarkSlot.WIRD)
            }
        }
    }

    fun setKhatmahPageManually(page: Int) {
        val safePage = page.coerceIn(1, 604)
        viewModelScope.launch {
            settingsRepo.advanceKhatmahProgress(nextPage = safePage, markTodayCompleted = false)
            val ayah = quranRepo.getPage(safePage)?.ayahs?.firstOrNull()
            if (ayah != null) {
                markAyahForSlot(ayah, BookmarkSlot.WIRD)
            }
        }
    }

    fun resetKhatmahPlan() {
        viewModelScope.launch {
            settingsRepo.resetKhatmahPlan()
            settingsRepo.clearBookmarkSlot(BookmarkSlot.WIRD)
        }
    }

    fun cancelKhatmahPlan() {
        viewModelScope.launch {
            settingsRepo.resetKhatmahPlan()
            settingsRepo.clearBookmarkSlot(BookmarkSlot.WIRD)
        }
    }

    fun resolveWirdAyahSpan(fromPage: Int, toPage: Int): KhatmahWirdAyahSpan? =
        quranRepo.resolveWirdAyahSpan(fromPage, toPage)

    fun selectOfflineReciter(reciterId: String) {
        viewModelScope.launch { settingsRepo.setSelectedOfflineReciter(reciterId) }
        val ayahMatch = AYAH_RECITERS.firstOrNull { it.id == reciterId }
        if (ayahMatch != null) _selectedAyahReciter.value = ayahMatch
    }

    fun downloadSurahForReciter(reciter: OfflineReciter, surahId: Int) {
        offlineRecitationRepo.downloadSurah(reciter, surahId)
    }

    fun downloadFullMushafForReciter(reciter: OfflineReciter) {
        offlineRecitationRepo.downloadFullMushaf(reciter)
    }

    fun cancelFullMushafDownload(reciterId: String) {
        offlineRecitationRepo.cancelFullMushaf(reciterId)
    }

    fun cancelSurahDownload(reciterId: String, surahId: Int) {
        offlineRecitationRepo.cancelDownload(reciterId, surahId)
    }

    fun deleteDownloadedSurah(reciterId: String, surahId: Int) {
        val playing = _offlinePlaybackState.value
        if (playing.reciterId == reciterId && playing.surahId == surahId) {
            stopOfflineSurahPlayback(saveProgress = false)
        }
        offlineRecitationRepo.deleteSurah(reciterId, surahId)
    }

    fun deleteAllDownloadedForReciter(reciterId: String) {
        if (_offlinePlaybackState.value.reciterId == reciterId) {
            stopOfflineSurahPlayback(saveProgress = false)
        }
        offlineRecitationRepo.deleteAllForReciter(reciterId)
    }

    fun startQuranRecitation(
        surahId: Int,
        startAyahNumber: Int = 1,
        reciter: OfflineReciter = OFFLINE_RECITERS.firstOrNull { it.id == selectedOfflineReciterId.value }
            ?: OFFLINE_RECITERS.first()
    ) {
        val safeSurah = surahId.coerceIn(1, 114)
        val safeAyah = startAyahNumber.coerceAtLeast(1)
        val surahName = quranRepo.getSurah(safeSurah)?.name ?: "سورة $safeSurah"
        val initialPage = quranRepo.getAyah(safeSurah, safeAyah)?.page ?: 1

        stopQuranRecitation(resetState = false)
        stopSingleAyahAudio()
        stopOfflineSurahPlayback()
        stopSheikhPreview()
        val radioState = RadioController.state.value
        if (radioState.isPlaying || radioState.isBuffering) {
            runCatching { RadioPlaybackService.stopRadio(getApplication()) }
        }

        val localFile = offlineRecitationRepo.getDownloadedFile(reciter.id, safeSurah)
        val mediaUri = when {
            localFile != null -> Uri.fromFile(localFile)
            else -> {
                if (!isNetworkConnected(getApplication())) {
                    _recitationPlayerState.value = RecitationPlayerUiState(
                        isActive = true,
                        reciter = reciter,
                        surahId = safeSurah,
                        surahName = surahName,
                        currentAyahNumber = safeAyah,
                        currentPageNumber = initialPage,
                        errorMessage = "لا يوجد إنترنت وهذه السورة غير محمّلة بعد"
                    )
                    return
                }
                Uri.parse(reciter.buildSurahStreamUrl(safeSurah))
            }
        }

        currentRecitationTimings = emptyList()
        _recitationPlayerState.value = RecitationPlayerUiState(
            isActive = true,
            reciter = reciter,
            surahId = safeSurah,
            surahName = surahName,
            currentAyahNumber = safeAyah,
            currentPageNumber = initialPage,
            isOfflineFile = localFile != null,
            isBuffering = localFile == null,
            isPlaying = localFile != null
        )

        val started = runCatching {
            val player = ExoPlayerHelper.buildAudioPlayer(
                context = getApplication(),
                usage = C.USAGE_MEDIA,
                handleAudioFocus = true
            )
            recitationExoPlayer = player
            player.addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    when (playbackState) {
                        Player.STATE_BUFFERING -> {
                            _recitationPlayerState.value = _recitationPlayerState.value.copy(isBuffering = true)
                        }
                        Player.STATE_READY -> {
                            _recitationPlayerState.value = _recitationPlayerState.value.copy(
                                isBuffering = false,
                                isPlaying = player.isPlaying,
                                durationMs = player.duration.coerceAtLeast(0L),
                                errorMessage = null
                            )
                        }
                        Player.STATE_ENDED -> {
                            if (safeSurah < 114) {
                                startQuranRecitation(
                                    surahId = safeSurah + 1,
                                    startAyahNumber = 1,
                                    reciter = reciter
                                )
                            } else {
                                stopQuranRecitation()
                            }
                        }
                        Player.STATE_IDLE -> Unit
                    }
                }

                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    _recitationPlayerState.value = _recitationPlayerState.value.copy(
                        isPlaying = isPlaying,
                        isBuffering = if (isPlaying) false else _recitationPlayerState.value.isBuffering
                    )
                }

                override fun onPlayerError(error: PlaybackException) {
                    _recitationPlayerState.value = _recitationPlayerState.value.copy(
                        isBuffering = false,
                        isPlaying = false,
                        errorMessage = "تعذر تشغيل التلاوة حالياً، جرب قارئاً آخر"
                    )
                }
            })

            player.setMediaItem(MediaItem.fromUri(mediaUri))
            player.prepare()
            player.playWhenReady = true
            true
        }.getOrDefault(false)

        if (!started) {
            _recitationPlayerState.value = _recitationPlayerState.value.copy(
                isBuffering = false,
                isPlaying = false,
                errorMessage = "تعذر تهيئة مشغل التلاوة"
            )
            return
        }

        recitationTimingsJob?.cancel()
        recitationTimingsJob = viewModelScope.launch {
            val timings = ayahTimingRepo.getSurahTimings(reciter, safeSurah)
            if (_recitationPlayerState.value.surahId == safeSurah &&
                _recitationPlayerState.value.reciter.id == reciter.id
            ) {
                currentRecitationTimings = timings
                if (safeAyah > 1) {
                    val targetSeg = AyahTimingRepository.findSegmentForAyah(timings, safeAyah)
                    if (targetSeg != null) {
                        runCatching { recitationExoPlayer?.seekTo(targetSeg.startMs) }
                    }
                }
            }
        }

        recitationPollJob?.cancel()
        recitationPollJob = viewModelScope.launch {
            while (_recitationPlayerState.value.isActive) {
                delay(180L)
                val player = recitationExoPlayer ?: break
                val posMs = runCatching { player.currentPosition }.getOrDefault(0L)
                val durMs = runCatching { player.duration }.getOrDefault(0L).coerceAtLeast(0L)
                val seg = AyahTimingRepository.findAyahAtPosition(currentRecitationTimings, posMs)
                val cur = _recitationPlayerState.value
                val nextAyah = seg?.ayahNumber ?: cur.currentAyahNumber
                val nextPage = if (nextAyah != cur.currentAyahNumber) {
                    quranRepo.getAyah(cur.surahId, nextAyah)?.page ?: cur.currentPageNumber
                } else {
                    cur.currentPageNumber
                }
                if (nextAyah != cur.currentAyahNumber || nextPage != cur.currentPageNumber || durMs != cur.durationMs) {
                    _recitationPlayerState.value = cur.copy(
                        currentAyahNumber = nextAyah,
                        currentPageNumber = nextPage,
                        positionMs = posMs,
                        durationMs = durMs
                    )
                }
            }
        }
    }

    fun toggleQuranRecitationPlayPause() {
        val player = recitationExoPlayer
        if (player == null) {
            val cur = _recitationPlayerState.value
            if (cur.isActive) {
                startQuranRecitation(cur.surahId, cur.currentAyahNumber, cur.reciter)
            }
            return
        }
        runCatching {
            if (player.isPlaying) {
                player.pause()
            } else {
                player.play()
            }
        }
    }

    fun skipToNextRecitedAyah() {
        val cur = _recitationPlayerState.value
        val player = recitationExoPlayer ?: return
        val timings = currentRecitationTimings
        if (timings.isNotEmpty()) {
            val nextSeg = timings.firstOrNull { it.ayahNumber > cur.currentAyahNumber }
            if (nextSeg != null) {
                runCatching { player.seekTo(nextSeg.startMs) }
                val nextPage = quranRepo.getAyah(cur.surahId, nextSeg.ayahNumber)?.page ?: cur.currentPageNumber
                _recitationPlayerState.value = cur.copy(
                    currentAyahNumber = nextSeg.ayahNumber,
                    currentPageNumber = nextPage,
                    positionMs = nextSeg.startMs
                )
                return
            }
        }
        if (cur.surahId < 114) {
            startQuranRecitation(cur.surahId + 1, 1, cur.reciter)
        }
    }

    fun skipToPrevRecitedAyah() {
        val cur = _recitationPlayerState.value
        val player = recitationExoPlayer ?: return
        val timings = currentRecitationTimings
        if (timings.isNotEmpty()) {
            val prevSeg = timings.lastOrNull { it.ayahNumber < cur.currentAyahNumber }
            if (prevSeg != null) {
                runCatching { player.seekTo(prevSeg.startMs) }
                val prevPage = quranRepo.getAyah(cur.surahId, prevSeg.ayahNumber)?.page ?: cur.currentPageNumber
                _recitationPlayerState.value = cur.copy(
                    currentAyahNumber = prevSeg.ayahNumber,
                    currentPageNumber = prevPage,
                    positionMs = prevSeg.startMs
                )
                return
            }
        }
        if (cur.surahId > 1) {
            startQuranRecitation(cur.surahId - 1, 1, cur.reciter)
        }
    }

    fun changeQuranRecitationReciter(reciter: OfflineReciter) {
        selectOfflineReciter(reciter.id)
        val cur = _recitationPlayerState.value
        if (cur.isActive) {
            startQuranRecitation(
                surahId = cur.surahId,
                startAyahNumber = cur.currentAyahNumber.coerceAtLeast(1),
                reciter = reciter
            )
        } else {
            _recitationPlayerState.value = cur.copy(reciter = reciter)
        }
    }

    fun stopQuranRecitation(resetState: Boolean = true) {
        recitationPollJob?.cancel()
        recitationPollJob = null
        recitationTimingsJob?.cancel()
        recitationTimingsJob = null
        currentRecitationTimings = emptyList()
        runCatching {
            recitationExoPlayer?.stop()
            recitationExoPlayer?.release()
        }
        recitationExoPlayer = null
        if (resetState) {
            _recitationPlayerState.value = RecitationPlayerUiState(
                reciter = OFFLINE_RECITERS.firstOrNull { it.id == selectedOfflineReciterId.value }
                    ?: OFFLINE_RECITERS.first()
            )
        }
    }

    fun toggleOfflineSurahPlayback(reciter: OfflineReciter, surahId: Int, surahName: String) {
        val current = _offlinePlaybackState.value
        if (current.reciterId == reciter.id && current.surahId == surahId && offlineSurahExoPlayer != null) {
            togglePlayPauseOfflineSurah()
            return
        }
        openAndPlayOfflineSurah(reciter = reciter, surahId = surahId, surahName = surahName)
    }

    fun openAndPlayOfflineSurah(
        reciter: OfflineReciter,
        surahId: Int,
        surahName: String,
        revelationTypeAr: String = "",
        ayahCount: Int = 0,
        autoPlayIfLoaded: Boolean = true
    ) {
        val current = _offlinePlaybackState.value
        val existingPlayer = offlineSurahExoPlayer
        if (current.reciterId == reciter.id && current.surahId == surahId && existingPlayer != null &&
            current.errorMessage == null
        ) {
            if (autoPlayIfLoaded && !existingPlayer.isPlaying) {
                if (current.hasEnded) {
                    existingPlayer.seekTo(0L)
                    _offlinePlaybackState.value = current.copy(hasEnded = false, positionMs = 0L, isResumedFromSaved = false)
                }
                existingPlayer.playWhenReady = true
                startOfflinePlaybackTicker(reciter.id, surahId)
            }
            return
        }

        stopOfflineSurahPlayback(saveProgress = true)
        stopQuranRecitation()
        stopSingleAyahAudio()
        stopSheikhPreview()
        val radioState = RadioController.state.value
        if (radioState.isPlaying || radioState.isBuffering) {
            runCatching { RadioPlaybackService.stopRadio(getApplication()) }
        }

        val localFile = offlineRecitationRepo.getDownloadedFile(reciter.id, surahId)
        val savedPositionMs = offlineRecitationRepo.getSavedPlaybackPosition(reciter.id, surahId)
        val uris = if (localFile != null) {
            listOf(Uri.fromFile(localFile))
        } else {
            if (!isNetworkConnected(getApplication())) {
                _offlinePlaybackState.value = OfflineSurahPlaybackState(
                    reciterId = reciter.id,
                    surahId = surahId,
                    surahName = surahName,
                    reciterName = reciter.nameAr,
                    revelationTypeAr = revelationTypeAr,
                    ayahCount = ayahCount,
                    positionMs = savedPositionMs,
                    isResumedFromSaved = savedPositionMs > 0L,
                    errorMessage = "قم بتحميل السورة أولاً أو اتصل بالإنترنت لتشغيلها"
                )
                return
            }
            reciter.buildSurahDownloadUrls(surahId).map { Uri.parse(it) }
        }

        _offlinePlaybackState.value = OfflineSurahPlaybackState(
            reciterId = reciter.id,
            surahId = surahId,
            surahName = surahName,
            reciterName = reciter.nameAr,
            revelationTypeAr = revelationTypeAr,
            ayahCount = ayahCount,
            isOfflineFile = localFile != null,
            isBuffering = true,
            isPlaying = false,
            positionMs = savedPositionMs,
            isResumedFromSaved = savedPositionMs > 0L
        )

        val started = runCatching {
            var idx = 0
            var verifiedSavedClamp = false
            val player = ExoPlayerHelper.buildAudioPlayer(
                context = getApplication(),
                usage = C.USAGE_MEDIA,
                handleAudioFocus = true
            )
            offlineSurahExoPlayer = player
            player.addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (_offlinePlaybackState.value.surahId != surahId || _offlinePlaybackState.value.reciterId != reciter.id) {
                        return
                    }
                    when (playbackState) {
                        Player.STATE_BUFFERING -> {
                            _offlinePlaybackState.value = _offlinePlaybackState.value.copy(isBuffering = true)
                        }
                        Player.STATE_READY -> {
                            val dur = player.duration.takeIf { it > 0L } ?: 0L
                            var curPos = player.currentPosition.coerceAtLeast(0L)
                            if (!verifiedSavedClamp && dur > 0L) {
                                verifiedSavedClamp = true
                                if (savedPositionMs >= dur - 1_000L) {
                                    offlineRecitationRepo.clearPlaybackPosition(reciter.id, surahId)
                                    player.seekTo(0L)
                                    curPos = 0L
                                    _offlinePlaybackState.value = _offlinePlaybackState.value.copy(
                                        isResumedFromSaved = false
                                    )
                                }
                            }
                            _offlinePlaybackState.value = _offlinePlaybackState.value.copy(
                                isBuffering = false,
                                isPlaying = player.isPlaying,
                                durationMs = dur,
                                positionMs = if (dur > 0L) curPos.coerceAtMost(dur) else curPos,
                                errorMessage = null
                            )
                            startOfflinePlaybackTicker(reciter.id, surahId)
                        }
                        Player.STATE_ENDED -> {
                            offlinePlaybackTickerJob?.cancel()
                            offlineRecitationRepo.clearPlaybackPosition(reciter.id, surahId)
                            runCatching {
                                player.playWhenReady = false
                                player.seekTo(0L)
                            }
                            _offlinePlaybackState.value = _offlinePlaybackState.value.copy(
                                isPlaying = false,
                                isBuffering = false,
                                positionMs = 0L,
                                isResumedFromSaved = false,
                                hasEnded = true
                            )
                        }
                        Player.STATE_IDLE -> Unit
                    }
                }

                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    if (_offlinePlaybackState.value.surahId == surahId && _offlinePlaybackState.value.reciterId == reciter.id) {
                        val dur = player.duration.takeIf { it > 0L } ?: _offlinePlaybackState.value.durationMs
                        val pos = player.currentPosition.coerceAtLeast(0L)
                        _offlinePlaybackState.value = _offlinePlaybackState.value.copy(
                            isPlaying = isPlaying,
                            isBuffering = if (isPlaying) false else _offlinePlaybackState.value.isBuffering,
                            positionMs = if (dur > 0L) pos.coerceAtMost(dur) else pos,
                            durationMs = dur,
                            hasEnded = if (isPlaying) false else _offlinePlaybackState.value.hasEnded
                        )
                        if (isPlaying) {
                            startOfflinePlaybackTicker(reciter.id, surahId)
                        } else if (!_offlinePlaybackState.value.hasEnded) {
                            offlineRecitationRepo.savePlaybackPosition(reciter.id, surahId, pos, dur)
                        }
                    }
                }

                override fun onPlayerError(error: PlaybackException) {
                    idx++
                    if (idx < uris.size) {
                        runCatching {
                            player.setMediaItem(MediaItem.fromUri(uris[idx]), savedPositionMs)
                            player.prepare()
                            player.playWhenReady = true
                        }.onFailure {
                            offlinePlaybackTickerJob?.cancel()
                            _offlinePlaybackState.value = _offlinePlaybackState.value.copy(
                                isBuffering = false,
                                isPlaying = false,
                                errorMessage = "تعذر تشغيل السورة حالياً"
                            )
                        }
                    } else {
                        offlinePlaybackTickerJob?.cancel()
                        _offlinePlaybackState.value = _offlinePlaybackState.value.copy(
                            isBuffering = false,
                            isPlaying = false,
                            errorMessage = "تعذر تشغيل السورة حالياً"
                        )
                    }
                }
            })

            player.setMediaItem(MediaItem.fromUri(uris.first()), savedPositionMs)
            player.prepare()
            player.playWhenReady = true
            startOfflinePlaybackTicker(reciter.id, surahId)
            true
        }.getOrDefault(false)

        if (!started) {
            _offlinePlaybackState.value = OfflineSurahPlaybackState(
                reciterId = reciter.id,
                surahId = surahId,
                surahName = surahName,
                reciterName = reciter.nameAr,
                revelationTypeAr = revelationTypeAr,
                ayahCount = ayahCount,
                positionMs = savedPositionMs,
                isResumedFromSaved = savedPositionMs > 0L,
                errorMessage = "تعذر تهيئة مشغل التلاوة"
            )
        }
    }

    fun togglePlayPauseOfflineSurah() {
        val current = _offlinePlaybackState.value
        val player = offlineSurahExoPlayer
        val reciterId = current.reciterId
        val surahId = current.surahId
        if (player == null || reciterId == null || surahId == null || current.errorMessage != null) {
            if (reciterId != null && surahId != null) {
                val reciter = OFFLINE_RECITERS.firstOrNull { it.id == reciterId } ?: OFFLINE_RECITERS.first()
                openAndPlayOfflineSurah(
                    reciter = reciter,
                    surahId = surahId,
                    surahName = current.surahName,
                    revelationTypeAr = current.revelationTypeAr,
                    ayahCount = current.ayahCount
                )
            }
            return
        }

        if (player.isPlaying) {
            val dur = player.duration.takeIf { it > 0L } ?: current.durationMs
            val pos = player.currentPosition.coerceAtLeast(0L)
            player.pause()
            offlinePlaybackTickerJob?.cancel()
            offlineRecitationRepo.savePlaybackPosition(reciterId, surahId, pos, dur)
            _offlinePlaybackState.value = current.copy(
                isPlaying = false,
                isBuffering = false,
                positionMs = if (dur > 0L) pos.coerceAtMost(dur) else pos,
                durationMs = dur
            )
        } else {
            if (current.hasEnded || player.playbackState == Player.STATE_ENDED) {
                player.seekTo(0L)
                _offlinePlaybackState.value = current.copy(
                    hasEnded = false,
                    positionMs = 0L,
                    isResumedFromSaved = false
                )
            }
            player.playWhenReady = true
            player.play()
            startOfflinePlaybackTicker(reciterId, surahId)
        }
    }

    fun seekOfflineSurahTo(positionMs: Long) {
        val current = _offlinePlaybackState.value
        val reciterId = current.reciterId ?: return
        val surahId = current.surahId ?: return
        val player = offlineSurahExoPlayer ?: return
        val dur = player.duration.takeIf { it > 0L } ?: current.durationMs
        val target = if (dur > 0L) positionMs.coerceIn(0L, dur) else positionMs.coerceAtLeast(0L)
        runCatching { player.seekTo(target) }
        offlineRecitationRepo.savePlaybackPosition(reciterId, surahId, target, dur)
        _offlinePlaybackState.value = current.copy(
            positionMs = target,
            durationMs = dur,
            hasEnded = false,
            isResumedFromSaved = false
        )
    }

    fun skipOfflineSurahBy(deltaMs: Long) {
        val current = _offlinePlaybackState.value
        val playerPos = offlineSurahExoPlayer?.currentPosition?.takeIf { it >= 0L } ?: current.positionMs
        seekOfflineSurahTo(playerPos + deltaMs)
    }

    fun restartOfflineSurah() {
        val current = _offlinePlaybackState.value
        val reciterId = current.reciterId ?: return
        val surahId = current.surahId ?: return
        offlineRecitationRepo.clearPlaybackPosition(reciterId, surahId)
        val player = offlineSurahExoPlayer
        if (player == null) {
            val reciter = OFFLINE_RECITERS.firstOrNull { it.id == reciterId } ?: OFFLINE_RECITERS.first()
            openAndPlayOfflineSurah(reciter, surahId, current.surahName, current.revelationTypeAr, current.ayahCount)
            return
        }
        runCatching {
            player.seekTo(0L)
            player.playWhenReady = true
            player.play()
        }
        _offlinePlaybackState.value = current.copy(
            positionMs = 0L,
            hasEnded = false,
            isResumedFromSaved = false,
            isPlaying = true
        )
        startOfflinePlaybackTicker(reciterId, surahId)
    }

    private fun startOfflinePlaybackTicker(reciterId: String, surahId: Int) {
        offlinePlaybackTickerJob?.cancel()
        offlinePlaybackTickerJob = viewModelScope.launch {
            var tickCount = 0
            while (true) {
                val player = offlineSurahExoPlayer ?: break
                val state = _offlinePlaybackState.value
                if (state.reciterId != reciterId || state.surahId != surahId) break
                val dur = player.duration.takeIf { it > 0L } ?: state.durationMs
                val pos = player.currentPosition.coerceAtLeast(0L)
                val clampedPos = if (dur > 0L) pos.coerceAtMost(dur) else pos
                if (clampedPos != state.positionMs || dur != state.durationMs) {
                    _offlinePlaybackState.value = state.copy(
                        positionMs = clampedPos,
                        durationMs = dur,
                        isPlaying = player.isPlaying
                    )
                }
                tickCount++
                if (player.isPlaying && tickCount % 8 == 0) {
                    offlineRecitationRepo.savePlaybackPosition(reciterId, surahId, clampedPos, dur)
                }
                delay(250L)
            }
        }
    }

    fun stopOfflineSurahPlayback(saveProgress: Boolean = true) {
        offlinePlaybackTickerJob?.cancel()
        offlinePlaybackTickerJob = null
        val current = _offlinePlaybackState.value
        val player = offlineSurahExoPlayer
        if (saveProgress && !current.hasEnded && current.reciterId != null && current.surahId != null) {
            val dur = player?.duration?.takeIf { it > 0L } ?: current.durationMs
            val pos = player?.currentPosition?.takeIf { it >= 0L } ?: current.positionMs
            offlineRecitationRepo.savePlaybackPosition(current.reciterId, current.surahId, pos, dur)
        }
        runCatching {
            player?.stop()
            player?.release()
        }
        offlineSurahExoPlayer = null
        _offlinePlaybackState.value = OfflineSurahPlaybackState()
    }

    private fun formatCountdown(diffMillis: Long): String {
        val totalMinutes = (diffMillis.coerceAtLeast(0L) / 60_000L).toInt()
        val hours = totalMinutes / 60
        val mins = totalMinutes % 60
        return when {
            hours > 0 -> "بعد $hours س و $mins د"
            mins > 0 -> "بعد $mins دقيقة"
            else -> "الآن"
        }
    }

    override fun onCleared() {
        stopSheikhPreview()
        stopSingleAyahAudio()
        stopOfflineSurahPlayback()
        stopQuranRecitation()
        qiblaSensorManager.stop()
        super.onCleared()
    }
}
