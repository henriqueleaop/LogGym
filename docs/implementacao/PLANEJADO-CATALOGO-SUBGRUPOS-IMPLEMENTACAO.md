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

## Exclusão de grupos em uso

Segundo ajuste pedido pelo Rhuan (RF-252 e RF-253). Substitui a recusa descrita acima: a exclusão passa a ser sempre possível, com os impactos na tela antes.

- **Regra:** `MuscleHierarchy.without`, usada pelo aviso, pela gravação e pelo formulário do exercício. Detalhes em [subgrupos musculares](../decisoes/subgrupos-musculares.md).
- **Gravação:** `previewDeletion` monta os impactos, e `delete` os recalcula na mesma transação. Se forem diferentes dos confirmados, nada é alterado. Depois reclassifica `exercises`, `session_exercises` e `session_planned_exercises` e confere se não sobrou referência antes de apagar.
- **Formulário aberto:** um grupo excluído em "Gerenciar grupos" sai do formulário pela mesma regra, sem perder o que foi digitado.
- **Sem impacto em:** esquema do Room (v12), formato do backup (v12), catálogo, metas, séries e volume dos treinos.
- **Verificado:** `testDebugUnitTest` com 607 testes, 0 falhas e 1 ignorado (gerador de demonstração); lint com 0 erros e 24 avisos; suíte instrumentada completa no emulador API 37 de 320 dp, em duas partes, com 296 testes (158 + 138) aprovados. Os fluxos novos também passaram com tema escuro e fonte 1,6.
- **Pesos:** 2.160 combinações de fatores conferidas; excluir o subgrupo não muda a contagem de nenhum grupo ou subgrupo que continua existindo.
- **Dois backups reais:** em banco temporário, um subgrupo e um grupo foram criados, marcados nos exercícios e excluídos. Os totais por grupo, treinos, séries, planos e metas ficaram iguais, e o backup gerado depois reabriu.
- **Mutações:** 11 de 11 detectadas, na regra dos pesos, na revalidação, na reclassificação do planejado, na conferência final, no aviso e no formulário.

## Integração da 0.9.2

A primeira CI do [PR #10](https://github.com/henriqueleaop/LogGym/pull/10) falhou nos instrumentados. A suíte repetida com a tela dela (320×640, densidade 1) teve uma falha em 296 testes: `PlanExerciseTransferTest` rolava a lista em pixels fixos e tirava o destino da área visível. As distâncias passaram para dp, e a classe foi aprovada nas densidades 1 e 2,25. O app não mudou.

## Pendências

- CI com API 35, que depende de push autorizado.
- TalkBack em aparelho físico.
- Revisão da classificação muscular por profissional de educação física.
- Homologação item a item: houve [aprovação geral](../homologacao/HOMOLOGACAO-PLANEJADO-CATALOGO-SUBGRUPOS.md) do Rhuan em 24/12/2026.
