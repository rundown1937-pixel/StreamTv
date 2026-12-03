# Privacy Policy for StreamPulse TV

- **Effective Date:** 2 December 2026
- **Last Updated:** 2 December 2026
- **Application Name:** StreamPulse TV
- **Package Name:** `com.stratatechlabs.streamtv`
- **Developer:** Strata Tech Lab
- **Contact Email:** `[INSERT YOUR SUPPORT EMAIL, e.g., support@stratatechlabs.com]`
- **Website:** `[INSERT YOUR WEBSITE URL, e.g., https://stratatechlabs.com]`

---

## 1. Introduction

Welcome to **StreamPulse TV**, developed by **Strata Tech Lab** ("we," "our," or "us"). We respect your privacy and are committed to being transparent about how StreamPulse TV operates and how information is handled when you use our Android application ("the App").

By downloading or using StreamPulse TV, you agree to the practices described in this Privacy Policy.

---

## 2. Information We Do Not Collect

StreamPulse TV does **not** require user registration or account creation. We do **not** directly collect, store on our servers, or sell personally identifiable information such as:

- Your full name, email address, phone number, or home address
- Precise GPS location
- Contacts, SMS, call logs, photos, camera, or microphone data
- Payment or financial information

---

## 3. Data Stored Locally on Your Device

To deliver a personalized TV viewing experience, StreamPulse TV stores the following preferences and records **exclusively on your device** (using Android SharedPreferences, a local Room SQLite database, and a disk image cache capped at 25 MB):

- **Viewing History:** Recently watched channel names, categories, timestamps, and durations.
- **Favorites & Channel Cache:** Starred channels and cached playlist metadata for fast loading.
- **Local Family Profiles:** Profile names, avatar emoji selections, Kids Mode flag, per-profile favorites, and per-profile history.
- **Parental Controls:** Your custom 4-digit Parental PIN, locked channel IDs, 18+ content filter setting, and local parental activity log entries.
- **App Settings:** Selected interface theme (Simple Slate, Simple Dark, Simple Light), interface language (out of 83 supported languages), playback quality preference, and playlist auto-update preferences.

**None of this local data is transmitted to Strata Tech Lab servers.** You can clear your local viewing history and cached channel database at any time inside the app under **Settings → Storage & Cache → Clear Cache**. To remove all local data permanently, clear the app's storage in Android settings or uninstall the App.

---

## 4. Information Collected by Third-Party Services

StreamPulse TV integrates trusted third-party services to keep the app free and improve stability and usability. These providers may collect certain pseudonymous technical and usage information under their own privacy policies:

### A. Google AdMob (Advertising)
StreamPulse TV displays advertisements (App Open, Native, Interstitial, and optional Rewarded Support ads) powered by **Google AdMob** (`com.google.android.gms:play-services-ads`). Google AdMob and its advertising partners may automatically collect:
- Android Advertising ID (AAID) and device identifiers
- IP address and approximate (coarse) location derived from IP
- Device model, OS version, screen size, and language
- Ad impressions, clicks, and interaction diagnostics

