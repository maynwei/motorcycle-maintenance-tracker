# Backlog

Keputusan produk tetap mengacu pada [HANDOVER.md](../HANDOVER.md). Aturan pengelolaan backlog dan milestone ada di [WORKFLOW.md](WORKFLOW.md). Rencana lama yang telah selesai disimpan di [archive/BACKLOG_ARCHIVE.md](archive/BACKLOG_ARCHIVE.md).

## Daftar Pekerjaan

| ID | Item | Prioritas | Usaha | Milestone | Status | Hash |
|---|---|---:|:---:|---|---|---|
| 8 | Inspeksi mereset jadwal inspeksi komponennya sendiri, tanpa mereset jadwal penggantian. | P1 | M | M11-A | Done | `59f6bd2` |
| 7 | Dialog Log tidak mengizinkan pengubahan nama komponen pada aturan yang sudah terhubung. | P2 | S | M11-B | Done | `6883c26` |
| 1 | Kartu Components seimbang dan nama komponen panjang ditangani. | P2 | S | M11-C | Done | `6b49a0a` |
| M11-D | Tombol More/Less dan rincian komponen tanpa informasi jarak ganda. | P2 | S | M11-D | Done | `6cef82f` |
| M11-E | Aset aplikasi diperkecil/dioptimalkan dan rujukan dokumentasi diperbarui. | P1 | S | M11-E | Done | `5015fc2` |
| 5 | Peringatan STNK 30 hari, tombol pembaruan, dan notifikasi. | P2 | M | M11-F | Done | `b9a72ad`, `18bc3ac` |
| 10 | Status oli empat tingkat memakai target personal, interval pabrikan, dan batas oli yang bersumber. | P1 | M | M11-G | Done | `8c33d24` |
| 11 | Rekomendasi oli menampilkan interval serta sumber yang benar; batas seed tanpa sumber bukan rekomendasi merek. | P1 | M | M11-G | Done | `8c33d24` |
| 3, 4, 6 | Fondasi multi-model, spesifikasi/template per model, katalog oli terpisah, dan penghapusan asumsi Vixion global. | P1 | L | M12 | Done | `a740276`, `4dc5f56`, `5e49809` |
| M12-PLATE | Masa berlaku plat terpisah dari STNK, input MM.YY, peringatan, aksi pembaruan, dan notifikasi. | P2 | M | M12 | Done | `c9ab60c`, `aeea587`, `1b88c4f` |
| 2 | Aturan Tires dan Tire Pressure terpisah; katalog, logging, DOT, dan status per posisi. | P2 | L | M13 | Done | `4ceb446`, `6c1a9e2`, `fadf533`, `5862d4d` |
| M14-01 | Koreksi dashboard/ban, validasi DOT, katalog ban Profil, dan tekanan sesuai sumber. | P1 | M | M14 | Done | `650aa7a`, `d51be06`, `8c2b294` |
| 9 | Spesifikasi bawaan komponen ditampilkan hanya bila ada angka dan sumber yang terverifikasi. | P2 | M | M14 | Done | `d84056f` |
| M15-01 | Onboarding dan seed Honda Genio, aturan dengan baseline kosong, serta pemetaan foto model. | P2 | L | M15 | Done | `3e68629`, `7f927bd` |
| M16-01 | Restore menanam Genio bila belum ada; katalog gambar, target oli Genio 2.000 km, teks Tire Pressure, dan chip komponen sekunder per model dengan fallback motor legacy tanpa modelId. | P1 | L | M16 | Done | `5cb7bf6`, `1cb4d12`, `66fc350`, `5f7c7f7`, `6b92836`, `ccaeded`, `e16844a` |
| M17-01 | Polish katalog dan status: label Good menggantikan OK; Unknown Baseline seragam; peringatan wet clutch hanya untuk model berkopling basah; catatan kecocokan netral untuk pilihan pemilik; ban Genio 20.000 km (Custom); Roller Genio 25.000 km / 730 hari (Custom); katalog oli per model/jenis (10W-40, 10W-30 matic, oli gardan); katalog ban per ukuran velg (17 inci, 12 inci). | P1 | L | M17 | Done | `f017581`, `7cedacb`, `74eb252`, `41cf941`, `ef69dcf`, `da7a192`, `4bfa30c` |
| M18-01 | Restore dengan mode Data saya/Lengkap, pisahkan layar katalog oli/informasi ban/profil motor, dan lekatkan ukuran ban ke motor. | P1 | L | M18 | In progress | Branch `milestone/18-restore-and-screens` |
| M19-01 | Dokumen SIM dengan pengingat 30 hari; tidak menyimpan nomor SIM atau foto. | P3 | L | M19 | Planned | — |
| M20-01 | Oli gardan terpilih per motor dan bobot peringatan bertingkat untuk komponen lain (perubahan skema). | P2 | L | M20 | Planned | — |
| L-01 | Pemilik mengisi masa berlaku plat Vixion (08.30). | P2 | S | — | Planned | — |
| L-02 | Pemilik mengisi odometer pemasangan ban Genio. | P2 | S | — | Planned | — |
| L-03 | PDF manual dan aset sumber di `docs/` belum terlacak Git; pemilik memutuskan menyimpan di luar repo atau meng-commit-nya. | P2 | S | — | Planned | — |

