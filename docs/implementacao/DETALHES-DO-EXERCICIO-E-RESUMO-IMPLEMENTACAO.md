# Implementação: subgrupos, máquinas, observações e resumo do treino

Registro de 26/12/2026. UX-FB-42, na branch `feature/UX-FB-30-exercicios-pai-e-variacoes`. [Decisão](../decisoes/detalhes-do-exercicio-e-resumo.md).

## Alterações

- **Dados:** Room v15 com `exercise_base_notes`, backup v15 e catálogo v7. Os detalhes da máquina são valores novos de `equipment`.
- **Regras:** `Equipment.family` reúne as máquinas em uma opção. `VariationOptions` mantém os detalhes ao trocar o tipo. `SetVolume` e o SQL de `SessionDao` contam os dois lados das máquinas independentes.
- **Telas:** `EquipmentChoice`, comum à folha e ao cadastro; `ChoiceChip`, com a opção marcada em destaque; observação na tela do pai, na folha, no cadastro e no treino; `SessionSummaryScreen` no lugar do cartão do Início.

## Correção: o app fechava ao iniciar o descanso

Concluir uma série logo depois de abrir o treino podia fechar o app (`ForegroundServiceDidNotStartInTimeException`). O defeito é anterior a esta entrega.

- **Causa:** a tela confere o descanso a cada segundo. Se conferia com o estado anterior à gravação, encerrava o descanso recém-iniciado e parava o serviço antes de ele se apresentar ao Android.
- **Correção:** a tela só encerra o descanso que já viu, e o serviço para a si mesmo com o número do último início. O Android ignora a parada se houver outro início na fila.
- **Primeira tentativa:** um sinal de "iniciando" ainda falhou uma vez no teste de estresse e foi trocado pela solução acima.

## Verificação automática

Windows 11, em 26/12/2026.

| Verificação | Resultado |
| --- | --- |
| `assembleDebug`, `lintDebug`, `assembleDebugAndroidTest` | Aprovados; lint com 0 erros e 27 avisos |
| `testDebugUnitTest` | 767 testes, 0 falhas, 2 ignorados (geradores de demonstração e de carga) |
| Suíte instrumentada | 357 de 357 em cada tamanho |
| Início e parada do descanso em sequência | 6 repetições seguidas em 320 dp, sem fechar o app |

Emuladores com API 37, sem janela, um em 411 dp e outro em 320×640 dp. A CI usa API 35 e não rodou nesta branch.

**Falhas nas rodadas anteriores**

- Três testes de grupos supunham Bíceps sem subgrupos ou criavam um grupo "Oblíquos", agora nativo. As expectativas foram atualizadas.
- Um teste novo tocava em um item fora da área visível em 320 dp; passou a usar a busca.
- No emulador de 411 dp, com janela, `explanationsAndColumnsOpenAndCloseWithTheSameTap` falhou e o Android do emulador reiniciou pelo próprio vigia (watchdog). Sem janela, a suíte passou inteira.
- `HomeViewModelTest`, da ordem dos treinos, falhou uma vez: o teste lia o valor durante um recarregamento. Passou a conferir o estado que esperou.

**Mutações:** cinco regras quebradas de propósito, todas detectadas: volume com lados independentes, detalhes da máquina ao trocar o tipo, observação de pai excluído, treino parcial sem comparação e descanso ainda não visto pela tela.

## Uso com a massa de testes

| Verificação | Resultado |
| --- | --- |
| Atualizar por cima da versão v14, com 202 treinos | As 13 tabelas de dados com o mesmo conteúdo, exceto a classificação por subgrupo de 16 dos 25 exercícios |
| Exportar na v14 e importar na v15 | 202 treinos e 2.949 séries, iguais ao banco atualizado nas 11 tabelas comparadas |
| Importar arquivos v12 e v13 | 84 treinos e 1.288 séries; 201 treinos e 2.945 séries |
| Encerrar o app no meio de uma importação | Dados anteriores mantidos |

Telas revistas: folha, lista de equipamentos, cadastro e resumo em 411 dp claro; folha e resumo em 411 dp escuro com fonte 1,3× e em 320 dp escuro com fonte 2×; resumo com recorde em 320 dp claro.

## Ícone de ordenação e tela de cadastro

Complemento de 26/12/2026, na mesma branch. Não muda dados, backup nem regras.

