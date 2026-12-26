# Android Virtual Master

Rootsuz ana cihazda, QEMU/TCG tabanli bir misafir Android sistemi calistirmayi
hedefleyen bir Android uygulamasi icin **kaynak kod iskeleti**.

## ÖNEMLİ — ŞU AN NE DURUMDA

Bu proje, bir sohbet asistaninin dosya konteynerinde yazildi. Bu konteynerde
**Android SDK, Android NDK ve Google'in Maven deposuna aglar erisimi yok**.
Bu yuzden:

- Bu proje **burada derlenmedi**. Derlenmis, imzali bir APK **bu teslimatin
  icinde yok** — boyle bir sey varsa yalan soylenmis demektir, boyle degil.
- `app/` altindaki Kotlin kodu gercek, calisacak sekilde yazildi ama
  **Android Studio'da senin acip Gradle sync + build yapman gerekiyor**.
- `engine-build/` altindaki betikler QEMU'yu ARM64 Android hedefi icin
  capraz derlemek icindir; bunlar da **NDK kurulu bir makinede** calistirilmali.
  Bu konteynerde calistirilamadi, calistirilmadi.

Yani: elindeki şey bir **iskele + gercek mantik kodu**, "tıkla-çalıştır" bir
APK degil. Asagidaki `docs/BUILD_INSTRUCTIONS.md` dosyasi, bunu kendi
bilgisayarinda gercek bir APK'ya donusturmek icin adim adim talimat icerir.

## Mimari ozeti

```
Kotlin UI (Jetpack Compose)
   -> VmRepository (Room/SQLite)      : sanal cihaz profilleri
   -> VirtualizationEngine (interface)
        -> QemuTcgEngine              : qemu-system-aarch64 alt surec olarak
   -> ImageManager                     : GSI indirme + SHA-256 dogrulama
   -> GuestRootController              : misafir-ici root (Magisk benzeri boot patch)
   -> DisplayStreamClient               : misafir framebuffer -> SurfaceView
```

Detaylar icin `docs/` klasorune bak:
- `docs/BUILD_INSTRUCTIONS.md` — gercek derleme adimlari
- `docs/SUPPORTED_VERSIONS.md` — hangi Android surumu gercekten var, hangisi yok
- `docs/SECURITY_AUDIT.md` — arastirilan/reddedilen bilesenler ve neden
- `docs/LICENSES.md` — kullanilan her bilesenin lisansi
- `docs/TEST_PLAN.md` — istenen 11 asamalik test listesi, her biri icin durum
