# CekHarga Retail

Aplikasi Android untuk memeriksa **referensi harga** produk di Alfamidi dan
Indomaret, mencatat observasi harga sendiri, dan menyusun daftar belanja yang
transparan. Setiap harga menampilkan sumber, waktu pengamatan, dan status
kesegaran data. Aplikasi tidak mengklaim harga kasir dan tidak mengambil data
dari platform retailer secara otomatis.

- Package: `app.cekhargaretail`
- Versi saat ini: **1.0.0** (`versionCode 1`)
- Minimum Android: 8.0 (API 26), target API 35
- Bahasa antarmuka: Indonesia
- Repositori: <https://github.com/muhammad1505/CekHargaRetail>

## Fitur

- **Scan barcode** dengan CameraX dan ML Kit: izin kamera, lampu, pinch-to-zoom,
  fokus ketuk, jeda pemindaian, suara/getaran, mode berkelanjutan, dan input
  barcode manual.
- **OCR label harga** dengan ML Kit di perangkat. Hasil OCR wajib dikonfirmasi
  pengguna sebelum dipakai; foto tetap di penyimpanan privat aplikasi.
- **Pencarian produk** dari data lokal dan metadata Open Food Facts. Open Food
  Facts dipakai untuk nama/merek/ukuran/foto, bukan harga jual.
- **Observasi harga lokal** per retailer dan cabang, termasuk harga normal,
  promo, harga member, serta laporan selisih harga rak dan kasir.
- **Keranjang pintar**: jumlah barang, promo, harga member, harga manual, dan
  peringatan bila harga belum lengkap.
- **Perbandingan Alfamidi vs Indomaret** dari barang yang sama. Aplikasi
  menolak menyimpulkan toko termurah bila data salah satu toko belum lengkap.
- **Favorit, riwayat scan, laporan, dan daftar belanja tersimpan** di perangkat.
- **Cabang toko** untuk memprioritaskan observasi harga cabang tertentu.
- **Offline-first**: produk, harga, keranjang, dan riwayat tetap dapat dibuka
  tanpa internet. Metadata Open Food Facts disegarkan lewat WorkManager saat
  jaringan tersedia.
- **Menu Akun yang jujur**: membuka halaman member/login resmi Alfamidi dan
  Klik Indomaret di browser. Aplikasi tidak meminta, menyimpan, atau memalsukan
  kredensial retailer.

## Sumber data dan batasan

Harga tidak diambil dari API resmi retailer karena tidak ada API publik yang
tersedia untuk aplikasi ini, dan scraping tanpa izin tidak dilakukan. Data
harga berasal dari:

1. Observasi yang Anda masukkan sendiri setelah melihat label atau platform
   resmi.
2. Harga manual yang Anda tetapkan pada keranjang.

Karena itu:

- Harga berlabel **USER_REPORT** dan **LOCAL_ONLY** belum terverifikasi dan
  hanya tersimpan di perangkat ini.
- Status **TERBARU**, **PERLU_DIPERIKSA**, dan **KEDALUWARSA** dihitung dari
  waktu observasi dan ambang di Pengaturan. Status tersebut bukan jaminan harga
  di kasir.
- Promo, harga member, stok, dan harga per cabang dapat berubah kapan saja.
- Tombol katalog/akun membuka situs resmi di browser. Aplikasi tidak membaca
  cookie, sesi, atau halaman login.
- Foto bukti dan foto OCR disimpan secara privat; tidak ada unggahan otomatis
  ke server mana pun.

## Izin aplikasi

- **Kamera**: memindai barcode dan memfoto label untuk OCR.
- **Getaran**: umpan balik saat barcode terbaca (dapat dimatikan).
- **Internet dan status jaringan**: pencarian Open Food Facts dan deteksi mode
  offline.
- Aplikasi tidak meminta lokasi GPS. Koordinat cabang hanya diisi manual bila
  Anda menginginkannya.

## Menjalankan dan menguji

Persyaratan: JDK 17 dan Android SDK 35. Proyek ini memakai Gradle Wrapper 8.9.

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

APK debug dihasilkan di `app/build/outputs/apk/debug/app-debug.apk` dengan
application ID `app.cekhargaretail.debug`.

Build release memakai R8 dan **wajib ditandatangani**. Workflow menolak
membuat build release bila secret signing belum tersedia. Secret yang dipakai:

- `KEYSTORE_BASE64`
- `KEYSTORE_PASSWORD`
- `KEY_ALIAS`
- `KEY_PASSWORD`

Alur CI ada di `.github/workflows/build.yml`. Unit test dan build debug berjalan
pada push ke `main` dan pull request. Job release berjalan pada tag `v*` atau
`workflow_dispatch` dengan input `release=true`.

## Struktur singkat

```text
app/src/main/java/app/cekhargaretail/
├── data/          Room, Open Food Facts, DataStore, foto privat, WorkManager
├── di/            AppContainer dan CompositionLocal
├── domain/        Validasi barcode, resolver harga, keranjang, OCR, kebijakan
├── ui/            Compose: dashboard, scanner, OCR, produk, keranjang, dll.
└── MainActivity.kt
```

## Catatan rilis

## Rilis 1.0.0

- Rilis awal CekHarga Retail untuk Alfamidi dan Indomaret.
- Scan barcode dengan kamera, input manual, lampu, zoom, fokus, suara/getaran,
  dan mode berkelanjutan.
- OCR label harga di perangkat dengan konfirmasi harga sebelum disimpan.
- Pencarian produk lokal dan Open Food Facts, lengkap dengan status verifikasi
  dan sumber data.
- Observasi harga per retailer/cabang, laporan harga dan selisih, riwayat,
  favorit, serta daftar belanja tersimpan.
- Keranjang dengan kuantitas, promo, harga member, harga manual, dan peringatan
  harga belum lengkap.
- Perbandingan Alfamidi dan Indomaret tanpa menyimpulkan pemenang bila data
  belum lengkap.
- Menu Akun membuka halaman resmi di browser dan tidak menyimpan kredensial.
- Dukungan offline-first dan pengaturan tema, kesegaran harga, serta hapus data
  lokal.
