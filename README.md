# PilahPintar - Klasifikasi Sampah Berbasis AI

**PilahPintar** membantu pengguna mengenali jenis sampah rumah tangga Indonesia (**Organik**, **Anorganik**, **B3**, **Residu**) melalui foto maupun pencarian teks, lalu menyajikan langkah pemilahan dan peringatan keselamatan terkurasi tanpa bergantung pada teks bebas LLM untuk panduan keselamatan.

## Fitur Utama

- **Pindai Foto AI & Fallback Terstruktur:** Klasifikasi foto melalui endpoint OpenAI-compatible Chat Completions (`OPENAI_ENDPOINT`, default `deepseek-v4-flash`) atau Anthropic Messages API (maksimal 8 MB, EXIF dihapus dan diperkecil ke sisi terpanjang ≤ 1280 px oleh `JavaImageProcessor`), dilengkapi wizard pilih manual 3 langkah serta fallback ke Kamus Sampah saat AI nonaktif atau kuota harian (default 20/hari) habis.
- **Kamus Sampah & Pencarian Fuzzy:** Seed awal 66 benda umum di seluruh sub-kategori dengan normalisasi kata dan peringkat skor (cocok persis, alias, awalan, mengandung, fuzzy Levenshtein ≤ 2).
- **Panduan Pembuangan Terkurasi (`DisposalGuides`):** Langkah persiapan, pembuangan, peringatan wajib untuk semua sub-kategori B3, serta catatan bahwa warna wadah dapat mengikuti aturan pengelola sampah setempat.
- **Riwayat, Umpan Balik, & Dashboard:** Riwayat pindai dengan filter kategori/tanggal/ketidakpastian yang tersimpan di URL, konfirmasi atau koreksi kategori, dan statistik pribadi.
- **Autentikasi & Panel Admin:** Sesi cookie `PILAHPINTARSESSION` dan cookie remember-me HMAC-SHA256 `pilahpintar_auth`, registrasi/login/profil (termasuk foto profil JPEG tervalidasi), serta rute khusus `ADMIN` (`/admin`, `/admin/dictionary`, `/users`) tanpa mengekspos foto atau isi pindai milik pengguna lain.
- **Panduan Pilah Publik (`/guide`):** Dapat diakses langsung sebelum masuk atau mendaftar.

## Arsitektur & Teknologi

| Komponen | Nilai / Catatan |
|---|---|
| Bahasa & Framework | Java 25, Spring Boot 4.1.2, Vaadin 25.3.4 (Flow) |
| Persistensi | `spring-boot-starter-jdbc` + PostgreSQL (runtime), H2 mode PostgreSQL (test) |
| HTTP & Pengolahan Gambar | `java.net.http.HttpClient` & `javax.imageio` bawaan JDK |
| Keamanan | `PasswordHasher` SHA-256 bersalt, `TokenSigner` HMAC-SHA256, `SecurityHeadersFilter`, `FileStorage` JPEG allowlist |
| Pengujian & Coverage | JUnit 5, Karibu Testing 2.7.3, JaCoCo 0.8.14 (threshold 100% di luar `framework/view` & `framework/auth`) |
| Audit QA (`qa/`) | Node.js LTS, Lighthouse 12.8.2, Playwright 1.65.2, `@axe-core/playwright` 4.14.1 |

Struktur layer Clean Architecture (`org.delcom.ifs25052proyekpbo2026springboot`):

- `domain`: entity, enum, record model, `DisposalGuides`, exception terstruktur, port (`IWasteClassifier`, `IImageProcessor`, `IImageStore`, repository interface).
- `usecase`: `AuthUseCase`, `ScanUseCase`, `DictionaryUseCase`, `UserUseCase`, `AdminStatsUseCase`.
- `adapter`: `ai` (`OpenAiVisionWasteClassifier`, `ClaudeVisionWasteClassifier`, `DictionaryWasteClassifier`, `DisabledWasteClassifier`, `PromptBuilder`, `AiResponseParser`), `image`, `presenter` (`ScanPresenter`), `repository` (`Jdbc*`, `InMemory*`, `SchemaInitializer`, `DictionarySeed`), `security` (`TokenSigner`), `storage` (`FileStorage`).
- `framework`: `auth` (`AuthSession`), `view` (Vaadin views & reusable components).

