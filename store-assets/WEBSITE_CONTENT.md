# StreamPulse TV — Website Landing Page Copy, SEO & Technical Kit

Use this copy, structured metadata, and the visual assets in `store-assets/` to publish the official **StreamPulse TV** product page on the Strata Tech Lab website.

---

## 1. SEO & Open Graph Meta Tags

```html
<title>StreamPulse TV — 12,000+ Live Global TV Channels & HD IPTV Player for Android</title>
<meta name="description" content="Watch 12,000+ live worldwide TV channels in HD on Android. Built with Media3 ExoPlayer & FFmpeg, Picture-in-Picture, Screen Cast, Parental PIN Guard, 3 minimalist themes, and 83 languages." />
<meta name="keywords" content="StreamPulse TV, live TV Android app, free IPTV player, M3U player, Media3 ExoPlayer, Picture-in-Picture TV, Strata Tech Lab" />

<!-- Open Graph / Social Share -->
<meta property="og:type" content="website" />
<meta property="og:title" content="StreamPulse TV — 12,000+ Live Worldwide Channels in HD" />
<meta property="og:description" content="Fast, minimalist Android Live TV & IPTV player with HLS/DASH/RTMP/RTSP support, PiP mode, Screen Cast, Parental Controls, and 83 languages." />
<meta property="og:image" content="https://YOUR_DOMAIN/assets/og_banner_1200x630.png" />
<meta property="og:image:width" content="1200" />
<meta property="og:image:height" content="630" />

<!-- Twitter / X Card -->
<meta name="twitter:card" content="summary_large_image" />
<meta name="twitter:title" content="StreamPulse TV — 12,000+ Live Global TV Channels" />
<meta name="twitter:description" content="Stream live international news, sports, movies, music, kids & science channels in HD on Android." />
<meta name="twitter:image" content="https://YOUR_DOMAIN/assets/og_banner_1200x630.png" />

<!-- Icons -->
<link rel="icon" type="image/png" sizes="512x512" href="/assets/icon_512x512.png" />
<link rel="apple-touch-icon" href="/assets/icon_1024x1024.png" />
```

---

## 2. Hero Section

- **Eyebrow Badge:** `LIVE GLOBAL TV • FREE FOR ANDROID`
- **Headline (H1):** `Watch 12,000+ Live TV Channels Worldwide—Effortlessly.`
- **Subheadline:** `StreamPulse TV turns your Android phone or tablet into a crisp, fast global television hub. Built on Media3 ExoPlayer with FFmpeg decoding, Picture-in-Picture, Screen Cast, Parental Guard, and 83 languages.`
- **Primary CTA:** `Get it on Google Play` → `https://play.google.com/store/apps/details?id=com.stratatechlabs.streamtv`
- **Secondary CTA:** `View Privacy Policy` → `/privacy-policy.html`
- **Hero Visuals:** Use `store-assets/feature_graphic_1024x500.png` (banner) or `store-assets/icon_1024x1024.png` + device mockup featuring `screenshots/01_home_live.png` and `screenshots/08_video_player_landscape.png`.

---

## 3. Quick Stats Strip

| Metric      | Label                   |
| :---------- | :---------------------- |
| **12,000+** | Worldwide Live Channels |
| **50+**     | Countries & Regions     |
| **20+**     | Curated TV Genres       |
| **83**      | Interface Languages     |
| **3**       | Minimalist Themes       |

---

## 4. Feature Grid (6 Core Pillars)

1. **Universal HD Streaming Engine**  
   Powered by AndroidX Media3 (ExoPlayer) and NextLib FFmpeg extensions for smooth playback across HLS, DASH, SmoothStreaming, RTMP, RTSP, and HTTP/HTTPS broadcasts—complete with adaptive bitrate, Data Saver (480p), High Quality (1080p), and Audio-Only modes.
2. **Pro Fullscreen Player Controls**  
   Enjoy gesture controls for brightness and volume, pinch-to-zoom, 5 aspect-ratio modes (Auto, 16:9 Fit, Crop/Fill, Stretch, 4:3), loudness boost, screen lock, sleep timer, multi-track audio, and customizable subtitles.
