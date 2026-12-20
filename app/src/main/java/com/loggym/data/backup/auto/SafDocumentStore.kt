package com.loggym.data.backup.auto

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import androidx.core.net.toUri
import com.loggym.domain.backup.auto.AutoBackupFailure
import com.loggym.domain.backup.auto.DestinationKind
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.security.MessageDigest
import javax.inject.Inject

/** Storage Access Framework: só usa endereços que a pessoa escolheu no seletor do sistema. */
class SafDocumentStore @Inject constructor(@ApplicationContext private val context: Context) : DocumentStore {
    private val resolver: ContentResolver get() = context.contentResolver

    override suspend fun requireAccess(kind: DestinationKind, uri: String) = io {
        val target = uri.toUri()
        val granted = resolver.persistedUriPermissions.any { it.uri == target && it.isReadPermission && it.isWritePermission }
        if (!granted) throw DestinationException(AutoBackupFailure.ACCESS_LOST)
        if (name(if (kind == DestinationKind.FOLDER) root(target) else target) == null)
            throw DestinationException(AutoBackupFailure.DESTINATION_MISSING)
    }

    override suspend fun children(folder: String): List<StoredDocument> = io {
        val tree = folder.toUri()
        val list = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        val cursor = resolver.query(list, arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME), null, null, null)
            ?: throw IOException("O destino não listou a pasta")
        cursor.use { c ->
            buildList {
                while (c.moveToNext()) add(StoredDocument(
                    DocumentsContract.buildDocumentUriUsingTree(tree, c.getString(0)).toString(), c.getString(1).orEmpty()))
            }
        }
    }

    override suspend fun create(folder: String, name: String): StoredDocument = io {
        val uri = DocumentsContract.createDocument(resolver, root(folder.toUri()), MIME_TYPE, name)
            ?: throw IOException("O destino não criou o arquivo")
        StoredDocument(uri.toString(), name(uri) ?: name)
    }

    override suspend fun write(document: String, source: File) = io {
        ParcelFileDescriptor.AutoCloseOutputStream(openForReplacement(document.toUri())).use { output ->
            source.inputStream().use { it.copyTo(output) }
            output.flush()
            // Só há o que sincronizar quando o destino é um arquivo local; nos demais, a releitura confirma.
            runCatching { output.fd.sync() }
        }
        Unit
    }

    /** O modo precisa truncar: sem isso, sobraria no fim um pedaço do arquivo anterior quando o novo for menor. */
    private fun openForReplacement(uri: Uri): ParcelFileDescriptor =
        (try { resolver.openFileDescriptor(uri, "wt") }
        catch (_: IllegalArgumentException) { resolver.openFileDescriptor(uri, "rwt") }
        catch (_: UnsupportedOperationException) { resolver.openFileDescriptor(uri, "rwt") })
            ?: throw IOException("O destino não abriu o arquivo")

    override suspend fun sha256(document: String): String? = io {
        val uri = document.toUri()
        val input = try { resolver.openInputStream(uri) } catch (error: FileNotFoundException) {
            if (name(uri) == null) return@io null else throw error
        } ?: throw IOException("O destino não abriu o arquivo para leitura")
        input.use {
            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(8192)
            while (true) { val n = it.read(buffer); if (n < 0) break; digest.update(buffer, 0, n) }
            digest.digest().joinToString("") { byte -> "%02x".format(byte) }
        }
    }

    override suspend fun rename(document: String, name: String): StoredDocument = io {
        val uri = document.toUri()
        // Provedores que mantêm o endereço devolvem nulo.
        val renamed = DocumentsContract.renameDocument(resolver, uri, name) ?: uri
        StoredDocument(renamed.toString(), name(renamed) ?: throw IOException("O destino perdeu o arquivo ao renomear"))
    }

    override suspend fun delete(document: String) = io {
        if (!DocumentsContract.deleteDocument(resolver, document.toUri())) throw IOException("O destino não apagou o arquivo")
    }

    private fun root(tree: Uri): Uri = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))

    /** Nulo quando o documento não existe. Alguns provedores respondem com exceção em vez de resultado vazio. */
    internal fun name(uri: Uri): String? = try {
        resolver.query(uri, arrayOf(Document.COLUMN_DISPLAY_NAME), null, null, null)
            ?.use { if (it.moveToFirst()) it.getString(0).orEmpty() else null }
    } catch (error: SecurityException) { throw error } catch (_: Exception) { null }

    private suspend fun <T> io(block: suspend () -> T): T = withContext(Dispatchers.IO) {
        try { block() } catch (error: CancellationException) { throw error }
        catch (error: SecurityException) { throw DestinationException(AutoBackupFailure.ACCESS_LOST, error) }
    }

    companion object { const val MIME_TYPE = "application/octet-stream" }
}
