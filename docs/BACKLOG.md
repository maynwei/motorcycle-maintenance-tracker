# Backlog

Keputusan produk tetap mengacu pada [HANDOVER.md](../HANDOVER.md). Aturan pengelolaan backlog dan milestone ada di [WORKFLOW.md](WORKFLOW.md). Rencana lama yang telah selesai disimpan di [archive/BACKLOG_ARCHIVE.md](archive/BACKLOG_ARCHIVE.md).

## Daftar Pekerjaan

| ID | Item | Prioritas | Usaha | Milestone | Status | Hash |
|---|---|---:|:---:|---|---|---|
| 8 | Inspeksi mereset jadwal inspeksi komponennya sendiri, tanpa mereset jadwal penggantian. | P1 | M | M11-A | Done | `59f6bd2` |
| 7 | Dialog Log tidak mengizinkan pengubahan nama komponen pada aturan yang sudah terhubung. | P2 | S | M11-B | Done | `6883c26` |
| 1 | Kartu Components seimbang dan nama komponen panjang ditangani. | P2 | S | M11-C | Done | `6b49a0a` |
| M11-D | Tombol More/Less dan rincian komponen tanpa informasi jarak ganda. | P2 | S | M11-D | Done | `6cef82f` |
| M11-E | Aset aplikasi diperkecil/dioptimalkan dan rujukan dokumentasi diperbarui. | P1 | S | M11-E | Done | `5015fc2` |
| 5 | Peringatan STNK 30 hari, tombol pembaruan, dan notifikasi. | P2 | M | M11-F | Done | `b9a72ad`, `18bc3ac` |
| 10 | Status oli empat tingkat memakai target personal, interval pabrikan, dan batas oli yang bersumber. | P1 | M | M11-G | Done | `8c33d24` |
| 11 | Rekomendasi oli menampilkan interval serta sumber yang benar; batas seed tanpa sumber bukan rekomendasi merek. | P1 | M | M11-G | Done | `8c33d24` |
| 3, 4, 6 | Fondasi multi-model, spesifikasi/template per model, katalog oli terpisah, dan penghapusan asumsi Vixion global. | P1 | L | M12 | Done | `a740276`, `4dc5f56`, `5e49809` |
| M12-PLATE | Masa berlaku plat terpisah dari STNK, input MM.YY, peringatan, aksi pembaruan, dan notifikasi. | P2 | M | M12 | Done | `c9ab60c`, `aeea587`, `1b88c4f` |
| 2 | Aturan Tires dan Tire Pressure terpisah; katalog, logging, DOT, dan status per posisi. | P2 | L | M13 | Done | `4ceb446`, `6c1a9e2`, `fadf533`, `5862d4d` |
| M14-01 | Koreksi dashboard/ban, validasi DOT, katalog ban Profil, dan tekanan sesuai sumber. | P1 | M | M14 | Done | `650aa7a`, `d51be06`, `8c2b294` |
| 9 | Spesifikasi bawaan komponen ditampilkan hanya bila ada angka dan sumber yang terverifikasi. | P2 | M | M14 | Done | `d84056f` |
| M15-01 | Onboarding dan seed Honda Genio, aturan dengan baseline kosong, serta pemetaan foto model. | P2 | L | M15 | Done | `3e68629`, `7f927bd` |
| M16-01 | Restore menanam Genio bila belum ada; katalog gambar, target oli Genio 2.000 km, teks Tire Pressure, dan chip komponen sekunder per model dengan fallback motor legacy tanpa modelId. | P1 | L | M16 | Done | `5cb7bf6`, `1cb4d12`, `66fc350`, `5f7c7f7`, `6b92836`, `ccaeded`, `e16844a` |
| M17-01 | Polish katalog dan status: label Good menggantikan OK; Unknown Baseline seragam; peringatan wet clutch hanya untuk model berkopling basah; catatan kecocokan netral untuk pilihan pemilik; ban Genio 20.000 km (Custom); Roller Genio 25.000 km / 730 hari (Custom); katalog oli per model/jenis (10W-40, 10W-30 matic, oli gardan); katalog ban per ukuran velg (17 inci, 12 inci). | P1 | L | M17 | In progress | — |
| 13 | Dokumen SIM dengan pengingat 30 hari; tidak menyimpan nomor SIM atau foto. | P3 | L | M18 | Planned | — |
| 12 | Oli gardan terpilih per motor dan bobot peringatan bertingkat untuk komponen lain (perubahan skema). | P2 | L | M19 | Planned | — |
| L-01 | Pemilik mengisi masa berlaku plat Vixion (08.30). | P2 | S | — | Planned | — |
| L-02 | Pemilik mengisi odometer pemasangan ban Genio. | P2 | S | — | Planned | — |
| L-03 | PDF manual dan aset sumber di `docs/` belum terlacak Git; pemilik memutuskan menyimpan di luar repo atau meng-commit-nya. | P2 | S | — | Planned | — |

