# Roadmap QC dan Pemisahan Data v7

Dokumen ini menyimpan rincian historis M31 follow-up, M32–M34, dan rencana M35 agar [BACKLOG.md](BACKLOG.md) hanya memuat satu blueprint aktif, yaitu M35. Jangan menyalin data backup pemilik ke source, tes, screenshot, mockup, atau dokumen.

## Status dan penomoran

- M30 telah selesai; unit 146/146, build, dan instrumentation 71/71 lulus di Pixel8_API36. Catatan hasil dan hash ada di `PROGRESS.md`.
- M31 v7 sebelumnya sudah terintegrasi pada merge `850c55c` dan tag lokal `milestone-31-verified`. Baris historis `M31-DATA-V7` tetap Done. Follow-up `ARCH-01`–`ARCH-04` selesai di branch `milestone/31-followup-data-v7` pada commit `f7501da`, `4d292e1`, dan `9116b70`; Room schema aktif v8 dan Backup JSON tetap v7. Verifikasi: unit 151/151, build lulus, instrumentation 75/75 pada Pixel8_API36.
- M32–M35 telah selesai. M35 Room v10/ZIP v8 terverifikasi; hanya URL Kebijakan Privasi publik yang menunggu persetujuan pemilik.
- Pemetaan item lama yang dipertahankan: L-01, U-02, L-05, dan U-14 ke M33; L-03 ke M34; U-13 ke M33.

## M31 — Follow-up Refactor Arsitektur Data 4 Domain & Backup JSON v7

### ARCH-01 — Katalog ban mandiri

- Ruang lingkup: verifikasi/selesaikan `tire_products` tanpa `modelId`, `tire_fitments`, dan relasi N:M `motorcycle_model_tire_compatibility`; ID produk stabil tidak memuat nama motor.
- Target: `data/local/AppDatabase.kt`, `data/local/entity/TireProductEntity.kt`, `TireFitmentEntity.kt`, `MotorcycleModelTireCompatibilityEntity.kt`, `data/local/dao/TireCatalogDao.kt`, seed katalog ban, dan schema export.
- Tes: unit katalog, matcher fitment/kompatibilitas lintas model, serta tes migrasi Room sintetis.

### ARCH-02 — Satu sumber data ban terpasang

- Ruang lingkup: `motorcycle_tires` menjadi satu-satunya sumber tulis/baca untuk ban terpasang; FK `tireProductId` nullable agar ban custom tetap didukung. Kolom `frontTire*`/`rearTire*` legacy pada `motorcycles` tidak lagi dipakai UI, repository, backup, atau logika status. Pertahankan migrasi data lama dan jangan mengubah ukuran, DOT, odometer pemasangan, baseline, atau histori pemilik.
- Target: `MotorcycleEntity.kt`, `MotorcycleTireEntity.kt`, `AppDatabase.kt`, `GarageRepository.kt`, `TireRepository.kt`, `AddEditMotorcycleScreen.kt`, `AddEditMotorcycleViewModel.kt`, `MotorcycleDetailViewModel.kt`, `ProfileViewModel.kt`, `ProfileCatalogGrouping.kt`, `MotorcycleDetailScreen.kt`, mapper backup, dan fixture tes sintetis.
- Tes: migrasi kolom legacy ke relasi ban; create/edit/restore ban katalog dan custom; verifikasi perubahan di Edit Motor, tab Ban, profil, serta backup.
- Kebijakan kolom: gunakan rebuild tabel Room yang kompatibel dengan SQLite minimum bila kolom aman dihapus; bila belum, dokumentasikan kolom sebagai deprecated/inert dan buktikan tidak ada jalur aktif yang membacanya atau menulisnya.

### ARCH-03 — Preferensi personal nullable dan dapat dikosongkan

- Ruang lingkup: `motorcycle_preferences` memuat `preferredOilProductId?`, `preferredFinalDriveOilProductId?`, dan `personalOilTargetKm?`; `rule_preferences` memuat personal target/limit km/hari dan sumber/referensinya. Semua nullable. Clear menghapus override saja, bukan motor, rule, baseline, atau histori.
- Target: entitas/DAO preferensi, `GarageRepository.kt`, `ProfileViewModel.kt`, `MotorcycleDetailViewModel.kt`, UI Profile/Components untuk pilihan oli dan override aturan, backup mapper.
- Tes: nilai null tetap valid setelah round-trip; mengosongkan tiap preferensi menghapus override tanpa menghapus baseline, rule, catatan servis, atau biaya.

