# Rancangan M12 — fondasi multi-model

**Status:** rancangan saja; belum ada perubahan kode, skema, atau tes.
**Tujuan:** model motor menjadi sumber spesifikasi dan template servis; katalog mesin,
final drive, dan ban tidak lagi mengasumsikan satu model; data lama tetap utuh.

## Prinsip rancangan

1. Gunakan `modelId` stabil sebagai identitas model (contoh: `yamaha_vixion_3c1`,
   `honda_genio_110`), bukan pencocokan substring nama motor.
2. Pisahkan **spesifikasi model** (nilai/sumber pabrikan), **template servis** (apa yang
   perlu dirawat), **data aktual motor** (baseline dan pilihan pemilik), serta
   **katalog produk** (oli/ban yang dapat dipilih).
3. Nilai teknis pabrikan harus membawa sumber manual dan halaman; kebiasaan personal
   harus tetap bertanda `Personal`, bukan digabung ke rekomendasi pabrikan.
4. Baseline servis yang belum diketahui tetap null/unknown. Migrasi tidak boleh
   mengarang tanggal, odometer pemasangan ban, riwayat, atau produk yang dipakai.
5. Katalog dan template adalah data referensi ter-seed; pilihan aktual dan histori
   tetap milik masing-masing motor.

## Model dan spesifikasi

Tambahkan katalog model dengan primary key string stabil serta field terstruktur:

- pabrikan, nama/model code, jenis kendaraan (sport/matic), tahun/varian yang didukung;
- spesifikasi engine oil: SAE, JASO yang diizinkan, API minimum, kapasitas ganti rutin,
  kapasitas setelah pembongkaran, interval pabrikan dan sumber;
- spesifikasi final-drive/transmission oil: kategori, volume rutin/servis, interval km
  dan/atau waktu, sumber;
- ukuran ban OEM depan/belakang, tabel tekanan menurut posisi dan rentang beban,
  tipe ban dan sumber;
- aturan penting lain yang dibutuhkan template, beserta `sourceReference` dan halaman
  manual untuk setiap angka.

Interval penggantian engine oil pabrikan adalah data pada profil model, bukan konstanta
global: Vixion `3C1` = **3.000 km**, Genio = **4.000 km**. `personalOilTargetKm` juga
menjadi nilai awal per model/motor, bisa disunting pengguna, dan tetap berlabel
`Personal`, bukan rekomendasi pabrikan. Pertahankan aturan status M11-G tanpa perubahan:
`d < personal` = Good; personal sampai `min(manufacturer, oilLimit)` = Need Change;
di atas manufacturer sampai oilLimit = Need Attention; dan `d > oilLimit` = Overdue.
Hanya sumber angka manufacturer/personal yang berubah dari konstanta menjadi profil
model dan preferensi per motor. Batas waktu dan batas produk tetap berasal dari sumber
masing-masing di M11-G.

Contoh profil yang perlu dimasukkan setelah verifikasi:

| `modelId` | Profil dan data tervalidasi |
|---|---|
| `yamaha_vixion_3c1` | Vixion `3C1`; interval oli pabrikan 3.000 km dan personal target awal 2.000 km. Spesifikasi lain dari manual Vixion di `M8_SEED_CATALOG_AND_MANUAL.md`; kelas oli mesin MA/MA2 hanya berdasarkan manual tersebut. |
| `honda_genio_110` | Genio matic; interval oli pabrikan 4.000 km dan sumber teknis pada [GENIO_DATA.md](./GENIO_DATA.md). Personal target awal 3.000 km adalah default personal yang dapat diubah, bukan nilai pabrikan. Manual yang tersedia belum memastikan tahun/varian unit, jadi profil harus menandai cakupan varian dan meminta konfirmasi sebelum disajikan sebagai spesifikasi pasti. Ban bawaan pabrik: merek Federal; model dugaan FT 293, belum dikonfirmasi. |

### Tekanan ban menurut beban

