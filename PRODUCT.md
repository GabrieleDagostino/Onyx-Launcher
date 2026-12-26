# Product

<!-- impeccable:product-schema 1 -->

## Platform

android

## Users
Public open-source audience of **Amazon Fire TV** (Fire OS 7 / 8) and **Android TV / Google TV** owners who want to replace cluttered, ad-heavy stock home screens with a calm, fast, reversible launcher operable from a standard TV remote at a 10-foot viewing distance.

## Product Purpose
Onyx Launcher provides a calm, zero-ad, 60fps 10-foot TV home screen and instant Home button redirection (no root required). Success means getting straight to installed streaming and media apps reliably, with zero ads, zero stock-launcher flashing on Home press, and effortless reversibility back to the stock Fire TV experience.

## Positioning
A lightweight, offline-first, MIT-licensed native Android launcher (~605 KB APK including its static ARM `homekeyd` daemon) that delivers **2–5 ms Home button redirection on Fire OS 7/8 without ever disabling or removing Amazon's stock launcher** — while also working natively as a standard `CATEGORY_HOME` launcher on pure Android TV / Google TV.

## Operating Context
- **Viewing & input environment:** Living-room television viewed from ~10 feet, controlled exclusively with a TV remote D-pad (Arrows, OK / Center, Hold OK or Menu, Back, Hold Back for 10 s emergency release).
- **Hardware reference:** Tested live on **Xiaomi TV F2 55" (`AFTANNA0`, Fire OS 7.7.1.8)**; also targets general Fire OS 7/8 and Android TV / Google TV devices.
- **Setup & recovery:** One-time setup directly on the TV (local loopback VPN bridge for on-device ADB commands, no external internet traffic) or via a single PC `adb` command serving `content://it.minimal.tvlauncher/{setup,instant,undo}`.
- **Build toolchain:** No Gradle; built with `build.ps1` using JDK 11+, Android SDK (`platforms/android-34`, `build-tools/36.0.0`), and Android NDK (`28.2.x`) for `native/homekeyd.c`.

## Capabilities and Constraints
- **Strictly offline, zero-ad launcher:** No feeds, recommendations, ads, user accounts, or cloud sync.
- **No root & 100% reversible:** Never disables or removes `com.amazon.tv.launcher`. Holding **Back** for 10 s immediately releases `homekeyd` and restores stock Amazon Home; Settings and ADB Undo also revert setup cleanly.
- **Dual-platform behavior:** On Fire OS, uses `homekeyd` (`evdev` → `uinput`/`uhid`), Accessibility fallback (`RedirectService`), and loopback ADB setup. On pure Android TV / Google TV, declares `CATEGORY_HOME` and skips Fire OS ADB/Accessibility setup automatically.
- **Quirk handling:** Preserves automatic launch target mapping where needed (e.g. Prime Video on Xiaomi Fire TV `AFTANNA0` launches `com.amazon.firebat/com.amazon.pyrocore.IgnitionActivity`).
- **Localization:** Supports Italiano, English (default fallback), Français, and Español (`I18n.java`), switchable live in Settings with no restart required.
- **APK target:** Android `minSdkVersion="24"`, `targetSdkVersion="28"`, landscape orientation, hardware acceleration enabled, `allowBackup="false"`, package `it.minimal.tvlauncher`.
- **Attribution / naming constraints:** Isolated helper directory (`/data/local/tmp/minimaltvlauncher/`), local port (`47821`), virtual phys (`minimaltv/virtual`), and log tag (`MinimalTVLauncher`) to avoid conflicts with parallel Home Redirect installations.
- **Explicitly undecided:** Long-term roadmap for additional languages, additional TV hardware quirks, or any optional local-only utilities beyond core launching and settings.

## Brand Commitments
- **Name:** Onyx Launcher (`it.minimal.tvlauncher`).
- **License:** MIT License (with attributions preserved in `LICENSE`, `LICENSE-home-redirect.txt`, and `NOTICE.md`). Not affiliated with or endorsed by Amazon.
- **Core vector card lockups:** Custom `320×180` Canvas cards for Netflix, Prime Video, YouTube, Disney+, Spotify, Apple TV+, and Plex, with clean fallback cards for other installed apps.

## Evidence on Hand
- **Documentation:** [README.md](README.md), [NOTICE.md](NOTICE.md), [LICENSE](LICENSE), [LICENSE-home-redirect.txt](LICENSE-home-redirect.txt).
- **Live device screenshots (`AFTANNA0`, Fire OS 7.7.1.8):**
  - `docs/screenshots/home.png`
  - `docs/screenshots/splash.png`
  - `docs/screenshots/settings.png`
  - `docs/screenshots/all-apps.png`
- **Source & build:** [AndroidManifest.xml](AndroidManifest.xml), [build.ps1](build.ps1), `src/it/minimal/tvlauncher/`, `native/`, `res/`, `assets/fonts/`.
- **Absences not to fabricate:** No user testimonials, external benchmarks, press coverage, store listings, or download counts exist in the repository.

## Product Principles
1. **Calm and zero-ad by default:** Never add promotional rows, feeds, accounts, telemetry, or cloud dependencies.
2. **Instant and lightweight:** Prioritize low-latency Home redirection and lean APK size with zero unnecessary runtime overhead.
3. **Safe and reversible:** Never disable stock OS components; always keep emergency release and Undo paths obvious and intact.
4. **Pure 10-foot D-pad ergonomics:** Every screen, modal, and setup step must be cleanly navigable with a standard TV remote.
5. **Dual-platform clarity:** Support both Fire OS 7/8 and pure Android TV / Google TV seamlessly without forcing Fire OS setup onto Android TV users.

## Accessibility & Inclusion
- **Required baseline:** Standard 10-foot TV remote D-pad navigation (no touchscreen or mouse required), strict TV overscan safety, and multilingual support (IT / EN / FR / ES) with English fallback.
- **Undecided:** Formal TalkBack / screen-reader audit scope and additional high-contrast or font-scaling requirements beyond current TV defaults.
