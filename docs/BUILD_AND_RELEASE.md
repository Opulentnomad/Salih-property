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
This regenerates the screen images in `docs/screenshots/phase6/`. Add `--tests "com.sanad.hadith.ScreenSizesScreenshotTest"` for the other screen sizes.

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

## 5. Release builds (Phase 6)

A **release** build is the version for real users. It is smaller and faster than the debug build. R8 removes unused code and renames the rest. It also has to be **signed** with your own key.

### 5.1 Build an unsigned release (works now, no key needed)

Run **in the project folder**:
```bash
./gradlew :app:assembleRelease :app:bundleRelease
```
This creates:
- `app/build/outputs/apk/release/app-release-unsigned.apk` — about 2.9 MB (the debug APK is about 18.7 MB);
- `app/build/outputs/bundle/release/app-release.aab` — the format Google Play asks for.

An **unsigned** APK cannot be installed on a phone. It only shows that the release build works.

### 5.2 Create your release key (once, on your own computer)

The release key (a "keystore" file) proves that an update comes from you. **If you lose it, you can never update the app** on a store, unless you use Play App Signing (§5.5). **If someone copies it, they can publish fake updates.**

1. Create a folder **outside** the project, for example `~/sanad-keys/` (on Windows: `C:\Users\you\sanad-keys\`).
2. Run this command **in a terminal**. `keytool` is part of the JDK that comes with Android Studio (`<Android Studio>/jbr/bin/keytool` if it is not on your PATH):
   ```bash
   keytool -genkeypair -v -keystore ~/sanad-keys/sanad-release.jks -alias sanad -keyalg RSA -keysize 4096 -validity 10000
   ```
   It asks for a password and a name. The name can be just yours or "SANAD". It creates the file `sanad-release.jks`.
3. **Back up** the `.jks` file and its password in two safe places. For example: a USB drive kept at home, plus a password manager. Never put it in Git, e-mail or a chat.

This is a **different key** from the dataset signing key (`DATASET_PACKAGE.md` §4). Keep both, separately.

### 5.3 Tell the build where the key is

1. In the project folder, copy `keystore.properties.example` to a new file named `keystore.properties`.
2. Fill in your own values:
   ```properties
   storeFile=/home/you/sanad-keys/sanad-release.jks
   storePassword=your password
   keyAlias=sanad
   keyPassword=your password
   ```
   Git ignores `keystore.properties`, so it is never committed. Check with `git status`: the file must **not** appear.

### 5.4 Build the signed release

Run **in the project folder**:
```bash
./gradlew :app:assembleRelease :app:bundleRelease
```
Now the outputs are signed:
- `app/build/outputs/apk/release/app-release.apk`, which you can install with `adb install -r app/build/outputs/apk/release/app-release.apk`;
- `app/build/outputs/bundle/release/app-release.aab`.

To check the signature (the tool is in the Android SDK's `build-tools` folder):
```bash
apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
```
It shows your name and the key's SHA-256 fingerprint. Write that fingerprint down: it identifies your app.

### 5.5 Google Play (later, only after testing and licensing — owner decision 3)

- Upload the **AAB**, not the APK.
- Google recommends **Play App Signing**: Google keeps the key that signs the copies users download, and your key becomes the *upload key*. If you lose the upload key, Google can reset it. Without Play App Signing, losing your key means you can never update the app.
- Before the first upload, go through `docs/MANUAL_TEST_CHECKLIST.md` with the **signed release** APK on a real phone.

### 5.6 Checks that are already automated

- **No internet permission** in the debug or release build: the `aapt2 dump permissions` check, `ManifestPermissionTest` and `NoNetworkCodeTest`.
- **R8 does not break the dataset signature check.** To re-check after updating libraries:
  ```bash
  bash tools/r8-smoke/run.sh
  ```
  It shrinks the package code with the same R8 rules, then checks again: the RFC 8032 test vector, a valid package, and refusal of a wrong-key, tampered or truncated package.
- With no trusted dataset key, R8 removes the signature code entirely, because it can never run. It is kept again as soon as a key is added to `TrustedDatasetKeys`.
