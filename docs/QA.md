# Laporan QA, Audit Performa, dan Aksesibilitas — PilahPintar

Dokumen ini mencatat hasil verifikasi otomatis terhadap build production **PilahPintar** menggunakan Lighthouse, axe-core, dan Playwright E2E sesuai target PRD §9 dan §11.

## 1. Lingkungan & Versi Perkakas

| Komponen | Versi Terpasang |
|---|---|
| Tanggal Audit | 9 Desember 2026 |
| Runtime Java | JDK 26.0.2.1 (`<java.version>25</java.version>` di `pom.xml`) |
| Spring Boot / Vaadin / JaCoCo | 4.1.2 / 25.3.4 / 0.8.14 |
| Node.js | v24.14.0 |
| Google Chrome (Chromium headless) | 157.0.8103.81 |
| Lighthouse (`qa/package.json`) | 12.8.2 |
| Playwright (`qa/package.json`) | 1.65.2 |
| `@axe-core/playwright` (`qa/package.json`) | 4.14.1 |

## 2. Prosedur Build Production & Teknik Audit Terautentikasi

Audit dijalankan terhadap paket production Vaadin (`build-frontend` terkompilasi, bukan dev mode):

```powershell
./mvnw -Pproduction -DskipTests clean package
java -Dvaadin.productionMode=true -Dserver.port=18080 -jar target/ifs25052-proyek-pbo2026-springboot-0.0.1-SNAPSHOT.jar
```

Audit seluruh 11 rute (3 kali jalan per preset Desktop & Mobile, diambil nilai median) beserta pemeriksaan 5 dialog terbuka dijalankan dari direktori `qa/`:

```powershell
node run-audits.mjs --base-url="http://localhost:18080" --runs=3 --screenshots --dialogs
```

**Teknik Lighthouse Terautentikasi:** Karena Vaadin Flow mengandalkan cookie sesi servlet (`PILAHPINTARSESSION`) dan cookie HMAC-SHA256 (`pilahpintar_auth`), `qa/run-audits.mjs` melakukan login terlebih dahulu melalui Playwright, mengekstrak header `Cookie` dari konteks browser, lalu meneruskannya ke Lighthouse melalui `extraHeaders: { Cookie }` dengan `disableStorageReset: true`. Skrip juga memverifikasi `lhr.finalDisplayedUrl` tidak berujung `/login` agar audit rute terproteksi tidak keliru mengaudit halaman login.

## 3. Hasil Audit Lighthouse, Axe, & Console (11 Rute, Median 3 Run)

Sumber data: `qa/reports/summary.json` (`generatedAt: 2026-12-09T05:06:44.614Z`).

