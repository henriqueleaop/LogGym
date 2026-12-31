# Treino planejado e panorama das estatísticas

UX-FB-35, etapa 1, com plano aprovado pelo Rhuan em 24/12/2026. Só guarda dados: nenhuma tela de estatística muda. Room v12 e backup v12.

## Regras

| Tema | Regra |
| --- | --- |
| Cópia (RF-243) | Ao iniciar o treino, o app copia o que a divisão previa. A cópia não muda depois, mesmo que a pessoa troque, remova, acrescente, altere a meta ou edite o plano no meio do treino |
| Exercício pulado (RF-244) | Continua no planejado, sem séries feitas |
| Exercício trocado (RF-244) | O substituto aponta para o que estava previsto |
| Exercício acrescentado (RF-244) | Sem vínculo: não estava no plano. Se for um previsto que tinha sido retirado do treino, o vínculo volta |
| Treino descartado | A cópia é apagada junto, sem deixar registro |
| Excluir e desfazer | A cópia volta com o treino |
| Excluir um grupo muscular próprio | Só a classificação da cópia é ajustada, para não citar um grupo que não existe ([regra](subgrupos-musculares.md)). Exercício e metas não mudam |
| Treinos antigos e rascunho aberto ao atualizar | Sem dado. Nunca é zero nem 100% |
| Hora da série (RF-245) | Gravada ao concluir a série; no unilateral, ao concluir os dois lados. Desmarcar apaga; corrigir valores mantém. Séries acrescentadas ou editadas pelo histórico ficam sem hora |

A hora é a do toque. Se a pessoa conclui várias séries de uma vez, o descanso calculado com ela sai errado; por isso será sempre aproximado.

## Dados

- `session_planned_exercises`: treino, exercício (referência fraca), nome, grupos com participação, principal, posição, tipo de registro, séries, repetições mínima e máxima e duração. Apagada em cascata com o treino.
- `session_exercises.planned_id`: item previsto que originou o exercício; nulo quando não estava no plano.
- `session_sets.completed_at`: hora da conclusão; nula quando desconhecida.

**Por que uma tabela separada.** Ao concluir, o app apaga exercícios sem séries, e o histórico conta as linhas de `session_exercises`. Manter ali os pulados mudaria números e telas atuais.

**O que não é copiado.** Descanso (já fica no exercício feito), carga (o plano não tem), equipamento e execução (não entram na contagem de séries).

**Limites.** Uma mudança no plano que nunca virou treino não é registrada. O plano não tem dias fixos, então "planejado por semana" precisa de definição na etapa 4.

## Backup v12

Leva a tabela, as duas colunas e o grupo principal dos [subgrupos próprios](subgrupos-musculares.md). Arquivos v2–v11 continuam abrindo, com esses campos vazios. O número pulou a v11, ainda não publicada, porque um APK de teste já pode ter gerado arquivos v11. A 0.9.1 não abre arquivos v12. São recusados, com motivo: planejado de outro treino, meta incoerente com o tipo e hora em série não concluída.

## Panorama das estatísticas

Levantamento de 24/12/2026, a partir das decisões S10, S12, S15, S17 e S21, do registro do UX-FB-35 e da seção 18 da especificação. Em 25/12/2026, parte das propostas foi aprovada e implementada nas [telas de estatísticas](estatisticas.md); o restante continua no [backlog](../produto/BACKLOG-UX.md).

### Já implementadas

| Estatística | Objetivo | Dados usados |
| --- | --- | --- |
| Total de treinos, 7 e 30 dias, último treino | Presença | Treinos concluídos |
| Duração média | Tempo típico | Início e fim; exclui parciais |
| Mapa de frequência, dias na semana, média e semanas seguidas | Constância | Datas e início da semana |
| Evolução por exercício: maior carga, volume, maior duração | Progresso | Séries concluídas |
| Histórico filtrado por um grupo: séries equivalentes e volume atribuído | Volume por músculo | Séries e participação atual do exercício |

### Propostas da UX-FB-35 em 24/12/2026

"Guardado" quer dizer que os dados existem; a regra de cada número ainda precisa ser definida.

| Proposta | Objetivo | Dados necessários | Situação dos dados | Etapa |
| --- | --- | --- | --- | --- |
| Séries diretas e indiretas por músculo, 7 a 90 dias, média semanal, exercícios que contribuíram | Treino cada músculo o suficiente? | Séries, principal e participação | Guardado; inclusive por subgrupo | 2 |
| Evolução do volume e frequência por músculo, intervalo entre estímulos | Idem | Idem, com datas | Guardado | 2 |
| Recordes, repetições na mesma carga, melhor série | Estou progredindo? | Carga e repetições por série | Guardado | 3 |
| 1RM estimado (opcional) | Idem | Idem | Guardado; falta decidir se entra | 3 |
| Séries planejadas e feitas, por treino, semana e músculo | Cumpro o plano? | Meta original de cada exercício | Guardado a partir desta entrega | dados prontos, tela na 4 |
| Exercícios mais pulados; troca ou acréscimo | Idem | Exercício previsto, mesmo sem nenhuma série | Guardado a partir desta entrega | dados prontos, tela na 4 |
| Treinos completos e parciais; série feita em outro dia | Idem | Marca de parcial e exercício por data | Guardado | 4 |
| Tempo total e duração por divisão | Consistência | Início, fim e divisão | Guardado | 5 |
| Queda entre séries, comparação entre lados | Desempenho | Séries em ordem, lados | Guardado | 5 |
| Descanso real | Desempenho | Hora de conclusão de cada série | Guardado a partir desta entrega | dados prontos, tela na 5 |
| Mudanças do plano | Contexto | Meta de cada treino feito | Coberta em parte pela cópia do planejado | 5 |
| RIR e peso corporal | Esforço e contexto | Campos preenchidos pela pessoa | Não existem; exigem tela própria | 5 |
| Volume total geral e calorias | — | — | O backlog já sugere não fazer: o total mistura exercícios sem relação e não há dados para calorias | fora |

A seção 18 deixa volume semanal, estatísticas musculares, 1RM, recordes e RIR fora do MVP. A mudança foi registrada com a aprovação das telas, em 25/12/2026; 1RM e RIR continuam fora.
