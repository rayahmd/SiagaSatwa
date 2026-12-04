# Aset UI SiagaSatwa

Ilustrasi flat dengan palet prototype: hijau hutan `#1E5631`, pink `#CC3A6B`,
tint kartu `#EEF3CF` / `#FBE1EA` / `#F7E6CF` / `#E3EEDB`, dan teks `#1B1B1B`.
Semua latar transparan, kecuali splash dan ikon Play Store.

| File | Pakai untuk |
|---|---|
| `svg/ill_elephant`, `ill_tiger`, `ill_monkey`, `ill_hornbill`, `ill_snake` | Kartu Beranda, Panduan, Detail, Laporan Saya |
| `svg/ill_sent` | Layar Laporan Terkirim |
| `svg/ill_sos` | Layar SOS terkirim |
| `svg/ill_empty` | Daftar laporan kosong |
| `svg/splash_scene` / `splash_background` | Splash dengan teks / tanpa teks |
| `svg/logo_siagasatwa` | Logo horizontal untuk presentasi dan laporan |
| `svg/ic_siagasatwa_512` | Ikon aplikasi (sumber) |
| `png/` | Versi PNG resolusi tinggi (lebar 960 px; splash 1170 px) |
| `playstore/ic_siagasatwa_512.png` | Ikon listing Google Play (512 × 512, tanpa transparansi) |
| `android/drawable/*.xml` | Vector drawable Android (sudah terpasang di proyek) |

- Figma: seret file SVG ke kanvas, semua bentuk tetap bisa diedit.
- Logo dan splash memakai teks Poppins. Bila font itu tidak terpasang, pakai versi PNG.
- Sumber gambar dibuat sebagai kode (`tools/make.py`) agar warna dan bentuk mudah diubah lalu diekspor ulang.
