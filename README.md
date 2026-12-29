<h1 align="center">BD Studios</h1>
<h3 align="center">Editor video native untuk Android, Windows dan Linux — tanpa login, tanpa token.</h3>

<div align="center">
<img src="android-native/app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" alt="BD Studios" width="140" />

**Versi 5.0.0** · tema BD Studios (gelap/terang) · bahasa mengikuti sistem (27 bahasa)

</div>

## Apa ini

BD Studios native adalah editor video yang dibangun dari mesin (engine) Concat
(AGPL-3.0, https://github.com/jub0t/Concat) lalu di-rebrand dan diintegrasikan dengan
teknologi & fitur BD Studios:

- **Android**: aplikasi Kotlin + Jetpack Compose (`android-native/`), engine Rust lewat UniFFI
  (`libconcat_mobile.so`), FFmpeg native + MediaCodec.
- **Windows / Linux**: UI Slint desktop (crate `concat`, binary `concat` di `src/`).
- **AI lokal tanpa akun**: transkrip Whisper, hapus latar ModNet, upscale Real-ESRGAN,
  deteksi objek/persona (YOLO), pose, interpolasi frame RIFE, TTS, edit video lewat transkrip,
  captions per kata, klip viral otomatis, cut to the beat.
- **BD Studios**: font BD (NotoSans, DejaVu, Liberation), warna ungu BD Studios, header
  "BD Studios" + versi yang naik tiap rilis, footer BD Studios, ikon launcher BD, model AI BD
  di `models/bd-studios/`.

## Build

Panduan lengkap: [docs/NATIVE_BUILD.md](docs/NATIVE_BUILD.md).

```bash
scripts/setup-android-toolchain.sh    # JDK 17, Android SDK 35, NDK 28.2, Rust 1.95, cargo-ndk
scripts/build-android-apk.sh          # FFmpeg + libs Android + engine + APK
# hasil: android-native/app/build/outputs/apk/release/app-release.apk
```

APK menandatangani dengan kunci debug (siap dipasang untuk uji coba).

## Lisensi

AGPL-3.0-or-later (berbasis Concat). Nama/merek Concat tidak dipakai; lihat [NOTICE](NOTICE).

---

<p align="center"><b>BD Studios</b> · Editor video native · BD Studios Blitar</p>
