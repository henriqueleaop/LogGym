package com.loggym.data.backup.auto

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import androidx.core.net.toUri
import com.loggym.data.backup.openForReplacement
import com.loggym.data.backup.sha256
import com.loggym.domain.backup.auto.AutoBackupFailure
import com.loggym.domain.backup.auto.DestinationKind
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import javax.inject.Inject

/** Storage Access Framework: só usa endereços que a pessoa escolheu no seletor do sistema. */
class SafDocumentStore @Inject constructor(@ApplicationContext private val context: Context) : DocumentStore {
    private val resolver: ContentResolver get() = context.contentResolver

    override fun hasPermission(uri: String): Boolean {
        val target = uri.toUri()
        val granted = if (DocumentsContract.isTreeUri(target))
            DocumentsContract.buildTreeDocumentUri(target.authority, DocumentsContract.getTreeDocumentId(target)) else target
        return resolver.persistedUriPermissions.any { it.uri == granted && it.isReadPermission && it.isWritePermission }
    }

    override suspend fun requireAccess(kind: DestinationKind, uri: String) = io(uri) {
        val target = uri.toUri()
        if (!hasPermission(uri)) throw DestinationException(AutoBackupFailure.ACCESS_LOST)
        if (name(if (kind == DestinationKind.FOLDER) root(target) else target) == null)
            throw DestinationException(AutoBackupFailure.DESTINATION_MISSING)
    }

    override suspend fun children(folder: String): List<StoredDocument> = io(folder) {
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

    override suspend fun create(folder: String, name: String, mimeType: String): StoredDocument = io(folder) {
        val uri = DocumentsContract.createDocument(resolver, root(folder.toUri()), mimeType, name)
            ?: throw IOException("O destino não criou o arquivo")
        StoredDocument(uri.toString(), name(uri) ?: name)
    }

    override suspend fun write(document: String, source: File) = io(document) {
        ParcelFileDescriptor.AutoCloseOutputStream(resolver.openForReplacement(document.toUri())).use { output ->
            source.inputStream().use { it.copyTo(output) }
            output.flush()
            // Só há o que sincronizar quando o destino é um arquivo local; nos demais, a releitura confirma.
            runCatching { output.fd.sync() }
        }
        Unit
    }

    override suspend fun sha256(document: String): String? = io(document) {
        val uri = document.toUri()
        val input = try { resolver.openInputStream(uri) } catch (error: FileNotFoundException) {
            if (name(uri) == null) return@io null else throw error
        } ?: throw IOException("O destino não abriu o arquivo para leitura")
        input.use { it.sha256() }
    }

    override suspend fun rename(document: String, name: String): StoredDocument = io(document) {
        val uri = document.toUri()
        // Provedores que mantêm o endereço devolvem nulo.
        val renamed = DocumentsContract.renameDocument(resolver, uri, name) ?: uri
        StoredDocument(renamed.toString(), name(renamed) ?: throw IOException("O destino perdeu o arquivo ao renomear"))
    }

    override suspend fun delete(document: String) = io(document) {
        if (!DocumentsContract.deleteDocument(resolver, document.toUri())) throw IOException("O destino não apagou o arquivo")
    }

    private fun root(tree: Uri): Uri = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))

    /** Nulo quando o destino responde que o documento não existe. Qualquer outro erro é o destino que não respondeu. */
    internal fun name(uri: Uri): String? = try {
        // O Android também devolve nulo quando o app do destino é encerrado no meio da consulta.
        resolver.query(uri, arrayOf(Document.COLUMN_DISPLAY_NAME), null, null, null)
            ?.use { if (it.moveToFirst()) it.getString(0).orEmpty() else null }
    } catch (_: FileNotFoundException) { null }
    catch (error: SecurityException) { throw error }
    catch (error: Exception) { throw DestinationException(AutoBackupFailure.UNAVAILABLE, error) }

    /**
     * Um serviço pode recusar o acesso por um tempo, por exemplo sem a conta disponível. Só é acesso perdido, que espera
     * a pessoa, quando o sistema não guarda mais a permissão; senão, o destino está indisponível e é tentado de novo.
     */
    private suspend fun <T> io(uri: String, block: suspend () -> T): T = withContext(Dispatchers.IO) {
        try { block() } catch (error: CancellationException) { throw error }
        catch (error: SecurityException) {
            throw DestinationException(if (hasPermission(uri)) AutoBackupFailure.UNAVAILABLE else AutoBackupFailure.ACCESS_LOST, error)
        }
    }
}
