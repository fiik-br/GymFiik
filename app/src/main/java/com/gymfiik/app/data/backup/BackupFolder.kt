package com.gymfiik.app.data.backup

/**
 * Pasta de destino dos backups automáticos, abstraída do SAF para que a
 * retenção e a escrita possam ser testadas sem um provedor de documentos.
 */
interface BackupFolder {
    suspend fun write(fileName: String, bytes: ByteArray)
    suspend fun listNames(): List<String>
    suspend fun delete(fileName: String)
}
