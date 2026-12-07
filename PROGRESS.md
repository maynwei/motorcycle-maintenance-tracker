# Motorcycle Maintenance Tracker — Progress & Handoff Tracker

Dokumen ini menjadi sumber kebenaran status pengerjaan mingguan dan dirancang agar **AI mana pun** bisa langsung melanjutkan pekerjaan atau melakukan *rollback* lewat Git tanpa kehilangan konteks.

> **Aturan produk, batasan MVP, aturan bisnis, dan detail motor yang belum dikonfirmasi tetap mengacu pada [HANDOVER.md](HANDOVER.md).**
> Jangan menyebut jadwal motor sebagai rekomendasi produsen tanpa sumber resmi. Varian **Yamaha Vixion 2011** dan tahun/varian **Honda Genio (perkiraan 2022)** tetap berstatus **belum dikonfirmasi**.

---

## Posisi Terkini

- **Repository:** `https://github.com/maynwei/motorcycle-maintenance-tracker.git`
- **Branch Stabil:** `main` (`milestone-2-verified`)
- **Branch Aktif Sekarang:** `milestone/03-schedule-engine`
- **Status Milestone 3 (3A + 3B):** Seluruh kode & unit test **M3A + M3B sudah selesai**, `21/21` unit test JVM lulus, `assembleDebug` & `assembleDebugAndroidTest` lulus. **Tinggal 1 langkah verifikasi di perangkat fisik/emulator** (`connectedDebugAndroidTest`) sebelum merge ke `main` dan tag `milestone-3-verified` (saat verifikasi terakhir `adb devices -l` kosong karena Samsung S23 tidak tercolok).
- **Catatan Sesi Terakhir (2026-12-07):**
  - **M0 selesai:** Android Studio `2026.2`, JBR OpenJDK `25.0.4.1`, SDK `android-37.0`, AVD `Medium_Phone_API_37.0`, dan **Samsung Galaxy S23 (`SM_S911B`, Android 17 / API 37, `RRCW304F2YW`)**.
  - **M1 selesai (`milestone-1-verified`):** Kerangka proyek Gradle `9.6.0` / AGP `9.5.2` / Kotlin `2.4.0` / Compose BOM `2026.02.01`.
  - **M2 selesai (`milestone-2-verified`):** Skema Room `2.8.5` + KSP `2.3.15` (5 entity, 3 DAO, `AppDatabase`, `OdometerAuditPolicy`, `LocalGarageRepository`, `AppContainer`).
  - **M3A selesai (`24cbc43`):** `ScheduleCalculator` + `ScheduleSourcePolicy` + 9 unit test.
  - **M3B kode & unit test selesai di `milestone/03-schedule-engine`:**
    - `MaintenanceDao.kt`: tambah `updateRuleBaseline`.
    - `MaintenanceRepository.kt` (`LocalMaintenanceRepository`): `addRule` dengan `ScheduleSourcePolicy`, `recordReplacement` (hanya mereset rule replacement terkait), `recordInspection` (termasuk `REPLACE_REQUIRED`, tidak pernah mereset baseline dan tidak otomatis membuat replacement), serta `observeEvaluatedSchedules`.
    - `AppContainer.kt`: expose `maintenanceRepository`.
    - `MaintenanceRepositoryTest.kt`: 5 unit test JVM lulus (`testDebugUnitTest` total **21/21 lulus**).
    - `AppDatabaseTest.kt`: tambah instrumentation test `maintenanceRepository_separatesReplacementResetFromInspectionInRoom` (`assembleDebugAndroidTest` lulus).
  - **Catatan Push GitHub:** Kredensial GitHub tersimpan di internal **Android Studio**, sehingga setelah commit lokal user menekan **`Cmd + Shift + K`** dari Android Studio.

---

## Peta & Status Milestone MVP

