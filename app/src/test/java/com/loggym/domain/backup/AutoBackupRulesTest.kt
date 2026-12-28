package com.loggym.domain.backup

import com.loggym.domain.backup.auto.*
import org.junit.Assert.*
import org.junit.Test

class AutoBackupRulesTest {
    private val folder = AutoBackupDestination(DestinationKind.FOLDER, "content://a", "Backups", "", remote = false)
    private val data = BackupRevision(catalog = 10, history = 20, finished = 3, preferences = "system")
    private fun state(config: AutoBackupConfig) = AutoBackupState(config = config, published = data, publishedMode = config.mode, finishedSeen = 3, lastSuccessAt = 1)
    private fun on(frequency: AutoBackupFrequency, mode: BackupMode = BackupMode.FULL) =
        state(AutoBackupConfig(enabled = true, frequency = frequency, mode = mode, destination = folder))

    @Test fun startsDisabledWithoutDestination() {
        val initial = AutoBackupState()
        assertFalse(initial.config.enabled); assertNull(initial.config.destination)
        assertFalse(AutoBackupRules.isPending(initial, data))
        assertEquals(AutoBackupStatus.DISABLED, status(initial))
    }

    @Test fun everyChangeFollowsWhatTheFileContains() {
        val full = on(AutoBackupFrequency.EVERY_CHANGE)
        assertFalse(AutoBackupRules.isPending(full, data))
        listOf(data.copy(catalog = 11), data.copy(history = 21), data.copy(preferences = "dark")).forEach { assertTrue("$it", AutoBackupRules.isPending(full, it)) }
        val plansOnly = on(AutoBackupFrequency.EVERY_CHANGE, BackupMode.WITHOUT_HISTORY)
        assertFalse(AutoBackupRules.isPending(plansOnly, data.copy(history = 21, finished = 4)))
        assertTrue(AutoBackupRules.isPending(plansOnly, data.copy(catalog = 11)))
        assertTrue("mudar o conteúdo exige arquivo novo", AutoBackupRules.isPending(full.copy(publishedMode = BackupMode.WITHOUT_HISTORY), data))
    }

    @Test fun afterWorkoutIgnoresEverythingButANewFinishedWorkout() {
        val state = on(AutoBackupFrequency.AFTER_WORKOUT)
        assertFalse(AutoBackupRules.isPending(state, data.copy(catalog = 99, history = 99, preferences = "dark")))
        assertTrue(AutoBackupRules.isPending(state, data.copy(finished = 4)))
    }

    @Test fun workoutsFinishedWhileTheModeWasOffDoNotTriggerOnEnable() {
        val off = state(AutoBackupConfig(frequency = AutoBackupFrequency.AFTER_WORKOUT, destination = folder))
        val later = data.copy(finished = 8)
        val enabled = AutoBackupRules.reconfigure(off, off.config.copy(enabled = true), later)
        assertFalse(AutoBackupRules.isPending(enabled, later))
        assertTrue(AutoBackupRules.isPending(enabled, later.copy(finished = 9)))
        val periodic = on(AutoBackupFrequency.PERIODIC)
        val switched = AutoBackupRules.reconfigure(periodic, periodic.config.copy(frequency = AutoBackupFrequency.AFTER_WORKOUT), later)
        assertFalse(AutoBackupRules.isPending(switched, later))
        // Mudar outra opção não pode esquecer um treino que ainda não foi gravado.
        val waiting = on(AutoBackupFrequency.AFTER_WORKOUT)
        assertTrue(AutoBackupRules.isPending(AutoBackupRules.reconfigure(waiting, waiting.config.copy(chargingOnly = true), later), later))
    }

    @Test fun disabledHeldOrBlockedNeverRunsAlone() {
        val changed = data.copy(catalog = 11)
        val state = on(AutoBackupFrequency.EVERY_CHANGE)
        assertTrue(AutoBackupRules.isPending(state, changed))
        listOf(state.copy(config = state.config.copy(enabled = false)), state.copy(config = state.config.copy(destination = null)),
            state.copy(restoring = true), state.copy(confirmRestored = true), state.copy(failure = AutoBackupFailure.ACCESS_LOST),
            state.copy(failure = AutoBackupFailure.NAME_TAKEN)).forEach { assertFalse("$it", AutoBackupRules.isPending(it, changed)) }
        assertTrue("falha temporária insiste", AutoBackupRules.isPending(state.copy(failure = AutoBackupFailure.WRITE_FAILED), changed))
    }

    @Test fun changingDestinationForgetsTheOldOneAndInvalidatesWork() {
        val state = on(AutoBackupFrequency.EVERY_CHANGE).copy(epoch = 5, currentDocument = "doc", previousDocuments = listOf("old"),
            failure = AutoBackupFailure.ACCESS_LOST, confirmRestored = true)
        val moved = AutoBackupRules.reconfigure(state, state.config.copy(destination = folder.copy(uri = "content://b")), data)
        assertEquals(6L, moved.epoch)
        assertNull(moved.published); assertNull(moved.currentDocument); assertTrue(moved.previousDocuments.isEmpty())
        assertNull(moved.failure); assertFalse(moved.confirmRestored); assertNull(moved.lastSuccessAt)
        val renamed = AutoBackupRules.reconfigure(state, state.config.copy(destination = folder.copy(name = "Outro rótulo")), data)
        assertEquals(5L, renamed.epoch); assertEquals("doc", renamed.currentDocument)
        val off = AutoBackupRules.reconfigure(state, state.config.copy(enabled = false), data)
        assertEquals(6L, off.epoch); assertEquals(folder, off.config.destination); assertEquals("doc", off.currentDocument)
    }

