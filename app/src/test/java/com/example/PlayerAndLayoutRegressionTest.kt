package com.example

import android.Manifest
import android.app.Application
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.test.core.app.ApplicationProvider
import com.example.ui.components.VideoPlayerView
import com.example.ui.screens.MainNavigationScreen
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.AspectRatioMode
import com.example.ui.viewmodel.PlaybackQuality
import com.example.ui.viewmodel.TVViewModel
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PlayerAndLayoutRegressionTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `video player zoom and resolution controls continue working across channel switches`() {
        val channels = listOf(
            "https://example.com/channel1.m3u8" to "Channel One",
            "https://example.com/channel2.m3u8" to "Channel Two",
            "https://example.com/channel3.m3u8" to "Channel Three",
        )
        var currentIndex by mutableIntStateOf(0)
        var quality by mutableStateOf(PlaybackQuality.AUTO)
        var aspectRatio by mutableStateOf(AspectRatioMode.FIT)

        composeRule.setContent {
            val currentChannel = channels[currentIndex]
            MyApplicationTheme {
                VideoPlayerView(
                    streamUrl = currentChannel.first,
                    title = currentChannel.second,
                    subtitle = "News • 1080p",
                    isPlaying = false,
                    isFullscreen = true,
                    aspectRatioMode = aspectRatio,
                    playbackQuality = quality,
                    subtitlesEnabled = false,
                    isCasting = false,
                    castDeviceName = null,
                    isFavorite = false,
                    onTogglePlayPause = {},
                    onToggleFullscreen = {},
                    onCycleAspectRatio = {},
                    onCycleQuality = {},
                    onSelectAspectRatio = { aspectRatio = it },
                    onSelectQuality = { quality = it },
                    onToggleSubtitles = {},
                    onOpenCast = {},
                    onNextChannel = { currentIndex = (currentIndex + 1) % channels.size },
                    onPreviousChannel = { currentIndex = (currentIndex - 1 + channels.size) % channels.size },
                )
            }
        }

        // Verify Channel 1 is displayed, then switch to Channel 2
        composeRule.onNodeWithText("Channel One").assertIsDisplayed()
        composeRule.onNodeWithTag("player_next_channel_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Channel Two").assertIsDisplayed()

        // Verify Resolution/Quality dialog opens and works on Channel 2
        composeRule.onNodeWithTag("player_quality_pill").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Stream Quality & Resolution").assertIsDisplayed()
        composeRule.onNodeWithText("Auto (Adaptive Resolution)").assertIsDisplayed()
        composeRule.onNodeWithText("Close").performClick()
        composeRule.waitForIdle()

        // Verify Zoom dialog controls work on Channel 2 (not frozen by orphaned state!)
        composeRule.onNodeWithTag("player_zoom_pill").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Video Zoom").assertIsDisplayed()
        composeRule.onNodeWithText("2.0x").performClick()
        composeRule.onNodeWithText("Done").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("player_zoom_pill").assertTextContains("2.0x")
        composeRule.onNodeWithTag("player_zoom_reset_chip").assertIsDisplayed()

        // Switch to Channel 3: the video zoom must cleanly reset to 1.0x and work again on Channel 3
        composeRule.onNodeWithTag("player_next_channel_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Channel Three").assertIsDisplayed()
        composeRule.onNodeWithTag("player_zoom_pill").assertTextContains("Zoom")

        composeRule.onNodeWithTag("player_zoom_pill").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("1.5x").performClick()
        composeRule.onNodeWithText("Done").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("player_zoom_pill").assertTextContains("1.5x")

        // Reset zoom and verify direct two-finger pinch-to-zoom works on Channel 3 after switching!
        composeRule.onNodeWithTag("player_zoom_reset_chip").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("player_zoom_pill").assertTextContains("Zoom")

        composeRule.onNodeWithTag("video_player_container").performTouchInput {
            pinch(
                start0 = Offset(width * 0.45f, height * 0.5f),
                end0 = Offset(width * 0.2f, height * 0.5f),
                start1 = Offset(width * 0.55f, height * 0.5f),
                end1 = Offset(width * 0.8f, height * 0.5f),
            )
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("player_zoom_reset_chip").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w393dp-h851dp-port")
    fun `portrait layout renders bottom navigation and switches tabs without errors`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = TVViewModel(app)
        viewModel.completeAppLaunch()

        composeRule.setContent {
            MyApplicationTheme {
                MainNavigationScreen(viewModel = viewModel)
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bottom_nav_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("app_bar_title").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_favorites").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("favorites_screen_root").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("app_theme_selector_card").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w851dp-h393dp-land")
    fun `landscape layout renders navigation rail and switches tabs without errors`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = TVViewModel(app)
        viewModel.completeAppLaunch()

        composeRule.setContent {
            MyApplicationTheme {
                MainNavigationScreen(viewModel = viewModel)
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tablet_nav_rail").assertIsDisplayed()
        composeRule.onNodeWithTag("app_bar_title").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_favorites").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("favorites_screen_root").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("app_theme_selector_card").assertIsDisplayed()
    }

    @Test
    fun `main activity requests runtime permissions upfront on launch`() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        val shadowActivity = Shadows.shadowOf(activity)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val requested = shadowActivity.lastRequestedPermission
            assertTrue(
                "Expected POST_NOTIFICATIONS to be requested upfront at launch",
                requested?.requestedPermissions?.contains(Manifest.permission.POST_NOTIFICATIONS) == true,
            )
        }
        controller.pause().stop().destroy()
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp-port")
    fun `portrait bottom nav bar clears 3 button navigation inset after landscape rotation`() {
        val insetsState = mutableStateOf(
            com.example.ui.util.LiveSystemInsets(statusTop = 60, navRight = 103, navBottom = 0),
        )
        val viewModel = TVViewModel(ApplicationProvider.getApplicationContext())

        composeRule.setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                com.example.ui.util.LocalLiveSystemInsets provides insetsState.value,
            ) {
                MyApplicationTheme(themeMode = AppThemeMode.DARK) {
                    MainNavigationScreen(viewModel = viewModel)
                }
            }
        }
        composeRule.waitForIdle()
        val beforeNavBar = composeRule.onNodeWithTag("bottom_nav_bar").fetchSemanticsNode().boundsInRoot
        val beforeLiveTab = composeRule.onNodeWithTag("nav_home").fetchSemanticsNode().boundsInRoot

        // Simulate receiving updated Portrait 3-button nav insets (bottom = 103px, right = 0px)
        composeRule.runOnIdle {
            insetsState.value = com.example.ui.util.LiveSystemInsets(
                statusTop = 117,
                navBottom = 103,
                navRight = 0,
            )
        }
        composeRule.waitForIdle()

        val navBarBounds = composeRule.onNodeWithTag("bottom_nav_bar").fetchSemanticsNode().boundsInRoot
        val liveTabBounds = composeRule.onNodeWithTag("nav_home").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Expected bottom_nav_bar height (${navBarBounds.height}) to grow by ~103px from ${beforeNavBar.height} (tab bottom moved ${beforeLiveTab.bottom} -> ${liveTabBounds.bottom})",
            (navBarBounds.height - beforeNavBar.height) >= 95f && (navBarBounds.bottom - liveTabBounds.bottom) >= 95f,
        )
    }
}
