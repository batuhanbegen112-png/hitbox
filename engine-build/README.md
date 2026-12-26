# QEMU'yu ARM64 Android hedefi için çapraz derleme

Bu klasördeki betikler, **kendi bilgisayarında** (bu sohbet ortamında değil)
çalıştırılmak üzere yazıldı, çünkü:

- Android NDK gerektiriyor (r27 veya üstü önerilir).
- `dl.google.com` / `maven.google.com` erişimi gerektiriyor.
- Derleme 20-40 dakika ve birkaç GB disk alanı sürebilir.

## Adımlar

1. Android NDK'yı kur (Android Studio → SDK Manager → SDK Tools → NDK).
2. QEMU kaynağını çek (bu depo gerçek ve herkese açık):
   ```bash
   git clone --depth 1 --branch v9.1.0 https://github.com/qemu/qemu.git
   ```
3. `fetch_qemu.sh` ve `build_qemu_arm64.sh` betiklerini, kendi NDK yolunla
   düzenleyip çalıştır.
4. Derleme çıktısı olan `qemu-system-aarch64` ikilisini
   `app/src/main/jniLibs/arm64-v8a/libqemu_system_aarch64.so` olarak
   **yeniden adlandırarak** yerleştir (Android, native kütüphanelerin
   `lib*.so` adlandırmasını ve çalıştırma iznini bekler — bu yüzden
   isim değişikliği gerekiyor, işlevsel bir QEMU derlemesi olmaya devam eder).
5. `-DCONFIG_TCG=y -DCONFIG_KVM=y --target-list=aarch64-softmmu` bayraklarıyla
   derle; KVM desteği derlemede bulunsun, çalışma anında zaten
   `QemuTcgEngine.probeCapabilities()` gerçek erişimi test edip karar veriyor.

## Lisans uyarısı

QEMU **GPLv2** lisanslıdır (bkz. `docs/LICENSES.md`). İkiliyi APK içine
gömüp dağıtmadan önce bu lisansın gereksinimlerini (kaynak kodu erişimi
sağlama dahil) karşıladığından emin ol.
