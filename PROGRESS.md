# Motorcycle Maintenance Tracker — Progress & Handoff Tracker

Dokumen ini menjadi sumber kebenaran status pengerjaan mingguan dan dirancang agar **AI mana pun** bisa langsung melanjutkan pekerjaan atau melakukan *rollback* lewat Git tanpa kehilangan konteks.

> **Aturan produk, batasan MVP, aturan bisnis, dan detail motor yang belum dikonfirmasi tetap mengacu pada [HANDOVER.md](HANDOVER.md) serta [M8_SEED_CATALOG_AND_MANUAL.md](docs/M8_SEED_CATALOG_AND_MANUAL.md).**
> Jangan menyebut jadwal motor sebagai rekomendasi produsen tanpa sumber resmi. Spesifikasi Vixion `3C1` sekarang sudah terkonfirmasi dari Buku Petunjuk Pemilik `3C1-F8199-B3`, sedangkan varian **Honda Genio (perkiraan 2022)** dan tahun produksi ban terpasang tetap berstatus **belum dikonfirmasi**.

---

## Posisi Terkini

- **Repository:** `https://github.com/maynwei/motorcycle-maintenance-tracker.git`
- **Branch Stabil:** `main` (`milestone-8-verified`)
- **Checkpoint Terverifikasi Terakhir:** `milestone-8-verified`
- **Urutan Disepakati:** M7 (**DONE**, MVP Core lengkap) → **M8 (Personalization & Catalog Pack: Pre-seeded Vixion `3C1`, STNK/Ban, Oil Database, Icon/Gambar, UI Referensi)**
- **Milestone Berikutnya:** UX refresh pasca-M8 — mockup statis disetujui/dikunci; implementasi berikutnya belum dimulai.
- **Catatan Sesi Terakhir (2026-12-08):**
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
    - Semua tombol dalam mockup bersifat statis. Belum ada implementasi UI, perubahan data Room, atau verifikasi build/test untuk UX refresh.
    - Mockup dikunci atas persetujuan user pada 2026-12-08; gunakan file tersebut sebagai acuan saat implementasi berikutnya.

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

### M8A — Data Foundation, Vixion `3C1` Pre-Seed, Oil Database & Aturan 3-Tier
1. **My-Bike First & Pre-seeded Vixion (`3C1 V-IXION 150` 2010):**
   - Profil awal Yamaha `3C1 V-IXION 150` (2010, Merah, Nopol `B 3515 TDL`, Odometer awal `~100.000 km` yang mudah diubah user saat merapikan data, STNK s/d `02-08-2027`, Pajak `Rp 233.000`, ban terpasang **Pirelli Diablo Rosso Sport** Depan `90/80-17` / Belakang `130/70-17` dengan catatan max belakang `110/70-17` dan OEM resmi `2,75-17 41P` / `90/90-17M/C 49P`) + foto `bike_vixion_b3515tdl.jpg` + jadwal resmi `Manufacturer` dari `3C1-F8199-B3`.
   - Tombol **"Reset ke Profil Awal Vixion"** untuk *trial error*, tetap mempertahankan `+ Tambah Motor` (untuk Genio nanti).
2. **Data STNK/Pajak, Ban & Migrasi Room v1→v2 / JSON v1→v2:**
   - Field STNK, pajak, ban depan/belakang (merek, ukuran, tahun produksi bila diketahui), serta pengingat tahunan STNK via `NotificationManager` M6; backup JSON `schemaVersion = 2` tetap kompatibel mundur untuk file M7 `schemaVersion = 1`.
3. **Oil Database (`oil_products`) & Logika Peringatan Oli 3-Tier:**
   - Katalog 9 oli tervalidasi + foto kemasan (lihat [M8_SEED_CATALOG_AND_MANUAL.md](docs/M8_SEED_CATALOG_AND_MANUAL.md)), spesifikasi `SAE`, `Base Oil`, `API`, `JASO` (`MA`/`MA2`/`MB` + peringatan kopling basah).
   - Evaluasi status 3-tier: **Hijau (`Good`)** `< personalTargetKm (2.000 km)`, **Kuning/Amber (`Need Change`)** `>= 2.000 km` selama belum melewati batas resmi manual Vixion (`3.000 km`) / batas maksimal oli, dan **Merah (`Overdue`)** setelah melewati batas `Manufacturer` / batas maksimal oli.

### M8B — Visual Redesign (UI Referensi) & Icon/Aset Komponen
1. **Layout Referensi (`docs/assets/m8_seed/ui_reference_concept.jpg`):**
   - Hero Card odometer + foto motor + bar indeks perhatian (`Optimal` → `Normal` → `Critical`) + pesan status deterministik lokal; Grid 2 kolom **Engine Oil** & **Front Tire** + Wide Card **Rear Tire** (`Diablo Rosso Sport`); List komponen bergambar + thumbnail botol oli & ban; Bottom Navigation 4 tab (`Components`, `Expenses`, `Services`, `Profile`).
2. **Vector Icon & Aset Visual:**
   - Vector icon komponen + siluet motor (`Naked`, `Matic`, `Sport`), gambar botol 9 oli & ban `Diablo Rosso Sport` (konversi `.avif` ke `.webp`/`.png` untuk kompatibilitas `minSdk = 26`).

---

## Protokol Git Mingguan (Wajib untuk Setiap Sesi)

1. Mulai milestone di branch kerja baru dari `main` (`git checkout -b milestone/0X-...`).
2. Jangan merge ke `main` sebelum seluruh build & test milestone lulus.
3. Jika token AI hampir habis di tengah milestone: commit progres sementara dengan prefix `WIP: ...` di branch kerja, tulis sisa pekerjaan di *Catatan Sesi Terakhir* `PROGRESS.md`, lalu minta user push branch tersebut (jangan merge kode setengah jadi ke `main`).
4. Setelah milestone lulus: update `PROGRESS.md`, commit, merge `--no-ff` ke `main`, buat tag `milestone-X-verified`, dan minta user push (`Cmd + Shift + K`, centang *Push tags*) di Android Studio.

---

## Template Prompt untuk AI / Sesi Berikutnya (Mulai Milestone 8)

Salin dan kirim prompt ini saat melanjutkan di sesi atau akun/AI baru:

```text
Anda adalah mitra Product Analyst, Technical Architect, dan Android Development Consultant untuk proyek Motorcycle Maintenance Tracker milik saya.

Baca HANDOVER.md dan PROGRESS.md di root repo, lalu periksa status Git (`git status`, `git branch -a`, `git log --oneline -n 6`, `git tag -l`).
Lanjutkan dalam Bahasa Indonesia. Jangan mengulang keputusan atau pertanyaan yang sudah tercatat di HANDOVER.md.

Mulai Milestone 8 (Post-MVP Personalization & Catalog Pack) sesuai Blueprint di PROGRESS.md:
1. Buat branch kerja baru `milestone/08-personalization-catalog` dari `main`.
2. Sebutkan daftar file yang akan dibuat atau diubah terlebih dahulu sebelum mulai mengedit kode.
3. Jaga integritas migrasi: Room schema v1->v2 dan Backup JSON v1->v2 tetap kompatibel mundur (backup M7 v1 masih dapat di-restore).
4. Minta/konfirmasi gambar referensi UI dan detail buku panduan resmi bila diperlukan sebelum mengunci spesifikasi UI atau jadwal Manufacturer.
5. Verifikasi `testDebugUnitTest`, `assembleDebug`, serta `connectedDebugAndroidTest` sebelum merge ke `main` dan membuat tag `milestone-8-verified`.
```
