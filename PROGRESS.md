# Progress

## Posisi Terkini

- M25.1 terverifikasi pada branch `fix/m25-1-license-restore-guard`; basis `main` sebelum merge: `0feda7b`. Tag lokal yang akan dibuat: `milestone-25.1-verified`.
- Room schema v6 dan Backup JSON v6 tidak berubah; backup v1–v5 tetap didukung.
- Gerbang emulator Pixel8_API36: unit **133/133**, `assembleDebug` lulus, instrumentation **55/55**. Belum diverifikasi pada perangkat fisik.
- Ringkasan lama ada di [docs/archive/PROGRESS_ARCHIVE.md](docs/archive/PROGRESS_ARCHIVE.md); keputusan produk di [HANDOVER.md](HANDOVER.md); alur kerja di [docs/WORKFLOW.md](docs/WORKFLOW.md).

## Peta dan Catatan Milestone

Setiap baris adalah ringkasan milestone sekaligus catatan pendek hasilnya. Hash merge ditulis sebagaimana tercatat di Git; bila tidak ada merge terpisah, hash commit/tag yang tersedia dinyatakan.

| Milestone | Tujuan dan hasil tes | Hash merge/commit | Tag |
|---|---|---|---|
| M1 | Kerangka Android/Compose; unit, build, dan smoke instrumentation lulus di S23. | `f0949e3` (tagged commit) | `milestone-1-verified` |
| M2 | Room dan audit odometer; unit 7/7, instrumentation 3/3 di S23. | `fcc379e` | `milestone-2-verified` |
| M3 | Mesin jadwal dan repository servis; unit 21/21, instrumentation 4/4 di S23. | `a4b1570` | `milestone-3-verified` |
| M4 | Garasi, preset, odometer; unit 26/26, instrumentation 5/5 di S23. | `3f87964` | `milestone-4-verified` |
| M5 | Servis, inspeksi, riwayat, biaya; unit 29/29, instrumentation 6/6 di S23. | `513f4ac` | `milestone-5-verified` |
| M6 | Notifikasi jarak/waktu; unit 32/32, instrumentation 9/9 di S23. | `283c6b3` | `milestone-6-verified` |
| M7 | Backup JSON, restore tervalidasi, CSV; unit 39/39, instrumentation 12/12 di S23. | `187649b` | `milestone-7-verified` |
| M8 | Personalisasi dan katalog; unit/build/instrumentation lulus di S23, migrasi dan kompatibilitas backup diuji. | `4669559` | `milestone-8-verified` |
| M9 | UX Garasi/dashboard/Components; unit/build/instrumentation lulus di S23. | `9c5d044` (dashboard follow-up `330f81f`) | `milestone-9-verified` |
| M10 | Oli per catatan, Room/Backup v3, riwayat/CSV; unit/build lulus, instrumentation 17/17 di S23. | `a150e17` (merge bersama M11) | — (terverifikasi bersama M11) |
| M11 | Correctness, status oli, inspeksi, STNK; unit/build lulus, instrumentation 20/20 di S23. | `a150e17` | `milestone-11-verified` |
| M12 | Fondasi multi-model, plat/STNK, katalog oli; unit lulus, instrumentation 25/25 dan installDebug lulus di S23. | `456cdc3` | `milestone-12-verified` |
| M13 | Aturan dan logging Tires/Tire Pressure; unit/build lulus, instrumentation 29/29 dan installDebug lulus di S23. | `1c4a324` | `milestone-13-verified` |
| M14 | Koreksi ban dan spesifikasi komponen; unit/build lulus, instrumentation 32/32 dan installDebug lulus di S23. | `6cb2eb6` | `milestone-14-verified` |
| M15 | Onboarding dan seed Genio, klarifikasi odometer Vixion; unit/build lulus, instrumentation 34/34 di Pixel8_API36. | `a380ddb` | `milestone-15-verified` |
| M16 | Restore/seed Genio, katalog, status, komponen sekunder per model; instrumentation 36/36 di Pixel8_API36. | `5b601d9` | `milestone-16-verified` |
| M17 | Label Good/Unknown Baseline, jadwal Genio, katalog oli per kecocokan model dan ban per ukuran velg; unit 101/101 dan instrumentation 37/37 lulus. | `f017581` → `7cedacb` → `74eb252` → `41cf941` → `ef69dcf`; merge `4bfa30c` | `milestone-17-verified` |
| M18 | Mode restore Data saya/Lengkap, layar katalog oli/informasi ban/profil terpisah, ukuran ban per motor; unit 103/103 dan instrumentation 39/39 lulus di Pixel8_API36. | Tahap 0 `a2dc2ef` → Tahap 1 `1d6fa81` → Tahap 2 `7cc8607` → Tahap 3 `7ec25e9` | `milestone-18-verified` (setelah merge) |
| M19 | Status ban dari interval aturan/DOT, jadwal kompon, katalog produk per model, tekanan kPa/psi; unit 110/110, build, dan instrumentation 39/39 lulus. | Tahap 0 `15b4f7c` → Tahap 1 `b836123` → Tahap 2 `64c9008` → Tahap 3 `a6d4e70` → Tahap 4 `ddf8b82` → Tahap 5 `d24f631`; merge `e29179e` | `milestone-19-verified` |
| M20 | Edukasi ban dan oli bilingual dengan navigasi dari More/katalog; unit 110/110, build, instrumentation 40/40 lulus. | Kickoff `a85a6ed` → fitur `2397396` → docs `ff67c3d`; merge `9044881` | `milestone-20-verified` |
| M21 | Ban bawaan Genio terkonfirmasi, Pirelli MEDIUM, dan penjelasan indeks beban/kecepatan; unit 112/112, build, instrumentation 43/43 lulus. | Kickoff `493953c` → fitment `32493c1` → jadwal `9b32dc2` → rating `c5e3452` → docs `0321b28`; merge `d3c7a7f` | `milestone-21-verified` |
| M22 | Tabel fitment ban bersumber, rating cocok dengan ban terpasang, dan kartu katalog konsisten; unit 115/115, build, instrumentation 43/43 lulus. | Kickoff `f2a8b24` → seed `889807b` → matching `f670faa` → katalog `7c103f1` → docs `9583f1a`; merge `38415f4` | `milestone-22-verified` |
| M22.1 | Rating katalog tetap tampil setelah restore saat ukuran pemilik tidak menyertakan kode rating; ukuran tercatat tetap utuh. Unit 116/116, build, instrumentation 44/44 lulus. | Implementasi `f4e059e` → docs `c929ed8`; merge `bfa1d9e` | `milestone-22.1-verified` |
| M24 | Room/Backup v5, pilihan oli gardan per motor, dokumen SIM, dan rancangan status bertingkat; unit 125/125, build, instrumentation 51/51 lulus di `emulator-5554`. | Tahap 0 `05fd334` → Tahap 1 `c8c13be` → Tahap 2 `0ce2c71` → Tahap 3 `f93b9fe` → Tahap 4 `9e1fa3e` → Tahap 5 `6ae3355` → Tahap 6 `4064a2b` | `milestone-24-verified` (setelah merge) |
| M25 | Room/Backup v6, target pribadi dan batas opsional untuk komponen non-oli, UI tiered dan status diuji hingga Overdue; unit 133/133, build, instrumentation 55/55 lulus di Pixel8_API36. | Tahap 0 `20f7acc` → Tahap 1 `b5bbdc8` → Tahap 2 `ec444e2` → Tahap 3 `57b6866` → UI/tes `55d6d58`, `25bbeec`, `933fe99`, `90aad38`, `12739a6`, `efbc8cd`, `0fb7475` → layout `adedf4d` | `milestone-25-verified` (setelah merge) |
| M25.1 | Restore backup v5/v6 mengganti data SIM yang ada; backup v4 tanpa SIM tetap mempertahankan dokumen yang ada. Unit 133/133, build, instrumentation 55/55 lulus. | Implementasi `0d85f1a` | `milestone-25.1-verified` (setelah merge) |

