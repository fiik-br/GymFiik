package com.gymfiik.app.data.backup

import java.time.LocalDate

/**
 * Regras puras de nome e retenção dos backups automáticos gravados na pasta
 * escolhida pelo usuário (Google Drive ou qualquer provedor SAF).
 *
 * O nome carrega a data, o que torna a ordenação determinística sem depender
 * da ordem em que o provedor devolve os documentos. Nunca apagamos nada que
 * não siga exatamente o nosso padrão — arquivos do usuário na mesma pasta
 * ficam intactos.
 */
object AutoBackupFiles {
    const val PREFIX = "gymfiik-backup-"
    const val EXTENSION = ".gfk"
    const val MAX_FILES = 7

    fun fileName(date: LocalDate): String = "$PREFIX$date$EXTENSION"

    fun isBackupFile(name: String): Boolean =
        name.startsWith(PREFIX) && name.endsWith(EXTENSION)

    /** Data codificada no nome, ou null se o nome não for um backup nosso. */
    fun dateOf(name: String): LocalDate? {
        if (!isBackupFile(name)) return null
        return runCatching {
            LocalDate.parse(name.removePrefix(PREFIX).removeSuffix(EXTENSION))
        }.getOrNull()
    }

    /** Nomes mais antigos que devem ser apagados, mantendo os [keep] novos. */
    fun obsoleteNames(names: List<String>, keep: Int = MAX_FILES): List<String> {
        val dated = names.filter(::isBackupFile).mapNotNull { name -> dateOf(name)?.let { name to it } }
        return dated.sortedByDescending { it.second }.drop(keep).map { it.first }.sorted()
    }

    /**
     * Rótulo legível para um document id do SAF (`primary:Meu Drive/GymFiik`).
     * Recebe o id em vez da URI para que a regra seja testável sem Android.
     */
    fun folderLabel(documentId: String): String {
        val path = documentId.substringAfter(':', documentId)
        val leaf = path.substringAfterLast('/')
        return leaf.ifBlank { "Pasta" }
    }
}
