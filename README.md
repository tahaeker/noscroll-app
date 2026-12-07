<div align="center">

<img src="docs/media/logo.svg" alt="NoScroll Logo" width="112" height="112" />

# NoScroll

**Privacy-first, 100% offline Android blocker for YouTube Shorts, Instagram Reels, mobile web short feeds, and TikTok.**

[![Android API](https://img.shields.io/badge/Android-API%2024%2B-34D399?style=flat-square&logo=android&logoColor=white)](app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-1.9.24-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](build.gradle.kts)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)](app/build.gradle.kts)
[![Internet Permission](https://img.shields.io/badge/INTERNET%20Permission-NONE-10B981?style=flat-square)](app/src/main/AndroidManifest.xml)
[![License: MIT](https://img.shields.io/badge/License-MIT-F59E0B?style=flat-square)](LICENSE)
[![Latest Release](https://img.shields.io/github/v/release/tahaeker/NoScrollApp?style=flat-square&label=Download%20APK&color=34D399)](https://github.com/tahaeker/NoScrollApp/releases/latest)

[Download APK](https://github.com/tahaeker/NoScrollApp/releases/latest) · [Features](#features) · [Privacy & Security](#privacy--security) · [Architecture](#architecture) · [Build from Source](#build-from-source)

</div>

---

## Preview

<div align="center">
  <img src="docs/media/preview.gif" alt="NoScroll interactive UI preview across all 4 tabs and dark/light themes" width="320" />
</div>

<br />

<div align="center">
  <table>
    <tr>
      <td align="center">
        <img src="docs/media/screen-dark.png" alt="NoScroll Obsidian Dark Theme" width="270" /><br />
        <sub><b>Obsidian Dark</b></sub>
      </td>
      <td align="center">
        <img src="docs/media/screen-light.png" alt="NoScroll Warm Alabaster Light Theme" width="270" /><br />
        <sub><b>Warm Alabaster Light</b></sub>
      </td>
    </tr>
  </table>
</div>

---

## Download & Install

No build tools required if you just want to use the app on your Android phone (Android 7.0 / API 24 or newer):

1. Download the latest APK from **[GitHub Releases](https://github.com/tahaeker/NoScrollApp/releases/latest)** (`NoScroll-v*.apk`).
2. Install the APK on your device.
3. Open **NoScroll** and follow the built-in device-specific Accessibility setup card.

> **Android 13+ Sideload Note (Restricted Settings):**  
> When installing an APK outside Google Play on Android 13+, Android initially locks the Accessibility toggle for security.  
> To unlock it: open **Phone Settings → Apps → NoScroll → ⋮ (top-right menu) → Allow restricted settings**, then return to Accessibility settings and enable **NoScroll**:
> - **Samsung (One UI):** `Accessibility → Installed Apps → NoScroll`
> - **Xiaomi / Redmi / POCO (HyperOS / MIUI):** `Accessibility → Downloaded Apps → NoScroll`
> - **Google Pixel / Stock Android:** `Accessibility → NoScroll`

---

## Features

### Precision Short-Form Blocking
- **YouTube Shorts:** Detects Shorts feeds (including Litho right-column player trees) and automatically exits back without interfering with regular horizontal YouTube videos.
- **Instagram Reels:** Blocks Reels feeds while applying a multi-root **Story Veto** so Stories, DMs, and standard posts remain unaffected.
- **Mobile Web Browsers:** Blocks `/shorts` and `/reels` URLs across Chrome, Edge, Brave, Firefox, Samsung Internet, Opera, Vivaldi, DuckDuckGo, and Kiwi.
- **TikTok (Optional):** Toggleable full-app protection.
- **Timed Pause & Quick Controls:** Pause protection for `5`, `15`, or `30` minutes from the main screen, the Android **Quick Settings Tile**, or the **Home Screen Widget**.

### Calm, Responsive Jetpack Compose UI
- **4-Tab Swipe Navigation:** Finger-tracked `HorizontalPager` (`Shield · Apps · Device · More`) paired with a floating `LiquidGlassTabBar` featuring continuous squash-and-stretch lens physics and optical text scaling.
- **GPU Focus Orb (API 33+):** Custom AGSL `RuntimeShader` breathing focus orb with a zero-allocation `Canvas` fallback on API 24–32 and full support for system Reduced Motion.
- **Session Metrics:** Deduplicated blocking counter (15-second session window, ~30s estimated reclaimed time per blocked session) rendered with tabular `OdometerText` digits.
- **Offline Screen Time (Optional):** Clean `Shield | Screen Time` sub-tab inside the home view with Today / Yesterday / 7-Day breakdowns reconstructed directly from local `UsageEvents`, an interactive 7-day bar chart, real app icons, and per-app 7-day detail sheets — with zero nag when Usage Access is not granted.
- **Live Language & Theme Switching:** Switch seamlessly between **English / Turkish** and **System / Dark / Light** themes with synchronized status bar contrast.

### Multi-OEM Reliability & Diagnostics
- **3-State Accessibility Health Check:** Distinguishes between `ACTIVE_BOUND`, `ENABLED_BUT_UNBOUND` (when Android shows Accessibility ON after an update/crash while the service is detached), and `NOT_ENABLED`, guiding the user with a single tap.
- **Manufacturer-Aware Background Guides:** Automatically adapts background reliability steps to the user's device family:
  - **Samsung (One UI):** Unrestricted battery + `Never sleeping apps` list
  - **Xiaomi / Redmi / POCO (HyperOS / MIUI):** Autostart + `No restrictions` battery
  - **OPPO / OnePlus / Realme (ColorOS / OxygenOS):** Auto-launch + background activity
  - **Huawei / Honor (EMUI / MagicOS):** Manual App Launch management
  - **Stock Android / Pixel:** Battery optimization exemption
- **Optional Offline Feedback & Stats Export:** Users can optionally export a local summary or send feature requests/bug reports via a pre-filled Gmail intent (`ACTION_SENDTO` / `mailto:`) to `noscrollfeedback@gmail.com`. Nothing is ever sent automatically.

---

## Privacy & Security

NoScroll is designed so you do not have to take privacy on faith — the Android OS enforces it:

- **Zero Network Access:** `android.permission.INTERNET` is **not present** in [`AndroidManifest.xml`](app/src/main/AndroidManifest.xml). The app physically cannot open sockets, make HTTP requests, or phone home.
- **No Overlay Abuse:** `SYSTEM_ALERT_WINDOW` is not requested.
- **Strict Package Scoping:** `ShortsBlockerService` dynamically updates `AccessibilityServiceInfo.packageNames` to listen **only** to the platforms you actively enable. Banking apps, password managers, chats, and other apps are never inspected.
- **On-Device Storage Only:** `android:allowBackup="false"` keeps local counters and preferences strictly on your phone.

| Declared Permission | Purpose |
| :--- | :--- |
| `BIND_ACCESSIBILITY_SERVICE` | Detects short-form video screens on enabled target apps and triggers a local Back / Home exit action. |
| `FOREGROUND_SERVICE` & `FOREGROUND_SERVICE_SPECIAL_USE` | Keeps the local accessibility protection service alive reliably on Android 14+. |
| `POST_NOTIFICATIONS` | Optional: displays a minimal protection status notification to improve background reliability. |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Optional exemption to prevent OEM battery killers from terminating the service. |
| `PACKAGE_USAGE_STATS` | Optional: powers the local-only Screen Time view (`Shield → Screen Time`) using on-device `UsageEvents` and `<queries>` for launchable apps (no `QUERY_ALL_PACKAGES`). |

---

## Architecture

NoScroll uses a **single-process Kotlin + Jetpack Compose** architecture so the UI, Accessibility Service, Quick Settings Tile, and Home Screen Widget always read consistent state without cross-process races.

```text
app/src/main/
├── assets/
│   └── rules_config.json             # Externalized platform rules, package IDs, and tokens
└── java/com/noscroll/app/
    ├── data/
    │   ├── AppSettings.kt            # Local SharedPreferences + reactive StateFlow snapshots
    │   ├── MetricsFormatter.kt       # Reclaimed time formatting (TR/EN)
    │   └── GmailReportBuilder.kt     # Pure offline mailto report & feedback formatter
    ├── service/
    │   ├── ShortsBlockerService.kt   # Single-process AccessibilityService + FGS specialUse
    │   ├── AccessibilityStatusChecker.kt # 3-state binding verifier (ACTIVE / UNBOUND / OFF)
    │   ├── core/
    │   │   ├── BlockingStateMachine.kt   # 300ms scroll debounce, 350ms retry, 15s session dedup
    │   │   ├── rules/RuleEngine.kt       # JSON rule loader & matcher
    │   │   └── tree/NodeTreeScanner.kt   # Single-pass pruned accessibility tree snapshot (UiNode)
    │   └── detector/                 # YouTubeDetector, InstagramDetector, BrowserDetector, TikTokDetector
    └── ui/
        ├── MainActivity.kt           # Edge-to-edge Compose host + live status bar sync
        ├── DeviceOemHelper.kt        # Bilingual multi-OEM reliability & accessibility profiles
        ├── viewmodel/MainViewModel.kt
        ├── screens/NoScrollAppRoot.kt
        └── components/motion/        # FocusOrbHero (AGSL), LiquidGlassTabBar, OdometerText, SpotlightBentoCard
```

---

## Build from Source

### Prerequisites
- **JDK 17** (e.g., Eclipse Temurin 17 or Microsoft OpenJDK 17)
- **Android SDK** with Platform `android-34` and Build Tools installed
- **Android Studio** (Jellyfish / Koala / Ladybug or newer) or command-line Gradle

### Clone & Build

```bash
git clone https://github.com/tahaeker/NoScrollApp.git
cd NoScrollApp
```

Create a local `local.properties` file pointing to your Android SDK (this file is git-ignored):

```properties
sdk.dir=/path/to/your/Android/Sdk
```

Run tests and build APKs with the Gradle wrapper:

```bash
# Run all JVM unit tests
./gradlew testDebugUnitTest

# Assemble Debug APK
./gradlew assembleDebug

# Assemble minified R8 Release APK
./gradlew assembleRelease

# Run Instrumented Integration & Compose UI Acceptance tests on a connected device
./gradlew connectedDebugAndroidTest
```

Build outputs are generated under `app/build/outputs/apk/`.

---

## Feedback & Contributing

- **Bug reports & feature requests:** Open a [GitHub Issue](https://github.com/tahaeker/NoScrollApp/issues) or email `noscrollfeedback@gmail.com` directly (or via the in-app **More → Feedback** tab).
- Pull requests for new browser support, updated platform detector heuristics (`rules_config.json`), OEM reliability guides, and additional languages are welcome.

---

## Legal, Trademarks & Compliance

- **Trademark & Non-Affiliation Disclaimer:** YouTube, YouTube Shorts, Android, Chrome, and Gmail are trademarks of Google LLC; Instagram and Reels are trademarks of Meta Platforms, Inc.; TikTok is a trademark of ByteDance Ltd.; Samsung/One UI, Xiaomi/HyperOS/MIUI, OPPO/OnePlus/Realme, Huawei/Honor, Brave, Firefox, Edge, Opera, Vivaldi, and DuckDuckGo are trademarks of their respective owners. These names are used strictly in a nominative, descriptive manner to indicate compatibility. **NoScrollApp** is an independent, non-commercial open-source project and is **not affiliated with, endorsed by, sponsored by, or connected to any of the above companies or any commercial app store product using a similar descriptive name.**
- **Accessibility Service & Copyright Compliance:** NoScroll operates exclusively on-device using Android's public `AccessibilityService` API under explicit user consent to detect short-form video screens and perform standard local navigation (`Back` / `Home`). It does **not** decompile, patch, modify, or redistribute third-party applications, does **not** intercept network traffic, does **not** block advertisements, and does **not** bypass DRM or access copyrighted media streams.
- **Privacy & User-Initiated Feedback:** Because `android.permission.INTERNET` is omitted from the manifest, the app cannot transmit data in the background. Any feedback or statistics email sent through the optional **More → Feedback** flow is manually composed and sent by the user via their own email client and is used solely for bug fixes, feature planning, or voluntary aggregate improvements.
- **Third-Party Libraries:** All runtime dependencies (AndroidX, Jetpack Compose, Material Components for Android, Kotlin Standard Library) are licensed under the **Apache License 2.0**, fully compatible with this project's MIT License. All logos, shaders, and UI artwork in this repository are original works.

---

## License

This project is licensed under the **MIT License** — see the [LICENSE](LICENSE) file for details.
