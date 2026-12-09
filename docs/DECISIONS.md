# Catatan Keputusan Teknis (DECISIONS.md)

Dokumen ini mencatat seluruh keputusan implementasi, penyesuaian terhadap PRD PilahPintar v1.0, serta hasil verifikasi API dan tooling.

## 1. Penamaan Paket & Artefak Workspace
- Workspace aktif menggunakan nama folder `ifs25052-proyek-pbo2026-springboot` dengan `artifactId: ifs25052-proyek-pbo2026-springboot` dan base package `org.delcom.ifs25052proyekpbo2026springboot` (mengikuti prefix workspace `ifs25052`, menggantikan contoh `ifs25014` pada PRD §2.1).
- Nama database PostgreSQL tetap `pbo2026_pilahpintar`, cookie sesi `PILAHPINTARSESSION`, cookie auth bertanda tangan `pilahpintar_auth`, dan zona waktu bisnis `Asia/Jakarta`.

## 2. Rute & Hak Akses
- Rute publik: `/login`, `/register`, `/guide` (serta aset statis `/uploads/**`, `/icons/**`, `/styles.css`, `/robots.txt`).
- Rute terproteksi (`USER` & `ADMIN`): `/`, `/scan`, `/history`, `/dictionary`, `/profile`.
- Rute admin (`ADMIN` saja, `USER` diarahkan ke `/`): `/admin`, `/admin/dictionary`, `/users`.
- Rute tidak dikenal ditangani `RouteNotFoundView` dengan status HTTP `404`.

## 3. Verifikasi API & Library Classpath
- **Jackson**: Diverifikasi melalui `./mvnw dependency:tree` menggunakan Jackson 3 (`tools.jackson.core:jackson-databind:3.1.7`, paket `tools.jackson.databind.*`, serta `com.fasterxml.jackson.core:jackson-annotations:2.21`).
- **Vaadin 25.3.4**: Menggunakan `UploadHandler.inMemory((metadata, data) -> ...)` (`com.vaadin.flow.server.streams.UploadHandler`) sebagai pengganti `Receiver`/`MemoryBuffer`, `AppLayout` (`addToNavbar`), dan `@Push` / `ui.getPushConfiguration().setPushMode(...)`.
- **Anthropic Messages API**: Endpoint `POST https://api.anthropic.com/v1/messages`, header `x-api-key`, `anthropic-version: 2023-06-01`, `content-type: application/json`, blok gambar `{"type":"image","source":{"type":"base64","media_type":"image/jpeg","data":"..."}}` (batas 5 MB per gambar terenkode base64; sisi terpanjang ≤ 1280 px sudah sangat aman di bawah batas), model default `claude-haiku-5-5` (dapat diganti via `AI_MODEL`).

## 4. Aturan Kualitas UI (`antislop` mode DURING + `ponytail` mode full)
- **Substitusi Em Dash (R-02)**: Semua teks UI Bahasa Indonesia tidak menggunakan karakter em dash (`—`). Label `WasteCategory.B3` memakai `"B3 (Bahan Berbahaya & Beracun)"` dan pemisah kalimat memakai koma, titik dua, atau tanda kurung.
- **Design Read**: Aplikasi utilitas pemilahan sampah untuk rumah tangga dan komunitas bank sampah Indonesia, gaya visual botanical-utilitarian bersih (teal `#0F766E`, kartu putih `#FFFFFF` di atas latar `#F6F8F7`, badge kategori warna + ikon + teks), dial `ENERGY 2 / RHYTHM 2 / MOTION 1`.
- **Fallback Tooling**: Karena plugin `frontend-design` / `code-review` / `security-review` / `product-self-knowledge` tidak tersedia sebagai skill terpisah, digunakan skill aktif `antislop` + `antislop-ui` + `antislop-human` + `antislop-layoutmobile` + `antislop-copywriting` bersama standar PRD §8 & §14, verifikasi web docs resmi, dan audit Playwright + Lighthouse + `@axe-core/playwright` di folder `qa/`.
