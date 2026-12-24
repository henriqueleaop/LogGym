# Implementação: início da semana e exercícios entre divisões

Registro de 24/12/2026. Branch `feature/UX-FB-31-32-semana-e-divisoes`, sobre `origin/main` em `6396936` (0.9.1). Decisões sobre a [semana](../decisoes/inicio-da-semana.md) e as [divisões](../decisoes/exercicio-entre-divisoes.md).

## Alterações

- **Semana:** `WeekStart` em `UserSettings`; preferência em `DataStoreUserPreferencesRepository`; dia recebido por `HistoryFilter`, `ActivityStatistics`, `TrainingMonthCalendar` e `RangeDialog`; opções em `SettingsScreen`.
- **Backup v11:** campo `weekStart` nas preferências do cabeçalho, em `BackupFormat`, `BackupEngine` e `BackupRevisionMapping`.
- **Mover:** `PlanRepository.moveExerciseToWorkout` e três operações em `PlanDao`; ação, diálogo e aviso em `PlanEditorViewModel`.
- **Arraste:** `ExerciseTransferState` (novo), `ExerciseReorderState`, `ExerciseReorderSupport`, `ExerciseDragHandle` e `PlanEditorScreen`.
- Sem mudança no esquema do Room, no catálogo ou na versão do app.

## Verificação automática

Windows 11, em 24/12/2026.

| Verificação | Resultado |
| --- | --- |
| `assembleDebug`, `lintDebug`, `assembleDebugAndroidTest` | Aprovados; lint com 0 erros, 24 avisos e 3 dicas |
| `testDebugUnitTest` | 564 testes, 0 falhas, 0 erros, 1 ignorado (gerador de demonstração) |
| Suíte instrumentada completa | 271 testes (144 + 127), em dois emuladores temporários API 37 de 320×640 dp: 267 aprovados e 4 falhas de uma mesma causa, corrigida no teste. Repetidos, os 4 passaram |

As quatro falhas foram em `BackupRestoreNavigationTest`: a nova seção das Configurações empurrou "Usar valores do último treino" para fora da tela pequena, e o teste tocava na opção sem rolar. Só o teste mudou; os cinco casos da classe foram repetidos e passaram. A suíte inteira não foi repetida depois disso nem depois da troca da linha pela animação.

`PlanReorderFreeExerciseAndDraftSyncTest` arrastava o exercício para além da própria divisão e esperava que ele parasse no limite do card. Com a UX-FB-32, isso o levaria à divisão seguinte. O teste agora arrasta até a última linha.

## Mutações

Cada regra foi quebrada de propósito, detectada por um teste e restaurada:

- origem sem renumerar as posições;
- exercício repetido aceito no destino;
- divisão de outro plano aceita;
- ordem da origem sem voltar quando o exercício sai do card;
- posição de destino sem considerar a metade da linha (na primeira versão);
- volta à divisão de origem sem margem;
- divisão fora da tela recebendo o exercício;
- aviso de repetido ausente;
- semana com domingo como padrão;
- restauração ignorando o dia do arquivo;
- "Esta semana" ignorando o dia escolhido.

## Capturas

Configurações, calendário, efeito ao segurar, arraste para divisão com exercícios, vazia e indisponível, aviso e menu, revisados em 411 dp claro e em 320 dp escuro com fonte 1,6. Depois do ajuste da linha, o arraste foi revisto em 320 dp claro e escuro com fonte 1. As capturas não são versionadas.

Essa revisão foi da primeira versão, com linha de inserção. A animação que a substituiu foi revista em 320 dp claro e 411 dp escuro, com fonte 1.

Com fonte 1,6 em 320 dp, dois testes do arraste não encontram o destino, porque a lista rola antes de o dedo chegar a ele. Eles valem para fonte 1, como na CI. A tela foi conferida nessa condição pelas capturas.

## Animação no destino

Depois do primeiro teste do Rhuan, a linha de inserção deu lugar à animação da reordenação.

- **Verificado:** `PlanExerciseTransferTest` tem 10 casos. Um deles confere quadro a quadro que nada salta ao abrir, trocar de posição, mudar de ideia no meio do caminho, soltar e fechar, e que o card de baixo não é coberto. Também foram repetidas as classes de tela com arraste no plano e no treino: `PlanReorderFreeExerciseAndDraftSyncTest`, `PlanWorkoutMoveFeedbackTest`, `SessionReorderAndSummaryTest`, `SessionGesturesAndActionsTest`, `ExerciseNotebookFlowTest` e `UnilateralAndCatalogFlowTest`.
- **Defeito encontrado:** em 411 dp, com o exercício parado na borda da última divisão, ela abria e fechava sem parar. A causa era o deslize recomeçar um quadro atrasado quando já havia outro em andamento. Corrigido no deslize, que é o mesmo da reordenação, e com folga na saída da divisão.
- **Mutações detectadas:** origem empurrada sem recalcular o deslocamento, troca sem folga, saída da divisão sem folga, card sem crescer com os vizinhos e deslize recomeçando do zero.

## Pendências

- Vibração e leitura pelo TalkBack em aparelho físico.
- CI com API 35, que depende de push autorizado.
- [Homologação do responsável](../homologacao/HOMOLOGACAO-SEMANA-DIVISOES.md): aprovada em 24/12/2026.
