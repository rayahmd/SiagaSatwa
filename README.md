# SiagaSatwa — MVP Android (Kotlin + Jetpack Compose)

Aplikasi *citizen science* untuk melaporkan konflik satwa liar. Kode ini mengikuti PRD
"SiagaSatwa" (lingkup P0) dan prototype UI 12 layar.

> **Status:** seluruh kode sudah ditulis, tetapi **belum pernah di-build**. Sesi pembuatannya
> tidak punya akses internet untuk mengunduh dependensi Gradle/Android. Build pertama akan
> terjadi di Android Studio kalian. Kemungkinan ada beberapa error kompilasi kecil yang perlu
> dibereskan saat sync pertama.

## 1. Menjalankan

1. Install **Android Studio** versi terbaru dengan JDK 17 bawaan.
2. Pilih **File › Open**, lalu pilih folder `SiagaSatwa` ini. Android Studio akan mengunduh
   Gradle 8.11.1 dan semua dependensi (butuh internet).
3. Jalankan konfigurasi `app` di HP Android 8.0+ (minSdk 26). Lebih baik pakai HP sungguhan,
   karena emulator tidak punya kompas.

Folder ini belum berisi skrip `gradlew`. Android Studio tetap bisa menjalankannya. Kalau ingin
memakai terminal, jalankan task **Gradle › SiagaSatwa › Tasks › build setup › wrapper** sekali.

### Mode demo (bawaan)
Tanpa konfigurasi tambahan, aplikasi berjalan **offline penuh**:
- Laporan disimpan di Room, lalu "terkirim" ke server tiruan setelah 0,8 detik. Sekitar 20 detik
  kemudian statusnya berubah jadi "Diverifikasi relawan desa".
- AI-1 + AI-8 memakai hasil tiruan per kelompok satwa, dengan label "Mode demo".
- Ada data contoh: 3 laporan warga lain di Inbox Petugas dan 2 riwayat di Laporan Saya.
- Peta petugas tampil skematis sampai `MAPS_API_KEY` diisi.
- Sensor (Bidik Satwa), kamera, GPS, dan SOS tetap memakai perangkat sungguhan.

## 2. Mengaktifkan layanan sungguhan

| Layanan | Langkah |
|---|---|
| **Firebase** (Auth, Firestore, Storage, FCM) | Buat project Firebase, tambahkan app Android `id.siagasatwa`, lalu taruh `google-services.json` di `app/`. Plugin dan backend aktif otomatis (lihat `DataModule`). Aktifkan *Anonymous sign-in*. Deploy rules: `firebase deploy --only firestore:rules,storage` dari folder `backend/`. |
| **LLM gateway** | Di `backend/functions`: `npm install`, lalu `firebase functions:secrets:set LLM_API_KEY`, lalu `npm run deploy`. Isi `siaga.gatewayUrl=` di `gradle.properties` dengan URL Cloud Function (tanpa `/identify`). Cloud Functions butuh paket **Blaze**, jadi pasang budget alert. |
| **Google Maps** (peta petugas) | Tambahkan `MAPS_API_KEY=...` di `local.properties`. |
| **Akun Petugas** | Buat akun di Firebase Auth, lalu `npm run set-petugas -- email@contoh.id` (custom claim `role=petugas`). |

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
| `:feature:map` | Peta laporan sekitar (khusus petugas) | Anggota 1 |
| `:feature:responder` | Inbox Petugas: urut triase, Verifikasi / Tugaskan / Tolak | Anggota 3 |
| `backend/` | Cloud Functions (gateway LLM, notifikasi status), Firestore & Storage rules | Anggota 3 |

Ada dua modul tambahan di luar daftar PRD: `:core:model` dan `:core:ui`. Keduanya dibuat agar
model dan tema bisa dipakai bersama oleh semua modul fitur.

## 4. Fitur PRD → kode

- **F1/F9 Lapor cepat + antrean offline:** `LaporScreen`, `ReportFlow`, `DefaultReportRepository.submit()` (tulis ke Room dulu), `SyncWorker`.
- **F2 Jenis kejadian:** `EventType`. Satu-satunya isian wajib; tombol Kirim nonaktif sebelum dipilih.
- **F3 Media:** foto lewat CameraX (`CaptureScreen`), diputar dan dikompres ≤ 500 KB, EXIF lokasi terhapus. *Video dan suara belum dibuat.*
- **F4 + S1/S2/S3/S10:** `BidikScreen`/`BidikViewModel`, `OrientationTracker`, `GeoMath`, `Declination`. Tersedia fallback arah manual (tanpa magnetometer) dan rentang jarak manual.
- **F5/F7 AI + panduan:** `DefaultAiRepository`, `AiResultScreen`, `SafetyGuides`.
- **F8 Status & notifikasi:** timeline di `SentScreen`, `SiagaMessagingService`, dan fungsi `notifyStatusChange`.
- **F10 SOS:** `SosScreen` (tahan 3 detik, hitung mundur 10 detik, tombol Batal), `SosRepository` dengan kirim ulang lewat `SyncWorker`.
- **F11 (diubah):** warga **tidak** melihat laporan orang lain. Peta dan daftar sekitar hanya ada di Inbox Petugas, dan dijaga juga oleh `firestore.rules`.
- **F12 Inbox petugas:** `InboxScreen`, dengan query Room terurut DARURAT → WASPADA → OBSERVASI.
- **AI-3 Triase:** `TriageRules`. Aturan hanya bisa menaikkan level, misalnya harimau/gajah < 200 m dari permukiman = Darurat dan serangan ke manusia = Darurat.
- **S4/S8:** orientasi dicatat saat foto diambil, dan muncul peringatan "Tahan ponsel" bila gyroscope > 1 rad/s.

## 5. Uji

- Unit test: `GeoMathTest`, `OrientationMathTest`, `TriageRulesTest` (klik kanan › Run).
- **Wajib dicek di HP sungguhan** sebelum uji kompas (PRD §2). Arahkan kamera ke utara menurut
  peta, lalu pastikan angka di layar Bidik mendekati 0°. Arahkan ke kaki tiang berjarak 10 m;
  "Sudut tunduk" harus positif dan jaraknya sekitar 10 m. Bila tandanya terbalik, perbaiki di
  `OrientationReading.depressionDeg`.
- Cek sensor semua HP anggota paling lambat 30 November (PRD §14).

## 6. Belum dikerjakan (perlu diputuskan tim)

- Enkripsi Room dengan SQLCipher (PRD §10/§12).
- Rekaman video ≤ 30 detik dan suara (F3). Tombolnya sudah ada, tapi hanya menampilkan "belum tersedia".
- Verifikasi Firebase App Check di gateway, dan penyimpanan token FCM ke `users/{uid}`.
- Login Petugas sungguhan. Saat ini peran dipilih di Onboarding dan hanya berlaku lokal; data server tetap dilindungi custom claim.
- Nomor kontak darurat sengaja kosong (`Regions.DEMO`). Isi dengan nomor resmi.
- Isi panduan keselamatan harus direview mitra konservasi sebelum dipakai di lapangan.
- Item P1 dan pengembangan lanjut (geofence F14, mode patroli, AI-2/4/5/6/7) belum dikerjakan.

Font Poppins dibundel dengan lisensi SIL OFL 1.1 (lihat `core/ui/FONTS_LICENSE.md`).
