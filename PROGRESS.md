# Motorcycle Maintenance Tracker — Progress & Handoff Tracker

Dokumen ini menjadi sumber kebenaran status pengerjaan mingguan dan dirancang agar **AI mana pun** bisa langsung melanjutkan pekerjaan atau melakukan *rollback* lewat Git tanpa kehilangan konteks.

> **Aturan produk, batasan MVP, aturan bisnis, dan detail motor yang belum dikonfirmasi tetap mengacu pada [HANDOVER.md](HANDOVER.md).**
> Jangan menyebut jadwal motor sebagai rekomendasi produsen tanpa sumber resmi. Varian **Yamaha Vixion 2011** dan tahun/varian **Honda Genio (perkiraan 2022)** tetap berstatus **belum dikonfirmasi**.

---

## Posisi Terkini

- **Repository:** `https://github.com/maynwei/motorcycle-maintenance-tracker.git`
- **Branch Stabil:** `main` (`milestone-5-verified`)
- **Checkpoint Terverifikasi Terakhir:** `milestone-5-verified`
- **Milestone Berikutnya:** **Milestone 6 — Notifikasi Jarak & Waktu (`WorkManager` + `NotificationManager`)**
- **Catatan Sesi Terakhir (2026-12-07):**
  - **M0–M4 selesai (`milestone-1-verified` .. `milestone-4-verified`).**
  - **M5 selesai (`milestone-5-verified`):**
    - `MaintenanceDao` & `LocalMaintenanceRepository`: `observeTotalExpensesIdr`, `observeAllExpenses`, `recordStandaloneExpense`, `deleteExpense`, `deleteRule`, pencatatan biaya IDR opsional tertaut transaksi di `recordReplacement` / `recordInspection`, sinkronisasi naik odometer bila servis lebih tinggi, serta guard baseline agar riwayat lama tidak menimpa baseline lebih baru.
    - `MotorcycleDetailScreen` (4 tab: **Schedules**, **History**, **Expenses**, **Odometer**) + `MotorcycleDetailDialogs`: dialog terpisah untuk **Log Replacement** vs **Log Inspection** (`Good`, `Needs Attention`, `Replace Required` tanpa mereset jadwal penggantian + tombol *Log Replacement Separately*), **Add Expense (IDR)**, dan **Add Schedule Rule** (menegakkan `ScheduleSourcePolicy`).
    - `GarageDashboardScreen`: ringkasan total biaya IDR per motor.
    - **Verifikasi penuh di Mac + Samsung Galaxy S23:** `testDebugUnitTest` (**29/29 lulus**), `assembleDebug` lulus, `connectedDebugAndroidTest` di `SM-S911B - 17` (**6/6 lulus** termasuk `MaintenanceAndExpensesUiTest`), dan APK terpasang serta berjalan di Samsung S23.
  - **Catatan Push GitHub:** Kredensial GitHub tersimpan di internal **Android Studio**, sehingga setelah commit & tag lokal user menekan **`Cmd + Shift + K`** (centang *Push tags*) dari Android Studio.

---

## Peta & Status Milestone MVP

| Milestone | Fokus | Status | Git Tag / Branch | Verifikasi |
|---|---|---|---|---|
| **M0** | Environment Setup (Android Studio, SDK, ADB, S23 & AVD) | **DONE** | — | `adb devices -l`, SDK `android-37.0` |
| **M1** | Kerangka Gradle/Kotlin/Compose, Tema M3, EN/ID Strings, Smoke Tests | **DONE** | `milestone-1-verified` (`main`) | `testDebugUnitTest`, `assembleDebug`, `connectedDebugAndroidTest` (S23) |
| **M2** | Skema Database Lokal (Room + KSP), Model Domain & Audit Odometer | **DONE** | `milestone-2-verified` (`main`) | `testDebugUnitTest` (7/7), `assembleDebug`, `connectedDebugAndroidTest` (3/3 di S23) |
| **M3** | Mesin Jadwal (M3A) + `MaintenanceRepository` Replacement vs Inspection (M3B) | **DONE** | `milestone-3-verified` (`main`) | `testDebugUnitTest` (21/21), `assembleDebug`, `connectedDebugAndroidTest` (4/4 di S23) |
| **M4** | Manajemen Motor, Preset Vixion (`GENERIC`) + Template Generik, Input/Koreksi Odometer UI, Switcher EN/ID | **DONE** | `milestone-4-verified` (`main`) | `testDebugUnitTest` (26/26), `assembleDebug`, `connectedDebugAndroidTest` (5/5 di S23) |
| **M5** | Penggantian, Inspeksi (`Good`/`Needs Attention`/`Replace Required`), Riwayat, Custom Rule & Expense Tracking (IDR) | **DONE** | `milestone-5-verified` (`main`) | `testDebugUnitTest` (**29/29**), `assembleDebug`, `connectedDebugAndroidTest` (**6/6** di S23) |
| **M6** | Notifikasi Jarak & Waktu (`WorkManager` + `NotificationManager`) | **NEXT** | Target: `milestone/06-notifications` → `milestone-6-verified` | Unit test worker/evaluator + uji notifikasi di S23/emulator |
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

## Blueprint Detail Milestone 6 (Notifikasi Jarak & Waktu)

