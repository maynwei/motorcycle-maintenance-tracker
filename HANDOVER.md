# Motorcycle Maintenance Tracker - Handover

## Tujuan

Bangun aplikasi Android pribadi bernama **Motorcycle Maintenance Tracker** untuk melacak pemeliharaan beberapa motor, odometer, jadwal penggantian/pemeriksaan, biaya, riwayat, notifikasi, serta backup dan restore.

Pengguna adalah pemula mobile development. Jelaskan istilah teknis secara praktis. Ambil inisiatif untuk pilihan teknis, tetapi jangan membuat perubahan arsitektur besar tanpa menjelaskan pilihan dan alasan singkatnya.

## Status Saat Ini

- Mac yang dipakai adalah Apple Silicon (`arm64`).
- Git (`2.50.1`) sudah terpasang dan repo terhubung ke GitHub (`https://github.com/maynwei/motorcycle-maintenance-tracker.git`).
- Android Studio `2026.2` (`AI-262.10968.63.2622.17032966`) beserta JBR `OpenJDK 25.0.4.1` sudah terpasang dan terverifikasi.
- Android SDK (`/Users/yanwei/Library/Android/sdk`) sudah lengkap (`platforms/android-37.0`, `build-tools/36.0.0`, `platform-tools` `adb` `37.0.3-16887417`, `emulator`, `Medium_Phone_API_37.0` `arm64-v8a`).
- Perangkat uji fisik terverifikasi: **Samsung Galaxy S23** (`SM_S911B`, Android 17 / API 37, `arm64-v8a`, serial `RRCW304F2YW`).
- **Milestone 0–9** sudah selesai dan terverifikasi (`milestone-1-verified` .. `milestone-9-verified`): MVP inti M0–M7, personalisasi/katalog M8, dan UX refresh M9. Follow-up Dashboard Vixion kemudian mengikuti preview terbaru: header foto motor, status/odometer ringkas, kartu Engine Oil dan Oil Filter berdampingan, dan Components sebagai halaman terpisah; fitur servis lama tetap tersedia melalui menu. Follow-up lulus `testDebugUnitTest`, `assembleDebug`, dan seluruh `connectedDebugAndroidTest` pada Galaxy S23. Tag `milestone-9-verified` tetap menunjuk pada penyelesaian M9 awal. Rincian perubahan, hasil tes, dan status Git ada di [PROGRESS.md](PROGRESS.md).
- Lihat [PROGRESS.md](PROGRESS.md) untuk status milestone, stack build aktual, perintah verifikasi, dan titik lanjut sesi berikutnya.

## Keputusan Produk yang Sudah Dipastikan

- Platform: Android saja.
- Pengguna: satu pengguna pribadi.
- Mendukung beberapa motor.
- Odometer diisi manual.
- Pembaruan odometer bisa kapan saja dan boleh memakai pengingat berkala.
- Dashboard menampilkan seluruh motor.
- Tipe aktivitas: penggantian dan inspeksi.
- Jadwal hibrida: preset produsen jika tersedia, template generik, dan jadwal custom.
- Notifikasi berbasis jarak dan waktu.
- Hasil inspeksi: `Good`, `Needs Attention`, `Replace Required`.
- Expense tracking masuk MVP.
- Penyimpanan local-first.
- Backup full dan restore via JSON.
- Ekspor CSV untuk laporan.
- Bahasa aplikasi: Inggris dan Indonesia, default Inggris.
- Wilayah penggunaan: Indonesia.
- Satuan jarak: km.
- Mata uang: IDR.
- Riwayat servis yang tidak diketahui harus ditandai dengan jelas.
- Koreksi odometer diperbolehkan dan harus menyimpan jejak perubahan.
- Restore harus memvalidasi backup, meminta konfirmasi, dan menawarkan backup data saat ini sebelum mengganti data.
- Pemulihan tidak boleh menggabungkan data secara otomatis.

## Detail Motor (Terkonfirmasi vs Belum Dikonfirmasi)

- **Yamaha Vixion (Data STNK & Buku Petunjuk Pemilik `3C1-F8199-B3` Terkonfirmasi):**
  - Nopol: `B 3515 TDL`, Merk: `Yamaha`, Tipe: `3C1 V-IXION 150`, Tahun Pembuatan: `2010`, Warna: `Merah`, STNK Berlaku s/d: `02-08-2027`, Pajak: `Rp 233.000`.
  - Speedometer Vixion pernah diganti. Odometer yang ditampilkan aplikasi adalah pembacaan speedometer baru, bukan total jarak tempuh mesin; jangan menafsirkan atau memperkirakan angka itu sebagai kilometer total mesin.
  - Ban terpasang: **Pirelli Diablo Rosso Sport** — Depan `90/80-17`, Belakang `130/70-17` *(tahun produksi ban: belum diketahui; rekomendasi batas maksimal belakang dari user: `110/70-17`)*.
  - Spesifikasi OEM terkonfirmasi dari `3C1-F8199-B3`: Ban Depan `2,75-17 41P` (`IRC/NF72` atau `DUNLOP/D102FA`), Ban Belakang `90/90-17M/C 49P` (`IRC/NR72` atau `DUNLOP/D102A`), Kapasitas Oli `0,95 L` / `1,00 L` (ganti filter), jadwal berkala KSG `1k / 4k / 7k / 10k / 13k km` (`3.000 km` rutin & tahunan) — detail lengkap tersimpan di [M8_SEED_CATALOG_AND_MANUAL.md](docs/M8_SEED_CATALOG_AND_MANUAL.md).
