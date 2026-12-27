# BlinkChat Android

Native standalone Android app for **BlinkChat** built with **Kotlin**, **Jetpack Compose**, **OkHttp**, and **Socket.io**. No WebView—connects directly to the BlinkChat backend (`https://blinkchat-lcgk.onrender.com`).

- **Package name:** `com.divyanshu.blinkchat`
- **Min SDK:** 24 (Android 7.0+)
- **Target SDK:** 35 (Android 15)

## Features
- Login & Sign Up with JWT session persistence
- Real-time online users list with unread message badges
- Private messaging with chat history
- Date separators (`Today`, `Yesterday`, IST timestamps)
- Read receipts (`✓` sent / `✓✓` read)
- Live typing indicator (`•••`)
- Native edge-to-edge layout (`navigationBarsPadding` + `imePadding`) so the input bar stays above Android's navigation buttons and keyboard

## Download the APK (No PC Needed)
Every push to `main` automatically compiles the APK on GitHub Actions:

1. Open this repository on GitHub (browser or GitHub mobile app).
2. Go to the **Actions** tab.
3. Tap the latest **Build Android APK** run.
4. Scroll to **Artifacts** and download **`BlinkChat-debug-apk`**.
5. Unzip it on your phone and tap `app-debug.apk` to install.

You can also trigger a build manually anytime via **Actions → Build Android APK → Run workflow**.

## Backend Configuration
The server URL is configured in `app/build.gradle.kts`:

```kotlin
buildConfigField("String", "BASE_URL", "\"https://blinkchat-lcgk.onrender.com\"")
```

## Build Locally
Requires JDK 17+, Android SDK 35, and Gradle 8.8:

```bash
gradle assembleDebug
```

Output: `app/build/outputs/apk/debug/app-debug.apk`