## Blueprint M17 — Polish Katalog dan Status

**Branch aktif:** `milestone/17-catalog-polish`.

### Berkas yang diperkirakan berubah

- Data/katalog: `app/src/main/java/com/motorcycletracker/data/seed/M8SeedCatalog.kt`, `M8DataInitializer.kt`, `TireCatalog.kt`, `app/src/main/java/com/motorcycletracker/data/local/entity/MotorcycleModelEntity.kt`, `OilProductEntity.kt`, dan `MotorcycleModelOilCompatibilityEntity.kt`.
- UI/label: `app/src/main/java/com/motorcycletracker/ui/profile/ProfileScreen.kt`, `app/src/main/java/com/motorcycletracker/ui/garage/MotorcycleDetailScreen.kt`, `MotorcycleDetailDialogs.kt`, `AddEditMotorcycleScreen.kt`, `app/src/main/res/values/strings.xml`, dan `app/src/main/res/values-in/strings.xml`.
- Unit tests: `app/src/test/java/com/motorcycletracker/M8SeedCatalogTest.kt`, `TireCatalogTest.kt`, `OilChangeEvaluatorTest.kt`, dan `GarageOnboardingAndViewModelTest.kt`.
- UI tests: `app/src/androidTest/java/com/motorcycletracker/M8PersonalizationUiTest.kt` dan `TireProfileAndDashboardUiTest.kt`.

### Aturan dan tes wajib

- Ganti label status OK menjadi Good dan samakan istilah Unknown Baseline di seluruh alur serta kedua bahasa.
- Perbarui aturan Genio yang sudah tersimpan secara idempoten hanya jika masih sama dengan bawaan lama: Tires `intervalKm = 10.000`, `source = CUSTOM`; Roller Weight `intervalKm = null`, `source = GENERIC`. Jangan menimpa nilai yang diubah pemilik atau menyentuh baseline maupun riwayat. Setelah pembaruan, Tires Genio 20.000 km tetap mempertahankan umur 5 tahun; Roller Weight menjadi HYBRID 25.000 km / 730 hari, `source = CUSTOM`, `sourceReference = "Owner decision; manual interval not found"`.
- Tires Vixion tetap 10.000 km. Tambahkan kecocokan model Genio untuk `castrol_scooter_gear_oil` dengan kategori `FINAL_DRIVE`.
- Tentukan kebutuhan peringatan wet clutch dari data model (JASO MA/MA2 untuk Vixion, MB untuk Genio), bukan percabangan per motor di UI.
- Pilihan pemilik tampil sebagai catatan netral "Pilihan pemilik; cek label produk" dengan warna `onSurfaceVariant`; gunakan merah hanya untuk ketidakcocokan nyata, yaitu oli MB pada Vixion.
- Katalog oli harus difilter per model dan jenis oli (10W-40, 10W-30 matic, oli gardan); katalog ban harus memisahkan ukuran velg 17 inci dan 12 inci.
- Tambahkan tes batas interval Custom, pemfilteran katalog model/kategori/ukuran, konsistensi label, serta peringatan wet-clutch untuk model yang perlu dan yang tidak perlu. UI test memastikan katalog/status yang sesuai tampil per model.

### Kriteria selesai

- Tidak ada label OK yang tersisa untuk status Good dan Unknown Baseline konsisten.
- Katalog oli/ban dan peringatan kompatibilitas tidak menyiratkan verifikasi yang belum ada; interval Genio memakai sumber Custom.
- `testDebugUnitTest`, `assembleDebug`, dan `connectedDebugAndroidTest` lulus pada target yang disetujui.
- Tidak ada migrasi skema yang direncanakan untuk M17. Jika implementasi membutuhkan perubahan skema, hentikan dan evaluasi ulang scope sebelum menulis migrasi.