## Blueprint M18 — Restore dan Layar Katalog/Profil

**Branch aktif:** `milestone/18-restore-and-screens`.

### Aturan implementasi

- Tidak mengubah Room schema atau format Backup JSON; versi tetap v4 dan backup v1-v3 tetap dapat dibaca.
- Sesudah setiap restore, jalankan pembaruan default aturan Genio yang sama dengan startup melalui `onAfterRestore` bersama `seedGenioAfterRestore`. Migrasi hanya berlaku bila semua nilai masih cocok dengan default lama; jangan mengganti pilihan pemilik.
- Dialog restore menyediakan mode `Data saya` (default) dan `Lengkap`. `Lengkap` mempertahankan perilaku restore sekarang. `Data saya` mencocokkan rule dengan template berdasarkan `(modelId motor, componentName, activityType)`; jika cocok, pertahankan ID dan baseline dari backup, tetapi pakai `intervalType`, `intervalKm`, `intervalDays`, `source`, `sourceReference`, dan `isActive` dari template terbaru. Rule tanpa template tetap persis dari backup. Semua ID rule tetap, agar `ruleId` riwayat servis valid.
- Kedua mode mengambil data kendaraan, odometer, riwayat, ban/DOT, oli terpilih, target personal, plat/STNK, dan biaya dari berkas backup. Ringkasan sukses menyebut mode yang dipilih.
- Pisahkan menu More menjadi rute/layar Oil catalog, Tire information, dan Motorcycle profile. Layar Motorcycle profile berisi kartu motor dan aksinya; tombol `Oil catalog` pada kartu motor membuka katalog oli. Pertahankan tag tes yang sudah ada dan judul menu.
- `TireCatalogProduct` tidak memiliki ukuran ban depan/belakang. Katalog menampilkan merek, model, kategori velg R17/R12, deskripsi, dan sumber; kelompokkan per kategori velg. Ukuran ban tampil pada Tire information dan profil motor, dari `motorcycle_tires`, atau fallback spesifikasi model sumber yang sudah tersedia: Vixion 90/80-17 depan, 130/70-17 belakang; Genio 100/90-12 59J depan, 110/90-12 64J belakang. Jangan menambah ukuran yang tidak bersumber.

### Berkas dan tes wajib

- Berkas final dicatat sebelum implementasi; cakupan utama: backup repository/restore models, layar dan navigasi Backup & Export, More/Profile/katalog, `TireCatalog`, serta string EN/ID dan tes yang terkait.
- Unit/integrasi: merge template `Data saya`, baseline dan ID rule, rule custom, mode `Lengkap`, kompatibilitas backup v1-v3, callback migrasi default pasca-restore, dan preservasi data DOT (35/2025 depan, 52/2024 belakang).
- UI: pilihan mode restore sebelum konfirmasi, ringkasan menyebut mode, rute layar terpisah/judul, tombol Oil catalog, dan ukuran/kategori ban yang bersumber.

### Kriteria selesai

- Semua aturan restore di atas lulus tanpa mengubah skema Room atau format backup.
- Oil catalog, Tire information, dan Motorcycle profile terpisah dan bisa dinavigasi dari More; tag tes yang telah ada tetap dipertahankan.
- Ukuran ban bersumber dari data ban motor atau spesifikasi model, tidak lagi melekat pada produk katalog.
- `testDebugUnitTest`, `assembleDebug`, dan satu `connectedDebugAndroidTest` penuh lulus pada emulator yang disetujui.
