# S21: implementação e verificação

Registro de 21/12/2026. Branch local `feature/S21-exercicios-grupos-backup`, sobre `origin/main` em `33776fa` (0.8.1, CI verde). Contrato: [S21](../decisoes/S21-exercicios-grupos-backup.md). Sem push, PR, merge, mudança de versão ou release.

## Commits

1. Quatro commits de backlog que registram UX-FB-27 a 30, feitos antes desta sprint.
2. Cabeçalho e corte do seletor de período (UX-FB-28).
3. Tipo do arquivo de backup, manual e automático (UX-FB-27).
4. Edição de nativos, grupos personalizados e fatores, com Room v11 e backup v10 (UX-FB-21, 22 e 23).
5. Ajustes de fonte grande e teclado achados nas capturas, com o teste de fluxo.
6. Teste do fluxo inicial atualizado para a RF-223.
7. Documentação.

Os itens 21, 22 e 23 estão em um único commit porque dividem a mesma coluna, a mesma migração e a mesma versão do backup.

## Ambiente

Windows 11, JDK do Android Studio, Gradle pelo wrapper. Dois emuladores próprios e temporários, API 37, tela 320×640 dp. O emulador do responsável não foi usado. A CI usa API 35 e ainda não rodou esta branch.

## Resultados

| Verificação | Resultado |
| --- | --- |
| Base 0.8.1, antes das mudanças | JVM: 493 testes, nenhuma falha, 1 ignorado. Instrumentados: 222, nenhuma falha. Lint: nenhum erro, 24 avisos |
| `assembleDebug testDebugUnitTest lintDebug assembleDebugAndroidTest` | Aprovado. JVM: 535 testes, nenhuma falha, 1 ignorado (`DemoBackupGenerator`). Lint: nenhum erro, 25 avisos |
| Suíte instrumentada completa | 250 testes em dois emuladores (134 e 116): 249 aprovados e 1 falha, corrigida e aprovada em nova execução isolada |

O aviso de lint a mais sugere um recurso de plural para "Use até %1$d caracteres.", cujo número é sempre 60. Não foi alterado.

A falha era do teste `OnboardingPlanCreationFlowTest`, que ainda exigia nativo sem "Editar" (RF-18, substituída pela RF-223). A expectativa foi atualizada; o código do aplicativo não mudou depois da suíte completa, que por isso não foi repetida inteira.

**Histórico em base grande** (2.000 treinos, 12.000 exercícios e 48.000 séries, emulador, compilação de depuração): a leitura dos exercícios levou de 0,4 a 1,0 s e o filtro por grupo, cerca de 20 ms (106 ms na primeira vez), fora da thread da interface. O teste foi temporário e não está no repositório.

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

- [Homologação](../homologacao/HOMOLOGACAO-S21.md) pelo responsável, com Google Drive, Gemini ou ChatGPT, TalkBack e aparelho físico.
- CI em API 35, que depende de push autorizado.
- Homologações abertas da [S19](../homologacao/HOMOLOGACAO-S19.md) e das [duas polias](../homologacao/HOMOLOGACAO-S20.md#duas-polias-081).
