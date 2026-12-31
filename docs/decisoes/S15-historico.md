# S15 — Histórico 2.0: calendário, registro parcial e exclusão

Registro: 18/12/2026. Primeira entrega do roadmap S15–S20 aprovado pelo responsável, com implementação autorizada na branch `feature/S15-historico`. Push, PR e merge dependem de autorização própria (ver [TAREFAS](../projeto/TAREFAS.md#aprovação-e-integração-de-pull-requests)).

## Motivação

A lista do Histórico era uma sequência de cartões com quatro linhas empilhadas (divisão, plano, data e duração), sem agrupamento, sem métricas e sem ações. O detalhe mostrava um cartão por série. O roadmap pedia ainda um calendário de dias treinados, a exclusão de treinos e a marcação de registro parcial.

## Decisões

1. **Redação revista do RF-128.** Um treino concluído deixa de ser somente leitura. Passam a ser permitidos:
   - **excluir o treino inteiro** (RF-172);
   - **alternar o metadado de registro parcial** (RF-173);
   - **editar o treino** (RF-175): data, início e término, valores das séries, adicionar e remover séries.
   Rascunhos não são afetados por nenhuma dessas operações, que filtram `status = 'COMPLETED'` no SQL.
2. **Registro parcial (`sessions.is_partial`).**
   - Pode ser escolhido no diálogo de finalização, que só aparece quando há séries pendentes ou incompletas. O padrão é desligado e a escolha é reiniciada a cada abertura.
   - Pode ser alternado depois, pelo histórico (menu da linha, ações do TalkBack ou menu ⋮ do detalhe).
   - **Conta presença:** total de treinos, janelas de 7 e 30 dias, último treino, calendário e RF-170.
   - **Fica fora das métricas:** sai da duração média do RF-169. Volume, heatmap e comparações seguem a mesma regra nas próximas sprints.
   - O pré-preenchimento continua usando as séries reais.
3. **Lista navegada por mês (RF-171).**
   - O primeiro item é um calendário mensal (`TrainingMonthCalendar`), com a semana começando na segunda.
   - Marcação dos dias: dia com treino completo fica preenchido; dia em que todos os treinos são parciais fica só contornado; hoje tem contorno fino. O estado também é anunciado em texto ao TalkBack.
   - Só dias treinados são tocáveis, com alvo de 48 dp. Tocar filtra a lista; tocar de novo, ou no chip, limpa o filtro.
   - Navegação por setas ou arraste horizontal, restrita ao intervalo do mês do treino mais antigo até o mês atual. Tocar no título volta ao mês atual.
   - Abaixo do calendário vêm a contagem do mês ("12 treinos · 1 parcial") e linhas compactas com bloco de data, divisão e "Plano · 52 min · 18 séries · 4.250 kg".
   - Mês vazio oferece "Ir para o último treino". Mês e dia selecionado ficam no `SavedStateHandle`.
4. **Agregados por linha (`SessionDao.observeHistoryRows`).** Uma única consulta calcula, por sessão, o número de exercícios, as séries concluídas e o volume (`Σ carga × reps` de `WEIGHT_REPS` com os dois valores preenchidos). `SUM` sem contribuições retorna `NULL`, preservando nulo ≠ 0. O `SessionSummary` ganhou campos com valores padrão, sem quebrar chamadores.
5. **Dia local.** `TrainingDays` agrupa pelo fuso do aparelho (`ZoneId` injetado por `TimeZoneModule`). O `Clock` injetado continua UTC.
6. **Detalhe.** Cabeçalho com divisão, chip "Parcial", "Plano · Ter, 15 dez 2026 · 18:02–18:54" e "52 min · 4 exercícios · 18 séries · volume". Um cartão por exercício, com as séries em linhas compactas ("1   60 kg × 10"; ausente = "—"). A descrição acessível continua completa ("Série 1, Carga: 0 kg, Repetições: 8"). O mesmo formato vale para o painel individual. O texto "Registro somente leitura" foi removido.
7. **Exclusão** com confirmação: "Excluir o treino de 16/12? Ele sai do histórico e das estatísticas. Não é possível desfazer." A operação roda via `PersistenceCoordinator.write`, com `DELETE` restrito a sessões concluídas e cascade de exercícios e séries. Ao excluir pelo detalhe, a lista confirma com snackbar. O pré-preenchimento recua naturalmente para o treino anterior.

8. **Edição (RF-175, pedido do responsável durante a S15).**
   - Entrada pelo menu ⋮ do detalhe → "Editar treino". A barra vira "Editando treino" com "Concluir"; o voltar do sistema sai do modo. O modo fica no `SavedStateHandle`.
   - Cada alteração é gravada na hora (sem "salvar tudo"), via `PersistenceCoordinator.write`.
   - **Horários:** diálogo com data, início e término (seletores Material, 24 h). Término anterior ao início é interpretado como no dia seguinte e mostrado como "(dia seguinte)"; a duração aparece antes de salvar. O repositório rejeita término antes do início. Segundos são zerados.
   - **Séries:** tocar numa série abre uma folha com carga/repetições (ou duração), usando as mesmas validações da execução, e "Remover série". "Adicionar série" copia os valores da última e já entra concluída.
   - O treino nunca fica sem séries: remover a última é recusado com orientação para excluir o treino. Exercício que fica sem séries sai do treino.
   - Exercícios não são adicionados nem reordenados (escopo escolhido pelo responsável: horários + séries).

9. **Frequência nas Estatísticas (antecipação parcial da S16).** `ActivityStatistics` (puro) monta 17 semanas de segunda a domingo até a semana atual, a sequência de semanas com treino (a semana atual vazia não quebra) e a média de dias treinados nas 4 semanas completas anteriores. O cartão "Frequência" fica acima do Resumo; o TalkBack lê um resumo textual do mapa. Parcial conta presença e aparece com cor suave e contorno. Tocar numa célula ainda não abre o histórico (fica para a S16).

## Dados e compatibilidade

- **Room v4:** `MIGRATION_3_4` acrescenta `sessions.is_partial INTEGER NOT NULL DEFAULT 0`. Os treinos existentes ficam completos. Sem fallback destrutivo.
- **Backup público v3:**
  - `BackupColumns` ganhou `since`/`default` por coluna.
  - Arquivos **v2 continuam importáveis**: a coluna ausente recebe o default.
  - Colunas conhecidas posteriores à versão do arquivo são aceitas como opcionais; nomes fora da whitelist continuam rejeitados. O undo privado legado (v1) usa as colunas da v2.
  - A validação exige `is_partial ∈ {0,1}` e `is_partial = 0` em rascunhos. A exportação gera sempre v3.

## Rastreabilidade

| RF | Entrega | Evidência |
| --- | --- | --- |
| RF-171 | Calendário mensal e lista compacta do histórico | `HistoryViewModelTest`, `TrainingDaysTest`, `SessionRepositoryTest.historyRowsAggregate…` |
| RF-172 | Exclusão de treino concluído com confirmação | `SessionRepositoryTest.deletingCompletedSession…`, `HistoryViewModelTest.deleteRequiresConfirmation…`, `detailTogglesPartialAndDeletes…` |
| RF-173 | Registro parcial na finalização e no histórico | `SessionViewModelTest.finishDialogCanRecordPartialSession`, `HistoryStatisticsTest.partialSessionsCount…`, `BackupEngineTest.v2BackupRestoresWithDefaults…`, `SessionMigrationTest` (v3) |
| RF-175 | Edição de horários e séries de treino concluído | `SessionRepositoryTest.completedSessionTimesAndSets…`, `HistoryViewModelTest.detailEditsTimesAndSetValues…`, `resolveTimesMovesEarlierEndToNextDay` |
| RF-174 | Detalhe resumido com séries compactas | `HistoryFormatTest`, E2E atualizados (`SessionHistoryAndStatisticsFlowTest`, `AutoCompleteAndExerciseHistoryFlowTest`, `PrescriptionClearAndPrefillFlowTest`) |

## Limites ao fim da S15

- Heatmap e sequências foram antecipados no item 9. A cor por divisão e o volume por tipo de execução evoluíram na [S16](S16-treino-tempo-unilateral.md). A navegação direta do mapa ao histórico segue sem implementação registrada.
- **Sem desfazer** após excluir.
- Edição não inclui adicionar, trocar ou reordenar exercícios. A edição não tem desfazer além de editar de novo.