- **Início:** `SortMenu` ganhou o modo só com ícone. As Estatísticas continuam com o texto.
- **Cadastro:** as linhas das Configurações passaram a componentes comuns, em `FormRows`. O formulário usa essas linhas, e os grupos musculares são escolhidos em uma janela. A folha de variação usa os mesmos campos de participação.

| Verificação, em 26/12/2026 | Resultado |
| --- | --- |
| `assembleDebug`, `lintDebug`, `assembleDebugAndroidTest` | Aprovados; lint com 0 erros e 27 avisos |
| `testDebugUnitTest` | 767 testes, 0 falhas, 2 ignorados |
| Suíte instrumentada, 411 dp e 320×640 dp, API 37 | 356 de 357 em cada tamanho. A falha era do teste novo, que media o desenho do ícone, e não a área de toque |
| Depois da correção do teste | Ordem, músculos e catálogo repetidos: 19 de 19 em cada tamanho. A suíte inteira não foi repetida |
| Mutações | Duas, detectadas: lista de equipamentos sem "Não informado" e grupo que não marca |

- **Telas revistas:** 411 dp escuro, 411 dp claro com fonte 1,3× e 320 dp escuro com fonte 2×.
- **Falhas de ferramenta:** o Gradle travou uma vez em um laço interno, e o lint falhou uma vez por erro próprio. As duas execuções passaram ao repetir, sem mudança relacionada no código.

## Folha em duas etapas e período das Estatísticas

Complemento de 27/12/2026, na mesma branch. Não muda dados, backup nem regras de cálculo.

- **Folha:** a etapa fica em `VariationSelection`, junto do resto da escolha. `LogGymSheet` ganhou o voltar entre etapas, e `InfoSwitchRow` é a chave com a explicação no "i".
- **Meta:** `TargetFields` é o mesmo na folha e na janela de editar a meta. O padrão vem primeiro, e os ajustes de 15 s ficam ao lado do descanso.
- **Período:** `PeriodMenu` substituiu três conjuntos de botões: Músculos, Plano e evolução do exercício.

| Verificação, em 27/12/2026 | Resultado |
| --- | --- |
| `assembleDebug`, `lintDebug`, `assembleDebugAndroidTest` | Aprovados; lint com 0 erros e 27 avisos |
| `testDebugUnitTest` | 768 testes, 0 falhas, 2 ignorados |
| Suíte instrumentada, API 37 | 357 de 357 em 320×640 dp; 356 de 357 em 411 dp. O teste da falha tocava no "i", e não na chave ao lado |
| Depois da correção do teste | `UnilateralAndCatalogFlowTest` repetida: 13 de 13 em cada tamanho. A suíte inteira não foi repetida |
| Mutações | Duas, detectadas: voltar da meta saindo da folha e "Trocar variação" que não fecha |

- **Falha isolada:** em uma rodada parcial, com o lint em paralelo, `libraryUsesSharedCreationAndPreservesQueryAfterCancelSaveAndRecreation` excedeu o tempo de espera. Passou nas rodadas seguintes, sem mudança.
- **Telas revistas:** 411 dp escuro, 411 dp claro com fonte 1,3× e 320 dp com fontes 1,3× (claro) e 2× (escuro).

## Catálogo v8, fila, Limpar histórico, planos prontos, meta e pegada

Complemento de 27/12/2026 (UX-FB-42 e UX-FB-43), na mesma branch. Muda o catálogo; não muda o Room (v15) nem o backup (v15).

- **Catálogo:** 288 variações oferecidas em 35 exercícios pai. `NativeCatalogSync` e `ExerciseBaseConversion` levam os abdominais antigos ao pai único, ao atualizar e ao importar.
- **Pegada:** `VariationDetail` divide o tipo em movimento e opção só na apresentação. `VariationOptions.movements` alimenta a folha e o cadastro.
- **Meta:** `ExerciseTargetSheet`, comum à escolha e à edição no plano. `TargetForm.suggested` traz o padrão marcado.
- **Limpar histórico:** `SessionRepository.clearHistory`, que pausa o backup automático completo antes de apagar.
- **Boas-vindas e planos prontos:** `PlanTemplateChoice`, comum às duas telas.