### ARCH-04 — Migrasi Room dan kontrak JSON

- Ruang lingkup: audit migrasi Room v6/v7→v8 dan ekspor JSON v7 dengan blok terpisah `personalData` dan `personalPreferences`, serta `appCatalogVersion`. Data asli pemilik wajib diekspor lengkap dari sumber lokal/backup; jangan mengambil atau menyimpan salinan backup privat di repository. Restore v1–v6 tetap kompatibel, memakai guard lisensi sejak schema v5 dan tidak melakukan auto-merge.
- Target: `AppDatabase.kt`, schema Room 8, `AppBackupModels.kt`, `LegacyBackupModels.kt`, `BackupRepository.kt`, `BackupValidator.kt`, `RestoreMode.kt`, tes migrasi, tes serializer/validator, dan tes restore UI.
- Tes: fixture sintetis Room v6→v8 dan skema v7→v8, round-trip v7, import fixtures v1–v6, lisensi v1–v4/v5+, preferensi null, rule nonaktif, audit odometer, serta `MY_DATA` yang mempertahankan semua preferensi.
- Kriteria: dokumentasikan pemetaan setiap field lawas ke blok v7 dan bukti bahwa referensi/katalog APK tidak diekspor sebagai data pemilik.

#### Pemetaan field Backup JSON lawas ke blok v7

| Field sebelum v7 | Field JSON v7 | Aturan migrasi |
|---|---|---|
| `motorcycles` (identitas motor, dokumen, odometer saat ini, catatan, `modelId`) | `personalData.motorcycles` | Dipertahankan sebagai data motor personal. |
| `motorcycles.frontTire*` / `rearTire*` | `personalData.motorcycles[].tires[]` | Dinormalisasi menjadi satu entri per posisi; ukuran, DOT, dan odometer/tanggal pemasangan yang sudah ada dipertahankan. |
| `motorcycles.selectedOilProductId` | `personalPreferences.motorcycles[].preferredOilProductId` | Dipindahkan sebagai preferensi nullable; tidak divalidasi terhadap keanggotaan katalog. |
| `motorcycles.selectedFinalDriveOilProductId` | `personalPreferences.motorcycles[].preferredFinalDriveOilProductId` | Dipindahkan sebagai preferensi nullable; tidak divalidasi terhadap keanggotaan katalog. |
| `motorcycles.personalOilTargetKm` | `personalPreferences.motorcycles[].personalOilTargetKm` | Nilai non-positif lama dinormalisasi menjadi `null`; nilai positif dipertahankan. |
| `maintenanceRules` (komponen, interval, sumber, baseline, aktif/nonaktif) | `personalData.maintenanceRules` | Aturan, baseline, sumber, ID, dan `isActive` dipertahankan tanpa reset. |
| `maintenanceRules.personalTargetKm/Days` | `personalPreferences.maintenanceRules[].personalTargetKm/Days` | Dipindahkan sebagai override nullable. |
| `maintenanceRules.limitKm/Days`, `limitSource`, `limitReference` | `personalPreferences.maintenanceRules[].personalLimitKm/Days`, `personalLimitSource`, `personalLimitReference` | Dipetakan satu-ke-satu dan nullable; nilai interval/baseline dasar tetap di `personalData`. |
| Odometer, riwayat servis, biaya, dan SIM pada versi yang memilikinya | Blok terkait di `personalData` | Riwayat dan relasi dipertahankan. SIM hanya diganti oleh restore jika `schemaVersion >= LICENSES_SINCE_SCHEMA_VERSION` (`5`). |
| `reminderSettings` | `personalPreferences.reminderSettings` | Seluruh pilihan nullable dipertahankan. |
| Produk, fitment, kompatibilitas, dan spesifikasi APK | Tidak diekspor | Tetap menjadi referensi/katalog read-only di APK; `appCatalogVersion` hanya mencatat versi katalog. |

