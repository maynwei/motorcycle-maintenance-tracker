# Motorcycle Maintenance Tracker — Progress & Handoff Tracker

Dokumen ini menjadi sumber kebenaran status pengerjaan mingguan dan dirancang agar **AI mana pun** bisa langsung melanjutkan pekerjaan atau melakukan *rollback* lewat Git tanpa kehilangan konteks.

> **Aturan produk, batasan MVP, aturan bisnis, dan detail motor yang belum dikonfirmasi tetap mengacu pada [HANDOVER.md](HANDOVER.md) serta [M8_SEED_CATALOG_AND_MANUAL.md](docs/M8_SEED_CATALOG_AND_MANUAL.md).**
> Jangan menyebut jadwal motor sebagai rekomendasi produsen tanpa sumber resmi. Spesifikasi Vixion `3C1` sekarang sudah terkonfirmasi dari Buku Petunjuk Pemilik `3C1-F8199-B3`, sedangkan varian **Honda Genio (perkiraan 2022)** dan tahun produksi ban terpasang tetap berstatus **belum dikonfirmasi**.

---

## Posisi Terkini

- **Repository:** `https://github.com/maynwei/motorcycle-maintenance-tracker.git`
- **Branch Stabil:** `main` (M10–M16 terverifikasi dan di-merge; belum push).
- **Branch kerja terakhir:** `milestone/16-polish`, telah di-merge ke `main`.
- **Checkpoint Terverifikasi Terakhir:** M16 (`milestone-16-verified`, tag lokal).
- **Urutan Disepakati:** M7–M16 (**DONE**); M16 lulus gerbang verifikasi di Pixel8_API36.
- **Catatan Sesi Terakhir (2026-12-11):**
  - **M16 selesai di `milestone/16-polish`:** restore backup tanpa Genio memicu seeding Genio tanpa menggandakan Genio yang dipulihkan; aset gambar oli dan Federal FT 293 dipakai di katalog; target personal oli Genio `2.000 km`; teks status Tire Pressure diringkas; chip komponen kedua mengambil komponen sesuai model, dengan fallback aturan Oil Filter lama hanya untuk motor tanpa `modelId`.
  - **Verifikasi akhir M16:** tes kelas `M8PersonalizationUiTest` lulus setelah finder tag badge memakai unmerged semantics tree; `connectedDebugAndroidTest` penuh lulus **36/36** pada Pixel8_API36 (`emulator-5554`), satu-satunya perangkat terhubung. Galaxy S23 tidak digunakan. Tidak ada perubahan skema Room atau format backup.
  - Perbaikan tes M16 dikomit sebagai `e16844a`; M16 di-merge tanpa fast-forward ke `main` dan tag lokal `milestone-16-verified` dibuat setelah verifikasi. Branch belum di-push.
  - **M0–M6 selesai (`milestone-1-verified` .. `milestone-6-verified`).**
  - **M7 selesai (`milestone-7-verified`):**
    - Ditambahkan plugin `org.jetbrains.kotlin.plugin.serialization` (`2.4.0`) + `org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0`, method bulk/clear pada `MotorcycleDao`, `OdometerDao`, dan `MaintenanceDao` untuk operasi backup/restore transaksional.
    - Ditambahkan `AppBackupSnapshot` (`schemaVersion = 1` covering all 5 Room tables + `ReminderSettings`), `BackupValidator` (menolak JSON rusak/field tidak dikenal, `schemaVersion` tidak didukung, ID non-positif/ganda, broken FK `motorcycleId`/`ruleId`/`maintenanceRecordId`, koreksi odometer tanpa alasan, rule invalid atau `MANUFACTURER` tanpa `sourceReference`), dan `LocalBackupRepository` (replace atomik dalam satu transaksi Room **tanpa auto-merge**, plus resync `WorkManager` setelah restore).
    - Ditambahkan `CsvReportExporter` (RFC-4180 CSV untuk histori perawatan dan pengeluaran IDR terpisah tanpa double-counting biaya yang terhubung ke catatan servis).
    - Ditambahkan `BackupAndExportViewModel`, `BackupAndExportScreen` (SAF `CreateDocument`/`OpenDocument`, preview ringkasan isi backup + dialog konfirmasi eksplisit + tombol **"Backup Current Data First"** sebelum menimpa), serta integrasi tombol TopAppBar `btn_open_backup_export` dan `Routes.BACKUP_EXPORT` di `AppNavGraph`.
    - **Verifikasi penuh di Mac + Samsung Galaxy S23:** `testDebugUnitTest` (**39/39 lulus**), `assembleDebug` lulus, `connectedDebugAndroidTest` di `SM-S911B - 17` (**12/12 lulus** termasuk `AppDatabaseTest`, `BackupAndExportNavigationUiTest`, dan `BackupAndExportUiTest`), dan APK terpasang serta berjalan di Samsung S23.
  - **Catatan Push GitHub:** Kredensial GitHub tersimpan di internal **Android Studio**, sehingga setelah commit & tag lokal user menekan **`Cmd + Shift + K`** (centang *Push tags*) dari Android Studio.
  - **Milestone 8 selesai di branch `milestone/08-personalization-catalog`:**
    - Ditambahkan profil awal Vixion 3C1, metadata STNK/pajak/ban, reset profil yang menjaga motor lain, katalog oli beserta aset, pilihan oli, status pengingat oli 3-tier, pengingat STNK, dan UI Profile mengikuti referensi.
    - Room schema v2 menyediakan migrasi aditif v1→v2; backup diekspor sebagai JSON v2 dan validator tetap menerima backup M7 JSON v1.
    - Verifikasi lengkap lulus pada Samsung Galaxy S23 (`SM-S911B - 17`): `testDebugUnitTest`, `assembleDebug`, dan `connectedDebugAndroidTest`, termasuk migrasi database, initializer/reset, dan alur UI Profile.
    - Commit M8 `3e56e6d` telah di-merge `--no-ff` ke `main`, dan tag `milestone-8-verified` telah dibuat setelah seluruh verifikasi lulus.
  - **UX refresh pasca-M8 (mockup statis disetujui/dikunci, implementasi belum dimulai):**
    - Mockup `docs/mockups/garage-ux-refresh.html` menyelaraskan Garasi, Dashboard Vixion, Components, More, dan dialog konfirmasi servis.
    - Genio hanya placeholder non-interaktif sampai data seed tersedia; foto Genio dan foto produk oli bersih belum tersedia. Foto oli di mockup tidak memakai gambar ber-watermark.
    - Oil Filter Element ditampilkan dengan interval Manufacturer `10.000 km`; status tetap "riwayat belum dicatat" sampai ada baseline servis. Aturan Oil Filter Cleaning lama perlu dikeluarkan saat implementasi, tanpa menghapus riwayat pengguna.
    - Setelah review visual, FAB `+` pada mockup dikecilkan menjadi `56 px`.
    - Semua tombol dalam mockup bersifat statis. Implementasi aplikasi dimulai di M9A; M9B–M9D masih menunggu.
    - Mockup dikunci atas persetujuan user pada 2026-12-08; gunakan file tersebut sebagai acuan saat implementasi berikutnya.
  - **Perencanaan Milestone 9 (2026-12-08):**
    - Mockup dan blueprint M9 sudah masuk ke `main` sebelum branch kerja `milestone/09-ux-refresh` dibuat.
    - Sebelum setiap tahap implementasi, sebutkan daftar file konkret yang akan dibuat/diubah setelah inspeksi kode terkait.
  - **M9A selesai di branch `milestone/09-ux-refresh`:**
    - Garasi menampilkan kartu ringkas motor (foto Vixion, nama, plat, status Engine Oil dan Oil Filter); Genio tetap placeholder non-interaktif. FAB tambah motor berbentuk bulat.
    - Navigasi utama kini Garasi / Log History / More. Log History memilih motor lalu membuka riwayatnya; More menyediakan katalog/info, biaya, backup, pengingat, dan profil. Pengaturan bahasa dipindah dari Garasi ke More.
    - Tema aplikasi dikunci ke terang dengan permukaan putih. Tidak ada perubahan skema Room atau backup.
    - Verifikasi lulus di Galaxy S23: `testDebugUnitTest`, `assembleDebug`, dan `connectedDebugAndroidTest`.
  - **M9B selesai:** Dashboard motor memprioritaskan status, odometer, Engine Oil/Oil Filter, dan tekanan ban; aksi odometer utama dan aksi lain di menu. Detail komponen bisa dibuka secara ringkas; alur servis memungkinkan pengguna meninjau/mengoreksi odometer pada dialog sebelum menyimpan.
  - **M9C selesai:** Components ditampilkan sebagai kartu dua kolom; hanya kartu yang dipilih membuka rincian, dan memilih kartu lain menutup rincian sebelumnya. Log History memilih motor; More menyediakan katalog/info, biaya, backup/export, pengingat, profil, dan pengaturan bahasa. Filter status mendukung nama template `Oil Filter` maupun OEM `Oil Filter Element`.
  - **M9D selesai (aturan status saat M9, kemudian diganti M11-G):** `Oil Filter Cleaning` tidak dimasukkan seed baru dan disaring dari jadwal aktif tanpa menyentuh riwayat. Pada M9, status oli masih 3 tingkat dengan merah setelah 3.000 km/batas produk. Aturan oli terkini ada di bagian **M11-G** di bawah.
  - **Review visual & verifikasi akhir M9 (2026-12-08):** Garasi dan dashboard motor dibuka pada Samsung Galaxy S23 untuk memastikan permukaan putih, FAB/aksi hijau, hierarki status, kartu komponen dua kolom, dan layout scroll. `testDebugUnitTest`, `assembleDebug`, dan `connectedDebugAndroidTest` lulus pada `SM-S911B - 17`, termasuk tes komponen-expand/collapse, navigasi, migrasi Room v1→v2, dan restore backup JSON v1. APK terpasang dan dibuka pada perangkat. Tidak ada perubahan skema Room atau format backup.
  - **Follow-up keselarasan Dashboard Vixion:** Header menampilkan foto, nama motor, dan odometer; kartu Status memuat status utama, odometer, pesan ringkas, dan Update Odometer. Engine Oil dan Oil Filter ditata berdampingan dengan progres, status, aksi catat ganti, serta More; Components dibuka sebagai halaman terpisah. Riwayat, biaya, koreksi odometer, inspeksi, aturan custom, detail motor, edit, dan hapus tetap dapat diakses melalui menu. Nama model OEM `V-IXION` dikenali meski memakai tanda hubung agar batas oli pabrikan tetap 3.000 km. Target personal Oil Filter 4.000 km tetap terpisah dari interval maksimum aturan. Rincian/foto produk oli serta detail tekanan ban tetap tersembunyi sampai More dibuka. Tidak ada perubahan skema Room atau format Backup JSON. `testDebugUnitTest`, `assembleDebug`, dan `connectedDebugAndroidTest` lulus pada Galaxy S23; APK debug dipasang dan tampilan Dashboard/Components dibuka di perangkat.
  - **M10-A selesai di `milestone/10-polish`:** `MaintenanceRecordEntity.oilProductId` nullable ditambahkan tanpa foreign key; Room v3 memakai migrasi aditif 2→3 sehingga record lama tetap ada dengan oli `null`. Backup JSON v3 tetap menerima schema v1 dan v2. Penggantian Engine Oil menyimpan oli per catatan dan memperbarui `selectedOilProductId` dalam transaksi yang sama; inspeksi selalu menyimpan `null`. Dialog mencatat oli dan spesifikasi SAE/JASO, riwayat menampilkan nama oli, dan CSV menambah kolom `Oil`.
  - **Verifikasi penuh M10-A (2026-12-09):** `testDebugUnitTest` lulus pada run bersih, `assembleDebug` lulus, dan `connectedDebugAndroidTest` lulus **17/17 di Galaxy S23 (`SM-S911B - 17`)**, termasuk migrasi Room v2→v3 yang mempertahankan record lama serta UI test pemilih oli/riwayat. Assertion UI yang sebelumnya gagal karena elemen di luar viewport diperbaiki dengan `performScrollTo()`. Setelah tes, database beserta WAL/SHM dan preferensi dipulihkan dari backup lokal; APK debug dipasang dan `MainActivity` berhasil dibuka tanpa crash. Belum merge atau membuat tag.

