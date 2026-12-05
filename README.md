<div align="center">

# NotifyBridge

**Private, Encrypted Android Notification Backup & Telegram Forwarder**

[![Latest Release](https://img.shields.io/github/v/release/0xrohitsen/NotifyBridge?style=for-the-badge&color=0284C7&label=Release)](https://github.com/0xrohitsen/NotifyBridge/releases/latest)
[![Download APK](https://img.shields.io/badge/Download-APK%20v1.0.0-10B981?style=for-the-badge&logo=android&logoColor=white)](https://github.com/0xrohitsen/NotifyBridge/releases/download/v1.0.0/NotifyBridge-v1.0.0.apk)
[![License: MIT](https://img.shields.io/badge/License-MIT-6366F1?style=for-the-badge)](LICENSE)
[![Android](https://img.shields.io/badge/Android-7.0%2B%20(API%2024--36)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)

<br />

<a href="https://github.com/0xrohitsen/NotifyBridge/releases/download/v1.0.0/NotifyBridge-v1.0.0.apk">
  <img src="https://img.shields.io/badge/⬇%20Download%20NotifyBridge%20v1.0.0%20APK-0284C7?style=for-the-badge&logo=google-play&logoColor=white" alt="Download NotifyBridge APK" height="44" />
</a>

<br />
<sub>Self-hosted • Zero third-party servers • AES-256-GCM local encryption • Automatic OTP & credential protection</sub>

</div>

---

## What is NotifyBridge?

**NotifyBridge** is an open-source, privacy-first Android app that captures your chosen app notifications, encrypts them locally in an offline queue, and forwards them privately to your own **Telegram Bot & Group/Topic**.

Whether your phone goes offline, gets rebooted, or you want a searchable backup of alerts across devices, NotifyBridge keeps everything encrypted on-device and under your full control.

---

## Key Features

- **Real-Time Notification Listener**: Uses Android's native `NotificationListenerService` to capture notifications silently in the background—no need to keep the app open.
- **Offline-First Encrypted Queue**: Stores pending and historical notifications in Room SQLite encrypted with **AES-256-GCM** via `AndroidKeyStore`. When internet returns, `WorkManager` automatically syncs the queue.
- **Built-In Privacy & OTP Redaction**:
  - Automatically blocks **OTPs, 2FA/verification codes** (`G-xxxxxx`, 4–8 digit codes), **passwords**, **CVV/PINs**, and **12/24-word recovery phrases** before anything is stored or sent.
  - Respects Android-protected sensitive notifications (`VISIBILITY_SECRET` & Android 15+ sensitive flags).
  - Prevents Telegram forwarding loops automatically.
- **Granular Per-App Rules**: Choose exactly which apps to forward, override message preview visibility per app, or add custom blocked keywords.
- **Duplicate Prevention**: SHA-256 deduplication prevents repeated notifications within a configurable time window.
- **App PIN Lock**: Optional 4- or 6-digit PIN lock using salted `PBKDF2WithHmacSHA256` (12,000 iterations) with brute-force lockout and auto-lock on background.
- **Boot & Reboot Recovery**: `BootReceiver` automatically rebinds the listener service and resumes queued delivery after device restart.
- **OEM Battery Guide**: Built-in setup instructions for Xiaomi/MIUI, Samsung, Vivo/iQOO, Oppo, Realme, OnePlus, Motorola, Nothing, and Pixel.

---

## Download & Installation Guide

### 1. Download & Install the APK
1. Download **`NotifyBridge-v1.0.0.apk`** from the [**Latest Release (v1.0.0)**](https://github.com/0xrohitsen/NotifyBridge/releases/latest) page (or click the **Download APK** button above).
2. Open the downloaded `.apk` file on your Android device (Android 7.0 / API 24 or higher).
3. If prompted, enable **Install unknown apps** for your browser or file manager, then tap **Install**.

### 2. Configure Your Private Telegram Bot (1 Minute)
1. Open **Telegram** and message [`@BotFather`](https://t.me/BotFather):
   - Send `/newbot`, choose a name and username, and copy the **Bot Token** (`123456789:ABCdef...`).
2. Create a **private Telegram group** and add your new bot to it.
   - *(Optional)* Enable **Topics** in the group if you want notifications organized into a specific thread.
3. Get your **Group Chat ID** (usually starts with `-100...`, e.g., `-1001234567890`).
4. In **NotifyBridge**:
   - Go to the **Telegram** tab, paste your **Bot Token** and **Group Chat ID** (and optional **Topic ID**), then tap **Verify & Connect**.
   - Tap **Send Test** to confirm delivery.

### 3. Grant Permissions & Select Apps
1. On the **Home** tab, tap **Notification Access** and enable **NotifyBridge Listener**.
2. Go to the **Apps** tab and toggle on the apps whose notifications you want to forward.
3. *(Recommended for background reliability)* In **Settings > Battery optimization**, set NotifyBridge to **Unrestricted** (and enable **Autostart** if using Xiaomi, Vivo, Oppo, or Realme).

---

## Security & Privacy Architecture

| Component | Implementation |
| :--- | :--- |
| **Local Queue & Credentials** | Encrypted with **AES-256-GCM** (`AndroidKeyStore`, `notifybridge_aes_master_key`) |
| **PIN Lock Hashing** | Salted **PBKDF2WithHmacSHA256** (12,000 iterations) + 30s lockout after 5 failed attempts |
| **Network Transport** | HTTPS-only (`usesCleartextTraffic="false"`), zero HTTP body/URL logging |
| **Backup Exclusion** | `allowBackup="false"` + `backup_rules.xml` & `data_extraction_rules.xml` |
| **Sensitive Data Filter** | On-device regex + Android sensitive flag inspection redacts OTPs/credentials before storage |

---

## Tech Stack

- **Language**: Kotlin
- **UI**: Jetpack Compose + Material 3 (Adaptive `NavigationBar` / `NavigationRail`)
- **Local Storage**: Room (SQLite) + Jetpack DataStore Preferences
- **Background Sync**: WorkManager + `ConnectivityManager.NetworkCallback` + `BootReceiver`
- **Networking**: Retrofit + OkHttp + Moshi

---

## Build from Source

**Prerequisites:** [Android Studio](https://developer.android.com/studio) (JDK 11+, Android SDK 36)

```bash
git clone https://github.com/0xrohitsen/NotifyBridge.git
cd NotifyBridge

# Run unit tests & lint
./gradlew lintDebug testDebugUnitTest

# Install debug build on a connected device/emulator
./gradlew installDebug
```

---

## Contributing

Contributions, bug reports, and feature suggestions are welcome! Feel free to open an [issue](https://github.com/0xrohitsen/NotifyBridge/issues) or submit a pull request.

## License

This project is licensed under the **MIT License** — see the [LICENSE](LICENSE) file for details.
