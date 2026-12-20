# DAWI

An offline-first local audio and video player for Android, built with privacy, Arabic RTL parity, and zero ads or tracking.

> **Current status:** `v1.0.0` is an early **debug preview release** shared transparently while a visual/design-system refactor is planned for **v1.1** (focusing on polish, widgets, contrast, and stability without adding new features).

## Key Features

- **Local Library & Playlists:** Browse `Songs`, `Albums`, `Artists`, `Folders`, `Playlists`, and `Videos`; drag-to-reorder playlists with 2×2 collage artwork; multi-select batch actions (`Add to playlist`, `Play next`, `Share audio`, `Hide`, `Delete`); search, sort, shuffle, and `Play all`.
- **Player & Synced Lyrics:** Embedded lyrics and local `.lrc` folder support, optional opt-in LRCLIB lookup (with `Strict Offline Mode`), timing/font controls, quote-sharing card, speed/pitch control, sleep timer, queue, and **A-B Repeat** across all audio items.
- **Sound Studio (10-Band EQ):** Built-in presets (`Normal`, `Classical`, `Dance`, `Flat`, `Folk`, `Heavy Metal`, `Hip-hop`, `Jazz`, `Quran / Clarity`, `Podcast`, `Custom`), Bass Boost, Room Reverb, Virtualizer, and Volume Boost.
- **Visualizers:** 4 selectable styles in Playback settings (`Glow ring`, `Radial`, `Spectrum`, `Wave`).
- **Customization:** 20+ themes, `Dark / Light / Follow System`, `Cover Glow`, blurred custom backdrop (blur and dim sliders), and 30 app icon variants with theme sync.
- **Filters & Privacy:** Category toggles (`Music`, `Quran`, `Podcast`), minimum duration filter, WhatsApp/Telegram/system clutter exclusion, zero accounts, zero ads, and no analytics/tracking.
- **Extras:** Local Profile (avatar, display name, Male/Female), quick Onboarding, `Stats & Memories` (heatmap + demo recap), gentle inactivity reminders, deep links/intents for playlists/tracks/Surahs, home screen widgets, on-demand GitHub Releases update checker, and an optional `Buy Me a Coffee` section with local mock/test chess-rank progression.

## Tech Stack & Privacy Audit

- **Stack:** Kotlin `2.0.21`, Jetpack Compose (Material 3), Media3 / ExoPlayer, `kapt` (no KSP).
- **Permissions Audit:** Merged manifest contains neither `RECORD_AUDIO` nor `SYSTEM_ALERT_WINDOW`.
- **Offline & Metadata:** Library and playback history stay on device. Network lyrics lookup (LRCLIB) is opt-in only; `Strict Offline Mode` blocks network requests.
- **Tests (v1.0.0):** 47 unit tests passed, 0 failed.

## Download & Known Issues

Download the preview build from the [Releases](https://github.com/AhmedMohamed144/DAWI-Player/releases) page.

Because `v1.0.0` is an early preview debug build, several known issues remain documented in the release notes, including:
- Home screen widget controls/tap actions across launchers (observed on HyperOS) and static logo previews in the picker.
- Light Mode Mini-player contrast and list row clipping behind the mini-player.
- Misplaced `Show categories` toggles inside `Library & Filters` (users cannot yet replace the top category row with playlists).
- Vertical text overlap and BiDi parentheses issues in `Memories` and the Share Quote card.
- Placeholder `Video` settings page, `0 min · 0 plays` summary inconsistency, and no export/import backup button yet.
- Localization currently limited to **English** and **Arabic (`العربية`)**.

> Note: Upgrading later from a debug-signed APK to a release-signed APK requires uninstalling the debug build first.

## Build From Source

```powershell
.\gradlew.bat --no-daemon :app:assembleDebug testDebugUnitTest
```

## Planned Next (v1.1 Refactor)

- Full Light Mode Mini-player fix and unified Design System (no diagonal gloss sheen, curated themes & icons, bundled Arabic + Latin font, reduced card soup).
- Reliable interactive home screen widgets with real layout previews.
- Clear category visibility controls / playlist-first filtering, plus BiDi and `Memories` / Share Quote fixes.
- Polished Profile achievements with updated cross-free 3D chess pieces (`Pawn → Bishop → Knight → Rook → Queen → King`).
- Expanded global language support (`fr`, `de`, `es`, `tr`, `zh`, `ja`, `ko`, `hi`).
