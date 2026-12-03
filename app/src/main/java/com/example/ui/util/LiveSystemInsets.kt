package com.example.ui.util

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.systemBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.core.view.WindowInsetsCompat

/**
 * Authoritative pixel insets read directly from Android's WindowInsetsCompat on the Activity
 * window. Prevents stale orientation insets when Compose's internal InsetsListener pauses
 * updates during rotation or system-bar visibility transitions.
 */
@Immutable
data class LiveSystemInsets(
    val statusLeft: Int = 0,
    val statusTop: Int = 0,
    val statusRight: Int = 0,
    val statusBottom: Int = 0,
    val navLeft: Int = 0,
    val navTop: Int = 0,
    val navRight: Int = 0,
    val navBottom: Int = 0,
    val cutoutLeft: Int = 0,
    val cutoutTop: Int = 0,
    val cutoutRight: Int = 0,
    val cutoutBottom: Int = 0,
) {
    fun toSystemBarsAndCutoutWindowInsets(): WindowInsets = WindowInsets(
        left = maxOf(statusLeft, navLeft, cutoutLeft),
        top = maxOf(statusTop, navTop, cutoutTop),
        right = maxOf(statusRight, navRight, cutoutRight),
        bottom = maxOf(statusBottom, navBottom, cutoutBottom),
    )

    fun toPortraitTopWindowInsets(): WindowInsets = WindowInsets(
        left = 0,
        top = maxOf(statusTop, cutoutTop),
        right = 0,
        bottom = 0,
    )

    fun toPortraitBottomWindowInsets(): WindowInsets = WindowInsets(
        left = 0,
        top = 0,
        right = 0,
        bottom = maxOf(navBottom, cutoutBottom),
    )

    fun toDisplayCutoutWindowInsets(): WindowInsets = WindowInsets(
        left = cutoutLeft,
        top = cutoutTop,
        right = cutoutRight,
        bottom = cutoutBottom,
    )

    companion object {
        fun from(insets: WindowInsetsCompat): LiveSystemInsets {
            val statusVis = insets.getInsets(WindowInsetsCompat.Type.statusBars())
            val statusIgn = insets.getInsetsIgnoringVisibility(WindowInsetsCompat.Type.statusBars())
            val navVis = insets.getInsets(WindowInsetsCompat.Type.navigationBars())
            val navIgn = insets.getInsetsIgnoringVisibility(WindowInsetsCompat.Type.navigationBars())
            val cutout = insets.getInsets(WindowInsetsCompat.Type.displayCutout())
            return LiveSystemInsets(
                statusLeft = maxOf(statusVis.left, statusIgn.left),
                statusTop = maxOf(statusVis.top, statusIgn.top),
                statusRight = maxOf(statusVis.right, statusIgn.right),
                statusBottom = maxOf(statusVis.bottom, statusIgn.bottom),
                navLeft = maxOf(navVis.left, navIgn.left),
                navTop = maxOf(navVis.top, navIgn.top),
                navRight = maxOf(navVis.right, navIgn.right),
                navBottom = maxOf(navVis.bottom, navIgn.bottom),
                cutoutLeft = cutout.left,
                cutoutTop = cutout.top,
                cutoutRight = cutout.right,
                cutoutBottom = cutout.bottom,
            )
        }
    }
}

val LocalLiveSystemInsets = compositionLocalOf<LiveSystemInsets?> { null }

@Composable
fun liveSystemBarsAndCutoutInsets(): WindowInsets {
    val live = LocalLiveSystemInsets.current
    return live?.toSystemBarsAndCutoutWindowInsets()
        ?: WindowInsets.systemBarsIgnoringVisibility.union(WindowInsets.displayCutout)
}

@Composable
fun livePortraitTopInsets(): WindowInsets {
    val live = LocalLiveSystemInsets.current
    return live?.toPortraitTopWindowInsets()
        ?: WindowInsets.statusBarsIgnoringVisibility
            .union(WindowInsets.displayCutout)
            .only(WindowInsetsSides.Top)
}

@Composable
fun livePortraitBottomInsets(): WindowInsets {
    val live = LocalLiveSystemInsets.current
    return live?.toPortraitBottomWindowInsets()
        ?: WindowInsets.navigationBarsIgnoringVisibility.only(WindowInsetsSides.Bottom)
}

@Composable
fun liveDisplayCutoutInsets(): WindowInsets {
    val live = LocalLiveSystemInsets.current
    return live?.toDisplayCutoutWindowInsets() ?: WindowInsets.displayCutout
}
