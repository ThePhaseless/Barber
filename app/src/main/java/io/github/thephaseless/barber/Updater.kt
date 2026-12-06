package io.github.thephaseless.barber

import android.app.Application
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInstaller
import android.os.Build
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject

private const val TAG = "BarberUpdater"
private const val RELEASES_URL = "https://api.github.com/repos/ThePhaseless/Barber/releases/latest"
private const val DOWNLOAD_PREFIX = "https://github.com/ThePhaseless/Barber/releases/download/"
private const val CHECK_INTERVAL_MS = 24 * 60 * 60 * 1000L
private const val TIMEOUT_MS = 15_000

// 1.0.0 is 1.3 MB. The limit keeps a wrong or hostile release from filling the phone.
private const val MAX_APK_BYTES = 100L * 1024 * 1024

// GitHub's answer about one release is a few kilobytes. The limit keeps a wrong or hostile one out of memory.
private const val MAX_RELEASE_JSON_BYTES = 1024 * 1024

/** A published release with its APK. [sha256] is lower-case hex. */
data class Release(val version: String, val url: String, val size: Long, val sha256: String)

/** The numbers of "1.2.3" or "v1.2.3". Null for anything else, such as a pre-release like "1.2.3-rc1". */
fun parseVersion(text: String): List<Int>? {
    val parts = text.removePrefix("v").split('.')
    if (parts.size !in 1..4 || parts.any { it.isEmpty() || it.length > 9 || !it.all(Char::isDigit) }) return null
    return parts.map { it.toInt() }
}

/** Whether [candidate] is a later version than [installed]. False when either one is not a plain version. */
fun isNewer(candidate: String, installed: String): Boolean {
    val a = parseVersion(candidate) ?: return false
    val b = parseVersion(installed) ?: return false
    for (i in 0 until maxOf(a.size, b.size)) {
        val difference = a.getOrElse(i) { 0 } - b.getOrElse(i) { 0 }
        if (difference != 0) return difference > 0
    }
    return false
}

/**
 * The release in the answer of GitHub's "latest release" endpoint. Null when it has no APK the app would
 * install: one from this repository's release downloads, with a SHA-256 digest and a sane size.
 */
fun parseRelease(json: String): Release? = try {
    val release = JSONObject(json)
    val version = release.getString("tag_name").removePrefix("v")
    val assets = release.getJSONArray("assets")
    (0 until assets.length()).map { assets.getJSONObject(it) }.firstNotNullOfOrNull { asset ->
        val url = asset.optString("browser_download_url")
        val digest = asset.optString("digest")
        val size = asset.optLong("size")
        val usable = asset.optString("name").endsWith(".apk") &&
            // GitHub names are case-insensitive, and the API answers with the repository's current spelling.
            url.startsWith(DOWNLOAD_PREFIX, ignoreCase = true) &&
            Regex("sha256:[0-9a-f]{64}").matches(digest) &&
            size in 1..MAX_APK_BYTES
        if (usable && parseVersion(version) != null) {
            Release(version, url, size, digest.removePrefix("sha256:"))
        } else {
            null
        }
    }
} catch (e: JSONException) {
    null
}

/** The text of [input], which is closed. More than [limit] bytes is an [IOException]. */
fun readCapped(input: InputStream, limit: Int): String = input.use {
    val bytes = ByteArrayOutputStream()
    val buffer = ByteArray(8 * 1024)
    while (true) {
        val count = it.read(buffer)
        if (count < 0) break
        if (bytes.size() + count > limit) throw IOException("The answer is larger than $limit bytes")
        bytes.write(buffer, 0, count)
    }
    bytes.toByteArray().decodeToString()
}

/** Why an update did not work. [message] is the string resource the card shows. */
enum class UpdateFailure(val message: Int) {
    NETWORK(R.string.update_failed_network),
    HTTP(R.string.update_failed_http),
    CHECKSUM(R.string.update_failed_checksum),
    TOO_LARGE(R.string.update_failed_too_large),
    INSTALL(R.string.update_failed_install),
}

