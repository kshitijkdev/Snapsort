# SnapSort — Smart Screenshot Gallery for Android

SnapSort is an Android application that automatically discovers screenshots taken in other apps, categorises them on-device using ML Kit Text Recognition and rule-based layout heuristics, and presents them in a searchable gallery. Original screenshots remain untouched in the system gallery.

---

## Features

- **Automatic Discovery**: Automatically indices screenshots created outside SnapSort via `MediaStore.Images.Media` ContentObserver triggers and background WorkManager catch-up sync.
- **On-Device OCR & Recognition**: Uses bundled ML Kit Text Recognition for fast, private, on-device OCR without external service uploads.
- **7 Primary Categories**: Categorises screenshots into **Medical**, **Shopping**, **Food**, **Education**, **Finance**, **Travel**, and **Other**, plus contextual tags (`Receipt`, `Prescription`, `Ticket`, `Document`).
- **Needs Review Flow**: Low-confidence or ambiguous items are flagged into a "Needs Review" queue for 1-tap user confirmation.
- **Manual Overrides with Undo**: Change any screenshot's category at any time with an instant **Undo** action. Manual choices are preserved as overrides during future re-scans.
- **Real-Time Text Search**: Search screenshots by text inside the image, category name, display name, or tags, complete with highlighted text match snippets.
- **Archivist Desk UI Design**: Custom Jetpack Compose interface matching the Archivist Desk design specification, supporting light/dark themes and tablet split-pane views (`screenWidthDp >= 600`).
- **Privacy First**: All metadata and OCR text stay 100% local on your device. Original screenshots are never deleted, copied, or modified.

---

## Technology Stack

- **UI**: Jetpack Compose, Material 3, Navigation Compose, Coil Compose
- **Database**: Room Database with KSP code generation
- **ML / Recognition**: Google ML Kit Text Recognition (`com.google.mlkit:text-recognition:16.0.1`)
- **Background Work**: `ContentObserver` + WorkManager (`androidx.work:work-runtime-ktx:2.10.0`)
- **Language & Platform**: Kotlin 2.0+, Android SDK 35/37 (Min SDK 29 / Android 10+)
- **Build System**: AGP 9.2.1, Gradle 9.4.1

---

## Build & Installation

### Requirements
- Android Studio Ladybug (or newer)
- JDK 17 / 21
- Android SDK Platforms 35 and 37

### Build Debug APK
```bash
./gradlew assembleDebug
```
The compiled APK will be located at:
`app/build/outputs/apk/debug/app-debug.apk`

### Run Unit Tests
```bash
./gradlew testDebugUnitTest
```

### Install onto Device / Emulator
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n dev.kshitijk.snapsort/.MainActivity
```

---

## Verified Device Testing

- **Emulator**: Tested & verified on `Medium_Phone_API_37.0` (Android 17 / API 37, x86_64).
- **Physical Device**: Physical Samsung Galaxy Tab S6 Lite verification ready to run upon connecting the physical device.

---

## Known Limitations & Operating Characteristics

1. **Background Scheduling**: On certain OEM ROMs (e.g. Samsung One UI, Xiaomi MIUI), strict battery optimization or force-stopping SnapSort can pause background ContentObservers until SnapSort is next opened. An incremental catch-up scan executes whenever the app is brought to the foreground.
2. **OCR Language Scope**: On-device ML Kit Text Recognition is configured for Latin-script text recognition. Non-Latin scripts default to rule-based fallback categorization.
3. **Storage Access**: On Android 14+ (API 34+), granting "Partial Access" limits automatic discovery to the selected photo scope. Full access is recommended for seamless automatic screenshot discovery.
