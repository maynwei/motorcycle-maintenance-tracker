# Motorcycle Maintenance Tracker — Progress & Handoff Tracker

Dokumen ini menjadi sumber kebenaran status pengerjaan mingguan dan dirancang agar **AI mana pun** bisa langsung melanjutkan pekerjaan atau melakukan *rollback* lewat Git tanpa kehilangan konteks.

> **Aturan produk, batasan MVP, aturan bisnis, dan detail motor yang belum dikonfirmasi tetap mengacu pada [HANDOVER.md](HANDOVER.md).**
> Jangan menyebut jadwal motor sebagai rekomendasi produsen tanpa sumber resmi. Varian **Yamaha Vixion 2011** dan tahun/varian **Honda Genio (perkiraan 2022)** tetap berstatus **belum dikonfirmasi**.

---

## Posisi Terkini

- **Repository:** `https://github.com/maynwei/motorcycle-maintenance-tracker.git`
- **Branch Stabil:** `main` (`milestone-3-verified`)
- **Checkpoint Terverifikasi Terakhir:** `milestone-3-verified`
- **Milestone Berikutnya:** **Milestone 4 — Manajemen Motor, Preset Vixion (`GENERIC`) + Template Generik, dan Input/Koreksi Odometer UI**
- **Catatan Sesi Terakhir (2026-12-07):**
  - **M0 selesai:** Android Studio `2026.2`, JBR OpenJDK `25.0.4.1`, SDK `android-37.0`, AVD `Medium_Phone_API_37.0` (juga terverifikasi dapat boot headless di Mac ini), dan **Samsung Galaxy S23 (`SM_S911B`, Android 17 / API 37, `RRCW304F2YW`)**.
  - **M1 selesai (`milestone-1-verified`):** Kerangka proyek Gradle `9.6.0` / AGP `9.5.2` / Kotlin `2.4.0` / Compose BOM `2026.02.01`.
  - **M2 selesai (`milestone-2-verified`):** Skema Room `2.8.5` + KSP `2.3.15` (5 entity, 3 DAO, `AppDatabase`, `OdometerAuditPolicy`, `LocalGarageRepository`, `AppContainer`).
  - **M3 selesai (`milestone-3-verified`):**
    - **M3A:** `ScheduleCalculator` + `ScheduleSourcePolicy`.
    - **M3B:** `MaintenanceDao.updateRuleBaseline`, `LocalMaintenanceRepository` (`addRule`, `recordReplacement`, `recordInspection`, `observeEvaluatedSchedules`), dan `AppContainer.maintenanceRepository`.
    - **Verifikasi penuh di Mac + Samsung S23:** `testDebugUnitTest` (**21/21 lulus**), `assembleDebug` lulus, dan `connectedDebugAndroidTest` di `SM-S911B - 17` (**4/4 lulus**: `AppDatabaseTest` 3 + `AppLaunchTest` 1).
  - **Catatan Push GitHub:** Kredensial GitHub tersimpan di internal **Android Studio**, sehingga setelah commit & tag lokal user menekan **`Cmd + Shift + K`** (centang *Push tags*) dari Android Studio.

---

## Peta & Status Milestone MVP

| Milestone | Fokus | Status | Git Tag / Branch | Verifikasi |
|---|---|---|---|---|
| **M0** | Environment Setup (Android Studio, SDK, ADB, S23 & AVD) | **DONE** | — | `adb devices -l`, SDK `android-37.0` |
| **M1** | Kerangka Gradle/Kotlin/Compose, Tema M3, EN/ID Strings, Smoke Tests | **DONE** | `milestone-1-verified` (`main`) | `testDebugUnitTest`, `assembleDebug`, `connectedDebugAndroidTest` (S23) |
| **M2** | Skema Database Lokal (Room + KSP), Model Domain & Audit Odometer | **DONE** | `milestone-2-verified` (`main`) | `testDebugUnitTest` (7/7), `assembleDebug`, `connectedDebugAndroidTest` (3/3 di S23) |
| **M3** | Mesin Jadwal (M3A) + `MaintenanceRepository` Replacement vs Inspection (M3B) | **DONE** | `milestone-3-verified` (`main`) | `testDebugUnitTest` (**21/21**), `assembleDebug`, `connectedDebugAndroidTest` (**4/4** di S23) |
| **M4** | Manajemen Motor, Preset Vixion (berlabel `GENERIC`) + Template Generik, Input/Koreksi Odometer UI | **NEXT** | Target: `milestone/04-garage-odometer-ui` → `milestone-4-verified` | Unit test template/ViewModel + Compose UI test di S23 |
| **M5** | Penggantian, Inspeksi (`Good`/`Needs Attention`/`Replace Required`), Riwayat & Expense Tracking (IDR) | **TODO** | Target: `milestone/05-maintenance-expenses` | Unit test + UI test Compose |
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

