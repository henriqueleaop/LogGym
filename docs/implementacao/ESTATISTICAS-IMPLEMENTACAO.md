# Implementação: telas de estatísticas

Registro de 25/12/2026. Branch `feature/UX-FB-35-36-estatisticas`, sobre `139056f` (0.9.2). [Decisão](../decisoes/estatisticas.md).

## Alterações

- **Regras:** `MuscleStatistics`, `ExerciseRecords`, `PlanAdherence` e a duração em `HistoryStatistics`, sem dependência de Android.
- **Dados:** duas consultas novas em `SessionDao`, só de leitura. Room v12, backup v12, catálogo v5 e DataStore sem mudança.
- **Estatísticas:** quatro abas e a tela do músculo, com um arquivo por aba.
- **Folha do exercício:** aba Recordes e gráfico de repetições na carga. Com fonte grande, as abas rolam em vez de quebrar os nomes.
- **Histórico:** abre com o filtro escolhido nas Estatísticas, mostra as séries previstas de cada treino e a legenda do calendário.
- **Home:** recordes no resumo do treino finalizado. A tela agora volta ao topo quando ele aparece; antes, com a lista rolada, o resumo ficava escondido.
- **Navegação:** um treino aberto pela aba Plano volta para ela. Se for excluído, abre a lista do Histórico, onde dá para desfazer.

## Verificação automática

Windows 11, em 25/12/2026.

| Verificação | Resultado |
| --- | --- |
| `assembleDebug`, `lintDebug`, `assembleDebugAndroidTest` | Aprovados; lint com 0 erros e 28 avisos |
| `testDebugUnitTest` | 657 testes, 0 falhas, 0 erros, 1 ignorado (gerador de demonstração) |
| Suíte instrumentada completa | 304 testes (161 + 143): 303 aprovados e 1 falha, só no emulador redimensionado (abaixo) |

Emuladores temporários com API 37, em 320×640 e densidade 1, como na CI: um criado nesse tamanho e outro redimensionado para ele. A suíte também rodou em duas metades, uma em 411 dp e a outra em 320 dp, com 304 aprovados (161 + 143), antes de duas correções finais.

- **Falha no emulador redimensionado:** `ExerciseMusclesFlowTest.nativeIsEditedCountsByFactorAndReturnsToTheOriginal` não achou visível um aviso do editor de exercício, tela que esta entrega não altera. Repetido três vezes em cada um, falhou sempre no redimensionado e passou sempre no criado em 320×640.
- **Testes ajustados para tela pequena:** `PrescriptionClearAndPrefillFlowTest`, `SaveHistoryAndClearFlowTest`, `SessionHistoryAndStatisticsFlowTest` e `HistoryInsightsFlowTest`. A legenda e o cartão novo empurram o conteúdo para baixo, e eles tocavam sem rolar.
- **Teste travado por uma mudança desta entrega:** `TestViewModelStore.clear()` passou a esperar as tarefas canceladas e, no aparelho, podia bloquear a thread principal. A espera ficou só nos testes JVM.
- **Defeito encontrado pelo lint e corrigido:** `LocalDate.EPOCH` só existe a partir do Android 14, e abrir as Estatísticas fecharia o app em versões anteriores. Os emuladores, com API 37, não o mostrariam.

## Backups reais

Os dois arquivos fornecidos pelo Rhuan (10 treinos e 180 séries; 7 treinos e 148 séries) foram importados em um banco temporário. O resultado foi comparado com uma conta independente, em Python, feita direto sobre os arquivos. Eles não estão no repositório.

- Séries por músculo: 176 valores, nas quatro janelas, sem diferença.
- Recordes: 20 e 9, idênticos. Melhores séries e durações também.
- Aba Plano: vazia, como esperado, porque os treinos são anteriores à 0.9.2.

## Desempenho

Histórico simulado de 3 anos, com 783 treinos e 12.006 séries, no emulador: leitura em 0,5 a 0,6 s e cálculo de cada aba em até 0,3 s, fora da thread principal. É uma medição única, em emulador, e não representa um aparelho específico.

## Mutações

24 regras quebradas de propósito, em músculos, recordes, topo da meta, plano, duração, dados, legenda e filtro: todas detectadas. Uma delas, a leitura de séries não concluídas, só foi detectada depois de reforçar `StatisticsDataTest`.

## Capturas

Todas as abas, o detalhe do músculo, a folha do exercício, o Histórico e a Home, em 411 dp claro e escuro com fonte 1, em 320 dp claro com fonte 1 e em 320 dp claro e escuro com fonte 1,6. Três textos quebravam no meio da palavra com fonte 1,6 e foram corrigidos. As capturas não são versionadas.

## Exportação manual por cima de outro arquivo

