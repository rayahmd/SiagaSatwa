# CLAUDE.md — SiagaSatwa

Aplikasi Android *citizen science* untuk melaporkan konflik manusia–satwa liar (pilot: Braja Selebah,
Lampung Timur). Warga melapor (foto + jarak/arah dari sensor HP), petugas BKSDA memverifikasi dan
menugaskan tim. Desain acuan: Figma `vs9fMWSGk9SZEjVzvzQ6hS` (20 layar). Panduan setup lengkap untuk
manusia ada di `README.md`.

## Bahasa
- Semua teks UI, pesan error, dan komentar kode memakai **Bahasa Indonesia**. Pertahankan itu.
- Jawab pengguna dalam Bahasa Indonesia.

## Stack
Kotlin 2.1.0 · AGP 8.7.3 · Gradle wrapper 8.14.3 · compileSdk/targetSdk 35, minSdk 26 · Jetpack Compose
(BOM 2024.12.01, Material 3) · Hilt 2.54 + KSP · Room 2.6.1 · DataStore · WorkManager (HiltWorker) ·
Firebase BOM 33.16.0 (Auth, Firestore, Functions, Messaging, AI Logic, App Check) · Credential Manager
(Google Sign-In) · Coil · maps-compose. Versi di `gradle/libs.versions.toml` — tambah dependensi lewat
version catalog, bukan string langsung.

**Jangan menaikkan Kotlin/AGP/Firebase BOM sembarangan.** Firebase BOM 34+ dikompilasi dengan Kotlin yang
lebih baru dan bisa gagal dibaca Kotlin 2.1. Kalau perlu naik, naikkan Kotlin + AGP + BOM bersamaan
lalu jalankan semua uji.

## Modul
| Modul | Isi |
|---|---|
| `:app` | `MainActivity`, `SiagaApp` (Hilt, channel notifikasi, App Check), navigasi (`ui/nav/Routes.kt`, `SiagaNavHost.kt`), Splash, Onboarding/Izin, Beranda, FCM service |
| `:core:model` | Model murni: `Report`, `UserAccount`, `Assignment`, `SosEvent`, enum (`ReportStatus`, `RiskLevel`, `UserRole`, `ResponseTeam`, `AnimalGroup`…), `DebugInfo` |
| `:core:ui` | Tema (warna `ForestGreen`, `ActionPink`, `PinkDeep`, `Ink*`), komponen (`Forms.kt`: `LabeledField`, `SolidPillButton`, `GoogleButton`; `Illustration.kt`), drawable ilustrasi |
| `:core:sensor` | Kompas/orientasi (`OrientationMath`) |
| `:core:location` | GPS + `GeoMath` (jarak, bearing, proyeksi titik satwa) |
| `:core:network` | `GatewayClient` (Retrofit ke Cloud Function `identify`, opsional/Blaze) |
| `:core:ai` | `DefaultAiRepository`: Gemini via Firebase AI Logic (`FirebaseGemini`), prompt+validasi (`GeminiPrompt`), daftar spesies wilayah (`RegionSpecies`), kompres foto, fallback demo |
| `:core:data` | Room (`SiagaDatabase` v2), `UserPreferences` (DataStore), `AuthRepository`, `ReportRepository`, `SosRepository`, remote (`FirestoreReportRemote` / `DemoReportRemote`), `SyncWorker` + `UpdatesWorker`, `LocalNotifier`, `TriageRules` |
| `:feature:report` | Lapor, Bidik Satwa (kamera+kompas), Hasil AI, Terkirim, Laporan Saya, Detail laporan |
| `:feature:map` | `OfficerMap` (Google Maps bila ada key, kalau tidak peta skematis Canvas), `CloseUpMap`, `MapModels` |
| `:feature:safety` | Panduan keselamatan, SOS (tahan 3 detik) |
| `:feature:responder` | Petugas: Inbox, Peta laporan, Detail, Tugaskan tim, Akun petugas (`OfficerViewModels.kt`) |
| `:feature:account` | Login, Daftar, Google Sign-In, Akun saya, Edit identitas, panel kode petugas |
| `backend/` | Firebase: `firestore.rules`, `storage.rules`, `functions/src/index.ts` (Node/TS) |

## Dua mode backend (penting)
Dipilih otomatis di `core/data/.../di/DataModule.kt` berdasarkan ada/tidaknya `app/google-services.json`
(plugin google-services hanya diterapkan bila file itu ada).

1. **Mode lokal/demo** (tanpa `google-services.json`): akun disimpan di Room (password PBKDF2,
   `auth/PasswordHasher.kt`), semua data di satu HP, AI pakai hasil tiruan berlabel "Mode demo",
   data contoh dari `DemoSeed`. Kode petugas lokal: `BuildConfig.OFFICER_CODE` (default
   `BKSDA-WK-2026`, ubah lewat `OFFICER_CODE=` di `local.properties`).
