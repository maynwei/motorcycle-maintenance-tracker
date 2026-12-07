# Motorcycle Maintenance Tracker — Progress & Handoff Tracker

Dokumen ini menjadi sumber kebenaran status pengerjaan mingguan dan dirancang agar **AI mana pun** bisa langsung melanjutkan pekerjaan atau melakukan *rollback* lewat Git tanpa kehilangan konteks.

> **Aturan produk, batasan MVP, aturan bisnis, dan detail motor yang belum dikonfirmasi tetap mengacu pada [HANDOVER.md](HANDOVER.md).**
> Jangan menyebut jadwal motor sebagai rekomendasi produsen tanpa sumber resmi. Varian **Yamaha Vixion 2011** dan tahun/varian **Honda Genio (perkiraan 2022)** tetap berstatus **belum dikonfirmasi**.

---

## Posisi Terkini

- **Repository:** `https://github.com/maynwei/motorcycle-maintenance-tracker.git`
- **Branch Stabil:** `main`
- **Checkpoint Terverifikasi Terakhir:** `milestone-1-verified`
- **Milestone Berikutnya:** **Milestone 2 — Skema Database Lokal (Room) & Audit Odometer**
- **Catatan Sesi Terakhir (2026-12-07):**
  - Milestone 0 (Environment Setup) dan Milestone 1 (Kerangka Proyek Compose + Smoke Tests) selesai dan diuji langsung di **Samsung Galaxy S23 (`SM_S911B`, Android 17 / API 37)**.
  - Proyek diinisialisasi ke Git dan disinkronkan ke GitHub sebelum memulai Milestone 2.

---

## Peta & Status Milestone MVP

| Milestone | Fokus | Status | Git Tag / Branch | Verifikasi Terakhir |
|---|---|---|---|---|
| **M0** | Environment Setup (Android Studio, SDK, ADB, S23 & AVD) | **DONE** | — | `adb devices -l`, SDK `android-37.0` |
| **M1** | Kerangka Gradle/Kotlin/Compose, Tema M3, EN/ID Strings, Smoke Tests | **DONE** | `milestone-1-verified` (`main`) | `testDebugUnitTest`, `assembleDebug`, `connectedDebugAndroidTest` (S23), launch di S23 |
| **M2** | Skema Database Lokal (Room + KSP), Model Domain & Audit Odometer | **NEXT** | Target: `milestone/02-room-odometer` → `milestone-2-verified` | Unit test repository/odometer + Room instrumentation test |
| **M3** | Mesin Perhitungan Jadwal (Jarak, Waktu, Hybrid) & Aturan Bisnis | **TODO** | Target: `milestone/03-schedule-engine` | Unit test skenario baseline, unknown history, inspeksi vs penggantian |
| **M4** | Manajemen Motor, Preset Vixion (berlabel sumber) + Template Generik, Input & Koreksi Odometer UI | **TODO** | Target: `milestone/04-garage-odometer-ui` | Unit test + UI test Compose |
| **M5** | Penggantian, Inspeksi (`Good`/`Needs Attention`/`Replace Required`), Riwayat & Expense Tracking (IDR) | **TODO** | Target: `milestone/05-maintenance-expenses` | Unit test + UI test Compose |
| **M6** | Notifikasi Jarak & Waktu (`WorkManager` + `NotificationManager`) | **TODO** | Target: `milestone/06-notifications` | Unit test worker + uji notifikasi di S23/emulator |
| **M7** | Backup JSON Penuh, Restore Tervalidasi (konfirmasi + backup sebelum timpa, tanpa auto-merge) & Ekspor CSV | **TODO** | Target: `milestone/07-backup-csv` | Unit test serialisasi/validasi + UI/E2E test |

---

## Environment & Perintah Verifikasi (Mac Apple Silicon)

