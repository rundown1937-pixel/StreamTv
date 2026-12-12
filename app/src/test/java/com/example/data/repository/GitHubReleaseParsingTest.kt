package com.example.data.repository

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Robolectric is used because android.jar stubs org.json on the plain JVM.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GitHubReleaseParsingTest {

    @Test
    fun `reads tag, notes and apk asset url`() {
        val json = JSONObject(
            """
            {
              "tag_name": "v1.4.0",
              "name": "StreamTv v1.4.0",
              "body": "- Fixed playback\n- New filters",
              "html_url": "https://github.com/rundown1937-pixel/StreamTv/releases/tag/v1.4.0",
              "assets": [
                {"name": "notes.txt", "browser_download_url": "https://example.com/notes.txt"},
                {"name": "app-release.apk", "browser_download_url": "https://github.com/x/app-release.apk"}
              ]
            }
            """.trimIndent(),
        )

        val parsed = parseLatestRelease(json)
        assertNotNull(parsed)
        assertEquals("1.4.0", parsed!!.version)
        assertEquals("StreamTv v1.4.0", parsed.releaseName)
        assertTrue(parsed.releaseNotes.contains("Fixed playback"))
        assertEquals("https://github.com/x/app-release.apk", parsed.apkDownloadUrl)
        assertTrue(parsed.htmlUrl.endsWith("/v1.4.0"))
    }

    @Test
    fun `falls back to the version inside the release title`() {
        // The live repo uses the non-numeric tag "Tv"; the title carries the version.
        val json = JSONObject(
            """
            {
              "tag_name": "Tv",
              "name": "StreamTv v2.1.0",
              "body": "Release notes",
              "html_url": "https://github.com/rundown1937-pixel/StreamTv/releases/tag/Tv",
              "assets": [{"name": "app-release.apk", "browser_download_url": "https://github.com/x/app-release.apk"}]
            }
            """.trimIndent(),
        )

        val parsed = parseLatestRelease(json)
        assertNotNull(parsed)
        assertEquals("2.1.0", parsed!!.version)
    }

    @Test
    fun `returns null when no version exists`() {
        val json = JSONObject(
            """
            {
              "tag_name": "Tv",
              "name": "StreamTv",
              "body": "Notes",
              "html_url": "https://github.com/rundown1937-pixel/StreamTv/releases/tag/Tv",
              "assets": []
            }
            """.trimIndent(),
        )
        assertNull(parseLatestRelease(json))
    }
}