### 0. Langkah Git Awal
```bash
git checkout main
git checkout -b milestone/06-notifications
```
*(Sebutkan daftar file yang akan dibuat/diubah ke user sebelum mengedit kode.)*

### 1. Fitur & Aturan Wajib Milestone 6
1. **Dependencies (`libs.versions.toml` & `app/build.gradle.kts`):**
   - Tambah `androidx.work:work-runtime-ktx` dan `androidx.work:work-testing` (untuk unit/instrumentation test worker).
   - Izin `POST_NOTIFICATIONS` di `AndroidManifest.xml` (Android 13+/API 33+) + permintaan izin runtime yang ramah di UI (tidak memaksa crash jika ditolak).
2. **Evaluator & Formatter Notifikasi (Pure Kotlin + Unit Test):**
   - `MaintenanceNotificationEvaluator`: membaca semua motor, aturan aktif (`ScheduleCalculator`), serta mendeteksi:
     - Perawatan yang **`OVERDUE`** atau **`DUE_SOON`** (membedakan pemicu jarak/waktu/`both`).
     - Pengingat berkala **update odometer** (jika pembacaan odometer terakhir sudah melewati interval hari yang dikonfigurasi, misalnya 14/30 hari — `HANDOVER.md`: *"Pembaruan odometer bisa kapan saja dan boleh memakai pengingat berkala"*).
3. **`WorkManager` + `NotificationManager`:**
   - `NotificationChannel` terpisah untuk pengingat perawatan dan pengingat update odometer.
   - `MaintenanceReminderWorker` (`CoroutineWorker`) berjalan berkala lewat `PeriodicWorkRequestBuilder` (default 1 hari sekali) + tombol uji/pengaturan notifikasi di UI (enable/disable pengingat perawatan, enable/disable pengingat odometer berkala, dan tombol *Check reminders now* untuk verifikasi langsung!).
   - **Kejujuran teknis (wajib di UI & dokumentasi):** tampilkan catatan jelas bahwa **Android dapat menunda pekerjaan `WorkManager`** demi penghematan baterai (`Doze`/`App Standby`), sehingga notifikasi tidak dijamin tepat pada satu menit tertentu.
4. **Pengujian M6:**
   - Unit test `MaintenanceNotificationEvaluatorTest` (deteksi due/overdue per motor + odometer reminder stale threshold).
   - Instrumentation test `MaintenanceReminderWorkerTest` dengan `WorkManagerTestInitHelper` / `TestListenableWorkerBuilder`.

---

## Ringkasan Blueprint Milestone 7 (Tetap Lingkup MVP)

- **M7 — Backup JSON Penuh, Restore Tervalidasi & Ekspor CSV:**
  - `kotlinx.serialization` JSON full backup lewat Storage Access Framework (`CreateDocument` / `OpenDocument`).
  - Restore wajib: memvalidasi skema/versi JSON, meminta konfirmasi eksplisit, menawarkan backup data aktif saat ini sebelum menimpa, dan **tidak** menggabungkan data secara otomatis (*no auto-merge*).
  - Ekspor laporan CSV (riwayat perawatan & pengeluaran IDR) lewat Storage Access Framework.

---

## Protokol Git Mingguan (Wajib untuk Setiap Sesi)

1. Mulai milestone di branch kerja baru dari `main` (`git checkout -b milestone/0X-...`).
2. Jangan merge ke `main` sebelum seluruh build & test milestone lulus.
3. Jika token AI hampir habis di tengah milestone: commit progres sementara dengan prefix `WIP: ...` di branch kerja, tulis sisa pekerjaan di *Catatan Sesi Terakhir* `PROGRESS.md`, lalu minta user push branch tersebut (jangan merge kode setengah jadi ke `main`).
4. Setelah milestone lulus: update `PROGRESS.md`, commit, merge `--no-ff` ke `main`, buat tag `milestone-X-verified`, dan minta user push (`Cmd + Shift + K`, centang *Push tags*) di Android Studio.

---

## Template Prompt untuk AI / Sesi Berikutnya (Mulai Milestone 6)

Salin dan kirim prompt ini saat melanjutkan di sesi atau akun/AI baru:

```text
Anda adalah mitra Product Analyst, Technical Architect, dan Android Development Consultant untuk proyek Motorcycle Maintenance Tracker milik saya.

Baca HANDOVER.md dan PROGRESS.md di root repo, lalu periksa status Git (`git status`, `git branch -a`, `git log --oneline -n 6`, `git tag -l`).
Lanjutkan dalam Bahasa Indonesia. Jangan mengulang keputusan atau pertanyaan yang sudah tercatat di HANDOVER.md.

Mulai Milestone 6 sesuai Blueprint di PROGRESS.md:
1. Buat branch kerja baru `milestone/06-notifications` dari `main`.
2. Sebutkan daftar file yang akan dibuat atau diubah terlebih dahulu sebelum mulai mengedit kode.
3. Jaga aturan bisnis: Android dapat menunda WorkManager sehingga notifikasi tidak boleh dijanjikan tepat pada menit tertentu; dukung pengingat perawatan (jarak/waktu) serta pengingat berkala update odometer.
4. Tetap di lingkup MVP saja dan verifikasi `testDebugUnitTest`, `assembleDebug`, serta `connectedDebugAndroidTest` sebelum merge ke `main`, update PROGRESS.md untuk M7, dan membuat tag `milestone-6-verified`.
```
