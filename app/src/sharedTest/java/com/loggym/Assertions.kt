package com.loggym

import org.junit.Assert.assertTrue

/**
 * Exige que [block] falhe com o tipo [T] e, se informada, com [message] na mensagem. Conferir só `isFailure`
 * deixaria o teste passar com qualquer erro, inclusive um alheio à regra verificada. É inline para aceitar `suspend`.
 */
internal inline fun <reified T : Throwable> assertRejects(message: String? = null, block: () -> Unit): T {
    val error = runCatching(block).exceptionOrNull()
        ?: throw AssertionError("Deveria falhar com ${T::class.java.simpleName}")
    if (error !is T) throw AssertionError("Esperava ${T::class.java.simpleName}, mas ocorreu $error", error)
    if (message != null) assertTrue("Mensagem inesperada: ${error.message}", error.message.orEmpty().contains(message))
    return error
}

/** Mensagem padrão de `require` sem texto próprio. */
internal const val FAILED_REQUIREMENT = "Failed requirement."
