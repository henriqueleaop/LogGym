# Interação das estatísticas e janelas do app

Pedido pelo Rhuan em 25/12/2026, com capturas de referência (RF-272 a RF-280). Refina as [telas de estatísticas](estatisticas.md) sem mudar nenhuma conta de séries ou recordes. Room (v12), backup (v12), catálogo e DataStore não mudam.

## Explicações

| Tema | Regra |
| --- | --- |
| Ícone "i" | Substitui os textos fixos de explicação das estatísticas. Contorno quando fechado, cheio enquanto aberto. `Info`, e não `Help`: o conteúdo descreve um número, não oferece ajuda |
| Janela | Tooltip do Material 3 ancorado ao ícone, acima quando cabe. Tocar no ícone de novo, ou fora, fecha. Um texto maior que 40% da altura da tela rola |
| Legenda dos músculos | Tocar em Diretas, Indiretas ou Plano explica cada uma, sem ícone extra |
| Alvo | Ícone de 18 dp com área de toque de 48 dp |

Continuam como texto os estados vazios, o aviso de treinos sem o planejado e outros textos que dependem dos dados.

## Músculos

| Tema | Regra |
| --- | --- |
| Legenda | Quadradinho cheio para diretas, claro com contorno para indiretas e traço vertical para o plano. O mesmo desenho vale na legenda, abaixo de cada barra e no valor da coluna tocada |
| Traço horizontal depois do quadradinho | Avaliado e não usado: representa linhas, e aqui são barras. Repetido três vezes por músculo, só ocuparia espaço |
| Coluna do gráfico | O toque mostra a semana ou o mês com os dois valores, acima da coluna. As outras recuam. Tocar de novo ou fora fecha |
| Exercícios que contribuíram | Separados em séries diretas e indiretas, sem frase de explicação abaixo do título. A linha mostra a conta, como "6 séries × fator 0,5" e 3. Com fator 1, só as séries |

## Exercícios

| Tema | Regra |
| --- | --- |
| Quem aparece | Todo exercício com série concluída em treino concluído, de qualquer plano, inclusive inativo ou excluído. Antes, quem só tinha treinos parciais ficava de fora; agora aparece como "Só em treino parcial", sem marca |
| Plano | O que foi gravado ao iniciar o treino, pela identidade e não pelo nome. Renomear não separa os treinos, e divisões de mesmo nome em planos diferentes não se misturam. Um registro sem identidade é reunido pelo nome |
| Treino | Só aparece depois de escolher o plano, com as divisões feitas nele. Trocar de plano desfaz a escolha |
| Números | Continuam os de todo o histórico. Os filtros só escolhem quais exercícios aparecem |
| "X" | Em cada filtro escolhido, remove só ele. O nome e o "X" têm alvos separados de 48 dp |
| Ordem por nome | Alfabética do português: acentos não deslocam o nome. Combina com busca e filtros |

## Tela do exercício

| Tema | Regra |
| --- | --- |
| Abas | Evolução, Recordes e Treinos. Abre sempre em Evolução, também na biblioteca e durante o treino |
| Período | 3 meses, 6 meses, 1 ano, tudo ou datas escolhidas, no mesmo seletor das outras abas. O "X" volta aos 6 meses |
| Valor em destaque | O do treino mais recente do período, com a data. Recordes mostra a melhor série de todo o histórico. O "i" de cada um diz isso |
| Comparação | O treino mais recente contra o primeiro do período e contra o imediatamente anterior, mesmo que este fique fora do período. Em "Repetições na carga", só treinos com aquela carga |
| Sem mudança e sem dados | "Sem alteração em relação a…" e "Dados insuficientes para comparação." Nunca "0 kg no período" |
| Cor | Verde para aumento, vermelho para redução, neutra sem mudança. Sinal e texto dizem o mesmo |
| Métricas | Carga e repetições nunca entram na mesma conta |
| Pontos | Cada um tem a cor da divisão, com legenda abaixo. O toque mostra divisão, valor, data e plano; tocar de novo ou fora fecha |

O volume em redução também fica vermelho. É só a direção do número: o app não avalia se o treino foi pior.

## Período e lista de músculos

Refeitos em 27/12/2026: o Henrique achou estranha a escolha do período, que ocupava três linhas de opções, e pediu menos texto.

- O período é um botão que diz qual está valendo, como "Últimos 30 dias". O menu traz as janelas prontas e **Escolher datas…**. Com datas, o botão mostra quais são. É o mesmo em Músculos, no detalhe do músculo, em Plano (sem datas) e na evolução do exercício.
- As janelas, o padrão de cada tela e a conta não mudaram. Para deixar as datas, escolhe-se uma janela pronta, ou **Limpar** no calendário.
- "Comparar com" virou **Versão do plano**, ao lado do período.
- Na lista de músculos, cada linha traz o total, a meta do plano depois da barra ("17,9 / 14,4") e o gráfico. Os números de diretas e indiretas ficam no detalhe, e o leitor de tela continua a ouvi-los na lista.
- O aviso de quando começam as metas registradas ficou em uma linha, com o motivo no "i".

## Janelas

- *Cantos de 16 dp e folhas inferiores padronizadas depois, nas [Configurações e janelas](configuracoes-e-janelas.md#janelas).*
- Toda janela usa `LogGymDialog`: formato, margens e tipografia do Material 3, 12 dp entre os itens, rolagem e ações na mesma ordem. Listas de opções usam menos espaço, porque a linha já tem altura própria. O tamanho segue o conteúdo.
- "Cancelar" ocupa sempre o mesmo lugar, e o que apaga ou descarta dados usa a cor de erro.
- Janelas de nome respeitam o teclado e só reservam espaço para o erro quando ele existe.
- O seletor de datas e "Tudo feito" mantêm o arranjo próprio, com o mesmo formato e a mesma cor.

## Cadastro de exercício e grupos

- Nenhum campo leva "(opcional)" nem tem a opção "Não informado". No que não é obrigatório, nada precisa ficar marcado, e tocar no equipamento escolhido o desmarca. Tipo de registro e execução são obrigatórios e já vêm com a primeira opção.
- Em Grupos musculares, os nativos com subgrupos têm uma seta que os mostra e recolhe. Os subgrupos personalizados continuam em Personalizados, onde ficam as ações deles.

## Implementação

`ui/components`: `InfoTooltip` (`TapTooltip`, `InfoTip`), `ChartCallout`, `WorkoutLegend` (`LegendMark`), `FilterControls` (`ClearableFilterChip`) e `LogGymDialog` (`DialogAction`, `NameDialog`). No domínio: `TrainingOrigins`, `ExerciseProgress.compare` e `WorkoutOrigin` em `PerformedExercise`, lida das colunas que a tabela de treinos já tinha.
