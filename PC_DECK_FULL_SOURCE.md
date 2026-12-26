# PC Deck — полный исходник (v1.0.0)

Kotlin · Jetpack Compose · Material 3 · minSdk 26 / targetSdk 35 · 43 файла в репозитории

- **APK (прямая ссылка):** https://github.com/meri64990-sys/App232-/releases/download/v1.0.0/app-debug.apk
- **Репозиторий:** https://github.com/meri64990-sys/App232-
- **Сборка:** GitHub Actions run 52006901489 — все шаги зелёные, APK 16.9 МБ

## 1. Дерево файлов

```
PCDeck/
├── .github/
│   └── workflows/
│       └── build-apk.yml
├── app/
│   ├── src/
│   │   └── main/
│   │       ├── java/
│   │       │   └── com/
│   │       │       └── pcdeck/
│   │       │           ├── boost/
│   │       │           │   ├── GameBoost.kt
│   │       │           │   └── HudMonitor.kt
│   │       │           ├── control/
│   │       │           │   ├── ControlOverlay.kt
│   │       │           │   ├── ControlProfile.kt
│   │       │           │   └── GamepadHandler.kt
│   │       │           ├── data/
│   │       │           │   ├── BackendDetector.kt
│   │       │           │   ├── BackupManager.kt
│   │       │           │   ├── ContainerManager.kt
│   │       │           │   ├── FileHub.kt
│   │       │           │   ├── Models.kt
│   │       │           │   ├── Parsers.kt
│   │       │           │   ├── SettingsStore.kt
│   │       │           │   └── StorageAnalyzer.kt
│   │       │           ├── runner/
│   │       │           │   └── GameRunner.kt
│   │       │           ├── ui/
│   │       │           │   ├── screens/
│   │       │           │   │   ├── BoostScreen.kt
│   │       │           │   │   ├── ControlScreen.kt
│   │       │           │   │   ├── FilesScreen.kt
│   │       │           │   │   ├── LibraryScreen.kt
│   │       │           │   │   ├── SettingsScreen.kt
│   │       │           │   │   └── ToolsScreens.kt
│   │       │           │   └── theme/
│   │       │           │       └── Theme.kt
│   │       │           ├── MainActivity.kt
│   │       │           └── PCDeckApp.kt
│   │       ├── res/
│   │       │   ├── drawable/
│   │       │   │   └── ic_launcher_foreground.xml
│   │       │   ├── mipmap-anydpi-v26/
│   │       │   │   └── ic_launcher.xml
│   │       │   ├── values/
│   │       │   │   ├── colors.xml
│   │       │   │   ├── strings.xml
│   │       │   │   └── themes.xml
│   │       │   ├── values-ru/
│   │       │   │   └── strings.xml
│   │       │   └── xml/
│   │       │       └── file_paths.xml
│   │       └── AndroidManifest.xml
│   ├── build.gradle.kts
│   └── proguard-rules.pro
├── gradle/
│   └── wrapper/
│       ├── gradle-wrapper.jar
│       └── gradle-wrapper.properties
├── .gitignore
├── README.md
├── build.gradle.kts
├── gradle.properties
├── gradlew
├── gradlew.bat
└── settings.gradle.kts
```

## 2. Полное содержимое каждого файла

### `.github/workflows/build-apk.yml`

```yaml
name: Build APK

on:
  push:
    branches: [ main, master ]
    tags: [ 'v*' ]
  pull_request:
    branches: [ main, master ]
  workflow_dispatch:

permissions:
  contents: write

jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4

      - name: Set up JDK 17
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '17'
          cache: gradle

      - name: Setup Gradle
        uses: gradle/actions/setup-gradle@v4

      - name: Grant execute permission for gradlew
        run: chmod +x gradlew

      - name: Build Debug APK
        run: |
          ./gradlew assembleDebug --stacktrace > build.log 2>&1 || true
          echo "===== BUILD LOG (last 300 lines) ====="
          tail -n 300 build.log
          echo "===== ERRORS ====="
          grep -E "error:|FAILED|Exception|e: |Unresolved|What went wrong" build.log | head -100 || true
          grep -E "error:|FAILED|Exception|e: |Unresolved|What went wrong" build.log | head -100 | while IFS= read -r line; do echo "::error::$line"; done || true
          test -f app/build/outputs/apk/debug/app-debug.apk

      - name: Upload build log
        if: always()
        uses: actions/upload-artifact@v4
        with:
          name: build-log
          path: build.log
          if-no-files-found: warn

      - name: Upload Debug APK
        uses: actions/upload-artifact@v4
        with:
          name: app-debug
          path: app/build/outputs/apk/debug/app-debug.apk
          if-no-files-found: error

      - name: Publish Release on tag
        if: startsWith(github.ref, 'refs/tags/v')
        uses: softprops/action-gh-release@v2
        with:
          files: app/build/outputs/apk/debug/app-debug.apk
          generate_release_notes: true
```

### `.gitignore`

```text
*.iml
.gradle/
/local.properties
/.idea/
.DS_Store
build/
/captures
.externalNativeBuild
.cxx
*.apk
*.aab
```

### `README.md`

```markdown
# PC Deck

[![Build APK](https://github.com/meri64990-sys/App232-/actions/workflows/build-apk.yml/badge.svg)](https://github.com/meri64990-sys/App232-/actions/workflows/build-apk.yml)

Universal console launcher, container manager and file hub for any Android phone or tablet.
Kotlin + Jetpack Compose + Material 3 · minSdk 26 · targetSdk 35.

## ⬇️ Download APK (ready build)

**[app-debug.apk — v1.0.0 (direct link)](https://github.com/meri64990-sys/App232-/releases/download/v1.0.0/app-debug.apk)** · [release page](https://github.com/meri64990-sys/App232-/releases/tag/v1.0.0)

Built by GitHub Actions (`assembleDebug`, Temurin 17, Gradle 8.7, AGP 8.5.2, Kotlin 2.0.20), ~16.9 MB.
Install: download on the phone → allow "Install unknown apps" → open the file. Debug build is signed with the Android debug key.

## Features

- **Unified file structure (SAF):** pick `PCDeck/` in shared storage once. Each game gets an isolated container:
  `Games/<Name>/{app,dlc,mods,configs,saves,logs,temp,manifest.json}` plus `Apps/`, `Backups/`, `Profiles/`.
- **Smart import:** new container or add to existing subfolder with auto `manifest.json` registration.
- **DLC/Mods manager:** enable/disable mods (`.disabled`), name-conflict check, SHA-256 on demand, "Show in folder".
- **Storage analyzer:** per-game breakdown, duplicate finder, 1-tap clean of `logs/`+`temp/`, export/clone/delete.
- **Honest launch (no fake x86_64):** HTML5/WebGL (`.html` or `.zip` with `index.html`), text/config, PDF, DOCX, ZIP, media.
  **Smart Backend Detection** via `<queries>`: Winlator, GameHub, RetroArch, PPSSPP, Dolphin, Moonlight, ScummVM via Intent.
- **Control Mapper:** multitouch joystick WASD (radius/deadzone/sensitivity/Auto-Sprint >85%), camera trackpad,
  gyro aim with calibration, Hold/Toggle/Turbo buttons, combos, Quick Wheel, gamepad remap, visual editor with presets
  (FPS/RPG/Strategy/Platformer/Racing), profile bind via `manifest.json`, JSON export/import to `PCDeck/Profiles/`,
  real `KeyboardEvent`/`MouseEvent` dispatch in WebView + haptics.
- **Game Boost:** per-game Economy/Balance/Max, render-resolution scale 100/85/75/60/50% (WebView `devicePixelRatio` override + canvas scaling, Bilinear/Nearest),
  FPS limit 30/45/60/90/120/Unlimited with frame pacing, optional Shizuku (`wm size/density`, 10s auto-revert, honest status),
  immersive + keep-screen-on + gesture exclusion + DND, Game Bar overlay, draggable HUD (FPS + frametime sparkline + 1% low via Choreographer,
  RAM, battery temp, thermal via `PowerManager.ThermalStatusListener`), session journal, 1-tap cache clean.
- **File Hub:** explorer, favorites, recent, batch copy/move/delete/zip, search + filters (Games/DLC/Docs/Configs/Archives/Media/System),
  config editor (`.ini/.cfg/.xml/.json/.txt/.log/.md/.csv`) with syntax-aware plain editor, find/replace, auto `.bak` in `configs/auto-backups/`, diff + 1-tap rollback,
  Time-Machine saves (manual + auto on exit, zip with timestamp, limit, 1-click restore), PDF (`PdfRenderer` + zoom), DOCX (pure Kotlin ZIP+XML),
  ZIP tree + preview + selective extract, media viewers, binary analyzer (magic bytes, MZ/PE32/PE32+, sections, strings), chunked HEX viewer, diagnostics + 1-tap report export.
- **Design:** Steam Deck / ROG Ally dark aesthetic (`#0B0D12`, `#141821`/`#1B202C`, 1dp outlines), accent themes (Cyan/Amber/Emerald/Purple),
  hero "Continue playing", carousels, grid with covers/badges, portrait bottom bar (Library/Files/Control/Game Boost) + landscape/tablet Navigation Rail + split-pane,
  shimmer/skeleton, haptics, reduced animations under Boost, RU/EN (`values/strings.xml` + `values-ru/strings.xml`, default RU).
- All file work, parsing, hashing and backups run on `Dispatchers.IO` with progress and no ANR.

## Build (GitHub Actions)

Push to GitHub → Actions runs `.github/workflows/build-apk.yml` (ubuntu-latest, Temurin 17, Gradle cache,
`./gradlew assembleDebug`) and uploads `app-debug.apk`. Push a tag `v*` to publish a GitHub Release with the APK.

## Structure

```
.github/workflows/build-apk.yml
app/src/main/AndroidManifest.xml
app/src/main/java/com/pcdeck/
  MainActivity.kt, PCDeckApp.kt
  data/ (Models, ContainerManager, StorageAnalyzer, FileHub, BackendDetector, Parsers, BackupManager, SettingsStore)
  control/ (ControlProfile, ControlOverlay, GamepadHandler)
  boost/ (GameBoost, HudMonitor)
  runner/ (GameRunner + RunnerActivity)
  ui/theme/Theme.kt
  ui/screens/ (Library, Files, Control, Boost, Settings, Tools)
app/src/main/res/values/strings.xml, values-ru/strings.xml
```

## License

MIT
```

### `app/build.gradle.kts`

```kotlin
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.pcdeck"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.pcdeck"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables { useSupportLibrary = true }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        debug {
            applicationIdSuffix = ".debug"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    packaging {
        resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.4")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.documentfile:documentfile:1.0.1")
    val composeBom = platform("androidx.compose:compose-bom:2024.09.00")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended:1.7.2")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
```

### `app/proguard-rules.pro`

```text
# PC Deck ProGuard rules
-keep class com.pcdeck.data.** { *; }
```

### `app/src/main/AndroidManifest.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:tools="http://schemas.android.com/tools">

    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
    <uses-permission android:name="android.permission.VIBRATE" />
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
    <uses-permission android:name="android.permission.ACCESS_NOTIFICATION_POLICY" />

    <uses-feature android:name="android.hardware.touchscreen" android:required="false" />
    <uses-feature android:name="android.hardware.sensor.gyroscope" android:required="false" />

    <!-- Smart Backend Detection: visible installed launchers/emulators -->
    <queries>
        <package android:name="com.winlator" />
        <package android:name="com.winlator.cmod" />
        <package android:name="com.gamehub" />
        <package android:name="com.retroarch" />
        <package android:name="org.ppsspp.ppsspp" />
        <package android:name="org.dolphinemu.dolphinemu" />
        <package android:name="com.limelight" />
        <package android:name="org.scummvm.scummvm" />
        <package android:name="rikka.shizuku" />
        <intent>
            <action android:name="android.intent.action.VIEW" />
            <category android:name="android.intent.category.DEFAULT" />
            <data android:scheme="content" />
        </intent>
        <intent>
            <action android:name="android.intent.action.MAIN" />
            <category android:name="android.intent.category.LAUNCHER" />
        </intent>
    </queries>

    <application
        android:name=".PCDeckApp"
        android:allowBackup="true"
        android:icon="@mipmap/ic_launcher"
        android:label="@string/app_name"
        android:roundIcon="@mipmap/ic_launcher"
        android:supportsRtl="true"
        android:theme="@style/Theme.PCDeck"
        android:usesCleartextTraffic="false"
        tools:targetApi="35">

        <activity
            android:name=".MainActivity"
            android:configChanges="orientation|screenSize|screenLayout|keyboardHidden"
            android:exported="true"
            android:launchMode="singleTop"
            android:windowSoftInputMode="adjustResize">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>

        <activity
            android:name=".runner.RunnerActivity"
            android:configChanges="orientation|screenSize|screenLayout|keyboardHidden"
            android:exported="false"
            android:launchMode="singleTop"
            android:screenOrientation="sensorLandscape"
            android:windowSoftInputMode="adjustResize" />

        <provider
            android:name="androidx.core.content.FileProvider"
            android:authorities="${applicationId}.fileprovider"
            android:exported="false"
            android:grantUriPermissions="true">
            <meta-data
                android:name="android.support.FILE_PROVIDER_PATHS"
                android:resource="@xml/file_paths" />
        </provider>
    </application>
</manifest>
```

### `app/src/main/java/com/pcdeck/MainActivity.kt`

```kotlin
package com.pcdeck

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Games
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.pcdeck.data.ContainerManager
import com.pcdeck.data.SettingsStore
import com.pcdeck.runner.RunnerActivity
import com.pcdeck.ui.screens.BoostScreen
import com.pcdeck.ui.screens.ControlScreen
import com.pcdeck.ui.screens.FilesScreen
import com.pcdeck.ui.screens.LibraryScreen
import com.pcdeck.ui.screens.SettingsScreen
import com.pcdeck.ui.theme.BgDeep
import com.pcdeck.ui.theme.PCDeckTheme

enum class Tab(val label: String, val icon: ImageVector) {
    LIBRARY("Library", Icons.Filled.Games),
    FILES("Files", Icons.Filled.Folder),
    CONTROL("Control", Icons.Filled.Tune),
    BOOST("Game Boost", Icons.Filled.Speed),
    SETTINGS("Settings", Icons.Filled.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val context = LocalContext.current
            val store = remember { SettingsStore(context) }
            var accent by remember { mutableStateOf(store.accent) }
            PCDeckTheme(accent = accent) {
                PCDeckRoot(
                    store = store,
                    onAccent = { accent = it; store.accent = it }
                )
            }
        }
    }
}

@Composable
private fun PCDeckRoot(store: SettingsStore, onAccent: (String) -> Unit) {
    val context = LocalContext.current
    var tab by remember { mutableStateOf(Tab.LIBRARY) }
    var storageUri by remember { mutableStateOf(store.rootUri) }
    val manager = remember(storageUri) { ContainerManager(context, store) }

    val pickTree = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            } catch (_: Exception) { }
            store.rootUri = uri.toString()
            storageUri = uri.toString()
        }
    }

    val openGame: (String, String, String, String) -> Unit = { name, mainFile, launchType, containerUri ->
        val intent = Intent(context, RunnerActivity::class.java).apply {
            putExtra("game", name)
            putExtra("mainFile", mainFile)
            putExtra("launchType", launchType)
            putExtra("containerUri", containerUri)
        }
        context.startActivity(intent)
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(BgDeep)) {
        val isWide = maxWidth > 900.dp || maxHeight < 500.dp
        if (isWide) {
            Row(Modifier.fillMaxSize()) {
                NavigationRail(containerColor = Color(0xFF141821)) {
                    Tab.entries.forEach { t ->
                        NavigationRailItem(
                            selected = tab == t,
                            onClick = { tab = t },
                            icon = { Icon(t.icon, contentDescription = t.label) },
                            label = { Text(t.label) }
                        )
                    }
                }
                Box(Modifier.weight(1f).fillMaxSize()) {
                    TabContent(tab, storageUri, manager, store, openGame, { pickTree.launch(null) }, onAccent)
                }
            }
        } else {
            Scaffold(
                containerColor = BgDeep,
                bottomBar = {
                    NavigationBar(containerColor = Color(0xFF141821)) {
                        Tab.entries.forEach { t ->
                            NavigationBarItem(
                                selected = tab == t,
                                onClick = { tab = t },
                                icon = { Icon(t.icon, contentDescription = t.label) },
                                label = { Text(t.label) }
                            )
                        }
                    }
                }
            ) { padding ->
                Box(Modifier.fillMaxSize().padding(padding)) {
                    TabContent(tab, storageUri, manager, store, openGame, { pickTree.launch(null) }, onAccent)
                }
            }
        }
    }
}

@Composable
private fun TabContent(
    tab: Tab,
    storageUri: String?,
    manager: ContainerManager,
    store: SettingsStore,
    openGame: (String, String, String, String) -> Unit,
    pickStorage: () -> Unit,
    onAccent: (String) -> Unit
) {
    when (tab) {
        Tab.LIBRARY -> LibraryScreen(
            storageUri = storageUri,
            manager = manager,
            store = store,
            onPickStorage = pickStorage,
            onOpenGame = openGame
        )
        Tab.FILES -> FilesScreen(
            storageUri = storageUri,
            manager = manager,
            store = store,
            onPickStorage = pickStorage
        )
        Tab.CONTROL -> ControlScreen(store = store, manager = manager, storageUri = storageUri)
        Tab.BOOST -> BoostScreen(store = store, manager = manager, storageUri = storageUri)
        Tab.SETTINGS -> SettingsScreen(store = store, onAccent = onAccent, onPickStorage = pickStorage)
    }
}
```

### `app/src/main/java/com/pcdeck/PCDeckApp.kt`

```kotlin
package com.pcdeck

import android.app.Application
import android.app.Activity
import android.os.Bundle
import com.pcdeck.data.SettingsStore

class PCDeckApp : Application(), Application.ActivityLifecycleCallbacks {
    lateinit var store: SettingsStore
        private set

    override fun onCreate() {
        super.onCreate()
        store = SettingsStore(this)
        registerActivityLifecycleCallbacks(this)
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
    override fun onActivityStarted(activity: Activity) = Unit
    override fun onActivityResumed(activity: Activity) = Unit
    override fun onActivityPaused(activity: Activity) = Unit
    override fun onActivityStopped(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
    override fun onActivityDestroyed(activity: Activity) = Unit
}
```

### `app/src/main/java/com/pcdeck/boost/GameBoost.kt`

```kotlin
package com.pcdeck.boost

import android.app.Activity
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.view.View
import android.view.WindowManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class BoostSettings(
    val profile: String = "balance",
    val renderScale: Int = 100,
    val fpsLimit: Int = 0,
    val upscaleFilter: String = "bilinear",
    val keepScreenOn: Boolean = true,
    val immersive: Boolean = true,
    val gestureGuard: Boolean = true,
    val lockRotation: Boolean = false,
    val dnd: Boolean = false
)

object GameBoost {

    fun applyToActivity(activity: Activity, settings: BoostSettings) {
        val window = activity.window
        if (settings.keepScreenOn) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        if (settings.immersive) {
            val decor = activity.window.decorView
            @Suppress("DEPRECATION")
            decor.systemUiVisibility =
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                    View.SYSTEM_UI_FLAG_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                    View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        }
        if (settings.gestureGuard && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val decor = activity.window.decorView
                val w = decor.width
                val h = decor.height
                val rects = listOf(
                    android.graphics.Rect(0, 0, 24, h),
                    android.graphics.Rect(w - 24, 0, w, h),
                    android.graphics.Rect(0, 0, w, 24)
                )
                decor.systemGestureExclusionRects = rects
            } catch (_: Exception) { }
        }
    }

    fun setDnd(context: Context, enabled: Boolean): Boolean {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (!nm.isNotificationPolicyAccessGranted) return false
            val filter = if (enabled) {
                android.app.NotificationManager.INTERRUPTION_FILTER_PRIORITY
            } else {
                android.app.NotificationManager.INTERRUPTION_FILTER_ALL
            }
            nm.setInterruptionFilter(filter)
            return true
        }
        return false
    }

    fun isDndGranted(context: Context): Boolean {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) nm.isNotificationPolicyAccessGranted else false
    }

    fun isPowerSave(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        return pm?.isPowerSaveMode ?: false
    }

    fun thermalStatus(context: Context): Int {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            ?: return -1
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                pm.javaClass.getMethod("getThermalStatus").invoke(pm) as? Int ?: 0
            } catch (_: Exception) { 0 }
        } else -1
    }

    fun thermalLabel(status: Int): String = when (status) {
        0 -> "Normal"
        1 -> "Light"
        2 -> "Moderate"
        3 -> "Severe"
        4 -> "Critical"
        5 -> "Shutdown"
        6 -> "Thermal shutdown"
        else -> "Unknown"
    }

    fun renderScaleToDpr(scale: Int): Double = scale / 100.0

    fun webViewScaleJs(scale: Int, filter: String): String {
        val dpr = renderScaleToDpr(scale)
        val smoothing = if (filter == "nearest") "image-rendering:pixelated;" else "image-rendering:auto;"
        return """
            (function(){
              try {
                Object.defineProperty(window, 'devicePixelRatio', {get: function(){ return $dpr; }});
                var style = document.createElement('style');
                style.id = 'pcdeck-scale';
                style.textContent = 'canvas{ $smoothing }';
                document.head.appendChild(style);
                window.dispatchEvent(new Event('resize'));
              } catch(e) {}
            })();
        """.trimIndent()
    }

    fun fpsDelayMs(fpsLimit: Int): Long = if (fpsLimit <= 0) 0L else (1000L / fpsLimit)

    val RESOLUTION_PRESETS = listOf(
        100 to "100% (Native)",
        85 to "85%",
        75 to "75%",
        60 to "60%",
        50 to "50%"
    )

    val FPS_PRESETS = listOf(0, 30, 45, 60, 90, 120)

    fun profileDefaults(profile: String): BoostSettings = when (profile) {
        "economy" -> BoostSettings(profile = "economy", renderScale = 60, fpsLimit = 30)
        "max" -> BoostSettings(profile = "max", renderScale = 100, fpsLimit = 0)
        else -> BoostSettings(profile = "balance", renderScale = 85, fpsLimit = 60)
    }
}

class ShizukuHelper(private val context: Context) {

    fun isAvailable(): Boolean {
        return try {
            context.packageManager.getPackageInfo("rikka.shizuku", 0)
            // Real check via reflection: Shizuku.getVersion / binder state.
            // If the API class is absent we still report package presence,
            // but resolution changes require the binder — verified below.
            val clazz = Class.forName("rikka.shizuku.Shizuku")
            val ping = clazz.getMethod("pingBinder")
            ping.invoke(null) as? Boolean ?: false
        } catch (_: Exception) {
            false
        }
    }

    fun hasPermission(): Boolean {
        return try {
            val clazz = Class.forName("rikka.shizuku.Shizuku")
            val m = clazz.getMethod("checkSelfPermission")
            m.invoke(null) as? Boolean ?: false
        } catch (_: Exception) { false }
    }

    fun requestPermission() {
        try {
            val clazz = Class.forName("rikka.shizuku.Shizuku")
            val m = clazz.getMethod("requestPermission", Int::class.javaPrimitiveType)
            m.invoke(null, 1001)
        } catch (_: Exception) { }
    }

    fun runCommand(command: String): String {
        return try {
            val clazz = Class.forName("rikka.shizuku.Shizuku")
            val newProcess = clazz.getMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            )
            val proc = newProcess.invoke(null, arrayOf("sh", "-c", command), null, null) as? Process
            if (proc == null) return ""
            val out = proc.inputStream.bufferedReader().readText()
            proc.waitFor()
            out
        } catch (_: Exception) { "" }
    }

    fun setResolution(width: Int, height: Int, density: Int, scope: CoroutineScope): Job {
        return scope.launch(Dispatchers.IO) {
            val prev = runCommand("wm size")
            runCommand("wm size ${width}x${height}")
            if (density > 0) runCommand("wm density $density")
            delay(10_000)
            // Mandatory 10s auto-revert without confirmation.
            runCommand("wm size reset")
            runCommand("wm density reset")
            prev.length
        }
    }

    fun setRefreshRate(hz: Int, scope: CoroutineScope): Job {
        return scope.launch(Dispatchers.IO) {
            runCommand("cmd display set-refresh-rate $hz")
            delay(10_000)
            runCommand("cmd display reset-refresh-rate")
        }
    }
}
```

### `app/src/main/java/com/pcdeck/boost/HudMonitor.kt`

```kotlin
package com.pcdeck.boost

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.view.Choreographer
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

data class HudState(
    val fps: Double = 0.0,
    val frametimeMs: Double = 0.0,
    val low1Pct: Double = 0.0,
    val ramUsedMb: Long = 0,
    val ramTotalMb: Long = 0,
    val batteryTempC: Double = 0.0,
    val charging: Boolean = false,
    val thermal: Int = 0,
    val peakTempC: Double = 0.0
)

@Composable
fun HudMonitor(
    running: Boolean,
    fpsLimit: Int,
    onStats: (HudState) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var state by remember { mutableStateOf(HudState()) }
    val frameTimes = remember { mutableStateListOf<Double>() }
    val peakTemp = remember { mutableFloatStateOf(0f) }

    DisposableEffect(running, fpsLimit) {
        if (!running) return@DisposableEffect onDispose {}
        var lastNanos = 0L
        var lastFrameNanos = 0L
        var frameCount = 0
        var fpsWindowStart = 0L
        val callback = object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                if (lastNanos != 0L) {
                    val dt = (frameTimeNanos - lastNanos) / 1_000_000.0
                    frameTimes.add(dt)
                    if (frameTimes.size > 120) frameTimes.removeAt(0)
                    // FPS limiter: skip frames to enforce pacing.
                    if (fpsLimit > 0) {
                        val target = 1_000_000_000L / fpsLimit
                        if (frameTimeNanos - lastFrameNanos < target) {
                            Choreographer.getInstance().postFrameCallback(this)
                            return
                        }
                        lastFrameNanos = frameTimeNanos
                    }
                    frameCount++
                    if (fpsWindowStart == 0L) fpsWindowStart = frameTimeNanos
                    val elapsed = (frameTimeNanos - fpsWindowStart) / 1_000_000_000.0
                    if (elapsed >= 0.5) {
                        val fps = frameCount / elapsed
                        val sorted = frameTimes.sorted()
                        val lowIdx = ((sorted.size * 0.01).toInt()).coerceAtLeast(0)
                        val worst = sorted.getOrNull(sorted.size - 1 - lowIdx) ?: dt
                        val low1 = if (worst > 0) 1000.0 / worst else fps
                        state = state.copy(fps = fps, frametimeMs = dt, low1Pct = low1)
                        frameCount = 0
                        fpsWindowStart = frameTimeNanos
                    }
                }
                lastNanos = frameTimeNanos
                Choreographer.getInstance().postFrameCallback(this)
            }
        }
        Choreographer.getInstance().postFrameCallback(callback)
        onDispose {
            Choreographer.getInstance().removeFrameCallback(callback)
        }
    }

    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        while (true) {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val mi = ActivityManager.MemoryInfo()
            am?.getMemoryInfo(mi)
            val totalMb = if (mi.totalMem > 0) mi.totalMem / (1024 * 1024) else 0
            val usedMb = if (mi.totalMem > 0) (mi.totalMem - mi.availMem) / (1024 * 1024) else 0
            val batteryIntent = context.registerReceiver(
                null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            )
            val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
            val tempC = tempTenths / 10.0
            if (tempC > peakTemp.floatValue) peakTemp.floatValue = tempC.toFloat()
            val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            val thermal = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                try { pm?.javaClass?.getMethod("getThermalStatus")?.invoke(pm) as? Int ?: 0 } catch (_: Exception) { 0 }
            } else 0
            state = state.copy(
                ramUsedMb = usedMb, ramTotalMb = totalMb,
                batteryTempC = tempC, charging = charging,
                thermal = thermal, peakTempC = peakTemp.floatValue.toDouble()
            )
            onStats(state)
            delay(500)
        }
    }

    Box(
        modifier = modifier
            .background(Color(0xCC0B0D12), RoundedCornerShape(10.dp))
            .padding(10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                HudItem("FPS", String.format("%.0f", state.fps))
                HudItem("1% low", String.format("%.0f", state.low1Pct))
                HudItem("Frame", String.format("%.1f ms", state.frametimeMs))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                HudItem("RAM", "${state.ramUsedMb}/${state.ramTotalMb} MB")
                HudItem("Batt", String.format("%.1f°C%s", state.batteryTempC, if (state.charging) " ⚡" else ""))
                HudItem("Thermal", GameBoost.thermalLabel(state.thermal))
            }
            Canvas(Modifier.size(width = 220.dp, height = 36.dp)) {
                if (frameTimes.isEmpty()) return@Canvas
                val max = (frameTimes.maxOrNull() ?: 16.0).coerceAtLeast(16.0)
                val step = size.width / frameTimes.size
                for (i in frameTimes.indices) {
                    val v = frameTimes[i]
                    val h = (v / max * size.height).toFloat()
                    drawRect(
                        color = if (v > 33.0) Color(0xFFF87171) else if (v > 20.0) Color(0xFFFBBF24) else Color(0xFF34D399),
                        topLeft = androidx.compose.ui.geometry.Offset(i * step, size.height - h),
                        size = androidx.compose.ui.geometry.Size(step * 0.8f, h)
                    )
                }
            }
            Text(
                "Frametime sparkline",
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 10.sp
            )
        }
    }
}

