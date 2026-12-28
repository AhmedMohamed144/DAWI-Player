# Agent Logs

## 2026-12-19 — Initial scaffold

- Workspace had no Android project; created a new Kotlin/Compose Android application named PulsePlay.
- Added an explicit no-`INTERNET` manifest and Media3/Room/Compose dependencies.
- Established a premium dark studio UI shell with original PulsePlay branding and library/player navigation.
- Added the Gradle 8.9 wrapper scripts and official wrapper bootstrap JAR.

## Phase 1 — Foundation

- Added the Compose theme, local library shell, custom app icon, offline manifest, and build documentation.
- Compile check: `.\gradlew.bat assembleDebug` could not start because `java.exe` is not installed/on `PATH`.
- Static check: Android manifest and icon XML parse; `INTERNET` is not declared.

## Phase 2 — Music playback

- Added MediaStore audio/video queries, a Media3 `MediaSessionService`, track transport, local LRC parsing/import, four animated visualizer styles, and an audio-effects sheet.
- Added focused unit tests for multiple LRC timestamps and active-line selection.
- Compile check: blocked by the same missing Java runtime; no Kotlin/Android compiler was available.

## Phase 3 — Video and playlists

- Added Room playlist/track persistence and long-press drag reordering, Arabic/RTL and AMOLED settings, fullscreen local video gestures, and Android PiP.
- Compile check: attempted with `.\gradlew.bat assembleDebug`; blocked because `java.exe` is unavailable. Android SDK command-line tools were not enough to build without a JDK and installed SDK platforms.
- Permission audit: no `INTERNET` or `SYSTEM_ALERT_WINDOW`; PiP is declared on the player activity.

## 2026-12-19 — Build verification

- Configured `local.properties` to use the installed Android SDK; Java 17 and Android SDK 35 were available.
- Fixed Kotlin compile errors: stabilized the delegated artwork bitmap before smart-casting, replaced an unavailable icon reference, imported `statusBars`, and moved localized video gesture labels out of pointer callbacks.
- `.\gradlew.bat assembleDebug --no-daemon`: **BUILD SUCCESSFUL**.
- `.\gradlew.bat testDebugUnitTest --no-daemon`: **BUILD SUCCESSFUL**.
- Audited both merged debug manifests; neither declares `android.permission.INTERNET` nor `android.permission.SYSTEM_ALERT_WINDOW`.
- Verified APK metadata with `aapt`: `app\build\outputs\apk\debug\app-debug.apk` (20,604,595 bytes), package `com.pulseplay`, compile SDK 35.

## 2026-12-19 — Polish Pass 2

- Added 11-theme persisted theme engine, Cover Glow palette sampling, artwork backdrops, and quick/theme gallery controls.
- Upgraded Now Playing visuals and transport, custom thin sliders, complete utility row, queue, sleep timer, and mini-player gestures/progress.
- Expanded Sound Studio FX toggles/intensity/reset behavior and safely mapped equalizer bands.
- Upgraded video controls with thin scrubbing, lock, aspect, speed, and rotation while retaining PiP and gestures.
- `.\gradlew.bat assembleDebug --no-daemon`: **BUILD SUCCESSFUL**.
- `.\gradlew.bat testDebugUnitTest --no-daemon`: **BUILD SUCCESSFUL**.
- Merged manifest audit: neither `android.permission.INTERNET` nor `android.permission.SYSTEM_ALERT_WINDOW` is present.
- APK: `app\build\outputs\apk\debug\app-debug.apk`, 20,897,082 bytes.

## 2026-12-19 — Device polish and local discovery

- Unified the selected theme/cover-derived accent across the player, library, visualizers, mini-player, Video Player, Sound Studio, and Material controls; upgraded theme previews and Cover Glow backdrop lighting.
- Locked scrubbing, transport, Mini-player progress, Video Player progress, and EQ bands/readouts to LTR; sanitized unknown metadata and improved Arabic song counts and title direction.
- Added persisted minimum-duration, WhatsApp/system, Telegram, WhatsApp-video, and folder filters, Artists/Folders library tabs, and library rescan controls.
- Connected offline per-track lyric discovery (private manual LRC files, embedded metadata, sidecars, and optional SAF folder), with source, timing, font-size, and seek controls.
- Polished playlist artwork, safe delete confirmation, track overflow actions, and video duration refresh on ready/end.
- Kept KAPT and existing dependency set; `gradle.properties` retains `org.gradle.jvmargs=-Xmx2048m`.
- `.\gradlew.bat assembleDebug --no-daemon`: **BUILD SUCCESSFUL**.
- `.\gradlew.bat testDebugUnitTest --no-daemon`: **BUILD SUCCESSFUL**.
- Merged debug manifest audit: neither `android.permission.INTERNET` nor `android.permission.SYSTEM_ALERT_WINDOW` is present.
- APK: `app\build\outputs\apk\debug\app-debug.apk`, 20,966,619 bytes.

## 2026-12-19 - Player, lyrics, and EQ polish

- Updated the Player/Lyrics segmented control, added the temporary visualizer-style pill, cover-derived radial glow, and a visibility-gated shared animation clock for visualizer motion and artwork beat scaling.
- Restyled EQ preset chips and vertical bands, preserved RTL sheet layout while keeping controls LTR, and added scroll clearance below Volume Boost.
- Removed the duplicate lyrics selector; added timed-lyrics offset controls, a fade mask, spring-driven active-line scrolling, active/inactive emphasis, and progressive karaoke fill.
- `.\gradlew.bat --no-daemon assembleDebug testDebugUnitTest`: **BUILD SUCCESSFUL**; includes `LrcLyricsTest`.
- Merged permission set matched the pre-change baseline. `RECORD_AUDIO` and `INTERNET` are absent.
- APK: `app\build\outputs\apk\debug\app-debug.apk`, 20,982,532 bytes.

## 2026-12-19 - Library, playlists, and settings refinement

- Added compact sortable Songs rows, album/artist artwork grids with filterable detail lists, and MediaStore Date Added sorting.
- Added playlist track/duration summaries and a 2x2 artwork hero with Play and Shuffle while retaining drag reordering.
- Replaced the settings sheet with full-screen, searchable section navigation; moved theme, library-filter, lyrics, and language controls into bilingual sections.
- Clarified globally overridden folder filters and restyled library rescan and lyrics-folder actions.
- `.\gradlew.bat --no-daemon assembleDebug testDebugUnitTest`: **BUILD SUCCESSFUL**.
- Merged manifest checks: `INTERNET`, `RECORD_AUDIO`, and `SYSTEM_ALERT_WINDOW` are absent.
- APK: `app\build\outputs\apk\debug\app-debug.apk`, 21,060,070 bytes.

## 2026-12-19 - Tier-1 stages A, B, and C