3. **Picture-in-Picture & Screen Cast**  
   Keep live broadcasts floating in Android Picture-in-Picture while using other apps, switch to a compact Mini Player while browsing, or mirror directly to your Smart TV via wireless Screen Cast.
4. **Instant Search & Smart Discovery**  
   Search 12,000+ channels in real time with trending suggestions, quick genre chips, A–Z / Z–A sorting, LIVE/OFFLINE status badges, and collapsible filters by region, language, and subcategory.
5. **Family Profiles & Parental Guard**  
   Switch between household and Kids profiles, protect sensitive content with a customizable 4-digit Parental PIN, toggle the 18+ content filter, lock individual channels, and inspect local parental activity logs.
6. **Clean Design, Your Way**  
   Choose between **Simple Slate**, **Simple Dark**, and **Simple Light** themes, navigate in **83 languages** (including full RTL layout support), and keep storage lean with a 25 MB image cache and one-tap cache clearing.

---

## 5. Brand Palette & Design Tokens (Matches In-App Theme)

| Token                       | Hex                        | Usage                            |
| :-------------------------- | :------------------------- | :------------------------------- |
| **Obsidian Background**     | `#0D0F14`                  | Hero background & icon canvas    |
| **Slate Surface**           | `#16181A` / `#202326`      | Cards and elevated panels        |
| **Dark Surface**            | `#121212` / `#1E1E1E`      | Minimalist dark theme surfaces   |
| **Light Surface**           | `#FFFFFF` / `#F1F5F9`      | Simple Light theme surfaces      |
| **Live Emerald Green**      | `#22C55E` (`#4ADE80` text) | LIVE broadcast indicators        |
| **Offline Crimson**         | `#EF4444` (`#F87171` text) | Offline status indicators        |
| **Icon Accent Gold / Cyan** | `#D9AF59` / `#38BDF8`      | Brand highlights & waveform glow |

---

## 6. Technical Requirements & Compatibility

- **Platform:** Android Phones & Tablets (Adaptive Layout with Navigation Bar in portrait & Navigation Rail in landscape/tablet)
- **Minimum OS:** Android 7.0 (API 24) and above
- **Architectures:** `arm64-v8a` & `armeabi-v7a`
- **Account Required:** No account or sign-in needed
- **Network:** Wi-Fi or mobile data connection (optional local network permission for local Wi-Fi IPTV streams on Android API 37+)

---

## 7. Frequently Asked Questions (FAQ)

**Q: Is StreamPulse TV free to use?**  
A: Yes. StreamPulse TV is completely free to download and use, supported by non-intrusive Google AdMob advertisements and optional reward support ads.

**Q: Do I need to create an account?**  
A: No. StreamPulse TV works immediately out of the box without registration. Your favorites, viewing history, profiles, and parental PIN are stored privately on your device.

**Q: What streaming formats are supported?**  
A: StreamPulse TV supports HLS (`.m3u8`), MPEG-DASH (`.mpd`), SmoothStreaming, RTMP, RTSP, and direct HTTP/HTTPS media streams via Media3 ExoPlayer and FFmpeg extensions.

**Q: Does StreamPulse TV host or own the TV channels?**  
A: No. StreamPulse TV is a media player and directory aggregator for publicly accessible, free-to-air broadcast streams and M3U playlists. Availability and broadcast quality are managed by each third-party broadcaster.

**Q: How do I protect kids on a shared device?**  
A: Open Parental Controls from the top bar or Settings (default PIN: `1234`), set your custom 4-digit PIN, enable the 18+ Content Filter, lock individual channels, or switch to a Kid-Safe profile.

---

## 8. Footer & Legal Disclaimer (Recommended for Website Footer)

> **Content & DMCA Disclaimer:** StreamPulse TV is an independent IPTV media player and public broadcast directory developed by Strata Tech Lab. We do not host, upload, store, or re-broadcast any video streams or copyrighted content. All channel logos and broadcast feeds belong to their respective owners and broadcasters. For copyright or takedown inquiries regarding third-party playlist links, please contact `[INSERT YOUR SUPPORT EMAIL]`.
