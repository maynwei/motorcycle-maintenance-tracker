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
| M19-01 | Status ban berbasis interval aturan dan DOT; batas km per kompon; kartu katalog ban/oli yang sesuai; tekanan kPa dan psi. | P1 | L | M19 | Done | `15b4f7c`, `b836123`, `64c9008`, `a6d4e70`, `ddf8b82`, `d24f631`, merge `e29179e` |
| M20-01 | Edukasi perawatan motor. | P2 | M | M20 | Done | `a85a6ed`, `2397396`, merge `9044881` |
| M21-01 | Ban bawaan Genio terkonfirmasi dan kompon Pirelli Medium. | P1 | M | M21 | Done | `493953c`, `32493c1`, `9b32dc2`, `c5e3452`, `0321b28`, merge `d3c7a7f` |
| M22-01 | Polish informasi ban: kecocokan ukuran dengan produk terpasang dan rating bersumber. | P1 | M | M22 | In progress | Branch `milestone/22-tire-polish` |
| M23-01 | Dokumen SIM dengan pengingat 30 hari; tidak menyimpan nomor SIM atau foto. | P3 | L | M23 | Planned | — |
| M24-01 | Oli gardan terpilih per motor dan bobot peringatan bertingkat untuk komponen lain (perubahan skema). | P2 | L | M24 | Planned | — |
| L-01 | Pemilik mengisi masa berlaku plat Vixion (08.30). | P2 | S | — | Planned | — |
| L-02 | Odometer pemasangan ban Genio | P2 | S | — | Dropped | Ban bawaan pabrik Genio terpasang sejak 0 km; baseline 0 km benar. |
| L-03 | PDF manual dan aset sumber di `docs/` belum terlacak Git; pemilik memutuskan menyimpan di luar repo atau meng-commit-nya. | P2 | S | — | Planned | — |
| U-01 | Konsistensi teks katalog ban vs informasi ban. | P2 | S | Setelah M24 | Planned | — |
| U-02 | Rating ban diambil dari ban terpasang. | P1 | M | Setelah M24 | Planned | — |
| U-03 | Isi katalog ban konsisten antar ban. | P2 | M | Setelah M24 | Planned | — |
| U-04 | Isi informasi ban konsisten. | P2 | M | Setelah M24 | Planned | — |
| U-05 | Kartu Tires menampilkan gambar ban terpasang dan bisa memilih ban. | P2 | L | Setelah M24 | Planned | — |
| U-06 | Kartu Final Drive Oil bergambar dan bisa memilih oli (butuh skema). | P2 | L | Setelah M24 | Planned | — |
| U-07 | Oil Filter bergambar, bawaan pabrik, dan tidak bisa dipilih. | P2 | M | Setelah M24 | Planned | — |
| U-08 | Ganti nama Education dan perkaya artikel. | P2 | M | Setelah M24 | Planned | — |
| U-09 | Atur penempatan Learn about di katalog oli. | P2 | S | Setelah M24 | Planned | — |
| U-10 | Katalog oli berdiri sendiri, dikelompokkan menurut viskositas/jenis (10W-40, 20W-40, 10W-30, oli gardan), dengan fitur compare. | P2 | L | Setelah M24 | Planned | — |
| U-11 | Katalog ban menyerupai katalog oli; informasi ban menjadi bagian spesifikasi motor dengan tautan belajar. | P2 | L | Setelah M24 | Planned | — |
| U-12 | Expenses ditampilkan per motor (sekarang hanya motor pertama). | P2 | M | Setelah M24 | Planned | — |
| U-13 | Tambahkan gambar untuk aplikasi. | P3 | M | Setelah M24 | Planned | — |
| U-14 | Pelaksanaan setelah M22–M24. | P2 | S | Setelah M24 | Planned | — |

## Perlu diputuskan

- Buku Servis dan Garansi 2014 adalah edisi umum AHM; jangan dianggap spesifik untuk Genio 2022.

## Blueprint M22 — Polish Informasi Ban

- Branch: `milestone/22-tire-polish`.
- Tidak mengubah skema Room atau format backup.
- Tabel kecocokan produk/ukuran di seed: Pirelli Diablo Rosso Sport = depan `90/80-17 46S` (dikonfirmasi pemilik) dan belakang `130/70-17 62S` (listing produk; cek sidewall); Federal FT 293 = depan `100/90-12 59J` dan belakang `110/90-12 64J` (manual Genio hlm. 105). Jangan menambahkan ukuran atau kode lain.
- Informasi rating hanya ditampilkan bila produk dan ukuran yang tercatat untuk posisi ban cocok persis dengan tabel. Jangan memakai ukuran spesifikasi model sebagai sumber rating atau mengubah data ban pemilik. Jika tidak cocok, jangan tampilkan rating.
- Katalog menampilkan rating kecepatan J Federal dari tabel, menyatukan label kompon Hard dengan klasifikasi pemilik, mempertahankan konfirmasi rating depan Pirelli, dan memakai urutan/label baris yang sama untuk kedua produk.
- Berkas: `TireCatalog.kt`, matcher baru `TireFitmentRatingMatcher.kt`, `TireInformationScreen.kt`, resource EN/ID, `TireCatalogTest.kt`, tes matcher baru `TireFitmentRatingMatcherTest.kt`, dan `TireProfileAndDashboardUiTest.kt`.
- Tes wajib: kecocokan Vixion/Pirelli dan Genio/Federal per posisi, ukuran/produk yang tidak cocok tidak menampilkan rating, tampilan rating serta sumber, baris katalog yang konsisten, dan `testDebugUnitTest`, `assembleDebug`, `connectedDebugAndroidTest`.
- Kriteria selesai: data rating hanya berasal dari fitment katalog yang disepakati, sumber ditampilkan akurat, teks duplikat/unknown di katalog dihapus, tidak ada perubahan skema/backup, dan semua gerbang lulus sebelum merge/tag.
