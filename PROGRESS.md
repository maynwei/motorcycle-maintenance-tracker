# Progress

## Posisi Terkini

- M25 sedang dalam status WIP pada branch `milestone/25-tiered-status`; Tahap 0–3 sudah di-commit. Tiga tes UI fokus Tahap 4 dan tes integrasi M5 yang terdampak sudah lulus sendiri-sendiri; gerbang penuh perlu diulang setelah perbaikan layout.
- Sisa M25: jalankan `testDebugUnitTest`, `assembleDebug`, dan `connectedDebugAndroidTest` penuh; bila lulus, tutup dokumen lalu merge/tag sesuai workflow.

## Catatan Sesi M25 — Diagnosis UI

- Tes yang dijalankan hanya: `M8PersonalizationUiTest.tieredRuleUi_fillsTargetAndLimitThenStatusChangesAfterBaseline` pada `emulator-5554`.
- Pesan error lengkap: `androidx.compose.ui.test.ComposeTimeoutException: Condition still not satisfied after 5000 ms`.
- Apa yang benar-benar ada di layar setelah menyimpan aturan: Detail Vixion kembali terlihat; pohon semantik berisi `motorcycle_detail_list`, `Engine Oil`, `Oil Filter Element`, `Tire pressure`, `Update Odometer`, dan `Components`. Tidak ditemukan teks `UI Chain`, `main_component_card_component`, "Personal target: 200 km · Custom", atau "Maximum limit".
- Hipotesis berbasis bukti: aturan custom yang dibuat oleh tes belum muncul di kartu komponen utama atau panel; penyimpanan/pemetaan kartu custom perlu diperiksa sebelum langkah UI berikutnya.
- Dump diagnostics sementara sudah dihapus dari tes.

## Catatan Sesi M25 — Diagnosis penggantian Spark Plug

- Hanya metode `M8PersonalizationUiTest.tieredTemplateStatusChangesAfterReplacementAndKeepsTagUnique` yang dijalankan pada `emulator-5554`.
- Run awal tidak mencapai dialog: tes membuka menu More lalu menunggu `detail_nav_COMPONENTS`, padahal sumber UI menunjukkan tombol aktual `btn_open_components`. Setelah tes memakai tombol tersebut, alur sampai ke dialog dan submit.
- Semantics sebelum konfirmasi: dialog `Log Replacement` terbuka, `input_maint_odometer` berisi `100000`, tombol `btn_confirm_maintenance` berlabel `Save`; tidak ada pesan error maupun prompt konfirmasi lonjakan odometer. Odometer di header juga `100,000 km`.
- Semantics sesudah konfirmasi: dialog sudah tidak ada; kartu Spark Plug menampilkan `Good` pada anak semantics dari `component_status_29`. `Unknown Baseline` pada layar awal muncul di tiga komponen, sehingga pencarian teks global saja ambigu.
- Snapshot DAO sesudah submit dan sebelum penulisan baseline langsung oleh tes: motor `currentOdometerKm=100000`; rule Spark Plug `baselineOdometerKm=100000`, `baselineDateEpochMillis=1797055636586`, `personalTargetKm=3000`, `intervalKm=6000`, `limitKm=8000`, sumber interval tetap `MANUFACTURER`; satu `MaintenanceRecordEntity` baru untuk rule 29 pada odometer 100000 tersimpan.
- Kesimpulan/hipotesis: alur UI menyimpan dengan benar dan status berubah ke Good; penulisan baseline langsung di tes berlebihan. Kegagalan terakhir bukan bug produksi: `assertTextContains("Good")` diarahkan ke parent `Surface` bertag `component_status_29`, sedangkan teks Good berada di child Text.
- Pesan error lengkap dari run diagnosis:

  ```text
  java.lang.AssertionError: Failed to assert the following: (Text + InputText + EditableText contains 'Good' (ignoreCase: false))
  Semantics of the node:
  Node #278 at (l=885.0, t=-682.0, r=1001.0, b=-623.0)px, Tag: 'component_status_29'
  IsContainer = 'true'
  Shape = 'RoundedCornerShape(topStart = CornerSize(size = 8.0.dp), topEnd = CornerSize(size = 8.0.dp), bottomEnd = CornerSize(size = 8.0.dp), bottomStart = CornerSize(size = 8.0.dp))'
  Has 1 child, 11 siblings
  Selector used: (TestTag = 'component_status_29')

  at androidx.compose.ui.test.AssertionsKt.assert(Assertions.kt:264)
  at androidx.compose.ui.test.AssertionsKt.assert$default(Assertions.kt:254)
  at androidx.compose.ui.test.AssertionsKt.assertTextContains(Assertions.kt:208)
  at androidx.compose.ui.test.AssertionsKt.assertTextContains$default(Assertions.kt:204)
  at com.motorcycletracker.M8PersonalizationUiTest.tieredTemplateStatusChangesAfterReplacementAndKeepsTagUnique(M8PersonalizationUiTest.kt:592)
  ```

