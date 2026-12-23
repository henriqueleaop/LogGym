# S21: implementação e verificação

Registro de 21/12/2026. Branch local `feature/S21-exercicios-grupos-backup`, sobre `origin/main` em `33776fa` (0.8.1, CI verde). Contrato: [S21](../decisoes/S21-exercicios-grupos-backup.md). A versão 0.9.0 e o push foram autorizados pelo Rhuan em 21/12/2026. PR e merge foram autorizados por ele na mesma data, depois da homologação.

## Commits

1. Quatro commits de backlog que registram UX-FB-27 a 30, feitos antes desta sprint.
2. Cabeçalho e corte do seletor de período (UX-FB-28).
3. Tipo do arquivo de backup, manual e automático (UX-FB-27).
4. Edição de nativos, grupos personalizados e fatores, com Room v11 e backup v10 (UX-FB-21, 22 e 23).
5. Ajustes de fonte grande e teclado achados nas capturas, com o teste de fluxo.
6. Teste do fluxo inicial atualizado para a RF-223.
7. Documentação dos cinco primeiros itens.
8. Repetições no outro lado (UX-FB-29).
9. Botões da folha da série com fonte grande.
10. Espera do teste de grupos.
11. Texto da opção e versão 0.9.0.
12. Documentação do UX-FB-29 e da versão.

Os itens 21, 22 e 23 estão em um único commit porque dividem a mesma coluna, a mesma migração e a mesma versão do backup.

## Ambiente

Windows 11, JDK do Android Studio, Gradle pelo wrapper. Dois emuladores próprios e temporários, API 37, tela 320×640 dp. O emulador do responsável não foi usado. A CI usa API 35.

## Resultados

| Verificação | Resultado |
| --- | --- |
| Base 0.8.1, antes das mudanças | JVM: 493 testes, nenhuma falha, 1 ignorado. Instrumentados: 222, nenhuma falha. Lint: nenhum erro, 24 avisos |
| `assembleDebug testDebugUnitTest lintDebug assembleDebugAndroidTest` | Aprovado. JVM: 535 testes, nenhuma falha, 1 ignorado (`DemoBackupGenerator`). Lint: nenhum erro, 25 avisos |
| Suíte instrumentada completa | 250 testes em dois emuladores (134 e 116): 249 aprovados e 1 falha, corrigida e aprovada em nova execução isolada |

O aviso de lint a mais sugere um recurso de plural para "Use até %1$d caracteres.", cujo número é sempre 60. Não foi alterado.

A falha era do teste `OnboardingPlanCreationFlowTest`, que ainda exigia nativo sem "Editar" (RF-18, substituída pela RF-223). A expectativa foi atualizada; o código do aplicativo não mudou depois da suíte completa, que por isso não foi repetida inteira.

**Histórico em base grande** (2.000 treinos, 12.000 exercícios e 48.000 séries, emulador, compilação de depuração): a leitura dos exercícios levou de 0,4 a 1,0 s e o filtro por grupo, cerca de 20 ms (106 ms na primeira vez), fora da thread da interface. O teste foi temporário e não está no repositório.

### Com o UX-FB-29

| Verificação | Resultado |
| --- | --- |
| `assembleDebug testDebugUnitTest lintDebug assembleDebugAndroidTest` | Aprovado. JVM: 538 testes, nenhuma falha, 1 ignorado. Lint: nenhum erro, 25 avisos |
| Suíte instrumentada completa, antes da troca do texto da opção e da versão | 252 testes em dois emuladores (136 e 116): 251 aprovados e 1 falha intermitente de espera em `ExerciseMusclesFlowTest`. O Voltar era enviado antes de o teclado sair. Corrigido o teste, passaram 8 de 8 repetições |

Depois da troca do texto e da versão 0.9.0, a linha do Gradle foi repetida com o mesmo resultado, e os 21 testes instrumentados de unilateral, grupos, blocos da série e fluxo inicial passaram.

- **Critérios:** `SessionRepositoryTest.confirmingASideCopiesTheRepsOnlyWhenAskedAndOnlyToThePendingSideOfTheSet` cobre mesma série, lado confirmado, carga preservada, ordem inversa, zero, vazio, sem opção e tempo. A falha no meio da gravação é coberta por `failingToConfirmASideChangesNothing`; o toque rápido e o salvar, por `SessionViewModelTest`; a tela, por `UnilateralAndCatalogFlowTest.confirmingASideCanFillTheRepsOfTheOther`.
- **Mutações:** 7 de 7 detectadas: copiar para lado confirmado; copiar vazio; copiar sem a opção; opção não repassada; repetições perdidas com carga inválida no outro lado; opção sempre ligada; opção visível no segundo lado.
- **Capturas:** 320 dp com fontes 1 e 2 e 411 dp com 1,3, claro e escuro. Corrigido um defeito anterior: "Salvar" e "Confirmar" quebravam no meio da palavra com fonte 2.

## Matriz de aceite

"Pendente" indica o que só a homologação ou a CI podem comprovar.

