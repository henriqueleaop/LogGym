package com.loggym.data.backup.auto

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.pm.ProviderInfo
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import android.provider.DocumentsProvider
import com.loggym.assertRejects
import com.loggym.data.backup.BackupFormat
import com.loggym.data.backup.BackupHeader
import com.loggym.data.backup.BackupPreferences
import com.loggym.data.local.testContext
import com.loggym.domain.backup.BackupFileFormat
import com.loggym.domain.backup.BackupMode
import com.loggym.domain.backup.auto.AutoBackupDestination
import com.loggym.domain.backup.auto.AutoBackupFailure
import com.loggym.domain.backup.auto.DestinationKind
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.io.FileNotFoundException

/** Provedor por caminho, como o do armazenamento do aparelho, com limitações que outros apps podem ter. */
class FaultyDocumentsProvider : DocumentsProvider() {
    private fun file(id: String) = File(root, id)
    private fun rows(projection: Array<out String>?, files: List<File>): Cursor {
        val columns = projection ?: arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME)
        return MatrixCursor(columns).apply {
            files.forEach { f -> addRow(columns.map { if (it == Document.COLUMN_DOCUMENT_ID) f.relativeTo(root).invariantSeparatorsPath else if (it == Document.COLUMN_DISPLAY_NAME) f.name else null }) }
        }
    }
    override fun onCreate() = true
    override fun queryRoots(projection: Array<out String>?): Cursor = MatrixCursor(arrayOf("root_id"))
    override fun queryDocument(documentId: String, projection: Array<out String>?): Cursor {
        if (broken) throw IllegalStateException("conta ainda carregando")
        if (denied) throw SecurityException("conta indisponível")
        if (!file(documentId).exists()) throw FileNotFoundException(documentId)
        return rows(projection, listOf(file(documentId)))
    }
    override fun queryChildDocuments(parentDocumentId: String, projection: Array<out String>?, sortOrder: String?): Cursor =
        if (denied) throw SecurityException("conta indisponível") else rows(projection, file(parentDocumentId).listFiles()!!.sorted())
    override fun isChildDocument(parentDocumentId: String, documentId: String) = documentId.startsWith(parentDocumentId)
    override fun createDocument(parentDocumentId: String, mimeType: String, displayName: String): String {
        if (readOnly) throw UnsupportedOperationException()
        mimeTypes += mimeType
        // Como o armazenamento do Android: um tipo conhecido sem a extensão correspondente ganha a extensão no fim.
        val name = if (mimeType == "text/plain" && !displayName.endsWith(".txt")) "$displayName.txt" else displayName
        return "$parentDocumentId/$name".also { assertTrue(file(it).createNewFile()) }
    }
    override fun openDocument(documentId: String, mode: String, signal: CancellationSignal?): ParcelFileDescriptor {
        if (denied) throw SecurityException("conta indisponível")
        modes += mode
        if (mode == "wt" && refuseWt) throw IllegalArgumentException("modo")
        val effective = if (ignoreTruncate) mode.replace("t", "") else mode
        return ParcelFileDescriptor.open(file(documentId), ParcelFileDescriptor.parseMode(effective).let { if (ignoreTruncate) it and ParcelFileDescriptor.MODE_TRUNCATE.inv() else it })
    }
    override fun renameDocument(documentId: String, displayName: String): String {
        if (noRename) throw UnsupportedOperationException()
        val target = "${file(documentId).parentFile!!.relativeTo(root).invariantSeparatorsPath}/$displayName"
        assertTrue(file(documentId).renameTo(file(target))); return target
    }
    override fun deleteDocument(documentId: String) { assertTrue(file(documentId).delete()) }

    companion object {
        lateinit var root: File
        var readOnly = false; var refuseWt = false; var ignoreTruncate = false; var noRename = false; var denied = false; var broken = false
        val modes = mutableListOf<String>()
        val mimeTypes = mutableListOf<String>()
        fun reset(directory: File) { root = directory; readOnly = false; refuseWt = false; ignoreTruncate = false; noRename = false; denied = false; broken = false; modes.clear(); mimeTypes.clear() }
    }
}

