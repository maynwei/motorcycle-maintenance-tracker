# Motorcycle Maintenance Tracker — Backlog & Rencana Milestone

Disusun 2026-12-09. Basis: tag `v1-prototype-checkpoint` (`94b1430`) pada branch `milestone/10-polish`.
Aturan produk tetap mengacu pada [HANDOVER.md](../../HANDOVER.md); dokumen ini hanya menambah backlog dan rencana.

## Skala Prioritas

| Level | Arti |
|---|---|
| P0 | Risiko data hilang atau aplikasi crash |
| P1 | Informasi perawatan bisa salah, atau jaring pengaman belum ada |
| P2 | Mengganggu pemakaian sehari-hari |
| P3 | Kosmetik dan kerapian |

Usaha: **S** (satu file/teks), **M** (satu layar), **L** (data, skema, atau fitur baru).
Urutan kerja: prioritas tertinggi dulu, lalu item S sebagai kemenangan cepat. Item yang menyentuh layar yang sama dikerjakan dalam satu milestone.

## Keputusan Produk Baru (terkunci)

1. Inspeksi mereset **jadwal inspeksi komponennya sendiri**. Inspeksi tetap tidak mereset jadwal penggantian (aturan HANDOVER tidak berubah). Hasil `Replace Required` tidak otomatis membuat penggantian.
2. Pengingat **STNK 5 tahunan** dulu (pajak tahunan belum). Peringatan tampil di dashboard motor sebagai **baris ramping, bukan kartu**, hanya saat mendekati atau lewat tanggal. Tidak tampil di halaman Garasi.
3. **Tire Pressure** dihitung berdasarkan KM saja. **Tires** dihitung dari KM **dan** umur ban (hybrid).
4. Aplikasi harus siap multi-motor (Vixion dan Genio) sebelum data Genio dimasukkan: spesifikasi, komponen, katalog oli, dan katalog ban berbeda per motor.
5. Batas km/umur ban dan interval tekanan ban yang bukan dari produsen diberi sumber `Generic` atau `Custom`, bukan "rekomendasi produsen".

## Backlog

| # | Item | Prioritas | Usaha | Milestone |
|---|---|---|---|---|
| 8 | Inspeksi mereset jadwal inspeksi komponennya sendiri (6 dari 13 seed bertipe inspeksi tidak pernah berubah statusnya) | P1 | M | M11-A |
| 7 | Dialog Log: hilangkan kolom nama komponen kecuali komponen custom | P2 | S | M11-B |
| 1 | Kartu Components seimbang (tinggi seragam per baris) | P2 | S | M11-C |
| – | Tombol More menjadi Less saat panel terbuka; hapus teks "km since change" ganda di panel | P2 | S | M11-D |
| – | Kecilkan 12 PNG (2048 px, 4–7 MB) menjadi 512 px `.webp`; hapus salinan di `docs/assets/` | P1 | S | M11-E |
| 5 | Peringatan STNK di dashboard motor + tombol Update STNK | P2 | M | M11-F |
| 3,4,6 | Fondasi multi-motor: spesifikasi per model, komponen per model, Oil Catalog dan Tire Catalog terpisah, hapus asumsi Vixion | P1 | L | M12 |
| – | Masa berlaku plat nomor (TNKB): kolom tanggal nullable, input `MM.YY` disimpan sebagai akhir bulan ISO, pengingat 30 hari, dan aksi Update plat | P2 | M | M12 |
| 2 | Pisahkan Tires dan Tire Pressure; katalog ban bergambar dan berdeskripsi | P2 | L | M13 (bergantung M12) |
| – | Onboarding Honda Genio | P3 | L | M14 (bergantung M12) |
| – | Perbarui rujukan `.jpg`/`.avif` di `docs/M8_SEED_CATALOG_AND_MANUAL.md`; catat `installDebug` berhasil di PROGRESS | P3 | S | M11-E |