| Verificação, em 27/12/2026 | Resultado |
| --- | --- |
| `assembleDebug`, `lintDebug`, `assembleDebugAndroidTest` | Aprovados; lint com 0 erros e 27 avisos |
| `testDebugUnitTest` | 781 testes, 0 falhas, 3 ignorados (geradores de demonstração, carga e massa manual) |
| Suíte instrumentada, 320×640 dp e 411 dp | 363 de 365 em cada tamanho. As duas falhas eram dos testes novos ou adaptados desta rodada |
| Classes com as duas falhas, corrigidas | 16 de 16 em cada tamanho |

- **As duas falhas:** um teste esperava 10 repetições fixas, e o app mantém o máximo da faixa; o outro procurava "Máquina" entre os equipamentos da Remada baixa. Só os testes mudaram, então a suíte inteira não foi repetida.
- **Mutações:** sete regras quebradas de propósito, todas detectadas: fila sem a data, abdominais sem conversão, backup automático sem pausa, contagem do que foi apagado, pegada ao trocar de variação, faixa invertida e padrão da meta.
- **Uso:** atualização por cima da versão anterior com 202 treinos e 2.960 séries iguais; limpeza e nova importação; importação da massa manual, com 47 treinos.
- **Telas revistas:** 411 dp escuro, 320 dp claro com fonte 1,3× e 320 dp escuro com fonte 2×.
- **Ambiente:** emuladores com API 37. A CI usa API 35.

## Folha do exercício, estatísticas completas e alinhamento dos campos

Complemento de 27/12/2026, na mesma branch. Não muda o Room, o backup nem as chaves do catálogo.

- **Telas:** `ExerciseDetailsSheet` e `UserNoteDialog` na tela do exercício pai; `ExerciseHistoryHost` leva à `ExerciseHistoryRoute`, que já existia.
- **Campos:** `SupportedField` em todos os textos abaixo de um campo; `FieldAlignmentTest` recusa `supportingText`.
- **Ordem:** `sortedByLabel`, com as regras do português, em pegadas e equipamentos.
- **Correção junto:** com fonte 1,3× em 320 dp, os nomes das abas do histórico apareciam cortados.

| Verificação, em 27/12/2026 | Resultado |
| --- | --- |
| `assembleDebug`, `assembleDebugAndroidTest`, `lintDebug` | Aprovados; lint com 0 erros e 27 avisos |
| `testDebugUnitTest` | 785 testes, 0 falhas, 3 ignorados (geradores) |
| Suíte instrumentada, 320×640 dp e 411 dp | 365 de 365 em cada tamanho |
| Três classes afetadas, com a versão final | 18 de 18 em cada tamanho |

- O lint falhou uma vez por erro interno da ferramenta, ao rodar junto com os testes de unidade. Sozinho, passou.
- Depois da suíte completa entraram um ajuste no fechamento da observação e testes. Por isso as classes afetadas foram repetidas.
- **Mutações:** três regras quebradas de propósito, todas detectadas: volta da observação aos detalhes, ordem alfabética com acentos e texto de apoio com recuo.

## Ajustes das metas, dos ícones e das listas

Complemento de 27/12/2026, na mesma branch, sem impacto em dados.

- **Meta:** a largura mínima passou da caixinha para o texto, que fica no meio.
- **Criar dentro de uma lista:** "+" e linha divisória no menu de variações da escolha e em Exercício pai, onde a opção fica fora da rolagem.
- **Equipamento:** `sortedByEquipment` mantém juntos os pares de halteres e de polias.

| Verificação, em 27/12/2026 | Resultado |
| --- | --- |
| `lintDebug` | 0 erros e 27 avisos |
| `testDebugUnitTest` | 786 testes, 0 falhas, 3 ignorados (geradores) |
| Suíte instrumentada, 320×640 dp e 411 dp | 364 de 365 em cada tamanho; a falha era do próprio teste, em `OnboardingPlanCreationFlowTest` |
| A classe corrigida, repetida | Aprovada nos dois tamanhos |

O teste procurava "Dois halteres" entre os pesos livres, mas nessa tela ele já está nos sugeridos. A ordem do par é conferida em `AlphabeticalTest`.

## Limites

- TalkBack, aparelho físico e revisão da classificação por profissional de educação física estão no [roteiro](../homologacao/HOMOLOGACAO-DETALHES-DO-EXERCICIO-E-RESUMO.md).
- Quem já treina em uma máquina e passa a informar o detalhe começa um histórico novo. O anterior continua em "Máquina".
