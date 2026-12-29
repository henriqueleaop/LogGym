package com.loggym.ui.session

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.loggym.R
import com.loggym.domain.model.SessionExercise
import com.loggym.domain.model.summary
import com.loggym.ui.components.Fact
import com.loggym.ui.components.FormActionRow
import com.loggym.ui.components.LogGymSheet
import com.loggym.ui.components.LogGymSheetHeader
import com.loggym.ui.components.factorLabels
import com.loggym.ui.components.labelRes
import com.loggym.ui.components.source
import com.loggym.ui.exercises.picker.labelRes
import com.loggym.ui.theme.LogGymSpacing
import com.loggym.ui.util.formatRest

/** UX-FB-52: tudo o que o cabeçalho do treino resume, só para leitura. O que não foi informado não aparece. */
@Composable
internal fun SessionExerciseDetailsSheet(exercise: SessionExercise, standingNote: String?, onHistory: () -> Unit, onDismiss: () -> Unit) =
    LogGymSheet(onDismiss, Modifier.testTag("session-exercise-details")) {
        val source = exercise.source()
        LogGymSheetHeader(source?.title ?: exercise.name, stringResource(R.string.ui_fechar), onDismiss)
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(top = LogGymSpacing.small, bottom = LogGymSpacing.screen)) {
            Column(Modifier.padding(horizontal = LogGymSpacing.screen), verticalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
                source?.traits?.all?.forEach { Fact(stringResource(it.kind.labelRes()), stringResource(it.labelRes())) }
                exercise.equipment?.let { Fact(stringResource(R.string.equipment_title), stringResource(it.labelRes())) }
                val execution = when {
                    exercise.isUnilateral -> R.string.exercise_unilateral_badge
                    exercise.isAlternating -> R.string.exercise_alternating
                    else -> null
                }
                if (execution != null) Fact(stringResource(R.string.exercise_execution), stringResource(execution))
                Fact(stringResource(R.string.picker_target),
                    stringResource(R.string.session_prescription, exercise.target.summary(exercise.isPerSide), formatRest(exercise.target.rest.seconds)))
                val muscles = exercise.muscles.factorLabels()
                if (muscles.isNotEmpty()) Fact(stringResource(R.string.ui_grupos_musculares), muscles)
                if (standingNote != null) Fact(stringResource(R.string.ui_minha_observacao), standingNote)
            }
            if (exercise.exerciseId != null) {
                HorizontalDivider(Modifier.padding(vertical = LogGymSpacing.small), color = MaterialTheme.colorScheme.outlineVariant)
                FormActionRow(stringResource(R.string.exercise_history_details), enabled = true, onHistory, Modifier.testTag("session-details-history"))
            }
        }
    }
