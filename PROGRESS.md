# Motorcycle Maintenance Tracker — Progress & Handoff Tracker

Dokumen ini menjadi sumber kebenaran status pengerjaan mingguan dan dirancang agar **AI mana pun** bisa langsung melanjutkan pekerjaan atau melakukan *rollback* lewat Git tanpa kehilangan konteks.

> **Aturan produk, batasan MVP, aturan bisnis, dan detail motor yang belum dikonfirmasi tetap mengacu pada [HANDOVER.md](HANDOVER.md).**
> Jangan menyebut jadwal motor sebagai rekomendasi produsen tanpa sumber resmi. Varian **Yamaha Vixion 2011** dan tahun/varian **Honda Genio (perkiraan 2022)** tetap berstatus **belum dikonfirmasi**.

---

## Posisi Terkini

- **Repository:** `https://github.com/maynwei/motorcycle-maintenance-tracker.git`
- **Branch Stabil:** `main` (kondisi bersih, seluruh build & test Milestone 1 lulus)
- **Checkpoint Terverifikasi Terakhir:** `milestone-1-verified`
- **Milestone Berikutnya:** **Milestone 2 — Skema Database Lokal (Room + KSP) & Audit Odometer** *(belum dimulai coding agar tidak terpotong di tengah sesi)*
- **Catatan Sesi Terakhir (2026-12-07):**
  - **M0 selesai:** Android Studio `2026.2`, JBR OpenJDK `25.0.4.1`, SDK `android-37.0`, AVD `Medium_Phone_API_37.0`, dan perangkat fisik **Samsung Galaxy S23 (`SM_S911B`, Android 17 / API 37, `RRCW304F2YW`)** terverifikasi via `adb`.
  - **M1 selesai:** Kerangka proyek Gradle `9.6.0` / AGP `9.5.2` / Kotlin `2.4.0` / Compose BOM `2026.02.01` selesai, lulus `testDebugUnitTest`, `assembleDebug`, dan `connectedDebugAndroidTest` di Samsung S23.
  - **Git & GitHub siap:** Repo lokal terhubung ke `origin`, `gradle/gradle-daemon-jvm.properties` dari Android Studio dirapikan, dan blueprint lengkap M2 disiapkan di dokumen ini untuk sesi/AI berikutnya.
  - **Catatan Push GitHub:** Kredensial GitHub tersimpan di internal **Android Studio** (bukan `osxkeychain` terminal), sehingga tiap selesai milestone, AI membuat commit & tag lokal lalu user menekan **`Cmd + Shift + K`** (centang *Push tags*) dari Android Studio.

---

## Peta & Status Milestone MVP

| Milestone | Fokus | Status | Git Tag / Branch | Verifikasi |
|---|---|---|---|---|
| **M0** | Environment Setup (Android Studio, SDK, ADB, S23 & AVD) | **DONE** | — | `adb devices -l`, SDK `android-37.0` |
| **M1** | Kerangka Gradle/Kotlin/Compose, Tema M3, EN/ID Strings, Smoke Tests | **DONE** | `milestone-1-verified` (`main`) | `testDebugUnitTest`, `assembleDebug`, `connectedDebugAndroidTest` (S23) |
| **M2** | Skema Database Lokal (Room + KSP), Model Domain & Audit Odometer | **NEXT** | Target: `milestone/02-room-odometer` → `milestone-2-verified` | Unit test repository/odometer + Room instrumentation test |
| **M3** | Mesin Perhitungan Jadwal (Jarak, Waktu, Hybrid) & Aturan Bisnis | **TODO** | Target: `milestone/03-schedule-engine` | Unit test baseline, unknown history, inspeksi vs penggantian |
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
  - Gradle Wrapper: `9.6.0` (plus `gradle/gradle-daemon-jvm.properties` `toolchainVersion=25`)
  - Android Gradle Plugin (AGP): `9.5.2` (built-in Kotlin `2.4.0`)
  - Compose BOM: `2026.02.01`
  - `minSdk = 26`, `compileSdk = 37`, `targetSdk = 37`
  - AndroidX Test: `androidx.test.ext:junit:1.3.0`, `androidx.test.espresso:espresso-core:3.7.0` *(catatan: Espresso `3.6.1` gagal refleksi `InputManager.getInstance` di Android 17 S23, jadi tetap pakai `3.7.0`+)*
