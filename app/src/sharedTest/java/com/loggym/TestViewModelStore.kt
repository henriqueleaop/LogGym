package com.loggym

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.job
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout

/**
 * Retém instâncias já construídas de [ViewModel] em um [ViewModelStore] real,
 * permitindo que `viewModelScope` e `onCleared()` executem o ciclo de vida padrão nos testes.
 */
class TestViewModelStore {
    private val store = ViewModelStore()
    private val jobs = mutableListOf<Job>()
    private var nextKey = 0

    fun <T : ViewModel> retain(model: T): T {
        jobs += model.viewModelScope.coroutineContext.job
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <R : ViewModel> create(modelClass: Class<R>): R = model as R
        }
        return ViewModelProvider(store, factory)["test-vm-${nextKey++}", model.javaClass]
    }

    fun clear() = store.clear()

    /**
     * Também espera o que foi cancelado terminar: uma conta em outra thread ainda devolve o resultado ao Main, que o teste JVM desfaz em seguida.
     * Não chame na thread principal do aparelho: ela ficaria parada esperando por si mesma.
     */
    fun clearAndJoin() {
        clear()
        runBlocking { withTimeout(5_000) { jobs.joinAll() } }
    }
}
