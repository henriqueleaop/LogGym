# Backlog de UX e produto

Situação reconciliada com o código 0.6.1 e o histórico de integração local em 19/12/2026. O [registro original de propostas e feedbacks](historico/BACKLOG-UX-REGISTROS.md) preserva datas, estimativas, contexto e critérios. Os itens abertos requerem refinamento e autorização conforme a [política de tarefas](TAREFAS.md).

## Propostas em aberto

| ID / origem | Proposta | Refinamento necessário |
| --- | --- | --- |
| UX-FB-08 (09/12, Rhuan) | Gráfico de evolução de carga por exercício | Métricas, período, dimensões e tratamento de unilateral e parciais |
| UX-FB-09 (19/12, Henrique) | Filtros e consultas no histórico | Exercício, grupo muscular, divisão, período, combinação de filtros e forma de apresentação |
| UX-FB-10 (19/12, hlp) | Média semanal a partir do primeiro treino registrado | Hoje divide sempre por 4 semanas; definir janela e semanas contadas |
| UX-FB-11 (19/12, hlp) | Tirar os tons por carga do mapa de frequência | Reverte regra da S16; definir a aparência do registro parcial |
| UX-FB-12 (19/12, hlp) | Alinhar os quadradinhos nas Estatísticas | Captura do desalinhamento e aparelho |
| UX-FB-13 (19/12, hlp) | Expandir a base de exercícios e agrupá-los | Quantidade, fonte, critério de agrupamento e chaves estáveis (RF-148) |
| UX-FB-14 (19/12, hlp) | Marcações de variação (bilateral, unilateral, alternada, polia, halter, máquina, barra) que alteram o volume | Regra de cada variação, efeito retroativo, migração, backup e revisão da S1-04 (sem campo de equipamento) |
| UX-FB-15 (19/12, hlp) | Descanso entre os lados em exercícios unilaterais | Tipos de registro, duração e se é geral ou por exercício |
| UX-FB-16 (19/12, hlp) | Atalho para editar um exercício pela tela do plano | Cadastro ou meta (a meta já é editável ali) |
| UX-FB-17 (19/12, hlp) | Trocar um exercício por outro | Plano, treino em andamento ou ambos; metas e séries já concluídas |
| UX-FB-18 (19/12, hlp) | Manter o foco no exercício reordenado no treino em andamento | Reproduzir a volta ao topo como defeito; indicativo visual complementar |
| UX-FB-19 (19/12, Rhuan) | Editar exercício na mesma tela do cadastro, em vez de modal | Alterações não salvas e retorno à lista; planejar com UX-FB-16 |
| UX-FB-20 (19/12, Rhuan) | Filtros de grupo muscular em ordem alfabética na aba Exercícios | Ordenar pelo rótulo, com acentos, mantendo "Todos" em primeiro |
| Decisão S15 | Abrir o histórico pela célula do mapa de frequência | Rota com data selecionada, navegação e restauração do contexto |
| Limite da S15 | Adicionar, trocar ou reordenar exercícios ao editar um treino concluído | Identidade histórica e efeito sobre volume e estatísticas |
| Limite da S15 | Desfazer a exclusão de um treino | Retenção dos dados e janela para desfazer |
| Backlog S4–S7 | Compactação dos cards | Reavaliar a necessidade após os redesenhos da S7 e da S11 |
| Backlog S4–S7 | Pré-preenchimento por exercício | Precedência da preferência global e regras para exercícios individuais |
| RF-135 | Fotos dos exercícios nativos | Origem dos arquivos, identificação e apresentação |
| RF-136 (parcial) | Registro por distância | Unidade, prescrição, registro, métricas e compatibilidade |
| RF-139 | Alternância kg/lb | Conversão, precisão, armazenamento e exibição |

O texto original dos pedidos UX-FB-10 a UX-FB-20, com os pontos a refinar em detalhe, está no [registro histórico](historico/BACKLOG-UX-REGISTROS.md#mensagens-de-19122026-hlp).

UX-FB-08 e UX-FB-09 possuem relação com o histórico individual existente e podem compartilhar as mesmas consultas. Para perguntas como “quantas séries de panturrilha fiz esta semana”, é preciso decidir a inclusão de treinos parciais, usar a identidade histórica do exercício e manter as regras de contagem da S16 (uma série unilateral conta como uma série e tempo não contribui com volume). O pedido original prevê consultas agregadas em SQL.

Os itens originalmente fora do MVP, como supersets, RPE, recordes, sincronização e criptografia do backup, permanecem nas [limitações da especificação](../especifica_o_funcional_loggym.md#18-escopo-explicitamente-fora-do-mvp). Não há estimativa ou sprint atribuída neste levantamento.

A decisão S15 menciona um roadmap aprovado de S15 a S20, e a S16 registra a antecipação do unilateral da S18. Não há detalhamento completo desse roadmap nos documentos locais; os itens acima representam o que pôde ser recuperado dos registros disponíveis.

## Feedbacks entregues

| ID | Pedido | Situação técnica |
| --- | --- | --- |
| UX-NAV-01 | Navegação principal inferior | S7 / PR #16; refinada na S12 / PR #23 |
| UX-FB-01 | Descanso em segundo plano com notificação | PRs #29 e #31 |
| UX-FB-02 | Feedback de finalizar treino, fim e pulo do descanso | PRs #29 e #31; aviso de fim de descanso no cartão e notificação conforme contexto, snackbar redundante removida. Conclusão evoluiu na S16 |
| UX-FB-03 | Som de fim do descanso pelo canal de mídia | PRs #29 e #31 |
| UX-FB-04 | Exercícios livres na sessão em andamento | PR #28 |
| UX-FB-05 | Oferecer sincronização de alterações da divisão com o rascunho | PR #28 |
| UX-FB-06 | Excluir treino do histórico | S15 / PR #32 |
| UX-FB-07 | Calendário no histórico | S15 / PR #32 |
| Feedback 09/12 | Alinhamento da divisão, arraste e destaque de meta de repetições | PR #27 |
| Feedback 19/12 | Reordenação na sessão, cronômetro de séries, exercício unilateral, fim do treino e cores de divisão | S16 / PR #33 |
| Feedback 19/12 | Cores e unilateral retroativos, anotação por exercício, apresentação de unilateral | Patch 0.6.1 / PR #34 |

Consulte as [entregas](SPRINTS.md) para os commits de integração e [decisões S15/S16](decisoes/) para as regras. O status técnico registra o código integrado; as evidências humanas ficam nos [registros de homologação](README.md#verificações-e-pendências-registradas).