Correção pedida pelo Rhuan em 25/12/2026, depois que um backup dele foi recusado com "Dados após o rodapé". A exportação manual abria o arquivo no modo `w`, que no Android 10 ou mais novo não apaga o conteúdo anterior. Se o arquivo escolhido já existia e era maior, o fim dele sobrava depois do backup novo, e o app informava sucesso.

- **Agora:** a exportação manual trunca o arquivo, com a mesma função do backup automático (`openForReplacement`), e o relê depois de gravar. Se o destino mantiver o conteúdo antigo, informa falha.
- **Não muda:** o formato v12 e a recusa de arquivos com sobra. O backup recusado foi recuperado fora do app, removendo só a sobra.
- **Verificado:** o teste novo falhava antes da correção; 659 testes JVM, 0 falhas e 1 ignorado; lint com 0 erros; no emulador API 37, com o provedor de Downloads do Android, uma exportação de 188 KB sobre um arquivo de 1,4 MB ficou com 188 KB e foi aceita na importação. Nas classes instrumentadas que envolvem backup, 127 de 140 testes passaram na primeira execução. Os outros 13 falharam em telas, na maioria porque a janela do app não tinha o foco no emulador recém-ligado. Repetidas com o sistema estável, as cinco classes deles passaram inteiras. O restante da suíte não foi repetido.

## Refinamentos de navegação e filtros

