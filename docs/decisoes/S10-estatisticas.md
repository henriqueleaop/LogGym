# S10 — estatísticas básicas no Histórico (planejamento aprovado)

Registro: 04/12/2026. **Planejamento aprovado pelo responsável em 04/12/2026 (16 pontos); a implementação só começa após o merge do PR #18 (S9).** Origina-se da candidatura registrada no [backlog de UX](../historico/BACKLOG-UX-REGISTROS.md) (S7/S8): estatísticas internas à aba Histórico, sem sexta aba, com planejamento próprio.

**Decisões de 04/12/2026:** o responsável escolheu somente o nível A (contagens, frequência e duração), janelas móveis de 7 e 30 dias e resumo geral fixo e compacto acima da lista. Melhor marca por exercício (maior carga/maior duração) fica fora, e a seção 18 da especificação permanece inalterada.

## Problema

O histórico mostra sessões e séries individualmente (RF-116 a RF-128, RF-161), mas não responde perguntas simples sem contagem manual: quantos treinos foram feitos, com que frequência recente, quanto tempo duram e quando um exercício foi feito pela última vez.

## Relação com a especificação

A [seção 18](../../especifica_o_funcional_loggym.md) exclui do MVP gráficos complexos, 1RM, recordes pessoais (PRs), volume semanal, estatísticas musculares e calendário. O escopo abaixo se limita a contagens, frequência e duração, compatíveis com essa seção sem emenda.

## Escopo aprovado

### Resumo geral

Bloco fixo e compacto no topo da aba Histórico, primeiro item da lista de sessões (rola junto), sem recolhimento e sem nova rota raiz:

| Indicador | Regra |
| :--- | :--- |
| Treinos concluídos | Total de sessões `COMPLETED`. |
| Últimos 7 dias / últimos 30 dias | Sessões concluídas cujo `started_at` cai na janela móvel encerrada agora (Clock injetado, fuso do sistema). Janela móvel, não semana de calendário. |
| Duração média | Média de `finished_at − started_at` das sessões concluídas, no formato já usado pelo histórico. |
| Último treino | Data e nome da divisão (snapshot) da sessão mais recente. |

### Resumo por exercício

No cabeçalho do painel de histórico individual (S6, RF-161), que já é paginado por identidade/tipo:

| Indicador | Regra |
| :--- | :--- |
| Sessões com o exercício | Sessões concluídas com ao menos uma série concluída da identidade/tipo. |
| Última execução | Data da sessão mais recente nesse conjunto. |

## Regras de cálculo

- Somente sessões finalizadas (`COMPLETED`); rascunho e sessões descartadas nunca entram.
- Para o resumo por exercício, somente séries marcadas como concluídas; ocorrências sem série concluída em sessões finalizadas parcialmente não contam.
- Nenhum indicador usa valores de carga, repetições ou duração das séries; sem dados, o indicador mostra "—" ou o estado vazio, nunca 0 inventado.
- Identidade pela referência fraca `exercise_id` + `tracking_type`, como no RF-161. Registros de exercício excluído permanecem nas contagens; nomes exibidos vêm do snapshot.
- Somente leitura: nenhum cálculo grava dados, altera sessões ou interfere em rascunho, descanso, buffers ou foco do painel durante a execução.

## Limites técnicos

- Consultas agregadas de leitura no `SessionDao`, expostas por contrato de repositório e ViewModel; composables não acessam Room. Sem cache persistido.
- Room permanece v3, sem migração; DataStore e backup v2 inalterados; nenhum protocolo de coordenação/recuperação alterado. Índices existentes (`status`, `finished_at`, `exercise_id`) devem bastar; confirmar com teste de volume.
- Após restauração de backup, os indicadores são recalculados pela observação normal (dados derivados, nada a restaurar).
- Paleta A5, alvos ≥ 48 dp, sem novas animações. Indicadores acessíveis como texto (rótulo + valor), não apenas visuais.

## Fora do escopo

Melhor marca/recordes (maior carga, maior duração), gráficos, 1RM, volume (carga × repetições), estatísticas por grupo muscular, calendário/streak, comparações entre períodos, metas, exportação de estatísticas, filtros por plano/divisão e qualquer edição do histórico.

