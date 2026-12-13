package com.snsr.urbill.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.security.MessageDigest
import java.util.Locale

/**
 * Real update checking and APK validation.
 *
 * The app reads one small JSON file from the repository on the manual Check for update action.
 * It never polls automatically. A download starts only after an explicit tap and is accepted only
 * when the SHA-256, package name, versionCode and signing certificate all match. Installing is
 * always the Android installer's decision, with the owner's consent.
 */
@Serializable
data class UpdateInfo(
    val versionCode: Int = 0,
    val versionName: String = "",
    val apkUrl: String = "",
    val releaseUrl: String = "",
    val notes: String = "",
    val mandatory: Boolean = false,
    val publishedAt: String = "",
    val packageName: String = "",
    val sha256: String = "",
    val sizeBytes: Long = 0L,
    val certSha256: String = "",
    val minVersionCode: Int = 0
)

object UpdateCenter {

    const val MANIFEST_URL = "https://raw.githubusercontent.com/itzSNSR/URbill/main/UPDATE_FEATURE/update.json"
    const val PRODUCTION_PACKAGE = "com.snsr.urbill"
    private const val PREFS = "urbill_update"
    private const val KEY_LAST = "last_check"
    private const val KEY_INFO = "last_info"
    private const val MAX_BYTES = 256L * 1024
    private const val MAX_APK = 200L * 1024 * 1024

    /**
     * Hosts that may serve the update manifest and the APK bytes.
     *
     * GitHub redirects a release download to a signed CDN address. The CDN host has changed more
     * than once (objects.githubusercontent.com became release-assets.githubusercontent.com), so
     * every documented asset host is listed. The host check is only the first gate: the SHA-256,
     * package name, versionCode and signing certificate are still verified before anything is
     * offered to the installer.
     */
    private val ASSET_HOSTS = setOf(
        "github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com"
    )

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    /** idle, checking, latest, available, error */
    var state by mutableStateOf("idle")
        private set
    var info by mutableStateOf<UpdateInfo?>(null)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var checkedAt by mutableStateOf(0L)
        private set
    var cached by mutableStateOf(false)
        private set
    var downloading by mutableStateOf(false)
        private set
    var downloadProgress by mutableStateOf(0)

    fun init(context: Context) {
        if (checkedAt == 0L) {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            checkedAt = prefs.getLong(KEY_LAST, 0L)
            if (info == null) {
                info = prefs.getString(KEY_INFO, null)?.let { parseManifest(it) }
                cached = info != null
            }
        }
        if (state == "idle") {
            state = when {
                info == null -> "idle"
                info!!.versionCode > installedCode(context) -> "available"
                else -> "latest"
            }
        }
    }

    fun installedCode(context: Context): Int = try {
        val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
        if (Build.VERSION.SDK_INT >= 28) packageInfo.longVersionCode.toInt() else packageInfo.versionCode
    } catch (_: Exception) {
        0
    }

    fun installedName(context: Context): String = try {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "?"
    } catch (_: Exception) {
        "?"
    }

    fun parseManifest(raw: String): UpdateInfo? = try {
        json.decodeFromString(UpdateInfo.serializer(), raw.removePrefix("\uFEFF").trim())
    } catch (_: Exception) {
        null
    }

    /** Schema and link checks that do not need the installed app. */
    fun manifestError(update: UpdateInfo): String? {
        if (update.versionCode <= 0) return "The update file has no valid versionCode."
        if (update.versionName.isBlank() || update.versionName.length > 32) return "The update file has no valid version name."
        if (update.notes.length > 4000) return "The release notes are too long."
        if (update.apkUrl.isNotBlank() && !safeHttps(update.apkUrl, ASSET_HOSTS))
            return "The APK link is not an HTTPS GitHub link."
        if (update.releaseUrl.isNotBlank() && !safeHttps(update.releaseUrl, setOf("github.com")))
            return "The release link is not an HTTPS GitHub link."
        if (update.sha256.isNotBlank() && !Regex("[0-9A-Fa-f]{64}").matches(update.sha256))
            return "The update file has an invalid SHA-256."
        if (update.sizeBytes < 0 || update.sizeBytes > MAX_APK) return "The update file has an invalid size."
        if (update.packageName.isNotBlank() && !Regex("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+").matches(update.packageName))
            return "The update file has an invalid package name."
        if (update.minVersionCode < 0 || update.minVersionCode > update.versionCode)
            return "The update file has invalid version bounds."
        if (update.apkUrl.isBlank() && update.releaseUrl.isBlank())
            return "This release has no download or release link."
        return null
    }

    fun safeHttps(url: String, hosts: Set<String>): Boolean = try {
        val uri = URI(url)
        uri.scheme?.lowercase() == "https" && uri.host?.lowercase() in hosts &&
            uri.userInfo == null && uri.port in setOf(-1, 443)
    } catch (_: Exception) {
        false
    }

