package com.example

import com.example.data.local.AppUpdateChecker
import com.example.data.local.isSafeHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppUpdateCheckerTest {

    @Test
    fun parsesLiveWebsiteVersionJsonCorrectly() {
        val liveJson = """
            {
              "packageName": "com.aistudio.aldanaf.qrmpzk",
              "versionCode": 1,
              "versionName": "1.0",
              "downloadUrl": "https://eldanfapps.ai.studio/",
              "apkUrl": "",
              "releaseNotes": "الإصدار الأول من تطبيق الدنف",
              "forceUpdate": false,
              "updatedAt": "2026-12-18"
            }
        """.trimIndent()

        val parsed = AppUpdateChecker.parseUpdateJson(liveJson)
        assertNotNull(parsed)
        parsed!!
        assertEquals("com.aistudio.aldanaf.qrmpzk", parsed.packageName)
        assertEquals(1, parsed.versionCode)
        assertEquals("1.0", parsed.versionName)
        assertEquals("https://eldanfapps.ai.studio/", parsed.downloadUrl)
        assertEquals("", parsed.apkUrl)
        assertEquals("https://eldanfapps.ai.studio/", parsed.preferredUrl)
        assertFalse(parsed.forceUpdate)
        assertEquals("2026-12-18", parsed.updatedAt)
    }

    @Test
    fun prefersDirectApkUrlWhenValidAndStripsBom() {
        val jsonWithBom = "\uFEFF" + """
            {
              "packageName": "com.aistudio.aldanaf.qrmpzk",
              "versionCode": 2,
              "versionName": "1.1",
              "downloadUrl": "https://eldanfapps.ai.studio/",
              "apkUrl": "https://eldanfapps.ai.studio/releases/aldanaf-1.1.apk",
              "releaseNotes": "تحسينات جديدة",
              "forceUpdate": true,
              "updatedAt": "2026-12-19"
            }
        """.trimIndent()

        val parsed = AppUpdateChecker.parseUpdateJson(jsonWithBom)
        assertNotNull(parsed)
        assertEquals("https://eldanfapps.ai.studio/releases/aldanaf-1.1.apk", parsed!!.preferredUrl)
        assertTrue(parsed.forceUpdate)
    }

    @Test
    fun rejectsHtmlAndUnsafeUrls() {
        assertNull(AppUpdateChecker.parseUpdateJson("<!DOCTYPE html><html></html>"))
        assertNull(
            AppUpdateChecker.parseUpdateJson(
                """{"versionCode": 2, "versionName": "1.1", "downloadUrl": "javascript:alert(1)"}"""
            )
        )
        assertFalse(isSafeHttpUrl("intent://foo"))
        assertFalse(isSafeHttpUrl("file:///sdcard/app.apk"))
        assertTrue(isSafeHttpUrl("https://eldanfapps.ai.studio/"))
    }

    @Test
    fun parsesGithubReleaseJsonWithSha256AndHasFallbackEndpoint() {
        val ghJson = """
            {
              "packageName": "com.aistudio.aldanaf.qrmpzk",
              "versionCode": 6,
              "versionName": "1.1.6",
              "downloadUrl": "https://eldanfapps.ai.studio/#app/com-eldanf-app-l77x",
              "apkUrl": "https://github.com/omarmostafaeldanaf-ai/danf5/releases/download/v1.1.6/AlDanaf-release.apk",
              "sha256": "abc123def456",
              "releaseNotes": "تحديث تلقائي",
              "forceUpdate": false,
              "updatedAt": "2026-12-22"
            }
        """.trimIndent()

        val parsed = AppUpdateChecker.parseUpdateJson(ghJson)
        assertNotNull(parsed)
        parsed!!
        assertEquals(6, parsed.versionCode)
        assertEquals("1.1.6", parsed.versionName)
        assertEquals("abc123def456", parsed.sha256)
        assertEquals(
            "https://github.com/omarmostafaeldanaf-ai/danf5/releases/download/v1.1.6/AlDanaf-release.apk",
            parsed.preferredUrl
        )
        assertEquals(AppUpdateChecker.GITHUB_VERSION_JSON_URL, AppUpdateChecker.DEFAULT_ENDPOINTS.first())
        assertEquals(AppUpdateChecker.WEBSITE_VERSION_JSON_URL, AppUpdateChecker.DEFAULT_ENDPOINTS.last())
    }

    @Test
    fun tracksNotifiedVersionOncePerRelease() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val checker = AppUpdateChecker(context)
        assertFalse(checker.hasNotifiedVersion(6))
        checker.markNotifiedVersion(6)
        assertTrue(checker.hasNotifiedVersion(6))
        assertTrue(checker.hasNotifiedVersion(5))
        assertFalse(checker.hasNotifiedVersion(7))
    }
}
