# RepIt — Aesthetic Workout & Fitness Tracker

A dark-mode, offline-first Android workout and fitness tracking app built as a native Kotlin `WebView` host wrapping a self-contained single-page web application (`app/src/main/assets/index.html`). It tracks progressive overload, workout splits, personal records (PRs), lean bulk bodyweight trends, rest timers with synthesized audio cues, and optional Firebase cloud backup/sync.

> **App Naming Note:** The launcher name and project identifier in this repository are **RepIt** (`com.aistudio.repit.kxmpzq`). If you fork or rebrand the app, update `app_name` in `app/src/main/res/values/strings.xml`, `rootProject.name` in `settings.gradle.kts`, and `metadata.json`.

---

## Main Features

- **5-Day Aesthetic Split & Custom Splits**
  - Preconfigured 5-day training split:
    1. Push (Upper & Lower Chest Sweep)
    2. Pull (Back Width & Bicep Peaks)
    3. Legs & Weak Points (Volume)
    4. Upper Body (Foundation & Density)
    5. Lower Body (Leg Mass & Core)
  - Configurable rest days of the week and 29 built-in exercises with biomechanical instructions, plus custom exercises.
- **Active Workout Logging**
  - Track exercises, sets, reps, weights, per-exercise unit preferences (`KG` / `LB`), and equipment types.
  - Elapsed workout clock, pause/resume support, and Android back-button guard to prevent accidentally losing an active session.
- **Progressive Overload & Plate Calculator**
  - Automatic progressive overload recommendations and one-tap application.
  - Standard Olympic barbell plate calculator displayed inside the rest timer.
- **Workout History, Progress Charts & Personal Records (PRs)**
  - Complete workout history with volume tracking and progression graphs.
  - Automatic PR tracking based on estimated 1RM (e1RM).
  - Pre-workout bodyweight prompt and lean bulk precision weight trend tracking.
- **Rest Timer with Synthesized Audio & Native Alerts**
  - 6 synthesized Web Audio alert sounds (`Boxing Bell`, `Digital Beep`, `Zen Chime`, `Power Pulse`, `Wood Click`, `Rock Guitar`) routed through standard media audio so they play automatically through headphones, Bluetooth earbuds, or speakers.
  - Configurable volume presets and slider (`40%`–`200%`), vibration feedback, partial wake lock scheduling, and Android notification channel (`repit_rest_timer`).
- **Shareable Workout Story Cards (Flex Studio)**
  - Generates `1080×1920` PNG workout summary cards using HTML5 Canvas and shares them via the native Android share sheet (`FileProvider`) or Web Share API.
- **First-Time Onboarding & Settings**
  - 3-step onboarding wizard (athlete callsign, starting bodyweight, cloud account / rest days).
  - Pre-workout reminder notifications, streak & XP rank system, developer diagnostics/telemetry panel, and optional 4-month mock preview toggle.
- **Offline-First Storage & Backup**
  - Saves all state locally in `localStorage` so the app works without internet access.
  - JSON backup export and import for manual cross-device transfers.