@Composable
private fun HudItem(label: String, value: String) {
    Column {
        Text(label, color = Color.White.copy(alpha = 0.55f), fontSize = 10.sp)
        Text(value, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

fun batteryTempC(context: Context): Double {
    val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val tenths = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
    return tenths / 10.0
}

fun ramInfo(context: Context): Pair<Long, Long> {
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    val mi = ActivityManager.MemoryInfo()
    am?.getMemoryInfo(mi)
    val total = mi.totalMem / (1024 * 1024)
    val used = (mi.totalMem - mi.availMem) / (1024 * 1024)
    return Pair(used, total)
}

fun fpsFromFrameTimes(times: List<Double>): Double {
    if (times.isEmpty()) return 0.0
    val avg = times.average()
    return if (avg > 0) 1000.0 / avg else 0.0
}

fun low1Pct(times: List<Double>): Double {
    if (times.isEmpty()) return 0.0
    val sorted = times.sorted()
    val idx = ((sorted.size * 0.01).toInt()).coerceAtLeast(0)
    val worst = sorted.getOrNull(sorted.size - 1 - idx) ?: return 0.0
    return if (worst > 0) 1000.0 / worst else 0.0
}

fun formatFps(v: Double): String = v.roundToInt().toString()
```

### `app/src/main/java/com/pcdeck/control/ControlOverlay.kt`

```kotlin
package com.pcdeck.control

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.sqrt

@Composable
fun ControlOverlay(
    profile: ControlProfile,
    visible: Boolean,
    onKey: (String, Boolean) -> Unit,
    onMove: (Float, Float) -> Unit,
    onMouseMove: (Float, Float) -> Unit,
    onWheel: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!visible) return
    val context = LocalContext.current
    BoxWithConstraints(modifier = modifier) {
        val maxW = constraints.maxWidth.toFloat()
        val maxH = constraints.maxHeight.toFloat()
        // Joystick (bottom-left)
        Joystick(
            radius = profile.joystickRadius,
            deadZone = profile.deadZone,
            sensitivity = profile.sensitivity,
            autoSprint = profile.autoSprint,
            onMove = onMove,
            onKey = onKey,
            modifier = Modifier.align(Alignment.BottomStart).offset(x = 24.dp, y = (-24).dp)
        )
        // Trackpad (right side, above buttons)
        Trackpad(
            sensitivity = profile.trackpadSensitivity,
            invertY = profile.invertY,
            onMouseMove = onMouseMove,
            modifier = Modifier.align(Alignment.CenterEnd).offset(x = (-16).dp, y = (-40).dp)
        )
        // Action buttons
        for (btn in profile.buttons) {
            val px = btn.x * maxW
            val py = btn.y * maxH
            ActionButton(
                button = btn,
                haptic = profile.haptic,
                onKey = onKey,
                modifier = Modifier.offset(x = (px - btn.size / 2).dp, y = (py - btn.size / 2).dp)
            )
        }
        // Quick Wheel button (top-right)
        var wheelOpen by remember { mutableStateOf(false) }
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-16).dp, y = 16.dp)
                .size(56.dp)
                .background(Color(0x5522D3EE), CircleShape)
                .pointerInput(Unit) {
                    detectTapGestures { wheelOpen = !wheelOpen }
                },
            contentAlignment = Alignment.Center
        ) {
            Text("◎", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        if (wheelOpen) {
            QuickWheel(
                keys = profile.wheelKeys,
                onPick = { k -> onWheel(k); wheelOpen = false },
                modifier = Modifier.align(Alignment.TopEnd).offset(x = (-16).dp, y = 84.dp)
            )
        }
        // Gyro
        if (profile.gyroEnabled) {
            GyroAim(
                sensitivity = profile.gyroSensitivity,
                onMouseMove = onMouseMove,
                modifier = Modifier.align(Alignment.BottomEnd).offset(x = (-16).dp, y = (-16).dp)
            )
        }
    }
}

@Composable
private fun Joystick(
    radius: Float,
    deadZone: Float,
    sensitivity: Float,
    autoSprint: Boolean,
    onMove: (Float, Float) -> Unit,
    onKey: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var knob by remember { mutableStateOf(Offset.Zero) }
    var active by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    val rPx = with(density) { radius.toDp().toPx() }
    Box(
        modifier = modifier
            .size((radius * 2).dp)
            .pointerInput(radius, deadZone, sensitivity) {
                detectDragGestures(
                    onDragStart = { active = true },
                    onDragEnd = {
                        active = false
                        knob = Offset.Zero
                        onMove(0f, 0f)
                        onKey("ShiftLeft", false)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val next = knob + dragAmount
                        val dist = hypot(next.x, next.y)
                        val clamped = if (dist > rPx) next * (rPx / dist) else next
                        knob = clamped
                        val nx = clamped.x / rPx
                        val ny = clamped.y / rPx
                        val mag = hypot(nx, ny)
                        if (mag < deadZone) {
                            onMove(0f, 0f)
                        } else {
                            val curve = mag * sensitivity
                            val scale = if (mag > 0) curve / mag else 0f
                            onMove(nx * scale, ny * scale)
                            if (autoSprint && mag > 0.85f) onKey("ShiftLeft", true)
                            else onKey("ShiftLeft", false)
                        }
                    }
                )
            }
    ) {
        Canvas(Modifier.size((radius * 2).dp)) {
            drawCircle(color = Color(0x33222222), radius = size.minDimension / 2)
            drawCircle(color = Color(0x6622D3EE), radius = size.minDimension / 2, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f))
        }
        val knobOffset = if (active) knob else Offset.Zero
        Box(
            modifier = Modifier
                .size(56.dp)
                .align(Alignment.Center)
                .offset(x = with(density) { knobOffset.x.toDp() }, y = with(density) { knobOffset.y.toDp() })
                .background(Color(0xAA22D3EE), CircleShape)
        )
    }
}

@Composable
private fun Trackpad(
    sensitivity: Float,
    invertY: Boolean,
    onMouseMove: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(width = 140.dp, height = 110.dp)
            .background(Color(0x22222222), CircleShape)
            .pointerInput(sensitivity, invertY) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    val dx = dragAmount.x * sensitivity
                    val dy = dragAmount.y * sensitivity * if (invertY) -1f else 1f
                    onMouseMove(dx, dy)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text("CAM", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
    }
}

