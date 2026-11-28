package com.prashant.prepvault.backup

import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract

/** [BackupFolder] over a Storage Access Framework tree the user picked. */
class SafBackupFolder(private val resolver: ContentResolver, private val tree: Uri) : BackupFolder {
    private val rootId = DocumentsContract.getTreeDocumentId(tree)

    private fun uriFor(documentId: String): Uri = DocumentsContract.buildDocumentUriUsingTree(tree, documentId)

    override fun create(name: String): String {
        val created = DocumentsContract.createDocument(resolver, uriFor(rootId), "application/json", name)
            ?: error("Couldn't create a file in the folder")
        return DocumentsContract.getDocumentId(created)
    }

    override fun write(id: String, text: String) {
        val out = resolver.openOutputStream(uriFor(id), "wt") ?: error("Couldn't open the file for writing")
        out.bufferedWriter().use { it.write(text) }
    }

    override fun list(): List<FolderEntry> {
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, rootId)
        val columns = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
        )
        val cursor = resolver.query(children, columns, null, null, null) ?: error("Couldn't read the folder")
        return cursor.use { c ->
            buildList {
                while (c.moveToNext()) {
                    val isDirectory = c.getString(2) == DocumentsContract.Document.MIME_TYPE_DIR
                    add(FolderEntry(c.getString(0), c.getString(1).orEmpty(), isDirectory))
                }
            }
        }
    }

    override fun delete(id: String) {
        DocumentsContract.deleteDocument(resolver, uriFor(id))
    }
}
