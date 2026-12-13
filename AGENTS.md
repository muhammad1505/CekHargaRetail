# AGENTS.md — CekHarga Retail

Instruksi ini berlaku untuk semua agent yang bekerja di repo ini. Baca juga
`README.md`, `app/build.gradle.kts`, dan `.github/workflows/build.yml` sebelum
mengubah kode.

## 1. Lingkungan kerja

- Repo: `/sdcard/code/CekHargaRetail`, branch utama `main`.
- Android single-module `:app`, package `app.cekhargaretail`.
- JDK 17, compileSdk/targetSdk 35, minSdk 26, Gradle Wrapper 8.9.
- Versi aplikasi ada di `app/build.gradle.kts` (`versionCode` dan `versionName`).
- Changelog aplikasi bersumber dari `README.md` dan dipaketkan sebagai
  `assets/changelog.md` saat build.
- Workflow CI/release: `.github/workflows/build.yml`.
- Alat yang tersedia: `git`, `gh`, `curl`. File sementara gunakan `/tmp/opencode`.
- **Jangan menjalankan Gradle, build, atau test secara lokal** kecuali diminta
  eksplisit. Validasi hanya lewat GitHub Actions.
- Jangan menyentuh atau menghapus perubahan pengguna yang tidak terkait.
- Jangan commit `local.properties`, `*.jks`, `*.keystore`,
  `keystore.properties`, `build/`, `.gradle/`, `app/build/`, atau file secret.
- Jangan pernah menampilkan isi secret di log atau jawaban.

## 2. Alur kerja

1. Baca file terkait, `git status`, dan `git log -5`.
2. Buat perubahan sekecil mungkin. Ikuti arsitektur, nama, dan gaya yang sudah
   ada. Jangan refactor di luar kebutuhan.
3. Cek statis: `git diff --check`, cari `TODO`/placeholder, dan pastikan tidak
   ada file yang tidak sengaja ikut berubah.
4. Commit dengan pesan bahasa Indonesia yang ringkas. Commit rilis memakai
   format `Rilis <versi>: <ringkasan>`.
5. Push ke `main`, lalu tunggu CI unit test dan build debug hijau.
6. Jangan membuat tag sebelum test di commit yang sama hijau dan sebelum
   ambang rilis di bagian 3 terpenuhi.
7. Jika perlu validasi build signed sebelum tag, jalankan
   `gh workflow run CI --ref main -f release=true` lalu tunggu job selesai.
8. Baru buat tag `v<versi>` dan push tag.
9. Tunggu job release hijau. Unduh dan verifikasi artefak.
10. Minta pengguna menguji di perangkat. Jangan klaim "sudah dites" jika belum.

## 3. Versi dan changelog

- Jangan merilis setiap perbaikan kecil. Kumpulkan minimal 5 perbaikan sejak
  rilis terakhir; rilis hanya setelah ambang itu tercapai atau pengguna meminta
  rilis secara eksplisit.
- Selama ambang belum tercapai, jangan menaikkan `versionCode`/`versionName`,
  menambah heading `## Rilis <versi>`, atau membuat tag.
- Satu rilis = satu versi. Naikkan patch satu langkah setiap rilis.
- `versionCode` selalu naik dan tidak pernah dipakai ulang.
- Jangan memakai suffix `-fix`, `-patch`, atau tanggal.
- Jangan lompat ke minor/major tanpa persetujuan eksplisit.
- `versionName` harus sama persis dengan tag tanpa prefix `v` dan heading
  changelog.
- Setiap rilis wajib punya heading persis `## Rilis <versi>` di `README.md`.
- Catatan rilis memakai bahasa Indonesia, menjelaskan dampak ke pengguna, bukan
  detail internal. Jangan menulis ulang catatan rilis lama; hanya boleh
  merapikan urutan atau typo.
- Section rilis disimpan urut naik (1.0.0, 1.0.1, ...). About screen membaca
  changelog dengan urutan terbalik, jadi rilis terbaru harus berada di akhir
  file agar tampil paling atas.
- Ringkasan perubahan harus jujur: jangan mengklaim fitur yang belum diuji di
  perangkat.

## 4. CI/CD dan signing

- Test dan build debug berjalan pada push/PR non-tag.
- Job release berjalan pada tag `v*` atau `workflow_dispatch` dengan input
  `release=true`.
- Guard rilis memeriksa `versionName` == tag == heading README. Jangan
  menonaktifkan guard ini.
- Build release ditandatangani dengan secret:
  - `KEYSTORE_BASE64`
  - `KEYSTORE_PASSWORD`
  - `KEY_ALIAS`
  - `KEY_PASSWORD`
- Artefak rilis: `cekharga-retail-${TAG}.apk` dan `SHA256SUMS`.
- Jangan publikasikan APK unsigned.
- Verifikasi rilis dengan `sha256sum -c SHA256SUMS`, cek signature, dan catat
  ukuran byte APK.
