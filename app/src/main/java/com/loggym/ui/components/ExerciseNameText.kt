package com.loggym.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow

/**
 * UX-FB-47: o nome de um exercício dentro de uma lista ou ficha, em até duas linhas. O leitor de tela continua lendo o nome
 * inteiro, que também aparece ao abrir o exercício.
 */
@Composable
fun ExerciseNameText(name: String, modifier: Modifier = Modifier, style: TextStyle = MaterialTheme.typography.titleMedium) =
    Text(name, modifier, style = style, maxLines = 2, overflow = TextOverflow.Ellipsis)
