# StreamPulse TV — Google Play Store Listing & Metadata Package

---

## 1. App Identity & Technical Details

| Field                                         | Value                                                                                              |
| :-------------------------------------------- | :------------------------------------------------------------------------------------------------- |
| **App Name (Play Store Title, max 30 chars)** | `StreamPulse TV: Live IPTV` *(25 characters)*                                                      |
| **Alternative Title (exact brand)**           | `StreamPulse TV` *(14 characters)*                                                                 |
| **Package Name / Application ID**             | `com.stratatechlabs.streamtv`                                                                      |
| **Developer Name**                            | Strata Tech Lab                                                                                    |
| **Developer Store Page**                      | `https://play.google.com/store/apps/developer?id=Strata+tech+lab`                                  |
| **Version Name / Code**                       | `1.0.0` (Version Code `1`)                                                                         |
| **Minimum Android Version**                   | Android 7.0 Nougat (`minSdk = 24`)                                                                 |
| **Target / Compile SDK**                      | Android API `37`                                                                                   |
| **Supported ABIs**                            | `arm64-v8a`, `armeabi-v7a`                                                                         |
| **Primary Category**                          | Entertainment *(or Video Players & Editors)*                                                       |
| **Suggested Tags**                            | Live TV, IPTV Player, Streaming, Media Player, News & Sports                                       |
| **Pricing & Monetization**                    | Free · Contains Ads (Google AdMob: App Open, Native, Interstitial, Rewarded) · No In-App Purchases |
| **In-App Interface Languages**                | 83 languages (including RTL support for Arabic, Urdu, Persian, Hebrew, Pashto, Sindhi)             |

---

## 2. Short Description (Max 80 Characters)

> **78 characters:**
> `Watch 12,000+ live global TV channels in HD with PiP, casting & parental lock.`

*(Alternative — 75 characters):*
> `Stream 12,000+ live worldwide TV channels with HD playback, PiP & 83 langs.`

---

## 3. Full Description (Google Play Store — ~3,150 Characters, Limit: 4,000)

```text
StreamPulse TV brings over 12,000 live worldwide TV channels right to your Android phone or tablet in one fast, minimalist, and reliable streaming player.

Whether you want breaking international news, live sports, movies, music, documentaries, science, kids' programming, or regional broadcasts from 50+ countries, StreamPulse TV organizes global public live streams into a clean, responsive interface that launches directly into smooth HD playback.

KEY FEATURES

• 12,000+ Worldwide Live Channels
Browse and watch curated global broadcasts across 20+ categories—including News, Sports, Movies, Series & Drama, Entertainment, Music & Radio, Kids & Animation, Documentary, Science & Tech, Business & Finance, Food, Travel, Gaming, Education, Comedy, Lifestyle, and Regional TV.

• Powerful Media3 / ExoPlayer + FFmpeg Engine
Built on AndroidX Media3 (ExoPlayer) with NextLib FFmpeg decoder extensions for broad compatibility across HLS (.m3u8), DASH (.mpd), SmoothStreaming, RTMP, RTSP, and direct HTTP/HTTPS streams. Includes automatic error recovery and hardware/software codec fallback.

• Fullscreen Landscape Player & Smart Controls
- Adaptive Bitrate (Auto), High Quality (1080p HD), Data Saver (480p), and Audio-Only playback modes
- Aspect ratio controls: Auto Device, 16:9 Fit, Crop/Fill, Stretch, and 4:3 Standard
- Swipe gestures for brightness and volume, pinch-to-zoom, audio boost, screen lock, sleep timer, and instant next/previous channel switching
- Multi-track audio selection and customizable subtitles

• Picture-in-Picture (PiP) & Mini Player
Keep watching your live broadcast in a floating Picture-in-Picture window while multitasking in other apps, or collapse streams into an unobtrusive Mini Player while browsing channels.

• Screen Casting
Easily cast your device screen to a Smart TV or wireless display directly from the app bar or video player.

• Instant Search & Deep Filtering
Find any channel in milliseconds using full-screen search with trending keywords, quick genre chips, A–Z / Z–A sorting, Live/Offline status badges, and filters by 50+ countries/regions, 83 languages, and topic subcategories.

• Favorites & Viewing History
Star your favorite channels for instant access, filter favorites by genre, and pick up right where you left off with Recently Watched history stored privately on your device.

• Family Profiles & Parental Controls
Create dedicated profiles—including Kid-Safe mode—protect sensitive settings and individual channels with a customizable 4-digit Parental PIN, toggle the 18+ Content Filter, and review local parental activity logs.

• 83 Interface Languages & 3 Minimalist Themes
Switch instantly between Simple Slate, Simple Dark, and Simple Light themes, and navigate the app in 83 languages with full right-to-left (RTL) layout support.

• Auto-Updating Channel Feed & Lightweight Cache
Playlists refresh automatically every 24 hours (or on demand in Settings) with a compact 25 MB image cache and one-tap cache clearing.

DISCLAIMER
StreamPulse TV is a media player and directory aggregator for publicly available, free-to-air online broadcasts and user-accessible M3U playlists. StreamPulse TV does not host, upload, or broadcast any media content itself. Channel availability and stream quality depend on the respective third-party broadcasters.
```