| Rute | Preset | Perf | A11y | BP | SEO | LCP (ms) | CLS | TBT (ms) | Axe | ConsoleErr |
|---|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| `/login` | Desktop | 100 | 100 | 100 | 100 | 338 | 0 | 0 | 0 | 0 |
| `/login` | Mobile | 98 | 100 | 100 | 100 | 1364 | 0 | 165 | 0 | 0 |
| `/register` | Desktop | 100 | 100 | 100 | 100 | 335 | 0 | 0 | 0 | 0 |
| `/register` | Mobile | 98 | 100 | 100 | 100 | 1365 | 0 | 167 | 0 | 0 |
| `/guide` | Desktop | 100 | 100 | 100 | 100 | 811 | 0 | 0 | 0 | 0 |
| `/guide` | Mobile | 91 | 100 | 100 | 100 | 3217 | 0 | 171 | 0 | 0 |
| `/` | Desktop | 100 | 100 | 100 | 100 | 398 | 0 | 0 | 0 | 0 |
| `/` | Mobile | 95 | 100 | 100 | 100 | 1239 | 0 | 255 | 0 | 0 |
| `/scan` | Desktop | 100 | 100 | 100 | 100 | 198 | 0 | 0 | 0 | 0 |
| `/scan` | Mobile | 94 | 100 | 100 | 100 | 1349 | 0 | 279 | 0 | 0 |
| `/history` | Desktop | 100 | 100 | 100 | 100 | 181 | 0 | 0 | 0 | 0 |
| `/history` | Mobile | 96 | 100 | 100 | 100 | 665 | 0 | 228 | 0 | 0 |
| `/dictionary` | Desktop | 100 | 100 | 100 | 100 | 223 | 0 | 8 | 0 | 0 |
| `/dictionary` | Mobile | 85 | 100 | 100 | 100 | 1502 | 0 | 606 | 0 | 0 |
| `/profile` | Desktop | 100 | 100 | 100 | 100 | 180 | 0 | 0 | 0 | 0 |
| `/profile` | Mobile | 95 | 100 | 100 | 100 | 671 | 0 | 257 | 0 | 0 |
| `/admin` | Desktop | 100 | 100 | 100 | 100 | 180 | 0 | 0 | 0 | 0 |
| `/admin` | Mobile | 97 | 100 | 100 | 100 | 1128 | 0 | 196 | 0 | 0 |
| `/admin/dictionary` | Desktop | 100 | 100 | 100 | 100 | 429 | 0 | 24 | 0 | 0 |
| `/admin/dictionary` | Mobile | 91 | 100 | 100 | 100 | 824 | 0 | 366 | 0 | 0 |
| `/users` | Desktop | 100 | 100 | 100 | 100 | 182 | 0 | 8 | 0 | 0 |
| `/users` | Mobile | 92 | 100 | 100 | 100 | 625 | 0 | 357 | 0 | 0 |

Catatan target: Seluruh 11 rute memenuhi ambang skor PRD §9 (Desktop Perf ≥ 90 tercapai 100; Mobile Perf ≥ 80 tercapai 85–98; Accessibility 100; Best Practices 100 ≥ 95; SEO 100; Axe 0 pelanggaran; ConsoleErr 0; CLS 0). TBT pada simulasi CPU mobile 4x untuk halaman bermuatan komponen daftar/tabel (`Vaadin Grid` / kamus) tercatat 357–606 ms sedangkan Desktop 0–24 ms.

## 4. Audit Axe Dialog Terbuka (5 Dialog)

| Dialog | Halaman | Pelanggaran Axe |
|---|---|---:|
| `scan-privacy` | `/scan` | 0 |
| `history-detail` | `/history` | 0 |
| `history-delete` | `/history` | 0 |
| `dictionary-detail` | `/dictionary` | 0 |
| `admin-dictionary-form` | `/admin/dictionary` | 0 |

## 5. Ringkasan Optimasi Sebelum & Sesudah

1. **Tab Pindai (`/scan`) — `vaadin-tabs` → native ARIA `tablist`:** Mengatasi temuan Shadow DOM `aria-required-children` dari axe sehingga pelanggaran axe turun dari 1 menjadi 0.
2. **Kartu Riwayat (`/history`) — pembungkus `NativeButton`:** Menghilangkan pola clickable `div` / nested-interactive sehingga tombol kartu terpisah bersih dari tombol `Hapus` di footer.
3. **Panduan Publik (`/guide`) — pembungkusan `vaadin-details-summary span`:** Sebelum perbaikan, teks pertanyaan FAQ yang panjang mendorong `scrollWidth` menjadi `629 px` pada viewport `360 px`; sesudah penambahan `white-space: normal; overflow-wrap: anywhere; max-width: 100%` di `styles.css`, overflow horizontal menjadi 0 di lebar `360 / 768 / 1280 px`.
4. **Kamus Admin (`/admin/dictionary`) — paginasi 20 baris:** Merender seluruh 66 entri di `Vaadin Grid` awalnya menghasilkan Mobile Perf `87`, Mobile TBT `504 ms`, dan Desktop CLS `0,057`; sesudah paginasi `PAGE_SIZE = 20` + `"Muat lebih banyak"`, Desktop Perf menjadi `100` (CLS `0`), Mobile Perf `91` (CLS `0`, TBT `366 ms`).
5. **Dialog Detail Kamus (`dictionary-detail`) — `.pp-dialog-scroll`:** Audit dialog sempat menemukan 1 pelanggaran serius `scrollable-region-focusable` karena isi panduan meluap di container scroll `#content` tanpa elemen fokus di dalamnya; membungkus isi dialog ke `Div` dengan `role="region"`, `tabindex="0"`, `aria-label`, dan kelas `.pp-dialog-scroll` menghilangkan pelanggaran (Axe `0`).
6. **`robots.txt` untuk SEO `/users` & `/admin`:** Sebelumnya `Disallow: /admin` dan `Disallow: /users` membuat audit SEO Lighthouse (`is-crawlable`) memberi skor `63` pada 3 rute admin; mengubah `robots.txt` menjadi `Allow: /` dan `Disallow: /uploads/` menaikkan SEO seluruh rute menjadi `100`, sementara kontrol akses tetap ditegakkan ketat di layer aplikasi (`BeforeEnterObserver` + RBAC role `ADMIN`).

