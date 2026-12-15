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
| M16-01 | Restore dan seed referensi Genio, katalog gambar, teks Tire Pressure, dan chip komponen sekunder per model dengan fallback motor legacy tanpa modelId. | P1 | L | M16 | Done | `5cb7bf6`, `1cb4d12`, `66fc350`, `5f7c7f7`, `6b92836`, `ccaeded`, `e16844a` |
| M17-01 | Polish katalog/status: label Good dan Unknown Baseline, peringatan wet clutch, catatan kecocokan netral, jadwal custom ban/roller, katalog oli per model/jenis, serta katalog ban per ukuran velg. | P1 | L | M17 | Done | `f017581`, `7cedacb`, `74eb252`, `41cf941`, `ef69dcf`, `da7a192`, `4bfa30c` |
| M18-01 | Restore dengan mode Data saya/Lengkap, pisahkan layar katalog oli/informasi ban/profil motor, dan lekatkan ukuran ban ke motor. | P1 | L | M18 | Done | `a2dc2ef`, `1d6fa81`, `7cc8607`, `7ec25e9` |
| M19-01 | Status ban berbasis interval aturan dan DOT; batas km per kompon; kartu katalog ban/oli yang sesuai; tekanan kPa dan psi. | P1 | L | M19 | Done | `15b4f7c`, `b836123`, `64c9008`, `a6d4e70`, `ddf8b82`, `d24f631`, merge `e29179e` |
| M20-01 | Edukasi perawatan motor. | P2 | M | M20 | Done | `a85a6ed`, `2397396`, merge `9044881` |
| M21-01 | Ban bawaan Genio terkonfirmasi dan kompon Pirelli Medium. | P1 | M | M21 | Done | `493953c`, `32493c1`, `9b32dc2`, `c5e3452`, `0321b28`, merge `d3c7a7f` |
| M22-01 | Polish informasi ban: kecocokan ukuran dengan produk terpasang dan rating bersumber. | P1 | M | M22 | Done | `f2a8b24`, `889807b`, `f670faa`, `7c103f1`, `9583f1a`, merge `38415f4` |
| M22.1-01 | Pertahankan rating ban yang cocok setelah restore backup dengan ukuran tercatat tanpa kode rating. | P1 | S | M22.1 | Done | `f4e059e`, `c929ed8`, merge `bfa1d9e` |
| M24-01 | Oli gardan terpilih per motor + Dokumen SIM. | P1 | L | M24 | Done | `05fd334`, `c8c13be`, `0ce2c71`, `f93b9fe`, `9e1fa3e`, `6ae3355`, `4064a2b` |
| M25-01 | Rancangan dan implementasi peringatan bertingkat komponen lain. | P2 | L | M25 | Done | `20f7acc`, `b5bbdc8`, `ec444e2`, `57b6866`, `55d6d58`, `25bbeec`, `933fe99`, `90aad38`, `12739a6`, `efbc8cd`, `0fb7475`, `adedf4d` |
| M25.1-01 | Restore dokumen SIM dari backup v5 serta pertahankan data perangkat untuk backup v4 tanpa SIM. | P1 | S | M25.1 | Done | `0d85f1a` |
| M29.1-01 | Ringkas kartu Tires di Components dan sederhanakan label menu/katalog oli. | P2 | S | M29.1 | Done | `434f450`, `7fc3d12`, merge `1f91655` |
| M31-DATA-V7 | Pisahkan domain referensi, katalog, data personal, dan preferensi; Room v7 serta Backup JSON v7 yang kompatibel mundur. | P1 | L | M31 | Done | `a750bcb`, `53b94eb`, `6b36abf`, merge `850c55c` |
| QC-T12 | Isolasi seluruh `androidTest` dengan Room in-memory/test container; jangan menghapus tabel database aplikasi produksi. | P1 | L | M30 | In progress | — |
| QC-B2 | Hapus aksi reset profil bawaan Vixion dan seluruh logic pemulihan profil tersebut. | P1 | S | M30 | In progress | — |
| QC-B3 | Pastikan restore hanya menulis data dari file backup; hapus penyemaian Genio otomatis setelah restore. | P1 | S | M30 | In progress | — |
| QC-T1 | Jangan tandai notifikasi terkirim sebelum izin posting notifikasi tersedia. | P1 | S | M30 | In progress | — |
| QC-T2 | Satukan evaluasi status oli UI/worker; cocokkan 4 tier, batas km/hari, dan isi pesan dengan sumber interval. | P1 | L | M30 | In progress | — |
| QC-T9 | Kirim notifikasi SIM untuk status `EXPIRED`; perpanjangan meminta tanggal baru yang dibaca dari kartu, bukan menghitung otomatis. | P1 | M | M30 | In progress | — |
| QC-B5 | Untuk motor generik, agregasikan semua aturan aktif dengan status terburuk; "Belum ada data" hanya bila semua baseline kosong. | P1 | L | M30 | In progress | — |
| QC-T3 | Tambahkan pemilih tanggal servis; catatan susulan hanya memajukan baseline bila tanggal dan odometer lebih baru dari baseline aktif. | P1 | M | M30 | In progress | — |
| QC-T6 | Satukan sumber data ban pada Edit Motor dan tab Ban ke `motorcycle_tires`; perubahan harus tersimpan atau menampilkan pesan gagal. | P1 | M | M30 | In progress | — |
| QC-T7 | Dialog penggantian ban katalog tidak memilih produk otomatis dan menyimpan ukuran produk yang dipilih, bukan ukuran OEM model. | P1 | M | M30 | In progress | — |
| ARCH-01 | Audit katalog ban mandiri Room: `tire_products` tanpa `modelId`, `tire_fitments`, dan relasi kompatibilitas N:M. | P1 | M | M31 | Planned | — |
| ARCH-02 | Jadikan `motorcycle_tires` satu-satunya sumber ban terpasang, dengan FK nullable `tireProductId`; hentikan penggunaan kolom ban legacy di `motorcycles`. | P1 | L | M31 | Planned | — |
| ARCH-03 | Verifikasi tabel preferensi oli/aturan nullable dan aksi Clear yang tidak menghapus baseline, aturan, atau histori. | P1 | M | M31 | Planned | — |
| ARCH-04 | Audit migrasi Room v6→v7 dan JSON v7; pastikan blok personal lengkap, nullable preferences, dan restore v1–v6 tanpa auto-merge. | P1 | L | M31 | Planned | — |
| QC-B1 | Hapus data pemilik tertanam di seed, tes, dokumen, dan mockup; fresh install mulai kosong dan menawarkan onboarding model/Restore JSON. | P1 | L | M32 | Planned | — |
| QC-B4 | Ganti aset motor berpelat dengan ilustrasi netral dan keluarkan screenshot aplikasi lain dari repo. | P1 | M | M32 | Planned | — |
| QC-K2 | Bersihkan teks khusus pengembang serta pilihan oli/target otomatis bawaan pengembang. | P2 | M | M32 | Planned | — |
| PUB-01 | Dokumentasikan prosedur arsip privat dan pembuatan repo publik baru dengan satu commit orphan bersih ber-email noreply. | P2 | M | M32 | Planned | — |
| QC-T4 | Tambahkan edit/hapus catatan servis dengan hitung ulang jadwal; hapus aturan custom; konfirmasi/Urungkan untuk hapus biaya. | P2 | L | M33 | Planned | — |
| QC-T5 | Lengkapi daftar dampak hapus pada dialog hapus motor dan restore, termasuk servis, biaya, ban, dan SIM. | P2 | S | M33 | Planned | — |
| QC-T8 | Lengkapi tabel indeks beban ban (termasuk `46 = 170 kg` dan kode `41P`/`49P`) serta teks Panduan. | P2 | S | M33 | Planned | — |
| QC-K1 | Perbaiki teks tanggal lewat menjadi positif dan batasi pengulangan pengingat STNK/plat/SIM ke H-30, H-7, H, lalu mingguan. | P2 | M | M33 | Planned | — |
| QC-K3 | Tampilkan catatan SAE Vixion netral sesuai keputusan produk dan tautkan ke L-05. | P2 | S | M33 | Planned | — |
| QC-K4 | Validasi rentang tekanan ban, tolak DOT masa depan, dan izinkan pengosongan tanggal plat. | P2 | M | M33 | Planned | — |
| QC-K5 | Satukan formatter Rupiah dan tanggal di seluruh aplikasi. | P2 | M | M33 | Planned | — |
| QC-K6 | Lindungi ekspor CSV dari formula injection untuk sel berawalan `=`, `+`, `-`, atau `@`. | P2 | S | M33 | Planned | — |
| QC-K7 | Seragamkan tombol kembali layar SIM dengan ikon panah standar. | P2 | S | M33 | Planned | — |
| QC-T10 | Lengkapi string Indonesia untuk notifikasi STNK/plat dan komponen; sinkronkan pengalih bahasa dengan locale sistem. | P2 | M | M33 | Planned | — |
| QC-U1 | Tambahkan ringkasan STNK dan jumlah hal yang perlu perhatian di beranda. | P2 | M | M33 | Planned | — |
| QC-U2 | Gunakan DatePicker untuk input tanggal yang sesuai. | P2 | S | M33 | Planned | — |
| QC-U3 | Kosongkan tanggal STNK awal; jangan mengisi otomatis tanggal `+5 tahun`. | P2 | S | M33 | Planned | — |
| QC-U4 | Terapkan `imePadding` pada form dan dialog agar input tidak tertutup keyboard. | P2 | M | M33 | Planned | — |
| QC-U5 | Perbaiki ikon status bar agar terbaca pada mode gelap. | P2 | S | M33 | Planned | — |
| QC-U6 | Pastikan kontras `AppOutline` minimal 3:1. | P2 | S | M33 | Planned | — |
| QC-B6 | Tambahkan ikon aplikasi dan adaptive icon; selaraskan U-13 dengan aset aplikasi non-bermerek. | P2 | M | M33 | Planned | — |
| QC-B7 | Siapkan dokumen dan URL publik Kebijakan Privasi serta tautan dari menu aplikasi. | P3 | M | M34 | Planned | — |
| QC-T11 | Ganti aset kemasan/logo/MotoGP dengan ilustrasi generik atau lampirkan izin tertulis. | P3 | M | M34 | Planned | — |
| L-01 | Pemilik dapat mengisi masa berlaku plat secara lokal. | P2 | S | M33 | Planned | — |
| L-02 | Odometer pemasangan ban Genio | P2 | S | — | Dropped | Tidak diperlukan sebagai item lanjutan setelah alur baseline ban diperjelas. |
| L-03 | PDF manual dan aset sumber di `docs/` belum terlacak Git; pemilik memutuskan menyimpan di luar repo atau meng-commit-nya. | P2 | S | M32 | Planned | — |
| U-01 | Konsistensi teks katalog ban vs informasi ban. | P2 | S | M28 | Done | `16c0296`, `8c185b9` |
| U-02 | Rating ban diambil dari ban terpasang. | P1 | M | M33 | Planned | — |
| U-03 | Isi katalog ban konsisten antar ban. | P2 | M | M28 | Done | `16c0296` |
| U-04 | Isi informasi ban konsisten. | P2 | M | M28 | Done | `8c185b9` |
| U-05 | Kartu Tires menampilkan gambar ban terpasang dan bisa memilih ban. | P2 | L | M26 | Done | `3a51eef`, `cfb78b1`, `3558d5a` |
| U-06 | Kartu Final Drive Oil bergambar dan bisa memilih oli per motor. | P2 | L | M26 | Done | `3a51eef`, `cfb78b1` |
| U-07 | Oil Filter bergambar, bawaan pabrik, dan tidak bisa dipilih. | P2 | M | M26 | Done | `3a51eef`, `cfb78b1`, `3558d5a`, `c8e3bcc` |
| U-08 | Ganti nama Education menjadi Panduan dan perkaya artikel. | P2 | M | M29 | Done | `2240a88`, `835d169`, `153634b`, `9a5301a`, `de65dd2`, `09d85db`, `e96dcd6` |
| U-09 | Atur penempatan Learn about di katalog oli. | P2 | S | M27 | Done | `1e22529`, `86bf9dd` |
| U-10 | Katalog oli berdiri sendiri, dikelompokkan menurut viskositas/jenis dengan fitur compare. | P2 | L | M27 | Done | `8fcf271`, `b308a0e`, `1e22529` |
| U-11 | Katalog ban menyerupai katalog oli; informasi ban menjadi bagian spesifikasi motor dengan tautan belajar. | P2 | L | M28 | Done | `16c0296`, `8c185b9` |
| U-12 | Expenses ditampilkan per motor (sekarang hanya motor pertama). | P2 | M | M26 | Done | `b912968`, `cfb78b1` |
| U-13 | Tambahkan aset gambar aplikasi non-bermerek dan sinkronkan dengan ikon aplikasi. | P3 | M | M33 | Planned | — |
| U-14 | Pelaksanaan pekerjaan lanjutan yang tertunda setelah M22–M24. | P2 | S | M33 | Planned | — |
| L-04 | Pemilik menyediakan gambar chibi filter oli: `res/drawable-nodpi/component_oil_filter.webp`, 512 px. | P2 | S | — | Done | `c8e3bcc` |
| L-05 | Tambahkan catatan netral bila pengguna memilih SAE selain yang dicantumkan manual Vixion, tanpa melabeli SAE 10W-40 sebagai sesuai manual. | P2 | S | M33 | Planned | — |

