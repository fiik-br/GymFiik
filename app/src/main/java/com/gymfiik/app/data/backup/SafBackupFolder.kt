package com.gymfiik.app.data.backup

import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Pasta escolhida pelo usuário no seletor do sistema (Google Drive, arquivos
 * locais, outro provedor SAF). O app escreve documentos por ContentResolver:
 * nenhuma permissão INTERNET é necessária, quem sincroniza é o provedor.
 */
class SafBackupFolder(
    private val treeUri: Uri,
    private val resolver: ContentResolver,
) : BackupFolder {

    override suspend fun write(fileName: String, bytes: ByteArray) = withContext(Dispatchers.IO) {
        val document = findDocument(fileName)
            ?: DocumentsContract.createDocument(resolver, treeUri, MIME_TYPE, fileName)
            ?: throw IOException("Não foi possível criar o arquivo na pasta escolhida")
        val output = resolver.openOutputStream(document, "wt")
            ?: throw IOException("Não foi possível abrir o arquivo na pasta escolhida")
        output.use { it.write(bytes) }
    }

    override suspend fun listNames(): List<String> = withContext(Dispatchers.IO) {
        val names = mutableListOf<String>()
        query(null, null) { cursor ->
            val index = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            if (index >= 0 && !cursor.isNull(index)) names += cursor.getString(index)
        }
        names
    }

    override suspend fun delete(fileName: String) = withContext(Dispatchers.IO) {
        val document = findDocument(fileName) ?: return@withContext
        if (!DocumentsContract.deleteDocument(resolver, document)) {
            throw IOException("Não foi possível apagar $fileName")
        }
    }

    private fun findDocument(fileName: String): Uri? {
        var found: Uri? = null
        query(
            selection = "${DocumentsContract.Document.COLUMN_DISPLAY_NAME}=?",
            args = arrayOf(fileName),
        ) { cursor ->
            // Confirma o nome aqui também: nem todo provedor honra `selection`.
            if (found != null) return@query
            val nameIndex = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val name = if (nameIndex >= 0 && !cursor.isNull(nameIndex)) {
                cursor.getString(nameIndex)
            } else {
                null
            }
            val idIndex = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            if (name == fileName && idIndex >= 0 && !cursor.isNull(idIndex)) {
                found = DocumentsContract.buildDocumentUriUsingTree(treeUri, cursor.getString(idIndex))
            }
        }
        return found
    }

    private fun query(
        selection: String?,
        args: Array<String>?,
        onRow: (android.database.Cursor) -> Unit,
    ) {
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(
            treeUri,
            DocumentsContract.getTreeDocumentId(treeUri),
        )
        resolver.query(
            children,
            arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            ),
            selection,
            args,
            null,
        )?.use { cursor ->
            while (cursor.moveToNext()) onRow(cursor)
        }
    }

    private companion object {
        const val MIME_TYPE = "application/octet-stream"
    }
}
