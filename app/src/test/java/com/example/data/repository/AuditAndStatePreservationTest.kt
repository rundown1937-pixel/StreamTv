package com.example.data.repository

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.Channel
import com.example.data.model.ChannelGenre
import com.example.data.model.matchesSearchQuery
import com.example.ui.viewmodel.TVViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AuditAndStatePreservationTest {

    @Test
    fun `verify zero 2-letter country codes via single normalizeCountry function`() {
        assertEquals("India", normalizeCountry("IN"))
        assertEquals("India", normalizeCountry("IND"))
        assertEquals("India", normalizeCountry("in"))
        assertEquals("USA", normalizeCountry("US"))
        assertEquals("USA", normalizeCountry("USA"))
        assertEquals("USA", normalizeCountry("us"))
        assertEquals("UK", normalizeCountry("GB"))
        assertEquals("UK", normalizeCountry("UK"))
        assertEquals("UK", normalizeCountry("gb"))
        assertEquals("UAE", normalizeCountry("AE"))
        assertEquals("UAE", normalizeCountry("ARE"))
        assertEquals("UAE", normalizeCountry("ae"))
        assertEquals("France", normalizeCountry("FR"))
        assertEquals("Germany", normalizeCountry("DE"))
        assertEquals("Spain", normalizeCountry("ES"))
        assertEquals("Italy", normalizeCountry("IT"))

        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PlaylistRepository(context)
        val curated = repo.getCuratedChannels()

        val forbiddenTwoLetterCodes = setOf("IN", "US", "GB", "AE", "FR", "DE", "ES", "IT", "CA", "AU")
        val invalidCuratedCountries = curated.filter { it.country in forbiddenTwoLetterCodes }
        assertTrue("Curated channels must have zero 2-letter country codes, found: ${invalidCuratedCountries.map { it.country }}", invalidCuratedCountries.isEmpty())
    }

    @Test
    fun `verify html entity decoding and single deduplicated andTV channel`() {
        assertEquals("&TV", decodeHtmlEntities("&amp;TV"))
        assertEquals("Today's News", decodeHtmlEntities("Today&#39;s News"))
        assertEquals("\"Quotes\"", decodeHtmlEntities("&quot;Quotes&quot;"))

        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PlaylistRepository(context)

        val deadline = System.currentTimeMillis() + 5_000L
        while (!repo.isFullPlaylistLoaded.value && System.currentTimeMillis() < deadline) {
            Thread.sleep(25L)
        }

        val andTvList = repo.channels.value.filter { it.name.equals("&TV", ignoreCase = true) || it.name.equals("&amp;TV", ignoreCase = true) || it.id.contains("andtv") }
        assertTrue("Expected at least one &TV channel in loaded channels", andTvList.isNotEmpty())
        assertEquals("Expected exactly 1 deduplicated &TV channel", 1, andTvList.size)

        val andTv = andTvList.first()
        assertEquals("&TV", andTv.name)
        assertEquals("India", andTv.country)
        assertEquals("Entertainment", andTv.genre)
        assertEquals("Hindi", andTv.language)
        assertFalse("Channel name must not contain HTML entity &amp;", andTv.name.contains("&amp;"))
    }

    @Test
    fun `verify typo-tolerant fuzzy search handles aj tak, colers, guajrati, ashmita, and discovry`() {
        val chAajTak = Channel(id = "1", name = "Aaj Tak News", streamUrl = "http://example.com/1", genre = "News", country = "India", language = "Hindi")
        val chColors = Channel(id = "2", name = "Colors HD", streamUrl = "http://example.com/2", genre = "Entertainment", country = "India", language = "Hindi")
        val chGujarati = Channel(id = "3", name = "TV9 Gujarati", streamUrl = "http://example.com/3", genre = "News", country = "India", language = "Gujarati")
        val chAsmita = Channel(id = "4", name = "ABP Asmita", streamUrl = "http://example.com/4", genre = "News", country = "India", language = "Gujarati")
        val chDiscovery = Channel(id = "5", name = "Discovery Channel HD", streamUrl = "http://example.com/5", genre = "Documentary", country = "USA", language = "English")

        // (a) "aj tak" -> "Aaj Tak News"
        assertTrue("Expected 'aj tak' to match 'Aaj Tak News'", chAajTak.matchesSearchQuery("aj tak"))

        // (b) "colers" -> "Colors HD" (Levenshtein 1 typo)
        assertTrue("Expected 'colers' to match 'Colors HD'", chColors.matchesSearchQuery("colers"))

        // (c) "guajrati" -> "TV9 Gujarati" (Levenshtein 2 typos)
        assertTrue("Expected 'guajrati' to match 'TV9 Gujarati'", chGujarati.matchesSearchQuery("guajrati"))

        // (d) "ashmita" -> "ABP Asmita" (Levenshtein / Phonetic skeleton match)
        assertTrue("Expected 'ashmita' to match 'ABP Asmita'", chAsmita.matchesSearchQuery("ashmita"))

        // (e) "discovry" -> "Discovery Channel HD" (Levenshtein 1 typo)
        assertTrue("Expected 'discovry' to match 'Discovery Channel HD'", chDiscovery.matchesSearchQuery("discovry"))
    }

    @Test
    fun `verify back-navigation from player preserves active filters, search query, and scroll position`() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val vm = TVViewModel(app)

        // Set active filters, search query, and scroll positions
        vm.setSearchQuery("Colors")
        vm.selectGenre(ChannelGenre.ENTERTAINMENT.displayName)
        vm.selectCountry("IN")
        vm.selectLanguage("Hindi")
        vm.saveHomeScrollState(index = 12, offset = 450)
        vm.saveSearchScrollState(index = 5, offset = 120)

        // Verify initial active state
        assertEquals("Colors", vm.searchQuery.value)
        assertEquals(ChannelGenre.ENTERTAINMENT.displayName, vm.selectedGenre.value)
        assertEquals("India", vm.selectedCountryFilter.value)
        assertEquals("Hindi", vm.selectedLanguage.value)
        assertEquals(12, vm.homeScrollIndex.value)
        assertEquals(450, vm.homeScrollOffset.value)
        assertEquals(5, vm.searchScrollIndex.value)

        // Play channel and enter full screen
        val channel = vm.allChannels.value.first()
        vm.playChannel(channel, directLandscape = true)

        assertTrue(vm.isPlaying.value)
        assertTrue(vm.isFullscreen.value)
        assertEquals(channel.id, vm.currentChannel.value?.id)

        // Press Back from player (set fullscreen false)
        vm.setFullscreen(false)

        assertFalse(vm.isFullscreen.value)

        // Assert state PRESERVED without reset
        assertEquals("Colors", vm.searchQuery.value)
        assertEquals(ChannelGenre.ENTERTAINMENT.displayName, vm.selectedGenre.value)
        assertEquals("India", vm.selectedCountryFilter.value)
        assertEquals("Hindi", vm.selectedLanguage.value)
        assertEquals(12, vm.homeScrollIndex.value)
        assertEquals(450, vm.homeScrollOffset.value)
        assertEquals(5, vm.searchScrollIndex.value)
    }
}
