package com.androidvirtualmaster

import android.app.Application

class AndroidVirtualMasterApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Bilerek bos: 3. taraf analytics/crash-reporting SDK'si
        // EKLENMEDI (bkz. docs/SECURITY_AUDIT.md). Hata ayiklama kayitlari
        // yalnizca Logcat'e ve yerel dosyaya yazilir, disariya gonderilmez.
    }
}
