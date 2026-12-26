package com.example.tasmee

import com.example.data.model.Ayah

enum class TasmeeMode(val id: String, val labelAr: String, val subtitleAr: String) {
    AUTO_BLANK(
        id = "auto_blank",
        labelAr = "تلقائي (صفحة بيضاء)",
        subtitleAr = "ابدأ التلاوة في أي موضع وسيتعرف التطبيق على السورة والآية تلقائياً"
    ),
    RANGE(
        id = "range",
        labelAr = "نطاق محدد",
        subtitleAr = "اختر السورة ومن آية إلى آية للتسميع المركز"
    )
}

enum class TasmeeEngineMode(val id: String, val labelAr: String) {
    ONLINE_WHISPER("online", "Whisper أونلاين"),
    OFFLINE_WHISPER("offline", "Whisper أوفلاين")
}

enum class TasmeeWordStatus {
    HIDDEN,
    CURRENT,
    MATCHED,
    MISTAKE,
    REVEALED_BY_HINT
}

data class TasmeeWord(
    val globalWordIndex: Int,
    val surahId: Int,
    val surahName: String,
    val ayahNumber: Int,
    val page: Int,
    val displayText: String,
    val normalizedText: String,
    val isLastWordOfAyah: Boolean,
    val status: TasmeeWordStatus = TasmeeWordStatus.HIDDEN
)

data class TasmeeMistakeInfo(
    val wordIndex: Int,
    val surahId: Int,
    val surahName: String,
    val ayahNumber: Int,
    val page: Int,
    val expectedWord: String,
    val heardWord: String,
    val mutashabihatCount: Int
)

data class MutashabihatRef(
    val surahId: Int,
    val ayahNumber: Int
)

data class MutashabihatGroup(
    val id: String,
    val titleAr: String,
    val tipAr: String,
    val refs: List<MutashabihatRef>
)

data class MutashabihatEntry(
    val ayah: Ayah,
    val groupTitleAr: String,
    val tipAr: String,
    val isCurrent: Boolean
)

data class AutoDetectMatch(
    val surahId: Int,
    val surahName: String,
    val startAyahNumber: Int,
    val page: Int,
    val confidence: Float
)

data class TasmeeListeningStatus(
    val isListening: Boolean = false,
    val isProcessingChunk: Boolean = false,
    val audioLevel: Float = 0f,
    val lastTranscript: String = "",
    val errorMessage: String? = null,
    val isMissingApiKey: Boolean = false
)

enum class TasmeeStep {
    SETUP,
    RECITING
}

data class TasmeeSessionState(
    val step: TasmeeStep = TasmeeStep.SETUP,
    val mode: TasmeeMode = TasmeeMode.AUTO_BLANK,
    val engineMode: TasmeeEngineMode = TasmeeEngineMode.ONLINE_WHISPER,
    val selectedSurahId: Int = 1,
    val selectedFromAyah: Int = 1,
    val selectedToAyah: Int = 7,
    val detectedSurahName: String? = null,
    val detectedSurahId: Int? = null,
    val detectedPage: Int? = null,
    val detectedStartAyah: Int? = null,
    val activeJuz: Int? = null,
    val activeHizbQuarter: Int? = null,
    val showBasmalahBeforeFirstAyah: Boolean = false,
    val isAutoDetecting: Boolean = false,
    val words: List<TasmeeWord> = emptyList(),
    val currentWordIndex: Int = 0,
    val mistake: TasmeeMistakeInfo? = null,
    val isPausedOnMistake: Boolean = false,
    val isSessionCompleted: Boolean = false,
    val totalMistakes: Int = 0,
    val totalMatchedWords: Int = 0,
    val listening: TasmeeListeningStatus = TasmeeListeningStatus(),
    val activeMutashabihat: List<MutashabihatEntry> = emptyList()
)

data class WhisperOfflineModelInfo(
    val id: String,
    val nameAr: String,
    val descriptionAr: String,
    val fileName: String,
    val downloadUrl: String,
    val expectedSizeBytes: Long,
    val quantizationLabel: String
) {
    val sizeMbFormatted: String
        get() = String.format(java.util.Locale.US, "%.1f", expectedSizeBytes / (1024.0 * 1024.0))
}

sealed class WhisperModelDownloadStatus {
    data object NotDownloaded : WhisperModelDownloadStatus()
    data class Downloading(
        val downloadedBytes: Long,
        val totalBytes: Long,
        val progress: Float
    ) : WhisperModelDownloadStatus()
    data class Downloaded(
        val filePath: String,
        val sizeBytes: Long
    ) : WhisperModelDownloadStatus()
    data class Failed(val messageAr: String) : WhisperModelDownloadStatus()
}

val AVAILABLE_WHISPER_OFFLINE_MODELS: List<WhisperOfflineModelInfo> = listOf(
    WhisperOfflineModelInfo(
        id = "tarteel_base_quran_q5_0",
        nameAr = "Whisper Base للقرآن (مضغوط Q5_0)",
        descriptionAr = "نموذج Tarteel المدرَّب على التلاوة القرآنية — الأخف حجماً والأسرع تنزيلاً",
        fileName = "ggml-tarteel-base-quran-q5_0.bin",
        downloadUrl = "https://huggingface.co/SalaheldinNounou/whisper-base-ar-quran-ggml/resolve/main/ggml-tarteel-base-quran-q5_0.bin",
        expectedSizeBytes = 55_295_433L,
        quantizationLabel = "Q5_0"
    ),
    WhisperOfflineModelInfo(
        id = "tarteel_base_quran_q5_1",
        nameAr = "Whisper Base للقرآن (دقة أعلى Q5_1)",
        descriptionAr = "نسخة Tarteel عالية الدقة للتلاوة القرآنية مع موازنة ممتازة بين الحجم والجودة",
        fileName = "ggml-base-quran-q5_1.bin",
        downloadUrl = "https://huggingface.co/bilelmoussaoui/whisper-base-quran-ggml/resolve/main/ggml-base-quran-q5_1.bin",
        expectedSizeBytes = 59_707_625L,
        quantizationLabel = "Q5_1"
    )
)
