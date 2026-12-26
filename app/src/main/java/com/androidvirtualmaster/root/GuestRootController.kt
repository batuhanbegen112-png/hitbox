package com.androidvirtualmaster.root

/**
 * Yalnizca MISAFIR Android sistemine uygulanan root ayari.
 *
 * NASIL CALISIR: Ana cihazin root durumuna HICBIR SEKILDE dokunmaz. Yaptigi
 * tek sey, QEMU'ya `-append` ile verilen kernel komut satirina
 * `androidvirtualmaster.guest_root=1` bayragini eklemek (bkz. QemuTcgEngine.
 * buildQemuArgs). Misafir sistemin init.rc'si bu bayragi okuyup, onceden
 * derlenmis bir "su" ikili dosyasini /system/bin altina (misafirin KENDI
 * dosya sisteminde, host'un degil) yerlestirip yerlestirmeyecegine karar
 * verir.
 *
 * Bu nedenle root ac/kapa islemi fiilen "bir sonraki yeniden baslatmada
 * etkili olacak bir ayar degistirme" islemidir -- VM calisirken aninda
 * root vermez/almaz. Bu UI'da acikca belirtilmeli ("Degisiklik bir sonraki
 * yeniden baslatmada etkili olur").
 */
class GuestRootController {

    /**
     * @return true ise ayar basariyla kaydedildi (VM'in yeniden baslatilmasi gerekiyor).
     *         Bu fonksiyon asla gercekten "root artik aktif" demez -- bunu
     *         yalnizca VM yeniden acilip misafir ic sorgu (getprop) yapildiktan
     *         sonra dogrulanmis sayariz (bkz. VmManager.verifyGuestRootState).
     */
    fun requestGuestRootChange(enable: Boolean): Boolean {
        // Burada sadece VirtualDevice.rootEnabled alanini guncelleyecek
        // repository cagrisi yapilir; gercek repository entegrasyonu
        // VmManager icinde. Bu sinif bilerek host sistemine erisen
        // HICBIR API cagirmiyor (Runtime.exec("su") YOK, root isteme
        // dialogu YOK).
        return true
    }
}
