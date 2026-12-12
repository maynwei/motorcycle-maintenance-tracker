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
| M17-01 | Polish katalog dan status: label Good menggantikan OK; Unknown Baseline seragam; peringatan wet clutch hanya untuk model berkopling basah; catatan kecocokan netral untuk pilihan pemilik; ban Genio 20.000 km (Custom); Roller Genio 25.000 km / 730 hari (Custom); katalog oli per model/jenis (10W-40, 10W-30 matic, oli gardan); katalog ban per ukuran velg (17 inci, 12 inci). | P1 | L | M17 | Done | `f017581`, `7cedacb`, `74eb252`, `41cf941`, `ef69dcf`, `da7a192`, `4bfa30c` |
| 13 | Dokumen SIM dengan pengingat 30 hari; tidak menyimpan nomor SIM atau foto. | P3 | L | M18 | Planned | — |
| 12 | Oli gardan terpilih per motor dan bobot peringatan bertingkat untuk komponen lain (perubahan skema). | P2 | L | M19 | Planned | — |
| L-01 | Pemilik mengisi masa berlaku plat Vixion (08.30). | P2 | S | — | Planned | — |
| L-02 | Pemilik mengisi odometer pemasangan ban Genio. | P2 | S | — | Planned | — |
| L-03 | PDF manual dan aset sumber di `docs/` belum terlacak Git; pemilik memutuskan menyimpan di luar repo atau meng-commit-nya. | P2 | S | — | Planned | — |

## Blueprint M18 — Dokumen SIM

**Status:** Planned; belum siap dikerjakan. Berkas implementasi dan pilihan persistensi/backup harus dipastikan sebelum M18 dimulai.

### Aturan dan tes wajib

- Catat hanya tanggal masa berlaku SIM dan kirim pengingat 30 hari sebelum kedaluwarsa.
- Jangan meminta atau menyimpan nomor SIM maupun foto SIM.
- Tentukan cakupan penyimpanan dan backup/restore sebelum implementasi; jika pilihan ini mengubah Room atau Backup JSON, rencanakan kompatibilitas versinya.
- Tes wajib: batas pengingat 30 hari dan tanggal kedaluwarsa; UI hanya menampilkan/mengubah tanggal; validasi backup/restore bila tanggal dimasukkan ke backup.

### Kriteria selesai

- Pengingat 30 hari diuji; tanggal tetap tersimpan sesuai keputusan persistensi/backup.
- Tidak ada nomor atau foto SIM yang diminta, disimpan, dibackup, atau ditampilkan.
- Daftar berkas final ditetapkan sebelum kode diubah; tes unit, UI, dan migrasi yang relevan lulus.