| Milestone | Fokus | Status | Git Tag / Branch | Verifikasi |
|---|---|---|---|---|
| **M0** | Environment Setup (Android Studio, SDK, ADB, S23 & AVD) | **DONE** | — | `adb devices -l`, SDK `android-37.0` |
| **M1** | Kerangka Gradle/Kotlin/Compose, Tema M3, EN/ID Strings, Smoke Tests | **DONE** | `milestone-1-verified` (`main`) | `testDebugUnitTest`, `assembleDebug`, `connectedDebugAndroidTest` (S23) |
| **M2** | Skema Database Lokal (Room + KSP), Model Domain & Audit Odometer | **DONE** | `milestone-2-verified` (`main`) | `testDebugUnitTest` (7/7), `assembleDebug`, `connectedDebugAndroidTest` (3/3 di S23) |
| **M3A** | Mesin Perhitungan Jadwal (`ScheduleCalculator`) & Guard Sumber (`ScheduleSourcePolicy`) | **DONE** | `milestone/03-schedule-engine` | `testDebugUnitTest` (16/16), `assembleDebug` |
| **M3B** | `MaintenanceRepository` (Replacement Reset vs Inspection Non-Reset) + Room Test | **READY FOR DEVICE TEST** | `milestone/03-schedule-engine` → target `milestone-3-verified` | `testDebugUnitTest` (**21/21**), `assembleDebug`, `assembleDebugAndroidTest`; **belum** `connectedDebugAndroidTest` (S23 tidak tercolok) |
| **M4** | Manajemen Motor, Preset Vixion (berlabel `GENERIC`) + Template Generik, Input/Koreksi Odometer UI | **NEXT AFTER M3B TEST** | Target: `milestone/04-garage-odometer-ui` | Unit test + UI test Compose |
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

## Langkah Penutupan M3B (5 Menit di Awal Sesi Berikutnya)

1. Pastikan Samsung S23 tercolok (`adb devices -l` status `device`) atau jalankan emulator `Medium_Phone_API_37.0`.
2. Di branch `milestone/03-schedule-engine`, jalankan:
   ```bash
   JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew testDebugUnitTest connectedDebugAndroidTest
   ```
   *(Harus lulus `21/21` unit test dan `4/4` instrumentation test: `AppLaunchTest` 1 + `AppDatabaseTest` 3).*
3. Jika semua lulus, ubah status **M3B** menjadi **DONE** di `PROGRESS.md`, update status di `HANDOVER.md` menjadi `milestone-3-verified`, commit, merge ke `main`, dan beri tag:
   ```bash
   git checkout main
   git merge --no-ff milestone/03-schedule-engine -m "Merge milestone/03-schedule-engine: verified schedule engine and maintenance repository"
   git tag -a milestone-3-verified -m "Milestone 3 verified: schedule calculator, source guard, and replacement/inspection repository"
   ```
4. Minta user tekan `Cmd + Shift + K` di Android Studio (centang *Push tags*), lalu buat branch baru **`milestone/04-garage-odometer-ui`** dari `main` untuk masuk ke **Milestone 4**.

---

## Blueprint Detail Milestone 4 (Manajemen Motor, Preset/Template & Odometer UI)

### 0. Batasan Keras yang Wajib Dijaga di M4
- **Preset Vixion & Template Generik:**
  - Varian **Yamaha Vixion 2011** masih **belum dikonfirmasi**, dan **Honda Genio (perkiraan 2022)** tahun & variannya masih **belum dikonfirmasi**.
  - **DILARANG** melabeli preset Vixion atau template Generik sebagai `ScheduleSource.MANUFACTURER` tanpa sumber resmi! Gunakan **`ScheduleSource.GENERIC`** dengan `sourceReference` deskriptif yang jujur (mis. `"Generic 4-stroke commuter baseline — not an official manufacturer manual"`), serta tampilkan badge sumber di UI (`Manufacturer` / `Generic` / `Custom`) dan penanda jika varian belum dikonfirmasi.
- **Unknown Service History:**
  - Saat menambah motor baru tanpa riwayat servis yang diketahui (`hasUnknownServiceHistory = true`), aturan awal yang dibuat dari preset/template harus memiliki `baselineOdometerKm = null` dan `baselineDateEpochMillis = null` (sehingga `ScheduleCalculator` menampilkan status `UNKNOWN_BASELINE`, **bukan** `OK`).
- **Navigasi & ViewModel:**
  - Tambah `androidx.navigation:navigation-compose` & `androidx.lifecycle:lifecycle-viewmodel-compose` (cek versi kompatibel di `libs.versions.toml`) dan `Application` class / `AppContainer` di `MainActivity`.
  - Sebutkan semua file yang akan dibuat/diubah ke user sebelum mengedit kode.

