<p align="center">
  <a href="https://github.com/Vaccinator424/OriginHooks-Fork/releases/latest">
    <img src="https://img.shields.io/badge/Releases-Download%20APK-2ea44f?style=for-the-badge&logo=github&logoColor=white" alt="Releases">
  </a>
</p>

# OriginHooks Fork v3.6.1.8

> **[Tiếng Việt](README.md)** · **[English](README_EN.md)**

> ⚠️ **DISCLAIMER**
>
> This app modifies OriginOS system behavior via LSPosed. **Built and tested on iQOO Neo 10 (OriginOS 5). OriginOS 6/7 support is experimental — other devices or ROM versions may not work as expected. Please use at your own risk.**

**OriginHooks Fork** is a community fork of [OriginHooks](https://github.com/Doctor1911/OriginHooks) by **Vaccinator424**, based on **OriginHooks 3.6.0**. It brings **67 core tweaks**, built-in GameCube hooks (including **Ultra Game Mode Plus v7.4** for OriginOS 7), 9 bundled TempRoot modules and a clean Miuix interface with **12 languages** (**Vietnamese, English, Simplified Chinese, Traditional Chinese, Russian, Ukrainian, Indonesian, Thai, Spanish, Portuguese, Japanese, Korean**) and LSPosed Hot Reload support.

## Highlights of this Fork (v3.6.1.8)

**Base & UI**
- Rebased on OriginHooks 3.6.0; OriginOS 5/6/7 support (OS 6/7 support is experimental).
- New Material interface style (switchable in settings), Miuix style is still available.

**New features**
- Genie animation for smooth app open/close (OriginOS 5/6).
- App installation: bypass signature checks and downgrade restrictions (CorePatch, 13 options) and choose the installer for installing/uninstalling apps (Installer Locker).
- Sound & power: Android volume panel, Android power menu, Power menu+ with soft reboot, and screen-off without sleep (Extinguish).
- Personalization: system font manager, Google Feed, dual-SIM stacked signal indicator, hide rotation suggestion and the extra notification shade gap, hide device admins per app, OriginHooks shortcut in system Settings.
- Network: VoLTE/VoWiFi unlock.
- Island: Yandex Maps navigation hints, glowing border, karaoke lyric strip under the island, music cover on Always-On Display, LSPosed notifications, system events (charging, Bluetooth, flashlight, mic/camera) and lock-screen island animation.

**Fixes & improvements**
- Feature descriptions and the preview window are no longer clipped; preview works again in the Material style.
- The expanded island no longer closes when switching to the previous/next track.
- Karaoke lyrics no longer highlight words/letters when subtitles have no word timing.
- Subtitles: local files are now preferred, Mornye text disappearing is fixed, and lyric search for third-party players is improved.
- CRT effect: separate on/off speed, chromatic aberration up to 200%, and correct landscape orientation.
- Added a restart-UI button for island features.
- Author section now includes Vaccinator 424 (@Bridge_Rectifier) and the original author's Telegram @The_Doctor_N.
- Updated Thermal Killer v2.9.12 (WebUI and instant toggles), fixed the feature counter on the home screen, updated 12 languages.

**Already included before**
- Ultra Game Mode Plus v7.4 (OriginOS 7): community GameCube / GameWatch hooks by **Kishicaisei (@Kishicaisei)** — Monster+ / KPL modes, Q2 frame interpolation, 1.5K super resolution, Adreno GPU panel, sidebar tools and G2 liquid-glass blur. Disabled by default.
- Visual effects: CRT Screen-Off Animation, Window Style Effects (13 live effects + 4 season themes), Settings Cask Scroll (14 styles), Home Cylinder Swipe (14 styles) and Graviboard Icons — with effects/animations contributed by **bmquang (@bmquang)**.
- Audio & Origin Island: Unlock Safe Media Volume, Music Island Visualizer, 3D Cover Flip and Expanded Music Panel for third-party players.
- Extras: **Ultra Game Mode Plus Magisk v7.4**, **ViPER4Android HIDL v2.1.2 (Vivo/iQOO fix)** and other bundled TempRoot modules.

## Previews

<p align="center">
  <img src="screenshots/home.jpg" width="31%" alt="Home" />
  <img src="screenshots/features.jpg" width="31%" alt="Features" />
  <img src="screenshots/settings.jpg" width="31%" alt="Settings" />
</p>

## 47 Core Features

### UI, Atomic Island & Notifications
| # | Feature | What it does | Support |
| :-: | :--- | :--- | :-: |
| 1 | **Atomic Island for All Apps** | Show notifications, 3rd-party music players (YouTube, Spotify, Metrolist...), downloads, calls and timers on Atomic Island; fixes duplicate media notification cards on OriginOS 5 & 6; 1-tap OTP copy; smooth OriginOS 7 spring animations. Includes **Music Island Visualizer**, **3D Cover Flip** and **Expanded Music Panel** for third-party apps. | OS 5 & 6 |
| 2 | **Chat Bubbles Control** | Turn chat bubbles on/off globally or per app; stop dismissed bubbles from popping back up; fix missing Heads-Up banners and status bar icons. | OS 5 & 6 |
| 3 | **Accurate App Icon Badges** | Show the real unread notification count on home screen app icons for all apps on both OriginOS 5 & 6. | OS 5 & 6 |
| 4 | **System Notification Filter** | Unlock hidden notification toggles for system apps and permanently silence annoying system alerts (Developer Mode, USB, VPN, DND...). | OS 5 & 6 |
| 5 | **Floating Clipboard Preview** | Preview and quickly edit copied text with a clean overlay that stays readable in both Dark and Light mode. | OS 5 & 6 |
| 6 | **Wi-Fi & Mobile Data Usage** | View daily or monthly Wi-Fi and cellular data usage right inside Control Center. | OS 5 & 6 |
| 7 | **Per-App Heads-Up Blocker** | Stop selected apps from dropping floating banners over your screen while keeping call alerts intact. | OS 5 & 6 |
| 8 | **Compact Call Banner** | Turn incoming VoIP calls (Zalo, Messenger, Telegram...) into a compact top banner instead of taking over the screen. | OS 5 & 6 |
| 9 | **Allow Screenshots & Recording** | Take screenshots and screen recordings inside apps that normally block them (`FLAG_SECURE`). | OS 5 & 6 |
| 10 | **Keep Show Touches** | Prevent S-capture screen recording from turning off touch indicators, with auto-enable on boot / soft reboot. | OS 5 & 6 |
| 11 | **Custom Touch Pointer (TouchDot)** | Replace the default touch circle with your own image or animated GIF (with automatic background removal). | OS 5 & 6 |
| 12 | **Keep Notifications on Lockscreen** | Keep unread notifications on the lock screen even after unlocking or pulling down the shade; optionally folded into Vivo's native "N notifications" pill. | OS 5 & 6 |
| 13 | **Custom Status Bar (2-Line, Marquee & Expand)** | Expand height separately for portrait & landscape, resize clock & icons, show **live decimal battery percent (`.xx%`)**, solar/Vietnamese lunar dates, clock seconds, battery temp/power (`W`/`mA`), **live FPS**, 60 FPS RGB text wave, and a **scrolling Marquee strip directly below the status bar** (configurable speed `5–150 dp/s`, independent RGB speed, direction, auto-hide on lockscreen). | OS 5 & 6 |
| 14 | **Camera Flash Notification** | Blink the rear camera flash for incoming notifications from all or selected 3rd-party apps with blink count, speed, screen-off-only, and DND options. | OS 5 & 6 |
| 15 | **ROG Real-Time Info (Game HUD)** | ROG Phone-style live gaming overlay with **11 independent metric toggles** (**FPS, CPU %, CPU GHz, GPU %, GPU MHz, CPU Temp, Battery Temp, Battery %, Battery Power/mA, RAM, Live Clock**), fixed live FPS readout on OriginOS 6, zero root; integrated **ROG Info** tile inside GameCube. | OS 5 & 6 |
| 16 | **Disable HDR / XDR Brightness Boost** | Stop the screen from suddenly blinding you on Ultra HDR photos or HDR videos (TikTok, Facebook, YouTube, Gallery...) while preserving outdoor HBM. | OS 5 & 6 |
| 17 | **Scramble Lockscreen PIN Pad** | Randomize `0–9` keypad digits on every unlock, with optional reshuffle on wrong PIN and `1–3s` periodic auto-shuffle. | OS 5 & 6 |
| 18 | **CRT Screen-Off Animation** | Classic CRT power-off effect: the picture collapses to a bright line and vanishes when you press the power button. Works on OriginOS 5, 6 and 7 (OS 6/7 experimental). | OS 5 & 6 |
| 19 | **Window Style Effects** | 13 stackable live window effects (snow, fireworks, sakura, aurora, rain, stars…) on the home screen and lock screen, plus 4 season themes. Fan-submitted effects and animations by **bmquang (@bmquang)**. | OS 5 & 6 |
| 20 | **Settings Cask Scroll** | iPhone-style 3D cask scroll animation for Settings lists (14 styles, adjustable speed and intensity). Submitted by **bmquang (@bmquang)**. | OS 5 & 6 |
| 21 | **Home Cylinder Swipe** | iPhone-style cylinder page transition when swiping the home screen (14 styles, 120 Hz GPU path). Submitted by **bmquang (@bmquang)**. | OS 5 & 6 |
| 22 | **Graviboard Icons** | Shake the phone to drop all home screen icons with real physics; shake again to spring them back. Grab and throw icons with your finger. Submitted by **bmquang (@bmquang)**. | OS 5 & 6 |
| 23 | **Unlock Safe Media Volume** | Removes loud-volume warnings, automatic headphone volume lowering and hearing-safety (CSD) dialogs when listening via Bluetooth or wired headphones. | OS 5 & 6 |

### Gestures, Multitasking & AI
| # | Feature | What it does | Support |
| :-: | :--- | :--- | :-: |
| 24 | **Status Bar Double-Tap (Left / Right)** | Independent Left and Right double-tap zones on the status bar: lock screen, screenshot, screen record, flashlight, or launch any app / specific **Activity**; works seamlessly even while Atomic Island is showing music. | OS 5 & 6 |
| 25 | **Circle to Search & Live Translate** | Circle anything on screen to search or live-translate via nav-bar hold, corner swipe, or power button. | OS 5 & 6 |
| 26 | **Small Window for All Apps & Games** | Open any app or game in a floating mini-window, even if not natively whitelisted. | OS 5 & 6 |
| 27 | **Multiple Floating Windows** | Run 2 to 10 floating windows simultaneously instead of being capped at 1–2. | OS 5 & 6 |
| 28 | **Hide from Recents & Protect from Kill All** | Keep selected apps running silently in the background while hidden from Recents and protected from "Clear All". | OS 5 & 6 |
| 29 | **Customize AI Button** | Remap the AI button to Notification History, quick settings, or any app / specific **Activity**. | OS 5 & 6 |
| 30 | **Origin Workbench** | Unlock the foldable-style multi-window workspace on bar phones, with Multi-Resume side apps and Top-Bottom layout lock. | OS 6 |

### GameCube
| # | Feature | What it does | Support |
| :-: | :--- | :--- | :-: |
| 31 | **Ultra Game Mode Plus (v7.4) — OriginOS 7** | Community GameCube / GameWatch hook suite by **Kishicaisei (@Kishicaisei)**: Monster+ / KPL 3-mode switch with KPL skin, Q2 frame interpolation and 1.5K super resolution, Adreno GPU panel, sidebar tools and G2 liquid-glass sidebar blur. Targets OriginOS 7 (GameCube 15.x) only — on OriginOS 5/6 use the built-in GameCube features. Enabling it automatically turns off GameCube Unlock, Panel Temperatures and Perf Stats. Disabled by default. | OS 7 |
| 32 | **GameCube Unlock (All Games, OriginOS 5/6)** | Unlocks all GameCube features — frame interpolation, 1.5K super resolution and more — for every game in Ultra Game Mode, not just Vivo-whitelisted titles. Hardware checks stay intact; toggle live from the in-game sidebar. Works only on OriginOS 5/6 — on OriginOS 7 use Ultra Game Mode Plus. Automatically turned off when Ultra Game Mode Plus is enabled. | OS 5 & 6 |
| 33 | **GameCube Panel Temperatures (OriginOS 5/6)** | Shows live CPU and battery temperatures (°C) inside the GameCube performance panel, next to the CPU/GPU indicators. Works only on OriginOS 5/6 — on OriginOS 7 use Ultra Game Mode Plus. Automatically turned off when Ultra Game Mode Plus is enabled. | OS 5 & 6 |
| 34 | **GameCube Perf Stats (OriginOS 5/6)** | Adds a live session block to the GameCube performance panel: FPS graph, average/min/1% low FPS, network ping and jitter, battery drain with remaining-time forecast, and game RAM usage. Works only on OriginOS 5/6 — on OriginOS 7 use Ultra Game Mode Plus. Automatically turned off when Ultra Game Mode Plus is enabled. | OS 5 & 6 |

### Push Notifications, Security & CN ROM Fixes
| # | Feature | What it does | Support |
| :-: | :--- | :--- | :-: |
| 35 | **Clean Stock Package Installer** | Routes straight to the clean AOSP installer embedded in Vivo's `PackageInstaller` — skipping slow deep-security scan, unregistered-app warnings, Super Guard upsell popups and V-Appstore banners. | OS 5 & 6 |
| 36 | **Keep Accessibility Permanently On** | Prevent OriginOS from disabling Accessibility permissions when swiping apps away, auto-rebind killed services (~1.5s), and survive TempRoot → soft reboot. | OS 5 & 6 |
| 37 | **FCMFix — Reliable Push Alerts** | Deliver timely messages and calls from Messenger, Telegram, Zalo... with lower battery drain and intact Google Play Integrity. | OS 5 & 6 |
| 38 | **Lockscreen Password Timeout** | Customize the 3-day mandatory password prompt (`1–365` days) or allow fingerprint unlock after a soft reboot. | OS 5 & 6 |
| 39 | **Vivo Telemetry & Privacy Control** | Disable unwanted Vivo background telemetry services (`vivo.abe`...) and prevent auto re-enabling. | OS 5 & 6 |
| 40 | **Keep Background Network Alive** | Prevent OriginOS from cutting off background downloads or sync when the screen turns off. | OS 5 & 6 |
| 41 | **Unlock CN GMS** | Enable full Google Play Services support on Chinese OriginOS ROMs without a separate ZIP module. | OS 5 & 6 |
| 42 | **Block Vivo OTA Updates** | Stop automatic system update checks, downloads, and update nags. | OS 5 & 6 |
| 43 | **Unlock 3rd-Party Launchers** | Use Nova, Lawnchair, Niagara, or other custom launchers as default on CN ROMs. | OS 5 & 6 |
| 44 | **Block V-Appstore Redirects** | Open store links directly in Google Play and skip annoying CN ROM popups. | OS 5 & 6 |
| 45 | **Block Silent Auto-Reboot** | Prevent overnight or idle auto-reboots so you don't lose TempRoot sessions. | OS 5 & 6 |
| 46 | **Multi-App Audio Playback** | Play audio from multiple apps at the same time while still pausing cleanly for phone calls & alarms. | OS 5 & 6 |

### Charging & Battery Protection
| # | Feature | What it does | Support |
| :-: | :--- | :--- | :-: |
| 47 | **Auto Direct-Drive / Bypass Charging** | Hooks `BatteryService` inside `system_server`: automatic hardware bypass by target % or time schedules (**Direct Drive** `disable_charge=1` `~0mA` or **Input Suspend**); **linked directly to OriginOS's native Bypass Charge switch** in Quick Settings & GameCube with a configurable gaming target slider (`50%–80%`, default `60%`). | OS 5 & 6 |

## App Extras

- **Settings → Debug & Diagnostics:** live health check of every enabled hook via **Live Probe** + **Auto Check-in** (zero root), per-method execution **`hits`** counter, optional **Root Deep Scan** (`logcat`, LSPosed log, live PIDs, KSU/Magisk modules), and **Class Reflection Inspector** for cross-ROM / OS 5 debugging; exports a single `.txt` report ready to share to Telegram `@The_Doctor_N` or GitHub Issues.
- **"Extras" Tab (Built-in Extra Hooks, Companion APKs & TempRoot Modules):**
  - **Built-in Extra Hook — Fake Permanent Root (KSU):** cosmetic Home UI spoof hiding *Jailbreak Mode* & *Custom* badges in KernelSU-family managers (`FinaSU`, `KernelSU`, `KSUNext`, `SukiSU-Ultra`, `BakaSU`, `YukiSU`, `RKSU`, `MKSU`, `WildKSU`...) while preserving Soft Reboot and locked-bootloader flash warnings.
  - **Bundled TempRoot modules:** `VR.ko Killer`, `ViPER4Android RE AIDL Vivo Fix`, `ViPER4Android RE HIDL Vivo Fix v2.1.2`, **`Ultra Game Mode Plus Magisk v7.4`**, `Charge Boost V2425A` / `Charge Boost V2463A`, `Thermal Killer v2.9.4-unlock`, `SmartThermal Monster Unlock iQOO Neo 10 (OS 5/6/7 exp.)` and `KernelSU AntiMagica Fix` + **GameCube Unlock** download.
- **Backup & Restore Configuration (JSON)**, **Per-App Display Scale (`75%–125%`)**, **Built-in GitHub Update Checker**, and **12 UI languages**.

## Quick Setup

1. Install the latest APK from **[Releases](https://github.com/Vaccinator424/OriginHooks-Fork/releases/latest)**.
2. Enable **OriginHooks** in **LSPosed** with its recommended scopes (also check `com.vivo.musicwidgetmix` for Music Island, `com.vivo.gamecube` for GameCube hooks, `com.android.packageinstaller` for Clean Stock Installer; for Ultra Game Mode Plus GameWatch hooks also check `com.vivo.gamewatch`; **leave GMS unchecked** to keep Play Integrity).
3. Reboot (or **Soft Reboot**) once.
4. Open **OriginHooks** → **Features** tab → toggle what you need and tap any feature name to customize it.

## Credits

- **Kishicaisei (@Kishicaisei)** — Ultra Game Mode Plus (LSPosed hooks + Magisk module)
- **bmquang (@bmquang)** — fan-submitted effects and animations
- **[OriginCTS](https://github.com/bonelag/origincts)** (bonelag) · **NeOrigin** (nefanizzz) · **DynamicAperture** · **MiCTS** · **FCMFix** · **FuckWB** · **Vivo Tool** · **Mooga**
- **[@huyzxr](https://github.com/huyzxr/vivo-iqoo-thermal-killer)** — Thermal Killer improvements
- **[ViPERFX_RE](https://github.com/likelikeslike/ViPERFX_RE)** · **[Miuix](https://github.com/compose-miuix-ui/miuix)** (YuKongA) · **[DexKit](https://github.com/LuckyPray/DexKit)** (LuckyPray)

## Author & Contributors

- **Upstream author**: Đoctor ([@The_Doctor_N](https://t.me/The_Doctor_N))
- **Fork maintainer**: Vaccinator424
- **Upstream co-developer**: Antigravity AI (Google DeepMind)
- **Upstream repository**: [https://github.com/Doctor1911/OriginHooks](https://github.com/Doctor1911/OriginHooks)
- **Fork repository**: [https://github.com/Vaccinator424/OriginHooks-Fork](https://github.com/Vaccinator424/OriginHooks-Fork)