---

## Peta & Status Milestone

| Milestone | Fokus | Status | Git Tag / Branch | Verifikasi |
|---|---|---|---|---|
| **M0** | Environment Setup (Android Studio, SDK, ADB, S23 & AVD) | **DONE** | — | `adb devices -l`, SDK `android-37.0` |
| **M1** | Kerangka Gradle/Kotlin/Compose, Tema M3, EN/ID Strings, Smoke Tests | **DONE** | `milestone-1-verified` (`main`) | `testDebugUnitTest`, `assembleDebug`, `connectedDebugAndroidTest` (S23) |
| **M2** | Skema Database Lokal (Room + KSP), Model Domain & Audit Odometer | **DONE** | `milestone-2-verified` (`main`) | `testDebugUnitTest` (7/7), `assembleDebug`, `connectedDebugAndroidTest` (3/3 di S23) |
| **M3** | Mesin Jadwal (M3A) + `MaintenanceRepository` Replacement vs Inspection (M3B) | **DONE** | `milestone-3-verified` (`main`) | `testDebugUnitTest` (21/21), `assembleDebug`, `connectedDebugAndroidTest` (4/4 di S23) |
| **M4** | Manajemen Motor, Preset Vixion (`GENERIC`) + Template Generik, Input/Koreksi Odometer UI, Switcher EN/ID | **DONE** | `milestone-4-verified` (`main`) | `testDebugUnitTest` (26/26), `assembleDebug`, `connectedDebugAndroidTest` (5/5 di S23) |
| **M5** | Penggantian, Inspeksi (`Good`/`Needs Attention`/`Replace Required`), Riwayat, Custom Rule & Expense Tracking (IDR) | **DONE** | `milestone-5-verified` (`main`) | `testDebugUnitTest` (29/29), `assembleDebug`, `connectedDebugAndroidTest` (6/6 di S23) |
| **M6** | Notifikasi Jarak & Waktu (`WorkManager` + `NotificationManager`) & Pengingat Odometer | **DONE** | `milestone-6-verified` (`main`) | `testDebugUnitTest` (**32/32**), `assembleDebug`, `connectedDebugAndroidTest` (**9/9** di S23) |
| **M7** | Backup JSON Penuh, Restore Tervalidasi (konfirmasi + backup sebelum timpa, tanpa auto-merge) & Ekspor CSV | **DONE** | `milestone-7-verified` (`main`) | `testDebugUnitTest` (**39/39**), `assembleDebug`, `connectedDebugAndroidTest` (**12/12** di S23) |
| **M8** | **Personalization & Catalog Pack** (Pre-seeded Vixion `3C1` 2010 + Reset Trial, STNK/Ban, Oil Database, Icon/Gambar, UI Referensi) | **DONE** | `milestone/08-personalization-catalog` → `milestone-8-verified` (`main`) | `testDebugUnitTest`, `assembleDebug`, `connectedDebugAndroidTest` lulus di S23; migrasi Room v1→v2 dan kompatibilitas JSON v1 teruji |
| **M9** | **Post-M8 UX Refresh** (Garasi, Dashboard motor, Components, Log History, More) | **DONE** | `milestone/09-ux-refresh` → `main` → `milestone-9-verified` | Gerbang penuh M9 lulus: `testDebugUnitTest`, `assembleDebug`, `connectedDebugAndroidTest` di S23 |
| **M10-A** | Pencatatan oli per penggantian, riwayat servis, ekspor CSV; Room/Backup v3 | **DONE** | `milestone/10-polish` | Gerbang penuh lulus: `testDebugUnitTest`, `assembleDebug`, `connectedDebugAndroidTest` (**17/17 di S23**); migrasi v2→v3 dan pemilih oli teruji |
| **M11** | Correctness: inspeksi, status oli, UI Components/More, STNK, aset | **DONE** | `milestone/11-correctness` → `main` | Gerbang penuh lulus: unit, build, connected tests (**20/20 di S23**) |
| **M12** | Multi-model, katalog oli per kategori, ban per posisi, plat & STNK | **DONE** | `milestone/12-design` → `main`, `milestone-12-verified` | Unit tests lulus; `connectedDebugAndroidTest` **25/25 di S23** setelah satu retry untuk assertion viewport; `installDebug` lulus |
| **M13** | Ban per posisi, katalog ban, pencatatan ganti/tekanan, status dashboard | **DONE** | `milestone/13-tires` → `main`, `milestone-13-verified` | `testDebugUnitTest`, `assembleDebug`, `connectedDebugAndroidTest` (**29/29 di S23** setelah satu retry), `installDebug` dan peluncuran aplikasi lulus |
| **M14** | Koreksi dashboard/masukan DOT, katalog ban Profil, spesifikasi komponen, tekanan Vixion | **DONE** | `milestone/14-specs` → `main`, `milestone-14-verified` | `testDebugUnitTest` lulus tiap tahap; `assembleDebug`; `connectedDebugAndroidTest` **32/32 di S23** setelah satu retry; `installDebug` lulus |
| **M15** | Pencocokan spesifikasi, onboarding Honda Genio, seed profil Genio satu kali, klarifikasi odometer Vixion | **DONE** | `milestone/15-genio` → `main`, `milestone-15-verified` | `testDebugUnitTest`, `assembleDebug`, `connectedDebugAndroidTest` **34/34 di Pixel8_API36**; tanpa Galaxy S23 |
| **M16** | Pemulihan seed Genio, katalog gambar, target oli Genio 2.000 km, teks Tire Pressure, chip komponen sekunder per model | **DONE** | `milestone/16-polish` → `main`, `milestone-16-verified` | `M8PersonalizationUiTest` lulus; `connectedDebugAndroidTest` **36/36 di Pixel8_API36**; tanpa Galaxy S23 |

