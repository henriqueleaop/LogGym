package com.loggym.ui.settings

import com.loggym.MainDispatcherRule
import com.loggym.awaitFirst
import com.loggym.domain.backup.BackupFileFormat
import com.loggym.domain.backup.auto.*
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.*
import org.junit.Assert.*

class AutoBackupViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    private open class Controller : AutoBackupController {
        val calls = mutableListOf<String>()
        val config = MutableStateFlow(AutoBackupConfig())
        var gate: CompletableDeferred<Unit>? = null
        var choice = DestinationChoice.ADOPTED
        var result = ManualBackupResult.WRITTEN
        override val overview: Flow<AutoBackupOverview> = MutableStateFlow(AutoBackupOverview())
        override suspend fun configure(change: (AutoBackupConfig) -> AutoBackupConfig) { calls += "configure"; gate?.await(); config.value = change(config.value) }
        override suspend fun chooseDestination(kind: DestinationKind, uri: String, enable: Boolean, format: BackupFileFormat): DestinationChoice {
            calls += "$kind $uri $enable $format"; gate?.await(); return choice
        }
        override suspend fun reconnect(uri: String): DestinationChoice { calls += "reconnect $uri"; gate?.await(); return choice }
        override suspend fun backupNow(): ManualBackupResult { calls += "now"; gate?.await(); return result }
        override suspend fun confirmRestored() = backupNow()
        override suspend fun replaceExisting() = backupNow()
    }

    @Test fun repeatedTapsRunOnlyOneRequest() = runTest {
        val controller = Controller().apply { gate = CompletableDeferred() }
        val vm = AutoBackupViewModel(controller)
        vm.backupNow(); vm.backupNow(); vm.configure { it.copy(enabled = true) }
        assertEquals(AutoBackupTask.WRITING, vm.task.value); assertEquals(listOf("now"), controller.calls)
        controller.gate!!.complete(Unit); vm.task.awaitFirst { it == null }
        assertEquals(AutoBackupMessage.WRITTEN, vm.message.value); assertFalse(controller.config.value.enabled)
    }

    @Test fun closingThePickerDoesNothingAndRefusalIsReported() = runTest {
        val controller = Controller(); val vm = AutoBackupViewModel(controller)
        vm.chooseDestination(DestinationKind.FOLDER, null, enable = true, BackupFileFormat.TXT)
        assertTrue(controller.calls.isEmpty()); assertNull(vm.task.value)
        vm.chooseDestination(DestinationKind.FILE, "content://a", enable = true, BackupFileFormat.TXT)
        assertEquals(listOf("FILE content://a true TXT"), controller.calls); assertNull(vm.message.value)
        controller.choice = DestinationChoice.REFUSED; vm.chooseDestination(DestinationKind.FILE, "content://a", enable = false, BackupFileFormat.TXT)
        assertEquals(AutoBackupMessage.DESTINATION_REFUSED, vm.message.value)
        controller.choice = DestinationChoice.WRONG_EXTENSION; vm.chooseDestination(DestinationKind.FILE, "content://a", enable = false, BackupFileFormat.TXT)
        assertEquals(AutoBackupMessage.WRONG_EXTENSION, vm.message.value)
        controller.calls.clear(); vm.reconnect(null); assertTrue(controller.calls.isEmpty())
        controller.choice = DestinationChoice.DIFFERENT_FILE; vm.reconnect("content://a")
        assertEquals(listOf("reconnect content://a"), controller.calls); assertEquals(AutoBackupMessage.DIFFERENT_FILE, vm.message.value)
    }

    @Test fun everyManualOutcomeHasItsOwnMessageAndANewRequestClearsTheOldOne() = runTest {
        val controller = Controller(); val vm = AutoBackupViewModel(controller)
        mapOf(ManualBackupResult.WRITTEN to AutoBackupMessage.WRITTEN, ManualBackupResult.INVALID_INPUT to AutoBackupMessage.INVALID_INPUT,
            ManualBackupResult.BUSY to AutoBackupMessage.BUSY, ManualBackupResult.FAILED to AutoBackupMessage.NOT_WRITTEN,
            ManualBackupResult.UNAVAILABLE to AutoBackupMessage.UNAVAILABLE, ManualBackupResult.NOT_FOUND to AutoBackupMessage.NOT_FOUND).forEach { (result, message) ->
            controller.result = result; vm.backupNow(); assertEquals(message, vm.message.value)
        }
        vm.configure { it.copy(chargingOnly = true) }
        assertNull(vm.message.value); assertTrue(controller.config.value.chargingOnly)
    }

    @Test fun failuresAreShownAndCanBeRetried() = runTest {
        var broken = true
        val controller = object : Controller() {
            override val overview = flow { if (broken) throw java.io.IOException("simulada") else emit(AutoBackupOverview()) }
            override suspend fun configure(change: (AutoBackupConfig) -> AutoBackupConfig) = throw java.io.IOException("simulada")
        }
        val vm = AutoBackupViewModel(controller)
        assertNull(vm.uiState.awaitFirst { it.failed }.overview)
        broken = false; vm.retry(); assertFalse(vm.uiState.awaitFirst { it.overview != null }.failed)
        vm.configure { it }; assertEquals(AutoBackupMessage.SAVE_FAILED, vm.message.value); assertNull(vm.task.value)
    }
}
