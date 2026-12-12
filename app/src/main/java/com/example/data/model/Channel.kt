package com.example.data.model

import androidx.compose.runtime.Immutable
import java.util.Locale
import kotlin.math.abs
import kotlin.math.min

@Immutable
data class Channel(
    val id: String,
    val name: String,
    val streamUrl: String,
    val logoUrl: String? = null,
    val genre: String = "General",
    val country: String = "International",
    val language: String = "Multi-Language",
    val isLocked: Boolean = false,
    val isFavorite: Boolean = false,
    val resolution: String = "1080p",
    val isAdultOrRestricted: Boolean = false,
    val description: String = "",
    val httpUserAgent: String? = null,
    val httpReferrer: String? = null,
    val isActive: Boolean = false,
    val isVerified: Boolean = false,
)

enum class ChannelGenre(val displayName: String) {
    ALL("All"),
    FAVORITES("Favorites"),
    NEWS("News"),
    SPORTS("Sports"),
    MOVIES("Movies"),
    SERIES("Series & Drama"),
    ENTERTAINMENT("Entertainment"),
    MUSIC("Music & Radio"),
    KIDS("Kids & Animation"),
    DOCUMENTARY("Documentary"),
    LIFESTYLE("Lifestyle"),
    FOOD("Cooking & Food"),
    TRAVEL("Travel & Outdoors"),
    COMEDY("Comedy"),
    SCIENCE("Science & Tech"),
    EDUCATION("Education & Culture"),
    BUSINESS("Business & Finance"),
    GAMING("Gaming & Esports"),
    RELIGIOUS("Religious & Spiritual"),
    REGIONAL("Regional & Local"),
    CLASSIC("Classic & Retro"),
    GENERAL("General"),
}

fun Channel.isOfflineMetadata(): Boolean {
    val n = name.lowercase(Locale.ROOT)
    val u = streamUrl.trim()
    val d = description.lowercase(Locale.ROOT)
    return n.contains("[not 24/7]") || n.contains("(not 24/7)") ||
           n.contains("not 24/7") ||
           n.contains("[offline]") || n.contains("(offline)") ||
           n.contains("[inactive]") || n.contains("(inactive)") ||
           n.contains("[geo-blocked]") || n.contains("(geo-blocked)") ||
           n.contains("geo-blocked") ||
           n.contains("[down]") || n.contains("(down)") ||
           n.contains("[dead]") || n.contains("(dead)") ||
           n.contains("[closed]") || n.contains("(closed)") ||
           n.contains("[blocked]") || n.contains("(blocked)") ||
           n.contains("[unavailable]") || n.contains("(unavailable)") ||
           n.contains("[temp off]") || n.contains("(temp off)") ||
           n.contains("[test]") || n.contains("(test)") ||
           d.contains("offline") ||
           u.isBlank() || !u.startsWith("http", ignoreCase = true) ||
           u.contains("dummy", ignoreCase = true) || u.contains("example.com", ignoreCase = true) ||
           u.contains("localhost", ignoreCase = true) || u.contains("127.0.0.1")
}

/**
 * Phonetic skeleton generator:
 * 1) Replaces symbol aliases ('&' -> "and", '+' -> "plus").
 * 2) Collapses consecutive duplicate letters (e.g. "aa" -> 'a', "ss" -> 's').
 * 3) Strips inner vowels while preserving initial letter of words.
 * Handles cases like "aj tak" -> "Aaj Tak", "ashmita" -> "Asmita".
 */
fun toPhoneticSkeleton(input: String): String {
    if (input.isBlank()) return ""
    val clean = input.lowercase(Locale.ROOT)
        .replace("&", "and")
        .replace("+", "plus")
        .replace(Regex("[^a-z0-9\\s]"), "")
    val words = clean.split(Regex("\\s+")).filter { it.isNotBlank() }
    return words.joinToString(" ") { word ->
        val collapsed = StringBuilder()
        var lastChar = ' '
        for (ch in word) {
            if (ch != lastChar) {
                collapsed.append(ch)
                lastChar = ch
            }
        }
        val sWord = collapsed.toString()
        if (sWord.length <= 1) {
            sWord
        } else {
            val first = sWord[0]
            val rest = sWord.substring(1).replace(Regex("[aeiou]"), "")
            "$first$rest"
        }
    }
}

/**
 * Fast bounded Levenshtein edit distance computation with early row termination.
 * Returns a value > maxDistance as soon as minimum possible edits exceeds threshold.
 */
fun levenshteinDistanceBounded(s1: String, s2: String, maxDistance: Int): Int {
    if (s1 == s2) return 0
    val len1 = s1.length
    val len2 = s2.length
    if (abs(len1 - len2) > maxDistance) return maxDistance + 1
    if (len1 == 0) return len2
    if (len2 == 0) return len1

    var prevRow = IntArray(len2 + 1) { it }
    var currRow = IntArray(len2 + 1)

    for (i in 1..len1) {
        currRow[0] = i
        var minInRow = currRow[0]
        val ch1 = s1[i - 1]
        for (j in 1..len2) {
            val cost = if (ch1 == s2[j - 1]) 0 else 1
            val val1 = prevRow[j] + 1
            val val2 = currRow[j - 1] + 1
            val val3 = prevRow[j - 1] + cost
            val currentVal = min(min(val1, val2), val3)
            currRow[j] = currentVal
            if (currentVal < minInRow) {
                minInRow = currentVal
            }
        }
        if (minInRow > maxDistance) return maxDistance + 1
        val temp = prevRow
        prevRow = currRow
        currRow = temp
    }
    return prevRow[len2]
}