M17 (12 Des 2026): docs penutupan pra-merge `da7a192`; tidak mengubah Room schema atau Backup JSON. Belum terverifikasi: kecocokan oli Genio tetap perlu cek label produk; Federal FT 293 masih dugaan.

M18 (12 Des 2026): restore memakai mode Data saya/Lengkap, memperbarui default jadwal Genio setelah restore, mempertahankan DOT ban, dan tetap membaca backup v1-v3. Oil catalog, Tire information, dan Motorcycle profile kini terpisah; ukuran berasal dari data ban motor atau fallback spesifikasi model. Room v4 dan Backup JSON v4 tidak berubah. Tes lengkap lulus; belum diverifikasi pada perangkat fisik.

M19 (12 Des 2026): Tahap 0–5 masing-masing tercatat pada hash di tabel; ban memakai interval aturan dan DOT, jadwal Custom mengikuti kompon terpasang, katalog menampilkan klasifikasi/rating/sumber, dan katalog oli umum/model-specific dipisahkan. Spesifikasi tekanan serta dialog menampilkan kPa dan psi. Room v4 dan Backup JSON v4 tidak berubah. Gerbang lengkap lulus; belum diuji pada perangkat fisik.

M20 (12 Des 2026): kickoff `a85a6ed`, fitur `2397396`, docs pra-merge `ff67c3d`, merge `9044881`; lima artikel ban/oli tersedia dalam EN dan ID, masing-masing 150–250 kata, bertag, dan tertaut dari More serta layar katalog terkait. Unit 110/110, build, dan instrumentation 40/40 lulus di Pixel8_API36. Room v4 dan Backup JSON v4 tidak berubah; belum diuji pada perangkat fisik.

