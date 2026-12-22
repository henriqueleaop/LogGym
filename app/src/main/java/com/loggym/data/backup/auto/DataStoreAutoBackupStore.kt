package com.loggym.data.backup.auto

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.loggym.domain.backup.BackupFileFormat
import com.loggym.domain.backup.auto.AutoBackupState
import com.loggym.domain.backup.auto.AutoBackupStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import javax.inject.Inject

private val Context.autoBackupDataStore: DataStore<Preferences> by preferencesDataStore(name = "auto_backup")

/**
 * S19: arquivo próprio, separado de `user_preferences` (que a restauração substitui por inteiro). Um único valor guarda
 * todo o estado, para que época, destino e revisão publicada nunca fiquem divergentes entre si.
 */
class DataStoreAutoBackupStore(private val store: DataStore<Preferences>) : AutoBackupStore {
    @Inject constructor(@ApplicationContext context: Context) : this(context.autoBackupDataStore)

    private val key = stringPreferencesKey("state")
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; coerceInputValues = true }

    override val state = store.data.map(::decode).distinctUntilChanged()

    override suspend fun update(change: (AutoBackupState) -> AutoBackupState): AutoBackupState {
        var result = AutoBackupState()
        store.edit { preferences ->
            val before = decode(preferences)
            result = change(before)
            if (result != before) preferences[key] = json.encodeToString(AutoBackupState.serializer(), result)
        }
        return result
    }

    /** Conteúdo ilegível volta ao padrão, que é desligado e sem destino: nunca grava em lugar incerto. */
    private fun decode(preferences: Preferences): AutoBackupState = preferences[key]?.let {
        try {
            val state = json.decodeFromString(AutoBackupState.serializer(), it)
            if (predatesFormat(it)) state.copy(config = state.config.copy(format = BackupFileFormat.LOGGYM)) else state
        } catch (_: SerializationException) { null }
    } ?: AutoBackupState()

    /** Destino autorizado antes de existir a escolha do tipo: continua em `.loggym` até a pessoa trocar. */
    private fun predatesFormat(saved: String): Boolean {
        val config = (json.parseToJsonElement(saved) as? JsonObject)?.get("config") as? JsonObject ?: return false
        return "format" !in config && (config["destination"] ?: JsonNull) != JsonNull
    }
}