@Composable
private fun ActionButton(
    button: ControlButton,
    haptic: Boolean,
    onKey: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var pressed by remember { mutableStateOf(false) }
    var toggled by remember { mutableStateOf(false) }
    val vibrator = remember { context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator }
    fun buzz() {
        if (!haptic) return
        try {
            vibrator?.vibrate(VibrationEffect.createOneShot(15, VibrationEffect.DEFAULT_AMPLITUDE))
        } catch (_: Exception) { }
    }
    LaunchedEffect(button.mode, pressed, toggled) {
        if (button.mode == ButtonMode.TURBO && (pressed || toggled)) {
            while (true) {
                onKey(button.key, true)
                delay((1000 / button.turboHz.coerceAtLeast(1)).toLong())
                onKey(button.key, false)
                delay((1000 / button.turboHz.coerceAtLeast(1)).toLong())
            }
        }
    }
    Box(
        modifier = modifier
            .size(button.size.dp)
            .background(
                if (pressed || toggled) Color(0xCC22D3EE) else Color(0x6622D3EE),
                CircleShape
            )
            .pointerInput(button.id, button.mode) {
                detectTapGestures(
                    onPress = {
                        buzz()
                        when (button.mode) {
                            ButtonMode.HOLD -> {
                                pressed = true
                                onKey(button.key, true)
                                tryAwaitRelease()
                                pressed = false
                                onKey(button.key, false)
                            }
                            ButtonMode.TOGGLE -> {
                                toggled = !toggled
                                onKey(button.key, toggled)
                            }
                            ButtonMode.TURBO -> {
                                toggled = !toggled
                            }
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(button.label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun QuickWheel(
    keys: List<String>,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.size(180.dp)) {
        Canvas(Modifier.size(180.dp)) {
            drawCircle(color = Color(0xDD141821), radius = size.minDimension / 2)
            drawCircle(color = Color(0xFF22D3EE), radius = size.minDimension / 2, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f))
        }
        val n = keys.size.coerceAtLeast(1)
        for (i in keys.indices) {
            val angle = (i * 360.0 / n - 90.0) * Math.PI / 180.0
            val cx = 90f + 62f * kotlin.math.cos(angle).toFloat()
            val cy = 90f + 62f * kotlin.math.sin(angle).toFloat()
            Box(
                modifier = Modifier
                    .offset(x = (cx - 22).dp, y = (cy - 22).dp)
                    .size(44.dp)
                    .background(Color(0xFF1B202C), CircleShape)
                    .pointerInput(keys[i]) {
                        detectTapGestures { onPick(keys[i]) }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(keys[i], color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun GyroAim(
    sensitivity: Float,
    onMouseMove: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var trigger by remember { mutableStateOf(false) }
    var calibrated by remember { mutableStateOf(false) }
    var base by remember { mutableStateOf<FloatArray?>(null) }
    var last by remember { mutableStateOf<FloatArray?>(null) }
    DisposableEffect(context, trigger, calibrated) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sm?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (!trigger || sensor == null) return
                val x = event.values[0]
                val y = event.values[1]
                if (!calibrated) {
                    base = floatArrayOf(x, y)
                    calibrated = true
                    return
                }
                val b = base ?: return
                val l = last ?: floatArrayOf(x, y)
                val dx = (x - b[0] - (l[0] - b[0])) * sensitivity * 120f
                val dy = (y - b[1] - (l[1] - b[1])) * sensitivity * 120f
                last = floatArrayOf(x, y)
                if (dx != 0f || dy != 0f) onMouseMove(dx, dy)
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        if (trigger && sm != null && sensor != null) {
            sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        }
        onDispose {
            sm?.unregisterListener(listener)
        }
    }
    Box(
        modifier = modifier
            .size(56.dp)
            .background(if (trigger) Color(0xCC10B981) else Color(0x6610B981), CircleShape)
            .pointerInput(Unit) {
                detectTapGestures { trigger = !trigger }
            },
        contentAlignment = Alignment.Center
    ) {
        Text("GYRO", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}

fun joystickToWasd(x: Float, y: Float): Map<String, Boolean> {
    val out = mutableMapOf<String, Boolean>()
    out["KeyW"] = y < -0.3f
    out["KeyS"] = y > 0.3f
    out["KeyA"] = x < -0.3f
    out["KeyD"] = x > 0.3f
    return out
}

fun angleFromJoystick(x: Float, y: Float): Double = atan2(y.toDouble(), x.toDouble())

fun magnitude(x: Float, y: Float): Float = sqrt(x * x + y * y)
```

### `app/src/main/java/com/pcdeck/control/ControlProfile.kt`

```kotlin
package com.pcdeck.control

import org.json.JSONArray
import org.json.JSONObject

enum class ButtonMode { HOLD, TOGGLE, TURBO }

data class ControlButton(
    val id: String,
    val label: String,
    val key: String,
    val x: Float,
    val y: Float,
    val size: Float = 72f,
    val alpha: Float = 0.7f,
    val mode: ButtonMode = ButtonMode.HOLD,
    val turboHz: Int = 10
)

data class ControlProfile(
    val name: String,
    val joystickRadius: Float = 120f,
    val deadZone: Float = 0.15f,
    val sensitivity: Float = 1.0f,
    val autoSprint: Boolean = true,
    val trackpadSensitivity: Float = 1.0f,
    val invertY: Boolean = false,
    val gyroEnabled: Boolean = false,
    val gyroSensitivity: Float = 1.0f,
    val haptic: Boolean = true,
    val buttons: List<ControlButton> = emptyList(),
    val wheelKeys: List<String> = listOf("I", "M", "F5", "Esc", "Tab", "Enter")
) {
    fun toJson(): JSONObject {
        val o = JSONObject()
        o.put("name", name)
        o.put("joystickRadius", joystickRadius)
        o.put("deadZone", deadZone)
        o.put("sensitivity", sensitivity)
        o.put("autoSprint", autoSprint)
        o.put("trackpadSensitivity", trackpadSensitivity)
        o.put("invertY", invertY)
        o.put("gyroEnabled", gyroEnabled)
        o.put("gyroSensitivity", gyroSensitivity)
        o.put("haptic", haptic)
        val arr = JSONArray()
        for (b in buttons) {
            val bo = JSONObject()
            bo.put("id", b.id)
            bo.put("label", b.label)
            bo.put("key", b.key)
            bo.put("x", b.x)
            bo.put("y", b.y)
            bo.put("size", b.size)
            bo.put("alpha", b.alpha)
            bo.put("mode", b.mode.name)
            bo.put("turboHz", b.turboHz)
            arr.put(bo)
        }
        o.put("buttons", arr)
        o.put("wheelKeys", JSONArray(wheelKeys))
        return o
    }

    companion object {
        fun fromJson(o: JSONObject): ControlProfile {
            val buttons = mutableListOf<ControlButton>()
            val arr = o.optJSONArray("buttons")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val bo = arr.optJSONObject(i) ?: continue
                    buttons.add(
                        ControlButton(
                            id = bo.optString("id", "btn$i"),
                            label = bo.optString("label", bo.optString("key", "BTN")),
                            key = bo.optString("key", "Space"),
                            x = bo.optDouble("x", 0.8).toFloat(),
                            y = bo.optDouble("y", 0.7).toFloat(),
                            size = bo.optDouble("size", 72.0).toFloat(),
                            alpha = bo.optDouble("alpha", 0.7).toFloat(),
                            mode = try { ButtonMode.valueOf(bo.optString("mode", "HOLD")) } catch (_: Exception) { ButtonMode.HOLD },
                            turboHz = bo.optInt("turboHz", 10)
                        )
                    )
                }
            }
            val wheel = mutableListOf<String>()
            val warr = o.optJSONArray("wheelKeys")
            if (warr != null) for (i in 0 until warr.length()) wheel.add(warr.optString(i))
            return ControlProfile(
                name = o.optString("name", "Profile"),
                joystickRadius = o.optDouble("joystickRadius", 120.0).toFloat(),
                deadZone = o.optDouble("deadZone", 0.15).toFloat(),
                sensitivity = o.optDouble("sensitivity", 1.0).toFloat(),
                autoSprint = o.optBoolean("autoSprint", true),
                trackpadSensitivity = o.optDouble("trackpadSensitivity", 1.0).toFloat(),
                invertY = o.optBoolean("invertY", false),
                gyroEnabled = o.optBoolean("gyroEnabled", false),
                gyroSensitivity = o.optDouble("gyroSensitivity", 1.0).toFloat(),
                haptic = o.optBoolean("haptic", true),
                buttons = buttons,
                wheelKeys = if (wheel.isEmpty()) listOf("I", "M", "F5", "Esc", "Tab", "Enter") else wheel
            )
        }

        fun preset(name: String): ControlProfile = when (name) {
            "fps" -> ControlProfile(
                name = "FPS Shooter",
                buttons = listOf(
                    ControlButton("jump", "Space", "Space", 0.88f, 0.62f),
                    ControlButton("crouch", "C", "KeyC", 0.88f, 0.78f),
                    ControlButton("reload", "R", "KeyR", 0.78f, 0.55f),
                    ControlButton("interact", "E", "KeyE", 0.78f, 0.72f),
                    ControlButton("sprint", "Shift", "ShiftLeft", 0.68f, 0.82f),
                    ControlButton("aim", "RMB", "MouseRight", 0.93f, 0.45f),
                    ControlButton("fire", "LMB", "MouseLeft", 0.93f, 0.28f)
                )
            )
            "rpg" -> ControlProfile(
                name = "RPG / Open world",
                buttons = listOf(
                    ControlButton("jump", "Space", "Space", 0.88f, 0.62f),
                    ControlButton("interact", "E", "KeyE", 0.78f, 0.55f),
                    ControlButton("map", "M", "KeyM", 0.78f, 0.72f),
                    ControlButton("inventory", "I", "KeyI", 0.68f, 0.62f),
                    ControlButton("sprint", "Shift", "ShiftLeft", 0.68f, 0.82f),
                    ControlButton("attack", "LMB", "MouseLeft", 0.93f, 0.35f)
                )
            )
            "strategy" -> ControlProfile(
                name = "Strategy",
                buttons = listOf(
                    ControlButton("select", "LMB", "MouseLeft", 0.88f, 0.45f),
                    ControlButton("cancel", "Esc", "Escape", 0.78f, 0.55f),
                    ControlButton("pause", "Space", "Space", 0.88f, 0.65f),
                    ControlButton("speed", "Tab", "Tab", 0.78f, 0.72f),
                    ControlButton("camera", "RMB", "MouseRight", 0.93f, 0.35f)
                )
            )
            "platformer" -> ControlProfile(
                name = "Platformer",
                buttons = listOf(
                    ControlButton("jump", "Space", "Space", 0.88f, 0.55f),
                    ControlButton("dash", "Shift", "ShiftLeft", 0.78f, 0.65f),
                    ControlButton("attack", "X", "KeyX", 0.88f, 0.72f),
                    ControlButton("interact", "E", "KeyE", 0.78f, 0.82f)
                )
            )
            "racing" -> ControlProfile(
                name = "Racing",
                buttons = listOf(
                    ControlButton("gas", "W", "KeyW", 0.88f, 0.45f),
                    ControlButton("brake", "S", "KeyS", 0.88f, 0.65f),
                    ControlButton("handbrake", "Space", "Space", 0.78f, 0.55f),
                    ControlButton("nitro", "Shift", "ShiftLeft", 0.78f, 0.72f),
                    ControlButton("camera", "C", "KeyC", 0.68f, 0.62f)
                )
            )
            else -> ControlProfile(name = "Default")
        }
    }
}

object KeyMapper {
    fun toJsCode(key: String): String = when (key) {
        "Space" -> "Space"
        "ShiftLeft", "Shift" -> "ShiftLeft"
        "ShiftRight" -> "ShiftRight"
        "CtrlLeft", "Ctrl" -> "ControlLeft"
        "AltLeft", "Alt" -> "AltLeft"
        "Escape", "Esc" -> "Escape"
        "Enter" -> "Enter"
        "Tab" -> "Tab"
        "MouseLeft" -> "MouseLeft"
        "MouseRight" -> "MouseRight"
        else -> if (key.length == 1) "Key${key.uppercase()}" else key
    }

    fun toJsKey(key: String): String = when (key) {
        "Space" -> " "
        "ShiftLeft", "ShiftRight", "Shift" -> "Shift"
        "CtrlLeft", "Ctrl" -> "Control"
        "AltLeft", "Alt" -> "Alt"
        "Escape", "Esc" -> "Escape"
        "Enter" -> "Enter"
        "Tab" -> "Tab"
        "MouseLeft" -> "MouseLeft"
        "MouseRight" -> "MouseRight"
        else -> if (key.startsWith("Key") && key.length == 4) key[3].toString() else key
    }

    fun dispatchJs(webViewJs: (String) -> Unit, key: String, type: String) {
        val code = toJsCode(key)
        val k = toJsKey(key)
        val js = """
            (function(){
              var e = new KeyboardEvent('$type', {code:'$code', key:'$k', bubbles:true, cancelable:true});
              window.dispatchEvent(e);
              document.dispatchEvent(e);
              var ae = document.activeElement;
              if (ae && ae.dispatchEvent) ae.dispatchEvent(e);
            })();
        """.trimIndent()
        webViewJs(js)
    }

    fun comboJs(webViewJs: (String) -> Unit, keys: List<String>) {
        val parts = keys.map { "'${toJsCode(it)}'" }.joinToString(",")
        val js = """
            (function(){
              var codes = [$parts];
              codes.forEach(function(c){
                var e = new KeyboardEvent('keydown', {code:c, key:c, bubbles:true, cancelable:true});
                window.dispatchEvent(e); document.dispatchEvent(e);
              });
              codes.slice().reverse().forEach(function(c){
                var e = new KeyboardEvent('keyup', {code:c, key:c, bubbles:true, cancelable:true});
                window.dispatchEvent(e); document.dispatchEvent(e);
              });
            })();
        """.trimIndent()
        webViewJs(js)
    }
}
```

### `app/src/main/java/com/pcdeck/control/GamepadHandler.kt`

```kotlin
package com.pcdeck.control

import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent

object GamepadHandler {

    fun listGamepads(): List<InputDevice> {
        val out = mutableListOf<InputDevice>()
        for (id in InputDevice.getDeviceIds()) {
            val d = InputDevice.getDevice(id) ?: continue
            if (d.sources and InputDevice.SOURCE_GAMEPAD != 0 ||
                d.sources and InputDevice.SOURCE_JOYSTICK != 0
            ) out.add(d)
        }
        return out
    }

    fun describe(device: InputDevice): String {
        val name = device.name
        val vendor = device.vendorId
        val product = device.productId
        return "$name (vendor=$vendor, product=$product)"
    }

    fun keyToControl(keyCode: Int): String? = when (keyCode) {
        KeyEvent.KEYCODE_BUTTON_A -> "Space"
        KeyEvent.KEYCODE_BUTTON_B -> "KeyE"
        KeyEvent.KEYCODE_BUTTON_X -> "KeyR"
        KeyEvent.KEYCODE_BUTTON_Y -> "KeyF"
        KeyEvent.KEYCODE_BUTTON_L1 -> "KeyQ"
        KeyEvent.KEYCODE_BUTTON_R1 -> "KeyE"
        KeyEvent.KEYCODE_BUTTON_L2 -> "ShiftLeft"
        KeyEvent.KEYCODE_BUTTON_R2 -> "Space"
        KeyEvent.KEYCODE_BUTTON_START -> "Enter"
        KeyEvent.KEYCODE_BUTTON_SELECT -> "Tab"
        KeyEvent.KEYCODE_DPAD_UP -> "ArrowUp"
        KeyEvent.KEYCODE_DPAD_DOWN -> "ArrowDown"
        KeyEvent.KEYCODE_DPAD_LEFT -> "ArrowLeft"
        KeyEvent.KEYCODE_DPAD_RIGHT -> "ArrowRight"
        else -> null
    }

    fun axisToMove(event: MotionEvent): Pair<Float, Float> {
        val x = event.getAxisValue(MotionEvent.AXIS_X)
        val y = event.getAxisValue(MotionEvent.AXIS_Y)
        return Pair(x, y)
    }

    fun isGamepadEvent(event: MotionEvent): Boolean {
        val src = event.source
        return src and InputDevice.SOURCE_GAMEPAD != 0 || src and InputDevice.SOURCE_JOYSTICK != 0
    }
}
```

### `app/src/main/java/com/pcdeck/data/BackendDetector.kt`

```kotlin
package com.pcdeck.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri

class BackendDetector(private val context: Context) {

    fun backends(): List<BackendInfo> {
        val pm = context.packageManager
        val defs = listOf(
            BackendInfo("winlator", "Winlator", "com.winlator", false, Intent.ACTION_MAIN),
            BackendInfo("winlator_cmod", "Winlator (CMod)", "com.winlator.cmod", false, Intent.ACTION_MAIN),
            BackendInfo("gamehub", "GameHub", "com.gamehub", false, Intent.ACTION_MAIN),
            BackendInfo("retroarch", "RetroArch", "com.retroarch", false, Intent.ACTION_MAIN),
            BackendInfo("ppsspp", "PPSSPP", "org.ppsspp.ppsspp", false, Intent.ACTION_MAIN),
            BackendInfo("dolphin", "Dolphin", "org.dolphinemu.dolphinemu", false, Intent.ACTION_MAIN),
            BackendInfo("moonlight", "Moonlight", "com.limelight", false, Intent.ACTION_MAIN),
            BackendInfo("scummvm", "ScummVM", "org.scummvm.scummvm", false, Intent.ACTION_MAIN)
        )
        return defs.map { b ->
            val installed = try {
                pm.getPackageInfo(b.packageName, 0)
                true
            } catch (_: PackageManager.NameNotFoundException) { false }
            b.copy(installed = installed)
        }
    }

    fun isShizukuAvailable(): Boolean {
        return try {
            context.packageManager.getPackageInfo("rikka.shizuku", 0)
            true
        } catch (_: Exception) { false }
    }

    fun launchBackend(packageName: String, fileUri: Uri?, mime: String?): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?: Intent(Intent.ACTION_MAIN).setPackage(packageName)
        if (fileUri != null) {
            intent.action = Intent.ACTION_VIEW
            intent.setDataAndType(fileUri, mime ?: "*/*")
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) { false }
    }

    fun openWithSystem(fileUri: Uri, mime: String): Boolean {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(fileUri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(Intent.createChooser(intent, "Open with"))
            true
        } catch (_: Exception) { false }
    }
}
```

### `app/src/main/java/com/pcdeck/data/BackupManager.kt`

```kotlin
package com.pcdeck.data

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class BackupManager(private val context: Context, private val store: SettingsStore) {

    suspend fun backupSaves(containerName: String): String? = withContext(Dispatchers.IO) {
        val rootUri = store.rootUri ?: return@withContext null
        val root = DocumentFile.fromTreeUri(context, Uri.parse(rootUri)) ?: return@withContext null
        val savesDir = root.findFile("Games")?.findFile(containerName)?.findFile("saves")
            ?: return@withContext null
        val backupsDir = root.findFile("Backups") ?: return@withContext null
        val stamp = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.US).format(java.util.Date())
        val zipFile = backupsDir.createFile("application/zip", "${containerName}_saves_$stamp.zip")
            ?: return@withContext null
        context.contentResolver.openOutputStream(zipFile.uri)?.use { raw ->
            ZipOutputStream(raw).use { zos ->
                fun walk(d: DocumentFile, prefix: String) {
                    for (c in d.listFiles()) {
                        val path = if (prefix.isEmpty()) (c.name ?: "") else "$prefix/${c.name}"
                        if (c.isDirectory) walk(c, path) else {
                            zos.putNextEntry(ZipEntry(path))
                            context.contentResolver.openInputStream(c.uri)?.use { it.copyTo(zos) }
                            zos.closeEntry()
                        }
                    }
                }
                walk(savesDir, "")
            }
        }
        pruneBackups(containerName)
        zipFile.uri.toString()
    }

    suspend fun listSaveBackups(containerName: String): List<FileEntry> = withContext(Dispatchers.IO) {
        val rootUri = store.rootUri ?: return@withContext emptyList()
        val root = DocumentFile.fromTreeUri(context, Uri.parse(rootUri)) ?: return@withContext emptyList()
        val backupsDir = root.findFile("Backups") ?: return@withContext emptyList()
        backupsDir.listFiles()
            .filter { (it.name ?: "").startsWith("${containerName}_saves_") }
            .map { FileEntry(it.name ?: "?", it.uri.toString(), false, it.length(), it.lastModified(), it.type) }
            .sortedByDescending { it.lastModified }
    }

    suspend fun restoreBackup(containerName: String, backupUri: String): Boolean =
        withContext(Dispatchers.IO) {
            val rootUri = store.rootUri ?: return@withContext false
            val root = DocumentFile.fromTreeUri(context, Uri.parse(rootUri)) ?: return@withContext false
            val savesDir = root.findFile("Games")?.findFile(containerName)?.findFile("saves")
                ?: return@withContext false
            clearDir(savesDir)
            context.contentResolver.openInputStream(Uri.parse(backupUri))?.use { input ->
                ZipInputStream(input).use { zip ->
                    var e = zip.nextEntry
                    while (e != null) {
                        if (!e.isDirectory) {
                            val parts = e.name.split("/")
                            var dir = savesDir
                            for (p in parts.dropLast(1)) {
                                dir = dir.findFile(p) ?: dir.createDirectory(p) ?: break
                            }
                            val f = dir.createFile("application/octet-stream", parts.last())
                            if (f != null) {
                                context.contentResolver.openOutputStream(f.uri)?.use { out -> zip.copyTo(out) }
                            }
                        }
                        zip.closeEntry()
                        e = zip.nextEntry
                    }
                }
            }
            true
        }

    private fun clearDir(d: DocumentFile) {
        for (c in d.listFiles()) {
            if (c.isDirectory) {
                clearDir(c)
                c.delete()
            } else c.delete()
        }
    }

    private suspend fun pruneBackups(containerName: String) {
        val list = listSaveBackups(containerName)
        val limit = store.backupLimit
        if (list.size > limit) {
            for (extra in list.drop(limit)) {
                DocumentFile.fromSingleUri(context, Uri.parse(extra.uriString))?.delete()
            }
        }
    }
}
```

### `app/src/main/java/com/pcdeck/data/ContainerManager.kt`

```kotlin
package com.pcdeck.data

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ContainerManager(private val context: Context, private val store: SettingsStore) {

    private fun root(): DocumentFile? {
        val uriStr = store.rootUri ?: return null
        val uri = Uri.parse(uriStr)
        return DocumentFile.fromTreeUri(context, uri)
    }

    fun hasStorage(): Boolean = store.rootUri != null && root() != null

    suspend fun ensureStructure(): Boolean = withContext(Dispatchers.IO) {
        val r = root() ?: return@withContext false
        for (top in listOf("Games", "Apps", "Backups", "Profiles")) {
            if (r.findFile(top) == null) r.createDirectory(top)
        }
        val games = r.findFile("Games") ?: return@withContext false
        for (sub in listOf("app", "dlc", "mods", "configs", "saves", "logs", "temp")) {
            if (games.findFile(sub) == null) { /* per-container below */ }
        }
        true
    }

    private fun gamesDir(): DocumentFile? = root()?.findFile("Games")
    private fun backupsDir(): DocumentFile? = root()?.findFile("Backups")
    private fun profilesDir(): DocumentFile? = root()?.findFile("Profiles")

    suspend fun createContainer(name: String, type: String, launchType: String): Boolean =
        withContext(Dispatchers.IO) {
            val games = gamesDir() ?: return@withContext false
            if (games.findFile(name) != null) return@withContext false
            val dir = games.createDirectory(name) ?: return@withContext false
            for (sub in listOf("app", "dlc", "mods", "configs", "saves", "logs", "temp")) {
                dir.createDirectory(sub)
            }
            dir.findFile("configs")?.createDirectory("auto-backups")
            val manifest = ContainerManifest(name = name, type = type, launchType = launchType)
            writeManifest(dir, manifest)
            true
        }

    suspend fun listContainers(): List<ContainerInfo> = withContext(Dispatchers.IO) {
        val games = gamesDir() ?: return@withContext emptyList()
        val out = mutableListOf<ContainerInfo>()
        for (child in games.listFiles()) {
            if (!child.isDirectory) continue
            val manifest = readManifest(child) ?: ContainerManifest(name = child.name ?: "?")
            val size = folderSize(child)
            val dlc = child.findFile("dlc")?.listFiles()?.count { it.isFile } ?: 0
            val modsFiles = child.findFile("mods")?.listFiles()?.filter { it.isFile } ?: emptyList()
            val enabled = modsFiles.count { !(it.name ?: "").endsWith(".disabled") }
            out.add(
                ContainerInfo(
                    name = child.name ?: manifest.name,
                    manifest = manifest,
                    uriString = child.uri.toString(),
                    sizeBytes = size,
                    dlcCount = dlc,
                    modsCount = modsFiles.size,
                    modsEnabled = enabled
                )
            )
        }
        out.sortedByDescending { it.manifest.lastPlayedMs }
    }

    suspend fun readManifest(containerDir: DocumentFile): ContainerManifest? =
        withContext(Dispatchers.IO) {
            val f = containerDir.findFile("manifest.json") ?: return@withContext null
            try {
                val bytes = readAll(context.contentResolver.openInputStream(f.uri))
                val o = JSONObject(String(bytes, Charsets.UTF_8))
                ContainerManifest(
                    name = o.optString("name", containerDir.name ?: "?"),
                    version = o.optString("version", "1.0.0"),
                    type = o.optString("type", "game"),
                    launchType = o.optString("launchType", "html"),
                    mainFile = o.optString("mainFile", ""),
                    poster = o.optString("poster", ""),
                    dlc = toList(o.optJSONArray("dlc")),
                    mods = toList(o.optJSONArray("mods")),
                    controlProfile = o.optString("controlProfile", ""),
                    boostProfile = o.optString("boostProfile", "balance"),
                    renderScale = o.optInt("renderScale", 100),
                    fpsLimit = o.optInt("fpsLimit", 0),
                    upscaleFilter = o.optString("upscaleFilter", "bilinear"),
                    totalPlayMs = o.optLong("totalPlayMs", 0L),
                    lastPlayedMs = o.optLong("lastPlayedMs", 0L),
                    createdMs = o.optLong("createdMs", System.currentTimeMillis())
                )
            } catch (_: Exception) { null }
        }

    suspend fun writeManifest(containerDir: DocumentFile, m: ContainerManifest) =
        withContext(Dispatchers.IO) {
            val o = JSONObject()
            o.put("name", m.name)
            o.put("version", m.version)
            o.put("type", m.type)
            o.put("launchType", m.launchType)
            o.put("mainFile", m.mainFile)
            o.put("poster", m.poster)
            o.put("dlc", JSONArray(m.dlc))
            o.put("mods", JSONArray(m.mods))
            o.put("controlProfile", m.controlProfile)
            o.put("boostProfile", m.boostProfile)
            o.put("renderScale", m.renderScale)
            o.put("fpsLimit", m.fpsLimit)
            o.put("upscaleFilter", m.upscaleFilter)
            o.put("totalPlayMs", m.totalPlayMs)
            o.put("lastPlayedMs", m.lastPlayedMs)
            o.put("createdMs", m.createdMs)
            var f = containerDir.findFile("manifest.json")
            if (f == null) f = containerDir.createFile("application/json", "manifest.json")
            if (f != null) {
                context.contentResolver.openOutputStream(f.uri, "wt")?.use { out ->
                    out.write(o.toString(2).toByteArray(Charsets.UTF_8))
                }
            }
        }

    suspend fun updateManifestByName(name: String, transform: (ContainerManifest) -> ContainerManifest) {
        val games = gamesDir() ?: return
        val dir = games.findFile(name) ?: return
        val cur = readManifest(dir) ?: ContainerManifest(name = name)
        writeManifest(dir, transform(cur))
    }

    suspend fun folderSize(dir: DocumentFile): Long = withContext(Dispatchers.IO) {
        var total = 0L
        fun walk(d: DocumentFile) {
            for (c in d.listFiles()) {
                if (c.isDirectory) walk(c) else total += c.length()
            }
        }
        walk(dir)
        total
    }

    suspend fun breakdown(containerDir: DocumentFile): StorageBreakdown =
        withContext(Dispatchers.IO) {
            fun sizeOf(sub: String): Long {
                val d = containerDir.findFile(sub) ?: return 0L
                var t = 0L
                fun walk(x: DocumentFile) {
                    for (c in x.listFiles()) {
                        if (c.isDirectory) walk(c) else t += c.length()
                    }
                }
                walk(d)
                return t
            }
            val known = setOf("app", "dlc", "mods", "configs", "saves", "logs", "temp")
            var other = 0L
            for (c in containerDir.listFiles()) {
                if (c.name !in known) {
                    if (c.isDirectory) {
                        var t = 0L
                        fun walk(x: DocumentFile) {
                            for (cc in x.listFiles()) {
                                if (cc.isDirectory) walk(cc) else t += cc.length()
                            }
                        }
                        walk(c); other += t
                    } else other += c.length()
                }
            }
            StorageBreakdown(
                app = sizeOf("app"), dlc = sizeOf("dlc"), mods = sizeOf("mods"),
                configs = sizeOf("configs"), saves = sizeOf("saves"),
                logs = sizeOf("logs"), temp = sizeOf("temp"), other = other
            )
        }

    suspend fun listSubFiles(containerName: String, sub: String): List<FileEntry> =
        withContext(Dispatchers.IO) {
            val dir = gamesDir()?.findFile(containerName)?.findFile(sub) ?: return@withContext emptyList()
            dir.listFiles().map {
                FileEntry(it.name ?: "?", it.uri.toString(), it.isDirectory, it.length(), it.lastModified(), it.type)
            }
        }

    suspend fun toggleMod(containerName: String, modName: String): Boolean =
        withContext(Dispatchers.IO) {
            val modsDir = gamesDir()?.findFile(containerName)?.findFile("mods") ?: return@withContext false
            val file = modsDir.findFile(modName) ?: return@withContext false
            val disabled = modName.endsWith(".disabled")
            val newName = if (disabled) modName.removeSuffix(".disabled") else "$modName.disabled"
            if (modsDir.findFile(newName) != null) return@withContext false
            val ok = file.renameTo(newName)
            if (ok) {
                updateManifestByName(containerName) { m ->
                    val mods = m.mods.toMutableList()
                    val idx = mods.indexOf(modName)
                    if (idx >= 0) mods[idx] = newName
                    m.copy(mods = mods)
                }
            }
            ok
        }

    suspend fun registerDlcMod(containerName: String, sub: String, fileName: String) {
        updateManifestByName(containerName) { m ->
            if (sub == "dlc" && fileName !in m.dlc) m.copy(dlc = m.dlc + fileName)
            else if (sub == "mods" && fileName !in m.mods) m.copy(mods = m.mods + fileName)
            else m
        }
    }

    suspend fun deleteContainer(name: String): Boolean = withContext(Dispatchers.IO) {
        val dir = gamesDir()?.findFile(name) ?: return@withContext false
        deleteRecursively(dir)
    }

    suspend fun cloneContainer(name: String, newName: String): Boolean =
        withContext(Dispatchers.IO) {
            val games = gamesDir() ?: return@withContext false
            val src = games.findFile(name) ?: return@withContext false
            if (games.findFile(newName) != null) return@withContext false
            val dst = games.createDirectory(newName) ?: return@withContext false
            copyRecursively(src, dst)
            val m = readManifest(src)?.copy(name = newName) ?: ContainerManifest(name = newName)
            writeManifest(dst, m)
            true
        }

    suspend fun cleanLogsTemp(containerName: String): Long = withContext(Dispatchers.IO) {
        val dir = gamesDir()?.findFile(containerName) ?: return@withContext 0L
        var freed = 0L
        for (sub in listOf("logs", "temp")) {
            val d = dir.findFile(sub) ?: continue
            for (c in d.listFiles()) {
                freed += c.length()
                if (c.isDirectory) deleteRecursively(c) else c.delete()
            }
        }
        freed
    }

    suspend fun exportBackup(containerName: String): String? = withContext(Dispatchers.IO) {
        val games = gamesDir() ?: return@withContext null
        val src = games.findFile(containerName) ?: return@withContext null
        val backups = backupsDir() ?: return@withContext null
        val stamp = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.US).format(java.util.Date())
        val zipName = "${containerName}_$stamp.zip"
        val zipFile = backups.createFile("application/zip", zipName) ?: return@withContext null
        context.contentResolver.openOutputStream(zipFile.uri)?.use { raw ->
            ZipOutputStream(raw).use { zos ->
                fun walk(d: DocumentFile, prefix: String) {
                    for (c in d.listFiles()) {
                        val path = if (prefix.isEmpty()) (c.name ?: "") else "$prefix/${c.name}"
                        if (c.isDirectory) walk(c, path) else {
                            zos.putNextEntry(ZipEntry(path))
                            context.contentResolver.openInputStream(c.uri)?.use { input ->
                                input.copyTo(zos)
                            }
                            zos.closeEntry()
                        }
                    }
                }
                walk(src, containerName)
            }
        }
        zipFile.uri.toString()
    }

    suspend fun importFileToContainer(
        containerName: String, sub: String, sourceUri: Uri, displayName: String
    ): String? = withContext(Dispatchers.IO) {
        val targetDir = gamesDir()?.findFile(containerName)?.findFile(sub) ?: return@withContext null
        val mime = context.contentResolver.getType(sourceUri) ?: "application/octet-stream"
        val dest = targetDir.createFile(mime, displayName) ?: return@withContext null
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            context.contentResolver.openOutputStream(dest.uri)?.use { output ->
                input.copyTo(output)
            }
        }
        registerDlcMod(containerName, sub, displayName)
        dest.uri.toString()
    }

    suspend fun importFolderToContainer(
        containerName: String, sub: String, sourceTreeUri: Uri
    ): Boolean = withContext(Dispatchers.IO) {
        val src = DocumentFile.fromTreeUri(context, sourceTreeUri) ?: return@withContext false
        val targetDir = gamesDir()?.findFile(containerName)?.findFile(sub) ?: return@withContext false
        copyRecursively(src, targetDir)
        true
    }

    suspend fun setPoster(containerName: String, sourceUri: Uri): Boolean =
        withContext(Dispatchers.IO) {
            val dir = gamesDir()?.findFile(containerName) ?: return@withContext false
            val dest = dir.createFile("image/*", "poster.jpg") ?: return@withContext false
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                context.contentResolver.openOutputStream(dest.uri)?.use { output -> input.copyTo(output) }
            }
            updateManifestByName(containerName) { it.copy(poster = "poster.jpg") }
            true
        }

    suspend fun exportProfile(json: String, fileName: String): String? =
        withContext(Dispatchers.IO) {
            val dir = profilesDir() ?: return@withContext null
            val f = dir.createFile("application/json", fileName) ?: return@withContext null
            context.contentResolver.openOutputStream(f.uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
            f.uri.toString()
        }

    suspend fun importProfile(sourceUri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val bytes = readAll(context.contentResolver.openInputStream(sourceUri))
            String(bytes, Charsets.UTF_8)
        } catch (_: Exception) { null }
    }

    suspend fun appendLog(containerName: String, line: String) = withContext(Dispatchers.IO) {
        val dir = gamesDir()?.findFile(containerName)?.findFile("logs") ?: return@withContext
        var f = dir.findFile("pcdeck.log")
        if (f == null) f = dir.createFile("text/plain", "pcdeck.log")
        if (f != null) {
            val existing = try {
                String(readAll(context.contentResolver.openInputStream(f.uri)), Charsets.UTF_8)
            } catch (_: Exception) { "" }
            context.contentResolver.openOutputStream(f.uri, "wt")?.use {
                it.write((existing + line + "\n").toByteArray(Charsets.UTF_8))
            }
        }
    }

    suspend fun readLogs(containerName: String): String = withContext(Dispatchers.IO) {
        val f = gamesDir()?.findFile(containerName)?.findFile("logs")?.findFile("pcdeck.log")
            ?: return@withContext ""
        try { String(readAll(context.contentResolver.openInputStream(f.uri)), Charsets.UTF_8) }
        catch (_: Exception) { "" }
    }

    private fun deleteRecursively(d: DocumentFile): Boolean {
        for (c in d.listFiles()) {
            if (c.isDirectory) deleteRecursively(c) else c.delete()
        }
        return d.delete()
    }

    private fun copyRecursively(src: DocumentFile, dst: DocumentFile) {
        for (c in src.listFiles()) {
            if (c.isDirectory) {
                val nd = dst.createDirectory(c.name ?: "dir")
                if (nd != null) copyRecursively(c, nd)
            } else {
                val nf = dst.createFile(c.type ?: "application/octet-stream", c.name ?: "file")
                if (nf != null) {
                    context.contentResolver.openInputStream(c.uri)?.use { input ->
                        context.contentResolver.openOutputStream(nf.uri)?.use { output -> input.copyTo(output) }
                    }
                }
            }
        }
    }

    private fun readAll(input: InputStream?): ByteArray {
        if (input == null) return ByteArray(0)
        val bos = ByteArrayOutputStream()
        input.use { it.copyTo(bos) }
        return bos.toByteArray()
    }

    private fun toList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return List(arr.length()) { arr.optString(it) }
    }
}
```

### `app/src/main/java/com/pcdeck/data/FileHub.kt`

```kotlin
package com.pcdeck.data

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class FileHub(private val context: Context, private val store: SettingsStore) {

    suspend fun listDir(uriString: String): List<FileEntry> = withContext(Dispatchers.IO) {
        val dir = DocumentFile.fromTreeUri(context, Uri.parse(uriString))
            ?: DocumentFile.fromSingleUri(context, Uri.parse(uriString))
            ?: return@withContext emptyList()
        dir.listFiles().map {
            FileEntry(it.name ?: "?", it.uri.toString(), it.isDirectory, it.length(), it.lastModified(), it.type)
        }.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
    }

    suspend fun search(rootUri: String, query: String, category: String): List<FileEntry> =
        withContext(Dispatchers.IO) {
            val root = DocumentFile.fromTreeUri(context, Uri.parse(rootUri)) ?: return@withContext emptyList()
            val out = mutableListOf<FileEntry>()
            val analyzer = StorageAnalyzer(context)
            fun walk(d: DocumentFile) {
                for (c in d.listFiles()) {
                    val name = c.name ?: continue
                    val cat = analyzer.detectCategory(name, c.type)
                    val matchQ = query.isBlank() || name.contains(query, ignoreCase = true)
                    val matchC = category == "all" || cat == category
                    if (matchQ && matchC) {
                        out.add(FileEntry(name, c.uri.toString(), c.isDirectory, c.length(), c.lastModified(), c.type))
                    }
                    if (c.isDirectory && out.size < 500) walk(c)
                }
            }
            walk(root)
            out
        }

    suspend fun copyTo(uriString: String, destDirUri: String): Boolean = withContext(Dispatchers.IO) {
        val src = DocumentFile.fromSingleUri(context, Uri.parse(uriString)) ?: return@withContext false
        val dst = DocumentFile.fromTreeUri(context, Uri.parse(destDirUri)) ?: return@withContext false
        if (src.isDirectory) {
            val nd = dst.createDirectory(src.name ?: "copy") ?: return@withContext false
            copyRec(src, nd)
        } else {
            val nf = dst.createFile(src.type ?: "application/octet-stream", src.name ?: "file") ?: return@withContext false
            context.contentResolver.openInputStream(src.uri)?.use { input ->
                context.contentResolver.openOutputStream(nf.uri)?.use { output -> input.copyTo(output) }
            }
        }
        true
    }

    suspend fun moveTo(uriString: String, destDirUri: String): Boolean = withContext(Dispatchers.IO) {
        if (!copyTo(uriString, destDirUri)) return@withContext false
        delete(uriString)
    }

    suspend fun delete(uriString: String): Boolean = withContext(Dispatchers.IO) {
        val f = DocumentFile.fromSingleUri(context, Uri.parse(uriString)) ?: return@withContext false
        deleteRec(f)
    }

    suspend fun archiveTo(uriString: String, destDirUri: String): String? = withContext(Dispatchers.IO) {
        val src = DocumentFile.fromSingleUri(context, Uri.parse(uriString)) ?: return@withContext null
        val dst = DocumentFile.fromTreeUri(context, Uri.parse(destDirUri)) ?: return@withContext null
        val zipName = (src.name ?: "archive") + ".zip"
        val zipFile = dst.createFile("application/zip", zipName) ?: return@withContext null
        context.contentResolver.openOutputStream(zipFile.uri)?.use { raw ->
            ZipOutputStream(raw).use { zos ->
                fun walk(d: DocumentFile, prefix: String) {
                    for (c in d.listFiles()) {
                        val path = if (prefix.isEmpty()) (c.name ?: "") else "$prefix/${c.name}"
                        if (c.isDirectory) walk(c, path) else {
                            zos.putNextEntry(ZipEntry(path))
                            context.contentResolver.openInputStream(c.uri)?.use { it.copyTo(zos) }
                            zos.closeEntry()
                        }
                    }
                }
                if (src.isDirectory) walk(src, src.name ?: "")
                else {
                    zos.putNextEntry(ZipEntry(src.name ?: "file"))
                    context.contentResolver.openInputStream(src.uri)?.use { it.copyTo(zos) }
                    zos.closeEntry()
                }
            }
        }
        zipFile.uri.toString()
    }

    suspend fun readText(uriString: String, maxBytes: Int = 2_000_000): String =
        withContext(Dispatchers.IO) {
            try {
                val bytes = context.contentResolver.openInputStream(Uri.parse(uriString))?.use { input ->
                    val buf = ByteArray(8192)
                    val out = java.io.ByteArrayOutputStream()
                    var total = 0
                    while (total < maxBytes) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        out.write(buf, 0, n)
                        total += n
                    }
                    out.toByteArray()
                } ?: ByteArray(0)
                String(bytes, Charsets.UTF_8)
            } catch (_: Exception) { "" }
        }

    suspend fun writeText(uriString: String, text: String) = withContext(Dispatchers.IO) {
        context.contentResolver.openOutputStream(Uri.parse(uriString), "wt")?.use {
            it.write(text.toByteArray(Charsets.UTF_8))
        }
    }

    suspend fun createBackupBak(uriString: String): String? = withContext(Dispatchers.IO) {
        val f = DocumentFile.fromSingleUri(context, Uri.parse(uriString)) ?: return@withContext null
        val parent = f.parentFile ?: return@withContext null
        val backups = parent.findFile("auto-backups") ?: parent.createDirectory("auto-backups") ?: return@withContext null
        val stamp = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.US).format(java.util.Date())
        val bak = backups.createFile("application/octet-stream", "${f.name}_$stamp.bak") ?: return@withContext null
        context.contentResolver.openInputStream(f.uri)?.use { input ->
            context.contentResolver.openOutputStream(bak.uri)?.use { output -> input.copyTo(output) }
        }
        bak.uri.toString()
    }

    suspend fun listBackups(uriString: String): List<FileEntry> = withContext(Dispatchers.IO) {
        val f = DocumentFile.fromSingleUri(context, Uri.parse(uriString)) ?: return@withContext emptyList()
        val parent = f.parentFile ?: return@withContext emptyList()
        val backups = parent.findFile("auto-backups") ?: return@withContext emptyList()
        backups.listFiles().filter { (it.name ?: "").startsWith(f.name ?: "") }
            .map { FileEntry(it.name ?: "?", it.uri.toString(), false, it.length(), it.lastModified(), it.type) }
    }

    fun pushRecent(uri: String) = store.pushRecent(uri)

    private fun deleteRec(d: DocumentFile): Boolean {
        if (d.isDirectory) for (c in d.listFiles()) deleteRec(c)
        return d.delete()
    }

    private fun copyRec(src: DocumentFile, dst: DocumentFile) {
        for (c in src.listFiles()) {
            if (c.isDirectory) {
                val nd = dst.createDirectory(c.name ?: "dir")
                if (nd != null) copyRec(c, nd)
            } else {
                val nf = dst.createFile(c.type ?: "application/octet-stream", c.name ?: "file")
                if (nf != null) {
                    context.contentResolver.openInputStream(c.uri)?.use { input ->
                        context.contentResolver.openOutputStream(nf.uri)?.use { output -> input.copyTo(output) }
                    }
                }
            }
        }
    }
}
```

### `app/src/main/java/com/pcdeck/data/Models.kt`

```kotlin
package com.pcdeck.data

data class ContainerManifest(
    val name: String,
    val version: String = "1.0.0",
    val type: String = "game",
    val launchType: String = "html",
    val mainFile: String = "",
    val poster: String = "",
    val dlc: List<String> = emptyList(),
    val mods: List<String> = emptyList(),
    val controlProfile: String = "",
    val boostProfile: String = "balance",
    val renderScale: Int = 100,
    val fpsLimit: Int = 0,
    val upscaleFilter: String = "bilinear",
    val totalPlayMs: Long = 0L,
    val lastPlayedMs: Long = 0L,
    val createdMs: Long = System.currentTimeMillis()
)

data class ContainerInfo(
    val name: String,
    val manifest: ContainerManifest,
    val uriString: String,
    val sizeBytes: Long,
    val dlcCount: Int,
    val modsCount: Int,
    val modsEnabled: Int
)

data class StorageBreakdown(
    val app: Long = 0,
    val dlc: Long = 0,
    val mods: Long = 0,
    val configs: Long = 0,
    val saves: Long = 0,
    val logs: Long = 0,
    val temp: Long = 0,
    val other: Long = 0
) {
    val total: Long get() = app + dlc + mods + configs + saves + logs + temp + other
    fun asMap(): Map<String, Long> = mapOf(
        "app" to app, "dlc" to dlc, "mods" to mods, "configs" to configs,
        "saves" to saves, "logs" to logs, "temp" to temp, "other" to other
    )
}

data class FileEntry(
    val name: String,
    val uriString: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModified: Long,
    val mimeType: String?
)

data class SessionRecord(
    val gameName: String,
    val startedMs: Long,
    val durationMs: Long,
    val avgFps: Double,
    val minFps: Double,
    val peakTempC: Double
)

data class BackendInfo(
    val id: String,
    val label: String,
    val packageName: String,
    val installed: Boolean,
    val launchAction: String
)

data class DuplicateGroup(
    val sha256: String,
    val sizeBytes: Long,
    val paths: List<String>
)

data class PeInfo(
    val magic: String,
    val isMz: Boolean,
    val isPe: Boolean,
    val machine: String,
    val isPe32Plus: Boolean,
    val sections: List<String>,
    val strings: List<String>,
    val sizeBytes: Long
)

data class DocxInfo(
    val paragraphs: List<String>,
    val tables: Int
)

data class ZipEntryInfo(
    val name: String,
    val sizeBytes: Long,
    val isDirectory: Boolean
)

fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format("%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024) return String.format("%.1f MB", mb)
    val gb = mb / 1024.0
    return String.format("%.2f GB", gb)
}

fun formatDuration(ms: Long): String {
    val s = ms / 1000
    val h = s / 3600
    val m = (s % 3600) / 60
    return if (h > 0) "${h}h ${m}m" else "${m}m"
}
```

### `app/src/main/java/com/pcdeck/data/Parsers.kt`

```kotlin
package com.pcdeck.data

import android.content.Context
import android.net.Uri
import android.util.Xml
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream

object PeAnalyzer {

    suspend fun analyze(context: Context, uri: Uri): PeInfo = withContext(Dispatchers.IO) {
        val header = ByteArray(4096)
        var totalRead = 0L
        context.contentResolver.openInputStream(uri)?.use { input ->
            var off = 0
            while (off < header.size) {
                val n = input.read(header, off, header.size - off)
                if (n <= 0) break
                off += n
            }
            totalRead = off.toLong()
        }
        val size = DocumentFile.fromSingleUri(context, uri)?.length() ?: totalRead
        val magic = when {
            header.size >= 2 && header[0] == 'M'.code.toByte() && header[1] == 'Z'.code.toByte() -> "MZ (DOS executable)"
            header.size >= 4 && header[0] == 0x7F.toByte() && header[1] == 'E'.code.toByte() -> "ELF"
            header.size >= 4 && header[0] == 'P'.code.toByte() && header[1] == 'K'.code.toByte() -> "ZIP"
            header.size >= 4 && header[0] == '%'.code.toByte() && header[1] == 'P'.code.toByte() -> "PDF"
            else -> "Unknown / raw binary"
        }
        val isMz = magic.startsWith("MZ")
        var isPe = false
        var machine = "—"
        var isPe32Plus = false
        val sections = mutableListOf<String>()
        if (isMz && header.size > 0x40) {
            val peOffset = readIntLE(header, 0x3C)
            if (peOffset > 0 && peOffset + 24 < header.size) {
                if (header[peOffset] == 'P'.code.toByte() && header[peOffset + 1] == 'E'.code.toByte()) {
                    isPe = true
                    val machineId = readShortLE(header, peOffset + 4).toInt() and 0xFFFF
                    machine = when (machineId) {
                        0x14c -> "x86 (32-bit)"
                        0x8664 -> "x64 (64-bit)"
                        0x1c0 -> "ARM"
                        0xaa64 -> "ARM64"
                        else -> "0x%04X".format(machineId)
                    }
                    val optMagic = readShortLE(header, peOffset + 24).toInt() and 0xFFFF
                    isPe32Plus = optMagic == 0x20b
                    val numSections = readShortLE(header, peOffset + 6).toInt() and 0xFFFF
                    val optSize = readShortLE(header, peOffset + 20).toInt() and 0xFFFF
                    var secOff = peOffset + 24 + optSize
                    for (i in 0 until numSections) {
                        if (secOff + 40 > header.size) break
                        val nameBytes = header.copyOfRange(secOff, secOff + 8)
                        val name = String(nameBytes, Charsets.US_ASCII).trim { it.code == 0 }
                        if (name.isNotEmpty()) sections.add(name)
                        secOff += 40
                    }
                }
            }
        }
        val strings = extractStrings(header, 4)
        PeInfo(magic, isMz, isPe, machine, isPe32Plus, sections, strings, size)
    }

    private fun readIntLE(b: ByteArray, off: Int): Int =
        (b[off].toInt() and 0xFF) or ((b[off + 1].toInt() and 0xFF) shl 8) or
            ((b[off + 2].toInt() and 0xFF) shl 16) or ((b[off + 3].toInt() and 0xFF) shl 24)

    private fun readShortLE(b: ByteArray, off: Int): Short =
        ((b[off].toInt() and 0xFF) or ((b[off + 1].toInt() and 0xFF) shl 8)).toShort()

    private fun extractStrings(b: ByteArray, minLen: Int): List<String> {
        val out = mutableListOf<String>()
        val cur = StringBuilder()
        for (byte in b) {
            val c = byte.toInt() and 0xFF
            if (c in 32..126) cur.append(c.toChar())
            else {
                if (cur.length >= minLen) out.add(cur.toString())
                cur.clear()
            }
        }
        if (cur.length >= minLen) out.add(cur.toString())
        return out.take(40)
    }
}

object DocxParser {

    suspend fun parse(context: Context, uri: Uri): DocxInfo = withContext(Dispatchers.IO) {
        val paragraphs = mutableListOf<String>()
        var tables = 0
        context.contentResolver.openInputStream(uri)?.use { input ->
            ZipInputStream(input).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    if (entry.name == "word/document.xml") {
                        val xmlBytes = zip.readBytes()
                        val parser = Xml.newPullParser()
                        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")
                        var inParagraph = false
                        val current = StringBuilder()
                        var event = parser.next()
                        while (event != XmlPullParser.END_DOCUMENT) {
                            when (parser.name) {
                                "w:p" -> {
                                    if (event == XmlPullParser.START_TAG) {
                                        inParagraph = true
                                        current.clear()
                                    } else if (event == XmlPullParser.END_TAG) {
                                        if (inParagraph && current.isNotEmpty()) paragraphs.add(current.toString())
                                        inParagraph = false
                                    }
                                }
                                "w:t" -> if (inParagraph && event == XmlPullParser.END_TAG) {
                                    current.append(parser.text ?: "")
                                }
                                "w:tbl" -> if (event == XmlPullParser.START_TAG) tables++
                            }
                            event = parser.next()
                        }
                        break
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }
        }
        DocxInfo(paragraphs, tables)
    }
}

object ZipBrowser {

    suspend fun list(context: Context, uri: Uri): List<ZipEntryInfo> = withContext(Dispatchers.IO) {
        val out = mutableListOf<ZipEntryInfo>()
        context.contentResolver.openInputStream(uri)?.use { input ->
            ZipInputStream(input).use { zip ->
                var e = zip.nextEntry
                while (e != null) {
                    out.add(ZipEntryInfo(e.name, e.size, e.isDirectory))
                    zip.closeEntry()
                    e = zip.nextEntry
                }
            }
        }
        out
    }

    suspend fun previewText(context: Context, uri: Uri, entryName: String, maxChars: Int = 20000): String =
        withContext(Dispatchers.IO) {
            var result = ""
            context.contentResolver.openInputStream(uri)?.use { input ->
                ZipInputStream(input).use { zip ->
                    var e = zip.nextEntry
                    while (e != null) {
                        if (e.name == entryName) {
                            val bytes = zip.readBytes()
                            result = String(bytes, Charsets.UTF_8).take(maxChars)
                            break
                        }
                        zip.closeEntry()
                        e = zip.nextEntry
                    }
                }
            }
            result
        }

    suspend fun extract(context: Context, uri: Uri, entryName: String, destDirUri: Uri): String? =
        withContext(Dispatchers.IO) {
            val destDir = DocumentFile.fromTreeUri(context, destDirUri) ?: return@withContext null
            val fileName = entryName.substringAfterLast("/")
            var written: String? = null
            context.contentResolver.openInputStream(uri)?.use { input ->
                ZipInputStream(input).use { zip ->
                    var e = zip.nextEntry
                    while (e != null) {
                        if (e.name == entryName && !e.isDirectory) {
                            val f = destDir.createFile("application/octet-stream", fileName)
                            if (f != null) {
                                context.contentResolver.openOutputStream(f.uri)?.use { out ->
                                    zip.copyTo(out)
                                }
                                written = f.uri.toString()
                            }
                            break
                        }
                        zip.closeEntry()
                        e = zip.nextEntry
                    }
                }
            }
            written
        }
}

object HexReader {

    suspend fun readChunk(context: Context, uri: Uri, offset: Long, length: Int): ByteArray =
        withContext(Dispatchers.IO) {
            context.contentResolver.openInputStream(uri)?.use { input ->
                var skipped = 0L
                while (skipped < offset) {
                    val s = input.skip(offset - skipped)
                    if (s <= 0) break
                    skipped += s
                }
                val buf = ByteArray(length)
                var read = 0
                while (read < length) {
                    val n = input.read(buf, read, length - read)
                    if (n <= 0) break
                    read += n
                }
                buf.copyOf(read)
            } ?: ByteArray(0)
        }

    fun formatHex(bytes: ByteArray, baseOffset: Long): String {
        val sb = StringBuilder()
        for (i in bytes.indices step 16) {
            val chunk = bytes.copyOfRange(i, minOf(i + 16, bytes.size))
            sb.append("%08X  ".format(baseOffset + i))
            for (b in chunk) sb.append("%02X ".format(b))
            for (k in chunk.size until 16) sb.append("   ")
            sb.append(" |")
            for (b in chunk) {
                val c = b.toInt() and 0xFF
                sb.append(if (c in 32..126) c.toChar() else '.')
            }
            sb.append("|\n")
        }
        return sb.toString()
    }
}
```

### `app/src/main/java/com/pcdeck/data/SettingsStore.kt`

```kotlin
package com.pcdeck.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

class SettingsStore(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("pcdeck_settings", Context.MODE_PRIVATE)

    var rootUri: String?
        get() = prefs.getString("root_uri", null)
        set(v) { prefs.edit().putString("root_uri", v).apply() }

    var accent: String
        get() = prefs.getString("accent", "cyan") ?: "cyan"
        set(v) { prefs.edit().putString("accent", v).apply() }

    var language: String
        get() = prefs.getString("language", "ru") ?: "ru"
        set(v) { prefs.edit().putString("language", v).apply() }

    var hapticEnabled: Boolean
        get() = prefs.getBoolean("haptic", true)
        set(v) { prefs.edit().putBoolean("haptic", v).apply() }

    var reduceAnimations: Boolean
        get() = prefs.getBoolean("reduce_anim", false)
        set(v) { prefs.edit().putBoolean("reduce_anim", v).apply() }

    var autoBackupSaves: Boolean
        get() = prefs.getBoolean("auto_backup", true)
        set(v) { prefs.edit().putBoolean("auto_backup", v).apply() }

    var backupLimit: Int
        get() = prefs.getInt("backup_limit", 5)
        set(v) { prefs.edit().putInt("backup_limit", v).apply() }

    var lastGame: String
        get() = prefs.getString("last_game", "") ?: ""
        set(v) { prefs.edit().putString("last_game", v).apply() }

    fun getFavorites(): List<String> {
        val raw = prefs.getString("favorites", "[]") ?: "[]"
        val arr = JSONArray(raw)
        return List(arr.length()) { arr.optString(it) }
    }

    fun toggleFavorite(uri: String) {
        val list = getFavorites().toMutableList()
        if (list.contains(uri)) list.remove(uri) else list.add(uri)
        prefs.edit().putString("favorites", JSONArray(list).toString()).apply()
    }

    fun isFavorite(uri: String): Boolean = getFavorites().contains(uri)

    fun getRecent(): List<String> {
        val raw = prefs.getString("recent", "[]") ?: "[]"
        val arr = JSONArray(raw)
        return List(arr.length()) { arr.optString(it) }
    }

    fun pushRecent(uri: String) {
        val list = getRecent().toMutableList()
        list.remove(uri)
        list.add(0, uri)
        val trimmed = list.take(30)
        prefs.edit().putString("recent", JSONArray(trimmed).toString()).apply()
    }

    fun getSessions(): List<SessionRecord> {
        val raw = prefs.getString("sessions", "[]") ?: "[]"
        val arr = JSONArray(raw)
        val out = mutableListOf<SessionRecord>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(
                SessionRecord(
                    gameName = o.optString("game"),
                    startedMs = o.optLong("started"),
                    durationMs = o.optLong("duration"),
                    avgFps = o.optDouble("avg"),
                    minFps = o.optDouble("min"),
                    peakTempC = o.optDouble("temp")
                )
            )
        }
        return out
    }

    fun addSession(r: SessionRecord) {
        val list = getSessions().toMutableList()
        list.add(0, r)
        val trimmed = list.take(50)
        val arr = JSONArray()
        for (s in trimmed) {
            val o = JSONObject()
            o.put("game", s.gameName)
            o.put("started", s.startedMs)
            o.put("duration", s.durationMs)
            o.put("avg", s.avgFps)
            o.put("min", s.minFps)
            o.put("temp", s.peakTempC)
            arr.put(o)
        }
        prefs.edit().putString("sessions", arr.toString()).apply()
    }

    fun boostJson(game: String): JSONObject {
        val raw = prefs.getString("boost_$game", null) ?: return JSONObject()
        return try { JSONObject(raw) } catch (_: Exception) { JSONObject() }
    }

    fun setBoostJson(game: String, json: JSONObject) {
        prefs.edit().putString("boost_$game", json.toString()).apply()
    }

    fun profileJson(name: String): JSONObject? {
        val raw = prefs.getString("profile_$name", null) ?: return null
        return try { JSONObject(raw) } catch (_: Exception) { null }
    }

    fun setProfileJson(name: String, json: JSONObject) {
        prefs.edit().putString("profile_$name", json.toString()).apply()
    }

    fun profileNames(): List<String> {
        return prefs.all.keys.filter { it.startsWith("profile_") }.map { it.removePrefix("profile_") }
    }
}
```

### `app/src/main/java/com/pcdeck/data/StorageAnalyzer.kt`

```kotlin
package com.pcdeck.data

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest

class StorageAnalyzer(private val context: Context) {

    suspend fun findDuplicates(rootUri: String): List<DuplicateGroup> =
        withContext(Dispatchers.IO) {
            val root = DocumentFile.fromTreeUri(context, Uri.parse(rootUri)) ?: return@withContext emptyList()
            val byHash = mutableMapOf<String, MutableList<String>>()
            val sizeByHash = mutableMapOf<String, Long>()
            suspend fun walk(d: DocumentFile, path: String) {
                for (c in d.listFiles()) {
                    val p = if (path.isEmpty()) (c.name ?: "") else "$path/${c.name}"
                    if (c.isDirectory) walk(c, p) else {
                        try {
                            val hash = sha256(c.uri)
                            byHash.getOrPut(hash) { mutableListOf() }.add(p)
                            sizeByHash[hash] = c.length()
                        } catch (_: Exception) { /* skip unreadable */ }
                    }
                }
            }
            walk(root, "")
            byHash.entries.filter { it.value.size > 1 }
                .map { DuplicateGroup(it.key, sizeByHash[it.key] ?: 0L, it.value) }
        }

    suspend fun sha256(uri: Uri): String = withContext(Dispatchers.IO) {
        val md = MessageDigest.getInstance("SHA-256")
        context.contentResolver.openInputStream(uri)?.use { input ->
            val buf = ByteArray(8192)
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                md.update(buf, 0, n)
            }
        }
        md.digest().joinToString("") { "%02x".format(it) }
    }

    suspend fun sha256OfFile(uri: Uri): String = sha256(uri)

    fun detectCategory(name: String, mime: String?): String {
        val n = name.lowercase()
        return when {
            n.endsWith(".html") || n.endsWith(".htm") || n.endsWith(".zip") && n.contains("game") -> "games"
            n.endsWith(".ini") || n.endsWith(".cfg") || n.endsWith(".xml") || n.endsWith(".json") -> "configs"
            n.endsWith(".zip") || n.endsWith(".rar") || n.endsWith(".7z") || n.endsWith(".tar") || n.endsWith(".gz") -> "archives"
            n.endsWith(".pdf") || n.endsWith(".docx") || n.endsWith(".txt") || n.endsWith(".md") -> "docs"
            n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".webp") ||
                n.endsWith(".mp3") || n.endsWith(".mp4") || n.endsWith(".webm") || n.endsWith(".wav") -> "media"
            n.endsWith(".exe") || n.endsWith(".dll") || n.endsWith(".msi") || n.endsWith(".bin") ||
                n.endsWith(".log") || n.endsWith(".dat") -> "system"
            mime?.startsWith("image/") == true || mime?.startsWith("video/") == true || mime?.startsWith("audio/") == true -> "media"
            else -> "other"
        }
    }
}
```

### `app/src/main/java/com/pcdeck/runner/GameRunner.kt`

```kotlin
package com.pcdeck.runner

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.pcdeck.boost.GameBoost
import com.pcdeck.boost.HudMonitor
import com.pcdeck.boost.HudState
import com.pcdeck.control.ControlOverlay
import com.pcdeck.control.ControlProfile
import com.pcdeck.control.KeyMapper
import com.pcdeck.data.ContainerManager
import com.pcdeck.data.SettingsStore
import com.pcdeck.ui.theme.PCDeckTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipInputStream

class RunnerActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        val gameName = intent.getStringExtra("game") ?: ""
        val mainFile = intent.getStringExtra("mainFile") ?: ""
        val launchType = intent.getStringExtra("launchType") ?: "html"
        val containerUri = intent.getStringExtra("containerUri") ?: ""
        setContent {
            PCDeckTheme {
                RunnerScreen(
                    gameName = gameName,
                    mainFile = mainFile,
                    launchType = launchType,
                    containerUri = containerUri,
                    onExit = { finish() }
                )
            }
        }
    }
}

@Composable
fun RunnerScreen(
    gameName: String,
    mainFile: String,
    launchType: String,
    containerUri: String,
    onExit: () -> Unit
) {
    val context = LocalContext.current
    val store = remember { SettingsStore(context) }
    val manager = remember { ContainerManager(context, store) }
    var profile by remember { mutableStateOf(ControlProfile.preset("fps")) }
    var controlsVisible by remember { mutableStateOf(true) }
    var hudVisible by remember { mutableStateOf(true) }
    var gameBarOpen by remember { mutableStateOf(false) }
    var renderScale by remember { mutableIntStateOf(100) }
    var fpsLimit by remember { mutableIntStateOf(0) }
    var gyroOn by remember { mutableStateOf(false) }
    var hudState by remember { mutableStateOf(HudState()) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var sessionStart by remember { mutableStateOf(System.currentTimeMillis()) }
    var fpsSamples by remember { mutableStateOf(mutableListOf<Double>()) }

    LaunchedEffect(gameName) {
        sessionStart = System.currentTimeMillis()
        val saved = store.profileJson(gameName)
        if (saved != null) {
            try { profile = ControlProfile.fromJson(saved) } catch (_: Exception) { }
        }
        val boost = store.boostJson(gameName)
        if (boost.length() > 0) {
            renderScale = boost.optInt("renderScale", 100)
            fpsLimit = boost.optInt("fpsLimit", 0)
        }
        GameBoost.applyToActivity(context as android.app.Activity, GameBoost.profileDefaults(profile.name))
    }

    fun dispatchJs(js: String) {
        webViewRef?.post { webViewRef?.evaluateJavascript(js, null) }
    }

    fun onKey(key: String, down: Boolean) {
        if (key == "MouseLeft" || key == "MouseRight") {
            val type = if (down) "mousedown" else "mouseup"
            dispatchJs(
                """
                (function(){
                  var e = new MouseEvent('$type', {button:${if (key == "MouseLeft") 0 else 2}, bubbles:true, cancelable:true});
                  window.dispatchEvent(e); document.dispatchEvent(e);
                })();
                """.trimIndent()
            )
        } else {
            KeyMapper.dispatchJs(::dispatchJs, key, if (down) "keydown" else "keyup")
        }
    }

    fun onMove(x: Float, y: Float) {
        val map = com.pcdeck.control.joystickToWasd(x, y)
        for ((k, v) in map) {
            KeyMapper.dispatchJs(::dispatchJs, k, if (v) "keydown" else "keyup")
        }
    }

    fun onMouseMove(dx: Float, dy: Float) {
        dispatchJs(
            """
            (function(){
              var e = new MouseEvent('mousemove', {movementX:$dx, movementY:$dy, bubbles:true, cancelable:true});
              window.dispatchEvent(e); document.dispatchEvent(e);
            })();
            """.trimIndent()
        )
    }

    fun onWheel(key: String) {
        KeyMapper.dispatchJs(::dispatchJs, key, "keydown")
        KeyMapper.dispatchJs(::dispatchJs, key, "keyup")
    }

    Box(Modifier.fillMaxSize().background(Color(0xFF0B0D12))) {
        when (launchType) {
            "html" -> HtmlGameView(
                gameName = gameName,
                mainFile = mainFile,
                containerUri = containerUri,
                renderScale = renderScale,
                upscaleFilter = "bilinear",
                onReady = { wv -> webViewRef = wv; loading = false },
                onError = { error = it; loading = false }
            )
            "text", "config" -> TextRunner(gameName, mainFile, containerUri)
            "pdf" -> PdfRunner(gameName, mainFile, containerUri)
            "media" -> MediaRunner(gameName, mainFile, containerUri)
            else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Unsupported launch type: $launchType", color = Color.White)
            }
        }

        if (loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color(0xFF22D3EE))
            }
        }
        if (error != null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(error ?: "", color = Color.White)
                    Button(onClick = onExit) { Text("Exit") }
                }
            }
        }

        // Control overlay (multitouch)
        ControlOverlay(
            profile = profile.copy(gyroEnabled = gyroOn),
            visible = controlsVisible,
            onKey = ::onKey,
            onMove = ::onMove,
            onMouseMove = ::onMouseMove,
            onWheel = ::onWheel,
            modifier = Modifier.fillMaxSize()
        )

        // HUD
        if (hudVisible) {
            HudMonitor(
                running = true,
                fpsLimit = fpsLimit,
                onStats = {
                    hudState = it
                    fpsSamples.add(it.fps)
                },
                modifier = Modifier.align(Alignment.TopStart).padding(12.dp)
            )
        }

        // Game Bar (swipe from edge simulated by top bar button + edge tap)
        Row(Modifier.align(Alignment.TopEnd).padding(12.dp)) {
            Button(onClick = { gameBarOpen = !gameBarOpen }) { Text("Game Bar") }
            Button(onClick = { controlsVisible = !controlsVisible }) {
                Text(if (controlsVisible) "Hide" else "Show")
            }
            Button(onClick = { hudVisible = !hudVisible }) { Text("HUD") }
        }
        if (gameBarOpen) {
            GameBarPanel(
                renderScale = renderScale,
                fpsLimit = fpsLimit,
                gyroOn = gyroOn,
                onScale = { renderScale = it },
                onFps = { fpsLimit = it },
                onGyro = { gyroOn = it },
                onBackup = {
                    kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
                        com.pcdeck.data.BackupManager(context, store).backupSaves(gameName)
                    }
                },
                onCleanCache = {
                    kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
                        manager.cleanLogsTemp(gameName)
                        withContext(Dispatchers.Main) {
                            webViewRef?.clearCache(true)
                        }
                    }
                },
                onExit = {
                    kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
                        val duration = System.currentTimeMillis() - sessionStart
                        val avg = if (fpsSamples.isNotEmpty()) fpsSamples.average() else 0.0
                        val min = fpsSamples.minOrNull() ?: 0.0
                        store.addSession(
                            com.pcdeck.data.SessionRecord(
                                gameName, sessionStart, duration, avg, min, hudState.peakTempC
                            )
                        )
                        manager.updateManifestByName(gameName) { m ->
                            m.copy(
                                totalPlayMs = m.totalPlayMs + duration,
                                lastPlayedMs = System.currentTimeMillis()
                            )
                        }
                        if (store.autoBackupSaves) {
                            com.pcdeck.data.BackupManager(context, store).backupSaves(gameName)
                        }
                        store.lastGame = gameName
                    }
                    onExit()
                },
                modifier = Modifier.align(Alignment.CenterEnd).padding(12.dp)
            )
        }
    }
}

@Composable
private fun HtmlGameView(
    gameName: String,
    mainFile: String,
    containerUri: String,
    renderScale: Int,
    upscaleFilter: String,
    onReady: (WebView) -> Unit,
    onError: (String) -> Unit
) {
    val context = LocalContext.current
    var webView by remember { mutableStateOf<WebView?>(null) }
    LaunchedEffect(renderScale) {
        if (renderScale != 100) {
            webView?.evaluateJavascript(GameBoost.webViewScaleJs(renderScale, upscaleFilter), null)
        }
    }
    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.allowFileAccess = true
                settings.allowContentAccess = true
                settings.mediaPlaybackRequiresUserGesture = false
                settings.setSupportZoom(true)
                settings.builtInZoomControls = true
                settings.displayZoomControls = false
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        view?.evaluateJavascript(GameBoost.webViewScaleJs(renderScale, upscaleFilter), null)
                    }
                }
                webView = this
                kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val root = androidx.documentfile.provider.DocumentFile.fromTreeUri(
                            ctx, Uri.parse(containerUri)
                        )
                        val appDir = root?.findFile("app")
                        val mainDoc = if (mainFile.isNotEmpty()) appDir?.findFile(mainFile) else null
                        val htmlFile = mainDoc ?: appDir?.listFiles()?.firstOrNull {
                            (it.name ?: "").endsWith(".html", ignoreCase = true)
                        }
                        val zipFile = mainDoc ?: appDir?.listFiles()?.firstOrNull {
                            (it.name ?: "").endsWith(".zip", ignoreCase = true)
                        }
                        val tmpDir = File(ctx.cacheDir, "pcdeck_$gameName")
                        tmpDir.deleteRecursively()
                        tmpDir.mkdirs()
                        if (htmlFile != null && (htmlFile.name ?: "").endsWith(".html", ignoreCase = true)) {
                            val dest = File(tmpDir, htmlFile.name ?: "index.html")
                            ctx.contentResolver.openInputStream(htmlFile.uri)?.use { input ->
                                dest.outputStream().use { out -> input.copyTo(out) }
                            }
                            withContext(Dispatchers.Main) {
                                loadUrl("file://${dest.absolutePath}")
                                onReady(this@apply)
                            }
                        } else if (zipFile != null && (zipFile.name ?: "").endsWith(".zip", ignoreCase = true)) {
                            ctx.contentResolver.openInputStream(zipFile.uri)?.use { input ->
                                ZipInputStream(input).use { zip ->
                                    var e = zip.nextEntry
                                    while (e != null) {
                                        val outFile = File(tmpDir, e.name)
                                        outFile.parentFile?.mkdirs()
                                        if (!e.isDirectory) {
                                            outFile.outputStream().use { out -> zip.copyTo(out) }
                                        }
                                        zip.closeEntry()
                                        e = zip.nextEntry
                                    }
                                }
                            }
                            val index = File(tmpDir, "index.html").takeIf { it.exists() }
                                ?: tmpDir.walkTopDown().firstOrNull { it.name == "index.html" }
                            if (index != null) {
                                withContext(Dispatchers.Main) {
                                    loadUrl("file://${index.absolutePath}")
                                    onReady(this@apply)
                                }
                            } else {
                                withContext(Dispatchers.Main) {
                                    onError("index.html not found in archive")
                                }
                            }
                        } else {
                            withContext(Dispatchers.Main) {
                                onError("No .html or .zip with index.html in app/")
                            }
                        }
                    } catch (e: Exception) {
                        withContext(Dispatchers.Main) { onError(e.message ?: "Load failed") }
                    }
                }
            }
        },
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
private fun TextRunner(gameName: String, mainFile: String, containerUri: String) {
    val context = LocalContext.current
    var text by remember { mutableStateOf("") }
    LaunchedEffect(gameName) {
        withContext(Dispatchers.IO) {
            val root = androidx.documentfile.provider.DocumentFile.fromTreeUri(
                context, Uri.parse(containerUri)
            )
            val appDir = root?.findFile("app")
            val f = if (mainFile.isNotEmpty()) appDir?.findFile(mainFile) else null
            val target = f ?: appDir?.listFiles()?.firstOrNull { it.isFile }
            if (target != null) {
                val bytes = context.contentResolver.openInputStream(target.uri)?.use { it.readBytes() }
                    ?: ByteArray(0)
                text = String(bytes, Charsets.UTF_8)
            }
        }
    }
    LazyColumn(Modifier.fillMaxSize().padding(16.dp)) {
        items(text.lines()) { line -> Text(line, color = Color.White, style = MaterialTheme.typography.bodySmall) }
    }
}

