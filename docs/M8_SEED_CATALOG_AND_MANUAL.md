# Milestone 8 / 9 — Seed Catalog, Aset Gambar & Data Resmi Yamaha V-IXION (`3C1`)

Dokumen ini menyimpan seluruh aset visual, data resmi **Buku Petunjuk Pemilik Yamaha V-IXION (`3C1-F8199-B3`)**, dan spesifikasi **Database Oli Awal (`oil_products`)** sebagai bahan seeding dan referensi **Milestone 8 (Personalization & Catalog Pack)**.

---

## 1. Profil Motor Utama & Foto (plat Vixion)

- **Nama / Panggilan:** Vixion Merah (`3C1`)
- **Merk / Tipe STNK:** Yamaha / `3C1 V-IXION 150`
- **Tahun Pembuatan:** `2010`
- **Warna:** `Merah`
- **Nopol:** plat Vixion
- **Odometer Awal Perkiraan (Pre-seed):** `100.000 km` *(wajib mudah diubah/dirapikan user lewat koreksi atau set baseline awal)*
- **Masa Berlaku STNK:** `02-08-2027`
- **Pajak Tahunan:** `Rp 233.000`
- **Foto Motor Asli:** aset motor Vixion di `app/src/main/res/drawable-nodpi/`.
- **Ban Terpasang Saat Ini (User):** **Pirelli Diablo Rosso Sport** — Depan `90/80-17 46S` (rating depan dikonfirmasi pemilik), Belakang `130/70-17 62S` (listing produk Pirelli); tahun produksi ban belum diketahui. Catatan lama menyebut batas rekomendasi maksimal belakang `110/70-17` dan perlu dikonfirmasi.
- **Foto Ban Terpasang:** `../app/src/main/res/drawable-nodpi/tire_pirelli_diablo_rosso_sport.webp`
- **Referensi Tampilan UI:** `docs/assets/m8_seed/ui_reference_concept.jpg`

---

## 2. Ekstrak Resmi Buku Petunjuk Pemilik Yamaha V-IXION (`3C1-F8199-B3`, Edisi Mei 2011, PT YIMM)

Data berikut valid dipakai sebagai `ScheduleSource.MANUFACTURER` dengan `sourceReference = "Yamaha V-IXION Owner Manual 3C1-F8199-B3 (p.6-2..6-4, 8-1..8-3)"`.

### A. Spesifikasi Teknis Resmi (Halaman 6-10, 6-18, 6-22, 8-1 .. 8-3)
- **Mesin:** 149,8 cm³, 4-langkah SOHC, pendinginan cairan, kopling basah manual 5-percepatan.
- **Kapasitas Oli Mesin:**
  - Tanpa ganti element saringan oli: **0,95 Liter (950 cc)**
  - Dengan ganti/buka element saringan oli: **1,00 Liter (1.000 cc)**
- **Oli di Buku Manual 2011:** SAE `20W-40` atau `20W-50`, API `SF`, `SG`, atau `SJ` *(catatan: jangan pakai oli bertuliskan "Energy Conserving II" atau aditif anti-gesek yang bisa membuat kopling basah selip; oli 10W-40 JASO MA/MA2 API SL/SN/SP modern kompatibel dan aman untuk kopling basah)*.
- **Busi Standar:** `NGK/CR8E` atau `DENSO/U24ESR-N` (celah `0,7–0,8 mm`).
- **Pendingin / Coolant:** `Yamaha genuine coolant` — Radiator `0,79 L (790 cc)`, Tangki reservoir `0,38–0,40 L`.
- **Ban OEM Pabrik (dengan ban dalam):**
  - **Depan:** `2,75-17 41P` (`IRC/NF72` atau `DUNLOP/D102FA`), Pelek `17x1.60`
  - **Belakang:** `90/90-17M/C 49P` (`IRC/NR72` atau `DUNLOP/D102A`), Pelek `17x1.85`
  - **Tekanan Angin Dingin (0–90 kg):** Depan `175 kPa (25 psi)`, Belakang `200 kPa (29 psi)` *(90–110 kg: `200 kPa / 29 psi` & `225 kPa / 33 psi`; catatan halaman 6-16 & 8-2 sedikit berbeda pada beban ringan vs maksimum 110–150 kg)*.
