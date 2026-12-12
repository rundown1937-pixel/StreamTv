package com.example.data.repository

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.core.content.edit
import com.example.data.model.Channel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import com.example.util.Ipv4FirstDns
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPInputStream

data class PlaylistPreset(
    val name: String,
    val url: String,
    val description: String,
)

/**
 * Decodes HTML entities commonly found in M3U / TSV channel titles.
 * E.g., &amp;TV -> &TV, &#39; -> ', &quot; -> "
 */
fun decodeHtmlEntities(input: String): String {
    if (input.isBlank() || !input.contains('&')) return input
    return input
        .replace("&amp;", "&")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .replace("&quot;", "\"")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
}

/**
 * Single Country Normalization Function:
 * Route EVERY channel's final country string through one unified normalizeCountry() mapper that converts ALL
 * 2-letter/3-letter ISO codes and aliases into a single canonical full name.
 * Ensures "IN", "US", "GB", "AE", etc. NEVER appear as separate country filters.
 */
fun normalizeCountry(input: String): String {
    val clean = decodeHtmlEntities(input.trim())
    if (clean.isBlank()) return "International"
    val upper = clean.uppercase(Locale.ROOT)

    return when (upper) {
        "IN", "IND", "INDIA" -> "India"
        "US", "USA", "UNITED STATES", "UNITED STATES OF AMERICA" -> "USA"
        "GB", "UK", "UNITED KINGDOM", "GREAT BRITAIN" -> "UK"
        "AE", "ARE", "UAE", "UNITED ARAB EMIRATES" -> "UAE"
        "CA", "CAN", "CANADA" -> "Canada"
        "AU", "AUS", "AUSTRALIA" -> "Australia"
        "DE", "DEU", "GERMANY", "DEUTSCHLAND" -> "Germany"
        "FR", "FRA", "FRANCE" -> "France"
        "ES", "ESP", "SPAIN", "ESPAÑA", "ESPANA" -> "Spain"
        "IT", "ITA", "ITALY", "ITALIA" -> "Italy"
        "BR", "BRA", "BRAZIL", "BRASIL" -> "Brazil"
        "MX", "MEX", "MEXICO", "MÉXICO" -> "Mexico"
        "AR", "ARG", "ARGENTINA" -> "Argentina"
        "CL", "CHL", "CHILE" -> "Chile"
        "CO", "COL", "COLOMBIA" -> "Colombia"
        "PE", "PER", "PERU", "PERÚ" -> "Peru"
        "JP", "JPN", "JAPAN" -> "Japan"
        "KR", "KOR", "SOUTH KOREA", "KOREA" -> "South Korea"
        "CN", "CHN", "CHINA" -> "China"
        "TR", "TUR", "TURKEY", "TÜRKIYE", "TURKIYE" -> "Turkey"
        "RU", "RUS", "RUSSIA" -> "Russia"
        "UA", "UKR", "UKRAINE" -> "Ukraine"
        "SA", "SAU", "SAUDI ARABIA", "SAUDI" -> "Saudi Arabia"
        "QA", "QAT", "QATAR" -> "Qatar"
        "EG", "EGY", "EGYPT" -> "Egypt"
        "PK", "PAK", "PAKISTAN" -> "Pakistan"
        "BD", "BGD", "BANGLADESH" -> "Bangladesh"
        "ID", "IDN", "INDONESIA" -> "Indonesia"
        "PH", "PHL", "PHILIPPINES" -> "Philippines"
        "NG", "NGA", "NIGERIA" -> "Nigeria"
        "ZA", "ZAF", "SOUTH AFRICA" -> "South Africa"
        "NL", "NLD", "NETHERLANDS", "HOLLAND" -> "Netherlands"
        "CH", "CHE", "SWITZERLAND" -> "Switzerland"
        "AT", "AUT", "AUSTRIA" -> "Austria"
        "BE", "BEL", "BELGIUM" -> "Belgium"
        "SE", "SWE", "SWEDEN" -> "Sweden"
        "NO", "NOR", "NORWAY" -> "Norway"
        "DK", "DNK", "DENMARK" -> "Denmark"
        "FI", "FIN", "FINLAND" -> "Finland"
        "PL", "POL", "POLAND" -> "Poland"
        "GR", "GRC", "GREECE" -> "Greece"
        "PT", "PRT", "PORTUGAL" -> "Portugal"
        "IE", "IRL", "IRELAND" -> "Ireland"
        "NZ", "NZL", "NEW ZEALAND" -> "New Zealand"
        "SG", "SGP", "SINGAPORE" -> "Singapore"
        "MY", "MYS", "MALAYSIA" -> "Malaysia"
        "TH", "THA", "THAILAND" -> "Thailand"
        "VN", "VNM", "VIETNAM" -> "Vietnam"
        "IL", "ISR", "ISRAEL" -> "Israel"
        "MA", "MAR", "MOROCCO" -> "Morocco"
        "GE", "GEO", "GEORGIA" -> "Georgia"
        "IQ", "IRQ", "IRAQ" -> "Iraq"
        "JO", "JOR", "JORDAN" -> "Jordan"
        "LB", "LBN", "LEBANON" -> "Lebanon"
        "KW", "KWT", "KUWAIT" -> "Kuwait"
        "OM", "OMN", "OMAN" -> "Oman"
        "SY", "SYR", "SYRIA" -> "Syria"
        "YE", "YEM", "YEMEN" -> "Yemen"
        "LY", "LBY", "LIBYA" -> "Libya"
        "TN", "TUN", "TUNISIA" -> "Tunisia"
        "SD", "SDN", "SUDAN" -> "Sudan"
        "BA", "BIH", "BOSNIA" -> "Bosnia"
        "HR", "HRV", "CROATIA" -> "Croatia"
        "RS", "SRB", "SERBIA" -> "Serbia"
        "SI", "SVN", "SLOVENIA" -> "Slovenia"
        "MK", "MKD", "MACEDONIA" -> "Macedonia"
        "BG", "BGR", "BULGARIA" -> "Bulgaria"
        "RO", "ROU", "ROMANIA" -> "Romania"
        "CZ", "CZE", "CZECH REPUBLIC", "CZECHIA" -> "Czech Republic"
        "SK", "SVK", "SLOVAKIA" -> "Slovakia"
        "HU", "HUN", "HUNGARY" -> "Hungary"
        "EE", "EST", "ESTONIA" -> "Estonia"
        "LV", "LVA", "LATVIA" -> "Latvia"
        "LT", "LTU", "LITHUANIA" -> "Lithuania"
        "BY", "BLR", "BELARUS" -> "Belarus"
        "MD", "MDA", "MOLDOVA" -> "Moldova"
        "AM", "ARM", "ARMENIA" -> "Armenia"
        "AZ", "AZE", "AZERBAIJAN" -> "Azerbaijan"
        "KZ", "KAZ", "KAZAKHSTAN" -> "Kazakhstan"
        "UZ", "UZB", "UZBEKISTAN" -> "Uzbekistan"
        "TM", "TKM", "TURKMENISTAN" -> "Turkmenistan"
        "KG", "KGZ", "KYRGYZSTAN" -> "Kyrgyzstan"
        "TJ", "TJK", "TAJIKISTAN" -> "Tajikistan"
        "MN", "MNG", "MONGOLIA" -> "Mongolia"
        "NP", "NPL", "NEPAL" -> "Nepal"
        "LK", "LKA", "SRI LANKA" -> "Sri Lanka"
        "KH", "KHM", "CAMBODIA" -> "Cambodia"
        "LA", "LAO", "LAOS" -> "Laos"
        "MM", "MMR", "MYANMAR" -> "Myanmar"
        "IR", "IRN", "IRAN" -> "Iran"
        "ET", "ETH", "ETHIOPIA" -> "Ethiopia"
        "KE", "KEN", "KENYA" -> "Kenya"
        "TZ", "TZA", "TANZANIA" -> "Tanzania"
        "UG", "UGA", "UGANDA" -> "Uganda"
        "GH", "GHA", "GHANA" -> "Ghana"
        "SN", "SEN", "SENEGAL" -> "Senegal"
        "AF", "AFG", "AFGHANISTAN" -> "Afghanistan"
        "AL", "ALB", "ALBANIA" -> "Albania"
        "DZ", "DZA", "ALGERIA" -> "Algeria"
        "EU", "EUROPE" -> "Europe"
        "GLOBAL", "INT", "INTERNATIONAL", "GENERAL", "UNDEFINED" -> "International"
        else -> {
            if (upper.length in 2..3) {
                val display = Locale.Builder().setRegion(upper).build().getDisplayCountry(Locale.US)
                if (display.isNotBlank() && display != upper) display else clean
            } else clean
        }
    }
}

class PlaylistRepository(private val context: Context) {

    private val repositoryScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val playlistMutex = Mutex()
    private var initialLoadJob: Job? = null

    private val cacheFile: File
        get() = File(context.filesDir, "synced_channels_cache.jsonl")

    private val prefs: SharedPreferences =
        context.getSharedPreferences("stream_pulse_playlist", Context.MODE_PRIVATE)

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .dns(Ipv4FirstDns)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(FOLLOW_REDIRECTS)
        .followSslRedirects(FOLLOW_SSL_REDIRECTS)
        .retryOnConnectionFailure(RETRY_ON_CONNECTION_FAILURE)
        .build()

    companion object {
        private const val FOLLOW_REDIRECTS = true
        private const val FOLLOW_SSL_REDIRECTS = true
        private const val RETRY_ON_CONNECTION_FAILURE = true
        const val DEFAULT_PLAYLIST_URL = "https://iptv-org.github.io/iptv/index.country.m3u"
        private const val PREF_URL = "playlist_url"
        private const val PREF_LAST_SYNC = "last_sync_time"
        private const val PREF_AUTO_UPDATE = "auto_update_enabled"
        private const val PREF_UPDATE_INTERVAL_HOURS = "update_interval_hours"
        private const val PREF_AUTO_UPDATE_DEFAULT_APPLIED = "auto_update_24h_default_applied"
        private const val PREF_CLEARED_LEGACY = "cleared_legacy_recategorized_v10"
        private const val PREF_CLEARED_METADATA_V15 = "cleared_legacy_recategorized_v15"

        val PRESET_PLAYLISTS = listOf(
            PlaylistPreset(
                name = "Worldwide 12,000+ Channels (Official Streams)",
                url = "https://iptv-org.github.io/iptv/index.country.m3u",
                description = "12,800+ Live Channels by Country with Original Broadcaster Names & Links",
            ),
            PlaylistPreset(
                name = "Global Curated 11,300+ Channels",
                url = "https://iptv-org.github.io/iptv/index.m3u",
                description = "11,320+ International Live Streams & News",
            ),
            PlaylistPreset(
                name = "Curated High-Priority HD Broadcasters",
                url = "local://verified_global_streams",
                description = "Curated high-priority HD stream links",
            ),
        )
    }

    private val _playlistUrl = MutableStateFlow(
        prefs.getString(PREF_URL, DEFAULT_PLAYLIST_URL) ?: DEFAULT_PLAYLIST_URL,
    )
    val playlistUrl: StateFlow<String> = _playlistUrl.asStateFlow()

    private val _lastSyncTimestamp = MutableStateFlow(
        prefs.getLong(PREF_LAST_SYNC, 0L),
    )
    val lastSyncTimestamp: StateFlow<Long> = _lastSyncTimestamp.asStateFlow()

    private val _isAutoUpdateEnabled = MutableStateFlow(readAutoUpdatePreference())
    val isAutoUpdateEnabled: StateFlow<Boolean> = _isAutoUpdateEnabled.asStateFlow()

    private val _updateIntervalHours = MutableStateFlow(
        prefs.getInt(PREF_UPDATE_INTERVAL_HOURS, 24),
    )
    val updateIntervalHours: StateFlow<Int> = _updateIntervalHours.asStateFlow()

    private val _channels = MutableStateFlow<List<Channel>>(emptyList())
    val channels: StateFlow<List<Channel>> = _channels.asStateFlow()

