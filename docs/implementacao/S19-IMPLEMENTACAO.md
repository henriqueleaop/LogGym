# S19: implementação e verificação

Registro de 20/12/2026. Branch `feature/S19-backup-automatico`, criada de `origin/main` em `7bbf9c7` (0.7.0, CI verde). Contrato: [S19](../decisoes/S19-backup-automatico.md). Nada foi enviado ao GitHub.

## Commits

1. Room v9: contadores de alteração por gatilhos e migração 8→9.
2. Backup v8 com o som do descanso; recuperação única.
3. Gravação no destino com revisão exata e reparo de interrupções.
4. Agendamento, trabalhos e pausa após restaurar.
5. Telas de Ajustes e do backup automático.
6. Teste da troca para intervalos (lacuna achada na mutação).
7. Leitura automática sem segurar as gravações do treino (problema achado na medição).
8. Descrição dos intervalos com plural (aviso do lint).
9. Documentação.
10. Remoção da conclusão automática.

## Ambiente

Windows 11, JDK do Android Studio, Gradle 9.8 pelo wrapper. Emulador próprio API 37 (`emulator-5560`, AVD de teste), configurado como a CI: tela 320×640, densidade 160 e navegação por três botões. O emulador do usuário (`emulator-5554`) não foi usado. A CI usa API 35.

## Resultados

| Verificação | Resultado |
| --- | --- |
| `gradlew.bat assembleDebug testDebugUnitTest lintDebug assembleDebugAndroidTest` | Aprovado. JVM: 489 testes, nenhuma falha, 1 ignorado (`DemoBackupGenerator`). Lint: nenhum erro; 24 avisos e 3 dicas, todos anteriores à S19 |
| `connectedDebugAndroidTest` (antes da correção da leitura) | 207 testes, 3 falhas |
| `connectedDebugAndroidTest` (após a correção da leitura) | 209 testes, as mesmas 3 falhas |
| Testes de backup e persistência no emulador, com o APK final (8 classes, inclusive `AutoBackupScreenTest`, `AutoBackupPublisherTest`, `BackupRevisionTest` e `SessionMigrationTest`) | 74 testes, nenhuma falha |

As 3 falhas instrumentadas são as mesmas que já ocorriam neste emulador antes da S19, em telas sem relação com o backup: `PlanReorderFreeExerciseAndDraftSyncTest` (2) e `RestFeedbackAndNavbarTest` (1), todas por tempo esgotado. Elas passam na CI (API 35). Não foram alteradas.

## Matriz de verificação