### 1. Fitur UI Wajib di Milestone 4
1. **Dashboard Semua Motor (`GarageDashboardScreen`):**
   - Menampilkan daftar seluruh motor (`name`, `brand`/`model`/`year`, status konfirmasi varian bila `isVariantConfirmed == false`, `currentOdometerKm` dalam `km`, status ringkas riwayat servis tidak diketahui, serta ringkasan jadwal terdekat/overdue).
   - Tombol tambah motor (`+`) dan pemilih bahasa aplikasi **Inggris (default) / Bahasa Indonesia** (memperbarui `values/strings.xml` dan `values-in/strings.xml`).
2. **Form Tambah / Edit Motor (`AddEditMotorcycleScreen`):**
   - Input nama, merek, model, tahun (opsional), varian (opsional) + toggle/status *Variant confirmed*, odometer awal (`km`), toggle *Unknown prior service history*, serta pilihan **Terapkan Template Awal**:
     - *Preset Yamaha Vixion (Generic Baseline — varian 2011 belum dikonfirmasi)*
     - *Template Generik Motor Harian*
     - *Kosong (Atur jadwal Custom sendiri nanti)*
3. **Layar Detail Motor & Odometer (`MotorcycleDetailScreen` + `OdometerSheet/Screen`):**
   - Menampilkan info motor, daftar aturan jadwal hasil `ScheduleCalculator` (lengkap dengan badge `Generic`/`Custom`/`Manufacturer` + status `Unknown baseline` / `OK` / `Due soon` / `Overdue`), dan daftar **Audit Riwayat Odometer**.
   - Form **Update Odometer Normal** (menolak angka `< currentOdometerKm` dengan pesan error yang ramah + menawarkan opsi *Koreksi Odometer* jika memang salah input sebelumnya).
   - Form **Koreksi Odometer** (mengizinkan angka lebih rendah/tinggi tetapi wajib mengisi `Alasan koreksi`, tersimpan sebagai audit entry `isCorrection = true`).
4. **Pengujian M4:**
   - Unit test untuk template generator (memastikan tidak ada rule berlabel `MANUFACTURER` tanpa sumber resmi dan `hasUnknownServiceHistory = true` menghasilkan baseline `null`) + ViewModel test.
   - Compose UI test untuk tambah motor, tampil di dashboard, penolakan odometer turun normal, dan keberhasilan koreksi odometer beralasan.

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

## Template Prompt untuk AI / Sesi Berikutnya (Tutup M3B → Lanjut M4)

Salin dan kirim prompt ini saat melanjutkan di sesi atau akun/AI baru:

```text
Anda adalah mitra Product Analyst, Technical Architect, dan Android Development Consultant untuk proyek Motorcycle Maintenance Tracker milik saya.

Baca HANDOVER.md dan PROGRESS.md di root repo, lalu periksa status Git (`git status`, `git branch -a`, `git log --oneline -n 6`, `git tag -l`).
Lanjutkan dalam Bahasa Indonesia. Jangan mengulang keputusan atau pertanyaan yang sudah tercatat di HANDOVER.md.

Mulai dengan menyelesaikan penutupan Milestone 3B di branch `milestone/03-schedule-engine` sesuai PROGRESS.md:
1. Cek `adb devices -l` (jika Samsung S23 tercolok atau emulator dinyalakan), jalankan `./gradlew testDebugUnitTest connectedDebugAndroidTest` untuk memverifikasi `AppDatabaseTest` (termasuk test M3B), lalu update PROGRESS.md & HANDOVER.md, merge ke `main`, dan buat tag `milestone-3-verified`.
2. Setelah M3 selesai diverifikasi, buat branch baru `milestone/04-garage-odometer-ui` dari `main`, sebutkan daftar file yang akan dibuat/diubah sebelum mengedit kode, lalu kerjakan Milestone 4 sesuai Blueprint di PROGRESS.md.
3. Jangan menyebut jadwal motor sebagai rekomendasi produsen tanpa sumber resmi (Genio 2022 dan varian Vixion masih belum dikonfirmasi) dan tetap jaga lingkup MVP saja.
```
