# Lumora — Video, Music & Document Studio

A premium, offline-first Android application combining a **Media3 ExoPlayer video & music player**, a **native PDF viewer & annotation editor**, a **rich text/code/Markdown/JSON/CSV editor**, and an **internal storage file opener** with an **AES-256 encrypted Private Vault**.

## Download APK

Grab the latest installable APK from **[Releases](../../releases)** or from the [`apk/`](apk/) directory in this repository.

## Features

### 1. First-Launch Internal Storage Permission Gate
- Clear, privacy-first permission onboarding before scanning local files
- Handles Android 13–16 media permissions (`READ_MEDIA_VIDEO`, `READ_MEDIA_AUDIO`, `READ_MEDIA_IMAGES`, `POST_NOTIFICATIONS`)
- Handles Android 14+ **Partial Media Access** (`READ_MEDIA_VISUAL_USER_SELECTED`)
- Supports **All Files Access** (`MANAGE_EXTERNAL_STORAGE`) for browsing and saving edited PDFs/files directly to internal storage
- Includes a **File Picker fallback** (`OpenDocument`) if broad access is declined

### 2. Video Player (Media3 ExoPlayer 1.11.1)
- Supports MP4, MKV, WebM, MOV, AVI, FLV, and more
- **Continue Watching** row with persistent resume positions (Room)
- Folder chips, Grid/List toggle, sort by Date / Name / Duration / Size
- Fullscreen player with gestures:
  - Double-tap left/right to seek ±10s
  - Horizontal swipe to seek
  - Vertical left swipe for brightness, right swipe for volume
- Playback speed **0.25× – 3.0×**
- Aspect ratio modes (**Fit / Fill / Zoom**), screen lock, rotation toggle
- Embedded audio/subtitle track picker + external **SRT / VTT / ASS** subtitle loading
- **Picture-in-Picture (PiP)** mode with auto-enter when leaving the player

### 3. Music Player & Background Service
- Single **`MediaSessionService`** owns ExoPlayer so music continues in the background with lock-screen, notification, and headset controls
- Browse by **Songs**, **Albums**, **Artists**, and **Folders**
- Floating glassy **Mini-Player** above the bottom navigation bar
- Full-screen **Now Playing** view with animated artwork, shuffle, repeat (Off / All / One), and live queue sheet
- **10-Band Equalizer** with presets (*Flat, Deep Bass, Vocal Boost, Cinema, Rock, Electronic, Acoustic, Late Night*) and Bass Boost
- **Sleep Timer** (5 / 15 / 30 / 45 / 60 min or stop after current track)

### 4. PDF Viewer & Annotation Editor
- Crisp native rendering via Android `PdfRenderer`
- Pinch-to-zoom, pan, rotate page, and **Dark Reading Invert Mode**
- Annotation tools: **Pen**, **Highlighter**, **Text Notes**, **Eraser**, **Undo**, multi-color palette
- **Page Manager**: jump to any page, insert blank page, delete pages, and **Merge another PDF**
- **Real PDF Export**: saves flattened annotated/merged PDFs via Android `PdfDocument` (direct save to `Documents/Lumora/`, Save As via SAF, or Share)

### 5. Universal File Opener & Editor
- Smart Documents library (*All, PDF, Text & Code, Docs, Images, Archives, Other*) + full **Internal Storage Browser**
- Create new `.md`, `.txt`, `.json`, `.csv`, `.html`, `.srt` files and folders; rename, delete, share, Open With
- **Text & Code Editor**: line numbers toggle, monospace font, adjustable font size, Undo, **Find & Replace**, **JSON formatter/validator**, **CSV table preview**, **Markdown preview**, Save & Save As
- **Image Viewer**: pinch-zoom, pan, rotate
- **DOCX Reader**: extracts readable paragraphs directly from `.docx` XML
- **ZIP Archive Inspector & Extractor**: browse entries and extract safely (with zip-slip protection)

### 6. Playlists, Search & Encrypted Private Vault
- Unified **Favorites**, **Recently Played**, and custom playlists (mix videos & music, reorder items)
- Instant unified **Search** across videos, music, PDFs, and local documents
- **Private Vault**: AES-256-GCM encryption with keys stored in Android Keystore, unlocked via **Biometrics** (`BiometricPrompt`) or backup PIN

## Tech Stack

- **Language:** Kotlin 2.1.20
- **UI:** Jetpack Compose, Material 3 (Obsidian Dark default, Daylight light mode, Android 12+ Dynamic Color)
- **Media:** AndroidX Media3 `1.11.1` (ExoPlayer, Session, UI, Common, DataSource)
- **Storage & State:** Room `2.7.1`, DataStore Preferences `1.1.7`, MediaStore
- **Images & Video Thumbnails:** Coil `2.7.0` (`coil-compose` + `coil-video`)
- **Security:** AndroidX Biometric `1.1.0`, Android Keystore AES-256-GCM
- **SDK:** `minSdk = 26`, `targetSdk = 36`, `compileSdk = 36`

## Build From Source

```bash
./gradlew testDebugUnitTest assembleDebug
# Or release (shrunk & minified):
./gradlew assembleRelease
```

## License

MIT
