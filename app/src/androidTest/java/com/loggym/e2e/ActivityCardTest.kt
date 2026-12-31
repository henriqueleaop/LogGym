package com.loggym.e2e

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.loggym.domain.logic.ActivityStatistics
import com.loggym.domain.logic.TrainingDayStatus
import com.loggym.ui.statistics.ActivityCard
import com.loggym.ui.theme.LogGymTheme
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test

class ActivityCardTest {
    @get:Rule val compose = createComposeRule()
    private val today = LocalDate.of(2026, 12, 18)

    /** UX-FB-57. O cartão troca as células por um resumo em texto; a legenda só aparece na árvore completa. */
    @Test fun partialLegendAppearsOnlyWithAPartialDay() {
        var status by mutableStateOf(TrainingDayStatus.COMPLETE)
        compose.setContent { LogGymTheme { ActivityCard(ActivityStatistics.summary(mapOf(today to status), today)) } }
        compose.onNodeWithTag("activity-map", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("Parcial", useUnmergedTree = true).assertDoesNotExist()
        compose.runOnIdle { status = TrainingDayStatus.PARTIAL }
        compose.onNodeWithText("Parcial", useUnmergedTree = true).assertIsDisplayed()
        compose.runOnIdle { status = TrainingDayStatus.COMPLETE }
        compose.onNodeWithText("Parcial", useUnmergedTree = true).assertDoesNotExist()
    }
}
