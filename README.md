# Jam Saya — AI Circadian, Daily Time Budget & Cross-Timezone Planner

Aplikasi web proyek akhir mata kuliah PBO 2026 (`ifs25039-proyek-pbo2026-springboot-jam`) berbasis **Java 25, Spring Boot 4.1.2, Vaadin 25.3.4, Spring JDBC (tanpa ORM), dan PostgreSQL** dengan **Clean Architecture** (`domain <- usecase <- adapter/framework`).

## Fitur Utama
1. **Live Sekarang (Real-Time)**
   - **Jam Dunia Real-Time**: Waktu langsung di 4 zona berbeda (`Asia/Jakarta`, `Asia/Makassar`, `Asia/Jayapura`, `Europe/London`).
   - **Argo Nilai Waktu & Biaya Rapat**: Stopwatch real-time yang menghitung nilai Rupiah berjalan per detik sesuai tarif per jam dan jumlah peserta, lalu dapat disimpan ke Time Bank.
   - **Kalau Tidur Sekarang & Status Kafein**: Rekomendasi jam bangun segar berdasarkan siklus tidur 90 menit + 15 menit terlelap (`SleepCycleCalculator`) serta pengecekan batas kafein 6 jam sebelum tidur.
   - **Neraca 24 Jam & Waktu Kosong**: Menghitung sisa waktu kosong hari ini (`1.440` menit dikurangi tidur, kerja/kuliah, rutinitas, dan catatan Time Bank hari ini) beserta opsi jalur produktif vs seimbang 70/30 (`TimeToolsCalculator`).
2. **Nilai Waktu & Time Bank**
   - **Time-to-Money Calculator**: Menghitung berapa jam kerja, persentase penghasilan bulanan, dan estimasi hari kerja yang dibutuhkan untuk membeli suatu barang.
   - **Audit Waktu Terbuang & Time Bank**: Menabung menit fokus (`DEPOSIT`), mencairkan saldo hiburan (`WITHDRAW`), dan menghitung kerugian Rupiah dari aktivitas tidak produktif (`LOSS`).
3. **Tidur & Anti-Telat**
   - **Kalkulator Siklus Tidur**: Menghitung mundur jam tidur ideal dari target jam bangun.
   - **Kalkulator Waktu Mundur**: Menghitung jam wajib mulai bersiap (`ReverseTimeCalculator`) dengan daftar persiapan dan toleransi macet.
4. **Zona Rapat**
   - Konverter waktu rapat lintas zona Indonesia & internasional serta pencari otomatis **Jam Emas Rapat** (`09:00-16:00` aktif bersama, `MeetingZoneAligner`).
5. **Jadwal Tersimpan & Integrasi AI**
   - Manajemen CRUD jadwal perjalanan lintas zona (`TRAVEL`) maupun rutinitas/shift (`NIGHT_SHIFT`), langkah harian (`SLEEP`, `LIGHT`, `CAFFEINE`), upload gambar bukti, halaman Admin read-only (`/users`, `/user-trips`), serta generator jadwal AI asinkron (`OpenAiJamService`, prompt JSON-only -> preview -> Terapkan).

> Catatan: Seluruh hasil hitungan siklus tidur dan jadwal adaptasi berlabel **Estimasi** dan **bukan saran medis**.

## Prasyarat & Setup Lokal
1. **Java 25** dan **PostgreSQL** (buat database kosong bernama `proyek_pbo2026_jam`, tabel dibuat otomatis oleh `SchemaInitializer`).
2. Salin `.env.example` menjadi `.env` dan isi nilainya (file `.env` otomatis diabaikan oleh `.gitignore` dan **tidak boleh di-commit**):
   - `DB_HOST`, `DB_PORT`, `DB_DATABASE`, `DB_USERNAME`, `DB_PASSWORD`
   - `ROOT_USERNAME`, `ROOT_PASSWORD` (minimal 8 karakter, tanpa nilai default di kode)
   - `SESSION_SECRET` (string acak panjang tanpa nilai default di kode)
   - `OPENAI_ENDPOINT`, `OPENAI_KEY`, `OPENAI_MODEL` (opsional; fallback `InMemoryJamAiService` jika key kosong)
3. Verifikasi build, test (H2 mode PostgreSQL), cakupan **JaCoCo 1.00**, dan frontend Vaadin production:
   ```powershell
   .\mvnw.cmd clean verify -Pproduction
   ```
4. Jalankan aplikasi di `http://localhost:8080`:
   ```powershell
   .\mvnw.cmd spring-boot:run
   ```

## Catatan CI/CD (Jenkins, SonarQube) & Deploy Delcom
- `Jenkinsfile` membangun proyek dengan `./mvnw` di container Linux: pastikan izin eksekusi `mvnw` sudah tercatat di Git (`git update-index --chmod=+x mvnw`).
- Pengujian unit/UI (`Karibu Testing 2.7.3`) berjalan sepenuhnya menggunakan **H2 (`MODE=PostgreSQL`)** dan tidak membutuhkan PostgreSQL maupun jaringan eksternal.
- Target artefak build Jenkins: `target/*-SNAPSHOT.jar` (`version` = `0.0.1-SNAPSHOT`).
- Saat deploy ke Delcom dengan opsi `database: none`, pastikan variabel `DB_HOST`, `DB_PORT`, `DB_DATABASE`, `DB_USERNAME`, `DB_PASSWORD`, `ROOT_USERNAME`, `ROOT_PASSWORD`, dan `SESSION_SECRET` pada `.env` server Delcom menunjuk ke server PostgreSQL yang dapat dijangkau dari server Delcom (bukan `localhost` laptop lokal).