Simpan tekanan sebagai baris spesifikasi dengan model, posisi ban, rentang beban,
tekanan dan sumber. Jangan menyimpan hanya satu nilai depan/belakang per model.

| Model | Rentang/kondisi beban | Depan | Belakang | Sumber/catatan |
|---|---|---:|---:|---|
| Vixion `3C1` | 0–90 kg | 25 psi | 29 psi | Manual Vixion `3C1-F8199-B3`, data yang dirangkum di `M8_SEED_CATALOG_AND_MANUAL.md` |
| Vixion `3C1` | 90–110 kg | 29 psi | 33 psi | Manual Vixion `3C1-F8199-B3`, data yang dirangkum di `M8_SEED_CATALOG_AND_MANUAL.md` |
| Genio | Solo dan berboncengan | 29 psi | 33 psi | Buku Pedoman Pemilik Genio, hlm. 105; sama untuk kedua kondisi |

Nama model tidak cukup untuk menyatakan kecocokan produk. Bila motor custom atau
variannya belum diketahui, `modelId` tetap null dan UI menjelaskan bahwa spesifikasi
pabrikan belum ditetapkan.

## Template komponen per model

Buat template master yang dihubungkan ke `modelId`. Template minimal memuat nama/key
komponen, jenis aktivitas (ganti/inspeksi), interval km/hari, sumber dan referensi,
serta kategori produk yang sesuai. Saat motor dibuat atau modelnya dipilih, salin
template menjadi aturan per-motor; penyuntingan aturan per motor tidak boleh mengubah
template master atau motor lain.

| Vixion `3C1` | Honda Genio |
|---|---|
| Engine Oil (manufacturer 3.000 km; personal target per motor) | Engine Oil (manufacturer 4.000 km; personal target per motor) |
| Oil Filter Element: inspeksi/pembersihan dan penggantian sesuai manual | Saringan kasa oli: bersihkan tiap 12.000 km |
| Spark Plug, Drive Chain, klep, dan komponen lain dari template/manual Vixion | Final Drive / Transmission Oil: 8.000 km atau 2 tahun, yang lebih dahulu |
| Komponen lain hanya setelah interval dan sumber dikonfirmasi | Minyak rem: ganti tiap 2 tahun |
|  | Drive Belt / V-belt |
|  | Air Filter dan Spark Plug sesuai interval manual |
|  | Roller Weight: interval belum ditetapkan |

Khusus template Vixion, jangan tambahkan `Oil Filter Cleaning` sebagai komponen
terpisah; operasi saringan oli dicatat sebagai inspeksi/pembersihan dan penggantian
sesuai manual. Larangan ini tidak berlaku untuk template Genio. Untuk Genio, interval
roller belum ditemukan pada manual yang tersedia; tampilkan sebagai belum ditetapkan,
bukan interval tebakan.

## Katalog oli dan kompatibilitas

- Pisahkan katalog oli dari katalog ban. Produk oli memiliki kategori eksplisit:
  `ENGINE` atau `FINAL_DRIVE`; jangan menampilkan oli gear pada dialog penggantian
  engine oil.
- Pertahankan satu identitas produk global agar produk tidak diduplikasi untuk setiap
  model. Hubungkan produk ke model melalui relasi kompatibilitas, dengan posisi
  penggunaan/category.
- Validasi engine oil terhadap spesifikasi model. Contoh: Genio pada manual yang
  tersedia mensyaratkan SAE 10W-30 dan JASO MB; Vixion memakai persyaratan dari manual
  `3C1` yang sudah dicatat. JASO untuk oli engine tidak diterapkan ke oli final drive.
- Simpan SAE/API/JASO, jenis base oil, ukuran kemasan, serta sumber klaim. Bila data
  produk tidak lengkap atau label batch berubah, tandai belum terverifikasi dan jangan
  menyimpulkan kompatibilitas otomatis hanya dari nama produk.
- Katalog kompatibilitas juga menentukan apakah suatu produk boleh dipilih dalam
  alur log. Riwayat M10 tetap merujuk ke product ID; jangan mengubah atau menghapus
  histori yang sudah ada.