- Stage A: bumped Room from v1 to v2 with one additive migration and exported schema `app/schemas/com.pulseplay.data.PulsePlayDatabase/2.json`; added play events, track stats, lyrics cache, EQ profile, WAL/db/shm pre-migration backup, stable MediaStore media keys, wall-clock play counting, favorites, and the five smart playlist rules.
- Stage B: added stats aggregation and heatmap UI, monthly/annual memories story deck, deterministic in-memory demo data, and PNG share/save support through FileProvider and MediaStore/SAF.
- Stage C: added opt-in LRCLIB fetching, filename/Arabic cleaning and scoring, cache/negative-cache behavior, strict-offline settings, attribution, privacy documentation, and only `INTERNET` as the new manifest permission. Compose UI is 1.7.6, so `rememberGraphicsLayer`/`toImageBitmap` is available.
- Added the five requested JVM test classes and retained `LrcLyricsTest`; `18` tests now execute and pass in the combined unit suite.
- Verification: `.\gradlew.bat --no-daemon assembleDebug testDebugUnitTest` completed **BUILD SUCCESSFUL**.
- Merged manifest audit: `android.permission.INTERNET` is declared; `RECORD_AUDIO` and `SYSTEM_ALERT_WINDOW` are absent; `com.pulseplay.fileprovider` is registered.
- APK: `app\build\outputs\apk\debug\app-debug.apk`, 21,451,130 bytes.
- Fixed PlaybackService player thread access by confining the ticker to `Dispatchers.Main.immediate` and dispatching Room writes through a dedicated IO scope; build and tests pass.

## 2026-12-19 - Player crash and UI polish

- Reduced `NowPlayingScreen` and `SettingsScreen` input signatures with immutable state/callback objects; split player, lyrics, and transport composables to address the Compose verifier crash risk.
- Polished settings themes, folder overrides, lyrics fetch controls, bilingual copy, library rows, smart-playlist cards, and stats/memories cards; connected sequential cancellable lyrics fetching and a demo story preview.
- `.\gradlew.bat --no-daemon :app:clean assembleDebug testDebugUnitTest`: **BUILD SUCCESSFUL**.
- Merged manifest permissions match baseline plus `INTERNET`; `RECORD_AUDIO` and `SYSTEM_ALERT_WINDOW` are absent. `ACCESS_NETWORK_STATE` remains dependency-provided by Media3.
- APK: `app\build\outputs\apk\debug\app-debug.apk`, 20,998,486 bytes.

## 2026-12-19 - DAWI rebrand and appearance

- Rebranded the app label, in-app copy, privacy text, and share watermark to DAWI; changed `applicationId` to `com.dawi.player` while preserving `namespace = com.pulseplay` and KAPT.
- Recreated the mint/lavender DAWI emblem from the provided default-mark reference; used the supplied 30-palette grid to create the 30 launcher vectors and palette entries. DAWI Midnight is the default.
- Added 30 launcher aliases and the Appearance icon picker. The exact initially enabled alias class is `com.pulseplay.IconDawi11` (R2C5, DAWI Midnight); the other 29 are disabled. Runtime icon switching uses `BuildConfig.APPLICATION_ID`.
- Added the interactive companion mark, optional first-launch name/theme prompt and localized greetings, developer/privacy details, and local JPEG backdrop picker with bounded resize, blur, and dim controls.
- Kept composables at no more than eight parameters by grouping screen data and callbacks into immutable objects; retained the existing DB schema and permissions.
- Verification: `.\gradlew.bat --no-daemon :app:clean assembleDebug testDebugUnitTest` **BUILD SUCCESSFUL**; all 22 unit tests pass.
- Merged manifest audit: 30 launcher aliases, exactly one enabled; `INTERNET` present; `RECORD_AUDIO` and `SYSTEM_ALERT_WINDOW` absent. `ACCESS_NETWORK_STATE` and the dynamic-receiver protection permission remain dependency-generated.
- APK: `app\build\outputs\apk\debug\app-debug.apk`, **21,090,594 bytes**, package `com.dawi.player`.

## 2026-12-19 - Batch 1 screenshot fixes

- Rebuilt Appearance as one backdrop card, one 30-theme grid, and one app-icon section; refreshed Language & About cards with DAWI branding, developer links, optional support, and lyrics-only LRCLIB attribution.
- Routed Detect Song menu and companion long-press through Google MUSIC_SEARCH with bilingual unsupported-device feedback; centered active lyrics and improved DAWI header spacing.
- Added safely padded adaptive launcher foreground/background layers. The exact enabled alias remains `com.pulseplay.IconDawi11`; 29 aliases are disabled.
- No new dependencies, permissions, or database migrations. `.\gradlew.bat --no-daemon :app:clean assembleDebug testDebugUnitTest`: **BUILD SUCCESSFUL**; 22 tests pass.
- Merged manifest audit: `RECORD_AUDIO` and `SYSTEM_ALERT_WINDOW` absent; FileProvider present; 30 aliases, exactly one enabled.
- APK: `app\build\outputs\apk\debug\app-debug.apk`, **21,148,702 bytes**, package `com.dawi.player`.

## 2026-12-19 - Batch 1 fixes and Batch 2

- Made the DAWI emblem use the active theme palette, reset its tap ripple on disposal, and retained playback-state-driven animation. Recentered lyric scrolling, added RTL/Arabic-aware right-edge karaoke reveal, and added a crossfading live lyric pill.
- Added lyrics edit/reset, plain-text Tap-to-Sync with undo and LRC save, Room plus `filesDir/lyrics/` persistence, artist availability badges, and a 9:16 PNG quote-card share through FileProvider.
- Added Room v3 with the additive `Migration(2, 3)`, track/album overrides and bookmarks; kept playlist entities and lyrics-cache columns intact. Backups include the database, WAL, and SHM files. Exported `app/schemas/3.json` and the standard Room package schema.
- Added offline SmartClassifier coverage for the 114 surahs, Quran/Azan/reciter and podcast signals, category overrides, library category chips, ungrouped Quran playlist suggestions with a Mushaf vector, Quran bookmark/A-B loop handling, podcast seek/resume, and playlist track-title previews.
- Reworked playlist reorder to drag from the handle, animate keyed rows, and persist the final order once per drag completion/cancellation.
- Added `SmartClassifierTest`, `RtlKaraokeTest`, and `LrcTimestampFormatTest`; **32 JVM tests pass**.
- `.\gradlew.bat --no-daemon assembleDebug testDebugUnitTest`: **BUILD SUCCESSFUL**.
- No manifest permission changes or dependency additions. The merged manifest retains the existing permission set, including dependency-provided `ACCESS_NETWORK_STATE` and dynamic-receiver protection.
- APK: `app\build\outputs\apk\debug\app-debug.apk`, **22,007,404 bytes**, package `com.dawi.player`.

## 2026-12-19 - Batch 3/4 unified pass (partial)

- Fixed the Quran playlist prompt placement and added its Mushaf suggestion card/manual create action; added the visible A-B active badge, LTR timestamps, and Clear action. System-bar icon contrast now follows the active theme, including Cover Glow.
- Isolated the 300 ms playback position state from app-root recomposition. Artwork decoding is capped at 512 px and held in a bounded in-memory cache.
- Added multi-select Play next/Share/Hide/Delete actions, hidden-track restore controls, API 30+ MediaStore trash requests, and AudioFx EQ presets for Quran/Clarity and Podcast with boost capped at 300% and a warning above 180%.
- Added the requested ZXing dependencies and WRITE_SETTINGS/CAMERA declarations. DAWI Beam now has an ephemeral token/code server, QR sender, runtime-permission QR/manual receiver, protocol manifest parsing, smart local-track linking, pending MediaStore downloads, and protocol unit tests.
- Verification: `.\gradlew.bat --no-daemon assembleDebug testDebugUnitTest` **BUILD SUCCESSFUL**; 36 tests pass. No `RECORD_AUDIO`, `SYSTEM_ALERT_WINDOW`, `ACCESS_WIFI_STATE`, or `ACCESS_FINE_LOCATION` in the merged manifest. Dependency-generated `ACCESS_NETWORK_STATE` and the AndroidX dynamic-receiver signature permission remain.
- APK: `app\build\outputs\apk\debug\app-debug.apk`, **24,215,726 bytes**.
- Remaining scope from the request: the rich per-track action sheet, tag/custom-cover editor and cover restoration, ringtone flow, AMOLED bedside mode, linked speed/pitch studio, Recently deleted browser row, inactivity reminders, and full Beam playlist-cover restoration are not implemented in this pass.

