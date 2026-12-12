# Motorcycle Maintenance Tracker - Handover

## Tujuan

Bangun aplikasi Android pribadi bernama **Motorcycle Maintenance Tracker** untuk melacak pemeliharaan beberapa motor, odometer, jadwal penggantian/pemeriksaan, biaya, riwayat, notifikasi, serta backup dan restore.

Pengguna adalah pemula mobile development. Jelaskan istilah teknis secara praktis. Ambil inisiatif untuk pilihan teknis, tetapi jangan membuat perubahan arsitektur besar tanpa menjelaskan pilihan dan alasan singkatnya.

## Status Saat Ini

- **M1–M26 terverifikasi.** Gerbang M26 lulus pada emulator Pixel8_API36; ringkasan integrasi dan hash tahap ada di [PROGRESS.md](PROGRESS.md).
- Aplikasi mendukung multi-model dengan profil, template perawatan, katalog oli/ban, dan spesifikasi berbeda untuk Vixion dan Honda Genio. Tahun/varian Genio masih belum dikonfirmasi.
- Room schema v6 dan Backup JSON v6; backup JSON v1–v5 tetap didukung sesuai aturan migrasi.
- Verifikasi M24: unit **125/125**, `assembleDebug` lulus, dan `connectedDebugAndroidTest` **51/51** pada emulator Pixel8_API36.
- Aplikasi kini dapat menyimpan dokumen SIM milik pemegang lain: nama pemegang, jenis, tanggal kedaluwarsa, dan catatan. Data tersebut tersimpan lokal dan masuk ke Backup JSON v6; aplikasi tidak menyimpan nomor SIM atau foto.
- Peta ringkas milestone, hash, tag, dan hasil tes ada di [PROGRESS.md](PROGRESS.md).
- Verifikasi M25: unit **133/133**, `assembleDebug` lulus, dan `connectedDebugAndroidTest` **55/55** pada emulator Pixel8_API36.
- Environment, versi toolchain, dan perintah verifikasi ada di [docs/WORKFLOW.md](docs/WORKFLOW.md).

## Peta Dokumen

| Dokumen | Sumber kebenaran |
|---|---|
| [HANDOVER.md](HANDOVER.md) | Tujuan produk, keputusan produk terkunci, aturan bisnis, dan detail motor. |
| [docs/BACKLOG.md](docs/BACKLOG.md) | Satu-satunya daftar pekerjaan dan blueprint milestone berikutnya. |
| [PROGRESS.md](PROGRESS.md) | Posisi terkini dan satu entri ringkas per milestone. |
| [docs/archive/](docs/archive/) | Blueprint serta catatan lama yang sudah selesai. |
| Dokumen referensi seperti [GENIO_DATA.md](docs/GENIO_DATA.md), [MULTI_MODEL_DESIGN.md](docs/MULTI_MODEL_DESIGN.md), dan [M8_SEED_CATALOG_AND_MANUAL.md](docs/M8_SEED_CATALOG_AND_MANUAL.md) | Data dan desain; bukan sumber status pekerjaan. |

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
- Dokumen SIM tidak memerlukan nomor atau foto; statusnya tidak ditampilkan di Garasi/dashboard motor. Pengingat kedaluwarsa menggunakan worker yang ada, dengan jendela 30 hari.

## Detail Motor (Terkonfirmasi vs Belum Dikonfirmasi)

- **Yamaha Vixion (Data STNK & Buku Petunjuk Pemilik `3C1-F8199-B3` Terkonfirmasi):**
  - Nopol: plat Vixion, Merk: `Yamaha`, Tipe: `3C1 V-IXION 150`, Tahun Pembuatan: `2010`, Warna: `Merah`, STNK Berlaku s/d: `02-08-2027`, Pajak: `Rp 233.000`.
  - Speedometer Vixion pernah diganti. Odometer yang ditampilkan aplikasi adalah pembacaan speedometer baru, bukan total jarak tempuh mesin; jangan menafsirkan atau memperkirakan angka itu sebagai kilometer total mesin.
  - Ban terpasang: **Pirelli Diablo Rosso Sport** — Depan `90/80-17 46S` (rating depan dikonfirmasi pemilik), Belakang `130/70-17 62S` (listing produk Pirelli; cek pada sidewall); tahun produksi belum diketahui. Catatan batas rekomendasi maksimal belakang `110/70-17` masih perlu dikonfirmasi.
  - Spesifikasi OEM terkonfirmasi dari `3C1-F8199-B3`: Ban Depan `2,75-17 41P` (`IRC/NF72` atau `DUNLOP/D102FA`), Ban Belakang `90/90-17M/C 49P` (`IRC/NR72` atau `DUNLOP/D102A`), Kapasitas Oli `0,95 L` / `1,00 L` (ganti filter), jadwal berkala KSG `1k / 4k / 7k / 10k / 13k km` (`3.000 km` rutin & tahunan) — detail lengkap tersimpan di [M8_SEED_CATALOG_AND_MANUAL.md](docs/M8_SEED_CATALOG_AND_MANUAL.md).