## Katalog ban dan ban aktual per posisi

Katalog ban terpisah dari katalog oli, berisi merek/model, ukuran, tipe/konstruksi,
deskripsi dan model/posisi yang kompatibel. Data pemasangan disimpan per motor dan
per posisi (`FRONT`, `REAR`), bukan lagi sepasang field datar:

- relasi motor dan posisi;
- brand/model, ukuran, dan optional `tireCatalogId`;
- kode DOT terstruktur menjadi minggu (1–53) dan tahun empat digit;
- odometer saat ban dipasang (nullable untuk riwayat lama yang tidak diketahui);
- waktu pemasangan bila tersedia.

Jangan mengisi minggu DOT dari tahun produksi saja. Untuk data lama yang hanya punya
`frontTireProductionYear`/`rearTireProductionYear`, pertahankan tahunnya tanpa
mengarang minggu atau odometer pemasangan.

## Plat nomor, STNK, dan pengingat

- `registrationNumber` tetap menyimpan nomor TNKB; `registrationExpiryDate` berarti
  **tanggal berlaku STNK**. Label UI menjadi **STNK expiry date** agar berbeda jelas
  dari plat.
- Tambahkan `plateExpiryDate` nullable dan backup field yang sepadan. Input plat
  berbentuk `MM.YY`, divalidasi (bulan 01–12), lalu dinormalisasi ke hari terakhir
  bulan dalam ISO `yyyy-MM-dd`. Contoh dari pemilik Genio `06.27` menjadi
  `2027-06-30`.
- Pakai ulang `RegistrationExpiryEvaluator` dan jendela 30 hari. Evaluasi STNK dan
  plat sebagai dua jenis dokumen terpisah agar isi baris dashboard dan notifikasi
  tidak saling menimpa. Strip tetap ramping; tombol **Update STNK** dan **Update plat**
  membuka input yang sesuai.
- Profil selalu menyediakan kedua tindakan. Untuk plat, prefill tanggal lama + 5
  tahun; bila belum ada tanggal lama, jangan mengarang nilai lama. Saat menyimpan,
  konversi kembali ke representasi input `MM.YY`.
- `06.27` untuk Genio hanya diisi sebagai data pemilik saat onboarding M14, bukan
  sebagai nilai default semua Genio.

## Rencana satu migrasi Room v4 dan backup v4

Versi saat ini adalah Room v3 dan backup JSON v3. M12 harus merancang **satu migrasi
aditif `MIGRATION_3_4`**; instalasi v1/v2 tetap melewati rantai migrasi lama
v1→v2→v3→v4.

Ruang lingkup kandidat migrasi:

1. Buat master `motorcycle_models` dan `maintenance_component_templates`, beserta
   relasi model-kompatibilitas untuk produk oli dan ban.
2. Tambah `motorcycles.modelId` nullable dan `motorcycles.plateExpiryDate` nullable.
   Backfill hanya motor seed yang dapat dikenali dengan pasti; model/varian ambigu
   tetap null. Jangan mengubah nomor plat atau `registrationExpiryDate` (STNK).
3. Buat tabel ban-terpasang-per-motor/per-posisi. Salin brand, ukuran, dan tahun
   produksi dari field lama bila ada; DOT week dan odo pemasangan tetap null bila
   tidak diketahui. Pertahankan field legacy pada v4 sampai semua mapper/backup
   membaca format baru dengan benar.
4. Beri kategori pada katalog oli existing dengan default `ENGINE`; produk baru
   ditandai `FINAL_DRIVE` secara eksplisit. Isi relasi kompatibilitas model dari data
   seed yang telah diverifikasi, tanpa mengubah pilihan oli atau histori servis.
5. Seed profil/template dan kompatibilitas Genio/Vixion secara idempotent setelah
   migrasi. Jangan pernah menghapus custom rules atau data motor saat seed berjalan.
