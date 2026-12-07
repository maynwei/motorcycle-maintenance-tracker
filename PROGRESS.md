# Motorcycle Maintenance Tracker — Progress & Handoff Tracker

Dokumen ini menjadi sumber kebenaran status pengerjaan mingguan dan dirancang agar **AI mana pun** bisa langsung melanjutkan pekerjaan atau melakukan *rollback* lewat Git tanpa kehilangan konteks.

> **Aturan produk, batasan MVP, aturan bisnis, dan detail motor yang belum dikonfirmasi tetap mengacu pada [HANDOVER.md](HANDOVER.md).**
> Jangan menyebut jadwal motor sebagai rekomendasi produsen tanpa sumber resmi. Varian **Yamaha Vixion 2011** dan tahun/varian **Honda Genio (perkiraan 2022)** tetap berstatus **belum dikonfirmasi**.

---

## Posisi Terkini

- **Repository:** `https://github.com/maynwei/motorcycle-maintenance-tracker.git`
- **Branch Stabil:** `main` (seluruh build & test Milestone 2 lulus)
- **Checkpoint Terverifikasi Terakhir:** `milestone-2-verified`
- **Milestone Berikutnya:** **Milestone 3 — Mesin Perhitungan Jadwal (Jarak, Waktu, Hybrid) & Aturan Bisnis**
- **Catatan Sesi Terakhir (2026-12-07):**
  - **M0 selesai:** Android Studio `2026.2`, JBR OpenJDK `25.0.4.1`, SDK `android-37.0`, AVD `Medium_Phone_API_37.0`, dan **Samsung Galaxy S23 (`SM_S911B`, Android 17 / API 37, `RRCW304F2YW`)** terverifikasi.
  - **M1 selesai (`milestone-1-verified`):** Kerangka proyek Gradle `9.6.0` / AGP `9.5.2` / Kotlin `2.4.0` / Compose BOM `2026.02.01` lulus unit test, build debug, dan instrumentation test di S23.
  - **M2 selesai (`milestone-2-verified`):** Room `2.8.5` + KSP `2.3.15` aktif (schema `app/schemas/.../1.json`), 4 enum domain (`ScheduleSource`, `ActivityType`, `InspectionOutcome`, `IntervalType`), 5 entity (`MotorcycleEntity`, `OdometerEntryEntity`, `MaintenanceRuleEntity`, `MaintenanceRecordEntity`, `ExpenseEntity`), 3 DAO, `AppDatabase`, `OdometerAuditPolicy`, `LocalGarageRepository`, serta `AppContainer` terimplementasi.
  - **Verifikasi M2:** `testDebugUnitTest` (7/7 lulus: `BootstrapUnitTest` 1 + `OdometerAuditPolicyTest` 6), `assembleDebug` lulus, dan `connectedDebugAndroidTest` di Samsung S23 (3/3 lulus: `AppDatabaseTest` 2 + `AppLaunchTest` 1).
  - **Catatan Push GitHub:** Kredensial GitHub tersimpan di internal **Android Studio**, sehingga tiap selesai milestone user menekan **`Cmd + Shift + K`** (centang *Push tags*) di Android Studio.

---

## Peta & Status Milestone MVP

| Milestone | Fokus | Status | Git Tag / Branch | Verifikasi |
|---|---|---|---|---|
| **M0** | Environment Setup (Android Studio, SDK, ADB, S23 & AVD) | **DONE** | — | `adb devices -l`, SDK `android-37.0` |
| **M1** | Kerangka Gradle/Kotlin/Compose, Tema M3, EN/ID Strings, Smoke Tests | **DONE** | `milestone-1-verified` (`main`) | `testDebugUnitTest`, `assembleDebug`, `connectedDebugAndroidTest` (S23) |
| **M2** | Skema Database Lokal (Room + KSP), Model Domain & Audit Odometer | **DONE** | `milestone-2-verified` (`main`) | `testDebugUnitTest` (7/7), `assembleDebug`, `connectedDebugAndroidTest` (3/3 di S23) |
| **M3** | Mesin Perhitungan Jadwal (Jarak, Waktu, Hybrid) & Aturan Bisnis | **NEXT** | Target: `milestone/03-schedule-engine` → `milestone-3-verified` | Unit test baseline, unknown history, inspeksi vs penggantian, source guard |
| **M4** | Manajemen Motor, Preset Vixion (berlabel sumber) + Template Generik, Input/Koreksi Odometer UI | **TODO** | Target: `milestone/04-garage-odometer-ui` | Unit test + UI test Compose |
| **M5** | Penggantian, Inspeksi (`Good`/`Needs Attention`/`Replace Required`), Riwayat & Expense Tracking (IDR) | **TODO** | Target: `milestone/05-maintenance-expenses` | Unit test + UI test Compose |
| **M6** | Notifikasi Jarak & Waktu (`WorkManager` + `NotificationManager`) | **TODO** | Target: `milestone/06-notifications` | Unit test worker + uji notifikasi di S23/emulator |
| **M7** | Backup JSON Penuh, Restore Tervalidasi (konfirmasi + backup sebelum timpa, tanpa auto-merge) & Ekspor CSV | **TODO** | Target: `milestone/07-backup-csv` | Unit test serialisasi/validasi + UI/E2E test |