- **Firebase Authentication & Firestore Cloud Sync**
  - Email/Password authentication and Firestore REST API two-way sync (smart merge for workout history, PRs, weigh-ins, splits, custom exercises, and preferences).
  - Includes an in-app Firebase configuration wizard and a native Android account picker bridge (see [Known Authentication Limitation](#known-limitations) below).

---

## Technology Stack

- **Android Shell:** Kotlin, AndroidX (`ComponentActivity`, `ActivityResultContracts`, `NotificationCompat`, `FileProvider`, `ViewCompat`), Android `WebView` with hardware acceleration and 120Hz display mode request.
- **Build System:** Gradle (Kotlin DSL), AGP `9.1.1`, Kotlin `2.2.10`, Version Catalog (`gradle/libs.versions.toml`), Secrets Gradle Plugin `2.0.1`, Google Services Plugin `4.5.0`.
- **Frontend (bundled in `app/src/main/assets/`):** HTML5, Vanilla JavaScript (ES6+), locally bundled Tailwind CSS (`tailwind.min.js`), locally bundled Lucide icons (`lucide.min.js`), Web Audio API, HTML5 Canvas.
- **Fonts & Media:** Google Fonts (`Plus Jakarta Sans`, `Teko`, `JetBrains Mono`) when online, bundled `repit_logo.png` and `physique_bg.jpg`, plus Unsplash stock imagery URLs when online.
- **Cloud Services (client-side):** Firebase Authentication & Cloud Firestore (via REST API on `file://` origins and Firebase JS SDK `11.6.1` dynamic imports on `http://`/`https://` origins).

> **Note on Gradle Dependencies:** The project template includes Jetpack Compose, Room, Retrofit, OkHttp, Moshi, Firebase AI, and App Check libraries in `app/build.gradle.kts`, though the current implementation runs through the native `WebView` shell in `MainActivity.kt`.

---

## Screenshots

Add screenshots of the app in a `docs/screenshots/` folder and replace the placeholders below:

```markdown
| Dashboard | Active Workout | Progress & PRs | Rest Timer & Settings |
| :---: | :---: | :---: | :---: |
| ![Dashboard](docs/screenshots/dashboard.png) | ![Workout](docs/screenshots/workout.png) | ![Progress](docs/screenshots/progress.png) | ![Settings](docs/screenshots/settings.png) |
```

---

## Prerequisites

- **Android Studio** (recent version supporting AGP `9.1.1` / JDK 11+)
- **JDK 11** or higher (Gradle targets `JavaVersion.VERSION_11`)
- **Android SDK:** `compileSdk 36` (minor API level 1), `targetSdk 36`, `minSdk 24`
- **Node.js** (optional — only useful for validating inline JS in `app/src/main/assets/index.html`)

---

## Installation & Running Locally

### 1. Clone the repository

```bash
git clone https://github.com/<your-username>/<your-repo-name>.git
cd <your-repo-name>
```

### 2. Debug keystore (for fresh clones)

`debug.keystore` is excluded from Git for safety. Before running a debug build on a new machine, generate a standard local debug keystore in the project root:

```bash
keytool -genkeypair -v \
  -keystore debug.keystore \
  -storepass android \
  -alias androiddebugkey \
  -keypass android \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000 \
  -dname "CN=Android Debug,O=Android,C=US"
```

*(Or update `signingConfigs.debugConfig` in `app/build.gradle.kts` to point to `~/.android/debug.keystore`.)*

### 3. Open in Android Studio or build via CLI

- **Android Studio:** Choose **File → Open**, select the repository folder, let Gradle sync, and click **Run** on an emulator or physical Android device (API 24+).
- **Command Line:**

  ```bash
  ./gradlew :app:assembleDebug
  ```

  To run local unit tests:

  ```bash
  ./gradlew :app:testDebugUnitTest
  ```

### 4. Optional environment variables

Copy `.env.example` to `.env` if you configure release signing or future secrets:

```bash
cp .env.example .env
```

Release signing reads these environment variables in `app/build.gradle.kts`:

- `KEYSTORE_PATH` (defaults to `./my-upload-key.jks`)
- `STORE_PASSWORD`
- `KEY_PASSWORD`

Never commit `.env`, `*.jks`, `*.keystore`, or `debug.keystore.base64`.

---

## Firebase Configuration Instructions

The app uses Firebase for optional Email/Password authentication and Firestore cloud sync. Because this is a client-side app, Firebase web config values (`apiKey`, `authDomain`, `projectId`, `storageBucket`, `messagingSenderId`, `appId`, `measurementId`) identify the project — **they are NOT private Admin SDK secrets**. Do **never** commit a Firebase service account JSON key.

### To connect your own Firebase project:

1. Create a project in the [Firebase Console](https://console.firebase.google.com/).
2. Enable **Authentication → Sign-in method → Email/Password** (and **Google** if using a hosted `http://`/`https://` origin).
3. Create a **Cloud Firestore** database and publish strict per-user security rules:

   ```javascript
   rules_version = '2';
   service cloud.firestore {
     match /databases/{database}/documents {
       match /repit_users/{userId} {
         allow read, write: if request.auth != null && request.auth.uid == userId;
       }
     }
   }
   ```

4. Register a **Web App (`</>`)** in Project Settings and copy your `firebaseConfig`.
5. Either:
   - Replace `HARDCODED_FIREBASE_CONFIG` in `app/src/main/assets/index.html`, **or**
   - Paste your `firebaseConfig` into the app's Firebase Config Wizard (stored locally in `localStorage`).
6. *(Optional)* Restrict your Firebase Web API key in **Google Cloud Console → APIs & Services → Credentials** to the specific APIs your app uses (Identity Toolkit API, Token Service API, Cloud Firestore API) and authorized HTTP referrers where applicable.
7. *(Optional, for native Firebase Android SDK features)* Download `google-services.json` into `app/google-services.json`. The project builds cleanly without it because `googleServices.missing.passthrough=true` is set in `gradle.properties`.

---

## Project Structure

```text
.
├── app/
│   ├── build.gradle.kts              # Android module config, signing, and dependencies
│   ├── proguard-rules.pro            # ProGuard / R8 rules
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml   # Permissions, MainActivity, FileProvider
│       │   ├── assets/
│       │   │   ├── index.html        # Complete RepIt web app (UI, JS engine, Firebase sync)
│       │   │   ├── tailwind.min.js   # Bundled Tailwind CSS runtime
│       │   │   ├── lucide.min.js     # Bundled Lucide icon library
│       │   │   ├── repit_logo.png    # App logo asset
│       │   │   └── physique_bg.jpg   # Background image asset
│       │   ├── java/com/example/
│       │   │   ├── MainActivity.kt   # WebView host, lifecycle, timers, JS bridge
│       │   │   └── ui/theme/         # Template Compose theme files (currently unused)
│       │   └── res/                  # Launcher icons, colors, strings, themes, XML rules
│       ├── test/                     # Local JUnit & Robolectric sample tests
│       └── androidTest/              # Instrumented sample test
├── gradle/
│   ├── libs.versions.toml            # Dependency & plugin version catalog
│   └── wrapper/                      # Gradle wrapper jar and properties
├── build.gradle.kts                  # Top-level Gradle plugins
├── settings.gradle.kts               # Project name ("RepIt") & module includes
├── gradle.properties                 # Gradle JVM and build flags
├── metadata.json                     # AI Studio app metadata
├── .env.example                      # Example env vars (no secrets)
└── .gitignore                        # Excludes secrets, keystores, builds, and temp files
```

---

## Known Limitations

- **Native Google Sign-In bridge:** On the Android APK, `AndroidBridge.launchGoogleAccountPicker()` opens Android's `AccountManager` email chooser and generates a local UID without exchanging a Google ID token for a Firebase Auth session token. Use **Email/Password** authentication for verified Firestore cloud sync until migrated to Credential Manager + Firebase Auth.
- **Mobile-first layout:** The web UI is centered and constrained to a mobile-first width (`max-w-[480px]`). It works on desktop browsers as a centered phone-style column rather than a wide multi-column dashboard.
- **Runtime notification permission:** `POST_NOTIFICATIONS` is declared in `AndroidManifest.xml`, but Android 13+ (API 33+) requires requesting it at runtime inside `MainActivity.kt` before system notifications will appear unless enabled manually in Android settings.
- **Single-file frontend:** Most application logic and markup live in `app/src/main/assets/index.html` (~15,300 lines), which makes modular refactoring a great future contribution.

---

## Contributing

Contributions are welcome! To contribute:

1. Fork this repository and create a feature branch: `git checkout -b feature/your-change`.
2. Keep changes focused and preserve the existing dark-mode UI (`#090B10` / `#2EE59D` palette) unless proposing an agreed design change.
3. Never commit API keys, `google-services.json`, `.env`, keystores, or build artifacts.
4. Test your changes on an Android device/emulator (API 24+) and verify `./gradlew :app:assembleDebug` and `./gradlew :app:testDebugUnitTest` pass.
5. Open a pull request describing what changed and why.

---

## License

No license has been selected yet. Until the repository owner chooses and adds a `LICENSE` file, **all rights are reserved** by the original author.