---

## M15 — Onboarding Honda Genio

| Tahap | Hasil | Commit |
|---|---|---|
| Tahap 1 | Pencocokan template komponen memakai model, nama komponen, dan jenis aktivitas; tes busi Vixion membuktikan spesifikasi tidak bergantung pada format referensi. | `78eca38` |
| Tahap 2 | Onboarding Genio, penyalinan template dengan baseline kosong, data ban per posisi tanpa baseline pemasangan, katalog ban dugaan, pilihan oli mesin, dan foto berdasarkan model. | `3e68629` |
| Tahap 3 | HANDOVER menjelaskan speedometer Vixion pengganti dan baseline 0 km yang disengaja pemilik. | `2f91b2a` |
| Revisi Tahap 1 | Menghapus `performScrollTo()` dari aksi tombol koreksi odometer pada dialog yang tidak memiliki parent scroll. | `f2938dc` |
| Revisi Tahap 2 | Menanam profil Genio owner-approved sekali melalui repository onboarding M15; penanda persisten `genio_seeded`; tes unit idempotensi dan integrasi database. Tidak ada perubahan skema/backup. | `7f927bd` |

**Verifikasi M15**
- `testDebugUnitTest` lulus setelah Tahap 1 dan Tahap 2; `compileDebugAndroidTestKotlin` lulus. `assembleDebug` lulus.
- `connectedDebugAndroidTest` lulus **34/34** pada `Pixel8_API36` (`emulator-5554`); `adb devices -l` hanya menampilkan emulator. Galaxy S23 tidak digunakan.
- Kegagalan sebelumnya pada tombol koreksi diselesaikan dengan menghapus `performScrollTo()` dari dialog yang tidak scrollable. Tidak ada kegagalan ADB/DDMLib pada run akhir.
- Seed Genio memakai factory dari `M8SeedCatalog` dan `GarageRepository.addMotorcycleWithPreset`, dengan odometer 0, riwayat servis tidak diketahui, baseline aturan dan odometer pemasangan ban kosong. Tes memastikan tidak ada duplikasi, penimpaan, atau penanaman ulang setelah penghapusan.
- **Belum diverifikasi:** review visual manual menyeluruh pada perangkat. Tidak ada perubahan skema Room atau format backup; schema tetap v4.
- **Batasan persistensi:** schema v4 tidak menyediakan pilihan oli final drive per motor; seed hanya menyimpan oli mesin terpilih.
- M15 di-merge tanpa fast-forward ke `main` pada commit `a380ddb`; tag lokal `milestone-15-verified` menunjuk commit merge tersebut. Branch belum di-push.

---

