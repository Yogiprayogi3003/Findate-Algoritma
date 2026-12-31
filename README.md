# Findate Algoritma

Aplikasi Flutter untuk mencatat hasil permainan Findate dan menampilkan 3 estimasi kandidat berdasarkan frekuensi, recency, dan transisi hasil.

## Build APK di Ubuntu 22.04
```bash
flutter create --platforms=android --org id.yogidev .
flutter pub get
flutter build apk --release
```
APK: `build/app/outputs/flutter-apk/app-release.apk`

Catatan: kandidat adalah estimasi statistik, bukan prediksi pasti atau akses algoritma internal Findate.


## Floating bubble lintas aplikasi

1. Buka Findate Algoritma.
2. Tekan ikon bubble di AppBar atau tombol **Aktifkan**.
3. Android akan membuka halaman izin **Tampil di atas aplikasi lain**. Aktifkan izin untuk Findate Algoritma.
4. Kembali ke Findate Algoritma lalu tekan **Aktifkan** sekali lagi.
5. Bubble 🔮 dapat digeser dan diketuk untuk membuka panel mini. Ketuk salah satu dari 8 makanan untuk menyimpan hasil langsung. Kandidat diperbarui otomatis.

Floating bubble menggunakan Android overlay permission yang diberikan secara eksplisit oleh pengguna. Estimasi kandidat bersifat statistik, bukan prediksi pasti.
