# Motorcycle Maintenance Tracker — Progress & Handoff Tracker

Dokumen ini menjadi sumber kebenaran status pengerjaan mingguan dan dirancang agar **AI mana pun** bisa langsung melanjutkan pekerjaan atau melakukan *rollback* lewat Git tanpa kehilangan konteks.

> **Aturan produk, batasan MVP, aturan bisnis, dan detail motor yang belum dikonfirmasi tetap mengacu pada [HANDOVER.md](HANDOVER.md).**
> Jangan menyebut jadwal motor sebagai rekomendasi produsen tanpa sumber resmi. Varian **Yamaha Vixion 2011** dan tahun/varian **Honda Genio (perkiraan 2022)** tetap berstatus **belum dikonfirmasi**.

---

## Posisi Terkini

- **Repository:** `https://github.com/maynwei/motorcycle-maintenance-tracker.git`
- **Branch Stabil:** `main` (`milestone-2-verified`)
- **Branch Aktif Sekarang:** `milestone/03-schedule-engine` *(Milestone 3 dipecah menjadi **M3A** dan **M3B** agar aman dari batas token)*
- **Checkpoint Terverifikasi Terakhir:** M3A selesai & lulus unit test di `milestone/03-schedule-engine` (tag `milestone-2-verified` tetap menjadi checkpoint stabil terakhir di `main`)
- **Langkah Berikutnya:** **Milestone 3B — `MaintenanceRepository` (Replacement vs Inspection & Transaksi Room)** di branch `milestone/03-schedule-engine`
- **Catatan Sesi Terakhir (2026-12-07):**
  - **M0 selesai:** Android Studio `2026.2`, JBR OpenJDK `25.0.4.1`, SDK `android-37.0`, AVD `Medium_Phone_API_37.0`, dan **Samsung Galaxy S23 (`SM_S911B`, Android 17 / API 37, `RRCW304F2YW`)** terverifikasi.
  - **M1 selesai (`milestone-1-verified`):** Kerangka proyek Gradle `9.6.0` / AGP `9.5.2` / Kotlin `2.4.0` / Compose BOM `2026.02.01`.
  - **M2 selesai (`milestone-2-verified`):** Skema Room `2.8.5` + KSP `2.3.15` (5 entity, 3 DAO, `AppDatabase`, `OdometerAuditPolicy`, `LocalGarageRepository`, `AppContainer`).
  - **M3A selesai di `milestone/03-schedule-engine`:** `ScheduleSourcePolicy` + `ScheduleCalculator` (distance, time, hybrid mana duluan, `UNKNOWN_BASELINE`, `DUE_SOON`, `OVERDUE`) beserta 9 unit test baru lulus (`testDebugUnitTest` total **16/16 lulus** + `assembleDebug` lulus).
  - **Catatan Push GitHub:** Kredensial GitHub tersimpan di internal **Android Studio**, sehingga setelah commit lokal user menekan **`Cmd + Shift + K`** dari Android Studio (push branch aktif `milestone/03-schedule-engine` agar M3A tersimpan aman di GitHub sebelum sesi M3B!).

---

## Peta & Status Milestone MVP

| Milestone | Fokus | Status | Git Tag / Branch | Verifikasi |
|---|---|---|---|---|
| **M0** | Environment Setup (Android Studio, SDK, ADB, S23 & AVD) | **DONE** | — | `adb devices -l`, SDK `android-37.0` |
| **M1** | Kerangka Gradle/Kotlin/Compose, Tema M3, EN/ID Strings, Smoke Tests | **DONE** | `milestone-1-verified` (`main`) | `testDebugUnitTest`, `assembleDebug`, `connectedDebugAndroidTest` (S23) |
| **M2** | Skema Database Lokal (Room + KSP), Model Domain & Audit Odometer | **DONE** | `milestone-2-verified` (`main`) | `testDebugUnitTest` (7/7), `assembleDebug`, `connectedDebugAndroidTest` (3/3 di S23) |
| **M3A** | Mesin Perhitungan Jadwal (`ScheduleCalculator`) & Guard Sumber (`ScheduleSourcePolicy`) | **DONE** | `milestone/03-schedule-engine` | `testDebugUnitTest` (16/16), `assembleDebug` |
| **M3B** | `MaintenanceRepository` (Replacement Reset vs Inspection Non-Reset) + Room Test | **NEXT** | Lanjut di `milestone/03-schedule-engine` → `milestone-3-verified` | `testDebugUnitTest`, `assembleDebug`, `connectedDebugAndroidTest` (S23) |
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
  - Coroutines Test: `1.9.0` *(harus sama dengan `kotlinx-coroutines-core:1.9.0` pada runtime classpath)*
  - AndroidX Test: `androidx.test.ext:junit:1.3.0`, `androidx.test.espresso:espresso-core:3.7.0` *(wajib `3.7.0`+ untuk Android 17)*