JSON v1–v6 dibaca melalui model legacy sebelum dipetakan ke struktur v7. Restore mengganti blok data sesuai kontrak tanpa auto-merge; restore mode `MY_DATA` hanya memperbarui referensi jadwal yang tersedia dan tetap mempertahankan blok preferensi serta status aktif/nonaktif rule.

## M32 — Pembersihan Privasi dan Persiapan Repo Publik

### QC-B1 — Hapus data pemilik dari source dan aset dokumentasi

- Hapus data kendaraan/dokumen/odometer/ban/DOT/oli/riwayat yang berasal dari pemilik dari `M8SeedCatalog.kt`, seed lain, seluruh tes/fixture, `HANDOVER.md`, `M8_SEED_CATALOG_AND_MANUAL.md`, dan mockup HTML. Pertahankan hanya spesifikasi model/katalog dengan sumber yang dapat diverifikasi.
- Fresh install harus kosong untuk data personal; onboarding menawarkan pemilihan model atau restore JSON.
- Tes: privacy grep pada `app/src/main`, `app/src/test`, `app/src/androidTest`, dan dokumen yang diubah; tes onboarding kosong dan restore data sintetis.

### QC-B4 — Ilustrasi motor dan screenshot

- Ganti ilustrasi motor yang menunjukkan identitas dengan gambar generik; keluarkan screenshot pihak ketiga dan hapus seluruh rujukan yang masih tersisa.
- Target: resource `app/src/main/res/drawable-nodpi/`, seluruh pemanggil resource, `docs/assets/`, dokumentasi UI, dan mockup yang memakai screenshot.
- Tes: resource lookup/build, pemeriksaan visual aset, dan grep nama/tautan screenshot.

### QC-K2 — Bersihkan teks dan default khusus pengembang

- Bersihkan label internal dan catatan kemasan khusus pengembang dari UI/dokumen. Hilangkan pilihan oli/target otomatis yang hanya merepresentasikan kebiasaan pengembang; nilai personal harus kosong kecuali berasal dari input atau backup.
- Target: string EN/ID, seed, UI profil/onboarding, panduan, dan fixture sintetis.
- Tes: pencarian literal seluruh repo, tes fresh-install preference null, dan tes restore tetap memulihkan preferensi.

### PUB-01 — Prosedur pemisahan repo publik

1. Pertahankan repository lengkap saat ini sebagai arsip privat bernama `motorcycle-maintenance-tracker-arsip`; jangan menaruh backup pribadi di dalamnya.
2. Audit source, assets, dokumentasi, konfigurasi, riwayat commit, remote, serta file tak terlacak untuk data privat, rahasia, lisensi, dan hak aset sebelum publikasi.
3. Buat repository publik baru secara terpisah. Jangan memublikasikan seluruh riwayat repo privat.
4. Buat orphan branch bersih yang berisi snapshot kode/dokumen yang sudah disanitasi, lalu satu commit awal dengan email noreply yang disetujui pemilik.
5. Verifikasi repository baru hanya memiliki satu commit awal, author email yang benar, tidak ada referensi remote privat, tidak ada data pribadi/rahasia, dan semua aset boleh dipublikasikan.
6. URL repo publik dan tindakan publish/push memerlukan persetujuan eksplisit pemilik; prosedur ini tidak memberi izin untuk push.

## M33 — Konsistensi, CRUD Pelengkap, dan UI/UX

### QC-T4 — CRUD servis, aturan, dan biaya

- Edit/hapus catatan servis harus menghitung ulang baseline dengan determinisme, menghormati catatan lain yang masih menjadi baseline, dan tidak menghapus histori terkait secara tidak sengaja.
- Hapus aturan custom harus meminta konfirmasi dan menjelaskan dampak referensi/histori. Hapus biaya menyediakan konfirmasi atau aksi Urungkan.
- Target: `MaintenanceRepository.kt`, DAO/entity terkait, history/expense UI dan ViewModel.
- Tes: unit untuk recompute baseline setelah edit/hapus dan relasi biaya; instrumentation untuk konfirmasi dan hasil akhir.

### QC-T5 — Konfirmasi dampak hapus/restore