## M16 — Polish dan Komponen Sekunder per Model (2026-12-11)

| Pekerjaan | Hasil | Commit |
|---|---|---|
| Restore & seed Genio | Setelah restore, Genio ditanam bila tidak ada di backup; seed tidak menggandakan motor yang dipulihkan dan tidak menanam ulang setelah penghapusan manual. | `5cb7bf6` |
| Katalog & target oli | Gambar katalog oli dan ban Federal Genio dipetakan; target personal oli Genio menjadi `2.000 km`; teks status Tire Pressure tidak mengulang pesan unknown baseline. | `1cb4d12`, `66fc350`, `5f7c7f7` |
| Chip komponen sekunder | Garasi/dashboard mengambil komponen kedua dari template model: Vixion menampilkan Oil Filter Element dan Genio Final Drive Oil. Untuk motor legacy tanpa `modelId`, fallback Oil Filter hanya berlaku bila aturan tersebut tersedia. | `6b92836`, `ccaeded` |
| Perbaikan tes UI | Finder badge Genio memakai `useUnmergedTree = true`; assertion Vixion dan Genio tetap membuktikan nama komponen masing-masing. | `e16844a` |

**Verifikasi M16**
- `M8PersonalizationUiTest` lulus pada Pixel8_API36 setelah koreksi finder semantics.
- Run penuh `connectedDebugAndroidTest` lulus **36/36** pada `Pixel8_API36` (`emulator-5554`); tidak ada perangkat lain yang terhubung dan Galaxy S23 tidak digunakan.
- Tidak ada perubahan skema Room atau format backup. Branch lokal di-merge tanpa fast-forward ke `main`; tag lokal `milestone-16-verified` dibuat setelah gerbang lulus. Branch belum di-push.

---

## Keputusan M10-A — Skema Oli per Servis

- Room dinaikkan ke versi **3**. `maintenance_records.oilProductId` berupa `TEXT` nullable tanpa foreign key; `MIGRATION_2_3` hanya menambahkan kolom tersebut. Record lama tidak dihapus atau diubah dan akan memiliki `oilProductId = null`.
- Backup JSON dinaikkan ke schema **3**. `oilProductId` nullable dengan nilai default `null`; validator menerima schema 1–3, menolak ID oli blank, dan tidak mewajibkan ID ada dalam katalog.
- Penggantian Engine Oil mencatat pilihan oli pada record dan memperbarui oli terpilih motor secara atomik. Inspeksi tidak mencatat oli. Riwayat lama tanpa oli tetap ditampilkan normal.
- Gerbang M10-A lulus pada 2026-12-09: `testDebugUnitTest`, `assembleDebug`, dan `connectedDebugAndroidTest` (**17/17 di Galaxy S23**). Implementasi ada pada commit `c6f8bbf`; perbaikan penggantian Engine Oil dengan `oilProductId = null` ada pada `f256427`.

## Aturan Status Oli M11-G

- Status akhir mengambil kondisi terburuk dari jarak dan waktu: `Good` sebelum ambang personal; `Need Change` mulai ambang personal sampai interval pabrikan; `Need Attention` setelah interval pabrikan sampai batas oli; `Overdue` setelah batas oli terlewati. Untuk Vixion, sumber interval pabrikan adalah manual `3C1-F8199-B3` (`3.000 km`), sedangkan target personal `2.000 km` bukan rekomendasi pabrikan.
- Batas oli ialah batas merek hanya bila sumbernya terbukti; jika tidak, gunakan batas bawah generik menurut jenis oli: semi-sintetik `5.000 km / 120 hari`, full-sintetik `10.000 km / 180 hari`. Tidak ada batas merek yang telah diverifikasi di katalog saat ini, sehingga `oilMaxKm` produk seed bernilai `null`.
- Status waktu menjadi `Need Attention` saat memasuki jendela 14 hari sebelum batas generik dan `Overdue` setelah batas hari itu terlewati. Jika salah satu sumbu melewati ambang yang lebih berat, status akhir mengikuti sumbu tersebut. Baseline yang tidak diketahui tetap `Unknown Baseline` kecuali sumbu lain sudah menunjukkan kebutuhan/risiko yang diketahui.
- Batas produk lebih ketat daripada interval pabrikan menjadi batas merah yang berlaku. M11-G tidak mengubah Room schema atau format backup.

## M11 — Correctness (2026-12-10)

| Item | Status dan hasil | Commit |
|---|---|---|
| M11-A | DONE — inspeksi hanya mengatur ulang baseline inspeksi yang cocok; catatan historis yang lebih lama tidak mengubah baseline terbaru. | `59f6bd2` |
| M11-G | DONE — status oli 4 tingkat, ambang jarak/waktu dan sumber interval diperbarui; aturan lama merah setelah 3.000 km diganti. | `8c33d24` |
| M11-B | DONE — nama komponen pada aturan terkait tidak dapat diedit dari dialog Log. | `6883c26` |
| M11-C | DONE — kartu Components dalam satu baris memiliki tinggi seimbang dan nama panjang dibatasi. | `6b49a0a` |
| M11-D | DONE — More menjadi Less/Tutup ketika panel terbuka dan jarak ganda dihapus. | `6cef82f` |
| M11-E | DONE — 11 aset aktif dan ilustrasi Genio memakai WebP 512×512; PNG sumber besar dibersihkan, referensi dokumentasi diperbarui, dan instalasi S23 dicatat. | `5015fc2` |
| M11-F | IMPLEMENTASI DONE — strip peringatan STNK 30 hari, dialog tanggal ISO dengan default tanggal lama + 5 tahun, dan tombol permanen di Profil. Tes UI kemudian diperbaiki setelah assertion awal mencakup label TextField. | `b9a72ad`, koreksi tes `18bc3ac` |

**Verifikasi M11**
- `testDebugUnitTest` lulus untuk setiap item. Run pertama saat M11-F tertahan oleh snapshot incremental KSP; pengulangan dengan `-Pkotlin.incremental=false -Pksp.incremental=false` lulus. Setelah koreksi assertion UI, unit test dan kompilasi `compileDebugAndroidTestKotlin` juga lulus.
- `assembleDebug` lulus. Pada run terdahulu, connected test sempat 19/20 karena assertion prefill tanggal; assertion diperbaiki pada `18bc3ac`.
- `connectedDebugAndroidTest` kemudian dijalankan **satu kali** sesuai permintaan di Galaxy S23 `SM-S911B - 17` (`RRCW304F2YW`): **20/20 lulus**, tanpa failure atau error ADB/DDMLib.
- M10 telah diverifikasi sebelumnya: `testDebugUnitTest`, `assembleDebug`, dan `connectedDebugAndroidTest` **17/17** di Galaxy S23. Run integrasi terbaru untuk M11 juga meliputi alur M10 dan lulus 20/20.
- `installDebug` berhasil pada Galaxy S23 setelah instrumentation; APK: `app/build/outputs/apk/debug/app-debug.apk` (21,619,956 byte).
- **Belum diverifikasi:** review visual manual menyeluruh seluruh layar. Tidak ada emulator yang digunakan. Tidak ada perubahan skema Room atau format backup pada M11.