## Prasyarat

- JDK 25+
- PostgreSQL 16+
- Node.js LTS (hanya diperlukan di folder `qa/` untuk Lighthouse, Playwright, dan axe-core)

## Konfigurasi & Penyiapan Database

1. Buat database PostgreSQL:
   ```sql
   CREATE DATABASE pbo2026_project;
   ```
2. Salin `.env.example` ke `.env` (jangan pernah commit `.env`):
   - `APP_PORT`: port HTTP aplikasi (default `8080`).
   - `DB_HOST`, `DB_PORT`, `DB_DATABASE`, `DB_USERNAME`, `DB_PASSWORD`: koneksi PostgreSQL (default database `pbo2026_project`).
   - `ROOT_USERNAME`, `ROOT_PASSWORD`: akun admin seed awal saat startup jika belum ada di tabel `users`.
   - `UPLOAD_DIR`: direktori penyimpanan gambar unggahan (default `uploads`).
   - `OPENAI_ENDPOINT`, `OPENAI_KEY`, `OPENAI_MODEL`: endpoint Chat Completions OpenAI-compatible (default `https://delcom.org/api/v1` dan `deepseek-v4-flash`). Saat `OPENAI_KEY` kosong, AI dinonaktifkan otomatis ke mode kamus/manual.
   - Variabel opsional tambahan (tetap didukung dengan nilai default aman): `APP_COOKIE_SECRET`, `COOKIE_SECURE`, `AI_PROVIDER` (`openai`/`anthropic`/`none`), `ANTHROPIC_API_KEY`, `AI_MODEL`, `AI_TIMEOUT_SECONDS`, `AI_MAX_TOKENS`, `AI_DAILY_LIMIT`.

## Menjalankan & Membangun Aplikasi

### Mode Pengembangan

```powershell
# Opsi 1: lewat script PowerShell helper
.\dev.ps1

# Opsi 2: langsung lewat Maven Wrapper
./mvnw spring-boot:run
```

### Build Production & Menjalankan JAR

```powershell
./mvnw -Pproduction -DskipTests clean package
java -Dvaadin.productionMode=true -jar target/ifs25052-proyek-pbo2026-springboot-0.0.1-SNAPSHOT.jar
```

> Catatan Vaadin 25: jika build `-Pproduction` memperbarui `src/main/bundles/prod.bundle` tetapi folder `target/classes/META-INF/VAADIN/webapp` belum masuk ke JAR, jalankan sekali lagi `./mvnw -Pproduction -DskipTests package` (tanpa `clean`) atau gunakan pipeline `Jenkinsfile` yang sudah menangani kondisi ini otomatis.

## Pengujian, Coverage, & Audit QA

```powershell
# Unit test + integrasi JDBC + Karibu view test + cek JaCoCo 100%
./mvnw clean verify
```

Audit performa, aksesibilitas, dan E2E dijalankan dari folder `qa/` terhadap aplikasi build production yang sedang berjalan:

```powershell
cd qa
npm install
node run-audits.mjs --base-url="http://localhost:8080" --runs=3 --screenshots --dialogs
node e2e.mjs --base-url="http://localhost:8080" --phase=phase1 --user=uji_lokal
```

## Dokumentasi Terkait

- [docs/DECISIONS.md](docs/DECISIONS.md): catatan keputusan teknis, verifikasi library, dan fallback tooling.
- [docs/QA.md](docs/QA.md): hasil lengkap audit Lighthouse 11 rute, axe 5 dialog, uji E2E Playwright, dan verifikasi persistensi PostgreSQL.
- `Jenkinsfile`: pipeline CI/CD (Build & Test + JaCoCo 100%, Trivy scan `--skip-dirs qa`, Package, Publish, Deploy).
