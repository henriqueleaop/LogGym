package com.loggym.domain.logic

import java.text.Collator
import java.util.Locale

/**
 * UX-FB-61: a ordem alfabética do app inteiro, a do português: acentos e maiúsculas não deslocam o nome, como fariam no SQL e no
 * `sortedBy`. Um comparador novo por uso, porque um [Collator] não pode ser dividido entre threads.
 */
fun alphabetical(): Comparator<String> = Collator.getInstance(Locale.forLanguageTag("pt-BR")).let { collator -> Comparator { a, b -> collator.compare(a, b) } }

fun <T> Iterable<T>.sortedByLabel(label: (T) -> String): List<T> = map { it to label(it) }.sortedWith(compareBy(alphabetical()) { it.second }).map { it.first }
