<h1 align="center">BD Studios Apps</h1>
<h3 align="center">Editor video native untuk Android, Windows dan Linux — tanpa login, tanpa token.</h3>

<div align="center">
<img src="android-native/app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" alt="BD Studios" width="140" />

**Versi 5.0.2** · Bang D'Jack · BD Studios Blitar

</div>

## Tentang BD Studios Apps

BD Studios Apps adalah editor video karya **Bang D'Jack (Muhammad Zakaria Sultoni)** dari
**BD Studios Blitar**. Potong klip di timeline, atur warna dengan filter siap pakai, tambahkan
teks, watermark dan overlay, pilih ukuran keluaran hingga 4K, lalu ekspor video langsung di
perangkat Anda — tanpa akun, tanpa token.

- **Android**: Kotlin + Jetpack Compose (`android-native/`), mesin Rust lewat UniFFI, FFmpeg + MediaCodec.
- **Windows / Linux**: antarmuka Slint (`src/`).
- **Tampilan BD**: tema gelap/terang BD Apps, header BD Studios dengan versi, Riwayat proyek,
  dock editor BD (Trim, Musik, Filter, Animasi, Teks, Watermark, Overlay, Kecepatan, Subtitle,
  AI Lokal, Rasio, Latar belakang, Volume, Playback, Mirror, Potong), thumbnail filter dari
  frame proyek sendiri, sheet ekspor BD v4 (480p–4K, Real-ESRGAN ×2), halaman Pengaturan dengan
  kontak dan footer BD.

## AI lokal

Semua AI berjalan di perangkat, tanpa unggah: subtitle Whisper, bacakan teks (TTS), hapus
latar MODNet, pertajam Real-ESRGAN (×2 di Windows/Linux; di Android memakai Sharpen mesin),
YOLO, YOLO Pose, RIFE dan Face Tracking tersedia di panel **AI Lokal**. Modelnya diunduh dari
rilis `models-v1` repo ini.

## Build

Cara memasang di HP dan membuat APK: **[docs/CARA-INSTAL-DAN-BUAT-APK.md](docs/CARA-INSTAL-DAN-BUAT-APK.md)**.
Panduan desktop (Windows/Linux): [docs/NATIVE_BUILD.md](docs/NATIVE_BUILD.md).

```bash
scripts/setup-android-toolchain.sh    # JDK 17, Android SDK 35, NDK 28.2, Rust, cargo-ndk
scripts/build-android-apk.sh          # FFmpeg + libs Android + engine + APK
```

APK ditandatangani dengan kunci debug untuk uji coba.

## Lisensi

Kode BD Studios Apps dirilis dengan AGPL-3.0-or-later karena memuat komponen AGPL; lihat [NOTICE](NOTICE).

---

## Kontributor

BD Studios Apps dibangun di atas karya orang lain yang dermawan membagikannya:

- **Mesin render dan efek** — dari proyek open source yang dermawan membagikan kodenya.
- **Model AI ONNX** — Whisper (OpenAI), MODNet, Real-ESRGAN, RIFE, YOLO / YOLO Pose dan TTS lokal.
- **FFmpeg**, **MediaCodec**, **Slint**, **Jetpack Compose**, **UniFFI**, serta pustaka Rust
  lain yang tercantum di `Cargo.lock` dan `NOTICE`.

Daftar lengkap lisensi dan penulis ada di [NOTICE](NOTICE). Terima kasih kepada semuanya.

---

<p align="center"><b>BD Studios Apps</b> · Dikembangkan oleh Bang D'Jack · © 2026 BD Studios Blitar. Hak cipta dilindungi.</p>
<p align="center">Instagram: <a href="https://www.instagram.com/bangdjack.real/">@bangdjack.real</a></p>
