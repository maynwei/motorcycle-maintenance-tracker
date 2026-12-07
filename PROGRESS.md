# Motorcycle Maintenance Tracker — Progress & Handoff Tracker

Dokumen ini menjadi sumber kebenaran status pengerjaan mingguan dan dirancang agar **AI mana pun** bisa langsung melanjutkan pekerjaan atau melakukan *rollback* lewat Git tanpa kehilangan konteks.

> **Aturan produk, batasan MVP, aturan bisnis, dan detail motor yang belum dikonfirmasi tetap mengacu pada [HANDOVER.md](HANDOVER.md).**
> Jangan menyebut jadwal motor sebagai rekomendasi produsen tanpa sumber resmi. Varian **Honda Genio (perkiraan 2022)** dan ukuran OEM buku panduan Vixion tetap berstatus **belum dikonfirmasi**.

---

## Posisi Terkini

- **Repository:** `https://github.com/maynwei/motorcycle-maintenance-tracker.git`
- **Branch Stabil:** `main` (`milestone-5-verified`)
- **Checkpoint Terverifikasi Terakhir:** `milestone-5-verified`
- **Urutan Disepakati:** Selesaikan **M6 (Notifikasi)** → **M7 (Backup JSON + Restore + CSV)** → **M8 (Personalization Pack: Pre-seeded Vixion 3C1, STNK/Ban, Oil Database, Icon/Gambar, UI Referensi)**
- **Milestone Berikutnya:** **Milestone 6 — Notifikasi Jarak & Waktu (`WorkManager` + `NotificationManager`)**
- **Catatan Sesi Terakhir (2026-12-07):**
  - **M0–M5 selesai (`milestone-1-verified` .. `milestone-5-verified`):** `29/29` unit test & `6/6` S23 instrumentation test lulus.
  - **Konsultasi Requirement Personalisasi (Disetujui):**
    - Data STNK **Yamaha `3C1 V-IXION 150` (2010, Merah, `B 3515 TDL`, STNK s/d `02-08-2027`, Pajak `Rp 233.000`, ban `90/80-17` & `130/70-17`)** terkonfirmasi dan dicatat di `HANDOVER.md` + `PROGRESS.md`.
    - Kebutuhan *My-Bike First*, tombol *Reset Trial*, *Oil Database* (5 oli `10W-40` awal), *Tire/STNK fields*, icon komponen, siluet kategori motor, local image picker, dan penyesuaian UI (menunggu gambar referensi user) dijadwalkan di **Milestone 8** setelah fondasi MVP (**M6** & **M7**) selesai.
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
| **M6** | Notifikasi Jarak & Waktu (`WorkManager` + `NotificationManager`) | **NEXT** | Target: `milestone/06-notifications` → `milestone-6-verified` | Unit test evaluator + instrumentation test worker di S23 |
| **M7** | Backup JSON Penuh, Restore Tervalidasi (konfirmasi + backup sebelum timpa, tanpa auto-merge) & Ekspor CSV | **TODO** | Target: `milestone/07-backup-csv` | Unit test serialisasi/validasi + UI/E2E test |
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
   - Tambah `androidx.work:work-runtime-ktx` dan `androidx.work:work-testing`.
   - Izin `POST_NOTIFICATIONS` di `AndroidManifest.xml` (Android 13+/API 33+) + permintaan izin runtime yang ramah di UI.
2. **Evaluator & Formatter Notifikasi (Pure Kotlin + Unit Test):**
   - `MaintenanceNotificationEvaluator`: membaca semua motor, aturan aktif (`ScheduleCalculator`), serta mendeteksi:
     - Perawatan yang **`OVERDUE`** atau **`DUE_SOON`** (membedakan pemicu jarak/waktu/`both`).
     - Pengingat berkala **update odometer** (jika pembacaan odometer terakhir melewati interval hari yang dikonfigurasi).
3. **`WorkManager` + `NotificationManager`:**
   - `NotificationChannel` terpisah untuk pengingat perawatan dan pengingat update odometer.
   - `MaintenanceReminderWorker` (`CoroutineWorker`) berjalan berkala lewat `PeriodicWorkRequestBuilder` (default 1 hari sekali) + pengaturan notifikasi & tombol *Check reminders now* di UI.
   - **Kejujuran teknis (wajib di UI & dokumentasi):** tampilkan catatan jelas bahwa **Android dapat menunda pekerjaan `WorkManager`** demi penghematan baterai, sehingga notifikasi tidak dijamin tepat pada satu menit tertentu.
