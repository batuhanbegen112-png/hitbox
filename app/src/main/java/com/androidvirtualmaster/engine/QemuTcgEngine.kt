package com.androidvirtualmaster.engine

import android.content.Context
import android.util.Log
import com.androidvirtualmaster.data.AccelMode
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader

private const val TAG = "QemuTcgEngine"

/**
 * qemu-system-aarch64 ikili dosyasini (APK'nin jniLibs/arm64-v8a altinda
 * libqemu_system_aarch64.so adiyla paketlenmis, calistirilabilir olarak
 * derlenmis QEMU binary'si) alt surec olarak baslatip yoneten motor.
 *
 * Bu sinif NEDEN JNI/C++ KULLANMIYOR: bir native ikiliyi calistirmak icin
 * JNI gerekmez -- ProcessBuilder standart Android API'siyle yeterlidir.
 * JNI, yalnizca paylasimli bellek/framebuffer gibi performans-kritik
 * entegrasyonlar icin (bkz. app/src/main/cpp) ileride gerekebilir.
 *
 * NOT: Bu dosyadaki kod, QEMU ikilisinin app'in native lib dizinine
 * basariyla yerlestirilmis OLDUGUNU varsayar. O ikiliyi oraya koymak
 * engine-build/ altindaki capraz derleme adimidir ve bu konteynerde
 * YAPILMADI -- bkz. docs/BUILD_INSTRUCTIONS.md.
 */
class QemuTcgEngine(private val context: Context) : VirtualizationEngine {

    private val _state = MutableStateFlow<EngineState>(EngineState.Idle)
    override val state: StateFlow<EngineState> = _state.asStateFlow()

    private var process: Process? = null
    private val logScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val stderrTailBuffer = ArrayDeque<String>() // en fazla 200 satir tutulur, bkz. drainStream

    override suspend fun probeCapabilities(): EngineCapabilities = withContext(Dispatchers.IO) {
        val qemuBinary = resolveQemuBinary()
        val tcgAvailable = qemuBinary?.exists() == true && qemuBinary.canExecute()

        val kvmFile = File("/dev/kvm")
        val kvmPresent = kvmFile.exists()
        // Varligini gormek yetmez -- gercekten acilabiliyor mu diye dener,
        // SELinux/izin reddini burada yakalariz. Hicbir zaman "muhtemelen
        // calisir" diye varsaymayiz.
        val kvmReadable = if (kvmPresent) {
            runCatching { kvmFile.inputStream().use { it.read() } }.isSuccess ||
                runCatching {
                    // read() cogu durumda EINVAL/ENOTSUP doner ama ACCES degilse
                    // dosyaya en azindan erisim izni var demektir; FileInputStream
                    // acilisinin kendisi zaten EACCES'i firlatir.
                    kvmFile.canRead()
                }.getOrDefault(false)
        } else false

        val recommended = if (kvmPresent && kvmReadable) AccelMode.KVM_HARDWARE else AccelMode.TCG_SOFTWARE

        Log.i(TAG, "Capability probe: tcg=$tcgAvailable kvmPresent=$kvmPresent kvmReadable=$kvmReadable")

        EngineCapabilities(
            tcgAvailable = tcgAvailable,
            kvmDevicePresent = kvmPresent,
            kvmDeviceReadable = kvmReadable,
            recommendedAccel = recommended
        )
    }

