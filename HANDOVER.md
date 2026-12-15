# Motorcycle Maintenance Tracker - Handover

## Tujuan

Bangun aplikasi Android pribadi bernama **Motorcycle Maintenance Tracker** untuk melacak pemeliharaan beberapa motor, odometer, jadwal penggantian/pemeriksaan, biaya, riwayat, notifikasi, serta backup dan restore.

Pengguna adalah pemula mobile development. Jelaskan istilah teknis secara praktis. Ambil inisiatif untuk pilihan teknis, tetapi jangan membuat perubahan arsitektur besar tanpa menjelaskan pilihan dan alasan singkatnya.

## Status Saat Ini

- **M1–M35 terverifikasi**; ringkasan integrasi, hash tahap, dan hasil tes ada di [PROGRESS.md](PROGRESS.md). M35 selesai; sisa persetujuan rilis adalah URL Kebijakan Privasi resmi pemilik.
- Aplikasi mendukung multi-model dengan profil, template perawatan, katalog oli/ban, dan spesifikasi berbeda untuk Vixion dan Honda Genio. Tahun/varian Genio masih belum dikonfirmasi.
- Room schema v10 memisahkan referensi/katalog APK dari data personal dan preferensi pemilik. Backup JSON v7 tetap didukung dan Backup Bundle ZIP v8 mengekspor data personal, katalog custom, preferensi, dan referensi media; restore JSON v1–v7 tetap kompatibel.
- Aplikasi dapat menyimpan dokumen SIM milik pemegang lain: nama pemegang, jenis, tanggal kedaluwarsa, dan catatan. Aplikasi tidak menyimpan nomor SIM atau foto; data SIM tetap termasuk dalam backup.
- Peta ringkas milestone, hash, tag, dan hasil tes ada di [PROGRESS.md](PROGRESS.md).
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
- Pengingat pajak tahunan menggunakan jendela pengingat tahunan yang sama dengan pengingat menjelang jatuh tempo STNK.
- Tombol "Reset ke Profil Awal Vixion" tidak boleh ada; tidak ada aksi reset profil bawaan yang dapat menimpa data atau riwayat pengguna.
- Oli SAE 10W-40 tetap boleh dipilih untuk Vixion. Bila dipilih, tampilkan catatan netral bahwa buku manual `3C1-F8199-B3` mencantumkan SAE 20W-40 atau 20W-50; jangan menyebut SAE 10W-40 sesuai rekomendasi manual.
- Data aplikasi dipisah ke empat domain: `REFERENCE_SPECS` dan `PRODUCT_CATALOG` adalah referensi read-only di APK dan tidak masuk backup; `PERSONAL_DATA` dan `PERSONAL_PREFERENCES` tidak di-hardcode ke source/APK/repo dan diekspor lengkap dalam blok JSON terpisah. Preferensi selalu opsional/nullable dan dapat dikosongkan dari UI.

## Detail Motor (Terkonfirmasi vs Belum Dikonfirmasi)

- **Yamaha Vixion 3C1:** data registrasi, odometer, komponen terpasang, pilihan oli, dan catatan pemilik hanya berasal dari input lokal atau backup pribadi; jangan menyalinnya ke source, fixture, atau dokumentasi. Odometer yang dimasukkan pengguna tidak boleh ditafsirkan sebagai jarak tempuh total mesin bila riwayat perangkatnya tidak diketahui.
  - Spesifikasi OEM terkonfirmasi dari buku petunjuk pemilik `3C1-F8199-B3`: ban depan `2,75-17 41P` (`IRC/NF72` atau `DUNLOP/D102FA`), ban belakang `90/90-17M/C 49P` (`IRC/NR72` atau `DUNLOP/D102A`), kapasitas oli `0,95 L` / `1,00 L` (ganti filter), jadwal berkala KSG `1k / 4k / 7k / 10k / 13k km` (`3.000 km` rutin & tahunan) — detail spesifikasi ada di [M8_SEED_CATALOG_AND_MANUAL.md](docs/M8_SEED_CATALOG_AND_MANUAL.md).
- **Honda Genio:** Tahun dan varian spesifiknya **belum dikonfirmasi**. Interval Roller Weight tidak ditemukan pada manual; jangan membuat jadwal custom sebagai data referensi. Baseline dan riwayat yang tidak diketahui tetap kosong/tidak dikarang.
  - Manual halaman 105 mencantumkan Federal FT 293: depan `100/90-12 59J`, belakang `110/90-12 64J`.
