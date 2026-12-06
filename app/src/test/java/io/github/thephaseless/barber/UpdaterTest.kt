package io.github.thephaseless.barber

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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
}
