# API Backend

Base URL lokal: `http://127.0.0.1:18080`. Request body menggunakan `Content-Type: application/json`.

## Endpoint

| Method dan path | Login diperlukan | Response berhasil |
|---|---|---|
| `GET /api/health` | Tidak | 200, status aplikasi |
| `POST /api/auth/register` | Tidak | 201, ID dan email akun |
| `POST /api/auth/login` | Tidak | 200, token dan informasi akun |
| `GET /api/products` | Ya | 200, array produk |
| `GET /api/products/{id}` | Ya | 200, detail produk |
| `POST /api/products` | Ya | 201, produk dan header Location |
| `PUT /api/products/{id}` | Ya | 200, produk yang diubah |
| `DELETE /api/products/{id}` | Ya | 204, tanpa body |

## 1. Register

Kirim `POST /api/auth/register`:

```json
{
  "email": "user@example.com",
  "password": "password123"
}
```

Response 201:

```json
{
  "id": 1,
  "email": "user@example.com"
}
```

Akun belum login otomatis. Email yang sudah terdaftar menghasilkan 409, termasuk perbedaan huruf besar/kecil.

## 2. Login

Kirim body yang sama ke `POST /api/auth/login`. Response 200:

```json
{
  "accessToken": "<token hasil login>",
  "tokenType": "Bearer",
  "expiresIn": 1800,
  "user": {
    "id": 1,
    "email": "user@example.com"
  }
}
```

Untuk setiap request produk, tambahkan header:

```text
Authorization: Bearer <token hasil login>
```

Email/password salah menghasilkan 401. Token invalid, expired, atau milik akun yang sudah tidak ada juga menghasilkan 401.

## 3. Tambah dan ubah produk

Body `POST /api/products` dan `PUT /api/products/{id}`:

```json
{
  "name": "Keyboard",
  "description": "USB keyboard",
  "price": 250000.50
}
```

Deskripsi boleh null atau tidak dikirim. PUT mengganti nilai nama/deskripsi/harga; nama dan harga tetap wajib.

Contoh response produk:

```json
{
  "id": 1,
  "name": "Keyboard",
  "description": "USB keyboard",
  "price": 250000.50,
  "createdAt": "2026-12-22T10:00:00.123Z"
}
```

Saat create, header `Location` berisi `/api/products/1`. Saat update, `createdAt` tetap sama. Jangan kirim ID atau `createdAt` pada body; field tambahan ditolak dengan 400.

## 4. Daftar dan pencarian

Contoh request:

```text
GET /api/products
GET /api/products?name=keyboard
GET /api/products?minPrice=100000
GET /api/products?maxPrice=300000
GET /api/products?name=keyboard&minPrice=100000&maxPrice=300000
```

Response berupa array; hasil kosong adalah `[]`. Pencarian nama tidak membedakan huruf besar/kecil. Batas harga termasuk dalam hasil. Jika nama dan harga diberikan bersama, semua syarat harus terpenuhi. Karakter `%` dan `_` dicari sebagai teks; URL-encode `%` menjadi `%25`.

Filter negatif, rentang minimum lebih besar dari maksimum, atau parameter harga bukan angka menghasilkan 400.

## 5. Error

Semua error controller/security menggunakan bentuk:

```json
{
  "status": 400,
  "message": "Please check the input fields.",
  "path": "/api/products",
  "errors": {
    "name": "Name is required.",
    "price": "Price must be at least 0.01."
  }
}
```

`errors` berupa object kosong jika tidak ada error per field.

| Status | Kondisi |
|---|---|
| 400 | Body/parameter invalid, field tidak dikenal, ID tidak positif |
| 401 | Login gagal atau token tidak valid/tidak tersedia |
| 403 | Akses ditolak security |
| 404 | Produk atau route tidak ditemukan setelah autentikasi |
| 405 | HTTP method tidak didukung |
| 409 | Email sudah terdaftar |
| 415 | Content-Type tidak didukung |
| 500 | Kegagalan internal dengan pesan aman |

Stack trace tersedia pada log server untuk error internal, bukan pada response API.

## Mencoba manual

Gunakan Postman atau HTTP client di IntelliJ: register → login → salin token → tambahkan header Authorization → create → list/search → detail → update → delete. Setelah delete, detail produk yang sama harus menghasilkan 404. Request produk tanpa token harus menghasilkan 401.