- Tag push melewati job test, jadi test harus hijau di `main` sebelum tag dibuat.
- Jangan mengubah kebijakan prune/tag tanpa diminta.
- Jika CI gagal: baca log lengkap, perbaiki file terkait saja, push ulang, dan
  ulangi. Jangan menurunkan versi atau menghapus test hanya agar hijau.

## 5. Integritas data harga

- Jangan mengarang harga, promo, stok, atau status verifikasi resmi.
- Harga resmi hanya boleh berlabel resmi bila benar-benar berasal dari sumber
  resmi yang sah dan dapat diaudit. Saat ini aplikasi hanya memakai observasi
  pengguna dan input manual.
- Jangan menambahkan scraping, login otomatis, atau pemanggilan endpoint privat
  retailer tanpa izin tertulis.
- Laporan pengguna tetap terpisah dari data resmi, diberi `LOCAL_ONLY`, dan
  tidak boleh menimpa data resmi.
- Jangan menampilkan pemenang perbandingan toko bila harga salah satu toko
  belum lengkap.
- Menu Akun tidak boleh meminta kata sandi/OTP retailer atau memalsukan sesi
  login. Login hanya membuka situs resmi di browser.
- Semua foto (bukti dan OCR) tetap di penyimpanan privat aplikasi dan tidak
  diunggah otomatis.
- Setiap `ImageProxy` wajib ditutup. Jangan menahan bitmap setelah OCR selesai.

## 6. Build release dan ukuran APK

- Release memakai R8: `isMinifyEnabled = true` dan `isShrinkResources = true`.
- Jangan mengembalikan aturan ProGuard yang terlalu luas seperti
  `-keep class org.jsoup.**`, `okhttp3.**`, atau `okio.**`; library tersebut
  sudah punya consumer rules.
- Aturan keep yang wajib dipertahankan:
  - Constructor `SyncWorker` untuk WorkManager.
  - Nama enum di `app.cekhargaretail.**` karena disimpan sebagai JSON/Room.
- Jika menambah kode yang diakses lewat reflection, tambahkan keep rule
  spesifik untuk class/constructor tersebut, bukan seluruh package.
- `resourceConfigurations` dibatasi ke `in`/`id`. Jangan menambah bahasa baru
  tanpa permintaan.
- Metadata dependensi tidak ditulis ke APK (`dependenciesInfo`).
- Baseline awal v1.0.0: ukuran APK akan dicatat setelah build signed pertama.
  Jika ukuran melonjak, periksa `classes.dex`, `resources.arsc`, dan aset besar
  sebelum menambah dependency baru.
- Jangan mengorbankan kompatibilitas data pengguna demi mengecilkan APK.

## 7. Kompatibilitas data

- Riwayat unduhan/pemindaian, laporan, langganan, keranjang, dan pengaturan
  disimpan sebagai JSON/Room/DataStore. Jangan mengganti nama enum atau key
  JSON/Room tanpa migrasi.
- Data lama harus tetap terbaca setelah update. Jika format berubah, tulis
  migrasi dan unit test untuk data versi lama.
- File foto pengguna tidak boleh dihapus atau dipindahkan tanpa aksi eksplisit
  dari pengguna.

## 8. Gaya komunikasi

- Bahasa Indonesia, ringkas, langsung ke hasil.
- Laporkan: apa yang berubah, bukti CI (run ID/status), hash dan ukuran APK,
  serta hal yang perlu dites.
- Jangan mengklaim sukses tanpa bukti CI. Jika belum bisa diverifikasi, katakan
  terus terang.
- Jika ada keputusan desain yang berisiko, jelaskan pilihan dan konsekuensinya
  sebelum menerapkannya.

## 9. Checklist rilis

- [ ] Ambang rilis terpenuhi (minimal 5 perbaikan) atau pengguna meminta rilis.
- [ ] Perubahan sesuai permintaan, tanpa regresi yang diketahui.
- [ ] `git diff --check` bersih.
- [ ] Tidak ada secret atau artefak build yang ikut ter-commit.
- [ ] `versionCode` dan `versionName` dinaikkan.
- [ ] Heading `## Rilis <versi>` ada di `README.md` dan urutannya benar.
- [ ] Unit test dan build debug CI hijau di `main`.
- [ ] Build signed manual hijau (disarankan sebelum tag).
- [ ] Tag `v<versi>` dibuat dan job release hijau.
- [ ] APK dan `SHA256SUMS` tersedia; hash cocok; ukuran dilaporkan.
- [ ] Pengguna diberi checklist tes perangkat.

## 10. Perintah referensi

```bash
# Cek perubahan
git status
git diff --check

# Push dan tunggu test
git push origin main
gh run list --workflow=CI --branch=main --limit 3
gh run watch <run-id> --exit-status

# Validasi build signed sebelum tag
gh workflow run CI --ref main -f release=true
gh run watch <run-id> --exit-status

# Rilis
git tag -a v<versi> -m "Rilis <versi>: <ringkasan>"
git push origin v<versi>

# Verifikasi rilis
gh release view v<versi> --json tagName,assets
sha256sum -c SHA256SUMS
```