| 10 | Status oli 4 tingkat: 2.000 km (personal) > 3.000 km (pabrikan) > batas oli (merek atau generik). Merah hanya setelah batas oli, bobot peringatan makin besar tiap tingkat | P1 | M | M11-G |
| 11 | Tiap oli menampilkan rekomendasi km ganti beserta sumbernya (Manufacturer / Personal / Brand / Generic). Batas bawaan seed `oilMaxKm` (3.000 atau 2.500) adalah placeholder dan harus diganti | P1 | M | M11-G |
| 9 | Kartu komponen menampilkan spesifikasi bawaan dan deskripsi (jenis busi dan sebagainya) agar tahu harus beli apa. Data Vixion sudah ada di `docs/M8_SEED_CATALOG_AND_MANUAL.md` (mis. busi `NGK CR8E` / `DENSO U24ESR-N`, celah 0,7–0,8 mm) tetapi belum tampil di aplikasi | P2 | M | M12 (template komponen per model memuat teks spesifikasi dan sumber) |
| 12 | Tingkat bobot peringatan yang sama (personal < pabrikan < batas produk) untuk komponen lain | P2 | L (perlu skema) | M12 |

| 13 | Simpan data SIM sederhana untuk pengguna dan orang lain (mis. istri): pemegang, jenis SIM (A, C, dan sebagainya), tanggal kedaluwarsa, plus pengingat | P3 | L | M15 (rencana) |

Catatan lain yang masih dikumpulkan pengguna dari pengujian: tambahkan di bagian bawah tabel ini, lalu beri prioritas.

---

## Blueprint M11 — Perbaikan Kebenaran & Kerapian (tanpa perubahan skema Room/backup)

Langkah Git awal: `git checkout milestone/10-polish` lalu `git checkout -b milestone/11-correctness`.
Sebelum mengedit, sebutkan daftar file konkret. Jangan jalankan tes instrumentation di ponsel yang berisi data; pakai emulator, atau buat backup JSON dulu.

### M11-A — Inspeksi mereset jadwal inspeksi sendiri (P1)
- File: `data/repository/MaintenanceRepository.kt` (blok pembaruan baseline sekitar baris 356; saat ini hanya `REPLACEMENT` pada aturan `REPLACEMENT`).
- Aturan baru: jika `linkedRule` ada dan `linkedRule.activityType == activityType` (penggantian→penggantian, inspeksi→inspeksi), perbarui baseline `odometer` dan `tanggal`, dengan syarat catatan tidak lebih lama dari baseline yang ada.
- Tetap benar: inspeksi tidak mereset aturan penggantian; penggantian tidak mereset aturan inspeksi; `Replace Required` tidak membuat penggantian otomatis.
- Semua hasil inspeksi (`Good`, `Needs Attention`, `Replace Required`) tetap mereset jadwal inspeksi karena inspeksinya sudah dilakukan.
- Tes (`MaintenanceRepositoryTest`): inspeksi mereset aturan inspeksi; inspeksi tidak mengubah aturan penggantian; penggantian tidak mengubah aturan inspeksi; catatan lama tidak menimpa baseline yang lebih baru.
- Keputusan: catatan inspeksi lama yang sudah tersimpan tidak diperbaiki otomatis (data belum final). Jangan menulis migrasi data.

### M11-B — Dialog Log tanpa kolom nama komponen (P2)
- File: `ui/garage/MotorcycleDetailDialogs.kt` (`LogMaintenanceDialog`, kolom `input_maint_component` sekitar baris 173), `MotorcycleDetailViewModel.kt`.
- Jika `linkedRuleId != null`, tampilkan nama komponen sebagai judul/teks read-only, bukan kolom isian. Kolom tetap ada hanya untuk komponen custom (tanpa aturan terhubung). `AddRuleDialog` tidak berubah.
- Tes UI: log dari aturan tidak menampilkan kolom; log custom menampilkan kolom.

### M11-C — Kartu Components seimbang (P2)
- File: `ui/garage/MotorcycleDetailScreen.kt` (`ComponentSummaryCard`, baris `Row` di daftar Components).
- Samakan tinggi kartu dalam satu baris (mis. `IntrinsicSize.Min` + `fillMaxHeight()`), nama maksimal 2 baris dengan ellipsis. Uji nama panjang: "Steering & Swingarm Bearings", "Throttle Body & Injector".

### M11-D — More→Less dan teks ganda (P2)
- File: `MotorcycleDetailScreen.kt` (`MainMaintenanceCard`, `ComponentSummaryCard`, `MainMaintenanceDetailsPanel`), `values/strings.xml`, `values-in/strings.xml`.
- Tombol berlabel **Less** saat kartunya sedang terbuka; kartu aktif diberi penanda (warna/outline).
- Hapus baris "N km since change" pertama di `MainMaintenanceDetailsPanel` (sudah tampil di kartu). Pertahankan target personal dan spesifikasi oli.