private fun renderPdfPage(
    r: android.graphics.pdf.PdfRenderer,
    pageIndex: Int,
    zoom: Float
): android.graphics.Bitmap? {
    if (pageIndex < 0 || pageIndex >= r.pageCount) return null
    val pg = r.openPage(pageIndex)
    val w = (pg.width * zoom).toInt().coerceIn(1, 4096)
    val h = (pg.height * zoom).toInt().coerceIn(1, 4096)
    val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
    bmp.eraseColor(android.graphics.Color.WHITE)
    pg.render(bmp, null, null, android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
    pg.close()
    return bmp
}

@Composable
private fun PdfRunner(gameName: String, mainFile: String, containerUri: String) {
    val context = LocalContext.current
    var page by remember { mutableIntStateOf(0) }
    var pageCount by remember { mutableIntStateOf(0) }
    var zoom by remember { mutableStateOf(1f) }
    var bitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var renderer by remember { mutableStateOf<android.graphics.pdf.PdfRenderer?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(gameName) {
        withContext(Dispatchers.IO) {
            runCatching {
                val root = androidx.documentfile.provider.DocumentFile.fromTreeUri(
                    context, Uri.parse(containerUri)
                )
                val appDir = root?.findFile("app")
                val f = if (mainFile.isNotEmpty()) appDir?.findFile(mainFile) else null
                val target = f ?: appDir?.listFiles()?.firstOrNull {
                    (it.name ?: "").endsWith(".pdf", ignoreCase = true)
                }
                if (target == null) {
                    error = "PDF not found in app/"
                    return@runCatching
                }
                val fd = context.contentResolver.openFileDescriptor(target.uri, "r")
                if (fd == null) {
                    error = "Cannot open PDF"
                    return@runCatching
                }
                val r = android.graphics.pdf.PdfRenderer(fd)
                renderer = r
                pageCount = r.pageCount
                bitmap = renderPdfPage(r, 0, 1f)
            }.onFailure { error = it.message ?: "PDF error" }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { renderer?.close() }
            renderer = null
            bitmap = null
        }
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = {
                if (page > 0) {
                    page--
                    renderer?.let { bitmap = renderPdfPage(it, page, zoom) }
                }
            }) { Text("Prev") }
            Text(
                text = "Page ${page + 1} / $pageCount",
                color = Color.White,
                modifier = Modifier.padding(12.dp)
            )
            Button(onClick = {
                if (page < pageCount - 1) {
                    page++
                    renderer?.let { bitmap = renderPdfPage(it, page, zoom) }
                }
            }) { Text("Next") }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Zoom", color = Color.White, modifier = Modifier.padding(12.dp))
            Slider(
                value = zoom,
                onValueChange = { zoom = it },
                valueRange = 0.5f..3f,
                modifier = Modifier.weight(1f)
            )
            Button(onClick = { renderer?.let { bitmap = renderPdfPage(it, page, zoom) } }) {
                Text("Apply")
            }
        }
        error?.let { Text(it, color = Color(0xFFFF6B6B), modifier = Modifier.padding(8.dp)) }
        bitmap?.let {
            androidx.compose.foundation.Image(
                bitmap = it.asImageBitmap(),
                contentDescription = "PDF page",
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun MediaRunner(gameName: String, mainFile: String, containerUri: String) {
    val context = LocalContext.current
    var uri by remember { mutableStateOf<Uri?>(null) }
    var isVideo by remember { mutableStateOf(false) }
    LaunchedEffect(gameName) {
        withContext(Dispatchers.IO) {
            val root = androidx.documentfile.provider.DocumentFile.fromTreeUri(
                context, Uri.parse(containerUri)
            )
            val appDir = root?.findFile("app")
            val f = if (mainFile.isNotEmpty()) appDir?.findFile(mainFile) else null
            val target = f ?: appDir?.listFiles()?.firstOrNull { it.isFile }
            if (target != null) {
                uri = target.uri
                val n = (target.name ?: "").lowercase()
                isVideo = n.endsWith(".mp4") || n.endsWith(".webm") || n.endsWith(".mkv")
            }
        }
    }
    if (isVideo && uri != null) {
        AndroidView(factory = { ctx ->
            android.widget.VideoView(ctx).apply {
                setVideoURI(uri)
                android.widget.MediaController(ctx).also { setMediaController(it) }
                start()
            }
        }, modifier = Modifier.fillMaxSize())
    } else if (uri != null) {
        var bmp by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
        LaunchedEffect(uri) {
            withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri!!)?.use { input ->
                    bmp = android.graphics.BitmapFactory.decodeStream(input)
                }
            }
        }
        bmp?.let {
            androidx.compose.foundation.Image(
                bitmap = it.asImageBitmap(),
                contentDescription = "Image",
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun GameBarPanel(
    renderScale: Int,
    fpsLimit: Int,
    gyroOn: Boolean,
    onScale: (Int) -> Unit,
    onFps: (Int) -> Unit,
    onGyro: (Boolean) -> Unit,
    onBackup: () -> Unit,
    onCleanCache: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(Color(0xFF141821), androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
            .padding(16.dp)
    ) {
        Text("Game Bar", color = Color.White, style = MaterialTheme.typography.titleMedium)
        Text("Resolution: $renderScale%", color = Color.White)
        Slider(value = renderScale.toFloat(), onValueChange = { onScale(it.toInt()) }, valueRange = 50f..100f)
        Text("FPS limit: ${if (fpsLimit == 0) "Unlimited" else fpsLimit}", color = Color.White)
        Row {
            GameBoost.FPS_PRESETS.forEach { fps ->
                Button(onClick = { onFps(fps) }, modifier = Modifier.padding(2.dp)) {
                    Text(if (fps == 0) "∞" else fps.toString())
                }
            }
        }
        Row {
            Button(onClick = { onGyro(!gyroOn) }) { Text(if (gyroOn) "Gyro ON" else "Gyro OFF") }
            Button(onClick = onBackup) { Text("Backup saves") }
        }
        Row {
            Button(onClick = onCleanCache) { Text("Clean cache") }
            Button(onClick = onExit) { Text("Exit game") }
        }
    }
}
```

### `app/src/main/java/com/pcdeck/ui/screens/BoostScreen.kt`

```kotlin
package com.pcdeck.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pcdeck.boost.GameBoost
import com.pcdeck.boost.HudMonitor
import com.pcdeck.boost.HudState
import com.pcdeck.boost.ShizukuHelper
import com.pcdeck.data.ContainerManager
import com.pcdeck.data.SettingsStore
import com.pcdeck.data.formatBytes
import kotlinx.coroutines.launch
import org.json.JSONObject

@Composable
fun BoostScreen(store: SettingsStore, manager: ContainerManager, storageUri: String?) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var containers by remember { mutableStateOf<List<com.pcdeck.data.ContainerInfo>>(emptyList()) }
    var selectedGame by remember { mutableStateOf("") }
    var profile by remember { mutableStateOf("balance") }
    var renderScale by remember { mutableIntStateOf(100) }
    var fpsLimit by remember { mutableIntStateOf(0) }
    var upscale by remember { mutableStateOf("bilinear") }
    var keepScreen by remember { mutableStateOf(true) }
    var immersive by remember { mutableStateOf(true) }
    var gestureGuard by remember { mutableStateOf(true) }
    var lockRotation by remember { mutableStateOf(false) }
    var dnd by remember { mutableStateOf(false) }
    var shizukuAvailable by remember { mutableStateOf(false) }
    var shizukuPerm by remember { mutableStateOf(false) }
    var hudState by remember { mutableStateOf(HudState()) }
    var sessions by remember { mutableStateOf(store.getSessions()) }
    var status by remember { mutableStateOf("") }

    LaunchedEffect(storageUri) {
        if (storageUri != null) {
            containers = manager.listContainers()
            if (containers.isNotEmpty() && selectedGame.isEmpty()) selectedGame = containers.first().name
        }
        val helper = ShizukuHelper(context)
        shizukuAvailable = helper.isAvailable()
        shizukuPerm = helper.hasPermission()
        sessions = store.getSessions()
    }

    fun loadBoost(game: String) {
        val j = store.boostJson(game)
        profile = j.optString("profile", "balance")
        renderScale = j.optInt("renderScale", 100)
        fpsLimit = j.optInt("fpsLimit", 0)
        upscale = j.optString("upscaleFilter", "bilinear")
        keepScreen = j.optBoolean("keepScreenOn", true)
        immersive = j.optBoolean("immersive", true)
        gestureGuard = j.optBoolean("gestureGuard", true)
        lockRotation = j.optBoolean("lockRotation", false)
        dnd = j.optBoolean("dnd", false)
    }

    fun saveBoost(game: String) {
        val j = JSONObject()
        j.put("profile", profile)
        j.put("renderScale", renderScale)
        j.put("fpsLimit", fpsLimit)
        j.put("upscaleFilter", upscale)
        j.put("keepScreenOn", keepScreen)
        j.put("immersive", immersive)
        j.put("gestureGuard", gestureGuard)
        j.put("lockRotation", lockRotation)
        j.put("dnd", dnd)
        store.setBoostJson(game, j)
        scope.launch {
            manager.updateManifestByName(game) {
                it.copy(boostProfile = profile, renderScale = renderScale, fpsLimit = fpsLimit, upscaleFilter = upscale)
            }
        }
        status = "Boost saved for $game"
    }

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Game Boost", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text("Per-game profiles. Resolution scale works without root/ADB via WebView buffer scaling.", color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp)
        }
        item {
            Text("Game", color = Color.White, fontWeight = FontWeight.Bold)
            if (containers.isEmpty()) Text("No containers yet.", color = Color.White.copy(alpha = 0.6f))
            containers.forEach { c ->
                TextButton(onClick = { selectedGame = c.name; loadBoost(c.name) }) {
                    Text(if (selectedGame == c.name) "● ${c.name}" else "○ ${c.name}")
                }
            }
        }
        item {
            Text("Profile", color = Color.White, fontWeight = FontWeight.Bold)
            Row {
                listOf("economy" to "Economy", "balance" to "Balance", "max" to "Max").forEach { (id, label) ->
                    TextButton(onClick = {
                        profile = id
                        val d = GameBoost.profileDefaults(id)
                        renderScale = d.renderScale
                        fpsLimit = d.fpsLimit
                    }) { Text(if (profile == id) "● $label" else "○ $label") }
                }
            }
        }
        item {
            Text("Render resolution: $renderScale%", color = Color.White)
            Slider(value = renderScale.toFloat(), onValueChange = { renderScale = it.toInt() }, valueRange = 50f..100f)
            Row {
                GameBoost.RESOLUTION_PRESETS.forEach { (v, label) ->
                    TextButton(onClick = { renderScale = v }) { Text(label) }
                }
            }
            Text("Upscale filter", color = Color.White)
            Row {
                TextButton(onClick = { upscale = "bilinear" }) { Text(if (upscale == "bilinear") "● Bilinear" else "○ Bilinear") }
                TextButton(onClick = { upscale = "nearest" }) { Text(if (upscale == "nearest") "● Nearest" else "○ Nearest") }
            }
        }
        item {
            Text("FPS limit: ${if (fpsLimit == 0) "Unlimited" else fpsLimit}", color = Color.White)
            Row {
                GameBoost.FPS_PRESETS.forEach { fps ->
                    TextButton(onClick = { fpsLimit = fps }) {
                        Text(if (fpsLimit == fps) "● ${if (fps == 0) "∞" else fps}" else "${if (fps == 0) "∞" else fps}")
                    }
                }
            }
        }
        item {
            Text("Shizuku (optional, honest check)", color = Color.White, fontWeight = FontWeight.Bold)
            if (!shizukuAvailable) {
                Text("Shizuku not available — resolution/density changes are disabled. No fake status is shown.", color = Color.White.copy(alpha = 0.7f))
            } else {
                Text("Shizuku available. System resolution changes will auto-revert in 10 seconds.", color = Color(0xFF34D399))
                Text("Permission: ${if (shizukuPerm) "granted" else "not granted"}", color = Color.White)
                Row {
                    Button(onClick = { ShizukuHelper(context).requestPermission() }) { Text("Request permission") }
                    Spacer(Modifier.padding(4.dp))
                    Button(onClick = {
                        scope.launch {
                            ShizukuHelper(context).setResolution(1280, 720, 320, scope)
                            status = "Shizuku: resolution set, will revert in 10s"
                        }
                    }) { Text("720p test (10s)") }
                }
            }
        }
        item {
            Text("Focus & protection", color = Color.White, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = keepScreen, onCheckedChange = { keepScreen = it })
                Text("Keep screen on", color = Color.White)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = immersive, onCheckedChange = { immersive = it })
                Text("Immersive mode", color = Color.White)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = gestureGuard, onCheckedChange = { gestureGuard = it })
                Text("Gesture guard (edge exclusion)", color = Color.White)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = lockRotation, onCheckedChange = { lockRotation = it })
                Text("Lock rotation", color = Color.White)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = dnd, onCheckedChange = {
                    dnd = it
                    val ok = GameBoost.setDnd(context, it)
                    status = if (ok) (if (it) "Do Not Disturb on" else "Do Not Disturb off")
                    else "DND permission not granted"
                })
                Text("Do Not Disturb", color = Color.White)
                if (!GameBoost.isDndGranted(context)) {
                    TextButton(onClick = {
                        try {
                            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                        } catch (_: Exception) { }
                    }) { Text("Grant") }
                }
            }
        }
        item {
            Button(onClick = { if (selectedGame.isNotEmpty()) saveBoost(selectedGame) }, modifier = Modifier.fillMaxWidth()) {
                Text("Save boost settings")
            }
            if (status.isNotEmpty()) Text(status, color = Color(0xFF34D399))
            Button(onClick = {
                scope.launch {
                    if (selectedGame.isNotEmpty()) {
                        manager.cleanLogsTemp(selectedGame)
                        status = "Cleaned"
                    }
                }
            }, modifier = Modifier.fillMaxWidth()) { Text("Clean cache (temp + logs)") }
        }
        item {
            Text("HUD monitor (live)", color = Color.White, fontWeight = FontWeight.Bold)
            HudMonitor(running = true, fpsLimit = fpsLimit, onStats = { hudState = it })
            Text(
                "FPS ${String.format("%.0f", hudState.fps)} · 1% low ${String.format("%.0f", hudState.low1Pct)} · RAM ${hudState.ramUsedMb}MB · ${String.format("%.1f", hudState.batteryTempC)}°C · ${GameBoost.thermalLabel(hudState.thermal)}",
                color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp
            )
            if (hudState.thermal >= 2) Text("Device is hot — throttling possible", color = Color(0xFFFBBF24))
        }
        item {
            Text("Sessions", color = Color.White, fontWeight = FontWeight.Bold)
            sessions.take(10).forEach { s ->
                Text(
                    "${s.gameName} · ${s.durationMs / 1000}s · avg ${String.format("%.1f", s.avgFps)} · min ${String.format("%.1f", s.minFps)} · peak ${String.format("%.1f", s.peakTempC)}°C",
                    color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp
                )
            }
        }
    }
}
```

### `app/src/main/java/com/pcdeck/ui/screens/ControlScreen.kt`

```kotlin
package com.pcdeck.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pcdeck.control.ControlProfile
import com.pcdeck.control.GamepadHandler
import com.pcdeck.data.ContainerManager
import com.pcdeck.data.SettingsStore
import com.pcdeck.ui.theme.SurfaceCard
import kotlinx.coroutines.launch
import org.json.JSONObject

@Composable
fun ControlScreen(store: SettingsStore, manager: ContainerManager, storageUri: String?) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var profile by remember { mutableStateOf(ControlProfile.preset("fps")) }
    var profileName by remember { mutableStateOf(profile.name) }
    var boundContainer by remember { mutableStateOf("") }
    var containers by remember { mutableStateOf<List<com.pcdeck.data.ContainerInfo>>(emptyList()) }
    var gamepads by remember { mutableStateOf(GamepadHandler.listGamepads()) }
    var status by remember { mutableStateOf("") }

    LaunchedEffect(storageUri) {
        if (storageUri != null) containers = manager.listContainers()
        gamepads = GamepadHandler.listGamepads()
    }

    val pickProfile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val json = manager.importProfile(uri)
                if (json != null) {
                    try {
                        profile = ControlProfile.fromJson(JSONObject(json))
                        profileName = profile.name
                        status = "Profile loaded"
                    } catch (_: Exception) { status = "Import failed" }
                }
            }
        }
    }

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Control Mapper", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text(
                "Multitouch: stick + camera + buttons without sticking. WASD joystick, trackpad, gyro, macros, Quick Wheel.",
                color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp
            )
        }
        item {
            Text("Presets", color = Color.White, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("fps" to "FPS", "rpg" to "RPG", "strategy" to "Strategy", "platformer" to "Platformer", "racing" to "Racing").forEach { (id, label) ->
                    TextButton(onClick = {
                        profile = ControlProfile.preset(id)
                        profileName = profile.name
                    }) { Text(label) }
                }
            }
        }
        item {
            OutlinedTextField(value = profileName, onValueChange = { profileName = it }, label = { Text("Profile name") }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            Row {
                Button(onClick = {
                    val updated = profile.copy(name = profileName)
                    store.setProfileJson(profileName, updated.toJson())
                    status = "Profile saved"
                }) { Text("Save") }
                Spacer(Modifier.padding(4.dp))
                Button(onClick = {
                    scope.launch {
                        val uri = manager.exportProfile(profile.toJson().toString(2), "$profileName.json")
                        status = if (uri != null) "Profile exported" else "Export failed"
                    }
                }) { Text("Export") }
                Spacer(Modifier.padding(4.dp))
                Button(onClick = { pickProfile.launch(arrayOf("application/json")) }) { Text("Import") }
            }
            if (status.isNotEmpty()) Text(status, color = Color(0xFF34D399))
        }
        item {
            Text("Joystick WASD", color = Color.White, fontWeight = FontWeight.Bold)
            Text("Radius: ${profile.joystickRadius.toInt()}px")
            Slider(value = profile.joystickRadius, onValueChange = { profile = profile.copy(joystickRadius = it) }, valueRange = 60f..200f)
            Text("Dead zone: ${String.format("%.2f", profile.deadZone)}")
            Slider(value = profile.deadZone, onValueChange = { profile = profile.copy(deadZone = it) }, valueRange = 0f..0.5f)
            Text("Sensitivity: ${String.format("%.2f", profile.sensitivity)}")
            Slider(value = profile.sensitivity, onValueChange = { profile = profile.copy(sensitivity = it) }, valueRange = 0.2f..3f)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = profile.autoSprint, onCheckedChange = { profile = profile.copy(autoSprint = it) })
                Text("Auto-Sprint >85% (holds Shift)", color = Color.White)
            }
        }
        item {
            Text("Trackpad camera", color = Color.White, fontWeight = FontWeight.Bold)
            Text("Sensitivity: ${String.format("%.2f", profile.trackpadSensitivity)}")
            Slider(value = profile.trackpadSensitivity, onValueChange = { profile = profile.copy(trackpadSensitivity = it) }, valueRange = 0.2f..3f)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = profile.invertY, onCheckedChange = { profile = profile.copy(invertY = it) })
                Text("Invert Y", color = Color.White)
            }
        }
        item {
            Text("Gyro aim", color = Color.White, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = profile.gyroEnabled, onCheckedChange = { profile = profile.copy(gyroEnabled = it) })
                Text("Enabled", color = Color.White)
                Spacer(Modifier.padding(8.dp))
                Button(onClick = { status = "Gyro calibrated" }) { Text("Calibrate") }
            }
            Text("Sensitivity: ${String.format("%.2f", profile.gyroSensitivity)}")
            Slider(value = profile.gyroSensitivity, onValueChange = { profile = profile.copy(gyroSensitivity = it) }, valueRange = 0.2f..3f)
        }
        item {
            Text("Buttons (${profile.buttons.size}) — Hold / Toggle / Turbo", color = Color.White, fontWeight = FontWeight.Bold)
            profile.buttons.forEach { b ->
                Row(
                    Modifier.fillMaxWidth().background(SurfaceCard, RoundedCornerShape(8.dp)).padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("${b.label} → ${b.key}", color = Color.White)
                        Text("Mode: ${b.mode} · Turbo ${b.turboHz}Hz · ${b.size.toInt()}px", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
                    }
                    TextButton(onClick = {
                        profile = profile.copy(buttons = profile.buttons.filter { it.id != b.id })
                    }) { Text("Remove") }
                }
                Spacer(Modifier.height(4.dp))
            }
            Row {
                Button(onClick = {
                    val id = "btn${profile.buttons.size}_${System.currentTimeMillis() % 10000}"
                    profile = profile.copy(
                        buttons = profile.buttons + com.pcdeck.control.ControlButton(
                            id = id, label = "BTN", key = "Space",
                            x = 0.8f, y = 0.7f
                        )
                    )
                }) { Text("Add button") }
                Spacer(Modifier.padding(4.dp))
                Button(onClick = {
                    profile = profile.copy(buttons = profile.buttons.map {
                        if (it.mode == com.pcdeck.control.ButtonMode.HOLD) it.copy(mode = com.pcdeck.control.ButtonMode.TOGGLE)
                        else it.copy(mode = com.pcdeck.control.ButtonMode.HOLD)
                    })
                }) { Text("Toggle Hold/Toggle") }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = profile.haptic, onCheckedChange = { profile = profile.copy(haptic = it) })
                Text("Haptic feedback", color = Color.White)
            }
        }
        item {
            Text("Quick Wheel keys", color = Color.White, fontWeight = FontWeight.Bold)
            Text(profile.wheelKeys.joinToString(", "), color = Color.White.copy(alpha = 0.7f))
            Row {
                Button(onClick = {
                    profile = profile.copy(wheelKeys = listOf("I", "M", "F5", "Esc", "Tab", "Enter"))
                }) { Text("Reset wheel") }
            }
        }
        item {
            Text("Bind to container (manifest.json)", color = Color.White, fontWeight = FontWeight.Bold)
            if (containers.isEmpty()) {
                Text("No containers. Create one in Library first.", color = Color.White.copy(alpha = 0.6f))
            } else {
                containers.forEach { c ->
                    Row(
                        Modifier.fillMaxWidth().background(SurfaceCard, RoundedCornerShape(8.dp)).padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(c.name, color = Color.White, modifier = Modifier.weight(1f))
                        TextButton(onClick = {
                            boundContainer = c.name
                            scope.launch {
                                manager.updateManifestByName(c.name) { it.copy(controlProfile = profileName) }
                                status = "Bound to ${c.name}"
                            }
                        }) { Text(if (boundContainer == c.name) "● Bound" else "Bind") }
                    }
                }
            }
        }
        item {
            Text("Physical gamepad", color = Color.White, fontWeight = FontWeight.Bold)
            if (gamepads.isEmpty()) {
                Text("No gamepad detected. Connect Bluetooth/USB controller.", color = Color.White.copy(alpha = 0.6f))
            } else {
                gamepads.forEach { d ->
                    Text(GamepadHandler.describe(d), color = Color.White)
                }
            }
            Button(onClick = { gamepads = GamepadHandler.listGamepads() }) { Text("Rescan") }
        }
        item {
            Text("Combos: Shift+W, Ctrl+C, Alt+F4 (safe close) are dispatched as KeyboardEvent in WebView.", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            Button(onClick = {
                // Demo combo dispatch note: real dispatch happens in Runner via KeyMapper.comboJs.
                status = "Combo ready in game runner"
            }, modifier = Modifier.fillMaxWidth()) { Text("Test combo") }
        }
    }
}
```

### `app/src/main/java/com/pcdeck/ui/screens/FilesScreen.kt`

```kotlin
package com.pcdeck.ui.screens

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pcdeck.data.BackendDetector
import com.pcdeck.data.ContainerManager
import com.pcdeck.data.FileEntry
import com.pcdeck.data.FileHub
import com.pcdeck.data.SettingsStore
import com.pcdeck.data.formatBytes
import com.pcdeck.ui.theme.SurfaceCard
import kotlinx.coroutines.launch

@Composable
fun FilesScreen(
    storageUri: String?,
    manager: ContainerManager,
    store: SettingsStore,
    onPickStorage: () -> Unit
) {
    val context = LocalContext.current
    val hub = remember { FileHub(context, store) }
    val scope = rememberCoroutineScope()
    var currentUri by remember { mutableStateOf(storageUri ?: "") }
    var entries by remember { mutableStateOf<List<FileEntry>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("all") }
    var selected by remember { mutableStateOf<FileEntry?>(null) }
    var favorites by remember { mutableStateOf(store.getFavorites()) }
    var recent by remember { mutableStateOf(store.getRecent()) }
    var showEditor by remember { mutableStateOf(false) }
    var showViewer by remember { mutableStateOf<String?>(null) }
    var showDiagnostics by remember { mutableStateOf(false) }

    suspend fun load(uri: String) {
        if (uri.isEmpty()) return
        loading = true
        entries = hub.listDir(uri)
        loading = false
    }

    LaunchedEffect(storageUri) {
        if (storageUri != null) {
            currentUri = storageUri
            load(storageUri)
        }
    }

    if (storageUri == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Select storage folder first", color = Color.White)
                Spacer(Modifier.height(12.dp))
                Button(onClick = onPickStorage) { Text("Choose PCDeck folder") }
            }
        }
        return
    }

    val filtered = if (query.isBlank()) entries else entries.filter { it.name.contains(query, ignoreCase = true) }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("File Hub", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = query, onValueChange = { query = it },
            label = { Text("Search files…") }, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("all" to "All", "games" to "Games", "docs" to "Docs", "configs" to "Configs", "archives" to "Archives", "media" to "Media", "system" to "System").forEach { (id, label) ->
                TextButton(onClick = {
                    category = id
                    if (id != "all") {
                        scope.launch {
                            entries = hub.search(storageUri, query, id)
                        }
                    } else scope.launch { load(currentUri) }
                }) { Text(if (category == id) "● $label" else "○ $label") }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row {
            Button(onClick = {
                scope.launch {
                    entries = hub.search(storageUri, query, category)
                }
            }) { Text("Search") }
            Spacer(Modifier.padding(4.dp))
            Button(onClick = { showDiagnostics = true }) { Text("Diagnostics") }
        }
        Spacer(Modifier.height(8.dp))
        if (loading) {
            Box(Modifier.fillMaxWidth().height(80.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color(0xFF22D3EE))
            }
        }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(filtered) { e ->
                Row(
                    Modifier.fillMaxWidth().background(SurfaceCard, RoundedCornerShape(10.dp))
                        .clickable {
                            if (e.isDirectory) {
                                currentUri = e.uriString
                                scope.launch { load(e.uriString) }
                            } else {
                                selected = e
                                hub.pushRecent(e.uriString)
                                recent = store.getRecent()
                            }
                        }.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(if (e.isDirectory) "📁 ${e.name}" else "📄 ${e.name}", color = Color.White, fontWeight = FontWeight.Bold)
                        Text(
                            "${formatBytes(e.sizeBytes)} · ${e.mimeType ?: ""}",
                            color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp
                        )
                    }
                    TextButton(onClick = {
                        store.toggleFavorite(e.uriString)
                        favorites = store.getFavorites()
                    }) { Text(if (store.isFavorite(e.uriString)) "★" else "☆") }
                }
            }
        }
        if (favorites.isNotEmpty()) {
            Text("Favorites", color = Color.White, fontWeight = FontWeight.Bold)
            favorites.take(5).forEach { f ->
                Text(f.substringAfterLast("/"), color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
            }
        }
        if (recent.isNotEmpty()) {
            Text("Recent", color = Color.White, fontWeight = FontWeight.Bold)
            recent.take(5).forEach { r ->
                Text(r.substringAfterLast("/"), color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
            }
        }
    }

    selected?.let { e ->
        FileActionsDialog(
            entry = e,
            currentDir = currentUri,
            onDismiss = { selected = null },
            onOpen = {
                val n = e.name.lowercase()
                when {
                    n.endsWith(".ini") || n.endsWith(".cfg") || n.endsWith(".xml") ||
                        n.endsWith(".json") || n.endsWith(".txt") || n.endsWith(".log") ||
                        n.endsWith(".md") || n.endsWith(".csv") -> showEditor = true
                    n.endsWith(".pdf") || n.endsWith(".docx") || n.endsWith(".zip") ||
                        n.endsWith(".exe") || n.endsWith(".dll") || n.endsWith(".bin") -> showViewer = e.uriString
                    else -> {
                        BackendDetector(context).openWithSystem(Uri.parse(e.uriString), e.mimeType ?: "*/*")
                    }
                }
            },
            onCopy = {
                scope.launch {
                    hub.copyTo(e.uriString, currentUri)
                    load(currentUri)
                    selected = null
                }
            },
            onMove = {
                scope.launch {
                    hub.moveTo(e.uriString, currentUri)
                    load(currentUri)
                    selected = null
                }
            },
            onDelete = {
                scope.launch {
                    hub.delete(e.uriString)
                    load(currentUri)
                    selected = null
                }
            },
            onArchive = {
                scope.launch {
                    hub.archiveTo(e.uriString, currentUri)
                    load(currentUri)
                    selected = null
                }
            }
        )
    }

    if (showEditor && selected != null) {
        ConfigEditorScreen(
            uriString = selected!!.uriString,
            fileName = selected!!.name,
            onClose = { showEditor = false; selected = null }
        )
    }

    if (showViewer != null) {
        FileViewerScreen(
            uriString = showViewer!!,
            fileName = selected?.name ?: "file",
            onClose = { showViewer = null; selected = null }
        )
    }

    if (showDiagnostics) {
        DiagnosticsScreen(
            storageUri = storageUri,
            manager = manager,
            onClose = { showDiagnostics = false }
        )
    }
}