/** A failure the updater found itself. [message] is for the log only. */
class UpdateException(val failure: UpdateFailure, message: String) : IOException(message)

/** An I/O error of [step], a step that stores the update on the phone, as an installer failure (a full disk). */
inline fun <T> storing(step: () -> T): T = try {
    step()
} catch (e: IOException) {
    throw UpdateException(UpdateFailure.INSTALL, "Storing the update failed: $e")
}

/** The failure to show for [e]: the updater's own, the network for any other I/O error, else the installer. */
fun failureOf(e: Exception): UpdateFailure = when (e) {
    is UpdateException -> e.failure
    is IOException -> UpdateFailure.NETWORK
    else -> UpdateFailure.INSTALL
}

/**
 * Copies [input] to [output] and throws an [UpdateException] unless it is exactly [expectedSize] bytes with the
 * SHA-256 [expectedSha256] (lower-case hex). Nothing past the expected size is written. [onProgress] gets the
 * part done, from 0 to 1, after each block. Inline, so [onProgress] can suspend in a caller that can.
 * An error while reading counts as the network's, one while writing as the installer's.
 */
inline fun copyVerified(
    input: InputStream,
    output: OutputStream,
    expectedSize: Long,
    expectedSha256: String,
    onProgress: (Float) -> Unit,
) {
    val digest = MessageDigest.getInstance("SHA-256")
    val buffer = ByteArray(64 * 1024)
    var total = 0L
    while (true) {
        val count = input.read(buffer)
        if (count < 0) break
        total += count
        if (total > expectedSize) {
            throw UpdateException(UpdateFailure.TOO_LARGE, "The download is larger than the announced $expectedSize")
        }
        digest.update(buffer, 0, count)
        storing { output.write(buffer, 0, count) }
        onProgress(total.toFloat() / expectedSize)
    }
    if (total < expectedSize) {
        throw UpdateException(UpdateFailure.NETWORK, "The download ended after $total of $expectedSize bytes")
    }
    val actual = digest.digest().joinToString("") { "%02x".format(it) }
    if (actual != expectedSha256) {
        throw UpdateException(UpdateFailure.CHECKSUM, "The download has the SHA-256 $actual, not $expectedSha256")
    }
}

/** Whether an automatic check is due. A clock that moved back counts as due. */
fun checkIsDue(now: Long, last: Long): Boolean = now - last >= CHECK_INTERVAL_MS || now < last

/** What the update card shows. */
sealed interface UpdateState {
    data object Idle : UpdateState

    /** A check the user asked for is running. */
    data object Checking : UpdateState

    /** The answer to a check the user asked for. */
    data object UpToDate : UpdateState

    data class Available(val release: Release) : UpdateState

    /** [progress] runs from 0 to 1. */
    data class Downloading(val release: Release, val progress: Float) : UpdateState

    /** The download is done and Android asks the user to confirm the installation of the session [session]. */
    data class Installing(val release: Release, val session: Int) : UpdateState

    data class Failed(val failure: UpdateFailure) : UpdateState
}

/** Whether a download or an installation is running. */
val UpdateState.busy get() = this is UpdateState.Downloading || this is UpdateState.Installing

/** What a finished check shows. A [silent] one shows only a newer release. */
fun checkResult(latest: Release?, installed: String, silent: Boolean): UpdateState = when {
    latest != null && isNewer(latest.version, installed) -> UpdateState.Available(latest)
    silent -> UpdateState.Idle
    else -> UpdateState.UpToDate
}

/** The state while a check runs: only one from the menu shows, and never in place of a running update. */
fun whileChecking(current: UpdateState, silent: Boolean): UpdateState =
    if (silent || current.busy) current else UpdateState.Checking