### Sisa Langkah 4 M25

- Tiga tes fokus (`tieredTemplateDialog_savesValuesAndShowsValidation`, `tieredComponentUi_showsTiersInCardAndPanelWithUniqueStatusTag`, dan `tieredTemplateStatusChangesAfterReplacementAndKeepsTagUnique`) lulus satu per satu di `emulator-5554`.
- Tes status memakai odometer motor hasil DAO untuk replacement, tidak menulis baseline manual, memastikan dialog tertutup dan satu record tersimpan, lalu memajukan odometer lewat UI untuk Good → Due Soon → Need Attention → Overdue.
- Tes integrasi `MaintenanceAndExpensesUiTest.inspectionReplaceRequired_doesNotResetSchedule_thenSeparateReplacementAndExpensesWork` juga lulus setelah selector More memakai pohon unmerged dan tes menggulir daftar ke kartu yang sedang di luar viewport.
- Gerbang penuh pertama: `testDebugUnitTest` 133/133 lulus dan `assembleDebug` lulus; instrumentation 54/55. Satu kegagalan M5 berlanjut ke panel oli: teks “Next due: 42,500 km” ada, tetapi bounds-nya lebar 0 px dan tinggi 793 px.
- Akar masalah layout: baris tombol aksi di `ScheduleRuleCard` meminta `fillMaxWidth()` di samping kolom teks berbobot. Baris tombol kini memakai lebar kontennya (`wrapContentWidth()`); tes M5 fokus lulus. Gerbang penuh perlu diulang.
- Bukti dump sebelumnya menemukan tangga di layar:
  - `text=Personal target: 5,000 km · Custom, tag=tier_personal_km_164`
  - `text=Maximum limit: 12,000 km · Custom, tag=tier_limit_km_164`
  - `tag=component_status_164`
- Repository: `maynwei/motorcycle-maintenance-tracker`.
- Branch M24: `milestone/24-schema-v5-docs`, dibuat dari `main` `42a1aab`; tag lokal target `milestone-24-verified`.
- M1–M22.1 sudah terintegrasi; M24 telah lulus gerbang lengkap pada branch milestone.
- Status produk: M24 terverifikasi; pekerjaan berikutnya ada di [docs/BACKLOG.md](docs/BACKLOG.md).
- Versi data: Room v5 dan Backup JSON v5; backup JSON v1–v4 tetap diterima.
- Verifikasi M19: unit **110/110**, `assembleDebug` lulus, instrumentation **39/39** pada Pixel8_API36; tidak memakai Galaxy S23.
- Verifikasi M20: unit **110/110**, `assembleDebug` lulus, instrumentation **40/40** pada Pixel8_API36.
- Verifikasi M21: unit **112/112**, `assembleDebug` lulus, instrumentation **43/43** pada Pixel8_API36.
- Verifikasi M22: unit **115/115**, `assembleDebug` lulus, instrumentation **43/43** pada Pixel8_API36.
- Verifikasi M24: unit **125/125**, `assembleDebug` lulus, instrumentation **51/51** pada `emulator-5554`.
- Ringkasan lama dan blueprint terselesaikan dipertahankan di [docs/archive/PROGRESS_ARCHIVE.md](docs/archive/PROGRESS_ARCHIVE.md).
- Keputusan dan aturan produk ada di [HANDOVER.md](HANDOVER.md); alur kerja ada di [docs/WORKFLOW.md](docs/WORKFLOW.md).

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

M17 (12 Des 2026): docs penutupan pra-merge `da7a192`; tidak mengubah Room schema atau Backup JSON. Belum terverifikasi: kecocokan oli Genio tetap perlu cek label produk; Federal FT 293 masih dugaan.

M18 (12 Des 2026): restore memakai mode Data saya/Lengkap, memperbarui default jadwal Genio setelah restore, mempertahankan DOT ban, dan tetap membaca backup v1-v3. Oil catalog, Tire information, dan Motorcycle profile kini terpisah; ukuran berasal dari data ban motor atau fallback spesifikasi model. Room v4 dan Backup JSON v4 tidak berubah. Tes lengkap lulus; belum diverifikasi pada perangkat fisik.

