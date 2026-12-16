# SANAD — Build & Release Guide

Written for a beginner. Every command says **where** to run it and **what** it does.

## 1. Tool versions used (verified 2026-12-16)

| Tool | Version | Notes |
|---|---|---|
| JDK | 21 (OpenJDK) | Android Studio ships its own JDK, so you don't need to install one |
| Gradle (wrapper) | 9.9.4 | Downloaded automatically by `gradlew`. Never install Gradle by hand. |
| Android Gradle Plugin | 9.5.3 | |
| Kotlin | 2.5.0 | KSP 2.3.15 (needed by Room) |
| compileSdk | Android API 37.2 | Required by Compose BOM 2026.12.00 |
| targetSdk / minSdk | 37 / 26 (Android 8.0) | |
| Compose BOM | 2026.12.00 | Material 3 |
| Room / Navigation / DataStore | 2.8.5 / 2.10.2 / 1.3.0 | |

All versions are in one file: `gradle/libs.versions.toml`.

## 2. Build on your own computer (recommended for running the app)

1. Install **Android Studio** (the latest stable version) from developer.android.com/studio.
2. Download the project. If you've never used Git, in Android Studio choose **File → New → Project from Version Control**, paste the repository URL, and click **Clone**.
3. Wait while Android Studio "syncs" the project. The first sync downloads several hundred MB.
4. If Android Studio asks to install **Android SDK Platform 37.2**, accept.
5. Run the app:
   * **On your phone:** enable *Developer options → USB debugging* on the phone, connect it by USB, pick it in the device menu at the top, and press the green ▶ **Run** button.
   * **On an emulator:** open *Device Manager*, create a virtual device (e.g. Pixel, Android 15+), then press ▶.

## 3. Build from a terminal

Run these commands **in the project folder** (the folder that contains `gradlew`). On Windows, use `gradlew.bat` instead of `./gradlew`.

```bash
./gradlew assembleDebug
```
This compiles the app and creates a test install file (APK) at `app/build/outputs/apk/debug/app-debug.apk`.

```bash
./gradlew test
```
This runs all automated tests (no phone needed). It should end with `BUILD SUCCESSFUL`.

```bash
./gradlew :app:recordRoborazziDebug --tests "com.sanad.hadith.ScreenshotTest"
```
This regenerates the screen images in `docs/screenshots/phase2/`.

```bash
./gradlew :tools:dataset-builder:run --args="--input <source-package-folder> --output build/datasets/content.db"
```
This runs the dataset builder (see `docs/DATA_IMPORT_GUIDE.md`). Use it only for sources whose licensing is verified.

To install the APK on a phone connected by USB (with USB debugging on):
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## 4. Regenerating logo and icon assets

All logo and icon files are generated from **one** master file: `branding/sanad-symbol-master.svg`.
Run this **in the project folder** after changing the master (Python 3 required):
```bash
pip install fonttools uharfbuzz   # the bold Arabic font it needs is in branding/fonts/
npm pack @material-symbols/svg-300 && tar -xzf material-symbols-svg-300-*.tgz
python3 branding/tools/generate_brand_assets.py --icons package/outlined
```

## 5. Release builds (later — Phase 6)

* A release APK/AAB must be **signed** with your own private key (a "keystore"). You create it and keep it safe. If you lose it, you can never update the app on Google Play. The keystore is **never** committed to Git (`.gitignore` blocks `*.jks` and `*.keystore`).
* Google Play publication happens only after testing **and** dataset licensing are complete (owner decision).
* Release configuration (R8 shrinking) is already enabled in `app/build.gradle.kts`, but no release build has been produced or tested yet.
