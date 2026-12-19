<div align="center">
  <img src="app/src/main/assets/repit_logo.png" alt="RepIt Logo" width="120" height="120" />

  <h1>RepIt</h1>

  <p><strong>A dark-mode, offline-first Android workout tracker built for progressive overload, lean bulking, and aesthetic splits.</strong></p>

  <p>
    <a href="https://developer.android.com"><img src="https://img.shields.io/badge/Android-API%2024%2B-3DDC84?style=flat-square" alt="Android API 24+" /></a>
    <a href="#key-features"><img src="https://img.shields.io/badge/Storage-Offline--First-2EE59D?style=flat-square" alt="Offline-First Storage" /></a>
    <a href="#optional-firebase-setup"><img src="https://img.shields.io/badge/Cloud-Firebase%20Sync-FFCA28?style=flat-square" alt="Firebase Sync" /></a>
    <a href="#license"><img src="https://img.shields.io/badge/License-All%20Rights%20Reserved-lightgrey?style=flat-square" alt="License" /></a>
  </p>

  <p>
    <a href="../../releases/latest"><strong>Download Latest APK</strong></a>
  </p>
</div>

---

## Why RepIt?

Most workout apps bury your logging behind subscriptions, clunky menus, or slow cloud loading inside the gym.

**RepIt keeps everything fast, dark, and offline-first.** It runs locally on your Android phone with zero internet required—giving you automatic progressive overload targets, synthesized rest-timer alerts that play through your earbuds, and Strava-style workout flex cards to share your sessions.

---

## Key Features

- **5-Day Aesthetic Split & Custom Splits** — Comes preloaded with a Push / Pull / Legs & Weak Points / Upper / Lower split, 29 exercises with biomechanical cues, custom exercises, and flexible rest days.
- **Smart Progressive Overload & Plate Calculator** — Automatically suggests your next weight/rep target with one-tap apply, plus an Olympic barbell plate calculator built right into the rest timer.
- **Headphone-Ready Rest Timer** — 6 synthesized audio alerts (`Boxing Bell`, `Digital Beep`, `Zen Chime`, `Power Pulse`, `Wood Click`, `Rock Guitar`) routed through media audio so they play cleanly over Bluetooth earbuds, with volume boost (`40%–200%`), vibration, and wake lock support.
- **PR Tracking & Lean Bulk Precision** — Tracks automatic estimated 1RM (e1RM) personal records, volume graphs, workout history, and pre-workout bodyweight trends.
- **Flex Studio (Shareable Story Cards)** — Generates crisp `1080×1920` PNG workout summary cards and shares them directly via Android's native share sheet.
- **Offline-First + Optional Cloud Sync** — Saves everything locally in `localStorage` with one-tap JSON backup export/import, plus optional Firebase Email/Password + Firestore two-way sync.
- **Gym-Proof UX** — Elapsed workout clock, pause/resume support, and an Android back-button guard so you never lose an active session by accident.

---

## Screenshots

| Arena (Daily Split) | Active Workout (Push) | Bulk & Anabolic Check |
| :---: | :---: | :---: |
| <img width="260" alt="WhatsApp Image 2026-12-19 at 7 00 27 PM" src="https://github.com/user-attachments/assets/881b489a-d4ed-46b5-affe-2597707bbc7c" />| <img width="260" alt="WhatsApp Image 2026-12-19 at 7 00 26 PM" src="https://github.com/user-attachments/assets/ad2c8a8a-f378-4665-8107-ec1306e635c7" />| <img width="260" alt="WhatsApp Image 2026-12-19 at 7 02 47 PM" src="https://github.com/user-attachments/assets/0e229a67-1427-45b2-abae-865ff663f875" />
 |

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Android Shell** | Kotlin, AndroidX (`WebView` with hardware acceleration & 120Hz display request, `NotificationCompat`, `FileProvider`) |
| **Frontend (Bundled)** | HTML5, Vanilla JS (ES6+), local Tailwind CSS (`tailwind.min.js`), Lucide Icons, Web Audio API, HTML5 Canvas |
| **Build System** | Gradle (Kotlin DSL), AGP `9.1.1`, Kotlin `2.2.10`, `compileSdk 36`, `targetSdk 36`, `minSdk 24` |
| **Optional Cloud** | Firebase Auth & Cloud Firestore (REST API on `file://` + Firebase JS SDK `11.6.1` on `http://`/`https://`) |

> **App Naming Note:** Launcher name and project identifier in this repo are **RepIt** (`com.aistudio.repit.kxmpzq`). If forking/rebranding, update `app_name` in `app/src/main/res/values/strings.xml`, `rootProject.name` in `settings.gradle.kts`, and `metadata.json`.

---

## Building Locally

### Prerequisites
- **Android Studio** (supporting AGP `9.1.1` / JDK 11+)
- **Android SDK:** `compileSdk 36`, `targetSdk 36`, `minSdk 24`

### 1. Clone the repository
```bash
git clone [https://github.com/](https://github.com/)<your-username>/<your-repo-name>.git
cd <your-repo-name><img width="738" height="1600" alt="WhatsApp Image 2026-12-19 at 7 00 27 PM" src="https://github.com/user-attachments/assets/8fa6b8df-adee-489b-b8c9-2a6886c6aeaf" />
<img width="738" height="1600" alt="WhatsApp Image 2026-12-19 at 7 00 27 PM" src="https://github.com/user-attachments/assets/94e46928-7001-49f5-a921-978036248d59" />
