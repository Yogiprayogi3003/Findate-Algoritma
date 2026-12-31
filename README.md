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
