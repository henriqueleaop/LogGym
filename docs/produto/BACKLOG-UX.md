# Backlog de UX e produto

Situação em 31/12/2026, com a 1.2.1. A base é a [S17](../decisoes/S17-melhorias-backlog.md) e a [S18](../decisoes/S18-refinamentos-treino-catalogo.md), entregues pelo [PR #2](https://github.com/henriqueleaop/LogGym/pull/2) na versão 0.7.0, e as entregas seguintes, listadas abaixo. O [registro original de propostas e feedbacks](../historico/BACKLOG-UX-REGISTROS.md) preserva datas, estimativas, contexto e critérios. Os itens abertos requerem refinamento e autorização conforme a [política de tarefas](../projeto/TAREFAS.md).

## Propostas em aberto

| ID / origem | Proposta | Refinamento necessário |
| --- | --- | --- |
| UX-FB-35, restante (Rhuan e Henrique) | **Mais estatísticas**: queda de rendimento entre séries, descanso real e comparação entre lados | Definição de cada número, com mais treinos registrados. A hora das séries só existe desde a 0.9.2 |
| UX-FB-35, restante (Rhuan e Henrique) | **1RM estimado** | Não escolhido em 25/12/2026. Continua fora pela seção 18 da especificação |
| UX-FB-35, restante (Rhuan e Henrique) | **RIR e peso corporal** | Campos novos, com tela, Room e backup |
| UX-FB-54 (Henrique) | **Escolher a contagem de séries**: fracionada ou única, por grupo ou subgrupo | O 0,5 já existe pela participação muscular, e a aba Plano já conta só pelo músculo principal. Definir as telas que seguem a preferência e o efeito no backup. O pedido fala em "antagonistas"; quem conta 0,5 hoje são os auxiliares |
| UX-FB-69 (revisão científica) | **Série de aquecimento**: hoje ela conta como as outras | Como marcar, efeito em volume, séries por músculo, recordes e meta, Room e backup |
| UX-FB-70 (revisão científica) | **Músculos sem linha própria**, como tensor da fáscia lata e quadrado lombar | Quais valem uma linha e em que exercícios contam |
| UX-FB-55 (Henrique) | **Bi-set, drop-set e outros métodos** | Fora do escopo pela seção 18 da especificação. Exige decisão, Room, backup, descanso e regra de volume |
| UX-FB-57 (Henrique) | **Legenda "Parcial" só quando há parcial**: em Estatísticas, o mapa do card Frequência mostra a legenda sempre, mesmo sem nenhum treino parcial | O calendário do Histórico já só a mostra quando o mês tem um dia parcial. Sugestão: a mesma regra, com as semanas visíveis no mapa. Só apresentação |
| UX-FB-79 (Henrique) | **Melhorar o sistema de anotações** | Dizer o que incomoda hoje. Existem três textos: a anotação do dia, no caderninho; a observação do exercício; e a da variação, as duas com até 80 caracteres |
| UX-FB-80 (Henrique) | **Foto ou vídeo na anotação**, como a configuração do equipamento, com um botão discreto ao escrever. Os arquivos ficam numa pasta LogGym com `.nomedia`, fora da galeria | Em quais dos três textos entra, limite de quantidade e de duração do vídeo, o que acontece com o arquivo ao apagar a anotação ou o treino, e se a mídia entra no backup, que hoje só leva dados. Conferir onde o Android deixa criar essa pasta sem permissão ampla. A seção 18 da especificação deixa vídeos e fotos em personalizados de fora. Muda Room e backup |

Textos originais de 23/12/2026: [limpeza da base](../historico/BACKLOG-UX-REGISTROS.md#limpeza-da-base-de-exercícios-henrique-23122026), [grupos em dois níveis](../historico/BACKLOG-UX-REGISTROS.md#grupos-musculares-em-dois-níveis-rhuan-23122026) e [novas estatísticas](../historico/BACKLOG-UX-REGISTROS.md#novas-estatísticas-rhuan-e-henrique-23122026). De 28/12/2026: [UX-FB-52 a 55](../historico/BACKLOG-UX-REGISTROS.md#cabeçalho-do-treino-e-outras-ideias-henrique-e-rhuan-28122026). De 29/12/2026: [volume do plano](../historico/BACKLOG-UX-REGISTROS.md#volume-do-plano-rhuan-e-henrique-29122026) e [legenda de parcial](../historico/BACKLOG-UX-REGISTROS.md#legenda-de-parcial-nas-estatísticas-henrique-29122026). De 31/12/2026: [anotações e mídia](../historico/BACKLOG-UX-REGISTROS.md#anotações-com-foto-e-vídeo-henrique-31122026).

Os UX-FB-24 a 26 foram implementados na S20, e os UX-FB-21, 22, 23, 27, 28 e 29, na S21.

RF-135 (fotos dos exercícios nativos), RF-136 (registro por distância, parcial) e RF-139 (alternância kg/lb) foram deixados fora da S17 e retirados do backlog em 20/12/2026, por decisão do responsável. Os requisitos continuam na especificação como registro histórico.

O backup automático de mão única foi implementado na [S19](../decisoes/S19-backup-automatico.md) e dado como concluído pelo Rhuan em 21/12/2026. Os itens originalmente fora do MVP, como supersets, RPE, sincronização e criptografia do backup, permanecem nas [limitações da especificação](ESPECIFICACAO-FUNCIONAL.md#18-escopo-explicitamente-fora-do-mvp). Não há estimativa ou sprint atribuída neste levantamento.

A decisão S15 menciona um roadmap aprovado de S15 a S20, e a S16 registra a antecipação do unilateral da S18. Não há detalhamento completo desse roadmap nos documentos locais; os itens acima representam o que pôde ser recuperado dos registros disponíveis.

## Implementados na 1.2.1

Pedidos pelo Henrique em 30 e 31/12/2026. Publicados em 31/12/2026.

| ID | Entrega | Decisão |
| --- | --- | --- |
| UX-FB-73 | Em exercícios com ajuda da máquina, menos ajuda conta como evolução e recorde | [Menos ajuda é evolução](../decisoes/regras-de-participacao.md#menos-ajuda-é-evolução-ux-fb-73) |
| UX-FB-74 | Mais de uma divisão ao mesmo tempo no volume do plano, sem "Só" no nome | [Escolher mais de uma](../decisoes/lado-meta-e-volume-do-plano.md#escolher-mais-de-uma-divisão-ux-fb-74) |
| UX-FB-75 | Expansão do músculo refeita: blocos por divisão e um quadradinho por série | [De onde vêm as séries](../decisoes/lado-meta-e-volume-do-plano.md#de-onde-vêm-as-séries-ux-fb-75) |
| UX-FB-76 | "Ver detalhes" sai do menu ⋮; os detalhes abrem pelo nome | [No treino em andamento](../decisoes/caracteristicas-da-variacao.md#no-treino-em-andamento) |
| UX-FB-77 | Falha do backup num bloco só, com o que fazer e as ações | [Falhas do backup](../decisoes/configuracoes-e-janelas.md#falhas-do-backup) |
| UX-FB-78 | "Por que esses músculos?" recolhe, com tópicos e nível de evidência | [Na tela](../decisoes/regras-de-participacao.md) |

## Implementados na 1.2.0

Planos aprovados pelo Henrique em 29/12/2026, para a 1.2.0. A UX-FB-52 foi direto na `main`; as demais, na branch `feature/ux-fb-56-musculos`, integrada pelo [PR #14](https://github.com/henriqueleaop/LogGym/pull/14). A 58 e a 59 foram pedidas pelo Henrique ao testar a 56, e a 60 completa a revisão externa que ele enviou. [Roteiro de homologação](../homologacao/HOMOLOGACAO-1.2.0.md).

| ID | Entrega | Decisão |
| --- | --- | --- |
| UX-FB-52 (Henrique e Rhuan) | Cabeçalho do treino com nome e uma linha, sem o "i"; folha de detalhes; histórico no menu; "+" estreito ao lado das séries | [No treino em andamento](../decisoes/caracteristicas-da-variacao.md#no-treino-em-andamento) |
| UX-FB-56 (Henrique) | Série direta também para o músculo que participa com 1; Braquial, Tibial anterior, Braquiorradial e Manguito rotador separados; abdução só em Glúteos | [Músculos e séries diretas](../decisoes/musculos-e-series-diretas.md) |
| UX-FB-58 (Henrique) | Posição e abertura dos pés separadas, no leg press e nos agachamentos | [Posição e abertura dos pés](../decisoes/caracteristicas-da-variacao.md#posição-e-abertura-dos-pés) |
| UX-FB-59 (Henrique) | Apoio do corpo separado da posição, caminho do cotovelo nas remadas e manopla individual | [Apoio, cotovelo e manopla](../decisoes/caracteristicas-da-variacao.md#apoio-cotovelo-e-manopla) |
| UX-FB-60 (Henrique) | Participação calculada pelas características da variação, músculos reorganizados, 28 características, novos equipamentos, o que o número da carga representa e pergunta antes de mexer em treinos feitos | [Regras de participação](../decisoes/regras-de-participacao.md) |
| UX-FB-53 (Henrique e Rhuan) | Aba Volume na tela do plano, com séries por músculo em grupos ou subgrupos | [Volume do plano](../decisoes/lado-meta-e-volume-do-plano.md#ux-fb-53-volume-do-plano) |
| UX-FB-61 (Henrique) | Listas em ordem alfabética em todo o app, com as exceções registradas; "Alfabética" como nome único da opção | [Ordem das listas](../decisoes/ordem-das-listas.md) |
| UX-FB-62 (Henrique) | Ao marcar um lado, carga e repetições vão ao outro, com opção em Ajustes ligada por padrão | [Repetir no outro lado](../decisoes/lado-meta-e-volume-do-plano.md#ux-fb-62-repetir-no-outro-lado) |
| UX-FB-63 (Henrique) | Meta e descanso editáveis durante o treino, com a opção de mudar também o plano | [Meta no treino](../decisoes/lado-meta-e-volume-do-plano.md#ux-fb-63-meta-e-descanso-durante-o-treino) |
| UX-FB-64 (Henrique) | Tela do exercício em cartões, com a última carga em cada variação e as ações nos detalhes | [Tela do exercício](../decisoes/tela-do-exercicio-e-onde.md#ux-fb-64-tela-do-exercício) |
| UX-FB-65 (Henrique) | Jeito e lugar combinados na Rosca e na Flexão de braços, como Martelo no banco Scott | [Martelo no banco Scott](../decisoes/tela-do-exercicio-e-onde.md#ux-fb-65-martelo-no-banco-scott) |
| UX-FB-66 (Henrique) | Desenhos da orientação da pegada refeitos e um desenho para cada equipamento | [Características e equipamentos](../decisoes/regras-de-participacao.md) |
| UX-FB-67 (Henrique) | Pegada fechada e neutra já vale como cotovelo rente na remada, sem perguntar | [Cotovelo deduzido da pegada](../decisoes/caracteristicas-da-variacao.md#cotovelo-deduzido-da-pegada) |
| UX-FB-68 (Henrique) | Regras de participação corrigidas por uma revisão científica independente, e os quatro planos prontos completos | [Revisão científica](../decisoes/regras-de-participacao.md#7-revisão-científica-ux-fb-68) |
| UX-FB-71 (Henrique) | Blocos de série visíveis no tema claro: brancos com contorno, como os cartões | [No treino em andamento](../decisoes/caracteristicas-da-variacao.md#no-treino-em-andamento) |
| UX-FB-72 (Henrique) | Ajustes e Backup sem explicações à vista: elas ficam no "i", e os avisos de segurança continuam na tela | [Explicações](../decisoes/configuracoes-e-janelas.md#explicações-e-avisos) |

## Implementados na 1.1.0

Branch `fix/UX-FB-44-47-backup-e-telas`, com plano aprovado pelo Henrique em 28/12/2026. [Homologação](../homologacao/HOMOLOGACAO-BACKUP-E-TELAS.md) aprovada por ele na mesma data.

| ID | Entrega | Decisão |
| --- | --- | --- |
| UX-FB-44 (Henrique) | O destino do backup automático não se perde quando a nuvem falha; Reconectar e detalhes do problema | [Backup automático](../decisoes/S19-backup-automatico.md#destino-que-não-responde) |
| UX-FB-45 (Henrique) | Campo de nome que quebra linha e deixa editar até o fim | [Telas vazias e nomes](../decisoes/telas-vazias-e-nomes.md#nomes) |
| UX-FB-46 (Henrique) | Telas sem dados com desenho, frase e ação | [Telas vazias e nomes](../decisoes/telas-vazias-e-nomes.md#telas-vazias) |
| UX-FB-47, parte 1 (Henrique) | Nomes em até 2 linhas nas listas e na ficha | [Telas vazias e nomes](../decisoes/telas-vazias-e-nomes.md#nomes) |

Branch `feature/UX-FB-48-caracteristicas-da-variacao`, criada a partir da anterior. [Homologação](../homologacao/HOMOLOGACAO-CARACTERISTICAS-DA-VARIACAO.md) aprovada pelo Henrique em 28/12/2026.

| ID | Entrega | Decisão |
| --- | --- | --- |
| UX-FB-47, parte 2 (Henrique) | Nome curto com uma linha de detalhes | [Título curto](../decisoes/caracteristicas-da-variacao.md#título-curto-com-detalhes) |
| UX-FB-48 (Henrique) | Pegada, abertura, pegador, posição do corpo, pés e altura da polia; folhas próprias para trocar variação e exercício | [Características](../decisoes/caracteristicas-da-variacao.md#características) |
| UX-FB-49 (Henrique) | Tela de Exercícios refeita: busca, ordem, filtros e variações comuns. Pedido durante a implementação | [Tela de Exercícios](../decisoes/caracteristicas-da-variacao.md#tela-de-exercícios) |
| UX-FB-50 (Henrique) | Participação muscular do catálogo revista por estudos de treino e biomecânica | [Participação muscular](../decisoes/participacao-muscular.md) |
| UX-FB-51 (Henrique) | Folha de troca nas linhas do cadastro, com a participação à vista e editável; filtros da lista de exercícios em uma linha | [Participação na troca](../decisoes/caracteristicas-da-variacao.md#participação-na-troca), [Tela de Exercícios](../decisoes/caracteristicas-da-variacao.md#tela-de-exercícios) |

## Implementados na 1.0.0

Branch `feature/UX-FB-37-40-ajustes-e-versoes-do-plano`, contida na seguinte. [Homologação](../homologacao/HOMOLOGACAO-VERSOES-DO-PLANO.md) aprovada.

| ID | Entrega | Decisão |
| --- | --- | --- |
| UX-FB-37 (Rhuan) | Início da semana em qualquer dos sete dias | [Configurações e janelas](../decisoes/configuracoes-e-janelas.md#início-da-semana) |
| UX-FB-38 (Rhuan) | Janelas e folhas com o mesmo canto e arranjo | [Configurações e janelas](../decisoes/configuracoes-e-janelas.md#janelas) |
| UX-FB-39 (Rhuan) | Configurações em grupos | [Configurações e janelas](../decisoes/configuracoes-e-janelas.md#configurações) |
| UX-FB-40 (Henrique) | Versões do plano e comparação com a meta de cada época | [Versões do plano](../decisoes/versoes-do-plano.md) |
| UX-FB-41 (Henrique) | Ordem dos treinos na tela inicial. [Pedido](../historico/BACKLOG-UX-REGISTROS.md#ordenação-personalizada-dos-treinos-henrique-25122026) | [Ordem dos treinos](../decisoes/ordem-dos-treinos.md) |

Branch `feature/UX-FB-30-exercicios-pai-e-variacoes`, sobre a anterior, com um PR só para as duas. [Homologação](../homologacao/HOMOLOGACAO-EXERCICIOS-PAI-E-VARIACOES.md) aprovada.

| ID | Entrega | Decisão |
| --- | --- | --- |
| UX-FB-30 (Rhuan e Henrique) | Biblioteca de exercícios pai, com variação, equipamento, execução e meta na mesma escolha. [Registro original](../historico/BACKLOG-UX-REGISTROS.md#reorganização-do-catálogo-e-seleção-de-variações-na-prescrição-rhuan-21122026) | [Exercícios pai e variações](../decisoes/exercicios-pai-e-variacoes.md) |
| UX-FB-43 (Henrique) | Limpar histórico, protegido; Configurações, boas-vindas e planos prontos refeitos; meta em toques e pegada separada. [Pedido](../historico/BACKLOG-UX-REGISTROS.md#limpar-histórico-henrique-27122026). [Homologação](../homologacao/HOMOLOGACAO-DETALHES-DO-EXERCICIO-E-RESUMO.md) aprovada | [Configurações](../decisoes/configuracoes-e-janelas.md#limpar-histórico) |
| UX-FB-42 (Henrique) | Mais subgrupos, detalhes da máquina, observações, opções sem "Outro" e tela de resumo ao concluir. [Pedido](../historico/BACKLOG-UX-REGISTROS.md#subgrupos-máquinas-observações-e-resumo-do-treino-henrique-26122026). [Homologação](../homologacao/HOMOLOGACAO-DETALHES-DO-EXERCICIO-E-RESUMO.md) aprovada | [Subgrupos, máquinas, observações e resumo](../decisoes/detalhes-do-exercicio-e-resumo.md) |

## Implementados na 0.10.0

Plano aprovado pelo Rhuan em 25/12/2026. [Homologação](../homologacao/HOMOLOGACAO-ESTATISTICAS.md) aprovada por ele na mesma data.

| ID | Entrega | Decisão |
| --- | --- | --- |
| UX-FB-35, etapas 2 a 5 | Estatísticas em quatro abas: volume por músculo, recordes e aderência ao plano. Recordes também na folha do exercício e ao finalizar. Com período personalizado, ordenação e filtros por grupo e plano | [Estatísticas](../decisoes/estatisticas.md), [interação e janelas](../decisoes/estatisticas-interacao-e-dialogos.md) |
| UX-FB-36 | Legenda de cores no calendário do Histórico | [Estatísticas](../decisoes/estatisticas.md#telas) |

## Implementados na 0.9.2

Planos aprovados pelo Rhuan em 24/12/2026. [Semana e divisões](../homologacao/HOMOLOGACAO-SEMANA-DIVISOES.md) e [planejado, catálogo e subgrupos](../homologacao/HOMOLOGACAO-PLANEJADO-CATALOGO-SUBGRUPOS.md) foram homologados por ele na mesma data.

| ID | Entrega | Decisão |
| --- | --- | --- |
| UX-FB-31 | Dia de início da semana no calendário, nos filtros e nas Estatísticas, com backup v11 | [Início da semana](../decisoes/inicio-da-semana.md) |
| UX-FB-32 | Exercício movido entre divisões por arraste ou menu, com aviso ao segurar a alça | [Exercício entre divisões](../decisoes/exercicio-entre-divisoes.md) |
| UX-FB-33 | Biblioteca com 421 variações, nomes completados e busca por relevância | [Catálogo e busca](../decisoes/catalogo-e-busca.md) |
| UX-FB-34 | Subgrupos em Costas, Ombros e Peito, e subgrupos próprios | [Subgrupos](../decisoes/subgrupos-musculares.md) |
| UX-FB-35, etapa 1 | Treino planejado e hora de cada série guardados, com backup v12 | [Treino planejado](../decisoes/treino-planejado.md) |

Textos originais: [início da semana](../historico/BACKLOG-UX-REGISTROS.md#início-da-semana-nas-configurações-rhuan-21122026) e [exercício entre divisões](../historico/BACKLOG-UX-REGISTROS.md#arrastar-exercício-para-outra-divisão-henrique-22122026).

## Implementados na S21

Plano aprovado pelo Rhuan em 21/12/2026. Regras na [decisão S21](../decisoes/S21-exercicios-grupos-backup.md). [Homologação](../homologacao/HOMOLOGACAO-S21.md) aprovada na mesma data. Textos originais: [pedidos de 20/12](../historico/BACKLOG-UX-REGISTROS.md#pedidos-de-20122026-rhuan), [tipo do backup](../historico/BACKLOG-UX-REGISTROS.md#tipo-do-arquivo-de-backup-rhuan-21122026), [repetições do outro lado](../historico/BACKLOG-UX-REGISTROS.md#repetições-do-outro-lado-no-unilateral-rhuan-21122026) e [seletor de período](../historico/BACKLOG-UX-REGISTROS.md#cabeçalho-do-seletor-de-período-rhuan-21122026).

| ID / origem | Resultado |
| --- | --- |
| UX-FB-21 (Rhuan) | Nativos editáveis no mesmo formulário, com "Restaurar padrão original"; só os campos alterados deixam de acompanhar o catálogo |
| UX-FB-22 (Rhuan) | Tela "Grupos musculares": criar, renomear, arquivar, reativar e excluir sem uso |
| UX-FB-23 (Rhuan) | Participação de 0 a 1 por grupo; histórico com séries equivalentes e volume atribuído, inclusive em treinos já feitos |
| UX-FB-27 (Rhuan) | `.loggym` ou `.txt` na exportação manual e no automático, com o mesmo conteúdo |
| UX-FB-28 (Rhuan) | Cabeçalho do seletor de período legível e grade sem corte em tela estreita |
| UX-FB-29 (Rhuan) | Opção de levar as repetições ao outro lado da mesma série ao confirmar um lado |

## Implementados na S20

Plano aprovado pelo Rhuan em 20/12/2026. Regras na [decisão S20](../decisoes/S20-anotacoes-cores-divisoes.md). [Homologação](../homologacao/HOMOLOGACAO-S20.md) aprovada na mesma data, com três ajustes já incluídos.

| ID / origem | Resultado |
| --- | --- |
| UX-FB-24 (Rhuan) | Caderninho ao lado do histórico, no treino e no detalhe do histórico, com a anotação deste treino e as anteriores do exercício; alça de arrastar alinhada com a série 1 |
| UX-FB-25 (Rhuan) | Grade de 24 cores sem "Automática", cor marcada na amostra, "+" para cor personalizada; cores antigas mantidas (Room v10, backup v9) |
| UX-FB-26 (Rhuan) | Divisão movida desliza, fica destacada e a lista rola até ela, depois de gravar |

## Implementados na S17

O texto original e os pontos refinados estão no [registro histórico](../historico/BACKLOG-UX-REGISTROS.md#mensagens-de-19122026-hlp); as regras adotadas, na [decisão S17](../decisoes/S17-melhorias-backlog.md).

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

Pedido do Rhuan em 20/12/2026, sobre a S17. Regras na [decisão S18](../decisoes/S18-refinamentos-treino-catalogo.md).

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

Consulte as [entregas](../projeto/SPRINTS.md) para os commits de integração e [decisões S15/S16](../decisoes/) para as regras. O status técnico registra o código integrado; as evidências humanas ficam nos [registros de homologação](../README.md#verificações-e-pendências-registradas).