    /**
     * Why this phone cannot install the offered APK, or null when every condition is satisfied.
     * The message is written for the shop owner.
     */
    fun blockingReason(context: Context, update: UpdateInfo): String? =
        eligibility(context.packageName, installedCode(context), update)

    /** Pure eligibility test: package, installed code and the published fields decide it. */
    fun eligibility(packageName: String, installedCode: Int, update: UpdateInfo): String? {
        if (update.versionCode <= installedCode) return "This phone already has this version or newer."
        if (packageName != PRODUCTION_PACKAGE) {
            return "This is a testing build. It cannot install the production APK. Install the production app to receive updates."
        }
        if (update.packageName.isBlank()) {
            return "This release does not state its package name, so the app cannot verify it. Use the release page."
        }
        if (update.packageName != packageName) {
            return "This APK is for ${update.packageName}, not for this app. Use the release page."
        }
        if (update.apkUrl.isBlank()) {
            return "No APK is published for this release yet. Open the release page instead."
        }
        if (update.sha256.isBlank()) {
            return "This release does not publish a SHA-256, so the app cannot verify the download. Use the release page."
        }
        if (update.sizeBytes <= 0) {
            return "This release does not publish its file size. Use the release page."
        }
        return null
    }

    suspend fun refresh(context: Context): Boolean {
        if (state == "checking") return false
        state = "checking"
        error = null
        return try {
            val raw = withContext(Dispatchers.IO) { fetch() }
            val remote = parseManifest(raw) ?: throw IllegalArgumentException("The update file on GitHub is invalid.")
            manifestError(remote)?.let { throw IllegalArgumentException(it) }
            val now = System.currentTimeMillis()
            info = remote
            checkedAt = now
            cached = false
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putLong(KEY_LAST, now)
                .putString(KEY_INFO, raw)
                .apply()
            state = if (remote.versionCode > installedCode(context)) "available" else "latest"
            true
        } catch (failure: Exception) {
            error = when {
                failure.message?.contains("HTTP", true) == true -> "GitHub did not return the update file. Try again later."
                failure is java.io.IOException -> "Cannot reach GitHub. Check the internet connection and try again."
                else -> failure.message ?: "The update check failed."
            }
            state = "error"
            false
        }
    }

