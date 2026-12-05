# 🔋 Battery Health

**Lightweight, zero-background-drain battery capacity & cycle count viewer for Android 9 – 15** (built with Kotlin, Jetpack Compose, and Material 3).

[![GitHub Release](https://shields.io)](https://github.com)
[![License: MIT](https://shields.io)](LICENSE)
[![Android 9–15](https://shields.io–%2015%20(API%2028–35)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://github.com)
[![Powered by Shizuku](https://shields.io)](https://rikka.app)

---

## ✨ Highlights & Architecture

* **Zero Background Work**: No background services, `WorkManager` jobs, notifications, or broadcast receivers.
* **On-Demand Shizuku**: Queries hardware parameters only when you trigger a sync.
* **No Launcher Icon**: Accessible via Quick Settings tile (long-press), App Info, or Accessibility shortcut.
* **Local History**: Tracks timestamped readings locally via `SharedPreferences` with a Material 3 trend chart.

---

## 📸 Screenshots

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.jpg" width="23%" alt="Main Screen" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.jpg" width="23%" alt="Capacity Details" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.jpg" width="23%" alt="Trends" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.jpg" width="23%" alt="Settings" />
</p>

---

## 🚀 Setup & Usage

1. Install the APK from [Releases](https://github.com).
2. Set up [Shizuku](https://rikka.app) via Wireless Debugging, ADB, or Root.
3. Open the app via **Quick Settings tile (long-press)**, **App Info settings**, or the **Accessibility shortcut** (allow restricted settings on Android 13–15 if prompted).
4. Tap **Sync now** and grant Shizuku access.

---

## 🛠️ Build & License

```bash
git clone https://github.com
cd BatteryHealth
./gradlew assembleRelease
```
* **Reqs**: JDK 17, `compileSdk 35` (`minSdk 28` / `targetSdk 35`).
* Distributed under the **MIT License** (see `LICENSE`).