    @Test fun restoreHoldsUntilConfirmedOnlyWhenThereIsADestination() {
        val state = on(AutoBackupFrequency.EVERY_CHANGE)
        val started = AutoBackupRules.restoreStarted(state)
        assertTrue(started.restoring); assertEquals(state.epoch + 1, started.epoch)
        assertTrue(AutoBackupRules.restoreFinished(started, true).confirmRestored)
        assertFalse(AutoBackupRules.restoreFinished(started, false).onHold)
        assertTrue("confirmação anterior continua", AutoBackupRules.restoreFinished(started.copy(confirmRestored = true), false).confirmRestored)
        assertFalse(AutoBackupRules.restoreFinished(AutoBackupRules.restoreStarted(AutoBackupState()), true).onHold)
    }

    @Test fun changingTheFormatAsksForANewPublicationEvenWithoutNewData() {
        AutoBackupFrequency.entries.forEach { frequency ->
            val state = on(frequency).copy(epoch = 5, currentDocument = "doc", failure = AutoBackupFailure.NAME_TAKEN)
            val changed = AutoBackupRules.reconfigure(state, state.config.copy(format = BackupFileFormat.LOGGYM), data)
            assertEquals(6L, changed.epoch); assertTrue(changed.republish); assertNull(changed.failure); assertEquals("doc", changed.currentDocument)
            assertTrue("$frequency", AutoBackupRules.isPending(changed, data))
        }
        val initial = AutoBackupState()
        val chosen = AutoBackupRules.reconfigure(initial, initial.config.copy(format = BackupFileFormat.LOGGYM), data)
        assertFalse("sem destino não há o que refazer", chosen.republish); assertEquals(0L, chosen.epoch)
        assertEquals(BackupFileFormat.TXT, initial.config.format); assertEquals("LogGym-backup.txt", initial.config.fullName)
    }

    @Test fun fileNamesAreCleanedOrRefused() {
        assertEquals("Meu backup", AutoBackupConfig.cleanName("  Meu backup.loggym "))
        listOf("Treinos.txt", "Treinos.txt.txt", "Treinos.loggym.txt", "Treinos.TXT .loggym").forEach { assertEquals(it, "Treinos", AutoBackupConfig.cleanName(it)) }
        assertEquals("a extensão só conta no fim", "Meu.txt antigo", AutoBackupConfig.cleanName("Meu.txt antigo"))
        listOf("", "  ", ".loggym", ".txt", "a/b", "a\\b", "a:b", "a?b", "a\nb", ".oculto", "fim.", "x".repeat(61)).forEach { assertNull("'$it'", AutoBackupConfig.cleanName(it)) }
        assertEquals(60, AutoBackupConfig.cleanName("x".repeat(60))!!.length)
    }

    private val ready = DeviceConditions(connected = true, unmetered = true, charging = true)
    private fun status(state: AutoBackupState, revision: BackupRevision = data, running: Boolean = false, device: DeviceConditions = ready) =
        AutoBackupStatusRules.of(state, revision, running, device)

    @Test fun statusExplainsWhatIsMissing() {
        val state = on(AutoBackupFrequency.EVERY_CHANGE); val changed = data.copy(catalog = 11)
        val drive = state.copy(config = state.config.copy(destination = folder.copy(remote = true)))
        assertEquals(AutoBackupStatus.UP_TO_DATE, status(state))
        assertEquals(AutoBackupStatus.PENDING, status(state, changed))
        assertEquals(AutoBackupStatus.RUNNING, status(state, changed, running = true))
        val offline = ready.copy(connected = false)
        assertEquals(AutoBackupStatus.WAITING_CONNECTION, status(drive, changed, device = offline))
        assertEquals("pasta local não depende de internet", AutoBackupStatus.PENDING, status(state, changed, device = offline))
        assertEquals("em dia não espera nada", AutoBackupStatus.UP_TO_DATE, status(drive, device = offline))
        val wifiOnly = drive.copy(config = drive.config.copy(unmeteredOnly = true))
        assertEquals(AutoBackupStatus.WAITING_UNMETERED, status(wifiOnly, changed, device = ready.copy(unmetered = false)))
        val charger = state.copy(config = state.config.copy(chargingOnly = true))
        assertEquals(AutoBackupStatus.WAITING_CHARGER, status(charger, changed, device = ready.copy(charging = false)))
        assertEquals(AutoBackupStatus.FAILED, status(state.copy(failure = AutoBackupFailure.WRITE_FAILED), changed))
        assertEquals(AutoBackupStatus.UNAVAILABLE, status(state.copy(failure = AutoBackupFailure.UNAVAILABLE), changed))
        assertEquals("sem internet, é isso que falta", AutoBackupStatus.WAITING_CONNECTION, status(drive.copy(failure = AutoBackupFailure.UNAVAILABLE), changed, device = offline))
        assertEquals(AutoBackupStatus.UNAVAILABLE, status(state.copy(config = state.config.copy(enabled = false), failure = AutoBackupFailure.UNAVAILABLE)))
        assertTrue("indisponível não espera a pessoa", AutoBackupRules.canRunAlone(state.copy(failure = AutoBackupFailure.UNAVAILABLE)))
        assertEquals(AutoBackupStatus.ACCESS_LOST, status(state.copy(failure = AutoBackupFailure.ACCESS_LOST)))
        assertEquals(AutoBackupStatus.RESTORE_CONFIRMATION, status(state.copy(confirmRestored = true)))
        assertEquals(AutoBackupStatus.NO_DESTINATION, status(AutoBackupState(AutoBackupConfig(enabled = true))))
        assertEquals(AutoBackupStatus.NOT_YET, status(on(AutoBackupFrequency.AFTER_WORKOUT).copy(published = null, lastSuccessAt = null)))
    }
}