- **Perintah Verifikasi Wajib (Terminal Mac):**
  ```bash
  /Users/yanwei/Library/Android/sdk/platform-tools/adb devices -l
  JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew testDebugUnitTest
  JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew assembleDebug
  JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew connectedDebugAndroidTest
  ```

---

## Blueprint Detail Milestone 2 (Siap Eksekusi Sesi Berikutnya)

### 0. Langkah Git Awal
1. Pastikan `git status` bersih di `main`, lalu buat branch kerja:
   ```bash
   git checkout main
   git checkout -b milestone/02-room-odometer
   ```
2. **Sebelum membuat/mengubah file**, tampilkan daftar file di bawah ke user sesuai aturan `HANDOVER.md`.

### 1. Daftar File yang Akan Diubah / Dibuat
- **Ubah build config:**
  - `gradle/libs.versions.toml` — tambah versi & library:
    - `room = "2.8.5"` (`androidx.room:room-runtime`, `androidx.room:room-ktx`, `androidx.room:room-compiler`, `androidx.room:room-testing`) *(sudah dicek tersedia di Google Maven per 2026-12-07)*.
    - `ksp = "2.3.15"` (`com.google.devtools.ksp`) *(verifikasi kompatibilitas saat sync dengan AGP `9.5.2` + built-in Kotlin `2.4.0`; bila ada constraint versi KSP lebih baru, cek `repo1.maven.org`)*.
    - `coroutinesTest` / `kotlinx-coroutines-android` bila diperlukan untuk unit test Room/Repository.
  - `build.gradle.kts` & `app/build.gradle.kts` — aktifkan plugin `ksp`, tambah dependensi Room (`implementation`, `ksp`, `testImplementation`/`androidTestImplementation`), serta aktifkan `ksp { arg("room.schemaLocation", "$projectDir/schemas") }` atau opsi ekspor skema Room (`exportSchema = false` untuk prototipe awal M2 atau `schemas/` jika diekspor).
