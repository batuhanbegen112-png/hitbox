# Desteklenen Android Sürümleri — Gerçek Durum

| Sürüm | Kodda | Durum | Gerekçe |
|---|---|---|---|
| Android 4 | `ANDROID_4` | ❌ Desteklenmiyor | O döneme ait resmi imajlar armv7/x86 odaklıydı; arm64-v8a emulator imajı yok. |
| Android 5 | `ANDROID_5` | ⚠️ Teorik olarak var, doğrulanmadı | AOSP emulator/ranchu arm64 imajı tarihsel olarak var; `ImageCatalog` içinde gerçek URL+hash doldurulmadı. |
| Android 7 | `ANDROID_7` | ⚠️ Teorik olarak var, doğrulanmadı | Aynı durum. |
| Android 9 | `ANDROID_9` | ⚠️ İlk hedef aday, doğrulanmadı | En hafif modern sürüm; ilk çalışan prototip için önerilir. |
| Android 11 | `ANDROID_11` | ⚠️ Teorik olarak var, doğrulanmadı | AOSP GSI arm64 mevcut. |
| Android 12 | `ANDROID_12` | ⚠️ Teorik olarak var, doğrulanmadı | AOSP GSI arm64 mevcut. |
| Android 14 | `ANDROID_14` | ⚠️ Teorik olarak var, doğrulanmadı | AOSP GSI arm64 mevcut. |
| Android 15 | `ANDROID_15` | ⚠️ Teorik olarak var, doğrulanmadı | AOSP GSI arm64 mevcut, TCG ile muhtemelen çok yavaş. |
| Android 16 | `ANDROID_16` | ⚠️ Teorik olarak var, doğrulanmadı | AOSP GSI arm64 mevcut, TCG ile muhtemelen çok yavaş. |
| Android 17 | `ANDROID_17` | ❌ Desteklenmiyor | Haziran 2026'da yayınlandı; bu proje için indirme linki/hash henüz doğrulanmadı. `imageAvailable=false`. |
| Android 18 | `ANDROID_18` | ❌ Desteklenmiyor | Aralık 2026 itibarıyla **henüz yayınlanmadı**. Sahte destek gösterilmiyor. |

## "⚠️ Doğrulanmadı" ne demek?

`ImageCatalog.entries` (bkz. `ImageManager.kt`) bilerek **boş** bırakıldı.
Bu, şu demek: kod, bir sürümü "mevcut" (`imageAvailable=true`) olarak
işaretlese bile, gerçek indirme URL'si ve SHA-256 özeti sen (veya ben,
gerçek AOSP kaynaklarına erişimim olan bir ortamda) doldurana kadar
**indirme denemesi başarısız olur ve bunu açıkça söyler** — sessizce
sahte bir "başarılı" döndürmez.

## Yapman/yapmam gereken sıradaki adım

1. `source.android.com` veya `dl.google.com/android/repository/sys-img`
   üzerinden hedef sürümün arm64-v8a sistem imajını ve kernelini bul.
2. SHA-256 özetini resmi kaynaktan al (dosyanın yanındaki `.sha256` veya
   repository XML'indeki `<checksum>`).
3. `ImageCatalog.entries` haritasına gerçek `ImageCatalogEntry` olarak ekle.
4. Sadece bu şekilde doldurulmuş bir sürüm gerçekten "çalışır durumda
   desteklenen" sayılmalı.