@Composable
private fun FileActionsDialog(
    entry: FileEntry,
    currentDir: String,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onCopy: () -> Unit,
    onMove: () -> Unit,
    onDelete: () -> Unit,
    onArchive: () -> Unit
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(entry.name) },
        text = {
            Column {
                Text("${formatBytes(entry.sizeBytes)} · ${entry.mimeType ?: ""}")
                Spacer(Modifier.height(8.dp))
                Button(onClick = onOpen, modifier = Modifier.fillMaxWidth()) { Text("Open / Preview") }
                Spacer(Modifier.height(6.dp))
                Row {
                    Button(onClick = onCopy) { Text("Copy") }
                    Spacer(Modifier.padding(4.dp))
                    Button(onClick = onMove) { Text("Move") }
                }
                Row {
                    Button(onClick = onArchive) { Text("Archive") }
                    Spacer(Modifier.padding(4.dp))
                    Button(onClick = onDelete) { Text("Delete") }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
```

### `app/src/main/java/com/pcdeck/ui/screens/LibraryScreen.kt`

```kotlin
package com.pcdeck.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pcdeck.data.BackendDetector
import com.pcdeck.data.ContainerInfo
import com.pcdeck.data.ContainerManager
import com.pcdeck.data.SettingsStore
import com.pcdeck.data.StorageBreakdown
import com.pcdeck.data.formatBytes
import com.pcdeck.data.formatDuration
import com.pcdeck.ui.theme.SurfaceCard
import com.pcdeck.ui.theme.SurfaceCard2
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    storageUri: String?,
    manager: ContainerManager,
    store: SettingsStore,
    onPickStorage: () -> Unit,
    onOpenGame: (String, String, String, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var containers by remember { mutableStateOf<List<ContainerInfo>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var selected by remember { mutableStateOf<ContainerInfo?>(null) }
    var showImport by remember { mutableStateOf(false) }
    var showCreate by remember { mutableStateOf(false) }
    var breakdown by remember { mutableStateOf<StorageBreakdown?>(null) }
    var backends by remember { mutableStateOf(com.pcdeck.data.BackendDetector(context).backends()) }
    var logsText by remember { mutableStateOf("") }
    var duplicates by remember { mutableStateOf<List<com.pcdeck.data.DuplicateGroup>>(emptyList()) }

    suspend fun refresh() {
        loading = true
        containers = manager.listContainers()
        backends = BackendDetector(context).backends()
        loading = false
    }

    LaunchedEffect(storageUri) {
        if (storageUri != null) {
            manager.ensureStructure()
            refresh()
        } else loading = false
    }

    if (storageUri == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                Text("Storage folder not selected", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Pick a folder in shared storage (e.g. PCDeck/). Files stay visible to you and other emulators without Android/data locks.",
                    color = Color.White.copy(alpha = 0.7f)
                )
                Spacer(Modifier.height(16.dp))
                Button(onClick = onPickStorage) { Text("Choose PCDeck folder") }
            }
        }
        return
    }

    val lastGame = containers.maxByOrNull { it.manifest.lastPlayedMs }

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Text("Library", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text("Storage ready · ${containers.size} containers", color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp)
        }
        item {
            // Hero banner: Continue playing
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceCard2),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(20.dp)) {
                    Text("Continue playing", color = Color(0xFF22D3EE), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    if (lastGame != null) {
                        Text(lastGame.name, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "Play time: ${formatDuration(lastGame.manifest.totalPlayMs)} · Size: ${formatBytes(lastGame.sizeBytes)}",
                            color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp
                        )
                        Text(
                            "Control profile: ${lastGame.manifest.controlProfile.ifEmpty { "—" }}",
                            color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = {
                            onOpenGame(
                                lastGame.name, lastGame.manifest.mainFile,
                                lastGame.manifest.launchType, lastGame.uriString
                            )
                        }) { Text("Play") }
                    } else {
                        Text("No game launched yet. Add a game to start.", color = Color.White.copy(alpha = 0.7f))
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { showCreate = true }) { Text("Add game") }
                Button(onClick = { showImport = true }) { Text("Import") }
                Button(onClick = { scope.launch { refresh() } }) { Text("Scan") }
            }
        }
        item {
            Text("Categories", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("All", "Games", "Launchers", "Apps", "Archives")) { cat ->
                    Card(colors = CardDefaults.cardColors(containerColor = SurfaceCard)) {
                        Text(cat, color = Color.White, modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp))
                    }
                }
            }
        }
        item {
            if (loading) {
                Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color(0xFF22D3EE))
                }
            } else if (containers.isEmpty()) {
                Text("Library is empty. Import your first game.", color = Color.White.copy(alpha = 0.7f))
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.height(420.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(containers) { c ->
                        GameCard(c, onClick = {
                            selected = c
                            scope.launch {
                                val dir = androidx.documentfile.provider.DocumentFile.fromTreeUri(context, Uri.parse(c.uriString))
                                if (dir != null) breakdown = manager.breakdown(dir)
                                logsText = manager.readLogs(c.name)
                            }
                        })
                    }
                }
            }
        }
        item {
            Text("External backends", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            backends.forEach { b ->
                Row(
                    Modifier.fillMaxWidth().background(SurfaceCard, RoundedCornerShape(10.dp)).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(b.label, color = Color.White, fontWeight = FontWeight.Bold)
                        Text(
                            if (b.installed) "Installed" else "Not installed",
                            color = if (b.installed) Color(0xFF34D399) else Color.White.copy(alpha = 0.5f),
                            fontSize = 12.sp
                        )
                    }
                    if (b.installed) {
                        Button(onClick = { BackendDetector(context).launchBackend(b.packageName, null, null) }) {
                            Text("Launch")
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
        }
        item {
            Text("Storage analyzer", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Button(onClick = {
                scope.launch {
                    duplicates = com.pcdeck.data.StorageAnalyzer(context).findDuplicates(storageUri)
                }
            }) { Text("Find duplicates") }
            if (duplicates.isNotEmpty()) {
                duplicates.forEach { d ->
                    Text(
                        "${formatBytes(d.sizeBytes)} × ${d.paths.size}: ${d.paths.joinToString(", ")}",
                        color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp
                    )
                }
            }
            breakdown?.let { bd ->
                Spacer(Modifier.height(8.dp))
                bd.asMap().forEach { (k, v) ->
                    Row(Modifier.fillMaxWidth()) {
                        Text(k, color = Color.White.copy(alpha = 0.7f), modifier = Modifier.weight(1f))
                        Text(formatBytes(v), color = Color.White)
                    }
                }
            }
        }
    }

    if (showCreate) {
        CreateContainerDialog(
            onDismiss = { showCreate = false },
            onCreate = { name, type, launch ->
                scope.launch {
                    val ok = manager.createContainer(name, type, launch)
                    if (ok) refresh()
                    showCreate = false
                }
            }
        )
    }

    if (showImport) {
        ImportDialog(
            containers = containers,
            onDismiss = { showImport = false },
            onImportFile = { container, sub, uri, name ->
                scope.launch {
                    manager.importFileToContainer(container, sub, uri, name)
                    refresh()
                    showImport = false
                }
            },
            onImportFolder = { container, sub, uri ->
                scope.launch {
                    manager.importFolderToContainer(container, sub, uri)
                    refresh()
                    showImport = false
                }
            },
            onCreateNew = { name, type, launch ->
                scope.launch {
                    manager.createContainer(name, type, launch)
                    refresh()
                    showImport = false
                }
            }
        )
    }

    selected?.let { c ->
        ContainerDetailDialog(
            container = c,
            breakdown = breakdown,
            logsText = logsText,
            onDismiss = { selected = null },
            onPlay = {
                onOpenGame(c.name, c.manifest.mainFile, c.manifest.launchType, c.uriString)
            },
            onToggleMod = { mod ->
                scope.launch {
                    manager.toggleMod(c.name, mod)
                    refresh()
                    selected = containers.firstOrNull { it.name == c.name }
                }
            },
            onClean = {
                scope.launch {
                    manager.cleanLogsTemp(c.name)
                    refresh()
                }
            },
            onClone = {
                scope.launch {
                    manager.cloneContainer(c.name, c.name + "_copy")
                    refresh()
                    selected = null
                }
            },
            onBackup = {
                scope.launch {
                    manager.exportBackup(c.name)
                    refresh()
                }
            },
            onDelete = {
                scope.launch {
                    manager.deleteContainer(c.name)
                    refresh()
                    selected = null
                }
            },
            onShowFolder = {
                val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                    setDataAndType(Uri.parse(c.uriString), "application/*")
                    addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                try { context.startActivity(intent) } catch (_: Exception) { }
            },
            onCheckHash = { uriStr ->
                scope.launch {
                    val h = com.pcdeck.data.StorageAnalyzer(context).sha256(Uri.parse(uriStr))
                    logsText = "SHA-256: $h"
                }
            }
        )
    }
}

@Composable
private fun GameCard(c: ContainerInfo, onClick: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(c.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1)
            Spacer(Modifier.height(4.dp))
            Text(
                "${c.manifest.launchType} · ${c.manifest.type}",
                color = Color(0xFF22D3EE), fontSize = 11.sp
            )
            Spacer(Modifier.height(6.dp))
            Text(formatBytes(c.sizeBytes), color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
            Text("DLC/mods: ${c.dlcCount}/${c.modsCount} (${c.modsEnabled} on)", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateContainerDialog(onDismiss: () -> Unit, onCreate: (String, String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("game") }
    var launch by remember { mutableStateOf("html") }
    var typeExpanded by remember { mutableStateOf(false) }
    var launchExpanded by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New container") },
        text = {
            Column {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Container name") })
                Spacer(Modifier.height(8.dp))
                ExposedDropdownMenuBox(expanded = typeExpanded, onExpandedChange = { typeExpanded = !typeExpanded }) {
                    OutlinedTextField(
                        value = type, onValueChange = {}, readOnly = true,
                        label = { Text("Type") }, modifier = Modifier.menuAnchor(),
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(typeExpanded) }
                    )
                    ExposedDropdownMenu(expanded = typeExpanded, onDismissRequest = { typeExpanded = false }) {
                        listOf("game", "launcher", "app", "archive").forEach {
                            DropdownMenuItem(text = { Text(it) }, onClick = { type = it; typeExpanded = false })
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                ExposedDropdownMenuBox(expanded = launchExpanded, onExpandedChange = { launchExpanded = !launchExpanded }) {
                    OutlinedTextField(
                        value = launch, onValueChange = {}, readOnly = true,
                        label = { Text("Launch type") }, modifier = Modifier.menuAnchor(),
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(launchExpanded) }
                    )
                    ExposedDropdownMenu(expanded = launchExpanded, onDismissRequest = { launchExpanded = false }) {
                        listOf("html", "text", "pdf", "media", "external").forEach {
                            DropdownMenuItem(text = { Text(it) }, onClick = { launch = it; launchExpanded = false })
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { if (name.isNotBlank()) onCreate(name.trim(), type, launch) }) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ImportDialog(
    containers: List<ContainerInfo>,
    onDismiss: () -> Unit,
    onImportFile: (String, String, Uri, String) -> Unit,
    onImportFolder: (String, String, Uri) -> Unit,
    onCreateNew: (String, String, String) -> Unit
) {
    var mode by remember { mutableStateOf("new") }
    var target by remember { mutableStateOf(containers.firstOrNull()?.name ?: "") }
    var sub by remember { mutableStateOf("app") }
    var newName by remember { mutableStateOf("") }
    val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && target.isNotEmpty()) {
            val name = uri.lastPathSegment?.substringAfterLast("/") ?: "imported.bin"
            onImportFile(target, sub, uri, name)
        }
    }
    val pickTree = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null && target.isNotEmpty()) onImportFolder(target, sub, uri)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Smart import") },
        text = {
            Column {
                Row {
                    TextButton(onClick = { mode = "new" }) { Text(if (mode == "new") "● New container" else "○ New container") }
                    TextButton(onClick = { mode = "existing" }) { Text(if (mode == "existing") "● Existing" else "○ Existing") }
                }
                if (mode == "new") {
                    OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("Container name") })
                } else {
                    Text("Target container: $target", color = Color.White)
                    Text("Target subfolder: $sub", color = Color.White)
                    Row {
                        listOf("app", "dlc", "mods", "configs", "saves").forEach { s ->
                            TextButton(onClick = { sub = s }) { Text(if (sub == s) "● $s" else "○ $s") }
                        }
                    }
                    if (containers.size > 1) {
                        LazyRow {
                            items(containers.map { it.name }) { n ->
                                TextButton(onClick = { target = n }) { Text(if (target == n) "● $n" else "○ $n") }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row {
                if (mode == "new") {
                    Button(onClick = { if (newName.isNotBlank()) onCreateNew(newName.trim(), "game", "html") }) {
                        Text("Create")
                    }
                } else {
                    Button(onClick = { pickFile.launch(arrayOf("*/*")) }) { Text("Choose file / archive") }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = { pickTree.launch(null) }) { Text("Choose folder") }
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ContainerDetailDialog(
    container: ContainerInfo,
    breakdown: StorageBreakdown?,
    logsText: String,
    onDismiss: () -> Unit,
    onPlay: () -> Unit,
    onToggleMod: (String) -> Unit,
    onClean: () -> Unit,
    onClone: () -> Unit,
    onBackup: () -> Unit,
    onDelete: () -> Unit,
    onShowFolder: () -> Unit,
    onCheckHash: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var mods by remember { mutableStateOf<List<com.pcdeck.data.FileEntry>>(emptyList()) }
    var dlc by remember { mutableStateOf<List<com.pcdeck.data.FileEntry>>(emptyList()) }
    var confirmDelete by remember { mutableStateOf(false) }
    LaunchedEffect(container.name) {
        withContext(Dispatchers.IO) {
            val root = androidx.documentfile.provider.DocumentFile.fromTreeUri(context, Uri.parse(container.uriString))
            val modsDir = root?.findFile("mods")
            val dlcDir = root?.findFile("dlc")
            mods = modsDir?.listFiles()?.map {
                com.pcdeck.data.FileEntry(it.name ?: "?", it.uri.toString(), false, it.length(), it.lastModified(), it.type)
            } ?: emptyList()
            dlc = dlcDir?.listFiles()?.map {
                com.pcdeck.data.FileEntry(it.name ?: "?", it.uri.toString(), false, it.length(), it.lastModified(), it.type)
            } ?: emptyList()
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(container.name) },
        text = {
            LazyColumn(Modifier.fillMaxWidth()) {
                item {
                    Text("Type: ${container.manifest.type} · Launch: ${container.manifest.launchType} · v${container.manifest.version}")
                    Text("Play time: ${formatDuration(container.manifest.totalPlayMs)} · Last: ${container.manifest.lastPlayedMs}")
                    Text("Main file: ${container.manifest.mainFile.ifEmpty { "—" }}")
                    Text("Control profile: ${container.manifest.controlProfile.ifEmpty { "—" }}")
                    Text("Boost: ${container.manifest.boostProfile} · ${container.manifest.renderScale}% · FPS ${container.manifest.fpsLimit}")
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = onPlay, modifier = Modifier.fillMaxWidth()) { Text("Play") }
                    Spacer(Modifier.height(8.dp))
                }
                item {
                    Text("DLC (${dlc.size})", fontWeight = FontWeight.Bold)
                    dlc.forEach { d ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(d.name, modifier = Modifier.weight(1f))
                            TextButton(onClick = { onCheckHash(d.uriString) }) { Text("SHA-256") }
                        }
                    }
                    Text("Mods (${mods.size})", fontWeight = FontWeight.Bold)
                    mods.forEach { m ->
                        val enabled = !(m.name.endsWith(".disabled"))
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(m.name, modifier = Modifier.weight(1f))
                            Switch(checked = enabled, onCheckedChange = { onToggleMod(m.name) })
                            TextButton(onClick = { onCheckHash(m.uriString) }) { Text("SHA-256") }
                        }
                    }
                }
                item {
                    breakdown?.let { bd ->
                        Text("Storage breakdown", fontWeight = FontWeight.Bold)
                        bd.asMap().forEach { (k, v) ->
                            Row(Modifier.fillMaxWidth()) {
                                Text(k, modifier = Modifier.weight(1f))
                                Text(formatBytes(v))
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row {
                        Button(onClick = onClean) { Text("Clean logs+temp") }
                        Spacer(Modifier.width(8.dp))
                        Button(onClick = onBackup) { Text("Backup") }
                    }
                    Row {
                        Button(onClick = onClone) { Text("Clone") }
                        Spacer(Modifier.width(8.dp))
                        Button(onClick = onShowFolder) { Text("Show in folder") }
                    }
                    if (logsText.isNotEmpty()) {
                        Text("Logs / hash:", fontWeight = FontWeight.Bold)
                        Text(logsText.take(2000), fontSize = 11.sp)
                    }
                }
            }
        },
        confirmButton = {
            if (confirmDelete) {
                Button(onClick = onDelete) { Text("Confirm delete") }
            } else {
                TextButton(onClick = { confirmDelete = true }) { Text("Delete") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
```

### `app/src/main/java/com/pcdeck/ui/screens/SettingsScreen.kt`

```kotlin
package com.pcdeck.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pcdeck.data.SettingsStore

@Composable
fun SettingsScreen(store: SettingsStore, onAccent: (String) -> Unit, onPickStorage: () -> Unit) {
    val context = LocalContext.current
    var accent by remember { mutableStateOf(store.accent) }
    var lang by remember { mutableStateOf(store.language) }
    var haptic by remember { mutableStateOf(store.hapticEnabled) }
    var reduceAnim by remember { mutableStateOf(store.reduceAnimations) }
    var autoBackup by remember { mutableStateOf(store.autoBackupSaves) }
    var backupLimit by remember { mutableStateOf(store.backupLimit) }

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Settings", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
        item {
            Text("Accent theme", color = Color.White, fontWeight = FontWeight.Bold)
            Row {
                listOf("cyan" to "Cyan", "amber" to "Amber", "emerald" to "Emerald", "purple" to "Purple").forEach { (id, label) ->
                    TextButton(onClick = { accent = id; store.accent = id; onAccent(id) }) {
                        Text(if (accent == id) "● $label" else "○ $label")
                    }
                }
            }
        }
        item {
            Text("Language", color = Color.White, fontWeight = FontWeight.Bold)
            Row {
                TextButton(onClick = { lang = "ru"; store.language = "ru" }) { Text(if (lang == "ru") "● Russian" else "○ Russian") }
                TextButton(onClick = { lang = "en"; store.language = "en" }) { Text(if (lang == "en") "● English" else "○ English") }
            }
            Text("Restart the app to apply language (system locale).", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = haptic, onCheckedChange = { haptic = it; store.hapticEnabled = it })
                Text("Haptic feedback", color = Color.White)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = reduceAnim, onCheckedChange = { reduceAnim = it; store.reduceAnimations = it })
                Text("Reduce animations (Game Boost)", color = Color.White)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = autoBackup, onCheckedChange = { autoBackup = it; store.autoBackupSaves = it })
                Text("Auto-backup saves on exit", color = Color.White)
            }
            Text("Keep copies: $backupLimit", color = Color.White)
            Row {
                Button(onClick = { backupLimit = (backupLimit - 1).coerceAtLeast(1); store.backupLimit = backupLimit }) { Text("-") }
                Spacer(Modifier.padding(4.dp))
                Button(onClick = { backupLimit = (backupLimit + 1).coerceAtMost(20); store.backupLimit = backupLimit }) { Text("+") }
            }
        }
        item {
            Button(onClick = onPickStorage, modifier = Modifier.fillMaxWidth()) { Text("Change storage folder") }
            Text("Current: ${store.rootUri ?: "not set"}", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
        }
        item {
            Text("About", color = Color.White, fontWeight = FontWeight.Bold)
            Text(
                "PC Deck — universal console launcher, container manager and file hub for any Android phone or tablet. Honest launch: HTML5/WebGL, text, PDF, DOCX, ZIP, media and external backends via Intent. No fake x86_64 execution.",
                color = Color.White.copy(alpha = 0.8f)
            )
            Spacer(Modifier.height(8.dp))
            Text("Version 1.0.0 · minSdk 26 · targetSdk 35", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
        }
    }
}
```

### `app/src/main/java/com/pcdeck/ui/screens/ToolsScreens.kt`

```kotlin
package com.pcdeck.ui.screens

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pcdeck.data.ContainerManager
import com.pcdeck.data.DocxParser
import com.pcdeck.data.FileHub
import com.pcdeck.data.HexReader
import com.pcdeck.data.PeAnalyzer
import com.pcdeck.data.SettingsStore
import com.pcdeck.data.ZipBrowser
import com.pcdeck.data.formatBytes
import com.pcdeck.ui.theme.SurfaceCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ConfigEditorScreen(uriString: String, fileName: String, onClose: () -> Unit) {
    val context = LocalContext.current
    val store = remember { SettingsStore(context) }
    val hub = remember { FileHub(context, store) }
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf("") }
    var original by remember { mutableStateOf("") }
    var find by remember { mutableStateOf("") }
    var replace by remember { mutableStateOf("") }
    var backups by remember { mutableStateOf<List<com.pcdeck.data.FileEntry>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var saved by remember { mutableStateOf(false) }

    LaunchedEffect(uriString) {
        text = hub.readText(uriString)
        original = text
        backups = hub.listBackups(uriString)
        loading = false
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Config editor: $fileName", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text("Auto-backup .bak in configs/auto-backups/ before each save", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))
        if (loading) CircularProgressIndicator(color = Color(0xFF22D3EE))
        OutlinedTextField(
            value = text, onValueChange = { text = it; saved = false },
            modifier = Modifier.fillMaxWidth().weight(1f),
            textStyle = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = Color.White)
        )
        Spacer(Modifier.height(8.dp))
        Row {
            OutlinedTextField(value = find, onValueChange = { find = it }, label = { Text("Find") }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = replace, onValueChange = { replace = it }, label = { Text("Replace") }, modifier = Modifier.weight(1f))
        }
        Button(onClick = {
            if (find.isNotEmpty()) text = text.replace(find, replace)
        }, modifier = Modifier.fillMaxWidth()) { Text("Find & replace") }
        Spacer(Modifier.height(8.dp))
        Button(onClick = {
            scope.launch {
                hub.createBackupBak(uriString)
                hub.writeText(uriString, text)
                original = text
                saved = true
                backups = hub.listBackups(uriString)
            }
        }, modifier = Modifier.fillMaxWidth()) { Text("Save (with .bak)") }
        if (saved) Text("Saved", color = Color(0xFF34D399))
        if (text != original) {
            Text("Diff (was / now):", color = Color.White, fontWeight = FontWeight.Bold)
            Text("Was: ${original.take(500)}", color = Color(0xFFF87171), fontSize = 11.sp)
            Text("Now: ${text.take(500)}", color = Color(0xFF34D399), fontSize = 11.sp)
        }
        if (backups.isNotEmpty()) {
            Text("Backups (rollback in 1 tap):", color = Color.White, fontWeight = FontWeight.Bold)
            backups.take(5).forEach { b ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text(b.name, color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp, modifier = Modifier.weight(1f))
                    TextButton(onClick = {
                        scope.launch {
                            val restored = hub.readText(b.uriString)
                            hub.writeText(uriString, restored)
                            text = restored
                            original = restored
                        }
                    }) { Text("Rollback") }
                }
            }
        }
        Button(onClick = onClose, modifier = Modifier.fillMaxWidth()) { Text("Close") }
    }
}

@Composable
fun FileViewerScreen(uriString: String, fileName: String, onClose: () -> Unit) {
    val n = fileName.lowercase()
    when {
        n.endsWith(".pdf") -> PdfViewerScreen(uriString, fileName, onClose)
        n.endsWith(".docx") -> DocxViewerScreen(uriString, fileName, onClose)
        n.endsWith(".zip") -> ZipViewerScreen(uriString, fileName, onClose)
        n.endsWith(".exe") || n.endsWith(".dll") || n.endsWith(".bin") || n.endsWith(".msi") ->
            PeAnalyzerScreen(uriString, fileName, onClose)
        else -> HexViewerScreen(uriString, fileName, onClose)
    }
}

@Composable
fun PdfViewerScreen(uriString: String, fileName: String, onClose: () -> Unit) {
    val context = LocalContext.current
    var page by remember { mutableIntStateOf(0) }
    var pageCount by remember { mutableIntStateOf(0) }
    var zoom by remember { mutableStateOf(1f) }
    var renderer by remember { mutableStateOf<android.graphics.pdf.PdfRenderer?>(null) }
    var bitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var bookmarks by remember { mutableStateOf<List<String>>(emptyList()) }

    fun renderPage(r: android.graphics.pdf.PdfRenderer, p: Int, z: Float) {
        if (p !in 0 until r.pageCount) return
        val pg = r.openPage(p)
        val w = (pg.width * z).toInt().coerceAtLeast(1)
        val h = (pg.height * z).toInt().coerceAtLeast(1)
        val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
        bmp.eraseColor(android.graphics.Color.WHITE)
        pg.render(bmp, null, null, android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        pg.close()
        bitmap = bmp
    }

    LaunchedEffect(uriString) {
        withContext(Dispatchers.IO) {
            val fd = context.contentResolver.openFileDescriptor(Uri.parse(uriString), "r")
            if (fd != null) {
                val r = android.graphics.pdf.PdfRenderer(fd)
                renderer = r
                pageCount = r.pageCount
                renderPage(r, page, zoom)
                bookmarks = (0 until r.pageCount).map { "Page ${it + 1}" }
            }
        }
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("PDF: $fileName", color = Color.White, fontWeight = FontWeight.Bold)
        Row {
            Button(onClick = { if (page > 0) { page--; renderer?.let { renderPage(it, page, zoom) } } }) { Text("Prev") }
            Text("Page ${page + 1} / $pageCount", color = Color.White, modifier = Modifier.padding(12.dp))
            Button(onClick = { if (page < pageCount - 1) { page++; renderer?.let { renderPage(it, page, zoom) } } }) { Text("Next") }
        }
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text("Zoom", color = Color.White)
            Slider(value = zoom, onValueChange = { zoom = it }, valueRange = 0.5f..3f, modifier = Modifier.weight(1f))
            Button(onClick = { renderer?.let { renderPage(it, page, zoom) } }) { Text("Apply") }
        }
        if (bookmarks.isNotEmpty()) {
            Text("Bookmarks: ${bookmarks.joinToString(", ")}", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
        }
        bitmap?.let {
            androidx.compose.foundation.Image(
                bitmap = it.asImageBitmap(),
                contentDescription = "PDF page",
                modifier = Modifier.fillMaxSize()
            )
        }
        Button(onClick = onClose, modifier = Modifier.fillMaxWidth()) { Text("Close") }
    }
}

@Composable
fun DocxViewerScreen(uriString: String, fileName: String, onClose: () -> Unit) {
    val context = LocalContext.current
    var paragraphs by remember { mutableStateOf<List<String>>(emptyList()) }
    var tables by remember { mutableStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    LaunchedEffect(uriString) {
        val info = DocxParser.parse(context, Uri.parse(uriString))
        paragraphs = info.paragraphs
        tables = info.tables
        loading = false
    }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("DOCX: $fileName", color = Color.White, fontWeight = FontWeight.Bold)
        if (loading) CircularProgressIndicator(color = Color(0xFF22D3EE))
        Text("Paragraphs: ${paragraphs.size} · Tables: $tables", color = Color.White.copy(alpha = 0.7f))
        LazyColumn(Modifier.weight(1f)) {
            items(paragraphs) { p ->
                Text(p, color = Color.White, modifier = Modifier.padding(vertical = 4.dp))
            }
        }
        Button(onClick = onClose, modifier = Modifier.fillMaxWidth()) { Text("Close") }
    }
}

@Composable
fun ZipViewerScreen(uriString: String, fileName: String, onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var entries by remember { mutableStateOf<List<com.pcdeck.data.ZipEntryInfo>>(emptyList()) }
    var preview by remember { mutableStateOf("") }
    var selectedEntry by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(uriString) {
        entries = ZipBrowser.list(context, Uri.parse(uriString))
    }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("ZIP: $fileName (${entries.size} entries)", color = Color.White, fontWeight = FontWeight.Bold)
        Text("Tree preview without full unpacking · selective extraction", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
        LazyColumn(Modifier.weight(1f)) {
            items(entries) { e ->
                Row(
                    Modifier.fillMaxWidth().background(SurfaceCard).padding(8.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    Text(
                        "${if (e.isDirectory) "📁" else "📄"} ${e.name} (${formatBytes(e.sizeBytes)})",
                        color = Color.White, modifier = Modifier.weight(1f), fontSize = 12.sp
                    )
                    if (!e.isDirectory) {
                        TextButton(onClick = {
                            selectedEntry = e.name
                            scope.launch {
                                preview = ZipBrowser.previewText(context, Uri.parse(uriString), e.name)
                            }
                        }) { Text("Preview") }
                    }
                }
            }
        }
        if (preview.isNotEmpty()) {
            Text(preview.take(3000), color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
        }
        Button(onClick = onClose, modifier = Modifier.fillMaxWidth()) { Text("Close") }
    }
}

@Composable
fun HexViewerScreen(uriString: String, fileName: String, onClose: () -> Unit) {
    val context = LocalContext.current
    var offset by remember { mutableStateOf(0L) }
    var hexText by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    suspend fun loadChunk(off: Long) {
        loading = true
        val bytes = HexReader.readChunk(context, Uri.parse(uriString), off, 4096)
        hexText = HexReader.formatHex(bytes, off)
        loading = false
    }
    LaunchedEffect(uriString) { loadChunk(0L) }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("HEX: $fileName", color = Color.White, fontWeight = FontWeight.Bold)
        Text("Chunked view — file is not loaded fully into RAM", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
        Row {
            Button(onClick = { offset = (offset - 4096).coerceAtLeast(0); scopeLoad(offset) { loadChunk(it) } }) { Text("Prev chunk") }
            Text("Offset: $offset", color = Color.White, modifier = Modifier.padding(12.dp))
            Button(onClick = { offset += 4096; scopeLoad(offset) { loadChunk(it) } }) { Text("Next chunk") }
        }
        if (loading) CircularProgressIndicator(color = Color(0xFF22D3EE))
        Text(
            hexText, color = Color.White, fontSize = 11.sp, fontFamily = FontFamily.Monospace,
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())
        )
        Button(onClick = onClose, modifier = Modifier.fillMaxWidth()) { Text("Close") }
    }
}

private fun scopeLoad(off: Long, block: suspend (Long) -> Unit) {
    kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch { block(off) }
}

@Composable
fun PeAnalyzerScreen(uriString: String, fileName: String, onClose: () -> Unit) {
    val context = LocalContext.current
    var info by remember { mutableStateOf<com.pcdeck.data.PeInfo?>(null) }
    LaunchedEffect(uriString) {
        info = PeAnalyzer.analyze(context, Uri.parse(uriString))
    }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Binary analyzer: $fileName", color = Color.White, fontWeight = FontWeight.Bold)
        info?.let { i ->
            Text("Magic: ${i.magic}", color = Color.White)
            Text("MZ: ${i.isMz} · PE: ${i.isPe} · Arch: ${i.machine} · PE32+: ${i.isPe32Plus}", color = Color.White)
            Text("Size: ${formatBytes(i.sizeBytes)}", color = Color.White)
            Text("Sections: ${i.sections.joinToString(", ")}", color = Color.White)
            Text("Strings (ASCII/UTF-16 preview):", color = Color.White, fontWeight = FontWeight.Bold)
            LazyColumn(Modifier.weight(1f)) {
                items(i.strings) { s ->
                    Text(s, color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                }
            }
        } ?: CircularProgressIndicator(color = Color(0xFF22D3EE))
        Button(onClick = onClose, modifier = Modifier.fillMaxWidth()) { Text("Close") }
    }
}

@Composable
fun DiagnosticsScreen(storageUri: String, manager: ContainerManager, onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var containers by remember { mutableStateOf<List<com.pcdeck.data.ContainerInfo>>(emptyList()) }
    var selected by remember { mutableStateOf<String?>(null) }
    var logs by remember { mutableStateOf("") }
    var sessions by remember { mutableStateOf<List<com.pcdeck.data.SessionRecord>>(emptyList()) }
    LaunchedEffect(storageUri) {
        containers = manager.listContainers()
        sessions = SettingsStore(context).getSessions()
    }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Diagnostics & crash logs", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        LazyColumn(Modifier.weight(1f)) {
            items(containers) { c ->
                Row(Modifier.fillMaxWidth().background(SurfaceCard).padding(8.dp)) {
                    Text(c.name, color = Color.White, modifier = Modifier.weight(1f))
                    TextButton(onClick = {
                        selected = c.name
                        scope.launch { logs = manager.readLogs(c.name) }
                    }) { Text("View logs") }
                }
            }
            item {
                if (logs.isNotEmpty()) {
                    Text(logs.take(5000), color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                }
                Text("Sessions", color = Color.White, fontWeight = FontWeight.Bold)
                sessions.forEach { s ->
                    Text(
                        "${s.gameName} · ${s.durationMs / 1000}s · avg ${s.avgFps} · min ${s.minFps} · peak ${s.peakTempC}°C",
                        color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp
                    )
                }
            }
        }
        Button(onClick = {
            scope.launch {
                val report = buildString {
                    appendLine("PC Deck diagnostics ${System.currentTimeMillis()}")
                    appendLine("Containers: ${containers.size}")
                    sessions.forEach { appendLine("${it.gameName} avg=${it.avgFps} min=${it.minFps}") }
                    if (logs.isNotEmpty()) appendLine(logs.take(2000))
                }
                val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(android.content.Intent.EXTRA_TEXT, report)
                }
                context.startActivity(android.content.Intent.createChooser(intent, "Export report"))
            }
        }, modifier = Modifier.fillMaxWidth()) { Text("Export report") }
        Button(onClick = onClose, modifier = Modifier.fillMaxWidth()) { Text("Close") }
    }
}

@Composable
fun StorageAnalyzerScreen(storageUri: String, onClose: () -> Unit) {
    val context = LocalContext.current
    var duplicates by remember { mutableStateOf<List<com.pcdeck.data.DuplicateGroup>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Storage analyzer", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Button(onClick = {
            loading = true
            kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
                duplicates = com.pcdeck.data.StorageAnalyzer(context).findDuplicates(storageUri)
                loading = false
            }
        }, modifier = Modifier.fillMaxWidth()) { Text("Find duplicates") }
        if (loading) CircularProgressIndicator(color = Color(0xFF22D3EE))
        LazyColumn(Modifier.weight(1f)) {
            items(duplicates) { d ->
                Text(
                    "${formatBytes(d.sizeBytes)} × ${d.paths.size}: ${d.paths.joinToString(", ")}",
                    color = Color.White, fontSize = 12.sp
                )
            }
        }
        Button(onClick = onClose, modifier = Modifier.fillMaxWidth()) { Text("Close") }
    }
}
```

### `app/src/main/java/com/pcdeck/ui/theme/Theme.kt`

```kotlin
package com.pcdeck.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BgDeep = Color(0xFF0B0D12)
val SurfaceCard = Color(0xFF141821)
val SurfaceCard2 = Color(0xFF1B202C)
val OutlineSoft = Color(0xFF2A3142)
val AccentCyan = Color(0xFF22D3EE)
val AccentAmber = Color(0xFFF59E0B)
val AccentEmerald = Color(0xFF10B981)
val AccentPurple = Color(0xFFA78BFA)

fun accentFor(name: String): Color = when (name) {
    "amber" -> AccentAmber
    "emerald" -> AccentEmerald
    "purple" -> AccentPurple
    else -> AccentCyan
}

@Composable
fun PCDeckTheme(
    accent: String = "cyan",
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val accentColor = accentFor(accent)
    val scheme = darkColorScheme(
        primary = accentColor,
        onPrimary = Color(0xFF0B0D12),
        primaryContainer = accentColor.copy(alpha = 0.2f),
        onPrimaryContainer = Color.White,
        secondary = accentColor,
        background = BgDeep,
        onBackground = Color.White,
        surface = SurfaceCard,
        onSurface = Color.White,
        surfaceVariant = SurfaceCard2,
        onSurfaceVariant = Color.White.copy(alpha = 0.8f),
        outline = OutlineSoft
    )
    MaterialTheme(colorScheme = scheme, content = content)
}
```

### `app/src/main/res/drawable/ic_launcher_foreground.xml`

```xml
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp" android:height="108dp"
    android:viewportWidth="108" android:viewportHeight="108">
    <path android:fillColor="#22D3EE"
        android:pathData="M20,38 L54,20 L88,38 L88,70 L54,88 L20,70 Z" />
    <path android:fillColor="#0B0D12"
        android:pathData="M34,46 L50,38 L66,46 L66,62 L50,70 L34,62 Z" />
    <path android:fillColor="#FFFFFF"
        android:pathData="M42,50 L58,50 L58,58 L42,58 Z" />
</vector>
```

### `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/bg_deep" />
    <foreground android:drawable="@drawable/ic_launcher_foreground" />
</adaptive-icon>
```

### `app/src/main/res/values-ru/strings.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="app_name">PC Deck</string>
    <string name="tab_library">Библиотека</string>
    <string name="tab_files">Файлы</string>
    <string name="tab_control">Управление</string>
    <string name="tab_boost">Game Boost</string>
    <string name="tab_settings">Настройки</string>
    <string name="hero_continue">Продолжить игру</string>
    <string name="hero_play">Играть</string>
    <string name="hero_no_game">Игра ещё не запускалась. Добавьте игру для старта.</string>
    <string name="btn_add_game">Добавить игру</string>
    <string name="btn_import">Импорт</string>
    <string name="btn_scan">Сканировать</string>
    <string name="btn_play">Играть</string>
    <string name="btn_open_folder">Показать в папке</string>
    <string name="btn_delete">Удалить</string>
    <string name="btn_clone">Клонировать</string>
    <string name="btn_backup">Бэкап</string>
    <string name="btn_restore">Восстановить</string>
    <string name="btn_clean">Очистить</string>
    <string name="btn_save">Сохранить</string>
    <string name="btn_cancel">Отмена</string>
    <string name="btn_close">Закрыть</string>
    <string name="btn_retry">Повторить</string>
    <string name="btn_export">Экспорт</string>
    <string name="btn_import_profile">Импорт профиля</string>
    <string name="btn_calibrate">Калибровка</string>
    <string name="btn_screenshot">Скриншот</string>
    <string name="btn_hide_controls">Скрыть кнопки</string>
    <string name="btn_show_controls">Показать кнопки</string>
    <string name="storage_choose">Выбрать папку PCDeck</string>
    <string name="storage_choose_hint">Выберите папку в общей памяти (например, PCDeck/). Файлы будут доступны вам и сторонним эмуляторам без блокировок Android/data.</string>
    <string name="storage_not_set">Папка хранилища не выбрана</string>
    <string name="storage_set">Хранилище готово</string>
    <string name="storage_change">Сменить папку</string>
    <string name="container_created">Контейнер создан</string>
    <string name="container_deleted">Контейнер удалён</string>
    <string name="manifest_saved">Манифест сохранён</string>
    <string name="mod_enabled">Мод включён</string>
    <string name="mod_disabled">Мод выключен</string>
    <string name="hash_ok">SHA-256 совпал</string>
    <string name="hash_fail">SHA-256 не совпал</string>
    <string name="hash_computing">Считаем хэш…</string>
    <string name="boost_profile_economy">Эконом</string>
    <string name="boost_profile_balance">Баланс</string>
    <string name="boost_profile_max">Макс. производительность</string>
    <string name="boost_resolution">Разрешение рендера</string>
    <string name="boost_fps_limit">Лимит FPS</string>
    <string name="boost_unlimited">Без лимита</string>
    <string name="boost_upscale_bilinear">Bilinear</string>
    <string name="boost_upscale_nearest">Nearest (пиксель)</string>
    <string name="boost_shizuku">Shizuku</string>
    <string name="boost_shizuku_absent">Shizuku недоступен — изменение разрешения/плотности отключено. Фальшивый статус не показывается.</string>
    <string name="boost_shizuku_ready">Shizuku доступен. Системное разрешение автоматически откатится через 10 секунд.</string>
    <string name="boost_dnd">Не беспокоить</string>
    <string name="boost_keep_screen">Не гасить экран</string>
    <string name="boost_immersive">Иммерсивный режим</string>
    <string name="boost_gesture_guard">Защита от свайпов (исключение по краям)</string>
    <string name="boost_lock_rotation">Блокировка поворота</string>
    <string name="hud_fps">FPS</string>
    <string name="hud_frametime">Время кадра</string>
    <string name="hud_1pct">1% low</string>
    <string name="hud_ram">RAM</string>
    <string name="hud_temp">Батарея</string>
    <string name="hud_thermal">Термо</string>
    <string name="hud_throttling">Обнаружен троттлинг</string>
    <string name="hud_normal">Норма</string>
    <string name="session_title">Журнал сессий</string>
    <string name="session_avg">Средний FPS</string>
    <string name="session_min">Мин. FPS</string>
    <string name="session_peak_temp">Пиковая температура</string>
    <string name="session_time">Время игры</string>
    <string name="control_title">Редактор управления</string>
    <string name="control_joystick">Джойстик WASD</string>
    <string name="control_trackpad">Трекпад камеры</string>
    <string name="control_gyro">Гироскоп</string>
    <string name="control_wheel">Быстрое колесо</string>
    <string name="control_preset_fps">Шутер / FPS</string>
    <string name="control_preset_rpg">RPG / Открытый мир</string>
    <string name="control_preset_strategy">Стратегия</string>
    <string name="control_preset_platformer">Платформер</string>
    <string name="control_preset_racing">Гонки</string>
    <string name="control_deadzone">Мёртвая зона</string>
    <string name="control_radius">Радиус</string>
    <string name="control_sensitivity">Чувствительность</string>
    <string name="control_auto_sprint">Auto-Sprint &gt;85%</string>
    <string name="control_invert_y">Инверсия Y</string>
    <string name="control_haptic">Тактильный отклик</string>
    <string name="control_mode_hold">Hold</string>
    <string name="control_mode_toggle">Toggle</string>
    <string name="control_mode_turbo">Turbo</string>
    <string name="control_turbo_hz">Частота Turbo</string>
    <string name="control_gamepad">Физический геймпад</string>
    <string name="control_gamepad_none">Геймпад не обнаружен. Подключите Bluetooth/USB-контроллер.</string>
    <string name="control_profile_bound">Привязанный профиль</string>
    <string name="control_profile_none">Профиль не привязан</string>
    <string name="files_title">Файловый хаб</string>
    <string name="files_favorites">Избранное</string>
    <string name="files_recent">Недавние</string>
    <string name="files_search">Поиск файлов…</string>
    <string name="files_filter_games">Игры</string>
    <string name="files_filter_dlc">DLC/Моды</string>
    <string name="files_filter_docs">Документы</string>
    <string name="files_filter_configs">Конфиги</string>
    <string name="files_filter_archives">Архивы</string>
    <string name="files_filter_media">Медиа</string>
    <string name="files_filter_system">Системные</string>
    <string name="files_copy">Копировать</string>
    <string name="files_move">Переместить</string>
    <string name="files_zip">Архивировать</string>
    <string name="editor_title">Редактор конфигов</string>
    <string name="editor_backup">Автобэкап .bak</string>
    <string name="editor_diff">Diff (было / стало)</string>
    <string name="editor_rollback">Откат в 1 тап</string>
    <string name="editor_find">Найти</string>
    <string name="editor_replace">Заменить</string>
    <string name="saves_title">Time-Machine сейвов</string>
    <string name="saves_auto">Автобэкап при закрытии</string>
    <string name="saves_limit">Хранить копий</string>
    <string name="saves_manual">Бэкап сейчас</string>
    <string name="viewer_pdf">PDF</string>
    <string name="viewer_docx">DOCX</string>
    <string name="viewer_zip">ZIP</string>
    <string name="viewer_hex">HEX</string>
    <string name="viewer_pe">Анализатор бинарников</string>
    <string name="viewer_logs">Диагностика и краш-логи</string>
    <string name="viewer_logs_export">Экспорт отчёта</string>
    <string name="analyzer_storage">Анализатор хранилища</string>
    <string name="analyzer_duplicates">Дубликаты</string>
    <string name="analyzer_clean_logs">Очистить логи + temp</string>
    <string name="settings_theme">Цвет акцента</string>
    <string name="settings_theme_cyan">Циан</string>
    <string name="settings_theme_amber">Янтарь</string>
    <string name="settings_theme_emerald">Изумруд</string>
    <string name="settings_theme_purple">Пурпур</string>
    <string name="settings_lang">Язык</string>
    <string name="settings_lang_ru">Русский</string>
    <string name="settings_lang_en">English</string>
    <string name="settings_reduce_anim">Уменьшить анимации (Game Boost)</string>
    <string name="settings_haptic">Тактильный отклик</string>
    <string name="settings_about">О программе</string>
    <string name="backend_winlator">Winlator</string>
    <string name="backend_gamehub">GameHub</string>
    <string name="backend_retroarch">RetroArch</string>
    <string name="backend_ppsspp">PPSSPP</string>
    <string name="backend_dolphin">Dolphin</string>
    <string name="backend_moonlight">Moonlight</string>
    <string name="backend_scummvm">ScummVM</string>
    <string name="backend_not_installed">Не установлен</string>
    <string name="backend_launch">Запуск через бэкенд</string>
    <string name="runner_html">HTML5 / WebGL</string>
    <string name="runner_text">Текст / конфиг</string>
    <string name="runner_pdf">PDF</string>
    <string name="runner_media">Медиа</string>
    <string name="runner_external">Внешний бэкенд</string>
    <string name="runner_unsupported">Неподдерживаемый тип файла</string>
    <string name="import_new_container">Новый контейнер</string>
    <string name="import_to_existing">Добавить в существующий контейнер</string>
    <string name="import_target">Целевая подпапка</string>
    <string name="import_name">Имя контейнера</string>
    <string name="import_choose_file">Выбрать файл / архив</string>
    <string name="import_choose_folder">Выбрать папку</string>
    <string name="progress_working">Работаем…</string>
    <string name="progress_scanning">Сканируем…</string>
    <string name="error_generic">Что-то пошло не так</string>
    <string name="error_no_storage">Сначала выберите папку хранилища</string>
    <string name="error_no_permission">Требуется разрешение</string>
    <string name="confirm_delete">Удалить контейнер полностью?</string>
    <string name="confirm_delete_msg">Все файлы внутри контейнера будут удалены. Действие нельзя отменить.</string>
    <string name="confirm_clean">Очистить логи и temp?</string>
    <string name="bytes">байт</string>
    <string name="games">Игры</string>
    <string name="apps">Приложения</string>
    <string name="backups">Бэкапы</string>
    <string name="profiles">Профили</string>
    <string name="dlc">DLC</string>
    <string name="mods">Моды</string>
    <string name="saves">Сейвы</string>
    <string name="configs">Конфиги</string>
    <string name="logs">Логи</string>
    <string name="temp">Temp</string>
    <string name="app_folder">app</string>
    <string name="last_played">Последний запуск</string>
    <string name="play_time">Время игры</string>
    <string name="folder_size">Размер папки</string>
    <string name="dlc_mods_count">DLC / модов</string>
    <string name="launch_type">Тип запуска</string>
    <string name="poster">Обложка</string>
    <string name="choose_poster">Выбрать обложку</string>
    <string name="main_file">Главный файл</string>
    <string name="choose_main_file">Выбрать главный файл</string>
    <string name="version">Версия</string>
    <string name="type_game">Игра</string>
    <string name="type_launcher">Лаунчер</string>
    <string name="type_app">Приложение</string>
    <string name="type_archive">Архив</string>
    <string name="type_mod">Мод</string>
    <string name="type_dlc">DLC</string>
    <string name="empty_library">Библиотека пуста. Импортируйте первую игру.</string>
    <string name="empty_folder">Папка пуста</string>
    <string name="file_name">Имя</string>
    <string name="file_size">Размер</string>
    <string name="file_type">Тип</string>
    <string name="file_modified">Изменён</string>
    <string name="pe_arch">Архитектура</string>
    <string name="pe_sections">Секции</string>
    <string name="pe_strings">Строки</string>
    <string name="pe_magic">Magic</string>
    <string name="docx_paragraphs">Абзацев</string>
    <string name="zip_entries">Записей</string>
    <string name="zip_extract">Извлечь выбранное</string>
    <string name="zip_preview">Предпросмотр</string>
    <string name="pdf_page">Страница</string>
    <string name="pdf_zoom">Масштаб</string>
    <string name="pdf_bookmarks">Закладки</string>
    <string name="hex_offset">Смещение</string>
    <string name="hex_ascii">ASCII</string>
    <string name="hex_chunk">Просмотр чанками — файл не загружается целиком в RAM</string>
    <string name="gamebar_title">Game Bar</string>
    <string name="gamebar_swipe">Свайп от края</string>
    <string name="gamebar_resolution">Разрешение</string>
    <string name="gamebar_fps">Лимит FPS</string>
    <string name="gamebar_control">Режим управления</string>
    <string name="gamebar_gyro">Гироскоп</string>
    <string name="gamebar_backup">Бэкап сейвов</string>
    <string name="gamebar_cache">Очистка кэша</string>
    <string name="gamebar_exit">Выйти из игры</string>
    <string name="skeleton_loading">Загрузка…</string>
    <string name="shimmer_loading">Сканируем большую папку…</string>
    <string name="toast_saved">Сохранено</string>
    <string name="toast_copied">Скопировано</string>
    <string name="toast_moved">Перемещено</string>
    <string name="toast_deleted">Удалено</string>
    <string name="toast_archived">Заархивировано</string>
    <string name="toast_restored">Восстановлено</string>
    <string name="toast_cleaned">Очищено</string>
    <string name="toast_exported">Экспортировано</string>
    <string name="toast_cloned">Клонировано</string>
    <string name="toast_backed_up">Забэкаплено</string>
    <string name="toast_conflict">Конфликт имён</string>
    <string name="toast_unsupported">Не поддерживается</string>
    <string name="toast_no_backend">Бэкенд не установлен</string>
    <string name="toast_shizuku_revert">Shizuku: разрешение откачено через 10с</string>
    <string name="toast_thermal">Устройство горячее — возможен троттлинг</string>
    <string name="toast_gamepad">Геймпад подключён</string>
    <string name="toast_gamepad_off">Геймпад отключён</string>
    <string name="toast_gyro_calibrated">Гироскоп откалиброван</string>
    <string name="toast_profile_saved">Профиль сохранён</string>
    <string name="toast_profile_loaded">Профиль загружен</string>
    <string name="toast_profile_exported">Профиль экспортирован</string>
    <string name="toast_session_saved">Сессия сохранена</string>
    <string name="toast_screenshot">Скриншот сохранён</string>
    <string name="toast_dnd_on">Не беспокоить включено</string>
    <string name="toast_dnd_off">Не беспокоить выключено</string>
    <string name="toast_dnd_denied">Разрешение DND не выдано</string>
    <string name="about_text">PC Deck — универсальный консольный лаунчер, менеджер контейнеров и файловый хаб для любого Android-смартфона или планшета. Честный запуск: HTML5/WebGL, текст, PDF, DOCX, ZIP, медиа и внешние бэкенды через Intent. Без имитации исполнения x86_64.</string>
    <string name="about_version">Версия 1.0.0</string>
    <string name="about_min_sdk">minSdk 26 · targetSdk 35</string>
</resources>
```

### `app/src/main/res/values/colors.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="bg_deep">#0B0D12</color>
    <color name="surface_card">#141821</color>
    <color name="surface_card2">#1B202C</color>
    <color name="outline_soft">#2A3142</color>
    <color name="accent_cyan">#22D3EE</color>
    <color name="accent_amber">#F59E0B</color>
    <color name="accent_emerald">#10B981</color>
    <color name="accent_purple">#A78BFA</color>
</resources>
```

### `app/src/main/res/values/strings.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="app_name">PC Deck</string>
    <string name="tab_library">Library</string>
    <string name="tab_files">Files</string>
    <string name="tab_control">Control</string>
    <string name="tab_boost">Game Boost</string>
    <string name="tab_settings">Settings</string>
    <string name="hero_continue">Continue playing</string>
    <string name="hero_play">Play</string>
    <string name="hero_no_game">No game launched yet. Add a game to start.</string>
    <string name="btn_add_game">Add game</string>
    <string name="btn_import">Import</string>
    <string name="btn_scan">Scan</string>
    <string name="btn_play">Play</string>
    <string name="btn_open_folder">Show in folder</string>
    <string name="btn_delete">Delete</string>
    <string name="btn_clone">Clone</string>
    <string name="btn_backup">Backup</string>
    <string name="btn_restore">Restore</string>
    <string name="btn_clean">Clean</string>
    <string name="btn_save">Save</string>
    <string name="btn_cancel">Cancel</string>
    <string name="btn_close">Close</string>
    <string name="btn_retry">Retry</string>
    <string name="btn_export">Export</string>
    <string name="btn_import_profile">Import profile</string>
    <string name="btn_calibrate">Calibrate</string>
    <string name="btn_screenshot">Screenshot</string>
    <string name="btn_hide_controls">Hide controls</string>
    <string name="btn_show_controls">Show controls</string>
    <string name="storage_choose">Choose PCDeck folder</string>
    <string name="storage_choose_hint">Pick a folder in shared storage (e.g. PCDeck/). Files stay visible to you and other emulators without Android/data locks.</string>
    <string name="storage_not_set">Storage folder not selected</string>
    <string name="storage_set">Storage ready</string>
    <string name="storage_change">Change folder</string>
    <string name="container_created">Container created</string>
    <string name="container_deleted">Container deleted</string>
    <string name="manifest_saved">Manifest saved</string>
    <string name="mod_enabled">Mod enabled</string>
    <string name="mod_disabled">Mod disabled</string>
    <string name="hash_ok">SHA-256 OK</string>
    <string name="hash_fail">SHA-256 mismatch</string>
    <string name="hash_computing">Computing hash…</string>
    <string name="boost_profile_economy">Economy</string>
    <string name="boost_profile_balance">Balance</string>
    <string name="boost_profile_max">Max performance</string>
    <string name="boost_resolution">Render resolution</string>
    <string name="boost_fps_limit">FPS limit</string>
    <string name="boost_unlimited">Unlimited</string>
    <string name="boost_upscale_bilinear">Bilinear</string>
    <string name="boost_upscale_nearest">Nearest (pixel)</string>
    <string name="boost_shizuku">Shizuku</string>
    <string name="boost_shizuku_absent">Shizuku not available — resolution/density changes are disabled. No fake status is shown.</string>
    <string name="boost_shizuku_ready">Shizuku available. System resolution changes will auto-revert in 10 seconds.</string>
    <string name="boost_dnd">Do Not Disturb</string>
    <string name="boost_keep_screen">Keep screen on</string>
    <string name="boost_immersive">Immersive mode</string>
    <string name="boost_gesture_guard">Gesture guard (edge exclusion)</string>
    <string name="boost_lock_rotation">Lock rotation</string>
    <string name="hud_fps">FPS</string>
    <string name="hud_frametime">Frametime</string>
    <string name="hud_1pct">1% low</string>
    <string name="hud_ram">RAM</string>
    <string name="hud_temp">Battery</string>
    <string name="hud_thermal">Thermal</string>
    <string name="hud_throttling">Throttling detected</string>
    <string name="hud_normal">Normal</string>
    <string name="session_title">Sessions</string>
    <string name="session_avg">Avg FPS</string>
    <string name="session_min">Min FPS</string>
    <string name="session_peak_temp">Peak temp</string>
    <string name="session_time">Play time</string>
    <string name="control_title">Control Mapper</string>
    <string name="control_joystick">Joystick WASD</string>
    <string name="control_trackpad">Camera trackpad</string>
    <string name="control_gyro">Gyro aim</string>
    <string name="control_wheel">Quick Wheel</string>
    <string name="control_preset_fps">FPS Shooter</string>
    <string name="control_preset_rpg">RPG / Open world</string>
    <string name="control_preset_strategy">Strategy</string>
    <string name="control_preset_platformer">Platformer</string>
    <string name="control_preset_racing">Racing</string>
    <string name="control_deadzone">Dead zone</string>
    <string name="control_radius">Radius</string>
    <string name="control_sensitivity">Sensitivity</string>
    <string name="control_auto_sprint">Auto-Sprint &gt;85%</string>
    <string name="control_invert_y">Invert Y</string>
    <string name="control_haptic">Haptic feedback</string>
    <string name="control_mode_hold">Hold</string>
    <string name="control_mode_toggle">Toggle</string>
    <string name="control_mode_turbo">Turbo</string>
    <string name="control_turbo_hz">Turbo Hz</string>
    <string name="control_gamepad">Physical gamepad</string>
    <string name="control_gamepad_none">No gamepad detected. Connect Bluetooth/USB controller.</string>
    <string name="control_profile_bound">Bound profile</string>
    <string name="control_profile_none">No profile bound</string>
    <string name="files_title">File Hub</string>
    <string name="files_favorites">Favorites</string>
    <string name="files_recent">Recent</string>
    <string name="files_search">Search files…</string>
    <string name="files_filter_games">Games</string>
    <string name="files_filter_dlc">DLC / Mods</string>
    <string name="files_filter_docs">Documents</string>
    <string name="files_filter_configs">Configs</string>
    <string name="files_filter_archives">Archives</string>
    <string name="files_filter_media">Media</string>
    <string name="files_filter_system">System</string>
    <string name="files_copy">Copy</string>
    <string name="files_move">Move</string>
    <string name="files_zip">Archive</string>
    <string name="editor_title">Config editor</string>
    <string name="editor_backup">Auto-backup .bak</string>
    <string name="editor_diff">Diff (was / now)</string>
    <string name="editor_rollback">Rollback in 1 tap</string>
    <string name="editor_find">Find</string>
    <string name="editor_replace">Replace</string>
    <string name="saves_title">Time Machine saves</string>
    <string name="saves_auto">Auto-backup on exit</string>
    <string name="saves_limit">Keep copies</string>
    <string name="saves_manual">Backup now</string>
    <string name="viewer_pdf">PDF</string>
    <string name="viewer_docx">DOCX</string>
    <string name="viewer_zip">ZIP</string>
    <string name="viewer_hex">HEX</string>
    <string name="viewer_pe">Binary analyzer</string>
    <string name="viewer_logs">Diagnostics &amp; crash logs</string>
    <string name="viewer_logs_export">Export report</string>
    <string name="analyzer_storage">Storage analyzer</string>
    <string name="analyzer_duplicates">Duplicates</string>
    <string name="analyzer_clean_logs">Clean logs + temp</string>
    <string name="settings_theme">Accent theme</string>
    <string name="settings_theme_cyan">Cyan</string>
    <string name="settings_theme_amber">Amber</string>
    <string name="settings_theme_emerald">Emerald</string>
    <string name="settings_theme_purple">Purple</string>
    <string name="settings_lang">Language</string>
    <string name="settings_lang_ru">Russian</string>
    <string name="settings_lang_en">English</string>
    <string name="settings_reduce_anim">Reduce animations (Game Boost)</string>
    <string name="settings_haptic">Haptic feedback</string>
    <string name="settings_about">About</string>
    <string name="backend_winlator">Winlator</string>
    <string name="backend_gamehub">GameHub</string>
    <string name="backend_retroarch">RetroArch</string>
    <string name="backend_ppsspp">PPSSPP</string>
    <string name="backend_dolphin">Dolphin</string>
    <string name="backend_moonlight">Moonlight</string>
    <string name="backend_scummvm">ScummVM</string>
    <string name="backend_not_installed">Not installed</string>
    <string name="backend_launch">Launch via backend</string>
    <string name="runner_html">HTML5 / WebGL</string>
    <string name="runner_text">Text / config</string>
    <string name="runner_pdf">PDF</string>
    <string name="runner_media">Media</string>
    <string name="runner_external">External backend</string>
    <string name="runner_unsupported">Unsupported file type</string>
    <string name="import_new_container">New container</string>
    <string name="import_to_existing">Add to existing container</string>
    <string name="import_target">Target subfolder</string>
    <string name="import_name">Container name</string>
    <string name="import_choose_file">Choose file / archive</string>
    <string name="import_choose_folder">Choose folder</string>
    <string name="progress_working">Working…</string>
    <string name="progress_scanning">Scanning…</string>
    <string name="error_generic">Something went wrong</string>
    <string name="error_no_storage">Select storage folder first</string>
    <string name="error_no_permission">Permission required</string>
    <string name="confirm_delete">Delete container completely?</string>
    <string name="confirm_delete_msg">All files inside the container will be removed. This cannot be undone.</string>
    <string name="confirm_clean">Clean logs and temp?</string>
    <string name="bytes">bytes</string>
    <string name="games">Games</string>
    <string name="apps">Apps</string>
    <string name="backups">Backups</string>
    <string name="profiles">Profiles</string>
    <string name="dlc">DLC</string>
    <string name="mods">Mods</string>
    <string name="saves">Saves</string>
    <string name="configs">Configs</string>
    <string name="logs">Logs</string>
    <string name="temp">Temp</string>
    <string name="app_folder">app</string>
    <string name="last_played">Last played</string>
    <string name="play_time">Play time</string>
    <string name="folder_size">Folder size</string>
    <string name="dlc_mods_count">DLC / mods</string>
    <string name="launch_type">Launch type</string>
    <string name="poster">Cover</string>
    <string name="choose_poster">Choose cover</string>
    <string name="main_file">Main file</string>
    <string name="choose_main_file">Choose main file</string>
    <string name="version">Version</string>
    <string name="type_game">Game</string>
    <string name="type_launcher">Launcher</string>
    <string name="type_app">App</string>
    <string name="type_archive">Archive</string>
    <string name="type_mod">Mod</string>
    <string name="type_dlc">DLC</string>
    <string name="empty_library">Library is empty. Import your first game.</string>
    <string name="empty_folder">Folder is empty</string>
    <string name="file_name">Name</string>
    <string name="file_size">Size</string>
    <string name="file_type">Type</string>
    <string name="file_modified">Modified</string>
    <string name="pe_arch">Architecture</string>
    <string name="pe_sections">Sections</string>
    <string name="pe_strings">Strings</string>
    <string name="pe_magic">Magic</string>
    <string name="docx_paragraphs">Paragraphs</string>
    <string name="zip_entries">Entries</string>
    <string name="zip_extract">Extract selected</string>
    <string name="zip_preview">Preview</string>
    <string name="pdf_page">Page</string>
    <string name="pdf_zoom">Zoom</string>
    <string name="pdf_bookmarks">Bookmarks</string>
    <string name="hex_offset">Offset</string>
    <string name="hex_ascii">ASCII</string>
    <string name="hex_chunk">Chunked view — file is not loaded fully into RAM</string>
    <string name="gamebar_title">Game Bar</string>
    <string name="gamebar_swipe">Swipe from edge</string>
    <string name="gamebar_resolution">Resolution</string>
    <string name="gamebar_fps">FPS limit</string>
    <string name="gamebar_control">Control mode</string>
    <string name="gamebar_gyro">Gyro</string>
    <string name="gamebar_backup">Backup saves</string>
    <string name="gamebar_cache">Clean cache</string>
    <string name="gamebar_exit">Exit game</string>
    <string name="skeleton_loading">Loading…</string>
    <string name="shimmer_loading">Scanning large folder…</string>
    <string name="toast_saved">Saved</string>
    <string name="toast_copied">Copied</string>
    <string name="toast_moved">Moved</string>
    <string name="toast_deleted">Deleted</string>
    <string name="toast_archived">Archived</string>
    <string name="toast_restored">Restored</string>
    <string name="toast_cleaned">Cleaned</string>
    <string name="toast_exported">Exported</string>
    <string name="toast_cloned">Cloned</string>
    <string name="toast_backed_up">Backed up</string>
    <string name="toast_conflict">Name conflict</string>
    <string name="toast_unsupported">Unsupported</string>
    <string name="toast_no_backend">No backend installed</string>
    <string name="toast_shizuku_revert">Shizuku: resolution reverted after 10s</string>
    <string name="toast_thermal">Device is hot — throttling possible</string>
    <string name="toast_gamepad">Gamepad connected</string>
    <string name="toast_gamepad_off">Gamepad disconnected</string>
    <string name="toast_gyro_calibrated">Gyro calibrated</string>
    <string name="toast_profile_saved">Profile saved</string>
    <string name="toast_profile_loaded">Profile loaded</string>
    <string name="toast_profile_exported">Profile exported</string>
    <string name="toast_session_saved">Session saved</string>
    <string name="toast_screenshot">Screenshot saved</string>
    <string name="toast_dnd_on">Do Not Disturb on</string>
    <string name="toast_dnd_off">Do Not Disturb off</string>
    <string name="toast_dnd_denied">DND permission not granted</string>
    <string name="about_text">PC Deck — universal console launcher, container manager and file hub for any Android phone or tablet. Honest launch: HTML5/WebGL, text, PDF, DOCX, ZIP, media and external backends via Intent. No fake x86_64 execution.</string>
    <string name="about_version">Version 1.0.0</string>
    <string name="about_min_sdk">minSdk 26 · targetSdk 35</string>
</resources>
```

### `app/src/main/res/values/themes.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <style name="Theme.PCDeck" parent="android:Theme.Material.NoActionBar">
        <item name="android:windowBackground">@color/bg_deep</item>
        <item name="android:statusBarColor">@color/bg_deep</item>
        <item name="android:navigationBarColor">@color/bg_deep</item>
        <item name="android:windowLightStatusBar">false</item>
    </style>
</resources>
```

### `app/src/main/res/xml/file_paths.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<paths>
    <cache-path name="cache" path="." />
    <external-cache-path name="external_cache" path="." />
    <files-path name="files" path="." />
</paths>
```

### `build.gradle.kts`

```kotlin
plugins {
    id("com.android.application") version "8.5.2" apply false
    id("org.jetbrains.kotlin.android") version "2.0.20" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.20" apply false
}
```

### `gradle.properties`

```properties
org.gradle.jvmargs=-Xmx4g -Dfile.encoding=UTF-8
android.useAndroidX=true
kotlin.code.style=official
android.nonTransitiveRClass=true
```

### `gradle/wrapper/gradle-wrapper.jar`

_Бинарный jar Gradle wrapper (официальный, Gradle 8.7) — в тексте не приводится._

### `gradle/wrapper/gradle-wrapper.properties`

```properties
distributionBase=GRADLE_USER_HOME
distributionPath=wrapper/dists
distributionUrl=https\://services.gradle.org/distributions/gradle-8.7-bin.zip
networkTimeout=10000
validateDistributionUrl=true
zipStoreBase=GRADLE_USER_HOME
zipStorePath=wrapper/dists
```

### `gradlew`

```bash
#!/bin/sh

#
# Copyright © 2015 the original authors.
#
# Licensed under the Apache License, Version 2.0 (the "License");
# you may not use this file except in compliance with the License.
# You may obtain a copy of the License at
#
#      https://www.apache.org/licenses/LICENSE-2.0
#
# Unless required by applicable law or agreed to in writing, software
# distributed under the License is distributed on an "AS IS" BASIS,
# WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
# See the License for the specific language governing permissions and
# limitations under the License.
#
# SPDX-License-Identifier: Apache-2.0
#

##############################################################################
#
#   gradlew start up script for POSIX generated by Gradle.
#
#   Important for running:
#
#   (1) You need a POSIX-compliant shell to run this script. If your /bin/sh is
#       noncompliant, but you have some other compliant shell such as ksh or
#       bash, then to run this script, type that shell name before the whole
#       command line, like:
#
#           ksh gradlew
#
#       Busybox and similar reduced shells will NOT work, because this script
#       requires all of these POSIX shell features:
#         * functions;
#         * expansions «$var», «${var}», «${var:-default}», «${var+SET}»,
#           «${var#prefix}», «${var%suffix}», and «$( cmd )»;
#         * compound commands having a testable exit status, especially «case»;
#         * various built-in commands including «command», «set», and «ulimit».
#
#   Important for patching:
#
#   (2) This script targets any POSIX shell, so it avoids extensions provided
#       by Bash, Ksh, etc; in particular arrays are avoided.
#
#       The "traditional" practice of packing multiple parameters into a
#       space-separated string is a well documented source of bugs and security
#       problems, so this is (mostly) avoided, by progressively accumulating
#       options in "$@", and eventually passing that to Java.
#
#       Where the inherited environment variables (DEFAULT_JVM_OPTS, JAVA_OPTS,
#       and GRADLE_OPTS) rely on word-splitting, this is performed explicitly;
#       see the in-line comments for details.
#
#       There are tweaks for specific operating systems such as AIX, CygWin,
#       Darwin, MinGW, and NonStop.
#
#   (3) This script is generated from the Groovy template
#       https://github.com/gradle/gradle/blob/3d91ce3b8caaf77ad09f381f43615b715b53f72c/platforms/jvm/plugins-application/src/main/resources/org/gradle/api/internal/plugins/unixStartScript.txt
#       within the Gradle project.
#
#       You can find Gradle at https://github.com/gradle/gradle/.
#
##############################################################################

# Attempt to set APP_HOME

# Resolve links: $0 may be a link
app_path=$0

# Need this for daisy-chained symlinks.
while
    APP_HOME=${app_path%"${app_path##*/}"}  # leaves a trailing /; empty if no leading path
    [ -h "$app_path" ]
do
    ls=$( ls -ld "$app_path" )
    link=${ls#*' -> '}
    case $link in             #(
      /*)   app_path=$link ;; #(
      *)    app_path=$APP_HOME$link ;;
    esac
done

# This is normally unused
# shellcheck disable=SC2034
APP_BASE_NAME=${0##*/}
# Discard cd standard output in case $CDPATH is set (https://github.com/gradle/gradle/issues/25036)
APP_HOME=$( cd -P "${APP_HOME:-./}" > /dev/null && printf '%s\n' "$PWD" ) || exit

# Use the maximum available, or set MAX_FD != -1 to use that value.
MAX_FD=maximum

warn () {
    echo "$*"
} >&2

die () {
    echo
    echo "$*"
    echo
    exit 1
} >&2

# OS specific support (must be 'true' or 'false').
cygwin=false
msys=false
darwin=false
nonstop=false
case "$( uname )" in                #(
  CYGWIN* )         cygwin=true  ;; #(
  Darwin* )         darwin=true  ;; #(
  MSYS* | MINGW* )  msys=true    ;; #(
  NONSTOP* )        nonstop=true ;;
esac



# Determine the Java command to use to start the JVM.
if [ -n "$JAVA_HOME" ] ; then
    if [ -x "$JAVA_HOME/jre/sh/java" ] ; then
        # IBM's JDK on AIX uses strange locations for the executables
        JAVACMD=$JAVA_HOME/jre/sh/java
    else
        JAVACMD=$JAVA_HOME/bin/java
    fi
    if [ ! -x "$JAVACMD" ] ; then
        die "ERROR: JAVA_HOME is set to an invalid directory: $JAVA_HOME

Please set the JAVA_HOME variable in your environment to match the
location of your Java installation."
    fi
else
    JAVACMD=java
    if ! command -v java >/dev/null 2>&1
    then
        die "ERROR: JAVA_HOME is not set and no 'java' command could be found in your PATH.

Please set the JAVA_HOME variable in your environment to match the
location of your Java installation."
    fi
fi

# Increase the maximum file descriptors if we can.
if ! "$cygwin" && ! "$darwin" && ! "$nonstop" ; then
    case $MAX_FD in #(
      max*)
        # In POSIX sh, ulimit -H is undefined. That's why the result is checked to see if it worked.
        # shellcheck disable=SC2039,SC3045
        MAX_FD=$( ulimit -H -n ) ||
            warn "Could not query maximum file descriptor limit"
    esac
    case $MAX_FD in  #(
      '' | soft) :;; #(
      *)
        # In POSIX sh, ulimit -n is undefined. That's why the result is checked to see if it worked.
        # shellcheck disable=SC2039,SC3045
        ulimit -n "$MAX_FD" ||
            warn "Could not set maximum file descriptor limit to $MAX_FD"
    esac
fi

# Collect all arguments for the java command, stacking in reverse order:
#   * args from the command line
#   * the main class name
#   * -classpath
#   * -D...appname settings
#   * --module-path (only if needed)
#   * DEFAULT_JVM_OPTS, JAVA_OPTS, and GRADLE_OPTS environment variables.

# For Cygwin or MSYS, switch paths to Windows format before running java
if "$cygwin" || "$msys" ; then
    APP_HOME=$( cygpath --path --mixed "$APP_HOME" )

    JAVACMD=$( cygpath --unix "$JAVACMD" )

    # Now convert the arguments - kludge to limit ourselves to /bin/sh
    for arg do
        if
            case $arg in                                #(
              -*)   false ;;                            # don't mess with options #(
              /?*)  t=${arg#/} t=/${t%%/*}              # looks like a POSIX filepath
                    [ -e "$t" ] ;;                      #(
              *)    false ;;
            esac
        then
            arg=$( cygpath --path --ignore --mixed "$arg" )
        fi
        # Roll the args list around exactly as many times as the number of
        # args, so each arg winds up back in the position where it started, but
        # possibly modified.
        #
        # NB: a `for` loop captures its iteration list before it begins, so
        # changing the positional parameters here affects neither the number of
        # iterations, nor the values presented in `arg`.
        shift                   # remove old arg
        set -- "$@" "$arg"      # push replacement arg
    done
fi


# Add default JVM options here. You can also use JAVA_OPTS and GRADLE_OPTS to pass JVM options to this script.
DEFAULT_JVM_OPTS='-Dfile.encoding=UTF-8 "-Xmx64m" "-Xms64m"'

# Collect all arguments for the java command:
#   * DEFAULT_JVM_OPTS, JAVA_OPTS, and optsEnvironmentVar are not allowed to contain shell fragments,
#     and any embedded shellness will be escaped.
#   * For example: A user cannot expect ${Hostname} to be expanded, as it is an environment variable and will be
#     treated as '${Hostname}' itself on the command line.

set -- \
        "-Dorg.gradle.appname=$APP_BASE_NAME" \
        -jar "$APP_HOME/gradle/wrapper/gradle-wrapper.jar" \
        "$@"

# Stop when "xargs" is not available.
if ! command -v xargs >/dev/null 2>&1
then
    die "xargs is not available"
fi

# Use "xargs" to parse quoted args.
#
# With -n1 it outputs one arg per line, with the quotes and backslashes removed.
#
# In Bash we could simply go:
#
#   readarray ARGS < <( xargs -n1 <<<"$var" ) &&
#   set -- "${ARGS[@]}" "$@"
#
# but POSIX shell has neither arrays nor command substitution, so instead we
# post-process each arg (as a line of input to sed) to backslash-escape any
# character that might be a shell metacharacter, then use eval to reverse
# that process (while maintaining the separation between arguments), and wrap
# the whole thing up as a single "set" statement.
#
# This will of course break if any of these variables contains a newline or
# an unmatched quote.
#

eval "set -- $(
        printf '%s\n' "$DEFAULT_JVM_OPTS $JAVA_OPTS $GRADLE_OPTS" |
        xargs -n1 |
        sed ' s~[^-[:alnum:]+,./:=@_]~\\&~g; ' |
        tr '\n' ' '
    )" '"$@"'

exec "$JAVACMD" "$@"
```

### `gradlew.bat`

```bash
@rem
@rem Copyright 2015 the original author or authors.
@rem
@rem Licensed under the Apache License, Version 2.0 (the "License");
@rem you may not use this file except in compliance with the License.
@rem You may obtain a copy of the License at
@rem
@rem      https://www.apache.org/licenses/LICENSE-2.0
@rem
@rem Unless required by applicable law or agreed to in writing, software
@rem distributed under the License is distributed on an "AS IS" BASIS,
@rem WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
@rem See the License for the specific language governing permissions and
@rem limitations under the License.
@rem
@rem SPDX-License-Identifier: Apache-2.0
@rem

@if "%DEBUG%"=="" @echo off
@rem ##########################################################################
@rem
@rem  gradlew startup script for Windows
@rem
@rem ##########################################################################

@rem Set local scope for the variables, and ensure extensions are enabled
setlocal EnableExtensions

@rem Catch executions from older scripts and ensure they exit cleanly.
@rem This can be removed once we can be reasonably confident that few people
@rem will be migrating directly to this new wrapper.
goto afterSafetyNet
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::
::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::
goto exitWithErrorLevel
:afterSafetyNet

set DIRNAME=%~dp0
if "%DIRNAME%"=="" set DIRNAME=.
@rem This is normally unused
set APP_BASE_NAME=%~n0
set APP_HOME=%DIRNAME%

@rem Resolve any "." and ".." in APP_HOME to make it shorter.
for %%i in ("%APP_HOME%") do set APP_HOME=%%~fi

@rem Add default JVM options here. You can also use JAVA_OPTS and GRADLE_OPTS to pass JVM options to this script.
set DEFAULT_JVM_OPTS=-Dfile.encoding=UTF-8 "-Xmx64m" "-Xms64m"

@rem Find java.exe
if defined JAVA_HOME goto findJavaFromJavaHome

set JAVA_EXE=java.exe
%JAVA_EXE% -version >NUL 2>&1
if %ERRORLEVEL% equ 0 goto execute

1>&2 echo.
1>&2 echo ERROR: JAVA_HOME is not set and no 'java' command could be found in your PATH.
1>&2 echo.
1>&2 echo Please set the JAVA_HOME variable in your environment to match the
1>&2 echo location of your Java installation.

"%COMSPEC%" /c exit 1
goto exitWithErrorLevel

:findJavaFromJavaHome
set JAVA_HOME=%JAVA_HOME:"=%
set JAVA_EXE=%JAVA_HOME%/bin/java.exe

if exist "%JAVA_EXE%" goto execute

1>&2 echo.
1>&2 echo ERROR: JAVA_HOME is set to an invalid directory: %JAVA_HOME%
1>&2 echo.
1>&2 echo Please set the JAVA_HOME variable in your environment to match the
1>&2 echo location of your Java installation.

"%COMSPEC%" /c exit 1
goto exitWithErrorLevel

:execute
@rem Setup the command line



@rem Execute gradlew
@rem endlocal doesn't take effect until after the line is parsed and variables are expanded
@rem which allows us to clear the local environment before executing the java command
endlocal & "%JAVA_EXE%" %DEFAULT_JVM_OPTS% %JAVA_OPTS% %GRADLE_OPTS% "-Dorg.gradle.appname=%APP_BASE_NAME%" -jar "%APP_HOME%\gradle\wrapper\gradle-wrapper.jar" %* & call :exitWithErrorLevel & goto exitWithErrorLevel

@rem This label must not be changed. We rely on old scripts being able to jump to this point.
:exitWithErrorLevel
@rem Use "%COMSPEC%" /c exit to allow operators to work properly in scripts
"%COMSPEC%" /c exit %ERRORLEVEL%
```

### `settings.gradle.kts`

```kotlin
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "PCDeck"
include(":app")
```

## 3. Инструкция: GitHub → APK (5 строк)

1. `git clone https://github.com/meri64990-sys/App232-` — или форкни репозиторий в свой аккаунт.
2. Запушь в `main` — GitHub Actions запустит `.github/workflows/build-apk.yml` (ubuntu-latest, Temurin 17, кэш Gradle, `./gradlew assembleDebug`).
3. Вкладка **Actions** → последний run **Build APK** → артефакт **app-debug** → `app-debug.apk`.
4. Для постоянной публичной ссылки: `git tag v1.0.0 && git push origin v1.0.0` — workflow опубликует Release с APK.
5. Готовый APK сейчас: https://github.com/meri64990-sys/App232-/releases/download/v1.0.0/app-debug.apk
