# Product Management Frontend

Frontend sederhana dengan React, TypeScript, dan Vite. Isinya register/login, daftar produk, detail, pencarian nama, filter harga, tambah/edit, dan hapus dengan konfirmasi. CSS memakai font biasa, tabel, form, dan tombol tanpa library UI.

## Menjalankan lokal — lima langkah

Prasyarat: Node.js 22.12 atau lebih baru pada seri 22, npm, dan backend project ini. Dependency pertama kali memerlukan koneksi ke npm registry.

1. Jalankan backend mengikuti [README backend](../backend/README.md). Pastikan `http://127.0.0.1:18080/api/health` bisa dibuka.
2. Buka terminal baru di folder `product-management/frontend`.
3. Jalankan `npm ci` untuk memasang dependency sesuai `package-lock.json`.
4. Jalankan `npm run dev`.
5. Buka `http://127.0.0.1:5173`, pilih **Create account**, register, lalu login.

Untuk menghentikan frontend, tekan Ctrl+C di terminal frontend. Backend dijalankan di terminal terpisah.

## Build

Jalankan `npm run build`. Perintah ini mengecek TypeScript dan membuat hasil build di `dist/`.

Untuk mencoba hasil build secara lokal, jalankan `npm run preview`, lalu buka `http://127.0.0.1:5173`. Backend harus tetap berjalan.

Vite development dan preview meneruskan `/api` ke `http://127.0.0.1:18080`. Browser cukup mengirim request ke `/api`; tidak perlu memasukkan URL backend pada setiap komponen. Jika port backend diubah, sesuaikan kedua target proxy di `vite.config.ts`.

## Perilaku aplikasi

- Register membuat akun dan mengembalikan pengguna ke form login.
- Token hanya disimpan di memory React. Reload, menutup tab, atau logout menghapus login pada frontend.
- Setiap request produk membawa header `Authorization: Bearer <token>`.
- Response 401 dari endpoint produk mengembalikan pengguna ke login dengan pesan session expired.
- Logout membuang token di frontend. Backend tidak menyediakan pencabutan token; token yang sudah terbit tetap berlaku sampai expiry.
- Form memakai validasi HTML dan menampilkan pesan validasi dari backend. Backend tetap menentukan apakah input valid.
- Search diterapkan saat tombol **Search** ditekan. **Reset** menghapus seluruh filter; **Refresh** memuat ulang dengan filter yang sudah diterapkan.
- Harga ditampilkan dengan dua desimal tanpa simbol mata uang karena backend tidak menentukan mata uang.
- Setelah tambah/edit/hapus, daftar dimuat ulang. Filter tetap dipakai; produk yang berhasil disimpan bisa tidak muncul jika tidak memenuhi filter tersebut.
- Tombol/form dinonaktifkan saat request terkait berjalan. Request daftar lama dibatalkan ketika filter berubah atau halaman produk ditutup.
- Semua pengguna login boleh mengelola semua produk sesuai aturan backend.

Halaman menggunakan bahasa Inggris sederhana. Frontend memiliki dependency dan konfigurasi sendiri.

Lihat [hasil verifikasi](../docs/VERIFIKASI.md).

## Batas scope

`npm run preview` hanya untuk mencoba hasil build secara lokal. Hosting production perlu server static dan routing `/api` ke backend; deployment belum dikerjakan.

Build dan integrasi API client sudah diuji. Instalasi dari registry pada folder benar-benar kosong dan pengujian browser belum berhasil dijalankan karena pembatasan lingkungan; detailnya dicatat pada dokumentasi verifikasi.
