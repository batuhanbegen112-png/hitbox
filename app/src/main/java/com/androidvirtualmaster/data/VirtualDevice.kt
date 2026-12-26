package com.androidvirtualmaster.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Tek bir sanal Android profilini temsil eder.
 *
 * NOT: androidVersion burada serbest metin degil, [SupportedAndroidVersion]
 * enum'undan geliyor -- kullanicinin henuz var olmayan bir surumu
 * "destekleniyormus gibi" secmesini mimari seviyede engelliyoruz.
 */
@Entity(tableName = "virtual_devices")
data class VirtualDevice(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val androidVersionId: String, // SupportedAndroidVersion.id
    val ramMb: Int,
    val storageMb: Int,
    val rootEnabled: Boolean = false,
    val imageDownloaded: Boolean = false,
    val imageLocalPath: String? = null,
    val lastAccelMode: AccelMode = AccelMode.UNKNOWN,
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

enum class AccelMode {
    UNKNOWN,
    TCG_SOFTWARE,   // dogrulanmis, varsayilan calisma modu
    KVM_HARDWARE    // yalnizca cihazda /dev/kvm gercekten dogrulanirsa kullanilir
}

/**
 * Talep edilen tum Android surumlerinin kayitlarini TUTAR ama her biri icin
 * `imageAvailable` alani gercek arastirmaya dayanir. UI katmani yalnizca
 * imageAvailable == true olanlari secilebilir gosterir; digerleri
 * "yakinda eklenecek" rozetiyle gri gosterilir. Bkz. docs/SUPPORTED_VERSIONS.md
 */
enum class SupportedAndroidVersion(
    val id: String,
    val displayName: String,
    val apiLevel: Int,
    val imageAvailable: Boolean,
    val note: String
) {
    ANDROID_4("android4", "Android 4", 15, imageAvailable = false,
        note = "Resmi GSI/emulator imajlari arm64-v8a icin mevcut degil (donem armv7/x86 odakliydi). Desteklenmiyor."),
    ANDROID_5("android5", "Android 5", 21, imageAvailable = true,
        note = "AOSP emulator (ranchu) arm64 imaji SDK uzerinden temin edilebilir, dogrulanmasi gerekir."),
    ANDROID_7("android7", "Android 7", 24, imageAvailable = true,
        note = "AOSP emulator arm64 imaji mevcut, dogrulanmasi gerekir."),
    ANDROID_9("android9", "Android 9", 28, imageAvailable = true,
        note = "AOSP GSI + emulator arm64 imaji mevcut. Ilk hedef aday surum."),
    ANDROID_11("android11", "Android 11", 30, imageAvailable = true,
        note = "AOSP GSI arm64 mevcut."),
    ANDROID_12("android12", "Android 12", 31, imageAvailable = true,
        note = "AOSP GSI arm64 mevcut."),
    ANDROID_14("android14", "Android 14", 34, imageAvailable = true,
        note = "AOSP GSI arm64 mevcut."),
    ANDROID_15("android15", "Android 15", 35, imageAvailable = true,
        note = "AOSP GSI arm64 mevcut, agir olabilir."),
    ANDROID_16("android16", "Android 16", 36, imageAvailable = true,
        note = "AOSP GSI arm64 mevcut, dogrulanmasi gerekir."),
    ANDROID_17("android17", "Android 17", 37, imageAvailable = false,
        note = "Android 17 Haziran 2026'da yayinlandi; GSI/emulator imajinin bu proje icin dogrulanmis indirme linki henuz eklenmedi. 'Yakinda' olarak isaretli."),
    ANDROID_18("android18", "Android 18", 0, imageAvailable = false,
        note = "Android 18 henuz yayinlanmadi (Aralik 2026 itibariyle mevcut degil). Sahte destek gosterilmiyor.");

    companion object {
        fun selectable(): List<SupportedAndroidVersion> = entries.filter { it.imageAvailable }
        fun comingSoon(): List<SupportedAndroidVersion> = entries.filter { !it.imageAvailable }
    }
}