    private val _isSyncing = MutableStateFlow(value = false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _syncMessage = MutableStateFlow<String?>(null)
    val syncMessage: StateFlow<String?> = _syncMessage.asStateFlow()

    // Indicates whether the full bundled 12k+ playlist has finished loading
    private val _isFullPlaylistLoaded = MutableStateFlow(value = false)
    val isFullPlaylistLoaded: StateFlow<Boolean> = _isFullPlaylistLoaded.asStateFlow()

    private data class IptvOrgMetadata(
        val country: String?,
        val languages: List<String>,
        val categories: List<String>,
    )

    private val iptvOrgMetadataMap = java.util.concurrent.ConcurrentHashMap<String, IptvOrgMetadata>()

    private fun normalizeChannelNameKey(name: String): String {
        val decoded = decodeHtmlEntities(name)
        return decoded.lowercase(Locale.ROOT)
            .replace("&", "and")
            .replace("+", "plus")
            .replace(Regex("[^a-z0-9]"), "")
    }

    private fun loadOrFetchIptvOrgMetadata(): Map<String, IptvOrgMetadata> {
        if (iptvOrgMetadataMap.isNotEmpty()) return iptvOrgMetadataMap
        val metadataFile = File(context.filesDir, "iptv_org_channels.json")
        if (metadataFile.exists() && metadataFile.length() > 0) {
            val parsed = parseIptvOrgMetadataFile(metadataFile)
            if (parsed.isNotEmpty()) {
                iptvOrgMetadataMap.putAll(parsed)
                return iptvOrgMetadataMap
            }
        }
        val fetched = fetchIptvOrgMetadataNetwork(metadataFile)
        if (fetched.isNotEmpty()) {
            iptvOrgMetadataMap.putAll(fetched)
        }
        return iptvOrgMetadataMap
    }

    private fun parseIptvOrgMetadataFile(file: File): Map<String, IptvOrgMetadata> {
        val map = HashMap<String, IptvOrgMetadata>(35000)
        try {
            val content = file.readText(Charsets.UTF_8)
            val array = org.json.JSONArray(content)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val id = obj.optString("id", "").trim()
                val rawName = obj.optString("name", "").trim()
                val name = decodeHtmlEntities(rawName)
                val country = obj.optString("country", "").takeIf { it.isNotBlank() }
                val langs = mutableListOf<String>()
                val langArray = obj.optJSONArray("languages")
                if (langArray != null) {
                    for (j in 0 until langArray.length()) {
                        val l = langArray.optString(j, "").trim()
                        if (l.isNotEmpty()) langs.add(l)
                    }
                }
                val cats = mutableListOf<String>()
                val catArray = obj.optJSONArray("categories")
                if (catArray != null) {
                    for (j in 0 until catArray.length()) {
                        val c = catArray.optString(j, "").trim()
                        if (c.isNotEmpty()) cats.add(c)
                    }
                }
                val meta = IptvOrgMetadata(country, langs, cats)

                if (id.isNotEmpty()) {
                    val cleanId = if (id.contains('@')) id.substringBefore('@').trim() else id
                    map[cleanId.lowercase(Locale.ROOT)] = meta
                }
                if (name.isNotEmpty()) {
                    val normName = normalizeChannelNameKey(name)
                    if (normName.isNotEmpty()) {
                        map[normName] = meta
                    }
                }
                val altArray = obj.optJSONArray("alt_names")
                if (altArray != null) {
                    for (j in 0 until altArray.length()) {
                        val alt = altArray.optString(j, "").trim()
                        if (alt.isNotEmpty()) {
                            val normAlt = normalizeChannelNameKey(alt)
                            if (normAlt.isNotEmpty()) {
                                map[normAlt] = meta
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.w("PlaylistRepo", "Failed to parse iptv-org metadata file: ${e.message}")
        }
        return map
    }

    private fun findIptvOrgMetadata(tvgId: String, title: String): IptvOrgMetadata? {
        if (iptvOrgMetadataMap.isEmpty()) return null
        if (tvgId.isNotEmpty()) {
            val cleanId = if (tvgId.contains('@')) tvgId.substringBefore('@').trim() else tvgId.trim()
            val meta = iptvOrgMetadataMap[cleanId.lowercase(Locale.ROOT)]
            if (meta != null) return meta
        }
        if (title.isNotEmpty()) {
            val normTitle = normalizeChannelNameKey(title)
            if (normTitle.isNotEmpty()) {
                val meta = iptvOrgMetadataMap[normTitle]
                if (meta != null) return meta
            }
        }
        return null
    }

    private fun fetchIptvOrgMetadataNetwork(targetFile: File): Map<String, IptvOrgMetadata> {
        try {
            val url = "https://iptv-org.github.io/api/channels.json"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 StreamPulseTV/1.0")
                .build()
            val response = okHttpClient.newCall(request).execute()
            if (response.isSuccessful) {
                val bodyString = response.body.string()
                if (bodyString.isNotBlank()) {
                    targetFile.writeText(bodyString, Charsets.UTF_8)
                    return parseIptvOrgMetadataFile(targetFile)
                }
            }
        } catch (e: Exception) {
            Log.w("PlaylistRepo", "Failed to fetch iptv-org channels.json metadata: ${e.message}")
        }
        return emptyMap()
    }

    private fun readAutoUpdatePreference(): Boolean {
        if (!prefs.getBoolean(PREF_AUTO_UPDATE_DEFAULT_APPLIED, false)) {
            prefs.edit {
                putBoolean(PREF_AUTO_UPDATE, true)
                putInt(PREF_UPDATE_INTERVAL_HOURS, 24)
                putBoolean(PREF_AUTO_UPDATE_DEFAULT_APPLIED, true)
            }
            return true
        }
        return prefs.getBoolean(PREF_AUTO_UPDATE, true)
    }

    init {
        purgeOldScraperCacheIfPresent()
        val curatedChannels = getCuratedChannels()
        _channels.value = curatedChannels
        _syncMessage.value = "${curatedChannels.size} channel links loaded"

        initialLoadJob = repositoryScope.launch {
            loadOrFetchIptvOrgMetadata()
            val cached = loadCachedChannels()
            if (cached.size >= 10000) {
                playlistMutex.withLock {
                    _channels.value = cached
                    _syncMessage.value = "${cached.size} channel links loaded"
                    _isFullPlaylistLoaded.value = true
                }
                return@launch
            }

            val allAccumulated = ArrayList<Channel>(14000)
            allAccumulated.addAll(curatedChannels)

            val assetManager = context.assets
            val assetList = assetManager?.list("")?.toSet().orEmpty()
            val tsvFile = when {
                "channels_bundled.tsv.gz" in assetList -> "channels_bundled.tsv.gz"
                "channels_bundled.tsv" in assetList -> "channels_bundled.tsv"
                else -> null
            }
            if (tsvFile != null) {
                try {
                    assetManager.open(tsvFile).use { rawStream ->
                        val inputStream = if (tsvFile.endsWith(".gz")) GZIPInputStream(rawStream) else rawStream
                        BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8), 32 * 1024).use { reader ->
                            parseCompactTsvStream(reader, allAccumulated) { batchCount ->
                                if ((batchCount % 4000) == 0) {
                                    val mergedBatch = mergeChannels(getCuratedChannels(), allAccumulated)
                                    _channels.value = mergedBatch
                                    _syncMessage.value = "${mergedBatch.size} channel links loaded"
                                }
                            }
                        }
                    }
                    playlistMutex.withLock {
                        val mergedFinal = mergeChannels(getCuratedChannels(), allAccumulated)
                        _channels.value = mergedFinal
                        _syncMessage.value = "${mergedFinal.size} channel links loaded"
                    }
                } catch (e: Exception) {
                    Log.w("PlaylistRepo", "Bundled TSV playlist error: ${e.message}")
                }
            } else {
                val playlistAssets = assetList
                    .asSequence()
                    .filter { assetName ->
                        (assetName == "channels_12000.m3u") ||
                            assetName.matches(Regex("channels_12000_part_\\d{3}\\.m3u"))
                    }
                    .sortedBy { if (it == "channels_12000.m3u") "" else it }
                    .toList()

                for (assetName in playlistAssets) {
                    try {
                        val partChannels = ArrayList<Channel>(5000)
                        assetManager.open(assetName).use { inputStream ->
                            BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8)).use { reader ->
                                parseM3UStreamRobust(reader, partChannels)
                            }
                        }
                        if (partChannels.isNotEmpty()) {
                            allAccumulated.addAll(partChannels)
                            playlistMutex.withLock {
                                val mergedBatch = mergeChannels(getCuratedChannels(), allAccumulated)
                                _channels.value = mergedBatch
                                _syncMessage.value = "${mergedBatch.size} channel links loaded"
                            }
                        }
                    } catch (e: Exception) {
                        Log.w("PlaylistRepo", "Bundled playlist part $assetName error: ${e.message}")
                    }
                }
            }

            _isFullPlaylistLoaded.value = true
        }
    }

    private fun parseCompactTsvStream(
        reader: BufferedReader,
        destination: MutableList<Channel>,
        onProgress: ((Int) -> Unit)? = null,
    ) {
        val seenIds = HashSet<String>(15000)
        destination.mapTo(seenIds) { it.id }
        var currentGroup = "General"
        var parsedCount = 0

        var line = reader.readLine()
        while ((line != null) && (destination.size < 50000)) {
            if (line.length > 2) {
                if (line.startsWith("G\t")) {
                    currentGroup = line.substring(2).ifEmpty { "General" }
                } else {
                    val parts = line.split('\t')
                    if (parts.size >= 3) {
                        val tvgId = parts[0]
                        val rawTitle = parts[1].ifEmpty { tvgId.ifEmpty { "Channel ${destination.size + 1}" } }
                        val title = decodeHtmlEntities(rawTitle)
                        val streamUrl = parts[2]
                        val logoUrl = parts.getOrNull(3)?.takeIf { it.isNotEmpty() }
                        val rawCountry = parts.getOrNull(4).orEmpty()
                        val rawLang = parts.getOrNull(5).orEmpty()
                        val ua = parts.getOrNull(6)?.takeIf { it.isNotBlank() && !it.equals("No response", ignoreCase = true) }
                        val ref = parts.getOrNull(7)?.takeIf { it.isNotBlank() && !it.equals("No response", ignoreCase = true) }
                        val isAdult = currentGroup.contains("adult", ignoreCase = true) ||
                            title.contains("adult", ignoreCase = true) ||
                            title.contains("xxx", ignoreCase = true)

                        val baseTvgId = if (tvgId.contains('@')) tvgId.substringBefore('@').trim() else tvgId.trim()
                        val meta = findIptvOrgMetadata(baseTvgId, title)
                        val countryCandidate = rawCountry.ifBlank { meta?.country.orEmpty() }
                        val langCandidate = rawLang.ifBlank { meta?.languages?.firstOrNull().orEmpty() }
                        val groupCandidate = currentGroup.takeIf { it.isNotBlank() && it != "General" } ?: meta?.categories?.joinToString(";").orEmpty().ifBlank { currentGroup }

                        val detectedCountry = detectCountry(countryCandidate, baseTvgId, title, groupCandidate, langCandidate)
                        val detectedLanguage = detectLanguage(langCandidate, baseTvgId, title, groupCandidate, detectedCountry)
                        val normalizedGenre = mapToStandardGenre(groupCandidate, title, baseTvgId)

                        val baseId = tvgId.ifEmpty { "ch_${destination.size + 1}" }
                        var finalId = baseId
                        var suffix = 1
                        while (!seenIds.add(finalId)) {
                            finalId = "${baseId}_$suffix"
                            suffix++
                        }

                        destination.add(
                            Channel(
                                id = finalId,
                                name = title,
                                streamUrl = streamUrl,
                                logoUrl = logoUrl,
                                genre = normalizedGenre,
                                country = detectedCountry,
                                language = detectedLanguage,
                                isAdultOrRestricted = isAdult,
                                resolution = if (title.contains("1080") || streamUrl.contains("1080") || streamUrl.contains("fhd")) "1080p FHD" else "720p HD",
                                description = "$normalizedGenre broadcast • $detectedCountry • $detectedLanguage",
                                httpUserAgent = ua,
                                httpReferrer = ref,
                            ),
                        )
                        parsedCount++
                        onProgress?.invoke(parsedCount)
                    }
                }
            }
            line = reader.readLine()
        }
    }

    fun loadBundledChannels(): List<Channel> {
        val assetManager = context.assets ?: return emptyList()
        val channels = ArrayList<Channel>(13000)
        val assetList = assetManager.list("")?.toSet().orEmpty()
        val tsvFile = when {
            "channels_bundled.tsv.gz" in assetList -> "channels_bundled.tsv.gz"
            "channels_bundled.tsv" in assetList -> "channels_bundled.tsv"
            else -> null
        }
        if (tsvFile != null) {
            try {
                assetManager.open(tsvFile).use { rawStream ->
                    val inputStream = if (tsvFile.endsWith(".gz")) GZIPInputStream(rawStream) else rawStream
                    BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8), 32 * 1024).use { reader ->
                        parseCompactTsvStream(reader, channels)
                    }
                }
                return channels
            } catch (e: Exception) {
                Log.w("PlaylistRepo", "Bundled TSV playlist is unreadable: ${e.message}")
            }
        }