## 2026-12-19 - Batch 3/4 completion

- Added the single-track action bottom sheet, editable tags and track/album custom covers with restore, ringtone permission flow, linked speed/pitch controls, bedside AMOLED mode, Recently deleted guidance, and non-persisted inactivity reminders.
- Restored playlist-cover transfer through DAWI Beam; received covers are bounded, saved under `filesDir/custom_covers/`, and linked through existing album overrides. Track deduplication and pending-download cleanup remain intact; no schema migration or new dependency was added in this completion pass.
- `.\gradlew.bat --no-daemon assembleDebug testDebugUnitTest`: **BUILD SUCCESSFUL**; all 36 unit tests pass.
- Merged permissions retain the app baseline plus `INTERNET`, `WRITE_SETTINGS`, and `CAMERA`; dependency-generated `ACCESS_NETWORK_STATE` and AndroidX dynamic-receiver signature protection remain. `RECORD_AUDIO`, `SYSTEM_ALERT_WINDOW`, `ACCESS_WIFI_STATE`, and `ACCESS_FINE_LOCATION` are absent.
- APK: `app\build\outputs\apk\debug\app-debug.apk`, **24,215,785 bytes**, package `com.dawi.player`.

## 2026-12-19 - QA fixes

- Moved DAWI Beam dialogs out of the Quran suggestion dialog, rendered the sender QR on a white quiet-zone surface with nearest-neighbor scaling, kept scanning QR-only, and exposed manual IP:Port/address plus six-digit code entry with endpoint validation.
- Back now unwinds player/lyrics, settings, memories, playlist detail, search, library collections, and tabs before exit; Songs remains the startup tab. Opening the mini-player preserves playback, and selecting the already-current track no longer resets its position.
- Live Lyric Pill and full lyrics view now share one active-line/progress selection and RTL reveal calculation. Added unit coverage for progress and unsynced lyrics.
- Fixed valid backdrop selection failing during the bounds-only decode; backdrop persistence now uses `AtomicFile` so failures preserve the previous image and surface an error.
- Slightly reduced/shifted the inner launcher emblem strokes and dot for clearer separation; greeting phrases now vary bilingually by time of day.
- Verified inactivity reminders use non-persisted `JobScheduler` jobs and check `POST_NOTIFICATIONS` plus system notification availability before posting. Podcast classification uses SmartClassifier metadata keywords and a 15-minute duration threshold, not hardcoded creators; podcast playback already has 15-second rewind and 30-second forward actions.
- Verification: `.\gradlew.bat --no-daemon :app:clean assembleDebug testDebugUnitTest` **BUILD SUCCESSFUL**; 39 tests pass. Merged manifest retains the existing permission baseline plus `INTERNET`, `WRITE_SETTINGS`, `CAMERA`, and `POST_NOTIFICATIONS`; dependency-generated `ACCESS_NETWORK_STATE` and `com.dawi.player.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` remain. `RECORD_AUDIO`, `SYSTEM_ALERT_WINDOW`, `ACCESS_WIFI_STATE`, and `ACCESS_FINE_LOCATION` are absent.
- APK: `app\build\outputs\apk\debug\app-debug.apk`, **21,783,394 bytes**, package `com.dawi.player`.


## 2026-12-19 - Final DAWI closure pass

- Separated `NowPlayingScreen` track overflow (`...`) from `Sound studio`: `...` now opens the unified `TrackActionSheet` (`ModalBottomSheet`) with header artwork, edit action, `Add to playlist`, `Play next`, `Share audio`, `Edit tags & cover`, `Speed & Pitch`, `Make as ringtone`, `Sleep timer`, `Power saving mode`, `Hide`, `Go to Artist`, `Go to Album`, `Reclassify`, and `Delete` (API 30+ `MediaStore.createTrashRequest` with fallback); `Sound studio` opens `AudioFxSheet` (EQ + Loudness/300% boost) directly.
- Exposed shared `SpeedPitchSheet` (`0.25x`–`3.0x` speed, `-12`..`+12 st` pitch, accurate `12 * log2(speed)` `Link Pitch to Speed` toggle, presets up to `3.0x`, and `Reset`) from both `NowPlayingScreen` and `TrackActionSheet`; removed the `2.0x` cap in `NowPlayingScreen` and `VideoPlayerScreen`; resolved active playback entry reactively from Room overrides so tag/cover edits and restores update immediately.
- Enhanced `Edit tags & cover` with live cover preview, `filesDir/custom_covers/` storage, track -> album -> embedded -> fallback priority resolution, and `Restore original` cleanup (removing replaced track custom cover files).
- Carry-over QA polish: replaced the clipped multi-select inline button bar with a non-clipped `SelectionActionsSheet`, fixed `confirmDeleteSelection` being nested inside `infoEntry`, added `BackHandler(enabled = selectedIds.isNotEmpty())` to clear selection before exiting, added `res/xml/network_security_config.xml` for DAWI Beam LAN cleartext HTTP, separated the QR scan flow from the 6-digit code join flow (and added QR/Code tabs on sender), unified balanced `108x108` DAWI emblem geometry across `DawiLogo.kt` and all 61 icon vectors, and anchored upward lyrics scrolling at the vertical center (`+itemHeight / 2`).
- Verification: `.\gradlew.bat --no-daemon :app:assembleDebug testDebugUnitTest` **BUILD SUCCESSFUL**; 39 tests pass (0 failures, 0 errors).
- Merged debug manifest audit: `RECORD_AUDIO` and `SYSTEM_ALERT_WINDOW` are absent; `networkSecurityConfig="@xml/network_security_config"` is present. No new dependencies or permissions added; KAPT retained and all top-level `@Composable` functions stay at <= 8 parameters.
- APK: `app\build\outputs\apk\debug\app-debug.apk`, **22,661,431 bytes**, package `com.dawi.player`.

## 2026-12-19 - DAWI Beam LAN binding, discovery, and portrait QR

