# Motorcycle Maintenance Tracker — Progress & Handoff Tracker

Dokumen ini menjadi sumber kebenaran status pengerjaan mingguan dan dirancang agar **AI mana pun** bisa langsung melanjutkan pekerjaan atau melakukan *rollback* lewat Git tanpa kehilangan konteks.

> **Aturan produk, batasan MVP, aturan bisnis, dan detail motor yang belum dikonfirmasi tetap mengacu pada [HANDOVER.md](HANDOVER.md).**
> Jangan menyebut jadwal motor sebagai rekomendasi produsen tanpa sumber resmi. Varian **Honda Genio (perkiraan 2022)** dan ukuran OEM buku panduan Vixion tetap berstatus **belum dikonfirmasi**.

---

## Posisi Terkini

- **Repository:** `https://github.com/maynwei/motorcycle-maintenance-tracker.git`
- **Branch Stabil:** `main` (`milestone-6-verified`)
- **Checkpoint Terverifikasi Terakhir:** `milestone-6-verified`
- **Urutan Disepakati:** M6 (**DONE**) → **M7 (Backup JSON + Restore Tervalidasi + Ekspor CSV)** → **M8 (Personalization Pack: Pre-seeded Vixion 3C1, STNK/Ban, Oil Database, Icon/Gambar, UI Referensi)**
- **Milestone Berikutnya:** **Milestone 7 — Full Backup JSON, Restore Tervalidasi & Ekspor CSV**
- **Catatan Sesi Terakhir (2026-12-08):**
  - **M0–M5 selesai (`milestone-1-verified` .. `milestone-5-verified`).**
  - **M6 selesai (`milestone-6-verified`):**
    - Ditambahkan `androidx.work:work-runtime-ktx:2.12.0` + `work-testing:2.12.0`, izin `POST_NOTIFICATIONS`, `MotorcycleDao.getAll()`, `OdometerDao.getAllEntries()`.
    - Ditambahkan `ReminderPreferences` (SharedPreferences + `StateFlow`), `MaintenanceNotificationEvaluator` (deteksi `OVERDUE`/`DUE_SOON` jarak & waktu + pengingat berkala update odometer), `AndroidNotificationPoster` (2 `NotificationChannel`: maintenance & odometer, permission-safe untuk Android 13+), `ReminderCheckRunner`, `MaintenanceReminderWorker`, `ReminderScheduler`, serta `ReminderSettingsScreen` & `ReminderSettingsViewModel` (termasuk disclaimer resmi bahwa Android dapat menunda `WorkManager`).
    - **Verifikasi penuh di Mac + Samsung Galaxy S23:** `testDebugUnitTest` (**32/32 lulus**), `assembleDebug` lulus, `connectedDebugAndroidTest` di `SM-S911B - 17` (**9/9 lulus** termasuk `MaintenanceReminderWorkerTest` dan `ReminderSettingsUiTest`), dan APK terpasang serta berjalan di Samsung S23.
  - **Catatan Push GitHub:** Kredensial GitHub tersimpan di internal **Android Studio**, sehingga setelah commit & tag lokal user menekan **`Cmd + Shift + K`** (centang *Push tags*) dari Android Studio.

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
| **M7** | Backup JSON Penuh, Restore Tervalidasi (konfirmasi + backup sebelum timpa, tanpa auto-merge) & Ekspor CSV | **NEXT** | Target: `milestone/07-backup-csv` → `milestone-7-verified` | Unit test serialisasi/validasi/CSV + UI/E2E test di S23 |
| **M8** | **Personalization & Catalog Pack** (Pre-seeded Vixion `3C1` 2010 + Reset Trial, STNK/Ban, Oil Database, Icon/Gambar, UI Referensi) | **PLANNED (Post-MVP)** | Target: `milestone/08-personalization-catalog` | Migrasi Room v1→v2, JSON v2, unit + UI test |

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

1. **My-Bike First & Pre-seeded Vixion (`3C1 V-IXION 150` 2010):**
   - Profil awal Yamaha `3C1 V-IXION 150` (2010, Merah, Nopol `B 3515 TDL`, STNK s/d `02-08-2027`, Pajak `Rp 233.000`, ban depan `90/80-17`, ban belakang `130/70-17`) + tombol **"Reset ke Profil Awal Vixion"** di Pengaturan, tetap mempertahankan `+ Tambah Motor` (untuk Genio nanti).
2. **Data STNK/Pajak & Spesifikasi Ban:**
   - Migrasi Room v1→v2 + Backup JSON v2 + pengingat tahunan masa berlaku STNK via `NotificationManager` M6.
3. **Oil Database (`oil_products`):**
   - Katalog oli terpisah + seed 5 oli `10W-40` `1L` awal user (Castrol POWER1 Ultimate, Castrol POWER1 4T, Yamahalube Super Sport, TotalEnergies Hi-Perf 700, Motul GP Ultimate), spesifikasi API/JASO (`MA`/`MA2`/`MB`), dan integrasi pemilih oli di form Log Replacement.
4. **Visual, Icon Komponen & UI Referensi:**
   - Vector drawable icon komponen & siluet motor (`Naked`, `Matic`, `Sport`), local image picker untuk foto motor/oli/ban pribadi, dan penyesuaian tata letak UI sesuai gambar referensi user.

---

## Protokol Git Mingguan (Wajib untuk Setiap Sesi)

1. Mulai milestone di branch kerja baru dari `main` (`git checkout -b milestone/0X-...`).
2. Jangan merge ke `main` sebelum seluruh build & test milestone lulus.
3. Jika token AI hampir habis di tengah milestone: commit progres sementara dengan prefix `WIP: ...` di branch kerja, tulis sisa pekerjaan di *Catatan Sesi Terakhir* `PROGRESS.md`, lalu minta user push branch tersebut (jangan merge kode setengah jadi ke `main`).
4. Setelah milestone lulus: update `PROGRESS.md`, commit, merge `--no-ff` ke `main`, buat tag `milestone-X-verified`, dan minta user push (`Cmd + Shift + K`, centang *Push tags*) di Android Studio.

---

## Template Prompt untuk AI / Sesi Berikutnya (Mulai Milestone 7)

Salin dan kirim prompt ini saat melanjutkan di sesi atau akun/AI baru:

```text
Anda adalah mitra Product Analyst, Technical Architect, dan Android Development Consultant untuk proyek Motorcycle Maintenance Tracker milik saya.

Baca HANDOVER.md dan PROGRESS.md di root repo, lalu periksa status Git (`git status`, `git branch -a`, `git log --oneline -n 6`, `git tag -l`).
Lanjutkan dalam Bahasa Indonesia. Jangan mengulang keputusan atau pertanyaan yang sudah tercatat di HANDOVER.md.

Mulai Milestone 7 sesuai Blueprint di PROGRESS.md:
1. Buat branch kerja baru `milestone/07-backup-csv` dari `main`.
2. Sebutkan daftar file yang akan dibuat atau diubah terlebih dahulu sebelum mulai mengedit kode.
3. Jaga aturan bisnis: Restore harus memvalidasi backup, meminta konfirmasi, menawarkan backup data saat ini sebelum menimpa, dan TIDAK boleh menggabungkan data secara otomatis (no auto-merge).
4. Tetap di lingkup MVP (M7 sebelum M8) dan verifikasi `testDebugUnitTest`, `assembleDebug`, serta `connectedDebugAndroidTest` sebelum merge ke `main`, update PROGRESS.md untuk M8, dan membuat tag `milestone-7-verified`.
```