---

## 4. What's New / Release Notes (`v1.0.0`, Max 500 Characters)

```text
Welcome to StreamPulse TV v1.0.0!
• Stream 12,000+ live global channels across 20+ genres & 50+ countries
• Smooth Media3 ExoPlayer + FFmpeg playback (HLS, DASH, RTMP, RTSP)
• Picture-in-Picture (PiP), Mini Player & Screen Cast support
• Instant full-screen search, favorites & viewing history
• Multi-user profiles, 18+ content filter & 4-digit Parental PIN locks
• 3 clean themes (Slate, Dark, Light) and 83 interface languages
```
*(442 characters)*

---

## 5. Visual Assets Inventory (Saved in `store-assets/`)

### App Icon & Promotional Banners
| Asset                                              | File Path                                                  | Dimensions                     | Purpose                                                  |
| :------------------------------------------------- | :--------------------------------------------------------- | :----------------------------- | :------------------------------------------------------- |
| **Play Store High-Res Icon**                       | `store-assets/icon_512x512.png`                            | `512 × 512 px` (PNG, 285 KB)   | Google Play Console App Icon (exact 512×512 requirement) |
| **Website / Retina App Icon**                      | `store-assets/icon_1024x1024.png`                          | `1024 × 1024 px` (PNG, 960 KB) | Website hero logo, Apple Touch Icon / favicon source     |
| **Play Store Feature Graphic (Rectangular Image)** | `store-assets/feature_graphic_1024x500.png`                | `1024 × 500 px` (PNG, 225 KB)  | Google Play Console Feature Graphic & top store banner   |
| **Website Open Graph / Social Banner**             | `store-assets/og_banner_1200x630.png`                      | `1200 × 630 px` (PNG, 290 KB)  | Website `og:image`, Twitter/X card, social previews      |
| **Original App Launcher Source**                   | `app/src/main/res/drawable/gold_tv_icon_1793366696144.jpg` | Source artwork                 | Adaptive launcher foreground icon                        |

### Captured App Screenshots (`store-assets/screenshots/`)
All screenshots were captured directly from StreamPulse TV running on a real Android device (`1080 × 2400` portrait / `2400 × 1080` landscape — meets Google Play minimum 320px and maximum 3840px, 16:9 / 9:20 ratio requirements):

|  #  | File                                        | Resolution    | Screen Shown                     | Suggested Play Store Caption                   |
| :-: | :------------------------------------------ | :------------ | :------------------------------- | :--------------------------------------------- |
|  1  | `screenshots/01_home_live.png`              | `1080 × 2400` | Live Home Feed                   | Browse 12,000+ Live Global TV Channels         |
|  2  | `screenshots/02_filters_expanded.png`       | `1080 × 2400` | Region, Language & Topic Filters | Filter by 50+ Countries, 83 Languages & Genres |
|  3  | `screenshots/03_search_channels.png`        | `1080 × 2400` | Full-Screen Channel Search       | Instant Search & Popular Broadcasts            |
|  4  | `screenshots/04_favorites.png`              | `1080 × 2400` | Favorites Library                | Save & Organize Your Favorite Channels         |
|  5  | `screenshots/05_settings.png`               | `1080 × 2400` | Appearance, Themes & Playback    | 3 Clean Themes, 83 Languages & HD Quality      |
|  6  | `screenshots/06_settings_feed_cache.png`    | `1080 × 2400` | Feed Auto-Update & Cache Control | Auto-Updating Feed & One-Tap Cache Control     |
|  7  | `screenshots/07_parental_controls.png`      | `1080 × 2400` | Parental Guard & PIN Safety      | Parental PIN, Channel Locks & Activity Log     |
|  8  | `screenshots/08_video_player_landscape.png` | `2400 × 1080` | Fullscreen HD Live Stream        | Crisp Fullscreen Live HD Broadcasts            |
|  9  | `screenshots/09_video_player_controls.png`  | `2400 × 1080` | Player Controls Overlay          | Aspect Ratio, Quality, PiP & Sleep Timer       |