- Added `DawiBeamNetwork` to bind `DawiBeamClient` HTTP requests and discovery sockets to the active Wi-Fi/Ethernet `Network` (falling back to non-cellular LAN/hotspot interfaces) and keep `DawiBeamServer` off cellular interfaces (`rmnet*`, `ccmni*`, etc.). Surface clear bilingual errors when devices are not on the same LAN or a 6-digit code is rejected; also fixed QR `?token=` query-key preservation in `DawiBeamClient`.
- Added offline LAN sender discovery (`DawiBeamDiscovery` using `NsdManager` `_dawibeam._tcp.` plus UDP broadcast fallback on port `45821`, announced by `DawiBeamServer`). Replaced manual IP/URL input in `Join with 6-digit code` with a discovered-sender list by device name, 6-digit code prompt on selection, matched vs missing tracks preview summary (`previewPlaylist`/`transferPreview`) before transfer, and live transfer progress.
- Showed sender device name on the `6-digit code` tab; locked `com.journeyapps.barcodescanner.CaptureActivity` to `portrait` (`tools:replace="android:screenOrientation"`) with `setOrientationLocked(true)` and `setBarcodeImageEnabled(false)`.
- Added discovery packet and LAN/hotspot interface selection tests in `DawiBeamProtocolTest`. No new dependencies or permissions added; KAPT retained.
- Verification: `.\gradlew.bat --no-daemon :app:assembleDebug testDebugUnitTest` **BUILD SUCCESSFUL**; 41 tests pass (0 failures, 0 errors).
- APK: `app\build\outputs\apk\debug\app-debug.apk`, **23,549,911 bytes** (22.46 MB), package `com.dawi.player`.

## 2026-12-19 - DAWI Beam receiver progress and cancellation

- Added `BeamTransferProgress` and `DawiBeamClient.transferProgress` (`StateFlow`) exposing `currentIndex`, `totalTracks`, `currentFileName`, `fraction`, `bytesTransferred`, and optional `totalBytes`, updated during chunked streaming (~64 KB steps) via `computeTransferProgress` and `copyStreamWithCancellation`.
- Added cooperative cancellation (`DawiBeamClient.cancelTransfer()`, `isCancelled` flag, and coroutine `Job` checks): stops remaining downloads immediately, disconnects the active HTTP connection off the main thread, deletes any pending/incomplete MediaStore entry for the interrupted track, and preserves already-completed tracks and recreated playlist items (`cancelled = true` on `BeamImportResult`, plus `onPartialResult` fallback when cancelled by `Job`).
- Updated `PlaylistScreen.kt` receive dialogs (QR receive and 6-digit code join) to share `BeamTransferProgressDialog` with `LinearProgressIndicator`, bilingual EN/AR track counter and current file name subtitle, optional byte readout, and a `Cancel` button; added bilingual strings in `Strings.kt`.
- Added unit tests for `computeTransferProgress` and `copyStreamWithCancellation` in `DawiBeamProtocolTest`. No new dependencies, permissions, or KSP changes.
- Verification: `.\gradlew.bat --no-daemon :app:assembleDebug testDebugUnitTest` **BUILD SUCCESSFUL**; 43 tests pass (0 failures, 0 errors).
- APK: `app\build\outputs\apk\debug\app-debug.apk`, **23,559,606 bytes** (22.47 MB).

## DAWI theme, widgets, profile, links, and celebration polish

- Added five theme-aware resizable home widgets (Hero, Medium, Compact Dark/Light/Accent), persisted palette/playback state, bounded album art, progress tinting, and Media3 controls; registered widget receivers and DAWI deep links.
- Added explicit Dark/Light/Follow System selection, palette contrast handling, typography polish, editable local profile name/avatar and Male/Female selection, plus an expandable actionable home banner.
- Added safe playlist/track/Surah deep-link parsing and playback routing. Renamed support to "Buy Me a Coffee"; added clearly labeled local mock-rank promotion and a touch-rotatable chess celebration.
- Modified: `AGENT_LOGS.md`, `app/src/main/AndroidManifest.xml`, `app/src/main/java/com/pulseplay/MainActivity.kt`, `app/src/main/java/com/pulseplay/playback/PlaybackService.kt`, `app/src/main/java/com/pulseplay/ui/AudioFxSheet.kt`, `app/src/main/java/com/pulseplay/ui/LibraryScreen.kt`, `app/src/main/java/com/pulseplay/ui/NowPlayingScreen.kt`, `app/src/main/java/com/pulseplay/ui/PulsePlayApp.kt`, `app/src/main/java/com/pulseplay/ui/SettingsScreen.kt`, `app/src/main/java/com/pulseplay/ui/Strings.kt`, `app/src/main/java/com/pulseplay/ui/theme/PulsePlayTheme.kt`, `app/src/main/res/values/strings.xml`, `app/src/main/res/values-ar/strings.xml`, `app/src/test/java/com/pulseplay/PulseThemeTest.kt`.
- Added: `app/src/main/java/com/pulseplay/DeepLinkRequest.kt`, `app/src/main/java/com/pulseplay/ui/ChessCelebrationScreen.kt`, `app/src/main/java/com/pulseplay/widget/DawiWidgetProvider.kt`, `app/src/main/java/com/pulseplay/widget/WidgetStateStore.kt`, `app/src/main/res/drawable/widget_background_accent.xml`, `app/src/main/res/drawable/widget_background_dark.xml`, `app/src/main/res/drawable/widget_background_glassy.xml`, `app/src/main/res/drawable/widget_background_light.xml`, `app/src/main/res/drawable/widget_control.xml`, `app/src/main/res/layout/widget_compact_accent.xml`, `app/src/main/res/layout/widget_compact_dark.xml`, `app/src/main/res/layout/widget_compact_light.xml`, `app/src/main/res/layout/widget_hero.xml`, `app/src/main/res/layout/widget_medium.xml`, `app/src/main/res/values/widget_styles.xml`, `app/src/main/res/xml/compact_accent_widget_info.xml`, `app/src/main/res/xml/compact_dark_widget_info.xml`, `app/src/main/res/xml/compact_light_widget_info.xml`, `app/src/main/res/xml/hero_widget_info.xml`, `app/src/main/res/xml/medium_widget_info.xml`, `app/src/test/java/com/pulseplay/DeepLinkRequestTest.kt`.
- Verification: `.\gradlew.bat --no-daemon :app:assembleDebug testDebugUnitTest` **BUILD SUCCESSFUL**; 47 tests pass (0 failures, 0 errors). All top-level `@Composable` functions are at or below 8 parameters. Merged debug manifest has no `RECORD_AUDIO` or `SYSTEM_ALERT_WINDOW`; no Gradle dependencies or permissions were added; KAPT remains in use.
- APK: `app\build\outputs\apk\debug\app-debug.apk`, **23,613,901 bytes** (22.52 MiB), package `com.dawi.player`.

## 2026-12-20 - Final UI, widget, and celebration polish

- Persisted home-banner dismissal; enabled A-B loop for every audio category; added persisted visualizer selection/previews and category visibility controls; synchronized visualizer pacing with playback speed.
- Improved light-mode contrast and glass-card hierarchy on Library, Now Playing, and Settings surfaces; updated widget gradient/frame previews while retaining existing RemoteViews playback/open actions.
- Rebuilt the chess celebration graphic as a dependency-free shaded projected mesh, corrected rank order with legacy-index migration, removed the King cross, and added rank inspection/drag rotation.
- Added an on-demand GitHub Releases check with Strict Offline gating and safe generic handling for unavailable/private releases. `Strings.kt`, Gradle dependencies, permissions, and KAPT setup were unchanged.
- Verification: `.\gradlew.bat --no-daemon :app:assembleDebug testDebugUnitTest` **BUILD SUCCESSFUL**; **47 passed, 0 failed, 0 errors, 0 skipped**. Audited 61 Compose declarations (maximum 8 parameters); merged manifest has neither `RECORD_AUDIO` nor `SYSTEM_ALERT_WINDOW`.
- APK: `app\build\outputs\apk\debug\app-debug.apk`, **24,598,212 bytes** (23.46 MiB), package `com.dawi.player`.