M19 (12 Des 2026): Tahap 0–5 masing-masing tercatat pada hash di tabel; ban memakai interval aturan dan DOT, jadwal Custom mengikuti kompon terpasang, katalog menampilkan klasifikasi/rating/sumber, dan katalog oli umum/model-specific dipisahkan. Spesifikasi tekanan serta dialog menampilkan kPa dan psi. Room v4 dan Backup JSON v4 tidak berubah. Gerbang lengkap lulus; belum diuji pada perangkat fisik.

M20 (12 Des 2026): kickoff `a85a6ed`, fitur `2397396`, docs pra-merge `ff67c3d`, merge `9044881`; lima artikel ban/oli tersedia dalam EN dan ID, masing-masing 150–250 kata, bertag, dan tertaut dari More serta layar katalog terkait. Unit 110/110, build, dan instrumentation 40/40 lulus di Pixel8_API36. Room v4 dan Backup JSON v4 tidak berubah; belum diuji pada perangkat fisik.

M21 (12 Des 2026): kickoff `493953c`, fitment `32493c1`, jadwal kompon `9b32dc2`, parser/UI rating `c5e3452`, docs pra-merge `0321b28`, merge `d3c7a7f`. Federal FT 293 ditandai bawaan pabrik terkonfirmasi pemilik; Pirelli Diablo Rosso Sport menjadi MEDIUM dengan default 15.000 km. Jadwal dan template lama hanya berubah dari nilai default persis; baseline, riwayat, dan nilai pemilik terjaga. Layar informasi ban menjelaskan rating yang didukung dan mengabaikan kode tak dikenal. Unit 112/112, `assembleDebug`, dan instrumentation 43/43 lulus di Pixel8_API36. Room v4 dan Backup JSON v4 tidak berubah; belum diuji pada perangkat fisik.

M22 (12 Des 2026): kickoff `f2a8b24`, seed fitment `889807b`, pencocokan rating `f670faa`, katalog `7c103f1`, docs pra-merge `9583f1a`, merge `38415f4`. Informasi beban/kecepatan hanya tampil saat produk, posisi, serta ukuran tercatat cocok dengan tabel dan sumbernya dicantumkan; data pemilik tidak diubah. Federal menampilkan rating J; kartu Pirelli/Federal memiliki urutan/label seragam dan kompon Hard hanya satu baris. BPP Genio hlm. 49–50 memuat sumbu bulan selain km. Unit 115/115, `assembleDebug`, dan instrumentation 43/43 lulus di Pixel8_API36. Room v4 dan Backup JSON v4 tidak berubah; belum diuji pada perangkat fisik.

M22.1 (12 Des 2026): implementasi `f4e059e`, docs pra-merge `c929ed8`, merge `bfa1d9e`. Matcher membandingkan ukuran dasar katalog dan ban tercatat; kode rating yang tercatat harus sama jika tersedia. Rating diambil dari fitment produk/posisi yang cocok, ukuran pemilik tidak ditulis ulang. Fixture JSON restore Vixion dengan ukuran tanpa kode menampilkan 46S/62S dan mempertahankan teks ukuran. Unit 116/116, `assembleDebug`, dan instrumentation 44/44 lulus di Pixel8_API36. Tidak ada perubahan Room v4 atau Backup JSON v4; belum diuji pada perangkat fisik.

M24 (12 Des 2026): Tahap 0 `05fd334`, Tahap 1 `c8c13be`, Tahap 2 `0ce2c71`, Tahap 3 `f93b9fe`, Tahap 4 `9e1fa3e`, Tahap 5 `6ae3355`, Tahap 6 `4064a2b`. Room v5 menambahkan pilihan oli gardan per motor dan tabel SIM; Backup JSON v5 tetap membaca v1–v4 serta tidak menghapus data SIM saat restore backup lama. BPP Genio hlm. cetak 49–50 mendukung interval oli mesin 4.000 km atau 4 bulan. Dokumen SIM dapat dikelola per pemegang, status Good/Due Soon/Expired, perpanjangan +5 tahun yang dikonfirmasi, serta pengingat 30 hari; tidak ada nomor/foto dan tidak ada penanda dashboard. Rancangan status bertingkat disimpan di `docs/TIERED_STATUS_DESIGN.md`, tanpa perubahan skema di tahap tersebut. Unit 125/125, `assembleDebug`, dan instrumentation 51/51 lulus pada `emulator-5554`. Belum diuji pada perangkat fisik; merge `--no-ff` dan tag lokal `milestone-24-verified` dilakukan setelah commit dokumen ini.