- Dialog hapus motor dan restore mencantumkan seluruh kelompok data yang dihapus/diganti: servis, biaya, ban terpasang, SIM, odometer, aturan, dan preferensi yang relevan.
- Target: `MotorcycleDetailDialogs.kt`, UI hapus motor, `BackupAndExportScreen.kt`, string EN/ID.
- Tes UI memastikan seluruh kelompok data terlihat dan cancel tidak mengubah data.

### QC-T8 — Tabel indeks beban

- Lengkapi tabel/penjelasan dengan `46 = 170 kg` dan contoh kode `41P`/`49P`; tampilkan sumber dan jangan menggeneralisasi batas kecepatan sebagai anjuran berkendara.
- Target: katalog artikel Panduan/komponen rating ban dan string EN/ID.
- Tes unit parser pemetaan nilai yang ditambahkan dan instrumentation konten artikel.

### QC-K1 — Pesan notifikasi kedaluwarsa

- Ubah frasa menjadi bentuk positif "lewat N hari". Jadwal pengulangan: H-30, H-7, hari H, lalu mingguan setelah jatuh tempo; cegah notifikasi berulang di luar titik jadwal.
- Target: evaluator STNK/plat/SIM, notification dispatcher/worker, penyimpanan state pengingat bila diperlukan, string EN/ID.
- Tes unit untuk setiap batas tanggal/jadwal, termasuk keterlambatan worker dan izin notifikasi.

### QC-K3 / L-05 — Catatan SAE Vixion

- SAE 10W-40 tetap dapat dipilih. Saat SAE itu dipilih pada profil Vixion, tampilkan catatan netral bahwa manual `3C1-F8199-B3` mencantumkan 20W-40 atau 20W-50; jangan memberi label "sesuai buku manual" atau mengubah pilihan pengguna.
- Target: evaluator kompatibilitas/katalog oli, `ProfileScreen.kt`, layar/detail pilihan oli, string EN/ID, `OilCompatibilityEvaluatorTest.kt` dan UI test.

### QC-K4 — Validasi ban dan plat

- Validasi tekanan pada rentang yang masuk akal dengan label/satuan yang jelas; tolak kode DOT dengan tahun produksi di masa depan; sediakan aksi clear tanggal plat yang menyimpan null.
- Target: form ban/profil, `TirePressureConverter.kt`, `TireDotCodeParser.kt`, formatter tanggal plat, ViewModel/repository.
- Tes batas valid/invalid tekanan, DOT tahun kini/masa depan, dan clear setelah restore/edit.

### QC-K5 — Formatter konsisten

- Gunakan satu formatter Rupiah dan tanggal pada dashboard, detail, biaya, dokumen, ekspor/preview yang relevan.
- Target: helper formatter domain/UI, seluruh call site yang sekarang membuat format lokal, tes formatter unit.

### QC-K6 — CSV formula injection

- Escape nilai CSV yang diawali `=`, `+`, `-`, atau `@` dengan prefiks apostrof; pertahankan quoting/comma/newline yang benar.
- Target: `CsvReportExporter.kt` dan `CsvReportExporterTest.kt`.
- Tes karakter formula di awal, spasi/quote, koma, newline, serta nilai biasa.

### QC-K7 — Tombol kembali SIM

- Gunakan ikon panah kembali standar yang sama dengan layar aplikasi lain.
- Target: `LicenseDocumentsScreen.kt` dan UI test navigasi/back.

### QC-T10 — Bahasa dan locale

- Lengkapi `values-in/strings.xml` untuk notifikasi STNK/plat dan nama komponen; bahasa aplikasi mengikuti pengaturan locale sistem ketika belum ada override pengguna.
- Target: `values/strings.xml`, `values-in/strings.xml`, `AppLanguageManager.kt`, settings dan notification builder.
- Tes key parity EN/ID, pemulihan locale nullable, dan perubahan bahasa sistem tanpa override.

### QC-U1–QC-U6 dan QC-B6/U-13 — UI serta ikon

- U1: ringkasan STNK dan jumlah hal perlu perhatian di beranda.
- U2: DatePicker untuk input tanggal.
- U3: tanggal STNK awal kosong dan tidak diisi `+5 tahun`.
- U4: `imePadding` pada form/dialog.
- U5: ikon status bar terbaca di mode gelap.
- U6: kontras warna `AppOutline` minimal 3:1 pada tema yang didukung.
- B6/U-13: ikon launcher/adaptive icon dan aset aplikasi non-bermerek yang konsisten.
- Target: dashboard/form terkait, `Theme.kt`/warna, resource status bar, `mipmap`/adaptive icon, aset aplikasi, string, serta tes UI/aksesibilitas yang relevan.
- Tes: DatePicker/input/keyboard instrumentation, kontras warna unit atau screenshot test, resource/build check, dan pemeriksaan branding/lisensi aset.

