package com.example

import com.example.data.AppUpdateChecker
import com.example.model.UpdateStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateCheckerTest {

    @Test
    fun normalizeRepoSlugHandlesUrlsAndSlugs() {
        assertEquals("ali/G", AppUpdateChecker.normalizeRepoSlug("ali/G"))
        assertEquals("ali/G", AppUpdateChecker.normalizeRepoSlug("https://github.com/ali/G"))
        assertEquals("ali/G", AppUpdateChecker.normalizeRepoSlug("https://github.com/ali/G.git"))
        assertEquals("ali/G", AppUpdateChecker.normalizeRepoSlug("github.com/ali/G/"))
        assertNull(AppUpdateChecker.normalizeRepoSlug("just-one-word"))
    }

    @Test
    fun compareVersionsDetectsNewerReleases() {
        assertTrue(AppUpdateChecker.compareVersions("v1.0.5", "1.0") > 0)
        assertTrue(AppUpdateChecker.compareVersions("v1.2.0", "1.0.9") > 0)
        assertEquals(0, AppUpdateChecker.compareVersions("v1.0.5", "1.0.5"))
        assertTrue(AppUpdateChecker.compareVersions("v1.0.4", "1.0.5") < 0)
    }

    @Test
    fun parseReleaseJsonFindsApkAssetAndChangelog() {
        val sampleJson = """
            {
              "tag_name": "v1.0.14",
              "name": "Yusuf & Saliha v1.0.14",
              "body": "Boks modu ve yeni kostümler eklendi.",
              "html_url": "https://github.com/ali/G/releases/tag/v1.0.14",
              "assets": [
                {
                  "name": "yusuf-saliha-debug.apk",
                  "browser_download_url": "https://github.com/ali/G/releases/download/v1.0.14/yusuf-saliha-debug.apk"
                },
                {
                  "name": "yusuf-saliha-release.apk",
                  "browser_download_url": "https://github.com/ali/G/releases/download/v1.0.14/yusuf-saliha-release.apk"
                }
              ]
            }
        """.trimIndent()

        val status = AppUpdateChecker.parseReleaseJson(sampleJson, currentVersion = "1.0")
        assertTrue(status is UpdateStatus.UpdateAvailable)
        val available = status as UpdateStatus.UpdateAvailable
        assertEquals("v1.0.14", available.info.versionTag)
        assertEquals("https://github.com/ali/G/releases/download/v1.0.14/yusuf-saliha-release.apk", available.info.downloadUrl)
        assertTrue(available.info.changelog.contains("Boks modu"))
    }
}
