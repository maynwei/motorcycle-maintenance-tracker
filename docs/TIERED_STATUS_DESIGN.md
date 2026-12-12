# Rancangan Status Perawatan Bertingkat

Dokumen ini hanya rancangan. Tidak ada perubahan kode, skema Room, atau format backup pada tahap ini. Batas perawatan tetap harus berasal dari pilihan pemilik, manual/label yang dirujuk, atau kebijakan aplikasi yang dinyatakan jelas; rancangan ini tidak menetapkan batas baru.

## Inventaris data saat ini

| Dimensi | Penyimpanan saat ini | Batasan |
|---|---|---|
| Aturan komponen | `maintenance_rules.intervalType`, `intervalKm`, `intervalDays`, `baselineOdometerKm`, `baselineDateEpochMillis`, dan `isActive` | Interval merepresentasikan satu jadwal, bukan beberapa tingkat target. Baseline adalah titik servis terakhir, bukan batas interval. |
| Sumber aturan | `maintenance_rules.source` (`MANUFACTURER`, `GENERIC`, `CUSTOM`) dan `sourceReference` | Sumber berlaku untuk seluruh aturan; tidak ada provenance terpisah untuk setiap dimensi/tingkat. Template model memiliki pasangan field yang serupa. |
| Target personal oli | `motorcycles.personalOilTargetKm`; nilai awal dapat berasal dari `motorcycle_models.defaultPersonalOilTargetKm` | Target disimpan per motor, bukan pada aturan komponen. Belum ada target personal berbasis waktu. |
| Interval pabrikan oli mesin | `motorcycle_models.manufacturerEngineOilIntervalKm` dan `manufacturerEngineOilIntervalDays`; aturan pabrikan juga dapat menjadi fallback | Terstruktur khusus oli mesin, bukan pasangan tingkat pabrikan yang umum pada setiap aturan komponen. |
| Batas oli | `oil_products.oilMaxKm` dan batas generik di `OilChangeEvaluator` berdasarkan jenis base oil | Batas produk dan generik tidak tersimpan sebagai tingkat terpisah pada aturan. Batas generik adalah perilaku aplikasi, bukan klaim manual atau produsen. |
| Jendela “mendekati” | `ScheduleCalculator` memakai ambang jarak/waktu dari preferensi pengingat (default 500 km dan 14 hari); `OilChangeEvaluator` memiliki ambang waktu 14 hari | Jendela adalah konfigurasi evaluator/pengaturan, bukan kolom aturan. Oli memakai tahapan statusnya sendiri. |

`ScheduleCalculator` mengevaluasi satu interval jarak, waktu, atau hybrid. Status oli sudah menjadi contoh tangga: target personal dapat memunculkan `NEED_CHANGE`, interval pabrikan dapat memunculkan `NEED_ATTENTION`, dan batas maksimum dapat memunculkan `OVERDUE`. Evaluasi oli mempertimbangkan sumbu jarak dan waktu secara terpisah; batas waktu efektif adalah batas yang lebih awal antara nilai generik dan interval pabrikan yang tersedia.

## Usulan generalisasi

1. Pertahankan tiga peran batas sebagai konsep terpisah: **target personal**, **interval pabrikan**, dan **batas maksimum**. Jangan menyatukannya menjadi satu `intervalKm` atau menyebut batas generik sebagai rekomendasi pabrikan.
2. Evaluasi jarak dan waktu secara independen. Gunakan hanya nilai yang tersedia untuk komponen dan sumbu tersebut; hasil komponen mengambil status paling mendesak dari sumbu yang memiliki baseline dan batas valid. Bila data yang diperlukan belum diketahui, pertahankan status tidak diketahui alih-alih mengarang interval.
3. Pertahankan provenance per nilai pabrikan, termasuk rujukan manual/halaman atau sumber produk. Target personal berasal dari pemilik. Batas maksimum generik, jika kelak disetujui sebagai kebijakan aplikasi, harus dilabeli sebagai kebijakan aplikasi dan tidak menggantikan sumber pabrikan.
4. Perlakukan jendela “mendekati” sebagai ambang per sumbu yang terpisah dari batas penggantian. Nilai global yang sudah ada dapat tetap menjadi fallback kompatibilitas; jangan mengasumsikan ambang 500 km/14 hari cocok untuk seluruh komponen. Nilai khusus baru hanya ditambahkan bila keputusan produk menetapkannya.
5. Untuk komponen tanpa batas personal atau maksimum yang disepakati, tampilkan hanya status yang didukung oleh interval dan baseline yang tersedia. Jangan menurunkan batas dari pola komponen lain.

## Kebutuhan skema

**Ya, generalisasi penuh memerlukan penyimpanan terstruktur tambahan pada migrasi berikutnya.** Skema Room v5 tidak memiliki tiga tingkat interval independen per aturan dan sumbu, provenance per tingkat, atau jendela mendekati per aturan. Target oli personal saat ini berada pada motor, interval oli pabrikan pada model/aturan, dan batas produk pada katalog; ketiganya tidak dapat dipakai sebagai nilai per komponen secara generik tanpa kehilangan makna.

Sebelum implementasi M25, putuskan bentuk penyimpanan yang menjaga hubungan setiap tingkat dengan jenis batas, sumbu jarak/waktu, nilai, dan sumbernya. Pilih antara kolom nullable yang eksplisit atau tabel tingkat aturan terpisah setelah kebutuhan UI, migrasi data, serta kompatibilitas backup dipetakan. Apa pun pilihannya, perubahan tersebut harus menjadi kebutuhan migrasi dan versi backup berikutnya; **jangan menambahkannya ke skema v5**. Implementasi juga harus mempertahankan evaluasi oli yang telah disepakati dan menguji komponen dengan data kosong maupun nilai pemilik.