- **Rem:** Depan Cakram (`DOT 4` / `DOT 3`), Belakang Tromol.
- **Kelistrikan:** `MF Battery YUASA YTZ5S` (`12 V, 3,5 Ah`), Sekring `10 A`.

### B. Jadwal Perawatan Berkala Resmi (`3C1-F8199-B3`, Halaman 6-2 .. 6-4)
> Catatan tabel resmi: KSG I = `1.000 km`, KSG II = `4.000 km`, KSG III = `7.000 km`, KSG IV = `10.000 km`, lalu `13.000 km` → kembali ke siklus `4.000 km` (interval efektif setiap `3.000 km` atau tahunan).

| Komponen | Aktivitas | Interval Jarak Resmi | Interval Waktu Resmi | Sumber / Halaman |
|---|---|---|---|---|
| **Oli Mesin** | Ganti & cek kebocoran | Setiap `3.000 km` *(1k, 4k, 7k, 10k, 13k)* | Setiap `1 tahun` (atau lebih cepat sesuai kondisi) | `3C1-F8199-B3` p.6-3 |
| **Element Saringan Oli** | Bersihkan (`B`) / Ganti (`G`) | Bersihkan tiap `3.000 km`, **Ganti tiap `10.000 km`** | — | `3C1-F8199-B3` p.6-3 |
| **Busi (`NGK CR8E` / `U24ESR-N`)** | Cek/bersihkan tiap 4k/10k; **Ganti** | **Ganti pada `7.000 km` / `13.000 km`** (~`6.000 km`) | — | `3C1-F8199-B3` p.6-2 |
| **Saringan Udara Mesin (Dry Paper)** | Bersihkan tiap `3.000 km`; **Ganti** | **Ganti tiap `10.000 km`** *(lebih sering jika berdebu)* | — | `3C1-F8199-B3` p.6-2 |
| **Rantai Penggerak** | Cek kekencangan (`25–35 mm`), bersihkan & lumasi | **Setiap `500 km`** (atau sehabis dicuci/kehujanan) | — | `3C1-F8199-B3` p.6-3 |
| **Klep / Valves** | Periksa & setel kerenggangan | Setiap `10.000 km` | — | `3C1-F8199-B3` p.6-2 |
| **Throttle Body / Injector & Langsam** | Cek injector & setel langsam (`1300–1500 rpm`) | Setiap `3.000 km` *(mulai 1.000 km)* | Setiap `1 tahun` | `3C1-F8199-B3` p.6-3 |
| **Rem Depan & Belakang** | Cek keausan kampas/sepatu & gerak bebas | Setiap `3.000 km` *(mulai 1.000 km)* | Setiap `1 tahun` | `3C1-F8199-B3` p.6-2 |
| **Minyak Rem (`DOT 4`) & Seal Kaliper** | Ganti minyak rem & komponen dalam master/caliper | Cek berkala tiap `3.000 km` | **Ganti setiap `2 tahun`** | `3C1-F8199-B3` p.6-4, 6-23 |
| **Selang Rem** | Cek retak/bocor; **Ganti** | Cek berkala | **Ganti setiap `4 tahun`** | `3C1-F8199-B3` p.6-2, 6-4 |
| **Coolant / Air Radiator** | Cek level tangki reservoir; **Ganti** | Cek pada `4k, 7k, 10k, 13k` | **Ganti setiap `3 tahun`** | `3C1-F8199-B3` p.6-4 |
| **Bearing Kemudi & Lengan Ayun** | Lumasi dengan gemuk `lithium-soap-based` | **Setiap `24.000 km`** | — | `3C1-F8199-B3` p.6-3 |
| **Ban & Tekanan Angin** | Cek alur (min `1,0 mm`), retak, tekanan dingin | Setiap `3.000 km` *(mulai 4.000 km)* | Setiap `1 tahun` | `3C1-F8199-B3` p.6-3 |

