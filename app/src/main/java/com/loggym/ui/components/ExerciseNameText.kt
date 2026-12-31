package com.loggym.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import com.loggym.domain.model.Exercise
import com.loggym.domain.model.SessionExercise

/** Exercícios gravados, por id. Um treino guarda só o nome da época; o título curto e os detalhes vêm daqui. */
val LocalExercises = staticCompositionLocalOf<Map<Long, Exercise>> { emptyMap() }

/**
 * UX-FB-47: o nome de um exercício dentro de uma lista ou ficha, em até duas linhas. O leitor de tela continua lendo o nome
 * inteiro, que também aparece ao abrir o exercício.
 */
@Composable
fun ExerciseNameText(name: String, modifier: Modifier = Modifier, style: TextStyle = MaterialTheme.typography.titleMedium) =
    Text(name, modifier, style = style, maxLines = 2, overflow = TextOverflow.Ellipsis)

/** Título e, embaixo, o que diferencia a variação: "Remada cavalinho com apoio de peito" e "Aberta · Semipronada · Máquina de anilhas". */
@Composable
internal fun ExerciseTitle(exercise: Exercise, modifier: Modifier = Modifier, style: TextStyle = MaterialTheme.typography.titleMedium, isHeading: Boolean = false) =
    TitleAndDetails(exercise.title, exercise.variationLabel(), modifier, style, isHeading)

/**
 * O exercício como ficou registrado. O nome gravado só dá lugar ao título curto quando ainda é o do exercício de origem; sem
 * ele, ou depois de renomeado, aparece como foi gravado.
 */
@Composable
internal fun ExerciseTitle(recordedName: String, exerciseId: Long?, modifier: Modifier = Modifier, style: TextStyle = MaterialTheme.typography.titleMedium,
    isHeading: Boolean = false) {
    val source = LocalExercises.current[exerciseId]?.takeIf { it.name == recordedName }
    TitleAndDetails(source?.title ?: recordedName, source?.variationLabel().orEmpty(), modifier, style, isHeading)
}

/** No treino, equipamento e execução são os do momento em que ele foi feito. */
@Composable
internal fun ExerciseTitle(exercise: SessionExercise, modifier: Modifier = Modifier, style: TextStyle = MaterialTheme.typography.titleMedium, isHeading: Boolean = false) {
    val (title, details) = exercise.titleAndDetails()
    TitleAndDetails(title, details, modifier, style, isHeading)
}

/**
 * Nomes dos cartões do Início, na ordem recebida: só o título. Os detalhes entram apenas quando dois exercícios do mesmo
 * cartão ficariam com o mesmo nome.
 */
@Composable
internal fun cardTitles(exercises: List<Exercise>): List<String> = withoutRepeats(exercises.map { it.title to it.variationLabel() })

@Composable
internal fun recordedCardTitles(exercises: List<SessionExercise>): List<String> = withoutRepeats(exercises.map { it.titleAndDetails() })

internal fun withoutRepeats(names: List<Pair<String, String>>): List<String> {
    val repeated = names.groupingBy { it.first }.eachCount()
    return names.map { (title, details) -> if (repeated.getValue(title) > 1 && details.isNotEmpty()) "$title · $details" else title }
}

/** O exercício de origem, enquanto ainda tem o nome gravado no treino. */
@Composable
internal fun SessionExercise.source(): Exercise? = LocalExercises.current[exerciseId]?.takeIf { it.name == name }

@Composable
private fun SessionExercise.titleAndDetails(): Pair<String, String> {
    val source = source()
    return (source?.title ?: name) to source?.let { variationLabel(it.traits, equipment, isUnilateral, isAlternating) }.orEmpty()
}

/** UX-FB-52: um exercício do treino em andamento. [details] é o resumo ou, com [showsAll], os detalhes completos e sem corte. */
internal data class SessionTitle(val title: String, val details: String, val allDetails: String, val showsAll: Boolean = false)

@Composable
internal fun sessionTitles(exercises: List<SessionExercise>): List<SessionTitle> = distinctDetails(exercises.map { exercise ->
    val (title, all) = exercise.titleAndDetails()
    SessionTitle(title, exercise.source()?.let { exercise.shortParts(it.traits) }.orEmpty().map { stringResource(it) }.joinToString(" · "), all)
})

/** Dois exercícios que o resumo deixaria iguais mostram os detalhes completos, se eles os diferenciam. */
internal fun distinctDetails(titles: List<SessionTitle>): List<SessionTitle> {
    val same = titles.groupBy { it.title to it.details }
    return titles.map { item ->
        if (same.getValue(item.title to item.details).distinctBy { it.allDetails }.size > 1) item.copy(details = item.allDetails, showsAll = true) else item
    }
}

@Composable
private fun TitleAndDetails(title: String, details: String, modifier: Modifier, style: TextStyle, isHeading: Boolean) = Column(modifier) {
    ExerciseNameText(title, if (isHeading) Modifier.semantics { heading() } else Modifier, style)
    if (details.isNotEmpty()) Text(details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
