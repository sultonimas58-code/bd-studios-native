# Panduan Build Native BD Studios

## Prasyarat (semua OS)
- 4+ core CPU, RAM 8 GB (link FFmpeg butuh swap; CI memakai 12 GB swap), disk 25 GB.
- Internet untuk mengunduh FFmpeg 8.1.4 dan crate Rust.

## Android (APK)

```bash
git clone https://github.com/sultonimas58-code/bd-studios-native
cd bd-studios-native
scripts/setup-android-toolchain.sh      # JDK17, SDK 35, build-tools 35.0.0, NDK 28.2.13676358, Rust 1.95, cargo-ndk 3.5.4
scripts/build-android-apk.sh arm64-v8a  # atau x86_64 untuk emulator
```

Tahap yang dijalankan `build-android-apk.sh`:
1. `src/scripts/ffmpeg-mobile.sh <target>` — FFmpeg + libc++_shared untuk Android → `src/vendor/ffmpeg/`.
2. `src/scripts/android-libs.sh <target>` — ONNX Runtime dll → `src/vendor/android/jniLibs/`.
3. `android-native/build-rust.sh release <target>` — engine Rust + binding UniFFI Kotlin → `jniLibs/` dan `java/uniffi`.
4. `./gradlew --no-daemon assembleRelease -Pabis=<abi>`.

Output: `android-native/app/build/outputs/apk/release/app-release.apk`
(package `app.bdstudios.editor`, versi dari `src/Cargo.toml`).

### Pasang di HP
1. Salin APK ke HP (atau unduh dari GitHub Releases repo ini).
2. Aktifkan "Instal dari sumber tidak dikenal" untuk File Manager/browser.
3. Buka APK → Install → buka **BD Studios**.
Mendukung Android 8.0 (API 26) ke atas, HP 64-bit ARM (arm64-v8a).

### Ganti versi
Ubah `version` di `src/Cargo.toml`; versionCode dihitung otomatis
((1<<24)+(mayor<<16)+(minor<<8)+patch).

## Windows / Linux (desktop)

Butuh FFmpeg 7+ dengan dev headers (`libavcodec` dll.).
- Linux: `sudo apt install clang libavcodec-dev libavformat-dev libavutil-dev libavfilter-dev libavdevice-dev libswscale-dev libswresample-dev pkg-config` lalu `cd src && cargo build --release -p concat`.
- Windows: unduh FFmpeg BtbN win64-gpl-shared, set `FFMPEG_DIR` ke folder itu, `cargo build --release -p concat`.

## GitHub Actions
`.github/workflows/bd-build.yml` membuat APK Android arm64, Windows dan Linux setiap push/tag.