### M11-E — Gambar dan dokumentasi (P1/P3)
- Ubah 12 PNG di `app/src/main/res/drawable-nodpi/` menjadi 512×512 `.webp` (target < 300 KB), nama dasar sama agar kode tidak berubah.
- Hapus salinan besar di `docs/assets/m8_seed/` (simpan satu referensi kecil bila perlu). Aset ilustrasi Genio lama belum dipakai di kode; boleh dipindah ke `docs/` saja.
- Perbarui rujukan `.jpg`/`.avif` di `docs/M8_SEED_CATALOG_AND_MANUAL.md` dan catat di `PROGRESS.md` bahwa `installDebug` ke Galaxy S23 berhasil.

### M11-F — Peringatan STNK di dashboard motor (P2; boleh dipisah menjadi M11b)
- Sumber data: `motorcycles.registrationExpiryDate` (sudah ada, tanpa perubahan skema). Jendela peringatan: 30 hari sebelum tanggal, sama dengan `REGISTRATION_REMINDER_LEAD_DAYS` di `MaintenanceNotificationEvaluator` (jadikan satu konstanta bersama).
- Tampilan: baris/strip ramping di bawah kartu Status pada `MotorcycleDetailScreen`; **bukan kartu**, tidak ada di Garasi. Dua keadaan: mendekati (kuning, "STNK berakhir dalam N hari") dan lewat (merah, "STNK lewat N hari"). Di luar jendela, strip tidak tampil.
- Aksi: tombol **Update STNK** pada strip membuka dialog tanggal (isi awal = tanggal lama + 5 tahun, validasi ISO `yyyy-MM-dd` dengan `isValidIsoDate`). Tombol yang sama juga tersedia permanen di layar Profil motor (`ProfileScreen.kt`, dekat tanggal STNK) untuk saat belum mendekati.
- Tambah metode sempit di `GarageRepository` (mis. `updateRegistrationExpiry(motorcycleId, isoDate)`) agar tidak perlu mengirim seluruh data motor.
- Tes: unit untuk logika status (tersembunyi, mendekati, lewat); UI untuk strip dan dialog; notifikasi 30 hari tetap berfungsi.

### M11-G — Status oli 4 tingkat dan rekomendasi per oli (P1, tanpa perubahan skema)
Mengubah aturan M8/M9 ("merah setelah 3.000 km"). Perbarui `PROGRESS.md`/`HANDOVER.md` dan tes batas terkait.
- File: `domain/oil/OilChangeEvaluator.kt` (+ enum status baru `NEED_ATTENTION`), `data/seed/M8SeedCatalog.kt` (baris `oilMaxKm = if (...) 3_000 else 2_500` adalah placeholder: ganti), `ui/garage/MotorcycleDetailScreen.kt` (`evaluateEngineOil`, `OilProductDetails`), `GarageDashboardViewModel.kt`, `ui/theme/Color.kt` (token status tingkat baru, oranye lebih pekat dari kuning), string EN/ID, `MaintenanceNotificationEvaluator` bila memakai status oli.
- Ambang (jarak sejak penggantian, `d`):
  - `personal` = `bike.personalOilTargetKm` (2.000), `manufacturer` = 3.000 (manual Vixion `3C1-F8199-B3`), `oilLimit` = batas merek bila ada, jika tidak batas generik menurut jenis oli.
  - `d < personal` → **Good**.
  - `personal ≤ d ≤ min(manufacturer, oilLimit)` → **Need Change** (kuning).
  - `manufacturer < d ≤ oilLimit` → **Need Attention** (oranye, bobot lebih besar; hanya ada jika `oilLimit > manufacturer`).
  - `d > oilLimit` → **Overdue** (merah). Jika `oilLimit` lebih rendah dari 3.000, batas oli itu yang menjadi batas merah (lebih ketat).
  - Baseline tidak ada → **Unknown Baseline** (tidak berubah).
