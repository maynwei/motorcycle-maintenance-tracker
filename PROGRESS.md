# Motorcycle Maintenance Tracker — Progress & Handoff Tracker

Dokumen ini menjadi sumber kebenaran status pengerjaan mingguan dan dirancang agar **AI mana pun** bisa langsung melanjutkan pekerjaan atau melakukan *rollback* lewat Git tanpa kehilangan konteks.

> **Aturan produk, batasan MVP, aturan bisnis, dan detail motor yang belum dikonfirmasi tetap mengacu pada [HANDOVER.md](HANDOVER.md).**
> Jangan menyebut jadwal motor sebagai rekomendasi produsen tanpa sumber resmi. Varian **Yamaha Vixion 2011** dan tahun/varian **Honda Genio (perkiraan 2022)** tetap berstatus **belum dikonfirmasi**.

---

## Posisi Terkini

- **Repository:** `https://github.com/maynwei/motorcycle-maintenance-tracker.git`
- **Branch Stabil:** `main` (`milestone-4-verified`)
- **Checkpoint Terverifikasi Terakhir:** `milestone-4-verified`
- **Milestone Berikutnya:** **Milestone 5 — Penggantian, Inspeksi (`Good`/`Needs Attention`/`Replace Required`), Riwayat & Expense Tracking (IDR)**
- **Catatan Sesi Terakhir (2026-12-07):**
  - **M0–M3 selesai (`milestone-1-verified` .. `milestone-3-verified`).**
  - **M4 selesai (`milestone-4-verified`):**
    - Ditambahkan `navigation-compose:2.10.2`, `lifecycle-*:2.11.1`, `appcompat:1.8.0`, `MotorcycleTrackerApp`, `AppLanguageManager` (EN default / ID via `AppCompatDelegate` + `locales_config.xml`).
    - Ditambahkan `MaintenanceTemplateCatalog` (`VIXION_GENERIC_BASELINE` & `GENERIC_COMMUTER` seluruhnya berlabel `ScheduleSource.GENERIC` dan baseline `null`, `CUSTOM_EMPTY`), serta `LocalGarageRepository.addMotorcycleWithPreset`, `updateMotorcycleProfile`, `deleteMotorcycle`.
    - Ditambahkan UI lengkap: `GarageDashboardScreen`, `AddEditMotorcycleScreen`, `MotorcycleDetailScreen` (daftar jadwal terhitung, tombol & dialog update/koreksi odometer, daftar audit riwayat odometer), `GarageUiComponents`, dan `AppNavGraph`.
    - **Verifikasi penuh di Mac + Samsung Galaxy S23:** `testDebugUnitTest` (**26/26 lulus**), `assembleDebug` lulus, `connectedDebugAndroidTest` di `SM-S911B - 17` (**5/5 lulus** termasuk E2E `GarageFlowUiTest`), dan APK terpasang serta berjalan di Samsung S23.
  - **Catatan Push GitHub:** Kredensial GitHub tersimpan di internal **Android Studio**, sehingga setelah commit & tag lokal user menekan **`Cmd + Shift + K`** (centang *Push tags*) dari Android Studio.

---

## Peta & Status Milestone MVP

| Milestone | Fokus | Status | Git Tag / Branch | Verifikasi |
|---|---|---|---|---|
| **M0** | Environment Setup (Android Studio, SDK, ADB, S23 & AVD) | **DONE** | — | `adb devices -l`, SDK `android-37.0` |
| **M1** | Kerangka Gradle/Kotlin/Compose, Tema M3, EN/ID Strings, Smoke Tests | **DONE** | `milestone-1-verified` (`main`) | `testDebugUnitTest`, `assembleDebug`, `connectedDebugAndroidTest` (S23) |
| **M2** | Skema Database Lokal (Room + KSP), Model Domain & Audit Odometer | **DONE** | `milestone-2-verified` (`main`) | `testDebugUnitTest` (7/7), `assembleDebug`, `connectedDebugAndroidTest` (3/3 di S23) |
| **M3** | Mesin Jadwal (M3A) + `MaintenanceRepository` Replacement vs Inspection (M3B) | **DONE** | `milestone-3-verified` (`main`) | `testDebugUnitTest` (21/21), `assembleDebug`, `connectedDebugAndroidTest` (4/4 di S23) |
| **M4** | Manajemen Motor, Preset Vixion (`GENERIC`) + Template Generik, Input/Koreksi Odometer UI, Switcher EN/ID | **DONE** | `milestone-4-verified` (`main`) | `testDebugUnitTest` (**26/26**), `assembleDebug`, `connectedDebugAndroidTest` (**5/5** di S23) |
| **M5** | Penggantian, Inspeksi (`Good`/`Needs Attention`/`Replace Required`), Riwayat & Expense Tracking (IDR) | **NEXT** | Target: `milestone/05-maintenance-expenses` → `milestone-5-verified` | Unit test + Compose UI test di S23 |
| **M6** | Notifikasi Jarak & Waktu (`WorkManager` + `NotificationManager`) | **TODO** | Target: `milestone/06-notifications` | Unit test worker + uji notifikasi di S23/emulator |
| **M7** | Backup JSON Penuh, Restore Tervalidasi (konfirmasi + backup sebelum timpa, tanpa auto-merge) & Ekspor CSV | **TODO** | Target: `milestone/07-backup-csv` | Unit test serialisasi/validasi + UI/E2E test |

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

## Blueprint Detail Milestone 5 (Penggantian, Inspeksi, Riwayat & Expense Tracking IDR)