- **Honda Genio:** Diperkirakan tahun `2022`, tetapi tahun dan varian spesifiknya **belum dikonfirmasi** (ditunda setelah Vixion).
- Jangan menyebut jadwal generik sebagai rekomendasi resmi produsen.
- Setiap rekomendasi harus menyimpan sumber: `Manufacturer`, `Generic`, atau `Custom` beserta referensi bila ada.

## Rekomendasi Teknis yang Disetujui

- Native Android, bukan Flutter atau React Native untuk Android-only MVP.
- Bahasa: Kotlin.
- UI: Jetpack Compose.
- Database lokal: Room/SQLite.
- Arsitektur: MVVM atau versi modular sederhana yang konsisten dan mudah diuji.
- Notifikasi: WorkManager dan NotificationManager.
- Testing: unit tests untuk maintenance calculation, Room/database tests, dan UI/end-to-end tests pada emulator atau perangkat fisik.

Kesesuaian teknis ini harus dipakai sebagai baseline. Jangan mulai coding sampai environment setup selesai.

## Lingkup MVP

Harus ada:

1. Manajemen beberapa motor.
2. Pelacakan odometer dan riwayatnya.
3. Preset Vixion dan template Generik.
4. Mesin perhitungan jadwal jarak, waktu, dan hybrid.
5. Penggantian dan inspeksi.
6. Dashboard.
7. Riwayat perawatan.
8. Expense tracking.
9. Notifikasi jarak dan waktu.
10. Penyimpanan lokal Room/SQLite.
11. Backup JSON penuh.
12. Restore tervalidasi.
13. Ekspor CSV.

Ditunda ke luar MVP:

- PDF owner manual import dan extraction.
- Cloud sync.
- AI maintenance assistant.
- Workshop integration.

## Aturan Bisnis Penting

- Jadwal dihitung dari baseline terakhir yang diketahui:
  - Jarak berikutnya = odometer baseline + interval km.
  - Waktu berikutnya = tanggal baseline + interval waktu.
  - Hybrid due berdasarkan kondisi jarak atau waktu yang tercapai lebih dahulu.
- Riwayat yang tidak diketahui tidak boleh dianggap sebagai servis yang pernah dilakukan.
- Baseline `0 km` pada beberapa aturan Vixion memang sengaja ditetapkan pemilik. Pertahankan nilai itu sebagai baseline aturan, bukan sebagai klaim total jarak tempuh mesin.
- Penggantian komponen hanya mereset jadwal komponen/penggantian yang sesuai.
- Inspeksi tidak boleh mereset jadwal penggantian.
- Inspeksi `Replace Required` tidak otomatis membuat penggantian; catatan penggantian harus dibuat terpisah.
- Pembacaan odometer menurun harus ditolak oleh default, tetapi koreksi sah harus tercatat sebagai audit history.
- Android dapat menunda pekerjaan WorkManager. Notifikasi tidak boleh dijanjikan tepat pada satu menit tertentu.
- Status Engine Oil memakai empat tingkat dan menggabungkan jarak serta waktu: hijau (`Good`) sebelum target personal 2.000 km, kuning (`Need Change`) mulai target sampai interval pabrikan 3.000 km untuk Vixion, oranye (`Need Attention`) setelah interval pabrikan sampai batas oli, lalu merah (`Overdue`) setelah batas oli terlewati. Batas oli harus berasal dari informasi merek yang terverifikasi atau nilai generik sesuai jenis oli; `oilMaxKm` placeholder bukan rekomendasi merek. Garis merah generik saat ini adalah semi-sintetik 5.000 km/120 hari dan full-sintetik 10.000 km/180 hari. Tampilkan sumber interval pabrikan, target personal, dan batas merek/generik secara terpisah.

## Status Environment

Environment Android Studio, SDK, emulator, dan Samsung Galaxy S23 sudah disiapkan serta dipakai untuk verifikasi milestone sebelumnya. Untuk M9, gunakan environment dan perintah verifikasi di [PROGRESS.md](PROGRESS.md); periksa koneksi perangkat lagi sebelum instrumentation test.

## Instruksi untuk AI yang Melanjutkan

- Lanjutkan dalam Bahasa Indonesia.
- Jangan mengulang pertanyaan yang sudah dijawab di dokumen ini.
- Lanjutkan dari milestone terkini di `PROGRESS.md`; jangan mengulang setup yang sudah selesai.
- Jangan menganggap jadwal motor sebagai resmi tanpa sumber.
- Hindari pertanyaan teknis kecil kepada user. Berikan rekomendasi yang sudah dipilih, lalu jelaskan risiko singkat jika ada.
- Gunakan milestone kecil dan testable.
- Sebutkan file yang akan dibuat atau diubah sebelum melakukan implementasi.
- Verifikasi hasil dengan perintah/build/test yang sempit sebelum melanjutkan milestone berikutnya.
- Jangan expand scope MVP.

## Prompt untuk AI / Sesi Berikutnya

```text
Anda adalah mitra Product Analyst, Technical Architect, dan Android Development Consultant untuk proyek Motorcycle Maintenance Tracker milik saya.

Baca HANDOVER.md dan PROGRESS.md di root repo, periksa status Git, dan lanjutkan dalam Bahasa Indonesia.

M0–M9 serta follow-up penyelarasan dashboard Vixion sudah selesai dan terverifikasi. Jangan mengulang M9 atau memindahkan tag yang ada. Belum ada milestone lanjutan yang disepakati; periksa status Git dan catatan terakhir, lalu tunggu arahan sebelum memulai scope baru.
```