6. Tambahkan schema export v4 dan tes migrasi Room v3→v4 yang memverifikasi seluruh
   record lama tetap ada, semua kolom lama tetap bernilai, serta nilai baru nullable
   ketika tidak diketahui.

Backup JSON v4 menambahkan `modelId`, `plateExpiryDate`, dan daftar tire record per
posisi ke objek motor. Catalog/template adalah data referensi aplikasi, bukan salinan
master yang di-restore sebagai data pengguna. Validator tetap menerima schema
**1, 2, 3, dan 4**. Default untuk field v4 yang tidak ada harus membuat JSON v1–v3
tetap dapat dibaca; saat restore, data ban v1–v3 dipetakan dari field lama jika
tersedia, dan field baru yang tidak diketahui dibiarkan null. Jangan mewajibkan model
atau catalog ID untuk record historis.

### Risiko dan mitigasi

| Risiko | Mitigasi desain |
|---|---|
| Manual Genio yang tersedia mungkin tidak cocok dengan tahun/varian unit | Simpan tahun/varian dan referensi sumber; minta konfirmasi sebelum mengunci profil sebagai official. |
| Migrasi field ban datar ke baris per posisi dapat menghilangkan data | Migrasi copy-forward, pertahankan field lama, test tiap kombinasi null/parsial, dan jangan buat DOT week/odo sintetis. |
| Backup lawas tidak memiliki `modelId`, plate expiry, atau tire positions | Nullable/defaulted v4 fields dan fixture untuk JSON v1, v2, v3; round-trip v4, validasi restore tanpa katalog master. |
| ID produk oli saat ini dipakai oleh histori | Pertahankan ID, kategorikan existing product sebagai engine, jangan mengubah record lama. |
| JASO atau spesifikasi produk bisa berbeda antar-batch | Kompatibilitas berasal dari label/sumber terverifikasi dan model, bukan pencocokan nama produk. |
| Dua expiry date bisa membuat notifikasi tertimpa | Alert memuat jenis dokumen; gunakan notification identity/key berbeda per motor dan per jenis dokumen. |
| Tanggal `MM.YY` ambigu atau tidak valid | Validasi bulan, tetapkan aturan interpretasi tahun dua digit (20YY) dan akhir bulan; uji tahun kabisat dan Desember. |
| Data/model lama tidak cocok dengan katalog | `modelId` nullable; pertahankan motor custom dan histori tanpa memaksakan model. |

### Urutan implementasi

1. Setujui rancangan ini dan konfirmasi tahun/varian Genio serta manual yang berlaku.
2. Lengkapi matriks sumber spesifikasi/template Vixion dan Genio; tandai nilai yang
   belum ditemukan, khususnya interval roller.
3. Tetapkan identitas model, schema v4, aturan pemetaan migrasi, dan format backup v4
   sebelum mengedit kode.
4. Implementasikan migrasi `3→4`, schema export, seed idempotent, dan tes migrasi/data
   legacy terlebih dahulu.
5. Implementasikan DTO/validator/serializer backup v4 dan uji fixture JSON v1–v3,
   round-trip v4, restore, serta CSV tanpa mengubah histori.
6. Implementasikan repository serta template/model-specific oil/tire compatibility;
   uji pemilihan engine oil vs final-drive oil dan preservasi pilihan lama.
7. Adaptasikan UI profil, katalog dan servis untuk `modelId`; ganti seluruh
   `isVixionModel`/konstanta Vixion dengan lookup model. Jalankan pencarian regresi
   untuk memastikan tidak ada aturan berdasarkan nama/model substring.
8. Implementasikan data ban per posisi dan expiry plat/STNK, termasuk validator,
   strip/notifikasi 30 hari, tombol update, serta localization.
9. Jalankan tes migrasi/backup/unit/UI dan verifikasi visual sebelum menutup M12.
   Fitur umur/keausan ban dan pemisahan UX Tires vs Tire Pressure tetap mengikuti
   ruang lingkup M13.