2. **Mode Firebase, paket gratis (Spark)** — target utama proyek ini, **semuanya harus tetap gratis**:
   - Auth Email/Password + Google; Firestore; AI = Gemini Developer API lewat Firebase AI Logic
     (model `siaga.geminiModel` di `gradle.properties`, default `gemini-3.5-flash-lite`).
   - **Tidak ada** Cloud Functions dan Cloud Storage (butuh Blaze). Karena itu: unggah foto bersifat
     opsional dan boleh gagal; notifikasi status & peringatan warga dicek `UpdatesWorker` tiap ±15 menit
     (`ReportRepository.checkUpdates()`); peran petugas = custom claim `role=petugas` ATAU dokumen
     `officers/{uid}` yang dibuat admin di console (lihat `AuthRepository.isOfficer` dan `isPetugas()`
     di `firestore.rules` — keduanya harus selalu sinkron).
   - App Check wajib untuk AI Logic. Build debug memakai debug provider dan menampilkan tokennya di
     layar Akun saya (`app/src/debug/.../AppCheckSetup.kt`); release memakai Play Integrity.
   - Fungsi di `backend/functions` (`identify`, `claimOfficer`, `sendAlert`, `notifyStatusChange`)
     hanya untuk bila nanti naik ke Blaze. Kode app harus tetap jalan tanpa fungsi-fungsi itu.

Jangan menambah fitur yang membutuhkan billing (Blaze, Google Maps SDK berbayar, LLM berbayar) tanpa
fallback gratis, dan jangan menaruh API key apa pun di aplikasi.

## Perintah
```bash
./gradlew assembleDebug                      # build APK debug (app/build/outputs/apk/debug/)
./gradlew testDebugUnitTest                  # semua uji unit + E2E Robolectric
./gradlew :app:testDebugUnitTest --tests "id.siagasatwa.FullFlowTest"   # E2E saja (beberapa menit)
./gradlew :core:ai:testDebugUnitTest         # uji AI (parser, retry, kuota, offline)
# tangkapan layar tiap langkah E2E → app/build/outputs/roborazzi/flow/
./gradlew :app:testDebugUnitTest --tests "id.siagasatwa.FullFlowTest" -Proborazzi.test.record=true
```
- Maven Central kadang membalas HTTP 429 untuk jar besar Robolectric. Tambahkan
  `-ProbolectricRepoUrl=https://maven-central.storage-download.googleapis.com/maven2` (properti opt-in
  di `app/build.gradle.kts`).
- Backend: `cd backend/functions && npm install && npm run build`; rules dideploy dengan
  `firebase deploy --only firestore:rules`.

## Uji
- `FullFlowTest` (Robolectric + Hilt + Compose UI test + Roborazzi) menjalankan alur lengkap: login/daftar
  → Izin → Beranda → Lapor → Akun/Edit → Laporan saya → Panduan → logout → daftar petugas (kode salah lalu
  benar) → Inbox → Detail → Verifikasi → Tugaskan → Peta (filter + SOS ditangani) → Akun petugas →
  login warga lagi (cek status) → SOS. **Setiap perubahan UI/alur harus tetap meloloskan uji ini.**
- Catatan uji Compose: layar SOS punya animasi tanpa henti → selalu langkah terakhir. Hindari dialog
  dengan `TextField` yang auto-focus (kursor berkedip membuat Compose tak pernah idle) — itu sebabnya kode
  petugas berupa panel inline (`OfficerCodePanel`), bukan dialog. Pakai `waitText`/`waitDesc` sebelum klik
  setelah transisi layar.
- Uji unit lain: `GeoMathTest`, `OrientationMathTest`, `TriageRulesTest`, `GeminiIdentifyTest`.

## Konvensi
- Arsitektur: Compose screen → `@HiltViewModel` (StateFlow) → repository (`core:data`) → Room dulu,
  lalu remote. Room adalah sumber kebenaran untuk UI.
- Perubahan skema Room: naikkan versi `SiagaDatabase`, tulis `Migration` eksplisit (lihat
  `MIGRATION_1_2`), commit JSON skema baru di `core/data/schemas/`. Jangan pakai destructive migration.
- Field baru di model Firestore harus punya nilai default dan di-parse toleran (dokumen lama tidak punya).
- Coroutine: tangkap `Exception` boleh, tapi **selalu lempar ulang `CancellationException`**.
- Navigasi dari hasil async lakukan di `viewModelScope` + callback, jangan dari thread lain.
- Status laporan hanya berubah karena tindakan petugas (tidak ada verifikasi otomatis palsu).
- Jangan commit `local.properties`, `app/google-services.json`, keystore, atau folder `build/`.

## Status & pekerjaan berikutnya
- Sudah: semua layar Figma, alur warga & petugas, AI Gemini gratis, mode Spark, uji E2E lolos.
- Belum diuji di perangkat nyata: Firebase sungguhan, login Google, Gemini asli, App Check, kamera/kompas/GPS.
- Ide lanjutan: identifikasi AI ditunda saat offline lalu dicoba ulang; Remote Config untuk ganti model
  Gemini tanpa rilis; ekspor laporan untuk BKSDA; Play Integrity saat rilis Play Store.