## 2026-12-21 - Batch 1 playback, playlist, and widget fixes

- Pruned playlist entries whose MediaStore ID/URI is deleted, trashed, or inaccessible on startup/rescan; successful delete/trash results now clean all playlists, track stats/favorites/recents, and the active queue.
- Scoped resume positions to cold-start restoration of the exact last track session. Normal selection starts at 0 ms; persisted queue/session state is capped at 200 items and includes position, repeat, and shuffle. Added mini-player fallback loading and Media3 playback resumption.
- Polished Media3 session activity, monochrome notification icon, embedded artwork, and Previous/Play-Pause/Next plus Favorite/Shuffle controls.
- Reworked widget controls and artwork rendering; added explicit unique PendingIntents using `FLAG_UPDATE_CURRENT | FLAG_IMMUTABLE`, Android 12+ preview layouts, and illustrated fallback previews.
- Verification: `.\gradlew.bat --no-daemon :app:assembleDebug testDebugUnitTest` **BUILD SUCCESSFUL**; **50 passed, 0 failed, 0 errors, 0 skipped**. Merged debug manifest has neither `RECORD_AUDIO` nor `SYSTEM_ALERT_WINDOW`; widget PendingIntents use explicit components and the required flags. KAPT retained; no dependency or permission changes.

## 2026-12-21 - Player thread-access crash fix

- Root cause: `updateWidgetState()` read `shuffleModeEnabled` and `repeatMode` from ExoPlayer inside `Dispatchers.IO`; the favorite custom-command coroutine also read the current item and duration from `session.player` on IO.
- Captured widget player state as an immutable snapshot on `Dispatchers.Main.immediate`, then dispatched only that snapshot to IO for widget artwork/preferences work. Canceled superseded widget updates and serialized any in-flight writes. Moved MediaSession/Player reads and widget-originated custom-command dispatch to Main; annotated session persistence as Main-thread-only.
- Added `WidgetPlaybackSnapshotTest`, verifying snapshot capture and IO update execute on separate dispatchers and IO receives the immutable captured values. Audited widget/notification intents: explicit class-based targets, no `com.pulseplay` app-package targets; merged manifest still has no `RECORD_AUDIO` or `SYSTEM_ALERT_WINDOW`.
- Verification: `.\gradlew.bat --no-daemon :app:assembleDebug testDebugUnitTest` **BUILD SUCCESSFUL**; **51 passed, 0 failed, 0 errors, 0 skipped**. KAPT retained; no permission or dependency changes.

## 2026-12-22 - Widget crash fix and clean template rebuild

- Root cause: widget `onReceive()` called `MediaController.Builder(...).buildAsync()`. Media3 then attempted `bindService()` using the restricted BroadcastReceiver context, producing `ReceiverCallNotAllowedException` on button taps.
- Removed MediaController binding from widget providers. Widget controls now use explicit, package-scoped broadcast PendingIntents with unique `(widgetId, action)` request codes and `FLAG_UPDATE_CURRENT | FLAG_IMMUTABLE`; providers debounce each action for 200 ms, and PlaybackService serializes and executes the command on Main. Cold Play restores the saved queue/session; blocked FGS starts fall back to a `Theme.NoDisplay` trampoline.
- Replaced the five legacy provider/layout variants with exactly three templates: 4x1 Compact Bar, 4x2 Now Playing Card, and 2x2 Mini Square. Each gets one rounded Canvas bitmap rendered on IO (max 253,440 bytes), with an art thumbnail/backdrop, contrast treatment, border, ambient fallback, and card progress baked in; crisp labels and vector controls remain RemoteViews overlays. Serialized, generation-checked rendering drops stale updates.
- Generated picker previews: `widget_preview_bar.png`, `widget_preview_card.png`, and `widget_preview_square.png` in `app/src/main/res/drawable-nodpi/`; removed `previewLayout` from all three widget info XMLs and set their grid sizing and clean initial layouts.
- Added five focused widget tests for per-action debounce, command single-flight, bitmap budget, explicit package/service routing, and empty/restored display text. Verification: `.\gradlew.bat --no-daemon :app:assembleDebug testDebugUnitTest` **BUILD SUCCESSFUL**; **56 passed, 0 failed, 0 errors, 0 skipped**. Grep found no `MediaController.Builder` or `bindService()` in widget/provider code; merged manifest has 3 widget providers and neither `RECORD_AUDIO` nor `SYSTEM_ALERT_WINDOW`. KAPT retained; no KSP, Glance, dependency, permission, push, tag, or release changes.
- APK: `app/build/outputs/apk/debug/app-debug.apk`, **28,756,626 bytes**. This is **+4,158,414 bytes** versus the latest APK size previously recorded in this log (**24,598,212 bytes**); the delta also includes pre-existing in-progress workspace changes/assets and is not attributable to widgets alone.

## 2026-12-22 - Widget layout alignment and backdrop-only render pass

- Rebuilt the three widget layouts around real sibling XML geometry: a separate 46dp compact-bar cover, a 54dp card cover, vertical text weights, real card ProgressBar, equal-weight transport slots, and LTR transport rows. The play/pause buttons now use `widget_play_circle` directly as their 40dp/48dp backgrounds with crisp dark vector icons and exact matching hitboxes.
- Reworked `WidgetBitmapRenderer` into a pure rounded backdrop renderer driven by `AppWidgetManager` size options. Album artwork is downscaled and multi-pass blurred, blended under a balanced dark/light scrim, and capped to a 400x400 RGB_565 payload; compact rounded thumbnails remain separate XML sibling bitmaps at 128x128 ARGB_8888. No cover art, progress bar, play circle, logo, or control icon is baked into the backdrop.
- Updated `widget_bar.xml`, `widget_card.xml`, `widget_square.xml`, `widget_play_circle.xml`, `widget_fallback_cover.xml`, `widget_progress.xml`, the play/pause vector assets, and `tools/generate_widget_previews.py`. The three preview PNGs were regenerated and all widget info XMLs retain `previewImage` with no `previewLayout`.
- Added widget unit coverage for option-reactive backdrop dimensions and payload budget, blur dimension null/small safety, and compact thumbnail byte limits.
- Verification: `.\gradlew.bat --no-daemon :app:assembleDebug testDebugUnitTest` **BUILD SUCCESSFUL**; **59 tests passed, 0 failed, 0 errors, 0 skipped**. Merged manifest audit found neither `RECORD_AUDIO` nor `SYSTEM_ALERT_WINDOW`; widget receiver source contains no `MediaController` or `bindService` calls. KAPT remains enabled; no KSP or dependency changes were made. No git push, tag, or GitHub Release was performed.

## 2026-12-22 - Batch-wide widget, theme, localization, and audit pass

