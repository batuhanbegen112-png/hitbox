package com.androidvirtualmaster.engine

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.*
import java.io.File
import java.io.RandomAccessFile
import java.net.URL
import java.security.MessageDigest
import java.util.zip.ZipInputStream
import kotlin.concurrent.thread

/** Tek Android 5 sanal cihazi: indirme, baslatma, seri konsol. */
object Vm {
    var installed by mutableStateOf(false); private set
    var busy by mutableStateOf<String?>(null); private set
    var running by mutableStateOf(false); private set
    var log by mutableStateOf(""); private set
    var stage by mutableStateOf(0); private set
    val stages = listOf("Motor", "Çekirdek", "init", "Sistem diski", "Veri diski")
    private val marks = listOf("Linux version", "init:", "target=/system,type=ext4)=0", "target=/data,type=ext4)=0")
    private var process: Process? = null
    private val ui = Handler(Looper.getMainLooper())

    private fun dir(c: Context) = File(c.filesDir, "android5").apply { mkdirs() }
    fun refresh(c: Context) { installed = File(dir(c), "ok").exists() }

    fun install(c: Context) {
        if (busy != null) return
        busy = "Bağlanıyor…"
        thread {
            val zip = File(c.cacheDir, "a5.zip")
            try {
                val (url, sha1) = c.assets.open("image.txt").bufferedReader().readText().trim().split(" ")
                val md = MessageDigest.getInstance("SHA-1")
                val con = URL(url).openConnection()
                val total = con.contentLengthLong
                con.getInputStream().use { i -> zip.outputStream().use { o ->
                    val b = ByteArray(1 shl 16); var done = 0L; var last = -1L
                    while (true) {
                        val n = i.read(b); if (n < 0) break
                        o.write(b, 0, n); md.update(b, 0, n); done += n
                        val pct = done * 100 / total.coerceAtLeast(1)
                        if (pct != last) { last = pct; ui.post { busy = "İndiriliyor %$pct" } }
                    }
                } }
                check(md.digest().joinToString("") { "%02x".format(it) } == sha1) { "Dosya doğrulaması tutmadı" }
                ui.post { busy = "Diskler hazırlanıyor (birkaç dakika)…" }
                unpack(zip, dir(c))
                File(dir(c), "ok").writeText("1")
                ui.post { installed = true; busy = null }
            } catch (e: Exception) {
                ui.post { busy = null; log = "Kurulum hatası: ${e.message}" }
            } finally { zip.delete() }
        }
    }

    private fun unpack(zip: File, out: File) {
        val targets = mapOf("kernel-ranchu" to listOf("kernel"), "ramdisk.img" to listOf("ramdisk.img"),
            "system.img" to listOf("system.img"), "userdata.img" to listOf("data.img", "cache.img"))
        ZipInputStream(zip.inputStream().buffered()).use { z ->
            while (true) {
                val e = z.nextEntry ?: break
                val names = targets[e.name.substringAfterLast('/')] ?: continue
                val files = names.map { RandomAccessFile(File(out, it), "rw").apply { setLength(0) } }
                val b = ByteArray(1 shl 16); var size = 0L
                while (true) {
                    val n = z.read(b); if (n < 0) break
                    // Bos bloklari yazmiyoruz: disk dosyasi seyrek kalir, yer kaplamaz
                    if ((0 until n).any { b[it] != 0.toByte() }) files.forEach { it.seek(size); it.write(b, 0, n) }
                    size += n
                }
                val min = if (names[0] == "data.img") 2L shl 30 else 0L
                files.forEach { it.setLength(maxOf(size, min)); it.close() }
            }
        }
    }

    fun start(c: Context, ramMb: Int) {
        if (running || !installed) return
        try {
            val d = dir(c)
            val cmd = mutableListOf("${c.applicationInfo.nativeLibraryDir}/libqemu_system_aarch64.so",
                "-M", "virt", "-cpu", "cortex-a57", "-smp", "2", "-accel", "tcg", "-m", "$ramMb",
                "-nodefaults", "-display", "none", "-serial", "stdio", "-monitor", "none",
                "-kernel", "$d/kernel", "-initrd", "$d/ramdisk.img", "-append",
                "console=ttyAMA0 androidboot.hardware=ranchu androidboot.console=ttyAMA0 androidboot.selinux=permissive")
            // virt makinesi virtio-mmio disklerini ters sirada numaralar: system = vda
            listOf("data.img", "cache.img", "system.img").forEachIndexed { i, f ->
                cmd += listOf("-drive", "if=none,format=raw,file=$d/$f,id=d$i", "-device", "virtio-blk-device,drive=d$i")
            }
            val pb = ProcessBuilder(cmd).redirectErrorStream(true)
            pb.environment()["LD_LIBRARY_PATH"] = EngineTest.prepareLibs(c).path
            val p = pb.start()
            process = p; running = true; log = ""; stage = 1
            thread {
                val b = ByteArray(4096); val all = StringBuilder()
                var reached = 1
                runCatching {
                    while (true) {
                        val n = p.inputStream.read(b); if (n < 0) break
                        all.append(String(b, 0, n).replace("\u0000", ""))
                        marks.forEachIndexed { i, m -> if (all.indexOf(m) >= 0) reached = maxOf(reached, i + 2) }
                        if (all.length > 20000) all.delete(0, all.length - 12000)
                        val tail = all.lines().filter { "untracked pid" !in it }.takeLast(60).joinToString("\n")
                        val s = reached
                        ui.post { log = tail; stage = s }
                    }
                }
                ui.post { running = false }
            }
        } catch (e: Exception) { log = "Başlatma hatası: $e"; running = false }
    }

    fun send(cmd: String) {
        val p = process ?: return
        thread { runCatching { p.outputStream.write("$cmd\n".toByteArray()); p.outputStream.flush() } }
    }

    fun stop() { process?.destroy(); process = null; running = false; stage = 0 }
    fun delete(c: Context) { stop(); dir(c).deleteRecursively(); installed = false; log = "" }
}
