# SiagaSatwa — MVP Android (Kotlin + Jetpack Compose)

Aplikasi *citizen science* untuk melaporkan konflik satwa liar. Kode ini mengikuti PRD
"SiagaSatwa" (lingkup P0) dan desain Figma (20 layar: Login, Daftar, Izin, Beranda, Lapor,
Bidik, AI, Terkirim, Laporan Saya, Panduan, SOS, Akun saya, Edit identitas, serta Inbox, Peta,
Detail, Tugaskan, dan Akun untuk petugas).

> **Status:** proyek sudah di-build (`assembleDebug`) dan lolos uji end-to-end otomatis
> `FullFlowTest` (Robolectric), yang menjalankan alur warga + petugas lengkap dari login sampai
> SOS. Yang **belum** bisa diuji di sesi pembuatan: Firebase sungguhan, login Google, kamera,
> kompas/sensor, dan GPS di HP asli.

## 1. Menjalankan

1. Install **Android Studio** versi terbaru dengan JDK 17 bawaan.
2. Pilih **File › Open**, lalu pilih folder `SiagaSatwa` ini. Android Studio akan mengunduh
   Gradle 8.14.3 dan semua dependensi (butuh internet).
3. Jalankan konfigurasi `app` di HP Android 8.0+ (minSdk 26). Lebih baik pakai HP sungguhan,
   karena emulator tidak punya kompas.

Dari terminal: `./gradlew assembleDebug` (Windows: `gradlew.bat assembleDebug`).

### Login & peran
- **Warga:** daftar dengan nama, email, kata sandi (≥ 8 karakter, huruf + angka), lalu login.
  Tanpa Firebase, akun disimpan di HP (Room, kata sandi di-hash PBKDF2). Dengan Firebase, memakai
  Firebase Auth.
- **Login Google:** aktif setelah Firebase dipasang. Sebelum itu tombolnya menampilkan pesan
  "Login Google aktif setelah Firebase dipasang".
- **Petugas:** di layar Izin, ketuk **Masuk sebagai Petugas** dan isi kode akses. Kode bawaan
  mode lokal: `BKSDA-WK-2026`. Ganti lewat `OFFICER_CODE=...` di `local.properties`. Dengan
  Firebase paket gratis, peran petugas diberikan admin (lihat bagian 2 no. 6); dengan Blaze,
  kode dicek di server (Cloud Function `claimOfficer`).
- Petugas mendapat Inbox (urut triase), Peta laporan (filter + hotspot), Detail (koordinat presisi,
  ganti spesies/level), Verifikasi / Tolak (dengan alasan) / Urungkan, Tugaskan tim (+ peringatan
  warga), Selesai / Buka lagi, dan tanda SOS ditangani.
- Warga melihat status laporannya (titik merah di lonceng Beranda), alasan penolakan, dan tim
  yang ditugaskan. Di **Akun saya** warga bisa mengedit identitas, mengatur lapor anonim, dan keluar.

### Mode demo (bawaan)
Tanpa konfigurasi tambahan, aplikasi berjalan **offline penuh**:
- Akun, laporan, keputusan petugas, dan SOS disimpan di Room di HP yang sama. Jadi alur warga →
  petugas → warga bisa dicoba di satu HP: lapor sebagai warga, keluar, login sebagai petugas,
  verifikasi/tugaskan, lalu login lagi sebagai warga untuk melihat statusnya. Status hanya berubah
  karena tindakan petugas (tidak ada verifikasi otomatis palsu).
- AI-1 + AI-8 memakai hasil tiruan per kelompok satwa, dengan label "Mode demo". Setelah
  Firebase dipasang, identifikasi memakai Gemini sungguhan (lihat bagian 2).
- Ada data contoh: 4 laporan warga lain dan 1 SOS aktif di Inbox Petugas.
- Peta petugas tampil skematis sampai `MAPS_API_KEY` diisi.
- Sensor (Bidik Satwa), kamera, GPS, dan SOS tetap memakai perangkat sungguhan.

## 2. Mengaktifkan layanan sungguhan (gratis, paket Spark)

Semua langkah ini tidak butuh kartu kredit.

1. **Project Firebase.** Buat project (biarkan di paket Spark), tambahkan app Android
   `id.siagasatwa`, lalu taruh `google-services.json` di `app/`. Firebase aktif otomatis.
2. **Login.** Di Authentication aktifkan **Email/Password** dan **Google**. Untuk Google,
   daftarkan SHA-1 debug & release (`./gradlew signingReport`) di pengaturan app Android, lalu
   unduh ulang `google-services.json`.
