# Alur Kerja dan Sumber Kebenaran

## SUMBER KEBENARAN (satu fakta, satu tempat)

- `HANDOVER.md`: tujuan produk, keputusan produk terkunci, aturan bisnis, detail motor.
- `docs/BACKLOG.md`: satu-satunya daftar pekerjaan. Tabel dengan kolom ID, Item, Prioritas, Usaha, Milestone, Status (Planned / In progress / Done / Dropped), Hash. Di bawahnya hanya blueprint milestone BERIKUTNYA.
- `PROGRESS.md`: "Posisi Terkini" (maks. ~40 baris) + satu entri pendek per milestone.
- `docs/archive/`: blueprint dan catatan lama yang sudah selesai.
- Dokumen referensi (`GENIO_DATA`, `MULTI_MODEL_DESIGN`, `M8_SEED...`) hanya berisi data/desain.

## PENOMORAN

Nomor milestone mengikuti urutan pengerjaan nyata, tidak dipakai ulang atau digeser. BACKLOG memetakan ID item ke milestone.

## SEBELUM MILESTONE DIKERJAKAN (Definition of Ready)

1. Item sudah ada di BACKLOG dengan ID, prioritas, usaha, status Planned.
2. Blueprint ada di BACKLOG: daftar file, aturan, tes yang wajib, kriteria selesai.
3. Saat mulai: status item menjadi In progress, nama branch dicatat.

## SESUDAH MILESTONE (commit docs terakhir sebelum merge)

1. PROGRESS.md: tambah entri (tanggal, hash tiap tahap, hasil tes, yang belum diverifikasi) dan perbarui "Posisi Terkini" (branch, hash main, tag, versi skema, jumlah tes).
2. BACKLOG.md: status item menjadi Done beserta hash; hapus blueprint yang selesai (ringkasannya sudah di PROGRESS); tambahkan item baru dari pengujian pemilik.
3. HANDOVER.md: ubah hanya jika keputusan atau aturan produk berubah.
4. Hapus atau ganti bagian "prompt sesi berikutnya" yang usang.
5. Cek konsistensi: cari nomor milestone lama dan frasa usang dengan grep.
6. Baru merge dan tag.

## PRIVASI

Jangan menulis nomor plat, nomor SIM, nomor rangka, atau data pribadi lain ke dokumen baru. Sebut "plat Vixion" atau "plat Genio".

## Otonomi Agen

- Lanjutkan dalam Bahasa Indonesia. Baca HANDOVER.md, PROGRESS.md, dan blueprint milestone berikutnya di BACKLOG.md sebelum mulai; jangan mengulang pertanyaan atau keputusan yang sudah tercatat.
- Ambil inisiatif pada pekerjaan yang jelas dan aman. Hindari pertanyaan teknis kecil; bila ada beberapa pilihan, pilih pendekatan sederhana yang sesuai pola proyek dan jelaskan asumsi penting.
- Sebutkan daftar berkas konkret sebelum mengedit. Buat perubahan kecil dan terarah, pertahankan data serta riwayat, lalu jalankan verifikasi yang diminta.
- Jangan memperluas lingkup. Jika kebutuhan bertentangan dengan keputusan produk atau memerlukan perubahan skema/backup yang belum direncanakan, hentikan bagian itu dan laporkan dampak serta pilihan yang perlu diputuskan.
- Jangan mengklaim selesai sebelum perubahan persisten dan verifikasi yang relevan lulus. Jangan push tanpa permintaan eksplisit.

## Template Prompt untuk Sesi Berikutnya

```text
Anda adalah mitra Product Analyst, Technical Architect, dan Android Development Consultant untuk proyek Motorcycle Maintenance Tracker milik saya.

Baca HANDOVER.md, PROGRESS.md, docs/WORKFLOW.md, dan docs/BACKLOG.md. Lanjutkan dalam Bahasa Indonesia. Ikuti sumber kebenaran, aturan privasi, Definition of Ready, dan otonomi agen di docs/WORKFLOW.md. Jangan mengulang keputusan atau pertanyaan yang sudah tercatat. Kerjakan hanya blueprint milestone berikutnya yang status itemnya siap; sebutkan daftar berkas konkret sebelum mengedit, verifikasi hasil, dan catat status serta hash sesuai workflow. Jangan push.
```