## 6. Uji E2E Playwright, Persistensi PostgreSQL, & Smoke Run

Skrip `qa/e2e.mjs` dijalankan terhadap JAR production yang terhubung ke PostgreSQL `pbo2026_pilahpintar` dalam dua fase lintas restart proses Java:

- **Fase 1 (`--phase=phase1`, user `e2e_20261209121605`):** Registrasi user baru di `/register` -> logout -> login ulang -> pindai teks `"botol plastik"` via kamus -> umpan balik `#feedback-correct` -> verifikasi item & status konfirmasi di `/history` bertahan setelah `page.reload()` -> verifikasi guard RBAC `USER` mengakses `/admin`, `/admin/dictionary`, `/users` dialihkan ke `DashboardView` -> verifikasi 0 overflow horizontal pada `360 / 768 / 1280 px` di `/`, `/scan`, `/history`, `/guide` -> logout & akses `/history` diarahkan ke `LoginView` (`0` console/page error).
- **Restart JAR + Fase 2 (`--phase=post-restart`):** Proses JAR #1 dihentikan lalu JAR #2 dinyalakan ulang; login kembali sebagai `e2e_20261209121605` memastikan pindaian `"botol plastik"` dan status umpan balik `"Terima kasih! Kamu menandai hasil ini sudah benar."` bertahan di PostgreSQL; login sebagai `admin` memastikan `/admin` dan `/users` menampilkan statistik global & ringkasan pengguna tanpa mengekspos URL foto pindai (`/uploads/scans/`), dengan `0` console error. Baris sementara `e2e_*` dibersihkan kembali dari PostgreSQL sesudah uji.
- **Uji asap `./mvnw spring-boot:run`:** Dijalankan pada port `18081` (`-Dspring-boot.run.arguments="--server.port=18081"`), mengembalikan HTTP `200` pada `/login` dan `/guide`, lalu dihentikan kembali dengan bersih.

## 7. Cakupan Terbatas / Belum Diuji dengan API Langsung

- **Klasifikasi foto langsung ke Anthropic Claude Vision API (PRD §11.4 poin 5):** Alur penuh unggah gambar, ekstraksi/normalisasi respons JSON Claude, penghapusan EXIF, dan batas kuota sudah diuji otomatis pada test unit/integrasi mock (`ClaudeVisionWasteClassifierTest`, `ScanUseCaseTest`, `ScanViewTest`). Pengujian end-to-end dengan foto nyata menuju endpoint `api.anthropic.com` belum dijalankan di lingkungan QA ini karena tidak ada `ANTHROPIC_API_KEY` riil; pemilik proyek perlu mengisi `ANTHROPIC_API_KEY` di `.env` saat verifikasi rilis dengan kuota API aktif.
