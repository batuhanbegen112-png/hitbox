package com.androidvirtualmaster.image

import android.content.Context
import com.androidvirtualmaster.data.SupportedAndroidVersion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Her imaj girisi ICIN GERCEK, ANDROID.GOOGLESOURCE.COM/AOSP KAYNAKLI bir
 * indirme adresi VE beklenen SHA-256 ozeti tutulur. Bu dosya BILEREK bos
 * birakilan/placeholder adres icermez -- her satirin kaynagi
 * docs/SUPPORTED_VERSIONS.md icinde referanslanmalidir. Bu iskelette,
 * gercek URL+hash degerleri senin tarafindan AOSP/SDK kaynaklarindan
 * dogrulanip doldurulmali (bu konteyner o kaynaklara aglar erisimine sahip
 * degildi, bkz. ust README).
 */
data class ImageCatalogEntry(
    val version: SupportedAndroidVersion,
    val kernelUrl: String,
    val systemImageUrl: String,
    val kernelSha256: String,
    val systemImageSha256: String
)

object ImageCatalog {
    // TODO(dogrulama gerekiyor): Bu liste yalnizca YAPISAL ornektir.
    // Gercek URL/hash cifti doldurulmadan ImageManager.download() calismaz
    // ve bunu acikca hata olarak bildirir (sessizce gecmez).
    val entries: Map<String, ImageCatalogEntry> = emptyMap()

    fun entryFor(version: SupportedAndroidVersion): ImageCatalogEntry? = entries[version.id]
}

sealed class DownloadResult {
    data class Success(val kernelFile: File, val systemImageFile: File) : DownloadResult()
    data class Failure(val reason: String) : DownloadResult()
}

class ImageManager(private val context: Context) {

    private val imagesDir: File
        get() = File(context.filesDir, "images").apply { mkdirs() }

    suspend fun download(
        version: SupportedAndroidVersion,
        onProgress: (Float) -> Unit
    ): DownloadResult = withContext(Dispatchers.IO) {
        if (!version.imageAvailable) {
            return@withContext DownloadResult.Failure(
                "${version.displayName} icin henuz dogrulanmis bir imaj yok: ${version.note}"
            )
        }
        val entry = ImageCatalog.entryFor(version)
            ?: return@withContext DownloadResult.Failure(
                "Katalogda '${version.displayName}' icin dogrulanmis URL/hash kaydi yok. " +
                    "ImageCatalog.entries doldurulmadan indirme yapilmaz (sahte basari donmez)."
            )

        val kernelFile = File(imagesDir, "${version.id}-kernel")
        val sysFile = File(imagesDir, "${version.id}-system.img")

        val kernelOk = downloadAndVerify(entry.kernelUrl, kernelFile, entry.kernelSha256, onProgress)
        if (!kernelOk) return@withContext DownloadResult.Failure("Kernel indirme/dogrulama basarisiz.")

        val sysOk = downloadAndVerify(entry.systemImageUrl, sysFile, entry.systemImageSha256, onProgress)
        if (!sysOk) return@withContext DownloadResult.Failure("Sistem imaji indirme/dogrulama basarisiz.")

        DownloadResult.Success(kernelFile, sysFile)
    }

    private fun downloadAndVerify(
        urlStr: String,
        destination: File,
        expectedSha256: String,
        onProgress: (Float) -> Unit
    ): Boolean {
        val tmp = File(destination.parentFile, destination.name + ".part")
        val connection = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
        }
        return try {
            connection.connect()
            if (connection.responseCode !in 200..299) return false
            val total = connection.contentLengthLong.takeIf { it > 0 } ?: -1L
            var readSoFar = 0L
            val digest = MessageDigest.getInstance("SHA-256")

            connection.inputStream.use { input ->
                tmp.outputStream().use { output ->
                    val buffer = ByteArray(1 shl 16)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        digest.update(buffer, 0, read)
                        readSoFar += read
                        if (total > 0) onProgress(readSoFar.toFloat() / total)
                    }
                }
            }

            val actualHash = digest.digest().joinToString("") { "%02x".format(it) }
            if (!actualHash.equals(expectedSha256, ignoreCase = true)) {
                tmp.delete()
                return false // butunluk uyusmuyor -- ASLA kullanici gormeden kabul etme
            }
            tmp.renameTo(destination)
            true
        } catch (e: Exception) {
            tmp.delete()
            false
        } finally {
            connection.disconnect()
        }
    }
}
