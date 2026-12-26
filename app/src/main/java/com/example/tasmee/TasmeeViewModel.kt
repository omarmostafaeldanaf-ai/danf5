package com.example.tasmee

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.QuranRepository
import com.example.data.model.Ayah
import com.example.data.model.Surah
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class TasmeeViewModel(application: Application) : AndroidViewModel(application) {

    private val quranRepository = QuranRepository(application)
    private val audioRecorder = TasmeeAudioRecorder()
    private val whisperOnlineClient = WhisperOnlineClient()
    private val modelRepository = WhisperModelRepository(application)

    private val _surahs = MutableStateFlow<List<Surah>>(emptyList())
    val surahs: StateFlow<List<Surah>> = _surahs.asStateFlow()

    private val _state = MutableStateFlow(TasmeeSessionState())
    val state: StateFlow<TasmeeSessionState> = _state.asStateFlow()

    val whisperModelStatuses: StateFlow<Map<String, WhisperModelDownloadStatus>> =
        modelRepository.statuses

    private var cachedAllAyahs: List<Ayah> = emptyList()

    init {
        viewModelScope.launch {
            quranRepository.ensureLoaded()
            val allSurahs = quranRepository.getAllSurahs()
            cachedAllAyahs = quranRepository.getAllAyahs()
            _surahs.value = allSurahs
            val hasKey = whisperOnlineClient.hasConfiguredApiKey()
            _state.update {
                it.copy(
                    listening = it.listening.copy(
                        isMissingApiKey = (it.engineMode == TasmeeEngineMode.ONLINE_WHISPER && !hasKey)
                    )
                )
            }
        }
    }

    fun hasOnlineApiKey(): Boolean = whisperOnlineClient.hasConfiguredApiKey()

    fun setMode(mode: TasmeeMode) {
        stopListening()
        _state.update { current ->
            current.copy(
                mode = mode,
                listening = current.listening.copy(errorMessage = null, lastTranscript = "")
            )
        }
    }

    fun setEngineMode(engineMode: TasmeeEngineMode) {
        stopListening()
        val missingKey = engineMode == TasmeeEngineMode.ONLINE_WHISPER && !whisperOnlineClient.hasConfiguredApiKey()
        _state.update {
            it.copy(
                engineMode = engineMode,
                listening = it.listening.copy(
                    isMissingApiKey = missingKey,
                    errorMessage = null
                )
            )
        }
    }

    fun selectRange(surahId: Int, fromAyah: Int, toAyah: Int) {
        val surah = _surahs.value.firstOrNull { it.id == surahId } ?: return
        val maxAyah = surah.ayahs.size.coerceAtLeast(1)
        val safeFrom = fromAyah.coerceIn(1, maxAyah)
        val safeTo = toAyah.coerceIn(safeFrom, maxAyah)
        _state.update {
            it.copy(
                mode = TasmeeMode.RANGE,
                selectedSurahId = surahId,
                selectedFromAyah = safeFrom,
                selectedToAyah = safeTo,
                listening = it.listening.copy(errorMessage = null)
            )
        }
    }

    /**
     * Transitions from the Setup choice screen to the full Mushaf-style blank recitation page.
     * In RANGE mode, surah/juz/hizb/page/basmalah metadata are immediately populated while the body stays blank.
     * In AUTO_BLANK mode, the page starts completely empty until Whisper identifies the verse.
     */
    fun beginRecitationSession() {
        stopListening()
        val current = _state.value
        val hasOnlineKey = whisperOnlineClient.hasConfiguredApiKey()
        val missingKey = current.engineMode == TasmeeEngineMode.ONLINE_WHISPER && !hasOnlineKey

        if (current.mode == TasmeeMode.RANGE) {
            val surah = _surahs.value.firstOrNull { it.id == current.selectedSurahId }
            val ayahs = surah?.ayahs?.filter {
                it.numberInSurah in current.selectedFromAyah..current.selectedToAyah
            }.orEmpty()
            val firstAyah = ayahs.firstOrNull()
            val words = TasmeeEngine.tokenizeAyahs(ayahs)
            _state.update {
                it.copy(
                    step = TasmeeStep.RECITING,
                    words = words,
                    currentWordIndex = 0,
                    detectedSurahId = firstAyah?.surahId,
                    detectedSurahName = firstAyah?.surahName,
                    detectedStartAyah = firstAyah?.numberInSurah,
                    detectedPage = firstAyah?.page,
                    activeJuz = firstAyah?.juz,
                    activeHizbQuarter = firstAyah?.hizbQuarter,
                    showBasmalahBeforeFirstAyah = (firstAyah != null && firstAyah.showBasmalahBefore && firstAyah.surahId != 1 && firstAyah.surahId != 9),
                    isAutoDetecting = false,
                    mistake = null,
                    isPausedOnMistake = false,
                    isSessionCompleted = false,
                    totalMistakes = 0,
                    totalMatchedWords = 0,
                    activeMutashabihat = emptyList(),
                    listening = it.listening.copy(
                        isMissingApiKey = missingKey,
                        errorMessage = null,
                        lastTranscript = ""
                    )
                )
            }
        } else {
            _state.update {
                it.copy(
                    step = TasmeeStep.RECITING,
                    words = emptyList(),
                    currentWordIndex = 0,
                    detectedSurahId = null,
                    detectedSurahName = null,
                    detectedStartAyah = null,
                    detectedPage = null,
                    activeJuz = null,
                    activeHizbQuarter = null,
                    showBasmalahBeforeFirstAyah = false,
                    isAutoDetecting = false,
                    mistake = null,
                    isPausedOnMistake = false,
                    isSessionCompleted = false,
                    totalMistakes = 0,
                    totalMatchedWords = 0,
                    activeMutashabihat = emptyList(),
                    listening = it.listening.copy(
                        isMissingApiKey = missingKey,
                        errorMessage = null,
                        lastTranscript = ""
                    )
                )
            }
        }
    }

    fun backToSetup() {
        stopListening()
        _state.update {
            it.copy(
                step = TasmeeStep.SETUP,
                activeMutashabihat = emptyList(),
                listening = it.listening.copy(errorMessage = null)
            )
        }
    }

    fun startOrResumeListening() {
        val current = _state.value
        if (current.listening.isListening) {
            stopListening()
            return
        }

        if (current.engineMode == TasmeeEngineMode.OFFLINE_WHISPER) {
            val downloaded = modelRepository.getDownloadedModel()
            if (downloaded == null) {
                _state.update {
                    it.copy(
                        listening = it.listening.copy(
                            errorMessage = "يرجى تحميل أحد نماذج Whisper الأوفلاين أولاً (٥٥.٣ م.ب أو ٥٩.٧ م.ب)."
                        )
                    )
                }
            } else {
                _state.update {
                    it.copy(
                        listening = it.listening.copy(
                            errorMessage = "تم حفظ ملف النموذج (${downloaded.nameAr}) على جهازك. تشغيل الاستدلال المحلي يحتاج ربط مكتبة whisper.cpp الأصلية في نسخة الإنتاج؛ استخدم Whisper أونلاين الآن للتسميع الفوري."
                        )
                    )
                }
            }
            return
        }

        if (!whisperOnlineClient.hasConfiguredApiKey()) {
            _state.update {
                it.copy(
                    listening = it.listening.copy(
                        isMissingApiKey = true,
                        errorMessage = "أضف مفتاح WHISPER_API_KEY في لوحة الأسرار (Secrets) في AI Studio لتفعيل التسميع الأونلاين عبر Whisper."
                    )
                )
            }
            return
        }

        if (current.isPausedOnMistake) {
            clearMistakeHighlightOnly()
        }

        _state.update {
            it.copy(
                isAutoDetecting = (it.mode == TasmeeMode.AUTO_BLANK && it.words.isEmpty()),
                isPausedOnMistake = false,
                isSessionCompleted = false,
                listening = it.listening.copy(
                    isListening = true,
                    isMissingApiKey = false,
                    errorMessage = null
                )
            )
        }

        audioRecorder.start(
            scope = viewModelScope,
            onLevelChanged = { level ->
                _state.update {
                    if (it.listening.isListening) {
                        it.copy(listening = it.listening.copy(audioLevel = level))
                    } else it
                }
            },
            onSpeechChunkReady = { wavBytes ->
                handleSpeechChunk(wavBytes)
            },
            onError = { msg ->
                _state.update {
                    it.copy(
                        listening = it.listening.copy(
                            isListening = false,
                            audioLevel = 0f,
                            errorMessage = msg
                        )
                    )
                }
            }
        )
    }

    private fun handleSpeechChunk(wavBytes: ByteArray) {
        if (!_state.value.listening.isListening) return
        viewModelScope.launch {
            _state.update { it.copy(listening = it.listening.copy(isProcessingChunk = true)) }
            when (val result = whisperOnlineClient.transcribeWav(wavBytes)) {
                is WhisperTranscribeResult.MissingApiKey -> {
                    stopListening()
                    _state.update {
                        it.copy(
                            listening = it.listening.copy(
                                isProcessingChunk = false,
                                isMissingApiKey = true,
                                errorMessage = "أضف مفتاح WHISPER_API_KEY في لوحة الأسرار (Secrets) في AI Studio لتفعيل التسميع الأونلاين."
                            )
                        )
                    }
                }
                is WhisperTranscribeResult.Error -> {
                    _state.update {
                        it.copy(
                            listening = it.listening.copy(
                                isProcessingChunk = false,
                                errorMessage = result.messageAr
                            )
                        )
                    }
                }
                is WhisperTranscribeResult.Success -> {
                    val transcript = result.text.trim()
                    if (transcript.isEmpty()) {
                        _state.update { it.copy(listening = it.listening.copy(isProcessingChunk = false)) }
                        return@launch
                    }
                    applyTranscript(transcript)
                }
            }
        }
    }

    private fun applyTranscript(transcript: String) {
        val current = _state.value
        if (current.isPausedOnMistake || current.isSessionCompleted) {
            _state.update { it.copy(listening = it.listening.copy(isProcessingChunk = false)) }
            return
        }

        // Auto-detect blank Mushaf page mode: lock Surah, Page, Juz, Hizb & Starting Ayah automatically
        if (current.mode == TasmeeMode.AUTO_BLANK && current.words.isEmpty()) {
            val match = TasmeeEngine.autoDetectStart(transcript, cachedAllAyahs)
            if (match == null) {
                _state.update {
                    it.copy(
                        listening = it.listening.copy(
                            isProcessingChunk = false,
                            lastTranscript = transcript,
                            errorMessage = null
                        )
                    )
                }
                return
            }
            val surah = _surahs.value.firstOrNull { it.id == match.surahId }
            val startAyahs = surah?.ayahs
                ?.filter { it.numberInSurah >= match.startAyahNumber }
                ?.take(25)
                .orEmpty()
            val firstAyah = startAyahs.firstOrNull()
            val detectedWords = TasmeeEngine.tokenizeAyahs(startAyahs)
            val alignment = TasmeeEngine.processTranscriptChunk(
                words = detectedWords,
                startWordIndex = 0,
                spokenTranscript = transcript,
                allAyahs = cachedAllAyahs,
                allowLeadingBasmalahSkip = (match.surahId != 1 && match.startAyahNumber == 1)
            )
            if (alignment.mistake != null || alignment.completed) {
                stopListening()
            }
            _state.update {
                it.copy(
                    detectedSurahId = match.surahId,
                    detectedSurahName = match.surahName,
                    detectedStartAyah = match.startAyahNumber,
                    detectedPage = match.page,
                    activeJuz = firstAyah?.juz,
                    activeHizbQuarter = firstAyah?.hizbQuarter,
                    showBasmalahBeforeFirstAyah = (firstAyah != null && firstAyah.showBasmalahBefore && firstAyah.surahId != 1 && firstAyah.surahId != 9),
                    isAutoDetecting = false,
                    words = alignment.updatedWords,
                    currentWordIndex = alignment.nextWordIndex,
                    mistake = alignment.mistake,
                    isPausedOnMistake = (alignment.mistake != null),
                    isSessionCompleted = alignment.completed,
                    totalMatchedWords = alignment.matchedInThisChunk,
                    totalMistakes = if (alignment.mistake != null) 1 else 0,
                    listening = it.listening.copy(
                        isProcessingChunk = false,
                        lastTranscript = transcript
                    )
                )
            }
            return
        }

        // Standard word-by-word progression
        val alignment = TasmeeEngine.processTranscriptChunk(
            words = current.words,
            startWordIndex = current.currentWordIndex,
            spokenTranscript = transcript,
            allAyahs = cachedAllAyahs,
            allowLeadingBasmalahSkip = (current.currentWordIndex == 0 && current.words.firstOrNull()?.ayahNumber == 1)
        )
        if (alignment.mistake != null || alignment.completed) {
            stopListening()
        }
        val currentActiveWord = alignment.updatedWords.getOrNull(
            alignment.nextWordIndex.coerceAtMost((alignment.updatedWords.size - 1).coerceAtLeast(0))
        )
        val matchedAyahMeta = currentActiveWord?.let { w ->
            cachedAllAyahs.firstOrNull { it.surahId == w.surahId && it.numberInSurah == w.ayahNumber }
        }
        _state.update {
            it.copy(
                words = alignment.updatedWords,
                currentWordIndex = alignment.nextWordIndex,
                detectedPage = matchedAyahMeta?.page ?: it.detectedPage,
                activeJuz = matchedAyahMeta?.juz ?: it.activeJuz,
                activeHizbQuarter = matchedAyahMeta?.hizbQuarter ?: it.activeHizbQuarter,
                mistake = alignment.mistake,
                isPausedOnMistake = (alignment.mistake != null),
                isSessionCompleted = alignment.completed,
                totalMatchedWords = it.totalMatchedWords + alignment.matchedInThisChunk,
                totalMistakes = it.totalMistakes + if (alignment.mistake != null) 1 else 0,
                listening = it.listening.copy(
                    isProcessingChunk = false,
                    lastTranscript = transcript
                )
            )
        }
    }

    fun stopListening() {
        audioRecorder.stop()
        _state.update {
            it.copy(
                listening = it.listening.copy(
                    isListening = false,
                    isProcessingChunk = false,
                    audioLevel = 0f
                )
            )
        }
    }

    private fun clearMistakeHighlightOnly() {
        _state.update { current ->
            val idx = current.mistake?.wordIndex ?: return@update current
            val mutable = current.words.toMutableList()
            if (idx in mutable.indices) {
                mutable[idx] = mutable[idx].copy(status = TasmeeWordStatus.CURRENT)
            }
            current.copy(
                words = mutable,
                mistake = null,
                isPausedOnMistake = false
            )
        }
    }

    fun retryFromMistake() {
        clearMistakeHighlightOnly()
        startOrResumeListening()
    }

    fun revealCurrentMistakeWordAndContinue() {
        _state.update { current ->
            val idx = current.mistake?.wordIndex ?: current.currentWordIndex
            val mutable = current.words.toMutableList()
            if (idx in mutable.indices) {
                mutable[idx] = mutable[idx].copy(status = TasmeeWordStatus.REVEALED_BY_HINT)
            }
            val nextIdx = (idx + 1).coerceAtMost(mutable.size)
            val completed = nextIdx >= mutable.size
            if (!completed && nextIdx in mutable.indices) {
                mutable[nextIdx] = mutable[nextIdx].copy(status = TasmeeWordStatus.CURRENT)
            }
            current.copy(
                words = mutable,
                currentWordIndex = nextIdx,
                mistake = null,
                isPausedOnMistake = false,
                isSessionCompleted = completed,
                activeMutashabihat = emptyList()
            )
        }
    }

    fun openMutashabihatForMistake() {
        val m = _state.value.mistake ?: return
        val entries = MutashabihatCatalog.findForAyah(m.surahId, m.ayahNumber, cachedAllAyahs)
        _state.update { it.copy(activeMutashabihat = entries) }
    }

    fun dismissMutashabihat() {
        _state.update { it.copy(activeMutashabihat = emptyList()) }
    }

    fun clearError() {
        _state.update { it.copy(listening = it.listening.copy(errorMessage = null)) }
    }

    fun resetSession() {
        beginRecitationSession()
    }

    fun downloadOfflineModel(model: WhisperOfflineModelInfo) {
        modelRepository.startDownload(viewModelScope, model)
    }

    fun cancelOfflineModelDownload(modelId: String) {
        modelRepository.cancelDownload(modelId)
    }

    fun deleteOfflineModel(model: WhisperOfflineModelInfo) {
        modelRepository.deleteModel(model)
    }

    override fun onCleared() {
        audioRecorder.stop()
        super.onCleared()
    }
}
