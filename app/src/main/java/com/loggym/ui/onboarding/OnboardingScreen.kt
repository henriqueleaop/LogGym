package com.loggym.ui.onboarding

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.loggym.R
import com.loggym.ui.components.LogGymLogo
import com.loggym.ui.components.OperationError
import com.loggym.ui.components.PlanTemplateChoice
import com.loggym.ui.theme.LogGymSpacing

/** Escolher um plano só o marca e mostra o que ele traz; nada é criado antes do botão, que fica sempre à vista. */
@Composable
fun OnboardingScreen(
    onPlanSelected: () -> Unit,
    onCreateCustomPlan: () -> Unit,
    onSkip: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val failed by viewModel.failed.collectAsStateWithLifecycle()
    val isWorking by viewModel.isWorking.collectAsStateWithLifecycle()
    // O primeiro é o indicado para quem começa.
    var selected by rememberSaveable { mutableStateOf(viewModel.templates.first().key) }

    Scaffold(
        topBar = {
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(start = LogGymSpacing.section, end = LogGymSpacing.small, top = LogGymSpacing.small),
                verticalAlignment = Alignment.CenterVertically) {
                LogGymLogo(Modifier.width(144.dp))
                Spacer(Modifier.weight(1f))
                TextButton({ viewModel.complete(onSkip) }, enabled = !isWorking) { Text(stringResource(R.string.ui_pular_por_enquanto)) }
            }
        },
        bottomBar = {
            Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = LogGymSpacing.section, vertical = LogGymSpacing.small),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Button({ viewModel.selectTemplate(selected, onPlanSelected) }, Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("onboarding-use-plan"),
                    enabled = !isWorking) { Text(stringResource(R.string.onboarding_use_plan)) }
                TextButton({ viewModel.complete(onCreateCustomPlan) }, enabled = !isWorking) { Text(stringResource(R.string.ui_criar_plano_personalizado), textAlign = TextAlign.Center) }
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
            .padding(horizontal = LogGymSpacing.section, vertical = LogGymSpacing.small), verticalArrangement = Arrangement.spacedBy(LogGymSpacing.screen)) {
            if (failed) OperationError(viewModel::dismissError)
            Column(verticalArrangement = Arrangement.spacedBy(LogGymSpacing.extraSmall)) {
                Text(stringResource(R.string.ui_bem_vindo_ao_loggym), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
                Text(stringResource(R.string.ui_escolha_um_plano_pronto_para_comecar_voce_podera_personaliza_lo_depois),
                    style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            PlanTemplateChoice(viewModel.templates, selected, !isWorking) { selected = it }
            // RF-147: aviso de saúde.
            Text(stringResource(R.string.ui_o_loggym_nao_substitui_a_orientacao_de_um_profissional_de_educacao_fisica_o),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
