# Implementação: reordenação de exercícios e ajustes de interface

Registro de 22/12/2026. Branch `feature/reordenacao-exercicios`, sobre `origin/main` em `f29f4a5` (0.9.0). [Decisão](../decisoes/reordenacao-exercicios.md).

## Alterações

- `ui/components`: `ExerciseDragHandle` (novo), `ExerciseReorderState`, `ExerciseReorderSupport` e subtítulo em `AdaptiveActionHeader`.
- `ui/plans/PlanEditorScreen`: total de séries e toque longo.
- `ui/session`: `SessionExerciseBlock` e `SessionScreen`. O recolhimento dos cards, usado na primeira versão, foi removido.
- Sem mudança em Room, DataStore, backup, catálogo ou na gravação da ordem.

## Verificação automática

Windows 11, em 22/12/2026.

| Verificação | Resultado |
| --- | --- |
| `assembleDebug`, `lintDebug`, `assembleDebugAndroidTest` | Aprovados; lint com 0 erros, 24 avisos e 3 dicas |
| `testDebugUnitTest` | 540 testes, 0 falhas, 0 erros, 1 ignorado (gerador de demonstração) |
| Suíte instrumentada completa | 254 testes: 253 aprovados e 1 falha (138 + 116), em dois emuladores temporários API 37 de 320×640 dp |

A falha foi em `UnilateralAndCatalogFlowTest.planMenuEditsTheCustomExerciseAndTheRowEditsTheTarget`, intermitente e sem relação com o arraste: o teste seguia antes de o app voltar do editor ao plano. A espera foi corrigida; depois disso o teste passou 6 vezes seguidas e a classe inteira (10 testes) passou. A suíte completa não foi repetida após essa correção, que só altera o teste.

O teste principal leva o último de 20 exercícios até o primeiro lugar e confere a posição sob o dedo a cada quadro, inclusive com a rolagem automática. Também confere que a lista não muda de tamanho ao pegar o exercício.

## Mutações

Cada regra foi quebrada de propósito, detectada por um teste e restaurada.

Comuns às duas versões, verificadas na primeira:

- plano sem toque longo;
- total de séries contando exercícios;
- movimento medido dentro do item;
- topo da lista cortado pela área visível;
- movimento além do limite descartado;
- contenção trocada entre plano e treino.

Refeitas ou novas na versão atual:

- posição calculada com uma ordem ainda não desenhada;
- séries recolhendo durante o arraste;
- lista sem rolar até o destino ao soltar.

A última passou despercebida na primeira rodada e ganhou um teste próprio.

## Capturas

Plano revisado em 320 dp claro com fonte 1 e 1,6, e em 411 dp escuro. Treino revisado, na versão atual, em 411 dp claro e em 320 dp escuro com fonte 1,6. A revisão levou o destino a surgir já no lugar novo, em vez de cruzar com o vizinho. As capturas não são versionadas.

## Pendências

- [Homologação](../homologacao/HOMOLOGACAO-REORDENACAO.md) em aparelho físico, inclusive vibração e TalkBack.
- API 35 só é coberta pela CI, que depende de push autorizado.
