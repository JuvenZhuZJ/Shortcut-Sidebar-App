package com.juvenzhu.shortcutsidebar.update

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.juvenzhu.shortcutsidebar.BuildConfig
import com.juvenzhu.shortcutsidebar.util.PermissionHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

@Serializable
data class UpdateManifest(
    val versionCode: Int,
    val versionName: String,
    val apkPath: String = "releases/ShortcutSidebar-latest.apk",
    val sha256: String = "",
    val releaseNotes: String = ""
)

sealed class UpdateState {
    data object Idle : UpdateState()
    data object Checking : UpdateState()
    data class UpToDate(val currentVersion: String) : UpdateState()
    data class Available(val manifest: UpdateManifest) : UpdateState()
    data class Downloading(val manifest: UpdateManifest, val progress: Float) : UpdateState()
    data class ReadyToInstall(val manifest: UpdateManifest, val apkFile: File) : UpdateState()
    data class Error(val message: String) : UpdateState()
}

object AppUpdater {

    private const val REPO = "JuvenZhuZJ/Shortcut-Sidebar-App"
    private const val VERSION_MANIFEST_URL =
        "https://api.github.com/repos/$REPO/contents/releases/version.json"

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun checkForUpdate(githubToken: String): UpdateState = withContext(Dispatchers.IO) {
        try {
            val conn = openGitHubConnection(VERSION_MANIFEST_URL, githubToken)
            val code = conn.responseCode
            if (code == 401 || code == 403 || code == 404) {
                conn.disconnect()
                return@withContext UpdateState.Error(
                    if (githubToken.isBlank()) {
                        "Could not reach update manifest (HTTP $code). If your GitHub repo is private, add a read-only GitHub token below (or make the repo public)."
                    } else {
                        "GitHub returned HTTP $code. Check that your token has Contents: Read permission for $REPO."
                    }
                )
            }
            if (code !in 200..299) {
                conn.disconnect()
                return@withContext UpdateState.Error("Update check failed (HTTP $code).")
            }

            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val manifest = json.decodeFromString<UpdateManifest>(body)
            if (manifest.versionCode > BuildConfig.VERSION_CODE) {
                UpdateState.Available(manifest)
            } else {
                UpdateState.UpToDate(BuildConfig.VERSION_NAME)
            }
        } catch (e: Exception) {
            UpdateState.Error("Update check failed: ${e.localizedMessage ?: "Network error"}")
        }
    }

    suspend fun downloadUpdate(
        context: Context,
        manifest: UpdateManifest,
        githubToken: String,
        onProgress: (Float) -> Unit
    ): UpdateState = withContext(Dispatchers.IO) {
        try {
            val cleanPath = manifest.apkPath.trimStart('/')
            val url = "https://api.github.com/repos/$REPO/contents/$cleanPath"
            val conn = openGitHubConnection(url, githubToken)
            val code = conn.responseCode
            if (code !in 200..299) {
                conn.disconnect()
                return@withContext UpdateState.Error("APK download failed (HTTP $code).")
            }

            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            // Clean previous cached APKs
            updatesDir.listFiles()?.forEach { it.delete() }

            val targetFile = File(updatesDir, "ShortcutSidebar-${manifest.versionName}.apk")
            val totalBytes = conn.contentLengthLong
            val digest = MessageDigest.getInstance("SHA-256")

            conn.inputStream.use { input ->
                FileOutputStream(targetFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var downloaded = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        digest.update(buffer, 0, read)
                        downloaded += read
                        if (totalBytes > 0) {
                            onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                        }
                    }
                    output.flush()
                }
            }
            conn.disconnect()

            // Verify integrity if SHA-256 is provided in version.json
            if (manifest.sha256.isNotBlank()) {
                val actualSha = digest.digest().joinToString("") { "%02x".format(it) }
                if (!actualSha.equals(manifest.sha256.trim(), ignoreCase = true)) {
                    targetFile.delete()
                    return@withContext UpdateState.Error("Downloaded APK failed SHA-256 integrity check.")
                }
            }

            onProgress(1f)
            UpdateState.ReadyToInstall(manifest, targetFile)
        } catch (e: Exception) {
            UpdateState.Error("Download failed: ${e.localizedMessage ?: "Network error"}")
        }
    }

    /**
     * Launches Android's system package installer for the downloaded APK.
     * Returns false if "Install unknown apps" permission is not granted yet (and opens Settings for it).
     */
    fun launchInstall(context: Context, apkFile: File): Boolean {
        if (!PermissionHelper.canInstallPackages(context)) {
            context.startActivity(PermissionHelper.installUnknownAppsSettingsIntent(context))
            return false
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return true
    }

    private fun openGitHubConnection(urlStr: String, githubToken: String): HttpURLConnection {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/vnd.github.raw")
            setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            setRequestProperty("User-Agent", "ShortcutSidebar-Android/${BuildConfig.VERSION_NAME}")
            if (githubToken.isNotBlank()) {
                setRequestProperty("Authorization", "Bearer ${githubToken.trim()}")
            }
        }
        return conn
    }
}