4. **Pengujian M6:**
   - Unit test `MaintenanceNotificationEvaluatorTest` + instrumentation test `MaintenanceReminderWorkerTest`.

---

## Blueprint Milestone 7 & 8

### Milestone 7 — Backup JSON Penuh, Restore Tervalidasi & Ekspor CSV (Akhir MVP Inti)
- `kotlinx.serialization` JSON full backup lewat Storage Access Framework (`CreateDocument` / `OpenDocument`).
- Restore wajib: memvalidasi skema/versi JSON, meminta konfirmasi eksplisit, menawarkan backup data aktif saat ini sebelum menimpa, dan **tidak** menggabungkan data secara otomatis (*no auto-merge*).
- Ekspor laporan CSV (riwayat perawatan & pengeluaran IDR) lewat Storage Access Framework.

### Milestone 8 — Personalization & Catalog Pack (Pasca-MVP, Setelah M6 & M7)
1. **My-Bike First & Pre-seeded Vixion (`3C1 V-IXION 150` 2010):**
   - Saat database baru dibuat atau lewat tombol **"Reset ke Profil Awal Vixion"** (dialog konfirmasi aman) di Pengaturan, sediakan profil awal Yamaha `3C1 V-IXION 150` (2010, Merah, Nopol `B 3515 TDL`, STNK s/d `02-08-2027`, Pajak `Rp 233.000`, ban depan `90/80-17`, ban belakang `130/70-17`) dengan preset aturan berlabel `GENERIC`, sambil tetap mempertahankan `+ Tambah Motor` (untuk Genio nanti).
2. **Data STNK/Pajak & Spesifikasi Ban:**
   - Migrasi Room v1→v2 menambah field opsional STNK (`plateNumber`, `color`, `stnkValidUntilEpochMillis`, `annualTaxIdr`), `bodyType` (`NAKED`/`MATIC`/`SPORT`), dan ban (`frontTireSize`, `rearTireSize`, ring `17"` / `12"`), plus update skema Backup JSON v2.
   - Pengingat tahunan masa berlaku STNK dapat dihubungkan ke `NotificationManager` M6.
3. **Oil Database (`oil_products`):**
   - Tabel katalog oli terpisah (`brand`, `name`, `viscosity`, `apiGrade`, `jasoStandard` (`MA`/`MA2`/`MB`), `baseType` (`Full Synthetic`/`Synthetic`/`Mineral`), `volumeLiters`, `recommendedIntervalKm`/`Days` berlabel `Custom`/`Catalog` — bukan klaim pabrikan motor, serta foto lokal opsional).
   - Seed 5 oli awal user (`10W-40`, `1L`, cocok untuk kopling basah `JASO MA`/`MA2`; catat peringatan bahwa `JASO MB` khusus matic/kopling kering):
     1. Castrol POWER1 Ultimate 4T (`10W-40`, API `SP`, `JASO MA2`, `1L`, Full Synthetic)
     2. Castrol POWER1 4T (`10W-40`, API `SP`, `JASO MA2`, `1L`, Synthetic)
     3. Yamahalube Engine Oil Super Sport (`10W-40`, API `SL`, `JASO MA`, `1L`, Full Synthetic)
     4. TotalEnergies Hi-Perf 4T 700 (`10W-40`, API `SN`, `JASO MA2`, `1L`, Full Synthetic)
     5. Motul GP Ultimate 4T (`10W-40`, API `SP`, `JASO MA2`, `1L`, Full Synthetic)
   - Integrasi pemilih oli pada form **Log Replacement** untuk Engine Oil.
4. **Visual, Icon Komponen & UI Referensi:**
   - Vector drawable (SVG) untuk icon komponen (`Engine Oil`, `Oil Filter`, `Spark Plug`, `Tire`, `Brake`, `Chain`) & siluet kategori motor (`Naked`, `Matic`, `Sport`).
   - Local image picker (disimpan di storage internal app) untuk foto motor pribadi, gambar botol oli, dan ban (Michelin, Pirelli, dll.) tanpa membundel aset merek berhak cipta ke repo.
   - Penyesuaian tata letak UI mengikuti gambar referensi yang akan dikirim user.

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
4. Tetap di lingkup MVP saja (urutan M6 → M7 → M8) dan verifikasi `testDebugUnitTest`, `assembleDebug`, serta `connectedDebugAndroidTest` sebelum merge ke `main`, update PROGRESS.md untuk M7, dan membuat tag `milestone-6-verified`.
```
