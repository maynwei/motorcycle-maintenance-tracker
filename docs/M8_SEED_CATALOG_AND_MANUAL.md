# Milestone 8 / 9 — Seed Catalog, Aset Gambar & Data Resmi Yamaha V-IXION (`3C1`)

Dokumen ini menyimpan seluruh aset visual, data resmi **Buku Petunjuk Pemilik Yamaha V-IXION (`3C1-F8199-B3`)**, dan spesifikasi **Database Oli Awal (`oil_products`)** sebagai bahan seeding dan referensi **Milestone 8 (Personalization & Catalog Pack)**.

---

## 1. Profil Motor Utama & Foto (`B 3515 TDL`)

- **Nama / Panggilan:** Vixion Merah (`3C1`)
- **Merk / Tipe STNK:** Yamaha / `3C1 V-IXION 150`
- **Tahun Pembuatan:** `2010`
- **Warna:** `Merah`
- **Nopol:** `B 3515 TDL`
- **Masa Berlaku STNK:** `02-08-2027`
- **Pajak Tahunan:** `Rp 233.000`
- **Foto Motor Asli:** `docs/assets/m8_seed/bike_vixion_b3515tdl.jpg`
- **Ban Terpasang Saat Ini (User):** Depan `90/80-17`, Belakang `130/70-17` *(catatan user: rekomendasi maksimal belakang `110/70-17`)*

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

## 3. Database Oli Motor Awal (`oil_products` — 9 Produk dari Aset User)

> Catatan penting: Vixion memakai **kopling basah** (*wet clutch*), sehingga wajib memakai oli berstandar **JASO MA** atau **JASO MA2** (JANGAN `JASO MB`, karena `JASO MB` adalah oli rendah gesekan khusus skuter matic / *dry clutch* seperti Honda Genio!).

| # | Produk | SAE | Tipe Base Oil | API | JASO | Kemasan | File Aset | Catatan & Rekomendasi |
|---|---|---|---|---|---|---|---|---|
| 1 | **Castrol POWER1 Ultimate 4T** | `10W-40` | Full Synthetic | `API SN` *(batch baru: `API SP`)* | `JASO MA2` | `1L` | `docs/assets/m8_seed/oil_castrol_power1_ultimate_10w40.jpg` | 5-in-1 formula; perlindungan panas & akselerasi tinggi untuk harian padat / turing |
| 2 | **Castrol POWER1 4T** | `10W-40` | Synthetic Technology (Semi-Syn) | `API SN` *(varian lain: SL / SP)* | `JASO MA2` | `1L` | `docs/assets/m8_seed/oil_castrol_power1_10w40.jpg` | 3-in-1 formula; opsi harian ekonomis yang aman untuk kopling basah |
| 3 | **Yamahalube Super Sport** | `10W-40` | Full Synthetic | `API SL` | `JASO MA2` | `1L` | `docs/assets/m8_seed/oil_yamahalube_super_sport_10w40.jpg` | Oli sport resmi Yamaha Indonesia untuk 4T kopling basah |
| 4 | **Motul GP Ultimate 4T** | `10W-40` | 100% Synthetic | `API SP` | `JASO MA2` | `1L` | `docs/assets/m8_seed/oil_motul_gp_ultimate_10w40.jpg` | Seri MotoGP lisensi resmi; stabilitas suhu tinggi & perpindahan gigi halus |
| 5 | **Motul 5100 4T** | `10W-40` | Technosynthese (Semi-Syn + Ester) | `API SP` *(batch lama: SM/SL)* | `JASO MA2` | `1L` / `4L` *(foto: 4L)* | `docs/assets/m8_seed/oil_motul_5100_10w40.jpg` | Ester-reinforced, FZG Pass FLS 14 untuk proteksi girboks & kopling |
| 6 | **Shell Advance Ultra 4T** | `10W-40` | Full Synthetic (PurePlus) | `API SN` *(regional: SP)* | `JASO MA2` | `1L` | `docs/assets/m8_seed/oil_shell_advance_ultra_10w40.avif` | Base oil PurePlus dari gas alam; tahan oksidasi & kebersihan piston sangat baik |
| 7 | **Shell Advance AX7 4T** | `10W-40` | Synthetic Based (Semi-Syn) | `API SN` *(varian lama: SM/SL)* | `JASO MA2` | `1L` | `docs/assets/m8_seed/oil_shell_advance_ax7_10w40.jpg` | Active Cleansing Technology untuk pemakaian komuter harian |
| 8 | **Pertamina Enduro 4T Racing** | `10W-40` | Synthetic Base Oil | `API SL` | `JASO MA2` | `1L` | `docs/assets/m8_seed/oil_pertamina_enduro_racing_10w40.jpg` | Anti-slip kopling & populer untuk motor sport kopling basah di iklim tropis |
| 9 | **TotalEnergies Hi-Perf 4T 700** | `20W-40` *(di foto botol)* / `10W-40` *(varian lain)* | Synthetic Based (Semi-Syn) | `API SN` (`10W-40` baru: `API SP`) | `JASO MA2` | `1L` | `docs/assets/m8_seed/oil_total_hiperf_4t_700_20w40.jpg` | Foto botol user bertuliskan `20W-40 API SN JASO MA2`; varian `10W-40` juga tersedia |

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
   - Manual `3C1` 2011 mencantumkan `20W-40` / `20W-50`, sementara tren harian saat ini banyak memakai `10W-40` (seperti daftar oli favorit user). Untuk mesin tahun `2010` dengan odometer tinggi, **pantau level oli lewat dipstick** saat ganti atau tiap 1.000 km—jika memakai `10W-40` terasa sedikit lebih boros penguapan atau mesin berisik saat panas, opsi `20W-40` (seperti `Total Hi-Perf 4T 700 20W-40`) sesuai manual bisa jadi pembanding yang bagus di aplikasi nanti!
