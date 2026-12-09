# PilahPintar

Aplikasi web klasifikasi sampah berbasis AI dan panduan pemilahan untuk rumah tangga Indonesia, dibangun dengan Java 25, Spring Boot 4.1.2, Vaadin 25.3.4, JDBC, dan PostgreSQL menggunakan Clean Architecture.

## Prasyarat

- JDK 25+
- PostgreSQL 16+
- Node.js LTS (khusus folder `qa/` untuk audit Lighthouse, Playwright, dan axe-core)

## Penyiapan Awal

1. Buat database PostgreSQL:
   ```sql
   CREATE DATABASE pbo2026_pilahpintar;
   ```
2. Salin `.env.example` menjadi `.env` dan sesuaikan nilai database serta `APP_COOKIE_SECRET` (minimal 32 karakter acak untuk produksi).
3. Jalankan verifikasi build dan coverage JaCoCo 100%:
   ```bash
   ./mvnw clean verify
   ```
4. Jalankan aplikasi dalam mode pengembangan:
   ```bash
   ./mvnw spring-boot:run
   ```
