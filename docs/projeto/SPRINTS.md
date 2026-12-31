# Sprints e histórico de entregas

O ponto de partida é a estrutura inicial: domínio, banco Room, repositórios, onboarding e home. A partir dela, o restante da [especificação funcional](../produto/ESPECIFICACAO-FUNCIONAL.md) (RF-01 a RF-148, com requisitos parciais e pendentes identificados na matriz de rastreabilidade) fica dividido em três sprints de **2 semanas**. A ordem segue o fluxo da seção 15: **prescrever → executar → consultar**.

A divisão das tarefas está em [TAREFAS.md](TAREFAS.md). A cronologia abaixo preserva as metas, limites e autorizações registradas em cada momento. O estado atual está no [índice](../README.md) e os próximos pedidos estão no [backlog](../produto/BACKLOG-UX.md).

## Resumo das integrações

| Entrega | PR de integração / merge | Escopo |
| --- | --- | --- |
| S1 | Fundação inicial | Biblioteca, templates e planos |
| S2 | cb58fbb | Execução e recuperação de rascunho |
| S3 | #12 / 526ed1c | Histórico e robustez |
| S4 | #13 / cd9d8ea | Prescrição, cadastro, limpeza, configurações |
| S5 | #14 / 35370e2 | Backup e restauração |
| S6 | #15 / 902a809 | Histórico individual e conclusão automática |
| S7 | #16 / 01268ba | Navegação e usabilidade |
| S8 | #17 / 75ac437 | Identidade A5 |
| S9 | #18 / 4112c9d | Registro rápido e limpeza visual |
| S10 | #19, #20 / bc6bedb, 9f28f77 | Estatísticas básicas |
| S11 | #21, #22 / 4f2b45c, de3244d | Execução em blocos |
| S12 | #23 / 1e0fcf6 | Navegação e Estatísticas |
| S13 | #24 / ed635d9 | Home |
| S14 | #25 / 8874501 | Execução, reordenação, volume e duração ativa |
| Refinamentos pós-S14 | #26–#31 | Limpeza, feedbacks, rascunho, descanso e notificações |
| S15 | #32 / 4bae2f1 | Histórico por calendário, edição, parcial e frequência |
| S16 | #33 / 0174898 | Tempo, unilateral, conclusão e cor |
| 0.6.1 | #34 / 9076dfe | Cor e unilateral retroativos, anotação |
| S17 | [PR #2](https://github.com/henriqueleaop/LogGym/pull/2), repositório novo | Variações, catálogo, troca de exercício, filtros e evolução |
| S18 | [PR #2](https://github.com/henriqueleaop/LogGym/pull/2), repositório novo | Execução por lado, exercícios pai e reordenação |
| S19 | [PR #6](https://github.com/henriqueleaop/LogGym/pull/6) | Backup automático |
| S20 / 0.8.1 | [PR #7](https://github.com/henriqueleaop/LogGym/pull/7) | Caderninho de anotações, cores e reordenação das divisões; duas polias |
| S21 / 0.9.0 | [PR #8](https://github.com/henriqueleaop/LogGym/pull/8) | Edição de nativos, grupos e participação muscular, tipo do backup, seletor de período e repetições entre lados |
| 0.9.1 | [PR #9](https://github.com/henriqueleaop/LogGym/pull/9) | Reordenação de exercícios |
| 0.9.2 | [PR #10](https://github.com/henriqueleaop/LogGym/pull/10) | Subgrupos, catálogo, busca, treino planejado, semana e divisões |
| 0.10.0 | [PR #11](https://github.com/henriqueleaop/LogGym/pull/11) | Telas de estatísticas, evolução e seletor de datas |
| 1.0.0 | [PR #12](https://github.com/henriqueleaop/LogGym/pull/12) | Exercícios pai e variações, versões do plano e resumo do treino |
| 1.1.0 | [PR #13](https://github.com/henriqueleaop/LogGym/pull/13) | Características da variação, participação revista e backup mais estável |
| 1.2.0 | [PR #14](https://github.com/henriqueleaop/LogGym/pull/14) / `1ce1da1` | Participação por regras, volume do plano, treino em andamento e Ajustes |
| 1.2.1 | Direto na `main` / `f1bae39` | Ajuda da máquina como evolução, volume por várias divisões e avisos do backup |

Integrações identificadas no histórico local do Git. As evidências de homologação constam nos registros das entregas.

## Já concluído (estrutura inicial)

- Carga inicial dos exercícios nativos e onboarding com templates (RF-01 a RF-08).
- Início de sessão pela home, aviso de treino em andamento, retomar e descartar (RF-58, RF-63, RF-64, RF-96, RF-101 a RF-104).
- Regras de domínio com testes unitários: validação de metas, pré-preenchimento das séries e cronômetro por timestamp.
- Repositórios com as transações de snapshot, finalização atômica e plano ativo único.

---

## Sprint 1: Fundação validada, biblioteca e planos ✅ concluída

**Objetivo:** o usuário monta e mantém seus planos de ponta a ponta.

| Item | RFs | Onde |
| :--- | :--- | :--- |
| Validar o build no Android Studio, versionar `gradlew` e `gradle-wrapper.jar`, revisar versões das libs | — | raiz, `gradle/` |
| CI no GitHub Actions: `testDebugUnitTest` + `assembleDebug` | — | `.github/workflows/android.yml` |
| Fechar as decisões pendentes 1 a 3 da seção 17: biblioteca nativa, templates e unidade kg | — | `data/seed/` |
| Testes instrumentados dos DAOs com banco em memória: seed único, plano ativo único, cascades | RF-01, RF-02, RF-21, RF-28, RF-29 | `app/src/androidTest/.../data/` |
| Tela de Exercícios: lista com distinção nativo/personalizado, criar, editar, excluir com confirmação e aviso de uso em planos | RF-09 a RF-21 | `ui/exercises/` |
| Tela de Planos: lista com o ativo destacado, criar, ativar, excluir com confirmação, criar a partir de template | RF-22 a RF-38 | `ui/plans/PlansScreen.kt` |
| Editor de plano: renomear; CRUD e reordenação de divisões; adicionar exercícios da biblioteca, configurar séries, faixa de repetições e descanso, remover e reordenar | RF-25, RF-39 a RF-57 | `ui/plans/PlanEditorScreen.kt` |

**Definição de pronto:**
- CI verde.
- Um plano personalizado é criado do zero e iniciado pela home.
- O app impede editar ou excluir exercícios nativos.

---

## Sprint 2: Execução do treino — aceite individual formalizado; aceite coletivo pendente

Escopo fechado: S2-01 a S2-09 e **tempo manual**, sem distância/fotos. Contratos, rastreabilidade e critérios estão em [S2-IMPLEMENTACAO.md](../implementacao/S2-IMPLEMENTACAO.md). Build, 103 testes JVM e 14 instrumentados foram aprovados localmente em 24/10/2026; a CI remota do mesmo commit também passou. O usuário informou aprovação dos cenários manuais restantes, inclusive recuperação de treino misto, finalização e pré-preenchimento. A [S2-06](../homologacao/HOMOLOGACAO-S2-RECUPERACAO.md) contém as evidências locais anteriores e distingue a confirmação adicional informada pelo usuário. **O usuário formalizou seu aceite individual; somente a aprovação coletiva permanece pendente e não bloqueia o desenvolvimento local da Sprint 3.**

**Objetivo:** registrar um treino completo que resista a interrupções.

| Item | RFs | Onde |
| :--- | :--- | :--- |
| Tela de sessão: séries pré-preenchidas, campos de carga (decimal, aceita 0) e repetições, marcar e desmarcar | RF-65 a RF-82 | `ui/session/` + `SessionViewModel` |
| Adicionar e remover séries apenas na sessão | RF-83 a RF-86 | `SessionRepository.addSet` / `removeSet` |
| Barra do cronômetro: atualização a cada 1 s calculada por `RestTimer.remaining()`, botão de pular | RF-87 a RF-95 | `domain/logic/RestTimer.kt` |
| Persistência contínua dos campos com debounce | RF-97, RF-98 | ViewModel |
| Finalizar com confirmação de séries pendentes, bloquear sessão vazia, descartar | RF-103 a RF-115 | `finishSession` / `discardSession` |
| Testes instrumentados do repositório de sessão: snapshot, pré-preenchimento, finalização atômica, rascunho único, com `Clock` fixo | RF-59 a RF-72, RF-115 | `app/src/androidTest/.../repository/` |
| Roteiro de teste manual de morte de processo ("Don't keep activities" e kill via adb) | RF-99, RF-100 | `docs/` |

**Definição de pronto:**
- Um treino é iniciado, o app é morto, e o treino é retomado e finalizado.
- O treino seguinte da mesma divisão vem pré-preenchido.

Os dois critérios foram confirmados na validação manual informada pelo usuário em 24/10/2026. Isso registra o aceite individual, sem declarar homologação coletiva.

---

## Sprint 3: Histórico, robustez e entrega — código concluído; aceite funcional individual; integração aprovada pelo responsável

**Objetivo:** consultar o passado com isolamento garantido e entregar um MVP polido. As dez tarefas originais e S3-UX-01 compõem 32 pontos (Dev 1: 10, Dev 2: 11, Dev 3: 11), com reserva de 7 pontos sobre a capacidade conservadora de 39. Implementação, evidências e pendências estão em [S3-IMPLEMENTACAO.md](../implementacao/S3-IMPLEMENTACAO.md).

Em 24/10/2026, o usuário aprovou as correções escuras da Home e da faixa, o aviso de 5 segundos e o funcionamento que testou, sem bloqueantes. Aprovou explicitamente o PR #12 e seu merge, incluindo a nova política de aprovação pelo responsável na conversa. CI final verde e condições técnicas continuam obrigatórias; revisão independente não é mais requisito interno. O resultado efetivo e o hash da integração são consolidados no [PR #12](https://github.com/antonio-carlosjr/LogGym/pull/12). TalkBack, APK com assinatura definitiva e ensaio humano continuam pendentes; não registrar esses critérios nem publicação como realizados. Não há aceite coletivo atribuído à equipe.

| Item | RFs | Onde |
| :--- | :--- | :--- |
| Lista do histórico mostrando data, divisão e plano | RF-116 a RF-119 | `ui/history/HistoryScreen.kt` |
| Detalhe somente leitura com exercícios e séries (carga e repetições) | RF-120 a RF-122, RF-128 | `ui/history/HistoryDetailScreen.kt` |
| Testes de isolamento temporal: renomear ou excluir exercício e alterar ou excluir plano depois da sessão | RF-123 a RF-127, RF-129 | `app/src/androidTest/` |
| Polimento: estados vazios, mensagens de erro, textos em `strings.xml`, ícone do app, acessibilidade (rótulos e alvos ≥ 48 dp) | — | `res/`, telas |
| Testes de UI do fluxo principal: onboarding → iniciar → finalizar → histórico | seção 15 | `app/src/androidTest/.../ui/` |
| APK de release assinado, README atualizado e roteiro da demonstração | — | `app/build.gradle.kts`, `docs/` |

**Melhorias leves incluídas:** superfície coerente no seletor de exercícios; estado textual/visual de séries marcadas; faixa fixa do descanso; aviso de conclusão oculto após aproximadamente 5 s.

**Definição de pronto:**
- Todo RF está rastreado até o código ou um teste.
- O APK de release instala e funciona.
- O fluxo completo é demonstrado.

---

## Ampliações posteriores à Sprint 3

A Sprint 4 aprovada abaixo substitui a candidatura anterior de 29 pontos. Histórico individual e marcação automática permanecem adiados; os demais itens aprovados são rastreados nas tarefas, sem alterar o escopo histórico da Sprint 3.

## Fora do escopo do MVP original

Seção 18 da especificação original e decisão pendente 4 à época: alarme de descanso com o app fechado, gráficos e PRs, sincronização, supersets e RPE, edição do histórico. Descanso em segundo plano e edição do histórico foram entregues posteriormente.

## Riscos

- **O Sprint 1 é o mais pesado.** Se apertar, a reordenação de divisões e exercícios (RF-44, RF-48) passa para o início do Sprint 2.
- **Interrupções antes do commit:** a última digitação pode não sobreviver à janela de debounce. Validar recuperação conforme o roteiro S2-06.

## Sprint 4 — implementação e homologação funcional individual concluídas; integração autorizada

Pacote aprovado: descanso livre de 0 a 600 s mantendo ±15; repetições fixas/faixa; cadastro pela seleção; borracha por exercício; configurações de tema e pré-preenchimento. São 32 pontos e 7 de reserva sobre a referência provisória de 39; os papéis Dev 1/2/3 são áreas técnicas, sem presumir execução humana simultânea. Consulte [tarefas](TAREFAS.md#sprint-4--prescrição-cadastro-limpeza-e-configurações), [implementação](../implementacao/S4-IMPLEMENTACAO.md) e [homologação](../homologacao/HOMOLOGACAO-S4.md).

As tarefas S4-04/histórico individual e S4-06/marcação automática ficam no backlog; cards compactos, preferências por exercício, fotos, distância e kg/lb também continuam fora desta entrega. Não há migração Room: banco v2 e snapshots preservados. Merge final exige aprovação explícita após o resumo técnico e CI verde.

Em 25/10/2026, o responsável confirmou os sete grupos funcionais da Sprint 4, incluindo regressão completa, sem defeitos bloqueantes, e posteriormente autorizou expressamente o merge commit do PR #13, a sincronização e a CI pós-merge. Consulte os limites da evidência em [HOMOLOGACAO-S4.md](../homologacao/HOMOLOGACAO-S4.md). O [registro do PR #13](https://github.com/antonio-carlosjr/LogGym/pull/13) consolida o resultado da integração, o hash do merge e a CI pós-merge; a integração está concluída quando indicar `MERGED`. Não foi atribuído aceite coletivo. TalkBack, avaliação abrangente de acessibilidade, assinatura definitiva e ensaio humanos não foram confirmados por esse relato. Encerramento técnico é distinto dessas pendências e da entrega de release. Naquele registro, a Sprint 5 ainda não havia sido iniciada.

## Sprint 5 — integrada e aprovada individualmente

Planejamento refinado aprovado e implementação autorizada em 25/10/2026: **34 pontos e 5 de reserva**, substituindo a candidatura de 26 pontos. Backup completo (histórico/rascunho) ou sem histórico (nenhuma sessão), nas Configurações via SAF. Salvamento aguardável das edições precede a captura. Validação integral, confirmação da substituição e recuperação entre Room e DataStore com undo/journal. Sem criptografia/senha, com aviso de conteúdo legível.

O responsável confirmou a aprovação individual, incluindo o refinamento visual final, e integrou o PR #14 em `35370e2720d364e612dcaa7b7a392a0d5d08be02`, com CI pós-merge aprovada. Consulte [implementação](../implementacao/S5-IMPLEMENTACAO.md) e [homologação](../homologacao/HOMOLOGACAO-S5.md). Sem aceite coletivo ou cumprimento de pendências anteriores de TalkBack abrangente, assinatura definitiva/custódia e ensaio presumidos.

## Sprint 6 — histórico individual e marcação automática

Alternativa A autorizada: **27 pontos e 12 de reserva**, áreas técnicas Dev 1: 9; Dev 2: 10; Dev 3: 8. Histórico paginado por identidade/tipo em painel sobre a execução; automação opcional desativada por padrão, após edição efetiva e conclusão intencional. Backup público vigente v2, sem importação pública v1; recuperação privada de undo S5 pendente preservada. Room permanece v3, sem migração ou redefinição dos dados locais.

Ver [implementação](../implementacao/S6-IMPLEMENTACAO.md), [decisão técnica](../decisoes/S6-execucao.md) e [homologação individual final aprovada](../homologacao/HOMOLOGACAO-S6.md). Codex entrega PR; responsável homologa e faz merge manualmente no GitHub. Sem navegação inferior ou release nesta entrega.

## Proposta posterior — navegação principal inferior

[UX-NAV-01](../historico/BACKLOG-UX-REGISTROS.md#ux-nav-01--navegação-principal-inferior) fica candidata à **Sprint 7**, fora da S6/reserva, sem execução autorizada. Referência revisada: 13 pontos (anterior: 11). Decisões confirmadas: cinco abas e Voltar das raízes para Início; integrar estados/insets e testar invalidação das pilhas salvas após restauração antes de executar.


## Sprint 7 — concluída e homologada individualmente

Plano B aprovado em 25/10/2026: 33 pontos e 6 de reserva (referência 39). S7-01 contratos 3; S7-02 navegação 5; S7-03 estado/gerações 5; S7-04 linhas 5; S7-05 adaptação/acessibilidade 3; S7-06 padronização 5; S7-07 microinterações 2; S7-08 regressão/documentação 5. Dev 1: 10; Dev 2: 10; Dev 3: 13 — responsabilidades técnicas, não disponibilidade simultânea.

Cinco raízes com rótulo Ajustes/título Configurações, séries em linhas e remoção direta. Sem alterações de dados/formato. [Contratos](../decisoes/S7-usabilidade.md), [resultados](../implementacao/S7-IMPLEMENTACAO.md) e [homologação individual aprovada](../homologacao/HOMOLOGACAO-S7.md). A candidatura UX-NAV-01 anterior foi incorporada a este compromisso. S6 integrada/homologada individualmente, inclusive refinamento final, conforme contexto do responsável; registros históricos preservados.

Reserva para correções; não incorporar estatísticas, kg/lb, distância, fotos ou preferências por exercício. Codex implementa/testa/revisa e entrega PR; responsável homologa e faz merge manualmente.

Encerramento S7 em 27/10/2026: tarefas S7-01 a S7-08 e refinamento do cadastro concluídos, testes manuais aprovados pelo responsável e integração pelo PR #16 realizada, com CI pós-merge verde. Hash, evidências e limites em [S7-IMPLEMENTACAO](../implementacao/S7-IMPLEMENTACAO.md) e [HOMOLOGACAO-S7](../homologacao/HOMOLOGACAO-S7.md). Não inclui aceite coletivo ou conclusão das pendências de release.


## Sprint 8 — identidade A5 e consistência visual

Alternativa B aprovada e implementação autorizada em 27/10/2026: **32 pontos + 7 de reserva**. Dev 1/2/3 são responsabilidades técnicas.

| Tarefa | Entrega | Pontos | Área |
| --- | --- | ---: | --- |
| S8-01 | Contrato, regularizações e capturas comparativas | 2 | Dev 3 |
| S8-02 | Tema A5, fundo raiz, barras e estados | 5 | Dev 1: 3; Dev 3: 2 |
| S8-03 | Vetores, launcher e monochrome | 5 | Dev 1 |
| S8-04 | Marca em onboarding/Home | 2 | Dev 2 |
| S8-05 | Home, planos e exercícios | 5 | Dev 2: 3; Dev 3: 2 |
| S8-06 | Execução e históricos | 5 | Dev 2: 3; Dev 3: 2 |
| S8-07 | Configurações/diálogos/feedback | 3 | Dev 3 |
| S8-08 | Regressão, acessibilidade, evidências e entrega | 5 | Dev 1: 3; Dev 2: 2 |

Área total: Dev 1: 11; Dev 2: 10; Dev 3: 11. Ordem: regularização → baseline → tema/recursos → marca → telas → regressão/PR. Reserva para correções, sem novas funcionalidades/animações. Preservar S7 e originais A5 em commits separados. Mudança de escala do ícone exige aprovação prévia. Sem mudanças em Room/DataStore/backup/domínio. Estatísticas antes candidatas à S8 são adiadas, sem apagar a proposta histórica.

[Contrato](../decisoes/S8-identidade-a5.md), [implementação/evidências](../implementacao/S8-IMPLEMENTACAO.md) e [homologação humana pendente](../homologacao/HOMOLOGACAO-S8.md). Responsável homologa e faz merge manualmente; sem auto-merge/release.

## Sprint 9 — refinamento de UX e registro rápido no treino (integrada — PR #18)

Solicitada pelo responsável em 10/11/2026; pontuação a definir. Prioridade: registro de carga/repetições em tabela compacta na execução, limpeza de textos redundantes e ajustes pontuais de hierarquia nas demais telas. Sem mudanças de dados, domínio ou protocolos. [Contrato](../decisoes/S9-ux.md). Integrada pelo PR #18 (`4112c9d`), sem auto-merge/release.

## Sprint 10 — estatísticas básicas (integrada — PRs #19 e #20)

Planejamento aprovado pelo responsável em 04/12/2026: **16 pontos**, somente nível A (contagens, frequência e duração). Resumo geral fixo e compacto (`RF-169`: total de treinos, últimos 7 e 30 dias em janela móvel, duração média e último treino — originalmente no topo do Histórico e migrado na Sprint 12 para a aba dedicada `Estatísticas`) e resumo por exercício no painel individual (`RF-170`: sessões e última execução). Sem recordes/melhor marca, gráficos, volume ou estatísticas musculares; seção 18 da especificação inalterada. Somente leitura: sem mudanças em Room v3, DataStore, backup v2 ou protocolos. [Contrato](../decisoes/S10-estatisticas.md) e [roteiro](../homologacao/HOMOLOGACAO-S10.md). Integrada pelos PRs #19 (`bc6bedb`) e #20 (`9f28f77`).

## Sprint 11 — execução do treino em blocos de série (integrada — PRs #21 e #22)

Solicitada pelo responsável em 04/12/2026 a partir de capturas de referência. Séries viram blocos tocáveis (`SetTile`, onde um toque conclui a série prevista), edição em folha inferior (`SetEditorSheet`) com atalhos e −/+, descanso em cartão flutuante (`RestCard`), ações de menu/long press, reordenação inicial de exercícios e `Finalizar` na barra superior. Sem mudanças de dados, domínio ou protocolos. [Contrato](../decisoes/S11-execucao-em-blocos.md). Integrada pelos PRs #21 (`4f2b45c`) e #22 (`de3244d`).

## Sprint 12 — Etapa A: navegação, sub-abas Planos | Exercícios e aba Estatísticas (integrada — PR #23)

Aprovada e concluída em 06/12/2026, preservando Room v3, DataStore, Backup v2 e contratos anteriores. [Contrato](../decisoes/S12-etapa-a-navegacao-estatisticas.md).

- **Feedback da navbar (`RootNavigationBar`):** ripple e estado pressionado confinados à pílula arredondada (`56 × 32 dp`) em Índigo Técnico, mantendo o alvo clicável ≥ 72 dp.
- **Cinco abas raiz (`TopLevelDestination`):** ordem fixa **Início**, **Planos**, **Estatísticas**, **Histórico**, **Ajustes**, com `clearRootStacks()` atualizado para invalidação de pilhas após restauração.
- **Consolidação `Planos | Exercícios`:** sub-abas internas em `PlansRoute` com `Scaffold` único, FAB contextual e preservação independente de busca, filtro por grupo e posição de rolagem.
- **Separação Estatísticas vs. Histórico:** `StatisticsScreen` assume `RF-169` (`HistorySummary`); `HistoryScreen` concentra a linha do tempo cronológica e o acesso ao detalhe somente leitura.

Integrada pelo PR #23 (`1e0fcf6`).

## Sprint 13 — Etapa B: reformulação da tela inicial (integrada — PR #24)

Aprovada e concluída em 06/12/2026, preservando Room v3, DataStore, Backup v2 e contratos anteriores. [Contrato](../decisoes/S13-etapa-b-home.md).

- **`WorkoutCard`:** nome da divisão, resumo quantitativo (`exercícios · séries`), lista ordenada de exercícios com prescrição compacta (expansível acima de 5 itens) e botão de edição (lápis) à esquerda da ação principal.
- **Edição focada (`PlanEditorRoute.focusWorkoutId`):** abrir pelo lápis rola até a divisão correspondente no editor e aplica destaque visual temporário, preservando rascunho e snapshots históricos.
- **`DraftCard` e `sourceWorkoutId`:** cartão destacado de treino em andamento com progresso geral (pluralizado), barra de progresso, exercícios concluídos destacados semanticamente (`lg_*_success` + ícone check), badge `Em andamento` na divisão correspondente e bloqueio de início simultâneo nas demais divisões (RF-63, RF-64).

Integrada pelo PR #24 (`ed635d9`).

## Sprint 14 — Etapa C: experiência de execução do treino (integrada — PR #25)

Aprovada, homologada individualmente pelo responsável e concluída em 07/12/2026, preservando Room v3, Backup v2 e `PersistenceCoordinator`. [Contrato](../decisoes/S14-etapa-c-execucao.md).

- **Reordenação fluida (`SessionExerciseReorder.kt`):** arraste imediato pela alça dedicada (`48 dp`) sem long press, rolagem normal preservada fora da alça, autoscroll contínuo em `Job` único sincronizado com `withFrameNanos`, estabilidade ao cruzar o índice 0, feedback visual/háptico e ações de acessibilidade mantidas.
- **Cabeçalho simplificado:** exibe apenas o nome da divisão (`workoutName`) e barra de progresso acessível (`R.plurals.session_progress_cd`), mantendo `planName` nos snapshots e histórico.
- **Resumo da sessão e `Volume Load` (`SessionMetrics.kt`, `SessionSummaryCard`):** último item da lista com tempo total, séries concluídas e `Volume Load` (`Σ carga × repetições` apenas em séries concluídas de `WEIGHT_REPS` com ambos valores preenchidos; distingue `null` → `—` de `0 kg`), sem sobreposição com o `RestCard` flutuante.
- **Cronômetro de rascunho (`DataStoreDraftTimerStore` / `draft_session_timer`):** DataStore local dedicado que continua contando em segundo plano e com tela bloqueada, pausa e persiste o acumulado apenas ao sair da tela de execução dentro do app, e limpa o registro ao finalizar, descartar ou concluir restauração de backup.

Integrada pelo PR #25 (`8874501`). A Etapa D (notificações e alarme de descanso) e a publicação de release estavam fora do escopo da S14; veja as entregas seguintes.

## Refinamentos e entregas entre S14 e S15

| PR | Merge | Entrega |
| --- | --- | --- |
| #26 | 260ceff | Consolidação de helpers, formatadores, recursos e documentação |
| #27 | 0320ce7 | Feedback de 09/12: alinhamento de ações, reordenação de exercícios e contraste da meta; versão 0.2.0 |
| #28 | eab27bf | UX-FB-04/05, exercícios livres e sincronização da divisão com o rascunho mediante confirmação; versão 0.3.0 |
| #29 | e97f3e4 | UX-FB-01/02/03, descanso em segundo plano, serviço/notificações, preferência de som, feedback de conclusão/descarte e navbar responsiva |
| #30 | bb89d50 | Preparação da versão 0.4.0 |
| #31 | 4bce4fa | Som de mídia com foco temporário/ducking, remoção do snackbar redundante de descanso e sincronização do contador; versão 0.4.1 |

Evidência técnica nos commits e nos testes [PlanReorderFreeExerciseAndDraftSyncTest](../../app/src/androidTest/java/com/loggym/e2e/PlanReorderFreeExerciseAndDraftSyncTest.kt), [RestFeedbackAndNavbarTest](../../app/src/androidTest/java/com/loggym/e2e/RestFeedbackAndNavbarTest.kt), [RestTimerCoordinatorTest](../../app/src/test/java/com/loggym/data/rest/RestTimerCoordinatorTest.kt) e [RestTimerSynchronizationTest](../../app/src/test/java/com/loggym/data/rest/RestTimerSynchronizationTest.kt). Esses PRs também entregam o acompanhamento do descanso em segundo plano previsto após a Etapa C. O estado dos pedidos foi atualizado no [backlog](../produto/BACKLOG-UX.md).

## Sprint 15 — Histórico 2.0 (integrada — PR #32)

Primeira entrega do roadmap S15–S20, com implementação autorizada pelo responsável em 18/12/2026. Integrada pelo PR #32 (4bae2f1), versão 0.5.0 (versionCode 6). [Contrato](../decisoes/S15-historico.md).

- **Histórico por mês:** calendário mensal no topo, filtro por dia e lista compacta com métricas por treino.
- **Registro parcial** (`sessions.is_partial`): conta presença e fica fora da duração média.
- **Exclusão de treino** com confirmação.
- **Detalhe resumido**, com séries em linhas compactas.
- **Edição de treino concluído:** data, início/término e séries (editar, adicionar, remover).
- **Frequência nas Estatísticas** (antecipado da S16): mapa das últimas 17 semanas (completo/parcial), dias na semana, semanas seguidas e média semanal das 4 semanas anteriores. Sem navegação a partir do mapa.
- **Dados:** Room **v4** e backup público **v3**; arquivos v2 continuam importáveis.

## Sprint 16 — Treino em andamento (integrada — PR #33)

Feedback do Rhuan e do Henrique sobre a 0.5.0 (19/12/2026). Implementação autorizada e integrada pelo PR #33 (0174898). [Contrato](../decisoes/S16-treino-tempo-unilateral.md).

- **Reordenação estável na sessão:** mesmo componente do editor de plano; os cards recolhem durante o arraste.
- **Séries de tempo com cronômetro:**
  - preparação 3-2-1, contagem até a meta e tempo extra;
  - Parar registra o tempo real e inicia o descanso;
  - notificação com a ação Parar;
  - durações em `m:ss`;
  - carga opcional, que não entra no volume.
- **Unilateral:**
  - marcação no exercício;
  - registro por lado, com divisão Esq/Dir opcional;
  - volume por lado com paridade entre SQL e Kotlin;
  - "/lado" na meta;
  - cronômetro E → troca → D.
  Novos nativos: Prancha e Prancha lateral.
- **Fim do treino:** ao concluir a última série, comemoração (som, confete) e "Finalizar agora?". Depois de finalizar, resumo na Home com comparação de volume.
- **Cor por divisão:** seletor no plano; mapa de frequência com a cor da divisão e o tom pela intensidade; calendário do histórico colorido.
- **Dados:** Room **v5**, backup público **v4** e catálogo nativo versionado (v2). Arquivos v2/v3 continuam importáveis.
- **Versão:** 0.6.0 (versionCode 7).
- **Verificação (19/12/2026, Windows + emulador API 37):**
  - JVM: 347 testes, 1 ignorado. Falham só os 4 de `DataStoreDraftTimerStoreTest`, que falham apenas no Windows e passam na CI/Ubuntu.
  - Instrumentados: 126 testes; um único timeout de idle intermitente em `OnboardingPlanCreationFlowTest` na 2ª rodada (passou na 1ª e em 2 de 2 execuções isoladas).
  - `lintDebug` sem avisos novos de código.
  - Naquele registro, CI, homologação manual do responsável (cronômetro com tela bloqueada, TalkBack, modo escuro) e teste com o Rhuan estavam pendentes. A CI do PR #33 e do merge na main foi aprovada; não há nova homologação documentada aqui.

### 0.6.1 — patch da S16

Integrado pelo PR #34 (9076dfe), com CI aprovada no PR e na main.
- A cor da divisão passa a valer também para os treinos já feitos (histórico, mapa e calendário).
- Paleta com 16 cores, cor automática sem repetição entre divisões e tons do mapa mais fortes.
- Legenda "menos / mais" removida do mapa.
- Cadastro: "Execução: Bilateral / Unilateral" em chips; "Unilateral" discreto nas listagens de exercícios.
- Marcar ou desmarcar unilateral num exercício recalcula o volume dos treinos já feitos.
- Anotação por exercício no treino (menu ⋮ e edição do histórico), exibida no histórico e incluída no backup (v5; banco v6).
- Versão 0.6.1 (versionCode 8). [Detalhes](../decisoes/S16-treino-tempo-unilateral.md#ajustes-da-061-feedback-do-henrique-19122026).

## Sprint 17 — Melhorias do backlog

Entregue com a S18 pelo [PR #2](https://github.com/henriqueleaop/LogGym/pull/2).

Plano aprovado pelo Rhuan em 19/12/2026 e implementado na branch `feat/melhorias-backlog`. [Contrato](../decisoes/S17-melhorias-backlog.md).

- **Exercícios:** equipamento, execução alternada, volume por variação, catálogo com 220 nativos por grupo, edição na tela do cadastro e pré-preenchimento por exercício.
- **Treino:** trocar exercício, descanso entre lados e exercício reordenado sempre à vista.
- **Histórico:** filtros, evolução por exercício, edição de exercícios em treino concluído, desfazer exclusão e acesso pelo mapa.
- **Frequência:** média desde o primeiro treino, mapa alinhado e sem tons por carga.
- **Dados:** Room **v7**, backup público **v6** e catálogo nativo **v3**. Arquivos v2–v5 continuam importáveis.
- **Versão:** 0.7.0 (versionCode 9), junto com a S18.
- **Verificação (19/12/2026, Windows 11 + emulador API 37):**
  - JVM: 404 testes, nenhuma falha, 1 ignorado (o gerador de demonstração). `assembleDebug` e `lintDebug` aprovados.
  - Instrumentados: 148 testes sem falha no commit 86ab940. O percurso novo, `HistoryInsightsFlowTest` (2 testes), passou em tema claro, escuro e com fonte 1,5×.
  - **Pendente:** repetir os instrumentados. Depois daquela rodada mudaram a ordem dos grupos no texto do exercício, os títulos de mês no resultado filtrado e a rolagem dos filtros. Essas mudanças passaram só nos testes JVM.
  - Mutações: 18 regras quebradas, uma por vez. Duas não tinham teste válido (recusar a troca no plano entre tipos diferentes e bloquear o descanso entre lados em exercício bilateral); ganharam testes, que passaram a detectá-las. Uma sobrevive por ser equivalente: a exclusão das séries de tempo em `SET_VOLUME_SQL`, pois elas não têm repetições.
  - `lintDebug` falhou algumas vezes por erro interno (`FileNotFoundException`) quando executado junto com a compilação dos testes, e passou isolado. A CI usa uma única invocação; se a falha aparecer lá, separar os passos.
- **Homologação humana:** [aprovação geral](../homologacao/HOMOLOGACAO-S17.md) em 20/12/2026. A revisão técnica do catálogo continua pendente.

## Sprint 18 — Execução por lado, catálogo e reordenação

Entregue pelo [PR #2](https://github.com/henriqueleaop/LogGym/pull/2).

Pedido do Rhuan em 20/12/2026, na branch `claude/refinamentos-treino-catalogo`, criada da S17. [Contrato](../decisoes/S18-refinamentos-treino-catalogo.md).

- **Treino:** blocos E e D, confirmação por lado, descansos automáticos e destaque do exercício movido.
- **Exercícios:** 652 variações em 71 exercícios pai, a partir do catálogo do Henrique Leão.
- **Ajustes após o primeiro uso:** tempo congelado ao concluir o treino, nome e cor da divisão no mesmo modal e paleta de 20 cores.
- **Dados:** Room **v8** e backup público **v7**. Arquivos v2–v6 continuam importáveis.
- **Versão:** 0.7.0 (versionCode 9).
- **Verificação:** resultados e matriz V01–V20 no [registro de implementação](../implementacao/S18-IMPLEMENTACAO.md).
- **Homologação humana:** [aprovação geral](../homologacao/HOMOLOGACAO-S18.md) em 20/12/2026.

## Sprint 19 — Backup automático

Pedido do Rhuan em 20/12/2026, com plano aprovado e cinco refinamentos. Branch `feature/S19-backup-automatico`, criada de `origin/main` em `7bbf9c7`. [Contrato](../decisoes/S19-backup-automatico.md).

- **Backup automático:** grava um `.loggym` em uma pasta ou em um arquivo único (como no Google Drive), escolhido pelo seletor do Android, sem login e sem permissão de internet. Desligado por padrão.
- **Quando:** após finalizar um treino, a cada alteração ou em intervalos de 1 a 24 h, com reconciliação a cada 6 h e retomada após reiniciar.
- **Segurança:** revisão exata do arquivo publicado, conferência por SHA-256, última cópia íntegra preservada em falhas e trabalhos antigos invalidados ao trocar destino, desligar ou restaurar. Após restaurar, a gravação espera confirmação.
- **Dados:** Room **v9** e backup público **v8** (som do descanso). Arquivos v2–v7 continuam importáveis; o app 0.7.0 não abre o v8.
- **Conclusão automática removida:** a pedido do Rhuan, a opção "Concluir séries automaticamente" saiu de Ajustes; Salvar guarda os valores e só "Concluir série" conclui ([análise](../decisoes/S19-backup-automatico.md#remoção-da-conclusão-automática)).
- **Versão:** 0.8.0 (versionCode 10), autorizada pelo Rhuan em 20/12/2026.
- **Verificação:** resultados e matriz B01–B17 no [registro de implementação](../implementacao/S19-IMPLEMENTACAO.md).
- **Homologação humana:** [concluída](../homologacao/HOMOLOGACAO-S19.md) pelo Rhuan em 21/12/2026, sem detalhar itens.

## Sprint 20 — Anotações, cores e reordenação das divisões

Pedidos UX-FB-24, 25 e 26 do Rhuan em 20/12/2026, com plano aprovado. Branch `feature/S20-release-0.8.1`, criada de `origin/main` em `413e473` (0.8.0). [Contrato](../decisoes/S20-anotacoes-cores-divisoes.md).

- **Caderninho (UX-FB-24):** botão ao lado do histórico, no treino e no detalhe do histórico, com a anotação deste treino e as anteriores do exercício. A anotação saiu de baixo do nome e do menu de três pontos; a alça de arrastar foi alinhada com a série 1.
- **Cores (UX-FB-25):** grade de 24 cores sem "Automática", cor marcada na amostra e "+" para cor personalizada. Cores antigas e automáticas mantidas exatamente.
- **Reordenação (UX-FB-26):** a divisão movida desliza, fica destacada e a lista rola até ela, depois de gravar.
- **Dados:** Room **v10** e backup público **v9** (cor em RGB). Arquivos v2–v8 continuam importáveis; o app 0.8.0 não abre o v9.
- **Duas polias (RF-220):** crossover e outros nove exercícios com um cabo em cada mão contam × 2, também nos treinos já feitos. Pedido do Rhuan em 20/12/2026, na mesma entrega ([regra](../decisoes/duas-polias.md)).
- **Versão:** 0.8.1 (versionCode 11), autorizada pelo Rhuan em 20/12/2026. Push, PR e merge também autorizados por ele na mesma data; a release é publicada manualmente.
- **Verificação:** resultados no [registro de implementação](../implementacao/S20-IMPLEMENTACAO.md).
- **Homologação humana:** [aprovada](../homologacao/HOMOLOGACAO-S20.md) pelo Rhuan em 20/12/2026, com três ajustes já implementados. Os ajustes e as duas polias aguardam conferência dele.

## Sprint 21 — Nativos, grupos musculares, tipo do backup e seletor de período

Pedidos UX-FB-21, 22, 23, 27 e 28 do Rhuan, com plano aprovado em 21/12/2026. Branch `feature/S21-exercicios-grupos-backup`, sobre `origin/main` em `33776fa`. [Contrato](../decisoes/S21-exercicios-grupos-backup.md).

- **Exercícios:** nativos editáveis, com restauração do original; grupos musculares personalizados; participação de cada grupo.
- **Histórico:** filtro de grupo com séries equivalentes e volume atribuído; seletor de período legível.
- **Backup:** `.loggym` ou `.txt`, manual e automático.
- **Treino:** repetições levadas ao outro lado ao confirmar um lado do unilateral (UX-FB-29, incluído na mesma data).
- **Dados:** Room **v11** e backup público **v10**. Arquivos v2–v9 continuam importáveis.
- **Versão:** 0.9.0 (versionCode 12). Mudança de versão, push, PR e merge autorizados pelo Rhuan em 21/12/2026; a release é publicada por ele.
- **Verificação:** [registro de implementação](../implementacao/S21-IMPLEMENTACAO.md). **Homologação humana:** [aprovada](../homologacao/HOMOLOGACAO-S21.md) em 21/12/2026.

## Ajustes após a 0.9.0 — reordenação de exercícios

Pedido do Rhuan em 22/12/2026. Branch `feature/reordenacao-exercicios`, sobre `origin/main` em `f29f4a5` (0.9.0). [Decisão](../decisoes/reordenacao-exercicios.md).

- **Plano:** total de séries abaixo do nome de cada divisão; arraste só depois de segurar a alça, com destaque.
- **Treino:** o exercício acompanha o dedo do início ao fim, inclusive com a lista rolando, e nada recolhe; lixeira em "Descartar treino".
- **Dados:** nada muda em Room, DataStore, backup ou catálogo.
- **Descanso:** o aviso de fim de descanso não cita mais o exercício, que podia já ter terminado.
- **Versão:** 0.9.1 (versionCode 13). Mudança de versão, push, PR e merge autorizados pelo Rhuan em 22/12/2026; a release é publicada por ele.
- **Verificação:** [registro de implementação](../implementacao/REORDENACAO-IMPLEMENTACAO.md). **Homologação humana:** [aprovada](../homologacao/HOMOLOGACAO-REORDENACAO.md) em 22/12/2026.

## Início da semana e exercícios entre divisões

UX-FB-31, do Rhuan, e UX-FB-32, do Henrique, com plano aprovado pelo Rhuan em 24/12/2026. Branch `feature/UX-FB-31-32-semana-e-divisoes`, sobre `origin/main` em `6396936` (0.9.1). Decisões: [início da semana](../decisoes/inicio-da-semana.md) e [exercício entre divisões](../decisoes/exercicio-entre-divisoes.md).

- **Configurações:** semana a partir de domingo, segunda (padrão) ou sábado, no calendário, nos filtros e nas Estatísticas.
- **Plano:** exercício movido entre divisões por arraste ou pelo menu; efeito progressivo ao segurar a alça.
- **Dados:** Room continua no **v11**; backup público **v11**. Arquivos v2–v10 continuam importáveis; o app 0.9.1 não abre o v11.
- **Versão:** 0.9.2 (versionCode 14). Mudança de versão, push, PR e merge autorizados pelo Rhuan em 24/12/2026; a release é publicada por ele.
- **Verificação:** [registro de implementação](../implementacao/SEMANA-DIVISOES-IMPLEMENTACAO.md). **Homologação humana:** [aprovação geral do Rhuan em 24/12/2026](../homologacao/HOMOLOGACAO-SEMANA-DIVISOES.md).

## Treino planejado, catálogo e subgrupos

UX-FB-33, do Henrique, UX-FB-34, do Rhuan, e etapa 1 do UX-FB-35, dos dois, com plano aprovado pelo Rhuan em 24/12/2026. Branch `feature/UX-FB-33-35-catalogo-subgrupos-planejado`, sobre a branch de semana e divisões, ainda não integrada. Decisões: [treino planejado](../decisoes/treino-planejado.md), [catálogo e busca](../decisoes/catalogo-e-busca.md) e [subgrupos](../decisoes/subgrupos-musculares.md).

- **Treino:** o app guarda o que estava previsto e a hora de cada série concluída. Nenhuma tela de estatística nova.
- **Biblioteca:** de 652 para 421 variações; busca por relevância, com nomes em português e inglês.
- **Grupos:** subgrupos em Costas, Ombros e Peito, e subgrupos próprios.
- **Dados:** Room **v12**, backup público **v12** e catálogo **v5**. Arquivos v2–v11 continuam importáveis; o app 0.9.1 não abre o v12.
- **Versão:** 0.9.2 (versionCode 14). Mudança de versão, push, PR e merge autorizados pelo Rhuan em 24/12/2026; a release é publicada por ele.
- **Verificação:** [registro de implementação](../implementacao/PLANEJADO-CATALOGO-SUBGRUPOS-IMPLEMENTACAO.md). **Homologação humana:** [aprovação geral do Rhuan em 24/12/2026](../homologacao/HOMOLOGACAO-PLANEJADO-CATALOGO-SUBGRUPOS.md).

## Telas de estatísticas

UX-FB-35, etapas 2 a 5, do Rhuan e do Henrique, e UX-FB-36, do Rhuan, com plano aprovado por ele em 25/12/2026. Branch `feature/UX-FB-35-36-estatisticas`, sobre `origin/main` em `139056f` (0.9.2). [Decisão](../decisoes/estatisticas.md).

- **Estatísticas:** abas Geral, Músculos, Exercícios e Plano, com detalhe por músculo ligado ao Histórico.
- **Exercício:** aba Recordes e gráfico de repetições na carga, também na biblioteca e no treino.
- **Histórico:** legenda no calendário e séries previstas no detalhe do treino. **Home:** recordes ao finalizar.
- **Refinamentos pedidos no mesmo dia:** período entre duas datas, ordem dos músculos, filtros por grupo em Exercícios, tela própria do exercício e volta ao ponto de origem a partir do Histórico.
- **Datas:** [um seletor só](../decisoes/seletor-de-datas.md) para todo o app, com calendário, rodas e opção de limpar no campo e no seletor.
- **Interação e janelas:** [explicações no "i", toque nos gráficos, filtros por plano, comparação na evolução e janelas padronizadas](../decisoes/estatisticas-interacao-e-dialogos.md).
- **Dados:** nada muda em Room (v12), backup (v12), DataStore ou catálogo.
- **Versão:** 0.10.0 (versionCode 15). Mudança de versão, push, PR e merge autorizados pelo Rhuan em 25/12/2026; a release é publicada por ele.
- **Verificação:** [registro de implementação](../implementacao/ESTATISTICAS-IMPLEMENTACAO.md). **Homologação humana:** [aprovação geral do Rhuan em 25/12/2026](../homologacao/HOMOLOGACAO-ESTATISTICAS.md).

## Versões do plano, ordem dos treinos, Configurações e janelas

UX-FB-37 a 39, do Rhuan, e UX-FB-40 e 41, do Henrique. Plano dos quatro primeiros aprovado pelo Henrique em 25/12/2026; o UX-FB-41 foi pedido por ele durante a implementação. Branch `feature/UX-FB-37-40-ajustes-e-versoes-do-plano`, sobre `origin/main` em `dcf1dad`.

- **Músculos:** cada período é comparado com a [meta que valia nele](../decisoes/versoes-do-plano.md), com seletor de versão e traço por semana no gráfico.
- **Início:** [ordem dos treinos](../decisoes/ordem-dos-treinos.md) pelo plano, com os concluídos por último ou alfabética.
- **Configurações e janelas:** [três grupos, sete dias para o início da semana e cantos de 16 dp](../decisoes/configuracoes-e-janelas.md).
- **Dados:** Room **v13** e backup público **v13**. Arquivos v2–v12 continuam importáveis; o app 0.10.0 não abre o v13. Catálogo sem mudança.
- **Versão:** 1.0.0 (versionCode 16). Integrada pelo [PR #12](https://github.com/henriqueleaop/LogGym/pull/12) em 27/12/2026 (merge `8ed5a40`), com a CI aprovada no commit `20e64b5` e merge autorizado pelo Henrique. [Release v1.0.0](https://github.com/henriqueleaop/LogGym/releases/tag/v1.0.0) publicada no mesmo dia, com autorização dele, sobre o merge. Na `main`, a primeira execução da CI falhou em dois testes de unidade por concorrência na preparação do teste (`Dispatchers.Main`); a repetição do job no mesmo commit passou.
- **Verificação:** [registro de implementação](../implementacao/VERSOES-DO-PLANO-IMPLEMENTACAO.md). **Homologação humana:** [aprovação geral do Henrique em 27/12/2026](../homologacao/HOMOLOGACAO-VERSOES-DO-PLANO.md).

## Exercícios pai e variações

UX-FB-30, do Rhuan e do Henrique, com plano e lista de exercícios aprovados pelo Henrique em 25/12/2026. Branch `feature/UX-FB-30-exercicios-pai-e-variacoes`, sobre a das versões do plano.

- **Biblioteca:** [48 exercícios pai](../decisoes/exercicios-pai-e-variacoes.md) no lugar de 421 linhas; as variações ficam dentro de cada um.
- **Plano, treino e histórico:** variação, equipamento, execução e meta em uma só folha, com opção de salvar na biblioteca.
- **Dados:** Room **v14**, backup público **v14** e catálogo **v6**. Arquivos v2–v13 continuam importáveis; versões anteriores do app não abrem o v14.
- **Versão:** 1.0.0 (versionCode 16). Integrada pelo [PR #12](https://github.com/henriqueleaop/LogGym/pull/12) em 27/12/2026 (merge `8ed5a40`), com a CI aprovada no commit `20e64b5` e merge autorizado pelo Henrique. [Release v1.0.0](https://github.com/henriqueleaop/LogGym/releases/tag/v1.0.0) publicada no mesmo dia, com autorização dele, sobre o merge. Na `main`, a primeira execução da CI falhou em dois testes de unidade por concorrência na preparação do teste (`Dispatchers.Main`); a repetição do job no mesmo commit passou.
- **Verificação:** [registro de implementação](../implementacao/EXERCICIOS-PAI-E-VARIACOES-IMPLEMENTACAO.md). **Homologação humana:** [aprovação geral do Henrique em 27/12/2026](../homologacao/HOMOLOGACAO-EXERCICIOS-PAI-E-VARIACOES.md).

## Subgrupos, máquinas, observações e resumo do treino

UX-FB-42, pedido pelo Henrique em 26/12/2026, na mesma branch dos exercícios pai.

- **Músculos:** [19 subgrupos novos](../decisoes/detalhes-do-exercicio-e-resumo.md), sem mudar os totais dos grupos.
- **Catálogo:** [só exercícios de força](../decisoes/exercicios-pai-e-variacoes.md#catálogo-v8-só-exercícios-de-força), com 35 exercícios pai, 288 variações, um único Abdominal e a [pegada separada da variação](../decisoes/exercicios-pai-e-variacoes.md#pegada-separada-da-variação).
- **Início e Configurações:** [fila por tempo sem treinar](../decisoes/ordem-dos-treinos.md) e [Limpar histórico](../decisoes/configuracoes-e-janelas.md#limpar-histórico) (UX-FB-43), com os grupos reordenados.
- **Meta e planos:** [meta em toques](../decisoes/detalhes-do-exercicio-e-resumo.md#meta-em-toques), já com o padrão marcado; [boas-vindas e planos prontos](../decisoes/configuracoes-e-janelas.md#boas-vindas-e-planos-prontos) refeitos.
- **Exercícios:** placas, anilhas e lados independentes como variações, observação por exercício e por variação, e lista completa de equipamentos no lugar de "Outro".
- **Telas:** ordenação do Início em um ícone e [cadastro de exercício](../decisoes/detalhes-do-exercicio-e-resumo.md#tela-de-cadastro) refeito em linhas; escolha de exercício em [duas etapas](../decisoes/detalhes-do-exercicio-e-resumo.md#folha-em-duas-etapas) e [período das Estatísticas](../decisoes/estatisticas-interacao-e-dialogos.md#período-e-lista-de-músculos) em um botão.
- **Treino:** tela de resumo ao concluir, com volume, recordes e evolução. Corrige o fechamento do app ao iniciar o descanso logo depois de abrir o treino.
- **Dados:** Room **v15**, backup público **v15** e catálogo **v8**. Arquivos v2–v14 continuam importáveis; versões anteriores do app não abrem o v15.
- **Versão:** 1.0.0 (versionCode 16). Integrada pelo [PR #12](https://github.com/henriqueleaop/LogGym/pull/12) em 27/12/2026 (merge `8ed5a40`), com a CI aprovada no commit `20e64b5` e merge autorizado pelo Henrique. [Release v1.0.0](https://github.com/henriqueleaop/LogGym/releases/tag/v1.0.0) publicada no mesmo dia, com autorização dele, sobre o merge. Na `main`, a primeira execução da CI falhou em dois testes de unidade por concorrência na preparação do teste (`Dispatchers.Main`); a repetição do job no mesmo commit passou.
- **Verificação:** [registro de implementação](../implementacao/DETALHES-DO-EXERCICIO-E-RESUMO-IMPLEMENTACAO.md). **Homologação humana:** [aprovação geral do Henrique em 27/12/2026](../homologacao/HOMOLOGACAO-DETALHES-DO-EXERCICIO-E-RESUMO.md).

## Destino do backup, campos de nome e telas vazias

UX-FB-44 a 47, pedidos pelo Henrique em 28/12/2026 depois de usar a 1.0.0. Branch `fix/UX-FB-44-47-backup-e-telas`.

- **Backup automático:** [o destino continua](../decisoes/S19-backup-automatico.md#destino-que-não-responde) quando a nuvem falha, com Reconectar e detalhes do problema.
- **Telas:** [campo de nome em até 3 linhas, nomes em até 2 nas listas e telas vazias com ação](../decisoes/telas-vazias-e-nomes.md).
- **Testes:** corrigida a concorrência que derrubou a CI na `main` em 27/12/2026.
- **Dados:** sem mudança no Room (v15), no backup (v15) e no catálogo (v8).
- **Versão:** 1.1.0 (versionCode 17). O Henrique decidiu em 28/12/2026 lançar as duas entregas juntas, depois de homologar. Integrada pelo [PR #13](https://github.com/henriqueleaop/LogGym/pull/13) no mesmo dia (merge `463c41a`), com a CI aprovada no commit `09e83bc` e merge autorizado por ele. [Release v1.1.0](https://github.com/henriqueleaop/LogGym/releases/tag/v1.1.0) publicada em seguida, também com autorização dele, sobre o merge.
- **Verificação:** [registro de implementação](../implementacao/BACKUP-E-TELAS-IMPLEMENTACAO.md). **Homologação humana:** [aprovada pelo Henrique em 28/12/2026](../homologacao/HOMOLOGACAO-BACKUP-E-TELAS.md), com autorização de push, PR, merge com a CI aprovada e release.

## Características da variação e tela de Exercícios

UX-FB-47 (parte 2), 48 e 49, pedidos pelo Henrique em 28/12/2026. Branch `feature/UX-FB-48-caracteristicas-da-variacao`, criada a partir da entrega anterior.

- **Variações:** [pegada, abertura, pegador, posição, pés e altura da polia](../decisoes/caracteristicas-da-variacao.md) combinam com o tipo, e cada combinação tem histórico próprio.
- **Trocas:** folhas próprias para trocar variação e trocar exercício.
- **Nomes:** título curto com os detalhes embaixo. O nome digitado não muda.
- **Tela de Exercícios:** busca, ordem, filtros, variações agrupadas pelo exercício pai e variações comuns para salvar.
- **Início e treino:** nomes curtos com a cor do treino no Início, onde fica também a ordem dos treinos; observação do exercício atrás de um ícone no treino.
- **Músculos:** [participação revista](../decisoes/participacao-muscular.md) em 163 das 288 variações, com base em estudos, e editável ao [trocar a variação](../decisoes/caracteristicas-da-variacao.md#participação-na-troca).
- **Dados:** Room **v16**, backup público **v16** e catálogo **v11**. Arquivos v2–v15 continuam importáveis; versões anteriores do app não abrem o v16.
- **Versão:** 1.1.0 (versionCode 17). O Henrique decidiu em 28/12/2026 lançar as duas entregas juntas, depois de homologar. Integrada pelo [PR #13](https://github.com/henriqueleaop/LogGym/pull/13) no mesmo dia (merge `463c41a`), com a CI aprovada no commit `09e83bc` e merge autorizado por ele. [Release v1.1.0](https://github.com/henriqueleaop/LogGym/releases/tag/v1.1.0) publicada em seguida, também com autorização dele, sobre o merge.
- **Verificação:** [registro de implementação](../implementacao/CARACTERISTICAS-DA-VARIACAO-IMPLEMENTACAO.md). **Homologação humana:** [aprovada pelo Henrique em 28/12/2026](../homologacao/HOMOLOGACAO-CARACTERISTICAS-DA-VARIACAO.md), com autorização de push, PR, merge com a CI aprovada e release.

## Cabeçalho do exercício no treino

UX-FB-52, da conversa do Henrique com o Rhuan em 28/12/2026. Plano aprovado pelo Henrique em 29/12/2026. Commits direto na `main`.

- **Cabeçalho:** [nome e uma linha](../decisoes/caracteristicas-da-variacao.md#no-treino-em-andamento), sem a meta, sem o "i" e com o histórico no menu. A observação fica no caderninho, com um ponto de aviso.
- **Séries:** fileiras "Esquerdo" e "Direito" no unilateral, e "+" estreito ao lado da última série.
- **Detalhes:** folha com etiquetas, números em destaque e músculos em barras, ao tocar no nome ou pelo menu.
- **Duas versões:** o Henrique recusou a primeira ao ver as capturas e escolheu este desenho em 29/12/2026.
- **Dados e versão:** sem mudança. Room v16, backup v16, catálogo v11 e versão 1.1.0.
- **Verificação em 29/12/2026, no Windows 11:** `assembleDebug testDebugUnitTest lintDebug assembleDebugAndroidTest` aprovado, com 821 testes JVM, nenhuma falha e 3 ignorados, todos do `DemoBackupGenerator`; lint sem erros, com 28 avisos. Os 380 testes instrumentados passaram, sem ignorados, divididos entre dois emuladores com API 37 e tela 320×640 dp. Os resultados são da segunda versão. Sete regras quebradas de propósito, somando as duas versões, foram detectadas.
- **Capturas conferidas:** 320 e 411 dp, claro e escuro, fontes 1× e 1,5×. TalkBack não foi testado.
- **Homologação humana:** pendente.
- **No backlog, sem autorização de implementação:** UX-FB-53, 54 e 55.

## Músculos e séries diretas

UX-FB-56, a partir de uma revisão externa enviada pelo Henrique. Plano aprovado por ele em 29/12/2026. Branch `feature/ux-fb-56-musculos`, criada a partir da `main` local em `e170524`.

- **Séries diretas:** [também para o músculo que participa com 1](../decisoes/musculos-e-series-diretas.md), como o glúteo no agachamento.
- **Grupos:** Braquial e Tibial anterior viram grupos; Braquiorradial e Manguito rotador, subgrupos. Abdutores sai das novas escolhas, e a abdução conta só em Glúteos.
- **Alcance:** [111 das 288 variações oferecidas](../implementacao/UX-FB-56-ANTES-E-DEPOIS.md) mudam em algo nas Estatísticas, e 13 têm a participação reescrita.
- **Dados e versão:** catálogo **v12**. Room v16, backup v16 e versão 1.1.0 não mudam.
- **Verificação em 29/12/2026, no Windows 11:** `assembleDebug testDebugUnitTest lintDebug assembleDebugAndroidTest` aprovado, com 829 testes JVM, nenhuma falha e 3 ignorados, todos do `DemoBackupGenerator`; lint sem erros, com 28 avisos. Os 383 testes instrumentados passaram, sem ignorados, divididos entre dois emuladores com API 37 e tela 320×640 dp. Na primeira tentativa dos dois testes novos, um emulador travou com "System UI não responde" e os dois falharam nele; passaram depois de reiniciá-lo.
- **Mutações:** nove quebras propositais foram detectadas, em séries diretas, nomes reservados no backup, troca de exercício, subgrupo de Abdutores, assinatura da v11, filtro da biblioteca (duas), braquial em Bíceps e Abdutores nas escolhas. Uma primeira mutação do filtro passou despercebida porque o trecho era redundante; ele foi removido.
- **Capturas conferidas:** 320 dp, claro com fonte 1× e escuro com fonte 1,5×. TalkBack e aparelho físico não foram testados.
- **Homologação humana:** pendente.

### Posição e abertura dos pés

UX-FB-58, pedido pelo Henrique em 29/12/2026, ao testar a UX-FB-56. Mesma branch.

- **Entrega:** [dois campos independentes](../decisoes/caracteristicas-da-variacao.md#posição-e-abertura-dos-pés) no lugar de "Pés". O leg press aceita pés baixos e afastados ao mesmo tempo.
- **Dados:** nenhum código gravado muda. Room v16, backup v16 e catálogo v12 continuam.
- **Verificação em 29/12/2026, no Windows 11:** `assembleDebug`, `assembleDebugAndroidTest` e 834 testes JVM aprovados, com 3 ignorados, todos do `DemoBackupGenerator`. O lint quebrou por erro interno da ferramenta na primeira execução, junto com os emuladores, e passou ao rodar sozinho: sem erros, com 28 avisos.
- **Testes instrumentados:** 385 casos, em dois emuladores com API 37 e tela 320×640 dp. Na primeira rodada, 373 passaram e 12 falharam com a máquina sem memória: dez por falta de foco na janela, uma por um menu ainda aberto e uma por erro no próprio teste novo, corrigido. As 12 passaram ao repetir. Não houve uma rodada única sem falhas.
- **Mutações:** cinco quebras propositais detectadas, no nome, na linha de detalhes, na busca, nas opções do agachamento livre e na separação dos campos.
- **Capturas conferidas:** 320 dp, claro com fonte 1× e escuro com fonte 1,5×.
- **Homologação humana:** pendente.

### Apoio, cotovelo e manopla

UX-FB-59, pedido pelo Henrique em 29/12/2026, a partir da mesma revisão externa. Mesma branch.

- **Entrega:** [posição, inclinação e apoio do corpo em campos separados](../decisoes/caracteristicas-da-variacao.md#apoio-cotovelo-e-manopla); caminho do cotovelo nas remadas, que muda a participação sugerida de uma variação nova; e manopla individual, giratória e alça de nylon.
- **Catálogo:** a remada baixa e o tríceps unilaterais na polia deixam de trazer um pegador de duas mãos. Entra na v12, da 1.2.0.
- **Dados:** nenhum código gravado muda. Room v16, backup v16 e versão 1.1.0 continuam.
- **Verificação em 29/12/2026, no Windows 11:** `assembleDebug assembleDebugAndroidTest testDebugUnitTest lintDebug` aprovado, com 844 testes JVM, nenhuma falha e 3 ignorados, todos do `DemoBackupGenerator`; lint sem erros, com 28 avisos. Os 387 testes instrumentados passaram em uma rodada, sem ignorados, divididos entre dois emuladores com API 37 e tela 320×640 dp.
- **Defeito encontrado pelos testes e corrigido:** na primeira execução, a correção do catálogo fazia o app recusar backups até a v15.
- **Mutações:** onze quebras propositais detectadas, em abertura e triângulo no unilateral, perfil do cotovelo, lombar, conferência de backup, migração, cadastro, busca, assinatura da v11 e separação do apoio (duas).
- **Capturas conferidas:** 320 dp, claro com fonte 1× e escuro com fonte 1,5×. TalkBack e aparelho físico não foram testados.
- **Homologação humana:** pendente.

### Regras de participação, músculos e carga

UX-FB-60, pedido pelo Henrique em 29/12/2026: concluir tudo o que faltava da revisão externa. Mesma branch.

- **Participação:** sai de [219 regras](../decisoes/regras-de-participacao.md) com motivo e evidência, conforme exercício, tipo, equipamento e características. Vale para o catálogo e para uma variação que ninguém cadastrou.
- **Músculos:** Romboides, Serrátil anterior, Flexores do quadril, Adutor magno, cabeça curta do bíceps femoral, rotadores do ombro, pronadores e supinador ganham linha própria. Estatísticas também mostra os músculos por função.
- **Variações:** 28 características, cinco equipamentos novos, 39 variações a mais nas escolhas, desenhos nas opções e filtro de compostos e isolados.
- **Carga e histórico:** a pessoa diz o que o número representa, e o app pergunta antes de mexer em treinos feitos.
- **Dados:** Room **v17**, backup **v17** e catálogo v12, da 1.2.0.
- **Item por item, com o que ficou de fora:** [implementação](../implementacao/UX-FB-60-IMPLEMENTACAO.md).
- **Verificação em 29/12/2026, no Windows 11:** 885 testes JVM, nenhuma falha e 3 ignorados, todos do `DemoBackupGenerator`; lint sem erros, com 28 avisos. Os 399 testes instrumentados passaram em uma rodada, sem ignorados, divididos entre dois emuladores com API 37 e tela 320×640 dp. As 20 mutações foram detectadas. [Rodadas anteriores e o que falhou nelas](../implementacao/UX-FB-60-IMPLEMENTACAO.md#verificação).
- **Homologação humana:** pendente.

### Ordem das listas

UX-FB-61, pedido pelo Henrique em 29/12/2026, durante a UX-FB-60. Mesma branch.

- **Entrega:** [listas em ordem alfabética](../decisoes/ordem-das-listas.md) em todo o app, com um comparador só. Medidas, datas, números, relevância e a ordem definida pela pessoa ficam como estavam.
- **Dados:** só exibição. Nada muda em Room, backup ou catálogo.
- **Verificação:** junto com a UX-FB-60. Seis mutações detectadas. A ordem alfabética também foi testada nos empates da busca e piorou os resultados; ali continua o mais comum primeiro.
- **Homologação humana:** pendente.

### Outro lado, meta no treino e volume do plano

UX-FB-53, 62 e 63, pedidos pelo Henrique em 29/12/2026. Mesma branch.

- **Outro lado:** marcar um lado leva [carga e repetições ao outro](../decisoes/lado-meta-e-volume-do-plano.md#ux-fb-62-repetir-no-outro-lado), com opção em Ajustes ligada por padrão.
- **Meta no treino:** séries, faixa e descanso [mudam sem sair do treino](../decisoes/lado-meta-e-volume-do-plano.md#ux-fb-63-meta-e-descanso-durante-o-treino), pelo menu, pelos detalhes ou pelo cartão do descanso. O plano só muda se a pessoa pedir.
- **Volume:** aba na tela do plano com as [séries por músculo](../decisoes/lado-meta-e-volume-do-plano.md#ux-fb-53-volume-do-plano), em grupos ou subgrupos.
- **Documento novo:** [variações e ativação muscular](../produto/VARIACOES-E-ATIVACAO.md), com todas as combinações que mudam a participação.
- **Dados:** Room v17 não muda. A opção de Ajustes entra no backup v17, da 1.2.0.
- **Versão:** 1.2.0 (versionCode 18). Integrada pelo [PR #14](https://github.com/henriqueleaop/LogGym/pull/14) em 30/12/2026 (merge `1ce1da1`), com a CI aprovada no commit `125bbda` e lançamento autorizado pelo Henrique. [Release v1.2.0](https://github.com/henriqueleaop/LogGym/releases/tag/v1.2.0) publicada em seguida. Reúne também as UX-FB-52, 56, 58 a 61, 64 a 68, 71 e 72. O Henrique definiu em 29/12/2026 que tudo sai nela.
- **Verificação em 29/12/2026, no Windows 11:** suíte JVM com 898 casos, 0 falhas e 3 ignorados previstos (`DemoBackupGenerator`); lint com 0 erros e 28 avisos, como antes. Na primeira rodada, um teste de backup passou do limite de 5 s com os emuladores ligados; sozinho e na suíte repetida, passou. Suíte de tela com 405 casos em dois emuladores Android 17 (API 37), 320 × 640 dp: 403 aprovados e 2 falhas de arraste na tela do plano. As abas novas tomaram 48 dp da lista, e o ponto de soltar caiu na faixa que rola a tela. Os dois testes passaram a rolar antes de arrastar, e as duas classes foram aprovadas por inteiro nos dois emuladores (14 casos em cada). A suíte de tela completa não foi repetida depois desse ajuste, que só mudou os testes. No APK 1.2.0 final passaram `SessionRepositoryTest`, `PlanVolumeFlowTest` e os dois fluxos de treino novos (66 casos).
- **Mutação manual:** 18 regras quebradas. Os testes detectaram 17; a restante (reduzir a meta não apaga uma série com um lado feito) ganhou um teste, que passou a detectá-la.
- **Homologação humana:** pendente, com [roteiro](../homologacao/HOMOLOGACAO-1.2.0.md).

### Tela do exercício e Onde

UX-FB-64 e 65, pedidos pelo Henrique em 29/12/2026. Mesma branch, também para a 1.2.0.

- **Tela do exercício:** [cartões por assunto](../decisoes/tela-do-exercicio-e-onde.md#ux-fb-64-tela-do-exercício), última carga em cada variação e ações nos detalhes, sem lápis e lixeira nas linhas.
- **Martelo no Scott:** [Variação e Onde](../decisoes/tela-do-exercicio-e-onde.md#ux-fb-65-martelo-no-banco-scott) são dois campos na Rosca e na Flexão de braços, com todas as combinações.
- **Dados:** Room, backup e catálogo ficam nas mesmas versões. Uma variação nova no catálogo v12: 328 oferecidas, 698 no total.
- **Verificação em 29/12/2026, no Windows 11:** suíte JVM com 903 casos, 0 falhas e 3 ignorados previstos (`DemoBackupGenerator`); lint com 0 erros e 28 avisos, como antes. Suíte de tela com 406 casos em dois emuladores Android 17 (API 37), 320 × 640 dp: 405 aprovados e 1 falha, de um teste que procurava o lápis retirado da linha. Ajustado o teste, ele passou, junto com os fluxos da biblioteca, da escolha guiada e do histórico. Depois da suíte completa mudou só como os músculos aparecem nas variações comuns; ela não foi repetida inteira. Capturas conferidas em claro com fonte 1× e em escuro com 1,5×.
- **Mutação manual:** 12 regras quebradas, todas detectadas.
- **Homologação humana:** pendente, com [roteiro](../homologacao/HOMOLOGACAO-1.2.0.md).

### Desenhos e cotovelo pela pegada

UX-FB-66 e 67, pedidos pelo Henrique em 30/12/2026. Mesma branch, também para a 1.2.0.

- **Desenhos:** [orientação da pegada refeita e um desenho para cada equipamento](../decisoes/regras-de-participacao.md). Pegador fixo da máquina e Apoio almofadado, que não tinham desenho, ganharam o seu.
- **Remada:** [pegada fechada e neutra já vale como cotovelo rente](../decisoes/caracteristicas-da-variacao.md#cotovelo-deduzido-da-pegada), sem pergunta.
- **Dados:** Room, backup e catálogo ficam nas mesmas versões. A dedução não é gravada.
- **Verificação em 30/12/2026, no Windows 11:** suíte JVM com 904 casos, 0 falhas e 3 ignorados previstos (`DemoBackupGenerator`); lint com 0 erros e 28 avisos, como antes. Suíte de tela com 407 casos em dois emuladores Android 17 (API 37), 320 × 640 dp: 406 aprovados e 1 falha, `PrescriptionClearAndPrefillFlowTest`, que não achou a opção Tempo ao abrir o menu do tipo de registro. Repetido duas vezes no mesmo código, passou nas duas; a causa da intermitência não foi investigada. Capturas conferidas em claro 1,0× e escuro 1,5×.
- **Mutação manual:** 4 regras quebradas, todas detectadas.
- **Homologação humana:** pendente, com [roteiro](../homologacao/HOMOLOGACAO-1.2.0.md).

### Revisão científica das regras e planos prontos

UX-FB-68, aprovada pelo Henrique em 30/12/2026. Mesma branch, também para a 1.2.0.

- **Regras:** [cerca de 20 corrigidas](../decisoes/regras-de-participacao.md#7-revisão-científica-ux-fb-68), com 39 variações mudando de participação, 27 delas oferecidas. São 219 regras.
- **Planos prontos:** Full Body 3x, Push / Pull / Legs, Bro Split e Upper / Lower ganham o que faltava de posterior de coxa, abdômen ou ombro posterior.
- **Dados:** Room, backup e catálogo ficam nas mesmas versões. As assinaturas v1 a v11 não mudam. A participação ajustada pela pessoa e os planos já criados também não.
- **Verificação em 30/12/2026, no Windows 11:** suíte JVM com 907 casos, 0 falhas e 3 ignorados previstos (`DemoBackupGenerator`); lint com 0 erros e 28 avisos, como antes. Suíte de tela com 407 casos em dois emuladores Android 17 (API 37), 320 × 640 dp: 406 aprovados e 1 falha, de um teste que somava o glúteo com o valor antigo do leg press. Ajustado o teste, a classe dele passou inteira (11 casos).
- **Mutação manual:** 14 regras e 2 planos quebrados, todos detectados.
- **Homologação humana:** pendente, com [roteiro](../homologacao/HOMOLOGACAO-1.2.0.md). **Falta a revisão por profissional de educação física.**

### Cores do treino e textos de Ajustes

UX-FB-71 e UX-FB-72, pedidas pelo Henrique em 30/12/2026. Mesma branch, também para a 1.2.0.

- **Blocos de série no tema claro:** brancos com contorno, como os cartões; o contorno da série atual cerca o bloco inteiro, nos dois temas. [Regra](../decisoes/caracteristicas-da-variacao.md#no-treino-em-andamento).
- **Ajustes, backup automático e Exportar:** as explicações vão para o "i"; os avisos de segurança e de arquivos apagados continuam à vista. [Regra](../decisoes/configuracoes-e-janelas.md#explicações-e-avisos).
- **Dados:** nada muda em Room, backup ou catálogo.
- **Verificação em 30/12/2026, no Windows 11:** suíte JVM com 907 casos, 0 falhas e 3 ignorados previstos (`DemoBackupGenerator`); lint com 0 erros e 28 avisos, como antes. Suíte de tela com 409 casos em um emulador Android 17 (API 37), 320 × 640 dp: 407 aprovados e 2 falhas.
- **As duas falhas:** o "i" de "Início da semana" recebia o toque da linha, e foi retirado; e um teste da evolução do exercício falhava quando criava dois treinos no mesmo segundo, o que já podia acontecer antes, e agora os separa por um minuto. Depois dos ajustes, as nove classes ligadas à mudança passaram inteiras, com 46 casos. A suíte de tela completa não foi repetida.
- **Mutação manual:** contorno, posição do "i" e aviso de criptografia quebrados, todos detectados.
- **Homologação humana:** pendente, com [roteiro](../homologacao/HOMOLOGACAO-1.2.0.md).

### Patch 1.2.1

UX-FB-73 a 78, pedidas pelo Henrique em 30 e 31/12/2026. Direto na `main`, a pedido dele.

- **Menos ajuda é evolução:** nos exercícios com ajuda da máquina, menos carga conta como avanço em recordes, evolução e resumo. [Regra](../decisoes/regras-de-participacao.md#menos-ajuda-é-evolução-ux-fb-73).
- **Volume do plano:** mais de uma divisão ao mesmo tempo e expansão refeita, com um quadradinho por série. [Regra](../decisoes/lado-meta-e-volume-do-plano.md#escolher-mais-de-uma-divisão-ux-fb-74).
- **Treino em andamento:** "Ver detalhes" sai do menu ⋮. [Regra](../decisoes/caracteristicas-da-variacao.md#no-treino-em-andamento).
- **Falhas do backup:** um bloco só, com o problema, o que fazer e as ações. [Regra](../decisoes/configuracoes-e-janelas.md#falhas-do-backup).
- **"Por que esses músculos?":** abre e recolhe na mesma linha, com tópicos e nível de evidência.
- **Dados:** nada muda em Room v17, backup v17 ou catálogo v12.
- **Versão:** 1.2.1 (versionCode 19), publicada em 31/12/2026 na [release v1.2.1](https://github.com/henriqueleaop/LogGym/releases/tag/v1.2.1), com o mesmo certificado da 1.2.0. A [CI](https://github.com/henriqueleaop/LogGym/actions/runs/52906860864) aprovou o commit `f1bae39`, com build, testes JVM, lint e testes instrumentados.
- **Verificação em 31/12/2026, no Windows 11:** suíte JVM com 914 casos, 1 falha e 3 ignorados previstos (`DemoBackupGenerator`). A falha era do próprio teste novo, que dava o mesmo id a duas divisões; corrigido, `PlanVolumeTest` passou inteiro, e a suíte completa não foi repetida. Lint com 0 erros e 29 avisos, 1 a mais que na 1.2.0 (`PluralsCandidate`).
- **Telas:** 15 classes ligadas às mudanças, 101 casos, todos aprovados em um emulador Android 17 (API 37), 320 × 640 dp, tema claro. Volume e avisos do backup também passaram no tema escuro com fonte 1,5×. A suíte de tela completa não foi repetida.
- **Mutação manual:** 9 quebras nas regras da ajuda e do volume, todas detectadas.
- **Homologação humana:** aprovada pelo Henrique em 31/12/2026, no emulador, sem resultado por passo ([roteiro](../homologacao/HOMOLOGACAO-1.2.1.md)).

### Depois da 1.2.1

- **Legenda "Parcial" nas Estatísticas (UX-FB-57):** o card Frequência só a mostra quando o mapa tem um treino parcial. Direto na `main`, autorizado pelo Henrique em 31/12/2026, ainda sem versão. Nada muda nos dados.
- **Verificação em 31/12/2026, no Windows 11:** suíte JVM com 915 casos, 0 falhas e 3 ignorados previstos (`DemoBackupGenerator`); lint com 0 erros e 29 avisos, como na 1.2.1. No emulador Android 17 (API 37), 320 × 640 dp, `ActivityCardTest` e `StatisticsTabsFlowTest`, com 13 casos, passaram.
- **Teste ajustado:** o da evolução do exercício falhou uma vez porque conferia o número antes de os dados carregarem. Agora espera o número, com as mesmas conferências.
- **Mutação manual:** a regra do dia futuro e a condição na tela quebradas, as duas detectadas.
- **Homologação humana:** pendente.