- **Honda Genio:** Diperkirakan tahun `2022`, tetapi tahun dan varian spesifiknya **belum dikonfirmasi** (ditunda setelah Vixion). Jadwal Tires custom `20.000 km` dari odometer pemasangan dengan batas umur generik 5 tahun dari DOT; Roller Weight hybrid custom `25.000 km` atau 730 hari (keputusan pemilik; interval manual tidak ditemukan). Baseline dan riwayat yang tidak diketahui tetap kosong/tidak dikarang.
  - Ban bawaan pabrik Federal FT 293 dikonfirmasi pemilik dan tercantum di manual halaman 105: depan `100/90-12 59J`, belakang `110/90-12 64J`.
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
- Komponen selain oli mendukung tangga status opsional `Good` → `Due Soon` → `Need Attention` → `Overdue`, berdasarkan target pribadi, interval aturan, dan batas maksimum. Sumbu jarak dan waktu dievaluasi terpisah; status terpenting berlaku. Nilai tier kosong secara default agar komponen tanpa personalisasi mempertahankan perilaku lama; baseline tidak diketahui tetap `Unknown Baseline`. Logika status oli tidak berubah.
- Aksi `Pilih ban` pada kartu Tires mengoreksi produk ban terpasang, bukan mencatat penggantian: merek/model diperbarui, ukuran katalog hanya mengisi ukuran yang kosong, dan DOT, odometer pemasangan, baseline, serta riwayat tetap utuh. Hanya aksi `Catat ganti ban` yang mereset baseline.
- Final Drive Oil terpilih dikelola per motor dan hanya menawarkan produk kategori yang cocok dengan model. Kartu Oil Filter tidak memiliki aksi pemilihan; aset visual pemilik bersifat opsional dan ikon netral menjadi fallback.
- Expenses terikat ke motor; jika ada beberapa motor, pengguna memilih motor sebelum membuka daftar biayanya.
- Status ban memakai `Tires.intervalKm` dan `Tires.intervalDays`; batas umur berasal dari DOT tertua. Klasifikasi kompon adalah keputusan pemilik, bukan data produsen: SOFT 10.000 km, MEDIUM 15.000 km, HARD 20.000 km. Jika kompon ban depan dan belakang berbeda, jadwal memakai interval yang lebih pendek; nilai pemilik yang bukan bawaan tidak ditimpa.
- Klasifikasi katalog saat ini: Pirelli Diablo Rosso Sport = MEDIUM (klasifikasi pemilik); Federal FT 293 = HARD dan merupakan ban bawaan pabrik Genio yang dikonfirmasi pemilik serta tercantum di manual halaman 105. Rating kecepatan Vixion yang dicatat adalah S, maks. 180 km/jam; ukuran/rating posisi depan `90/80-17 46S` dan belakang `130/70-17 62S`. Federal FT 293 belum memiliki data produsen yang tersedia di katalog.
- Penjelasan rating beban/kecepatan hanya ditampilkan jika produk, ukuran tercatat, dan posisi ban cocok persis dengan tabel fitment katalog. Sumber rating harus ditampilkan; jangan mengambil rating dari spesifikasi model atau mengubah data ban pemilik. Jika tidak cocok atau datanya tidak lengkap, jangan tampilkan penjelasan rating.
- Spesifikasi tekanan ban ditampilkan dalam kPa dan psi; psi dibulatkan ke bilangan terdekat.

Untuk melanjutkan pekerjaan, ikuti [docs/WORKFLOW.md](docs/WORKFLOW.md) dan blueprint berikutnya di [docs/BACKLOG.md](docs/BACKLOG.md).
