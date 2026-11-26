package com.gymfiik.app.data.backup

import java.io.ByteArrayOutputStream
import java.io.InputStream

/** Arquivo maior que o teto: não pode ser um backup legítimo do GymFiik. */
class BackupTooLargeException :
    Exception("O arquivo excede o limite de $MAX_BACKUP_DOCUMENT_BYTES bytes")

/**
 * Teto do documento cifrado aceito na importação (32 MiB). O backup
 * real de um catálogo grande com fotos fica bem abaixo disso; o teto
 * evita que um arquivo compartilhado por outro app force o aparelho a
 * alocar memória sem limite.
 */
const val MAX_BACKUP_DOCUMENT_BYTES: Int = 32 * 1024 * 1024

/**
 * Lê o stream inteiro, mas aborta assim que passar de [maxBytes] — a
 * aplicação nunca chega a bufferizar um arquivo maior que o teto.
 */
/** Export must never offer a document that the importer would reject. */
fun validateBackupDocumentSize(size: Int, maxBytes: Int = MAX_BACKUP_DOCUMENT_BYTES) {
    require(size >= 0) { "O tamanho do documento não pode ser negativo" }
    require(maxBytes > 0) { "maxBytes deve ser positivo" }
    if (size > maxBytes) throw BackupTooLargeException()
}

fun InputStream.readAtMost(maxBytes: Int = MAX_BACKUP_DOCUMENT_BYTES): ByteArray {
    require(maxBytes > 0) { "maxBytes deve ser positivo" }
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    var total = 0
    while (true) {
        val read = read(buffer)
        if (read == -1) break
        total += read
        if (total > maxBytes) throw BackupTooLargeException()
        output.write(buffer, 0, read)
    }
    return output.toByteArray()
}
