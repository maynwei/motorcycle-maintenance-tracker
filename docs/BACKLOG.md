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
| M18-01 | Restore dengan mode Data saya/Lengkap, pisahkan layar katalog oli/informasi ban/profil motor, dan lekatkan ukuran ban ke motor. | P1 | L | M18 | Done | `a2dc2ef`, `1d6fa81`, `7cc8607`, `7ec25e9` |
| M19-01 | Status ban berbasis interval aturan dan DOT; batas km per kompon; kartu katalog ban/oli yang sesuai; tekanan kPa dan psi. | P1 | L | M19 | In progress | Branch `milestone/19-tire-and-catalog` |
| M20-01 | Edukasi perawatan motor. | P2 | M | M20 | Planned | — |
| M21-01 | Dokumen SIM dengan pengingat 30 hari; tidak menyimpan nomor SIM atau foto. | P3 | L | M21 | Planned | — |
| M22-01 | Oli gardan terpilih per motor dan bobot peringatan bertingkat untuk komponen lain (perubahan skema). | P2 | L | M22 | Planned | — |
| L-01 | Pemilik mengisi masa berlaku plat Vixion (08.30). | P2 | S | — | Planned | — |
| L-02 | Pemilik mengisi odometer pemasangan ban Genio. | P2 | S | — | Planned | — |
| L-03 | PDF manual dan aset sumber di `docs/` belum terlacak Git; pemilik memutuskan menyimpan di luar repo atau meng-commit-nya. | P2 | S | — | Planned | — |

## Blueprint M19 — Tire Status and Catalog

**Branch aktif:** `milestone/19-tire-and-catalog`.

### Aturan dan berkas

- Tanpa perubahan skema Room atau format backup.
- Sumber status ban hanya `Tires.intervalKm` dan `Tires.intervalDays`; konstanta evaluator menjadi fallback. Kartu Tires, ringkasan/status dashboard, banner, dan notifikasi memakai `TireScheduleEvaluator`. Batas tanggal berasal dari DOT tertua + interval hari, bukan baseline aturan.
- Batas kompon: SOFT 10.000 km, MEDIUM 15.000 km, HARD 20.000 km. Status sumber `Custom`; klasifikasi ditandai sebagai keputusan pemilik, bukan data produsen. Interval gabungan posisi depan/belakang adalah batas terendah. Template dan pencatatan penggantian memakai kompon produk terpasang; migrasi hanya mengubah aturan yang masih sama persis dengan bawaan lama.
- Katalog ban menampilkan kompon, rating kecepatan yang bersumber, deskripsi ringkas, dan sumber; tidak menampilkan ukuran. Pirelli Diablo Rosso Sport = SOFT; Federal FT 293 = HARD. Ukuran Vixion: depan `90/80-17 46S`, belakang `130/70-17 62S`; pemilik mengonfirmasi rating depan. Deskripsi Pirelli diringkas, Federal menyatakan data produsen belum tersedia dan tercantum di manual Genio hlm. 105.
- More membuka katalog oli umum tanpa nama model dan dikelompokkan menurut jenis/SAE. Tombol Oil catalog dari kartu motor menampilkan hanya produk yang cocok untuk model tersebut.
- Semua spesifikasi tekanan ban menampilkan kPa dan psi yang dibulatkan ke psi terdekat; dialog pencatatan menampilkan spesifikasi model dalam kedua satuan.
- Berkas implementasi: `app/src/main/java/com/motorcycletracker/domain/tire/TireScheduleEvaluator.kt`, `app/src/main/java/com/motorcycletracker/domain/tire/TirePressureUnits.kt` (baru), `app/src/main/java/com/motorcycletracker/domain/notification/MaintenanceNotificationEvaluator.kt`, `app/src/main/java/com/motorcycletracker/data/seed/TireCatalog.kt`, `app/src/main/java/com/motorcycletracker/data/seed/TireCompoundScheduleDefaults.kt` (baru), `app/src/main/java/com/motorcycletracker/data/seed/M8SeedCatalog.kt`, `app/src/main/java/com/motorcycletracker/data/seed/M8DataInitializer.kt`, `app/src/main/java/com/motorcycletracker/data/repository/TireRepository.kt`, `app/src/main/java/com/motorcycletracker/di/AppContainer.kt`, `app/src/main/java/com/motorcycletracker/ui/garage/GarageDashboardViewModel.kt`, `app/src/main/java/com/motorcycletracker/ui/garage/MotorcycleDetailViewModel.kt`, `app/src/main/java/com/motorcycletracker/ui/garage/MotorcycleDetailScreen.kt`, `app/src/main/java/com/motorcycletracker/ui/garage/MotorcycleDetailDialogs.kt`, `app/src/main/java/com/motorcycletracker/ui/profile/ProfileCatalogGrouping.kt`, `app/src/main/java/com/motorcycletracker/ui/profile/OilCatalogScreen.kt`, `app/src/main/java/com/motorcycletracker/ui/profile/ProfileScreen.kt`, `app/src/main/java/com/motorcycletracker/ui/profile/TireInformationScreen.kt`, `app/src/main/java/com/motorcycletracker/ui/navigation/AppNavGraph.kt`, `app/src/main/res/values/strings.xml`, dan `app/src/main/res/values-in/strings.xml`.

### Tes wajib dan kriteria selesai

- Unit: Genio berstatus Due Soon dengan tanggal batas dari DOT sekitar April 2027; Vixion Good; aturan 20.000 km tidak overdue pada 15.547 km; kompon, interval campuran posisi, dan migrasi idempoten tanpa menimpa nilai pemilik.
- Unit/UI: kartu katalog menampilkan klasifikasi/rating/deskripsi/sumber; pengelompokan katalog oli umum dan model-specific; tombol kartu motor membuka katalog cocok; seluruh tekanan spesifikasi/dialog menampilkan kPa dan psi.
- Jalankan `testDebugUnitTest`, `assembleDebug`, dan satu `connectedDebugAndroidTest` penuh hanya di emulator `emulator-5554` (Pixel8_API36). Jangan memakai Galaxy S23.
- Selesai bila tes lulus, PROGRESS/HANDOVER diperbarui sesuai workflow, M19 berstatus Done, blueprint selesai dihapus, lalu merge `--no-ff` ke `main` dan tag lokal `milestone-19-verified`; jangan push.
