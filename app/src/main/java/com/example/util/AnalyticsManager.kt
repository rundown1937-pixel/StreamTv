package com.example.util

import android.content.Context
import android.util.Log

/**
 * Local analytics shim.
 *
 * Cloud analytics was removed from this project. The public functions stay in place so
 * existing call sites keep compiling and no feature breaks. They only write a debug log
 * line; nothing leaves the device.
 */
object AnalyticsManager {
    private const val TAG = "AnalyticsManager"

    fun initialize(context: Context) {
        Log.d(TAG, "Analytics disabled, no tracking SDK: ${context.packageName}")
    }

    fun logScreenView(screenName: String) {
        Log.d(TAG, "screen_view: $screenName")
    }

    fun logChannelPlay(channelId: String, channelName: String, genre: String, country: String) {
        Log.d(TAG, "play_channel: $channelId ($channelName, $genre, $country)")
    }

    fun logSearch(query: String) {
        if (query.isBlank()) return
        Log.d(TAG, "search")
    }

    fun logFavoriteToggle(channelId: String) {
        Log.d(TAG, "toggle_favorite: $channelId")
    }
}
