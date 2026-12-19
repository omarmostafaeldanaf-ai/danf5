package com.example.dhikr

import android.content.Context
import com.example.data.model.DhikrReminderCategory
import com.example.data.model.DhikrReminderConfig
import com.example.data.model.DhikrReminderMode
import com.example.data.model.DhikrReminderPhrase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Synchronous, atomic SharedPreferences store backed by a StateFlow so both
 * background BroadcastReceivers (which must read/advance step index immediately)
 * and Jetpack Compose UI stay strictly in sync without DataStore race conditions.
 */
object DhikrReminderStore {
    private const val PREFS_NAME = "aldanaf_dhikr_reminder_prefs"
    private const val KEY_CONFIG_JSON = "config_json_v1"

    private val lock = Any()
    private val _configFlow = MutableStateFlow<DhikrReminderConfig?>(null)

    fun observe(context: Context): StateFlow<DhikrReminderConfig> {
        synchronized(lock) {
            if (_configFlow.value == null) {
                _configFlow.value = load(context)
            }
        }
        @Suppress("UNCHECKED_CAST")
        return _configFlow as StateFlow<DhikrReminderConfig>
    }

    fun load(context: Context): DhikrReminderConfig {
        val raw = runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_CONFIG_JSON, null)
        }.getOrNull()
        val parsed = decode(raw)
        synchronized(lock) {
            _configFlow.value = parsed
        }
        return parsed
    }

    fun save(context: Context, config: DhikrReminderConfig): DhikrReminderConfig {
        val normalized = normalizeConfig(config)
        val json = encode(normalized)
        synchronized(lock) {
            runCatching {
                context.applicationContext
                    .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_CONFIG_JSON, json)
                    .commit()
            }
            _configFlow.value = normalized
        }
        return normalized
    }

    fun update(context: Context, transform: (DhikrReminderConfig) -> DhikrReminderConfig): DhikrReminderConfig {
        synchronized(lock) {
            val current = load(context)
            return save(context, transform(current))
        }
    }

    fun clearForTests(context: Context) {
        synchronized(lock) {
            runCatching {
                context.applicationContext
                    .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .clear()
                    .commit()
            }
            _configFlow.value = DhikrReminderConfig()
        }
    }

    private fun normalizeConfig(config: DhikrReminderConfig): DhikrReminderConfig {
        val safeCustom = config.customPhrases.filter { it.textAr.isNotBlank() }
        val safeInterval = config.intervalMinutes.coerceIn(
            DhikrReminderConfig.MIN_INTERVAL_MINUTES,
            DhikrReminderConfig.MAX_INTERVAL_MINUTES
        )
        val withCustom = config.copy(
            intervalMinutes = safeInterval,
            customPhrases = safeCustom
        )
        val validIds = withCustom.allAvailablePhrases().map { it.id }.toSet()
        val safeSingle = if (withCustom.singleDhikrId in validIds) {
            withCustom.singleDhikrId
        } else {
            "salawat_short"
        }
        val filteredSeq = withCustom.sequenceDhikrIds.filter { it in validIds }
            .ifEmpty { listOf(safeSingle) }
        val safeStep = if (filteredSeq.isEmpty()) 0 else {
            ((withCustom.nextStepIndex % filteredSeq.size) + filteredSeq.size) % filteredSeq.size
        }
        return withCustom.copy(
            singleDhikrId = safeSingle,
            sequenceDhikrIds = filteredSeq,
            nextStepIndex = if (withCustom.mode == DhikrReminderMode.SINGLE) 0 else safeStep,
            quietStartHour = ((withCustom.quietStartHour % 24) + 24) % 24,
            quietEndHour = ((withCustom.quietEndHour % 24) + 24) % 24
        )
    }

    internal fun encode(config: DhikrReminderConfig): String {
        return JSONObject().apply {
            put("isEnabled", config.isEnabled)
            put("intervalMinutes", config.safeIntervalMinutes)
            put("mode", config.mode.id)
            put("singleDhikrId", config.singleDhikrId)
            put("sequenceDhikrIds", JSONArray(config.sequenceDhikrIds))
            put("nextStepIndex", config.nextStepIndex)
            put("nextTriggerAtMillis", config.nextTriggerAtMillis)
            put("soundEnabled", config.soundEnabled)
            put("voiceEnabled", config.voiceEnabled)
            put("quietHoursEnabled", config.quietHoursEnabled)
            put("quietStartHour", config.quietStartHour)
            put("quietEndHour", config.quietEndHour)
            put("customPhrases", JSONArray().apply {
                config.customPhrases.forEach { phrase ->
                    put(JSONObject().apply {
                        put("id", phrase.id)
                        put("shortTitleAr", phrase.shortTitleAr)
                        put("textAr", phrase.textAr)
                        put("virtueAr", phrase.virtueAr)
                    })
                }
            })
        }.toString()
    }

    internal fun decode(raw: String?): DhikrReminderConfig {
        if (raw.isNullOrBlank()) return DhikrReminderConfig()
        return runCatching {
            val obj = JSONObject(raw)
            val seqArr = obj.optJSONArray("sequenceDhikrIds")
            val seqIds = buildList {
                if (seqArr != null) {
                    for (i in 0 until seqArr.length()) {
                        val id = seqArr.optString(i, "")
                        if (id.isNotBlank()) add(id)
                    }
                }
            }.ifEmpty { listOf("salawat_short", "istighfar_azim", "hawqala") }

            val customArr = obj.optJSONArray("customPhrases")
            val customList = buildList {
                if (customArr != null) {
                    for (i in 0 until customArr.length()) {
                        val item = customArr.optJSONObject(i) ?: continue
                        val id = item.optString("id", "")
                        val text = item.optString("textAr", "")
                        if (id.isNotBlank() && text.isNotBlank()) {
                            add(
                                DhikrReminderPhrase(
                                    id = id,
                                    category = DhikrReminderCategory.CUSTOM,
                                    shortTitleAr = item.optString("shortTitleAr", "").ifBlank { text.take(24) },
                                    textAr = text,
                                    virtueAr = item.optString("virtueAr", ""),
                                    isCustom = true
                                )
                            )
                        }
                    }
                }
            }

            normalizeConfig(
                DhikrReminderConfig(
                    isEnabled = obj.optBoolean("isEnabled", false),
                    intervalMinutes = obj.optInt("intervalMinutes", 15),
                    mode = DhikrReminderMode.fromId(obj.optString("mode", DhikrReminderMode.SINGLE.id)),
                    singleDhikrId = obj.optString("singleDhikrId", "salawat_short"),
                    sequenceDhikrIds = seqIds,
                    nextStepIndex = obj.optInt("nextStepIndex", 0),
                    nextTriggerAtMillis = obj.optLong("nextTriggerAtMillis", 0L),
                    customPhrases = customList,
                    soundEnabled = obj.optBoolean("soundEnabled", true),
                    voiceEnabled = obj.optBoolean("voiceEnabled", true),
                    quietHoursEnabled = obj.optBoolean("quietHoursEnabled", false),
                    quietStartHour = obj.optInt("quietStartHour", 23),
                    quietEndHour = obj.optInt("quietEndHour", 5)
                )
            )
        }.getOrDefault(DhikrReminderConfig())
    }
}