- **Buat layer domain & database (`app/src/main/java/com/motorcycletracker/data/`):**
  - `model/MaintenanceEnums.kt`:
    - `ScheduleSource`: `MANUFACTURER`, `GENERIC`, `CUSTOM`
    - `ActivityType`: `REPLACEMENT`, `INSPECTION`
    - `InspectionOutcome`: `GOOD`, `NEEDS_ATTENTION`, `REPLACE_REQUIRED`
    - `IntervalType`: `DISTANCE`, `TIME`, `HYBRID`
  - `local/Converters.kt`: Room `@TypeConverter` untuk keempat enum di atas.
  - `local/entity/MotorcycleEntity.kt` (`tableName = "motorcycles"`):
    - `id: Long` (PK autoGenerate), `name: String`, `brand: String`, `model: String`, `year: Int?`, `variant: String?`
    - `isVariantConfirmed: Boolean` *(untuk Honda Genio perkiraan 2022 & Yamaha Vixion 2011 default `false` bila belum dikonfirmasi)*
    - `currentOdometerKm: Int`
    - `hasUnknownServiceHistory: Boolean` *(menandai dengan jelas bila riwayat servis tidak diketahui)*
    - `notes: String?`, `createdAtEpochMillis: Long`, `updatedAtEpochMillis: Long`
  - `local/entity/OdometerEntryEntity.kt` (`tableName = "odometer_entries"`, FK ke `motorcycles` onDelete CASCADE):
    - `id: Long` (PK), `motorcycleId: Long`, `readingKm: Int`, `recordedAtEpochMillis: Long`
    - `isCorrection: Boolean`
    - `previousReadingKm: Int?` *(terisi saat koreksi untuk audit history)*
    - `correctionReason: String?` *(wajib non-blank saat `isCorrection = true`)*
  - `local/entity/MaintenanceRuleEntity.kt` (`tableName = "maintenance_rules"`, FK ke `motorcycles` onDelete CASCADE):
    - `id: Long` (PK), `motorcycleId: Long`, `componentName: String`
    - `activityType: ActivityType`, `intervalType: IntervalType`
    - `intervalKm: Int?`, `intervalDays: Int?`
    - `source: ScheduleSource`, `sourceReference: String?` *(tidak boleh memakai `MANUFACTURER` tanpa sumber resmi)*
    - `baselineOdometerKm: Int?`, `baselineDateEpochMillis: Long?` *(`null` jika belum pernah diservis / riwayat tidak diketahui)*
    - `isActive: Boolean`
  - `local/entity/MaintenanceRecordEntity.kt` (`tableName = "maintenance_records"`, FK ke `motorcycles` CASCADE, `ruleId` SET_NULL):
    - `id: Long` (PK), `motorcycleId: Long`, `ruleId: Long?`, `componentName: String`
    - `activityType: ActivityType`, `performedAtEpochMillis: Long`, `odometerKm: Int`
    - `inspectionOutcome: InspectionOutcome?` *(aturan bisnis: inspeksi termasuk `REPLACE_REQUIRED` tidak boleh mereset jadwal penggantian)*
    - `notes: String?`
  - `local/entity/ExpenseEntity.kt` (`tableName = "expenses"`, FK ke `motorcycles` CASCADE, `maintenanceRecordId` SET_NULL):
    - `id: Long` (PK), `motorcycleId: Long`, `maintenanceRecordId: Long?`
    - `title: String`, `amountIdr: Long`, `incurredAtEpochMillis: Long`, `category: String`, `notes: String?`
  - `local/dao/MotorcycleDao.kt`, `local/dao/OdometerDao.kt`, `local/dao/MaintenanceDao.kt`
  - `local/AppDatabase.kt` (`version = 1`, menyertakan 5 entity + `Converters`)
  - `repository/GarageRepository.kt` (interface + implementasi lokal + wrapper DI sederhana `AppContainer.kt` di `di/AppContainer.kt` jika langsung dibutuhkan).
- **Aturan Bisnis Wajib di `GarageRepository` (Milestone 2):**
  1. `recordOdometerReading(motorcycleId, newKm, recordedAt)`:
     - Validasi `newKm >= 0`.
     - Jika `newKm < motorcycle.currentOdometerKm`: **TOLAK** secara default (kembalikan error domain, tidak menyimpan entry dan tidak mengubah `currentOdometerKm`).
     - Jika `newKm >= motorcycle.currentOdometerKm`: simpan `OdometerEntryEntity(isCorrection = false)` dan perbarui `currentOdometerKm` dalam satu transaksi (`withTransaction`).
  2. `correctOdometerReading(motorcycleId, correctedKm, reason, recordedAt)`:
     - Validasi `correctedKm >= 0` dan `reason.isNotBlank()`.
     - Diizinkan menurunkan atau menaikkan odometer, simpan `OdometerEntryEntity(isCorrection = true, previousReadingKm = currentKm, readingKm = correctedKm, correctionReason = reason.trim())`, dan perbarui `currentOdometerKm` dalam satu transaksi.
