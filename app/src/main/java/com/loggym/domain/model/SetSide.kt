package com.loggym.domain.model

/** Lado de uma série unilateral. A ordem natural de execução é esquerda → direita. */
enum class SetSide {
    LEFT, RIGHT;

    val other: SetSide get() = if (this == LEFT) RIGHT else LEFT
}