/** O Robolectric consulta pela assinatura antiga, que o [DocumentsProvider] recusa: repassa pela atual. */
class ProviderBridge : ContentProvider() {
    private val target = FaultyDocumentsProvider()
    override fun attachInfo(context: Context, info: ProviderInfo) { super.attachInfo(context, info); target.attachInfo(context, info) }
    override fun onCreate() = true
    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, args: Array<out String>?, sort: String?) =
        target.query(uri, projection, null as Bundle?, null)
    override fun call(method: String, arg: String?, extras: Bundle?) = target.call(method, arg, extras)
    override fun openFile(uri: Uri, mode: String) = target.openFile(uri, mode)
    override fun getType(uri: Uri) = target.getType(uri)
    override fun insert(uri: Uri, values: ContentValues?) = null
    override fun delete(uri: Uri, selection: String?, args: Array<out String>?) = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<out String>?) = 0
}

@RunWith(RobolectricTestRunner::class)
class SafDestinationTest {
    private val authority = "com.loggym.test.documents"
    private val directory = File(testContext.filesDir, "provider")
    private val store = SafDocumentStore(testContext)
    private val resolver = SafDestinationResolver(testContext, store)
    private val tree = DocumentsContract.buildTreeDocumentUri(authority, "pasta").toString()
    private val single = DocumentsContract.buildDocumentUri(authority, "pasta/meu.loggym").toString()
    private val LOGGYM = BackupFileFormat.LOGGYM
    private suspend fun resolve(kind: DestinationKind, uri: String, format: BackupFileFormat = LOGGYM) =
        (resolver.resolve(kind, uri, format) as? ResolvedDestination.Usable)?.destination
    private val held get() = testContext.contentResolver.persistedUriPermissions

    @Before fun setup() {
        directory.deleteRecursively(); File(directory, "pasta").mkdirs(); FaultyDocumentsProvider.reset(directory)
        Robolectric.buildContentProvider(ProviderBridge::class.java).create(ProviderInfo().apply {
            authority = this@SafDestinationTest.authority; exported = true; grantUriPermissions = true
            readPermission = android.Manifest.permission.MANAGE_DOCUMENTS; writePermission = android.Manifest.permission.MANAGE_DOCUMENTS
        })
    }
    private val files get() = File(directory, "pasta").list()!!.sorted()
    private fun sample(text: String) = File(testContext.cacheDir, "amostra").apply { writeText(text) }

    @Test fun usableFolderIsAdoptedWithAPersistedPermissionAndNoLeftovers() = runBlocking {
        File(directory, "pasta/de outra pessoa.txt").writeText("x")
        val destination = resolve(DestinationKind.FOLDER, tree)!!
        assertEquals("pasta", destination.name); assertTrue("pode depender de internet", destination.remote)
        assertEquals(listOf("de outra pessoa.txt"), files)
        assertTrue(held.single().let { it.isReadPermission && it.isWritePermission })
        resolver.release(tree); assertTrue(held.isEmpty())
        assertEquals(AutoBackupFailure.ACCESS_LOST, assertRejects<DestinationException> { store.requireAccess(DestinationKind.FOLDER, tree) }.failure)
    }

    /** Uma recusa do serviço com a permissão guardada é passageira; só sem ela a pessoa precisa escolher de novo. */
    @Test fun refusalIsOnlyLostAccessWhenTheSystemNoLongerHoldsThePermission() = runBlocking {
        File(directory, "pasta/meu.loggym").createNewFile()
        for ((kind, uri) in listOf(DestinationKind.FOLDER to tree, DestinationKind.FILE to single)) {
            assertNotNull(resolve(kind, uri))
            val document = if (kind == DestinationKind.FILE) single else store.children(tree).single().uri
            suspend fun failures() = listOf<suspend () -> Unit>({ store.requireAccess(kind, uri) }, { store.sha256(document) }, { store.write(document, sample("x")) })
                .map { operation -> assertRejects<DestinationException> { operation() }.failure }
            FaultyDocumentsProvider.denied = true
            assertEquals(List(3) { AutoBackupFailure.UNAVAILABLE }, failures())
            resolver.release(uri)
            assertEquals(List(3) { AutoBackupFailure.ACCESS_LOST }, failures())
            FaultyDocumentsProvider.denied = false
        }
    }

