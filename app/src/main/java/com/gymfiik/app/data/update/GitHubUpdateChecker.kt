package com.gymfiik.app.data.update

import com.gymfiik.app.BuildConfig
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Resultado de consultar a release mais nova. */
sealed interface UpdateCheckResult {
    data class Available(val release: UpdateRelease) : UpdateCheckResult
    data object UpToDate : UpdateCheckResult
    data class Failed(val detail: String) : UpdateCheckResult
}

interface UpdateChecker {
    suspend fun checkLatest(currentVersion: String): UpdateCheckResult
}

/**
 * Consulta a última release do repositório no GitHub. Sem token: o
 * endpoint público basta e o throttle de 24h mantém o uso bem abaixo
 * do limite anônimo. Falha vira [UpdateCheckResult.Failed] — nunca
 * "atualizado" por engano.
 */
class GitHubUpdateChecker(
    private val fetchJson: suspend (String) -> String = { url -> fetchGithubJson(url) },
) : UpdateChecker {

    override suspend fun checkLatest(currentVersion: String): UpdateCheckResult {
        val release = try {
            ReleaseParser.parseLatest(fetchJson(LATEST_RELEASE_URL))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return UpdateCheckResult.Failed(detail(e))
        } ?: return UpdateCheckResult.Failed("Resposta inválida do GitHub")

        return if (ReleaseParser.isNewerVersion(release.versionName, currentVersion)) {
            UpdateCheckResult.Available(release)
        } else {
            UpdateCheckResult.UpToDate
        }
    }

    companion object {
        const val LATEST_RELEASE_URL =
            "https://api.github.com/repos/fiik-br/GymFiik/releases/latest"
    }
}

private fun detail(e: Throwable): String =
    listOfNotNull(e.javaClass.simpleName, e.message?.take(160)).joinToString(": ")

private suspend fun fetchGithubJson(url: String): String = withContext(Dispatchers.IO) {
    var connection: HttpURLConnection? = null
    try {
        connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 15_000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "GymFiik/${BuildConfig.VERSION_NAME}")
            setRequestProperty("Accept-Encoding", "identity")
        }
        val code = connection.responseCode
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            ?: connection.inputStream
        val text = stream.use { input ->
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(8 * 1024)
            var total = 0
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                total += read
                if (total > MAX_JSON_BYTES) throw IOException("Resposta grande demais")
                out.write(buffer, 0, read)
            }
            out.toString(Charsets.UTF_8.name())
        }
        if (code !in 200..299) throw IOException("HTTP $code")
        text
    } finally {
        connection?.disconnect()
    }
}

private const val MAX_JSON_BYTES = 512 * 1024