---

## 6. Google Play Console — Data Safety Form Guide

Based on exact inspection of the app's source code (`AdManager.kt`, `AnalyticsManager.kt`, `AppDatabase.kt`, `ProfileRepository.kt`, `PlaylistRepository.kt`, `AndroidManifest.xml`):

- **Does your app collect or share any of the required user data types?** → **Yes** (via Google AdMob & Firebase Analytics SDKs)
- **Is all the user data collected by your app encrypted in transit?** → **Yes** (Firebase Analytics and Google AdMob transmit over HTTPS/TLS)
- **Do you provide a way for users to request that their data is deleted?** → **No account is created** (app does not create user accounts; local preferences/history can be cleared via Settings → Clear Cache or uninstall)
- **Data Types Collected / Shared (via third-party SDKs only):**
  1. **Device or other IDs** (Advertising ID, Firebase App Instance ID)
     - *Collected & Shared* (Google AdMob & Firebase Analytics)
     - *Purpose:* Advertising or marketing, Analytics, Fraud prevention & compliance
  2. **App activity** (App interactions: screen views, channel play events, in-app search queries, favorite toggles)
     - *Collected* (Firebase Analytics) & *Shared* (ad interaction data via Google AdMob)
     - *Purpose:* Analytics, Advertising or marketing
  3. **App info and performance** (Diagnostics & crash/SDK performance metrics via Google Mobile Ads / Firebase SDK)
     - *Collected*
     - *Purpose:* Analytics, App functionality
  4. **Approximate location** (Coarse/IP-derived region used by Google AdMob & Firebase Analytics for ad delivery and regional analytics)
     - *Collected & Shared* (Google AdMob)
     - *Purpose:* Advertising or marketing, Analytics
- **NOT Collected:** Personal info (name, email, address, phone), financial info, health/fitness, messages, photos/videos, audio files, contacts, calendar, precise GPS location.

---

## 7. App Permissions Justification (Google Play & Android Manifest)

| Permission                                 |     Required?      | Purpose in StreamPulse TV                                                                                                                  |
| :----------------------------------------- | :----------------: | :----------------------------------------------------------------------------------------------------------------------------------------- |
| `android.permission.INTERNET`              |      Required      | Stream live video channels, fetch M3U playlists, load channel logos, display ads, and check GitHub releases for app updates.               |
| `android.permission.ACCESS_NETWORK_STATE`  |      Required      | Detect network connectivity changes for adaptive bitrate streaming and offline handling.                                                   |
| `android.permission.WAKE_LOCK`             |      Required      | Prevent the screen or playback engine from sleeping during active live TV streaming.                                                       |
| `android.permission.MODIFY_AUDIO_SETTINGS` |      Required      | Adjust stream audio output, loudness enhancement, and mute/volume controls inside the video player.                                        |
| `android.permission.VIBRATE`               |      Optional      | Tactile feedback for UI controls.                                                                                                          |
| `android.permission.POST_NOTIFICATIONS`    |      Optional      | Runtime notification support for Android 13+ alerts/status notifications.                                                                  |
| `android.permission.ACCESS_LOCAL_NETWORK`  | Optional (API 37+) | Requested only when playing user-provided IPTV streams or playlists hosted on the local Wi-Fi network (with an explicit rationale dialog). |

---

## 8. Play Console Declarations Checklist

- **Ads Declaration:** Select **"Yes, my app contains ads"** (Google AdMob App ID `ca-app-pub-2382308752605431~4753801989`).
- **Target Audience & Content Rating (IARC):** Recommend **Teen (13+) / PEGI 12** because the app aggregates live third-party international broadcasts (news, movies, entertainment) whose live schedules vary, even though a built-in **18+ Content Filter**, **Kids Profile**, and **Parental PIN Lock** are enabled. Do **not** select "Primarily directed to children under 13" unless you configure AdMob child-directed treatment (`TFCD`).
- **App Access:** All core functionality is available **without login or credentials**. (If reviewers test Parental Controls, mention in Play Console "App Access" notes: *"Default Parental Control PIN is `1234`, which users can change inside Parental Controls."*)
- **Privacy Policy URL:** Upload `store-assets/privacy-policy.html` to your website (e.g., `https://yourdomain.com/streampulse-tv/privacy-policy.html`) and paste the live URL in **Play Console → Policy → App content → Privacy policy**.
