package com.gymfiik.app.data.update

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import com.gymfiik.app.BuildConfig
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Compara assinaturas de APKs por digest SHA-256 (sem depender do Android aqui). */
object ApkSignatureVerifier {
    fun digests(signatures: List<ByteArray>): List<String> =
        signatures.map { bytes ->
            MessageDigest.getInstance("SHA-256").digest(bytes)
                .joinToString("") { "%02x".format(it) }
        }.distinct().sorted()

    fun signaturesMatch(current: List<ByteArray>, downloaded: List<ByteArray>): Boolean =
        current.isNotEmpty() && digests(current) == digests(downloaded)
}

/**
 * Baixa o APK da release para o cache e confere pacote, versão e
 * assinatura antes de qualquer instalação. Arquivo parcial é apagado
 * em erro ou cancelamento.
 */
class ApkDownloader(private val context: Context) {

    suspend fun download(
        update: CachedUpdate,
        onProgress: (Float?) -> Unit = {},
    ): File = withContext(Dispatchers.IO) {
        val safeVersion = update.versionName.replace(Regex("[^0-9A-Za-z._-]"), "_")
        val directory = File(context.cacheDir, UPDATES_DIR).apply { mkdirs() }
        val file = File(directory, "GymFiik-$safeVersion.apk")
        file.delete()

        var connection: HttpURLConnection? = null
        try {
            connection = (URL(update.downloadUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "GymFiik/${BuildConfig.VERSION_NAME}")
                setRequestProperty("Accept-Encoding", "identity")
            }
            val code = connection.responseCode
            if (code !in 200..299) throw IOException("HTTP $code")

            val total = connection.contentLengthLong.takeIf { it > 0L } ?: update.sizeBytes
            var downloaded = 0L
            connection.inputStream.use { input ->
                file.outputStream().use { output ->
                    val buffer = ByteArray(32 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        downloaded += read
                        output.write(buffer, 0, read)
                        onProgress(total?.let { downloaded.toFloat() / it.toFloat() })
                    }
                }
            }
            if (downloaded == 0L) throw IOException("Arquivo vazio")
            update.sizeBytes?.let { expected ->
                if (file.length() != expected) {
                    throw IOException("Tamanho diferente do esperado")
                }
            }
            validateDownloadedApk(file, update.versionName, requireNewer = true)
            file
        } catch (e: CancellationException) {
            runCatching { file.delete() }
            throw e
        } catch (e: Throwable) {
            runCatching { file.delete() }
            throw e
        } finally {
            connection?.disconnect()
        }
    }

    /**
     * Confere pacote, versão (opcionalmente mais nova) e assinatura
     * contra o app instalado. Lança [IOException] com a causa honesta.
     */
    fun validateDownloadedApk(
        file: File,
        expectedVersionName: String? = null,
        requireNewer: Boolean = true,
    ) {
        if (!file.isFile || file.length() == 0L) throw IOException("APK baixado está vazio")
        val archive = archiveInfo(file)
            ?: throw IOException("Arquivo baixado não é um APK válido")
        if (archive.packageName != context.packageName) {
            throw IOException("APK baixado é de outro aplicativo")
        }
        if (requireNewer && versionCodeOf(archive) <= BuildConfig.VERSION_CODE.toLong()) {
            throw IOException("Versão baixada não é mais nova que a instalada")
        }
        val expected = expectedVersionName?.trim()?.trimStart('v', 'V')
        if (!expected.isNullOrBlank() && archive.versionName != expected) {
            throw IOException("Versão baixada ($expected) não confere com a release")
        }
        val current = currentInfo()
            ?: throw IOException("Não foi possível conferir o app instalado")
        if (!ApkSignatureVerifier.signaturesMatch(signaturesOf(current), signaturesOf(archive))) {
            throw IOException("Assinatura do APK baixado não confere com a instalada")
        }
    }

    private fun archiveInfo(file: File): PackageInfo? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageArchiveInfo(
                file.absolutePath,
                PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong()),
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageArchiveInfo(
                file.absolutePath,
                signatureFlag(),
            )
        }

    private fun currentInfo(): PackageInfo? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong()),
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(
                context.packageName,
                signatureFlag(),
            )
        }

    /** Abaixo da API 28 o campo de assinaturas pede `GET_SIGNATURES`. */
    @Suppress("DEPRECATION")
    private fun signatureFlag(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            // As duas: signingInfo (28+) e o array legado (fallback em
            // aparelhos onde o archive só preenche um dos dois, ex.: API 29).
            PackageManager.GET_SIGNING_CERTIFICATES or PackageManager.GET_SIGNATURES
        } else {
            PackageManager.GET_SIGNATURES
        }

    private fun signaturesOf(info: PackageInfo): List<ByteArray> {
        val modern = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.signingInfo?.apkContentsSigners?.map { it.toByteArray() }.orEmpty()
        } else {
            emptyList()
        }
        if (modern.isNotEmpty()) return modern
        @Suppress("DEPRECATION")
        return info.signatures?.map { it.toByteArray() } ?: emptyList()
    }

    private fun versionCodeOf(info: PackageInfo): Long =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            info.versionCode.toLong()
        }

    companion object {
        const val UPDATES_DIR = "updates"
    }
}