- **Pengujian Milestone 2 (`test/` & `androidTest/`):**
  - `app/src/test/java/.../OdometerAuditPolicyTest.kt` (unit test JVM menggunakan fake DAO / policy validator):
    - Odometer normal naik/sama diterima; odometer normal turun ditolak.
    - Koreksi odometer turun diterima jika alasan terisi dan mencatat `previousReadingKm` sebagai jejak audit; koreksi tanpa alasan ditolak.
  - `app/src/androidTest/java/.../AppDatabaseTest.kt` (Room `inMemoryDatabaseBuilder` di Samsung S23):
    - Insert/query motor, cascade delete saat motor dihapus, konversi enum, transaksi `GarageRepository` untuk normal update vs koreksi audit.

### 2. Kriteria Lulus Milestone 2
- `testDebugUnitTest` lulus 100%.
- `assembleDebug` lulus.
- `connectedDebugAndroidTest` lulus di Samsung S23 (`AppLaunchTest` + `AppDatabaseTest`).
- Update `PROGRESS.md` (status M2 → `DONE`, catat hasil test), commit, merge `--no-ff` ke `main`, buat tag `milestone-2-verified`, lalu minta user klik **`Cmd + Shift + K`** di Android Studio untuk push + push tags.

---

## Ringkasan Blueprint Milestone 3–7 (Tetap Lingkup MVP)

- **M3 — Mesin Jadwal (Pure Kotlin + Unit Test):**
  - Menghitung `nextDueKm = baselineOdometerKm + intervalKm`, `nextDueDate = baselineDate + intervalDays`, `HYBRID` jatuh tempo mana yang tercapai lebih dulu.
  - Menangani baseline `null` (*Unknown Service History*) agar **tidak** dianggap baru diservis.
  - Menegakkan pemisahan: `REPLACEMENT` hanya mereset rule penggantian komponen terkait; `INSPECTION` (`GOOD`, `NEEDS_ATTENTION`, `REPLACE_REQUIRED`) **tidak** mereset jadwal penggantian dan `REPLACE_REQUIRED` **tidak** otomatis membuat record penggantian.
- **M4 — Manajemen Motor, Preset Vixion + Template Generik & Odometer UI:**
  - Dashboard semua motor, tambah/edit motor (menampilkan status konfirmasi varian untuk Genio 2022 / Vixion 2011 dan status riwayat servis tidak diketahui), preset Vixion & template Generik dengan label sumber (`Generic`/`Custom`, tanpa label `Manufacturer` bila belum ada sumber resmi), serta layar input & koreksi odometer + riwayat audit.
- **M5 — Pencatatan Penggantian, Inspeksi, Riwayat & Expense Tracking (IDR):**
  - Form penggantian terpisah dari form inspeksi, riwayat per motor, pencatatan & total biaya IDR.
- **M6 — Notifikasi (`WorkManager` + `NotificationManager`):**
  - Pengecekan berkala jarak, waktu, dan pengingat update odometer (dengan dokumentasi/penjelasan jujur bahwa Android dapat menunda eksekusi `WorkManager`).
- **M7 — Backup JSON Penuh, Restore Tervalidasi & Ekspor CSV:**
  - `kotlinx.serialization` JSON full backup lewat Storage Access Framework; restore wajib memvalidasi struktur/versi backup, meminta konfirmasi, menawarkan backup data saat ini sebelum menimpa, dan **tidak** auto-merge; ekspor laporan CSV.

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

Mulai dari Milestone 2 sesuai Blueprint di PROGRESS.md:
- Kerjakan di branch kerja baru `milestone/02-room-odometer` dari `main`.
- Sebutkan file yang akan dibuat atau diubah sebelum mulai mengedit kode.
- Jangan menyebut jadwal motor sebagai rekomendasi produsen tanpa sumber resmi (Genio 2022 dan varian Vixion masih belum dikonfirmasi).
- Tetap di lingkup MVP saja dan verifikasi seluruh test (`testDebugUnitTest`, `assembleDebug`, dan `connectedDebugAndroidTest` jika device tersambung) sebelum merge ke `main` dan membuat tag `milestone-2-verified`.
```