- Widget root fixes: replaced the prohibited square `<View>` spacer with a core `FrameLayout`, added opaque dark/light `widget_backdrop_fallback` drawables to every backdrop, removed artist alpha dimming, added explicit title/artist colors and BiDi isolation, and moved core RemoteViews text/buttons ahead of optional artwork/backdrop rendering. Backdrop pixels use `ARGB_8888`, thumbnails remain `ARGB_8888`, and the payload budget is enforced below 350 KB. Each widget ID is isolated and logged; PendingIntents remain immutable, broadcast, package-routed via `context.packageName`, 200 ms debounced, and trampoline-fallback safe.
- Playback metadata: widget state now updates on metadata and timeline callbacks as well as transition/play/pause/shuffle/repeat callbacks and keeps paused media items live. Filename, `<unknown>` artist, and Quran/audio fallbacks are cleaned in the persisted state path.
- Curated 10-theme and 10-icon migration: reduced `PulseTheme.selectable` to exactly ten entries (DAWI Midnight/Pure AMOLED plus seven dark/light/editorial variants) and reduced launcher aliases/resources to ten. Saved removed theme names fall back to DAWI Midnight. Onboarding now includes optional Male/Female profile chips and the complete theme swatches.
- Localization/native language: added `android:localeConfig`, changed `MainActivity` to `AppCompatActivity`, and added a 12-language native-name selector backed by `AppCompatDelegate.setApplicationLocales` plus persisted `app_locale`; resources cover `en`, `ar`, `es`, `fr`, `de`, `pt-rBR`, `tr`, `ru`, `zh-rCN`, `ja`, `ko`, and `hi`. Added 12 `.glb` assets to the existing models directory and exact rank/light/dark asset mapping. SceneView 2.3.4 was compatibility-checked but rejected instead of breaking kapt: its Kotlin 2.2 metadata conflicts with this project's Kotlin 2.0 + Room kapt processor, so no SceneView/Filament dependency is retained. The existing procedural fallback remains guarded and the asset mapping suite verifies all real GLB files.
- Tests: added widget XML, preview, fallback, locale parity, manifest, alias, and GLB asset resource coverage.
- Verification: `.\gradlew.bat --no-daemon :app:assembleDebug testDebugUnitTest` **BUILD SUCCESSFUL**; **65 passed, 0 failed, 0 errors, 0 skipped**.
- APK: `app/build/outputs/apk/debug/app-debug.apk`, **29,696,095 bytes**.
- Final audit: package `com.dawi.player`, compile SDK 35, KAPT retained, no KSP/Glance/Billing/SceneView/Filament dependency retained, no `RECORD_AUDIO` or `SYSTEM_ALERT_WINDOW`, three exported widget providers with `APPWIDGET_UPDATE`, `android:localeConfig` present. No MediaController.Builder/bindService calls exist in widget/provider source. No git push, tag, or GitHub Release was performed.

## 2026-12-22 - Filament and widget device-fix pass

- Filament: added a synchronized, idempotent `Utils.init()` call before `Engine.create()`, explicit JNI/asset/render diagnostics under `DAWI_3D`, touch orbit routing, lifecycle pause/resume frame scheduling, and viewer/UiHelper/Engine disposal. Dark themes choose the Sand/Gold `_light.glb`; light themes choose Basalt/Gold `_dark.glb`; manual override remains available. Rank chips now include scroll end padding, and the chess completion copy is neutral local-milestone wording.
- Widgets: restricted app-opening PendingIntents to each template's `widget_info` area, preserving the existing widget geometry and button bounds. All six commands keep distinct actions and per-widget/per-action request codes; the receiver logs actions and the service restores a saved queue before handling any cold widget command. Previous restarts at 3 seconds, next wraps cleanly to queue start, repeat cycles OFF -> ALL -> ONE, and service logs execution under `DAWI_WIDGET`.
- Widget theme/art: active palette and light/dark state continue flowing through `WidgetStateStore.updateFromApp()` and refresh all three providers. Artwork now checks user cover paths, embedded MediaItem artwork bytes, MediaStore album/track thumbnails, then `MediaMetadataRetriever`; existing ambient fallback and bitmap payload cap remain. The build remains KAPT-only with Filament `1.72.1` pinned for `filament-android`, `gltfio-android`, and `filament-utils-android`; no `filamat-android`.
- Localization status audit (this pass): resource migration was not completed; each resource file still contains only the original 14 `<string>` keys. Exact key counts:

  | Resource directory | `<string>` keys |
  | --- | ---: |
  | `values` | 14 |
  | `values-ar` | 14 |
  | `values-es` | 14 |
  | `values-fr` | 14 |
  | `values-de` | 14 |
  | `values-pt-rBR` | 14 |
  | `values-tr` | 14 |
  | `values-ru` | 14 |
  | `values-zh-rCN` | 14 |
  | `values-ja` | 14 |
  | `values-ko` | 14 |
  | `values-hi` | 14 |

  `Strings.kt` still contains the legacy English/Arabic UI copy, so non-Arabic UI translation and parity requirements remain outstanding.
- Verification: `.\gradlew.bat --no-daemon :app:assembleDebug testDebugUnitTest` **BUILD SUCCESSFUL**; **71 passed, 0 failed, 0 errors, 0 skipped**. `zipalign -c -P 16 -v 4` passed, and ELF `PT_LOAD` checks found `p_align=0x4000` for Filament JNI libraries across all four packaged ABIs. Debug APK: **57,984,575 bytes**; the APK includes multiple ABIs, so use ABI splits or an Android App Bundle for Play distribution.
- No git push, tag, or GitHub Release was performed.

## 2026-12-22 - Remaining Qoder fixes

- Fixed the missing `PulseTheme` import and corrected the `NowPlayingScreen` composable brace structure so its private helpers are top-level functions.
- Implemented `DeepLinkTarget.Search` dispatch through `MediaSearchMatcher` for local songs, Quran surahs, artists, playlists, favorites, play-all, and shuffle queries. Playlist/category data is awaited before consuming a request; selected queues start at 0 ms. `MEDIA_PLAY_FROM_SEARCH` remains routed by the existing `MainActivity` manifest filter and `DeepLinkRequest.from`; no duplicate `PlaybackService` wiring was needed.
- Added the 18 missing English string keys in all 11 non-English locales. XML parity check: all **643** English `<string>` keys are present exactly once in each locale.
- Verification: `.\gradlew.bat --no-daemon :app:assembleDebug testDebugUnitTest` **BUILD SUCCESSFUL**; **85 passed, 0 failed, 0 errors, 0 skipped**.
- Constraint audit: KAPT remains enabled; Filament `1.72.1` remains pinned for `filament-android`, `gltfio-android`, and `filament-utils-android` with no `filamat-android`; merged manifest has neither `RECORD_AUDIO` nor `SYSTEM_ALERT_WINDOW`. No push, tag, or GitHub Release was performed.

## 2026-12-28 — DAWI icon, playback, namespace, and release setup

