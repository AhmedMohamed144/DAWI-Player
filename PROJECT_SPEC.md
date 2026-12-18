# PulsePlay

PulsePlay is a local-first Android music and video player. It is designed to work without a network connection and must not request the `INTERNET` permission. Library access is limited to on-device media chosen through Android media permissions.

## Product direction

- Original PulsePlay identity, dark studio palette, energetic mint accent, and adaptive English/Arabic (RTL) interface.
- Cover-led Now Playing with animated transitions, a mini-player, lyrics, and selectable Canvas visualizers.
- Local audio playback with a Media3 playback service; local video playback with fullscreen controls and Android Picture-in-Picture.
- Search and selection for local media, Room-backed playlists, and playback effects where supported by the device.
- Accessibility labels for custom player controls; optional AMOLED black theme.
- No ads, network permission, remote artwork, or remote playback. Media permissions are used only to discover on-device files.

## Build configuration

- Gradle wrapper: 8.9; Android Gradle Plugin: 8.7.3; Kotlin: 2.0.21.
- Compile/target SDK 35, minimum SDK 26, Java/Kotlin bytecode target 17.
- Gradle daemon heap capped at 2048 MiB.
- Build locally with `./gradlew assembleDebug` (Windows: `.\gradlew.bat assembleDebug`).

## Implemented offline paths

- MediaStore discovery for audio and video, instant title/artist/album filtering, and press-and-drag multi-selection.
- Media3 ExoPlayer session service and foreground media controls, LRC file import/seek, four Canvas visualizers, and system audio effects.
- Room persistence for playlists and tracks, with drag reordering.
- Fullscreen local video, double-tap seeking, side brightness/volume gestures, and native PiP.
- Settings persist language and AMOLED selection locally; Arabic selection switches Compose layout direction to RTL.

## Delivery phases

1. **Foundation and visual system** — Android project, offline-only permissions, Compose shell, library navigation, and player surfaces.
2. **Music experience** — MediaStore library, Media3 service, visualizers, lyrics, transport controls, and equalizer/effects.
3. **Video and collection polish** — Room playlists, local video gestures and PiP, search/selection, and final verification.

Every phase requires an `assembleDebug` compile check. Local media playback requires a device/emulator with media files; the application itself does not need network access.
