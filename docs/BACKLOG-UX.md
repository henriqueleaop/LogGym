# Backlog de UX e produto

Situação em 20/12/2026, após a [S17](decisoes/S17-melhorias-backlog.md) e a [S18](decisoes/S18-refinamentos-treino-catalogo.md), entregues pelo [PR #2](https://github.com/henriqueleaop/LogGym/pull/2) e incluídas na versão 0.7.0. O [registro original de propostas e feedbacks](historico/BACKLOG-UX-REGISTROS.md) preserva datas, estimativas, contexto e critérios. Os itens abertos requerem refinamento e autorização conforme a [política de tarefas](TAREFAS.md).

## Propostas em aberto

| ID / origem | Proposta | Refinamento necessário |
| --- | --- | --- |
| UX-FB-21 (Rhuan) | Editar exercícios nativos | Quais campos, convivência com as atualizações do catálogo e opção de voltar ao original. Revê a RF-18 |
| UX-FB-22 (Rhuan) | Criar grupos musculares personalizados | Uso em filtros, catálogo e histórico; renomear e excluir; migração e backup |
| UX-FB-23 (Rhuan) | Participação de cada grupo muscular no exercício, por exemplo puxada alta com fator 1 para costas e 0,5 para bíceps | O que o fator altera (séries, volume ou ambos), valores permitidos, efeito em treinos antigos e padrão dos nativos |
| UX-FB-27 (Rhuan) | Escolher o tipo do arquivo ao exportar o backup: `.loggym` ou `.txt`, ambos importáveis | Se vale também para o backup automático, padrão, troca do tipo com destino já escolhido e nome final no aparelho e no Drive |
| UX-FB-28 (Rhuan) | **Defeito:** no filtro por período do histórico, o cabeçalho do seletor de datas quebra letra a letra | Correção sugerida: cabeçalho próprio no seletor nativo, que já é o usado |
| UX-FB-29 (Rhuan) | No exercício unilateral, ao marcar um lado, opção de preencher as repetições do outro lado da mesma série | Se vem ligada, se substitui repetições já preenchidas e se vale no toque rápido. Revê a regra da S18 de que repetições não passam de um lado ao outro |
| UX-FB-30 (Rhuan) | **Reorganização do catálogo e seleção de variações na prescrição.** Biblioteca por exercícios-base (Supino reto, inclinado, declinado); variação, equipamento, execução e meta escolhidos na mesma configuração, no plano e no exercício livre, só com combinações válidas | Critérios de agrupamento, combinações com mais de uma variação, compatibilidade de históricos, planos e backups, e migração. Revê a árvore por família da S18 |

Os UX-FB-21 a 23 foram pedidos em 20/12/2026 e estão só registrados ([texto e pontos a refinar](historico/BACKLOG-UX-REGISTROS.md#pedidos-de-20122026-rhuan)). Os UX-FB-24 a 26, do mesmo dia, foram implementados na S20. Os UX-FB-27 a 30, de 21/12/2026, também estão só registrados ([tipo do backup](historico/BACKLOG-UX-REGISTROS.md#tipo-do-arquivo-de-backup-rhuan-21122026), [seletor de período](historico/BACKLOG-UX-REGISTROS.md#cabeçalho-do-seletor-de-período-rhuan-21122026), [repetições do outro lado](historico/BACKLOG-UX-REGISTROS.md#repetições-do-outro-lado-no-unilateral-rhuan-21122026) e [reorganização do catálogo](historico/BACKLOG-UX-REGISTROS.md#reorganização-do-catálogo-e-seleção-de-variações-na-prescrição-rhuan-21122026)).

RF-135 (fotos dos exercícios nativos), RF-136 (registro por distância, parcial) e RF-139 (alternância kg/lb) foram deixados fora da S17 e retirados do backlog em 20/12/2026, por decisão do responsável. Os requisitos continuam na especificação como registro histórico.

O backup automático de mão única foi implementado na [S19](decisoes/S19-backup-automatico.md), ainda em homologação. Os itens originalmente fora do MVP, como supersets, RPE, recordes, sincronização e criptografia do backup, permanecem nas [limitações da especificação](../especifica_o_funcional_loggym.md#18-escopo-explicitamente-fora-do-mvp). Não há estimativa ou sprint atribuída neste levantamento.

A decisão S15 menciona um roadmap aprovado de S15 a S20, e a S16 registra a antecipação do unilateral da S18. Não há detalhamento completo desse roadmap nos documentos locais; os itens acima representam o que pôde ser recuperado dos registros disponíveis.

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
