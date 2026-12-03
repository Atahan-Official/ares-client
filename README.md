# Ares Client — Android Minecraft: Java Edition Launcher

**Package:** `com.ares.client` | **Architecture:** `arm64-v8a` | **Min SDK:** Android 8.0 (API 26) | **Target SDK:** Android 15/16 (API 35)

Ares Client is an independent, Neon Performance-themed Android launcher for **Minecraft: Java Edition**, engineered for multi-module maintainability, legitimate Microsoft OAuth authentication, dynamic Mojang version management, Fabric/Forge/NeoForge mod loading, Java 8/17/21 runtime management, and customizable touch/controller input.

## Download APK
1. Open the **Releases** page on GitHub.
2. Download `ares-client-v<version>-release.apk` and verify its checksum against `ares-client-v<version>-release.apk.sha256`.
3. Install the APK on your Android device (enable *Install unknown apps* if prompted).
4. Sign in with your legitimate Microsoft account that owns Minecraft: Java Edition.
5. Choose a Minecraft version & mod loader, download game files, and tap **PLAY**.

## Modules
- `:app` — Application entry point, DI container (`AresContainer`), `MainActivity`, `GameActivity`
- `:ui` — Neon Performance Jetpack Compose UI (`#080B09`, `#101510`, `#39FF88`, `#16A85A`)
- `:launcher` — Game launch orchestrator, JVM & LWJGL argument builder
- `:authentication` — Microsoft OAuth2 + Xbox Live + XSTS + Minecraft Services + EncryptedSharedPreferences
- `:version_manager` — Dynamic `version_manifest_v2.json` & per-version JSON parser + instance manager
- `:download_manager` — Resumable OkHttp downloader with SHA-1 verification & progress flows
- `:java_runtime` — Java 8, 17, 21 ARM64 runtime detection, installation, and version mapping
- `:mod_manager` — Vanilla, Fabric, Forge, NeoForge resolver + `.jar` mod enable/disable manager
- `:performance` — Ares Performance presets, RAM bounds, resolution scale, live memory & FPS monitor
- `:touch_controls` — Customizable on-screen touch controls, layout editor, keyboard/mouse & gamepad support
- `:settings` — DataStore Preferences persistence
- `:native_runtime` — C/C++ JNI bridge, Surface/ANativeWindow forwarding, exit-code trapping, runtime env setup

## Building Without a PC (Termux + GitHub Actions)
See [docs/BUILDING_WITHOUT_PC.md](docs/BUILDING_WITHOUT_PC.md) for step-by-step instructions using Termux on Android 16 ARM64 and automated cloud builds via GitHub Actions.