| Critério | Teste ou evidência | Camada |
| --- | --- | --- |
| B01 Desligado por padrão, sem agendamento nem gravação | `AutoBackupRulesTest.startsDisabledWithoutDestination`, `AutoBackupManagerTest.disabledInstallationSchedulesNothing`, `AutoBackupPublisherTest.nothingIsWrittenWhileDisabledUpToDateOrWithoutDestination` | JVM, SQLite |
| B02 Toda origem de alteração conta, uma vez, e o que não muda não conta | `BackupRevisionTest` (cada tabela, `UPDATE` sem mudança, finalização, gatilhos recriados ao abrir) | JVM e aparelho |
| B03 Após treino só reage à finalização; treinos antigos não disparam ao ligar | `AutoBackupRulesTest`, `AutoBackupManagerTest.afterWorkoutReactsOnlyToFinishing` | JVM |
| B04 A cada alteração: agenda na primeira mudança e agrupa por pausa | `AutoBackupManagerTest.changesAreGroupedByAPauseButAlreadyDurableFromTheFirstOne` | JVM, tempo virtual |
| B05 Intervalos e troca de modo sem duplicar trabalhos | `AutoBackupManagerTest.periodicModeLeavesOnlyTheIntervalAndSwitchingReplacesSchedules`, `AutoBackupPersistenceTest.workCarriesConditionsAndSwitchesWithoutDuplicates` | JVM, `work-testing` |
| B06 Reconciliação repõe agendamento perdido sem regravar | `AutoBackupManagerTest.reopeningOrReconcilingRestoresALostScheduleWithoutResettingBackoff`; emulador: gravação com o app fechado e após reiniciar | JVM, emulador |
| B07 Rede e carregador só onde fazem sentido | `AutoBackupPersistenceTest`, `AutoBackupRulesTest.statusExplainsWhatIsMissing` | JVM |
| B08 Destino que não cria, não renomeia ou não trunca é recusado sem sobras | `SafDestinationTest` (provedor com falhas) | Robolectric |
| B09 Falha e queda em cada etapa preservam uma cópia íntegra | `AutoBackupPublisherTest`: falha tratada e morte do processo em cada operação da pasta, regravação interrompida, destino fora do ar, conteúdo devolvido diferente | JVM, SQLite |
| B10 Formatos v2–v8, som do descanso | `BackupFormatTest`, `BackupEngineTest`, `SessionMigrationTest` (1→9) | JVM e aparelho |
| B11 Restauração pausa, reversão retoma, interrupção é decidida pela recuperação | `AutoBackupPublisherTest.restoringPausesUntilConfirmedAndRollbackResumes`, `interruptedRestoreIsDecidedByTheRecovery`, `BackupRestoreNavigationTest.automaticBackupWaitsForConfirmationAfterRestoring` | JVM, emulador |
| B12 CSV | Removido do escopo | — |
| B13 Configuração local fora do arquivo; sucesso só após conferir | `AutoBackupPublisherTest.localConfigurationIsNeverExported`, `contentNotReturnedByTheDestinationIsNotSuccess`, `AutoBackupPersistenceTest` | JVM |
| B14 Treino em andamento não espera a captura | `AutoBackupPublisherTest.automaticCaptureNeverMakesAnEditWait`, `editsThatNeverStopPostponeInsteadOfBlocking`, `automaticCaptureDoesNotDisturbAnOpenEditor`; medição abaixo | JVM, emulador |
| B15 Pasta real com o seletor do sistema e reinício | Emulador, roteiro abaixo | Emulador |
| B15–B16 Drive, aparelho Samsung e consulta pelo GPT | [Homologação humana](../homologacao/HOMOLOGACAO-S19.md) concluída pelo Rhuan em 21/12/2026, sem detalhar itens | Aparelho |
| B17 Interface | `AutoBackupScreenTest` (seletor, cancelamento, opções, nome, substituição, confirmação, semântica e alvos ≥ 48 dp), capturas abaixo | Emulador |
| Revisão exata | `AutoBackupPublisherTest.changesSavedDuringPublicationStayPending` (mudança em cada etapa, pasta e arquivo), `preferenceChangedDuringPublicationStaysPending` | JVM |
| Trabalhos antigos | `AutoBackupPublisherTest.staleWorkNeverRecordsSuccessNorStartsAnotherFile` (desligar, trocar destino e restaurar parados em cada operação), `AutoBackupManagerTest.changeDuringPublicationAndStaleWorkBothLeadToANewOne` | JVM |
| Permissões persistentes | `SafDestinationTest` (concedida, devolvida, mantida em nova escolha que falha); emulador após reiniciar | Robolectric, emulador |

## Mutações

Cada regra nova foi quebrada no código, uma por vez, os testes da área foram executados e o código foi restaurado.

| Regra quebrada | Resultado |
| --- | --- |
| Registrar a revisão do fim da gravação, não a do arquivo | Detectada |
| Concluir sem conferir a época | Detectada |
| "Após treino" reagir a qualquer alteração | Detectada |
| Restauração não pedir confirmação | Detectada |
| Trocar destino sem invalidar trabalhos | Detectada |
| Retenção apagar além do limite | Detectada |
| Gatilho contar `UPDATE` sem mudança | Detectada |
| Intervalos manterem o envio por alteração | **Não detectada** na primeira rodada; ganhou asserção e passou a ser detectada |
| Nova alteração não reiniciar a espera | Detectada |
| Leitura otimista sem conferir a revisão | Detectada |
| Leitura automática segurar o mutex global | Detectada |

## Medição com base grande

Base de demonstração de 10 anos (1.427 treinos, 7.135 exercícios e 21.880 séries; arquivo de 9,5 MB), restaurada no emulador, com uma gravação no meio de cada captura (medição local, não versionada):

| Versão | Captura e validação | Espera da gravação feita durante a captura |
| --- | --- | --- |
| Primeira implementação (leitura com o mutex global) | 12,8 a 14,4 s | **1,8 a 2,9 s** |
| Final (leitura otimista) | 13,4 a 16,1 s, com a leitura refeita | 1 a 3 ms |

A primeira versão travaria o registro do treino no modo "a cada alteração". A correção está no commit 7 e nos testes de B14.

## Emulador: pasta real, app fechado e reinício

No app de depuração, com dados novos, pelo seletor do sistema (DocumentsUI):

