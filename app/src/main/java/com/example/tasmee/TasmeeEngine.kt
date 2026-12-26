package com.example.tasmee

import com.example.data.model.Ayah
import kotlin.math.abs
import kotlin.math.min

/**
 * Result of applying one transcribed Whisper chunk onto the active Tasmee session.
 */
data class TasmeeAlignmentOutcome(
    val updatedWords: List<TasmeeWord>,
    val nextWordIndex: Int,
    val matchedInThisChunk: Int,
    val mistake: TasmeeMistakeInfo?,
    val completed: Boolean
)

/**
 * Pure-Kotlin Quranic recitation normalization, auto-detection, and word-by-word alignment engine.
 * Preserves authentic Arabic distinction (e.g., و vs ف) while normalizing STT orthographic quirks
 * (diacritics, hamza forms, tatweel, dagger alef, Uthmani vs standard spelling).
 */
object TasmeeEngine {

    private val STANDALONE_ORNAMENTS = setOf("۞", "۩", "ۖ", "ۗ", "ۘ", "ۙ", "ۚ", "ۛ", "ۜ", "۝")

    private val BASMALAH_NORMALIZED = listOf("بسم", "الله", "الرحمن", "الرحيم")

    private val UTHMANI_SPELLING_MAP = mapOf(
        "الصلوه" to "الصلاه",
        "الزكوه" to "الزكاه",
        "الحيوه" to "الحياه",
        "الربوا" to "الربا",
        "الغدوه" to "الغداه",
        "النجوه" to "النجاه",
        "مشكوه" to "مشكاه",
        "الرحمن" to "الرحمان",
        "السموات" to "السماوات",
        "ذلك" to "ذالك",
        "اولئك" to "اولائك",
        "هذا" to "هاذا",
        "هذه" to "هاذه",
        "هؤلاء" to "هاولاء",
        "لكن" to "لاكن",
        "اله" to "الاه",
        "الاله" to "الالاه",
        "ابرهيم" to "ابراهيم",
        "اسمعيل" to "اسماعيل",
        "اسحق" to "اسحاق",
        "سليمن" to "سليمان",
        "القران" to "القرآن",
        "ياايها" to "ياايها",
        "العلماء" to "العلما",
        "ان" to "ان",
        "شيئا" to "شيئا",
        "شيء" to "شي"
    )

