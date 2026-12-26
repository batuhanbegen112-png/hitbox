# Test Planı ve Gerçek Durum

Hiçbir aşama burada çalıştırılamadı (Android SDK/NDK/cihaz yok). Aşağıda
her biri için durum ve nasıl test edileceği var.

| # | Aşama | Durum | Nasıl test edilir |
|---|---|---|---|
| 1 | APK derleniyor mu? | ❌ Test edilmedi | Android Studio'da "Build > Make Project" |
| 2 | Cihaza kuruluyor mu? | ❌ Test edilmedi | `adb install app-debug.apk` |
| 3 | Native motor yükleniyor mu? | ❌ Test edilmedi | `QemuTcgEngine.probeCapabilities()` çağrısının `tcgAvailable=true` dönmesi — bu, `engine-build/` adımları tamamlanıp QEMU ikilisi yerleştirildikten SONRA anlamlıdır |
| 4 | Sanallaştırma motoru başlıyor mu? | ❌ Test edilmedi | `VmManager.start()` sonrası `engineState`'in `Running`'e geçmesi |
| 5 | Misafir kernel açılıyor mu? | ❌ Test edilmedi | QEMU stderr/stdout log'larında kernel boot mesajları (Logcat, tag: `QemuTcgEngine`) |
| 6 | Android init çalışıyor mu? | ❌ Test edilmedi | Boot log'unda `init:` satırları |
| 7 | Zygote başlıyor mu? | ❌ Test edilmedi | Boot log'unda `Zygote` satırları |
| 8 | system_server çalışıyor mu? | ❌ Test edilmedi | Boot log'unda `system_server` satırları |
| 9 | Android arayüzü ekrana geliyor mu? | ❌ Test edilmedi | VNC/framebuffer akışının SurfaceView'da görünmesi — **bu prototipte görüntü akışı henüz implemente edilmedi**, yalnızca `-vnc :0` ile port açılıyor |
| 10 | Dokunmatik ekran çalışıyor mu? | ❌ Henüz implemente edilmedi | Girdi enjeksiyon katmanı bu iskelette yok |
| 11 | Uygulama yükleyip açabiliyor mu? | ❌ Henüz implemente edilmedi | Adım 9-10 tamamlanmadan test edilemez |

## Dürüst özet

Bu teslimat, **adım 1-2'yi senin ortamında denemen için gerekli her şeyi**
içeriyor. Adım 3 ve sonrası, QEMU ikilisinin gerçekten derlenip
yerleştirilmesini gerektiriyor — bu da `engine-build/` adımlarının
tamamlanmasına bağlı. Adım 9-11 (görüntü akışı + girdi enjeksiyonu) bu
iskelette **kasıtlı olarak eksik bırakıldı** çünkü bunlar olmadan "çalışan
Android ekranı" iddiası sahte olurdu — bunun yerine `VmLaunchConfig` ve
QEMU `-vnc` bayrağı hazır, bir sonraki adım gerçek bir VNC istemci
kütüphanesi (örn. Compose üzerinde `android-vnc-viewer` tarzı bir bileşen)
entegre etmek.
