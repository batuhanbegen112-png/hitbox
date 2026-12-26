# Kullanılan Açık Kaynak Bileşenler ve Lisansları

| Bileşen | Kaynak | Lisans | Nasıl kullanılıyor |
|---|---|---|---|
| QEMU | github.com/qemu/qemu | GPL-2.0-or-later | Alt süreç olarak derlenip çalıştırılıyor (bkz. `engine-build/`) |
| AOSP kernel (goldfish/ranchu dalı) | android.googlesource.com/kernel/goldfish | GPL-2.0 | Misafir çekirdeği olarak kullanılacak (kullanıcı tarafından indirilecek) |
| AOSP sistem imajı (aosp_arm64 / GSI) | android.googlesource.com/platform/build | Apache-2.0 | Misafir sistemi olarak kullanılacak (kullanıcı tarafından indirilecek) |
| AndroidX (core-ktx, activity-compose, room, work) | Google Maven | Apache-2.0 | Standart Android uygulama bağımlılıkları |
| Jetpack Compose + Material3 | Google Maven | Apache-2.0 | UI katmanı |
| Kotlin stdlib / coroutines | JetBrains/Google Maven | Apache-2.0 | Dil ve eşzamanlılık |

## Dağıtım öncesi yapılması gereken

QEMU **GPLv2** olduğu için, bu projeyi APK olarak dağıtırsan:
1. QEMU'nun kaynak kodunu (veya kaynak koduna erişim bilgisini) kullanıcıya
   sunman gerekir — `github.com/qemu/qemu` zaten herkese açık olduğu için
   bu genelde `engine-build/README.md`'ye referans vermekle çözülür, ama
   bu konuda bir hukuk danışmanından teyit almanı öneririm (ben avukat
   değilim).
2. Uygulamanın geri kalanı (Kotlin kodu) için GPL'in "türetilmiş eser"
   zorunluluğu, QEMU'yu statik bağlamak yerine ayrı bir ikili dosya olarak
   `exec` ile çalıştırman nedeniyle muhtemelen devreye girmez, ama bu da
   kesin hukuki görüş değildir.