You can opt out of personalized advertising at any time on your Android device via **Settings → Google → Ads → Opt out of Ads Personalization / Delete advertising ID**.  
Learn more: [Google Privacy Policy](https://policies.google.com/privacy) · [How Google uses information from apps](https://policies.google.com/technologies/partner-sites)

### B. Firebase Analytics (Usage Analytics)
StreamPulse TV uses **Google Firebase Analytics** (`com.google.firebase:firebase-analytics`) to understand aggregate app usage and improve channel discovery and performance. Specifically, the App logs pseudonymous interaction events including:
- Screen views (e.g., Home, Favorites, Settings)
- Channel play events (channel ID, channel name, genre, and country code)
- In-app search terms
- Favorite toggle actions (channel ID)
- Basic device, OS, and session metrics generated automatically by the Firebase SDK

Learn more: [Firebase Privacy and Security](https://firebase.google.com/support/privacy)

### C. Third-Party Live Streams, Playlists & External Requests
StreamPulse TV acts as a media player and directory client for publicly accessible IPTV playlists and third-party broadcast streams:
- **Channel Playlists:** The App downloads public M3U channel directories (such as `iptv-org.github.io`) and channel logos from external servers.
- **Live Video Streams:** When you play a channel, your device connects directly to the third-party broadcaster's streaming server (via HLS, DASH, SmoothStreaming, RTMP, RTSP, or HTTP/HTTPS). Those third-party stream providers may receive your IP address and standard HTTP request headers (such as User-Agent) in accordance with their own privacy policies. We do not control third-party stream servers.
- **Optional App Update Checks:** If you tap **Check for Updates** in Settings, the App sends a read-only request to the GitHub Releases API (`api.github.com`) to check whether a newer version of StreamPulse TV is available.

---

## 5. Android Permissions Used

StreamPulse TV requests only the permissions required for its streaming and playback features:

| Permission              | Purpose                                                                                                                                                                                             |
| :---------------------- | :-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `INTERNET`              | Stream live TV channels, sync M3U channel playlists, load channel logos, load ads, and check for updates.                                                                                           |
| `ACCESS_NETWORK_STATE`  | Monitor network availability to adapt playback quality and handle connection drops gracefully.                                                                                                      |
| `WAKE_LOCK`             | Keep the device awake while actively watching live TV broadcasts.                                                                                                                                   |
| `MODIFY_AUDIO_SETTINGS` | Control playback volume, mute state, and audio loudness boost inside the video player.                                                                                                              |
| `VIBRATE`               | Provide subtle haptic feedback for user interface interactions.                                                                                                                                     |
| `POST_NOTIFICATIONS`    | Display optional app notifications on Android 13 and higher (if granted).                                                                                                                           |
| `ACCESS_LOCAL_NETWORK`  | On supported Android versions (API 37+), requested **only** when playing local Wi-Fi IPTV streams or playlists hosted on your home network. Internet streams work without granting this permission. |

---

## 6. Children's Privacy & Parental Controls

StreamPulse TV is intended for a **general audience (ages 13 and older)** and is not directed to children under 13. We do not knowingly collect personal information from children under 13 (or the applicable age of digital consent in your jurisdiction).

To help families manage viewing safely on shared devices, StreamPulse TV includes built-in **Parental Controls**:
- **18+ Content Filter** toggle in Settings
- **4-digit Parental PIN** to protect parental settings and lock individual channels
- **Kids Profile** option for curated family viewing

If you believe a child has provided personal information through any third-party service integrated with the App, please contact us and we will assist promptly.

---

## 7. Data Retention & Your Privacy Rights

- **Local Data:** Retained on your device until you clear it via **Settings → Clear Cache**, clear Android app data, or uninstall the App.
- **Analytics & Advertising Data:** Retained by Google Firebase and Google AdMob according to their standard retention policies.
- **GDPR (EEA/UK) & CCPA/CPRA (California) Rights:** Depending on your region, you have the right to access, delete, restrict, or opt out of personalized advertising and analytics processing. Because Strata Tech Lab does not maintain user accounts or personal databases, you can exercise your choices directly through your Android device's Advertising ID settings, in-app cache controls, or by contacting us at `[INSERT YOUR SUPPORT EMAIL]`.

---

## 8. Data Security

All analytics, advertising, and playlist directory communications with Google Firebase, Google AdMob, and GitHub use HTTPS/TLS encryption in transit. Please note that certain third-party public IPTV broadcasters may deliver media streams over unencrypted HTTP (`usesCleartextTraffic`), which is standard for legacy broadcast endpoints.

---

## 9. Changes to This Privacy Policy

We may update this Privacy Policy from time to time to reflect app updates, new features, or legal requirements. When we make changes, we will update the "Last Updated" date at the top of this page. Continued use of StreamPulse TV after changes are posted constitutes acceptance of the revised policy.

---

## 10. Contact Us

If you have any questions, privacy inquiries, or DMCA/content concerns regarding StreamPulse TV, please contact us:

- **Developer:** Strata Tech Lab
- **Email:** `[INSERT YOUR SUPPORT EMAIL, e.g., support@stratatechlabs.com]`
- **Website:** `[INSERT YOUR WEBSITE URL, e.g., https://stratatechlabs.com]`
- **Google Play Developer Page:** https://play.google.com/store/apps/developer?id=Strata+tech+lab