    /** UX-FB-44: um erro do serviço não é o mesmo que o serviço dizer que o arquivo não existe. */
    @Test fun aProviderErrorIsUnavailableAndOnlyAnAbsentDocumentIsMissing() = runBlocking {
        File(directory, "pasta/meu.loggym").createNewFile()
        for ((kind, uri) in listOf(DestinationKind.FOLDER to tree, DestinationKind.FILE to single)) {
            assertNotNull(resolve(kind, uri)); FaultyDocumentsProvider.broken = true
            assertEquals("$kind", AutoBackupFailure.UNAVAILABLE, assertRejects<DestinationException> { store.requireAccess(kind, uri) }.failure)
            FaultyDocumentsProvider.broken = false; store.requireAccess(kind, uri)
        }
        File(directory, "pasta/meu.loggym").delete()
        assertEquals(AutoBackupFailure.DESTINATION_MISSING, assertRejects<DestinationException> { store.requireAccess(DestinationKind.FILE, single) }.failure)
    }

    /** Reconectar não grava nada: nem no arquivo certo, nem no errado. */
    @Test fun reconnectingAcceptsOnlyTheSameBackupAndLeavesEveryFileAsItWas() = runBlocking {
        val file = File(directory, "pasta/meu.loggym").apply { createNewFile() }
        val previous = resolve(DestinationKind.FILE, single)!!
        resolver.release(single); assertTrue(held.isEmpty())
        val header = BackupHeader(mode = BackupMode.FULL, createdAt = 1000, catalog = BackupFormat.catalog,
            floors = BackupFormat.tables.associateWith { 1L }, preferences = BackupPreferences("system", true, restSoundEnabled = true))
        suspend fun reconnect(content: ByteArray, uri: String = single, from: AutoBackupDestination = previous): ResolvedDestination {
            val target = File(directory, DocumentsContract.getDocumentId(android.net.Uri.parse(uri))).apply { writeBytes(content) }
            return resolver.reconnect(from, uri).also { assertArrayEquals(content, target.readBytes()); assertFalse(FaultyDocumentsProvider.modes.any { mode -> 'w' in mode }) }
        }
        FaultyDocumentsProvider.modes.clear()
        assertEquals("texto de outra pessoa", ResolvedDestination.DifferentFile, reconnect("minhas notas".toByteArray())); assertTrue(held.isEmpty())
        assertEquals(ResolvedDestination.Usable(previous), reconnect(ByteArray(0))); assertEquals(1, held.size)
        val complete = java.io.ByteArrayOutputStream().also { BackupFormat.write(it, header, emptySequence()) }.toByteArray()
        assertEquals(ResolvedDestination.Usable(previous), reconnect(complete))
        // Uma gravação interrompida deixa o arquivo pela metade: continua sendo o backup de antes.
        assertEquals(ResolvedDestination.Usable(previous), reconnect(complete.copyOf(complete.size - 20)))
        val other = DocumentsContract.buildDocumentUri(authority, "pasta/outro.loggym").toString()
        assertEquals("outro backup", ResolvedDestination.DifferentFile, reconnect(complete, other)); assertEquals(1, held.size)
        FaultyDocumentsProvider.broken = true
        assertEquals(ResolvedDestination.Refused, resolver.reconnect(previous, single)); assertEquals("a permissão que já existia fica", 1, held.size)
        assertTrue(file.exists())
    }

