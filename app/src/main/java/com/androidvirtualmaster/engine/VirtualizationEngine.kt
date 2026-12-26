package com.androidvirtualmaster.engine

import com.androidvirtualmaster.data.AccelMode
import kotlinx.coroutines.flow.StateFlow

/**
 * Motor soyutlamasi. Bugun tek implementasyonu [QemuTcgEngine], ama yarin
 * gercek KVM hizlandirmasi dogrulanirsa veya baska bir motor (crosvm vb.)
 * eklenirse, UI/VmManager katmani degismeden yeni implementasyon takilabilir.
 *
 * ONEMLI: Bu arayuzu implemente eden hicbir sinif "calisiyor" durumunu
 * varsaymamali -- [EngineState.FAILED] her zaman gercek bir olasilik olarak
 * ele alinmali ve kullaniciya acikca gosterilmeli.
 */
interface VirtualizationEngine {
    val state: StateFlow<EngineState>

    /** Motorun bu cihazda calisip calisamayacagini, varsayim yapmadan kontrol eder. */
    suspend fun probeCapabilities(): EngineCapabilities

    suspend fun start(config: VmLaunchConfig): Result<Unit>
    suspend fun stop(): Result<Unit>
    suspend fun reset(): Result<Unit>
}

data class EngineCapabilities(
    val tcgAvailable: Boolean,      // QEMU binary cagrilabiliyor mu (neredeyse her zaman true olmali)
    val kvmDevicePresent: Boolean,  // /dev/kvm dosyasi var mi
    val kvmDeviceReadable: Boolean, // varsa, bu uygulama ondan okuyabiliyor mu (SELinux/izin testi)
    val recommendedAccel: AccelMode
)

sealed class EngineState {
    data object Idle : EngineState()
    data object Probing : EngineState()
    data object Booting : EngineState()
    data object Running : EngineState()
    data object Stopping : EngineState()
    data class Failed(val reason: String, val stderrTail: String?) : EngineState()
}

data class VmLaunchConfig(
    val deviceId: Long,
    val kernelPath: String,
    val systemImagePath: String,
    val dataImagePath: String,
    val ramMb: Int,
    val storageMb: Int,
    val guestRootRequested: Boolean,
    val displayWidth: Int = 720,
    val displayHeight: Int = 1280
)