- Batas generik (sumber `Generic`, dari catatan pengguna): semi-sintetik 5.000–7.500 km atau 4–6 bulan; full sintetik 10.000–15.000 km atau 6–12 bulan. **DISETUJUI (2026-12-09): batas bawah rentang dipakai sebagai garis merah**, yaitu semi-sintetik **5.000 km / 4 bulan (120 hari)** dan full sintetik **10.000 km / 6 bulan (180 hari)**. Jadwal dan status kendaraan tidak boleh disimpulkan dari odometer contoh.
- Jenis oli dibaca dari kolom `baseOil` di katalog. `oilMaxKm` hanya diisi bila merek benar-benar menerbitkan batas; selain itu `null` dan dipakai batas generik.
- UI: tiap oli menampilkan baris ringkas "Pabrikan 3.000 · Personal 2.000 · Merek/Generik N km" dengan label sumber masing-masing, tanpa mencampur sumber.
- Sumbu waktu (disetujui diterapkan): `OilChangeEvaluator` juga menerima hari sejak penggantian (dari `baselineDateEpochMillis` aturan). Garis merah waktu = batas bawah rentang bulan di atas (120 hari semi, 180 hari full) atau batas merek bila ada. Status akhir = yang terburuk dari sumbu jarak dan waktu. Menjelang garis merah memakai ambang "mendekati" hari yang sudah ada (`dueSoonDaysThreshold`).
  - Catatan konsekuensi: batas waktu generik (4 atau 6 bulan) lebih ketat daripada jadwal pabrikan Yamaha (365 hari). Sesuai aturan "batas yang lebih rendah menjadi garis merah", batas generik itulah yang dipakai. Jadwal aturan oli di database tetap hybrid 3.000 km / 365 hari berlabel `Manufacturer`; UI menampilkan kedua sumber terpisah.
  - Tanggal penggantian tidak diketahui → sumbu waktu `Unknown Baseline`, tidak dianggap aman.
- Tes: batas 1.999 / 2.000 / 3.000 / 3.001 / `oilLimit` / `oilLimit + 1`; oli semi vs full tanpa batas merek; batas merek lebih rendah dari 3.000; sumbu waktu (119/120/121 hari semi, 179/180/181 hari full); status terburuk dari dua sumbu; `M8SeedCatalogTest` menyesuaikan.

### Kriteria selesai M11
`testDebugUnitTest`, `assembleDebug`, dan `connectedDebugAndroidTest` (emulator atau ponsel setelah backup) lulus; review visual Garasi, dashboard motor (panel terbuka dan tertutup), Components, dialog Log; update `PROGRESS.md`; merge `--no-ff` ke `main`; tag `milestone-11-verified`.

---

## Rencana M12–M14 (belum detail)

### M12 — Fondasi multi-motor (mulai dengan dokumen desain, bukan kode)
Tulis `docs/MULTI_MODEL_DESIGN.md` dulu dan setujui bersama. Yang perlu diputuskan:
- Entitas **model motor** (merek, nama, tipe sport/matic, kelas JASO oli yang disyaratkan MA atau MB, interval oli pabrikan, kapasitas oli, ukuran ban OEM, tekanan ban) dan relasinya ke `motorcycles`.
- **Template komponen per model** (Vixion: rantai, klep; Genio: v-belt, roller, oli gardan, dst).
- **Oil Catalog** dan **Tire Catalog** terpisah, dengan kompatibilitas per model (misalnya filter oli berdasarkan kelas JASO).
- Hapus asumsi Vixion dari kode: `OilChangeEvaluator.isVixionModel(...)`, konstanta interval Vixion, katalog oli statis di dalam kode.
- Satu migrasi saja: Room v4 dan backup v4 (kompatibel mundur v1–v3).
- **Masa berlaku plat nomor (TNKB):** tambah kolom tanggal nullable pada tabel motor, disertakan dalam migrasi Room v4 dan backup v4. Format input plat `MM.YY` disimpan sebagai tanggal ISO pada hari terakhir bulan tersebut. Peringatan menggunakan ulang `RegistrationExpiryEvaluator` (jendela 30 hari), berupa baris ramping di dashboard dan notifikasi. Sediakan tombol **Update plat** di baris peringatan dan di Profil, dengan tanggal awal = tanggal lama + 5 tahun. Data tanggal hanya diisi pengguna secara lokal, bukan sebagai nilai seed. Ubah label **Registration expiry date** menjadi **STNK expiry date** agar tidak tertukar dengan tanggal berlaku plat.

