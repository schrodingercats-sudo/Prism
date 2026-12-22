# Prism — Native Android System Monitor & Home Screen Widgets

[![Download Latest APK](https://img.shields.io/badge/Download%20Latest%20APK-prism--universal.apk-78A9FA?style=for-the-badge&logo=android&logoColor=white)](../../releases/latest/download/prism-universal.apk)

**One-tap direct download:** [Latest Release APK](../../releases/latest/download/prism-universal.apk) · [Repo copy (`releases/prism-universal.apk`)](releases/prism-universal.apk)  
<sub>Android 7.0–16 (`minSdk 24`–`targetSdk 36`) · Universal: `arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64` · ~20 MB · Auto-updated on every push to `main`</sub>

Prism is a 100% offline, developer-grade native Android system monitor and customizable home screen widget family built with Kotlin, Jetpack Compose, native `AppWidgetProvider` / `RemoteViews`, Room, DataStore, and WorkManager.

---

## Core Features

### 1. Native Resizable Home Screen Widgets
Prism registers **four resizable widgets** directly in the Android widget picker, each backed by `WidgetConfigurationActivity`, independent per-instance settings in Preferences DataStore, and high-DPI `Canvas` visualizations:

| Widget | Target Grid | Highlights |
| :--- | :--- | :--- |
| **Prism Small** | `2×2` | RAM %, Battery %, Battery Temp, compact resource bars |
| **Prism Medium** | `4×2` | System overview strip (4 metrics), horizontal segmented bar, timestamp, Refresh button |
| **Prism Large** | `4×4` | System overview + 200-cell Memory Allocation Grid + legend + low-memory threshold + Storage & Battery bars + Refresh |
| **Prism Extended** | `4×5` | Everything in Large + recent Network throughput (with explicit sample-age timestamp) + Device uptime |

All four widgets dynamically adapt layout, grid density, and typography when resized via `onAppWidgetOptionsChanged`. Tapping a metric section deep-links directly to that card in Prism; tapping **Refresh** triggers an immediate snapshot update even when the app is closed.

### 2. Three-Tab Control Center
- **Overview**: System overview card, 20×10 Memory Allocation Grid (with reclaimable-memory note and Refresh action), CPU & Thermals card, Internal Storage card, Battery card, Network Activity card with real-sample sparklines, and dynamic Device Information card.
- **Activity**: Optional `UsageStatsManager` historical app usage (sortable by Recently Used, Most Used Today, Longest Foreground, and App Name), explicit Android process-restriction transparency, own-process PSS readout, and a **Room-persisted local monitoring history** that survives sessions.
- **Settings**: Live interactive **Widget Studio** with per-instance editing (size, visible metrics & ordering, theme, custom background color & opacity, accent presets, corner radius, grid density, compact/detailed mode, timestamp visibility, and WorkManager update cadence), app-wide flat themes (**Black**, **AMOLED Black**, **White**, **System**), Android 12+ wallpaper color matching (Material You), foreground polling speed, and privacy status.

---

## Supported vs. Android-Restricted Metrics (Android 10–16)

Prism strictly adheres to **zero fabricated data**. Every metric carries a source, timestamp, and availability state (`Live`, `Unavailable`, `Unsupported`, `Restricted by Android`, `Permission required`, `Stale sample`, `Error`).

| Subsystem | Supported Metrics | Android Limitations & Handling |
| :--- | :--- | :--- |
| **Memory** | Total, Used (`totalMem - availMem`), Available, Utilization %, Pressure, Low-memory threshold (`ActivityManager.MemoryInfo`) | Android does not expose verified per-category RAM splits (cached vs. foreground vs. system) to unprivileged apps; Prism only displays verified Used vs. Available and notes that Available includes reclaimable cache. |
| **CPU & Thermals** | Architecture, Supported ABIs, Logical cores, SoC Manufacturer/Model (API 31+), Thermal status (`PowerManager`, API 29+), Prism app CPU (`Process.getElapsedCpuTime`), sysfs frequencies where readable | `/proc/stat` and `/sys/devices/system/cpu/*/cpufreq` are restricted by SELinux on Android 8+ / 10–16 on many OEM ROMs. When blocked, Prism explicitly displays **Restricted by Android** instead of estimating or randomizing numbers. |
| **Storage** | Exact accessible internal Total, Used, Available, Utilization % (`StatFs`) | Optional OS-verified category breakdown (`StorageStatsManager`) is shown only if the user already granted Usage Access; Prism never requests broad `READ_EXTERNAL_STORAGE` or `MANAGE_EXTERNAL_STORAGE` permissions. |
| **Battery** | Level %, Charging status & source, **Battery temperature** (explicitly labeled as battery sensor), Voltage, Technology, OS Health condition, Current flow (`CURRENT_NOW`), Derived Power (`V × |I|`), Cycle count (API 34+) | Current flow and cycle count depend on device/API support and report **Unavailable** / **Unsupported** when absent. OS Health is controller status, not remaining wear capacity %. |
| **Network** | Transport type & metered status (`ConnectivityManager`), Download & Upload throughput computed strictly from `TrafficStats` byte deltas / elapsed time, Total RX/TX since boot, real-sample sparklines | Handles `TrafficStats.UNSUPPORTED`, interface counter resets, disconnected states, and stale intervals. Widgets always show the age of the last throughput sample. |
| **App Activity** | Historical foreground usage via `UsageStatsManager` (only after explicit user opt-in), Prism's own process PSS | Modern Android restricts third-party access to other apps' live RAM, CPU, and background services. Prism never claims historical apps are currently running and never includes fake task killers or RAM boosters. |

---

## Privacy & Background Behavior
- **100% Local & Offline**: No accounts, no cloud sync, no Firebase, no analytics, and **no `INTERNET` permission**.
- **Minimal Permissions**: `ACCESS_NETWORK_STATE` and `RECEIVE_BOOT_COMPLETED` (install-time), plus optional `PACKAGE_USAGE_STATS` granted only through Android's Usage Access Settings screen.
- **Battery-Conscious Updates**: Live 1–5s polling runs only while the app is in the foreground and suspends immediately on `ON_STOP`. Home screen widgets use `WorkManager` periodic updates (15-minute Android OS minimum, configurable to 30m / 60m / Manual) plus immediate user-triggered Refresh—no permanent foreground service or persistent notification.
- **OEM Battery Tips (One UI, OxygenOS, HyperOS)**: Aggressive OEM background optimizers may defer periodic WorkManager jobs when the screen is off. Setting Prism's battery mode to *Unrestricted* in Android App Info allows periodic widget schedules to run reliably while still keeping manual Refresh instant.

---

## Direct APK Download & Installation

A ready-to-install **universal APK** is included directly in this repository:

- **Direct file**: [`releases/prism-universal.apk`](releases/prism-universal.apk) (`~20 MB`)
- **Checksum file**: [`releases/prism-universal.apk.sha256`](releases/prism-universal.apk.sha256)
- **SHA-256**: `9ed261283486edf095d53a8e887260453f9b6f42fcef26b94692736a296270ef`

### Device Compatibility
- **Android versions**: Android 7.0 (`minSdk 24`) through Android 16 (`targetSdk 36`)
- **CPU architectures (all included)**: `arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`

### How to Install on Any Android Device
1. Open [`releases/prism-universal.apk`](releases/prism-universal.apk) on GitHub (or download the latest build from the **Releases** tab) and tap **Download raw file**.
2. Open the downloaded `.apk` from your notifications or Files app.
3. If prompted, allow **Install unknown apps** for your browser or file manager.
4. Tap **Install**, then open **Prism**—or long-press your home screen to add any of the four **Prism** widgets.

### Automated GitHub Releases
The workflow at `.github/workflows/build-apk.yml` keeps your downloads always up to date:
- **Every push to `main` (or manual run)** automatically rebuilds and updates the single rolling **`latest` GitHub Release** — so the button at the top of this README (`.../releases/latest/download/prism-universal.apk`) always downloads the newest APK.
- **Every version tag push** (e.g., `git tag v1.0.0 && git push --tags`) permanently archives a versioned GitHub Release with `prism-universal.apk` and its `.sha256` checksum.

> Note: This APK uses consistent debug signing so it can be installed directly without extra keystore setup and updated in place across future builds.

---

## Building the APK

### Prerequisites
- JDK 17+ (configured via Gradle toolchain)
- Android SDK with `compileSdk 36`

### Build Commands
```bash
# Build Debug APK
./gradlew :app:assembleDebug

# Run local JVM & Robolectric unit tests
./gradlew :app:testDebugUnitTest

# Build Release APK (requires signing environment variables)
./gradlew :app:assembleRelease
```

The generated universal debug APK is located at:
`app/build/outputs/apk/debug/app-debug.apk` (staged in `releases/prism-universal.apk`).
