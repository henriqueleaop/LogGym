package com.loggym.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.loggym.domain.backup.BackupFileFormat
import com.loggym.domain.backup.auto.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AutoBackupUiState(val overview: AutoBackupOverview? = null, val failed: Boolean = false)

enum class AutoBackupMessage { WRITTEN, INVALID_INPUT, BUSY, NOT_WRITTEN, UNAVAILABLE, NOT_FOUND, DESTINATION_REFUSED, WRONG_EXTENSION, DIFFERENT_FILE, SAVE_FAILED }

enum class AutoBackupTask { SAVING, TESTING_DESTINATION, WRITING }

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AutoBackupViewModel @Inject constructor(private val controller: AutoBackupController) : ViewModel() {
    private val refresh = MutableStateFlow(0)
    val uiState = refresh.flatMapLatest {
        controller.overview.map { AutoBackupUiState(it) }.catch { emit(AutoBackupUiState(failed = true)) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AutoBackupUiState())
    fun retry() { refresh.update { it + 1 } }

    private val running = MutableStateFlow<AutoBackupTask?>(null)
    val task = running.asStateFlow()
    private val feedback = MutableStateFlow<AutoBackupMessage?>(null)
    /** Resultado do último pedido feito nesta tela. */
    val message = feedback.asStateFlow()

    private fun start(task: AutoBackupTask, action: suspend () -> AutoBackupMessage?) {
        if (running.value != null) return
        running.value = task
        feedback.value = null
        viewModelScope.launch {
            try { feedback.value = action() }
            catch (error: CancellationException) { throw error }
            catch (_: Exception) { feedback.value = AutoBackupMessage.SAVE_FAILED }
            finally { running.value = null }
        }
    }

    fun configure(change: (AutoBackupConfig) -> AutoBackupConfig) = start(AutoBackupTask.SAVING) { controller.configure(change); null }

    /** Nulo quando a pessoa fecha o seletor: nada muda. */
    fun chooseDestination(kind: DestinationKind, uri: String?, enable: Boolean, format: BackupFileFormat) {
        if (uri != null) start(AutoBackupTask.TESTING_DESTINATION) { controller.chooseDestination(kind, uri, enable, format).message() }
    }

    fun reconnect(uri: String?) { if (uri != null) start(AutoBackupTask.TESTING_DESTINATION) { controller.reconnect(uri).message() } }

    private fun DestinationChoice.message() = when (this) {
        DestinationChoice.ADOPTED -> null
        DestinationChoice.REFUSED -> AutoBackupMessage.DESTINATION_REFUSED
        DestinationChoice.WRONG_EXTENSION -> AutoBackupMessage.WRONG_EXTENSION
        DestinationChoice.DIFFERENT_FILE -> AutoBackupMessage.DIFFERENT_FILE
    }

    fun backupNow() = write(controller::backupNow)
    fun confirmRestored() = write(controller::confirmRestored)
    fun replaceExisting() = write(controller::replaceExisting)

    private fun write(request: suspend () -> ManualBackupResult) = start(AutoBackupTask.WRITING) {
        when (request()) {
            ManualBackupResult.WRITTEN -> AutoBackupMessage.WRITTEN
            ManualBackupResult.INVALID_INPUT -> AutoBackupMessage.INVALID_INPUT
            ManualBackupResult.BUSY -> AutoBackupMessage.BUSY
            ManualBackupResult.FAILED -> AutoBackupMessage.NOT_WRITTEN
            ManualBackupResult.UNAVAILABLE -> AutoBackupMessage.UNAVAILABLE
            ManualBackupResult.NOT_FOUND -> AutoBackupMessage.NOT_FOUND
        }
    }
}
