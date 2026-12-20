<div align="center">

<img src="assets/logo.png" alt="Rewind Logo" width="180" />

# Rewind

**A retro-futuristic, iPod-inspired Android MP3 player built with Jetpack Compose and Media3.**

![Android](https://img.shields.io/badge/Android-7.0%2B%20(API%2024%2B)-A855F7?style=for-the-badge&logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7C3AED?style=for-the-badge&logo=kotlin&logoColor=white)
![Version](https://img.shields.io/badge/Version-1.0-111111?style=for-the-badge)

[**Download APK (`Rewind-v1.0.apk`)**](./releases/Rewind-v1.0.apk) • [Screenshots](#screenshots) • [Features](#features) • [Build from Source](#build-from-source)

</div>

---

## Download

Grab the ready-to-install Android APK directly from this repository:

- **[`releases/Rewind-v1.0.apk`](./releases/Rewind-v1.0.apk)** (v1.0, debug-signed, ~28 MB, requires Android 7.0 / API 24 or higher)

### Installation
1. Download `Rewind-v1.0.apk` on your Android device.
2. Open the APK file and allow **Install unknown apps** if prompted.
3. Launch **Rewind** and grant audio access when prompted to automatically scan your local music library.

---

## Screenshots

| Now Playing (Pixel Matrix) | Now Playing (Spectrum Bars) | Now Playing (Volume & Format) |
| :---: | :---: | :---: |
| <img src="assets/screenshots/01-now-playing-matrix.jpg" width="240" alt="Now Playing Pixel Matrix Visualizer" /> | <img src="assets/screenshots/02-now-playing-spectrum.jpg" width="240" alt="Now Playing Spectrum Bars Visualizer" /> | <img src="assets/screenshots/03-now-playing-volume.jpg" width="240" alt="Now Playing Spectrum Bars and Volume Control" /> |

| Music Library | Settings & Customization |
| :---: | :---: |
| <img src="assets/screenshots/04-library.jpg" width="240" alt="Music Library" /> | <img src="assets/screenshots/05-settings.jpg" width="240" alt="Settings and Click Wheel Customization" /> |

---

## Features

- **Classic Click Wheel Navigation** — Interactive virtual click wheel with tactile scrubbing, playback controls, center button mode cycling, and optional click-wheel tick feedback.
- **Live Audio Visualizer Deck** — Zero-permission real-time PCM audio analyzer powering **Pixel Matrix** and **Spectrum Bars** visualizers right inside the tiltable 3D-inspired player frame (with live format badges such as `MP3` / `M4A`).
- **Automatic Local Music Scanning** — Automatically detects and watches local audio files (`MP3`, `FLAC`, `WAV`, `AAC`, `M4A`, `OGG`, `OPUS`, `WMA`, `AMR`, `3GP`, `WEBM`) via MediaStore, plus zero-permission individual file import via Android's Storage Access Framework.
- **Complete Library Organization** — Browse by **Songs**, **Albums**, **Artists**, **Playlists**, **Favorites**, **Recently Played**, and **Recently Added**, with search, sorting, and floating mini-player controls.
- **Playlists & Queue Management** — Create, rename, delete, reorder, play, and shuffle playlists; favorite tracks persistently across sessions; add songs to play next or queue.
- **Media3 Background Playback** — Foreground `MediaSessionService` powered by ExoPlayer with audio focus handling, headphone-disconnect auto-pause, lock screen / notification controls, shuffle, and repeat modes.
- **Equalizer & Audio Effects** — Built-in interface for device `Equalizer`, `BassBoost`, and `Virtualizer` effects where supported by hardware.
- **Deep OLED Customization** — Customize **Click Wheel Skins** (Purple Neon, Retro Pixel, Cyber, and more), **Device Themes** (Purple Neon, Classic Black, etc.), **Accent Glow Colors**, **Device Shells** (iPod Chassis, Obsidian Deck, Pixel Console), and **Typography**.

---

## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose + Material Design 3
- **Audio Playback:** AndroidX Media3 (ExoPlayer + MediaSessionService)
- **Audio Analysis:** Custom ExoPlayer `BaseAudioProcessor` (PCM FFT / waveform)
- **Local Persistence:** Room Database + Preferences DataStore
- **Image Loading & Color:** Coil + AndroidX Palette
- **Fonts:** Silkscreen, Space Grotesk, Inter, JetBrains Mono (bundled locally in `res/font/`)

---

## Permissions

| Permission | Purpose |
| :--- | :--- |
| `READ_MEDIA_AUDIO` / `READ_EXTERNAL_STORAGE` (≤ API 32) | Automatically scan local music files on your device |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | Keep music playing in the background with notification controls |
| `POST_NOTIFICATIONS` | Show media playback controls in the notification shade (Android 13+) |
| `WAKE_LOCK` | Prevent playback interruptions when the screen turns off |
| `MODIFY_AUDIO_SETTINGS` | Enable device equalizer, bass boost, and virtualizer controls |

---

## Build from Source

```bash
git clone <your-repo-url>
cd Rewind
./gradlew :app:assembleDebug
```

The compiled APK will be generated at `app/build/outputs/apk/debug/app-debug.apk`.

---

## Project Structure

```text
├── assets/
│   ├── logo.png              # Final Rewind app logo
│   └── screenshots/          # Real device screenshots
├── releases/
│   └── Rewind-v1.0.apk       # Ready-to-download Android APK
├── app/                      # Android application module (Kotlin / Compose)
├── gradle/                   # Gradle wrapper & version catalog
└── README.md
```