/** The state after a check: its [result], unless an update is running, which a late answer must not replace. */
fun afterCheck(current: UpdateState, result: UpdateState): UpdateState = if (current.busy) current else result

/**
 * Looks for a newer release on GitHub and installs it through the system installer.
 * It lives as long as its owner (the view model), because Android reports the result of an installation
 * while the activity is stopped behind the confirmation screen. Call [close] when the owner goes away.
 * Every write of [state] happens on the main thread, so a check and a download cannot overwrite each other.
 */
class Updater(private val app: Application, private val scope: CoroutineScope) {
    private val preferences = app.getSharedPreferences("updater", Context.MODE_PRIVATE)
    private val installer = app.packageManager.packageInstaller
    private val statusAction = "${app.packageName}.INSTALL_STATUS"

    /** False for a debuggable build: it is signed with another key, so Android would refuse the release APK. */
    val supported = app.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE == 0

    var state by mutableStateOf<UpdateState>(UpdateState.Idle)
        private set

    /** Whether the app checks by itself, at most once a day. The user's choice, kept across starts. */
    var automatic by mutableStateOf(preferences.getBoolean("automatic", true))
        private set

    // Android's confirmation screen for the installation that is waiting, once Android has sent it.
    private var confirmation by mutableStateOf<Intent?>(null)

    /** Whether [confirm] has a confirmation screen to open. */
    val canConfirm get() = confirmation != null

    private var checkJob: Job? = null

    // Whether the running check keeps "up to date" and a failure to itself.
    private var silentCheck = true