/**
 * High-performance search query evaluator for instant 3-tier search.
 * Never matches description or id.
 */
class SearchQueryHelper(query: String) {
    val rawQuery: String = query.trim()
    val normalizedQuery: String = rawQuery.lowercase(Locale.ROOT)
    val expandedQuery: String = normalizedQuery.replace("&", "and").replace("+", "plus")
    val queryCompact: String = expandedQuery.replace(Regex("[^a-z0-9]"), "")
    val querySkeleton: String by lazy { toPhoneticSkeleton(normalizedQuery) }
    val querySkeletonCompact: String by lazy { querySkeleton.replace(" ", "") }
    val queryLen: Int = normalizedQuery.length
    val isBlank: Boolean = rawQuery.isEmpty()

    /**
     * Tier 1 (Rank 1): normalizedName.startsWith(normalizedQuery)
     * Tier 2 (Rank 2): normalizedName.contains(normalizedQuery) (or compact alphanumeric match e.g. "9xm" -> "9xm", "andtv" -> "&TV")
     *                  OR (if query >= 3 chars) exact/contains match on genre, country, or language.
     * Returns 1, 2, or 0 (if not Tier 1 or Tier 2).
     */
    fun getTier(channel: Channel): Int {
        if (isBlank) return 1

        val rawName = channel.name.lowercase(Locale.ROOT).trim()
        val expandedName = rawName.replace("&", "and").replace("+", "plus")
        val compactName = expandedName.replace(Regex("[^a-z0-9]"), "")

        // Tier 1: startsWith on name
        if (rawName.startsWith(normalizedQuery) ||
            expandedName.startsWith(normalizedQuery) ||
            (queryCompact.isNotEmpty() && compactName.startsWith(queryCompact))
        ) {
            return 1
        }

        // Tier 2: contains on name
        val nameContains = rawName.contains(normalizedQuery) ||
                expandedName.contains(normalizedQuery) ||
                (queryCompact.isNotEmpty() && compactName.contains(queryCompact))

        if (nameContains) {
            return 2
        }

        // Tier 2: genre, country, or language match ONLY if query >= 3 chars
        if (queryLen >= 3) {
            val genreLower = channel.genre.lowercase(Locale.ROOT)
            val countryLower = channel.country.lowercase(Locale.ROOT)
            val langLower = channel.language.lowercase(Locale.ROOT)
            if (genreLower.contains(normalizedQuery) ||
                countryLower.contains(normalizedQuery) ||
                langLower.contains(normalizedQuery)
            ) {
                return 2
            }
        }

        return 0
    }

    /**
     * Tier 3 (Rank 3 - Typo Fallback ONLY if Tier 1 + Tier 2 < 10 results):
     * Collapsed-vowel/double-letter check ("aj tak" -> "Aaj Tak") or 1-char typo check ONLY on name.
     */
    fun matchesTier3(channel: Channel): Boolean {
        if (isBlank) return true

        val rawName = channel.name.lowercase(Locale.ROOT).trim()
        val expandedName = rawName.replace("&", "and").replace("+", "plus")

        // Collapsed-vowel / double-letter / phonetic skeleton check on name
        val nameSkeleton = toPhoneticSkeleton(expandedName)
        if (querySkeleton.isNotEmpty() && nameSkeleton.contains(querySkeleton)) {
            return true
        }

        val nameSkeletonCompact = nameSkeleton.replace(" ", "")
        if (querySkeletonCompact.isNotEmpty() && nameSkeletonCompact.contains(querySkeletonCompact)) {
            return true
        }

        // 1-char typo check ONLY on name words (never on description/country)
        val nameWords = expandedName.split(Regex("[^a-z0-9]+")).filter { it.isNotBlank() }
        val queryWords = expandedQuery.split(Regex("[^a-z0-9]+")).filter { it.isNotBlank() }

        if (queryWords.isNotEmpty()) {
            val allWordsMatch = queryWords.all { qWord ->
                if (qWord.isEmpty()) return@all true
                val qLen = qWord.length
                val maxDist = when {
                    qLen in 4..6 -> 1
                    qLen >= 7 -> 2
                    else -> 0
                }
                nameWords.any { nWord ->
                    if (nWord.contains(qWord)) return@any true
                    if (maxDist > 0 && abs(nWord.length - qLen) <= maxDist) {
                        levenshteinDistanceBounded(qWord, nWord, maxDist) <= maxDist
                    } else false
                }
            }
            if (allWordsMatch) return true
        }

        return false
    }
}

/**
 * Checks if channel matches search query using SearchQueryHelper.
 * Checks Tier 1, Tier 2, and Tier 3.
 */
fun Channel.matchesSearchQuery(query: String): Boolean {
    val helper = SearchQueryHelper(query)
    if (helper.isBlank) return true
    val tier = helper.getTier(this)
    if (tier in 1..2) return true
    return helper.matchesTier3(this)
}
