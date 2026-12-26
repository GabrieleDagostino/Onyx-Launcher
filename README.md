# Onyx Launcher

**A calm, zero-ad, 60fps 10-foot TV launcher for Amazon Fire TV (Fire OS 7 / 8) and Android TV — with instant Home button redirection and no root required.**

![License: MIT](https://img.shields.io/badge/License-MIT-7BC49D.svg)
![Platform: Fire OS 7 / 8](https://img.shields.io/badge/Fire%20OS-7%20%7C%208-E4ECF5.svg)
![Android TV](https://img.shields.io/badge/Android%20TV-Compatible-1C212B.svg)
![Languages](https://img.shields.io/badge/i18n-IT%20%7C%20EN%20%7C%20FR%20%7C%20ES-5D86E5.svg)

**Official Website:** [https://onyx-launcher-website.vercel.app/](https://onyx-launcher-website.vercel.app/)

---

## Screenshots

Captured live on a **Xiaomi TV F2 55" (`AFTANNA0`, Fire OS 7.7.1.8)** and **Xiaomi MiTV-MOOQ1 (Android TV 10)**:

| Home (Default Titanium Theme) | Home (Colorful Theme) |
| :---: | :---: |
| ![Home Screen](docs/screenshots/home.png) | ![Home Screen — Colorful Theme](docs/screenshots/home-colorful.png) |

| Splash Screen | Minimal Setup (Onboarding) |
| :---: | :---: |
| ![Splash Screen](docs/screenshots/splash.png) | ![Minimal Setup](docs/screenshots/setup.png) |

| Launcher Settings | All Apps Drawer (with Filters) |
| :---: | :---: |
| ![Launcher Settings](docs/screenshots/settings.png) | ![All Apps](docs/screenshots/all-apps.png) |

| Inputs / HDMI |
| :---: |
| ![Inputs / HDMI](docs/screenshots/inputs.png) |

---

## Highlights

- **Silent Luxury Titanium Design System** — Matte obsidian canvas (`#0B0D10`), double Ice-Titanium focus ring (`#E8EEF7`), GPU-only radial ambient crossfades with zero blur overhead, strict 5% H / 4% V overscan safe area.
- **Real Bundled Typography** — Offline **Manrope**, **DM Sans**, and **IBM Plex Mono** embedded directly inside the APK (~605 KB total, including the native ARM helper).
- **Custom Minimalist Vector Cards** — Crisp `320×180` Canvas vector lockups for **Netflix**, **Prime Video**, **YouTube**, **Disney+**, **Spotify**, **Apple TV+**, **Plex**, and clean fallback cards for any other installed app.
- **Instant Home Button (Zero Flash, Zero Amazon Disable)** — Embeds an MIT-licensed native `evdev` → `uinput`/`uhid` helper (`homekeyd`) adapted from [Home Redirect](https://github.com/Home-Redirect/firetv-home-redirect) and [Stickman](https://github.com/MohamedNofal/stickman). Short **Home** opens Onyx Launcher in **2–5 ms** without ever flashing Amazon's home screen; holding **Home** still opens Fire TV's quick menu.
- **100% Reversible & Safe** — Amazon's stock launcher (`com.amazon.tv.launcher`) is **never disabled or removed**. Hold **Back** for 10 seconds at any time to release the remote immediately, visit Amazon Home temporarily from Settings, or run the built-in Undo command.
- **Multilingual (Auto-detected + Live Switching)** — **Italiano**, **English** (default fallback), **Français**, and **Español**, switchable live inside **Settings** with no restart required.
- **Pure Android TV Ready** — Declares `CATEGORY_HOME`, automatically skipping Fire OS ADB/Accessibility setup on pure Android TV / Google TV devices.

---

## Installation (Fire OS 7 / 8)

### 1. Enable ADB Debugging on your TV
1. Open **Settings → My Fire TV → About** (or **Device & Software → About**).
2. Click your TV name **7 times** to unlock Developer Options.
3. Go back to **Developer Options** and turn **ADB Debugging** **ON**.
4. Note your TV's IP address under **About → Network**.

### 2. Install the APK
Connect from your computer using [Android Platform Tools (`adb`)](https://developer.android.com/tools/releases/platform-tools):

```bash
adb connect <TV-IP>:5555
adb install -r OnyxLauncher.apk
```

### 3. Complete One-Time Setup
Open **Onyx Launcher** on your TV. You have two options:

- **Option A — Directly on the TV (no PC required after install):**
  Select **Automatic setup on TV (Recommended)** inside the onboarding screen, accept the local loopback VPN prompt (no internet traffic leaves the TV), and tick **Always allow** on the USB debugging dialog.
- **Option B — One command from PC:**
  ```bash
  adb shell "content read --uri content://it.minimal.tvlauncher/setup | sh"
  adb shell "content read --uri content://it.minimal.tvlauncher/instant | sh"
  ```

> **Note for Xiaomi Fire TV (`AFTANNA0` / Fire OS 7.7.1.8):** Prime Video's real launch target (`com.amazon.firebat/com.amazon.pyrocore.IgnitionActivity`) is handled automatically while keeping the clean `prime video` card on the Home rail.

---

## Controls

| Button | Action |
| :--- | :--- |
| **Arrows (D-Pad)** | Navigate top bar, Home rail, utility shelf, and modals |
| **OK / Center** | Launch app or activate control |
| **Hold OK** or **Menu** | Open app options (*Move*, *Pin / Remove*, *App Info*) |
| **Back** | Close overlay / cancel move mode |
| **Hold Back (10 s)** | **Emergency release** — stops `homekeyd` and restores stock Amazon Home |

---

## Undo / Return to Stock Amazon Home

You can revert everything at any time without factory resetting:

1. **Inside the app:** Open **Settings → Setup & Home Button → Undo setup and restore Amazon Home**.
2. **From PC via ADB:**
   ```bash
   adb shell "content read --uri content://it.minimal.tvlauncher/undo | sh"
   ```
3. **Full uninstall:** Run Undo first, then uninstall `it.minimal.tvlauncher` and restart the TV.

---

## Building From Source

No Gradle required. Builds in ~5 seconds using the Android SDK & NDK:

**Windows (PowerShell):**
```powershell
powershell -ExecutionPolicy Bypass -File .\build.ps1
```

Requirements:
- JDK 11+ (`javac`, `keytool`)
- Android SDK `platforms/android-34` and `build-tools/36.0.0` (`aapt`, `d8`, `zipalign`, `apksigner`)
- Android NDK `28.2.x` (`armv7a-linux-androideabi30-clang` + `llvm-strip`) to compile `native/homekeyd.c`

The signed output APK is written to `OnyxLauncher.apk` (~605 KB).

---

## Project Structure

```text
├── AndroidManifest.xml
├── build.ps1
├── native/                  # MIT static ARM Instant Home daemon (homekeyd.c, remote_pick.h)
├── assets/fonts/            # Manrope, DM Sans & IBM Plex Mono TTF fonts
├── res/                     # Adaptive icon, TV banner, accessibility XML, styles
└── src/it/minimal/tvlauncher/
    ├── LauncherActivity.java   # Main 10-foot UI & D-Pad engine
    ├── SetupActivity.java      # Onboarding & live system status checklist
    ├── data/                   # PackageRepository, I18n (IT/EN/FR/ES), TvInputsHelper, Prefs
    ├── ui/                     # CustomBannerView, AppCardView, AmbientBackdropView, SheetDialog, SplashOverlay
    └── redirect/               # Home Redirect engine, FastHome, Repair, SetupScript, AdbVpnService
```

---

## Credits & License

Released under the **MIT License** — see [LICENSE](LICENSE) and [NOTICE.md](NOTICE.md).

- Home button redirection, Accessibility auto-repair, and loopback ADB setup adapted from **[Home Redirect](https://github.com/Home-Redirect/firetv-home-redirect)** (MIT License).
- Native remote helper (`homekeyd.c`, `remote_pick.h`) and local ADB bridge (`adb/`) based on **[Stickman](https://github.com/MohamedNofal/stickman)** by Mohamed Nofal (MIT License).
- Fonts: **Manrope**, **DM Sans**, and **IBM Plex Mono** (SIL Open Font License).

Not affiliated with or endorsed by Amazon. Fire TV is a trademark of Amazon.com, Inc.