### Carry-over L-01, U-02, U-14

- L-01: input/ubah masa berlaku plat milik pengguna; sertakan aksi clear dari QC-K4.
- U-02: rating di layar profil harus berasal dari produk ban yang cocok dengan ban terpasang, fitment, posisi, dan sumber.
- U-14: tentukan scope konkret sebelum implementasi; jangan mulai hanya dari deskripsi lama "pelaksanaan setelah M22–M24".

## M35 — Foto & Katalog User-Managed, Backup Bundle v8, dan Play Store

Status: Verified. M35 telah selesai; hanya URL Kebijakan Privasi publik yang menunggu persetujuan pemilik. Jangan memulai milestone baru tanpa blueprint baru.

Keputusan produk yang menjadi batas implementasi: APK tetap generik, katalog bawaan hanya berisi teks spesifikasi dan ikon vektor non-bermerek, sedangkan katalog custom dan foto milik pengguna adalah data personal. Foto disimpan lokal sebagai WebP terkompresi. Tidak ada backup pribadi yang boleh dimasukkan ke repo atau fixture.

### M35-PHOTO — Foto motor pengguna

- Izinkan pengguna memilih/mengganti foto untuk motor dari template maupun motor custom.
- Simpan hasil kompresi WebP di internal storage aplikasi; gunakan nama/lokasi internal yang tidak mengekspos data di repository.
- Jadikan referensi media bagian dari data personal agar dapat dikemas dan dipulihkan bersama media aslinya.
- Target awal: `ui/garage/AddEditMotorcycleScreen.kt`, `ui/garage/MotorcycleDetailScreen.kt`, model/entitas motor, penyimpanan media lokal baru, dan tes UI/repository.
- Tes: pemilihan, penggantian, penghapusan, fallback bila file hilang, batas ukuran/kompresi, serta siklus backup-restore foto dengan fixture sintetis.

### M35-CAT — Katalog produk yang dikelola pengguna

- Izinkan tambah/edit produk Oli dan Ban custom dengan nama, viskositas/ukuran, dan deskripsi.
- Pengguna boleh menempelkan foto sendiri ke produk katalog bawaan maupun produk custom. Kustomisasi foto produk bawaan disimpan sebagai preferensi personal terpisah; tidak mengubah katalog read-only APK.
- Produk custom dan referensi foto menjadi bagian `PERSONAL_DATA`/`PERSONAL_PREFERENCES` dalam Backup Bundle.
- Target awal: layar katalog Oli/Ban, model/DAO produk personal, matcher katalog yang memisahkan produk referensi dan custom, penyimpanan media, serta tes repository/UI.
- Tes: CRUD custom, tampilan gabungan tanpa duplikasi, kecocokan produk, pemisahan referensi APK dari data personal, dan round-trip backup.

### QC-T11 — Aset APK generik

- Hapus seluruh gambar kemasan bermerek, logo pabrikan, dan MotoGP dari APK; gunakan ikon vektor generik non-bermerek.
- Target: inventaris seluruh resource `app/src/main/res/`, resolver artwork, seed/katalog UI yang merujuk gambar, dan tes resolver/resource.
- Pertahankan teks spesifikasi generik (viskositas/API/JASO/ukuran ban) pada katalog APK. Foto yang dipilih pengguna hanya disimpan lokal sebagai personalisasi.
- Kriteria: tidak ada aset bermerek tanpa izin di APK; ikon generik tetap tersedia sebagai fallback untuk setiap produk.
- Tes: pencarian resource/rujukan, pemeriksaan lisensi, tes resolver, dan `assembleDebug`.

### M35-ZIP-V8 — Backup Bundle