## Blueprint Detail Milestone 4 (Manajemen Motor, Preset/Template & Odometer UI)

### 0. Langkah Git Awal
```bash
git checkout main
git checkout -b milestone/04-garage-odometer-ui
```
*(Sebutkan daftar file yang akan dibuat/diubah ke user sebelum mengedit kode.)*

### 1. Batasan Keras yang Wajib Dijaga di M4
- **Preset Vixion & Template Generik:**
  - Varian **Yamaha Vixion 2011** masih **belum dikonfirmasi**, dan **Honda Genio (perkiraan 2022)** tahun & variannya masih **belum dikonfirmasi**.
  - **DILARANG** melabeli preset Vixion atau template Generik sebagai `ScheduleSource.MANUFACTURER` tanpa sumber resmi! Gunakan **`ScheduleSource.GENERIC`** dengan `sourceReference` deskriptif yang jujur (mis. `"Generic commuter baseline — not an official manufacturer manual"`), tampilkan badge sumber di UI (`Manufacturer` / `Generic` / `Custom`), dan tampilkan penanda jelas jika varian motor belum dikonfirmasi (`isVariantConfirmed == false`).
- **Unknown Service History:**
  - Saat menambah motor dengan `hasUnknownServiceHistory = true`, aturan awal dari preset/template wajib memakai `baselineOdometerKm = null` dan `baselineDateEpochMillis = null` (status `UNKNOWN_BASELINE`, **bukan** `OK`).

### 2. Rencana File & Fitur M4
- **Build & Application DI:**
  - `gradle/libs.versions.toml` + `app/build.gradle.kts`: tambah `androidx.navigation:navigation-compose`, `androidx.lifecycle:lifecycle-viewmodel-compose`, `androidx.lifecycle:lifecycle-runtime-compose`, dan `androidx.appcompat:appcompat` (untuk switch bahasa `AppCompatDelegate.setApplicationLocales` atau simpan preference lokal + `LocaleListCompat`).
  - `MotorcycleTrackerApp.kt` (Android `Application` menyimpan `AppContainer`) + daftarkan di `AndroidManifest.xml`.
- **Template Domain (`domain/template/MaintenanceTemplateCatalog.kt`):**
  - Menyediakan preset **Yamaha Vixion (Generic Baseline)** dan **Generic Commuter Motorcycle** dengan seluruh rule berlabel `ScheduleSource.GENERIC` (tanpa klaim resmi produsen) + opsi `CUSTOM_EMPTY`.
  - Helper `GarageRepository` / `MaintenanceRepository` untuk membuat motor sekaligus menerapkan aturan template dalam satu transaksi (atau `applyTemplateToMotorcycle`).
- **UI & ViewModel (`ui/garage/` & `MainActivity.kt`):**
  - `GarageDashboardScreen` + `GarageDashboardViewModel`: menampilkan seluruh motor (`name`, `brand`/`model`/`year`, badge varian belum dikonfirmasi, odometer `km`, penanda unknown service history, ringkasan jumlah jadwal overdue/due soon/unknown), tombol `+`, serta switcher bahasa EN (default) / ID.
  - `AddEditMotorcycleScreen` + `AddEditMotorcycleViewModel`: form tambah/edit motor + pilihan template awal (`Vixion Generic Preset`, `Generic Commuter Template`, `None`).
  - `MotorcycleDetailScreen` + `MotorcycleDetailViewModel`: profil motor, daftar jadwal hasil `ScheduleCalculator` + badge sumber (`Generic`/`Custom`/`Manufacturer`), tombol cepat **Update Odometer** & **Correct Odometer** (dialog/sheet: normal menolak angka turun, koreksi mengizinkan dengan wajib alasan) + daftar **Audit Riwayat Odometer**.
  - `app/src/main/res/values/strings.xml` & `app/src/main/res/values-in/strings.xml`: lengkapi seluruh string UI M4 dalam EN & ID.
