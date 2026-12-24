# Implementação: treino planejado, catálogo e subgrupos

Registro de 24/12/2026. Branch `feature/UX-FB-33-35-catalogo-subgrupos-planejado`, sobre `8177a1d` (semana e divisões, ainda não integrada). Decisões sobre o [treino planejado](../decisoes/treino-planejado.md), o [catálogo e a busca](../decisoes/catalogo-e-busca.md) e os [subgrupos](../decisoes/subgrupos-musculares.md).

## Alterações

- **Treino planejado:** tabela `session_planned_exercises`, `session_exercises.planned_id` e `session_sets.completed_at`; gravação em `SessionRepositoryImpl`. Nenhuma tela mostra esses dados ainda.
- **Subgrupos:** `MuscleHierarchy` no domínio, `custom_muscle_groups.parent_key`, cadastro em `MuscleGroupsScreen` e seleção no exercício, na biblioteca e no histórico.
- **Catálogo v5:** 421 variações na biblioteca e 234 retiradas; `NativeCatalogSync` retira só o que não tem uso.
- **Busca:** `ExerciseSearch`, usada na biblioteca, no plano, no treino e no histórico.
- **Dados:** Room v12 com migração 11→12; backup v12, com importação v2–v12. Versão do app sem mudança.

## Verificação automática

Windows 11, em 24/12/2026.

| Verificação | Resultado |
| --- | --- |
| `assembleDebug`, `lintDebug`, `assembleDebugAndroidTest` | Aprovados; lint com 0 erros e 25 avisos |
| `testDebugUnitTest` | 598 testes, 0 falhas, 0 erros, 1 ignorado (gerador de demonstração) |
| Suíte instrumentada completa | 289 testes (155 + 134), em dois emuladores temporários API 37 de 320×640 dp: 288 aprovados e 1 falha, corrigida no teste |

A falha foi em `SessionScreenTest.backFlushesAndResumeRestoresDraftThenDiscardRequiresConfirmation`. O toque simulado em "Salvar" às vezes caía fora do botão, que ainda subia com o teclado. A folha continuava aberta com o valor digitado, e o teste saía da tela por trás dela, o que uma pessoa não consegue fazer. Só o teste mudou: passou 20 vezes seguidas, e a classe inteira passou depois. A suíte inteira não foi repetida, porque o código do app não mudou.


## Backups reais

Os dois arquivos completos fornecidos pelo Rhuan foram importados em um banco temporário e comparados antes e depois. Eles não estão no repositório.

- Planos, divisões, treinos, exercícios feitos, séries e personalizados: idênticos, campo a campo.
- Totais dos 14 grupos musculares: idênticos.
- Exercícios nativos retirados que estavam em uso: nenhum perdido. Nativos editados mantidos.
- Exportar em v12 e restaurar: mesmo conteúdo.

## Mutações

Cada regra foi quebrada de propósito em uma cópia do código e detectada por um teste:

- busca pelo meio da palavra, sem ordem de relevância e com erro de digitação aceito sempre;
- exercício retirado apagado mesmo planejado e retirado voltando a ser inserido;
- nome novo aplicado a um backup antigo;
- grupo somando os subgrupos em vez de usar o maior;
- terceiro nível de grupo aceito no backup;
- exercício feito sem ligação com o previsto;
- backup com planejado de outro treino.

A do erro de digitação só foi detectada depois de reforçar o teste. Outra, que mudava na consulta a hora de uma série regravada, não foi detectada: o repositório já ignora a série que não mudou de estado, então o resultado é o mesmo. O comportamento é conferido em `PlannedWorkoutTest`.

## Capturas

Busca, cadastro de subgrupo, editor do exercício, lista de grupos e filtros, em 320 dp claro e escuro com fonte 1, em 320 dp com fonte 1,6 e em 411 dp claro e escuro. Nenhum texto cortado nos controles novos. As capturas não são versionadas.

## Exclusão com subgrupos

Ajuste pedido pelo Rhuan no teste da primeira versão (RF-252). `MuscleGroupRepository.delete` recebe os subgrupos confirmados e, em uma transação, exclui todos ou nenhum. Se a lista ou o uso mudar com o aviso aberto, ele é refeito.

- **Verificado:** `testDebugUnitTest` com 600 testes, 0 falhas e 1 ignorado; lint com 0 erros; no emulador API 37 de 320 dp, `ExerciseMusclesFlowTest` e `MuscleGroupRepositoryTest`, 14 testes aprovados, e o fluxo novo também com fonte 1,6. O restante da suíte instrumentada não foi repetido.
- **Mutações detectadas:** olhar só o uso do grupo principal e ignorar a lista confirmada.
- **Teste instável corrigido:** `PlanEditorViewModelTest`, no caso de mover exercício repetido, falhava às vezes. O teste não observava o estado da tela, que podia recarregar entre duas ações. Com a CPU carregada, isso ocorreu em 4.935 de 31.950 leituras; com um observador, como na tela aberta, em nenhuma de 371.229. O app não mudou.

## Pendências

- CI com API 35, que depende de push autorizado.
- TalkBack em aparelho físico.
- Revisão da classificação muscular por profissional de educação física.
- [Homologação do responsável](../homologacao/HOMOLOGACAO-PLANEJADO-CATALOGO-SUBGRUPOS.md).
