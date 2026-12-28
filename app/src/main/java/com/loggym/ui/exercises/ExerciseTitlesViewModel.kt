package com.loggym.ui.exercises

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.loggym.domain.model.Exercise
import com.loggym.domain.repository.ExerciseRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** Uma vez por navegação: títulos e detalhes dos exercícios para as telas que só têm o nome gravado. Sem eles, vale o nome. */
@HiltViewModel
class ExerciseTitlesViewModel @Inject constructor(repository: ExerciseRepository) : ViewModel() {
    val exercises: StateFlow<Map<Long, Exercise>> = repository.observeAll().map { all -> all.associateBy { it.id } }.catch { emit(emptyMap()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())
}
