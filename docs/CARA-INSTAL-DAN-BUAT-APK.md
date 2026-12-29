# BD Studios Apps — Cara Instal dan Membuat APK

Panduan ini untuk memasang BD Studios Apps di HP Android dan untuk membuat APK-nya sendiri
dari source. APK tidak disimpan di GitHub; yang disimpan hanya source, model AI, dan alat build.

## 1. Memasang APK di HP

**Syarat:** Android 8.0 (API 26) ke atas, HP 64-bit ARM (arm64-v8a) — hampir semua HP Android modern.

1. Salin file `BD-Studios-5.0.2-android-arm64.apk` ke HP (WhatsApp ke diri sendiri, Google Drive, kabel USB, atau langsung buka dari file manager).
2. Buka file APK itu. Jika muncul "Instal aplikasi tidak dikenal", buka **Setelan › Aplikasi khusus › Instal aplikasi tidak dikenal** (di beberapa HP: **Setelan › Keamanan › Sumber tidak dikenal**) lalu izinkan **File Manager / Browser** yang Anda pakai untuk membukanya.
3. Ketuk **Instal**, tunggu, lalu **Buka**.
4. Saat pertama kali membuka editor, izinkan akses **foto/video** dan **notifikasi** (notifikasi dipakai untuk progres ekspor).

Tidak ada login atau token. AI berjalan lokal: model diunduh dari repo ini saat pertama kali dipakai
(misalnya Subtitle AI) lewat **Pengaturan › AI dan pemrosesan**, atau otomatis saat panelnya dibuka.
Butuh koneksi internet untuk unduh model pertama kali (± 97 MB untuk model dasar).

APK ditandatangani dengan kunci uji (debug). Jika HP menolak karena versi lama terpasang dengan
tanda tangan berbeda, hapus dulu aplikasi BD Studios lama, lalu instal lagi.

## 2. Membuat APK dari source

### Mesin yang dibutuhkan (Linux x86_64 atau arm64; Windows lewat WSL2)

| Alat | Versi | Catatan |
|---|---|---|
| Rust | 1.80+ | dengan target Android |
| JDK | 17 | |
| Android SDK | platform 35, build-tools 35.0.0 | |
| Android NDK | 28.2.13676358 | |
| CMake + Ninja | | dipakai FFmpeg dan efek |
| git, curl, python3 | | |

Di Ubuntu/Debian cukup jalankan skrip yang ada di repo:

```bash
git clone https://github.com/sultonimas58-code/bd-studios-native.git
cd bd-studios-native
scripts/setup-android-toolchain.sh     # JDK 17, SDK 35, NDK 28.2, Rust, cargo-ndk
```

### Build (satu perintah)

```bash
scripts/build-android-apk.sh
```

Skrip ini menyiapkan variabel lingkungan, membangun FFmpeg native, pustaka Android, engine Rust
(`libconcat_mobile.so`), lalu APK.

### Build manual (langkah demi langkah)

```bash
export ANDROID_HOME=$HOME/android-sdk
export ANDROID_NDK_HOME=$ANDROID_HOME/ndk/28.2.13676358
export JAVA_HOME=$(ls -d /usr/lib/jvm/*17* | head -1)
export PATH=$HOME/.cargo/bin:$PATH

# 1. FFmpeg native + pustaka Android (sekali saja per mesin)
scripts/ffmpeg-mobile.sh aarch64-linux-android
scripts/android-libs.sh aarch64-linux-android

# 2. Engine Rust
android-native/build-rust.sh release aarch64-linux-android

# 3. APK
cd android-native
./gradlew --no-daemon assembleRelease -Pabis=arm64-v8a
```

Hasil: `android-native/app/build/outputs/apk/release/app-release.apk` (ganti nama sesuai keinginan).
Build penuh pertama memakan waktu 40–60 menit; build berikutnya 5–10 menit.

Untuk membuat kunci rilis sendiri (agar update menimpa instalasi lama tanpa menghapus), ganti
`signingConfig` di `android-native/app/build.gradle.kts` dengan `keystore.properties` Anda:

```
storeFile=bdapps-release.jks
storePassword=****
keyAlias=bdapps
keyPassword=****
```

### GitHub Actions

`.github/workflows/bd-build.yml` bisa menjalankan build yang sama di GitHub: tab **Actions › BD Build › Run workflow**,
lalu unduh APK dari artefak build (APK hanya artefak sementara, tidak masuk repo).

## 3. Mengganti versi

Ubah `version` di `src/Cargo.toml` (mis. `5.0.3`). versionCode Android dihitung otomatis
(major×10000 + minor×100 + patch), sehingga update selalu bisa menimpa versi lama.

## 4. Windows dan Linux (desktop)

Panduan desktop ada di `docs/NATIVE_BUILD.md`. Perintah utamanya:

```bash
cd src
cargo build --release -p concat     # hasil: src/target/release/bdapps (Windows: bdapps.exe)
```