- Jangan menyebut jadwal generik sebagai rekomendasi resmi produsen.
- Setiap rekomendasi harus menyimpan sumber: `Manufacturer`, `Generic`, atau `Custom` beserta referensi bila ada.
- Profil baru tidak menerima data personal atau preferensi bawaan dari katalog. Oli pilihan, target oli personal, dan override aturan bersifat opsional; pengguna dapat mengosongkannya tanpa menghapus baseline atau riwayat.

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
- Baseline awal dapat bernilai `0 km` dan harus diperlakukan sebagai baseline aturan, bukan sebagai klaim total jarak tempuh mesin.
- Penggantian komponen hanya mereset jadwal komponen/penggantian yang sesuai.
- Inspeksi tidak boleh mereset jadwal penggantian.
- Inspeksi `Replace Required` tidak otomatis membuat penggantian; catatan penggantian harus dibuat terpisah.
- Pembacaan odometer menurun harus ditolak oleh default, tetapi koreksi sah harus tercatat sebagai audit history.
- Android dapat menunda pekerjaan WorkManager. Notifikasi tidak boleh dijanjikan tepat pada satu menit tertentu.
- Kartu status untuk motor generik mengagregasi semua aturan aktif dengan status terburuk sebagai hasil; "Belum ada data" hanya berlaku bila semua baseline aturan aktif kosong.
- Status Engine Oil memakai empat tingkat berdasarkan waktu/jarak dan sumbernya: `Good`, `Need Change`, `Need Attention`, lalu `Overdue`. Target oli personal bersifat opsional; bila kosong, jangan membuat nilai personal default. Interval pabrikan tetap berasal dari spesifikasi model. Batas oli harus berasal dari informasi merek terverifikasi atau nilai generik yang jelas sumbernya; `oilMaxKm` placeholder bukan rekomendasi merek.
- Komponen selain oli mendukung tangga status opsional `Good` → `Due Soon` → `Need Attention` → `Overdue`, berdasarkan target pribadi, interval aturan, dan batas maksimum. Sumbu jarak dan waktu dievaluasi terpisah; status terpenting berlaku. Nilai tier kosong secara default agar komponen tanpa personalisasi mempertahankan perilaku lama; baseline tidak diketahui tetap `Unknown Baseline`. Logika status oli tidak berubah.
- Aksi `Pilih ban` pada kartu Tires mengoreksi produk ban terpasang, bukan mencatat penggantian: merek/model diperbarui, ukuran katalog hanya mengisi ukuran yang kosong, dan DOT, odometer pemasangan, baseline, serta riwayat tetap utuh. Hanya aksi `Catat ganti ban` yang mereset baseline.
- Final Drive Oil terpilih dikelola per motor dan hanya menawarkan produk kategori yang cocok dengan model. Kartu Oil Filter tidak memiliki aksi pemilihan; aset visual pemilik bersifat opsional dan ikon netral menjadi fallback.
- Expenses terikat ke motor; jika ada beberapa motor, pengguna memilih motor sebelum membuka daftar biayanya.
- Status ban memakai aturan per motor dan data ban terpasang; batas umur dihitung dari DOT bila tersedia. Nilai klasifikasi/interval generik bukan jadwal pabrikan dan tidak boleh menimpa nilai aturan atau preferensi pemilik.
- Katalog dapat menyimpan produk ban dan fitment model sebagai referensi, tetapi tidak menyimpan produk, DOT, rating, atau status pemasangan milik motor tertentu. Rating hanya dijelaskan bila produk, ukuran, posisi, dan sumber katalog cocok.
- Penjelasan rating beban/kecepatan hanya ditampilkan jika produk, ukuran tercatat, dan posisi ban cocok persis dengan tabel fitment katalog. Sumber rating harus ditampilkan; jangan mengambil rating dari spesifikasi model atau mengubah data ban pemilik. Jika tidak cocok atau datanya tidak lengkap, jangan tampilkan penjelasan rating.
- Spesifikasi tekanan ban ditampilkan dalam kPa dan psi; psi dibulatkan ke bilangan terdekat.
- Katalog bawaan APK (`PRODUCT_CATALOG`) menyediakan teks spesifikasi generik—viskositas, API/JASO, dan ukuran ban—dengan ikon vektor generik non-bermerek. APK tidak menyertakan foto kemasan, logo, atau gambar MotoGP bermerek.
- Pengguna boleh menambah/mengedit produk oli dan ban custom, mengganti foto motor, dan menempelkan foto sendiri pada produk katalog bawaan maupun custom. Foto disimpan lokal sebagai WebP terkompresi di internal storage aplikasi; foto serta produk custom adalah data personal dan masuk Backup Bundle `.zip` v8, bukan katalog read-only APK.
- Komponen opsional/sekunder, termasuk `Spark Plug Inspection`, tidak aktif otomatis saat motor dibuat. Komponen tersebut tersedia sebagai Template Aplikasi yang dapat dipilih melalui menu "Tambah Komponen / Aturan"; template awal adalah `150cc Sport` berbasis Vixion, `110cc Matic` berbasis Genio, dan `Custom`, dengan hanya komponen inti yang aktif.
- Urutan komponen konsisten antar motor; `Tires` dan `Tire Pressure` selalu di posisi paling bawah. Pengguna dapat mengatur urutan per motor melalui `rule_preferences.sortOrder` pada Room v9. Backup JSON tetap v7 dan field `sortOrder` bersifat nullable/opsional agar backup lama tetap kompatibel.
- Backup Bundle `.zip` v8 direncanakan untuk M35. Bundle berisi `backup.json` dan folder `images/`, menyimpan referensi media serta katalog custom, dan dapat memulihkan backup JSON v1–v7 tanpa kehilangan data atau auto-merge. Tool pengemas lokal akan menggabungkan JSON v7 dengan folder foto lokal agar restore dapat dilakukan sekali di HP.

Untuk melanjutkan pekerjaan, ikuti [docs/WORKFLOW.md](docs/WORKFLOW.md) dan blueprint berikutnya di [docs/BACKLOG.md](docs/BACKLOG.md).