---

## 3. Database Oli Motor Awal (`oil_products` — 9 Produk Tervalidasi dari Aset User & Sumber Resmi)

> **Catatan Audit Seeding & Validasi:**
> 1. **Kopling Basah Vixion:** Wajib berstandar **`JASO MA` / `JASO MA2`** (jangan `JASO MB`, karena `JASO MB` khusus skuter matic seperti Honda Genio).
> 2. **Koreksi Catatan Awal vs Kemasan & Spesifikasi Resmi:**
>    - **TotalEnergies Hi-Perf 4T 700 (`oil_total_hiperf_4t_700_20w40.webp`):** Foto botol Anda tertulis **`20W-40`** `API SN JASO MA2` dan berstempel **`SEMI SYNTHETIC`** (*Synthetic Based*), **bukan** Full Synthetic (lini Full Synthetic TotalEnergies adalah seri **Hi-Perf 4T 900** `10W-50`).
>    - **Castrol POWER1 4T (`oil_castrol_power1_10w40.webp`):** Tertulis **`SYNTHETIC TECHNOLOGY`** (*Semi-Synthetic / Part-Synthetic* `3-in-1`), umumnya **`API SN`** (`API SP` pada batch tertentu, bukan seluruhnya) + **`JASO MA2`**. Seri Full Synthetic-nya adalah **POWER1 Ultimate**.
>    - **Yamahalube / Yamalube Super Sport (`oil_yamahalube_super_sport_10w40.webp`):** Resmi YIMM memakai **`API SL`** dan **`JASO MA`** (sering ditulis kompatibel `MA/MA2` di toko online, tetapi label resmi memakai `JASO MA`), **`Full Synthetic`**.
>    - **Pertamina Enduro 4T Racing (`oil_pertamina_enduro_racing_10w40.webp`):** Foto kemasan VR46 Anda tercetak **`FULLY SYNTHETIC OIL`**, **`API SN, JASO MA2`** (batch produksi lama di pasaran ada yang masih berlabel `API SL`).
>    - **Motul 5100 4T (`oil_motul_5100_10w40.webp`):** Basisnya **`Technosynthese®`** (*Semi-Synthetic + Ester*, bukan 100% Full Synthetic). Foto Anda adalah jerigen **`4L`** (tersedia kemasan **`1L`** untuk pembelian harian).
>    - **Shell Advance Ultra (`oil_shell_advance_ultra_10w40.webp`):** Resmi `shell.co.id` tertulis **`Fully Synthetic`** (PurePlus), **`API SN`** (varian pasar global/baru tertentu ada yang `API SP`), **`JASO MA2`**. Aset WebP 512×512 dipaketkan di `app/src/main/res/drawable-nodpi/`.