---

## M12 — Model dan Masa Berlaku Plat (2026-12-10)

| Tahap | Hasil | Commit |
|---|---|---|
| Tahap 0 | Dokumen desain M12 diperbarui: interval dan target oli per model, template Genio, tekanan ban bertingkat beban, dan status ban Genio dugaan FT 293. | `7b83745` |
| M12-A | Room v4, migrasi 3→4, tabel model/template/compatibility/tekanan ban, `modelId`, tanggal plat, dan DOT/odometer ban per posisi; migrasi instrumentation tersedia. | `a740276` |
| M12-B | Backup JSON v4, validator/serializer/CSV dan kompatibilitas fixture v1–v3. | `4dc5f56` |
| M12-C | Katalog oli ENGINE/FINAL_DRIVE, kompatibilitas dan status verifikasi per model, seed model/template idempotent, target/interval oli per model. | `5e49809` |
| M12-D | Form model, pilihan oli per model/kategori di Profil dan servis, label STNK, input plat `MM.YY` yang disimpan sebagai akhir bulan ISO, peringatan dashboard, tombol Update plat, dan notifikasi terpisah STNK/plat. | `c9ab60c` |
| Test follow-up | Memperbarui assertion UI untuk label dropdown baru, menunggu persistensi asinkron, dan scroll ke field plat sebelum assertion. | `aeea587`, `1b88c4f` |
| Perbaikan oli Genio | Template Engine Oil memakai batas pabrikan jarak 4.000 km saja; sumbu waktu umum tetap berasal dari tipe oli pada evaluator. | `6fb0ddb` |

**Verifikasi M12**
- `testDebugUnitTest` lulus setelah koreksi template Genio. `compileDebugAndroidTestKotlin` lulus setelah tes UI diperbarui.
- Galaxy S23 terdeteksi sebagai `SM-S911B - 17` (`RRCW304F2YW`). Connected run pertama mendapat **24/25**; satu tes gagal karena field plat berada di bawah viewport. Setelah assertion tes diperbaiki dengan `performScrollTo()`, satu retry yang diizinkan lulus **25/25**. Tidak ada masalah ADB/DDMLib.
- Seluruh 9 tes `AppDatabaseTest` lulus, termasuk migrasi Room v3→v4. `installDebug` berhasil di Galaxy S23 setelah instrumentation.
- APK: `app/build/outputs/apk/debug/app-debug.apk`.
- **Belum diverifikasi:** review visual manual semua layar dan pemeriksaan notifikasi secara langsung pada perangkat.
- M12 digabung ke `main` dengan `--no-ff` pada commit `456cdc3`; tag lokal `milestone-12-verified` dibuat setelah pembaruan catatan ini. Branch belum di-push.

---

## M13 — Pemantauan Ban dan Tekanan (2026-12-10)

| Tahap | Hasil | Commit |
|---|---|---|
| Tahap 1 | Aturan Tires dan Tire Pressure dipisah; jarak ban 10.000 km (Custom), umur DOT 5 tahun (Generic), dan tekanan 1.000 km (Custom). Riwayat aturan gabungan tetap dipertahankan. | `4ceb446` |
| Tahap 2 | Katalog ban terpisah dari oli; Pirelli Diablo Rosso Sport untuk Vixion dan Federal FT 293 untuk Genio (dugaan, belum dikonfirmasi), tanpa mengarang spesifikasi. | `6c1a9e2` |
| Tahap 3 | Dialog pencatatan ganti ban (posisi, katalog/manual, DOT, odometer) dan tekanan; pembaruan ban serta baseline dilakukan melalui repository. | `fadf533` |
| Tahap 4 | Profil dapat mengedit DOT depan/belakang secara terpisah; Dashboard menampilkan kartu Tires dan Tire Pressure terpisah dengan sumber jadwal dan spesifikasi tekanan model. | `5862d4d` |
| Perbaikan verifikasi | Assertion seed/template diperbarui dan tes UI men-scroll ke elemen lazy-list sebelum interaksi/assertion. | `b4ace20` |

**Verifikasi M13**
- `testDebugUnitTest` lulus setelah setiap tahap; `compileDebugAndroidTestKotlin` lulus untuk tes instrumentation yang ditambahkan dan diperbarui.
- `assembleDebug` lulus. `connectedDebugAndroidTest` pertama gagal pada 5 assertion/test setup yang tidak mengikuti jumlah template M13 dan konten di viewport; setelah tes diperbaiki, satu retry di Galaxy S23 `SM-S911B - 17` (`RRCW304F2YW`) lulus **29/29**. Tidak ada perubahan skema Room atau format backup; database tetap v4.
- `installDebug` berhasil di Galaxy S23 dan `MainActivity` berhasil diluncurkan. APK: `app/build/outputs/apk/debug/app-debug.apk` (**21.827.708 byte**).
- **Belum diverifikasi:** review visual manual menyeluruh pada perangkat dan pemeriksaan interaksi pengguna secara manual. Backup JSON yang dibuat pemilik tidak dipulihkan setelah instrumentation; pastikan data yang diinginkan dipulihkan dari backup jika diperlukan.
- M13 di-merge tanpa fast-forward ke `main` pada commit `1c4a324`; tag lokal `milestone-13-verified` menunjuk merge commit tersebut. Branch belum di-push.

---

## M14 — Koreksi Ban dan Spesifikasi Komponen (2026-12-11)

| Tahap | Hasil | Commit |
|---|---|---|
| Tahap 1 | Kartu Tires dihapus dari dashboard; strip peringatan ramping hanya muncul untuk `DUE_SOON`/`OVERDUE`, kartu Tire Pressure tetap. Tires tersedia di Components dan Profil dengan tombol log langsung. Katalog ban terpisah di Profil hanya menampilkan produk untuk model yang dimiliki; Federal FT 293 tetap ditandai dugaan. Input DOT menerima `WWYY`, `WW/YY`, `WW-YY`, dan `WW/YYYY`, keyboard angka, minggu 1–53/tahun 20YY. | `650aa7a` |
| Tahap 2 | Spesifikasi bersumber manual diisi untuk template Engine Oil dan Spark Plug Vixion serta oli mesin, saringan kasa, oli final drive, minyak rem, V-belt, filter udara, dan busi Genio. Panel komponen menampilkan baris Spesifikasi dan referensi sumber hanya jika nilainya tersedia. | `d84056f` |
| Tahap 3 | Tekanan belakang Vixion rentang beban 90–110 kg dikoreksi dari 228 ke **225 kPa (33 psi)**, sesuai manual; nilai database dan UI diuji. | `8c2b294` |
| Perbaikan verifikasi | Tombol log ban dipindah setelah pemilih oli agar pemilih tetap dapat diakses; assertion UI katalog dan sumber spesifikasi distabilkan. | `d51be06` |