- Buat format bundle `.zip` schema v8 yang sekurang-kurangnya memuat `backup.json` dan folder `images/`.
- `backup.json` berisi katalog custom pengguna, preferensi/urutan komponen, referensi media, data personal, serta pengenal `appCatalogVersion`; file media disertakan di `images/`.
- Restore harus mempertahankan kompatibilitas file JSON v1–v7 dan tidak kehilangan data; jangan melakukan auto-merge. Data referensi/katalog read-only APK tidak diekspor sebagai data pemilik.
- Target awal: `data/backup/AppBackupModels.kt`, `LegacyBackupModels.kt`, `BackupValidator.kt`, `BackupRepository.kt`, model/entitas katalog personal, penyimpanan media, serta fungsi baru untuk ekspor/impor bundle dan tes.
- Tes: ZIP validitas/struktur, referensi media ada/hilang/duplikat, JSON sintetis v1–v7, data foto dan katalog custom round-trip, nilai nullable, dan restore atomik tanpa auto-merge.

### M35-PACKER — Tool pengemas lokal

- Sediakan skrip/tool lokal di `scripts/` atau `tools/`, bukan di APK, untuk mengemas JSON v7 beserta folder foto lokal menjadi `backup_v8.zip`.
- Tool harus memvalidasi path media, mencegah path traversal/entri ZIP berbahaya, mempertahankan nama referensi yang diharapkan aplikasi, dan memberi error yang jelas bila foto yang dirujuk tidak ditemukan.
- Jangan menaruh backup pribadi, foto pemilik, atau hasil bundle di repository. Jangan mengunggah data ke layanan pihak ketiga.
- Tes: fixture sintetis untuk bundle sukses, file/path yang hilang, nama tidak valid, dan ekstraksi aman.

### QC-B7 — Kebijakan Privasi dan rilis Play Store

- Siapkan `docs/PRIVACY_POLICY.md` berdasarkan perilaku aplikasi aktual: penyimpanan lokal, data yang diproses, foto/katalog personal, backup/restore lokal, notifikasi/izin, retensi, dan kontak.
- Tambahkan tautan dari menu aplikasi. URL publik hanya boleh diisi setelah disediakan dan disetujui pemilik; jangan mengarang domain atau memublikasikan dokumen secara otomatis.
- Target awal: dokumen kebijakan, menu More/Settings, string EN/ID, navigasi tautan, dan checklist rilis.
- Tes: parity string, navigasi/URL terkonfigurasi, dan audit bahwa isi kebijakan sesuai implementasi.
- Tidak ada privatisasi/pembuatan repo baru, push, perubahan remote, atau publikasi tanpa persetujuan eksplisit pemilik.

### Kriteria dan verifikasi M35

- Bundle v8 dapat diekspor/diimpor dan memulihkan data personal, katalog custom, preferensi, serta foto lokal yang dirujuk.
- File JSON v1–v7 tetap dapat dipulihkan; katalog referensi APK tidak tersalin ke data personal dan restore tetap tanpa auto-merge.
- APK tidak menyertakan gambar bermerek tanpa izin; pengguna dapat menambahkan foto dan produk custom secara lokal.
- Unit/instrumentation memakai data sintetis; Room instrumentation memakai `AndroidTestDatabase` in-memory. Jalankan unit, build, dan instrumentation di emulator sesuai `docs/WORKFLOW.md`.
- Privacy grep memastikan tidak ada data pribadi pemilik di source, fixture, dokumentasi, atau tool. Backup/foto pribadi tidak di-commit.
- Kebijakan Privasi dan URL memerlukan persetujuan pemilik. Tidak ada push atau perubahan remote.

## Gerbang lintas milestone dan privasi

- Jalankan pemeriksaan privasi terarah pada source, tes, fixture, dokumentasi, mockup, dan aset; dokumentasikan pola yang dicari tanpa menaruh data pemilik pada perintah/log yang dikomit.
- Tes hanya memakai fixture sintetis. Backup pribadi tetap milik pemilik dan tidak dibaca, disalin, atau di-commit untuk menyelesaikan roadmap.
- Untuk tiap milestone aktif, ikuti perintah di `docs/WORKFLOW.md`, catat perangkat dan jumlah tes aktual, perbarui BACKLOG/PROGRESS/HANDOVER sesuai sumber kebenaran, lalu merge/tag lokal setelah seluruh acceptance lulus. Jangan push tanpa perintah eksplisit.