### M13 — Tires dan Tire Pressure
- Dua aturan terpisah: **Tires** (hybrid KM + umur ban; umur dari tahun produksi ban, label `Generic`/`Custom`) dan **Tire Pressure** (KM saja).
- Katalog ban bergambar dengan deskripsi; mulai dari Pirelli Diablo Rosso Sport.
- Umur ban baru terhitung setelah tahun produksi (kode DOT) dan KM saat ban dipasang diisi; sebelum itu statusnya `Unknown Baseline`.

### M14 — Onboarding Genio
Seed profil, komponen matic, oli dengan kelas JASO yang sesuai, dan ban. Membutuhkan data dari pengguna (lihat bawah).

### M15 — Dokumen SIM (rencana, belum detail)
Permintaan pengguna (2026-12-09): menyimpan data SIM diri sendiri dan orang lain (mis. istri) secara ringkas sebagai pengingat masa berlaku. Bagian dari aplikasi perawatan karena fungsinya membantu mengingat.
- **Data minimal:** nama pemegang, jenis SIM (pilihan A dan C, boleh ditambah jenis lain), tanggal kedaluwarsa, catatan opsional. **Nomor SIM dan foto tidak disimpan** (nomor identitas sensitif, dan backup JSON berupa teks biasa yang bisa berpindah ke tempat lain).
- **Model data:** tabel baru untuk pemegang dan SIM, terpisah dari motor (SIM melekat pada orang, bukan motor). Migrasi bersifat penambahan tabel saja (aman), jadi dibuat sebagai migrasi terpisah setelah M12 agar M12 tidak membengkak. Backup JSON naik versi dan tetap menerima versi lama; ekspor CSV disesuaikan.
- **Tampilan:** layar "Dokumen" di menu More, bukan di Garasi. Pengingat berupa notifikasi sistem dengan jendela 30 hari (sama dengan STNK, nanti bisa diatur) dan peringatan di layar Dokumen. Pola logika kedaluwarsa dipakai ulang dari peringatan STNK (M11-F); STNK bisa dipindah ke kerangka yang sama kelak.
- **Disetujui (2026-12-09):** peringatan hanya lewat notifikasi dan layar Dokumen (tanpa penanda di Garasi); jendela pengingat 30 hari.
- **Keputusan produk yang berubah:** `HANDOVER.md` menyebut "satu pengguna pribadi". Perangkat tetap dipakai satu orang, tetapi aplikasi menyimpan data dokumen orang lain. Perbarui `HANDOVER.md` saat dikerjakan.
- **Tes:** status kedaluwarsa (aman, mendekati, lewat), pengingat notifikasi, backup round-trip termasuk data SIM, migrasi tanpa mengubah tabel yang ada.

---

## Data yang perlu disiapkan pengguna

- **Vixion:** tahun produksi ban Pirelli (kode DOT di dinding ban), odometer saat ban dipasang.
- **Genio:** tahun dan varian, data STNK, odometer, buku manual (kapasitas dan jenis oli, interval servis, ukuran dan tekanan ban, daftar komponen termasuk v-belt dan oli gardan).

## Keputusan Terjawab (2026-12-09)

1. Interval cek **Tire Pressure**: 1.000 km, sumber `Custom`. (Disetujui.)
2. Jadwal **Tires**, hanya sebagai penanda "saatnya diperiksa/dipertimbangkan ganti"; keputusan ganti tetap dari kondisi fisik (tread wear indicator / ban botak):
   - **KM:** 10.000 km sejak ban dipasang, sumber `Custom` (tebakan awal, bukan angka produsen; Michelin tidak memberi angka km, dan ban belakang aus lebih cepat dari depan). Sesuaikan setelah ada data keausan nyata, misalnya dari odometer saat penggantian ban berikutnya.
   - **Umur:** 5 tahun sejak tanggal produksi (kode DOT), sumber `Generic`. Acuan: Michelin menyarankan inspeksi profesional tiap tahun setelah 5 tahun dan penggantian maksimal 10 tahun sejak produksi; aturan "ganti di 5 tahun" sendiri berasal dari kebiasaan pengendara, bukan kewajiban produsen. Jangan ditulis sebagai rekomendasi produsen.
   - Jendela "mendekati" untuk ban perlu lebih longgar dari bawaan (500 km / 14 hari): usul 1.500 km dan 180 hari.
3. Jendela peringatan STNK: 30 hari. (Disetujui.)
