# Blocker (FocusBlock)

> A free, offline, privacy-first Android app & website blocker built with Kotlin and Jetpack Compose. No accounts, no subscriptions, no ads, no analytics, and no backend server.

![Platform](https://img.shields.io/badge/Platform-Android%208.0%2B%20(API%2026%2B)-3DDC84?style=flat-square&logo=android&logoColor=white)
![Language](https://img.shields.io/badge/Kotlin-2.0-7F52FF?style=flat-square&logo=kotlin&logoColor=white)
![UI](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)
![License](https://img.shields.io/badge/License-MIT-blue?style=flat-square)
![Version](https://img.shields.io/badge/Release-v1.0.0--beta-orange?style=flat-square)

---

## Screenshots

| Home | Protection & Ad Block | Detox & Customise | Statistics (Weekly) |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/home-active.png" width="190" alt="Home Screen" /> | <img src="docs/screenshots/blocking-top-active.png" width="190" alt="Blocking Protection" /> | <img src="docs/screenshots/blocking-detox-active.png" width="190" alt="Detox Categories" /> | <img src="docs/screenshots/statistics-weekly.png" width="190" alt="Weekly Statistics" /> |

| Strict Schedule | Block Screen Editor | Settings | Data & Privacy |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/strict-schedule.png" width="190" alt="Strict Schedule" /> | <img src="docs/screenshots/block-editor.png" width="190" alt="Block Screen Editor" /> | <img src="docs/screenshots/settings-active.png" width="190" alt="Settings Screen" /> | <img src="docs/screenshots/data-privacy-active.png" width="190" alt="Data and Privacy Modal" /> |

---

## Features

### Protection & Discipline
- **Strict Mode** — Locks your Detox rules, custom blocklists, and Device Admin for a chosen duration (30 minutes up to 7 days) with a live **LED dot-matrix countdown**. Detox blocks during Strict Mode trigger a **7-minute phone lockout** (calls & messages stay reachable).
- **Strict Schedule** — Multi-schedule alarm-style timers with repeat day selection, countdown/status pills, gradient day dots, and a 24-hour progress bar.
- **Uninstall Protection** — Uses Android Device Admin to prevent accidental or impulsive removal while protection is active.
- **PIN Protection & Restart Protection** — Guards settings behind an optional privacy PIN and keeps blocking active after device reboot.

### Ad & Tracker Blocking
- **DNS Ad Block** — Local domain filter running on-device via a lightweight DNS-only VPN.
- **Popup & Redirect Protection** — Blocks tap redirects, pop-unders, and click-hijackers.
- **Strict Trackers & Telemetry** — Cuts in-app analytics and behavioral tracking domains.
- **Aggressive Host Filter** — Blocks common ad/click/pop subdomains (`ads.*`, `trk.*`, `pop.*`).

### Detox Categories
| Category | What It Blocks |
| :--- | :--- |
| **Adult content** | Bundled list of porn, NSFW, and related domains (`assets/adult_domains.txt`) |
| **Social media** | Instagram, X, Facebook, TikTok, Snapchat, Reddit, YouTube, LinkedIn, Discord, and more |
| **Gaming** | Apps flagged `CATEGORY_GAME` by Android plus gaming websites |
| **Gambling** | Betting, casino, fantasy sports, and lottery apps/domains |

### Custom Rules & Block Screen Editor
- **Block apps** — Pick specific installed apps to block.
- **Block websites & keywords** — Add custom domains or keywords matched on-device.
- **Block Screen Editor** — Customise headline, focus goal, rotating motivational quotes (by category or custom), info card (`Checkpoint` / `Today's Wins` / `Hidden`), button text, mindful 5-second pause, minimal mode, haptic pulse, and custom background image with adjustable dim slider. Includes a live Android phone mockup preview and unsaved-changes bar.

### Statistics & Design
- **On-device analytics** — Daily / Weekly / Monthly screen time chart, blocked attempts, blocked time, and most-blocked list from Android's `UsageStatsManager`.
- **Modern UI** — Unified dark & light mode, `16.dp` elevated cards, cohesive green gradient accents, custom closed-stroke vector icons, and blurred modal dialogs.

---

## How It Works

- **App Blocking (`AppBlockAccessibilityService`)** — Listens only to foreground window changes (`typeWindowStateChanged`) and never reads screen content. When a blocked app or matched keyword appears, the custom full-screen block screen is launched immediately.
- **Website & Ad Filtering (Local DNS-only VPN)** — Establishes a local tunnel (`10.111.222.0/24` and `fd00:1:fd00::/64`) advertising `10.111.222.2` / `fd00:1:fd00::2` as the DNS server. Incoming IPv4/IPv6 headers and IPv6 UDP checksums are validated on-device; blocked domains receive `NXDOMAIN` locally; allowed DNS queries relay to `1.1.1.1` with response validation (transaction ID, QR flag, opcode, and question match) and automatic **DNS-over-TCP retry** on truncated (`TC=1`) replies. Regular internet traffic bypasses the tunnel for minimal speed and battery impact. Aggressive hostname-prefix blocking (`ads.*`, `trk.*`, `pop.*`) is **opt-in** by default.
- **Local Storage** — All blocklists, schedules, PIN hashes, counters, and UI preferences live exclusively in private Jetpack DataStore on your device.
- **AOT Baseline Profile** — Ships with baseline profile rules under `app/src/main/baselineProfiles/` applied via `profileinstaller` for smoother startup and scrolling.

---

## Permissions Explained

| Permission | Purpose |
| :--- | :--- |
| **Accessibility Service** | Detects foreground app launches to enforce app blocks and Strict Mode lockouts. |
| **VPN Service** | Runs the local DNS-only filter for ad, tracker, and website blocking. |
| **Usage Access** | Reads on-device screen time statistics for the Statistics tab (optional). |
| **Device Administrator** | Enables Uninstall Protection so the app cannot be removed while locked. |
| **Notifications** | Shows foreground filter status and Strict Mode / schedule alerts (Android 13+). |

---

## Build & Run

### Prerequisites
- **Android Studio** (Koala / Ladybug or newer) or **JDK 17** + **Android SDK 35**

### Command Line
```bash
git clone https://github.com/raunxdev/FocusBlock.git
cd FocusBlock

# Run unit tests & build debug APK
./gradlew testDebugUnitTest assembleDebug

# Build release APK
./gradlew testReleaseUnitTest assembleRelease
```

Or open the repository directly in Android Studio, let Gradle sync, and press **Run**.

### Continuous Integration
Every push and pull request to `main` runs `.github/workflows/build.yml` to verify unit tests and produce a debug APK artifact.

---

## Known Limitations (`v1.0.0-beta`)

This release is an early beta build intended for sideloading and personal testing:
- **Hardcoded DNS, DoH & DoT bypass** — Because FocusBlock uses a lightweight DNS-only VPN (without routing all `0.0.0.0/0` traffic), apps or browsers that use hardcoded DNS resolvers, **DoH (DNS-over-HTTPS)**, or **DoT (DNS-over-TLS)** directly may bypass the DNS filter.
- **Inbound TCP DNS & fragmented packets** — Upstream `TC=1` truncation retries over DNS-over-TCP, while inbound stateful TCP DNS segments inside the TUN, IPv4 fragmented packets, and IPv6 Fragment headers are explicitly rejected with diagnostic logs rather than silently dropped.
- **Release signing** — Pre-release APKs are currently signed with a development key while final Play/production signing is pending.
- **OEM battery optimization** — Aggressive background-task killers (e.g., Vivo, Xiaomi, Oppo) may pause Accessibility or VPN services unless the app is excluded from battery optimization.
- **Uninstalling** — If Uninstall Protection (Device Admin) is enabled, disable it from Settings (after any active Strict Mode timer expires) before uninstalling.

---

## Privacy

Everything stays on your device. There are **no accounts, no cloud sync, no ads, and no telemetry**. You can clear all app data at any time from Android app settings.

---

## License

Licensed under the [MIT License](LICENSE). Third-party dependency notices are listed in [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md).
