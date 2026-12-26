package com.androidvirtualmaster.vm

import android.content.Context
import com.androidvirtualmaster.data.*
import com.androidvirtualmaster.engine.*
import com.androidvirtualmaster.image.ImageManager
import com.androidvirtualmaster.image.DownloadResult
import kotlinx.coroutines.flow.Flow

/**
 * UI'nin konustugu tek giris noktasi. Kotlin tarafindaki tum is mantigini
 * burada topluyoruz ki Compose ekranlari "aptal" (yalnizca state gosteren)
 * kalsin.
 */
class VmManager(private val context: Context) {

    private val db = VmDatabase.getInstance(context)
    private val dao = db.virtualDeviceDao()
    private val imageManager = ImageManager(context)
    private val engine: VirtualizationEngine = QemuTcgEngine(context)

    fun observeDevices(): Flow<List<VirtualDevice>> = dao.observeAll()

    val engineState = engine.state

    suspend fun createDevice(
        name: String,
        version: SupportedAndroidVersion,
        ramMb: Int,
        storageMb: Int
    ): Result<Long> {
        if (!version.imageAvailable) {
            return Result.failure(
                IllegalArgumentException("${version.displayName}: ${version.note}")
            )
        }
        val id = dao.insert(
            VirtualDevice(
                name = name,
                androidVersionId = version.id,
                ramMb = ramMb,
                storageMb = storageMb
            )
        )
        return Result.success(id)
    }

    suspend fun downloadImageFor(deviceId: Long, onProgress: (Float) -> Unit): Result<Unit> {
        val device = dao.getById(deviceId) ?: return Result.failure(IllegalStateException("Cihaz bulunamadi"))
        val version = SupportedAndroidVersion.entries.firstOrNull { it.id == device.androidVersionId }
            ?: return Result.failure(IllegalStateException("Bilinmeyen Android surumu: ${device.androidVersionId}"))

        return when (val result = imageManager.download(version, onProgress)) {
            is DownloadResult.Success -> {
                dao.update(
                    device.copy(
                        imageDownloaded = true,
                        imageLocalPath = result.systemImageFile.parentFile?.absolutePath
                    )
                )
                Result.success(Unit)
            }
            is DownloadResult.Failure -> Result.failure(IllegalStateException(result.reason))
        }
    }

    suspend fun start(deviceId: Long): Result<Unit> {
        val device = dao.getById(deviceId) ?: return Result.failure(IllegalStateException("Cihaz bulunamadi"))
        if (!device.imageDownloaded || device.imageLocalPath == null) {
            return Result.failure(IllegalStateException("Once imaj indirilmeli."))
        }
        val base = device.imageLocalPath
        val config = VmLaunchConfig(
            deviceId = device.id,
            kernelPath = "$base/${device.androidVersionId}-kernel",
            systemImagePath = "$base/${device.androidVersionId}-system.img",
            dataImagePath = "$base/${device.androidVersionId}-data.img",
            ramMb = device.ramMb,
            storageMb = device.storageMb,
            guestRootRequested = device.rootEnabled
        )
        val result = engine.start(config)
        if (result.isSuccess) {
            val caps = engine.probeCapabilities()
            dao.update(device.copy(lastAccelMode = caps.recommendedAccel))
        }
        return result
    }

    suspend fun stop(): Result<Unit> = engine.stop()

    suspend fun toggleGuestRoot(deviceId: Long, enable: Boolean): Result<Unit> {
        val device = dao.getById(deviceId) ?: return Result.failure(IllegalStateException("Cihaz bulunamadi"))
        dao.update(device.copy(rootEnabled = enable))
        return Result.success(Unit) // VM yeniden baslatilinca etkili olur, UI'da bunu belirtiyoruz
    }

    suspend fun delete(device: VirtualDevice) {
        dao.delete(device)
        // TODO: imaj dosyalarinin diskten silinmesi (kullaniciya onay sorulduktan sonra)
    }
}
