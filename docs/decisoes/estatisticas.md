# Telas de estatísticas

UX-FB-35, etapas 2 a 5, e UX-FB-36. Plano aprovado pelo Rhuan em 25/12/2026. A tela responde a três perguntas: estou progredindo, treino cada músculo o suficiente e cumpro o plano?

Nada muda em Room (v12), backup (v12), catálogo ou DataStore: tudo é calculado a partir do que já estava gravado.

> A [UX-FB-60](regras-de-participacao.md) acrescenta Por função e Participação usada na aba Músculos. Recordes só comparam cargas anotadas do mesmo jeito.

## Escolhas do Rhuan

| Tema | Decisão |
| --- | --- |
| Organização | Quatro abas: Geral, Músculos, Exercícios e Plano |
| Referência semanal | Uma volta completa do plano ativo |
| Exercício trocado | As séries do substituto contam como plano cumprido |
| Treino parcial | Conta no volume por músculo e no plano; fica fora de recordes, evolução e duração |
| Incluídos | Recordes ao finalizar, aviso de topo da meta e duração por divisão |
| Legenda do calendário do Histórico (UX-FB-36) | Entra na mesma versão |

**Fora desta entrega:** 1RM estimado, não escolhido; queda entre séries e descanso real, para quando houver mais dados; comparação entre lados, histórico de mudanças do plano, RIR e peso corporal. Todos continuam no [backlog](../produto/BACKLOG-UX.md). Volume total geral e calorias não serão feitos.

## Definição de cada número

### Período

| Número | Regra |
| --- | --- |
| Músculos | 7, 14, 30 ou 90 dias corridos, com hoje incluído, ou duas datas escolhidas, até hoje, com as duas pontas incluídas |
| Plano e "Esta semana" | Semanas do calendário, com o [início escolhido](inicio-da-semana.md) nas Configurações |
| Duração | Últimos 30 dias, só treinos completos |

### Músculos (RF-255, RF-256)

| Número | Regra |
| --- | --- |
| Séries diretas | Séries × participação, quando o grupo, ou um subgrupo dele, é o principal do exercício. *Desde a UX-FB-56, também quando [participa com 1](musculos-e-series-diretas.md)* |
| Séries indiretas | Séries × participação nos demais casos. Diretas + indiretas = séries equivalentes do filtro do Histórico |
| Por semana | Total ÷ semanas do período. Se o primeiro treino é mais recente que o período, divide pelo tempo desde ele, com mínimo de uma semana |
| Grupo com subgrupos | Vale a maior participação entre eles ([regra](subgrupos-musculares.md)). As partes não somam o total |
| Plano | Séries de uma volta por todas as divisões do plano ativo, com a mesma conta. Equivale a uma semana para quem faz cada divisão uma vez; a tela explica isso. Sem plano ativo, não aparece. *Substituído pela [meta de cada época](versoes-do-plano.md)* |
| Gráfico | Com 7 a 90 dias, as últimas 12 semanas do calendário. Com datas escolhidas, só o período: por semana até 26 semanas do calendário, e por mês acima disso. As colunas somam o total |
| Período anterior | Mesma duração, logo antes. Só aparece quando o histórico cobre esse período inteiro |
| Frequência | Dias com série direta por semana, intervalo médio entre esses dias e o último deles |

### Recordes (RF-257 a RF-259)

| Número | Regra |
| --- | --- |
| Carga | Maior que todas as anteriores do exercício |
| Repetições | Em uma carga já usada, mais do que em qualquer treino anterior com ela ou com uma maior. Baixar a carga para fazer mais repetições não é recorde |
| Tempo | Maior duração |
| Primeiro treino | É a base de comparação, não recorde |
| Quantidade | No máximo um por exercício em cada treino; o de carga prevalece |
| Melhor série | A de maior carga; no empate, a de mais repetições. Por lado, vale o melhor lado |
| Topo da meta | No último treino completo, fez todas as séries da meta e todas chegaram ao máximo de repetições, nos dois lados. O app informa e não recomenda carga |

### Plano (RF-260, RF-261)

