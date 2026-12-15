# Prosedur Persiapan Repository Publik

Dokumen ini adalah panduan untuk kemungkinan rilis publik di masa depan. Prosedur ini
belum dijalankan dan tidak memberi izin untuk mengubah visibilitas, membuat repository,
mengubah remote, atau melakukan push. Setiap tindakan publikasi memerlukan persetujuan
eksplisit pemilik setelah cakupan dan tujuan publikasi dipastikan.

## Struktur repository yang direncanakan

- Simpan repository lengkap sebagai arsip privat terpisah bernama
  `motorcycle-maintenance-tracker-arsip`, hanya setelah pemilik menyetujui pemindahan
  atau penamaan tersebut.
- Siapkan repository publik baru secara terpisah. Jangan mengubah repository atau
  remote yang sedang dipakai menjadi publik.
- Isi repository publik dengan satu snapshot bersih pada orphan branch dan satu commit
  awal. Jangan membawa riwayat commit privat, refs, tag, remote, atau metadata lain.
- Gunakan identitas author email noreply GitHub yang telah disetujui pemilik untuk
  commit awal. Jangan menebak alamat noreply atau memakai identitas orang lain.

## Checklist sebelum menyiapkan snapshot

1. Dapatkan persetujuan eksplisit untuk publikasi, pemilik/organisasi repository,
   nama repository, lisensi, dan waktu pelaksanaan. Tanpa persetujuan, berhenti pada
   dokumentasi dan audit lokal.
2. Tentukan file yang boleh dipublikasikan melalui allowlist. Tinjau source, konfigurasi,
   dokumentasi, fixture tes, mockup, gambar, font, PDF, file tak terlacak, dan hasil
   build/cache. Jangan memasukkan file hanya karena berada di workspace.
3. Audit privasi pada source, log, tes, screenshot, sample backup, metadata gambar,
   dan dokumentasi. Ganti seluruh data pemilik dengan fixture sintetis; jangan
   mengekspor backup pribadi.
4. Audit rahasia: token, password, signing key, keystore, endpoint privat, data
   analytics, file `.env`, konfigurasi lokal, dan nilai sensitif di riwayat. Rotasi
   kredensial yang pernah terpapar sebelum publikasi.
5. Audit lisensi dan provenance untuk setiap aset, font, gambar, ikon, kutipan,
   dokumen manual, library, dan file pihak ketiga. Keluarkan aset yang izinnya tidak
   jelas. Item belum diputuskan pada L-03 tetap di luar snapshot sampai pemilik
   memberi keputusan.
6. Audit `.gitignore`, file generated, submodule, Git LFS, Git hooks, workflow CI,
   serta skrip build agar tidak mengandung kredensial atau referensi mesin privat.
7. Jalankan pemeriksaan privasi serta build/test yang disetujui pada snapshot terpilih.
   Simpan hasil audit lokal dan minta pemilik meninjau daftar file sebelum membuat
   repository publik.

## Membuat commit awal yang terisolasi

1. Setelah persetujuan, siapkan clone/direktori kerja khusus dari allowlist yang sudah
   disanitasi. Jangan memakai working tree arsip privat sebagai repository publik.
2. Buat orphan branch pada repository baru yang masih kosong; salin hanya file
   allowlist dan tinjau staged diff satu per satu.
3. Set author name/email hanya untuk commit awal menggunakan email noreply yang
   pemilik konfirmasi. Jangan mengubah konfigurasi Git global.
4. Buat tepat satu commit awal. Sebelum publikasi, pastikan branch baru memiliki satu
   commit, author email sesuai persetujuan, tidak ada parent/riwayat privat, dan
   status working tree bersih.
5. Tinjau ulang file, diff, tree, metadata, serta hasil privacy/license scan dari
   clone publik. Pastikan remote lokal hanya menunjuk repository publik yang telah
   disetujui dan tidak ada URL arsip privat dalam konfigurasi atau dokumentasi.

## Persetujuan publikasi

Membuat repository, mengubah visibilitas, menambahkan atau mengganti remote, membuat
release, dan melakukan push adalah tindakan terpisah yang semuanya memerlukan
persetujuan eksplisit. Jangan melakukan tindakan tersebut berdasarkan panduan ini saja.
Jika persetujuan belum ada atau audit menemukan data, rahasia, lisensi, atau file yang
belum diputuskan, hentikan publikasi dan laporkan temuan kepada pemilik.
