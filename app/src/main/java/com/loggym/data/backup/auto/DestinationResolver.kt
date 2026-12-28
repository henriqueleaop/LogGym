package com.loggym.data.backup.auto

import android.content.Context
import android.content.Intent
import android.provider.DocumentsContract
import android.net.Uri
import androidx.core.net.toUri
import com.loggym.data.backup.BackupFormat
import com.loggym.domain.backup.BackupFileFormat
import com.loggym.domain.backup.auto.AutoBackupDestination
import com.loggym.domain.backup.auto.DestinationKind
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.UUID
import javax.inject.Inject

sealed interface ResolvedDestination {
    data class Usable(val destination: AutoBackupDestination) : ResolvedDestination
    /** Não permite gravar, ler de volta e regravar. */
    data object Refused : ResolvedDestination
    data object WrongExtension : ResolvedDestination
    /** Ao reconectar: outro arquivo, ou um que não é backup do LogGym. */
    data object DifferentFile : ResolvedDestination
}

/** Transforma o que veio do seletor do sistema em um destino comprovadamente utilizável, ou nada. */
interface DestinationResolver {
    suspend fun resolve(kind: DestinationKind, uri: String, format: BackupFileFormat): ResolvedDestination
    /** O arquivo único de sempre, escolhido de novo: confere pelo nome e pelo conteúdo, sem gravar nada nele. */
    suspend fun reconnect(previous: AutoBackupDestination, uri: String): ResolvedDestination
    /** Devolve ao sistema a permissão de um destino que não será mais usado. */
    fun release(uri: String)
}

class SafDestinationResolver @Inject constructor(
    @ApplicationContext private val context: Context,
    private val documents: SafDocumentStore,
) : DestinationResolver {
    override suspend fun resolve(kind: DestinationKind, uri: String, format: BackupFileFormat): ResolvedDestination = withContext(Dispatchers.IO) {
        val target = uri.toUri()
        val alreadyHeld = context.contentResolver.persistedUriPermissions.any { it.uri == target }
        try {
            context.contentResolver.takePersistableUriPermission(target, FLAGS)
            documents.requireAccess(kind, uri)
            // Antes do teste, que esvazia o arquivo: um nome recusado pode ser de um documento que já existia.
            if (kind == DestinationKind.FILE && documents.name(target).let { !it.isNullOrBlank() && !format.matches(it) }) {
                if (!alreadyHeld) release(uri)
                return@withContext ResolvedDestination.WrongExtension
            }
            if (kind == DestinationKind.FOLDER) probeFolder(uri, format) else if (!alreadyHeld) probeFile(uri)
            val shown = if (kind == DestinationKind.FOLDER)
                DocumentsContract.buildDocumentUriUsingTree(target, DocumentsContract.getTreeDocumentId(target)) else target
            ResolvedDestination.Usable(AutoBackupDestination(kind, uri, documents.name(shown)?.takeIf { it.isNotBlank() } ?: UNNAMED,
                provider(target.authority), target.authority !in LOCAL))
        } catch (error: Exception) {
            if (!alreadyHeld) release(uri)
            if (error is CancellationException) throw error
            ResolvedDestination.Refused
        }
    }

    override suspend fun reconnect(previous: AutoBackupDestination, uri: String): ResolvedDestination = withContext(Dispatchers.IO) {
        val target = uri.toUri()
        val alreadyHeld = documents.hasPermission(uri)
        try {
            context.contentResolver.takePersistableUriPermission(target, FLAGS)
            documents.requireAccess(DestinationKind.FILE, uri)
            val name = documents.name(target).orEmpty()
            if (previous.name != UNNAMED && name.isNotBlank() && name != previous.name || !isBackup(target)) {
                if (!alreadyHeld) release(uri)
                return@withContext ResolvedDestination.DifferentFile
            }
            ResolvedDestination.Usable(previous.copy(uri = uri, name = name.ifBlank { previous.name }, provider = provider(target.authority), remote = target.authority !in LOCAL))
        } catch (error: Exception) {
            if (!alreadyHeld) release(uri)
            if (error is CancellationException) throw error
            ResolvedDestination.Refused
        }
    }

    /** Vazio (nenhum backup gravado ainda) ou com o cabeçalho do LogGym; o resto pode ter ficado pela metade numa gravação interrompida. */
    private fun isBackup(document: Uri): Boolean = (context.contentResolver.openInputStream(document) ?: throw IOException("O destino não abriu o arquivo")).use { input ->
        val content = java.io.BufferedInputStream(input).apply { mark(1) }
        if (content.read() == -1) return true
        content.reset()
        var found = false
        try { BackupFormat.read(content, header = { found = true }, row = {}) } catch (error: IOException) { throw error } catch (_: Exception) { }
        found
    }

    override fun release(uri: String) {
        runCatching { context.contentResolver.releasePersistableUriPermission(uri.toUri(), FLAGS) }
    }

    /** Cria, lê, regrava menor, renomeia e apaga um arquivo próprio: tudo o que a gravação segura em pasta precisa. */
    private suspend fun probeFolder(folder: String, format: BackupFileFormat) {
        val name = "LogGym-teste-${UUID.randomUUID()}"
        var document = documents.create(folder, temporaryName(name, format), format.mimeType).uri
        try {
            rewrite(document)
            val renamed = documents.rename(document, name + format.extension)
            document = renamed.uri
            if (renamed.name != name + format.extension) throw IOException("A pasta não renomeia arquivos")
        } finally { withContext(NonCancellable) { documents.delete(document) } }
    }

    /** O arquivo acabou de ser criado pelo seletor; termina vazio, até o primeiro backup. */
    private suspend fun probeFile(document: String) {
        try { rewrite(document) } finally {
            withContext(NonCancellable) { withSample(0) { runCatching { documents.write(document, it) } } }
        }
    }

    /** O segundo conteúdo é menor: revela o destino que não trunca o arquivo ao regravar. */
    private suspend fun rewrite(document: String) {
        for (size in listOf(4096, 100)) withSample(size) { sample ->
            documents.write(document, sample)
            val expected = BackupFormat.sha(sample.readBytes())
            var matched = false
            for (attempt in 1..4) {
                matched = documents.sha256(document) == expected
                if (matched) break
                if (attempt < 4) delay(750)
            }
            if (!matched) throw IOException("O destino não devolveu o conteúdo gravado")
        }
    }

    private suspend fun withSample(size: Int, block: suspend (File) -> Unit) {
        val file = File.createTempFile("destination", ".probe", context.cacheDir)
        try { file.writeBytes(ByteArray(size) { (it % 90 + 33).toByte() }); block(file) } finally { file.delete() }
    }

    /** Vazio para o armazenamento do aparelho. */
    private fun provider(authority: String?): String = when (authority) {
        "com.google.android.apps.docs.storage", "com.google.android.apps.docs.storage.legacy" -> "Google Drive"
        null, in LOCAL -> ""
        else -> context.packageManager.resolveContentProvider(authority, 0)?.loadLabel(context.packageManager)?.toString().orEmpty()
    }

    private companion object {
        const val FLAGS = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        /** Nome exibido quando o destino não informa um. */
        const val UNNAMED = "LogGym"
        val LOCAL = setOf("com.android.externalstorage.documents", "com.android.providers.downloads.documents",
            "com.android.providers.media.documents")
    }
}