    @Test fun folderWithoutCreateRenameOrTruncateIsRefusedAndLeftClean() = runBlocking {
        val limits = listOf({ FaultyDocumentsProvider.readOnly = true }, { FaultyDocumentsProvider.noRename = true }, { FaultyDocumentsProvider.ignoreTruncate = true })
        limits.forEachIndexed { index, limit ->
            FaultyDocumentsProvider.reset(directory); limit()
            assertEquals("limite $index", ResolvedDestination.Refused, resolver.resolve(DestinationKind.FOLDER, tree, LOGGYM))
            assertTrue("limite $index: $files", files.isEmpty()); assertTrue(held.isEmpty())
        }
    }

    @Test fun singleFileIsTestedLeftEmptyAndNotWipedWhenChosenAgain() = runBlocking {
        File(directory, "pasta/meu.loggym").createNewFile()
        val destination = resolve(DestinationKind.FILE, single)!!
        assertEquals("meu.loggym", destination.name)
        assertEquals(0L, File(directory, "pasta/meu.loggym").length())
        store.write(single, sample("backup"))
        assertNotNull(resolve(DestinationKind.FILE, single))
        assertEquals("backup", File(directory, "pasta/meu.loggym").readText())
        // Quem já tinha permissão continua com ela, mesmo se uma nova tentativa falhar.
        File(directory, "pasta/meu.loggym").delete()
        assertNull(resolve(DestinationKind.FILE, single)); assertEquals(1, held.size)
        assertEquals(AutoBackupFailure.DESTINATION_MISSING, assertRejects<DestinationException> { store.requireAccess(DestinationKind.FILE, single) }.failure)
        assertNull(store.sha256(single))
    }

    @Test fun rewriteTruncatesEvenWhenTheProviderOnlyAcceptsTheOlderMode() = runBlocking {
        File(directory, "pasta/meu.loggym").createNewFile(); FaultyDocumentsProvider.refuseWt = true
        assertNotNull(resolve(DestinationKind.FILE, single))
        store.write(single, sample("conteúdo bem maior")); store.write(single, sample("menor"))
        assertEquals("menor", File(directory, "pasta/meu.loggym").readText())
        assertEquals(BackupFormat.sha("menor".toByteArray()), store.sha256(single))
        assertTrue("rwt" in FaultyDocumentsProvider.modes)
    }

    /** UX-FB-27: tipo declarado e nomes de texto, com um provedor que completa a extensão. */
    @Test fun textFormatUsesItsOwnTypeAndNames() = runBlocking {
        assertNotNull(resolve(DestinationKind.FOLDER, tree, BackupFileFormat.TXT))
        assertEquals(listOf("text/plain"), FaultyDocumentsProvider.mimeTypes); assertTrue("$files", files.isEmpty())
        val name = temporaryName("LogGym-backup", BackupFileFormat.TXT)
        assertEquals("o nome reservado precisa ser o devolvido", name, store.create(tree, name, "text/plain").name)
    }

    @Test fun fileWithAnotherExtensionIsRefusedBeforeBeingTouched() = runBlocking {
        val existing = File(directory, "pasta/meu.loggym").apply { writeText("de outra pessoa") }
        assertEquals(ResolvedDestination.WrongExtension, resolver.resolve(DestinationKind.FILE, single, BackupFileFormat.TXT))
        assertEquals("de outra pessoa", existing.readText()); assertTrue(held.isEmpty()); assertTrue(FaultyDocumentsProvider.modes.isEmpty())
    }

    @Test fun folderOperationsUseAddressesUnderTheGrantedTree() = runBlocking {
        val created = store.create(tree, "a.loggym", "application/octet-stream"); store.write(created.uri, sample("1"))
        assertEquals(listOf(created), store.children(tree))
        val renamed = store.rename(created.uri, "b.loggym")
        assertNotEquals(created.uri, renamed.uri); assertTrue(renamed.uri.startsWith(tree))
        assertEquals(listOf(renamed), store.children(tree)); assertNull(store.sha256(created.uri))
        store.delete(renamed.uri); assertTrue(files.isEmpty())
    }
}