### 0. Langkah Git Awal
```bash
git checkout main
git checkout -b milestone/05-maintenance-expenses
```
*(Sebutkan daftar file yang akan dibuat/diubah ke user sebelum mengedit kode.)*

### 1. Fitur & Aturan Wajib Milestone 5
1. **Aturan Perawatan Custom (`AddMaintenanceRuleDialog/Screen`):**
   - Tambah aturan baru per motor (`componentName`, `activityType` Replacement/Inspection, `intervalType` Distance/Time/Hybrid, `intervalKm`, `intervalDays`, `source` default `CUSTOM`, serta opsi `MANUFACTURER` hanya jika user mengisi `sourceReference` resmi).
2. **Pencatatan Penggantian (`LogReplacementScreen/Dialog`) — TERPISAH dari Inspeksi:**
   - Pilih komponen/rule replacement (atau ketik custom), odometer `km`, tanggal, catatan, serta **opsi langsung mencatat biaya IDR** (`ExpenseEntity` yang tertaut ke `maintenanceRecordId`).
   - Wajib memanggil `MaintenanceRepository.recordReplacement(...)` sehingga hanya rule replacement terkait yang baseline-nya di-reset (dan juga sinkronkan/catat odometer bila lebih tinggi lewat `GarageRepository` atau biarkan validasi jelas).
3. **Pencatatan Inspeksi (`LogInspectionScreen/Dialog`) — TERPISAH dari Penggantian:**
   - Pilih komponen/rule, odometer `km`, tanggal, outcome **`Good` / `Needs Attention` / `Replace Required`**, catatan, serta opsi biaya pemeriksaan (`IDR`).
   - Wajib memanggil `MaintenanceRepository.recordInspection(...)`: **dilarang** mereset baseline jadwal replacement dan **dilarang** otomatis membuat record replacement walaupun `Replace Required`.
4. **Pengeluaran Mandiri & Ringkasan Biaya (`Expenses`):**
   - Tambah `ExpenseRepository` / perluas `MaintenanceRepository` & `MaintenanceDao` untuk menambah/mengobservasi pengeluaran IDR (`amountIdr`), melihat total biaya per motor, serta filter/daftar riwayat perawatan + pengeluaran di `MotorcycleDetailScreen` (atau tab/sub-layar terstruktur).
5. **Pengujian M5:**
   - Unit test untuk pencatatan expense tertaut vs mandiri, total IDR, dan integrasi UI ViewModel replacement vs inspection.
   - Compose UI test di Samsung S23 memverifikasi: catat inspeksi `Replace Required` tidak mereset jadwal replacement, lalu catat penggantian terpisah mereset jadwal + menyimpan biaya IDR di riwayat.

---

## Ringkasan Blueprint Milestone 6–7 (Tetap Lingkup MVP)

- **M6 — Notifikasi (`WorkManager` + `NotificationManager`):** Pengecekan berkala jarak, waktu, dan pengingat update odometer (dengan penjelasan jujur bahwa Android dapat menunda eksekusi `WorkManager`).
- **M7 — Backup JSON Penuh, Restore Tervalidasi & Ekspor CSV:** `kotlinx.serialization` JSON full backup lewat Storage Access Framework; restore memvalidasi skema/versi, meminta konfirmasi, menawarkan backup data aktif sebelum menimpa, dan tanpa auto-merge; ekspor laporan CSV.

---

## Protokol Git Mingguan (Wajib untuk Setiap Sesi)

1. Mulai milestone di branch kerja baru dari `main` (`git checkout -b milestone/0X-...`).
2. Jangan merge ke `main` sebelum seluruh build & test milestone lulus.
3. Jika token AI hampir habis di tengah milestone: commit progres sementara dengan prefix `WIP: ...` di branch kerja, tulis sisa pekerjaan di *Catatan Sesi Terakhir* `PROGRESS.md`, lalu minta user push branch tersebut (jangan merge kode setengah jadi ke `main`).
4. Setelah milestone lulus: update `PROGRESS.md`, commit, merge `--no-ff` ke `main`, buat tag `milestone-X-verified`, dan minta user push (`Cmd + Shift + K`, centang *Push tags*) di Android Studio.

---

## Template Prompt untuk AI / Sesi Berikutnya (Mulai Milestone 5)

Salin dan kirim prompt ini saat melanjutkan di sesi atau akun/AI baru:

```text
Anda adalah mitra Product Analyst, Technical Architect, dan Android Development Consultant untuk proyek Motorcycle Maintenance Tracker milik saya.

Baca HANDOVER.md dan PROGRESS.md di root repo, lalu periksa status Git (`git status`, `git branch -a`, `git log --oneline -n 6`, `git tag -l`).
Lanjutkan dalam Bahasa Indonesia. Jangan mengulang keputusan atau pertanyaan yang sudah tercatat di HANDOVER.md.

Mulai Milestone 5 sesuai Blueprint di PROGRESS.md:
1. Buat branch kerja baru `milestone/05-maintenance-expenses` dari `main`.
2. Sebutkan daftar file yang akan dibuat atau diubah terlebih dahulu sebelum mulai mengedit kode.
3. Jaga aturan bisnis: inspeksi (termasuk Replace Required) tidak boleh mereset jadwal penggantian dan tidak boleh otomatis membuat record penggantian; seluruh biaya dicatat dalam IDR; jadwal tanpa sumber resmi tidak boleh berlabel Manufacturer.
4. Tetap di lingkup MVP saja dan verifikasi `testDebugUnitTest`, `assembleDebug`, serta `connectedDebugAndroidTest` sebelum merge ke `main`, update PROGRESS.md untuk M6, dan membuat tag `milestone-5-verified`.
```
