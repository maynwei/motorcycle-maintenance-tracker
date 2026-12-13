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
| M22-01 | Polish informasi ban: kecocokan ukuran dengan produk terpasang dan rating bersumber. | P1 | M | M22 | Done | `f2a8b24`, `889807b`, `f670faa`, `7c103f1`, `9583f1a`, merge `38415f4` |
| M22.1-01 | Pertahankan rating ban yang cocok setelah restore backup dengan ukuran tercatat tanpa kode rating. | P1 | S | M22.1 | Done | `f4e059e`, `c929ed8`, merge `bfa1d9e` |
| M24-01 | Oli gardan terpilih per motor + Dokumen SIM. | P1 | L | M24 | Done | `05fd334`, `c8c13be`, `0ce2c71`, `f93b9fe`, `9e1fa3e`, `6ae3355`, `4064a2b` |
| M25-01 | Rancangan dan implementasi peringatan bertingkat komponen lain. | P2 | L | M25 | Done | `20f7acc`, `b5bbdc8`, `ec444e2`, `57b6866`, `55d6d58`, `25bbeec`, `933fe99`, `90aad38`, `12739a6`, `efbc8cd`, `0fb7475`, `adedf4d` |
| M25.1-01 | Restore dokumen SIM dari backup v5 serta pertahankan data perangkat untuk backup v4 tanpa SIM. | P1 | S | M25.1 | Done | `0d85f1a` |
| L-01 | Pemilik mengisi masa berlaku plat Vixion (08.30). | P2 | S | — | Planned | — |
| L-02 | Odometer pemasangan ban Genio | P2 | S | — | Dropped | Ban bawaan pabrik Genio terpasang sejak 0 km; baseline 0 km benar. |
| L-03 | PDF manual dan aset sumber di `docs/` belum terlacak Git; pemilik memutuskan menyimpan di luar repo atau meng-commit-nya. | P2 | S | — | Planned | — |
| U-01 | Konsistensi teks katalog ban vs informasi ban. | P2 | S | M28 | Done | `16c0296`, `8c185b9` |
| U-02 | Rating ban diambil dari ban terpasang. | P1 | M | Setelah M24 | Planned | — |
| U-03 | Isi katalog ban konsisten antar ban. | P2 | M | M28 | Done | `16c0296` |
| U-04 | Isi informasi ban konsisten. | P2 | M | M28 | Done | `8c185b9` |
| U-05 | Kartu Tires menampilkan gambar ban terpasang dan bisa memilih ban. | P2 | L | M26 | Done | `3a51eef`, `cfb78b1`, `3558d5a` |
| U-06 | Kartu Final Drive Oil bergambar dan bisa memilih oli per motor. | P2 | L | M26 | Done | `3a51eef`, `cfb78b1` |
| U-07 | Oil Filter bergambar, bawaan pabrik, dan tidak bisa dipilih. | P2 | M | M26 | Done | `3a51eef`, `cfb78b1`, `3558d5a`, `c8e3bcc` |
| U-08 | Ganti nama Education menjadi Panduan dan perkaya artikel. | P2 | M | M29 | In progress | — |
| U-09 | Atur penempatan Learn about di katalog oli. | P2 | S | M27 | Done | `1e22529`, `86bf9dd` |
| U-10 | Katalog oli berdiri sendiri, dikelompokkan menurut viskositas/jenis dengan fitur compare. | P2 | L | M27 | Done | `8fcf271`, `b308a0e`, `1e22529` |
| U-11 | Katalog ban menyerupai katalog oli; informasi ban menjadi bagian spesifikasi motor dengan tautan belajar. | P2 | L | M28 | Done | `16c0296`, `8c185b9` |
| U-12 | Expenses ditampilkan per motor (sekarang hanya motor pertama). | P2 | M | M26 | Done | `b912968`, `cfb78b1` |
| U-13 | Tambahkan gambar untuk aplikasi. | P3 | M | M30 | Planned | — |
| U-14 | Pelaksanaan setelah M22–M24. | P2 | S | Setelah M24 | Planned | — |
| L-04 | Pemilik menyediakan gambar chibi filter oli: `res/drawable-nodpi/component_oil_filter.webp`, 512 px. | P2 | S | — | Done | `c8e3bcc` |
| L-05 | Tambahkan catatan netral bila SAE oli terpilih berbeda dari SAE di manual Vixion (manual 20W-40 atau 20W-50; oli terpilih 10W-40). | P2 | S | — | Planned | — |

