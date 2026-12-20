# Sprint 18 — execução por lado, catálogo e reordenação

Implementada em 20/12/2026 na branch `claude/refinamentos-treino-catalogo`, a partir de `e3d912a` (S17). [Contrato](../decisoes/S18-refinamentos-treino-catalogo.md). Aprovação geral do responsável em 20/12/2026: [roteiro](../homologacao/HOMOLOGACAO-S18.md).

## Verificação

Ambiente: Windows 11, emulador próprio com API 37 e banco isolado.

| Verificação | Resultado |
| --- | --- |
| `gradlew assembleDebug assembleDebugAndroidTest` | Aprovado |
| `gradlew testDebugUnitTest` | 431 testes, nenhuma falha, 1 ignorado (gerador de demonstração) |
| `gradlew lintDebug` | 0 erros, 24 avisos, 3 sugestões |
| `adb shell am instrument -w com.loggym.test/com.loggym.HiltTestRunner` | 171 testes, nenhuma falha |
| Tema, fonte e largura | `UnilateralAndCatalogFlowTest` e `SessionSetTilesTest` (12 testes) repetidos sem falha em claro e escuro, fonte 1, 1,3 e 1,5, e larguras de 320, 360 e 411 dp |
| Regras quebradas de propósito | 27, todas detectadas. Duas não tinham teste (carga indo para séries anteriores; descanso com outra série cronometrada) e ganharam |
| Encerramento do processo (`kill -9`) | Aprovado no descanso entre lados e no normal |

Capturas conferidas: 18 telas em quatro combinações de tema, fonte e largura. Os arquivos, nunca versionados, foram excluídos após a aprovação; `UnilateralAndCatalogFlowTest` os gera de novo.

### Problemas achados e corrigidos na verificação

- Alvos dos ícones da biblioteca com 40 dp, agora 48 dp.
- Salvar habilitado na meta com valor inválido.
- Família aberta no fim da lista deixava as variações fora da tela.
- Nova busca na biblioteca mantinha a rolagem anterior e escondia o começo do resultado.
- "Limpar" quebrava letra por letra na folha da série com fonte 1,5×.
- O teclado cobria Salvar na janela de meta.

### Ajustes após o primeiro uso