- **Perintah Verifikasi Wajib (Terminal Mac):**
  ```bash
  /Users/yanwei/Library/Android/sdk/platform-tools/adb devices -l
  JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew testDebugUnitTest
  JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew assembleDebug
  JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew connectedDebugAndroidTest
  ```

---

## Blueprint Detail Milestone 3B (Lanjutan Langsung di `milestone/03-schedule-engine`)

### 0. Langkah Git Awal
- Pastikan sedang berada di branch `milestone/03-schedule-engine` (JANGAN buat branch baru dan JANGAN merge M3A ke `main` sebelum M3B lulus):
  ```bash
  git checkout milestone/03-schedule-engine
  git status -sb
  ```
- Sebutkan daftar file di bawah ke user sebelum mulai menulis kode.

### 1. Daftar File yang Akan Dibuat / Diubah di M3B
- **Ubah (jika perlu):** `app/src/main/java/com/motorcycletracker/data/local/dao/MaintenanceDao.kt` — tambah query/update spesifik `updateRuleBaseline(ruleId, baselineOdometerKm, baselineDateEpochMillis)` (atau gunakan `updateRule` yang sudah ada dalam transaksi).
- **Buat:** `app/src/main/java/com/motorcycletracker/data/repository/MaintenanceRepository.kt` (`MaintenanceRepository` + `LocalMaintenanceRepository`) dengan aturan bisnis wajib:
  1. `addRule(rule: MaintenanceRuleEntity)`: validasi memakai `ScheduleSourcePolicy.validate(rule)` sebelum insert (tolak `ScheduleSource.MANUFACTURER` tanpa `sourceReference`, tolak interval tidak valid).
  2. `recordReplacement(motorcycleId, ruleId, componentName, odometerKm, performedAtEpochMillis, notes)`:
     - Validasi `odometerKm >= 0` & `componentName.isNotBlank()`.
     - Dalam `transactionRunner.runInTransaction`: insert `MaintenanceRecordEntity(activityType = ActivityType.REPLACEMENT, inspectionOutcome = null, ...)`.
     - Jika `ruleId != null`: ambil `rule = maintenanceDao.getRuleById(ruleId)`. **Hanya jika** `rule != null && rule.motorcycleId == motorcycleId && rule.activityType == ActivityType.REPLACEMENT`, perbarui `baselineOdometerKm = odometerKm` dan `baselineDateEpochMillis = performedAtEpochMillis` untuk **rule itu saja** (rule lain jangan disentuh).
  3. `recordInspection(motorcycleId, ruleId, componentName, odometerKm, performedAtEpochMillis, outcome, notes)`:
     - Validasi `odometerKm >= 0` & `componentName.isNotBlank()`.
     - Insert `MaintenanceRecordEntity(activityType = ActivityType.INSPECTION, inspectionOutcome = outcome, ...)`.
     - **ATURAN KERAS:** Inspeksi dengan outcome apa pun (`GOOD`, `NEEDS_ATTENTION`, maupun `REPLACE_REQUIRED`) **TIDAK boleh** mereset baseline rule penggantian mana pun dan **TIDAK boleh** otomatis membuat record `REPLACEMENT`.
  4. `observeRules(motorcycleId)`, `observeRecords(motorcycleId)`, dan `evaluateMotorcycleSchedules(motorcycleId, currentOdometerKm, nowEpochMillis)` (menggunakan `ScheduleCalculator.evaluate`).
