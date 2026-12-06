package io.github.thephaseless.barber

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.OutputStream
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.security.MessageDigest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdaterTest {
    private val sha = "ab339c5bf27a31b17ea7f705aaaa649e96bdc5a490ae169ccf0fc66b13fe5484"
    private val apkUrl = "https://github.com/ThePhaseless/barber/releases/download/v1.1.0/barber-1.1.0.apk"

    private fun asset(name: String, url: String, digest: String? = "sha256:$sha", size: Long = 2_000_000) =
        """{"name":"$name","size":$size,"digest":${digest?.let { "\"$it\"" }},"browser_download_url":"$url"}"""

    private fun release(vararg assets: String, tag: String = "v1.1.0") =
        """{"tag_name":"$tag","assets":[${assets.joinToString(",")}]}"""

    @Test
    fun versionsAreComparedByNumber() {
        assertTrue(isNewer("1.0.1", "1.0.0"))
        assertTrue(isNewer("v1.10.0", "1.9.9"))
        assertTrue(isNewer("2.0", "1.9.9"))
        assertTrue(isNewer("1.0.0.1", "1.0.0"))
        assertFalse(isNewer("1.0.0", "1.0.0"))
        assertFalse(isNewer("1.0", "1.0.0"))
        assertFalse(isNewer("0.9.9", "1.0.0"))
    }

    @Test
    fun anythingThatIsNotAPlainVersionIsNeverNewer() {
        assertNull(parseVersion("1.1.0-rc1"))
        assertNull(parseVersion(""))
        assertNull(parseVersion("1..0"))
        assertNull(parseVersion("99999999999.0"))
        assertFalse(isNewer("1.1.0-rc1", "1.0.0"))
        assertFalse(isNewer("1.1.0", "debug"))
    }

    @Test
    fun theApkOfAReleaseIsFoundAmongItsAssets() {
        val json = release(asset("barber-1.1.0.apk.sha256", "$apkUrl.sha256"), asset("barber-1.1.0.apk", apkUrl))
        assertEquals(Release("1.1.0", apkUrl, 2_000_000, sha), parseRelease(json))
    }

    @Test
    fun anApkWithoutADigestIsRefused() {
        assertNull(parseRelease(release(asset("barber-1.1.0.apk", apkUrl, digest = null))))
        assertNull(parseRelease(release(asset("barber-1.1.0.apk", apkUrl, digest = "sha256:abc"))))
        assertNull(parseRelease(release(asset("barber-1.1.0.apk", apkUrl, digest = "sha512:$sha$sha"))))
    }

    @Test
    fun theRepositoryNameMatchesInAnyCase() {
        // GitHub names are case-insensitive, and its API answers with the current spelling of the repository.
        for (repo in listOf("ThePhaseless/Barber", "ThePhaseless/barber", "thephaseless/BARBER")) {
            val url = apkUrl.replace("ThePhaseless/barber", repo)
            assertEquals(url, parseRelease(release(asset("barber-1.1.0.apk", url)))?.url)
        }
    }

    @Test
    fun anApkFromAnotherPlaceIsRefused() {
        assertNull(parseRelease(release(asset("barber-1.1.0.apk", "https://example.com/barber-1.1.0.apk"))))
        assertNull(parseRelease(release(asset("barber-1.1.0.apk", apkUrl.replace("https://", "http://")))))
        assertNull(parseRelease(release(asset("barber-1.1.0.apk", apkUrl.replace("ThePhaseless/barber", "x/barber")))))
    }

    @Test
    fun anEmptyOrHugeApkIsRefused() {
        assertNull(parseRelease(release(asset("barber-1.1.0.apk", apkUrl, size = 0))))
        assertNull(parseRelease(release(asset("barber-1.1.0.apk", apkUrl, size = 200L * 1024 * 1024))))
    }

    @Test
    fun aReleaseWithoutAnApkOrWithAnOddTagIsNoRelease() {
        assertNull(parseRelease(release()))
        assertNull(parseRelease(release(asset("barber-1.1.0.apk", apkUrl), tag = "nightly")))
        assertNull(parseRelease("""{"message":"Not Found"}"""))
        assertNull(parseRelease("not json"))
    }

    @Test
    fun aSilentCheckShowsOnlyANewerRelease() {
        val newer = Release("1.1.0", apkUrl, 2_000_000, sha)
        assertEquals(UpdateState.Available(newer), checkResult(newer, "1.0.0", silent = true))
        assertEquals(UpdateState.Idle, checkResult(newer, "1.1.0", silent = true))
        assertEquals(UpdateState.UpToDate, checkResult(newer, "1.1.0", silent = false))
        assertEquals(UpdateState.Idle, checkResult(null, "1.0.0", silent = true))
        assertEquals(UpdateState.UpToDate, checkResult(null, "1.0.0", silent = false))
    }

    @Test
    fun aLateCheckResultDoesNotReplaceARunningUpdate() {
        val release = Release("1.1.0", apkUrl, 2_000_000, sha)
        val downloading = UpdateState.Downloading(release, 0.5f)
        val installing = UpdateState.Installing(release, session = 7)
        assertEquals(downloading, afterCheck(downloading, UpdateState.Available(release)))
        assertEquals(installing, afterCheck(installing, UpdateState.Idle))
        assertEquals(UpdateState.UpToDate, afterCheck(UpdateState.Idle, UpdateState.UpToDate))
        assertEquals(UpdateState.Idle, afterCheck(UpdateState.Available(release), UpdateState.Idle))
    }

    @Test
    fun aCheckIsDueOnceADay() {
        val day = 24 * 60 * 60 * 1000L
        assertTrue(checkIsDue(now = day, last = 0))
        assertFalse(checkIsDue(now = day - 1, last = 0))
        assertTrue(checkIsDue(now = 5, last = 10))
    }

    @Test
    fun onlyACheckFromTheMenuShowsThatItIsRunning() {
        val release = Release("1.1.0", apkUrl, 2_000_000, sha)
        val downloading = UpdateState.Downloading(release, 0.5f)
        assertEquals(UpdateState.Checking, whileChecking(UpdateState.Idle, silent = false))
        assertEquals(UpdateState.Checking, whileChecking(UpdateState.Failed(UpdateFailure.NETWORK), silent = false))
        assertEquals(UpdateState.Idle, whileChecking(UpdateState.Idle, silent = true))
        assertEquals(downloading, whileChecking(downloading, silent = false))
        // The answer replaces the card that said the check was running.
        assertEquals(UpdateState.UpToDate, afterCheck(UpdateState.Checking, UpdateState.UpToDate))
        assertFalse(UpdateState.Checking.busy)
    }

    @Test
    fun aFailureIsNamedByItsKindNotByTheExceptionText() {
        assertEquals(UpdateFailure.CHECKSUM, failureOf(UpdateException(UpdateFailure.CHECKSUM, "x")))
        assertEquals(UpdateFailure.NETWORK, failureOf(UnknownHostException("api.github.com")))
        assertEquals(UpdateFailure.NETWORK, failureOf(SocketTimeoutException()))
        assertEquals(UpdateFailure.INSTALL, failureOf(SecurityException("no")))
    }

    private val payload = ByteArray(200_000) { it.toByte() }
    private val payloadSha = MessageDigest.getInstance("SHA-256").digest(payload).joinToString("") { "%02x".format(it) }

    private fun copy(size: Long = payload.size.toLong(), hash: String = payloadSha, out: ByteArrayOutputStream) =
        copyVerified(ByteArrayInputStream(payload), out, size, hash) {}

    @Test
    fun aDownloadThatMatchesIsCopiedWholeAndReportsItsProgress() {
        val out = ByteArrayOutputStream()
        val progress = mutableListOf<Float>()
        copyVerified(ByteArrayInputStream(payload), out, payload.size.toLong(), payloadSha) { progress += it }
        assertArrayEquals(payload, out.toByteArray())
        assertEquals(1f, progress.last())
        assertEquals(progress.sorted(), progress)
    }

    @Test
    fun aDownloadWithAnotherHashIsRefused() {
        val e = assertThrows(UpdateException::class.java) { copy(hash = sha, out = ByteArrayOutputStream()) }
        assertEquals(UpdateFailure.CHECKSUM, e.failure)
    }

    @Test
    fun aDownloadLargerThanAnnouncedStopsBeforeTheExtraBytesAreWritten() {
        val out = ByteArrayOutputStream()
        val e = assertThrows(UpdateException::class.java) { copy(size = 100_000, out = out) }
        assertEquals(UpdateFailure.TOO_LARGE, e.failure)
        assertTrue(out.size() <= 100_000)
    }

    @Test
    fun aDownloadThatEndsEarlyIsRefused() {
        val e = assertThrows(UpdateException::class.java) { copy(size = 200_001, out = ByteArrayOutputStream()) }
        assertEquals(UpdateFailure.NETWORK, e.failure)
    }

    @Test
    fun aDownloadThePhoneCannotStoreIsNotBlamedOnTheNetwork() {
        val full = object : OutputStream() {
            override fun write(b: Int) = throw IOException("No space left on device")
        }
        val e = assertThrows(UpdateException::class.java) {
            copyVerified(ByteArrayInputStream(payload), full, payload.size.toLong(), payloadSha) {}
        }
        assertEquals(UpdateFailure.INSTALL, e.failure)
    }

    @Test
    fun anAnswerOverTheLimitIsNotRead() {
        assertEquals("abc", readCapped(ByteArrayInputStream("abc".toByteArray()), limit = 3))
        assertThrows(IOException::class.java) { readCapped(ByteArrayInputStream("abcd".toByteArray()), limit = 3) }
    }
}