- **Android Studio:** `/Applications/Android Studio.app` (`2026.2`)
- **Java / JDK (gunakan JBR bawaan Android Studio):** `/Applications/Android Studio.app/Contents/jbr/Contents/Home` (`OpenJDK 25.0.4.1`)
- **Android SDK:** `/Users/yanwei/Library/Android/sdk`
- **Stack Build Terkunci (`gradle/libs.versions.toml`):**
  - Gradle Wrapper: `9.6.0`
  - Android Gradle Plugin (AGP): `9.5.2` (built-in Kotlin `2.4.0`)
  - Compose BOM: `2026.02.01`
  - `minSdk = 26`, `compileSdk = 37`, `targetSdk = 37`
  - AndroidX Test: `androidx.test.ext:junit:1.3.0`, `androidx.test.espresso:espresso-core:3.7.0` *(catatan: Espresso `3.6.1` gagal refleksi `InputManager.getInstance` di Android 17 S23, sehingga wajib memakai `3.7.0`+)*
- **Perintah Wajib (Terminal Mac):**
  - Cek device:
    ```bash
    /Users/yanwei/Library/Android/sdk/platform-tools/adb devices -l
    ```
  - Unit test JVM:
    ```bash
    JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew testDebugUnitTest
    ```
  - Build APK Debug:
    ```bash
    JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew assembleDebug
    ```
  - Instrumentation test di perangkat / emulator:
    ```bash
    JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew connectedDebugAndroidTest
    ```

---

## Protokol Git Mingguan (Wajib untuk Setiap Sesi)

1. **Mulai milestone di branch kerja baru dari `main`:**
   ```bash
   git checkout main
   git checkout -b milestone/02-room-odometer
   ```
2. **Jangan merge ke `main` sebelum build & test milestone itu lulus.**
3. **Jika token AI hampir habis di tengah milestone:**
   - Commit progres sementara ke branch kerja dengan prefix `WIP: ...`, catat progres & sisa pekerjaan di bagian *Catatan Sesi Terakhir* di `PROGRESS.md`, lalu push branch tersebut (`git push -u origin milestone/02-...`). Jangan merge kode setengah jadi ke `main`.
4. **Saat milestone selesai & semua test lulus:**
   - Update tabel status dan *Catatan Sesi Terakhir* di `PROGRESS.md`.
   - Commit, merge ke `main`, beri tag resmi (`milestone-X-verified`), dan push ke GitHub:
     ```bash
     git checkout main
     git merge --no-ff milestone/02-room-odometer
     git tag -a milestone-2-verified -m "Milestone 2 verified: Room schema and odometer audit"
     git push origin main --tags
     ```
5. **Rollback jika bermasalah:**
   - Cek daftar checkpoint stabil dengan `git tag -l "milestone-*-verified"` dan lihat perubahan dengan `git log --oneline -n 15`.

---

## Template Prompt untuk Sesi Minggu Berikutnya (AI Mana Pun)

Salin dan kirim teks di bawah ini saat memulai sesi baru:

```text
Anda adalah mitra Product Analyst, Technical Architect, dan Android Development Consultant untuk proyek Motorcycle Maintenance Tracker milik saya.

Baca HANDOVER.md dan PROGRESS.md di root repo, lalu periksa status Git (`git status`, `git branch`, `git log --oneline -n 5`, `git tag -l`).
Lanjutkan dalam Bahasa Indonesia. Jangan mengulang keputusan atau pertanyaan yang sudah tercatat di HANDOVER.md.

Ikuti aturan:
- Gunakan milestone yang tercantum di PROGRESS.md dan kerjakan di branch kerja milestone sebelum merge ke main.
- Sebutkan file yang akan dibuat atau diubah sebelum melakukan implementasi.
- Jangan menyebut jadwal motor sebagai rekomendasi produsen tanpa sumber resmi (Genio 2022 dan varian Vixion masih belum dikonfirmasi).
- Tetap di lingkup MVP saja dan verifikasi hasil build/test sebelum merge, tag, dan update PROGRESS.md.
```