3. **Firestore.** Buat database, lalu deploy rules dari folder `backend/`:
   `firebase deploy --only firestore:rules`.
4. **AI identifikasi (Gemini gratis).** Di Firebase console buka **AI Logic › Get started**,
   pilih **Gemini Developer API**. Jangan menaruh API key apa pun di aplikasi.
   - Model diatur di `gradle.properties`: `siaga.geminiModel=gemini-3.5-flash-lite`
     (tier gratis, sekitar 500 permintaan/hari per project). Saat kuota habis, aplikasi
     menampilkan "Kuota AI gratis hari ini habis" dan pelapor memilih spesies manual.
5. **App Check (wajib untuk AI Logic).** Di console buka **App Check**, daftarkan app dengan
   **Play Integrity**. Untuk build debug: jalankan aplikasi sekali, salin token dari Logcat
   ("Enter this debug secret into the allow list…") ke **App Check › Manage debug tokens**.
   Setelah itu aktifkan *Enforce* untuk Firebase AI Logic.
6. **Akun petugas.** Petugas mendaftar seperti biasa di aplikasi. Admin lalu menjalankan di
   laptop: `cd backend/functions && npm install && npm run build`, lalu
   `GOOGLE_APPLICATION_CREDENTIALS=service-account.json npm run set-petugas -- email@petugas.id`
   (file service account dari Project settings › Service accounts). Petugas kemudian ketuk
   **Masuk sebagai Petugas** di layar Izin; aplikasi mengenali perannya.

**Yang berbeda di paket gratis:**
- **Foto bukti** tidak diunggah (Cloud Storage butuh Blaze). Laporan tetap terkirim; foto tersimpan di HP pelapor.
- **Notifikasi** status laporan dan peringatan warga sekitar dicek aplikasi tiap ±15 menit
  (WorkManager), bukan push instan dari server.
- **Peta petugas** tampil skematis. Google Maps SDK butuh akun billing Google Cloud; bila nanti ada,
  isi `MAPS_API_KEY=...` di `local.properties`.

### Opsional: paket Blaze
Fungsi di `backend/functions` (gateway LLM `identify`, `claimOfficer` dengan kode petugas,
`sendAlert` push instan, `notifyStatusChange`) dan unggah foto ke Storage butuh paket **Blaze**.
Deploy: `npm install`, `firebase functions:secrets:set OFFICER_CODE` (dan `LLM_API_KEY` bila
memakai gateway), lalu `npm run deploy` dan `firebase deploy --only storage`. Pasang budget alert.
Bila `siaga.gatewayUrl` diisi, gateway hanya dipakai saat Firebase AI Logic tidak tersedia.

## 3. Struktur modul (sesuai PRD Bagian 10)

| Modul | Isi | Pemilik (PRD §15) |
|---|---|---|
| `:app` | Navigasi, Splash, Onboarding & izin, Beranda, FCM | Anggota 1 |
| `:core:model` | Model domain: Report, enum status/level/kejadian | Bersama |
| `:core:ui` | Tema Compose (token desain PRD §6), Poppins, ilustrasi satwa, komponen | Anggota 1 |
| `:core:data` | Room, repository offline-first, WorkManager sync, triase AI-3, DataStore, Firebase | Anggota 1 & 3 |
| `:core:sensor` | `OrientationTracker` (rotation vector + fallback accel/mag, gyroscope) | Anggota 2 |
| `:core:location` | GPS (Fused), `GeoMath` (jarak S2, proyeksi S3), deklinasi magnetik | Anggota 2 |
| `:core:network` | Retrofit ke LLM gateway | Anggota 3 |
| `:core:ai` | AI-1 + AI-8 (satu panggilan), template offline, kompres foto ≤ 500 KB | Anggota 3 |
| `:feature:report` | Lapor Cepat, Kamera, Bidik Satwa, Hasil AI, Terkirim, Laporan Saya, Detail | Anggota 1 & 2 |
| `:feature:safety` | Panduan 4 satwa (offline), Kontak darurat + SOS tahan 3 detik | Anggota 2 |
| `:feature:account` | Login, Daftar, Google Sign-In, Akun saya, Edit identitas, kode petugas | Anggota 1 |
| `:feature:map` | Peta petugas (Google Maps atau peta skematis) dan peta dekat lokasi | Anggota 1 |
| `:feature:responder` | Inbox, Peta laporan, Detail, Tugaskan tim, Akun petugas | Anggota 3 |
| `backend/` | Cloud Functions (gateway LLM, notifikasi status, `claimOfficer`, `sendAlert`), Firestore & Storage rules | Anggota 3 |

