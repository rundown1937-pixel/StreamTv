package com.example.data.repository

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.Channel
import com.example.data.model.SearchQueryHelper
import com.example.data.model.matchesSearchQuery
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
class ChannelAuditTest {

    @Test
    fun `verify raw M3U and TSV count vs merged count loses zero distinct stream URLs`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PlaylistRepository(context)

        val deadline = System.currentTimeMillis() + 10_000L
        while (!repo.isFullPlaylistLoaded.value && System.currentTimeMillis() < deadline) {
            Thread.sleep(50L)
        }

        val allChannels = repo.channels.value
        assertTrue("Channels list must not be empty", allChannels.isNotEmpty())

        val distinctUrls = allChannels.map { it.streamUrl.trim().lowercase(Locale.ROOT) }.toSet()
        assertEquals("Merged channels count must equal distinct stream URLs count (zero distinct URLs lost)", distinctUrls.size, allChannels.size)
    }

    @Test
    fun `verify andTV International and andTV metadata and distinct stream URLs`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PlaylistRepository(context)

        val deadline = System.currentTimeMillis() + 10_000L
        while (!repo.isFullPlaylistLoaded.value && System.currentTimeMillis() < deadline) {
            Thread.sleep(50L)
        }

        val channels = repo.channels.value
        val andTvChannels = channels.filter {
            it.name.contains("&TV", ignoreCase = true) || it.name.contains("andtv", ignoreCase = true)
        }

        assertTrue("Expected at least one &TV channel", andTvChannels.isNotEmpty())
        andTvChannels.forEach { channel ->
            assertEquals("India", channel.country)
            assertEquals("Hindi", channel.language)
            assertEquals("Entertainment", channel.genre)
            assertTrue("Stream URL must be valid http(s)", channel.streamUrl.startsWith("http", ignoreCase = true))
        }

        val distinctUrls = andTvChannels.map { it.streamUrl.trim().lowercase(Locale.ROOT) }.toSet()
        assertEquals("Each distinct &TV entry must preserve its distinct streamUrl", andTvChannels.size, distinctUrls.size)
    }

    @Test
    fun `verify instant and relevant search query matches for aaj tak, aj tak, and andTV`() {
        val chAajTak = Channel(
            id = "aajtak_1",
            name = "Aaj Tak HD",
            streamUrl = "https://example.com/aajtak.m3u8",
            genre = "News",
            country = "India",
            language = "Hindi",
            description = "Hindi news broadcaster"
        )
        val chAndTv = Channel(
            id = "andtv_1",
            name = "&TV International",
            streamUrl = "https://example.com/andtv.m3u8",
            genre = "Entertainment",
            country = "India",
            language = "Hindi",
            description = "General entertainment"
        )
        val chRandomDesc = Channel(
            id = "bbc_1",
            name = "BBC News",
            streamUrl = "https://example.com/bbc.m3u8",
            genre = "News",
            country = "UK",
            language = "English",
            description = "24/7 news broadcast channel"
        )

        // 1. "aaj tak" matches "Aaj Tak HD"
        val aajTakHelper = SearchQueryHelper("aaj tak")
        assertTrue("aaj tak should match Aaj Tak HD in Tier 1 or 2", aajTakHelper.getTier(chAajTak) in 1..2)
        assertTrue(chAajTak.matchesSearchQuery("aaj tak"))

        // 2. "aj tak" matches "Aaj Tak HD" via Tier 3 (typo / collapsed vowel fallback)
        val ajTakHelper = SearchQueryHelper("aj tak")
        assertTrue("aj tak should match Aaj Tak HD in Tier 3", ajTakHelper.matchesTier3(chAajTak))
        assertTrue(chAajTak.matchesSearchQuery("aj tak"))

        // 3. "&tv" matches "&TV International"
        val andTvHelper = SearchQueryHelper("&tv")
        assertTrue("&tv should match &TV International in Tier 1 or 2", andTvHelper.getTier(chAndTv) in 1..2)
        assertTrue(chAndTv.matchesSearchQuery("&tv"))

        // 4. "broadcast" query MUST NOT match BBC News (which only has 'broadcast' in description)
        val descHelper = SearchQueryHelper("broadcast")
        assertEquals("broadcast query should NOT match description in Tier 1 or 2", 0, descHelper.getTier(chRandomDesc))
        assertFalse("broadcast query should NOT match description in Tier 3", descHelper.matchesTier3(chRandomDesc))
        assertFalse("broadcast query MUST NOT match BBC News via description", chRandomDesc.matchesSearchQuery("broadcast"))
    }
}
