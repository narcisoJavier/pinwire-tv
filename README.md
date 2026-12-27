<div align="center">

<img src="docs/assets/hero-banner.svg" alt="Pinwire TV — Glass Dock × Kinetic Slash" width="100%" />

<br />

<p align="center">
  <a href="https://github.com/narcisoJavier/pinwire-tv/releases/latest"><img src="docs/assets/badge-apk.svg" alt="APK Size: 28.5 KB" height="30" /></a>&nbsp;
  <a href="#from-25-fps-to-locked-60-fps"><img src="docs/assets/badge-fps.svg" alt="60 FPS: 0.00% Jank" height="30" /></a>&nbsp;
  <a href="#why-this-exists"><img src="docs/assets/badge-ram.svg" alt="RAM: 20.1 MB PSS" height="30" /></a>&nbsp;
  <a href="#step-by-step-instructions"><img src="docs/assets/badge-android.svg" alt="Android TV 11 · SDK 30" height="30" /></a>&nbsp;
  <a href="#reverting-everything"><img src="docs/assets/badge-debloat.svg" alt="Debloat: 40 Reversible" height="30" /></a>&nbsp;
  <a href="LICENSE"><img src="docs/assets/badge-license.svg" alt="License: MIT" height="30" /></a>
</p>

**Turn a sluggish, ad-heavy 2 GB TCL Google TV into a locked 60 FPS appliance.**  
A custom **28.5 KB** pure-Canvas native Android TV launcher fused from **Glass Dock × Kinetic Slash**, paired with a reversible 40-package debloat script, AdGuard Private DNS, D-pad ad-blocking browsing (**TV Bro**), Philippines Wi-Fi Live TV (**M3UAndroid**), and a built-in one-click **Clear RAM** control.