Pedidos na [seção G da decisão](../decisoes/S18-refinamentos-treino-catalogo.md#g--ajustes-após-o-primeiro-uso). Os números acima já incluem estes testes.

- **Tempo do treino:** `completionDialogFreezesTheTimeThatIsSaved` confere no app que o tempo do aviso fica parado e é o gravado. `SessionViewModelTest` cobre retomar, e `SessionRepositoryTest`, o limite no horário atual.
- **Botão de adicionar série:** posição e altura comparadas com o bloco em 320 e 360 dp, fontes 1, 1,5 e 2.
- **Divisões:** `pencilEditsWorkoutNameAndColorTogether` confere a cor sem clique, a paleta 5 × 4 e a gravação conjunta.
- **Paleta:** contraste mínimo de 3:1 e cores sem repetição nos dois temas.

### Falhas da CI no PR #2

O emulador da CI usa Android 15, tela de 320 × 640 dp e navegação de três botões. Três testes falharam nele, em duas execuções:

- `SessionSetTilesTest`: o botão de adicionar caía fora da janela do teste, que não rolava como a lista do treino.
- `UnilateralAndCatalogFlowTest`: o teste rolava uma distância fixa e depois esperava, sem rolar, um resultado abaixo da área visível.
- `HistoryInsightsFlowTest`: o toque no exercício buscado não abria os detalhes. A falha não se repetiu no Android 17. A causa provável é o teclado, que no Android 15 muda a posição dos itens. O teste passou a fechá-lo antes do toque.

Os dois primeiros foram reproduzidos localmente com a mesma tela e a mesma navegação. Neles o app se comportava corretamente, e a correção ficou nos testes.

No Android 17 com essa tela, outros três testes falham por tocar em itens sem rolar ou logo após um aviso: dois de `PlanReorderFreeExerciseAndDraftSyncTest` e um de `RestFeedbackAndNavbarTest`. Eles passam na CI e não foram alterados.

## Matriz V01–V20

| ID | Situação | Evidência |
| --- | --- | --- |
| V01 | Automatizado | `SessionReorderAndSummaryTest` (lista longa, autoscroll, exercício à vista), `ExerciseReorderStateTest` (cancelar, soltar no lugar), `SessionRepositoryTest` (séries e descanso preservados) |
| V02 | Automatizado | `SessionViewModelTest` (recusa e falha ao gravar), `SessionGesturesAndActionsTest`, `UnilateralAndCatalogFlowTest` (ação acessível), `PlanReorderFreeExerciseAndDraftSyncTest` |
| V03 | Automatizado | `SeedDataTest`, `ExerciseFilterTest`, `UnilateralAndCatalogFlowTest` |
| V04 | Automatizado | `SeedDataTest` (assinaturas v1/v2), `NativeCatalogSyncTest`, `BackupEngineTest` |
| V05 | Automatizado | `RootNavigationTest`, `UnilateralAndCatalogFlowTest` |
| V06 | Automatizado | `ExerciseEditorViewModelTest`, `ExerciseLibraryViewModelTest`, `SessionRepositoryTest` (histórico após excluir), `UnilateralAndCatalogFlowTest` |
| V07 | Automatizado | `UnilateralAndCatalogFlowTest`, `PlanEditorViewModelTest` |
| V08 | Automatizado + captura | `TargetFormTest`, `UnilateralAndCatalogFlowTest` |
| V09 | Automatizado + captura | `SessionSetTilesTest` (320 e 360 dp, fonte 1, 1,5 e 2) |
| V10 | Automatizado | `SessionRepositoryTest`, `UnilateralAndCatalogFlowTest` |
| V11 | Automatizado | `SessionRepositoryTest` (toque repetido, D primeiro), `SessionViewModelTest` (conclusão automática) |
| V12 | Automatizado | `SessionRepositoryTest`, com relógio fixo |
| V13 | Automatizado | `SessionRepositoryTest`, `SessionViewModelTest`, `SessionHistoryAndStatisticsFlowTest` |
| V14 | Automatizado | `SessionRepositoryTest`, `UnilateralAndCatalogFlowTest` (aviso ao finalizar) |
| V15 | Automatizado + manual, **parcial** | `SessionRepositoryTest` (reabrir o banco), recriação da tela e `kill -9` no emulador. Faltam tela bloqueada e aparelho físico |
| V16 | Automatizado | `SetTimerTest`, `SessionRepositoryTest`, `TimedExerciseFlowTest` |
| V17 | Automatizado | `SessionMigrationTest` (v7 → v8 e cadeia completa) |
| V18 | Automatizado | `BackupEngineTest` (rascunho com um lado confirmado, importação v6), `BackupValidationTest` |
| V19 | Automatizado + captura, **parcial** | Capturas e semântica testada. Falta conferência com TalkBack |
| V20 | Automatizado | Suíte instrumentada completa |

As séries de capturas "antes" existentes são da S17 e não cobrem todas as telas alteradas.

## Teste de encerramento (V15)

Com descanso entre lados de 60 s e normal de 90 s, o processo foi encerrado logo após cada confirmação. Ao reabrir:

| Descanso | Antes | Depois | Estado |
| --- | --- | --- | --- |
| Entre lados | 0:58 | 0:37 | E confirmado, D pendente, cargas iguais, nenhuma série nova contada |
| Normal | 1:28 | 1:07 | Série concluída uma vez; lado confirmado da outra série mantido |

## Pendências

- Conferência com TalkBack e com a tela bloqueada em aparelho físico.
- Revisão técnica do catálogo por profissional.
- Versão e release dependem de autorização.
