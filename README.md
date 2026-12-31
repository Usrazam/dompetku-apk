# DompetKu Android APK Wrapper

Pembungkus Android WebView pribadi untuk **https://pottahfinance.my.id** dengan:
- Peringatan tombol Back 2x bergaya Tokopedia (**"Ketuk lagi untuk keluar"** di atas layar, jendela 2,5 detik)
- Ikon dan tema Deep Ocean (`#0B283E`)
- Dukungan penuh penyimpanan lokal, cookie Google Apps Script, dan unggah foto bukti dari galeri HP
- Tanpa data keuangan atau PIN di dalam proyek ini

## Cara Build File `.apk` Lewat GitHub Actions (Tanpa Android Studio)

1. Buat repository baru di GitHub (misalnya `dompetku-apk`, boleh **Private**).
2. Ekstrak file zip ini, lalu unggah seluruh isi folder `dompetku-apk/` (termasuk folder `.github`) ke repository tersebut.
   - Tips: kalau unggah lewat browser GitHub, pastikan folder `.github/workflows/build-apk.yml` ikut terunggah.
3. Buka tab **Actions** di GitHub → tunggu sekitar 2–3 menit sampai status **Build DompetKu APK** berwarna hijau → klik workflow-nya → unduh artifact **`DompetKu-v1.0-APK`** → ekstrak lalu instal **`DompetKu-v1.0.apk`** di HP Android-mu.
