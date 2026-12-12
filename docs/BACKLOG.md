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
| M21-01 | Ban bawaan Genio terkonfirmasi dan kompon Pirelli Medium. | P1 | M | M21 | In progress | Branch `milestone/21-tire-fitment` |
| M22-01 | Dokumen SIM dengan pengingat 30 hari; tidak menyimpan nomor SIM atau foto. | P3 | L | M22 | Planned | — |
| M23-01 | Oli gardan terpilih per motor dan bobot peringatan bertingkat untuk komponen lain (perubahan skema). | P2 | L | M23 | Planned | — |
| L-01 | Pemilik mengisi masa berlaku plat Vixion (08.30). | P2 | S | — | Planned | — |
| L-02 | Pemilik mengisi odometer pemasangan ban Genio. | P2 | S | — | Planned | — |
| L-03 | PDF manual dan aset sumber di `docs/` belum terlacak Git; pemilik memutuskan menyimpan di luar repo atau meng-commit-nya. | P2 | S | — | Planned | — |

## Blueprint M21 — Tire Fitment

- Branch: `milestone/21-tire-fitment`.
- Tidak mengubah skema Room atau format backup.
- Genio: Federal FT 293 adalah bawaan pabrik, dikonfirmasi pemilik dan tercantum di manual halaman 105. Tambah confidence `OEM_CONFIRMED`; pertahankan `SUSPECTED_UNCONFIRMED` untuk produk lain. Tampilkan catatan netral dalam EN/ID dan perbarui template `Tires`; migrasi template tersimpan hanya bila spesifikasinya sama persis dengan teks lama.
- Vixion: ubah klasifikasi Pirelli Diablo Rosso Sport menjadi `MEDIUM` (klasifikasi pemilik), interval bawaan 15.000 km `Custom`. Pembaruan jadwal tersimpan harus idempoten dan hanya mengubah interval/sourceReference yang cocok persis dengan default SOFT 10.000 km lama.
- Tire information: jelaskan indeks beban dan kecepatan untuk kode yang dikenal; kode tak dikenal tidak menampilkan penjelasan.
- Tes wajib: confidence dan data katalog; migrasi jadwal default serta perlindungan nilai pemilik/idempotensi; status Vixion tetap Good; DAO update spesifikasi hanya untuk teks lama tepat; parser kode rating; UI sesuai string baru.
- Berkas: `TireCatalog.kt`, `M8SeedCatalog.kt`, `M8DataInitializer.kt`, `MotorcycleModelDao.kt`, `TireInformationScreen.kt`, `MotorcycleDetailDialogs.kt`, `AddEditMotorcycleScreen.kt`, `TireRatingParser.kt` (baru), resource EN/ID, `GENIO_DATA.md`, `HANDOVER.md`, dan tes katalog, initializer/DAO, jadwal, parser, serta UI terkait.
- Kriteria selesai: tidak ada klaim kompon produsen yang tidak bersumber; frasa fitment sesuai keputusan pemilik/manual; perubahan default tersimpan hanya terjadi dari nilai lama yang persis; kode rating tak dikenal diabaikan; gerbang unit/build/instrumentation lulus sebelum merge/tag.
