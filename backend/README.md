# Product Management Backend

Backend standalone untuk register/login dan pengelolaan produk. Java 21, Spring Boot 4.2.0, Gradle 8.14.5, Spring Security, Spring Data JPA, H2, dan Log4j2.

## Menjalankan lokal — lima langkah

Prasyarat: JDK 21, `JAVA_HOME` mengarah ke JDK tersebut, dan koneksi internet untuk download Gradle/dependency pertama kali. Tidak perlu Node.js atau database server terpisah.

1. Download/clone project, lalu buka terminal di folder `backend` ini.
2. Pilih JDK 21 melalui `JAVA_HOME` dan PATH sesuai lokasi instalasi JDK di mesin tersebut. Periksa `java -version` untuk memastikan Java 21.
3. Jalankan `gradlew.bat build` di Windows atau `sh ./gradlew build` di Linux/macOS.
4. Dari folder `backend`, jalankan `java -jar build/libs/product-management.jar` menggunakan Java 21.
5. Buka `http://127.0.0.1:18080/api/health`, lalu gunakan endpoint register/login pada [dokumentasi API](../docs/API.md).

Di CMD, jika `java` pada PATH masih versi lain, langkah 4 dapat memakai `"%JAVA_HOME%\bin\java.exe" -jar build\libs\product-management.jar`. Di IntelliJ, pilih JDK 21 untuk Project SDK dan Gradle JVM.

Hentikan aplikasi dengan Ctrl+C. Aplikasi backend menyediakan API; jalankan [frontend](../frontend/README.md) pada terminal terpisah untuk halaman register/login dan produk. Data tersimpan pada `backend/data/products.mv.db` dan tetap ada setelah restart. Selalu jalankan JAR dari folder `backend` agar lokasi data konsisten.

## Test dan coverage

`gradlew.bat build` / `sh ./gradlew build` menjalankan test, membuat JAR, dan memeriksa minimal **60% line coverage**. Coverage menghitung seluruh class utama backend tanpa exclusion. Perintah `test` saja menjalankan test dan membuat report; coverage gate dijalankan oleh `check`/`build`.

- Test report: `build/reports/tests/test/index.html`.
- Coverage report: `build/reports/jacoco/test/html/index.html`.
- Controller unit test: `AuthControllerTest`, `ProductControllerTest`.
- Business logic test: `AuthServiceTest`, `ProductServiceTest`.
- Token test: `JwtServiceTest`.
- Server/database test: `ApiIntegrationTest`, memakai port acak dan H2 in-memory.

Untuk mencoba API manual di IntelliJ, buka `requests.http`, jalankan register/login, lalu salin token ke variable `token` pada file tersebut. Salin ID hasil create ke variable `productId` sebelum detail/update/delete.

[Hasil verifikasi](../docs/VERIFIKASI.md): 55 test lulus, line coverage 98.23%, dan executable JAR berhasil diuji setelah restart dengan database file terisolasi.

## Struktur kode

```text
src/main/java/id/rizki/productmanagement/
  ProductManagementApplication.java
  auth/
    controller/   HTTP register/login
    dto/          Input dan output auth
    entity/       Data akun
    repository/   Query akun
    service/      Registrasi, password, dan login
  product/
    controller/   HTTP CRUD dan pencarian
    dto/          Input dan output produk
    entity/       Data produk
    repository/   Query produk
    service/      Aturan produk dan transaksi
  security/       Verifikasi JWT dan aturan akses
  common/         Health endpoint dan error API
```

## Konfigurasi dan asumsi

| Environment | Default | Kegunaan |
|---|---|---|
| `PORT` | `18080` | Port API |
| `SERVER_ADDRESS` | `127.0.0.1` | Alamat bind server |
| `DATABASE_URL` | `jdbc:h2:file:./data/products` | Database file lokal |
| `DATABASE_USERNAME` | `sa` | Akun database lokal |
| `DATABASE_PASSWORD` | kosong | Password database lokal |
| `JWT_SECRET` | key acak setiap startup | Signing key JWT; nilai eksplisit minimal 32 byte |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173,http://127.0.0.1:5173` | Origin frontend yang diizinkan |

- Login memakai email/password. Email dinormalisasi menjadi lowercase; input email harus valid tanpa spasi di luar alamat.
- Password register 8–64 karakter, maksimal 72 byte UTF-8. Password tidak di-trim atau dicatat di log.
- Token berlaku 30 menit. Backend tidak memakai cookie/session login. Logout dilakukan frontend dengan membuang token; token yang sudah terbit tetap berlaku sampai expiry.
- Semua pengguna login boleh membaca, menambah, mengubah, dan menghapus semua produk. Tidak ada role admin atau ownership produk karena soal tidak merincinya.
- Nama wajib, maksimal 120 karakter. Deskripsi opsional, maksimal 2000 karakter. Harga minimal 0.01, maksimal 10 digit integer dan 2 desimal.
- Harga memakai `BigDecimal` dan `DECIMAL(12,2)`. API mengirim nilai numerik; mata uang tidak ditentukan oleh backend.
- ID dan waktu pembuatan dibuat server. Field input yang tidak dikenal ditolak. Waktu menggunakan `Date` sesuai contoh soal dan response ISO-8601 UTC.
- Daftar produk diurutkan ID terbaru dahulu. Pencarian nama berupa substring case-insensitive, filter harga inklusif, dan kombinasi filter memakai AND. Belum memakai pagination karena scope CRUD kecil.
- `schema.sql` adalah schema awal idempotent. Hibernate memvalidasi schema; perubahan schema berikutnya perlu migrasi yang direncanakan.
- Log4j2 mencatat registrasi/login berhasil dan perubahan produk dengan ID, serta error internal. Password, token, dan secret tidak dicatat.

Untuk hosting, atur signing key tetap, credential database, storage persistent, binding server, dan HTTPS. Default yang tersedia ditujukan untuk menjalankan lokal. Deployment belum menjadi bagian pengerjaan ini.

Backend memiliki build, konfigurasi, dan database sendiri.
