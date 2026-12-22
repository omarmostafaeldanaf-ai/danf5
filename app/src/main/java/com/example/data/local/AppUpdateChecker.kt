package com.example.data.local

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat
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
    val updatedAt: String,
    val sha256: String = ""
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
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .callTimeout(9, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    /**
     * Reads the real installed versionCode from Android PackageManager, falling back to BuildConfig.
     */
    fun getInstalledVersionCode(): Int {
        return runCatching {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    android.content.pm.PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            PackageInfoCompat.getLongVersionCode(info).toInt()
        }.getOrElse { BuildConfig.VERSION_CODE }
    }

    /**
     * Reads the real installed versionName from Android PackageManager, falling back to BuildConfig.
     */
    fun getInstalledVersionName(): String {
        return runCatching {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    android.content.pm.PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            info.versionName?.takeIf { it.isNotBlank() } ?: BuildConfig.VERSION_NAME
        }.getOrElse { BuildConfig.VERSION_NAME }
    }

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

    fun hasNotifiedVersion(versionCode: Int): Boolean {
        return prefs.getInt(KEY_NOTIFIED_VERSION_CODE, -1) >= versionCode
    }

    fun markNotifiedVersion(versionCode: Int) {
        prefs.edit().putInt(KEY_NOTIFIED_VERSION_CODE, versionCode).apply()
    }

    suspend fun checkForUpdate(
        currentVersionCode: Int = getInstalledVersionCode(),
        expectedPackageName: String = context.packageName.ifBlank { BuildConfig.APPLICATION_ID },
        endpointUrls: List<String> = DEFAULT_ENDPOINTS
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        var lastFailure: UpdateCheckResult.Failed? = null

        for (endpointUrl in endpointUrls.distinct()) {
            val separator = if (endpointUrl.contains("?")) "&" else "?"
            // Cache-busting query bypasses immutable CDN headers so new releases appear immediately.
            val requestUrl = "$endpointUrl${separator}t=${System.currentTimeMillis()}"

            val attempt = runCatching {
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
                        ?: return@use UpdateCheckResult.Failed("تعذر قراءة بيانات التحديث")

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
            }.getOrElse {
                UpdateCheckResult.Failed("لا يوجد اتصال بالإنترنت حالياً — التطبيق يعمل أوفلاين بشكل طبيعي")
            }

            when (attempt) {
                is UpdateCheckResult.UpdateAvailable, UpdateCheckResult.UpToDate -> return@withContext attempt
                is UpdateCheckResult.Failed -> lastFailure = attempt
            }
        }

        lastFailure ?: UpdateCheckResult.Failed("تعذر التحقق من التحديثات حالياً")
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
        const val GITHUB_VERSION_JSON_URL =
            "https://github.com/omarmostafaeldanaf-ai/danf5/releases/latest/download/version.json"
        const val WEBSITE_VERSION_JSON_URL =
            "https://eldanfapps.ai.studio/apps/com.aistudio.aldanaf.qrmpzk/version.json"
        const val VERSION_JSON_URL = GITHUB_VERSION_JSON_URL

        val DEFAULT_ENDPOINTS = listOf(
            GITHUB_VERSION_JSON_URL,
            WEBSITE_VERSION_JSON_URL
        )

        private const val PREFS_NAME = "app_update_prefs"
        private const val KEY_LAST_CHECK_AT_MS = "last_check_at_ms"
        private const val KEY_DISMISSED_VERSION_CODE = "dismissed_version_code"
        private const val KEY_NOTIFIED_VERSION_CODE = "notified_version_code"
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
                    updatedAt = obj.optString("updatedAt", "").trim(),
                    sha256 = obj.optString("sha256", "").trim()
                )
            }.getOrNull()
        }
    }
}
