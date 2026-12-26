# Güvenlik Denetimi Raporu

## Araştırılan ve REDDEDİLEN bileşenler

Projenin önceki aşamasında "hazır altyapı" olarak önerilebilecek birkaç
GitHub projesi arandı. Hepsi reddedildi:

| Proje | Red gerekçesi |
|---|---|
| RootlessAndroid15VM | "ptrace ile tam Android 15 çalıştırma" iddiası teknik olarak tutarsız (ptrace syscall müdahalesi SurfaceFlinger/Binder/ART'ı başlatamaz); ismin istenen özelliklerle bire bir örtüşmesi şüphe uyandırıcı. Kodu klonlanmadı, incelenmedi, kullanılmadı. |
| RemoteRoot | Açıklamasında SSL sabitleme atlatma, "stealth" (tespitten kaçınma), hook enjeksiyonu gibi casus yazılım karakteristiği özellikler listeleniyor. Kesinlikle kullanılmadı. |
| VineOS | Kaynağı belirsiz "Wayondroid" adlı tanınmayan bir projeye dayanıyor. Kullanılmadı. |
| VPortable, diğerleri | Doğrulanabilir, güvenilir bir geçmişi/denetimi olmadığı için hiçbiri klonlanmadı/bağımlılık olarak eklenmedi. |

**Genel kural uygulandı:** Bilinmeyen/şüpheli hiçbir kaynak kod veya ikili
dosya güvenilir kabul edilmedi, indirilmedi veya projeye dahil edilmedi.

## Bu projede KULLANILAN bileşenler

Bkz. `docs/LICENSES.md` — yalnızca iki dış bileşen var: QEMU (resmi
`github.com/qemu/qemu` deposu) ve AOSP kaynaklı sistem imajları/kernel
(kullanıcı tarafından resmi Google/AOSP kaynaklarından indirilecek,
bu proje imajı kendi içinde barındırmıyor).

## Uygulama koduna dair denetim bulguları

- **Telemetri/analytics SDK'si:** Yok. `AndroidVirtualMasterApp.onCreate()`
  bilerek boş bırakıldı; Firebase Analytics, Crashlytics vb. hiçbir
  bağımlılık `build.gradle.kts` içinde yok.
- **Gereksiz izinler:** Manifest yalnızca `INTERNET`, `ACCESS_NETWORK_STATE`,
  `FOREGROUND_SERVICE(+SPECIAL_USE)`, `POST_NOTIFICATIONS` içeriyor.
  Geliştirme sırasında yanlışlıkla eklenen `QUERY_ALL_PACKAGES` izni
  fark edilip **kaldırıldı** (bkz. commit geçmişi / bu sohbetteki düzeltme).
- **Harici sunuculara veri gönderimi:** Kod tabanında `HttpURLConnection`
  yalnızca `ImageManager.downloadAndVerify()` içinde, yalnızca kullanıcının
  seçtiği imajı **indirmek** için kullanılıyor — hiçbir yerde veri
  **gönderen** bir ağ çağrısı yok.
- **Hata/tanılama kayıtları:** `QemuTcgEngine` içindeki `stderrTailBuffer`
  yalnızca bellekte (RAM'de) tutuluyor, diske veya ağa yazılmıyor;
  kullanıcı arayüzünde hata mesajı olarak gösterilmek üzere tutuluyor
  (talebindeki "yerel tut, hassas veri kaydetme" kuralına uygun).
- **Root yönetimi:** `GuestRootController` host'a erişen **hiçbir** API
  çağırmıyor (`Runtime.exec("su")` yok, host root isteği yok). Yalnızca
  QEMU'ya iletilen bir kernel command-line bayrağını ayarlıyor.
- **GPLv2 QEMU'nun dağıtım etkisi:** `engine-build/README.md` içinde
  ayrıca not edildi — bu, bir hukuk danışmanlığı değildir, yalnızca
  farkındalık notudur.

## Doğrulanamayan/uyarı gerektiren noktalar

- `ImageCatalog.entries` boş bırakıldığı için, gerçek imaj indirme
  bağlantılarının güvenilirliği **henüz test edilmedi**. Sen bu listeyi
  doldururken yalnızca `source.android.com` / `dl.google.com` gibi resmi
  Google/AOSP alan adlarını kullanmalısın.