| ID | Evidência | Situação |
| --- | --- | --- |
| V01 Seletor de período | `HistoryRangeDialogTest`; `HistoryInsightsFlowTest`; `HistoryFilterTest` | Coberto em 320, 360 e 411 dp, fontes de 1 a 2, claro e escuro |
| V02 Tipo no manual | `BackupSettingsTest`, `BackupRepositoryTest`, `BackupFormatTest` | Coberto |
| V03 Tipo no automático | `AutoBackupPersistenceTest`, `AutoBackupRulesTest`, `AutoBackupManagerTest`, `AutoBackupPublisherTest`, `AutoBackupScreenTest` | Coberto |
| V04 SAF e falhas | `SafDestinationTest`, `AutoBackupPublisherTest`, testes da S19 | Coberto com destinos simulados. Pendente: Drive real e leitura do `.txt` pelo Gemini ou ChatGPT |
| V05 Criar e renomear grupos | `MuscleGroupRepositoryTest`, `MuscleGroupsViewModelTest`, `ExerciseMusclesFlowTest` | Coberto |
| V06 Grupo em uso | `MuscleGroupRepositoryTest` (inclui exclusão e associação simultâneas), `MuscleGroupsViewModelTest` | Coberto |
| V07 Filtros com personalizados | `ExerciseFilterTest`, `MuscleGroupLabelsTest`, `ExerciseMusclesFlowTest` | Coberto |
| V08 Editar nativo | `ExerciseRepositoryImplTest`, `ExerciseEditorViewModelTest`, `ExerciseMusclesFlowTest` | Coberto |
| V09 Convivência com o catálogo | `NativeCatalogSyncTest`, `ExerciseRepositoryImplTest`, `BackupEngineTest` | Coberto |
| V10 Fatores | `MuscleFactorsTest`, `ExerciseEditorViewModelTest` | Coberto |
| V11 Cálculo | `HistoryFilterTest` (3 × 0,5 = 1,5; tempo; zero e nulo), `SetVolumeTest`, `SessionRepositoryTest` (paridade do volume entre Kotlin e SQL) | Coberto. O fator não tem versão em SQL |
| V12 Histórico retroativo | `HistoryFilterTest`, `MuscleGroupRepositoryTest`, `HistoryInsightsFlowTest` | Coberto |
| V13 Edição durante o treino | `MuscleGroupRepositoryTest.editingANativeDuringTheSessionKeepsValuesAndStopsOnlyItsTimer`, `SessionRepositoryTest` | Coberto |
| V14 Migração | `SessionMigrationTest` (1→11 e 10→11), na JVM e no aparelho | Coberto |
| V15 Backup | `BackupEngineTest`, `BackupValidationTest`, `BackupFormatTest` (assinaturas v1 a v4 fixadas) | Coberto |
| V16 Contadores de alteração | `BackupRevisionTest`, `NativeCatalogSyncTest` | Coberto |
| V17 Interface | Capturas abaixo; alvos de 48 dp conferidos em teste | Coberto no emulador. Pendente: TalkBack e aparelho físico |

## Mutações

Cada regra foi quebrada no código, os testes da área foram executados e o código foi restaurado. As 26 quebras foram detectadas. As 25 da JVM rodaram em três lotes, e cada falha foi associada à sua regra pelo teste e pela mensagem.

| Área | Regras quebradas |
| --- | --- |
| Seletor de período | Data espremida em coluna estreita |
| Tipo do backup | Estado antigo sem o campo virar `.txt`; troca sem republicar; arquivo único trocando o tipo sem o novo arquivo; extensão errada aceita; nome temporário do `.txt`; extensões repetidas |
| Nativos | Sincronização ignorando os campos alterados; nome do catálogo já ocupado; restaurar com nome ocupado; mudança só de fator marcando a classificação; cronômetro não encerrado |
| Grupos | Excluir em uso; associar arquivado; nome igual ao de um nativo; classificação não gravada ao excluir exercício; desfazer exclusão de treino com grupo inexistente |
| Fatores | Histórico sem multiplicar; fator zero contando; fator acima de 1 aceito e salvo; sugestão apagando escolha |
| Dados | Principal na conversão; contador do cadastro sem os grupos; importação da v9 sem converter; nativo diferente do catálogo; grupo desconhecido no arquivo |

## Capturas

Feitas nos emuladores e não versionadas: 320, 360 e 411 dp, fontes 1, 1,3 e 2, claro e escuro, com teclado aberto no formulário. Cobrem grupos, formulário, biblioteca, filtro do histórico, seletor de período e as telas de backup.

Defeitos achados e corrigidos:

- título "Planos" quebrado letra a letra em 320 dp com fonte 2, por causa do botão de grupos;
- "Cancelar" quebrado no diálogo com fonte 2;
- espaço vazio acima do teclado no formulário;
- erro da participação escondido atrás do teclado.

Limitação: com fonte 2 em 320 dp, a escolha do tipo no diálogo de exportação só aparece ao rolar o texto.

## Pendências

- A [homologação](../homologacao/HOMOLOGACAO-S21.md) foi aprovada pelo Rhuan em 21/12/2026, sem detalhar itens.
- A [CI em API 35](https://github.com/henriqueleaop/LogGym/actions/runs/50949430432), acionada nesta branch, foi aprovada no commit `5fd252a`.
- A homologação da [S19](../homologacao/HOMOLOGACAO-S19.md) foi concluída em 21/12/2026. Segue aberta a das [duas polias](../homologacao/HOMOLOGACAO-S20.md#duas-polias-081).
