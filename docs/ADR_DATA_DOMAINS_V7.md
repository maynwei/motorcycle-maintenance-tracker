# ADR: Pemisahan Domain Data v7

- Status: diterima untuk M31
- Konteks: Room v6 dan Backup JSON v6 mencampur data referensi, katalog, data pemilik, dan preferensi.

## Keputusan

1. **REFERENCE_SPECS** berisi model, tekanan ban, template perawatan, dan aturan parser/standar yang terikat pada versi APK. Data ini read-only dan tidak diekspor.
2. **PRODUCT_CATALOG** berisi produk oli, kompatibilitas oli, produk ban, fitment, dan kompatibilitas fitment. ID produk stabil tidak memuat nama motor. Data seed read-only ini tidak diekspor; data pemilik merujuk produk melalui ID opsional.
3. **PERSONAL_DATA** tetap lokal dan masuk ke blok `personalData` pada backup: motor, ban terpasang, lisensi tanpa nomor/foto, odometer, aturan dan baseline, riwayat servis, serta biaya.
4. **PERSONAL_PREFERENCES** masuk ke blok terpisah `personalPreferences`: pilihan/target oli, override aturan, dan pengaturan pengingat. Nilai opsional yang kosong direpresentasikan sebagai `null`; menghapus preferensi tidak menghapus aturan atau riwayat.
5. Fresh install tidak membuat profil motor atau riwayat contoh. Pengguna dapat membuat motor berbasis model/kustom atau mengimpor backup. Inisialisasi APK hanya menanam referensi dan katalog.
6. Room v7 menambah tabel katalog ban dan preferensi. Migrasi 6→7 menyalin preferensi ke tabel baru, mengaitkan ban terpasang dengan katalog hanya bila cocok, dan menjaga identitas, baseline, aturan nonaktif, audit odometer, serta foreign key riwayat. Kolom lama yang belum aman dihapus tetap deprecated, dikosongkan setelah pemindahan, dan tidak menjadi sumber baca/tulis aktif.
7. Backup v7 menyimpan `schemaVersion`, `appCatalogVersion`, `personalData`, dan `personalPreferences`. Parser mengonversi backup v1–v6 ke bentuk kanonis v7 sebelum validasi/restore. Guard `LICENSES_SINCE_SCHEMA_VERSION = 5` dan perilaku non-merge tetap berlaku. Mode `MY_DATA` memperbarui template tanpa membuang preferensi pemilik.
8. Referensi dan katalog APK tidak disertakan dalam backup; pemulihan menyelesaikan ID referensi hanya terhadap katalog lokal, tanpa menimpa data personal yang dibawa backup.

## Berkas implementasi yang direncanakan

- Room dan model: `app/src/main/java/com/motorcycletracker/data/local/AppDatabase.kt`, `data/local/entity/MotorcycleEntity.kt`, `MotorcycleTireEntity.kt`, `MaintenanceRuleEntity.kt`, entitas baru untuk tire product/fitment/compatibility dan motorcycle/rule preferences, `data/local/dao/` untuk katalog serta preferensi, serta skema Room v7 hasil ekspor.
- Seed dan domain: `data/seed/M8SeedCatalog.kt`, `M8DataInitializer.kt`, `TireCatalog.kt`, `data/preferences/ReminderPreferences.kt`, `domain/tire/TireFitmentRatingMatcher.kt`.
- Akses data/UI: `data/repository/GarageRepository.kt`, `TireRepository.kt`, `MaintenanceRepository.kt`, `di/AppContainer.kt`, `ui/garage/AddEditMotorcycleViewModel.kt`, `MotorcycleDetailViewModel.kt`, `MotorcycleDetailScreen.kt`, `MotorcycleDetailDialogs.kt`, `ui/profile/ProfileViewModel.kt`, `ProfileScreen.kt`, `TireInformationScreen.kt`, dan pemanggil startup/onboarding yang ditemukan saat implementasi.
- Backup: `data/backup/AppBackupModels.kt`, `BackupValidator.kt`, `BackupRepository.kt`, `RestoreMode.kt`, berikut model/mapper dan DAO yang diperlukan.
- Tes: `app/src/androidTest/java/com/motorcycletracker/AppDatabaseTest.kt`, `BackupAndExportUiTest.kt` atau tes pemulihan yang sesuai; unit test backup, tire catalog, matcher, repository, initializer, dan preference yang terdampak; fixture UI yang saat ini mengandalkan seed.
- Privasi/dokumentasi: `.gitignore`, `HANDOVER.md` bila keputusan produk berubah, `docs/BACKLOG.md`, `PROGRESS.md`.

Daftar final akan diumumkan tepat sebelum perubahan kode dimulai. Berkas pribadi lokal tidak disalin, dicatat, atau dijadikan fixture.

## Tahapan dan verifikasi

1. M31 Tahap 0: ADR dan blueprint backlog; tanpa data pemilik.
2. Katalog ban Room dan initializer katalog-only; onboarding tetap kosong.
3. Tabel preferensi serta migrasi Room v6→v7; uji dengan basis sintetis dan verifikasi aturan nonaktif, baseline, ban, dan audit.
4. Backup JSON v7, validasi ketat, konversi v1–v6, serta `MY_DATA`; tes round-trip dan backward compatibility dengan fixture sintetis.
5. Repository/UI untuk baca, ubah, dan clear preference; tes clear tidak menghapus jadwal atau histori. Tambahkan pemeriksaan privasi source/test dan ignore untuk backup lokal.
6. Jalankan `testDebugUnitTest`, `assembleDebug`, dan `connectedDebugAndroidTest` di emulator yang disetujui. Catat perangkat dan jumlah tes aktual sebelum merge.

## Konsekuensi

- ID katalog bersifat referensi terhadap versi katalog APK, bukan salinan produk dalam backup.
- Nilai preferensi `null` berarti “tidak ada override”; evaluator kembali memakai template/sumber resmi yang tersedia.
- Kolom legacy yang dipertahankan sementara harus tetap inert dan tidak boleh menjadi jalur tulis kedua.
- Riwayat yang merujuk aturan/produk tetap dipertahankan apa adanya; seed katalog yang tidak tersedia tidak boleh menyebabkan penghapusan data pemilik saat restore.
