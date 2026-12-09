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

## 5. Keputusan UI, Aksesibilitas, & Audit QA (M6–M11)
- **Navigasi Tab Native ARIA di `/scan`:** Komponen `vaadin-tabs` diganti dengan `Div` bertanda `role="tablist"` dan tombol `role="tab"` (`aria-selected`, `aria-controls`, navigasi ArrowLeft/ArrowRight) karena audit axe melaporkan pelanggaran `aria-required-children` pada Shadow DOM `vaadin-tabs` di dalam alur tab Pindai.
- **Struktur Kartu Riwayat (`/history`) & Kontainer Gulir Dialog (`DictionaryView`):** Kartu `/history` memakai `NativeButton` terpisah dari footer hapus (`ConfirmDeleteDialog`) agar tidak terjadi elemen interaktif bersarang. Dialog detail kamus (`/dictionary`) membungkus konten panjang dalam `<div class="pp-dialog-scroll" tabindex="0" role="region" aria-label="...">` agar lolos aturan WCAG 2.1.1 (`scrollable-region-focusable`).
- **Paginasi Grid Admin (`/admin/dictionary`) & Pembungkusan FAQ (`/guide`):** Grid `DictionaryAdminView` dipaginasi `PAGE_SIZE = 20` dengan tombol `"Muat lebih banyak"` sehingga CLS Desktop turun dari `0,057` ke `0` dan Mobile Perf naik menjadi `91`. Di `/guide`, teks `vaadin-details-summary span` diberi `white-space: normal; overflow-wrap: anywhere` agar tidak memicu overflow horizontal di viewport `360 px`.
- **`robots.txt` vs Kontrol Akses RBAC:** Pada audit awal, aturan `Disallow: /admin` dan `Disallow: /users` membuat audit SEO Lighthouse (`is-crawlable`) turun menjadi `63` pada rute admin (padahal `/users` termasuk rute teruji target SEO `100`). `robots.txt` diubah menjadi `Allow: /` dan `Disallow: /uploads/`, sementara akses `/admin`, `/admin/dictionary`, dan `/users` tetap ditegakkan ketat di layer aplikasi melalui `MainLayout` + `BeforeEnterObserver` berbasis `Role.ADMIN`.
- **Lighthouse Terautentikasi Tanpa Puppeteer `startFlow`:** `lighthouse` `startFlow(page)` hanya mendukung Puppeteer dan tidak menerima objek `Page` Playwright. Oleh karena itu `qa/run-audits.mjs` melakukan login sekali via Playwright, meneruskan header `Cookie` sesi dan cookie HMAC-SHA256 ke `lighthouse(..., { extraHeaders: { Cookie }, disableStorageReset: true })`, serta memvalidasi `finalDisplayedUrl` agar tidak mengaudit redirect `/login`.
- **Perilaku `forwardTo` Vaadin 25 & Pemaketan `-Pproduction`:** `BeforeEnterEvent.forwardTo(...)` merender view tujuan di server tanpa selalu mengubah URL bar pada request penuh (`GET /admin` atau `GET /history` saat belum berhak/login). Selain itu, bila kompilasi ulang memperbarui `src/main/bundles/prod.bundle`, menjalankan `./mvnw -Pproduction -DskipTests package` tanpa `clean` memastikan folder `META-INF/VAADIN/webapp` ikut terkemas ke JAR production.
- **Pengecualian & Cakupan Belum Teruji Langsung:** Klasifikasi foto menuju `api.anthropic.com` sudah diuji lewat mock transport dan parser; panggilan API langsung menunggu `ANTHROPIC_API_KEY` aktif milik pemilik proyek. `.vaadin-node-tasks.lock` ditambahkan ke `.gitignore` sedangkan `package.json` dan `tsconfig.json` milik Vaadin ikut dilacak sesuai pola proyek referensi.

## 6. Penyelarasan Konfigurasi `.env` (`pbo2026_project` & OpenAI-Compatible)
- **Database PostgreSQL:** `.env` pemilik memakai `DB_DATABASE=pbo2026_project` dengan kredensial lokal PostgreSQL; `.env.example` dan `README.md` disesuaikan agar seragam sambil tetap membiarkan `.env` lokal tidak tersentuh Git.
- **Provider AI OpenAI-Compatible (`OPENAI_ENDPOINT`, `OPENAI_KEY`, `OPENAI_MODEL`):** Ditambahkan adapter `OpenAiVisionWasteClassifier` yang mengirim payload Chat Completions (`Authorization: Bearer`, blok `image_url` data URI base64 + teks, dan system prompt identik) ke `<OPENAI_ENDPOINT>/chat/completions` (default `https://delcom.org/api/v1` dan model `deepseek-v4-flash`), serta diperluasnya `AiResponseParser` agar mendukung amplop `choices[0].message.content` (string maupun array blok teks) selain amplop `content[]` milik Anthropic.
- **Perilaku Default Aman:** `app.ai.provider` default ke `${AI_PROVIDER:openai}` sehingga saat `OPENAI_KEY` diisi di `.env`, fitur AI aktif otomatis; bila `OPENAI_KEY` masih kosong, `AppConfig.wasteClassifier` otomatis memilih `DisabledWasteClassifier` sehingga aplikasi tetap berjalan dengan Kamus Sampah dan pilihan manual.