[Screenshots](#live-1080p-screenshots) · [Design System](#design-system--glass-dock--kinetic-slash) · [60 FPS Optimization](#from-25-fps-to-locked-60-fps) · [The Full Process](#the-full-process--what-we-did--how-we-did-it) · [Setup Guide](#step-by-step-instructions) · [Restore](#reverting-everything)

</div>

<br />

<img src="docs/assets/divider-slash.svg" alt="" width="100%" />

## Why This Exists

Tested on a real **TCL Smart TV Pro** (`BeyondTV4` / `G03_4K_GB`, Android 11 / SDK 30, 32-bit `armeabi-v7a`, `1920×1080` @ 320 dpi, **2 GB RAM**):

- The stock **Google TV Launcher** (`com.google.android.apps.tv.launcherx` + `:coreservices`) consumed **~362 MB RSS** just to show a carousel of ads and recommendations.
- TCL's background telemetry, promo, store-demo, and companion daemons (`com.tcl.bi`, `com.tcl.overseasappshow`, `com.tcl.guard`, `com.tcl.waterfall.overseas`, `com.tcl.logkit`, `com.tcl.tv.tclhome_passive`, etc.) ate another **~800+ MB**, leaving only **~473 MB** of free RAM on idle.
- Mobile browsers like Brave are painful with a directional-pad-only TV remote.

**Pinwire TV** replaces the entire home screen with a single hardware-accelerated custom Android `View` (zero AndroidX, zero Gradle, zero bitmaps, zero background services) and safely disables 40 bloat/ad/telemetry packages with `pm disable-user --user 0` — **no root required, 100% reversible**.

<img src="docs/assets/perf-card.svg" alt="Verified performance metrics: 28.5 KB APK, 6 ms p50 frame time, 20.1 MB PSS, 40 packages disabled" width="100%" />

<img src="docs/assets/divider-slash.svg" alt="" width="100%" />

## Live 1080p Screenshots

Every screenshot below was captured straight from the running TCL TV via `adb shell screencap -p`:

<table>
  <tr>
    <td width="50%" align="center">
      <img src="docs/screenshots/tv-home-netflix.png" alt="Netflix focused — Crimson Kinetic Slash" width="100%" />
      <sub><b>01 · Netflix</b> — Crimson ribbon, subtle <code>01</code> watermark, lifted Glass Dock tile</sub>
    </td>
    <td width="50%" align="center">
      <img src="docs/screenshots/tv-home-youtube.png" alt="YouTube focused — Red Kinetic Slash" width="100%" />
      <sub><b>02 · YouTube</b> — Official app with full Google account login enabled</sub>
    </td>
  </tr>
  <tr>
    <td width="50%" align="center">
      <img src="docs/screenshots/tv-home-tvbro.png" alt="TV Bro focused — Cobalt Kinetic Slash" width="100%" />
      <sub><b>03 · TV Bro</b> — Cobalt ribbon, D-pad cursor + built-in ad/popup blocker</sub>
    </td>
    <td width="50%" align="center">
      <img src="docs/screenshots/tv-home-livetv.png" alt="Live TV focused — Emerald-Teal Kinetic Slash" width="100%" />
      <sub><b>04 · Live TV</b> — Auto-detected <code>M3UAndroid</code> teal ribbon &amp; aligned dock</sub>
    </td>
  </tr>
  <tr>
    <td width="50%" align="center">
      <img src="docs/screenshots/tv-home-clearram-done.png" alt="Clear RAM emerald feedback pill" width="100%" />
      <sub><b>Clear RAM</b> — Background process killer with live emerald <code>FREED +XX MB</code> pill</sub>
    </td>
    <td width="50%" align="center">
      <img src="docs/screenshots/tv-appspill-verify.png" alt="Top-left Apps status pill focused" width="100%" />
      <sub><b>Top-Left Status / Apps Pill</b> — Live AdGuard DNS + free RAM + D-pad All Apps drawer</sub>
    </td>
  </tr>
</table>

<details>
<summary><b>See M3UAndroid loaded with the Philippines free-to-air playlist (18 channels)</b></summary>
<br />
<p align="center">
  <img src="docs/screenshots/m3u-ph-list.png" alt="M3UAndroid Philippines playlist channels" width="80%" />
</p>
</details>

<img src="docs/assets/divider-slash.svg" alt="" width="100%" />

## Design System — Glass Dock × Kinetic Slash

Before writing the final UI, we built **[tv-ui-showcase.html](tv-ui-showcase.html)** — a self-contained offline HTML playground with **10 genuinely distinct 16:9 TV launcher concepts** (Horizon Rail, Teletext 888, Swiss Grid 1968, Split-Flap Gate, Glass Dock, E-Ink Paper, Hi-Fi Faceplate, Radar Dial, Vertical Monolith, and Kinetic Slash), each drivable fullscreen with keyboard arrow keys.

We chose to **fuse two themes**:

| Layer | Source Theme | What It Contributes |
| :--- | :--- | :--- |
| **Background & Motion** | **#10 · Kinetic Slash** | Full-height slanted parallelogram ribbons (`skewDx = 92 dp`) spanning the entire 16:9 screen. Focusing an app smoothly expands its ribbon (`weight 1.0 → 3.4`) into a vertical brand-color gradient with glowing diagonal edges and an oversized subtle index watermark (`01`–`04`). |
| **Foreground & Controls** | **#05 · Glass Dock** | Centered `sans-serif-light` `82 sp` clock and uppercase date, floating dark-frosted rounded bottom dock (`22 dp` radius) with brand-colored vector icon tiles that lift `-6 dp` and scale `1.055×` on focus, plus top-bar frosted utility pills. |

### Brand Color Palette

| Slot | App | Icon Accent | Ribbon Gradient Top | Ribbon Bottom |
| :---: | :--- | :---: | :---: | :---: |
| `01` | **Netflix** | `#E50914` | `#780910` | `#0D1017` |
| `02` | **YouTube** | `#FF2424` | `#801313` | `#0D1017` |
| `03` | **TV Bro** *(auto-fallback: Brave)* | `#3B82F6` | `#10376E` | `#0D1017` |
| `04` | **Live TV** *(auto-detected)* | `#16C79A` | `#0A594B` | `#0D1017` |

### D-Pad Spatial Navigation Map

```text
  ┌────────────────────────────────────────────────────────────────────────────┐
  │  [ ADGUARD · RAM 600 MB · APPS ▾ ]  [ CLEAR RAM ]    [ INPUTS ] [ SETTINGS ]│
  │                                  ▲                        ▲                │
  │                                  │ (from 01/02)           │ (from 03/04)   │
  │                                01:02                                       │
  │                             MON 28 DEC                                     │
  │                                                                            │
  │                     ┌──────────────────────────────────┐                   │
  │                     │  [01]   [02]    [03]     [04]    │                   │
  │                     │ Netflix YouTube TV Bro  Live TV  │                   │
  │                     └──────────────────────────────────┘                   │
  └────────────────────────────────────────────────────────────────────────────┘
```

- **`◀ / ▶`**: Moves across dock tiles (`01 ↔ 02 ↔ 03 ↔ 04`) or across all four top-bar pills (`APPS ↔ CLEAR RAM ↔ INPUTS ↔ SETTINGS`) with wrap-around.
- **`▲ / ▼`**: Jumps between the Glass Dock and the Top Bar (lands directly on `CLEAR RAM` from `01/02`, or `INPUTS` from `03/04`).
- **`OK / Enter`**: Launches the focused app, toggles the **All Apps** overlay, or runs the background **Clear RAM** pass.
- **`MENU`**: Opens the **All Apps** overlay from anywhere on Home (includes **Google Play Store** and **Android Settings**).
- **`BACK`**: Closes the All Apps overlay; swallowed on Home so you never exit the launcher.

### How the Built-In `CLEAR RAM` Button Works
Because it runs without root, it uses Android's documented `KILL_BACKGROUND_PROCESSES` permission on a background worker `Thread` (never blocking the 60 FPS UI thread):
1. Captures `beforeMb` from `ActivityManager.MemoryInfo`.
2. Calls `am.killBackgroundProcesses(pkg)` across installed apps **while strictly skipping** `Pinwire`, `android`, `systemui`, `com.tcl.tv`, `com.tcl.tvinput`, `com.tcl.settings`, `com.tcl.system.server`, Bluetooth/remote services, Gboard, GMS, GSF, `com.android.networkstack.*`, and TV settings.
3. Calls `System.gc()`, waits `350 ms` for kernel reclaim, reads `afterMb`, updates the live top-left RAM readout, and flashes emerald-teal **`FREED +XX MB`** (or **`RAM CLEAN`**) for `2.5 s`.

<img src="docs/assets/divider-slash.svg" alt="" width="100%" />

## From 25 FPS to Locked 60 FPS

The TV panel is fixed at `1920×1080 @ 60.0 Hz` (`16.67 ms` per frame budget). After building the first version of **Glass Dock × Kinetic Slash**, we benchmarked it live with `dumpsys gfxinfo com.tclclean.pinwire` while rapidly cycling D-pad focus (`6× RIGHT`, `3× LEFT` at `350 ms` intervals):

| Metric (`dumpsys gfxinfo`) | First Build | Optimized Build | With Clear RAM Pill |
| :--- | :---: | :---: | :---: |
| **Total frames rendered** | `198` | `148` | `301` |
| **Janky frames** | `165` (**83.33%**) | **`0` (0.00%)** | `2` (0.66%) |
| **50th percentile (median)** | `40 ms` (~25 fps) | **`6 ms`** | `7 ms` |
| **90th percentile** | `53 ms` (~19 fps) | **`10 ms`** | `11 ms` |
| **95th percentile** | `53 ms` | **`11 ms`** | `12 ms` |
| **99th percentile** | `57 ms` | **`11 ms`** | `13 ms` |
| **Missed Vsyncs** | `48` | **`0`** | **`0`** |
| **Slow issue draw commands** | `102` | **`0`** | `1` |
| **50th GPU percentile** | `4950 ms` | **`18 ms`** | `18 ms` |

### The 3 Budget-GPU Bottlenecks We Removed in `PinwireView.java`
1. **Removed `canvas.clipPath()` on the slanted ribbon.** On Mali/budget TV GPUs, clipping a non-rectangular polygon triggers a full-screen Skia software path-mask pass every frame. Removing it and drawing the subtle `01`–`04` watermark directly inside the expanded ribbon eliminated the mask stall.
2. **Replaced `setShadowLayer(18dp)` on the clock & date.** Hardware Gaussian blur shadows force an offscreen blur pass on *every* animated frame even when the clock isn't moving. Replacing it with a single crisp offset dark text draw (`+1.5 dp, +2.0 dp`, `#55000000`) made text rendering nearly free.
3. **Eliminated double full-screen 1080p ribbon overdraw & per-frame alpha blending.** Each ribbon is now drawn **once** as an opaque polygon: solid matte slate when unfocused, the prebuilt `LinearGradient` shader when settled, and a single opaque interpolated color during the ~140 ms exponential ease (`1 - exp(-dt / 48)`), with `4 dp` diagonal seam lines instead of a wasted full-screen `drawColor()`.

<img src="docs/assets/divider-slash.svg" alt="" width="100%" />

## The Full Process — What We Did & How We Did It

This project evolved through real testing on living-room hardware:

1. **Network Discovery & Wireless ADB**
   - Scanned the local `/24` subnet for TCP ports `5555` (ADB) and `6466` (Android TV Remote) plus SSDP `M-SEARCH` (`UPnP MediaRenderer`).
   - Found the TCL Smart TV Pro (`BeyondTV4`), installed Google Platform-Tools via `winget`, paired over port `5555`, and accepted the on-screen RSA debugging prompt.
   - Inspected installed packages, active `HOME` activities, memory usage (`dumpsys meminfo`), display modes (`dumpsys display`), and TV inputs (`dumpsys tv_input`).

2. **Zero-Gradle Native Android Build Pipeline (Windows PowerShell)**
   - Instead of installing Android Studio (~3 GB+) or Gradle, we assembled a minimal reproducible build script ([pinwire-launcher/build.ps1](pinwire-launcher/build.ps1)) using only **OpenJDK 17** and Android SDK **`platforms;android-30` + `build-tools;30.0.3`**:
     `aapt2 compile` → `aapt2 link` → `javac --release 8` → `java -cp d8.jar D8` → `zipalign` → `apksigner.jar`.
   - **Gotcha solved:** Windows `build-tools 30.0.3`'s `d8.bat` silently exits with code `0` and produces no `classes.dex` when `find_java.bat` is missing from modern `cmdline-tools`. Invoking `d8.jar` and `apksigner.jar` directly via `java.exe` fixed it cleanly.
   - Result: a self-contained **28.5 KB** APK compiled and signed in ~12 seconds.

3. **Design Exploration → Glass Dock × Kinetic Slash**
   - Started with an earlier **Pinwire** string-and-pins split-screen design, then created **[tv-ui-showcase.html](tv-ui-showcase.html)** to compare 10 completely different TV launcher architectures side by side.
   - Fused **#05 Glass Dock** and **#10 Kinetic Slash** into `PinwireView.java`, capturing live 1080p screenshots over ADB after every change to verify contrast, spacing, and alignment (which even caught a subtle `tmpRect` mutation bug in `drawBrandGlyph` that had shifted the `Live TV` label up by ~4 dp).

4. **Streaming & Browser Pivots**
   - **SmartTube → Official YouTube TV:** Installed SmartTube (`32.99s`) first, then switched back to official **YouTube** (`com.google.android.youtube.tv`) while keeping **Google Play Store** (`com.android.vending`), **PartnerSetup**, **GMS**, **GSF**, and **AuthBridge** enabled so personal Google accounts sign in cleanly and keep YouTube/Netflix updated.
   - **Brave → TV Bro:** Sideloading Brave (`v1.103.53` `BraveMonoarm.apk`, 247 MB) worked, but its mobile UI fights directional-only TV remotes. Replaced it with **`TV Bro` `v3.2.0`** (`geckoExcluded`, **3.9 MB**, `com.phlox.tvwebbrowser`), built specifically for Android TV D-pad remotes with a smooth virtual mouse cursor and built-in ad/popup blocker.
   - **Wi-Fi Live TV (Philippines):** Installed **`M3UAndroid` `v1.15.0`** (`armeabi-v7a`, 14.4 MB, open-source, zero app ads/paywalls) and subscribed `https://iptv-org.github.io/iptv/countries/ph.m3u` (**18 free public channels** across News, Movies, Sports, Travel, General, and Religious). **Pinwire** automatically detects `com.m3u.smartphone` and adds the 4th teal **Live TV** dock tile.
     - *Honest note on major PH networks:* **ABS-CBN News / ANC**, **TV5**, and **GMA** restrict their live broadcast streams to official DRM apps/platforms, so they don't appear in `iptv-org`'s `ph.m3u` at any hour. Their free official livestreams (*ABS-CBN News*, *News5Everywhere*, *GMA Integrated News*, *Kapamilya Online Live*, *Kapuso Stream*) are accessible right inside the **YouTube** dock tile — or via **iWantTFC** / **Cignal Play** from the Play Store.

5. **Safe Debloat, Keyboard Protection & AdGuard Private DNS**
   - **Critical safety catch:** On this TCL firmware, `com.tcl.inputmethod.international/.T_IME` was the **active default keyboard**. Switching `default_input_method` to **Gboard** (`com.google.android.inputmethod.latin`) *before* disabling `T_IME` prevented losing on-screen typing inside YouTube and TV Bro.
   - Disabled 40 bloat/ad/telemetry/unused packages with `pm disable-user --user 0` (leaving hardware, HDMI inputs, Bluetooth remote, Google login, and Settings untouched).
   - Configured system-wide Private DNS: `dns.adguard-dns.com`. Verified live on the TV:
     - `ping -c 1 youtube.com` → `142.251.154.4` (`8.44 ms`)
     - `ping -c 1 doubleclick.net` → **`127.0.0.1`** (blocked)
     - *(Note: DNS blocking removes system/app/tracker ads, while YouTube's own in-video ads still run inside the official YouTube app.)*
   - Tuned animation scales (`window = 0.25`, `transition = 0.25`, `animator = 0.5`) for snappy transitions.

6. **Memory Impact**
   - Before debloat: **~473–510 MB** free (`MemAvailable`), stock Google TV Launcher **~362 MB RSS**.
   - After debloat + Pinwire: **600–632 MB** free on the home screen status pill, Pinwire **20.1 MB PSS** (~111 MB RSS) — roughly **18× lighter** than the stock launcher in PSS/RSS terms.

<img src="docs/assets/divider-slash.svg" alt="" width="100%" />

## Step-by-Step Instructions

### 1. Enable USB Debugging on the TV
1. On your TCL TV, open **Settings → System → About**.
2. Press **OK** on **Android TV OS build** 7 times until Developer Options unlocks.
3. Go to **Settings → System → Developer options** and enable **USB debugging**.
4. Find the TV's IP address under **Settings → Network & Internet → your Wi-Fi network** (e.g., `192.168.x.x`).

### 2. Install Prerequisites on Windows (PowerShell)
```powershell
# 1. ADB (Android Platform-Tools)
winget install --id Google.PlatformTools --exact --accept-source-agreements --accept-package-agreements
```

*(Only needed if building from source instead of downloading `PinwireLauncher.apk` from [Releases](https://github.com/narcisoJavier/pinwire-tv/releases/latest):)*
- Install **OpenJDK 17** (e.g., [Adoptium Temurin 17 portable ZIP](https://api.adoptium.net/v3/binary/latest/17/ga/windows/x64/jdk/hotspot/normal/eclipse)) and extract to `$env:LOCALAPPDATA\Android\jdk\jdk-17*` (or set `$env:JAVA_HOME`).
- Download [Android Command-Line Tools](https://developer.android.com/studio#command-tools), extract to `$env:LOCALAPPDATA\Android\Sdk\cmdline-tools\latest\`, then run:
  ```powershell
  $sdk = "$env:LOCALAPPDATA\Android\Sdk"
  & "$sdk\cmdline-tools\latest\bin\sdkmanager.bat" --sdk_root=$sdk "platforms;android-30" "build-tools;30.0.3"
  ```

### 3. Build `PinwireLauncher.apk` (or Grab From Releases)
```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\pinwire-launcher\build.ps1
```
Output: `pinwire-launcher\PinwireLauncher.apk` (~28.5 KB, signed and verified).

### 4. Optional: Install TV Bro (D-Pad Browser) & M3UAndroid (Live TV)
Grab the matching APKs from their official GitHub releases and sideload over ADB (replace `<YOUR_TV_IP>`):
- **TV Bro** ([truefedex/tv-bro](https://github.com/truefedex/tv-bro/releases/latest), pick `geckoExcluded.apk`, ~3.9 MB — uses built-in WebView)
- **M3UAndroid** ([oxyroid/M3UAndroid](https://github.com/oxyroid/M3UAndroid/releases/latest), pick `armeabi-v7a.apk` for 32-bit TCL TVs, ~14.4 MB)

```powershell
adb connect <YOUR_TV_IP>:5555
adb -s <YOUR_TV_IP>:5555 install -r tvbro-3.2.0-generic-geckoExcluded.apk
adb -s <YOUR_TV_IP>:5555 install -r 1.15.0_armeabi-v7a.apk
```

Inside **M3UAndroid**, tap **`+` → Playlist Management → M3U**, enter:
- **Playlist Name:** `Philippines`
- **Playlist Link:** `https://iptv-org.github.io/iptv/countries/ph.m3u` (or swap `ph` for any [iptv-org country code](https://github.com/iptv-org/iptv))
- Tap **Subscribe**, then return to **For You**.

### 5. Apply Launcher, Debloat, AdGuard DNS & Speed Tuning
```powershell
# First time: accept the "Allow USB debugging?" prompt on your TV screen!
powershell -NoProfile -ExecutionPolicy Bypass -File .\apply-tv-setup.ps1 -TvIp <YOUR_TV_IP>
```

### 6. Verify Everything on Your TV
```powershell
adb -s <YOUR_TV_IP>:5555 shell "dumpsys window | grep mCurrentFocus"
adb -s <YOUR_TV_IP>:5555 shell "ping -c 1 doubleclick.net"   # Should resolve to 127.0.0.1
adb -s <YOUR_TV_IP>:5555 shell "dumpsys gfxinfo com.tclclean.pinwire | head -n 20"
```

*(Tip: Reboot the TV once after setup so remaining cached processes from disabled daemons clear out and Pinwire boots cleanly as Home.)*

<img src="docs/assets/divider-slash.svg" alt="" width="100%" />

## Reverting Everything

Every disabled package is only hidden for user `0` (`pm disable-user --user 0`) — nothing is deleted from `/system` or `/product`. To restore the stock Google TV launcher, all 40 packages, TCL's `T_IME` keyboard, automatic DNS, and `1.0` animation scales:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\restore-tv.ps1 -TvIp <YOUR_TV_IP>
```

<details>
<summary><b>Full List of 40 Disabled Packages & Protected System Packages</b></summary>

#### Disabled (40 packages — reversible via `restore-tv.ps1`)
- **Google TV Launcher, Setup & Unused Google Apps (15):**
  `com.google.android.apps.tv.launcherx`, `com.google.android.tungsten.setupwraith`, `android.autoinstalls.config.google.gtvpai`, `com.google.android.feedback`, `com.google.android.onetimeinitializer`, `com.google.android.apps.nbu.smartconnect.tv`, `com.google.android.apps.tv.dreamx`, `com.android.dreams.basic`, `com.google.android.marvin.talkback`, `com.google.android.tts`, `com.google.android.syncadapters.calendar`, `com.android.providers.calendar`, `com.android.printspooler`, `com.android.messaging`, `com.android.camera2`
- **Amazon & TCL Ads / Telemetry / Bloat (25):**
  `com.amazon.amazonvideo.livingroom`, `com.tcl.waterfall.overseas`, `com.tcl.channelplus`, `com.tcl.overseasappshow`, `com.tcl.bi`, `com.tcl.logkit`, `com.tcl.esticker`, `com.tcl.partnercustomizer`, `com.tcl.useragreement`, `com.tcl.browser`, `org.chromium.webview_shell`, `com.tcl.guard`, `com.tcl.MultiScreenInteraction_TV`, `com.tcl.miracast`, `com.tcl.tv.tclhome_passive`, `com.tcl.ui_mediaCenter`, `com.tcl.suspension`, `com.tcl.dashboard`, `com.tcl.ocean.instructions`, `com.tcl.gamebar`, `com.tcl.t_solo`, `com.tcl.hearaid`, `com.tcl.inputmethod.international` *(replaced by Gboard)*, `com.tcl.initsetup`, `com.tcl.versionUpdateApp`

#### Kept Enabled (Critical — Do NOT Disable)
`com.netflix.ninja`, `com.google.android.youtube.tv`, `com.android.vending`, `com.google.android.partnersetup`, `com.google.android.gms`, `com.google.android.gsf`, `com.google.android.sss.authbridge`, `com.google.android.webview`, `com.google.android.inputmethod.latin`, `com.google.android.tv.remote.service`, `com.google.android.tv.assistant`, `com.tcl.tv`, `com.tcl.tvinput`, `com.tcl.settings`, `com.android.tv.settings`, `com.tcl.system.server`, `com.tcl.tcl_bt_rcu_service`, `com.tcl.autopair`, `com.tcl.keyhelp`, `com.tcl.providers.config`, `com.tcl.xian.StartandroidService`, `com.tvos`, `com.android.systemui`, `com.android.bluetooth`, `com.android.networkstack.*`

</details>

<img src="docs/assets/divider-slash.svg" alt="" width="100%" />

## Repository Structure

```text
pinwire-tv/
├── apply-tv-setup.ps1              # One-shot setup: Pinwire, YouTube/Play Store, 40-pkg debloat, AdGuard DNS
├── restore-tv.ps1                  # Reverts every change back to stock Google TV
├── tv-ui-showcase.html             # Interactive 10-theme 16:9 launcher design playground
├── pinwire-launcher/
│   ├── AndroidManifest.xml         # HOME / LEANBACK_LAUNCHER manifest + KILL_BACKGROUND_PROCESSES
│   ├── build.ps1                   # Zero-Gradle PowerShell build (aapt2 -> javac -> d8.jar -> apksigner)
│   ├── res/                        # Fullscreen theme + vector icon & TV banner
│   └── src/com/tclclean/pinwire/
│       ├── MainActivity.java       # App resolution, Live TV auto-detect, Clear RAM worker, status refresh
│       └── PinwireView.java        # Single-pass Canvas renderer (Glass Dock x Kinetic Slash, locked 60 FPS)
├── docs/
│   ├── assets/                     # Custom Glass Dock x Kinetic Slash SVG banner, divider & perf card
│   └── screenshots/                # Real 1080p captures from TCL Smart TV Pro (BeyondTV4)
└── LICENSE                         # MIT License
```

## Notes & Disclaimer
- Tested on **TCL Smart TV Pro (`BeyondTV4` / `G03_4K_GB`, Android 11)**. Package names vary on other TCL regions/firmwares — always inspect `pm list packages -e` and keep your remote/input/settings packages untouched.
- Third-party APKs (**TV Bro**, **M3UAndroid**) and signing keystores (`*.jks`) are intentionally excluded from git; download third-party APKs directly from their official upstream repositories.
- Licensed under the **[MIT License](LICENSE)**.
