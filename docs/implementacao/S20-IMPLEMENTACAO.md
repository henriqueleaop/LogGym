# S20: implementação e verificação

Registro de 20/12/2026. Branch `feature/S20-release-0.8.1` (antes `feature/S20-anotacoes-cores-divisoes`), criada de `origin/main` em `413e473` (0.8.0, CI verde). Contrato: [S20](../decisoes/S20-anotacoes-cores-divisoes.md). Push, PR e merge foram autorizados depois da verificação local.

## Commits

1. Backlog: registra UX-FB-24 a 26 e retira RF-135, 136 e 139.
2. Reordenação das divisões com animação, destaque e rolagem (UX-FB-26).
3. Caderninho de anotações e alça alinhada (UX-FB-24).
4. Teste do caderninho só para leitura fora da edição do histórico.
5. Cor em RGB (Room v10 e backup v9), paleta nova e cor personalizada (UX-FB-25).
6. Ajuste da alça (pontos alinhados) e do Salvar do caderninho com fonte grande, achados nas capturas.
7. Seletor de cor acima do teclado e por cima ao recriar a tela, achados nas capturas.
8. Teste da primeira cor livre em divisões novas e de modelo.
9. Documentação.
10. Ajustes da homologação: contador alinhado, rótulo "Hexadecimal" e círculo da cor abrindo a edição.
11. Registro da homologação.
12. Duas polias com volume × 2 e catálogo v4 (RF-220).
13. Versão 0.8.1.
14. Rótulo "Tempo (seg.)", para caber em uma linha em tela estreita.
15. Documentação das duas polias e da versão.

## Ambiente

Windows 11, JDK do Android Studio, Gradle pelo wrapper. Emulador próprio API 37 (`emulator-5560`, AVD de teste) com tela 320×640 dp, como a CI. O emulador do usuário (`emulator-5554`) não foi usado. A CI usa API 35 e ainda não rodou esta branch.

## Resultados

| Verificação | Resultado |
| --- | --- |
| `gradlew.bat assembleDebug testDebugUnitTest lintDebug assembleDebugAndroidTest` (versão final) | Aprovado. JVM: 490 testes, nenhuma falha, 1 ignorado (`DemoBackupGenerator`). Lint: nenhum erro; 24 avisos, a mesma contagem da S19 |
| `connectedDebugAndroidTest` (versão final) | 220 testes, nenhuma falha, nenhum ignorado |

Depois dos ajustes da homologação, tudo foi repetido: JVM com 490 testes, nenhuma falha e 1 ignorado; lint sem erros, com 24 avisos; e os 220 testes instrumentados sem falha. Essa última rodada usou `am instrument` em um AVD temporário (API 37, 320×640 dp). `UnilateralAndCatalogFlowTest` confere o toque no círculo e o rótulo, e `ExerciseNotebookFlowTest` confere o alinhamento do contador.

Na versão final da 0.8.1, com as duas polias e o rótulo "Tempo (seg.)", tudo foi repetido: JVM com 493 testes, nenhuma falha e 1 ignorado; lint sem erros, com 24 avisos; e 222 testes instrumentados sem falha, divididos em dois AVDs temporários iguais ao anterior (118 e 104).

As três falhas por tempo esgotado registradas na S19 neste emulador (`PlanReorderFreeExerciseAndDraftSyncTest` e `RestFeedbackAndNavbarTest`) não ocorreram nas execuções completas da S20.

## Matriz de verificação