        val playlistAssets = assetList
            .asSequence()
            .filter { assetName ->
                (assetName == "channels_12000.m3u") ||
                    assetName.matches(Regex("channels_12000_part_\\d{3}\\.m3u"))
            }
            .sortedBy { if (it == "channels_12000.m3u") "" else it }
            .toList()
            .takeIf { it.isNotEmpty() }
            ?: listOf("channels_12000.m3u")

        for (assetName in playlistAssets) {
            if (channels.size >= 50000) break
            try {
                assetManager.open(assetName).use { inputStream ->
                    BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8)).use { reader ->
                        parseM3UStreamRobust(reader, channels)
                    }
                }
            } catch (e: Exception) {
                Log.w("PlaylistRepo", "Bundled playlist part $assetName is unreadable: ${e.message}")
            }
        }
        return channels
    }

    fun purgeOldScraperCacheIfPresent() {
        val alreadyCleared = prefs.getBoolean(PREF_CLEARED_LEGACY, false)
        val clearedMetadataV15 = prefs.getBoolean(PREF_CLEARED_METADATA_V15, false)
        val settingsPrefs = context.getSharedPreferences("stream_pulse_settings", Context.MODE_PRIVATE)

        if (!alreadyCleared || !clearedMetadataV15) {
            if (cacheFile.exists()) {
                cacheFile.delete()
            }
            val metadataFile = File(context.filesDir, "iptv_org_channels.json")
            if (metadataFile.exists()) {
                metadataFile.delete()
            }

            prefs.edit {
                remove("cached_channels_json")
                if (!alreadyCleared) {
                    putString(PREF_URL, DEFAULT_PLAYLIST_URL)
                    putBoolean(PREF_CLEARED_LEGACY, true)
                }
                putBoolean(PREF_CLEARED_METADATA_V15, true)
            }

            settingsPrefs.edit {
                remove("last_played_channel_id")
            }

            Log.d("PlaylistRepo", "Purged legacy scraper cache V15 and refreshed metadata successfully")
        }
    }

    fun setPlaylistUrl(url: String) {
        val cleanUrl = url.trim()
        if (cleanUrl.isNotEmpty()) {
            _playlistUrl.value = cleanUrl
            prefs.edit { putString(PREF_URL, cleanUrl) }
        }
    }

    fun setAutoUpdate(enabled: Boolean, intervalHours: Int = 24) {
        _isAutoUpdateEnabled.value = enabled
        _updateIntervalHours.value = intervalHours
        prefs.edit {
            putBoolean(PREF_AUTO_UPDATE, enabled)
            putInt(PREF_UPDATE_INTERVAL_HOURS, intervalHours)
        }
    }

    fun checkAndTriggerAutoUpdate(force: Boolean = false) {
        if (!force && !_isAutoUpdateEnabled.value) {
            return
        }

        val url = _playlistUrl.value
        if (url == "local://verified_global_streams") {
            return
        }

        val hasFullSyncedCache = cacheFile.exists() && (prefs.getLong(PREF_LAST_SYNC, 0L) > 0L)
        val now = System.currentTimeMillis()
        val lastSync = prefs.getLong(PREF_LAST_SYNC, 0L)
        val intervalMs = _updateIntervalHours.value * 60 * 60 * 1000L
        if ((!force) && hasFullSyncedCache && (lastSync > 0L) && ((now - lastSync) < intervalMs)) {
            return
        }

        repositoryScope.launch {
            try {
                fetchPlaylist(url)
            } catch (e: Exception) {
                Log.e("PlaylistRepo", "Auto-update failed", e)
            }
        }
    }

    suspend fun fetchPlaylist(urlOverride: String? = null): Result<Int> = withContext(Dispatchers.IO) {
        val targetUrl = (urlOverride ?: _playlistUrl.value).trim()
        if (targetUrl == "local://verified_global_streams") {
            initialLoadJob?.join()
            val curated = getCuratedChannels()
            playlistMutex.withLock {
                _channels.value = curated
                _syncMessage.value = "Loaded ${curated.size} curated channel links"
            }
            return@withContext Result.success(curated.size)
        }

        if (targetUrl.startsWith("local://") || targetUrl.contains("channels_12000.m3u")) {
            initialLoadJob?.join()
            val curated = getCuratedChannels()
            val bundled = loadBundledChannels()
            val merged = mergeChannels(curated, bundled)
            playlistMutex.withLock {
                _channels.value = merged
                saveCachedChannels(merged)
                _syncMessage.value = "Loaded ${merged.size} channel links"
            }
            return@withContext Result.success(merged.size)
        }

        _isSyncing.value = true
        _syncMessage.value = "Connecting to playlist: ${targetUrl.take(45)}..."

        try {
            loadOrFetchIptvOrgMetadata()
            val request = Request.Builder()
                .url(targetUrl)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 StreamPulseTV/1.0")
                .header("Accept", "*/*")
                .header("Accept-Encoding", "gzip, deflate")
                .build()

            val response = okHttpClient.newCall(request).execute()
            if (!response.isSuccessful) {
                _syncMessage.value = "Server returned HTTP ${response.code}"
                return@withContext Result.failure(Exception("HTTP ${response.code}: ${response.message}"))
            }

            _syncMessage.value = "Parsing live channel links..."
            val body = response.body

            val contentEncoding = response.header("Content-Encoding")
            val rawStream = body.byteStream()
            val inputStream = if (contentEncoding?.contains("gzip", ignoreCase = true) == true) {
                GZIPInputStream(rawStream)
            } else {
                rawStream
            }

            val parsedChannels = mutableListOf<Channel>()
            BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8)).use { reader ->
                parseM3UStreamRobust(reader, parsedChannels)
            }

            initialLoadJob?.join()

            if ((parsedChannels.isNotEmpty()) && ((parsedChannels.size >= 100) || !targetUrl.contains("iptv-org.github.io"))) {
                val combined = mergeChannels(getCuratedChannels(), parsedChannels)
                playlistMutex.withLock {
                    _channels.value = combined
                    saveCachedChannels(combined)
                    _isFullPlaylistLoaded.value = true
                }
                val now = System.currentTimeMillis()
                _lastSyncTimestamp.value = now
                prefs.edit { putLong(PREF_LAST_SYNC, now) }
                _syncMessage.value = "Updated ${combined.size} channels successfully"
                Result.success(combined.size)
            } else {
                _syncMessage.value = "Loaded ${_channels.value.size} original channel links."
                Result.success(_channels.value.size)
            }
        } catch (e: Exception) {
            Log.e("PlaylistRepo", "Sync failed: ${e.message}", e)
            _syncMessage.value = "Using saved channel links (${_channels.value.size} loaded)"
            Result.success(_channels.value.size)
        } finally {
            _isSyncing.value = false
        }
    }

    private fun parseM3UStreamRobust(
        reader: BufferedReader,
        destination: MutableList<Channel>,
    ) {
        val seenIds = HashSet<String>(15000)
        destination.mapTo(seenIds) { (id) -> id }

        var currentTvgId = ""
        var currentTvgName = ""
        var currentTvgLogo: String? = null
        var currentGroupTitle = "General"
        var currentCountry = ""
        var currentLanguage = ""
        var currentTitle = ""
        var currentUserAgent: String? = null
        var currentReferrer: String? = null
        var isAdult = false

        var line = reader.readLine()
        while (destination.size < 50000) {
            val trimmed = (line ?: break).trim()

            if (trimmed.startsWith("#EXTINF", ignoreCase = true)) {
                isAdult = false

                currentTvgId = extractAttribute(trimmed, "tvg-id")
                currentTvgName = decodeHtmlEntities(extractAttribute(trimmed, "tvg-name"))
                val logo = extractAttribute(trimmed, "tvg-logo")
                currentTvgLogo = logo.takeIf { it.isNotEmpty() }
                val group = extractAttribute(trimmed, "group-title")
                currentGroupTitle = group.ifEmpty { "General" }
                val country = extractAttribute(trimmed, "tvg-country")
                currentCountry = country.ifEmpty { "" }
                val lang = extractAttribute(trimmed, "tvg-language")
                currentLanguage = lang.ifEmpty { "" }
                val ua = extractAttribute(trimmed, "http-user-agent")
                currentUserAgent = ua.takeIf {
                    it.isNotBlank() && !it.equals("No response", ignoreCase = true)
                }
                val ref = extractAttribute(trimmed, "http-referrer")
                currentReferrer = ref.takeIf {
                    it.isNotBlank() && !it.equals("No response", ignoreCase = true)
                }

                currentTitle = extractM3UDisplayName(trimmed)

                if (trimmed.contains("adult", ignoreCase = true) ||
                    trimmed.contains("xxx", ignoreCase = true) ||
                    currentGroupTitle.contains("adult", ignoreCase = true)
                ) {
                    isAdult = true
                }
            } else if (trimmed.startsWith("#EXTVLCOPT:", ignoreCase = true)) {
                val option = trimmed.substringAfter(':')
                val separatorIndex = option.indexOf('=')
                if (separatorIndex > 0) {
                    val optionName = option.substring(0, separatorIndex).trim().lowercase(Locale.ROOT)
                    val optionValue = option.substring(separatorIndex + 1).trim()
                    if (optionValue.isNotBlank() && !optionValue.equals("No response", ignoreCase = true)) {
                        when (optionName) {
                            "http-user-agent" -> currentUserAgent = optionValue
                            "http-referrer" -> currentReferrer = optionValue
                        }
                    }
                }
            } else if (isNetworkStreamUrl(trimmed)) {
                val finalTitle = decodeHtmlEntities(
                    currentTitle.ifEmpty { currentTvgName.ifEmpty { currentTvgId.ifEmpty { "Channel ${destination.size + 1}" } } },
                )
                val baseTvgId = if (currentTvgId.contains('@')) currentTvgId.substringBefore('@').trim() else currentTvgId.trim()
                val meta = findIptvOrgMetadata(baseTvgId, finalTitle)
                val countryCandidate = currentCountry.ifBlank { meta?.country.orEmpty() }
                val langCandidate = currentLanguage.ifBlank { meta?.languages?.firstOrNull().orEmpty() }
                val groupCandidate = currentGroupTitle.takeIf { it.isNotBlank() && it != "General" } ?: meta?.categories?.joinToString(";").orEmpty().ifBlank { currentGroupTitle }

                val detectedCountry = detectCountry(countryCandidate, baseTvgId, finalTitle, groupCandidate, langCandidate)
                val detectedLanguage = detectLanguage(langCandidate, baseTvgId, finalTitle, groupCandidate, detectedCountry)
                val normalizedGenre = mapToStandardGenre(groupCandidate, finalTitle, baseTvgId)

                val baseId = currentTvgId.ifEmpty { "ch_${destination.size + 1}" }
                var finalId = baseId
                var suffix = 1
                while (seenIds.contains(finalId)) {
                    finalId = "${baseId}_$suffix"
                    suffix++
                }
                seenIds.add(finalId)

                destination.add(
                    Channel(
                        id = finalId,
                        name = finalTitle,
                        streamUrl = trimmed,
                        logoUrl = currentTvgLogo,
                        genre = normalizedGenre,
                        country = detectedCountry,
                        language = detectedLanguage,
                        isAdultOrRestricted = isAdult,
                        resolution = if (finalTitle.contains("1080") || trimmed.contains("1080") || trimmed.contains("fhd")) "1080p FHD" else "720p HD",
                        description = "$normalizedGenre broadcast • $detectedCountry • $detectedLanguage",
                        httpUserAgent = currentUserAgent,
                        httpReferrer = currentReferrer,
                    ),
                )

                currentTitle = ""
                currentTvgId = ""
                currentTvgName = ""
                currentTvgLogo = null
                currentGroupTitle = "General"
                currentCountry = ""
                currentLanguage = ""
                currentUserAgent = null
                currentReferrer = null
                isAdult = false
            }

            line = reader.readLine()
        }
    }

    private fun extractM3UDisplayName(line: String): String {
        var quote: Char? = null
        for (index in line.indices) {
            val character = line[index]
            if (quote != null) {
                if (character == quote) quote = null
            } else if ((character == '"') || (character.code == 39)) {
                quote = character
            } else if (character == ',') {
                val raw = line.substring(index + 1).trim()
                return decodeHtmlEntities(raw)
            }
        }
        return ""
    }

    private fun isNetworkStreamUrl(value: String): Boolean {
        if (value.isBlank() || value.any { it.isWhitespace() }) return false
        val schemeSeparator = value.indexOf("://")
        if ((schemeSeparator <= 0) || ((schemeSeparator + 3) >= value.length)) return false
        val scheme = value.substring(0, schemeSeparator)
        return scheme.matches(Regex("[A-Za-z][A-Za-z0-9+.-]*"))
    }

    private fun extractAttribute(line: String, attr: String): String {
        val pattern = "$attr=\""
        val start = line.indexOf(pattern, ignoreCase = true)
        if (start != -1) {
            val valStart = start + pattern.length
            val end = line.indexOf('"', valStart)
            if (end != -1) {
                return line.substring(valStart, end)
            }
        }
        val patternSingle = "$attr='"
        val startSingle = line.indexOf(patternSingle, ignoreCase = true)
        if (startSingle != -1) {
            val valStart = startSingle + patternSingle.length
            val end = line.indexOf('\'', valStart)
            if (end != -1) {
                return line.substring(valStart, end)
            }
        }
        return ""
    }

    private fun detectLanguage(
        rawLanguage: String,
        tvgId: String,
        title: String,
        groupTitle: String,
        country: String,
    ): String {
        val baseTvgId = if (tvgId.contains('@')) tvgId.substringBefore('@').trim() else tvgId.trim()
        val clean = rawLanguage.trim().lowercase(Locale.ROOT)
        val cleanCandidate = clean.split(";", ",", "/").firstOrNull()?.trim() ?: clean

        val normalized = when {
            cleanCandidate.startsWith("en") -> "English"
            cleanCandidate.startsWith("es") || cleanCandidate.startsWith("spa") -> "Spanish"
            cleanCandidate.startsWith("hi") || cleanCandidate.startsWith("hin") -> "Hindi"
            cleanCandidate.startsWith("fr") || cleanCandidate.startsWith("fra") || cleanCandidate.startsWith("fre") -> "French"
            cleanCandidate.startsWith("de") || cleanCandidate.startsWith("deu") || cleanCandidate.startsWith("ger") -> "German"
            cleanCandidate.startsWith("ar") || cleanCandidate.startsWith("ara") -> "Arabic"
            cleanCandidate.startsWith("pt") || cleanCandidate.startsWith("por") -> "Portuguese"
            cleanCandidate.startsWith("ru") || cleanCandidate.startsWith("rus") -> "Russian"
            cleanCandidate.startsWith("ja") || cleanCandidate.startsWith("jpn") -> "Japanese"
            cleanCandidate.startsWith("ko") || cleanCandidate.startsWith("kor") -> "Korean"
            cleanCandidate.startsWith("zh") || cleanCandidate.startsWith("zho") || cleanCandidate.startsWith("chi") -> "Chinese"
            cleanCandidate.startsWith("it") || cleanCandidate.startsWith("ita") -> "Italian"
            cleanCandidate.startsWith("tr") || cleanCandidate.startsWith("tur") -> "Turkish"
            cleanCandidate.startsWith("ur") || cleanCandidate.startsWith("urd") -> "Urdu"
            cleanCandidate.startsWith("bn") || cleanCandidate.startsWith("ben") -> "Bengali"
            cleanCandidate.startsWith("pa") || cleanCandidate.startsWith("pan") -> "Punjabi"
            cleanCandidate.startsWith("ta") || cleanCandidate.startsWith("tam") -> "Tamil"
            cleanCandidate.startsWith("te") || cleanCandidate.startsWith("tel") -> "Telugu"
            cleanCandidate.startsWith("mr") || cleanCandidate.startsWith("mar") -> "Marathi"
            cleanCandidate.startsWith("gu") || cleanCandidate.startsWith("guj") -> "Gujarati"
            cleanCandidate.startsWith("ml") || cleanCandidate.startsWith("mal") -> "Malayalam"
            cleanCandidate.startsWith("kn") || cleanCandidate.startsWith("kan") -> "Kannada"
            cleanCandidate.startsWith("or") || cleanCandidate.startsWith("ori") -> "Odia"
            cleanCandidate.startsWith("as") || cleanCandidate.startsWith("asm") -> "Assamese"
            cleanCandidate.startsWith("uk") || cleanCandidate.startsWith("ukr") -> "Ukrainian"
            cleanCandidate.startsWith("id") || cleanCandidate.startsWith("ind") -> "Indonesian"
            cleanCandidate.startsWith("tl") || cleanCandidate.startsWith("fil") || cleanCandidate.startsWith("tgl") -> "Tagalog"
            cleanCandidate.startsWith("nl") || cleanCandidate.startsWith("nld") || cleanCandidate.startsWith("dut") -> "Dutch"
            cleanCandidate.startsWith("pl") || cleanCandidate.startsWith("pol") -> "Polish"
            cleanCandidate.startsWith("vi") || cleanCandidate.startsWith("vie") -> "Vietnamese"
            cleanCandidate.startsWith("th") || cleanCandidate.startsWith("tha") -> "Thai"
            cleanCandidate.startsWith("fa") || cleanCandidate.startsWith("fas") || cleanCandidate.startsWith("per") -> "Persian"
            cleanCandidate.startsWith("he") || cleanCandidate.startsWith("heb") -> "Hebrew"
            else -> ""
        }
        if (normalized.isNotEmpty()) return normalized

        // Indian Regional Languages Check First
        val combined = "$baseTvgId $title $groupTitle".lowercase(Locale.ROOT)
        val indianLang = when {
            combined.contains("gujarati") || combined.contains("vtv gujarati") || combined.contains("sandesh") || combined.contains("abp asmita") -> "Gujarati"
            combined.contains("hindi") || combined.contains("aaj tak") || combined.contains("zeenews") || combined.contains("dd news") || combined.contains("ndtv india") || combined.contains("&tv") || combined.contains("andtv") -> "Hindi"
            combined.contains("tamil") || combined.contains("sun tv") || combined.contains("polimer") || combined.contains("vijay tv") -> "Tamil"
            combined.contains("telugu") || combined.contains("etv") || combined.contains("tv9 telugu") || combined.contains("sakshi") -> "Telugu"
            combined.contains("marathi") || combined.contains("zee 24 taas") || combined.contains("abp majha") -> "Marathi"
            combined.contains("bengali") || combined.contains("bangla") || combined.contains("zee 24 ghanta") || combined.contains("abp ananda") -> "Bengali"
            combined.contains("punjabi") || combined.contains("ptc") || combined.contains("zee punjabi") -> "Punjabi"
            combined.contains("kannada") || combined.contains("tv9 kannada") || combined.contains("public tv") -> "Kannada"
            combined.contains("malayalam") || combined.contains("asianet") || combined.contains("manorama") -> "Malayalam"
            combined.contains("bhojpuri") || combined.contains("zee bhojpuri") || combined.contains("dabangg") -> "Bhojpuri"
            combined.contains("urdu") || combined.contains("geo news") || combined.contains("ary news") || combined.contains("express news") -> "Urdu"
            else -> ""
        }
        if (indianLang.isNotEmpty()) return indianLang

        // Global Languages Check
        val textLang = when {
            combined.contains("swahili") || combined.contains("kiswahili") -> "Swahili"
            combined.contains("amharic") -> "Amharic"
            combined.contains("hausa") -> "Hausa"
            combined.contains("yoruba") -> "Yoruba"
            combined.contains("igbo") -> "Igbo"
            combined.contains("zulu") -> "Zulu"
            combined.contains("afrikaans") -> "Afrikaans"
            combined.contains("spanish") || combined.contains("español") || combined.contains("espanol") -> "Spanish"
            combined.contains("french") || combined.contains("français") || combined.contains("francais") -> "French"
            combined.contains("german") || combined.contains("deutsch") -> "German"
            combined.contains("italian") || combined.contains("italiano") -> "Italian"
            combined.contains("portuguese") || combined.contains("português") -> "Portuguese"
            combined.contains("arabic") || combined.contains("arabiya") || combined.contains("jazeera") -> "Arabic"
            combined.contains("turkish") || combined.contains("türk") || combined.contains("trt") -> "Turkish"
            combined.contains("russian") || combined.contains("русск") || combined.contains("russia") -> "Russian"
            combined.contains("ukrainian") || combined.contains("україн") -> "Ukrainian"
            combined.contains("japanese") || combined.contains("nhk") -> "Japanese"
            combined.contains("korean") || combined.contains("kbs") || combined.contains("sbs") || combined.contains("mbc") -> "Korean"
            combined.contains("chinese") || combined.contains("cctv") || combined.contains("cgtn") -> "Chinese"
            combined.contains("indonesian") || combined.contains("kompas") -> "Indonesian"
            combined.contains("tagalog") || combined.contains("filipino") || combined.contains("gma") -> "Tagalog"
            combined.contains("dutch") || combined.contains("nederland") -> "Dutch"
            combined.contains("polish") || combined.contains("polsk") -> "Polish"
            combined.contains("vietnamese") || combined.contains("viet") -> "Vietnamese"
            combined.contains("thai") -> "Thai"
            combined.contains("persian") || combined.contains("farsi") -> "Persian"
            combined.contains("hebrew") -> "Hebrew"
            else -> ""
        }
        if (textLang.isNotEmpty()) return textLang

        // Infer primary language from normalized country
        val normCountry = normalizeCountry(country)
        if (normCountry == "India" || baseTvgId.endsWith(".in") || baseTvgId.contains(".in.")) {
            return if (combined.contains("english") || combined.contains("wion") || combined.contains("dd india")) {
                "English"
            } else {
                "Hindi"
            }
        }

        return when (normCountry) {
            "Afghanistan" -> "Persian"
            "Albania" -> "Albanian"
            "Algeria", "Egypt", "Saudi Arabia", "UAE", "Qatar", "Iraq", "Jordan", "Kuwait", "Lebanon", "Libya", "Oman", "Palestine", "Sudan", "Syria", "Tunisia", "Yemen", "Morocco" -> "Arabic"
            "Armenia" -> "Armenian"
            "Azerbaijan" -> "Azerbaijani"
            "Bangladesh" -> "Bengali"
            "Belarus", "Russia" -> "Russian"
            "Bosnia" -> "Bosnian"
            "Bulgaria" -> "Bulgarian"
            "China", "Taiwan", "Hong Kong" -> "Chinese"
            "Croatia" -> "Croatian"
            "Czech Republic" -> "Czech"
            "Denmark" -> "Danish"
            "Netherlands" -> "Dutch"
            "Estonia" -> "Estonian"
            "Ethiopia" -> "Amharic"
            "Finland" -> "Finnish"
            "France", "Monaco" -> "French"
            "Georgia" -> "Georgian"
            "Germany", "Austria", "Switzerland" -> "German"
            "Greece", "Cyprus" -> "Greek"
            "Israel" -> "Hebrew"
            "Hungary" -> "Hungarian"
            "Iceland" -> "Icelandic"
            "Indonesia" -> "Indonesian"
            "Iran" -> "Persian"
            "Italy" -> "Italian"
            "Japan" -> "Japanese"
            "Kazakhstan" -> "Kazakh"
            "South Korea" -> "Korean"
            "Kyrgyzstan" -> "Kyrgyz"
            "Latvia" -> "Latvian"
            "Lithuania" -> "Lithuanian"
            "Macedonia" -> "Macedonian"
            "Malaysia" -> "Malay"
            "Mongolia" -> "Mongolian"
            "Nepal" -> "Nepali"
            "Norway" -> "Norwegian"
            "Pakistan" -> "Urdu"
            "Poland" -> "Polish"
            "Portugal", "Brazil" -> "Portuguese"
            "Romania", "Moldova" -> "Romanian"
            "Serbia", "Montenegro" -> "Serbian"
            "Slovakia" -> "Slovak"
            "Slovenia" -> "Slovenian"
            "Spain", "Mexico", "Argentina", "Colombia", "Chile", "Peru", "Venezuela", "Ecuador", "Guatemala", "Cuba", "Bolivia", "Dominican Republic", "Honduras", "Paraguay", "El Salvador", "Nicaragua", "Costa Rica", "Panama", "Uruguay", "Puerto Rico" -> "Spanish"
            "Sweden" -> "Swedish"
            "Thailand" -> "Thai"
            "Turkey" -> "Turkish"
            "Ukraine" -> "Ukrainian"
            "Uzbekistan" -> "Uzbek"
            "Vietnam" -> "Vietnamese"
            "Philippines" -> "Tagalog"
            "USA", "UK", "Canada", "Australia", "New Zealand", "Ireland", "South Africa", "Nigeria", "Singapore", "Ghana", "Kenya", "Jamaica" -> "English"
            else -> "Multi-Language"
        }
    }

    private fun detectCountry(
        rawCountry: String,
        tvgId: String,
        title: String,
        groupTitle: String,
        language: String,
    ): String {
        val baseTvgId = if (tvgId.contains('@')) tvgId.substringBefore('@').trim() else tvgId.trim()
        val titleLower = title.lowercase(Locale.ROOT)
        val tvgIdLower = baseTvgId.lowercase(Locale.ROOT)
        if (titleLower.contains("&tv") || titleLower.contains("andtv") || tvgIdLower.contains("andtv")) {
            return "India"
        }
        val cleanRaw = rawCountry.trim().uppercase(Locale.ROOT)
        if (cleanRaw.isNotEmpty() && cleanRaw != "GLOBAL" && cleanRaw != "UNDEFINED" && cleanRaw != "GENERAL" && cleanRaw != "INTERNATIONAL") {
            val candidate = cleanRaw.split(";", ",", "/", " ").firstOrNull()?.trim() ?: ""
            val mapped = mapIsoCodeToCountry(candidate)
            if (mapped.isNotEmpty()) return normalizeCountry(mapped)
        }

        val mappedGroup = mapCountryNameToCode(groupTitle)
        if (mappedGroup.isNotEmpty()) {
            val mapped = mapIsoCodeToCountry(mappedGroup)
            if (mapped.isNotEmpty()) return normalizeCountry(mapped)
        }

        if (baseTvgId.contains('.')) {
            val afterDot = baseTvgId.substringAfterLast('.').trim().lowercase(Locale.ROOT)
            if (afterDot == "in") return "India"
            if (afterDot.length in 2..3) {
                val mappedExt = mapIsoCodeToCountry(afterDot.uppercase(Locale.ROOT))
                if (mappedExt.isNotEmpty()) return normalizeCountry(mappedExt)
            }
        }

        val titleBracketMatch = Regex("""[\[(]([A-Za-z]{2,3})[)\]]""").find(title)
        if (titleBracketMatch != null) {
            val tag = titleBracketMatch.groupValues[1].uppercase(Locale.ROOT)
            val mappedTag = mapIsoCodeToCountry(tag)
            if (mappedTag.isNotEmpty()) return normalizeCountry(mappedTag)
        }

        val mappedTitleCountry = mapCountryNameToCode(title)
        if (mappedTitleCountry.isNotEmpty()) {
            val mapped = mapIsoCodeToCountry(mappedTitleCountry)
            if (mapped.isNotEmpty()) return normalizeCountry(mapped)
        }

        val combined = "$baseTvgId $title $groupTitle $language".lowercase(Locale.ROOT)
        if (combined.contains("india") || combined.contains("[in]") || combined.contains(".in") ||
            combined.contains("hindi") || combined.contains("tamil") || combined.contains("telugu") ||
            combined.contains("punjabi") || combined.contains("bengali") || combined.contains("marathi") ||
            combined.contains("gujarati") || combined.contains("kannada") || combined.contains("malayalam") ||
            combined.contains("aaj tak") || combined.contains("dd news") || combined.contains("zeenews") ||
            combined.contains("ndtv") || combined.contains("wion") || combined.contains("&tv") || combined.contains("andtv")
        ) {
            return "India"
        }

        val result = when {
            combined.contains("afghanistan") || combined.contains("persiana") || combined.contains("kabul") -> "Afghanistan"
            combined.contains("albania") || combined.contains("tirana") || combined.contains("shqip") -> "Albania"
            combined.contains("united states") || combined.contains("usa") || combined.contains("[us]") || combined.contains("fox news") || combined.contains("abc news") || combined.contains("cbs") || combined.contains("nbc") || combined.contains("pbs") -> "USA"
            combined.contains("united kingdom") || combined.contains("britain") || combined.contains("[uk]") || combined.contains("sky news") || combined.contains("bbc") || combined.contains("itv") -> "UK"
            combined.contains("canada") || combined.contains("[ca]") || combined.contains("cbc") || combined.contains("ctv") -> "Canada"
            combined.contains("australia") || combined.contains("[au]") || combined.contains("abc australia") || combined.contains("sbs australia") -> "Australia"
            combined.contains("germany") || combined.contains("deutsch") || combined.contains("[de]") || combined.contains("zdf") || combined.contains("ard") || combined.contains("dw") -> "Germany"
            combined.contains("france") || combined.contains("french") || combined.contains("[fr]") || combined.contains("france 24") || combined.contains("tf1") -> "France"
            combined.contains("spain") || combined.contains("spanish") || combined.contains("[es]") || combined.contains("rtve") -> "Spain"
            combined.contains("italy") || combined.contains("italian") || combined.contains("[it]") || combined.contains("rai ") -> "Italy"
            combined.contains("brazil") || combined.contains("brasil") || combined.contains("[br]") || combined.contains("globo") || combined.contains("sbt") || combined.contains("record") -> "Brazil"
            combined.contains("mexico") || combined.contains("[mx]") || combined.contains("televisa") || combined.contains("azteca") -> "Mexico"
            combined.contains("argentina") || combined.contains("[ar]") || combined.contains("telefe") -> "Argentina"
            combined.contains("colombia") || combined.contains("[co]") || combined.contains("caracol") || combined.contains("rcn") -> "Colombia"
            combined.contains("chile") || combined.contains("[cl]") -> "Chile"
            combined.contains("peru") || combined.contains("[pe]") -> "Peru"
            combined.contains("japan") || combined.contains("[jp]") || combined.contains("nhk") -> "Japan"
            combined.contains("korea") || combined.contains("[kr]") || combined.contains("kbs") || combined.contains("arirang") || combined.contains("sbs") || combined.contains("mbc") -> "South Korea"
            combined.contains("china") || combined.contains("[cn]") || combined.contains("cctv") || combined.contains("cgtn") -> "China"
            combined.contains("turkey") || combined.contains("turkiye") || combined.contains("[tr]") || combined.contains("trt") -> "Turkey"
            combined.contains("russia") || combined.contains("[ru]") || combined.contains("rt news") || combined.contains("rtr") -> "Russia"
            combined.contains("ukraine") || combined.contains("[ua]") || combined.contains("1+1") -> "Ukraine"
            combined.contains("saudi") || combined.contains("[sa]") || combined.contains("al ekhbariya") -> "Saudi Arabia"
            combined.contains("uae") || combined.contains("emirates") || combined.contains("dubai") || combined.contains("[ae]") -> "UAE"
            combined.contains("qatar") || combined.contains("[qa]") || combined.contains("al jazeera") -> "Qatar"
            combined.contains("egypt") || combined.contains("[eg]") || combined.contains("nile") -> "Egypt"
            combined.contains("pakistan") || combined.contains("[pk]") || combined.contains("geo tv") || combined.contains("ary") || combined.contains("ptv") -> "Pakistan"
            combined.contains("bangladesh") || combined.contains("[bd]") || combined.contains("somoy") || combined.contains("jamuna") -> "Bangladesh"
            combined.contains("indonesia") || combined.contains("[id]") || combined.contains("tvri") || combined.contains("kompas") -> "Indonesia"
            combined.contains("philippines") || combined.contains("[ph]") || combined.contains("gma") || combined.contains("abs-cbn") -> "Philippines"
            combined.contains("nigeria") || combined.contains("[ng]") || combined.contains("channels tv") || combined.contains("nta") -> "Nigeria"
            combined.contains("south africa") || combined.contains("[za]") || combined.contains("sabc") || combined.contains("enca") -> "South Africa"
            combined.contains("netherlands") || combined.contains("[nl]") || combined.contains("nos") -> "Netherlands"
            combined.contains("switzerland") || combined.contains("[ch]") || combined.contains("srf") || combined.contains("rts") -> "Switzerland"
            combined.contains("austria") || combined.contains("[at]") || combined.contains("orf") || combined.contains("red bull") -> "Austria"
            combined.contains("belgium") || combined.contains("[be]") || combined.contains("vrt") || combined.contains("rtbf") -> "Belgium"
            combined.contains("sweden") || combined.contains("[se]") || combined.contains("svt") -> "Sweden"
            combined.contains("norway") || combined.contains("[no]") || combined.contains("nrk") -> "Norway"
            combined.contains("denmark") || combined.contains("[dk]") || combined.contains("dr tv") -> "Denmark"
            combined.contains("finland") || combined.contains("[fi]") || combined.contains("yle") -> "Finland"
            combined.contains("poland") || combined.contains("[pl]") || combined.contains("tvp") -> "Poland"
            combined.contains("greece") || combined.contains("[gr]") || combined.contains("ert") -> "Greece"
            combined.contains("portugal") || combined.contains("[pt]") || combined.contains("rtp") -> "Portugal"
            combined.contains("ireland") || combined.contains("[ie]") || combined.contains("rte") -> "Ireland"
            combined.contains("new zealand") || combined.contains("[nz]") || combined.contains("tvnz") -> "New Zealand"
            combined.contains("singapore") || combined.contains("[sg]") || combined.contains("cna") -> "Singapore"
            combined.contains("malaysia") || combined.contains("[my]") || combined.contains("rtm") -> "Malaysia"
            combined.contains("thailand") || combined.contains("[th]") || combined.contains("thai pbs") -> "Thailand"
            combined.contains("vietnam") || combined.contains("[vn]") || combined.contains("vtv") -> "Vietnam"
            combined.contains("israel") || combined.contains("[il]") || combined.contains("kan 11") || combined.contains("i24") -> "Israel"
            combined.contains("morocco") || combined.contains("[ma]") || combined.contains("medi1") -> "Morocco"
            combined.contains("algeria") || combined.contains("[dz]") -> "Algeria"
            combined.contains("georgia") || combined.contains("[ge]") || combined.contains("1tv") -> "Georgia"
            else -> "International"
        }
        return normalizeCountry(result)
    }

    private fun mapCountryNameToCode(name: String): String {
        val clean = name.trim().uppercase(Locale.ROOT)
        return when {
            clean.contains("AFGHANISTAN") -> "AF"
            clean.contains("ALBANIA") -> "AL"
            clean.contains("ALGERIA") -> "DZ"
            clean.contains("ARGENTINA") -> "AR"
            clean.contains("ARMENIA") -> "AM"
            clean.contains("AUSTRALIA") -> "AU"
            clean.contains("AUSTRIA") -> "AT"
            clean.contains("AZERBAIJAN") -> "AZ"
            clean.contains("BANGLADESH") -> "BD"
            clean.contains("BELARUS") -> "BY"
            clean.contains("BELGIUM") -> "BE"
            clean.contains("BOLIVIA") -> "BO"
            clean.contains("BOSNIA") -> "BA"
            clean.contains("BRAZIL") || clean.contains("BRASIL") -> "BR"
            clean.contains("BULGARIA") -> "BG"
            clean.contains("CANADA") -> "CA"
            clean.contains("CHILE") -> "CL"
            clean.contains("CHINA") -> "CN"
            clean.contains("COLOMBIA") -> "CO"
            clean.contains("COSTA RICA") -> "CR"
            clean.contains("CROATIA") -> "HR"
            clean.contains("CUBA") -> "CU"
            clean.contains("CYPRUS") -> "CY"
            clean.contains("CZECH") -> "CZ"
            clean.contains("DENMARK") -> "DK"
            clean.contains("DOMINICAN") -> "DO"
            clean.contains("ECUADOR") -> "EC"
            clean.contains("EGYPT") -> "EG"
            clean.contains("EL SALVADOR") -> "SV"
            clean.contains("ESTONIA") -> "EE"
            clean.contains("ETHIOPIA") -> "ET"
            clean.contains("FINLAND") -> "FI"
            clean.contains("FRANCE") -> "FR"
            clean.contains("GEORGIA") -> "GE"
            clean.contains("GERMANY") || clean.contains("DEUTSCHLAND") -> "DE"
            clean.contains("GHANA") -> "GH"
            clean.contains("GREECE") -> "GR"
            clean.contains("GUATEMALA") -> "GT"
            clean.contains("HONDURAS") -> "HN"
            clean.contains("HONG KONG") -> "HK"
            clean.contains("HUNGARY") -> "HU"
            clean.contains("ICELAND") -> "IS"
            clean.contains("INDIA") -> "IN"
            clean.contains("INDONESIA") -> "ID"
            clean.contains("IRAN") -> "IR"
            clean.contains("IRAQ") -> "IQ"
            clean.contains("IRELAND") -> "IE"
            clean.contains("ISRAEL") -> "IL"
            clean.contains("ITALY") || clean.contains("ITALIA") -> "IT"
            clean.contains("JAMAICA") -> "JM"
            clean.contains("JAPAN") -> "JP"
            clean.contains("JORDAN") -> "JO"
            clean.contains("KAZAKHSTAN") -> "KZ"
            clean.contains("KENYA") -> "KE"
            clean.contains("KUWAIT") -> "KW"
            clean.contains("KYRGYZSTAN") -> "KG"
            clean.contains("LATVIA") -> "LV"
            clean.contains("LEBANON") -> "LB"
            clean.contains("LIBYA") -> "LY"
            clean.contains("LITHUANIA") -> "LT"
            clean.contains("LUXEMBOURG") -> "LU"
            clean.contains("MACEDONIA") -> "MK"
            clean.contains("MALAYSIA") -> "MY"
            clean.contains("MALTA") -> "MT"
            clean.contains("MEXICO") || clean.contains("MÉXICO") -> "MX"
            clean.contains("MOLDOVA") -> "MD"
            clean.contains("MONACO") -> "MC"
            clean.contains("MONGOLIA") -> "MN"
            clean.contains("MONTENEGRO") -> "ME"
            clean.contains("MOROCCO") -> "MA"
            clean.contains("NEPAL") -> "NP"
            clean.contains("NETHERLANDS") || clean.contains("HOLLAND") -> "NL"
            clean.contains("NEW ZEALAND") -> "NZ"
            clean.contains("NICARAGUA") -> "NI"
            clean.contains("NIGERIA") -> "NG"
            clean.contains("NORWAY") -> "NO"
            clean.contains("OMAN") -> "OM"
            clean.contains("PAKISTAN") -> "PK"
            clean.contains("PALESTINE") -> "PS"
            clean.contains("PANAMA") -> "PA"
            clean.contains("PARAGUAY") -> "PY"
            clean.contains("PERU") || clean.contains("PERÚ") -> "PE"
            clean.contains("PHILIPPINES") -> "PH"
            clean.contains("POLAND") -> "PL"
            clean.contains("PORTUGAL") -> "PT"
            clean.contains("PUERTO RICO") -> "PR"
            clean.contains("QATAR") -> "QA"
            clean.contains("ROMANIA") -> "RO"
            clean.contains("RUSSIA") -> "RU"
            clean.contains("SAUDI") -> "SA"
            clean.contains("SENEGAL") -> "SN"
            clean.contains("SERBIA") -> "RS"
            clean.contains("SINGAPORE") -> "SG"
            clean.contains("SLOVAKIA") -> "SK"
            clean.contains("SLOVENIA") -> "SI"
            clean.contains("SOMALIA") -> "SO"
            clean.contains("SOUTH AFRICA") -> "ZA"
            clean.contains("SOUTH KOREA") || clean.contains("KOREA") -> "KR"
            clean.contains("SPAIN") || clean.contains("ESPAÑA") -> "ES"
            clean.contains("SRI LANKA") -> "LK"
            clean.contains("SUDAN") -> "SD"
            clean.contains("SWEDEN") -> "SE"
            clean.contains("SWITZERLAND") -> "CH"
            clean.contains("SYRIA") -> "SY"
            clean.contains("TAIWAN") -> "TW"
            clean.contains("TAJIKISTAN") -> "TJ"
            clean.contains("TANZANIA") -> "TZ"
            clean.contains("THAILAND") -> "TH"
            clean.contains("TUNISIA") -> "TN"
            clean.contains("TURKEY") || clean.contains("TÜRKIYE") || clean.contains("TURKIYE") -> "TR"
            clean.contains("TURKMENISTAN") -> "TM"
            clean.contains("UGANDA") -> "UG"
            clean.contains("UKRAINE") -> "UA"
            clean.contains("UNITED ARAB EMIRATES") || clean.contains("UAE") || clean.contains("EMIRATES") -> "AE"
            clean.contains("UNITED KINGDOM") || clean.contains("BRITAIN") -> "UK"
            clean.contains("UNITED STATES") || clean.contains("USA") -> "US"
            clean.contains("URUGUAY") -> "UY"
            clean.contains("UZBEKISTAN") -> "UZ"
            clean.contains("VENEZUELA") -> "VE"
            clean.contains("VIETNAM") -> "VN"
            clean.contains("YEMEN") -> "YE"
            clean.contains("ZAMBIA") -> "ZM"
            clean.contains("ZIMBABWE") -> "ZW"
            else -> ""
        }
    }

    private fun mapIsoCodeToCountry(code: String): String {
        return when (code.uppercase(Locale.ROOT)) {
            "AF", "AFG" -> "Afghanistan"
            "AL", "ALB" -> "Albania"
            "DZ", "DZA" -> "Algeria"
            "US", "USA" -> "USA"
            "UK", "GB", "GBR" -> "UK"
            "IN", "IND" -> "India"
            "CA", "CAN" -> "Canada"
            "AU", "AUS" -> "Australia"
            "DE", "DEU" -> "Germany"
            "FR", "FRA" -> "France"
            "ES", "ESP" -> "Spain"
            "IT", "ITA" -> "Italy"
            "BR", "BRA" -> "Brazil"
            "MX", "MEX" -> "Mexico"
            "AR", "ARG" -> "Argentina"
            "CL", "CHL" -> "Chile"
            "CO", "COL" -> "Colombia"
            "PE", "PER" -> "Peru"
            "JP", "JPN" -> "Japan"
            "KR", "KOR" -> "South Korea"
            "CN", "CHN" -> "China"
            "TR", "TUR" -> "Turkey"
            "RU", "RUS" -> "Russia"
            "UA", "UKR" -> "Ukraine"
            "SA", "SAU" -> "Saudi Arabia"
            "AE", "ARE" -> "UAE"
            "QA", "QAT" -> "Qatar"
            "EG", "EGY" -> "Egypt"
            "PK", "PAK" -> "Pakistan"
            "BD", "BGD" -> "Bangladesh"
            "ID", "IDN" -> "Indonesia"
            "PH", "PHL" -> "Philippines"
            "NG", "NGA" -> "Nigeria"
            "ZA", "ZAF" -> "South Africa"
            "NL", "NLD" -> "Netherlands"
            "CH", "CHE" -> "Switzerland"
            "AT", "AUT" -> "Austria"
            "BE", "BEL" -> "Belgium"
            "SE", "SWE" -> "Sweden"
            "NO", "NOR" -> "Norway"
            "DK", "DNK" -> "Denmark"
            "FI", "FIN" -> "Finland"
            "PL", "POL" -> "Poland"
            "GR", "GRC" -> "Greece"
            "PT", "PRT" -> "Portugal"
            "IE", "IRL" -> "Ireland"
            "NZ", "NZL" -> "New Zealand"
            "SG", "SGP" -> "Singapore"
            "MY", "MYS" -> "Malaysia"
            "TH", "THA" -> "Thailand"
            "VN", "VNM" -> "Vietnam"
            "IL", "ISR" -> "Israel"
            "MA", "MAR" -> "Morocco"
            "GE", "GEO" -> "Georgia"
            "IQ", "IRQ" -> "Iraq"
            "JO", "JOR" -> "Jordan"
            "LB", "LBN" -> "Lebanon"
            "KW", "KWT" -> "Kuwait"
            "OM", "OMN" -> "Oman"
            "SY", "SYR" -> "Syria"
            "YE", "YEM" -> "Yemen"
            "LY", "LBY" -> "Libya"
            "TN", "TUN" -> "Tunisia"
            "SD", "SDN" -> "Sudan"
            "BA", "BIH" -> "Bosnia"
            "HR", "HRV" -> "Croatia"
            "RS", "SRB" -> "Serbia"
            "SI", "SVN" -> "Slovenia"
            "MK", "MKD" -> "Macedonia"
            "BG", "BGR" -> "Bulgaria"
            "RO", "ROU" -> "Romania"
            "CZ", "CZE" -> "Czech Republic"
            "SK", "SVK" -> "Slovakia"
            "HU", "HUN" -> "Hungary"
            "EE", "EST" -> "Estonia"
            "LV", "LVA" -> "Latvia"
            "LT", "LTU" -> "Lithuania"
            "BY", "BLR" -> "Belarus"
            "MD", "MDA" -> "Moldova"
            "AM", "ARM" -> "Armenia"
            "AZ", "AZE" -> "Azerbaijan"
            "KZ", "KAZ" -> "Kazakhstan"
            "UZ", "UZB" -> "Uzbekistan"
            "TM", "TKM" -> "Turkmenistan"
            "KG", "KGZ" -> "Kyrgyzstan"
            "TJ", "TJK" -> "Tajikistan"
            "MN", "MNG" -> "Mongolia"
            "NP", "NPL" -> "Nepal"
            "LK", "LKA" -> "Sri Lanka"
            "KH", "KHM" -> "Cambodia"
            "LA", "LAO" -> "Laos"
            "MM", "MMR" -> "Myanmar"
            "IR", "IRN" -> "Iran"
            "ET", "ETH" -> "Ethiopia"
            "KE", "KEN" -> "Kenya"
            "TZ", "TZA" -> "Tanzania"
            "UG", "UGA" -> "Uganda"
            "GH", "GHA" -> "Ghana"
            "SN", "SEN" -> "Senegal"
            "CI", "CIV" -> "Ivory Coast"
            "CM", "CMR" -> "Cameroon"
            "CU", "CUB" -> "Cuba"
            "DO", "DOM" -> "Dominican Republic"
            "PR", "PRI" -> "Puerto Rico"
            "VE", "VEN" -> "Venezuela"
            "EC", "ECU" -> "Ecuador"
            "BO", "BOL" -> "Bolivia"
            "PY", "PRY" -> "Paraguay"
            "UY", "URY" -> "Uruguay"
            "GT", "GTM" -> "Guatemala"
            "HN", "HND" -> "Honduras"
            "SV", "SLV" -> "El Salvador"
            "NI", "NIC" -> "Nicaragua"
            "CR", "CRI" -> "Costa Rica"
            "PA", "PAN" -> "Panama"
            "JM", "JAM" -> "Jamaica"
            "GLOBAL", "INT", "INTERNATIONAL" -> "International"
            else -> if (code.length in 2..3) {
                val display = Locale.Builder().setRegion(code.uppercase(Locale.ROOT)).build().getDisplayCountry(Locale.US)
                if (display.isNotBlank() && display != code.uppercase(Locale.ROOT)) display else ""
            } else ""
        }
    }

    private fun mapToStandardGenre(groupTitle: String, title: String = "", tvgId: String = ""): String {
        val baseTvgId = if (tvgId.contains('@')) tvgId.substringBefore('@').trim() else tvgId.trim()
        val titleLower = title.lowercase(Locale.ROOT)
        val tvgIdLower = baseTvgId.lowercase(Locale.ROOT)

        if (titleLower.contains("&tv") || titleLower.contains("andtv") || tvgIdLower.contains("andtv")) {
            return "Entertainment"
        }

        val segments = groupTitle.split(";", ",", "/").map { it.trim() }.filter { it.isNotBlank() }

        val mappedGenres = mutableListOf<String>()
        for (segment in segments) {
            val segLower = segment.lowercase(Locale.ROOT)
            val genre = when {
                segLower.contains("adult") || segLower.contains("xxx") || segLower.contains("18+") -> "Adult (18+)"
                segLower == "news" || segLower.contains("news") || segLower.contains("noticias") || segLower.contains("nachrichten") -> "News"
                segLower == "sports" || segLower.contains("sport") || segLower.contains("deporte") -> "Sports"
                segLower == "movies" || segLower.contains("movie") || segLower.contains("cinema") || segLower.contains("cine") || segLower.contains("film") -> "Movies"
                segLower == "series" || segLower.contains("series") || segLower.contains("drama") || segLower.contains("telenovela") -> "Series & Drama"
                segLower == "music" || segLower.contains("music") || segLower.contains("radio") -> "Music & Radio"
                segLower == "kids" || segLower.contains("kid") || segLower.contains("anim") || segLower.contains("cartoon") -> "Kids & Animation"
                segLower == "documentary" || segLower.contains("doc") || segLower.contains("history") -> "Documentary"
                segLower == "food" || segLower.contains("food") || segLower.contains("cook") -> "Cooking & Food"
                segLower == "travel" || segLower.contains("travel") || segLower.contains("outdoor") -> "Travel & Outdoors"
                segLower == "comedy" || segLower.contains("comedy") -> "Comedy"
                segLower == "science" || segLower.contains("sci") || segLower.contains("tech") -> "Science & Tech"
                segLower == "education" || segLower.contains("educat") || segLower.contains("culture") -> "Education & Culture"
                segLower == "business" || segLower.contains("business") || segLower.contains("financ") -> "Business & Finance"
                segLower == "gaming" || segLower.contains("gaming") || segLower.contains("esport") -> "Gaming & Esports"
                segLower == "religious" || segLower.contains("relig") || segLower.contains("spiritual") -> "Religious & Spiritual"
                segLower == "lifestyle" || segLower.contains("lifestyle") || segLower.contains("fashion") -> "Lifestyle"
                segLower == "regional" || segLower.contains("regional") || segLower.contains("local") -> "Regional & Local"
                segLower == "classic" || segLower.contains("classic") || segLower.contains("retro") -> "Classic & Retro"
                segLower == "entertainment" || segLower.contains("entertainment") || segLower.contains("variety") -> "Entertainment"
                else -> ""
            }
            if (genre.isNotEmpty() && !mappedGenres.contains(genre)) {
                mappedGenres.add(genre)
            }
        }
        if (mappedGenres.isNotEmpty()) {
            return mappedGenres.first()
        }

        val combined = "$groupTitle $title $baseTvgId".lowercase(Locale.ROOT)
        return when {
            combined.contains("adult") || combined.contains("xxx") || combined.contains("18+") -> "Adult (18+)"
            combined.contains("news") || combined.contains("noticias") || combined.contains("aaj tak") || combined.contains("ndtv") || combined.contains("wion") -> "News"
            combined.contains("sport") || combined.contains("deporte") || combined.contains("espn") || combined.contains("eurosport") -> "Sports"
            combined.contains("movie") || combined.contains("cinema") || combined.contains("cine") || combined.contains("film") || combined.contains("hbo") -> "Movies"
            combined.contains("series") || combined.contains("serie") || combined.contains("drama") -> "Series & Drama"
            combined.contains("music") || combined.contains("radio") || combined.contains("mtv") -> "Music & Radio"
            combined.contains("kid") || combined.contains("anim") || combined.contains("cartoon") || combined.contains("disney") || combined.contains("nick") -> "Kids & Animation"
            combined.contains("doc") || combined.contains("history") || combined.contains("discovery") || combined.contains("national geographic") -> "Documentary"
            combined.contains("food") || combined.contains("cook") -> "Cooking & Food"
            combined.contains("travel") || combined.contains("outdoor") -> "Travel & Outdoors"
            combined.contains("comedy") || combined.contains("humor") -> "Comedy"
            combined.contains("sci") || combined.contains("tech") || combined.contains("nasa") -> "Science & Tech"
            combined.contains("educat") || combined.contains("culture") -> "Education & Culture"
            combined.contains("business") || combined.contains("financ") || combined.contains("bloomberg") || combined.contains("cnbc") -> "Business & Finance"
            combined.contains("gaming") || combined.contains("esport") -> "Gaming & Esports"
            combined.contains("relig") || combined.contains("spiritual") || combined.contains("bhakti") -> "Religious & Spiritual"
            combined.contains("lifestyle") || combined.contains("fashion") -> "Lifestyle"
            combined.contains("regional") || combined.contains("local") -> "Regional & Local"
            combined.contains("classic") || combined.contains("retro") -> "Classic & Retro"
            combined.contains("entertainment") || combined.contains("variety") || combined.contains("&tv") || combined.contains("andtv") -> "Entertainment"
            else -> {
                val primary = segments.firstOrNull() ?: "General"
                toTitleCase(primary)
            }
        }
    }

    private fun toTitleCase(input: String): String {
        if (input.isBlank()) return "General"
        return input.split(" ").joinToString(" ") { word ->
            word.lowercase(Locale.ROOT).replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
        }
    }

    private fun saveCachedChannels(channels: List<Channel>) {
        try {
            val target = cacheFile
            val tempFile = File(target.parentFile, "${target.name}.tmp")
            BufferedWriter(OutputStreamWriter(FileOutputStream(tempFile), Charsets.UTF_8)).use { writer ->
                for ((id, name, streamUrl, logoUrl, genre, country, language, isLocked, isFavorite, resolution, isAdultOrRestricted, description, httpUserAgent, httpReferrer) in channels) {
                    val obj = org.json.JSONObject()
                    obj.put("id", id)
                    obj.put("name", decodeHtmlEntities(name))
                    obj.put("streamUrl", streamUrl)
                    obj.put("logoUrl", logoUrl ?: "")
                    obj.put("genre", genre)
                    obj.put("country", normalizeCountry(country))
                    obj.put("language", language)
                    obj.put("isLocked", isLocked)
                    obj.put("isFavorite", isFavorite)
                    obj.put("resolution", resolution)
                    obj.put("isAdultOrRestricted", isAdultOrRestricted)
                    obj.put("description", description)
                    obj.put("httpUserAgent", httpUserAgent ?: "")
                    obj.put("httpReferrer", httpReferrer ?: "")
                    writer.write(obj.toString())
                    writer.newLine()
                }
            }
            if (tempFile.exists()) {
                if (target.exists()) target.delete()
                tempFile.renameTo(target)
            }
        } catch (e: Exception) {
            prefs.edit { remove("cached_channels_json") }
            Log.e("PlaylistRepo", "Failed to cache channels", e)
        }
    }

    private fun loadCachedChannels(): List<Channel> {
        val file = cacheFile
        if (!file.exists() || file.length() <= 0) return emptyList()
        val cached = ArrayList<Channel>(15000)
        try {
            BufferedReader(InputStreamReader(FileInputStream(file), Charsets.UTF_8), 32 * 1024).use { reader ->
                var line = reader.readLine()
                while (line != null) {
                    if (line.isNotBlank()) {
                        val obj = org.json.JSONObject(line)
                        cached.add(
                            Channel(
                                id = obj.optString("id", ""),
                                name = decodeHtmlEntities(obj.optString("name", "")),
                                streamUrl = obj.optString("streamUrl", ""),
                                logoUrl = obj.optString("logoUrl", "").takeIf { it.isNotEmpty() },
                                genre = obj.optString("genre", "General"),
                                country = normalizeCountry(obj.optString("country", "International")),
                                language = obj.optString("language", "Multi-Language"),
                                isLocked = obj.optBoolean("isLocked", false),
                                isFavorite = obj.optBoolean("isFavorite", false),
                                resolution = obj.optString("resolution", "1080p"),
                                isAdultOrRestricted = obj.optBoolean("isAdultOrRestricted", false),
                                description = obj.optString("description", ""),
                                httpUserAgent = obj.optString("httpUserAgent", "").takeIf { it.isNotEmpty() },
                                httpReferrer = obj.optString("httpReferrer", "").takeIf { it.isNotEmpty() },
                            ),
                        )
                    }
                    line = reader.readLine()
                }
            }
        } catch (e: Exception) {
            Log.w("PlaylistRepo", "Failed to read cached channels: ${e.message}")
        }
        return cached
    }

    private fun normalizeUrlForDeduplication(url: String): String {
        val clean = url.trim().lowercase(Locale.ROOT)
        val withoutScheme = if (clean.contains("://")) clean.substringAfter("://") else clean
        return withoutScheme.trimEnd('/')
    }

    private fun normalizeNameForDeduplication(name: String): String {
        val decoded = decodeHtmlEntities(name)
        return decoded.lowercase(Locale.ROOT)
            .replace("&", "and")
            .replace("+", "plus")
            .replace(Regex("[^a-z0-9]"), "")
    }

    private fun mergeChannels(curated: List<Channel>, parsed: List<Channel>): List<Channel> {
        val channelMap = LinkedHashMap<String, Channel>(curated.size + parsed.size)

        fun getKey(channel: Channel): String {
            val normUrl = normalizeUrlForDeduplication(channel.streamUrl)
            return if (normUrl.isNotBlank()) {
                "url:$normUrl"
            } else {
                "id:${channel.id.lowercase(Locale.ROOT)}"
            }
        }

        fun mergeTwo(c1: Channel, c2: Channel): Channel {
            val country1 = normalizeCountry(c1.country)
            val country2 = normalizeCountry(c2.country)
            val finalCountry = when {
                country1.isNotBlank() && country1 != "International" -> country1
                country2.isNotBlank() && country2 != "International" -> country2
                else -> "International"
            }

            val finalGenre = when {
                c1.genre != "General" && c1.genre != "News" -> c1.genre
                c2.genre != "General" && c2.genre != "News" -> c2.genre
                c1.genre == "News" -> c1.genre
                else -> c2.genre
            }

            val finalLanguage = when {
                c1.language.isNotBlank() && c1.language != "Multi-Language" -> c1.language
                c2.language.isNotBlank() && c2.language != "Multi-Language" -> c2.language
                else -> "Multi-Language"
            }

            val c1UrlValid = c1.streamUrl.startsWith("http", ignoreCase = true) && !c1.streamUrl.contains("dummy") && !c1.streamUrl.contains("example.com")
            val c2UrlValid = c2.streamUrl.startsWith("http", ignoreCase = true) && !c2.streamUrl.contains("dummy") && !c2.streamUrl.contains("example.com")
            val finalUrl = if (c1UrlValid) c1.streamUrl else if (c2UrlValid) c2.streamUrl else c1.streamUrl

            val finalName = decodeHtmlEntities(if (c1.name.isNotBlank() && !c1.name.contains("&amp;")) c1.name else c2.name)

            return c1.copy(
                name = finalName,
                streamUrl = finalUrl,
                genre = finalGenre,
                country = finalCountry,
                language = finalLanguage,
                logoUrl = c1.logoUrl?.takeIf { it.isNotEmpty() } ?: c2.logoUrl?.takeIf { it.isNotEmpty() },
                httpUserAgent = c1.httpUserAgent?.takeIf { it.isNotEmpty() } ?: c2.httpUserAgent?.takeIf { it.isNotEmpty() },
                httpReferrer = c1.httpReferrer?.takeIf { it.isNotEmpty() } ?: c2.httpReferrer?.takeIf { it.isNotEmpty() },
            )
        }

        for (channel in curated) {
            val key = getKey(channel)
            val existing = channelMap[key]
            if (existing == null) {
                channelMap[key] = channel.copy(name = decodeHtmlEntities(channel.name), country = normalizeCountry(channel.country))
            } else {
                channelMap[key] = mergeTwo(existing, channel)
            }
        }

        for (channel in parsed) {
            val key = getKey(channel)
            val existing = channelMap[key]
            if (existing == null) {
                channelMap[key] = channel.copy(name = decodeHtmlEntities(channel.name), country = normalizeCountry(channel.country))
            } else {
                channelMap[key] = mergeTwo(existing, channel)
            }
        }

        return channelMap.values.toList()
    }

    fun getCuratedChannels(): List<Channel> {
        return listOf(
            Channel(
                id = "france24_english",
                name = "France 24 English",
                streamUrl = "https://live.france24.com/hls/live/2037218-b/F24_EN_HI_HLS/master_5000.m3u8",
                logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/6/65/France_24_logo.svg/320px-France_24_logo.svg.png",
                genre = "News",
                country = normalizeCountry("FR"),
                language = "English",
                resolution = "1080p FHD",
                description = "International news 24/7 in English from Paris covering world politics, economy, and culture",
            ),
            Channel(
                id = "sky_news_live",
                name = "Sky News Live HD",
                streamUrl = "https://skynewsau-live.akamaized.net/hls/live/2002689/skynewsau-extra1/master.m3u8",
                logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/d/d2/Sky_News_2018.svg/320px-Sky_News_2018.svg.png",
                genre = "News",
                country = normalizeCountry("UK"),
                language = "English",
                resolution = "1080p FHD",
                description = "Live breaking international news, political interviews, and round-the-clock investigative journalism",
            ),
            Channel(
                id = "bloomberg_tv",
                name = "Bloomberg TV Live",
                streamUrl = "https://bloomberg.com/media-manifest/streams/us.m3u8",
                logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/5/56/Bloomberg_Television_logo.svg/320px-Bloomberg_Television_logo.svg.png",
                genre = "News",
                country = normalizeCountry("US"),
                language = "English",
                resolution = "1080p FHD",
                description = "Global financial markets, Wall Street indices, business news, and executive interviews",
            ),
            Channel(
                id = "trt_world_global",
                name = "TRT World HD",
                streamUrl = "https://tv-trtworld.medya.trt.com.tr/master.m3u8",
                logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/c/cd/TRT_World_logo.svg/320px-TRT_World_logo.svg.png",
                genre = "News",
                country = normalizeCountry("TR"),
                language = "English",
                resolution = "1080p FHD",
                description = "International news channel broadcasting in English with human-centered global storytelling",
            ),
            Channel(
                id = "cgtn_english",
                name = "CGTN English Live",
                streamUrl = "https://news.cgtn.com/resource/live/english/cgtn-news.m3u8",
                logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/3/30/CGTN_logo.svg/320px-CGTN_logo.svg.png",
                genre = "News",
                country = normalizeCountry("GLOBAL"),
                language = "English",
                resolution = "1080p FHD",
                description = "Global news television network providing news, current affairs, and comprehensive world coverage",
            ),
            Channel(
                id = "aljazeera_arabic",
                name = "Al Jazeera Arabic",
                streamUrl = "https://live-hls-web-aja.getaj.net/AJA/index.m3u8",
                logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/b/b5/Al_Jazeera_Arabic_logo.svg/320px-Al_Jazeera_Arabic_logo.svg.png",
                genre = "News",
                country = normalizeCountry("QA"),
                language = "Arabic",
                resolution = "1080p FHD",
                description = "Leading Arab world news broadcaster with live coverage, political debates, and regional updates",
            ),
            Channel(
                id = "aljazeera_mubasher",
                name = "Al Jazeera Mubasher",
                streamUrl = "https://live-hls-web-ajm.getaj.net/AJM/index.m3u8",
                logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/b/b5/Al_Jazeera_Arabic_logo.svg/320px-Al_Jazeera_Arabic_logo.svg.png",
                genre = "News",
                country = normalizeCountry("QA"),
                language = "Arabic",
                resolution = "1080p FHD",
                description = "Live unedited public conferences, parliament debates, and breaking press briefings",
            ),
            Channel(
                id = "dw_news_english",
                name = "DW News English",
                streamUrl = "https://dwamdstream102.akamaized.net/hls/live/2015525/dwstream102/index.m3u8",
                logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/7/75/Deutsche_Welle_symbol_2012.svg/320px-Deutsche_Welle_symbol_2012.svg.png",
                genre = "News",
                country = normalizeCountry("DE"),
                language = "English",
                resolution = "1080p FHD",
                description = "German international public broadcaster delivering global breaking news, business, and analysis",
            ),
            Channel(
                id = "france24_french",
                name = "France 24 Français",
                streamUrl = "https://live.france24.com/hls/live/2037179-b/F24_FR_HI_HLS/master_5000.m3u8",
                logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/6/65/France_24_logo.svg/320px-France_24_logo.svg.png",
                genre = "News",
                country = normalizeCountry("FR"),
                language = "French",
                resolution = "1080p FHD",
                description = "Le journal télévisé international en continu, débats et reportages en langue française",
            ),
            Channel(
                id = "france24_spanish",
                name = "France 24 Español",
                streamUrl = "https://live.france24.com/hls/live/2037180-b/F24_ES_HI_HLS/master_5000.m3u8",
                logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/6/65/France_24_logo.svg/320px-France_24_logo.svg.png",
                genre = "News",
                country = normalizeCountry("ES"),
                language = "Spanish",
                resolution = "1080p FHD",
                description = "Noticias internacionales en español desde París, análisis económico y cultural de América Latina",
            ),
            Channel(
                id = "al_arabiya_news",
                name = "Al Arabiya HD",
                streamUrl = "https://live.alarabiya.net/hls/live/2016550/alarabiya/master.m3u8",
                logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/4/4b/Al_Arabiya_Logo.svg/320px-Al_Arabiya_Logo.svg.png",
                genre = "News",
                country = normalizeCountry("AE"),
                language = "Arabic",
                resolution = "1080p FHD",
                description = "Middle East news television network broadcasting breaking news and financial updates",
            ),
            Channel(
                id = "trt_haber_turkey",
                name = "TRT Haber",
                streamUrl = "https://tv-trthaber.medya.trt.com.tr/master.m3u8",
                logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/3/3a/TRT_Haber_logo.svg/320px-TRT_Haber_logo.svg.png",
                genre = "News",
                country = normalizeCountry("TR"),
                language = "Turkish",
                resolution = "1080p FHD",
                description = "Turkish state news broadcaster delivering 24-hour news, analysis, and current affairs",
            ),
            Channel(
                id = "trt_spor_turkey",
                name = "TRT Spor Live",
                streamUrl = "https://tv-trtspor.medya.trt.com.tr/master.m3u8",
                logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/8/87/TRT_Spor_logo.svg/320px-TRT_Spor_logo.svg.png",
                genre = "Sports",
                country = normalizeCountry("TR"),
                language = "Turkish",
                resolution = "1080p FHD",
                description = "Live football, basketball, athletics, and international sports tournaments",
            ),
            Channel(
                id = "trt_belgesel_hd",
                name = "TRT Belgesel Documentary",
                streamUrl = "https://tv-trtbelgesel.medya.trt.com.tr/master.m3u8",
                logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/9/9f/TRT_Belgesel_logo.svg/320px-TRT_Belgesel_logo.svg.png",
                genre = "Documentary",
                country = normalizeCountry("TR"),
                language = "Turkish",
                resolution = "1080p FHD",
                description = "Nature, history, science, human culture, and geography documentary television",
            ),
            Channel(
                id = "abc_australia_live",
                name = "ABC Australia HD",
                streamUrl = "https://abclivestrg-i.akamaihd.net/hls/live/2023509/abcaustralia/master.m3u8",
                logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/b/b8/ABC_2021_logo.svg/320px-ABC_2021_logo.svg.png",
                genre = "News",
                country = normalizeCountry("AU"),
                language = "English",
                resolution = "1080p FHD",
                description = "Australia's international public broadcaster covering Asia-Pacific news, politics, and culture",
            ),
            Channel(
                id = "georgian_tv1",
                name = "1TV Georgia",
                streamUrl = "https://livetv.gpb.ge/hls/1tv.m3u8",
                logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/7/77/1TV_Georgia_Logo.svg/320px-1TV_Georgia_Logo.svg.png",
                genre = "News",
                country = normalizeCountry("GE"),
                language = "Georgian",
                resolution = "1080p FHD",
                description = "Public Broadcaster of Georgia broadcasting news, entertainment, and national sports",
            ),
            Channel(
                id = "georgian_tv2",
                name = "2TV Georgia Sports & Culture",
                streamUrl = "https://livetv.gpb.ge/hls/2tv.m3u8",
                logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/7/77/1TV_Georgia_Logo.svg/320px-1TV_Georgia_Logo.svg.png",
                genre = "Sports",
                country = normalizeCountry("GE"),
                language = "Georgian",
                resolution = "1080p FHD",
                description = "Parliamentary debates, sports events, and educational programming from Tbilisi",
            ),
            Channel(
                id = "redbull_tv",
                name = "Red Bull TV Live",
                streamUrl = "https://rbmn-live.akamaized.net/hls/live/590964/BoRB-AT/master.m3u8",
                logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/9/94/Red_Bull_TV_logo.svg/320px-Red_Bull_TV_logo.svg.png",
                genre = "Sports",
                country = normalizeCountry("AT"),
                language = "English",
                resolution = "1080p FHD",
                description = "Extreme sports, Formula 1 racing, mountain biking, esports competitions, and music festivals",
            ),
            Channel(
                id = "nasa_tv_hd",
                name = "NASA TV HD",
                streamUrl = "https://ntv1.akamaized.net/hls/live/2014075/NASA-NTV1-HLS/master.m3u8",
                logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/e/e5/NASA_logo.svg/320px-NASA_logo.svg.png",
                genre = "Science & Tech",
                country = normalizeCountry("US"),
                language = "English",
                resolution = "1080p FHD",
                description = "Live space shuttle missions, International Space Station spacewalks, rocket launches, and astrophysics",
            ),
            Channel(
                id = "nasa_tv_public",
                name = "NASA TV Education",
                streamUrl = "https://ntv2.akamaized.net/hls/live/2014076/NASA-NTV2-HLS/master.m3u8",
                logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/e/e5/NASA_logo.svg/320px-NASA_logo.svg.png",
                genre = "Education & Culture",
                country = normalizeCountry("US"),
                language = "English",
                resolution = "1080p FHD",
                description = "Educational programming, planetary exploration, Mars Rover feeds, and space agency documentaries",
            ),
            Channel(
                id = "euronews_english",
                name = "Euronews English",
                streamUrl = "https://euronews-euronews-live-en-fast-m3u8.fast.euronews.com/playlist.m3u8",
                logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/d/d4/Euronews_2016_logo.svg/320px-Euronews_2016_logo.svg.png",
                genre = "News",
                country = normalizeCountry("GLOBAL"),
                language = "English",
                resolution = "1080p FHD",
                description = "Pan-European news network broadcasting international perspective, European politics, and world affairs",
            ),
            Channel(
                id = "euronews_french",
                name = "Euronews Français",
                streamUrl = "https://euronews-euronews-live-fr-fast-m3u8.fast.euronews.com/playlist.m3u8",
                logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/d/d4/Euronews_2016_logo.svg/320px-Euronews_2016_logo.svg.png",
                genre = "News",
                country = normalizeCountry("EU"),
                language = "French",
                resolution = "1080p FHD",
                description = "L'actualité européenne et internationale en direct avec un point de vue multilingue",
            ),
            Channel(
                id = "pbs_kids_us",
                name = "PBS Kids Channel",
                streamUrl = "https://pbskids-live.pbs.org/out/v1/5c9b74057e0347898857cfb1990c0ef0/index.m3u8",
                logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/7/7b/PBS_Kids_logo.svg/320px-PBS_Kids_logo.svg.png",
                genre = "Kids & Animation",
                country = normalizeCountry("US"),
                language = "English",
                resolution = "1080p FHD",
                description = "Trusted educational children's television, animated shows, and learning adventures",
            ),
            Channel(
                id = "dd_news_india",
                name = "DD News HD",
                streamUrl = "https://ddindia.akamaized.net/hls/live/2019481/ddindia/master.m3u8",
                logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/c/c9/DD_News_Logo.png/320px-DD_News_Logo.png",
                genre = "News",
                country = normalizeCountry("IN"),
                language = "Hindi",
                resolution = "1080p FHD",
                description = "India's national public service news broadcaster with government updates and nationwide news",
            ),
            Channel(
                id = "aaj_tak_india",
                name = "Aaj Tak HD",
                streamUrl = "https://aajtaklive-amd.akamaized.net/hls/live/2014416/aajtak/aajtaklive/master.m3u8",
                logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/2/2a/Aaj_Tak_logo.svg/320px-Aaj_Tak_logo.svg.png",
                genre = "News",
                country = normalizeCountry("IN"),
                language = "Hindi",
                resolution = "1080p FHD",
                description = "India's leading Hindi breaking news channel with live politics, debate, and ground reports",
            ),
            Channel(
                id = "wion_news_india",
                name = "WION News HD",
                streamUrl = "https://wion-live-stream.akamaized.net/hls/live/2034503/wion/master.m3u8",
                logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/a/a2/WION_logo.png/320px-WION_logo.png",
                genre = "News",
                country = normalizeCountry("IN"),
                language = "English",
                resolution = "1080p FHD",
                description = "Global news channel from India presenting international news, geopolitics, and world analysis in English",
            ),
            Channel(
                id = "ndtv_india",
                name = "NDTV India",
                streamUrl = "https://ndtvindia-lh.akamaihd.net/i/ndtvindia_1@525997/master.m3u8",
                logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/b/b8/NDTV_logo.svg/320px-NDTV_logo.svg.png",
                genre = "News",
                country = normalizeCountry("IN"),
                language = "Hindi",
                resolution = "1080p FHD",
                description = "Comprehensive Indian politics, investigative news stories, and live parliamentary coverage",
            ),
            Channel(
                id = "andtv_hd",
                name = "&TV",
                streamUrl = "https://andtvlive.akamaized.net/hls/live/2034505/andtv/master.m3u8",
                logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/6/66/%26TV_Logo.png/320px-%26TV_Logo.png",
                genre = "Entertainment",
                country = normalizeCountry("IN"),
                language = "Hindi",
                resolution = "1080p FHD",
                description = "Hindi general entertainment channel featuring popular TV dramas, reality shows, and movies",
            ),
        )
    }
}