| # | Produk | SAE | Tipe Base Oil (Tervalidasi) | API | JASO | Kemasan | File Aset | Catatan & Aplikasi |
|---|---|---|---|---|---|---|---|---|
| 1 | **Castrol POWER1 Ultimate 4T** | `10W-40` | Full Synthetic (`5-in-1`) | `API SP` *(batch lama: `SN`)* | `JASO MA2` | `1L` | `../app/src/main/res/drawable-nodpi/oil_castrol_power1_ultimate_10w40.webp` | Top-tier Castrol 4T manual; unggul di ketahanan panas macet & stabilitas RPM tinggi |
| 2 | **Castrol POWER1 4T** | `10W-40` | Semi-Synthetic (`Synthetic Technology` `3-in-1`) | `API SN` *(batch baru: `SP`; lama: `SL`)* | `JASO MA2` | `1L` *(ada `0.8L`)* | `../app/src/main/res/drawable-nodpi/oil_castrol_power1_10w40.webp` | Harian ekonomis kopling basah; akselerasi ringan dengan interval ganti teratur `2.000–2.500 km` |
| 3 | **Yamalube Super Sport** | `10W-40` | Full Synthetic | `API SL` | `JASO MA` | `1L` | `../app/src/main/res/drawable-nodpi/oil_yamahalube_super_sport_10w40.webp` | Oli resmi sport Yamaha Indonesia (YGP) dengan label QR anti-pemalsuan (IML) |
| 4 | **Motul GP Ultimate 4T** | `10W-40` | Full Synthetic (`100% Synthetic`) | `API SP` | `JASO MA2` | `1L` | `../app/src/main/res/drawable-nodpi/oil_motul_gp_ultimate_10w40.webp` | Lisensi MotoGP; stabilitas suhu tinggi & minim penguapan untuk harian/sport |
| 5 | **Motul 5100 4T** | `10W-40` | Semi-Synthetic + Ester (`Technosynthese®`) | `API SP` *(batch lama: `SM`/`SL`)* | `JASO MA2` | `1L` *(foto: `4L`)* | `../app/src/main/res/drawable-nodpi/oil_motul_5100_10w40.webp` | Kandungan Ester membantu perpindahan gigi lebih halus & proteksi girboks (`FZG FLS 14`) |
| 6 | **Shell Advance Ultra 4T** | `10W-40` | Full Synthetic (`PurePlus`) | `API SN` *(regional tertentu: `SP`)* | `JASO MA2` | `1L` | `../app/src/main/res/drawable-nodpi/oil_shell_advance_ultra_10w40.webp` | Base oil gas alam PurePlus; sangat kuat di ketahanan oksidasi & kebersihan piston |
| 7 | **Shell Advance AX7 4T** | `10W-40` | Semi-Synthetic (`Synthetic Based`) | `API SM` / `SN` *(tergantung batch)* | `JASO MA2` | `1L` | `../app/src/main/res/drawable-nodpi/oil_shell_advance_ax7_10w40.webp` | Komuter harian; pastikan pilih label **4T (`JASO MA2`)**, bukan **AX7 Scooter (`JASO MB`)** |
| 8 | **Pertamina Enduro 4T Racing** | `10W-40` | Full Synthetic *(tertulis di foto VR46)* | `API SN` *(batch lama: `SL`)* | `JASO MA2` | `1L` *(ada `0.8L`)* | `../app/src/main/res/drawable-nodpi/oil_pertamina_enduro_racing_10w40.webp` | Anti-slip kopling basah, botol *triple-layer*, dan mudah didapat di jaringan Pertamina |
| 9 | **TotalEnergies Hi-Perf 4T 700** | `20W-40` *(di foto)* / `10W-40` | Semi-Synthetic (`Synthetic Based`) | `API SN` (`10W-40` baru: `SP`) | `JASO MA2` | `1L` | `../app/src/main/res/drawable-nodpi/oil_total_hiperf_4t_700_20w40.webp` | Versi `20W-40` sesuai kekentalan awal buku manual Vixion `3C1` untuk meredam panas/penguapan |

---

## 4. Ringkasan Konsultasi Oli untuk Vixion 2010 (`3C1`) vs Nanti (`Genio`)

1. **JASO MA vs MA2 vs MB:**
   - Untuk **Vixion (kopling basah)**, **JASO MA atau MA2 wajib** agar kopling tidak selip saat akselerasi. **`JASO MA2`** punya cengkeraman gesek kopling sedikit lebih tinggi daripada `MA`, sangat cocok untuk motor manual/sport.
   - Jangan pernah memasukkan oli **`JASO MB`** ke Vixion (itu khusus matic kopling kering seperti Genio nanti).