| Critério | Teste ou evidência | Camada |
| --- | --- | --- |
| Destaque da divisão só depois de gravar; falha e evento velho sem destaque | `PlanEditorViewModelTest` "mover divisao avisa a nova posicao so depois de gravar" | JVM |
| Divisão movida para fora da tela: rola, destaca, destaque some, ordem gravada | `PlanWorkoutMoveFeedbackTest` | Emulador |
| Anotações anteriores: só concluídos, mesmo exercício, sem vazias, antes do treino aberto, ordem e páginas | `ExerciseHistoryRepositoryTest` (2 testes novos) | JVM e aparelho |
| Folha: carregar, mais páginas, erro e nova tentativa, resposta atrasada descartada | `ExerciseNotesLoaderTest` | JVM |
| Histórico: caderninho abre fora da edição e não grava | `HistoryViewModelTest.detailSavesNoteAndAddsSetsOnlyInEditMode` | JVM |
| Treino e histórico sem texto abaixo do nome, ícone com e sem anotação, folha, pontos da alça na borda da série 1 | `ExerciseNotebookFlowTest` (3 testes) | Emulador |
| Migração 9→10: índice, automática pela posição, pela divisão de origem, pelo nome e sem divisão | `SessionMigrationTest.migration9To10KeepsTheDisplayedWorkoutColors`; migrações 1→10 | JVM e aparelho |
| Backup v9 com RGB obrigatório, v2–v8 com índice ou nulo, rejeições com motivo | `BackupValidationTest.colorIsRgbFromV9AndPaletteIndexBefore` | JVM e aparelho |
| Importar v8 dá o mesmo resultado que a migração e reexporta v9 | `BackupEngineTest.v8BackupColorsBecomeTheRgbTheyShowed`, demais testes de formatos antigos | JVM e aparelho |
| Primeira cor livre em divisão nova e de modelo; troca vale para os treinos; cor inválida recusada | `SessionRepositoryTest.newWorkoutsGetTheFirstFreePaletteColor`, `changingWorkoutColorUpdatesItsSessions` | JVM e aparelho |
| Regra antiga congelada, código hexadecimal, contraste ≥ 3:1 nos dois temas, variante escura só das cores antigas | `TrainingDayDetailsTest`, `LogGymIdentityTest` | JVM |
| Sem "Automática", 24 cores e "+" em 5 colunas, cor atual marcada, código inválido, Cancelar, Salvar, recriação da tela, reabrir | `UnilateralAndCatalogFlowTest.pencilEditsWorkoutNameAndColorTogether` | Emulador |
| Interface com teclado, temas, fontes e paisagem | Capturas abaixo | Emulador |
| Duas polias × 2 sem acumular; uma polia inalterada | `SetVolumeTest`, `SessionRepositoryTest.variationVolumeMatchesBetweenSqlAndKotlinAndFollowsTheExercise` (Kotlin e SQL) | JVM e aparelho |
| Lista exata das dez variações, todas bilaterais | `SeedDataTest` | JVM |
| Treinos já feitos corrigidos ao abrir o app, com cargas, séries e identidades iguais; repetir não muda nada | `NativeCatalogSyncTest` "treinos feitos em duas polias dobram e em uma polia continuam iguais" | JVM |
| Backup v8 com catálogo v3 aceito e corrigido; personalizado com "polia" intocado; ida e volta no v9 | `BackupEngineTest.v8BackupCorrectsPairedCablesVolumeAndKeepsRecordedValues`, `BackupFormatTest` (assinaturas v1 a v3 fixadas) | JVM e aparelho |
| "Duas polias" na biblioteca e na edição, com a dica da carga | `UnilateralAndCatalogFlowTest.pairedCablesAreShownAndCanBeChosenForCustomExercises` | Emulador |
| TalkBack real | Sem evidência própria; a [homologação humana](../homologacao/HOMOLOGACAO-S20.md) foi aprovada sem detalhar itens | Aparelho |

## Mutações

Cada regra nova foi quebrada no código, uma por vez, os testes da área foram executados e o código foi restaurado.

| Regra quebrada | Resultado |
| --- | --- |
| Destaque da divisão antes de gravar | Detectada |
| Consulta de anotações sem exigir treino concluído | Detectada |
| Regra antiga da automática deslocada em uma posição | Detectada (11 falhas) |
| Código hexadecimal aceitando 5 dígitos | Detectada |
| Importação de v2–v8 sem converter as cores | Detectada |
| Ícone da alça centralizado | **Não detectada** na primeira rodada (a asserção media a área de toque); o ícone ganhou marcação própria e a falha passou a ser detectada |
| Seletor de cor composto antes de "Editar divisão" | Detectada |
| SQL sem duas polias | Detectada (paridade, histórico e backup) |
| Assinatura do catálogo v3 calculada com "duas polias" | Detectada |
| `SetVolume` sem duas polias | Detectada |
| Puxada frontal marcada como duas polias | Detectada |

## Capturas

Feitas no emulador com um teste temporário, não versionado: tema claro e escuro, fonte do sistema 1×, 1,3× e 2×, e paisagem. Cobrem o cabeçalho do exercício, a folha do caderninho, a divisão movida, "Editar divisão" e "Cor personalizada" com o teclado aberto.

Defeitos achados e corrigidos:
- os pontos da alça ficavam 7 dp à direita da série 1;
- com fonte 2×, o Salvar do caderninho era espremido;
- com o teclado aberto, o seletor de cor subia para baixo da barra de status e escondia o código e os botões.

Limitações:
- Na fonte 2×, com três ícones no cabeçalho, o nome do exercício quebra em várias linhas, sem corte.
- A paisagem foi capturada antes da correção do teclado. A recaptura não foi possível porque o emulador deixou de girar. A preservação do estado ao recriar a tela é coberta pelo teste do seletor.

## Pendências

- Conferência, pelo responsável, dos três ajustes pedidos na [homologação](../homologacao/HOMOLOGACAO-S20.md).
- Homologação das [duas polias](../homologacao/HOMOLOGACAO-S20.md#duas-polias-081).
- A versão 0.8.1 foi autorizada. Push, PR e merge também, pelo Rhuan em 20/12/2026, com merge depois da CI verde. A release é publicada manualmente por ele.
- O tempo da migração 9→10 em base grande não foi medido. A conversão faz uma leitura por tabela e uma atualização por registro, dentro da transação da migração.