1. Ligar sem destino abriu "Onde gravar?"; "Em uma pasta" abriu o seletor; a pasta `Documents/Backups` foi permitida e a automação ficou ligada, com "Ligado. Nenhum arquivo gravado ainda."
2. "Fazer backup agora" gravou `LogGym-backup.loggym` (273 KB) e mostrou "Arquivo gravado no destino" com a hora.
3. "A cada alteração", preferência alterada e processo encerrado (`am kill`): o arquivo foi regravado sem abrir o app, cerca de 3 min depois, com a cópia anterior datada ao lado.
4. Preferência alterada e aparelho reiniciado antes da gravação: depois do boot, sem abrir o app e sem escolher a pasta de novo, o arquivo foi regravado.
5. O APK de homologação (`com.loggym.homologs19`) instalou e abriu ao lado do app de depuração.

## Interface

Capturas no emulador em 320 dp: tela inicial da configuração, diálogo "Onde gravar?", estado gravado, seções Arquivo e Condições, tema escuro com fonte 2× (Ajustes e configuração), diálogo do nome com fonte 2× e paisagem, que manteve a posição da rolagem. Ajustes feitos depois das capturas: o interruptor passou a se chamar "Gravar automaticamente", para não repetir o título.

## Remoção da conclusão automática

Feita depois da entrega do backup, a pedido do Rhuan ([análise e contrato](../decisoes/S19-backup-automatico.md#remoção-da-conclusão-automática)), em um commit próprio.

- **Testes retirados:** 9 casos de `SessionViewModelTest` e 1 de `SettingsViewModelTest`, que só existiam para a conclusão automática.
- **Testes reescritos:** `SessionViewModelTest.savingAndLeavingOnlySaveValuesWithoutCompleting` (salvar e sair guardam valores sem concluir) e `clearWinsOverAnOlderSaveStillRunning`; `BackupEngineTest.automaticCompletionInTheFileIsIgnoredOnRestore` (arquivo com o campo ligado continua importável e não muda as preferências). O fluxo instrumentado virou `SaveHistoryAndClearFlowTest`: Salvar deixa a série pendente e só "Concluir série" conclui.
- **JVM** (`assembleDebug testDebugUnitTest lintDebug assembleDebugAndroidTest`): aprovado; 479 testes, nenhuma falha, 1 ignorado. Lint sem erros, com os mesmos 24 avisos.
- **Instrumentados** (emulador API 37, 320×640): 209 testes, 4 falhas. Três são as antigas. A quarta, `SessionScreenTest.timedSetAndIncompleteSetFinishWithWarningAndNullPreserved`, foi tempo esgotado do Compose; não usa a opção removida e passou 3 de 3 vezes isolada.
- **Mutação:** "Salvar" voltando a concluir a série foi detectado por `SaveHistoryAndClearFlowTest` (`expected:<0> but was:<1>`).
- **Tela real:** Ajustes mostra só "Usar valores do último treino" e "Som ao concluir descanso" em Preferências de treino.

## Acesso perdido por engano (27/12/2026)

Qualquer `SecurityException` do destino virava acesso perdido, que para o automático até a pessoa escolher o destino de novo. Agora `SafDocumentStore` confere antes se o Android ainda guarda a permissão: se guarda, é falha comum, com nova tentativa. `AutoBackupManager` também destrava, ao abrir o app, quem já tinha parado assim.

- **Testes:** JVM com 789 testes, 0 falhas e 3 ignorados (geradores); lint com 0 erros e 27 avisos. Em cada emulador (320×640 e 411 dp), 91 testes do pacote de backup e 16 das telas `AutoBackupScreenTest` e `BackupRestoreNavigationTest`, sem falhas. A suíte instrumentada completa não foi repetida.
- **Mutações:** voltar a tratar toda recusa como acesso perdido e retirar o destravamento foram detectados por `SafDestinationTest` e `AutoBackupManagerTest`.
- **Atualização do app no emulador, antes da correção:** pasta configurada na versão 15, APK com `versionCode` 16 instalado por cima e aparelho reiniciado. Destino, permissão e "Gravar automaticamente" continuaram. Desinstalar apaga os três.
- **Não reproduzido:** a recusa com o Google Drive real. Fica para H16 do [roteiro](../homologacao/HOMOLOGACAO-S19.md).

## Pendências

- Homologação humana: concluída pelo Rhuan em 21/12/2026, sem evidência própria de TalkBack e da consulta pelo GPT ([registro](../homologacao/HOMOLOGACAO-S19.md)).
- CI remota: não executada, porque não houve push.
- As 3 falhas instrumentadas antigas deste emulador continuam sem diagnóstico; elas passam na CI.
- Observação fora do escopo: o cabeçalho dos backups traz `appVersion` "0.1.0", valor antigo que não acompanha a versão do app. Não foi alterado.
