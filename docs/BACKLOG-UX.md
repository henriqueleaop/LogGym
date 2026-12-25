# Backlog de UX e produto

Situação em 24/12/2026, após a [S17](decisoes/S17-melhorias-backlog.md) e a [S18](decisoes/S18-refinamentos-treino-catalogo.md), entregues pelo [PR #2](https://github.com/henriqueleaop/LogGym/pull/2) e incluídas na versão 0.7.0. O [registro original de propostas e feedbacks](historico/BACKLOG-UX-REGISTROS.md) preserva datas, estimativas, contexto e critérios. Os itens abertos requerem refinamento e autorização conforme a [política de tarefas](TAREFAS.md).

## Propostas em aberto

| ID / origem | Proposta | Refinamento necessário |
| --- | --- | --- |
| UX-FB-30 (Rhuan) | **Reorganização do catálogo e seleção de variações na prescrição.** Biblioteca por exercícios-base (Supino reto, inclinado, declinado); variação, equipamento, execução e meta escolhidos na mesma configuração, no plano e no exercício livre, só com combinações válidas | Critérios de agrupamento, combinações com mais de uma variação, compatibilidade de históricos, planos e backups, e migração. Revê a árvore por família da S18 |
| UX-FB-37 (Rhuan, 25/12/2026) | **Início da semana em um dropdown, com qualquer dia.** Em Configurações, a escolha passa a ser um dropdown com os sete dias, na ordem da semana: Domingo, Segunda-feira, Terça-feira, Quarta-feira, Quinta-feira, Sexta-feira e Sábado. Hoje são três opções em lista (domingo, segunda e sábado) | Compatibilidade do backup: a 0.9.2 recusa um arquivo com um dia que ela não conhece, então pode ser preciso uma nova versão do formato. Amplia o [UX-FB-31](decisoes/inicio-da-semana.md) |
| UX-FB-38 (Rhuan, 25/12/2026) | **Ajuste de todos os modais.** O arredondamento das bordas parece alto e as janelas não parecem harmônicas entre si | Raio das bordas e quais janelas destoam. Revê o [padrão de janelas](decisoes/estatisticas-interacao-e-dialogos.md#janelas) da 0.10.0 e deve incluir as que têm arranjo próprio, como o seletor de datas e "Tudo feito" |
| UX-FB-39 (Rhuan, 25/12/2026) | **Melhoria da tela de Configurações.** Agrupar configurações relacionadas, quando fizer sentido, e melhorar a UI e a UX | Quais grupos criar, a ordem e o que muda em cada opção. O [UX-FB-37](#propostas-em-aberto) mexe na mesma tela |
| UX-FB-41 (Henrique, 25/12/2026) | **Ordenação personalizada dos treinos.** Na tela inicial, um controle para escolher a ordem das divisões: padrão (a do plano), concluídos por último ou alfabética. Muda só a exibição, sem alterar o plano | O que conta como concluído e quando volta a pendente, se a escolha fica guardada e se entra no backup. [Pedido](historico/BACKLOG-UX-REGISTROS.md#ordenação-personalizada-dos-treinos-henrique-25122026) |
| UX-FB-35, restante (Rhuan e Henrique) | **Mais estatísticas**: queda de rendimento entre séries, descanso real, comparação entre lados e histórico de mudanças do plano | Definição de cada número, com mais treinos registrados. A hora das séries só existe desde a 0.9.2 |
| UX-FB-35, restante (Rhuan e Henrique) | **1RM estimado** | Não escolhido em 25/12/2026. Continua fora pela seção 18 da especificação |
| UX-FB-35, restante (Rhuan e Henrique) | **RIR e peso corporal** | Campos novos, com tela, Room e backup |

O UX-FB-30, de 21/12/2026, está só registrado ([reorganização do catálogo](historico/BACKLOG-UX-REGISTROS.md#reorganização-do-catálogo-e-seleção-de-variações-na-prescrição-rhuan-21122026)).

Textos originais de 23/12/2026: [limpeza da base](historico/BACKLOG-UX-REGISTROS.md#limpeza-da-base-de-exercícios-henrique-23122026), [grupos em dois níveis](historico/BACKLOG-UX-REGISTROS.md#grupos-musculares-em-dois-níveis-rhuan-23122026) e [novas estatísticas](historico/BACKLOG-UX-REGISTROS.md#novas-estatísticas-rhuan-e-henrique-23122026).

Os UX-FB-24 a 26 foram implementados na S20, e os UX-FB-21, 22, 23, 27, 28 e 29, na S21.

RF-135 (fotos dos exercícios nativos), RF-136 (registro por distância, parcial) e RF-139 (alternância kg/lb) foram deixados fora da S17 e retirados do backlog em 20/12/2026, por decisão do responsável. Os requisitos continuam na especificação como registro histórico.

O backup automático de mão única foi implementado na [S19](decisoes/S19-backup-automatico.md) e dado como concluído pelo Rhuan em 21/12/2026. Os itens originalmente fora do MVP, como supersets, RPE, sincronização e criptografia do backup, permanecem nas [limitações da especificação](../especifica_o_funcional_loggym.md#18-escopo-explicitamente-fora-do-mvp). Não há estimativa ou sprint atribuída neste levantamento.

A decisão S15 menciona um roadmap aprovado de S15 a S20, e a S16 registra a antecipação do unilateral da S18. Não há detalhamento completo desse roadmap nos documentos locais; os itens acima representam o que pôde ser recuperado dos registros disponíveis.

## Implementados na 0.10.0

Plano aprovado pelo Rhuan em 25/12/2026. [Homologação](homologacao/HOMOLOGACAO-ESTATISTICAS.md) aprovada por ele na mesma data.

| ID | Entrega | Decisão |
| --- | --- | --- |
| UX-FB-35, etapas 2 a 5 | Estatísticas em quatro abas: volume por músculo, recordes e aderência ao plano. Recordes também na folha do exercício e ao finalizar. Com período personalizado, ordenação e filtros por grupo e plano | [Estatísticas](decisoes/estatisticas.md), [interação e janelas](decisoes/estatisticas-interacao-e-dialogos.md) |
| UX-FB-36 | Legenda de cores no calendário do Histórico | [Estatísticas](decisoes/estatisticas.md#telas) |

## Implementados na 0.9.2

Planos aprovados pelo Rhuan em 24/12/2026. [Semana e divisões](homologacao/HOMOLOGACAO-SEMANA-DIVISOES.md) e [planejado, catálogo e subgrupos](homologacao/HOMOLOGACAO-PLANEJADO-CATALOGO-SUBGRUPOS.md) foram homologados por ele na mesma data.

| ID | Entrega | Decisão |
| --- | --- | --- |
| UX-FB-31 | Dia de início da semana no calendário, nos filtros e nas Estatísticas, com backup v11 | [Início da semana](decisoes/inicio-da-semana.md) |
| UX-FB-32 | Exercício movido entre divisões por arraste ou menu, com aviso ao segurar a alça | [Exercício entre divisões](decisoes/exercicio-entre-divisoes.md) |
| UX-FB-33 | Biblioteca com 421 variações, nomes completados e busca por relevância | [Catálogo e busca](decisoes/catalogo-e-busca.md) |
| UX-FB-34 | Subgrupos em Costas, Ombros e Peito, e subgrupos próprios | [Subgrupos](decisoes/subgrupos-musculares.md) |
| UX-FB-35, etapa 1 | Treino planejado e hora de cada série guardados, com backup v12 | [Treino planejado](decisoes/treino-planejado.md) |

Textos originais: [início da semana](historico/BACKLOG-UX-REGISTROS.md#início-da-semana-nas-configurações-rhuan-21122026) e [exercício entre divisões](historico/BACKLOG-UX-REGISTROS.md#arrastar-exercício-para-outra-divisão-henrique-22122026).

## Implementados na S21

Plano aprovado pelo Rhuan em 21/12/2026. Regras na [decisão S21](decisoes/S21-exercicios-grupos-backup.md). [Homologação](homologacao/HOMOLOGACAO-S21.md) aprovada na mesma data. Textos originais: [pedidos de 20/12](historico/BACKLOG-UX-REGISTROS.md#pedidos-de-20122026-rhuan), [tipo do backup](historico/BACKLOG-UX-REGISTROS.md#tipo-do-arquivo-de-backup-rhuan-21122026), [repetições do outro lado](historico/BACKLOG-UX-REGISTROS.md#repetições-do-outro-lado-no-unilateral-rhuan-21122026) e [seletor de período](historico/BACKLOG-UX-REGISTROS.md#cabeçalho-do-seletor-de-período-rhuan-21122026).

| ID / origem | Resultado |
| --- | --- |
| UX-FB-21 (Rhuan) | Nativos editáveis no mesmo formulário, com "Restaurar padrão original"; só os campos alterados deixam de acompanhar o catálogo |
| UX-FB-22 (Rhuan) | Tela "Grupos musculares": criar, renomear, arquivar, reativar e excluir sem uso |
| UX-FB-23 (Rhuan) | Participação de 0 a 1 por grupo; histórico com séries equivalentes e volume atribuído, inclusive em treinos já feitos |
| UX-FB-27 (Rhuan) | `.loggym` ou `.txt` na exportação manual e no automático, com o mesmo conteúdo |
| UX-FB-28 (Rhuan) | Cabeçalho do seletor de período legível e grade sem corte em tela estreita |
| UX-FB-29 (Rhuan) | Opção de levar as repetições ao outro lado da mesma série ao confirmar um lado |

## Implementados na S20

Plano aprovado pelo Rhuan em 20/12/2026. Regras na [decisão S20](decisoes/S20-anotacoes-cores-divisoes.md). [Homologação](homologacao/HOMOLOGACAO-S20.md) aprovada na mesma data, com três ajustes já incluídos.

| ID / origem | Resultado |
| --- | --- |
| UX-FB-24 (Rhuan) | Caderninho ao lado do histórico, no treino e no detalhe do histórico, com a anotação deste treino e as anteriores do exercício; alça de arrastar alinhada com a série 1 |
| UX-FB-25 (Rhuan) | Grade de 24 cores sem "Automática", cor marcada na amostra, "+" para cor personalizada; cores antigas mantidas (Room v10, backup v9) |
| UX-FB-26 (Rhuan) | Divisão movida desliza, fica destacada e a lista rola até ela, depois de gravar |

## Implementados na S17

O texto original e os pontos refinados estão no [registro histórico](historico/BACKLOG-UX-REGISTROS.md#mensagens-de-19122026-hlp); as regras adotadas, na [decisão S17](decisoes/S17-melhorias-backlog.md).

| ID / origem | Resultado |
| --- | --- |
| UX-FB-08 (Rhuan) | Aba Evolução por exercício: maior carga, volume ou duração |
| UX-FB-09 (Henrique) | Filtros combináveis no histórico, pelo grupo muscular principal |
| UX-FB-10 (hlp) | Média semanal desde o primeiro treino, no máximo 4 semanas |
| UX-FB-11 (hlp) | Mapa sem tons por carga; parcial com contorno |
| UX-FB-12 (hlp) | Células do mesmo tamanho; falta conferir no aparelho de origem |
| UX-FB-13 (hlp) | 220 exercícios nativos por grupo; conteúdo técnico precisa de revisão humana |
| UX-FB-14 (hlp) | Equipamento e execução alternada, com volume retroativo |
| UX-FB-15 (hlp) | Descanso entre lados por exercício, opcional |
| UX-FB-16 (hlp) | Editar o exercício pelo menu do plano |
| UX-FB-17 (hlp) | Trocar exercício no plano, no treino e no histórico |
| UX-FB-18 (hlp) | Exercício reordenado continua à vista, com destaque discreto |
| UX-FB-19 (Rhuan) | Edição na mesma tela do cadastro |
| UX-FB-20 (Rhuan) | Filtros de grupo em ordem alfabética |
| Decisão S15 | Dia do mapa abre o histórico |
| Limites da S15 | Adicionar, trocar e reordenar exercícios em treino concluído; desfazer exclusão |
| Backlog S4–S7 | Pré-preenchimento por exercício |
| Backlog S4–S7 | Compactação dos cards: reavaliada, sem necessidade de mudança |

## Implementados na S18

Pedido do Rhuan em 20/12/2026, sobre a S17. Regras na [decisão S18](decisoes/S18-refinamentos-treino-catalogo.md).

| Item | Resultado |
| --- | --- |
| Reordenação | Destaque com folga em volta do bloco, só depois de gravar a ordem |
| Catálogo | 652 variações em 71 exercícios pai, com busca por apelido e etiqueta |
| Biblioteca | Lápis e lixeira nos personalizados |
| Menu do plano | Edita o cadastro; a linha edita a meta |
| Meta | Campo "Entre lados (s)", com erro imediato |
| Unilateral | Blocos E e D, confirmação por lado e descansos automáticos |
| Treino (ajuste) | Sem "A seguir" no descanso; tempo congelado ao concluir e usado ao salvar; botão de adicionar série alinhado |
| Divisões (ajuste) | Cor à esquerda do nome; nome e cor editados juntos pelo lápis; 20 cores em 5 × 4, por matiz |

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