## Perlu diputuskan

- Buku Servis dan Garansi 2014 adalah edisi umum AHM; jangan dianggap spesifik untuk Genio 2022.
- BPP Genio, Jadwal Perawatan Berkala hlm. 49–50: ya, jadwal memakai sumbu Bulan (2, 4, 8, hingga 48) selain km. Oli Mesin memiliki tanda ganti pada grid km/bulan; komponen terjadwal lain memakai grid yang sama. Hlm. 50 juga mencantumkan penggantian minyak rem setiap 2 tahun.

## Blueprint Berikutnya — M30: Keamanan Data & Bug Fungsional Kritis

Status: In progress; branch `milestone/30-critical-qc-fixes`. M31 v7 yang tercatat Done tetap menjadi histori; `ARCH-01`–`ARCH-04` adalah rencana follow-up terhadap kontrak arsitektur yang diperluas pada ROADMAP, bukan perubahan status atau penggeseran milestone yang telah selesai.

### Berkas target M30

- Database dan aplikasi: `app/src/main/java/com/motorcycletracker/di/AppContainer.kt`, `app/src/main/java/com/motorcycletracker/MotorcycleTrackerApp.kt`, serta test container baru `app/src/androidTest/java/com/motorcycletracker/AndroidTestDatabase.kt`.
- Isolasi instrumentation: audit semua tes berikut dan helper agar memakai database test container: `AppDatabaseTest.kt`, `AppLaunchTest.kt`, `BackupAndExportNavigationUiTest.kt`, `BackupAndExportUiTest.kt`, `EducationUiTest.kt`, `GarageFlowUiTest.kt`, `LicenseDocumentsUiTest.kt`, `MaintenanceAndExpensesUiTest.kt`, `MaintenanceReminderWorkerTest.kt`, `M8PersonalizationUiTest.kt`, `OilCatalogUiTest.kt`, `ReminderSettingsUiTest.kt`, `TireCatalogUiTest.kt`, `TireLoggingUiTest.kt`, dan `TireProfileAndDashboardUiTest.kt`, serta `TestMotorcycleFixtures.kt`. `AppDatabaseTest.kt` dan `BackupAndExportUiTest.kt` sudah menggunakan Room in-memory; pertahankan pola itu.
- Profil/reset dan restore: `app/src/main/java/com/motorcycletracker/ui/profile/ProfileScreen.kt`, `ProfileViewModel.kt`, `data/seed/M8DataInitializer.kt`, `data/backup/BackupRepository.kt`, `di/AppContainer.kt`.
- Notifikasi/status: `notifications/MaintenanceNotificationDispatcher.kt`, `notifications/ReminderCheckRunner.kt`, `domain/notification/MaintenanceNotificationEvaluator.kt`, `domain/notification/LicenseExpiryEvaluator.kt`, `domain/oil/OilChangeEvaluator.kt`, `ui/garage/GarageDashboardViewModel.kt`, `ui/garage/MotorcycleDetailScreen.kt`, `ui/documents/LicenseDocumentsScreen.kt`, dan `LicenseDocumentsViewModel.kt`.
- Servis/ban: `ui/garage/MotorcycleDetailDialogs.kt`, `MotorcycleDetailViewModel.kt`, `AddEditMotorcycleScreen.kt`, `AddEditMotorcycleViewModel.kt`, `data/repository/MaintenanceRepository.kt`, dan `data/repository/TireRepository.kt`.
- Tes unit: `MaintenanceNotificationEvaluatorTest.kt`, `MaintenanceNotificationDispatcherTest.kt` (baru bila belum ada), `OilChangeEvaluatorTest.kt`, `LicenseExpiryEvaluatorTest.kt`, `MaintenanceRepositoryTest.kt`, `GarageOnboardingAndViewModelTest.kt`, `TireRepositoryTest.kt`, serta tes evaluator/status baru bila belum ada.
- Tes instrumentation: file UI terkait di atas; seluruh akses Room menggunakan database in-memory/test container, tidak `app.container.database.clearAllTables()`.

