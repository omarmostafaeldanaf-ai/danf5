package com.example.data.local

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class AppUpdateInfo(
    val packageName: String,
    val versionCode: Int,
    val versionName: String,
    val downloadUrl: String,
    val apkUrl: String,
    val releaseNotes: String,
    val forceUpdate: Boolean,
    val updatedAt: String
) {
    /**
     * Prefers direct APK URL when valid, otherwise falls back to the website download page.
     */
    val preferredUrl: String
        get() = apkUrl.takeIf { isSafeHttpUrl(it) } ?: downloadUrl
}

sealed interface AppUpdateState {
    data object Idle : AppUpdateState
    data object Checking : AppUpdateState
    data class UpToDate(val currentVersionName: String) : AppUpdateState
    data class Available(
        val info: AppUpdateInfo,
        val currentVersionName: String
    ) : AppUpdateState
    data class Error(val messageAr: String) : AppUpdateState
}

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val info: AppUpdateInfo) : UpdateCheckResult
    data object UpToDate : UpdateCheckResult
    data class Failed(val messageAr: String) : UpdateCheckResult
}

internal fun isSafeHttpUrl(url: String): Boolean {
    val trimmed = url.trim()
    return (trimmed.startsWith("https://", ignoreCase = true) ||
        trimmed.startsWith("http://", ignoreCase = true)) &&
        trimmed.length > 10 &&
        !trimmed.contains(" ")
}

class AppUpdateChecker(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .callTimeout(7, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    fun shouldAutoCheck(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val lastCheck = prefs.getLong(KEY_LAST_CHECK_AT_MS, 0L)
        return (nowMillis - lastCheck) >= AUTO_CHECK_INTERVAL_MS
    }

    fun isVersionDismissed(versionCode: Int): Boolean {
        return prefs.getInt(KEY_DISMISSED_VERSION_CODE, -1) == versionCode
    }

    fun dismissVersion(versionCode: Int) {
        prefs.edit().putInt(KEY_DISMISSED_VERSION_CODE, versionCode).apply()
    }

    suspend fun checkForUpdate(
        currentVersionCode: Int = BuildConfig.VERSION_CODE,
        expectedPackageName: String = BuildConfig.APPLICATION_ID,
        endpointUrl: String = VERSION_JSON_URL
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val separator = if (endpointUrl.contains("?")) "&" else "?"
        // Cache-busting query bypasses immutable CDN headers so new releases appear immediately.
        val requestUrl = "$endpointUrl${separator}t=${System.currentTimeMillis()}"

        val result = runCatching {
            val request = Request.Builder()
                .url(requestUrl)
                .cacheControl(CacheControl.FORCE_NETWORK)
                .header("Cache-Control", "no-cache, no-store, must-revalidate")
                .header("Pragma", "no-cache")
                .header("Accept", "application/json")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@use UpdateCheckResult.Failed("تعذر التحقق من التحديثات حالياً (${response.code})")
                }
                val body = response.body?.string().orEmpty()
                val parsed = parseUpdateJson(body)
                    ?: return@use UpdateCheckResult.Failed("تعذر قراءة بيانات التحديث من الموقع")

                if (parsed.packageName.isNotBlank() && parsed.packageName != expectedPackageName) {
                    return@use UpdateCheckResult.UpToDate
                }

                prefs.edit().putLong(KEY_LAST_CHECK_AT_MS, System.currentTimeMillis()).apply()

                if (parsed.versionCode > currentVersionCode && isSafeHttpUrl(parsed.preferredUrl)) {
                    UpdateCheckResult.UpdateAvailable(parsed)
                } else {
                    UpdateCheckResult.UpToDate
                }
            }
        }

        result.getOrElse {
            UpdateCheckResult.Failed("لا يوجد اتصال بالإنترنت حالياً — التطبيق يعمل أوفلاين بشكل طبيعي")
        }
    }

    fun openDownloadUrl(url: String): Boolean {
        val safeUrl = url.trim()
        if (!isSafeHttpUrl(safeUrl)) return false
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    companion object {
        const val VERSION_JSON_URL = "https://eldanfapps.ai.studio/apps/com.aistudio.aldanaf.qrmpzk/version.json"
        private const val PREFS_NAME = "app_update_prefs"
        private const val KEY_LAST_CHECK_AT_MS = "last_check_at_ms"
        private const val KEY_DISMISSED_VERSION_CODE = "dismissed_version_code"
        private const val AUTO_CHECK_INTERVAL_MS = 12L * 60L * 60L * 1000L

        internal fun parseUpdateJson(rawJson: String): AppUpdateInfo? {
            val trimmed = rawJson.trim().removePrefix("\uFEFF")
            if (!trimmed.startsWith("{")) return null
            return runCatching {
                val obj = JSONObject(trimmed)
                val versionCode = obj.optInt("versionCode", -1)
                if (versionCode < 0) return@runCatching null
                val versionName = obj.optString("versionName", "").trim()
                if (versionName.isBlank()) return@runCatching null
                val downloadUrl = obj.optString("downloadUrl", "").trim()
                val apkUrl = obj.optString("apkUrl", "").trim()
                if (!isSafeHttpUrl(downloadUrl) && !isSafeHttpUrl(apkUrl)) return@runCatching null
                AppUpdateInfo(
                    packageName = obj.optString("packageName", "").trim(),
                    versionCode = versionCode,
                    versionName = versionName,
                    downloadUrl = if (isSafeHttpUrl(downloadUrl)) downloadUrl else "",
                    apkUrl = if (isSafeHttpUrl(apkUrl)) apkUrl else "",
                    releaseNotes = obj.optString("releaseNotes", "").trim(),
                    forceUpdate = obj.optBoolean("forceUpdate", false),
                    updatedAt = obj.optString("updatedAt", "").trim()
                )
            }.getOrNull()
        }
    }
}