    fun normalizeWord(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            when (ch) {
                in '\u0610'..'\u061A',
                in '\u064B'..'\u065F',
                '\u0670',
                in '\u06D6'..'\u06ED',
                '\u0640',
                '\u200C', '\u200D', '\u200E', '\u200F', '\uFEFF' -> Unit
                'ٱ', 'أ', 'إ', 'آ', 'ٲ', 'ٳ' -> sb.append('ا')
                'ى', 'ئ' -> sb.append('ي')
                'ؤ' -> sb.append('و')
                'ة' -> sb.append('ه')
                'ـ', '،', '.', '؟', '!', ':', ';', '"', '\'', '(', ')', '﴿', '﴾', '۞', '۩' -> Unit
                else -> {
                    if (ch in '\u0621'..'\u064A') {
                        sb.append(ch)
                    }
                }
            }
        }
        val cleaned = sb.toString().trim()
        return canonicalizeSpelling(cleaned)
    }

    private fun canonicalizeSpelling(word: String): String {
        if (word.isEmpty()) return word
        // Map common Uthmani / standard spellings to one canonical token
        UTHMANI_SPELLING_MAP[word]?.let { return it }
        // Collapse dagger-alef orthographic mismatch like سموات vs سماوات
        return word
            .replace("السموت", "السماوات")
            .replace("السموات", "السماوات")
            .replace("الرحمان", "الرحمان")
            .replace("الرحمن", "الرحمان")
            .replace("العلمين", "العالمين")
            .replace("الصالحات", "الصالحات")
            .replace("الصلحت", "الصالحات")
            .replace("الظلمين", "الظالمين")
            .replace("الكتٰب", "الكتاب")
            .replace("الكتب", "الكتاب")
            .replace("ايها", "ايها")
            .replace("ء", "")
    }

    fun tokenizeTranscript(transcript: String): List<String> {
        return transcript
            .split(Regex("[\\s،,.;:!?؟]+"))
            .map { normalizeWord(it) }
            .filter { it.isNotEmpty() }
    }

    fun tokenizeAyahs(ayahs: List<Ayah>, revealAllInitially: Boolean = false): List<TasmeeWord> {
        val out = ArrayList<TasmeeWord>()
        var idx = 0
        for (ayah in ayahs) {
            val rawParts = ayah.text.split(Regex("\\s+")).filter { part ->
                val trimmed = part.trim()
                trimmed.isNotEmpty() && trimmed !in STANDALONE_ORNAMENTS && normalizeWord(trimmed).isNotEmpty()
            }
            for ((pos, rawWord) in rawParts.withIndex()) {
                out.add(
                    TasmeeWord(
                        globalWordIndex = idx++,
                        surahId = ayah.surahId,
                        surahName = ayah.surahName,
                        ayahNumber = ayah.numberInSurah,
                        page = ayah.page,
                        displayText = rawWord.trim(),
                        normalizedText = normalizeWord(rawWord),
                        isLastWordOfAyah = (pos == rawParts.lastIndex),
                        status = when {
                            revealAllInitially -> TasmeeWordStatus.MATCHED
                            idx == 1 -> TasmeeWordStatus.CURRENT
                            else -> TasmeeWordStatus.HIDDEN
                        }
                    )
                )
            }
        }
        return out
    }

    /**
     * Checks whether a spoken Whisper token accurately matches the expected Quranic word.
     * Deliberately strict on short conjunctions like و / ف / ب / ل to catch real memorization slips.
     */
    fun wordsMatch(spokenRaw: String, expectedRaw: String): Boolean {
        val spoken = normalizeWord(spokenRaw)
        val expected = normalizeWord(expectedRaw)
        if (spoken.isEmpty() || expected.isEmpty()) return false
        if (spoken == expected) return true

        // Allow stripping optional internal 'ا' (Uthmani omitted alef like عالَمين / علمين)
        if (spoken.replace("ا", "") == expected.replace("ا", "") && abs(spoken.length - expected.length) <= 1) {
            if (spoken.length >= 3 && expected.length >= 3 && spoken.first() == expected.first()) {
                return true
            }
        }

        // Strict prefix guard: never confuse و/ف/ب/ك/ل prefix differences on short words
        val lenDiff = abs(spoken.length - expected.length)
        if (lenDiff > 1) return false
        if (min(spoken.length, expected.length) <= 3) return false

        // For longer words (4+ chars), allow at most 1 edit distance if first letter matches
        // (protects against minor Whisper spelling variations like هاذا / هذا or يؤمنون / يومنون)
        if (spoken.first() != expected.first()) return false
        return levenshtein(spoken, expected) <= 1
    }

    /**
     * Detects which (surah, ayah, page) the user is reciting from the first 2+ transcribed words.
     */
    fun autoDetectStart(spokenTranscript: String, allAyahs: List<Ayah>): AutoDetectMatch? {
        val spokenTokensRaw = tokenizeTranscript(spokenTranscript)
        if (spokenTokensRaw.size < 2 || allAyahs.isEmpty()) return null

        // Skip leading Basmalah if followed by actual surah words so we don't always lock on Al-Fatiha 1:1
        val spokenTokens = if (
            spokenTokensRaw.size >= 6 &&
            spokenTokensRaw.take(4).zip(BASMALAH_NORMALIZED).all { (a, b) -> wordsMatch(a, b) }
        ) {
            spokenTokensRaw.drop(4)
        } else {
            spokenTokensRaw
        }

        if (spokenTokens.size < 2) return null
        val window = spokenTokens.take(6)

        var bestAyah: Ayah? = null
        var bestScore = 0
        var bestRatio = 0f

        for (ayah in allAyahs) {
            val ayahTokens = ayah.normalizedText
                .split(Regex("\\s+"))
                .map { canonicalizeSpelling(it.trim()) }
                .filter { it.isNotEmpty() }
            if (ayahTokens.size < 2) continue

            // Score best contiguous alignment starting near the beginning of the ayah
            val maxStart = (ayahTokens.size - 2).coerceAtMost(6)
            for (start in 0..maxStart) {
                var matched = 0
                val compareLen = min(window.size, ayahTokens.size - start)
                for (k in 0 until compareLen) {
                    if (wordsMatch(window[k], ayahTokens[start + k])) {
                        matched++
                    }
                }
                val bonus = if (start == 0) 1 else 0
                val totalScore = matched * 10 + bonus
                val ratio = matched.toFloat() / window.size.toFloat()
                if (matched >= 2 && (totalScore > bestScore || (totalScore == bestScore && ratio > bestRatio))) {
                    bestScore = totalScore
                    bestRatio = ratio
                    bestAyah = ayah
                }
            }
        }

        val winner = bestAyah ?: return null
        if (bestRatio < 0.55f) return null
        return AutoDetectMatch(
            surahId = winner.surahId,
            surahName = winner.surahName,
            startAyahNumber = winner.numberInSurah,
            page = winner.page,
            confidence = bestRatio.coerceIn(0f, 1f)
        )
    }

    /**
     * Aligns a chunk of Whisper transcript tokens word-by-word starting from [startWordIndex].
     * Stops immediately on the first genuine mismatch and returns a [TasmeeMistakeInfo].
     */
    fun processTranscriptChunk(
        words: List<TasmeeWord>,
        startWordIndex: Int,
        spokenTranscript: String,
        allAyahs: List<Ayah>,
        allowLeadingBasmalahSkip: Boolean = false
    ): TasmeeAlignmentOutcome {
        if (words.isEmpty() || startWordIndex >= words.size) {
            return TasmeeAlignmentOutcome(
                updatedWords = words,
                nextWordIndex = words.size,
                matchedInThisChunk = 0,
                mistake = null,
                completed = words.isNotEmpty()
            )
        }

        var spoken = tokenizeTranscript(spokenTranscript)
        if (spoken.isEmpty()) {
            return TasmeeAlignmentOutcome(
                updatedWords = words,
                nextWordIndex = startWordIndex,
                matchedInThisChunk = 0,
                mistake = null,
                completed = false
            )
        }

        // Ignore Basmalah recited before starting a surah (other than Fatiha 1:1)
        if (
            allowLeadingBasmalahSkip &&
            startWordIndex == 0 &&
            words.first().surahId != 1 &&
            spoken.size >= 4 &&
            spoken.take(4).zip(BASMALAH_NORMALIZED).all { (a, b) -> wordsMatch(a, b) }
        ) {
            spoken = spoken.drop(4)
            if (spoken.isEmpty()) {
                return TasmeeAlignmentOutcome(
                    updatedWords = words,
                    nextWordIndex = startWordIndex,
                    matchedInThisChunk = 0,
                    mistake = null,
                    completed = false
                )
            }
        }

        // Avoid false mistakes when Whisper chunk overlaps the immediately preceding 1-2 matched words
        if (startWordIndex > 0 && spoken.isNotEmpty()) {
            val prevWord = words[startWordIndex - 1].normalizedText
            if (wordsMatch(spoken.first(), prevWord) && !wordsMatch(spoken.first(), words[startWordIndex].normalizedText)) {
                spoken = spoken.drop(1)
            }
            if (spoken.isEmpty()) {
                return TasmeeAlignmentOutcome(
                    updatedWords = words,
                    nextWordIndex = startWordIndex,
                    matchedInThisChunk = 0,
                    mistake = null,
                    completed = false
                )
            }
        }

        val mutable = words.toMutableList()
        var idx = startWordIndex
        var matchedCount = 0
        var mistake: TasmeeMistakeInfo? = null

        var sIdx = 0
        while (sIdx < spoken.size && idx < mutable.size) {
            val heard = spoken[sIdx]
            val expected = mutable[idx]

            if (wordsMatch(heard, expected.normalizedText)) {
                mutable[idx] = expected.copy(status = TasmeeWordStatus.MATCHED)
                idx++
                matchedCount++
                sIdx++
                continue
            }

            // Handle compound split/join from Whisper (e.g. "يا أيها" vs "ياأيها", "ما لا" vs "مالا")
            if (sIdx + 1 < spoken.size && wordsMatch(heard + spoken[sIdx + 1], expected.normalizedText)) {
                mutable[idx] = expected.copy(status = TasmeeWordStatus.MATCHED)
                idx++
                matchedCount++
                sIdx += 2
                continue
            }
            if (idx + 1 < mutable.size && wordsMatch(heard, expected.normalizedText + mutable[idx + 1].normalizedText)) {
                mutable[idx] = expected.copy(status = TasmeeWordStatus.MATCHED)
                mutable[idx + 1] = mutable[idx + 1].copy(status = TasmeeWordStatus.MATCHED)
                idx += 2
                matchedCount += 2
                sIdx++
                continue
            }

            // Genuine mistake! Highlight the expected word in red and pause immediately.
            mutable[idx] = expected.copy(status = TasmeeWordStatus.MISTAKE)
            val mutashabihatCount = if (allAyahs.isNotEmpty()) {
                MutashabihatCatalog.findForAyah(expected.surahId, expected.ayahNumber, allAyahs).size
            } else {
                0
            }
            mistake = TasmeeMistakeInfo(
                wordIndex = idx,
                surahId = expected.surahId,
                surahName = expected.surahName,
                ayahNumber = expected.ayahNumber,
                page = expected.page,
                expectedWord = expected.displayText,
                heardWord = heard,
                mutashabihatCount = mutashabihatCount
            )
            break
        }

        // Update CURRENT marker if no mistake and not finished
        if (mistake == null && idx < mutable.size) {
            mutable[idx] = mutable[idx].copy(status = TasmeeWordStatus.CURRENT)
        }

        return TasmeeAlignmentOutcome(
            updatedWords = mutable,
            nextWordIndex = idx,
            matchedInThisChunk = matchedCount,
            mistake = mistake,
            completed = (mistake == null && idx >= mutable.size)
        )
    }

    private fun levenshtein(a: String, b: String): Int {
        val m = a.length
        val n = b.length
        if (m == 0) return n
        if (n == 0) return m
        val prev = IntArray(n + 1) { it }
        val curr = IntArray(n + 1)
        for (i in 1..m) {
            curr[0] = i
            for (j in 1..n) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = min(
                    min(curr[j - 1] + 1, prev[j] + 1),
                    prev[j - 1] + cost
                )
            }
            System.arraycopy(curr, 0, prev, 0, n + 1)
        }
        return prev[n]
    }
}