**Verifikasi M14**
- `testDebugUnitTest` lulus setelah masing-masing dari tiga tahap; `compileDebugAndroidTestKotlin` lulus.
- `assembleDebug` lulus. Connected run pertama mendapatkan **29/32** karena tiga assertion UI (viewport pemilih oli, pencarian item katalog, dan asumsi jumlah node sumber). Setelah perbaikan tersebut, satu retry yang diizinkan di Galaxy S23 `SM-S911B - 17` (`RRCW304F2YW`) lulus **32/32**.
- `installDebug` berhasil di Galaxy S23. APK: `app/build/outputs/apk/debug/app-debug.apk`. Tidak ada perubahan skema Room atau format backup; schema tetap v4.
- **Belum diverifikasi:** review visual manual menyeluruh pada perangkat. Backup JSON baru yang dibuat pemilik tidak dipulihkan setelah instrumentation; restore dari backup bila data uji menggantikan data yang ingin dipakai.
- M14 di-merge tanpa fast-forward ke `main` pada commit `6cb2eb6`; tag lokal `milestone-14-verified` menunjuk merge commit tersebut. Branch belum di-push.

---

## Checkpoint Prototipe v1 (2026-12-09)

**Branch kerja:** `milestone/10-polish`. Checkpoint ini ditandai lokal sebagai `v1-prototype-checkpoint`; push dilakukan user melalui Android Studio.

### Selesai
- **M10-A:** oli per catatan penggantian, Room/Backup v3, riwayat/CSV; `c6f8bbf`.
- **Perbaikan oli null:** `selectedOilProductId` tidak terhapus saat penggantian tanpa `oilProductId`; `f256427`.
- **Poin 3 — panel More:** kartu Engine Oil/Oil Filter tetap ringkas dan detail dibuka pada satu panel full-width di bawah baris kartu; tes UI pernah lulus dalam instrumentation sebelumnya. Commit `54290d8`.
- **Poin 2 — palet:** primary `#2E2A26`, background `#F4F2EC`, surface putih, outline `#C0BDB1`, aksen `#D9622B`; token status OK/Due/Overdue tetap terpisah. Shade teks aksen `#963D1B` memiliki rasio kontras `7.05:1` terhadap putih. Commit `c5bc473`.
- **Aset chibi (M11-E):** 11 aset aktif di `drawable-nodpi` berformat WebP 512×512; ilustrasi Genio yang belum dipakai disimpan kecil di dokumentasi. Semua 12 PNG sumber besar dihapus, tidak ada resource duplikat.
- **APK debug M10 terpasang dan dibuka di Galaxy S23** pada 2026-12-09 (`RRCW304F2YW`); `installDebug` berhasil. APK: `app/build/outputs/apk/debug/app-debug.apk`.
- Sesudah migrasi aset, `testDebugUnitTest` dan `assembleDebug` lulus. APK dibangun di `app/build/outputs/apk/debug/app-debug.apk`.

### Belum diverifikasi
- `connectedDebugAndroidTest` setelah Poin 2 dan aset PNG baru belum lulus/terverifikasi. Percobaan emulator sebelumnya terhenti karena error ADB/DDMLib (`ShellCommandUnresponsiveException` dan `UnsupportedOperationException` pada pemfilteran serial perangkat).
- Review visual menyeluruh pada Garage, Dashboard motor, dan More setelah palet serta aset baru belum dilakukan.
- Instrumentation untuk Poin 2 dan aset baru masih perlu dijalankan ketika lingkungan emulator kembali stabil.

### Langkah berikutnya
1. Pasang APK debug ke Galaxy S23 dengan `installDebug`, lalu catat hasil pemasangan dan lokasi APK.
2. Setelah ada lingkungan uji yang stabil dan persetujuan user, jalankan instrumentation khusus di emulator; jangan memakai S23 untuk tes yang membersihkan database.
3. Review visual Garage, Dashboard motor, dan More pada perangkat, lalu catat hasilnya di checkpoint.
4. User melakukan push branch dan tag dari Android Studio; jangan merge ke `main` sebelum verifikasi lanjutan disepakati.

---

## Environment & Perintah Verifikasi (Mac Apple Silicon)

- **Android Studio:** `/Applications/Android Studio.app` (`2026.2`)
- **Java / JDK (JBR bawaan Android Studio):** `/Applications/Android Studio.app/Contents/jbr/Contents/Home` (`OpenJDK 25.0.4.1`)
- **Android SDK:** `/Users/yanwei/Library/Android/sdk`
- **Target Fisik:** Samsung Galaxy S23 (`SM_S911B`, Android 17 / API 37, `arm64-v8a`, serial `RRCW304F2YW`)
- **Emulator Cadangan:** `Medium_Phone_API_37.0` (`arm64-v8a`)
- **Stack Build Terkunci (`gradle/libs.versions.toml`):**
  - Gradle Wrapper: `9.6.0` (`gradle/gradle-daemon-jvm.properties` `toolchainVersion=25`)
  - Android Gradle Plugin (AGP): `9.5.2` (built-in Kotlin `2.4.0`), KSP `2.3.15`
  - Room: `2.8.5` (`room-runtime`, `room-ktx`, `room-compiler`, `room-testing`)
  - WorkManager: `2.12.0` (`work-runtime-ktx`, `work-testing`)
  - Compose BOM: `2026.02.01`, Navigation Compose `2.10.2`, Lifecycle `2.11.1`, AppCompat `1.8.0`
  - `minSdk = 26`, `compileSdk = 37`, `targetSdk = 37`
  - Kotlinx Serialization JSON: `1.13.0` (`org.jetbrains.kotlin.plugin.serialization` `2.4.0`)
  - Coroutines Test: `1.9.0`, AndroidX Test JUnit `1.3.0`, Espresso `3.7.0`
- **Perintah Verifikasi Wajib (Terminal Mac):**
  ```bash
  /Users/yanwei/Library/Android/sdk/platform-tools/adb devices -l
  JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew testDebugUnitTest
  JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew assembleDebug
  JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew connectedDebugAndroidTest
  ```

---

## Blueprint Detail Milestone 7 (Backup JSON Penuh, Restore Tervalidasi & Ekspor CSV)

### 0. Langkah Git Awal
```bash
git checkout main
git checkout -b milestone/07-backup-csv
```
*(Sebutkan daftar file yang akan dibuat/diubah ke user sebelum mengedit kode.)*

### 1. Fitur & Aturan Wajib Milestone 7
1. **Dependencies (`libs.versions.toml`, `build.gradle.kts`, `app/build.gradle.kts`):**
   - Tambah plugin `org.jetbrains.kotlin.plugin.serialization` (`2.4.0`) + `org.jetbrains.kotlinx:kotlinx-serialization-json` (cek versi kompatibel di Maven Central untuk Kotlin `2.4.0`).
