# Lumora — Video, Music, Link Downloader & Document Studio

A premium, pure-OLED (**X-inspired `#000000`**) offline-first Android application combining a **Media3 ExoPlayer 1.11.1 video & music player**, a **direct Link Downloader**, a **native PDF viewer & annotation editor**, a **rich text/code/Markdown/JSON/CSV editor**, and an **internal storage file opener** with an **AES-256 encrypted Private Vault**.

## Download APK

- **Latest Release (`v3.0.0`, 4.6 MB):** [Lumora-v3.0.0-release.apk](https://github.com/Mohammad3786/lumora-media-studio/raw/main/apk/Lumora-v3.0.0-release.apk)
- **Browse Releases:** [Releases](../../releases) · [`apk/`](apk/)

## What's New in v3.0.0
- **Fixed video playback compatibility:** `TextureView`-backed `PlayerView` (fixes black screens & enables mirror flip/snapshots), `DefaultRenderersFactory` decoder fallback, standards-compliant extractors, HTTP cross-protocol redirects, automatic `file://` URI fallback retry, safe resume bounds, container sniffing, and actionable **Retry / Disable Audio / Open External** error controls.
- **Fixed video thumbnails & names on open:** Globally registered Coil `VideoFrameDecoder.Factory()`, cached requests, fixed Android 14+ `READ_MEDIA_VISUAL_USER_SELECTED` partial access auto-scan, and added direct storage folder scanning (DCIM, Movies, Downloads, WhatsApp, Telegram).
- **Video Folders & Organization:** Dedicated **Folders** tab with video cover thumbnails, **Create Video Folder**, and **Move Video to Folder**.
- **Supercharged Pro Video Player:** Top bar with live clock & battery %, **Cast**, **HD/HW**, **CC**, **Queue**, and **More**; scrollable circular quick-tools (**Night Mode** with dimmer slider, **A–B Repeat** with markers, **Pop-up Play / PiP**, **Equalizer**, **Mirror**, **Landscape Lock**, **Mute**, **Background Play**, **Speed**, **PNG Snapshot**, **Pinch-to-Zoom**, **Audio-Only Mode**, **Loop Mode**, **Sleep Timer**); subtitle size & opacity; smooth accumulated vertical volume drag; fine speed slider (`0.25x–3.0x`).
- **Link Downloader (`Links` tab + Share-to-Lumora):** Download direct HTTP/HTTPS videos, audio, PDFs, or any file URL with live MB/s speed, ETA, custom filename, smart folder target, **Stream URL**, cancel/retry, Room history, and automatic `MediaScanner` indexing.
- **Expanded PDF & Text/Code Editors:** PDF **Box & Line** shapes, stroke width slider, Undo/Redo, Clear Page, quick Stamps, Duplicate & Reorder pages, aspect-ratio aligned annotation canvas, and non-cancellable close leak fix. Text Editor adds **Redo**, **Word Wrap**, **Text Tools** (UPPER/lower, Sort, Dedupe, Trim, JSON Pretty/Minify, Base64 Encode/Decode, Timestamp, Checklist), Stats dialog, and **Export-to-PDF**.
- **Bug-Audit Hardening:** Streaming AES-256-GCM encryption/decryption in Private Vault (prevents OOM on large videos), Android 8–10 `BiometricPrompt` crash fix, rotated PDF export math fix, `FileBrowserRepository` bounded reads & safe `"w"` writes, `AudioEffectsManager` session retry fix, ZIP extraction Scoped Storage fallback, root-dir `BackHandler` fix, Search bounds check, and create-and-add playlist dialog fix.

## Features

### 1. First-Launch Internal Storage Permission Gate
- Privacy-first onboarding before scanning local files
- Android 13–16 media permissions (`READ_MEDIA_VIDEO`, `READ_MEDIA_AUDIO`, `READ_MEDIA_IMAGES`, `POST_NOTIFICATIONS`)
- Android 14+ **Partial Media Access** (`READ_MEDIA_VISUAL_USER_SELECTED`)
- **All Files Access** (`MANAGE_EXTERNAL_STORAGE`) for direct browsing and saving edits
- **File Picker fallback** (`OpenDocument`)

### 2. Video Player (Media3 ExoPlayer 1.11.1 + TextureView)
- Supports MP4, MKV, WebM, MOV, AVI, FLV, TS, and direct HTTP/HTTPS streams
- **Videos / Folders / Recent** tabs with cover thumbnails, sorting, Grid/List toggle, folder creation, and move-to-folder
- Gestures: double-tap ±10s, horizontal swipe seek, vertical left brightness, accumulated vertical right volume, pinch-to-zoom (`1x–4x`)
- A–B Repeat loop, Night Mode dimmer, Mirror flip, PNG Snapshot to `Pictures/Lumora`, Audio-Only mode, PiP, Sleep Timer, subtitles (`SRT/VTT/ASS`)

### 3. Music Player & Background Service
- Single **`MediaSessionService`** owns ExoPlayer for lock-screen, notification, and headset controls
- Browse by **Songs**, **Albums**, **Artists**, and **Folders**
- Floating mini-player, full-screen OLED **Now Playing**, queue sheet, **10-Band Equalizer & Bass Boost**, and **Sleep Timer**

### 4. Link Downloader
- Direct HTTP/HTTPS downloads with redirects, `Content-Disposition` filenames, live MB/s + ETA, cancel/retry, and Room persistence
- Receives shared URLs via Android **Share → Lumora** (`ACTION_SEND`)
- **Stream** button plays direct media links immediately in ExoPlayer

### 5. PDF Editor & File Opener Suite
- Native `PdfRenderer` + `PdfDocument` editor: Pen, Highlighter, Box, Line, Text/Stamps, Eraser, Undo/Redo, Clear Page, Dark Reading Mode, Rotate, Blank Page, Duplicate, Reorder, Merge PDF, and real PDF export
- Text & Code Editor: line numbers, word wrap, Undo/Redo, Find & Replace, JSON Pretty/Minify, CSV table preview, Markdown preview, text transforms, Base64, Stats, and Export-to-PDF
- Image Viewer (pinch-zoom/rotate), DOCX XML reader, ZIP inspector & safe extractor, universal Open With / Share

### 6. Playlists, Unified Search & Private Vault
- Unified Favorites, Recently Played, and custom reorderable playlists (accessible from Settings)
- Instant cross-media & file search
- **Private Vault**: streaming AES-256-GCM encryption via Android Keystore, unlocked with Biometrics or backup PIN

## Tech Stack
- **Language:** Kotlin 2.1.20
- **UI:** Jetpack Compose, Material 3 (X-inspired `#000000` OLED Dark, Daylight light mode, Android 12+ Dynamic Color)
- **Media:** AndroidX Media3 `1.11.1` (ExoPlayer, Session, UI, Common, DataSource, Extractor)
- **Storage & State:** Room `2.7.1` (DB v2), DataStore Preferences `1.1.7`, MediaStore
- **Images & Video Thumbnails:** Coil `2.7.0` (`coil-compose` + `coil-video` with `VideoFrameDecoder`)
- **Security:** AndroidX Biometric `1.1.0`, Android Keystore streaming AES-256-GCM
- **SDK:** `minSdk = 26`, `targetSdk = 36`, `compileSdk = 36`

## Build From Source
```bash
./gradlew testDebugUnitTest assembleDebug
# Release (R8 minified & shrunk):
./gradlew assembleRelease
```

## License
MIT