Ada dua modul tambahan di luar daftar PRD: `:core:model` dan `:core:ui`. Keduanya dibuat agar
model dan tema bisa dipakai bersama oleh semua modul fitur.

## 4. Fitur PRD → kode

- **F1/F9 Lapor cepat + antrean offline:** `LaporScreen`, `ReportFlow`, `DefaultReportRepository.submit()` (tulis ke Room dulu), `SyncWorker`.
- **F2 Jenis kejadian:** `EventType`. Satu-satunya isian wajib; tombol Kirim nonaktif sebelum dipilih.
- **F3 Media:** foto lewat CameraX (`CaptureScreen`), diputar dan dikompres ≤ 500 KB, EXIF lokasi terhapus. *Video dan suara belum dibuat.*
- **F4 + S1/S2/S3/S10:** `BidikScreen`/`BidikViewModel`, `OrientationTracker`, `GeoMath`, `Declination`. Tersedia fallback arah manual (tanpa magnetometer) dan rentang jarak manual.
- **F5/F7 AI + panduan:** `DefaultAiRepository` (Gemini lewat `FirebaseGemini`, prompt & validasi di `GeminiPrompt`, daftar spesies wilayah di `RegionSpecies`), `AiResultScreen`, `SafetyGuides`.
- **F8 Status & notifikasi:** timeline di `SentScreen`, `SiagaMessagingService`, dan fungsi `notifyStatusChange`.
- **F10 SOS:** `SosScreen` (tahan 3 detik, hitung mundur 10 detik, tombol Batal), `SosRepository` dengan kirim ulang lewat `SyncWorker`.
- **F11 (diubah):** warga **tidak** melihat laporan orang lain. Peta dan daftar sekitar hanya ada di Inbox Petugas, dan dijaga juga oleh `firestore.rules`.
- **F12 Inbox petugas:** `InboxScreen`, dengan query Room terurut DARURAT → WASPADA → OBSERVASI.
- **AI-3 Triase:** `TriageRules`. Aturan hanya bisa menaikkan level, misalnya harimau/gajah < 200 m dari permukiman = Darurat dan serangan ke manusia = Darurat.
- **S4/S8:** orientasi dicatat saat foto diambil, dan muncul peringatan "Tahan ponsel" bila gyroscope > 1 rad/s.

## 5. Uji

- Unit test: `GeoMathTest`, `OrientationMathTest`, `TriageRulesTest`, `GeminiIdentifyTest`
  (validasi jawaban AI, coba ulang, kuota habis, offline) — klik kanan › Run.
- Uji end-to-end: `./gradlew :app:testDebugUnitTest --tests "id.siagasatwa.FullFlowTest"`.
  Alurnya: login/daftar (validasi) → Izin → Beranda → Lapor → Akun & Edit → Laporan saya →
  Panduan → keluar → daftar petugas (kode salah lalu benar) → Inbox → Detail → Verifikasi →
  Tugaskan → Peta (filter + SOS ditangani) → Akun petugas → login warga lagi → status
  "UR menuju lokasi" → SOS. Tambahkan `-Proborazzi.test.record=true` untuk menyimpan tangkapan
  layar setiap langkah di `app/build/outputs/roborazzi/flow/`.
- **Wajib dicek di HP sungguhan** sebelum uji kompas (PRD §2). Arahkan kamera ke utara menurut
  peta, lalu pastikan angka di layar Bidik mendekati 0°. Arahkan ke kaki tiang berjarak 10 m;
  "Sudut tunduk" harus positif dan jaraknya sekitar 10 m. Bila tandanya terbalik, perbaiki di
  `OrientationReading.depressionDeg`.
- Cek sensor semua HP anggota paling lambat 30 November (PRD §14).

## 6. Belum dikerjakan (perlu diputuskan tim)

- Enkripsi Room dengan SQLCipher (PRD §10/§12).
- Rekaman video ≤ 30 detik dan suara (F3). Tombolnya sudah ada, tapi hanya menampilkan "belum tersedia".
- Verifikasi Firebase App Check di gateway LLM (hanya relevan bila memakai paket Blaze).
- Mode lokal hanya berbagi data di satu HP. Agar warga dan petugas di HP berbeda saling terhubung, Firebase wajib dipasang.
- Nomor kontak darurat sengaja kosong (`Regions.DEMO`). Isi dengan nomor resmi.
- Isi panduan keselamatan harus direview mitra konservasi sebelum dipakai di lapangan.
- Item P1 dan pengembangan lanjut (geofence F14, mode patroli, AI-2/4/5/6/7) belum dikerjakan.

Font Poppins dibundel dengan lisensi SIL OFL 1.1 (lihat `core/ui/FONTS_LICENSE.md`).