- **Ubah:** `app/src/main/java/com/motorcycletracker/di/AppContainer.kt` — expose `maintenanceRepository`.
- **Buat:** `app/src/test/java/com/motorcycletracker/MaintenanceRepositoryTest.kt` (unit test JVM menggunakan fake `MaintenanceDao` + passthrough `TransactionRunner`):
  - `addRule` menolak `MANUFACTURER` tanpa referensi resmi.
  - `recordReplacement` hanya mereset baseline rule terkait dan membiarkan rule lain tetap.
  - `recordInspection` (termasuk `REPLACE_REQUIRED`) **tidak** mereset jadwal replacement dan **tidak** membuat record replacement otomatis.
- **Ubah:** `app/src/androidTest/java/com/motorcycletracker/AppDatabaseTest.kt` — tambah minimal 1–2 instrumentation test transaksi `LocalMaintenanceRepository` di Room in-memory.

### 2. Kriteria Lulus & Penutupan Milestone 3
- `testDebugUnitTest` lulus semua.
- `assembleDebug` lulus.
- `connectedDebugAndroidTest` lulus di Samsung S23 (atau emulator `Medium_Phone_API_37.0`).
- Update `PROGRESS.md` (M3B → `DONE`, siapkan blueprint **Milestone 4**), update `HANDOVER.md` baris Status, commit di `milestone/03-schedule-engine`, merge `--no-ff` ke `main`, buat tag `milestone-3-verified`, lalu minta user push (`Cmd + Shift + K`, centang *Push tags*) di Android Studio.

---

## Ringkasan Blueprint Milestone 4–7 (Tetap Lingkup MVP)

- **M4 — Manajemen Motor, Preset Vixion + Template Generik & Odometer UI:** Dashboard semua motor, tambah/edit motor (menampilkan status konfirmasi varian untuk Genio 2022 / Vixion 2011 dan status riwayat servis tidak diketahui), preset Vixion & template Generik berlabel sumber (`Generic`/`Custom`, tanpa `Manufacturer` bila tanpa sumber resmi), serta layar input & koreksi odometer + riwayat audit.
- **M5 — Pencatatan Penggantian, Inspeksi, Riwayat & Expense Tracking (IDR):** Form penggantian terpisah dari inspeksi, riwayat per motor, pencatatan & total biaya IDR.
- **M6 — Notifikasi (`WorkManager` + `NotificationManager`):** Pengecekan berkala jarak, waktu, dan pengingat update odometer (dengan penjelasan jujur bahwa Android dapat menunda eksekusi `WorkManager`).
- **M7 — Backup JSON Penuh, Restore Tervalidasi & Ekspor CSV:** `kotlinx.serialization` JSON full backup lewat Storage Access Framework; restore memvalidasi skema/versi, meminta konfirmasi, menawarkan backup data aktif sebelum menimpa, dan tanpa auto-merge; ekspor laporan CSV.

---

## Template Prompt untuk AI / Sesi Berikutnya (Lanjut ke M3B)

Salin dan kirim prompt ini saat melanjutkan di sesi atau akun/AI baru:

```text
Anda adalah mitra Product Analyst, Technical Architect, dan Android Development Consultant untuk proyek Motorcycle Maintenance Tracker milik saya.

Baca HANDOVER.md dan PROGRESS.md di root repo, lalu periksa status Git (`git status`, `git branch -a`, `git log --oneline -n 6`, `git tag -l`).
Lanjutkan dalam Bahasa Indonesia. Jangan mengulang keputusan atau pertanyaan yang sudah tercatat di HANDOVER.md.

Lanjutkan Milestone 3B sesuai Blueprint di PROGRESS.md:
- Tetap bekerja di branch `milestone/03-schedule-engine` (yang sudah berisi M3A: ScheduleCalculator & ScheduleSourcePolicy).
- Sebutkan file yang akan dibuat atau diubah sebelum mulai mengedit kode.
- Jangan menyebut jadwal motor sebagai rekomendasi produsen tanpa sumber resmi (Genio 2022 dan varian Vixion masih belum dikonfirmasi).
- Tetap di lingkup MVP saja dan verifikasi `testDebugUnitTest`, `assembleDebug`, serta `connectedDebugAndroidTest` sebelum merge ke `main`, update PROGRESS.md untuk M4, dan membuat tag `milestone-3-verified`.
```
