<h1 align="center">BD Studios Apps</h1>
<h3 align="center">Editor video native untuk Android, Windows dan Linux — dikunci dengan Token BD5.</h3>

<div align="center">
<img src="android-native/app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" alt="BD Studios" width="140" />

**Versi 5.0.4** · Bang D'Jack · BD Studios Blitar

</div>

## Tentang BD Studios Apps

BD Studios Apps adalah editor video karya **Bang D'Jack (Muhammad Zakaria Sultoni)** dari
**BD Studios Blitar**. Potong klip di timeline, atur warna dengan filter siap pakai, tambahkan
teks, watermark dan overlay, pilih ukuran keluaran hingga 4K, lalu ekspor video langsung di
perangkat Anda. Aplikasi dibuka dengan Token BD5 dari BD Studios Token Generator — tanpa akun,
tanpa server.

- **Android**: Kotlin + Jetpack Compose (`android-native/`), mesin Rust lewat UniFFI, FFmpeg + MediaCodec.
- **Windows / Linux**: antarmuka Slint (`src/`).
- **Tampilan BD**: tema gelap/terang BD Apps, header BD Studios dengan versi, Riwayat proyek,
  dock editor BD tanpa menu ganda (Trim, Musik, Filter, Efek, Animasi, Teks, Subtitle,
  Watermark, Overlay, Rasio, Latar belakang, Kecepatan, Volume, Playback, Mirror, Potong,
  Transisi, Stiker), thumbnail filter dari frame proyek sendiri, sheet ekspor BD v4 (480p–4K,
  Sharpen atau Real-ESRGAN ×4, Stabilizer), halaman Pengaturan dengan kontak, daftar model AI,
  akun User (masa aktif token, hitung mundur) dan kontak Telegram.
- **Efek dan filter dipisah**: Efek berisi yang bergerak/beranimasi, Filter berisi yang diam.
- **Latar belakang**: warna, buram (slider tingkat), atau gambar kustom dari galeri.
- **Timeline**: tombol + mengikuti garis playhead dan media baru disisipkan di posisi itu
  (di tengah klip, ke depannya); tombol ganti media bergambar daur ulang; tekan lama klip untuk
  mengangkatnya, geser urutan, lalu centang.
- **Pangkas dengan gesture**: di pratinjau sudut digeser untuk memangkas dan bagian dalam digeser
  untuk memindah, dengan 12 rasio siap pakai (1:1, 4:5, 9:16, 16:9, 4:3, 3:4, 3:2, 2:3, 21:9,
  2.39:1, 5:4, 1.85:1) atau Bebas; ketuk OK untuk memangkas klip.
- **Posisi Watermark tetap**: WM 1, 2, 3 … di 9 titik, tidak bisa digeser, warna teks, ukuran
  dan transparansi bisa diubah; watermark bisa diganti gambar unggahan.
- **Bank font**: semua teks (judul, caption, watermark) memakai 5 font bawaan (Inter,
  Montserrat, Bebas Neue, Pacifico, Anton) dan 25 font display bawaan aplikasi; 37 font lain
  diunduh sekali dari bank font GitHub
  [bd-studios-fonts](https://github.com/sultonimas58-code/bd-studios-fonts), lalu tersedia offline.
- **Token BD5 (offline)**: dibuka dengan "User 1 / Nama / BD5-…" dari Token Generator. Riwayat
  token disimpan di perangkat, halaman utama terkunci saat token habis (hubungi
  t.me/bangdjack), alarm H-1 meminta perpanjangan, dan token baru menggantikan masa aktif
  (tidak menumpuk).
- **Watermark BD v4**: 6 model (BD Studios, Bang D'Jack, Cinematic, Modern, Badge, Tanda
  tangan), teks, warna, 14 font, gaya (tebal, miring, garis bawah, bayangan, garis luar,
  kotak), posisi 9 titik, transparansi, dan unggah logo PNG.
- **27 bahasa**: setiap teks dan menu diterjemahkan di semua bahasa di opsi Bahasa
  (ar az bn de en es fa fr he hi hr hu id it ja ko nl pl pt-BR ru th tr uk ur vi zh-Hans zh-TW).

## AI lokal

Semua AI berjalan di perangkat, tanpa unggah, dan modelnya diunduh dari rilis `models-v1`
repo ini (Pengaturan › AI dan pemrosesan):

- **Subtitle**: Whisper / Parakeet, ditambah hapus jeda diam dan potong video lewat transkrip.
- **Hapus latar**: RVM (orang) dan IS-Net (objek); kuas cerdas SlimSAM untuk memilih objek.
- **Stabilizer**: per klip di timeline, atau semua klip sekaligus dari sheet Ekspor.
- **Ekspor**: Sharpen mesin atau Real-ESRGAN ×4 (salah satu), berjalan di latar belakang
  dengan persen, bisa dibatalkan, dan pindah ke Sharpen bila tidak bergerak 10 detik.
- **Kecepatan**: "Haluskan gerakan" ×2/×3/×4 dengan frame campuran, tanpa AI.
- **Musik**: deteksi beat untuk potong/kedip mengikuti lagu, ekstrak audio dari video.
- **Dubbing**: bacakan subtitle dengan suara AI atau unggah audio.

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