2. **Full Synthetic vs Semi-Synthetic vs Rutin Ganti Oli:**
   - **Rutin ganti oli tepat waktu** (misalnya tiap `2.000–3.000 km` atau maksimal `2–3 bulan` sesuai kondisi macet/jarak tempuh) tetap **faktor paling menentukan** keawetan mesin dibanding memakai oli mahal tetapi telat ganti.
   - **Full Synthetic** (`Castrol POWER1 Ultimate`, `Shell Advance Ultra`, `Yamahalube Super Sport`, `Motul GP Ultimate`) unggul dalam ketahanan panas macet (*thermal stability*), kestabilan viskositas (`shear stability`), dan menjaga ruang mesin lebih bersih di akhir interval.
   - **Semi-Synthetic** (`Castrol POWER1`, `Motul 5100`, `Shell AX7`, `Total Hi-Perf 700`) tetap sangat aman dipakai harian asalkan rutin diganti di kisaran `2.000–2.500 km`.
3. **Catatan Khusus Vixion 2010 & Konsumsi Oli:**
   - Manual `3C1` 2011 mencantumkan `20W-40` / `20W-50`, sementara tren harian saat ini banyak memakai `10W-40` (seperti daftar oli favorit user). Untuk mesin tahun `2010` dengan odometer tinggi (`~100.000 km`), **pantau level oli lewat dipstick** saat ganti atau tiap 1.000 km—jika memakai `10W-40` terasa sedikit lebih boros penguapan atau mesin berisik saat panas, opsi `20W-40` (seperti `Total Hi-Perf 4T 700 20W-40`) sesuai manual bisa jadi pembanding yang bagus di aplikasi nanti!

---

## 5. Aturan Peringatan Oli 3-Tier & Spesifikasi Desain UI Referensi (Milestone 8)

### A. Logika 3-Tier Status Oli & Komponen
Berdasarkan kebutuhan user agar peringatan terasa akurat tanpa langsung berwarna merah pada `2.000 km`:
- **Hijau (`GOOD` / Aman):** `0 km` s/d `personalTargetKm` (default user: **`2.000 km`**) dan belum melewati `oilMaxKm` maupun `manufacturerIntervalKm`.
- **Kuning/Amber (`NEED_CHANGE` / Perlu Ganti):** sudah mencapai/melewati **`personalTargetKm` (`2.000 km`)** atau masuk jendela `DUE_SOON`, **tetapi belum melewati** `manufacturerIntervalKm` (`3.000 km` untuk Vixion `3C1`) maupun batas ketahanan oli (`oilMaxKm`, misal Full Synthetic `3.000 km`).
- **Merah (`OVERDUE` / Kritis):** sudah melewati **`manufacturerIntervalKm` (`3.000 km`)** ATAU batas oli terkonfirmasi (`oilMaxKm`).

### B. Peta Elemen UI Referensi (`docs/assets/m8_seed/ui_reference_concept.jpg`)
1. **Hero Card Motor Utama (`My-Bike First`):** foto motor di kiri, angka odometer besar (`100.000 km`) + tombol cepat update/koreksi odometer di kanan, progress bar indeks kesehatan motor (`Optimal` → `Normal` → `Critical`), serta pesan status deterministik lokal (tanpa klaim AI).
2. **Highlight Cards (`Engine & Tires`):**
   - 2 kartu sejajar: **Engine Oil (%)** + hari sejak ganti terakhir, dan **Front Tire (%)** (`90/80-17`, Diablo Rosso Sport).
   - 1 kartu horizontal lebar: **Rear Tire (%)** (`130/70-17`, Diablo Rosso Sport + pengingat rekomendasi max `110/70-17`).
3. **Daftar Komponen Bergambar:** thumbnail foto/ikon komponen di kiri (foto botol oli aktif, ban Diablo Rosso Sport, ikon filter/busi/rantai/rem/coolant), sisa km, dan tombol lihat detail.
4. **Bottom Navigation Bar (4 Tab):**
   - `Components` (Dashboard motor aktif & komponen)
   - `Expenses` (Pengeluaran IDR & histori biaya per motor)
   - `Services` (Riwayat servis & jadwal perawatan)
   - `Profile` (Ganti/Tambah Motor Vixion & Genio, STNK/Pajak, Oil & Tire Catalog, Backup/Restore/CSV, Bahasa EN/ID).
