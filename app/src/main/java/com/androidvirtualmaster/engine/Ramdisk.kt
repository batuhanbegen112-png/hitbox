package com.androidvirtualmaster.engine

import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/** Yalnizca MISAFIR ramdisk'ini degistirir: seri konsol root olur, ekran portu yazilabilir. */
object Ramdisk {
    fun patch(src: File, dst: File) {
        val d = GZIPInputStream(src.inputStream()).use { it.readBytes() }
        val out = ByteArrayOutputStream()
        fun pad() { while (out.size() % 4 != 0) out.write(0) }
        var p = 0
        while (p + 110 <= d.size) {
            val f = (0 until 13).map { String(d, p + 6 + it * 8, 8).toLong(16) }.toMutableList()
            val nameLen = f[11].toInt()
            val name = String(d, p + 110, nameLen - 1)
            val start = (p + 110 + nameLen + 3) / 4 * 4
            var data = d.copyOfRange(start, start + f[6].toInt())
            p = (start + data.size + 3) / 4 * 4
            if (name == "init.rc") {
                var inConsole = false
                data = String(data).split("\n").filterNot { line ->
                    if (line.startsWith("service ") || line.startsWith("on ")) inConsole = line.startsWith("service console ")
                    val t = line.trim()
                    inConsole && (t.startsWith("user ") || t.startsWith("group ") || t.startsWith("seclabel "))
                }.joinToString("\n").toByteArray()
            }
            if (name == "ueventd.rc") data = data + "\n/dev/vport* 0666 root root\n".toByteArray()
            f[6] = data.size.toLong()
            out.write(("070701" + f.joinToString("") { "%08x".format(it) }).toByteArray())
            out.write(name.toByteArray()); out.write(0); pad()
            out.write(data); pad()
            if (name == "TRAILER!!!") break
        }
        GZIPOutputStream(dst.outputStream()).use { it.write(out.toByteArray()) }
    }
}
