package com.androidvirtualmaster.engine

import android.content.Context
import android.system.Os
import java.io.File
import java.util.concurrent.TimeUnit

object EngineTest {
    /** Termux kutuphanelerini beklenen adlariyla baglar ve LD_LIBRARY_PATH dizinini dondurur. */
    fun prepareLibs(context: Context): File {
        val dir = File(context.filesDir, "qemu-libs").apply { deleteRecursively(); mkdirs() }
        context.assets.open("libmap.txt").bufferedReader().forEachLine { line ->
            val (name, packed) = line.split("=")
            Os.symlink("${context.applicationInfo.nativeLibraryDir}/$packed", "${dir.path}/$name")
        }
        return dir
    }

    /** Gercek bir sanal makine acar (isletim sistemi olmadan), durumunu sorar ve kapatir. */
    fun run(context: Context): String = try {
        val libs = prepareLibs(context)
        val qemu = "${context.applicationInfo.nativeLibraryDir}/libqemu_system_aarch64.so"
        val log = File(context.filesDir, "engine-test.log")
        val pb = ProcessBuilder(
            qemu, "-M", "virt", "-cpu", "cortex-a57", "-accel", "tcg", "-m", "256",
            "-nodefaults", "-display", "none", "-monitor", "stdio"
        ).redirectErrorStream(true).redirectOutput(log)
        pb.environment()["LD_LIBRARY_PATH"] = libs.path
        val p = pb.start()
        p.outputStream.use { it.write("info version\ninfo status\nquit\n".toByteArray()) }
        val done = p.waitFor(30, TimeUnit.SECONDS)
        if (!done) p.destroyForcibly()
        val text = log.readText().replace(Regex("\u001B\\[[0-9;]*[A-Za-z]"), "")
        val ok = done && p.exitValue() == 0 && text.contains("VM status: running")
        (if (ok) "BAŞARILI: motor bu telefonda çalışıyor.\n\n" else "BAŞARISIZ\n\n") + text.takeLast(1200)
    } catch (e: Exception) {
        "BAŞARISIZ: $e"
    }
}