---

## Environment & Perintah Verifikasi (Mac Apple Silicon)

- **Android Studio:** `/Applications/Android Studio.app` (`2026.2`)
- **Java / JDK (JBR bawaan Android Studio):** `/Applications/Android Studio.app/Contents/jbr/Contents/Home` (`OpenJDK 25.0.4.1`)
- **Android SDK:** `/Users/yanwei/Library/Android/sdk`
- **Target Fisik:** Samsung Galaxy S23 (`SM_S911B`, Android 17 / API 37, `arm64-v8a`, serial `RRCW304F2YW`)
- **Stack Build Terkunci (`gradle/libs.versions.toml`):**
  - Gradle Wrapper: `9.6.0` (`gradle/gradle-daemon-jvm.properties` `toolchainVersion=25`)
  - Android Gradle Plugin (AGP): `9.5.2` (built-in Kotlin `2.4.0`), KSP `2.3.15`
  - Room: `2.8.5` (`room-runtime`, `room-ktx`, `room-compiler`, `room-testing`)
  - Compose BOM: `2026.02.01`, `minSdk = 26`, `compileSdk = 37`, `targetSdk = 37`
  - Coroutines Test: `1.9.0` *(harus sama dengan `kotlinx-coroutines-core:1.9.0` pada runtime classpath agar `androidTest` tidak `NoSuchMethodError`)*
  - AndroidX Test: `androidx.test.ext:junit:1.3.0`, `androidx.test.espresso:espresso-core:3.7.0` *(wajib `3.7.0`+ untuk Android 17)*
- **Perintah Verifikasi Wajib (Terminal Mac):**
  ```bash
  /Users/yanwei/Library/Android/sdk/platform-tools/adb devices -l
  JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew testDebugUnitTest
  JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew assembleDebug
  JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew connectedDebugAndroidTest
  ```

---

## Blueprint Detail Milestone 3 (Siap Eksekusi Sesi Berikutnya)

### 0. Langkah Git Awal
```bash
git checkout main
git checkout -b milestone/03-schedule-engine
```
*(Sebutkan daftar file yang akan dibuat/diubah ke user sebelum mengedit kode.)*

### 1. Tujuan & Aturan Bisnis Wajib Milestone 3
- **Perhitungan jadwal (`ScheduleCalculator` pure Kotlin):**
  - `DISTANCE`: `nextDueKm = baselineOdometerKm + intervalKm`
  - `TIME`: `nextDueDate = baselineDate + intervalDays` (perhitungan kalender UTC/local day yang deterministik)
  - `HYBRID`: hitung keduanya; status jatuh tempo / paling mendesak ditentukan oleh kondisi jarak atau waktu yang tercapai lebih dulu.
  - Status terhitung jelas, misalnya: `UNKNOWN_BASELINE`, `OK`, `DUE_SOON`, `OVERDUE`.
- **Riwayat tidak diketahui (*Unknown Baseline*):**
  - Jika `baselineOdometerKm` / `baselineDateEpochMillis` bernilai `null`, aturan **TIDAK boleh** dianggap baru diservis dan status harus ditandai jelas sebagai belum ada baseline / riwayat servis tidak diketahui.
- **Pemisahan Penggantian vs Inspeksi (`MaintenanceRecordRepository` / domain service):**
  - Mencatat `ActivityType.REPLACEMENT` untuk `ruleId` tertentu **hanya mereset baseline rule tersebut** ke odometer & tanggal record.
  - Mencatat `ActivityType.INSPECTION` (`GOOD`, `NEEDS_ATTENTION`, atau `REPLACE_REQUIRED`) **TIDAK boleh** mereset jadwal penggantian.
  - `InspectionOutcome.REPLACE_REQUIRED` **TIDAK boleh** otomatis membuat record `REPLACEMENT`; penggantian harus dicatat terpisah.