## Perlu diputuskan

- Buku Servis dan Garansi 2014 adalah edisi umum AHM; jangan dianggap spesifik untuk Genio 2022.
- BPP Genio, Jadwal Perawatan Berkala hlm. 49–50: ya, jadwal memakai sumbu Bulan (2, 4, 8, hingga 48) selain km. Oli Mesin memiliki tanda ganti pada grid km/bulan; komponen terjadwal lain memakai grid yang sama. Hlm. 50 juga mencantumkan penggantian minyak rem setiap 2 tahun.
- Kartu "Maintenance Status" di layar detail menggabungkan hanya Engine Oil dan satu komponen sekunder model (Vixion: Oil Filter Element; Genio: Final Drive Oil). Status keseluruhan menjadi Overdue jika salah satu dari keduanya Overdue; menjadi Due Soon jika oli Need Attention/Need Change atau komponen sekunder Due Soon; Good hanya bila oli Good dan komponen sekunder OK; selain itu Unknown Baseline. Status komponen lain, seperti Spark Plug atau Air Filter, tidak mengubah status keseluruhan; karena itu Vixion dapat tetap Good saat komponen lain Overdue. M29 menambahkan ringkasan tertaut untuk komponen lain yang Overdue atau Need Attention. Keputusan apakah status keseluruhan kelak harus mengagregasi semua komponen aktif tetap terbuka. Di daftar garasi tidak ada status keseluruhan tunggal: badge Engine Oil dan komponen sekunder ditampilkan terpisah; hitungan status semua aturan memang dihitung ViewModel tetapi tidak dirender oleh layar garasi.

## Blueprint Berikutnya — M29: Panduan

- Status: In progress pada branch `milestone/29-panduan`; U-08.
- Tanpa perubahan skema Room atau format backup; pertahankan rute `education` dan ID artikel yang sudah ada.
- Tahap 1 — penamaan UI: `app/src/main/java/com/motorcycletracker/ui/education/EducationScreen.kt`, `app/src/main/res/values/strings.xml`, `app/src/main/res/values-in/strings.xml`, dan `app/src/androidTest/java/com/motorcycletracker/EducationUiTest.kt`.
- Tahap 2 — model artikel terstruktur dari fakta teks lama: `app/src/main/java/com/motorcycletracker/ui/education/EducationArticleCatalog.kt`, dua berkas string di atas, dan tes unit `app/src/test/java/com/motorcycletracker/EducationArticleCatalogTest.kt`.
- Tahap 3 — daftar topik, bagian lipat, ringkasan, contoh, dan tautan terkait: `EducationScreen.kt`, `EducationArticleCatalog.kt`, dua berkas string, `app/src/main/java/com/motorcycletracker/ui/navigation/AppNavGraph.kt`, serta `EducationUiTest.kt`.
- Tahap 4 — tautan Pelajari dari katalog oli, katalog ban, spesifikasi ban profil, dan dialog Log: `AppNavGraph.kt`, `app/src/main/java/com/motorcycletracker/ui/garage/MotorcycleDetailScreen.kt`, `app/src/main/java/com/motorcycletracker/ui/garage/MotorcycleDetailDialogs.kt`, dan tes UI terkait.
- Tahap 5 — hitung komponen selain Engine Oil dan komponen sekunder model yang Overdue atau Need Attention, tampilkan satu baris yang membuka Components, tanpa mengubah status keseluruhan: `MotorcycleDetailScreen.kt`, `app/src/main/java/com/motorcycletracker/domain/schedule/OtherComponentStatusSummary.kt`, `app/src/main/res/values/strings.xml`, `app/src/main/res/values-in/strings.xml`, tes unit `app/src/test/java/com/motorcycletracker/OtherComponentStatusSummaryTest.kt`, serta `app/src/androidTest/java/com/motorcycletracker/TireProfileAndDashboardUiTest.kt`. Catat kembali temuan batas cakupan status di bagian “Perlu diputuskan”; jangan mengubah definisi status.
- Verifikasi: `testDebugUnitTest`, `assembleDebug`, dan `connectedDebugAndroidTest` pada `emulator-5554` (Pixel8_API36). Tutup U-08 dengan hash, catat hasil di `PROGRESS.md`, merge `--no-ff` ke `main` dengan pesan `merge: M29 verified`, dan buat tag lokal `milestone-29-verified`; jangan push.
