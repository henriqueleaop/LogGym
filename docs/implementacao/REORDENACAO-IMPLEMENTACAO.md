# Implementação: reordenação de exercícios e ajustes de interface

Registro de 22/12/2026. Branch `feature/reordenacao-exercicios`, sobre `origin/main` em `f29f4a5` (0.9.0). [Decisão](../decisoes/reordenacao-exercicios.md).

## Alterações

- `ui/components`: `ExerciseDragHandle` (novo), `ExerciseReorderState`, `ExerciseReorderSupport` e subtítulo em `AdaptiveActionHeader`.
- `ui/plans/PlanEditorScreen`: total de séries e toque longo.
- `ui/session`: `SessionReorderLayout` (novo), `SessionExerciseBlock` e `SessionScreen`.
- Sem mudança em Room, DataStore, backup, catálogo ou na gravação da ordem.

## Verificação automática

Windows 11, em 22/12/2026.

| Verificação | Resultado |
| --- | --- |
| `assembleDebug`, `lintDebug`, `assembleDebugAndroidTest` | Aprovados; lint com 0 erros, 25 avisos e 3 dicas |
| `testDebugUnitTest` | 545 testes, 0 falhas, 0 erros, 1 ignorado (gerador de demonstração) |
| Suíte instrumentada completa | 253 testes, 0 falhas (137 + 116), em dois emuladores temporários API 37 de 320×640 dp |

O teste principal leva o último de 20 exercícios até o primeiro lugar e confere a posição sob o dedo a cada quadro, inclusive com a rolagem automática.

## Mutações

Cada regra foi quebrada de propósito, detectada por um teste e restaurada:

- plano sem toque longo;
- total de séries contando exercícios;
- movimento medido dentro do item;
- topo da lista cortado pela área visível;
- posição calculada com uma ordem ainda não desenhada;
- movimento além do limite descartado;
- contenção trocada entre plano e treino;
- grupo recolhido sem âncora no dedo;
- altura da área não mantida;
- acomodação sem o ponto de partida.

A quinta passou despercebida na primeira rodada. O teste foi reforçado para conferir cada quadro da rolagem e passou a detectá-la.

## Capturas

Plano e treino revisados em 320 dp (claro com fonte 1 e 1,6) e 411 dp (escuro), mais o treino em 320 dp escuro com fonte 1,6. A revisão levou a dois ajustes: uma sombra que aparecia dentro do card ao iniciar o arraste e a alça colada na borda do destaque. As capturas não são versionadas.

## Pendências

- [Homologação](../homologacao/HOMOLOGACAO-REORDENACAO.md) em aparelho físico, inclusive vibração e TalkBack.
- API 35 só é coberta pela CI, que depende de push autorizado.