- **Aturan Sumber Jadwal:**
  - `ScheduleSource.MANUFACTURER` wajib disertai `sourceReference` non-blank (ditolak jika kosong).
- **Target Pengujian M3:**
  - Unit test komprehensif di `app/src/test/java/com/motorcycletracker/` untuk `ScheduleCalculator` (distance, time, hybrid mana duluan, unknown baseline) dan `MaintenanceActionService` / repository (replacement reset rule terkait, inspection termasuk `REPLACE_REQUIRED` tidak mereset rule replacement, guard `MANUFACTURER` tanpa referensi).
  - Instrumentation test tambahan di `AppDatabaseTest` atau `MaintenanceRepositoryTest` untuk transaksi pencatatan replacement vs inspection di Room.

---

## Ringkasan Blueprint Milestone 4–7 (Tetap Lingkup MVP)

- **M4 — Manajemen Motor, Preset Vixion + Template Generik & Odometer UI:** Dashboard semua motor, tambah/edit motor (menampilkan status konfirmasi varian untuk Genio 2022 / Vixion 2011 dan status riwayat servis tidak diketahui), preset Vixion & template Generik berlabel sumber (`Generic`/`Custom`, tanpa `Manufacturer` bila tanpa sumber resmi), serta layar input & koreksi odometer + riwayat audit.
- **M5 — Pencatatan Penggantian, Inspeksi, Riwayat & Expense Tracking (IDR):** Form penggantian terpisah dari inspeksi, riwayat per motor, pencatatan & total biaya IDR.
- **M6 — Notifikasi (`WorkManager` + `NotificationManager`):** Pengecekan berkala jarak, waktu, dan pengingat update odometer (dengan penjelasan jujur bahwa Android dapat menunda eksekusi `WorkManager`).
- **M7 — Backup JSON Penuh, Restore Tervalidasi & Ekspor CSV:** `kotlinx.serialization` JSON full backup lewat Storage Access Framework; restore memvalidasi skema/versi, meminta konfirmasi, menawarkan backup data aktif sebelum menimpa, dan tanpa auto-merge; ekspor laporan CSV.

---

## Protokol Git Mingguan (Wajib untuk Setiap Sesi)

1. Mulai milestone di branch kerja baru dari `main` (`git checkout -b milestone/0X-...`).
2. Jangan merge ke `main` sebelum seluruh build & test milestone lulus.
3. Jika token AI hampir habis di tengah milestone: commit progres sementara dengan prefix `WIP: ...` di branch kerja, tulis sisa pekerjaan di *Catatan Sesi Terakhir* `PROGRESS.md`, lalu minta user push branch tersebut (jangan merge kode setengah jadi ke `main`).
4. Setelah milestone lulus: update `PROGRESS.md`, commit, merge `--no-ff` ke `main`, buat tag `milestone-X-verified`, dan minta user push (`Cmd + Shift + K`, centang *Push tags*) di Android Studio.

---

## Template Prompt untuk AI / Sesi Berikutnya

Salin dan kirim prompt ini saat melanjutkan di sesi atau AI baru:

```text
Anda adalah mitra Product Analyst, Technical Architect, dan Android Development Consultant untuk proyek Motorcycle Maintenance Tracker milik saya.

Baca HANDOVER.md dan PROGRESS.md di root repo, lalu periksa status Git (`git status`, `git branch -a`, `git log --oneline -n 5`, `git tag -l`).
Lanjutkan dalam Bahasa Indonesia. Jangan mengulang keputusan atau pertanyaan yang sudah tercatat di HANDOVER.md.

Mulai dari Milestone 3 sesuai Blueprint di PROGRESS.md:
- Kerjakan di branch kerja baru `milestone/03-schedule-engine` dari `main`.
- Sebutkan file yang akan dibuat atau diubah sebelum mulai mengedit kode.
- Jangan menyebut jadwal motor sebagai rekomendasi produsen tanpa sumber resmi (Genio 2022 dan varian Vixion masih belum dikonfirmasi).
- Tetap di lingkup MVP saja dan verifikasi seluruh test (`testDebugUnitTest`, `assembleDebug`, dan `connectedDebugAndroidTest` jika device tersambung) sebelum merge ke `main` dan membuat tag `milestone-3-verified`.
```