2. **Full JSON Backup & Validated Restore (`data/backup/`):**
   - Model `AppBackupSnapshot` (`schemaVersion = 1`, `exportedAtEpochMillis`, `motorcycles`, `odometerEntries`, `maintenanceRules`, `maintenanceRecords`, `expenses`, `reminderSettings`).
   - **Validasi Restore Ketat (`BackupValidator`):**
     - Tolak JSON rusak, `schemaVersion` tidak didukung, ID referensi yatim (*broken foreign keys*: entry/rule/record/expense yang menunjuk `motorcycleId` yang tidak ada di `motorcycles`), odometer negatif, atau rule `MANUFACTURER` tanpa `sourceReference`.
   - **Aturan Bisnis Restore (`BackupRepository`):**
     - **TIDAK boleh** auto-merge dengan data aktif!
     - Di UI, sebelum restore dieksekusi: tampilkan ringkasan isi backup (jumlah motor, catatan, biaya) + **dialog konfirmasi eksplisit**, serta **tawarkan tombol/opsi "Backup Data Saat Ini Dulu"** (*export current JSON before replacing*) sebelum menimpa seluruh database dalam satu transaksi Room (`clearAll` + insert terurut agar PK/FK tetap konsisten!).
3. **Ekspor CSV (`data/export/CsvReportExporter.kt`):**
   - Menghasilkan file CSV rapi untuk laporan perawatan & pengeluaran IDR (kolom tanggal, motor, aktivitas/kategori, komponen/judul, odometer km, hasil inspeksi, biaya IDR, catatan) dengan escaping RFC-4180 (koma/tanda kutip/newline).
4. **UI & Penyimpanan File Aman (`Storage Access Framework`):**
   - Tambah menu/layar **Backup & Export** (dapat diakses dari ikon/menu di Dashboard atau dari layar Settings bersama Reminders).
   - Gunakan `ActivityResultContracts.CreateDocument("application/json")`, `OpenDocument()`, dan `CreateDocument("text/csv")` agar bebas dari kerumitan runtime storage permission.
5. **Pengujian M7:**
   - Unit test `BackupSerializerAndValidatorTest` (round-trip JSON, tolak JSON rusak/versi salah/broken FK/manufacturer tanpa referensi, replace penuh tanpa auto-merge) + `CsvReportExporterTest` (escaping koma/kutip & format IDR).
   - Instrumentation test Room + Compose UI test alur Backup/Restore/CSV.

---

## Blueprint Milestone 8 (Post-MVP — Personalization & Catalog Pack)

### M8A — Data Foundation, Vixion `3C1` Pre-Seed, Oil Database & Aturan Oli (Aturan Awal M8)
1. **My-Bike First & Pre-seeded Vixion (`3C1 V-IXION 150` 2010):**
   - Profil awal Yamaha `3C1 V-IXION 150` (2010, Merah, Nopol `B 3515 TDL`, Odometer awal `~100.000 km` yang mudah diubah user saat merapikan data, STNK s/d `02-08-2027`, Pajak `Rp 233.000`, ban terpasang **Pirelli Diablo Rosso Sport** Depan `90/80-17` / Belakang `130/70-17` dengan catatan max belakang `110/70-17` dan OEM resmi `2,75-17 41P` / `90/90-17M/C 49P`) + foto WebP `bike_vixion_b3515tdl.webp` + jadwal resmi `Manufacturer` dari `3C1-F8199-B3`.
   - Tombol **"Reset ke Profil Awal Vixion"** untuk *trial error*, tetap mempertahankan `+ Tambah Motor` (untuk Genio nanti).
2. **Data STNK/Pajak, Ban & Migrasi Room v1→v2 / JSON v1→v2:**
   - Field STNK, pajak, ban depan/belakang (merek, ukuran, tahun produksi bila diketahui), serta pengingat tahunan STNK via `NotificationManager` M6; backup JSON `schemaVersion = 2` tetap kompatibel mundur untuk file M7 `schemaVersion = 1`.
3. **Oil Database (`oil_products`) & Logika Peringatan Oli (Aturan Awal M8):**
   - Katalog 9 oli tervalidasi + foto kemasan (lihat [M8_SEED_CATALOG_AND_MANUAL.md](docs/M8_SEED_CATALOG_AND_MANUAL.md)), spesifikasi `SAE`, `Base Oil`, `API`, `JASO` (`MA`/`MA2`/`MB` + peringatan kopling basah).
   - Aturan status oli yang berlaku sekarang adalah 4 tingkat dan sumbu jarak + waktu sesuai bagian **M11-G**; aturan M8/M9 3 tingkat sudah superseded. `oilMaxKm` hanya boleh berisi batas yang benar-benar diterbitkan merek, bukan placeholder.

### M8B — Visual Redesign (UI Referensi) & Icon/Aset Komponen
1. **Layout Referensi (`docs/assets/m8_seed/ui_reference_concept.jpg`):**
   - Hero Card odometer + foto motor + bar indeks perhatian (`Optimal` → `Normal` → `Critical`) + pesan status deterministik lokal; Grid 2 kolom **Engine Oil** & **Front Tire** + Wide Card **Rear Tire** (`Diablo Rosso Sport`); List komponen bergambar + thumbnail botol oli & ban; Bottom Navigation 4 tab (`Components`, `Expenses`, `Services`, `Profile`).
2. **Vector Icon & Aset Visual:**
   - Vector icon komponen + siluet motor (`Naked`, `Matic`, `Sport`), gambar botol 9 oli & ban `Diablo Rosso Sport` (aset foto produk dan motor dikonversi ke WebP 512×512 untuk kompatibilitas `minSdk = 26`; PNG sumber besar dibersihkan di M11-E).

---

## Blueprint Milestone 9 (Post-M8 — UX Refresh)

**Tujuan:** sederhanakan UX aplikasi yang sudah berjalan sesuai mockup terkunci di `docs/mockups/garage-ux-refresh.html`; informasi penting tetap mudah dilihat, sedangkan detail, katalog, expenses, dan fungsi sekunder tetap tersedia di tempat yang lebih tepat.