M21 (12 Des 2026): kickoff `493953c`, fitment `32493c1`, jadwal kompon `9b32dc2`, parser/UI rating `c5e3452`, docs pra-merge `0321b28`, merge `d3c7a7f`. Federal FT 293 ditandai bawaan pabrik terkonfirmasi pemilik; Pirelli Diablo Rosso Sport menjadi MEDIUM dengan default 15.000 km. Jadwal dan template lama hanya berubah dari nilai default persis; baseline, riwayat, dan nilai pemilik terjaga. Layar informasi ban menjelaskan rating yang didukung dan mengabaikan kode tak dikenal. Unit 112/112, `assembleDebug`, dan instrumentation 43/43 lulus di Pixel8_API36. Room v4 dan Backup JSON v4 tidak berubah; belum diuji pada perangkat fisik.

M22 (12 Des 2026): kickoff `f2a8b24`, seed fitment `889807b`, pencocokan rating `f670faa`, katalog `7c103f1`, docs pra-merge `9583f1a`, merge `38415f4`. Informasi beban/kecepatan hanya tampil saat produk, posisi, serta ukuran tercatat cocok dengan tabel dan sumbernya dicantumkan; data pemilik tidak diubah. Federal menampilkan rating J; kartu Pirelli/Federal memiliki urutan/label seragam dan kompon Hard hanya satu baris. BPP Genio hlm. 49–50 memuat sumbu bulan selain km. Unit 115/115, `assembleDebug`, dan instrumentation 43/43 lulus di Pixel8_API36. Room v4 dan Backup JSON v4 tidak berubah; belum diuji pada perangkat fisik.

M22.1 (12 Des 2026): implementasi `f4e059e`, docs pra-merge `c929ed8`, merge `bfa1d9e`. Matcher membandingkan ukuran dasar katalog dan ban tercatat; kode rating yang tercatat harus sama jika tersedia. Rating diambil dari fitment produk/posisi yang cocok, ukuran pemilik tidak ditulis ulang. Fixture JSON restore Vixion dengan ukuran tanpa kode menampilkan 46S/62S dan mempertahankan teks ukuran. Unit 116/116, `assembleDebug`, dan instrumentation 44/44 lulus di Pixel8_API36. Tidak ada perubahan Room v4 atau Backup JSON v4; belum diuji pada perangkat fisik.

M24 (12 Des 2026): Tahap 0 `05fd334`, Tahap 1 `c8c13be`, Tahap 2 `0ce2c71`, Tahap 3 `f93b9fe`, Tahap 4 `9e1fa3e`, Tahap 5 `6ae3355`, Tahap 6 `4064a2b`. Room v5 menambahkan pilihan oli gardan per motor dan tabel SIM; Backup JSON v5 tetap membaca v1–v4 serta tidak menghapus data SIM saat restore backup lama. BPP Genio hlm. cetak 49–50 mendukung interval oli mesin 4.000 km atau 4 bulan. Dokumen SIM dapat dikelola per pemegang, status Good/Due Soon/Expired, perpanjangan +5 tahun yang dikonfirmasi, serta pengingat 30 hari; tidak ada nomor/foto dan tidak ada penanda dashboard. Rancangan status bertingkat disimpan di `docs/TIERED_STATUS_DESIGN.md`, tanpa perubahan skema di tahap tersebut. Unit 125/125, `assembleDebug`, dan instrumentation 51/51 lulus pada `emulator-5554`. Belum diuji pada perangkat fisik; merge `--no-ff` dan tag lokal `milestone-24-verified` dilakukan setelah commit dokumen ini.

M25 (12 Des 2026): kickoff `20f7acc`, skema `b5bbdc8`, backup `ec444e2`, evaluator `57b6866`, UI/tes `55d6d58`, `25bbeec`, `933fe99`, `90aad38`, `12739a6`, `efbc8cd`, `0fb7475`, dan perbaikan layout `adedf4d`. Room v6 dan Backup JSON v6 menambahkan nilai tier opsional; backup v1–v5 tetap diterima. Komponen non-oli dapat menampilkan target pribadi, batas, dan status Good → Due Soon → Need Attention → Overdue; nilai kosong mempertahankan perilaku lama dan logika oli tidak berubah. Tes status memajukan odometer melalui UI dan tes M5 memastikan teks jadwal tetap terlihat. Unit 133/133, `assembleDebug`, dan instrumentation 55/55 lulus di Pixel8_API36. Belum diuji pada perangkat fisik. Dokumen ini dibuat sebelum merge; basis main `8d701bc`, merge `--no-ff` dan tag lokal `milestone-25-verified` menyusul.

M25.1 (12 Des 2026): implementasi `0d85f1a`. Guard restore memakai `LICENSES_SINCE_SCHEMA_VERSION = 5`: backup v5 dan v6 memulihkan serta menggantikan dokumen SIM di perangkat; backup v4 yang tidak membawa lisensi mempertahankan data lokal. Tes instrumentation pemeliharaan perilaku v4 tetap dipertahankan. Room schema v6 dan Backup JSON v6 tidak berubah; tidak ada perubahan format backup. Unit 133/133, `assembleDebug`, dan instrumentation 55/55 lulus di Pixel8_API36. Belum diuji pada perangkat fisik. Dokumen ini dibuat sebelum merge; basis main `0feda7b`, merge `--no-ff` dan tag lokal `milestone-25.1-verified` menyusul.
