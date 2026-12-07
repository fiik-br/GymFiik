package com.gymfiik.app.data.update

import org.json.JSONObject

/** Uma release publicada do GymFiik, pronta para oferecer atualização. */
data class UpdateRelease(
    val versionName: String,
    val downloadUrl: String,
    val htmlUrl: String,
    val notes: String,
    val sizeBytes: Long? = null,
)

/**
 * Interpreta a resposta `GET /repos/{owner}/{repo}/releases/latest`.
 * Escolhe o asset `*-release.apk` (nunca o `releaseTest`) e ignora
 * rascunhos/pré-lançamentos. Qualquer formato inesperado vira `null`
 * — a checagem trata como falha, nunca como "atualizado".
 */
object ReleaseParser {

    fun parseLatest(json: String): UpdateRelease? {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return null
        if (root.optBoolean("draft", false) || root.optBoolean("prerelease", false)) return null

        val tag = root.optString("tag_name").trim().trimStart('v', 'V')
        if (tag.isBlank()) return null

        val assets = root.optJSONArray("assets") ?: return null
        var fallback: UpdateRelease? = null
        var chosen: UpdateRelease? = null
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name")
            val url = asset.optString("browser_download_url")
            if (url.isBlank() || !name.endsWith("-release.apk")) continue
            val candidate = UpdateRelease(
                versionName = tag,
                downloadUrl = url,
                htmlUrl = root.optString("html_url"),
                notes = root.optString("body"),
                sizeBytes = asset.optLong("size", 0L).takeIf { it > 0L },
            )
            if (name.startsWith("GymFiik-")) {
                chosen = candidate
                break
            }
            if (fallback == null) fallback = candidate
        }

        return chosen ?: fallback
    }

    /** `0.1.9 > 0.1.8`; compara sem prefixo `v` e ignora sufixo `-rc.1`/`+build`. */
    fun isNewerVersion(remote: String, current: String): Boolean =
        compareVersionNames(remote, current) > 0

    fun compareVersionNames(remote: String, current: String): Int {
        val a = versionParts(remote)
        val b = versionParts(current)
        val length = maxOf(a.size, b.size)
        for (i in 0 until length) {
            val diff = (a.getOrElse(i) { 0 } - b.getOrElse(i) { 0 })
            if (diff != 0) return diff
        }
        return 0
    }

    private fun versionParts(version: String): List<Int> {
        val clean = version.trim().trimStart('v', 'V')
            .substringBefore('-').substringBefore('+')
        if (clean.isBlank()) return emptyList()
        return clean.split('.').map { part -> part.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
    }

    /**
     * Notas da release legíveis na UI: remove marcadores Markdown leves
     * (`#`, `**`, `` ` ``), mantém os itens, limita o tamanho guardado.
     */
    fun cleanReleaseNotes(body: String, maxChars: Int = 12_000): String {
        val cleaned = body.lineSequence()
            .map { line ->
                line.trim()
                    .removePrefix(">").trim()
                    .trimStart('#').trim()
                    .removePrefix("- ").removePrefix("* ")
                    .replace("**", "").replace("`", "")
                    .trim()
            }
            .filter { it.isNotBlank() && !it.startsWith("```") }
            .take(40)
            .joinToString("\n")
            .take(maxChars)
        return cleaned.ifBlank { "Sem notas nesta versão." }
    }
}