| Número | Regra |
| --- | --- |
| No treino | Séries feitas de cada item previsto, incluindo as do substituto, limitadas à meta. Série a mais não compensa outro exercício |
| Na semana | Soma por exercício em qualquer divisão da mesma semana. O abdominal do Legs feito no Push conta. Por isso o total pode ser maior que o dos treinos somados |
| Pulado | Previsto, sem nenhuma série no treino e sem compensação na mesma semana |
| Por músculo | Cada série conta só no músculo principal do exercício, em séries reais |
| Sem dado | Treinos anteriores à 0.9.2 não guardaram o previsto. Ficam fora da conta e são informados à parte, nunca como 0% ou 100% |
| Limite | Uma divisão não iniciada não conta como descumprida, porque o plano não tem dias fixos. A tela diz isso |

O percentual é arredondado para baixo: só mostra 100% quando tudo foi feito.

## Telas

- **Geral:** séries, recordes e plano da semana, cada um levando à aba correspondente; frequência e resumo como antes; tempo de treino e média por divisão.
- **Músculos:** lista com o traço do plano, por volume total (padrão), diretas, indiretas ou ordem alfabética. O detalhe tem o gráfico por semana, subgrupos, frequência e exercícios. O período é escolhido do mesmo jeito nas duas telas; o detalhe abre com o da lista, e mudar nele não altera a lista.
- **Exercícios:** melhor série, último recorde e topo da meta, com a busca da biblioteca e filtros por grupo e subgrupo.
- **Plano:** total, por músculo, mais pulados, trocas e treinos.
- **Histórico:** o treino mostra as séries previstas e o que faltou. O calendário tem a legenda das divisões do mês visível (RF-262).
- **Home:** até três recordes do treino recém-finalizado.

Diretas usam a cor cheia e indiretas, um tom claro com contorno, para não depender só da cor. As duas formam uma barra só: pontas arredondadas por fora e encontro reto. Todo gráfico tem o valor em texto e descrição para o TalkBack.

## Refinamentos de navegação e filtros

Pedidos pelo Rhuan em 25/12/2026, depois de testar as telas (RF-264 a RF-267). Substituem dois pontos da primeira versão: "Ver treinos" trocava para a aba Histórico, sem caminho de volta, e tocar em um exercício abria uma folha.

| Tema | Regra |
| --- | --- |
| "Ver treinos" | O Histórico abre por cima do músculo, filtrado e com Voltar. A seta e o gesto do Android retornam ao mesmo músculo, período e ponto da tela. A aba Histórico não recebe esse filtro |
| Excluir um treino aberto por esse caminho | Volta para esse Histórico, onde dá para desfazer |
| Grupo e subgrupo em Exercícios | A classificação é a da biblioteca: vale o grupo principal do exercício. Só aparecem grupos com exercício feito. Trocar de grupo desfaz o subgrupo |
| Busca, filtro e ordem | Valem juntos. A busca só restringe; a ordem é sempre a escolhida |
| Tela do exercício | As mesmas três abas da folha, a partir da lista de Exercícios e do detalhe do músculo. Na biblioteca e no treino continua a folha, para não sair de onde se está |
| Ao voltar | Período, filtros, busca, ordem e rolagem continuam. Cada aba guarda a própria rolagem |

Refinado depois pela [interação das estatísticas](estatisticas-interacao-e-dialogos.md): explicações no "i", legenda, toque nos gráficos, filtros por plano e nova ordem das abas do exercício.

## Implementação

- Regras puras em `MuscleStatistics`, `ExerciseRecords` e `PlanAdherence`, a partir de `PerformedExercise`. A contagem por grupo continua só em `MuscleHierarchy`.
- `StatisticsPeriod` reúne as janelas prontas e as datas escolhidas. A lista, o detalhe, a rota e o filtro do Histórico partem dele.
- O [seletor de datas](seletor-de-datas.md) e os botões de filtro (`FilterControls`) ficam em `ui/components` e servem às duas telas. A folha e a tela do exercício têm o mesmo conteúdo.
- `SessionDao.observePerformedSets` e `observePlannedRows` leem apenas treinos concluídos. Só a aba aberta é calculada, fora da thread principal.
- Um exercício excluído do cadastro continua nas estatísticas, com o nome e a classificação gravados no treino.