## Tarefas e estimativa

Pontuação aprovada pelo responsável em 04/12/2026:

| ID | Tarefa | Pontos |
| :--- | :--- | :---: |
| S10-01 | Consultas agregadas no DAO e testes instrumentados com banco em memória (status, séries concluídas, identidade/tipo, exercício excluído) | 3 |
| S10-02 | Contrato de domínio/repositório e testes JVM das regras e janelas com Clock | 2 |
| S10-03 | Resumo geral na aba Histórico com estados de carregamento/vazio/erro | 5 |
| S10-04 | Resumo por exercício no painel individual, sem afetar a execução | 2 |
| S10-05 | Adaptação (320/360 dp, paisagem, fonte 200%), TalkBack e regressão S3/S6/S7 | 3 |
| S10-06 | RFs novos, rastreabilidade e roteiro de homologação | 1 |
| | **Total** | **16** |

## RFs previstos

| RF | Descrição |
| :--- | :--- |
| RF-169 | A aba Histórico apresenta resumo com total de treinos concluídos, quantidade nos últimos 7 e 30 dias, duração média e último treino, calculados apenas sobre sessões finalizadas. |
| RF-170 | O painel de histórico individual apresenta quantidade de sessões e última execução do exercício por identidade/tipo, considerando apenas séries concluídas de sessões finalizadas. |

## Verificação

Build, JVM, lint e instrumentados conforme README/CI. Homologação funcional e merge manuais pelo responsável; sem auto-merge ou release.

## Decisões

1. ~~Nível A apenas ou A + B~~ — **decidido em 04/12/2026: somente nível A.**
2. ~~Resumo fixo ou recolhível~~ — **decidido em 04/12/2026: fixo e compacto, acima da lista de sessões**, rolando junto com ela; sem estado de expansão a preservar.
3. ~~Janelas móveis ou de calendário~~ — **decidido em 04/12/2026: janelas móveis de 7 e 30 dias** (instante atual do Clock injetado menos 7/30 × 24 h, incluindo sessões cujo `started_at` está dentro do intervalo).
4. ~~Pontuação e início~~ — **decidido em 04/12/2026: 16 pontos, conforme a tabela de tarefas; implementação começa somente após o merge do PR #18 (S9).**

## Resultado da implementação (04/12/2026)

- Entregue: resumo geral fixo e compacto como primeiro item da aba Histórico (treinos, duração média, últimos 7 e 30 dias, último treino), omitido sem sessões finalizadas; linha "N sessões · última em dd/MM/aaaa" sob o título do painel de histórico individual, omitida sem série concluída. RF-169 e RF-170 acrescentados à especificação e à rastreabilidade; [roteiro de homologação](../homologacao/HOMOLOGACAO-S10.md).
- Ajuste técnico ao contrato: o resumo geral é calculado em função pura de domínio (`HistoryStatistics`) sobre a lista de sessões finalizadas já observada pelo Histórico, com Clock injetado, em vez de nova consulta agregada; continua somente leitura e se atualiza com a lista. O resumo por exercício usa consulta agregada nova no `SessionDao`, carregada com a primeira página do painel.
- Não alterado: Room v3 (sem migração), DataStore, backup v2, protocolos de escrita, execução, descanso e paginação do painel.
- Verificação local (Windows, AVD Medium_Phone API 37): `assembleDebug testDebugUnitTest lintDebug` aprovados, 206 testes JVM sem falhas e lint com 0 erros (21 avisos preexistentes de versões e recursos). `connectedDebugAndroidTest`: 79 testes, 78 aprovados; a falha em `Sprint7NavigationTest.libraryQueryFilterSurviveTabsBackAndRecreation` (Voltar com teclado aberto deixa a Biblioteca) se repete com o código da `main` sem a S10, portanto é preexistente neste AVD e não relacionada ao Histórico. CI do PR registra o resultado em API 35.
- Pendente: homologação humana conforme roteiro; TalkBack e capturas não executados por automação.