### Aturan implementasi dan acceptance M30

1. `QC-T12`: semua tes instrumentation mengisolasi database dari aplikasi produksi; cleanup hanya menutup database tes. Tambahkan regression check bahwa database test container berbeda dari database normal aplikasi.
2. `QC-B2`: hapus tombol reset Vixion dan callback/state/seed reset terkait; jangan menyediakan tombol reset profil pengganti.
3. `QC-B3`: restore hanya menulis data yang ada di backup; tidak menjalankan seed model/pemilik sesudah pemulihan.
4. `QC-T1`: status notifikasi baru dicatat terkirim setelah pemeriksaan izin `canPostNotifications()` berhasil dan notifikasi benar-benar dapat diposting.
5. `QC-T2`: UI dan worker menggunakan evaluator 4-tier oli yang sama, termasuk batas waktu 120/180 hari dan jarak 5.000/10.000 km; pesan menjelaskan sumber dan batas yang benar tanpa menyebut batas oli sebagai interval pabrikan.
6. `QC-T9`: SIM berstatus `EXPIRED` tetap mendapat pengingat. Aksi perpanjangan meminta tanggal berlaku yang tertulis pada kartu baru, bukan menghitung `+5 tahun`.
7. `QC-B5`: untuk motor generik, status Garasi/Detail adalah status terburuk dari semua aturan aktif. Tampilkan "Belum ada data" hanya jika seluruh baseline aturan aktif kosong; jangan mengubah perilaku khusus model tanpa tes regresi.
8. `QC-T3`: dialog servis menyediakan tanggal aktual. Catatan susulan boleh disimpan sebagai histori, tetapi hanya memajukan baseline aturan bila odometer dan tanggal sama-sama lebih baru daripada baseline aktif.
9. `QC-T6`: Edit Motor dan tab Ban membaca/menulis sumber ban terpasang yang sama (`motorcycle_tires`); kegagalan simpan harus dilaporkan, tidak boleh hilang diam-diam.
10. `QC-T7`: pemilih penggantian dari katalog memulai tanpa produk terpilih; setelah dipilih, produk dan ukuran fitment produk itulah yang disimpan, bukan ukuran OEM model.

### Tes wajib dan kriteria selesai

- Unit: izin ditolak/tidak tersedia tidak menandai notifikasi terkirim; batas status oli km/hari dan pesan sumber; SIM expired; status motor generik termasuk baseline kosong; catatan servis backdated tidak memundurkan baseline; perubahan ban sinkron; pilihan katalog tidak preselect dan ukuran produk tepat.
- Instrumentation di `emulator-5554` (Pixel8_API36): alur restore tidak menambahkan kendaraan/aturan yang tidak ada pada file; reset profil tidak tersedia; tanggal servis susulan; edit ban tercermin di kedua layar; pilih ban tanpa preselection. Semua tes memakai test container Room in-memory.
- Kriteria selesai: `testDebugUnitTest`, `assembleDebug`, dan `connectedDebugAndroidTest` lulus; tidak ada instrumentation test yang mengakses/mereset database aplikasi; catat jumlah tes/perangkat di PROGRESS, tandai item M30 Done, lalu ikuti protokol merge/tag. Jangan push.

Rincian dan berkas target M31–M34 ada di [ROADMAP_QC_V7.md](ROADMAP_QC_V7.md).