### Prinsip, keputusan, dan batas lingkup
- Tema dominan putih; status tetap memiliki label teks selain warna. Gunakan pola komponen dan bahasa visual yang konsisten.
- **Garasi** adalah halaman depan: foto, nama motor, plat, status Engine Oil, dan status Oil Filter. Tambah motor memakai FAB bulat ukuran `56 px`.
- **Dashboard motor** memprioritaskan status keseluruhan, odometer, Engine Oil, Oil Filter, dan tekanan ban. Detail spek/foto produk oli serta penjelasan sumber berada di More/detail.
- **Components** menampilkan kartu-kartu persegi untuk komponen lain (termasuk ban dan coolant). **Log History** adalah navigasi utama; **More** menjadi tempat katalog/info ban, Expenses, Backup & Export, dan pengingat.
- Genio tetap placeholder statis/non-interaktif sampai profil dan seed datanya disiapkan. Jangan membuat data atau status servis fiktif.
- Jangan memakai atau menghapus watermark dari aset pihak lain. Bila foto produk bersih/berizin belum tersedia, gunakan placeholder.
- Tekanan `29/33 psi` yang tampil di mockup tidak boleh dinyatakan sebagai rekomendasi resmi khusus untuk kombinasi beban pengguna; tampilkan sumber dan caveat yang sudah dicatat di dokumentasi manual.
- Aturan Engine Oil M11-G: hijau sebelum target personal `2.000 km`, kuning mulai target sampai interval pabrikan `3.000 km`, oranye setelah interval pabrikan hingga batas oli, lalu merah hanya setelah batas oli terlewati. Batas oli ialah batas merek yang bersumber atau batas generik menurut jenis oli; status waktu turut mengevaluasi 120 hari semi-sintetik / 180 hari full-sintetik. Kasus batas wajib dites.
- Oil Filter: pisahkan kebiasaan personal pengguna (ganti tiap dua kali ganti oli atau sekitar `4.000 km`) dari jadwal resmi `Oil Filter Element` `10.000 km`. Jangan menyebut `4.000 km` sebagai rekomendasi pabrikan; UI harus mengomunikasikan interval personal dan batas/jadwal pabrikan tanpa mencampur sumber.
- Keluarkan `Oil Filter Cleaning` dari pengalaman aktif/default seed sesuai keputusan produk, **tanpa menghapus maintenance history atau data pengguna yang sudah tersimpan**. Pertahankan riwayat yang tak diketahui sebagai tak diketahui.
- Tidak merencanakan perubahan skema Room atau versi backup JSON. Jika inspeksi implementasi membuktikan perubahan skema diperlukan, hentikan bagian itu untuk meninjau dampak migrasi/backup sebelum mengubahnya.

### Tahapan implementasi
| Tahap | Fokus | Hasil yang bisa diuji | Status |
|---|---|---|---|
| **M9A** | Navigasi & Garasi | Navigasi utama Garasi / Log History / More; kartu motor ringkas; FAB tambah motor; placeholder Genio non-interaktif; status yang benar untuk data tanpa baseline | **DONE** |
| **M9B** | Dashboard motor & servis utama | Odometer/status utama; Engine Oil/Oil Filter dan tekanan ban; aksi sekunder di menu; odometer ditinjau sebelum menyimpan servis | **DONE** |
| **M9C** | Components, Log History & More | Kartu komponen dua kolom dengan detail satu-panel; Log History dan menu More terhubung ke histori, katalog/info, Expenses, Backup & Export, pengingat, profil, dan bahasa | **DONE** |
| **M9D** | Konsistensi, data & verifikasi akhir | Oil Filter Cleaning dibersihkan dari alur aktif tanpa menghapus riwayat; status/sumber dan EN/ID diaudit; tes regresi dan verifikasi Galaxy S23 lulus | **DONE** |

### Kriteria selesai M9
1. Alur dan isi layar cocok dengan mockup terkunci; halaman utama tidak kembali penuh detail atau menu yang tidak prioritas.
2. Status Engine Oil dan Oil Filter menunjukkan teks serta progress yang tidak menyesatkan; status oli mengikuti empat tingkat M11-G dan riwayat belum diketahui tetap dilabeli.
3. Pengguna dapat mencatat penggantian dari odometer saat ini, meninjau/mengoreksi odometer, lalu mengonfirmasi sebelum data disimpan.
4. Navigasi ke histori, Components, More, Expenses, katalog, backup, dan pengingat berfungsi; Genio tetap non-interaktif sampai datanya tersedia.
5. Tidak ada riwayat servis yang terhapus; penggantian katalog/seed tidak menimpa data pengguna. Backup M7 JSON v1 dan migrasi Room v1→v2 tetap terlindungi oleh tes regresi yang ada.
6. Jalankan `testDebugUnitTest`, `assembleDebug`, dan `connectedDebugAndroidTest` di Samsung Galaxy S23 sebelum merge; review visual semua layar terhadap mockup.
7. Setelah lulus: update status tiap tahap di tabel dan catatan sesi, commit perubahan, merge `--no-ff` ke `main`, lalu buat tag `milestone-9-verified`.

### Area file awal untuk inspeksi (belum daftar final perubahan)
- UI/navigasi: `ui/garage/GarageDashboardScreen.kt`, `GarageDashboardViewModel.kt`, `GaragePrimaryScreens.kt`, `MotorcycleDetailScreen.kt`, `MotorcycleDetailViewModel.kt`, `MotorcycleDetailDialogs.kt`, `ui/navigation/AppNavGraph.kt`, serta komponen navigasi yang ditemukan saat implementasi.
- Data/evaluasi: `data/seed/M8SeedCatalog.kt`, evaluator status oli dan repository yang relevan; tidak mengubah schema kecuali ada kebutuhan terverifikasi.
- Validasi terkait: `GarageFlowUiTest`, `MaintenanceAndExpensesUiTest`, `M8PersonalizationUiTest`, `OilChangeEvaluatorTest`, `M8SeedCatalogTest`, dan/atau tes baru yang memang dibutuhkan.
- Ini daftar orientasi saja; sebelum tiap tahap berikutnya, periksa implementasi terkini dan sebutkan daftar file konkret terlebih dahulu.

---

## Protokol Git Mingguan (Wajib untuk Setiap Sesi)

1. Mulai milestone di branch kerja baru dari `main` (`git checkout -b milestone/0X-...`).
2. Jangan merge ke `main` sebelum seluruh build & test milestone lulus.
3. Jika token AI hampir habis di tengah milestone: commit progres sementara dengan prefix `WIP: ...` di branch kerja, tulis sisa pekerjaan di *Catatan Sesi Terakhir* `PROGRESS.md`, lalu minta user push branch tersebut (jangan merge kode setengah jadi ke `main`).
4. Setelah milestone lulus: update `PROGRESS.md`, commit, merge `--no-ff` ke `main`, buat tag `milestone-X-verified`, dan minta user push (`Cmd + Shift + K`, centang *Push tags*) di Android Studio.

---

## Template Prompt untuk AI / Sesi Berikutnya

Salin dan kirim prompt ini saat melanjutkan di sesi atau akun/AI baru:

```text
Anda adalah mitra Product Analyst, Technical Architect, dan Android Development Consultant untuk proyek Motorcycle Maintenance Tracker milik saya.

Baca HANDOVER.md dan PROGRESS.md di root repo, lalu periksa status Git (`git status`, `git branch -a`, `git log --oneline -n 6`, `git tag -l`).
Lanjutkan dalam Bahasa Indonesia. M12 telah diverifikasi di Galaxy S23 pada `milestone/12-design`; connected tests lulus 25/25 setelah satu retry untuk assertion viewport. Periksa catatan merge/tag terbaru di PROGRESS.md sebelum memulai milestone berikutnya.
```