Pedidos pelo Rhuan em 25/12/2026, depois de testar as telas. [Regras](../decisoes/estatisticas.md#refinamentos-de-navegação-e-filtros). Room, backup, catálogo e DataStore não mudam.

- **Músculos e detalhe:** período entre duas datas, com o mesmo calendário do Histórico, e ordem da lista. O gráfico acompanha as datas escolhidas.
- **Barras:** as duas partes são recortes de um só formato arredondado, na lista e nas colunas.
- **Exercícios:** filtros por grupo e subgrupo, com a regra da biblioteca. A ordem escolhida agora vale também durante a busca, que antes a trocava pela relevância.
- **Navegação:** o Histórico filtrado e o exercício abrem por cima da tela de origem, com Voltar. A folha do exercício continua na biblioteca e no treino, com o mesmo conteúdo.
- **Rolagem perdida, corrigida:** depois de cinco segundos em outra tela, voltar refazia a conta passando por "Carregando", e a lista ia para o topo. Valia também para o Histórico ao voltar de um treino.
- **Aviso do lint corrigido:** a rota do exercício usava um enum, que falharia se o app passasse a ser minificado. Agora leva o nome em texto.

| Verificação | Resultado |
| --- | --- |
| `assembleDebug`, `lintDebug`, `assembleDebugAndroidTest` | Aprovados; lint com 0 erros e 28 avisos, como antes |
| `testDebugUnitTest` | 668 testes, 0 falhas, 0 erros, 1 ignorado (gerador de demonstração) |
| Suíte instrumentada completa | 308 testes, todos aprovados nos dois emuladores: 320×640 com densidade 1, como na CI, e 411 dp |
| Mutações | 13 regras quebradas de propósito, todas detectadas |

Os emuladores usam API 37. A troca do enum veio depois da suíte completa; com ela, foram repetidos os 12 testes das telas afetadas, em 320×640. Capturas em 411 dp e 320 dp, claro e escuro com fonte 1, e em 320 dp escuro com fonte 1,6. O filtro "Personalizado" do Histórico corta o fim da data com fonte 1,6, como já fazia (corrigido no [seletor de datas](#seletor-de-datas)).

## Seletor de datas

Pedido pelo Rhuan em 25/12/2026, com capturas de referência. [Regras](../decisoes/seletor-de-datas.md). Room, backup, catálogo e DataStore não mudam.

- **Componente:** `DateDialog.kt` (janela e calendário), `DateWheels.kt` (rodas), `DateSelection.kt` (regras) e `DateFilterChip` em `FilterControls.kt` (campo com o "X"). O app não usa mais o seletor de datas do Material.
- **Telas:** filtro do Histórico, lista e detalhe dos músculos e data de um treino concluído. O calendário mensal do Histórico ganhou as rodas de mês e ano.
- **Início da semana:** a data de um treino concluído seguia a região do aparelho e agora segue as Configurações.
- **Deixa de existir:** digitar a data no teclado, que era do seletor do Material. As rodas cumprem esse papel.
- **Tela deitada:** as datas e as ações ficam ao lado do calendário. Uma captura mostrou que, empilhadas, escondiam o centro das rodas.

| Verificação | Resultado |
| --- | --- |
| `assembleDebug`, `lintDebug`, `assembleDebugAndroidTest` | Aprovados; lint com 0 erros e 28 avisos, como antes |
| `testDebugUnitTest` | 677 testes, 0 falhas, 0 erros, 1 ignorado (gerador de demonstração) |
| Suíte instrumentada completa | 321 testes em cada emulador: 321 aprovados em 411 dp; 320 aprovados e 1 falha em 320×640 (abaixo) |
| Depois da suíte | O arranjo para tela deitada veio depois dela. Repetidos os 25 testes das três classes que usam datas, nos dois emuladores, e os 18 do seletor com a tela deitada: todos aprovados |
| Mutações | 19 regras quebradas de propósito, todas detectadas |

- **Falha encontrada:** `ExerciseMusclesFlowTest.nativeIsEditedCountsByFactorAndReturnsToTheOriginal`, a mesma registrada acima no emulador redimensionado. Em tela pequena, o teclado pode cobrir o aviso abaixo do campo, e o teste não rolava até ele. Com a correção do teste, a classe passou duas vezes em cada emulador, os dois em 320×640.
- **Capturas:** 411 dp e 320 dp, claro e escuro, com fonte 1; 320 dp escuro com fonte 1,6; e tela deitada, claro e escuro.

## Interação e janelas

Pedido pelo Rhuan em 25/12/2026, com capturas de referência. [Regras](../decisoes/estatisticas-interacao-e-dialogos.md). Room, backup, catálogo e DataStore não mudam.

- **Estatísticas:** explicações no "i" e na legenda, legenda com quadradinhos, colunas que respondem ao toque e exercícios do músculo separados em diretas e indiretas.
- **Exercícios:** filtros por plano e divisão, "X" em cada filtro e ordem por nome. Quem só foi feito em treino parcial, que não aparecia, passou a constar sem marca.
- **Tela do exercício:** Evolução primeiro, comparação com o primeiro treino e o anterior, e pontos com a cor e o nome da divisão.
- **Janelas:** 33 usos de `AlertDialog` trocados por `LogGymDialog`. Em "Novo grupo", os campos não tinham espaço entre si.
- **Encontrado nas capturas e nos testes:** em um filtro de nome curto, o centro do campo caía no "X"; agora há largura mínima para os dois alvos. A explicação mais longa cobria o ícone em 320 dp com fonte 1,6; agora rola.

| Verificação | Resultado |
| --- | --- |
| `assembleDebug`, `lintDebug`, `assembleDebugAndroidTest` | Aprovados; lint com 0 erros e 28 avisos, como antes |
| `testDebugUnitTest` | 684 testes, 0 falhas, 0 erros, 1 ignorado (gerador de demonstração) |
| Suíte instrumentada completa | 325 testes em cada emulador (411 dp e 320×640): 2 falhas em 411 dp e 3 em 320×640 (abaixo) |
| Depois da suíte | Corrigidas as falhas, as cinco classes afetadas passaram nos dois emuladores (16 testes em cada). O último ajuste, na altura da explicação, foi conferido com as classes de Estatísticas e de grupos (13 testes em 320×640 com fonte 1,6; 8 em 411 dp). A suíte completa não foi repetida |
| Mutações | 16 regras quebradas de propósito, todas detectadas |

- **Falhas da suíte:** `SaveHistoryAndClearFlowTest` e `SessionGesturesAndActionsTest` esperavam a folha do exercício aberta em Treinos. O segundo mostrou que um exercício nunca feito recebia uma mensagem sobre o período; agora diz que não há treino anterior. `HistoryInsightsFlowTest`, só em 320×640, tocava no gráfico sem rolar até ele.
- **Capturas:** 411 dp claro e 320 dp escuro com fonte 1; 320 dp escuro com fonte 1,6.

## Pendências

- CI com API 35, que depende de push autorizado.
- Teste em aparelho ou emulador com Android anterior ao 14: só há imagem da API 37 neste computador.
- TalkBack em aparelho físico.
- [Homologação humana](../homologacao/HOMOLOGACAO-ESTATISTICAS.md).

## Ajustes de 25/12/2026 (RF-280, cadastro e grupos)

Datas escolhidas na evolução, seção de contribuintes sem frase de apoio, cadastro sem "(opcional)" e "Não informado" e grupos nativos com seta. Room, backup e catálogo não mudam.

- JVM: 685 testes, sem falhas nem erros, 1 ignorado previsto. Lint: 0 erros e 28 avisos, como antes.
- Emulador próprio, 320×640: as 11 classes de tela que usam o que mudou passaram com fonte 1,0. `StatisticsTabsFlowTest`, `ExerciseMusclesFlowTest` e o cadastro de equipamento também passaram com 1,6.
- A suíte instrumentada completa não foi repetida. O Rhuan aprovou a entrega em 25/12/2026, em aprovação geral.
