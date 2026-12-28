package com.loggym.data.backup.auto

import com.loggym.domain.backup.auto.AutoBackupFailure
import com.loggym.domain.backup.auto.DestinationKind
import java.io.File

data class StoredDocument(val uri: String, val name: String)

/** Falha de destino já classificada; as demais exceções de escrita viram [AutoBackupFailure.WRITE_FAILED]. */
class DestinationException(val failure: AutoBackupFailure, cause: Throwable? = null) : java.io.IOException(failure.name, cause)

/** Operações mínimas sobre o destino escolhido. Não conhece agendamento, revisões nem conteúdo do backup. */
interface DocumentStore {
    /** O sistema ainda guarda a permissão de ler e gravar no destino, ou na pasta em que o documento está. */
    fun hasPermission(uri: String): Boolean
    /** Falha com [AutoBackupFailure.ACCESS_LOST], [AutoBackupFailure.DESTINATION_MISSING] ou [AutoBackupFailure.UNAVAILABLE]. */
    suspend fun requireAccess(kind: DestinationKind, uri: String)
    suspend fun children(folder: String): List<StoredDocument>
    suspend fun create(folder: String, name: String, mimeType: String): StoredDocument
    suspend fun write(document: String, source: File)
    /** Nulo quando o documento não existe mais. */
    suspend fun sha256(document: String): String?
    /** O endereço pode mudar junto com o nome. */
    suspend fun rename(document: String, name: String): StoredDocument
    suspend fun delete(document: String)
}
