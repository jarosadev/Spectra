<div align="center">

<img src="assets/qscan-icon.svg" alt="QScan Logo" width="88" height="88" />

# QScan

**100% offline, privacy-first native Android QR & Barcode Studio**
built with Kotlin, Jetpack Compose, Material 3, CameraX, ML Kit, ZXing, and Haze Liquid Glass.

![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84?style=flat-square&logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?style=flat-square&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)
![Offline](https://img.shields.io/badge/Network-100%25%20Offline-10B981?style=flat-square)
![Languages](https://img.shields.io/badge/Languages-EN%20%7C%20ES-6366F1?style=flat-square)

</div>

---

## Screenshots

<p align="center">
  <img src="assets/screenshots/home-dark.png" alt="Home — Obsidian Dark" width="31%" />
  &nbsp;
  <img src="assets/screenshots/home-light.png" alt="Home — Pearl Light" width="31%" />
  &nbsp;
  <img src="assets/screenshots/studio-qr.png" alt="Code Studio — Live QR Generator" width="31%" />
</p>

<p align="center">
  <img src="assets/screenshots/glass-sheet.png" alt="Liquid Glass Bottom Sheet" width="31%" />
  &nbsp;
  <img src="assets/screenshots/saved-history.png" alt="Saved History & Filters" width="31%" />
  &nbsp;
  <img src="assets/screenshots/settings.png" alt="Appearance & Settings" width="31%" />
</p>

---

## Features

### Smart Offline Scanner
- **Real-time scanning** with CameraX + bundled on-device Google ML Kit (zero network calls).
- **Viewfinder HUD** with flashlight toggle, `0.5× / 1× / 2×` zoom presets, and tap-to-focus.
- **Continuous batch scan mode** with automatic deduplication for rapid multi-code capture.
- **Gallery & Share-to-Scan**: decode QR/barcodes from local photos via the Android Photo Picker or directly from any app via `ACTION_SEND` (`image/*`).

### QR & 1D/2D Barcode Studio
- **8 QR Payload Types**: URL / Web, Wi-Fi Network (`WPA/WPA2`, `WEP`, Open, hidden SSID), Contact (`vCard`), Calendar Event (`VEVENT`), Location (`geo:`), Phone (`tel:`), Email / SMS, and Plain Text.
- **1D & 2D Barcode Formats**: QR Code, EAN-13, EAN-8, UPC-A, Code 128, PDF417, Data Matrix, and Aztec.
- **Live Validation & GS1 Checksums**: real-time check digit verification and auto-completion for EAN-13, EAN-8, and UPC-A.
- **Custom Colors with WCAG 2.1 Contrast Guard**: live scannability feedback (optimal, low-contrast, or inverted warning).
- **One-Tap Export**: download crisp high-resolution PNGs to `Pictures/QScan`, share via `FileProvider`, or pin to Favorites.

### Context-Aware Actions & Local History
- **Native Android Actions**: connect to Wi-Fi networks, save vCards, add Calendar events, open Maps, dial numbers, compose Email/SMS, or launch URLs.
- **Local Room Database**: reactive search, combinable filters (All, Favorites, Scanned, Created, plus category chips), swipe-to-delete with Undo, and multi-select bulk actions.
- **Clipboard Smart Pill**: detects copied links, Wi-Fi payloads, phone numbers, or text for instant 1-tap QR creation.
- **Android Launcher Shortcuts**: long-press the app icon to jump straight to *Scan Now* or *Create QR*.

### Liquid Glass + Bento Design
- **Dual-intensity Liquid Glass** powered by [Haze 2.2.0](https://github.com/chrisbanes/haze): vivid refractive glass on the floating Home dock and controls, paired with ultra-soft frosted glass on Studio pills and draggable in-window bottom sheets.
- **Themes & Accents**: *Obsidian* (dark), *Pearl* (light), or *System*, with *Emerald*, *Ocean*, and *Amethyst* Aurora accents.
- **Bilingual (English & Spanish)** with instant flash-free per-app language switching (`AppCompatDelegate`).

---

## Privacy First

QScan **does not declare `android.permission.INTERNET`**. Every camera frame, barcode decode, QR generation, and saved record stays exclusively on your device.

---

## Tech Stack

| Layer | Technology |
| --- | --- |
| Language & UI | Kotlin 2.4 · Jetpack Compose (BOM `2026.12.00`) · Material 3 |
| Glassmorphism | Haze `2.2.0` (`haze`, `haze-glass`, `haze-glass-material3`) |
| Camera & Scanning | CameraX `1.7.0` · Bundled ML Kit Barcode Scanning `17.3.0` |
| Code Generation | ZXing Core `3.5.4` |
| Persistence | Room `2.8.5` (KSP) · Jetpack DataStore Preferences `1.3.0` |
| Navigation & Async | Navigation Compose `2.10.2` · Kotlin Coroutines & Flow |
| Testing | JUnit 4 · Coroutines Test (7 unit test suites) |

---

## Project Structure

```text
app/src/main/java/com/spectra/app/
├── data/          # Room DB, DataStore preferences, ZXing generator, PNG exporter, native intents
├── di/            # Manual dependency container
├── domain/        # Payload parser/builder, GS1 validator, WCAG contrast checker, batch deduplicator
└── ui/
    ├── components/  # LiquidGlassSurface, LiquidGlassBottomSheet, FloatingDock, AuroraBackdrop
    ├── details/     # Draggable Liquid Glass code details sheet
    ├── history/     # Saved codes search, filters, swipe-to-delete & multi-select
    ├── home/        # Bento quick-create grid, mode switcher & clipboard pill
    ├── scanner/     # CameraX + ML Kit scanner HUD & gallery decoder
    ├── settings/    # Theme, Aurora accent, language & scanner preferences
    ├── studio/      # Live QR & 1D/2D barcode generator + adaptive forms
    └── theme/       # Obsidian / Pearl palettes & typography
```

---

## Building & Testing

### Requirements
- JDK 21 (or Android Studio JBR)
- Android SDK (compileSdk `37.2`, minSdk `26`, targetSdk `36`)

### Commands

```bash
# Run all unit tests
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug

# Build minified release APK (R8 enabled)
./gradlew assembleRelease
```
