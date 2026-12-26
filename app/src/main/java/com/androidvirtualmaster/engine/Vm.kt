package com.androidvirtualmaster.engine

import android.content.Context
import android.graphics.Bitmap
import android.net.LocalSocket
import android.net.LocalSocketAddress
import java.io.DataInputStream
import java.nio.ByteBuffer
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
    var frame by mutableStateOf<Bitmap?>(null); private set
    private var booted = false
    val stages = listOf("Motor", "Çekirdek", "init", "Sistem diski", "Veri diski", "Android açıldı")
    private val marks = listOf("Linux version", "init:", "target=/system,type=ext4)=0", "target=/data,type=ext4)=0", "BOOT=1")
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
        val targets = mapOf("ramdisk.img" to listOf("ramdisk.img"),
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
            c.assets.open("kernel-avm").use { i -> File(d, "kernel").outputStream().use { i.copyTo(it) } }
            Ramdisk.patch(File(d, "ramdisk.img"), File(d, "rd.img"))
            val sock = File(d, "s").apply { delete() }
            val cmd = mutableListOf("${c.applicationInfo.nativeLibraryDir}/libqemu_system_aarch64.so",
                "-M", "virt", "-cpu", "cortex-a57", "-smp", "2", "-accel", "tcg", "-m", "$ramMb",
                "-nodefaults", "-display", "none", "-serial", "stdio", "-monitor", "none",
                "-kernel", "$d/kernel", "-initrd", "$d/rd.img", "-append",
                "console=ttyAMA0 androidboot.hardware=ranchu androidboot.console=ttyAMA0 androidboot.selinux=permissive qemu=1 qemu.gles=0 video=vfb:enable vfb.vfb_enable=1 vfb.videomemorysize=8388608",
                "-device", "virtio-serial-device", "-chardev", "socket,id=scr,path=$sock,server=on,wait=off",
                "-device", "virtserialport,chardev=scr,name=scr")
            // virt makinesi virtio-mmio disklerini ters sirada numaralar: system = vda
            listOf("data.img", "cache.img", "system.img").forEachIndexed { i, f ->
                cmd += listOf("-drive", "if=none,format=raw,file=$d/$f,id=d$i", "-device", "virtio-blk-device,drive=d$i")
            }
            val pb = ProcessBuilder(cmd).redirectErrorStream(true)
            pb.environment()["LD_LIBRARY_PATH"] = EngineTest.prepareLibs(c).path
            val p = pb.start()
            process = p; running = true; log = ""; stage = 1
            booted = false; frame = null
            thread { readFrames(p, sock) }
            thread {
                // Konsol hazir olunca ekran dongusunu baslat, sonra acilisi sor
                var started = false
                while (p.isAlive && !booted) {
                    Thread.sleep(15000)
                    if (!started && "root@" in log) {
                        send("(P=$(ls /dev/vport*); while true; do read X < /sys/class/graphics/fb0/pan; S=0; case ${'$'}X in *,800) S=375;; esac; dd if=/dev/graphics/fb0 of=${'$'}P bs=4096 skip=${'$'}S count=375 2>/dev/null; sleep 1; done) &")
                        started = true
                    } else if (!started) send("") else send("echo BOOT=$(getprop sys.boot_completed)")
                }
                if (p.isAlive) { send("svc power stayon true"); send("input keyevent 82") }
            }
            thread {
                val b = ByteArray(4096); val all = StringBuilder()
                var reached = 1
                runCatching {
                    while (true) {
                        val n = p.inputStream.read(b); if (n < 0) break
                        all.append(String(b, 0, n).replace("\u0000", ""))
                        marks.forEachIndexed { i, m -> if (all.indexOf(m) >= 0) reached = maxOf(reached, i + 2) }
                        if (all.indexOf("BOOT=1") >= 0) booted = true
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

    private fun readFrames(p: Process, sock: File) {
        val s = LocalSocket()
        try {
            var tries = 0
            while (!sock.exists() && tries++ < 100) Thread.sleep(100)
            s.connect(LocalSocketAddress(sock.path, LocalSocketAddress.Namespace.FILESYSTEM))
            val input = DataInputStream(s.inputStream.buffered())
            val raw = ByteArray(480 * 800 * 4)
            while (p.isAlive) {
                input.readFully(raw)
                for (i in 3 until raw.size step 4) raw[i] = -1
                val bmp = Bitmap.createBitmap(480, 800, Bitmap.Config.ARGB_8888)
                bmp.copyPixelsFromBuffer(ByteBuffer.wrap(raw))
                ui.post { if (running) frame = bmp }
            }
        } catch (_: Exception) {
        } finally { runCatching { s.close() } }
    }

    fun send(cmd: String) {
        val p = process ?: return
        thread { runCatching { p.outputStream.write("$cmd\n".toByteArray()); p.outputStream.flush() } }
    }

    fun stop() { process?.destroy(); process = null; running = false; stage = 0; frame = null }
    fun delete(c: Context) { stop(); dir(c).deleteRecursively(); installed = false; log = "" }
}
