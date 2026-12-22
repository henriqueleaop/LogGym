package com.loggym.data.backup.auto

import android.content.Context
import android.content.Intent
import android.provider.DocumentsContract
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
}

/** Transforma o que veio do seletor do sistema em um destino comprovadamente utilizável, ou nada. */
interface DestinationResolver {
    suspend fun resolve(kind: DestinationKind, uri: String, format: BackupFileFormat): ResolvedDestination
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
            ResolvedDestination.Usable(AutoBackupDestination(kind, uri, documents.name(shown)?.takeIf { it.isNotBlank() } ?: "LogGym",
                provider(target.authority), target.authority !in LOCAL))
        } catch (error: Exception) {
            if (!alreadyHeld) release(uri)
            if (error is CancellationException) throw error
            ResolvedDestination.Refused
        }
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
        val LOCAL = setOf("com.android.externalstorage.documents", "com.android.providers.downloads.documents",
            "com.android.providers.media.documents")
    }
}