- Fixed theme/icon mismatch using an explicit ten-theme-to-artwork mapping. The default DAWI theme now points to the exact DAWI Midnight icon artwork while aliases remain exactly ten.
- Persisted speed, pitch, and pitch-link preference; playback tuning now applies while adjusting controls and is restored when a MediaController reconnects or a queue is set. Added unit coverage for tuning bounds.
- Added a confirmed playlist-track “Delete from device” option that calls the existing LibraryScreen MediaStore trash/delete and cleanup path. Added a real translation in each of the 12 locale resource sets.
- Added permission-free foreground hardware volume handling: volume-up at system maximum advances DAWI boost in 10% steps, volume-down steps back to 100% before system volume, state persists from 100–300%, and PlaybackService attaches a LoudnessEnhancer to its active audio session. The slider/reset pill auto-hides after three seconds.
- Fixed video previous/next controls to select adjacent entries in the video list rather than seek by ten seconds. Added bounded seek and neighbor-selection rules/tests.
- Refactored app/test package paths and declarations to `com.dawi.player`; renamed `PulsePlayApp`, `PulsePlayTheme`, and `PulsePlayDatabase` to `DawiApp`, `DawiTheme`, and `DawiDatabase`. `applicationId` remains `com.dawi.player`; the Room database filename `pulseplay.db` and preferences file `pulseplay_settings` are intentionally retained as existing on-device storage identifiers to avoid losing user data.
- Release setup: `versionCode=3`, `versionName=1.2.0`, R8/resource shrinking, arm64-v8a plus universal ABI outputs, and environment/local.properties signing inputs. Local keystore extensions are gitignored. No signing credentials were present in this workspace, so Gradle warned and emitted unsigned APKs; these are not installable release packages until credentials are configured.
- Verification: `.\gradlew.bat --no-daemon :app:testDebugUnitTest` **BUILD SUCCESSFUL; 91 passed, 0 failed, 0 errors, 0 skipped**. `.\gradlew.bat --no-daemon :app:assembleRelease` **BUILD SUCCESSFUL**. Merged release manifests contain no RECORD_AUDIO, SYSTEM_ALERT_WINDOW, AccessibilityService, or Billing permission references. No `com.pulseplay` references remain in `app/src`.
- Size comparison (unminified debug vs R8/resource-shrunk release, same ABI choice): arm64 debug **35,680,970 bytes** -> release **17,120,824 bytes** (52.0% smaller); universal debug **55,510,840 bytes** -> release **36,950,694 bytes** (33.4% smaller). Release outputs: `app/build/outputs/apk/release/app-arm64-v8a-release-unsigned.apk` and `app/build/outputs/apk/release/app-universal-release-unsigned.apk`.
- Native alignment: all packaged Filament and AndroidX `.so` files have ELF `PT_LOAD` alignment `0x4000`; `zipalign -c -P 16 4` passed for both release APKs.
- Signing/install steps: set `DAWI_RELEASE_STORE_FILE`, `DAWI_RELEASE_STORE_PASSWORD`, `DAWI_RELEASE_KEY_ALIAS`, and `DAWI_RELEASE_KEY_PASSWORD` in the environment or ignored `local.properties`, then rerun `.\gradlew.bat --no-daemon :app:assembleRelease`. Verify the signed APK with `apksigner verify --verbose`; install the arm64 output with `adb install -r <signed-arm64-apk>`. Do not distribute the current `-unsigned.apk` files.
- Remaining requested work not completed in this pass: versioned JSON SAF backup/restore and its Settings/Onboarding UI; persistence/service ownership for the rest of AudioFX preset, band, bass, reverb, and virtualizer state; the broader PotPlayer-style video-player redesign and remaining gestures/power features; a complete performance audit and the requested additional backup/parser/localization tests. No release-signing credentials or real-device validation were available. No push, tag, or GitHub Release was performed.

## 2026-12-28 — AudioFX, backup, video, and performance completion

- Moved the complete AudioFX model (enabled state, preset, EQ levels, bass, reverb, virtualizer, and boost) into persisted app playback settings. `PlaybackService` owns effects attached to the active ExoPlayer audio session; unsupported OEM/device effects are guarded.
- Added versioned JSON backup/restore through SAF, covering playlists and URI/display-name mappings, favorites, listening history/statistics, profile, display preferences, and playback/AudioFX state. Settings provides counts and result feedback; onboarding offers restore. Restore merges with existing records.
- Expanded the video player with configurable 5/10/15-second double-tap seeking and ripple feedback, drag seek preview, brightness/volume gestures, temporary 2x hold, zoom/aspect/orientation controls, subtitle styling and offset, audio/subtitle selection, queue, resume position, A-B repeat, sleep timer, screenshots, background audio handoff, PiP, and shared AudioFX controls. Device-level playback/service validation remains outstanding.
- Reduced startup database work, moved statistics reads off the main thread, isolated playback progress updates, and added stable lazy-list keys. Added focused AudioFX, backup JSON, subtitle parser/sync, and video gesture tests.
- Verification: `.\gradlew.bat --no-daemon :app:testDebugUnitTest` **BUILD SUCCESSFUL; 100 passed, 0 failed, 0 errors, 0 skipped**. `.\gradlew.bat --no-daemon :app:assembleRelease` **BUILD SUCCESSFUL**.
- Release APKs are signed (one signer; APK Signature Scheme v2 verified) and `zipalign -c -P 16 4` passed for both:
  - `D:\Ahmed\medoplayer project\app\build\outputs\apk\release\app-arm64-v8a-release.apk` — **17,190,896 bytes (16.39 MB)**.
  - `D:\Ahmed\medoplayer project\app\build\outputs\apk\release\app-universal-release.apk` — **37,020,766 bytes (35.31 MB)**.
- ELF verification found `PT_LOAD` alignment `0x4000` for all 4 native libraries in the arm64 APK and all 16 native libraries across the four ABIs in the universal APK. The merged APK permission lists contain none of `RECORD_AUDIO` or `SYSTEM_ALERT_WINDOW`; no AccessibilityService or Billing permission/service entries were found.
- Locale verification: all 12 `strings.xml` files contain the same 682 resource keys with matching format placeholders. KAPT remains in use; Filament artifacts remain pinned to 1.72.1. No push, tag, or GitHub Release was performed.

## 2026-12-28 — Playback, playlist, route, and visualizer fixes

- Corrected Settings appearance previews to resolve each theme through the same theme-to-launcher-alias and alias-to-drawable mapping used by the launcher. Removed the main Songs category chip row.
- Kept pitch and speed in the persisted playback tuning store and applied `PlaybackParameters` when tuning changes, the service reconnects, and the active queue changes. AudioFX state continues to hydrate from persisted state.
- Added held volume-key repeat at 110 ms intervals. External-volume reset now compares the current system volume with the last persisted observed level, so resuming at an already-low volume does not reset boost unless the user lowered it outside the app.
- Fixed video controls to reveal on a single tap after auto-hide without consuming double-tap seeking or long-press gestures. Video pauses on `ON_PAUSE`/leave by default; background service handoff remains opt-in.
- Made playlist card counts observe track-list flows. Added category, built-in cover, and photo choices to both playlist creation paths; podcast/lecture categories retain skip/speed conveniences. The playlist editor supports rename, category, and cover changes.
- Added a permission-free audio-device callback overlay for wired/Bluetooth connect and disconnect events, plus a PCM pass-through energy processor feeding smoothed bass/mid/overall levels to the visualizer.
- Verification: `.\gradlew.bat --no-daemon :app:testDebugUnitTest` **BUILD SUCCESSFUL; 107 passed, 0 failed, 0 errors, 0 skipped**. `.\gradlew.bat --no-daemon :app:assembleRelease` **BUILD SUCCESSFUL**.
- Release APKs have one signer and pass `apksigner verify --verbose` using APK Signature Scheme v2; `zipalign -c -P 16 4` passed for both:
  - `D:\Ahmed\medoplayer project\app\build\outputs\apk\release\app-arm64-v8a-release.apk` — **17,235,712 bytes (16.44 MiB)**.
  - `D:\Ahmed\medoplayer project\app\build\outputs\apk\release\app-universal-release.apk` — **37,065,582 bytes (35.35 MiB)**.