- **Pengujian M4:**
  - Unit test: `MaintenanceTemplateCatalogTest` (memastikan tidak ada rule berlabel `MANUFACTURER` tanpa referensi resmi dan `hasUnknownServiceHistory = true` menghasilkan baseline `null`) + `GarageViewModelTest`.
  - Compose UI test (`androidTest`): tambah motor baru dari form, tampil di dashboard, tolak penurunan odometer normal di UI, dan simpan koreksi odometer beralasan hingga tampil di riwayat audit.

---

## Ringkasan Blueprint Milestone 5–7 (Tetap Lingkup MVP)

- **M5 — Pencatatan Penggantian, Inspeksi, Riwayat & Expense Tracking (IDR):** Form penggantian terpisah dari inspeksi (`Good`, `Needs Attention`, `Replace Required`), riwayat per motor, pencatatan & total biaya IDR (`MaintenanceDao` + `ExpenseEntity` + UI).
- **M6 — Notifikasi (`WorkManager` + `NotificationManager`):** Pengecekan berkala jarak, waktu, dan pengingat update odometer (dengan penjelasan jujur bahwa Android dapat menunda eksekusi `WorkManager`).
- **M7 — Backup JSON Penuh, Restore Tervalidasi & Ekspor CSV:** `kotlinx.serialization` JSON full backup lewat Storage Access Framework; restore memvalidasi skema/versi, meminta konfirmasi, menawarkan backup data aktif sebelum menimpa, dan tanpa auto-merge; ekspor laporan CSV.

---

## Protokol Git Mingguan (Wajib untuk Setiap Sesi)

1. Mulai milestone di branch kerja baru dari `main` (`git checkout -b milestone/0X-...`).
2. Jangan merge ke `main` sebelum seluruh build & test milestone lulus.
3. Jika token AI hampir habis di tengah milestone: commit progres sementara dengan prefix `WIP: ...` di branch kerja, tulis sisa pekerjaan di *Catatan Sesi Terakhir* `PROGRESS.md`, lalu minta user push branch tersebut (jangan merge kode setengah jadi ke `main`).
4. Setelah milestone lulus: update `PROGRESS.md`, commit, merge `--no-ff` ke `main`, buat tag `milestone-X-verified`, dan minta user push (`Cmd + Shift + K`, centang *Push tags*) di Android Studio.

---

## Template Prompt untuk AI / Sesi Berikutnya (Mulai Milestone 4)

Salin dan kirim prompt ini saat melanjutkan di sesi atau akun/AI baru:

```text
Anda adalah mitra Product Analyst, Technical Architect, dan Android Development Consultant untuk proyek Motorcycle Maintenance Tracker milik saya.

Baca HANDOVER.md dan PROGRESS.md di root repo, lalu periksa status Git (`git status`, `git branch -a`, `git log --oneline -n 6`, `git tag -l`).
Lanjutkan dalam Bahasa Indonesia. Jangan mengulang keputusan atau pertanyaan yang sudah tercatat di HANDOVER.md.

Mulai Milestone 4 sesuai Blueprint di PROGRESS.md:
1. Buat branch kerja baru `milestone/04-garage-odometer-ui` dari `main`.
2. Sebutkan daftar file yang akan dibuat atau diubah terlebih dahulu sebelum mulai mengedit kode.
3. Jangan menyebut jadwal motor sebagai rekomendasi produsen tanpa sumber resmi (Genio 2022 dan varian Vixion masih belum dikonfirmasi; preset Vixion harus memakai ScheduleSource.GENERIC).
4. Tetap di lingkup MVP saja dan verifikasi `testDebugUnitTest`, `assembleDebug`, serta `connectedDebugAndroidTest` sebelum merge ke `main`, update PROGRESS.md untuk M5, dan membuat tag `milestone-4-verified`.
```