    override suspend fun start(config: VmLaunchConfig): Result<Unit> = withContext(Dispatchers.IO) {
        _state.value = EngineState.Probing
        val caps = probeCapabilities()
        if (!caps.tcgAvailable) {
            val msg = "qemu-system-aarch64 bulunamadi veya calistirilamiyor. " +
                "Bu APK, engine-build/ adimlari uygulanmadan derlenmis olabilir."
            _state.value = EngineState.Failed(msg, null)
            return@withContext Result.failure(IllegalStateException(msg))
        }

        val binary = resolveQemuBinary()!!
        val accel = caps.recommendedAccel

        val args = buildQemuArgs(config, accel, binary)
        Log.i(TAG, "Baslatiliyor: ${binary.absolutePath} ${args.joinToString(" ")}")

        _state.value = EngineState.Booting
        try {
            val pb = ProcessBuilder(listOf(binary.absolutePath) + args)
                .directory(context.filesDir)
                .redirectErrorStream(false)
            pb.environment()["HOME"] = context.filesDir.absolutePath
            pb.environment()["LD_LIBRARY_PATH"] = EngineTest.prepareLibs(context).path
            val proc = pb.start()
            process = proc

            // stderr'i yerel tanilama icin tutuyoruz (kullanici disaridan gorebilir),
            // disariya hicbir yere GONDERMIYORUZ. Bkz. docs/SECURITY_AUDIT.md.
            logScope.launch { drainStream(proc.errorStream, isError = true) }
            logScope.launch { drainStream(proc.inputStream, isError = false) }

            // QEMU'nun gercekten ayakta kalip kalmadigini kisa bir sure sonra kontrol et.
            delay(1500)
            if (!proc.isAlive) {
                val exit = proc.exitValue()
                val tail = stderrTailBuffer.joinToString("\n")
                _state.value = EngineState.Failed("QEMU surec $exit koduyla hemen sonlandi.", tail)
                return@withContext Result.failure(IllegalStateException("QEMU exited with $exit: $tail"))
            }

            _state.value = EngineState.Running
            Result.success(Unit)
        } catch (e: Exception) {
            _state.value = EngineState.Failed(e.message ?: "Bilinmeyen baslatma hatasi", null)
            Result.failure(e)
        }
    }

    override suspend fun stop(): Result<Unit> = withContext(Dispatchers.IO) {
        _state.value = EngineState.Stopping
        val proc = process
        if (proc == null) {
            _state.value = EngineState.Idle
            return@withContext Result.success(Unit)
        }
        proc.destroy()
        val exited = proc.waitFor(5, java.util.concurrent.TimeUnit.SECONDS)
        if (!exited) proc.destroyForcibly()
        process = null
        _state.value = EngineState.Idle
        Result.success(Unit)
    }

    override suspend fun reset(): Result<Unit> {
        stop()
        return Result.success(Unit) // gercek reset: data image'i ilk kurulum anindaki kopyadan geri yukler (ImageManager)
    }

    private fun resolveQemuBinary(): File? {
        // Android, native kutuphaneleri her zaman <nativeLibraryDir>/lib<isim>.so
        // adiyla paketlemeyi ve calistirilabilir izinle cikarmayi bekler.
        val candidate = File(context.applicationInfo.nativeLibraryDir, "libqemu_system_aarch64.so")
        return candidate
    }

    private fun buildQemuArgs(config: VmLaunchConfig, accel: AccelMode, binary: File): List<String> {
        val accelArg = when (accel) {
            AccelMode.KVM_HARDWARE -> "kvm"
            else -> "tcg,thread=multi" // MTTCG: cok cekirdekli yazilimsal ceviri
        }
        return listOf(
            "-M", "virt",
            "-cpu", "max",
            "-accel", accelArg,
            "-m", "${config.ramMb}",
            "-smp", "4",
            "-kernel", config.kernelPath,
            "-drive", "file=${config.systemImagePath},if=virtio,format=raw,readonly=on",
            "-drive", "file=${config.dataImagePath},if=virtio,format=raw",
            "-device", "virtio-gpu-pci",
            "-device", "virtio-tablet-pci",
            "-device", "virtio-keyboard-pci",
            "-netdev", "user,id=net0",
            "-device", "virtio-net-pci,netdev=net0",
            "-nographic", // ilk prototipte framebuffer'i VNC/soket uzerinden alacagiz, dogrudan pencere yok
            "-vnc", ":0,to=10",
            "-append", "androidboot.hardware=virt console=ttyAMA0 " +
                "androidboot.selinux=permissive " +
                (if (config.guestRootRequested) "androidvirtualmaster.guest_root=1" else "")
        )
    }

    private fun drainStream(stream: java.io.InputStream, isError: Boolean) {
        BufferedReader(InputStreamReader(stream)).useLines { lines ->
            lines.forEach { line ->
                if (isError) {
                    synchronized(stderrTailBuffer) {
                        if (stderrTailBuffer.size >= 200) stderrTailBuffer.removeFirst()
                        stderrTailBuffer.addLast(line)
                    }
                }
                Log.d(TAG, (if (isError) "[stderr] " else "[stdout] ") + line)
            }
        }
    }
}