    private val statusReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val installing = state as? UpdateState.Installing ?: return
            // A late answer about a session the user cancelled must not end the next one.
            if (intent.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -1) != installing.session) return
            when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
                PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                    val screen = if (Build.VERSION.SDK_INT >= 33) {
                        intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(Intent.EXTRA_INTENT)
                    }
                    confirmation = screen?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    confirm()
                }

                // Android replaces the app and ends this process, so there is nothing to show.
                PackageInstaller.STATUS_SUCCESS -> Unit

                PackageInstaller.STATUS_FAILURE_ABORTED -> state = UpdateState.Available(installing.release)

                else -> {
                    Log.w(TAG, "Installation failed: ${intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)}")
                    state = UpdateState.Failed(UpdateFailure.INSTALL)
                }
            }
        }
    }

    init {
        ContextCompat.registerReceiver(
            app,
            statusReceiver,
            IntentFilter(statusAction),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        // An installation nobody confirmed before the app was closed would keep its copy of the APK.
        val leftover = installer.mySessions
        leftover.forEach { abandon(it.sessionId) }
        // The update they belonged to is gone with the old process, so the automatic check, when it is on, runs at
        // this start and offers it again.
        if (leftover.isNotEmpty()) preferences.edit { remove("last") }
    }

    fun close() = app.unregisterReceiver(statusReceiver)

    fun setAutomaticChecks(enabled: Boolean) {
        automatic = enabled
        preferences.edit { putBoolean("automatic", enabled) }
    }

    /** The check at the start of the app: silent unless it finds a newer release. */
    fun checkIfDue() {
        val now = System.currentTimeMillis()
        if (supported && automatic && state == UpdateState.Idle && checkIsDue(now, preferences.getLong("last", 0))) {
            check(silent = true)
        }
    }

    /** The check from the menu: it also reports "up to date" and a failure. */
    fun checkNow() {
        if (supported && !state.busy) check(silent = false)
    }

    fun dismiss() {
        if (!state.busy) state = UpdateState.Idle
    }

    /**
     * Opens Android's confirmation screen. Android does not open it for an app in the background, and the user
     * can leave it without an answer, so the card offers it again.
     */
    fun confirm() {
        if (state is UpdateState.Installing) confirmation?.let(app::startActivity)
    }

    /** Gives up the installation that waits for the confirmation. The release stays on offer. */
    fun cancel() {
        val installing = state as? UpdateState.Installing ?: return
        abandon(installing.session)
        state = UpdateState.Available(installing.release)
    }

    private fun check(silent: Boolean) {
        state = whileChecking(state, silent)
        if (checkJob?.isActive == true) {
            // One request at a time. A check from the menu makes the running one report what it finds.
            if (!silent) silentCheck = false
            return
        }
        silentCheck = silent
        // Stored before the request, so a failing check is not repeated at every start.
        preferences.edit { putLong("last", System.currentTimeMillis()) }
        checkJob = scope.launch(Dispatchers.Main) {
            val result = try {
                val latest = withContext(Dispatchers.IO) { fetchLatestRelease() }
                checkResult(latest, installedVersion(), silentCheck)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Update check failed: $e")
                if (silentCheck) UpdateState.Idle else UpdateState.Failed(failureOf(e))
            }
            // Read again here: an update the user started during the request stays.
            state = afterCheck(state, result)
        }
    }

    fun install(release: Release) {
        if (state != UpdateState.Available(release)) return
        state = UpdateState.Downloading(release, 0f)
        scope.launch(Dispatchers.Main) {
            try {
                withContext(Dispatchers.IO) { downloadAndCommit(release) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Update failed: $e")
                state = UpdateState.Failed(failureOf(e))
            }
        }
    }

    private fun installedVersion(): String = app.packageManager.getPackageInfo(app.packageName, 0).versionName ?: ""

    private fun fetchLatestRelease(): Release? = open(RELEASES_URL).run {
        try {
            setRequestProperty("Accept", "application/vnd.github+json")
            // 404 is the answer of a repository that has no release yet.
            if (responseCode == HttpURLConnection.HTTP_NOT_FOUND) return null
            if (responseCode !=
                HttpURLConnection.HTTP_OK
            ) {
                throw UpdateException(UpdateFailure.HTTP, "HTTP $responseCode")
            }
            parseRelease(readCapped(inputStream, MAX_RELEASE_JSON_BYTES))
        } finally {
            disconnect()
        }
    }

    /** Streams the APK into an installer session, so no file is left behind, and hands the session to Android. */
    private suspend fun downloadAndCommit(release: Release) {
        val parameters = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        parameters.setAppPackageName(app.packageName)
        parameters.setSize(release.size)
        val id = storing { installer.createSession(parameters) }
        storing { installer.openSession(id) }.use { session ->
            try {
                val connection = open(release.url)
                try {
                    if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                        throw UpdateException(UpdateFailure.HTTP, "HTTP ${connection.responseCode}")
                    }
                    connection.inputStream.use { input ->
                        storing { session.openWrite("barber.apk", 0, release.size) }.use { output ->
                            copyVerified(input, output, release.size, release.sha256) { progress ->
                                withContext(Dispatchers.Main) { state = UpdateState.Downloading(release, progress) }
                            }
                            storing { session.fsync(output) }
                        }
                    }
                } finally {
                    connection.disconnect()
                }
                // Set before the commit: Android's first answer can arrive before this thread goes on.
                withContext(Dispatchers.Main) {
                    confirmation = null
                    state = UpdateState.Installing(release, id)
                }
                // Android itself refuses an APK that is not signed with the key of the installed app.
                session.commit(statusSender())
            } catch (e: Exception) {
                session.abandon()
                throw e
            }
        }
    }

    private fun abandon(session: Int) = try {
        installer.abandonSession(session)
    } catch (e: SecurityException) {
        Log.w(TAG, "Session $session is gone already: $e")
    }

    private fun open(url: String): HttpURLConnection = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = TIMEOUT_MS
        readTimeout = TIMEOUT_MS
    }

    private fun statusSender() = PendingIntent.getBroadcast(
        app,
        0,
        Intent(statusAction).setPackage(app.packageName),
        // Android fills in the status, so the intent has to be mutable where the flag exists.
        PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0,
    ).intentSender
}
