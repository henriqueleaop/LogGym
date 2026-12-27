package com.loggym.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.loggym.domain.model.ThemeMode
import com.loggym.domain.model.WeekStart
import com.loggym.domain.model.WorkoutOrder
import com.loggym.domain.model.UserSettings
import com.loggym.domain.repository.SessionRepository
import com.loggym.domain.repository.UserPreferencesRepository
import com.loggym.ui.util.UiOperation
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import java.time.Instant
import javax.inject.Inject

/** O que "Limpar histórico" apagaria. */
data class HistoryTotals(val workouts: Int = 0, val first: Instant? = null, val last: Instant? = null)

data class SettingsUiState(val settings: UserSettings? = null, val failed: Boolean = false)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SettingsViewModel @Inject constructor(private val preferences: UserPreferencesRepository,
    private val persistence: com.loggym.domain.backup.PersistenceCoordinator = com.loggym.domain.backup.PersistenceCoordinator(),
    private val backup: com.loggym.domain.backup.BackupRepository? = null,
    private val sessions: SessionRepository? = null,
) : ViewModel() {
    val backupState = backup?.state ?: MutableStateFlow(com.loggym.domain.backup.BackupState())
    fun export(mode: com.loggym.domain.backup.BackupMode, format: com.loggym.domain.backup.BackupFileFormat) { backup?.prepareExport(mode, format) }
    fun writeExport(token: String, uri: String?) { backup?.writeExport(token, uri) }
    fun importBackup(uri: String) { backup?.validateImport(uri) }
    fun confirmImport(token: String) { backup?.confirmImport(token) }
    fun cancelBackup() { backup?.cancel() }
    private val operations = UiOperation(viewModelScope, persistence)
    val busy = operations.busy
    val operationFailed = operations.failed
    fun dismissError() = operations.dismissError()
    private val refresh = MutableStateFlow(0)
    val uiState = refresh.flatMapLatest {
        preferences.settings.map { SettingsUiState(it) }.catch { emit(SettingsUiState(failed = true)) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())
    /** Nulo enquanto carrega ou se a leitura falhar: sem saber o que seria apagado, a opção não abre. */
    val history = refresh.flatMapLatest {
        (sessions?.observeHistory() ?: flowOf(emptyList())).map<_, HistoryTotals?> { all ->
            HistoryTotals(all.size, all.minOfOrNull { it.startedAt }, all.maxOfOrNull { it.startedAt })
        }.catch { emit(null) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    private val cleared = MutableStateFlow<Int?>(null)
    /** Quantos treinos a última limpeza apagou nesta visita à tela. */
    val clearedWorkouts = cleared.asStateFlow()
    fun clearHistory() = operations.launch { cleared.value = null; cleared.value = requireNotNull(sessions).clearHistory() }
    fun retry() { refresh.update { it + 1 } }
    fun setTheme(mode: ThemeMode) = operations.launch { preferences.setThemeMode(mode) }
    fun setPrefill(enabled: Boolean) = operations.launch { preferences.setPrefillEnabled(enabled) }
    fun setWeekStart(weekStart: WeekStart) = operations.launch { preferences.setWeekStart(weekStart) }
    fun setWorkoutOrder(order: WorkoutOrder) = operations.launch { preferences.setWorkoutOrder(order) }
    fun setRestSound(enabled: Boolean) = operations.launch { preferences.setRestSoundEnabled(enabled) }
}
