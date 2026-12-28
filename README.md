<div align="center">
  <img src="https://capsule-render.vercel.app/api?type=waving&color=0:160D33,100:2FF7B5&height=180&section=header&text=DAWI%20Player&fontSize=48&fontColor=FFFFFF&animation=twinkling&fontAlignY=38" alt="DAWI Player wave header" />
</div>

<div align="center">
  <img src="docs/screenshots/logo.jpeg" alt="DAWI Player logo" width="180" />

  <h1>DAWI Player</h1>

  <p><strong>Your music. Your device. Your privacy.</strong></p>

  <a href="https://github.com/AhmedMohamed144/DAWI-Player/releases/tag/v1.2.0">
    <img src="https://img.shields.io/github/v/release/AhmedMohamed144/DAWI-Player?style=for-the-badge&label=Latest%20Release&color=2FF7B5&labelColor=160D33" alt="Latest Release v1.2.0" />
  </a>
  <img src="https://img.shields.io/github/downloads/AhmedMohamed144/DAWI-Player/total?style=for-the-badge&label=Downloads&color=A78BFA&labelColor=160D33" alt="Downloads" />
  <img src="https://img.shields.io/badge/Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white&labelColor=160D33" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Android-3DDC84?style=for-the-badge&logo=android&logoColor=white&labelColor=160D33" alt="Android" />
  <img src="https://img.shields.io/badge/Locales-12-A78BFA?style=for-the-badge&labelColor=160D33" alt="12 Locales" />
  <img src="https://img.shields.io/badge/Privacy-No%20RECORD_AUDIO-2FF7B5?style=for-the-badge&labelColor=160D33" alt="Privacy: No RECORD_AUDIO" />

  <br />

  <img src="https://readme-typing-svg.demolab.com?font=Fira+Code&weight=600&pause=1000&color=2FF7B5&background=160D3300&center=true&vCenter=true&width=700&lines=Offline-first+Android+audio+%26+video+player;Private+by+design%3A+no+ads%2C+tracking%2C+or+accounts;12+locales%2C+Arabic+RTL%2C+and+synced+lyrics" alt="DAWI Player features typing animation" />
</div>

> [!WARNING]
> **DAWI v1.2.0 requires uninstalling the old version first.**
>
> v1.2.0 changed from the previous **debug-signed build** to the **signed Release key**. Android will block an in-place upgrade because the signatures differ. Uninstall the debug/old version, then install v1.2.0.

## Download v1.2.0

| Architecture | Package | Size |
|:---|:---|---:|
| **ARM64** | [Download arm64-v8a APK](https://github.com/AhmedMohamed144/DAWI-Player/releases/download/v1.2.0/app-arm64-v8a-release.apk) | ~17.25 MB |
| **Universal** | [Download universal APK](https://github.com/AhmedMohamed144/DAWI-Player/releases/download/v1.2.0/app-universal-release.apk) | ~37.08 MB |

## Screenshots

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/Screenshot_2026-12-28-23-23-38-854_com.dawi.player.jpg" alt="DAWI Player screenshot 1" width="360" /></td>
    <td align="center"><img src="docs/screenshots/Screenshot_2026-12-28-23-24-11-610_com.dawi.player - Copy.jpg" alt="DAWI Player screenshot 2" width="360" /></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/Screenshot_2026-12-28-23-24-18-794_com.dawi.player - Copy.jpg" alt="DAWI Player screenshot 3" width="360" /></td>
    <td align="center"><img src="docs/screenshots/Screenshot_2026-12-28-23-24-26-235_com.dawi.player.jpg" alt="DAWI Player screenshot 4" width="360" /></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/Screenshot_2026-12-28-23-24-45-813_com.dawi.player - Copy.jpg" alt="DAWI Player screenshot 5" width="360" /></td>
    <td align="center"><img src="docs/screenshots/Screenshot_2026-12-28-23-24-59-512_com.dawi.player.jpg" alt="DAWI Player screenshot 6" width="360" /></td>
  </tr>
</table>

## Features

- **Local library:** Songs, albums, artists, folders, playlists, and videos.
- **Offline playback:** Media3 playback, playlists, queue management, sleep timer, and A-B repeat.
- **Synced lyrics:** Embedded or local `.lrc` lyrics, timing controls, and optional LRCLIB lookup.
- **Sound Studio:** 10-band equalizer, presets, Bass Boost, Reverb, Virtualizer, and volume boost.
- **Customizable:** Dark, light, and system themes, cover glow, custom backdrops, and app icon variants.
- **Home widgets:** Playback controls and listening shortcuts from the Android home screen.
- **Privacy:** No ads, accounts, analytics SDKs, or `RECORD_AUDIO` permission.
- **Localization:** English and 11 additional locales with Arabic RTL support.
- **Updates:** Optional on-demand update checks through GitHub Releases.

<details>
  <summary><strong>Arabic Overview — نظرة عامة بالعربية</strong></summary>

  <div dir="rtl">

  **داوي بلاير** مشغّل صوتيات ومقاطع فيديو للأندرويد يعمل مباشرة من مكتبة الجهاز، ويعتمد خصوصية المستخدم من دون إعلانات أو تتبع أو حسابات.

  - مكتبة محلية للموسيقى والألبومات والفنانين والمجلدات وقوائم التشغيل والفيديوهات.
  - تشغيل غير متصل، وضعيات متقدمة، منبه نوم، وقائمة انتظار، وتكرار جزء محدد.
  - كلمات متزامنة من ملفات `.lrc` أو البيانات المدمجة، مع بحث اختياري عبر LRCLIB.
  - إعدادات صوتية متقدمة: معادلّ 10 نطاقات، مؤثرات صوتية، وتحكم بالسرعة والنغمة.
  - واجهة قابلة للتخصيص، دعم كامل للعربية واتجاه RTL، و12 لغة.
  - لا يتطلب إذن تسجيل الصوت ولا يجمع تحليلات أو بيانات الاستخدام.

  </div>
</details>

## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose with Material 3
- **Playback:** Media3 / ExoPlayer
- **Storage:** Room with on-device playback history and settings
- **Minimum platform:** Android 8.0+ / API 26

## Privacy

DAWI does not request `RECORD_AUDIO`. Library metadata, playlists, and listening history remain on the device. LRCLIB lyrics lookup is optional and can be disabled through Strict Offline Mode.

See [PRIVACY.md](PRIVACY.md) for the complete privacy details.

## Build From Source

**Linux / macOS**

```bash
./gradlew assembleRelease
```

**Windows**

```powershell
.\gradlew.bat assembleRelease
```

<div align="center">
  <img src="https://capsule-render.vercel.app/api?type=waving&color=0:160D33,100:2FF7B5&height=150&section=footer" alt="DAWI Player wave footer" />
</div>