    private fun fetch(): String {
        val uri = URI(MANIFEST_URL)
        check(uri.scheme == "https" && uri.host == "raw.githubusercontent.com")
        val connection = (URL(MANIFEST_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
            instanceFollowRedirects = false
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "URbill-Android")
        }
        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK)
                throw java.io.IOException("GitHub HTTP ${connection.responseCode}")
            if (connection.contentLengthLong > MAX_BYTES) throw IllegalArgumentException("The update file is too large.")
            val out = StringBuilder()
            var total = 0L
            connection.inputStream.bufferedReader().use { reader ->
                val buffer = CharArray(4096)
                while (true) {
                    val read = reader.read(buffer)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_BYTES) throw IllegalArgumentException("The update file is too large.")
                    out.append(buffer, 0, read)
                }
            }
            return out.toString()
        } finally {
            connection.disconnect()
        }
    }

    /**
     * Downloads and fully verifies an APK. The temporary file is deleted on every failure, so an
     * unverified file is never offered to the installer.
     */
    suspend fun download(context: Context, onProgress: (Int) -> Unit = {}): Result<File> {
        val remote = info ?: return Result.failure(IllegalStateException("Check for an update first."))
        blockingReason(context, remote)?.let { return Result.failure(IllegalStateException(it)) }
        if (downloading) return Result.failure(IllegalStateException("A download is already running."))
        downloading = true
        downloadProgress = 0
        val directory = File(context.filesDir, "updates").apply { mkdirs() }
        val temp = File(directory, "URbill-${remote.versionCode}.apk.tmp")
        if (temp.exists()) temp.delete()
        return try {
            val downloaded = withContext(Dispatchers.IO) {
                val connection = (URL(remote.apkUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    instanceFollowRedirects = true
                    setRequestProperty("Accept", "application/vnd.android.package-archive")
                    setRequestProperty("User-Agent", "URbill-Android")
                }
                try {
                    if (connection.responseCode != HttpURLConnection.HTTP_OK)
                        throw IllegalStateException("GitHub did not return the APK.")
                    if (connection.url?.toString()?.let { safeHttps(it, ASSET_HOSTS) } != true)
                        throw IllegalStateException(
                            "The APK came from an unexpected address (${connection.url?.host.orEmpty()})."
                        )
                    val length = connection.contentLengthLong
                    if (length > MAX_APK) throw IllegalStateException("The APK is too large.")
                    val digest = MessageDigest.getInstance("SHA-256")
                    var written = 0L
                    FileOutputStream(temp).use { output ->
                        connection.inputStream.use { input ->
                            val buffer = ByteArray(64 * 1024)
                            while (true) {
                                val read = input.read(buffer)
                                if (read <= 0) break
                                written += read
                                if (written > MAX_APK) throw IllegalStateException("The APK is too large.")
                                output.write(buffer, 0, read)
                                digest.update(buffer, 0, read)
                                if (length > 0) {
                                    val percent = ((written * 100) / length).toInt().coerceIn(0, 100)
                                    if (percent != downloadProgress) {
                                        downloadProgress = percent
                                        onProgress(percent)
                                    }
                                }
                            }
                        }
                        output.flush()
                        output.fd.sync()
                    }
                    if (remote.sizeBytes > 0 && written != remote.sizeBytes)
                        throw IllegalStateException("The APK size does not match the release.")
                    val hash = digest.digest().joinToString("") {
                        String.format(Locale.US, "%02x", it.toInt() and 0xFF)
                    }
                    if (!hash.equals(remote.sha256, true))
                        throw IllegalStateException("The APK checksum does not match the release. Nothing was installed.")
                    verifyApk(context, temp, remote)
                    val finalFile = File(directory, "URbill-${remote.versionCode}.apk")
                    if (finalFile.exists()) finalFile.delete()
                    check(temp.renameTo(finalFile)) { "Could not finish the APK file." }
                    finalFile
                } finally {
                    connection.disconnect()
                }
            }
            downloading = false
            downloadProgress = 100
            Result.success(downloaded)
        } catch (failure: Exception) {
            if (temp.exists()) temp.delete()
            downloading = false
            downloadProgress = 0
            Result.failure(IllegalStateException(failure.message ?: "The APK download failed."))
        }
    }

    private fun verifyApk(context: Context, file: File, remote: UpdateInfo) {
        val archive = packageInfo(context, file)
            ?: throw IllegalStateException("This file is not an Android app.")
        if (archive.packageName != context.packageName) {
            throw IllegalStateException("The APK package does not match this app.")
        }
        val archiveCode = if (Build.VERSION.SDK_INT >= 28) archive.longVersionCode.toInt() else archive.versionCode
        if (archiveCode != remote.versionCode) {
            throw IllegalStateException("The APK version does not match the release notes.")
        }
        if (remote.packageName.isNotBlank() && remote.packageName != archive.packageName) {
            throw IllegalStateException("The APK package does not match the release file.")
        }
        val installedCert = certificateSha256(context, context.packageName)
        val archiveCert = certificateSha256(archive)
        if (installedCert == null || archiveCert == null) {
            throw IllegalStateException("The signing key of this app could not be read.")
        }
        if (!installedCert.equals(archiveCert, true)) {
            throw IllegalStateException("The APK is signed with a different key. Android would refuse to update.")
        }
        if (remote.certSha256.isNotBlank() && !remote.certSha256.replace(":", "").equals(archiveCert, true)) {
            throw IllegalStateException("The APK signing key does not match the published certificate.")
        }
    }

    @Suppress("DEPRECATION")
    private fun packageInfo(context: Context, file: File): PackageInfo? = try {
        val flags = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
        context.packageManager.getPackageArchiveInfo(file.absolutePath, flags)
    } catch (_: Exception) {
        null
    }

    @Suppress("DEPRECATION")
    private fun certificateSha256(context: Context, packageName: String): String? = try {
        val flags = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
        certificateSha256(context.packageManager.getPackageInfo(packageName, flags))
    } catch (_: Exception) {
        null
    }

    @Suppress("DEPRECATION")
    private fun certificateSha256(info: PackageInfo): String? {
        val signature = if (Build.VERSION.SDK_INT >= 28) {
            info.signingInfo?.apkContentsSigners?.firstOrNull()
        } else {
            info.signatures?.firstOrNull()
        } ?: return null
        return MessageDigest.getInstance("SHA-256").digest(signature.toByteArray())
            .joinToString("") { String.format(Locale.US, "%02x", it.toInt() and 0xFF) }
    }

    /** Opens the Android installer with the verified file. No silent installation exists. */
    fun install(context: Context, file: File): Result<Unit> {
        if (!file.isFile) return Result.failure(IllegalStateException("The update file is missing. Download it again."))
        return try {
            if (Build.VERSION.SDK_INT >= 26 && !context.packageManager.canRequestPackageInstalls()) {
                val settings = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(settings)
                return Result.failure(
                    IllegalStateException("Allow installs from URbill on the next screen, then tap Install update again.")
                )
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Result.success(Unit)
        } catch (_: ActivityNotFoundException) {
            Result.failure(IllegalStateException("No app installer was found on this phone."))
        } catch (_: Exception) {
            Result.failure(IllegalStateException("The Android installer did not open."))
        }
    }
}
