package com.example.data

import com.example.model.AppUpdateInfo
import com.example.model.UpdateStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

object AppUpdateChecker {

    private val repoSegmentRegex = Regex("^[A-Za-z0-9._-]+/[A-Za-z0-9._-]+$")

    fun normalizeRepoSlug(rawInput: String): String? {
        val trimmed = rawInput.trim()
            .removePrefix("https://github.com/")
            .removePrefix("http://github.com/")
            .removePrefix("github.com/")
            .trim('/')
            .removeSuffix(".git")
        val parts = trimmed.split('/').filter { it.isNotBlank() }
        if (parts.size < 2) return null
        val slug = "${parts[0]}/${parts[1]}"
        return if (repoSegmentRegex.matches(slug)) slug else null
    }

    fun parseVersionParts(rawVersion: String): List<Int> {
        val cleaned = rawVersion.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
        val nums = Regex("\\d+").findAll(cleaned)
            .mapNotNull { it.value.toIntOrNull() }
            .toList()
        return nums.ifEmpty { listOf(0) }
    }

    fun compareVersions(remoteTag: String, currentVersion: String): Int {
        val a = parseVersionParts(remoteTag)
        val b = parseVersionParts(currentVersion)
        val maxLen = maxOf(a.size, b.size)
        for (i in 0 until maxLen) {
            val av = a.getOrElse(i) { 0 }
            val bv = b.getOrElse(i) { 0 }
            if (av != bv) return av.compareTo(bv)
        }
        return 0
    }

    fun parseReleaseJson(jsonBody: String, currentVersion: String): UpdateStatus {
        val tagName = extractTopJsonString(jsonBody, "tag_name")
            .ifBlank { extractTopJsonString(jsonBody, "name") }
        if (tagName.isBlank()) {
            return UpdateStatus.UpToDate(currentVersion)
        }
        val title = extractTopJsonString(jsonBody, "name").ifBlank { tagName }
        val changelog = extractTopJsonString(jsonBody, "body").trim()
        val htmlUrl = extractTopJsonString(jsonBody, "html_url")

        val apkUrls = extractApkDownloadUrls(jsonBody)
        val releaseApk = apkUrls.firstOrNull { url ->
            val fileName = url.substringAfterLast('/').lowercase()
            fileName.contains("release") && !fileName.contains("debug")
        }
        val targetUrl = releaseApk ?: apkUrls.firstOrNull() ?: htmlUrl

        if (targetUrl.isBlank()) {
            return UpdateStatus.UpToDate(currentVersion)
        }

        return if (compareVersions(tagName, currentVersion) > 0) {
            UpdateStatus.UpdateAvailable(
                AppUpdateInfo(
                    versionTag = tagName,
                    title = title,
                    changelog = changelog,
                    downloadUrl = targetUrl,
                    releasePageUrl = htmlUrl.ifBlank { targetUrl }
                )
            )
        } else {
            UpdateStatus.UpToDate(currentVersion)
        }
    }

    private fun extractTopJsonString(json: String, key: String): String {
        val keyPattern = "\"$key\""
        var idx = 0
        var depth = 0
        var inString = false
        var escaped = false
        while (idx < json.length) {
            val ch = json[idx]
            if (inString) {
                if (escaped) {
                    escaped = false
                } else if (ch == '\\') {
                    escaped = true
                } else if (ch == '"') {
                    inString = false
                }
                idx++
                continue
            }
            when (ch) {
                '{' -> depth++
                '}' -> depth--
                '"' -> {
                    if (depth == 1 && json.startsWith(keyPattern, idx)) {
                        var cursor = idx + keyPattern.length
                        while (cursor < json.length && json[cursor].isWhitespace()) cursor++
                        if (cursor < json.length && json[cursor] == ':') {
                            cursor++
                            while (cursor < json.length && json[cursor].isWhitespace()) cursor++
                            if (cursor < json.length && json[cursor] == '"') {
                                return readJsonStringLiteral(json, cursor)
                            }
                        }
                    }
                    inString = true
                }
            }
            idx++
        }
        return ""
    }

    private fun readJsonStringLiteral(json: String, openQuoteIdx: Int): String {
        val sb = StringBuilder()
        var i = openQuoteIdx + 1
        while (i < json.length) {
            val c = json[i]
            if (c == '\\' && i + 1 < json.length) {
                when (val next = json[i + 1]) {
                    'n' -> sb.append('\n')
                    'r' -> Unit
                    't' -> sb.append(' ')
                    '"', '\\', '/' -> sb.append(next)
                    else -> sb.append(next)
                }
                i += 2
            } else if (c == '"') {
                break
            } else {
                sb.append(c)
                i++
            }
        }
        return sb.toString()
    }

    private fun extractApkDownloadUrls(json: String): List<String> {
        val regex = Regex("\"browser_download_url\"\\s*:\\s*\"([^\"]+\\.apk)\"")
        return regex.findAll(json).map { it.groupValues[1] }.toList()
    }

    suspend fun checkLatestRelease(rawRepo: String, currentVersion: String): UpdateStatus = withContext(Dispatchers.IO) {
        val slug = normalizeRepoSlug(rawRepo) ?: return@withContext UpdateStatus.NoRepoConfigured
        var conn: HttpURLConnection? = null
        try {
            val url = URL("https://api.github.com/repos/$slug/releases/latest")
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "YusufSalihaAndroidApp")
            }

            val code = conn.responseCode
            if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                return@withContext UpdateStatus.UpToDate(currentVersion)
            }
            if (code !in 200..299) {
                return@withContext UpdateStatus.Error("Sunucu yanıt vermedi (HTTP $code)")
            }

            val body = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
            parseReleaseJson(body, currentVersion)
        } catch (e: Exception) {
            UpdateStatus.Error("Bağlantı hatası: ${e.message ?: "İnternet yok"}")
        } finally {
            conn?.disconnect()
        }
    }
}
