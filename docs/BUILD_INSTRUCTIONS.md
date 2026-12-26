# Kendi Bilgisayarında Derleme Talimatları

## Gereksinimler
- Android Studio (güncel sürüm)
- Android SDK Platform 35, NDK 27+, CMake 3.22+
- JDK 17

## Adımlar

1. Bu klasörü Android Studio ile aç ("Open an existing project").
2. Gradle sync'i bekle. İlk seferde bazı sürümlerin güncellenmesi
   önerilebilir — kabul edebilirsin.
3. **Launcher ikonunu oluştur:** Bu iskelette gerçek bir `ic_launcher`
   mipmap seti yok (sahte/placeholder bir PNG koymak yerine, bunu Android
   Studio'nun Image Asset aracıyla sen oluşturman daha doğru): sağ tık
   `res` → New → Image Asset.
4. `engine-build/README.md` adımlarını takip ederek QEMU'yu derle ve
   `app/src/main/jniLibs/arm64-v8a/libqemu_system_aarch64.so` olarak yerleştir.
5. `docs/SUPPORTED_VERSIONS.md`'deki talimatla `ImageManager.kt` içindeki
   `ImageCatalog.entries` haritasını gerçek URL+SHA256 değerleriyle doldur.
6. Build > Build Bundle(s)/APK(s) > Build APK(s).
7. `adb install app/build/outputs/apk/debug/app-debug.apk` ile hedef
   cihazına (Redmi Note 11 Pro Plus) kur.
8. `docs/TEST_PLAN.md`'deki adımları sırayla doğrula ve sonuçları not al.

## Bir adım başarısız olursa

`docs/TEST_PLAN.md`'de her aşama için nerede loglandığı yazıyor
(çoğunlukla Logcat, tag: `QemuTcgEngine`). Hata mesajını bulduktan sonra
bu konuşmaya "şu adımda şu hatayı aldım: ..." diye dönüp devam edebiliriz
— sonraki tur gerçek hata mesajına göre kod değişikliği yapılabilir.