- ELF `PT_LOAD` alignment is at least `0x4000` for all 4 shared objects in the arm64 APK and all 16 shared objects in the universal APK. Merged release manifests contain no `RECORD_AUDIO`, `SYSTEM_ALERT_WINDOW`, AccessibilityService, or Billing permission/service entries.
- Locale verification: all 12 resource sets contain 686 keys with 0 missing keys and 0 format-placeholder mismatches. KAPT remains in use; Filament remains pinned to `1.72.1` across its three artifacts. No push, tag, or GitHub Release was performed.

## 2026-12-28 — PlaybackService constructor crash fix

- Fixed the constructor-time Context access in `app/src/main/java/com/dawi/player/playback/PlaybackService.kt`: the `musicVolumeObserver` initializer changed from `private val musicVolumeObserver = object : ContentObserver(Handler(mainLooper)) {` (line 79 before the fix) to `private val musicVolumeObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {` (line 80 now). It obtains the main looper statically, before Android attaches the service Context.
- Audited Android component subclasses in `com.dawi.player`: `MainActivity` already uses `Looper.getMainLooper()`; the widget trampoline Activity, widget BroadcastReceiver, and inactivity JobService do not access Context in field initializers.
- Verification: `.\gradlew.bat --no-daemon :app:testDebugUnitTest` **BUILD SUCCESSFUL; 107 tests, 0 failures, 0 errors, 0 skipped**. `.\gradlew.bat --no-daemon :app:assembleRelease` **BUILD SUCCESSFUL**.
- Signed release APKs verified with one signer and APK Signature Scheme v2:
  - `app/build/outputs/apk/release/app-arm64-v8a-release.apk` — **17,235,712 bytes**.
  - `app/build/outputs/apk/release/app-universal-release.apk` — **37,065,582 bytes**.
- KAPT remains enabled and Filament remains pinned to `1.72.1`. No signing files or credentials were displayed or modified; no push, tag, or GitHub Release was performed.

## 2026-12-28 — Real-device tuning, video, and widget fixes

- Pitch/speed freeze root cause: each `SpeedPitchSheet` drag event persisted preferences and synchronously called `MediaController.setPlaybackParameters`; overlapping preview/apply callbacks and a second root `LaunchedEffect` applied the same parameters again. Replaced duplicate remembered tuning state with the shared `PlaybackTuningStore`, preview-only in-memory updates, and service-side ~60 ms playback sampling; only slider finish persists and commits. Speed is finite-clamped to `0.25..3.0`, pitch to `0.5..2.0`, with semitones mapped to `2^(st/12)`.
- Sound Studio root cause: Reset restored only `AudioFxState`, leaving playback pitch/speed/link untouched; the pitch slider also wrote preferences per raw drag event. Reset now restores default playback tuning as well, and pitch previews publish immediately while persistence occurs on slider finish.
- Video root causes: overlapping pointer-input handlers and duplicated tap classification could swallow taps/compete with double-tap and drag gestures; auto-hide/timer state was not consistently reset when gesture keys or dialogs changed; disposal/background-audio lifecycle did not consistently clear player-view ownership. Unified gesture handling and explicitly manage lifecycle handoff, pause, and view cleanup while preserving adjacent-video navigation.
- Widget artwork root causes: service snapshots forwarded embedded bytes but dropped `MediaMetadata.artworkUri`, preventing custom-file artwork from surviving service refreshes; artwork replacement did not account for signature changes; decoding/scaling and RemoteViews bitmap lifetime were inconsistent, and widget helpers lacked explicit R8 keep coverage. Snapshots now carry artwork URIs, source fallback is bounded and logged under `DAWI_WIDGET`, cache replacement checks signatures, and thumbnails remain alive through RemoteViews update.
- Verification: `.\gradlew.bat --no-daemon :app:testDebugUnitTest` **BUILD SUCCESSFUL; 114 passed, 0 failed, 0 errors, 0 skipped**. `.\gradlew.bat --no-daemon :app:assembleRelease` **BUILD SUCCESSFUL**.
- Signed release APKs each have one signer and pass `apksigner verify --verbose` with APK Signature Scheme v2; `zipalign -c -P 16 4` passes:
  - `app/build/outputs/apk/release/app-arm64-v8a-release.apk` — **17,235,712 bytes**.
  - `app/build/outputs/apk/release/app-universal-release.apk` — **37,065,582 bytes**.
- KAPT remains enabled; the three Filament artifacts remain pinned to `1.72.1`. No localization strings or permissions were added. Release outputs were verified locally; no real-device test was available. No protected signing files were opened or displayed, and no push, tag, or GitHub Release was performed.

## 2026-12-28 — Focused polish and widget cover fix

- Removed the Pitch control and its preview/persistence callbacks from Sound Studio; its Reset now resets AudioFX only. Speed and pitch remain owned by the shared, persistent `PlaybackTuningStore` and the `SpeedPitchSheet`.
- Boosted PCM energy normalization with 3.2x input gain, a 0.0015 RMS gate, and a 0.55 perceptual exponent. The visualizer mapping favors bass response; smoothing now attacks in 45 ms and decays in 320 ms. Mapping remains allocation-free on the audio thread, with silence still mapping to zero.
- Widget cover root cause: the app's queue-next and queue-reorder `MediaItem` builders omitted custom `MediaMetadata.artworkUri`, and the service's own queue builder also dropped custom-cover metadata. In addition, `widget_square.xml` had no `widget_cover` view and the provider skipped cover updates for square widgets. Track cache signatures also did not include both track identity and the actual content URI.
- Preserved artwork source priority (custom/album file, metadata embedded bytes, metadata artwork URI, MediaStore album/track thumbnails on API 29+, then `MediaMetadataRetriever` on the track's actual content URI). Cache signatures now include track ID and URI; each widget template receives the image on its visible `widget_cover` ID. The 120dp-minimum square template now uses a compact cover/metadata row above its controls so the cover remains visible at its minimum size. Added source success/failure, title/URI, bitmap dimensions, and updated widget-ID logging under `DAWI_WIDGET`.
- Confirmed `proguard-rules.pro` already keeps the complete `com.dawi.player.widget.**` package, including providers and `WidgetBitmapRenderer`; no R8 keep rule change was needed.
- Added focused unit coverage for quiet/loud/silent PCM mapping, artwork cache invalidation when track ID or URI changes, and cover ImageView presence in all three widget layouts.
- Verification: `.\gradlew.bat --no-daemon :app:testDebugUnitTest` **BUILD SUCCESSFUL; 117 tests, 0 failures, 0 errors**. `.\gradlew.bat --no-daemon :app:assembleRelease` **BUILD SUCCESSFUL**.
- Release APKs each have one signer and pass APK Signature Scheme v2 verification and `zipalign -c -P 16 4`:
  - `app/build/outputs/apk/release/app-arm64-v8a-release.apk` — **17,252,164 bytes**.
  - `app/build/outputs/apk/release/app-universal-release.apk` — **37,082,034 bytes**.
- KAPT remains enabled; Filament remains pinned to `1.72.1` across its three artifacts. No prohibited permissions, AccessibilityService, or Billing SDK were added. Work remained local; no push, tag, or GitHub Release was performed.
