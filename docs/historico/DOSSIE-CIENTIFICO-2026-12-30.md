# LogGym: dossiê para avaliação científica

> Retrato enviado para a avaliação de 30/12/2026, antes das [correções que ela gerou](../decisoes/regras-de-participacao.md#7-revisão-científica-ux-fb-68). Não é atualizado.

Tudo o que o app afirma sobre músculos, variações, contagem de séries e planos prontos, para uma avaliação independente. Versão 1.2.0, catálogo v12, ainda não publicada. Gerado em 30/12/2026 a partir das regras que o próprio app executa.

| Parte | Conteúdo |
| --- | --- |
| [1](#1-pedido-ao-avaliador) | O que avaliar e como responder |
| [2](#2-o-app-em-resumo) | O app em resumo |
| [3](#3-como-as-séries-são-contadas) | A conta das séries |
| [4](#4-músculos) | Lista de músculos e onde cada um conta |
| [5](#5-como-o-app-decide-a-participação) | Motor de regras e o que muda ou não a participação |
| [6](#6-evidência-usada) | Os estudos, o que acharam e quais regras os citam |
| [7](#7-pontos-que-já-parecem-frágeis) | Contradições e extrapolações já encontradas |
| [8](#8-características-equipamentos-carga-e-recordes) | Características, equipamentos, carga e recordes |
| [9](#9-planos-prontos) | Planos que vêm no app, com o volume de cada músculo |
| [10](#10-exercício-por-exercício) | Os 38 exercícios, com regras e variações |
| [11](#11-fora-da-biblioteca) | O que saiu das escolhas, mas ainda conta |
| [12](#12-escolhas-de-produto-e-lacunas-conhecidas) | O que é escolha de produto e o que ficou de fora |
| [13](#13-códigos-para-propor-mudanças) | Códigos e formato para propor uma mudança |

## 1. Pedido ao avaliador

Você é um revisor crítico de ciência do exercício. Avalie se este sistema é coerente com a evidência de maior qualidade e diga o que mudar. Discorde quando for o caso: concordar sem verificar não ajuda.

**Perguntas**

1. A **conta das séries** (1, 0,5 ou nada) é defensável? E contar no grupo só a maior participação entre as partes?
2. A **lista de músculos** está certa? Falta, sobra ou está mal agrupado algum?
3. Cada **regra** é sustentada pelo estudo ou pela anatomia que cita? A confiança declarada é justa?
4. O que **não muda** a participação deveria mudar? E o contrário?
5. Os **planos prontos** têm volume, frequência, repetições e descansos adequados para iniciantes e intermediários?
6. Há **contradições internas**, como dois exercícios parecidos com contas diferentes sem motivo?
7. Falta algum **exercício ou variação** importante, ou há algum errado ou inseguro?

**Como pesar a evidência**

| Peso | Fonte |
| --- | --- |
| 1 | Revisões sistemáticas e metanálises de estudos de treino com medida de crescimento muscular |
| 2 | Estudos de treino com ressonância ou ultrassom |
| 3 | Anatomia funcional e biomecânica |
| 4 | EMG de uma sessão. Ativação não é crescimento |
| 5 | Consenso profissional |

**Regras da resposta**

- **Pesquise de novo.** Não se limite aos estudos da parte 6, e procure os que contradizem o app.
- **Dê DOI ou PMID** em cada afirmação com estudo e diga se leu o texto completo ou só o resumo. Sem fonte, escreva "sem estudo direto" e explique pela anatomia. Não invente referências.
- **Separe** "a evidência contradiz" de "não há evidência" e de "é só convenção".
- **Só 1 e 0,5** são usados hoje. Proponha outro valor apenas se um estudo o sustentar.
- **Cite o código da regra**, como `REMADA_RENTE`, em cada crítica.
- **Avalie antes de ler a parte 7**, que traz as suspeitas de quem fez o app. Depois, confirme ou refute cada uma.
- **O arquivo é longo.** Trabalhe por partes, exercício por exercício, e diga o que não chegou a ler.

**Formato da resposta**

1. **Veredito geral**, em até 10 linhas, com nota de 0 a 10 para: conta das séries, músculos, regras, planos prontos e honestidade sobre a incerteza.
2. **O que mudar**, do mais ao menos importante:

| Prioridade | Regra ou tema | Hoje | Proposta | Tipo do problema | Fonte (DOI ou PMID) | Certeza |
| --- | --- | --- | --- | --- | --- | --- |
| P0, P1 ou P2 | `CODIGO` | o que o app faz | o que deveria fazer | contradiz / extrapola / incoerente / falta | link | alta / média / baixa |

- **P0:** a evidência contradiz o app. **P1:** extrapolação ou incoerência relevante. **P2:** refinamento.

3. **Resposta a cada ponto da parte 7**: confirma, refuta ou inconclusivo, com fonte.
4. **O que está certo e deve ficar como está.**
5. **O que não dá para afirmar** com a ciência atual.
6. **Linhas de regra prontas**, no formato da [parte 13](#13-códigos-para-propor-mudanças), para cada mudança P0 e P1.

## 2. O app em resumo

- **Para que serve:** montar planos, registrar treinos de musculação e ver séries por músculo, recordes e cumprimento do plano. Funciona sem internet.
- **Para quem:** praticantes iniciantes a intermediários. Não é ferramenta clínica nem de reabilitação.
- **O que a ciência precisa sustentar:** quais músculos cada exercício treina, quanto cada série conta e o conteúdo dos planos prontos.
- **O que o app não faz:** não recomenda carga nem volume, não diz que um músculo está treinado de menos ou de mais e não estima 1RM. A comparação é sempre com o plano da própria pessoa.
- **O que a pessoa pode mudar:** todos os músculos e fatores de qualquer exercício, de 0 a 1.

| Número | Valor |
| --- | --- |
| Exercícios na biblioteca | 38 |
| Variações prontas | 328 |
| Características de uma variação | 28, com 137 opções |
| Regras de participação | 221 |
| Regras que citam só anatomia | 148 |
| Regras que citam ao menos um estudo | 73 |
| Estudos citados pelas regras | 25 |

**Confiança declarada das regras**

| Confiança | Regras | Só anatomia | Anatomia e estudo | Só estudo |
| --- | --- | --- | --- | --- |
| Alta | 40 | 17 | 2 | 21 |
| Média | 135 | 95 | 7 | 33 |
| Baixa | 46 | 36 | 3 | 7 |

O app mostra este texto em "Por que esses músculos?", junto do motivo de cada regra:

- **Alta:** "Evidência alta: mais de um estudo ou uma ação muscular bem conhecida apontam para isto. Os fatores são uma estimativa, não uma medida do seu corpo."
- **Média:** "Evidência média: a anatomia e os poucos estudos disponíveis apontam para isto. Os fatores são uma estimativa."
- **Baixa:** "Evidência baixa: é a melhor estimativa quando faltam estudos ou uma característica desta variação. Ajuste se a sua execução for outra."

## 3. Como as séries são contadas

**Participação.** Cada exercício dá a cada músculo um valor:

| Valor | Nome no app | Critério |
| --- | --- | --- |
| 1 | Série **direta** | O músculo é o alvo, ou cresceu ou foi ativado de forma comparável a ele nos estudos |
| 0,5 | Série **indireta** | Ajuda de forma relevante: cresce menos ou tem ativação moderada |
| Ausente | Não conta | Só estabiliza, ou não cresceu nos estudos de treino |

**Fórmulas**

- **Séries equivalentes de um músculo** = séries feitas × participação.
- **Diretas:** as séries em que o músculo é o principal ou participa com 1. **Indiretas:** as demais.
- **Grupo com partes:** em cada exercício vale a **maior** participação entre as partes, sem somar. Entre exercícios, soma.
- **Por semana:** total do período ÷ semanas, contadas a partir do primeiro treino da pessoa, com mínimo de uma. Os períodos são 7, 14, 30 ou 90 dias, ou datas escolhidas.
- **Frequência:** dias com série direta por semana.
- **Meta do plano:** as séries de uma volta por todas as divisões do plano, com a mesma conta. Equivale a uma semana para quem faz cada divisão uma vez.
- **Aba Plano:** a única exceção. Cada série conta só no músculo principal, como 1.

**Exemplos**

| Treino | Resultado |
| --- | --- |
| 4 séries de agachamento livre | Vastos 4 diretas; Glúteo máximo 4 diretas; Adutor magno 2 indiretas |
| 3 séries de supino reto com barra | Peito médio e inferior 3 diretas; Peito superior, Tríceps lateral e medial e Ombro anterior 1,5 indireta cada. No grupo Peito, 3 diretas |
| 3 séries de rosca martelo | Braquial 3 diretas; Bíceps e Braquiorradial 1,5 indireta cada |
| 4 séries de tríceps na polia | Cabeça longa 4; lateral e medial 4; no grupo Tríceps, 4, e não 8 |

**O que conta como uma série**

- Toda série concluída, igual às outras. **O app não registra esforço (RIR ou falha), aquecimento nem cadência.**
- Séries por tempo, como pranchas, contam como qualquer outra.
- Uma série unilateral, com os dois lados, conta uma vez.
- Treinos parciais contam no volume por músculo.

**Base do 0,5.** A metarregressão de Pelland et al., 2026 (https://doi.org/10.1007/s40279-025-02344-w; 67 estudos, 2.058 pessoas) comparou contar a série indireta como 1, 0,5 ou 0, e o 0,5 teve o maior apoio relativo. Isso sustenta a convenção no conjunto dos estudos, não o valor de cada músculo em cada exercício. A mesma equipe estimou, por sessão, que ganhos adicionais de hipertrofia deixam de ser detectáveis perto de 11 séries fracionadas (Remmert et al., 2026, https://doi.org/10.1007/s40279-026-02590-6). O app não mostra nem usa esse limite.

**Texto que a pessoa lê no app:** "Cada série vale o fator do músculo no exercício, que você pode ajustar. Com fator 0,5, 4 séries contam como 2. Se o exercício trabalha vários subgrupos do mesmo grupo, vale o maior fator. O número é a média por semana no período, contada a partir do seu primeiro treino, se ele for mais recente. Treinos parciais contam. Depois da barra vem a meta do plano."

## 4. Músculos

Os grupos estão em negrito e as partes deles, com ↳. A tabela considera todas as combinações possíveis dos 38 exercícios.

| Músculo | É o principal em | Conta 1, sem ser o principal, em | Conta 0,5 em |
| --- | --- | --- | --- |
| **Abdômen** | — | — | — |
| ↳ Core profundo | Abdominal | Abdominal | Abdominal |
| ↳ Oblíquos | Abdominal | — | Abdominal |
| ↳ Reto abdominal | Abdominal | Abdominal | Abdominal |
| **Adutores** | Adução de quadril | — | Afundo |
| ↳ Adutor magno | — | Agachamento | Afundo, Agachamento, Agachamento búlgaro, Leg press, Levantamento terra, Subida no banco |
| ↳ Outros adutores | — | — | — |
| **Antebraços** | — | — | — |
| ↳ Braquiorradial | Rosca | — | Barra fixa, Puxada, Remada, Rosca |
| ↳ Extensores do antebraço | Punho e antebraço | Pegada, Punho e antebraço | — |
| ↳ Flexores do antebraço | Pegada, Punho e antebraço | — | — |
| ↳ Pronadores do antebraço | Punho e antebraço | — | — |
| ↳ Supinador | Punho e antebraço | — | — |
| **Bíceps** | Rosca | — | Barra fixa, Punho e antebraço, Puxada, Remada, Rosca |
| ↳ Bíceps, cabeça curta | — | — | — |
| ↳ Bíceps, cabeça longa | — | — | — |
| **Braquial** | Rosca | Rosca | Barra fixa, Puxada, Remada |
| **Costas** | — | — | — |
| ↳ Dorsais | Barra fixa, Pullover, Puxada, Remada | Remada | Escápulas, Pullover, Remada |
| ↳ Lombar | Extensão lombar | Levantamento terra | Abdominal, Extensão lombar, Levantamento terra, Remada |
| ↳ Romboides | Escápulas, Remada | Face pull, Remada | Barra fixa, Crucifixo inverso, Encolhimento, Escápulas, Face pull, Puxada, Remada |
| **Flexores do quadril** | Abdominal, Flexão de quadril | Abdominal | Abdominal |
| **Glúteos** | — | — | — |
| ↳ Glúteo máximo | Afundo, Agachamento búlgaro, Elevação pélvica, Extensão lombar, Glúteo coice, Levantamento terra, Subida no banco | Afundo, Agachamento, Agachamento búlgaro, Leg press, Levantamento terra, Subida no banco | Afundo, Agachamento, Agachamento búlgaro, Extensão lombar, Leg press |
| ↳ Glúteo médio e mínimo | Abdução de quadril | — | Afundo, Agachamento búlgaro, Subida no banco |
| **Ombros** | — | — | — |
| ↳ Ombro anterior | Desenvolvimento, Elevação frontal, Supino | — | Crucifixo, Flexão de braços, Mergulho, Supino |
| ↳ Ombro lateral | Elevação lateral, Remada alta | Desenvolvimento | Desenvolvimento, Escápulas |
| ↳ Ombro posterior | Crucifixo inverso, Face pull, Remada | Escápulas, Remada | Puxada, Remada |
| ↳ Rotadores externos do ombro | Rotação de ombro | Face pull | — |
| ↳ Subescapular | Rotação de ombro | — | — |
| **Panturrilhas** | — | — | — |
| ↳ Gastrocnêmio | Panturrilha | — | Panturrilha |
| ↳ Sóleo | Panturrilha | Panturrilha | — |
| **Peito** | — | — | — |
| ↳ Peito médio e inferior | Crucifixo, Flexão de braços, Mergulho, Pullover, Supino | Supino | Crucifixo, Flexão de braços, Mergulho, Pullover, Supino |
| ↳ Peito superior | Crucifixo, Flexão de braços, Supino | Supino | Crucifixo, Desenvolvimento, Flexão de braços, Supino |
| **Posteriores de coxa** | — | — | — |
| ↳ Bíceps femoral, cabeça curta | — | Flexora | — |
| ↳ Posteriores biarticulares | Flexora, Levantamento terra | Extensão lombar | Elevação pélvica, Extensão lombar, Glúteo coice, Levantamento terra |
| **Quadríceps** | — | — | — |
| ↳ Reto femoral | — | Agachamento, Cadeira extensora | Flexão de quadril |
| ↳ Vastos | Afundo, Agachamento, Agachamento búlgaro, Cadeira extensora, Leg press, Subida no banco | Afundo, Agachamento búlgaro, Levantamento terra, Subida no banco | Afundo, Agachamento búlgaro, Levantamento terra |
| **Serrátil anterior** | Escápulas | Flexão de braços | — |
| **Tibial anterior** | Tibial | — | — |
| **Trapézio** | — | — | — |
| ↳ Trapézio médio e inferior | Encolhimento, Escápulas | Escápulas, Face pull, Remada | Crucifixo inverso, Face pull, Puxada, Remada |
| ↳ Trapézio superior | Encolhimento | — | Encolhimento, Remada alta |
| **Tríceps** | — | — | — |
| ↳ Tríceps, cabeça longa | Tríceps | Tríceps | Pullover, Tríceps |
| ↳ Tríceps, lateral e medial | Mergulho, Supino, Tríceps | Flexão de braços, Mergulho, Supino, Tríceps | Desenvolvimento, Flexão de braços, Supino |

- **Um grupo com traços** só recebe séries pelas partes dele.
- **Bíceps** não separa as cabeças no catálogo, por falta de estudo que as distinga em puxadas, remadas e roscas. A pessoa pode marcá-las à mão.
- **Agregados por falta de evidência para dividir:** trapézio médio e inferior, glúteo médio e mínimo, vastos, tríceps lateral e medial.
- **Sem linha própria:** levantador da escápula, tensor da fáscia lata, quadrado lombar, fibulares, pescoço, redondo maior e supraespinal.
- **Fora das escolhas**, mas mantidos onde a pessoa já marcou: Parte superior das costas, Manguito rotador e Abdutores.

**Por função.** As estatísticas também mostram as mesmas séries reunidas por função, com a maior participação de cada exercício:

| Função | Reúne |
| --- | --- |
| Flexores do cotovelo | Bíceps, Braquial e Braquiorradial |
| Meio das costas | Romboides e Trapézio médio e inferior |
| Extensores do quadril | Glúteo máximo, Posteriores biarticulares e Adutor magno |
| Abdutores do quadril | Glúteo médio e mínimo |
| Tronco | Abdômen e Lombar |

## 5. Como o app decide a participação

O app segue sempre a mesma ordem:

1. **Parte do tipo.** Cada tipo tem uma participação de base.
2. **Aplica as características informadas.** Cada regra troca só os músculos que cita.
3. **Se duas regras discordam, vence a mais específica.** Na remada, do mais fraco ao mais forte: orientação da pegada, abertura da pegada, direção da puxada, caminho do cotovelo, e cotovelo com direção.
4. **Se falta a característica que decide a conta, o app pergunta.** "Não sei" mantém a sugestão, com confiança menor.

**Muda a ativação**

| Característica | Onde | Efeito |
| --- | --- | --- |
| Caminho do cotovelo | Remada, Desenvolvimento | Rente leva a remada ao dorsal; aberto, aos romboides e ao trapézio médio. No desenvolvimento, aberto põe o ombro lateral em 1 |
| Direção da puxada | Remada | Ao quadril, dorsal. Ao peito ou ao rosto, meio das costas |
| Orientação da pegada | Rosca, Remada | Supinada, bíceps; neutra, braquial; pronada, braquiorradial. Na remada, supinada é só um indício de cotovelo rente |
| Abertura da pegada | Supino, Flexão de braços, Remada | Fechada põe o tríceps em 1. Aberta, na remada, é só um indício de cotovelo aberto |
| Ângulo do banco | Supino, Desenvolvimento | A partir de 60°, o supino passa a ser de ombro. No desenvolvimento, 45° ou 60° soma o peito superior |
| Altura da polia | Crucifixo reto e crossover | Alta, peito médio e inferior; baixa, peito superior |
| Inclinação do tronco | Puxada | Inclinado para trás, soma o trapézio médio e o ombro posterior em 0,5 |
| Posição do braço | Tríceps | Acima da cabeça, a cabeça longa é a principal; atrás do corpo, ela cai para 0,5 |
| Apoio do corpo e inclinação do tronco | Remada, Encolhimento | Inclinado sem apoio soma a lombar; apoiado, tira. No encolhimento, o tronco inclinado leva ao trapézio médio |
| Inclinação do tronco e passada | Agachamento búlgaro, Afundo, Subida no banco (só o tronco), Mergulho (só o tronco) | Inclinado ou passada longa, glúteo. Ereto com passada curta, vastos. No mergulho, ereto é tríceps e inclinado, peito |
| Profundidade | Agachamento, Leg press | Abaixo da paralela põe o glúteo máximo em 1. Acima dela, o agachamento reduz o glúteo e o leg press perde o adutor magno |
| Joelhos | Panturrilha, Elevação pélvica, Glúteo coice | Dobrados, sóleo; estendidos, gastrocnêmio e sóleo. Na pélvica, pernas mais longe somam os posteriores. No coice, dobrados tiram os posteriores |
| O que se move | Abdominal, Extensão lombar | A coluna, abdômen ou lombar. Só o quadril, flexores do quadril ou glúteo e posteriores |
| Escápulas | Flexão de braços, Face pull, Crucifixo inverso | Indo até o fim, somam o serrátil na flexão e põem o meio das costas em 1 no face pull. Paradas, no crucifixo inverso, deixam só o ombro posterior |
| Giro no fim | Face pull | Soma os rotadores externos |

O **equipamento** só muda a ativação em dois casos: no pullover tradicional, com máquina, polia ou elástico, o dorsal vira o principal; no desenvolvimento com landmine, o peito superior soma 0,5. Nos demais, o que muda é o tipo, como o levantamento terra com trap bar.

**Não muda a ativação, só separa o histórico**

| O que | Por quê |
| --- | --- |
| Unilateral, bilateral ou alternada | O músculo é o mesmo |
| Posição, abertura e pontas dos pés | Os estudos divergem ou não mostram outra divisão entre os músculos |
| Encosto do leg press e da extensora | Muda o sinal elétrico ou o alongamento, sem mudar quais músculos contam 1 |
| Pegada e pegador nas puxadas e no tríceps | Diferenças pequenas ou sem estudo |
| Caminho do cabo e altura da polia na elevação lateral | Mudam onde pesa mais; cabo e halter cresceram igual no estudo |
| Forma de segurar, calcanhares, trajeto, posição da carga, amplitude e ajuda | Sem evidência para outra participação |

**Confiança.** Cada regra tem um nível, que o app mostra em "Por que esses músculos?":

- **Alta:** mais de um estudo ou uma ação muscular bem conhecida.
- **Média:** a anatomia e poucos estudos apontam para isso.
- **Baixa:** a melhor estimativa quando faltam estudos ou uma característica da variação.

**Cotovelo deduzido da pegada.** Só na remada: pegada fechada e neutra juntas, ou triângulo, valem como cotovelo rente enquanto a pessoa não informar outro caminho nem puxar ao peito ou ao rosto. A confiança dessa regra é baixa. Só fechada, só neutra ou só pronada não dizem nada, e o app pergunta.

**Critérios usados para escrever as regras**

- Estudo de treino vale mais que EMG.
- O mesmo movimento tem os mesmos músculos, com ou sem carga.
- Uma característica só muda a conta quando a mudança passa de "ajuda" para "trabalha tanto quanto o alvo", ou o contrário. Diferenças menores ficam só no histórico.
- Quando os estudos divergem, a participação não muda.

## 6. Evidência usada

- **Li os resumos** dos 25 estudos abaixo no PubMed em 30/12/2026. **Não li os textos completos.** Os achados estão em palavras próprias, e só no que o resumo diz.
- **`ANATOMY`** não aponta para um livro específico: quer dizer ação muscular descrita em anatomia, sem estudo direto. É a única base de 148 das 221 regras.
- **Nenhum estudo valida 1 e 0,5 exercício por exercício.**

**`PRESS_01`** · Rodríguez-Ridao et al., 2020. Supino em cinco inclinações. https://doi.org/10.3390/ijerph17197339

- **Desenho:** EMG de uma sessão, 30 adultos treinados, 60% de 1RM, barra, bancos a 0°, 15°, 30°, 45° e 60°.
- **Achado:** Porção superior do peitoral com o maior sinal a 30°; média e inferior a 0°; deltoide anterior a 60°. Tríceps (cabeça medial) parecido em todos. Acima de 45°, sobe o deltoide anterior e cai o peitoral.
- **Limite para o app:** Não mede crescimento. Não testou 75°, 90°, banco declinado, halteres nem máquina. O tríceps medido foi só a cabeça medial.
- **Regras que citam (8):** `SUPINO`, `SUPINO_INCLINADO`, `SUPINO_BANCO_60`, `SUPINO_BANCO_ALTO`, `SUPINO_BANCO_45`, `SUPINO_BANCO_BAIXO`, `CRUCIFIXO_INCLINADO`, `DESENVOLVIMENTO_BANCO`

**`PRESS_02`** · Lauver et al., 2016. Ângulo do banco no supino. https://doi.org/10.1080/17461391.2015.1022605

- **Desenho:** EMG de uma sessão, 14 homens treinados, 65% de 1RM, barra, −15°, 0°, 30° e 45°.
- **Achado:** Na fase concêntrica inteira, o peitoral superior não diferiu entre os ângulos; 30° e 45° só superaram em um trecho dela. O peitoral inferior foi maior a −15°, 0° e 30° que a 45°.
- **Limite para o app:** Não mede crescimento. Não sustenta tirar o peitoral superior do declinado: ver o ponto A1.
- **Regras que citam (3):** `SUPINO`, `SUPINO_INCLINADO`, `SUPINO_DECLINADO`

**`ROW_EMG_01`** · Padovan et al., 2026 (on-line em 2025). Remada sentada fechada e aberta. https://doi.org/10.5114/jhk/209550

- **Desenho:** EMG de alta densidade em uma sessão, 14 homens treinados, 8RM.
- **Achado:** Fechada: mais sinal no dorsal. Aberta: mais no trapézio superior, médio e inferior, no deltoide lateral e, só na descida, nos eretores.
- **Limite para o app:** Comparou larguras de pegada, não caminhos do cotovelo. Não mediu romboides, que são profundos. O resumo não relata diferença de amplitude no deltoide posterior nem no bíceps.
- **Regras que citam (10):** `REMADA`, `REMADA_JUNTO`, `REMADA_COM_APOIO_ABERTA`, `REMADA_SEM_APOIO`, `REMADA_FECHADA_NEUTRA`, `REMADA_MAO_ABERTA`, `REMADA_FECHADA_ABDOMEN`, `REMADA_RENTE`, `REMADA_MEIO`, `REMADA_ABERTA`

**`PULL_01`** · Lusk et al., 2010. Largura e orientação da mão na puxada. https://doi.org/10.1519/JSC.0b013e3181ddb0ab

- **Desenho:** EMG de uma sessão, 12 homens, 70% de 1RM, quatro pegadas.
- **Achado:** Pronada com mais sinal no dorsal que supinada; a largura não importou. Trapézio médio e bíceps sem diferença.
- **Limite para o app:** Não mede crescimento. Diverge de PULL_02 quanto à orientação da mão.
- **Regras que citam (4):** `PUXADA`, `PUXADA_PEGADA`, `PUXADA_ORIENTACAO`, `BARRA_PEGADA`

**`PULL_02`** · Buonsenso et al., 2025. Sete variações de puxada. https://doi.org/10.3390/jfmk10030345

- **Desenho:** EMG de uma sessão, 40 homens com 5 anos ou mais de treino, 70% de 1RM.
- **Achado:** Sem diferença entre as variações no geral. A exceção foi o deltoide posterior, maior com o tronco inclinado a 30° em pegada aberta pronada.
- **Limite para o app:** Não relata diferença no trapézio com o tronco inclinado: ver o ponto A6.
- **Regras que citam (5):** `PUXADA`, `PUXADA_INCLINADA`, `PUXADA_PEGADA`, `PUXADA_ORIENTACAO`, `BARRA_PEGADA`

**`PULL_03`** · Lehman et al., 2004. Puxadas e remadas sentadas. https://doi.org/10.1186/1476-5918-3-4

- **Desenho:** EMG isométrica em uma sessão, quatro tarefas.
- **Achado:** Bíceps igual em todas. Trapézio médio e romboides, medidos juntos, com o maior sinal na remada. Juntar as escápulas de propósito não mudou isso.
- **Limite para o app:** Isometria de 10 s, e não repetições. O eletrodo não separa romboides de trapézio médio.
- **Regras que citam (4):** `PUXADA`, `BARRA`, `REMADA`, `REMADA_JUNTO`

**`REAR_01`** · Schoenfeld et al., 2013. Posição da mão no crucifixo inverso na máquina. https://doi.org/10.1519/JSC.0b013e318281e1e9

- **Desenho:** EMG até a falha, 19 homens treinados.
- **Achado:** Mão neutra com mais sinal que pronada no deltoide posterior (diferença pequena) e no infraespinal.
- **Limite para o app:** Não mede crescimento. O infraespinal trabalhou, e o app não conta rotadores externos no crucifixo inverso.
- **Regras que citam (2):** `INVERSO`, `INVERSO_PEGADA`

**`LAT_RAISE_01`** · Larsen et al., 2025. Elevação lateral com halter e com cabo. https://doi.org/10.3389/fphys.2025.1611468

- **Desenho:** Treino de 8 semanas, 24 pessoas treinadas, um braço em cada condição, ultrassom.
- **Achado:** Deltoide lateral cresceu de 3,3% a 4,6%, sem diferença entre halter e cabo.
- **Limite para o app:** Mediu só o deltoide lateral. Não comparou alturas de polia nem cabo à frente e atrás.
- **Regras que citam (2):** `LATERAL`, `LATERAL_CABO`

**`PULLOVER_01`** · Marchetti e Uchida, 2011. Pullover com barra. https://doi.org/10.1123/jab.27.4.380

- **Desenho:** EMG de uma sessão, 8 homens, carga de 30% do peso corporal.
- **Achado:** Peitoral com mais sinal que o dorsal.
- **Limite para o app:** Amostra muito pequena e carga leve. Não mediu o tríceps nem comparou com máquina ou polia.
- **Regras que citam (1):** `PULLOVER_LIVRE`

**`TRICEPS_01`** · Maeo et al., 2023. Extensão de cotovelo acima da cabeça e ao lado do corpo. https://doi.org/10.1080/17461391.2022.2100279

- **Desenho:** Treino de 12 semanas, 21 adultos, um braço em cada condição, ressonância.
- **Achado:** Cabeça longa: +28,5% acima da cabeça e +19,6% ao lado do corpo. Lateral e medial: +14,6% e +10,5%.
- **Limite para o app:** Polia, um braço. Não testou tríceps testa, francês com halter, coice nem mergulho.
- **Regras que citam (4):** `TRICEPS`, `TRICEPS_ACIMA`, `TRICEPS_BRACO_ACIMA`, `TRICEPS_BRACO_AO_LADO`

**`CURL_01`** · Attarieh et al., 2025. Rosca Scott e Bayesian no cabo. https://doi.org/10.1002/ejsc.12279

- **Desenho:** Treino de 10 semanas, 15 homens jovens, um braço em cada condição, ultrassom.
- **Achado:** Bíceps e braquial cresceram nas duas, sem diferença. Bíceps de 6% a 9%, braquial de 8% a 10%.
- **Limite para o app:** Espessura, sem separar as cabeças do bíceps. Não mediu o braquiorradial.
- **Regras que citam (3):** `ROSCA`, `ROSCA_ORIENTACAO`, `ROSCA_POSICAO`

**`CURL_02`** · Kobayashi et al., 2026. Rosca inclinada e Scott com halter. https://doi.org/10.1080/02640414.2026.2741751

- **Desenho:** Treino de 12 semanas, 21 adultos sem treino, um braço em cada condição, ressonância.
- **Achado:** Bíceps +22,1% na inclinada e +18,9% na Scott. Braquial +17,1% e +21,1%. Braquiorradial +13,5% e +17,6%. Total dos flexores sem diferença.
- **Limite para o app:** Achou diferenças pequenas a moderadas entre os músculos. Não separou as cabeças do bíceps nem testou pegada neutra ou pronada.
- **Regras que citam (2):** `ROSCA`, `ROSCA_ORIENTACAO`

**`CURL_03`** · Coratella et al., 2023. Rosca supinada, neutra e pronada. https://doi.org/10.3390/sports11030064

- **Desenho:** EMG de uma sessão, 10 fisiculturistas, 6 repetições com 8RM.
- **Achado:** Bíceps maior com a mão supinada que neutra (12%) e pronada (19%). O braquiorradial **também** foi maior com a mão supinada, por 5% a 6%.
- **Limite para o app:** Não mediu o braquial. Contraria a ideia de que a mão pronada dá mais trabalho ao braquiorradial.
- **Regras que citam (2):** `ROSCA_MARTELO`, `ROSCA_NEUTRA`

**`CURL_04`** · Kleiber et al., 2015. Bíceps e braquiorradial conforme a mão. https://doi.org/10.3389/fphys.2015.00215

- **Desenho:** EMG de flexões de cotovelo a 20°/s, 16 pessoas.
- **Achado:** A contribuição do braquiorradial mudou com a mão pronada, em relação à neutra e à supinada. A do bíceps não mudou.
- **Limite para o app:** Não é treino de força pesado e não mediu o braquial.
- **Regras que citam (4):** `ROSCA_MARTELO`, `ROSCA_INVERSA`, `ROSCA_NEUTRA`, `ROSCA_PRONADA`

**`LEG_01`** · Kinoshita et al., 2026. Extensora e leg press. https://doi.org/10.1249/MSS.0000000000003957

- **Desenho:** Treino de 12 semanas, 17 adultos sem treino, uma perna em cada condição, ressonância de 17 músculos.
- **Achado:** Leg press: vastos de +4,4% a +6,2%, glúteo máximo **+15,4%**, adutor magno +6,2%, reto femoral +1,1% (não significativo). Extensora: reto femoral +13,2%, vastos de +5,0% a +7,2%.
- **Limite para o app:** Iniciantes. Não comparou profundidades nem posições dos pés. Ver o ponto A2.
- **Regras que citam (3):** `LEG_PRESS`, `LEG_PRESS_FUNDO`, `EXTENSORA`

**`LEG_02`** · Martín-Fuentes et al., 2020. Revisão sobre variações do leg press. https://doi.org/10.3390/ijerph17134626

- **Desenho:** Revisão sistemática de EMG.
- **Achado:** Vastos com o maior sinal, seguidos de perto pelo reto femoral. Poucos estudos concordam sobre o efeito de mudar pés ou ângulos.
- **Limite para o app:** O sinal do reto femoral foi alto, mas ele quase não cresceu em LEG_01: exemplo de como EMG e crescimento divergem.
- **Regras que citam (3):** `AGACHAMENTO_PES`, `LEG_PRESS_ALTURA`, `LEG_PRESS_ABERTURA`

**`LEG_03`** · Marchetti et al., 2023. Encosto do leg press. https://doi.org/10.1519/JSC.0000000000004504

- **Desenho:** EMG de uma sessão, 15 homens treinados, encosto a 90° e 125°.
- **Achado:** Vasto lateral maior a 125°, bíceps femoral maior a 90°, glúteo máximo igual.
- **Limite para o app:** Não mede crescimento.
- **Regras que citam (1):** `LEG_PRESS_ENCOSTO`

**`LEG_04`** · Larsen et al., 2025. Ângulo do quadril na extensora. https://doi.org/10.1080/02640414.2024.2444713

- **Desenho:** Treino de 10 semanas, 22 homens sem treino, uma perna em cada condição, ultrassom.
- **Achado:** Quadril a 40° de flexão fez o reto femoral crescer mais que a 90°; vasto lateral igual.
- **Limite para o app:** O app usa isto também para o nórdico reverso, que o estudo não testou.
- **Regras que citam (3):** `EXTENSORA`, `EXTENSORA_NORDICA`, `EXTENSORA_ENCOSTO`

**`SQUAT_01`** · Kubo et al., 2019. Agachamento completo e meio agachamento. https://doi.org/10.1007/s00421-019-04181-y

- **Desenho:** Treino de 10 semanas, 17 homens, dois grupos, ressonância.
- **Achado:** Completo: extensores do joelho +4,9%, adutores +6,2%, glúteo máximo +6,7%. Meio: +4,6%, +2,7% e +2,2%. Reto femoral e posteriores não cresceram.
- **Limite para o app:** Grupos de 8 e 9 pessoas. O app traduz "completo" como abaixo da paralela e "meio" como acima dela, e estende o resultado a hack, pêndulo e leg press.
- **Regras que citam (6):** `AGACHAMENTO`, `AGACHAMENTO_MAQUINA`, `AGACHAMENTO_PARCIAL`, `AGACHAMENTO_FUNDO`, `LEG_PRESS_FUNDO`, `LEG_PRESS_PARCIAL`

**`BSS_01`** · Aygun-Polat et al., 2025. Agachamento búlgaro com o tronco reto e inclinado. https://doi.org/10.1186/s13102-025-01306-z

- **Desenho:** EMG de uma sessão, 21 atletas mulheres.
- **Achado:** Tronco inclinado aumentou glúteo máximo, bíceps femoral **e reto femoral**. Com a fita de suspensão, aumentaram os eretores.
- **Limite para o app:** Não mede crescimento nem testou o comprimento da passada. O app o usa também no afundo.
- **Regras que citam (6):** `BULGARO`, `BULGARO_INCLINADO`, `BULGARO_GLUTEO`, `AFUNDO`, `AFUNDO_INCLINADO`, `AFUNDO_GLUTEO`

**`GLUTE_01`** · Plotkin et al., 2023. Elevação pélvica e agachamento. https://doi.org/10.3389/fphys.2023.1279170

- **Desenho:** Treino de 9 semanas, 34 pessoas sem treino, dois grupos, ressonância.
- **Achado:** Glúteo cresceu parecido nos dois. Quadríceps e adutores cresceram mais no agachamento. Glúteo médio e mínimo e posteriores cresceram pouco ou nada. O EMG maior da elevação pélvica não previu mais crescimento.
- **Limite para o app:** Uma correção de 28/10/2026 (10.3389/fphys.2026.1987823) mudou financiamento, conflitos de interesse e registro. Segundo ela, os dados e resultados não mudam.
- **Regras que citam (2):** `AGACHAMENTO`, `PELVICA`

**`GLUTE_02`** · Krause Neto et al., 2025. Treino e crescimento do glúteo máximo. https://doi.org/10.3389/fphys.2025.1542334

- **Desenho:** Revisão sistemática com metanálise, 12 estudos.
- **Achado:** Efeito moderado. Elevação pélvica, agachamento até a paralela ou completo, leg press e extensão de quadril ajoelhada fazem o glúteo crescer.
- **Limite para o app:** Não dá um valor por exercício. Inclui o leg press entre os que fazem o glúteo crescer.
- **Regras que citam (2):** `LOMBAR_QUADRIL`, `COICE`

**`GLUTE_03`** · Neto et al., 2020. Ativação do glúteo máximo. https://pmc.ncbi.nlm.nih.gov/articles/PMC7039033/

- **Desenho:** Revisão sistemática de EMG, 16 estudos.
- **Achado:** Ativação muito alta (acima de 60%) em subidas no banco, elevações pélvicas, afundos, agachamento dividido, belt squat e levantamentos terra.
- **Limite para o app:** Não mede crescimento.
- **Regras que citam (3):** `SUBIDA`, `TERRA`, `TERRA_TRAP_BAR`

**`HAM_01`** · Maeo et al., 2021. Flexora sentada e deitada. https://doi.org/10.1249/MSS.0000000000002523

- **Desenho:** Treino de 12 semanas, 20 adultos, uma perna em cada condição, ressonância.
- **Achado:** Posteriores inteiros +14% sentada e +9% deitada. A diferença veio dos biarticulares; a cabeça curta cresceu igual, 10% e 9%.
- **Limite para o app:** O app dá o mesmo valor às duas. O resumo não relata o gastrocnêmio.
- **Regras que citam (1):** `FLEXORA`

**`CALF_01`** · Kinoshita et al., 2023. Panturrilha em pé e sentada. https://doi.org/10.3389/fphys.2023.1272106

- **Desenho:** Treino de 12 semanas, 14 adultos sem treino, uma perna em cada condição, ressonância.
- **Achado:** Gastrocnêmio lateral +12,4% em pé e +1,7% sentada; medial +9,2% e +0,6%. Sóleo +2,1% e +2,9%, sem diferença.
- **Limite para o app:** O sóleo cresceu pouco nas duas. Não testou leg press nem joelho em ângulos intermediários.
- **Regras que citam (5):** `PANTURRILHA`, `PANTURRILHA_SENTADA`, `PANTURRILHA_RETA`, `PANTURRILHA_MEIO`, `PANTURRILHA_DOBRADA`

**Citados nas decisões do catálogo, mas não ligados a uma regra.** Também só pelo resumo:

| Estudo | O que diz | Onde pesa no app |
| --- | --- | --- |
| Pelland et al., 2026, https://doi.org/10.1007/s40279-025-02344-w | Contar a série indireta como 0,5 teve o maior apoio relativo; mais volume, mais hipertrofia, com retorno decrescente; frequência com efeito pequeno ou nulo na hipertrofia | Convenção do 0,5 |
| Remmert et al., 2026, https://doi.org/10.1007/s40279-026-02590-6 | Retorno decrescente por sessão, com ponto estimado perto de 11 séries fracionadas para hipertrofia | Não é usado |
| Brandão et al., 2020, https://doi.org/10.1519/JSC.0000000000003550 | A cabeça lateral do tríceps cresceu mais com o supino que com o tríceps testa sozinho; a longa, mais com o tríceps testa; a medial, igual | Tríceps no supino |
| Campos et al., 2020, https://doi.org/10.2478/hukin-2020-0033 | EMG. Deltoide lateral parecido no desenvolvimento e na elevação lateral. Anterior parecido no supino, na elevação lateral e no crucifixo | Ombros |
| Kassiano et al., 2025, https://doi.org/10.1055/a-2517-0509 | Rosca inclinada cresceu mais a parte proximal do braço; Scott, a distal | Roscas |
| Youdas et al., 2010, https://doi.org/10.1519/JSC.0b013e3181f1598c | EMG. Supinada com mais bíceps e peitoral; pronada com mais trapézio inferior | Barra fixa |
| Martín-Fuentes et al., 2020, https://doi.org/10.1371/journal.pone.0229507 | Revisão de EMG. No terra, eretores e quadríceps acima de glúteo e bíceps femoral. No romeno, posteriores acima dos eretores | Levantamento terra |
| Camara et al., 2016, https://doi.org/10.1519/JSC.0000000000001352 | EMG. Trap bar com mais vasto lateral; barra reta com mais bíceps femoral e eretores | Trap bar |
| McKenzie et al., 2022, https://doi.org/10.3390/ijerph192013211 | EMG. Mergulho no banco centrado no tríceps, com mais extensão do ombro; na barra, picos maiores | Mergulhos |
| Marcolin et al., 2015, https://doi.org/10.4085/1062-6050-50.9.09 | EMG, 8 pessoas. Base estreita com mais tríceps e peitoral | Flexão de braços |
| de Almeida Paz et al., 2022, https://doi.org/10.1016/j.jbmt.2022.01.001 | EMG. A máquina abdutora teve a melhor relação entre glúteo médio e tensor da fáscia lata | Abdução de quadril |
| Escamilla et al., 2006 (PMID 16649890) e 2010 (https://doi.org/10.2519/jospt.2010.3073) | EMG. Roda, elevação de joelhos suspenso e abdominal reverso inclinado entre os de maior sinal abdominal | Abdominais |
| Oliva-Lozano e Muyor, 2020, https://doi.org/10.3390/ijerph17124306 | Revisão de EMG do tronco. Falta pesquisa sobre o transverso, e os métodos variam | Core profundo |

## 7. Pontos que já parecem frágeis

Suspeitas encontradas ao comparar as regras com os resumos dos estudos. **Nenhuma foi corrigida.** São hipóteses para confirmar ou refutar.

### A. O estudo citado parece apontar para outro lado

| # | Regra | O que o app faz | O que o estudo mostra |
| --- | --- | --- | --- |
| A1 | `SUPINO_DECLINADO` | Tira o Peito superior no declinado | `PRESS_02`: o sinal do peitoral superior a −15° não diferiu do banco reto |
| A2 | `LEG_PRESS` | Glúteo máximo e Adutor magno 0,5; Vastos 1 | `LEG_01`: glúteo máximo cresceu 15,4%, adutor magno 6,2% e vastos de 4,4% a 6,2%. Pelo critério da parte 3, os dois poderiam ser 1 |
| A3 | `ROSCA_PRONADA`, `ROSCA_INVERSA` | Braquiorradial é o principal com a palma para baixo | `CURL_03` achou mais sinal no braquiorradial com a mão supinada. A regra cita só `CURL_04`, que aponta para ela |
| A4 | `ROSCA_MARTELO`, `ROSCA_NEUTRA` | Braquial é o principal; Bíceps cai para 0,5 | `CURL_03` e `CURL_04` não mediram o braquial. A diferença do bíceps foi de 12% em um e nenhuma no outro |
| A5 | `ROSCA_POSICAO`, `ROSCA_ORIENTACAO` | Posição do braço não muda nada | `CURL_02` achou bíceps maior na inclinada, e braquial e braquiorradial maiores na Scott. As diferenças são pequenas, mas o app só diz que "as duas roscas cresceram igual" |
| A6 | `PUXADA_INCLINADA` | Tronco inclinado soma Trapézio médio e inferior e Ombro posterior, 0,5 | `PULL_02` só relata aumento no deltoide posterior |
| A7 | `BULGARO_INCLINADO`, `AFUNDO_INCLINADO` | Reto femoral e posteriores não contam | `BSS_01`: com o tronco inclinado, reto femoral e bíceps femoral também aumentaram |
| A8 | `LEG_PRESS_PARCIAL` e `AGACHAMENTO_PARCIAL` | No leg press parcial sai o Adutor magno e fica o Glúteo; no agachamento parcial ficam os dois | `SQUAT_01`: no meio agachamento, os dois cresceram, e os adutores um pouco mais. A regra do leg press contradiz a do agachamento com o mesmo estudo |
| A9 | `TRICEPS`, `TRICEPS_BRACO_AO_LADO` | Lateral e medial é o principal com o braço ao lado | `TRICEPS_01`: também nessa posição a cabeça longa cresceu mais, 19,6% contra 10,5%. As duas valem 1, então só muda o principal |
| A10 | `SUPINO` | Tríceps lateral e medial 0,5 | Brandão et al.: a cabeça lateral cresceu mais com o supino que com o tríceps testa sozinho |

### B. A regra vai além do que foi estudado

| # | Regra | Extrapolação |
| --- | --- | --- |
| B1 | `REMADA` e todas as remadas | **Romboides** é o principal em várias, mas nenhum estudo citado o mede sozinho. `ROW_EMG_01` mede o trapézio, e `PULL_03` mede trapézio médio e romboides juntos. Dar 1 a Romboides e 0,5 ao Trapézio médio não tem base direta |
| B2 | `REMADA_RENTE`, `REMADA_MEIO`, `REMADA_ABERTA` | O estudo comparou pegada fechada e aberta. O app aplica o resultado ao caminho do cotovelo |
| B3 | `REMADA_FECHADA_NEUTRA`, `REMADA_FECHADA_ABDOMEN` | Deduzir o cotovelo rente da pegada fechada e neutra é plausível, mas não foi medido |
| B4 | `REMADA_ABERTA`, `REMADA_MAO_ABERTA` | A pegada aberta também deu mais sinal ao deltoide lateral e ao trapézio superior. O app não conta nenhum dos dois |
| B5 | `REMADA_ABERTA_PEITO`, `REMADA_POSTERIOR` | Ombro posterior passa a 1, ou a principal, só por anatomia |
| B6 | `SUPINO_BANCO_60`, `SUPINO_BANCO_ALTO` | Zera o Peito médio e inferior a partir de 60°. A 60° há medida de EMG; 75° e 90° não foram testados no estudo citado |
| B7 | `SUPINO_INCLINADO` | Troca o principal para Peito superior de 15° a 45° e reduz o médio e inferior a 0,5. `PRESS_01` apoia 30°, mas `PRESS_02` achou o peitoral inferior a 30° perto do banco reto |
| B8 | `AGACHAMENTO_MAQUINA` | Glúteo 0,5 em hack, pêndulo e V-squat cita `SQUAT_01`, cujo resumo não fala dessas máquinas |
| B9 | `TRICEPS_ACIMA` | Trata o tríceps testa como "acima da cabeça", com confiança alta. O estudo testou a extensão acima da cabeça |
| B10 | `BARRA_PEGADA` | Diz que a mão muda pouco, citando estudos de puxada. Youdas et al., na barra fixa, acharam diferenças em bíceps, peitoral e trapézio inferior |
| B11 | `TERRA`, `TERRA_SUMO` | Glúteo principal, Lombar 1 e Vastos 0,5 no convencional. A revisão de EMG põe eretores e quadríceps acima do glúteo. A lombar trabalha quase em isometria |
| B12 | `ELEVACAO_PERNAS` | Sem informação, dá 1 ao Reto abdominal, mas o motivo exibido diz que isso só vale se a pelve também subir |
| B13 | `DESENVOLVIMENTO`, `LATERAL` | Ombro lateral 0,5 no desenvolvimento, embora Campos et al. tenham achado sinal parecido ao da elevação lateral. O Ombro anterior teve sinal igual no supino (0,5) e na elevação lateral (não conta). Trapézio superior e serrátil não contam em nenhum dos dois |
| B14 | `INVERSO` | `REAR_01` mediu o infraespinal ativo, mas os Rotadores externos não contam |
| B15 | `PULLOVER_LIVRE`, `PULLDOWN_RETO` | Cabeça longa do tríceps 0,5: o estudo citado no pullover não a mediu |
| B16 | `PELVICA_PERNAS_LONGE`, `COICE_JOELHO`, `AFUNDO_LONGO`, `BULGARO_LONGO` | Joelho e passada mudam a conta só por anatomia |
| B17 | Regras de confiança alta | O texto do app diz "mais de um estudo ou uma ação muscular bem conhecida", mas `LEG_PRESS`, `AGACHAMENTO_FUNDO` e `PANTURRILHA_SENTADA` se apoiam em um estudo só |

### C. Convenções da conta

| # | Convenção | Dúvida |
| --- | --- | --- |
| C1 | No grupo vale a maior participação, sem somar | Um grupo como Ombros reúne partes com funções opostas: 3 séries de desenvolvimento e 3 de crucifixo inverso somam 6 em Ombros. A leitura por grupo faz sentido aqui? |
| C2 | Lombar fica em Costas | Séries de levantamento terra entram como diretas em Costas, ao lado das de puxada |
| C3 | Toda série vale igual | Sem esforço nem aquecimento registrados, uma série leve conta como uma perto da falha |
| C4 | Séries por tempo contam como as dinâmicas | Uma prancha de 30 s vale uma série direta de abdômen |
| C5 | Alongamento não muda a conta | Flexora sentada, tríceps acima da cabeça e panturrilha em pé cresceram mais nos estudos, mas a série vale o mesmo |
| C6 | Meta igual a uma volta do plano | Quem repete ou pula divisões na semana compara com um número que não é o da semana |
| C7 | Volume em kg | Dois halteres, unilateral e alternado contam em dobro. O número não serve para comparar exercícios diferentes |

## 8. Características, equipamentos, carga e recordes

### 8.1 Características

São ajustes de uma variação, todos opcionais. "Não informado" é diferente de qualquer opção. "Só separa o histórico" quer dizer que a opção cria outra variação, com a mesma participação.

"Só separa o histórico" quer dizer que a opção cria outra variação, com a mesma participação.

**Abertura da pegada**

- **Opções:** Fechada · Média · Aberta
- **Muda a participação em:** Flexão de braços, Remada, Supino
- **Só separa o histórico em:** Barra fixa, Desenvolvimento, Elevação frontal, Levantamento terra, Mergulho, Pullover, Puxada, Remada alta, Rosca, Tríceps

**Abertura dos pés**

- **Opções:** Pés próximos · Pés na largura do quadril · Pés na largura dos ombros · Pés afastados
- **Muda a participação em:** nenhum exercício
- **Só separa o histórico em:** Agachamento, Elevação pélvica, Leg press, Levantamento terra, Panturrilha

**Ajuda**

- **Opções:** Com ajuda da máquina · Com ajuda de outra pessoa · Com ajuda do elástico
- **Muda a participação em:** nenhum exercício
- **Só separa o histórico em:** Afundo, Agachamento, Agachamento búlgaro, Barra fixa, Flexão de braços, Flexora, Mergulho, Subida no banco, Supino

**Altura da polia**

- **Opções:** Polia baixa · Polia na altura da mão · Polia média · Polia na altura do peito · Polia na altura do rosto · Polia alta
- **Muda a participação em:** Crucifixo
- **Só separa o histórico em:** Abdominal, Abdução de quadril, Adução de quadril, Cadeira extensora, Crucifixo inverso, Desenvolvimento, Elevação frontal, Elevação lateral, Encolhimento, Escápulas, Face pull, Flexão de quadril, Flexora, Glúteo coice, Levantamento terra, Pullover, Punho e antebraço, Remada, Remada alta, Rosca, Rotação de ombro, Supino, Tibial, Tríceps

**Amplitude**

- **Opções:** Amplitude completa · Isometria · Parcial alongada · Parcial encurtada · Parcial no meio
- **Muda a participação em:** nenhum exercício
- **Só separa o histórico em:** Abdominal, Abdução de quadril, Adução de quadril, Afundo, Agachamento, Agachamento búlgaro, Barra fixa, Cadeira extensora, Crucifixo, Crucifixo inverso, Desenvolvimento, Elevação frontal, Elevação lateral, Elevação pélvica, Encolhimento, Escápulas, Extensão lombar, Face pull, Flexão de braços, Flexão de quadril, Flexora, Glúteo coice, Leg press, Levantamento terra, Mergulho, Panturrilha, Pegada, Pullover, Punho e antebraço, Puxada, Remada, Remada alta, Rosca, Rotação de ombro, Subida no banco, Supino, Tibial, Tríceps

**Ângulo do banco**

- **Opções:** Banco declinado · Banco a 0° · Banco a 15° · Banco a 30° · Banco a 45° · Banco a 60° · Banco a 75° · Banco a 90°
- **Muda a participação em:** Desenvolvimento, Supino
- **Só separa o histórico em:** Abdominal, Crucifixo, Crucifixo inverso, Elevação frontal, Elevação lateral, Escápulas, Pullover, Remada, Rosca, Tríceps

**Apoio do corpo**

- **Opções:** Antebraço apoiado · Banco Scott · Braço apoiado · Costas apoiadas · Joelho apoiado · Mão apoiada · Mão e joelho apoiados · Peito apoiado · Quadril apoiado · Sem apoio
- **Muda a participação em:** Encolhimento, Remada
- **Só separa o histórico em:** Abdominal, Afundo, Agachamento, Agachamento búlgaro, Cadeira extensora, Crucifixo, Desenvolvimento, Elevação frontal, Elevação lateral, Elevação pélvica, Escápulas, Face pull, Flexão de quadril, Flexora, Glúteo coice, Levantamento terra, Panturrilha, Punho e antebraço, Puxada, Rosca, Rotação de ombro, Subida no banco, Tibial, Tríceps

**Calcanhares**

- **Opções:** Calcanhares elevados · Calcanhares no chão
- **Muda a participação em:** nenhum exercício
- **Só separa o histórico em:** Afundo, Agachamento, Agachamento búlgaro

**Caminho do cabo**

- **Opções:** Cabo à frente do corpo · Cabo atrás do corpo · Cabo cruzando o corpo · Cabo do mesmo lado · Cabo entre as pernas
- **Muda a participação em:** nenhum exercício
- **Só separa o histórico em:** Abdução de quadril, Adução de quadril, Crucifixo, Crucifixo inverso, Elevação frontal, Elevação lateral, Glúteo coice, Rosca, Tríceps

**Caminho do cotovelo**

- **Opções:** Cotovelo rente · Cotovelo intermediário · Cotovelo aberto
- **Muda a participação em:** Desenvolvimento, Remada
- **Só separa o histórico em:** Barra fixa, Flexão de braços, Mergulho, Pullover, Puxada, Supino, Tríceps

**Direção da puxada**

- **Opções:** Puxando ao quadril · Puxando ao abdômen · Puxando ao peito · Puxando ao rosto
- **Muda a participação em:** Remada
- **Só separa o histórico em:** Puxada

**Encosto**

- **Opções:** Encosto reto · Encosto intermediário · Encosto reclinado
- **Muda a participação em:** nenhum exercício
- **Só separa o histórico em:** Cadeira extensora, Flexora, Leg press

**Escápulas**

- **Opções:** Escápulas livres · Escápulas paradas · Escápulas até o fim
- **Muda a participação em:** Crucifixo inverso, Face pull, Flexão de braços
- **Só separa o histórico em:** Barra fixa, Crucifixo, Desenvolvimento, Puxada, Remada, Supino

**Forma de segurar**

- **Opções:** Com o polegar em volta · Com straps · Pegada gancho · Sem o polegar
- **Muda a participação em:** nenhum exercício
- **Só separa o histórico em:** Barra fixa, Desenvolvimento, Encolhimento, Levantamento terra, Pegada, Punho e antebraço, Puxada, Remada, Remada alta, Rosca, Supino

**Giro no fim**

- **Opções:** Rotação externa no fim · Sem rotação no fim
- **Muda a participação em:** Face pull
- **Só separa o histórico em:** nenhum

**Inclinação do tronco**

- **Opções:** Tronco ereto · Tronco inclinado · Tronco na horizontal
- **Muda a participação em:** Afundo, Agachamento búlgaro, Encolhimento, Mergulho, Puxada, Remada, Subida no banco
- **Só separa o histórico em:** Abdução de quadril, Agachamento, Elevação frontal, Elevação lateral, Escápulas, Flexora, Glúteo coice, Levantamento terra, Pullover, Rosca, Tríceps

**Joelhos**

- **Opções:** Joelhos quase estendidos · Joelhos pouco dobrados · Joelhos dobrados
- **Muda a participação em:** Elevação pélvica, Glúteo coice, Panturrilha
- **Só separa o histórico em:** Abdominal, Abdução de quadril, Adução de quadril, Extensão lombar, Flexão de quadril, Levantamento terra, Tibial

**O que se move**

- **Opções:** Dobrando a coluna · Movendo só o quadril
- **Muda a participação em:** Abdominal, Extensão lombar
- **Só separa o histórico em:** nenhum

**Orientação da pegada**

- **Opções:** Pronada · Semipronada · Neutra · Semissupinada · Supinada · Pegada que gira · Mista
- **Muda a participação em:** Remada, Rosca
- **Só separa o histórico em:** Barra fixa, Crucifixo, Crucifixo inverso, Desenvolvimento, Elevação frontal, Elevação lateral, Encolhimento, Escápulas, Face pull, Flexão de braços, Levantamento terra, Mergulho, Pullover, Punho e antebraço, Puxada, Remada alta, Supino, Tríceps

**Passada**

- **Opções:** Passada curta · Passada média · Passada longa
- **Muda a participação em:** Afundo, Agachamento búlgaro
- **Só separa o histórico em:** nenhum

**Pegador**

- **Opções:** Alça de nylon · Apoio almofadado · Argola · Barra longa angulada · Barra longa reta · Barra multipegadas · Barra neutra aberta · Barra reta · Barra V · Barra W · Braçadeira · Corda · Corda simples · Manopla giratória · Manopla individual · Par de manoplas · Pegador fixo da máquina · Tornozeleira · Triângulo
- **Muda a participação em:** Remada
- **Só separa o histórico em:** Abdominal, Abdução de quadril, Adução de quadril, Barra fixa, Cadeira extensora, Crucifixo, Crucifixo inverso, Desenvolvimento, Elevação frontal, Elevação lateral, Encolhimento, Escápulas, Face pull, Flexão de quadril, Flexora, Glúteo coice, Levantamento terra, Pullover, Punho e antebraço, Puxada, Remada alta, Rosca, Rotação de ombro, Supino, Tibial, Tríceps

**Pontas dos pés**

- **Opções:** Pontas para a frente · Pontas para dentro · Pontas para fora
- **Muda a participação em:** nenhum exercício
- **Só separa o histórico em:** Abdução de quadril, Agachamento, Cadeira extensora, Elevação pélvica, Flexora, Glúteo coice, Leg press, Levantamento terra, Panturrilha

**Posição da carga**

- **Opções:** Carga acima da cabeça · Carga à frente · Carga ao lado do corpo · Carga atrás do corpo · Barra alta nas costas · Barra baixa nas costas · Carga no lado oposto · Carga no lado que trabalha · Carga no quadril
- **Muda a participação em:** nenhum exercício
- **Só separa o histórico em:** Abdominal, Afundo, Agachamento, Agachamento búlgaro, Encolhimento, Extensão lombar, Levantamento terra, Panturrilha, Subida no banco

**Posição do braço**

- **Opções:** Braço aberto para o lado · Braço acima da cabeça · Braço à frente · Braço ao lado · Braço atrás
- **Muda a participação em:** Tríceps
- **Só separa o histórico em:** Elevação lateral, Pegada, Rosca, Rotação de ombro

**Posição do corpo**

- **Opções:** Ajoelhado · De bruços · Deitado · De lado · Em pé · Meio ajoelhado · Quatro apoios · Sentado · Suspenso
- **Muda a participação em:** nenhum exercício
- **Só separa o histórico em:** Abdominal, Crucifixo, Elevação frontal, Escápulas, Face pull, Flexão de quadril, Pullover, Punho e antebraço, Puxada, Remada, Remada alta, Rosca, Rotação de ombro, Supino, Tibial, Tríceps

**Posição dos pés**

- **Opções:** Pés altos · Pés centralizados · Pés baixos
- **Muda a participação em:** nenhum exercício
- **Só separa o histórico em:** Agachamento, Elevação pélvica, Leg press

**Profundidade**

- **Opções:** Até acima da paralela · Até a paralela · Até abaixo da paralela
- **Muda a participação em:** Agachamento, Leg press
- **Só separa o histórico em:** Afundo, Agachamento búlgaro

**Trajeto da máquina**

- **Opções:** Trajeto convergente · Trajeto divergente · Trajeto reto
- **Muda a participação em:** nenhum exercício
- **Só separa o histórico em:** Desenvolvimento, Remada, Supino

### 8.2 Equipamentos e carga

O equipamento define o que o número da carga representa no volume (carga × repetições).

| Equipamento | O que anotar | Volume |
| --- | --- | --- |
| Dois halteres, Duas polias, Máquina com lados independentes | A carga de um lado | Conta os dois |
| Barra, Barra W, Barra hexagonal, Barra multipegadas, Barra safety, Landmine, Smith | A carga total | Conta uma vez |
| Um halter, Kettlebell, Polia, Máquina, Elástico, Anilha ou peso extra, Caneleira | A carga usada | Conta uma vez |
| Peso corporal, Argolas ou fita de suspensão | Nada, ou o peso extra | Conta só o que for anotado |

- **Unilateral e alternada** contam os dois lados, sem acumular com a tabela acima. Com cargas diferentes em cada lado, o app soma as duas.
- **A máquina** pode ter o detalhe de placas ou anilhas, com ou sem lados independentes. Cada jeito é outra variação.
- **"O que você anota como carga"**, no exercício, troca essa regra: o total levantado, só um lado, a ajuda da máquina, ou placas e níveis sem quilos. Os dois últimos ficam fora do volume e dos recordes de carga.

### 8.3 Recordes e progresso

| Número | Regra |
| --- | --- |
| Carga | Maior que todas as anteriores do mesmo exercício e variação |
| Repetições | Em uma carga já usada, mais do que em qualquer treino anterior com ela ou com uma maior |
| Tempo | Maior duração |
| Primeiro treino | É a base de comparação, não recorde |
| Topo da meta | Fez todas as séries da meta e todas chegaram ao máximo de repetições. O app informa e não recomenda carga |

- Recordes só comparam cargas anotadas do mesmo jeito. Ajuda da máquina e placas sem quilos ficam fora.
- Treinos parciais não geram recorde.

## 9. Planos prontos

Público: iniciante a intermediário. Cada treino tem de 4 a 6 exercícios e de 12 a 20 séries, com os compostos primeiro. "Full Body 3x" vem marcado como o indicado para começar. São pontos de partida, e a pessoa edita tudo.

**Padrão de um exercício novo**, só quando a pessoa pede: 3 séries de 8 a 12, com 90 s de descanso. O descanso vai de 0 a 600 s.

O app não dá orientação de esforço, progressão, aquecimento nem de quantos dias treinar.

### Full Body 3x

3 treinos de corpo inteiro. Bom para começar.

| Treino | Exercício | Séries × repetições | Descanso | Conta 1 | Conta 0,5 |
| --- | --- | --- | --- | --- | --- |
| Full Body A | Agachamento livre | 3 × 6–10 | 180 s | **Vastos** · Glúteo máximo | Adutor magno |
| Full Body A | Supino reto com barra | 3 × 6–10 | 180 s | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial |
| Full Body A | Remada curvada com barra | 3 × 8–12 | 120 s | **Romboides** · Dorsais | Bíceps · Braquial · Braquiorradial · Lombar · Ombro posterior · Trapézio médio e inferior |
| Full Body A | Desenvolvimento com halteres | 3 × 8–12 | 120 s | **Ombro anterior** | Ombro lateral · Tríceps, lateral e medial |
| Full Body A | Abdominal crunch | 3 × 12–15 | 60 s | **Reto abdominal** | Oblíquos |
| Full Body B | Levantamento terra com barra | 3 × 5–8 | 180 s | **Glúteo máximo** · Lombar | Adutor magno · Posteriores biarticulares · Vastos |
| Full Body B | Supino inclinado com halteres | 3 × 8–12 | 120 s | **Peito superior** | Ombro anterior · Peito médio e inferior · Tríceps, lateral e medial |
| Full Body B | Puxada frontal | 3 × 8–12 | 120 s | **Dorsais** | Bíceps · Braquial · Braquiorradial · Romboides |
| Full Body B | Elevação lateral com halteres | 3 × 12–15 | 60 s | **Ombro lateral** | — |
| Full Body B | Panturrilha em pé na máquina | 3 × 10–15 | 60 s | **Gastrocnêmio** · Sóleo | — |
| Full Body C | Leg press 45° | 3 × 10–12 | 120 s | **Vastos** | Adutor magno · Glúteo máximo |
| Full Body C | Mergulho nas paralelas | 3 × 6–12 | 120 s | **Peito médio e inferior** · Tríceps, lateral e medial | Ombro anterior |
| Full Body C | Remada unilateral com halter | 3 × 8–12 | 90 s | **Dorsais** | Bíceps · Braquial · Braquiorradial · Ombro posterior · Romboides · Trapézio médio e inferior |
| Full Body C | Rosca direta com barra | 3 × 8–12 | 60 s | **Bíceps** · Braquial | Braquiorradial |
| Full Body C | Tríceps corda na polia | 3 × 10–15 | 60 s | **Tríceps, lateral e medial** · Tríceps, cabeça longa | — |

Séries equivalentes por volta do plano, que o app compara com a semana:

| Músculo | Diretas | Indiretas | Total | Treinos com série direta |
| --- | --- | --- | --- | --- |
| **Abdômen** | 3 | 0 | 3 | 1 |
| ↳ Oblíquos | 0 | 1,5 | 1,5 | 0 |
| ↳ Reto abdominal | 3 | 0 | 3 | 1 |
| **Adutores** | 0 | 4,5 | 4,5 | 0 |
| ↳ Adutor magno | 0 | 4,5 | 4,5 | 0 |
| **Antebraços** | 0 | 6 | 6 | 0 |
| ↳ Braquiorradial | 0 | 6 | 6 | 0 |
| **Bíceps** | 3 | 4,5 | 7,5 | 1 |
| **Braquial** | 3 | 4,5 | 7,5 | 1 |
| **Costas** | 12 | 0 | 12 | 3 |
| ↳ Dorsais | 9 | 0 | 9 | 3 |
| ↳ Lombar | 3 | 1,5 | 4,5 | 1 |
| ↳ Romboides | 3 | 3 | 6 | 1 |
| **Glúteos** | 6 | 1,5 | 7,5 | 2 |
| ↳ Glúteo máximo | 6 | 1,5 | 7,5 | 2 |
| **Ombros** | 6 | 7,5 | 13,5 | 2 |
| ↳ Ombro anterior | 3 | 4,5 | 7,5 | 1 |
| ↳ Ombro lateral | 3 | 1,5 | 4,5 | 1 |
| ↳ Ombro posterior | 0 | 3 | 3 | 0 |
| **Panturrilhas** | 3 | 0 | 3 | 1 |
| ↳ Gastrocnêmio | 3 | 0 | 3 | 1 |
| ↳ Sóleo | 3 | 0 | 3 | 1 |
| **Peito** | 9 | 0 | 9 | 3 |
| ↳ Peito médio e inferior | 6 | 1,5 | 7,5 | 2 |
| ↳ Peito superior | 3 | 1,5 | 4,5 | 1 |
| **Posteriores de coxa** | 0 | 1,5 | 1,5 | 0 |
| ↳ Posteriores biarticulares | 0 | 1,5 | 1,5 | 0 |
| **Quadríceps** | 6 | 1,5 | 7,5 | 2 |
| ↳ Vastos | 6 | 1,5 | 7,5 | 2 |
| **Trapézio** | 0 | 3 | 3 | 0 |
| ↳ Trapézio médio e inferior | 0 | 3 | 3 | 0 |
| **Tríceps** | 6 | 4,5 | 10,5 | 1 |
| ↳ Tríceps, cabeça longa | 3 | 0 | 3 | 1 |
| ↳ Tríceps, lateral e medial | 6 | 4,5 | 10,5 | 1 |

**Sem nenhuma série:** Core profundo, Outros adutores, Extensores do antebraço, Flexores do antebraço, Pronadores do antebraço, Supinador, Flexores do quadril, Glúteo médio e mínimo, Rotadores externos do ombro, Subescapular, Bíceps femoral, cabeça curta, Reto femoral, Serrátil anterior, Tibial anterior, Trapézio superior.

### Bro Split

5 treinos: um grupo muscular em cada.

| Treino | Exercício | Séries × repetições | Descanso | Conta 1 | Conta 0,5 |
| --- | --- | --- | --- | --- | --- |
| Peito | Supino reto com barra | 4 × 6–10 | 180 s | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial |
| Peito | Supino inclinado com halteres | 3 × 8–12 | 120 s | **Peito superior** | Ombro anterior · Peito médio e inferior · Tríceps, lateral e medial |
| Peito | Crucifixo na máquina | 3 × 10–15 | 90 s | **Peito médio e inferior** | Ombro anterior · Peito superior |
| Peito | Crossover na polia | 3 × 12–15 | 60 s | **Peito médio e inferior** | — |
| Costas | Barra fixa | 3 × 6–10 | 150 s | **Dorsais** | Bíceps · Braquial · Braquiorradial · Romboides |
| Costas | Remada curvada com barra | 3 × 6–10 | 150 s | **Romboides** · Dorsais | Bíceps · Braquial · Braquiorradial · Lombar · Ombro posterior · Trapézio médio e inferior |
| Costas | Puxada frontal | 3 × 10–12 | 90 s | **Dorsais** | Bíceps · Braquial · Braquiorradial · Romboides |
| Costas | Remada baixa na polia | 3 × 10–12 | 90 s | **Dorsais** | Bíceps · Braquial · Braquiorradial · Ombro posterior · Romboides · Trapézio médio e inferior |
| Ombros | Desenvolvimento com halteres | 4 × 8–12 | 120 s | **Ombro anterior** | Ombro lateral · Tríceps, lateral e medial |
| Ombros | Elevação lateral com halteres | 4 × 12–15 | 60 s | **Ombro lateral** | — |
| Ombros | Crucifixo inverso curvado com halteres | 3 × 12–15 | 60 s | **Ombro posterior** | Romboides · Trapézio médio e inferior |
| Ombros | Encolhimento com halteres | 3 × 10–12 | 90 s | **Trapézio superior** | — |
| Braços | Rosca direta com barra | 3 × 8–12 | 90 s | **Bíceps** · Braquial | Braquiorradial |
| Braços | Tríceps francês com halter | 3 × 8–12 | 90 s | **Tríceps, cabeça longa** · Tríceps, lateral e medial | — |
| Braços | Rosca martelo com halteres | 3 × 10–12 | 60 s | **Braquial** | Bíceps · Braquiorradial |
| Braços | Tríceps na polia | 3 × 10–15 | 60 s | **Tríceps, lateral e medial** · Tríceps, cabeça longa | — |
| Pernas | Agachamento livre | 4 × 6–10 | 180 s | **Vastos** · Glúteo máximo | Adutor magno |
| Pernas | Leg press 45° | 3 × 10–12 | 120 s | **Vastos** | Adutor magno · Glúteo máximo |
| Pernas | Cadeira extensora | 3 × 12–15 | 60 s | **Vastos** · Reto femoral | — |
| Pernas | Mesa flexora | 3 × 12–15 | 60 s | **Posteriores biarticulares** · Bíceps femoral, cabeça curta | — |
| Pernas | Elevação pélvica | 3 × 8–12 | 90 s | **Glúteo máximo** | — |
| Pernas | Panturrilha em pé na máquina | 4 × 10–15 | 60 s | **Gastrocnêmio** · Sóleo | — |

Séries equivalentes por volta do plano, que o app compara com a semana:

| Músculo | Diretas | Indiretas | Total | Treinos com série direta |
| --- | --- | --- | --- | --- |
| **Adutores** | 0 | 3,5 | 3,5 | 0 |
| ↳ Adutor magno | 0 | 3,5 | 3,5 | 0 |
| **Antebraços** | 0 | 9 | 9 | 0 |
| ↳ Braquiorradial | 0 | 9 | 9 | 0 |
| **Bíceps** | 3 | 7,5 | 10,5 | 1 |
| **Braquial** | 6 | 6 | 12 | 1 |
| **Costas** | 12 | 1,5 | 13,5 | 1 |
| ↳ Dorsais | 12 | 0 | 12 | 1 |
| ↳ Lombar | 0 | 1,5 | 1,5 | 0 |
| ↳ Romboides | 3 | 6 | 9 | 1 |
| **Glúteos** | 7 | 1,5 | 8,5 | 1 |
| ↳ Glúteo máximo | 7 | 1,5 | 8,5 | 1 |
| **Ombros** | 11 | 8 | 19 | 1 |
| ↳ Ombro anterior | 4 | 5 | 9 | 1 |
| ↳ Ombro lateral | 4 | 2 | 6 | 1 |
| ↳ Ombro posterior | 3 | 3 | 6 | 1 |
| **Panturrilhas** | 4 | 0 | 4 | 1 |
| ↳ Gastrocnêmio | 4 | 0 | 4 | 1 |
| ↳ Sóleo | 4 | 0 | 4 | 1 |
| **Peito** | 13 | 0 | 13 | 1 |
| ↳ Peito médio e inferior | 10 | 1,5 | 11,5 | 1 |
| ↳ Peito superior | 3 | 3,5 | 6,5 | 1 |
| **Posteriores de coxa** | 3 | 0 | 3 | 1 |
| ↳ Bíceps femoral, cabeça curta | 3 | 0 | 3 | 1 |
| ↳ Posteriores biarticulares | 3 | 0 | 3 | 1 |
| **Quadríceps** | 10 | 0 | 10 | 1 |
| ↳ Reto femoral | 3 | 0 | 3 | 1 |
| ↳ Vastos | 10 | 0 | 10 | 1 |
| **Trapézio** | 3 | 4,5 | 7,5 | 1 |
| ↳ Trapézio médio e inferior | 0 | 4,5 | 4,5 | 0 |
| ↳ Trapézio superior | 3 | 0 | 3 | 1 |
| **Tríceps** | 6 | 5,5 | 11,5 | 1 |
| ↳ Tríceps, cabeça longa | 6 | 0 | 6 | 1 |
| ↳ Tríceps, lateral e medial | 6 | 5,5 | 11,5 | 1 |

**Sem nenhuma série:** Abdômen, Core profundo, Oblíquos, Reto abdominal, Outros adutores, Extensores do antebraço, Flexores do antebraço, Pronadores do antebraço, Supinador, Flexores do quadril, Glúteo médio e mínimo, Rotadores externos do ombro, Subescapular, Serrátil anterior, Tibial anterior.

### Push / Pull / Legs

3 treinos: empurrar, puxar e pernas.

| Treino | Exercício | Séries × repetições | Descanso | Conta 1 | Conta 0,5 |
| --- | --- | --- | --- | --- | --- |
| Push | Supino reto com barra | 3 × 6–10 | 180 s | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial |
| Push | Supino inclinado com halteres | 3 × 8–12 | 120 s | **Peito superior** | Ombro anterior · Peito médio e inferior · Tríceps, lateral e medial |
| Push | Desenvolvimento com halteres | 3 × 8–12 | 120 s | **Ombro anterior** | Ombro lateral · Tríceps, lateral e medial |
| Push | Elevação lateral com halteres | 3 × 12–15 | 60 s | **Ombro lateral** | — |
| Push | Tríceps na polia | 3 × 10–15 | 60 s | **Tríceps, lateral e medial** · Tríceps, cabeça longa | — |
| Pull | Puxada frontal | 3 × 8–12 | 120 s | **Dorsais** | Bíceps · Braquial · Braquiorradial · Romboides |
| Pull | Remada curvada com barra | 3 × 6–10 | 150 s | **Romboides** · Dorsais | Bíceps · Braquial · Braquiorradial · Lombar · Ombro posterior · Trapézio médio e inferior |
| Pull | Remada baixa na polia | 3 × 10–12 | 90 s | **Dorsais** | Bíceps · Braquial · Braquiorradial · Ombro posterior · Romboides · Trapézio médio e inferior |
| Pull | Crucifixo inverso curvado com halteres | 3 × 12–15 | 60 s | **Ombro posterior** | Romboides · Trapézio médio e inferior |
| Pull | Rosca direta com barra | 3 × 8–12 | 60 s | **Bíceps** · Braquial | Braquiorradial |
| Legs | Agachamento livre | 3 × 6–10 | 180 s | **Vastos** · Glúteo máximo | Adutor magno |
| Legs | Leg press 45° | 3 × 10–12 | 120 s | **Vastos** | Adutor magno · Glúteo máximo |
| Legs | Stiff com barra | 3 × 8–12 | 120 s | **Posteriores biarticulares** · Glúteo máximo | Adutor magno · Lombar |
| Legs | Mesa flexora | 3 × 12–15 | 60 s | **Posteriores biarticulares** · Bíceps femoral, cabeça curta | — |
| Legs | Panturrilha em pé na máquina | 4 × 10–15 | 60 s | **Gastrocnêmio** · Sóleo | — |

Séries equivalentes por volta do plano, que o app compara com a semana:

| Músculo | Diretas | Indiretas | Total | Treinos com série direta |
| --- | --- | --- | --- | --- |
| **Adutores** | 0 | 4,5 | 4,5 | 0 |
| ↳ Adutor magno | 0 | 4,5 | 4,5 | 0 |
| **Antebraços** | 0 | 6 | 6 | 0 |
| ↳ Braquiorradial | 0 | 6 | 6 | 0 |
| **Bíceps** | 3 | 4,5 | 7,5 | 1 |
| **Braquial** | 3 | 4,5 | 7,5 | 1 |
| **Costas** | 9 | 3 | 12 | 1 |
| ↳ Dorsais | 9 | 0 | 9 | 1 |
| ↳ Lombar | 0 | 3 | 3 | 0 |
| ↳ Romboides | 3 | 4,5 | 7,5 | 1 |
| **Glúteos** | 6 | 1,5 | 7,5 | 1 |
| ↳ Glúteo máximo | 6 | 1,5 | 7,5 | 1 |
| **Ombros** | 9 | 6 | 15 | 2 |
| ↳ Ombro anterior | 3 | 3 | 6 | 1 |
| ↳ Ombro lateral | 3 | 1,5 | 4,5 | 1 |
| ↳ Ombro posterior | 3 | 3 | 6 | 1 |
| **Panturrilhas** | 4 | 0 | 4 | 1 |
| ↳ Gastrocnêmio | 4 | 0 | 4 | 1 |
| ↳ Sóleo | 4 | 0 | 4 | 1 |
| **Peito** | 6 | 0 | 6 | 1 |
| ↳ Peito médio e inferior | 3 | 1,5 | 4,5 | 1 |
| ↳ Peito superior | 3 | 1,5 | 4,5 | 1 |
| **Posteriores de coxa** | 6 | 0 | 6 | 1 |
| ↳ Bíceps femoral, cabeça curta | 3 | 0 | 3 | 1 |
| ↳ Posteriores biarticulares | 6 | 0 | 6 | 1 |
| **Quadríceps** | 6 | 0 | 6 | 1 |
| ↳ Vastos | 6 | 0 | 6 | 1 |
| **Trapézio** | 0 | 4,5 | 4,5 | 0 |
| ↳ Trapézio médio e inferior | 0 | 4,5 | 4,5 | 0 |
| **Tríceps** | 3 | 4,5 | 7,5 | 1 |
| ↳ Tríceps, cabeça longa | 3 | 0 | 3 | 1 |
| ↳ Tríceps, lateral e medial | 3 | 4,5 | 7,5 | 1 |

**Sem nenhuma série:** Abdômen, Core profundo, Oblíquos, Reto abdominal, Outros adutores, Extensores do antebraço, Flexores do antebraço, Pronadores do antebraço, Supinador, Flexores do quadril, Glúteo médio e mínimo, Rotadores externos do ombro, Subescapular, Reto femoral, Serrátil anterior, Tibial anterior, Trapézio superior.

### Upper / Lower

4 treinos: superiores e inferiores alternados.

| Treino | Exercício | Séries × repetições | Descanso | Conta 1 | Conta 0,5 |
| --- | --- | --- | --- | --- | --- |
| Upper A | Supino reto com barra | 3 × 6–10 | 180 s | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial |
| Upper A | Remada curvada com barra | 3 × 6–10 | 150 s | **Romboides** · Dorsais | Bíceps · Braquial · Braquiorradial · Lombar · Ombro posterior · Trapézio médio e inferior |
| Upper A | Desenvolvimento com halteres | 3 × 8–12 | 120 s | **Ombro anterior** | Ombro lateral · Tríceps, lateral e medial |
| Upper A | Rosca direta com barra | 2 × 10–12 | 60 s | **Bíceps** · Braquial | Braquiorradial |
| Upper A | Tríceps na polia | 2 × 10–12 | 60 s | **Tríceps, lateral e medial** · Tríceps, cabeça longa | — |
| Lower A | Agachamento livre | 3 × 6–10 | 180 s | **Vastos** · Glúteo máximo | Adutor magno |
| Lower A | Mesa flexora | 3 × 10–12 | 90 s | **Posteriores biarticulares** · Bíceps femoral, cabeça curta | — |
| Lower A | Cadeira extensora | 3 × 12–15 | 60 s | **Vastos** · Reto femoral | — |
| Lower A | Panturrilha em pé na máquina | 3 × 10–15 | 60 s | **Gastrocnêmio** · Sóleo | — |
| Upper B | Supino inclinado com halteres | 3 × 8–12 | 120 s | **Peito superior** | Ombro anterior · Peito médio e inferior · Tríceps, lateral e medial |
| Upper B | Puxada frontal | 3 × 8–12 | 120 s | **Dorsais** | Bíceps · Braquial · Braquiorradial · Romboides |
| Upper B | Elevação lateral com halteres | 3 × 12–15 | 60 s | **Ombro lateral** | — |
| Upper B | Rosca martelo com halteres | 2 × 10–12 | 60 s | **Braquial** | Bíceps · Braquiorradial |
| Upper B | Tríceps francês com halter | 2 × 10–12 | 60 s | **Tríceps, cabeça longa** · Tríceps, lateral e medial | — |
| Lower B | Levantamento terra com barra | 3 × 5–8 | 180 s | **Glúteo máximo** · Lombar | Adutor magno · Posteriores biarticulares · Vastos |
| Lower B | Leg press 45° | 3 × 10–12 | 120 s | **Vastos** | Adutor magno · Glúteo máximo |
| Lower B | Afundo com halteres | 3 × 10–12 | 90 s | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo |
| Lower B | Abdominal na polia | 3 × 12–15 | 60 s | **Reto abdominal** | Oblíquos |

Séries equivalentes por volta do plano, que o app compara com a semana:

| Músculo | Diretas | Indiretas | Total | Treinos com série direta |
| --- | --- | --- | --- | --- |
| **Abdômen** | 3 | 0 | 3 | 1 |
| ↳ Oblíquos | 0 | 1,5 | 1,5 | 0 |
| ↳ Reto abdominal | 3 | 0 | 3 | 1 |
| **Adutores** | 0 | 6 | 6 | 0 |
| ↳ Adutor magno | 0 | 6 | 6 | 0 |
| **Antebraços** | 0 | 5 | 5 | 0 |
| ↳ Braquiorradial | 0 | 5 | 5 | 0 |
| **Bíceps** | 2 | 4 | 6 | 1 |
| **Braquial** | 4 | 3 | 7 | 2 |
| **Costas** | 9 | 0 | 9 | 3 |
| ↳ Dorsais | 6 | 0 | 6 | 2 |
| ↳ Lombar | 3 | 1,5 | 4,5 | 1 |
| ↳ Romboides | 3 | 1,5 | 4,5 | 1 |
| **Glúteos** | 9 | 1,5 | 10,5 | 2 |
| ↳ Glúteo máximo | 9 | 1,5 | 10,5 | 2 |
| ↳ Glúteo médio e mínimo | 0 | 1,5 | 1,5 | 0 |
| **Ombros** | 6 | 4,5 | 10,5 | 2 |
| ↳ Ombro anterior | 3 | 3 | 6 | 1 |
| ↳ Ombro lateral | 3 | 1,5 | 4,5 | 1 |
| ↳ Ombro posterior | 0 | 1,5 | 1,5 | 0 |
| **Panturrilhas** | 3 | 0 | 3 | 1 |
| ↳ Gastrocnêmio | 3 | 0 | 3 | 1 |
| ↳ Sóleo | 3 | 0 | 3 | 1 |
| **Peito** | 6 | 0 | 6 | 2 |
| ↳ Peito médio e inferior | 3 | 1,5 | 4,5 | 1 |
| ↳ Peito superior | 3 | 1,5 | 4,5 | 1 |
| **Posteriores de coxa** | 3 | 1,5 | 4,5 | 1 |
| ↳ Bíceps femoral, cabeça curta | 3 | 0 | 3 | 1 |
| ↳ Posteriores biarticulares | 3 | 1,5 | 4,5 | 1 |
| **Quadríceps** | 12 | 1,5 | 13,5 | 2 |
| ↳ Reto femoral | 3 | 0 | 3 | 1 |
| ↳ Vastos | 12 | 1,5 | 13,5 | 2 |
| **Trapézio** | 0 | 1,5 | 1,5 | 0 |
| ↳ Trapézio médio e inferior | 0 | 1,5 | 1,5 | 0 |
| **Tríceps** | 4 | 4,5 | 8,5 | 2 |
| ↳ Tríceps, cabeça longa | 4 | 0 | 4 | 2 |
| ↳ Tríceps, lateral e medial | 4 | 4,5 | 8,5 | 2 |

**Sem nenhuma série:** Core profundo, Outros adutores, Extensores do antebraço, Flexores do antebraço, Pronadores do antebraço, Supinador, Flexores do quadril, Rotadores externos do ombro, Subescapular, Serrátil anterior, Tibial anterior, Trapézio superior.

## 10. Exercício por exercício

| Exercício | Grupo | Tipos | Variações prontas | Combinações possíveis | Participações diferentes |
| --- | --- | --- | --- | --- | --- |
| Abdominal | Abdômen | 21 | 29 | 92.465.280 | 11 |
| Abdução de quadril | Glúteos | 5 | 5 | 17.760 | 1 |
| Adução de quadril | Adutores | 3 | 3 | 4.200 | 1 |
| Afundo | Quadríceps | 6 | 13 | 6.589.440 | 8 |
| Agachamento | Quadríceps | 9 | 15 | 45.745.920 | 4 |
| Agachamento búlgaro | Quadríceps | 1 | 4 | 2.027.520 | 4 |
| Barra fixa | Costas | 1 | 6 | 1.290.240 | 1 |
| Cadeira extensora | Quadríceps | 1 | 3 | 13.728 | 1 |
| Crucifixo | Peito | 3 | 9 | 22.830.360 | 3 |
| Crucifixo inverso | Ombros | 4 | 5 | 1.682.856 | 2 |
| Desenvolvimento | Ombros | 4 | 12 | 122.921.280 | 4 |
| Elevação frontal | Ombros | 1 | 5 | 365.808.960 | 1 |
| Elevação lateral | Ombros | 3 | 7 | 117.455.184 | 1 |
| Elevação pélvica | Glúteos | 2 | 7 | 147.840 | 2 |
| Encolhimento | Trapézio | 1 | 5 | 2.389.200 | 2 |
| Escápulas | Trapézio | 5 | 6 | 45.904.320 | 5 |
| Extensão lombar | Costas | 2 | 3 | 2.160 | 3 |
| Face pull | Ombros | 1 | 1 | 5.045.040 | 4 |
| Flexão de braços | Peito | 5 | 7 | 51.072 | 12 |
| Flexão de quadril | Flexores do quadril | 2 | 3 | 7.920 | 1 |
| Flexora | Posteriores de coxa | 4 | 8 | 39.552 | 1 |
| Glúteo coice | Glúteos | 2 | 5 | 17.472 | 2 |
| Leg press | Quadríceps | 2 | 8 | 30.720 | 3 |
| Levantamento terra | Posteriores de coxa | 7 | 13 | 73.471.200 | 5 |
| Mergulho | Peito | 3 | 5 | 45.696 | 2 |
| Panturrilha | Panturrilhas | 6 | 15 | 397.200 | 3 |
| Pegada | Antebraços | 3 | 3 | 396 | 2 |
| Pullover | Peito | 2 | 4 | 26.853.120 | 3 |
| Punho e antebraço | Antebraços | 6 | 8 | 99.000 | 5 |
| Puxada | Costas | 2 | 9 | 1.170.892.800 | 2 |
| Remada | Costas | 10 | 23 | 33.156.739.200 | 12 |
| Remada alta | Ombros | 1 | 3 | 780.000 | 1 |
| Rosca | Bíceps | 9 | 27 | 10.633.675.140 | 3 |
| Rotação de ombro | Ombros | 3 | 5 | 570.276 | 2 |
| Subida no banco | Quadríceps | 1 | 2 | 21.120 | 2 |
| Supino | Peito | 5 | 18 | 139.069.440 | 11 |
| Tibial | Tibial anterior | 4 | 6 | 32.208 | 1 |
| Tríceps | Tríceps | 6 | 18 | 14.004.421.344 | 3 |
| **Total: 38** |  |  | **328** | **60.039.556.164** |  |

As combinações são tantas porque cada característica pode ficar em branco ou receber qualquer opção. Muitas não fazem sentido na prática, e o app não impede.

**Como ler cada ficha**

- **Conta 1** traz o principal em negrito e, depois dele, os outros músculos com 1.
- **Várias linhas na mesma célula** são caminhos diferentes para o mesmo resultado. O sinal **+** quer dizer "junto com".
- **"Em qualquer linha acima"** soma o efeito ao resultado que a pessoa já tem.
- **O que não aparece na tabela** não muda a participação.
- **Ordem:** as regras são aplicadas da menor para a maior, e a maior vence. "Perfil" é o ponto de partida; entre dois perfis, vale o de número maior.
- **"Não muda"** é uma regra que só explica por que a característica não altera a conta.

### Abdominal

**Grupo:** Abdômen · **Isolado** · **Também encontrado como:** Abdômen, Core, Abs

**O que dá para escolher**

| Tipo | Equipamentos comuns | Execução |
| --- | --- | --- |
| Supra (crunch) | Anilha ou peso extra · Máquina · Peso corporal · Polia | Bilateral |
| Completo | Peso corporal | Bilateral |
| Remador | Peso corporal | Bilateral |
| Banco declinado | Anilha ou peso extra · Peso corporal | Bilateral |
| Infra (reverso) | Peso corporal | Bilateral |
| Elevação de pernas, solo | Peso corporal | Bilateral |
| Elevação de pernas, barra fixa | Peso corporal | Bilateral |
| Elevação de joelhos, barra fixa | Peso corporal | Bilateral |
| Elevação de pernas, cadeira romana | Peso corporal | Bilateral |
| Elevação de joelhos, cadeira romana | Peso corporal | Bilateral |
| Oblíquo | Peso corporal | Unilateral |
| Bicicleta | Peso corporal | Alternada |
| Russian twist | Anilha ou peso extra · Peso corporal | Alternada |
| Rotação de tronco | Máquina · Polia | Unilateral |
| Rotação diagonal | Polia | Unilateral |
| Flexão lateral | Polia · Um halter | Unilateral |
| Prancha | Anilha ou peso extra · Peso corporal | Bilateral |
| Prancha lateral | Peso corporal | Unilateral |
| Com roda | Peso corporal | Bilateral |
| Pallof press | Polia | Unilateral |
| Dead bug | Peso corporal | Alternada |

| Característica | Onde aparece | Opções (em negrito, as que mudam a participação) |
| --- | --- | --- |
| O que se move | À vista | **A coluna dobra** · **Só o quadril** |
| Pegador | Mais características | Alça de nylon · Apoio almofadado · Argola · Barra longa angulada · Barra longa reta · Barra multipegadas · Barra neutra aberta · Barra reta · Barra V · Barra W · Braçadeira · Corda · Corda simples · Manopla giratória · Manopla individual · Par de manoplas · Pegador fixo da máquina · Triângulo |
| Posição do corpo | Mais características | Ajoelhado · De bruços · Deitado · De lado · Em pé · Meio ajoelhado · Quatro apoios · Sentado · Suspenso |
| Ângulo do banco | Mais características | Declinado · 0° · 15° · 30° · 45° · 60° · 75° · 90° |
| Apoio do corpo | Mais características | Antebraço apoiado · Banco Scott · Braço apoiado · Costas apoiadas · Joelho apoiado · Mão apoiada · Mão e joelho apoiados · Peito apoiado · Quadril apoiado · Sem apoio |
| Joelhos | Mais características | Quase estendidos · Pouco dobrados · Dobrados, perto de 90° |
| Posição da carga | Mais características | Acima da cabeça · À frente · Ao lado do corpo · Atrás do corpo · Nas costas, barra alta · Nas costas, barra baixa · No lado oposto · No lado que trabalha · No quadril |
| Altura da polia | Mais características | Baixa · Na altura da mão · Média · Na altura do peito · Na altura do rosto · Alta |
| Amplitude | Mais características | Completa · Parado (isometria) · Parcial, músculo alongado · Parcial, músculo encurtado · Parcial, no meio |

**O app pergunta, se não estiver informado:** o que se move.

**Como a participação fica**

*Supra (crunch)*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Reto abdominal** | Oblíquos |

*Completo · Remador · Banco declinado*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Reto abdominal** | Flexores do quadril · Oblíquos |

*Infra (reverso)*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Reto abdominal** | Flexores do quadril · Oblíquos |
| O que se move: só o quadril | **Flexores do quadril** | Reto abdominal |

*Elevação de pernas, solo · Elevação de pernas, barra fixa · Elevação de joelhos, barra fixa · Elevação de pernas, cadeira romana · Elevação de joelhos, cadeira romana*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Reto abdominal** · Flexores do quadril | Oblíquos |
| O que se move: a coluna dobra | **Reto abdominal** | Flexores do quadril · Oblíquos |
| O que se move: só o quadril | **Flexores do quadril** | Reto abdominal |

*Oblíquo · Russian twist · Rotação de tronco · Rotação diagonal*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Oblíquos** | Reto abdominal |

*Bicicleta*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Oblíquos** · Reto abdominal | Flexores do quadril |

*Flexão lateral*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Oblíquos** | Lombar |

*Prancha*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Reto abdominal** · Core profundo | Oblíquos |

*Prancha lateral · Pallof press*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Oblíquos** | Core profundo |

*Com roda*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Reto abdominal** | Core profundo · Oblíquos |

*Dead bug*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Core profundo** | Reto abdominal |

**Por quê**

| Regra | Quando | Efeito | Motivo mostrado no app | Ordem | Confiança | Evidência |
| --- | --- | --- | --- | --- | --- | --- |
| `CRUNCH` | Supra (crunch) | **Reto abdominal 1**, principal; Oblíquos 0,5 | Aproximar as costelas da pelve é ação do reto abdominal, com ajuda dos oblíquos. | perfil 0 | Alta | ANATOMY |
| `SIT_UP` | Banco declinado · Completo · Remador | **Reto abdominal 1**, principal; Flexores do quadril 0,5; Oblíquos 0,5 | A coluna dobra e o quadril termina a subida, com ajuda dos flexores do quadril. | perfil 0 | Média | ANATOMY |
| `ELEVACAO_PERNAS` | Elevação de joelhos, barra fixa · Elevação de joelhos, cadeira romana · Elevação de pernas, barra fixa · Elevação de pernas, cadeira romana · Elevação de pernas, solo | **Reto abdominal 1**, principal; Flexores do quadril 1; Oblíquos 0,5 | Subir as pernas usa os flexores do quadril. O abdômen só trabalha direto se a pelve também subir. | perfil 0 | Baixa | ANATOMY |
| `ABDOMINAL_REVERSO` | Infra (reverso) | **Reto abdominal 1**, principal; Flexores do quadril 0,5; Oblíquos 0,5 | A pelve sobe em direção às costelas: o reto abdominal trabalha direto. | perfil 0 | Média | ANATOMY |
| `OBLIQUO` | Oblíquo · Rotação de tronco · Rotação diagonal · Russian twist | **Oblíquos 1**, principal; Reto abdominal 0,5 | Girar ou inclinar o tronco é ação dos oblíquos. | perfil 0 | Média | ANATOMY |
| `BICICLETA` | Bicicleta | **Oblíquos 1**, principal; Reto abdominal 1; Flexores do quadril 0,5 | O tronco dobra e gira ao mesmo tempo: oblíquos e reto abdominal trabalham direto. | perfil 0 | Média | ANATOMY |
| `FLEXAO_LATERAL` | Flexão lateral | **Oblíquos 1**, principal; Lombar 0,5 | Inclinar o tronco de lado é ação dos oblíquos, com ajuda dos músculos ao lado da lombar. | perfil 0 | Média | ANATOMY |
| `PRANCHA` | Prancha | **Reto abdominal 1**, principal; Core profundo 1; Oblíquos 0,5 | O abdômen inteiro impede a coluna de ceder. | perfil 0 | Média | ANATOMY |
| `PRANCHA_LATERAL` | Prancha lateral | **Oblíquos 1**, principal; Core profundo 0,5 | De lado, os oblíquos impedem o quadril de cair. | perfil 0 | Média | ANATOMY |
| `RODA` | Com roda | **Reto abdominal 1**, principal; Core profundo 0,5; Oblíquos 0,5 | O abdômen impede a coluna de ceder enquanto os braços se afastam. | perfil 0 | Média | ANATOMY |
| `PALLOF` | Pallof press | **Oblíquos 1**, principal; Core profundo 0,5 | O tronco resiste ao giro do cabo: é trabalho dos oblíquos. | perfil 0 | Média | ANATOMY |
| `DEAD_BUG` | Dead bug | **Core profundo 1**, principal; Reto abdominal 0,5 | O tronco fica parado enquanto braços e pernas se movem. | perfil 0 | Média | ANATOMY |
| `PERNAS_COLUNA` | Elevação de joelhos, barra fixa · Elevação de joelhos, cadeira romana · Elevação de pernas, barra fixa · Elevação de pernas, cadeira romana · Elevação de pernas, solo · Infra (reverso) — O que se move: a coluna dobra | **Reto abdominal 1**, principal; Flexores do quadril 0,5 | A pelve sobe e a coluna dobra: o reto abdominal trabalha direto. | 20 | Média | ANATOMY |
| `PERNAS_QUADRIL` | Elevação de joelhos, barra fixa · Elevação de joelhos, cadeira romana · Elevação de pernas, barra fixa · Elevação de pernas, cadeira romana · Elevação de pernas, solo · Infra (reverso) — O que se move: só o quadril | **Flexores do quadril 1**, principal; Reto abdominal 0,5; Oblíquos sai | Só a coxa sobe: os flexores do quadril trabalham direto e o abdômen só segura a pelve. | 20 | Média | ANATOMY |

**As 29 variações prontas do catálogo**

| Nome | Variação | Conta 1 (principal em negrito) | Conta 0,5 | Como o app descreve |
| --- | --- | --- | --- | --- |
| Abdominal na polia | Supra (crunch) · Polia | **Reto abdominal** | Oblíquos | Ajoelhado na polia alta, flexione o tronco levando os cotovelos em direção aos joelhos. |
| Abdominal crunch | Supra (crunch) · Peso corporal | **Reto abdominal** | Oblíquos | Deitado com os joelhos flexionados, eleve os ombros do chão contraindo o abdômen. |
| Elevação de pernas | Elevação de pernas, solo · Peso corporal | **Reto abdominal** · Flexores do quadril | Oblíquos | Deitado ou pendurado, eleve as pernas estendidas até formar um ângulo de 90° com o tronco. |
| Prancha | Prancha · Peso corporal | **Reto abdominal** · Core profundo | Oblíquos | Apoiado nos antebraços e na ponta dos pés, mantenha o corpo alinhado da cabeça aos calcanhares. |
| Prancha lateral | Prancha lateral · Peso corporal · Unilateral | **Oblíquos** | Core profundo | De lado, apoiado em um antebraço e na lateral do pé, mantenha o quadril elevado e o corpo alinhado. |
| Abdominal completo no solo | Completo · Peso corporal | **Reto abdominal** | Flexores do quadril · Oblíquos | Flexione o tronco aproximando as costelas da pelve e retorne com controle. |
| Abdominal crunch com anilha | Supra (crunch) · Anilha ou peso extra | **Reto abdominal** | Oblíquos | Flexione o tronco aproximando as costelas da pelve e retorne com controle. |
| Abdominal na máquina | Supra (crunch) · Máquina | **Reto abdominal** | Oblíquos | Flexione o tronco aproximando as costelas da pelve e retorne com controle. |
| Abdominal no banco declinado | Banco declinado · Peso corporal | **Reto abdominal** | Flexores do quadril · Oblíquos | Flexione o tronco aproximando as costelas da pelve e retorne com controle. |
| Abdominal declinado com anilha | Banco declinado · Anilha ou peso extra | **Reto abdominal** | Flexores do quadril · Oblíquos | Flexione o tronco aproximando as costelas da pelve e retorne com controle. |
| Elevação de pernas estendidas na barra fixa | Elevação de pernas, barra fixa · Peso corporal | **Reto abdominal** · Flexores do quadril | Oblíquos | Eleve as pernas ou os joelhos em direção ao tronco controlando a pelve. |
| Elevação de joelhos na barra fixa | Elevação de joelhos, barra fixa · Peso corporal | **Reto abdominal** · Flexores do quadril | Oblíquos | Eleve as pernas ou os joelhos em direção ao tronco controlando a pelve. |
| Elevação de joelhos na cadeira romana | Elevação de joelhos, cadeira romana · Peso corporal | **Reto abdominal** · Flexores do quadril | Oblíquos | Eleve as pernas ou os joelhos em direção ao tronco controlando a pelve. |
| Elevação de pernas na cadeira romana | Elevação de pernas, cadeira romana · Peso corporal | **Reto abdominal** · Flexores do quadril | Oblíquos | Eleve as pernas ou os joelhos em direção ao tronco controlando a pelve. |
| Abdominal reverso | Infra (reverso) · Peso corporal | **Reto abdominal** | Flexores do quadril · Oblíquos | Flexione a pelve levando os joelhos ao tronco. |
| Prancha com anilha | Prancha · Anilha ou peso extra | **Reto abdominal** · Core profundo | Oblíquos | Mantenha o corpo alinhado sustentando a posição de apoio indicada. |
| Dead bug | Dead bug · Peso corporal · Alternada | **Core profundo** | Reto abdominal | Deitado de costas, estenda braço e perna opostos mantendo a pelve estável e a lombar controlada. |
| Pallof press na polia | Pallof press · Polia · Unilateral | **Oblíquos** | Core profundo | De lado para a resistência, estenda os braços à frente do peito resistindo ao giro do tronco. |
| Russian twist | Russian twist · Peso corporal · Alternada | **Oblíquos** | Reto abdominal | Gire o tronco contra a resistência na direção indicada. |
| Russian twist com anilha | Russian twist · Anilha ou peso extra · Alternada | **Oblíquos** | Reto abdominal | Gire o tronco contra a resistência na direção indicada. |
| Rotação diagonal na polia alta | Rotação diagonal · Polia alta · Polia · Unilateral | **Oblíquos** | Reto abdominal | Gire o tronco contra a resistência na direção indicada. |
| Rotação de tronco na máquina | Rotação de tronco · Máquina · Unilateral | **Oblíquos** | Reto abdominal | Gire o tronco contra a resistência na direção indicada. |
| Rotação horizontal de tronco na polia | Rotação de tronco · Polia · Unilateral | **Oblíquos** | Reto abdominal | Gire o tronco contra a resistência na direção indicada. |
| Abdominal oblíquo no solo | Oblíquo · Peso corporal · Unilateral | **Oblíquos** | Reto abdominal | Aproxime as costelas lateralmente da pelve e retorne. |
| Abdominal bicicleta | Bicicleta · Peso corporal · Alternada | **Oblíquos** · Reto abdominal | Flexores do quadril | Alterne a aproximação do cotovelo ao joelho oposto enquanto estende a outra perna. |
| Flexão lateral de tronco com halter | Flexão lateral · Um halter · Unilateral | **Oblíquos** | Lombar | Aproxime as costelas lateralmente da pelve e retorne. |
| Flexão lateral de tronco na polia | Flexão lateral · Polia · Unilateral | **Oblíquos** | Lombar | Aproxime as costelas lateralmente da pelve e retorne. |
| Abdominal com roda | Com roda · Peso corporal | **Reto abdominal** | Core profundo · Oblíquos | Deslize a roda à frente com o tronco firme e retorne. |
| Abdominal remador | Remador · Peso corporal | **Reto abdominal** | Flexores do quadril · Oblíquos | Deitado com braços e pernas estendidos, suba o tronco e traga os joelhos ao peito ao mesmo tempo; volte a estender sem relaxar o abdômen. |

### Abdução de quadril

**Grupo:** Glúteos · **Isolado** · **Também encontrado como:** Abdutora, Hip abduction

**O que dá para escolher**

| Tipo | Equipamentos comuns | Execução |
| --- | --- | --- |
| Cadeira abdutora | Máquina | Bilateral |
| Cadeira, tronco inclinado | Máquina | Bilateral |
| Em pé | Polia | Unilateral |
| Deitada | Caneleira | Unilateral |
| Sentada | Elástico | Bilateral |

| Característica | Onde aparece | Opções (em negrito, as que mudam a participação) |
| --- | --- | --- |
| Pegador | Mais características | Alça de nylon · Apoio almofadado · Manopla individual · Pegador fixo da máquina · Tornozeleira |
| Pontas dos pés | Mais características | Para a frente · Para dentro · Para fora |
| Joelhos | Mais características | Quase estendidos · Pouco dobrados · Dobrados, perto de 90° |
| Altura da polia | Mais características | Baixa · Na altura da mão · Média · Na altura do peito · Na altura do rosto · Alta |
| Caminho do cabo | Mais características | À frente do corpo · Atrás do corpo · Cruzando o corpo · Do mesmo lado · Entre as pernas |
| Amplitude | Mais características | Completa · Parado (isometria) · Parcial, músculo alongado · Parcial, músculo encurtado · Parcial, no meio |

**Como a participação fica**

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Glúteo médio e mínimo** | — |

**Por quê**

| Regra | Quando | Efeito | Motivo mostrado no app | Ordem | Confiança | Evidência |
| --- | --- | --- | --- | --- | --- | --- |
| `ABDUCAO` | Todos os tipos | **Glúteo médio e mínimo 1**, principal | Abrir a coxa para o lado é ação do glúteo médio e mínimo. | perfil 0 | Alta | ANATOMY |
| `ABDUCAO_TRONCO` | Cadeira, tronco inclinado | **Glúteo médio e mínimo 1**, principal | Inclinar o tronco muda o ângulo do quadril, mas nenhum estudo mostra que isole uma parte do glúteo. | perfil 1 | Média | ANATOMY |

**As 5 variações prontas do catálogo**

| Nome | Variação | Conta 1 (principal em negrito) | Conta 0,5 | Como o app descreve |
| --- | --- | --- | --- | --- |
| Cadeira abdutora | Cadeira abdutora · Máquina | **Glúteo médio e mínimo** | — | Sentado na máquina, afaste as pernas contra a resistência. |
| Cadeira abdutora com tronco inclinado | Cadeira, tronco inclinado · Máquina | **Glúteo médio e mínimo** | — | Afaste a perna lateralmente do eixo do corpo contra a resistência e retorne. |
| Abdução unilateral de quadril na polia | Em pé · Polia · Unilateral | **Glúteo médio e mínimo** | — | Afaste a perna lateralmente do eixo do corpo contra a resistência e retorne. |
| Abdução de quadril deitada com caneleira | Deitada · Caneleira · Unilateral | **Glúteo médio e mínimo** | — | Afaste a perna lateralmente do eixo do corpo contra a resistência e retorne. |
| Abdução de quadril sentada com miniband | Sentada · Elástico | **Glúteo médio e mínimo** | — | Afaste a perna lateralmente do eixo do corpo contra a resistência e retorne. |

### Adução de quadril

**Grupo:** Adutores · **Isolado** · **Também encontrado como:** Adutora, Hip adduction

**O que dá para escolher**

| Tipo | Equipamentos comuns | Execução |
| --- | --- | --- |
| Cadeira adutora | Máquina | Bilateral |
| Em pé | Polia | Unilateral |
| Deitada | Caneleira | Unilateral |

| Característica | Onde aparece | Opções (em negrito, as que mudam a participação) |
| --- | --- | --- |
| Pegador | Mais características | Alça de nylon · Apoio almofadado · Manopla individual · Pegador fixo da máquina · Tornozeleira |
| Joelhos | Mais características | Quase estendidos · Pouco dobrados · Dobrados, perto de 90° |
| Altura da polia | Mais características | Baixa · Na altura da mão · Média · Na altura do peito · Na altura do rosto · Alta |
| Caminho do cabo | Mais características | À frente do corpo · Atrás do corpo · Cruzando o corpo · Do mesmo lado · Entre as pernas |
| Amplitude | Mais características | Completa · Parado (isometria) · Parcial, músculo alongado · Parcial, músculo encurtado · Parcial, no meio |

**Como a participação fica**

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Adutores** | — |

**Por quê**

| Regra | Quando | Efeito | Motivo mostrado no app | Ordem | Confiança | Evidência |
| --- | --- | --- | --- | --- | --- | --- |
| `ADUCAO` | Todos os tipos | **Adutores 1**, principal | Fechar a coxa trabalha todos os adutores. | perfil 0 | Alta | ANATOMY |

**As 3 variações prontas do catálogo**

| Nome | Variação | Conta 1 (principal em negrito) | Conta 0,5 | Como o app descreve |
| --- | --- | --- | --- | --- |
| Cadeira adutora | Cadeira adutora · Máquina | **Adutores** | — | Sentado na máquina, aproxime as pernas contra a resistência. |
| Adução unilateral de quadril na polia | Em pé · Polia · Unilateral | **Adutores** | — | Aproxime a perna da linha média do corpo contra a resistência e retorne. |
| Adução de quadril deitada com caneleira | Deitada · Caneleira · Unilateral | **Adutores** | — | Aproxime a perna da linha média do corpo contra a resistência e retorne. |

### Afundo

**Grupo:** Quadríceps · **Composto** · **Também encontrado como:** Avanço, Lunge

**O que dá para escolher**

| Tipo | Equipamentos comuns | Execução |
| --- | --- | --- |
| Tradicional | Dois halteres | Bilateral |
| Estático | Barra · Dois halteres · Peso corporal · Smith | Unilateral |
| Frontal | Dois halteres | Alternada |
| Reverso | Dois halteres · Smith | Unilateral · Alternada |
| Passada | Barra · Dois halteres · Peso corporal | Alternada |
| Lateral | Peso corporal · Um halter | Unilateral · Alternada |

| Característica | Onde aparece | Opções (em negrito, as que mudam a participação) |
| --- | --- | --- |
| Inclinação do tronco | À vista | **Ereto** · **Inclinado** · **Horizontal** |
| Passada | À vista | **Curta** · Média · **Longa** |
| Apoio do corpo | Mais características | Antebraço apoiado · Banco Scott · Braço apoiado · Costas apoiadas · Joelho apoiado · Mão apoiada · Mão e joelho apoiados · Peito apoiado · Quadril apoiado · Sem apoio |
| Calcanhares | Mais características | Elevados · No chão |
| Posição da carga | Mais características | Acima da cabeça · À frente · Ao lado do corpo · Atrás do corpo · Nas costas, barra alta · Nas costas, barra baixa · No lado oposto · No lado que trabalha · No quadril |
| Profundidade | Mais características | Acima da paralela · Até a paralela · Abaixo da paralela |
| Amplitude | Mais características | Completa · Parado (isometria) · Parcial, músculo alongado · Parcial, músculo encurtado · Parcial, no meio |
| Ajuda | Mais características | Da máquina · De outra pessoa · Do elástico |

**O app pergunta, se não estiver informado:** inclinação do tronco, passada.

**Como a participação fica**

*Tradicional · Estático · Frontal · Reverso · Passada*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo |
| Inclinação do tronco: inclinado ou horizontal<br>Passada: longa | **Glúteo máximo** · Vastos | Adutor magno · Glúteo médio e mínimo |
| Inclinação do tronco: ereto + Passada: curta | **Vastos** | Adutor magno · Glúteo máximo · Glúteo médio e mínimo |
| Inclinação do tronco: inclinado ou horizontal + Passada: longa | **Glúteo máximo** | Adutor magno · Glúteo médio e mínimo · Vastos |

*Lateral*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Vastos** · Glúteo máximo | Adutores · Glúteo médio e mínimo |
| Inclinação do tronco: inclinado ou horizontal<br>Passada: longa | **Glúteo máximo** · Vastos | Adutores · Glúteo médio e mínimo |
| Inclinação do tronco: ereto + Passada: curta | **Vastos** | Adutores · Glúteo máximo · Glúteo médio e mínimo |
| Inclinação do tronco: inclinado ou horizontal + Passada: longa | **Glúteo máximo** | Adutores · Glúteo médio e mínimo · Vastos |

**Por quê**

| Regra | Quando | Efeito | Motivo mostrado no app | Ordem | Confiança | Evidência |
| --- | --- | --- | --- | --- | --- | --- |
| `AFUNDO` | Todos os tipos | **Vastos 1**, principal; Glúteo máximo 1; Adutor magno 0,5; Glúteo médio e mínimo 0,5 | Vastos e glúteo trabalham direto; o glúteo médio segura o quadril em cada passo. | perfil 0 | Média | BSS_01, ANATOMY |
| `AFUNDO_LATERAL` | Lateral | **Vastos 1**, principal; Glúteo máximo 1; Adutores 0,5; Glúteo médio e mínimo 0,5 | O passo para o lado alonga todos os adutores da outra perna. | perfil 1 | Média | ANATOMY |
| `AFUNDO_INCLINADO` | Inclinação do tronco: inclinado ou horizontal | **Glúteo máximo 1**, principal | Com o tronco inclinado à frente, o quadril trabalha mais: o glúteo é o principal e os vastos continuam diretos. | 20 | Média | BSS_01 |
| `AFUNDO_LONGO` | Passada: longa | **Glúteo máximo 1**, principal | Com a passada longa, o joelho avança menos e o quadril trabalha mais: o glúteo é o principal. | 20 | Média | ANATOMY |
| `AFUNDO_GLUTEO` | Passada: longa + Inclinação do tronco: inclinado ou horizontal | **Glúteo máximo 1**, principal; Vastos 0,5 | Passada longa e tronco inclinado juntos fazem do glúteo o alvo; os vastos passam a ajudar. | 30 | Baixa | BSS_01, ANATOMY |
| `AFUNDO_CURTO` | Passada: curta + Inclinação do tronco: ereto | **Vastos 1**, principal; Glúteo máximo 0,5 | Passada curta com o tronco reto leva o joelho à frente: os vastos são o alvo e o glúteo ajuda. | 30 | Baixa | ANATOMY |

**As 13 variações prontas do catálogo**

| Nome | Variação | Conta 1 (principal em negrito) | Conta 0,5 | Como o app descreve |
| --- | --- | --- | --- | --- |
| Afundo com halteres | Tradicional · Dois halteres | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo | Dê um passo à frente e desça até o joelho de trás quase tocar o chão. |
| Afundo estático com peso corporal | Estático · Peso corporal · Unilateral | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo | Flexione quadris e joelhos em base afastada e empurre o chão para retornar. |
| Afundo estático com halteres | Estático · Dois halteres · Unilateral | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo | Flexione quadris e joelhos em base afastada e empurre o chão para retornar. |
| Afundo estático com barra | Estático · Barra · Unilateral | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo | Flexione quadris e joelhos em base afastada e empurre o chão para retornar. |
| Afundo estático no Smith | Estático · Smith · Unilateral | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo | Flexione quadris e joelhos em base afastada e empurre o chão para retornar. |
| Afundo frontal alternado com halteres | Frontal · Dois halteres · Alternada | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo | Flexione quadris e joelhos em base afastada e empurre o chão para retornar. |
| Afundo reverso alternado com halteres | Reverso · Dois halteres · Alternada | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo | Flexione quadris e joelhos em base afastada e empurre o chão para retornar. |
| Afundo reverso no Smith | Reverso · Smith · Unilateral | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo | Flexione quadris e joelhos em base afastada e empurre o chão para retornar. |
| Passada caminhando | Passada · Peso corporal · Alternada | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo | Flexione quadris e joelhos em base afastada e empurre o chão para retornar. |
| Passada caminhando com halteres | Passada · Dois halteres · Alternada | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo | Flexione quadris e joelhos em base afastada e empurre o chão para retornar. |
| Passada caminhando com barra | Passada · Barra · Alternada | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo | Flexione quadris e joelhos em base afastada e empurre o chão para retornar. |
| Afundo lateral | Lateral · Peso corporal · Alternada | **Vastos** · Glúteo máximo | Adutores · Glúteo médio e mínimo | Flexione quadris e joelhos em base afastada e empurre o chão para retornar. |
| Afundo lateral com halter | Lateral · Um halter · Unilateral | **Vastos** · Glúteo máximo | Adutores · Glúteo médio e mínimo | Flexione quadris e joelhos em base afastada e empurre o chão para retornar. |

### Agachamento

**Grupo:** Quadríceps · **Composto** · **Também encontrado como:** Squat

**O que dá para escolher**

| Tipo | Equipamentos comuns | Execução |
| --- | --- | --- |
| Livre | Barra · Barra safety · Dois halteres · Peso corporal · Smith | Bilateral |
| Frontal | Barra | Bilateral |
| Hack | Máquina | Bilateral |
| Sumô | Barra · Um halter | Bilateral |
| Goblet | Kettlebell · Um halter | Bilateral |
| Belt squat | Máquina | Bilateral |
| Pêndulo | Máquina | Bilateral |
| V-squat | Máquina | Bilateral |
| Sissy | Máquina | Bilateral |

| Característica | Onde aparece | Opções (em negrito, as que mudam a participação) |
| --- | --- | --- |
| Posição dos pés | À vista | Altos · Centralizados · Baixos |
| Abertura dos pés | À vista | Próximos · Largura do quadril · Largura dos ombros · Afastados |
| Profundidade | À vista | **Acima da paralela** · Até a paralela · **Abaixo da paralela** |
| Inclinação do tronco | Mais características | Ereto · Inclinado · Horizontal |
| Apoio do corpo | Mais características | Antebraço apoiado · Banco Scott · Braço apoiado · Costas apoiadas · Joelho apoiado · Mão apoiada · Mão e joelho apoiados · Peito apoiado · Quadril apoiado · Sem apoio |
| Pontas dos pés | Mais características | Para a frente · Para dentro · Para fora |
| Calcanhares | Mais características | Elevados · No chão |
| Posição da carga | Mais características | Acima da cabeça · À frente · Ao lado do corpo · Atrás do corpo · Nas costas, barra alta · Nas costas, barra baixa · No lado oposto · No lado que trabalha · No quadril |
| Amplitude | Mais características | Completa · Parado (isometria) · Parcial, músculo alongado · Parcial, músculo encurtado · Parcial, no meio |
| Ajuda | Mais características | Da máquina · De outra pessoa · Do elástico |

**O app pergunta, se não estiver informado:** profundidade.

**Como a participação fica**

*Livre · Frontal · Sumô · Goblet · Belt squat*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Vastos** · Glúteo máximo | Adutor magno |
| *Em qualquer linha acima:* Profundidade: acima da paralela | — | + Glúteo máximo |
| *Em qualquer linha acima:* Profundidade: abaixo da paralela | + Adutor magno | — |

*Hack · Pêndulo · V-squat*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Vastos** | Adutor magno · Glúteo máximo |
| *Em qualquer linha acima:* Profundidade: abaixo da paralela | + Adutor magno · + Glúteo máximo | — |

*Sissy*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Vastos** · Reto femoral | — |

**Por quê**

| Regra | Quando | Efeito | Motivo mostrado no app | Ordem | Confiança | Evidência |
| --- | --- | --- | --- | --- | --- | --- |
| `AGACHAMENTO` | Todos os tipos | **Vastos 1**, principal; Glúteo máximo 1; Adutor magno 0,5 | Quadril e joelho estendem juntos: vastos e glúteo trabalham direto e o adutor magno ajuda. O reto femoral quase não cresce assim. | perfil 0 | Alta | SQUAT_01, GLUTE_01 |
| `AGACHAMENTO_MAQUINA` | Hack · Pêndulo · V-squat | **Vastos 1**, principal; Adutor magno 0,5; Glúteo máximo 0,5 | Com as costas apoiadas e os pés à frente, o joelho trabalha mais que o quadril. | perfil 1 | Média | SQUAT_01 |
| `AGACHAMENTO_SISSY` | Sissy | **Vastos 1**, principal; Reto femoral 1 | O quadril fica reto e só o joelho dobra, como na extensora: o reto femoral trabalha direto. | perfil 1 | Média | ANATOMY |
| `AGACHAMENTO_PES` | Posição dos pés: altos, centralizados ou baixos **ou** Abertura dos pés: próximos, largura do quadril, largura dos ombros ou afastados | Não muda | A posição dos pés muda o quanto joelho e quadril dobram, mas os estudos não mostram outra divisão entre os músculos. | 5 | Baixa | LEG_02 |
| `AGACHAMENTO_PONTAS` | Pontas dos pés: para a frente, para dentro ou para fora | Não muda | Virar as pontas dos pés não isola uma parte da coxa. | 5 | Média | ANATOMY |
| `AGACHAMENTO_PARCIAL` | Belt squat · Frontal · Goblet · Hack · Livre · Pêndulo · Sumô · V-squat — Profundidade: acima da paralela | Glúteo máximo 0,5 | Acima da paralela, o glúteo cresceu bem menos no estudo; os vastos cresceram igual. | 20 | Alta | SQUAT_01 |
| `AGACHAMENTO_FUNDO` | Belt squat · Frontal · Goblet · Hack · Livre · Pêndulo · Sumô · V-squat — Profundidade: abaixo da paralela | Adutor magno 1; Glúteo máximo 1 | Abaixo da paralela, glúteo e adutores cresceram mais que o dobro do agachamento parcial no estudo. | 20 | Alta | SQUAT_01 |

**As 15 variações prontas do catálogo**

| Nome | Variação | Conta 1 (principal em negrito) | Conta 0,5 | Como o app descreve |
| --- | --- | --- | --- | --- |
| Agachamento livre | Livre · Barra | **Vastos** · Glúteo máximo | Adutor magno | Com a barra nas costas, agache até as coxas ficarem paralelas ao chão e suba. |
| Agachamento frontal | Frontal · Barra | **Vastos** · Glúteo máximo | Adutor magno | Com a barra apoiada na frente dos ombros, agache mantendo o tronco ereto. |
| Agachamento no hack | Hack · Máquina | **Vastos** | Adutor magno · Glúteo máximo | Com as costas apoiadas no hack, agache e suba empurrando a plataforma com os pés. |
| Agachamento no Smith | Livre · Smith | **Vastos** · Glúteo máximo | Adutor magno | Flexione quadris e joelhos para descer e estenda-os para retornar. |
| Agachamento sumô com barra | Sumô · Barra | **Vastos** · Glúteo máximo | Adutor magno | Flexione quadris e joelhos para descer e estenda-os para retornar. |
| Agachamento sumô com halter | Sumô · Um halter | **Vastos** · Glúteo máximo | Adutor magno | Flexione quadris e joelhos para descer e estenda-os para retornar. |
| Agachamento goblet com halter | Goblet · Um halter | **Vastos** · Glúteo máximo | Adutor magno | Flexione quadris e joelhos para descer e estenda-os para retornar. |
| Agachamento goblet com kettlebell | Goblet · Kettlebell | **Vastos** · Glúteo máximo | Adutor magno | Flexione quadris e joelhos para descer e estenda-os para retornar. |
| Agachamento com halteres nas laterais | Livre · Dois halteres | **Vastos** · Glúteo máximo | Adutor magno | Flexione quadris e joelhos para descer e estenda-os para retornar. |
| Agachamento com peso corporal | Livre · Peso corporal | **Vastos** · Glúteo máximo | Adutor magno | Flexione quadris e joelhos para descer e estenda-os para retornar. |
| Belt squat | Belt squat · Máquina | **Vastos** · Glúteo máximo | Adutor magno | Flexione quadris e joelhos para descer e estenda-os para retornar. |
| Agachamento pêndulo | Pêndulo · Máquina | **Vastos** | Adutor magno · Glúteo máximo | Flexione quadris e joelhos para descer e estenda-os para retornar. |
| Agachamento na máquina V-squat | V-squat · Máquina | **Vastos** | Adutor magno · Glúteo máximo | Flexione quadris e joelhos para descer e estenda-os para retornar. |
| Sissy squat na máquina | Sissy · Máquina | **Vastos** · Reto femoral | — | Flexione quadris e joelhos para descer e estenda-os para retornar. |
| Agachamento com barra safety | Livre · Barra safety | **Vastos** · Glúteo máximo | Adutor magno | Com a barra apoiada nos ombros e as mãos nos pegadores, agache e suba. |

### Agachamento búlgaro

**Grupo:** Quadríceps · **Composto** · **Também encontrado como:** Bulgarian split squat, Búlgaro

**O que dá para escolher**

| Tipo | Equipamentos comuns | Execução |
| --- | --- | --- |
| Tradicional | Barra · Dois halteres · Peso corporal · Smith | Unilateral |

| Característica | Onde aparece | Opções (em negrito, as que mudam a participação) |
| --- | --- | --- |
| Inclinação do tronco | À vista | **Ereto** · **Inclinado** · **Horizontal** |
| Passada | À vista | **Curta** · Média · **Longa** |
| Apoio do corpo | Mais características | Antebraço apoiado · Banco Scott · Braço apoiado · Costas apoiadas · Joelho apoiado · Mão apoiada · Mão e joelho apoiados · Peito apoiado · Quadril apoiado · Sem apoio |
| Calcanhares | Mais características | Elevados · No chão |
| Posição da carga | Mais características | Acima da cabeça · À frente · Ao lado do corpo · Atrás do corpo · Nas costas, barra alta · Nas costas, barra baixa · No lado oposto · No lado que trabalha · No quadril |
| Profundidade | Mais características | Acima da paralela · Até a paralela · Abaixo da paralela |
| Amplitude | Mais características | Completa · Parado (isometria) · Parcial, músculo alongado · Parcial, músculo encurtado · Parcial, no meio |
| Ajuda | Mais características | Da máquina · De outra pessoa · Do elástico |

**O app pergunta, se não estiver informado:** inclinação do tronco, passada.

**Como a participação fica**

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo |
| Inclinação do tronco: inclinado ou horizontal<br>Passada: longa | **Glúteo máximo** · Vastos | Adutor magno · Glúteo médio e mínimo |
| Inclinação do tronco: ereto + Passada: curta | **Vastos** | Adutor magno · Glúteo máximo · Glúteo médio e mínimo |
| Inclinação do tronco: inclinado ou horizontal + Passada: longa | **Glúteo máximo** | Adutor magno · Glúteo médio e mínimo · Vastos |

**Por quê**

| Regra | Quando | Efeito | Motivo mostrado no app | Ordem | Confiança | Evidência |
| --- | --- | --- | --- | --- | --- | --- |
| `BULGARO` | Todos os tipos | **Vastos 1**, principal; Glúteo máximo 1; Adutor magno 0,5; Glúteo médio e mínimo 0,5 | Numa perna de cada vez, vastos e glúteo trabalham direto; o glúteo médio segura o quadril. | perfil 0 | Média | BSS_01, ANATOMY |
| `BULGARO_INCLINADO` | Inclinação do tronco: inclinado ou horizontal | **Glúteo máximo 1**, principal | Com o tronco inclinado à frente, o quadril trabalha mais: o glúteo é o principal e os vastos continuam diretos. | 20 | Média | BSS_01 |
| `BULGARO_LONGO` | Passada: longa | **Glúteo máximo 1**, principal | Com a passada longa, o joelho avança menos e o quadril trabalha mais: o glúteo é o principal. | 20 | Média | ANATOMY |
| `BULGARO_GLUTEO` | Passada: longa + Inclinação do tronco: inclinado ou horizontal | **Glúteo máximo 1**, principal; Vastos 0,5 | Passada longa e tronco inclinado juntos fazem do glúteo o alvo; os vastos passam a ajudar. | 30 | Baixa | BSS_01, ANATOMY |
| `BULGARO_CURTO` | Passada: curta + Inclinação do tronco: ereto | **Vastos 1**, principal; Glúteo máximo 0,5 | Passada curta com o tronco reto leva o joelho à frente: os vastos são o alvo e o glúteo ajuda. | 30 | Baixa | ANATOMY |

**As 4 variações prontas do catálogo**

| Nome | Variação | Conta 1 (principal em negrito) | Conta 0,5 | Como o app descreve |
| --- | --- | --- | --- | --- |
| Agachamento búlgaro com peso corporal | Tradicional · Peso corporal · Unilateral | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo | Flexione quadris e joelhos em base afastada e empurre o chão para retornar. |
| Agachamento búlgaro com barra | Tradicional · Barra · Unilateral | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo | Flexione quadris e joelhos em base afastada e empurre o chão para retornar. |
| Agachamento búlgaro no Smith | Tradicional · Smith · Unilateral | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo | Flexione quadris e joelhos em base afastada e empurre o chão para retornar. |
| Agachamento búlgaro com halteres | Tradicional · Dois halteres · Unilateral | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo | Com o pé de trás no banco e um halter em cada mão, desça até a coxa da frente ficar paralela ao chão. |

### Barra fixa

**Grupo:** Costas · **Composto** · **Também encontrado como:** Pull-up

**O que dá para escolher**

| Tipo | Equipamentos comuns | Execução |
| --- | --- | --- |
| Tradicional | Anilha ou peso extra · Máquina · Peso corporal | Bilateral |

| Característica | Onde aparece | Opções (em negrito, as que mudam a participação) |
| --- | --- | --- |
| Abertura da pegada | À vista | Fechada · Média · Aberta |
| Orientação da pegada | À vista | Pronada · Semipronada · Neutra · Semissupinada · Supinada · Gira durante o movimento · Mista |
| Ajuda | À vista | Da máquina · De outra pessoa · Do elástico |
| Pegador | Mais características | Alça de nylon · Apoio almofadado · Argola · Barra longa angulada · Barra longa reta · Barra multipegadas · Barra neutra aberta · Barra reta · Barra V · Barra W · Braçadeira · Corda · Corda simples · Manopla giratória · Manopla individual · Par de manoplas · Pegador fixo da máquina · Triângulo |
| Forma de segurar | Mais características | Com o polegar em volta · Com straps · Gancho, sobre o polegar · Sem o polegar |
| Caminho do cotovelo | Mais características | Rente ao corpo · Intermediário · Aberto |
| Escápulas | Mais características | Livres · Paradas · Vão e voltam até o fim |
| Amplitude | Mais características | Completa · Parado (isometria) · Parcial, músculo alongado · Parcial, músculo encurtado · Parcial, no meio |

**Como a participação fica**

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Dorsais** | Bíceps · Braquial · Braquiorradial · Romboides |

**Por quê**

| Regra | Quando | Efeito | Motivo mostrado no app | Ordem | Confiança | Evidência |
| --- | --- | --- | --- | --- | --- | --- |
| `BARRA` | Todos os tipos | **Dorsais 1**, principal; Bíceps 0,5; Braquial 0,5; Braquiorradial 0,5; Romboides 0,5 | É uma puxada com o peso do corpo: dorsal direto; romboides e flexores do cotovelo ajudam. | perfil 0 | Alta | PULL_03, ANATOMY |
| `BARRA_PEGADA` | Orientação da pegada: pronada, semipronada, neutra, semissupinada ou supinada | Não muda | A orientação da mão muda pouco: o dorsal continua direto em todas. | 5 | Média | PULL_01, PULL_02 |
| `BARRA_AJUDA` | Ajuda: da máquina, de outra pessoa ou do elástico | Não muda | A ajuda deixa o exercício mais leve, mas o movimento e os músculos são os mesmos. | 5 | Média | ANATOMY |

**As 6 variações prontas do catálogo**

| Nome | Variação | Conta 1 (principal em negrito) | Conta 0,5 | Como o app descreve |
| --- | --- | --- | --- | --- |
| Barra fixa | Tradicional · Pronada · Peso corporal | **Dorsais** | Bíceps · Braquial · Braquiorradial · Romboides | Pendurado na barra, puxe até o queixo passar a barra. A carga é o peso adicional. |
| Barra fixa supinada | Tradicional · Supinada · Peso corporal | **Dorsais** | Bíceps · Braquial · Braquiorradial · Romboides | Partindo da suspensão, puxe o corpo em direção à barra ou argolas e retorne com controle. |
| Barra fixa com pegada neutra | Tradicional · Neutra · Peso corporal | **Dorsais** | Bíceps · Braquial · Braquiorradial · Romboides | Partindo da suspensão, puxe o corpo em direção à barra ou argolas e retorne com controle. |
| Barra fixa com pegada aberta | Tradicional · Aberta · Peso corporal | **Dorsais** | Bíceps · Braquial · Braquiorradial · Romboides | Partindo da suspensão, puxe o corpo em direção à barra ou argolas e retorne com controle. |
| Barra fixa com carga | Tradicional · Pronada · Anilha ou peso extra | **Dorsais** | Bíceps · Braquial · Braquiorradial · Romboides | Partindo da suspensão, puxe o corpo em direção à barra ou argolas e retorne com controle. |
| Barra fixa com ajuda da máquina | Tradicional · Com ajuda da máquina · Máquina | **Dorsais** | Bíceps · Braquial · Braquiorradial · Romboides | Apoie os joelhos na plataforma e puxe o corpo até a barra. A carga anotada é a ajuda. |

### Cadeira extensora

**Grupo:** Quadríceps · **Isolado** · **Também encontrado como:** Extensão de joelhos, Leg extension

**O que dá para escolher**

| Tipo | Equipamentos comuns | Execução |
| --- | --- | --- |
| Tradicional | Caneleira · Máquina | Bilateral · Unilateral |

| Característica | Onde aparece | Opções (em negrito, as que mudam a participação) |
| --- | --- | --- |
| Encosto | À vista | Reto, perto de 90° · Intermediário · Reclinado |
| Pegador | Mais características | Alça de nylon · Apoio almofadado · Manopla individual · Pegador fixo da máquina · Tornozeleira |
| Apoio do corpo | Mais características | Antebraço apoiado · Banco Scott · Braço apoiado · Costas apoiadas · Joelho apoiado · Mão apoiada · Mão e joelho apoiados · Peito apoiado · Quadril apoiado · Sem apoio |
| Pontas dos pés | Mais características | Para a frente · Para dentro · Para fora |
| Amplitude | Mais características | Completa · Parado (isometria) · Parcial, músculo alongado · Parcial, músculo encurtado · Parcial, no meio |

**Como a participação fica**

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Vastos** · Reto femoral | — |

**Por quê**

| Regra | Quando | Efeito | Motivo mostrado no app | Ordem | Confiança | Evidência |
| --- | --- | --- | --- | --- | --- | --- |
| `EXTENSORA` | Todos os tipos | **Vastos 1**, principal; Reto femoral 1 | Só o joelho se move: vastos e reto femoral trabalham direto. É o exercício que mais faz o reto femoral crescer. | perfil 0 | Alta | LEG_01, LEG_04 |
| `EXTENSORA_ENCOSTO` | Encosto: reto, perto de 90°, intermediário ou reclinado | Não muda | Reclinado, o reto femoral cresce mais que com o encosto reto; os vastos crescem igual. Os dois já contam uma série inteira. | 5 | Alta | LEG_04 |

**As 3 variações prontas do catálogo**

| Nome | Variação | Conta 1 (principal em negrito) | Conta 0,5 | Como o app descreve |
| --- | --- | --- | --- | --- |
| Cadeira extensora | Tradicional · Máquina | **Vastos** · Reto femoral | — | Sentado na máquina, estenda os joelhos até as pernas ficarem retas. |
| Cadeira extensora unilateral | Tradicional · Máquina · Unilateral | **Vastos** · Reto femoral | — | Estenda o joelho contra a resistência mantendo a coxa estável e retorne. |
| Extensão de joelho com caneleira | Tradicional · Caneleira · Unilateral | **Vastos** · Reto femoral | — | Estenda o joelho contra a resistência mantendo a coxa estável e retorne. |

### Crucifixo

**Grupo:** Peito · **Isolado** · **Também encontrado como:** Fly

**O que dá para escolher**

| Tipo | Equipamentos comuns | Execução |
| --- | --- | --- |
| Reto | Dois halteres · Duas polias · Máquina · Polia | Bilateral · Unilateral |
| Inclinado | Dois halteres · Duas polias | Bilateral |
| Crossover | Duas polias | Bilateral |

| Característica | Onde aparece | Opções (em negrito, as que mudam a participação) |
| --- | --- | --- |
| Ângulo do banco | À vista | Declinado · 0° · 15° · 30° · 45° · 60° · 75° · 90° |
| Altura da polia | À vista | **Baixa** · **Na altura da mão** · Média · Na altura do peito · Na altura do rosto · **Alta** |
| Orientação da pegada | Mais características | Pronada · Semipronada · Neutra · Semissupinada · Supinada · Gira durante o movimento |
| Pegador | Mais características | Alça de nylon · Apoio almofadado · Argola · Barra longa angulada · Barra longa reta · Barra multipegadas · Barra neutra aberta · Barra reta · Barra V · Barra W · Braçadeira · Corda · Corda simples · Manopla giratória · Manopla individual · Par de manoplas · Pegador fixo da máquina · Triângulo |
| Posição do corpo | Mais características | Ajoelhado · De bruços · Deitado · De lado · Em pé · Meio ajoelhado · Quatro apoios · Sentado · Suspenso |
| Apoio do corpo | Mais características | Antebraço apoiado · Banco Scott · Braço apoiado · Costas apoiadas · Joelho apoiado · Mão apoiada · Mão e joelho apoiados · Peito apoiado · Quadril apoiado · Sem apoio |
| Escápulas | Mais características | Livres · Paradas · Vão e voltam até o fim |
| Caminho do cabo | Mais características | À frente do corpo · Atrás do corpo · Cruzando o corpo · Do mesmo lado · Entre as pernas |
| Amplitude | Mais características | Completa · Parado (isometria) · Parcial, músculo alongado · Parcial, músculo encurtado · Parcial, no meio |

**O app pergunta, se não estiver informado:** altura da polia.

**Como a participação fica**

*Reto (Dois halteres, Máquina)*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Peito médio e inferior** | Ombro anterior · Peito superior |

*Reto (Duas polias, Polia); Crossover*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Peito médio e inferior** | Ombro anterior · Peito superior |
| Altura da polia: baixa ou na altura da mão | **Peito superior** | Ombro anterior · Peito médio e inferior |
| Altura da polia: alta | **Peito médio e inferior** | — |

*Inclinado*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Peito superior** | Ombro anterior · Peito médio e inferior |

**Por quê**

| Regra | Quando | Efeito | Motivo mostrado no app | Ordem | Confiança | Evidência |
| --- | --- | --- | --- | --- | --- | --- |
| `CRUCIFIXO` | Todos os tipos | **Peito médio e inferior 1**, principal; Ombro anterior 0,5; Peito superior 0,5 | Fechar os braços à frente trabalha o peito sem o tríceps. | perfil 0 | Média | ANATOMY |
| `CRUCIFIXO_INCLINADO` | Inclinado | **Peito superior 1**, principal; Ombro anterior 0,5; Peito médio e inferior 0,5 | Com o banco inclinado, o peito superior passa a ser o principal. | perfil 1 | Média | PRESS_01 |
| `CRUCIFIXO_CROSSOVER` | Crossover | **Peito médio e inferior 1**, principal; Ombro anterior 0,5; Peito superior 0,5 | Fechar os braços à frente trabalha o peito sem o tríceps. A altura da polia muda qual parte. | perfil 1 | Média | ANATOMY |
| `CRUCIFIXO_POLIA_ALTA` | Crossover · Reto — Altura da polia: alta | **Peito médio e inferior 1**, principal; Ombro anterior sai; Peito superior sai | De cima para baixo, o braço desce contra o cabo: é ação do peito médio e inferior. | 20 | Média | ANATOMY |
| `CRUCIFIXO_POLIA_BAIXA` | Crossover · Reto — Altura da polia: baixa ou na altura da mão | **Peito superior 1**, principal; Ombro anterior 0,5; Peito médio e inferior 0,5 | De baixo para cima, o braço sobe contra o cabo: é ação do peito superior e da frente do ombro. | 20 | Média | ANATOMY |

**As 9 variações prontas do catálogo**

| Nome | Variação | Conta 1 (principal em negrito) | Conta 0,5 | Como o app descreve |
| --- | --- | --- | --- | --- |
| Crucifixo com halteres | Reto · Dois halteres | **Peito médio e inferior** | Ombro anterior · Peito superior | Deitado, abra os braços com cotovelos levemente flexionados e feche em arco sobre o peito. |
| Crucifixo na máquina | Reto · Máquina | **Peito médio e inferior** | Ombro anterior · Peito superior | Sentado no peck deck, aproxime os braços à frente do peito mantendo os cotovelos fixos. |
| Crossover na polia | Crossover · Polia alta · Duas polias | **Peito médio e inferior** | — | Entre as polias altas, puxe os cabos em arco até as mãos se encontrarem à frente do quadril. |
| Crucifixo inclinado com halteres | Inclinado · Dois halteres | **Peito superior** | Ombro anterior · Peito médio e inferior | Abra e feche os braços em arco à frente do peito, com os cotovelos semiflexionados. |
| Crossover na polia baixa | Crossover · Polia baixa · Duas polias | **Peito superior** | Ombro anterior · Peito médio e inferior | Abra e feche os braços em arco à frente do peito, com os cotovelos semiflexionados. |
| Crossover na polia média | Crossover · Polia média · Duas polias | **Peito médio e inferior** | Ombro anterior · Peito superior | Abra e feche os braços em arco à frente do peito, com os cotovelos semiflexionados. |
| Crucifixo unilateral na polia | Reto · Polia · Unilateral | **Peito médio e inferior** | Ombro anterior · Peito superior | Abra e feche os braços em arco à frente do peito, com os cotovelos semiflexionados. |
| Crucifixo reto na polia | Reto · Duas polias | **Peito médio e inferior** | Ombro anterior · Peito superior | Abra e feche os braços em arco à frente do peito, com os cotovelos semiflexionados. |
| Crucifixo inclinado na polia | Inclinado · Duas polias | **Peito superior** | Ombro anterior · Peito médio e inferior | No banco inclinado entre duas polias baixas, abra os braços com os cotovelos levemente flexionados e aproxime as mãos acima do peito. |

### Crucifixo inverso

**Grupo:** Ombros · **Isolado** · **Também encontrado como:** Reverse fly, Voador inverso, Reverse pec deck

**O que dá para escolher**

| Tipo | Equipamentos comuns | Execução |
| --- | --- | --- |
| Curvado | Dois halteres | Bilateral |
| Apoiado no banco | Dois halteres | Bilateral |
| Em pé | Duas polias · Polia | Bilateral · Unilateral |
| Sentado | Máquina | Bilateral |

| Característica | Onde aparece | Opções (em negrito, as que mudam a participação) |
| --- | --- | --- |
| Orientação da pegada | À vista | Pronada · Semipronada · Neutra · Semissupinada · Supinada · Gira durante o movimento |
| Escápulas | À vista | Livres · **Paradas** · Vão e voltam até o fim |
| Altura da polia | À vista | Baixa · Na altura da mão · Média · Na altura do peito · Na altura do rosto · Alta |
| Pegador | Mais características | Alça de nylon · Apoio almofadado · Argola · Barra longa angulada · Barra longa reta · Barra multipegadas · Barra neutra aberta · Barra reta · Barra V · Barra W · Braçadeira · Corda · Corda simples · Manopla giratória · Manopla individual · Par de manoplas · Pegador fixo da máquina · Triângulo |
| Ângulo do banco | Mais características | Declinado · 0° · 15° · 30° · 45° · 60° · 75° · 90° |
| Caminho do cabo | Mais características | À frente do corpo · Atrás do corpo · Cruzando o corpo · Do mesmo lado · Entre as pernas |
| Amplitude | Mais características | Completa · Parado (isometria) · Parcial, músculo alongado · Parcial, músculo encurtado · Parcial, no meio |

**Como a participação fica**

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Ombro posterior** | Romboides · Trapézio médio e inferior |
| *Em qualquer linha acima:* Escápulas: paradas | — | sai Romboides · sai Trapézio médio e inferior |

**Por quê**

| Regra | Quando | Efeito | Motivo mostrado no app | Ordem | Confiança | Evidência |
| --- | --- | --- | --- | --- | --- | --- |
| `INVERSO` | Todos os tipos | **Ombro posterior 1**, principal; Romboides 0,5; Trapézio médio e inferior 0,5 | Abrir os braços para trás é ação do ombro posterior. Quando as escápulas se juntam, o meio das costas ajuda. | perfil 0 | Alta | REAR_01, ANATOMY |
| `INVERSO_PEGADA` | Orientação da pegada: pronada ou neutra | Não muda | A mão neutra deu um pouco mais de sinal elétrico no ombro posterior, sem prova de crescimento maior. | 5 | Média | REAR_01 |
| `INVERSO_FIXO` | Escápulas: paradas | Romboides sai; Trapézio médio e inferior sai | Com as escápulas paradas, só o ombro posterior move o braço. | 20 | Média | ANATOMY |

**As 5 variações prontas do catálogo**

| Nome | Variação | Conta 1 (principal em negrito) | Conta 0,5 | Como o app descreve |
| --- | --- | --- | --- | --- |
| Crucifixo inverso curvado com halteres | Curvado · Dois halteres | **Ombro posterior** | Romboides · Trapézio médio e inferior | Abra os braços para os lados e para trás mantendo pouca flexão dos cotovelos. |
| Crucifixo inverso com halteres no banco inclinado | Apoiado no banco · Dois halteres | **Ombro posterior** | Romboides · Trapézio médio e inferior | Abra os braços para os lados e para trás mantendo pouca flexão dos cotovelos. |
| Crucifixo inverso na máquina | Sentado · Máquina | **Ombro posterior** | Romboides · Trapézio médio e inferior | Abra os braços para os lados e para trás mantendo pouca flexão dos cotovelos. |
| Crucifixo inverso na polia | Em pé · Duas polias | **Ombro posterior** | Romboides · Trapézio médio e inferior | Abra os braços para os lados e para trás mantendo pouca flexão dos cotovelos. |
| Crucifixo inverso unilateral na polia | Em pé · Polia · Unilateral | **Ombro posterior** | Romboides · Trapézio médio e inferior | Abra os braços para os lados e para trás mantendo pouca flexão dos cotovelos. |

### Desenvolvimento

**Grupo:** Ombros · **Composto** · **Também encontrado como:** Shoulder press

**O que dá para escolher**

| Tipo | Equipamentos comuns | Execução |
| --- | --- | --- |
| Sentado | Barra · Dois halteres · Máquina · Smith · Um halter | Bilateral · Unilateral · Alternada |
| Em pé (militar) | Barra · Dois halteres | Bilateral |
| Arnold | Dois halteres | Bilateral |
| Landmine | Landmine (barra ancorada) | Unilateral |

| Característica | Onde aparece | Opções (em negrito, as que mudam a participação) |
| --- | --- | --- |
| Abertura da pegada | À vista | Fechada · Média · Aberta |
| Orientação da pegada | À vista | Pronada · Semipronada · Neutra · Semissupinada · Supinada · Gira durante o movimento |
| Caminho do cotovelo | À vista | Rente ao corpo · Intermediário · **Aberto** |
| Pegador | Mais características | Alça de nylon · Apoio almofadado · Argola · Barra longa angulada · Barra longa reta · Barra multipegadas · Barra neutra aberta · Barra reta · Barra V · Barra W · Braçadeira · Corda · Corda simples · Manopla giratória · Manopla individual · Par de manoplas · Pegador fixo da máquina · Triângulo |
| Forma de segurar | Mais características | Com o polegar em volta · Com straps · Gancho, sobre o polegar · Sem o polegar |
| Ângulo do banco | Mais características | Declinado · 0° · 15° · 30° · **45°** · **60°** · 75° · 90° |
| Apoio do corpo | Mais características | Antebraço apoiado · Banco Scott · Braço apoiado · Costas apoiadas · Joelho apoiado · Mão apoiada · Mão e joelho apoiados · Peito apoiado · Quadril apoiado · Sem apoio |
| Escápulas | Mais características | Livres · Paradas · Vão e voltam até o fim |
| Trajeto da máquina | Mais características | Convergente · Divergente · Reto |
| Amplitude | Mais características | Completa · Parado (isometria) · Parcial, músculo alongado · Parcial, músculo encurtado · Parcial, no meio |

**Como a participação fica**

*Sentado · Em pé (militar) · Arnold*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Ombro anterior** | Ombro lateral · Tríceps, lateral e medial |
| *Em qualquer linha acima:* Caminho do cotovelo: aberto | + Ombro lateral | — |
| *Em qualquer linha acima:* Ângulo do banco: 45° ou 60° | — | + Peito superior |

*Landmine*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Ombro anterior** | Ombro lateral · Peito superior · Tríceps, lateral e medial |
| *Em qualquer linha acima:* Caminho do cotovelo: aberto | + Ombro lateral | — |

**Por quê**

| Regra | Quando | Efeito | Motivo mostrado no app | Ordem | Confiança | Evidência |
| --- | --- | --- | --- | --- | --- | --- |
| `DESENVOLVIMENTO` | Todos os tipos | **Ombro anterior 1**, principal; Ombro lateral 0,5; Tríceps, lateral e medial 0,5 | Empurrar acima da cabeça trabalha a frente do ombro, com ajuda da lateral e do tríceps. | perfil 0 | Alta | ANATOMY |
| `DESENVOLVIMENTO_LANDMINE` | Equipamento: Landmine (barra ancorada) | Peito superior 0,5 | A barra ancorada sobe na diagonal, entre um supino inclinado e um desenvolvimento. | 10 | Média | ANATOMY |
| `DESENVOLVIMENTO_ABERTO` | Caminho do cotovelo: aberto | Ombro lateral 1 | Com os cotovelos apontando para os lados, o braço sobe pela lateral e ela passa a trabalhar direto. | 20 | Baixa | ANATOMY |
| `DESENVOLVIMENTO_BANCO` | Ângulo do banco: 45° ou 60° | Peito superior 0,5 | Com o banco menos reto, o peito superior também ajuda. | 20 | Média | PRESS_01 |

**As 12 variações prontas do catálogo**

| Nome | Variação | Conta 1 (principal em negrito) | Conta 0,5 | Como o app descreve |
| --- | --- | --- | --- | --- |
| Desenvolvimento com halteres | Sentado · Pronada · Dois halteres | **Ombro anterior** | Ombro lateral · Tríceps, lateral e medial | Sentado, empurre os halteres da altura das orelhas até estender os cotovelos. |
| Desenvolvimento militar com barra | Em pé (militar) · Barra | **Ombro anterior** | Ombro lateral · Tríceps, lateral e medial | Em pé, empurre a barra da altura das clavículas até acima da cabeça. |
| Desenvolvimento sentado com barra | Sentado · Pronada · Barra | **Ombro anterior** | Ombro lateral · Tríceps, lateral e medial | Empurre a resistência da altura dos ombros para cima e retorne. |
| Desenvolvimento em pé com halteres | Em pé (militar) · Dois halteres | **Ombro anterior** | Ombro lateral · Tríceps, lateral e medial | Empurre a resistência da altura dos ombros para cima e retorne. |
| Desenvolvimento com halteres e pegada neutra | Sentado · Neutra · Dois halteres | **Ombro anterior** | Ombro lateral · Tríceps, lateral e medial | Empurre a resistência da altura dos ombros para cima e retorne. |
| Desenvolvimento unilateral com halter | Sentado · Pronada · Um halter · Unilateral | **Ombro anterior** | Ombro lateral · Tríceps, lateral e medial | Empurre a resistência da altura dos ombros para cima e retorne. |
| Desenvolvimento alternado com halteres | Sentado · Pronada · Dois halteres · Alternada | **Ombro anterior** | Ombro lateral · Tríceps, lateral e medial | Empurre a resistência da altura dos ombros para cima e retorne. |
| Desenvolvimento Arnold | Arnold · Dois halteres | **Ombro anterior** | Ombro lateral · Tríceps, lateral e medial | Empurre a resistência da altura dos ombros para cima e retorne. |
| Desenvolvimento na máquina | Sentado · Pronada · Máquina | **Ombro anterior** | Ombro lateral · Tríceps, lateral e medial | Empurre a resistência da altura dos ombros para cima e retorne. |
| Desenvolvimento unilateral na máquina | Sentado · Pronada · Máquina · Unilateral | **Ombro anterior** | Ombro lateral · Tríceps, lateral e medial | Empurre a resistência da altura dos ombros para cima e retorne. |
| Desenvolvimento sentado no Smith | Sentado · Pronada · Smith | **Ombro anterior** | Ombro lateral · Tríceps, lateral e medial | Empurre a resistência da altura dos ombros para cima e retorne. |
| Desenvolvimento landmine unilateral | Landmine · Landmine (barra ancorada) · Unilateral | **Ombro anterior** | Ombro lateral · Peito superior · Tríceps, lateral e medial | Empurre a ponta da barra ancorada para cima e para a frente e volte à altura do ombro. |

### Elevação frontal

**Grupo:** Ombros · **Isolado** · **Também encontrado como:** Front raise

**O que dá para escolher**

| Tipo | Equipamentos comuns | Execução |
| --- | --- | --- |
| Tradicional | Anilha ou peso extra · Barra · Dois halteres · Polia | Bilateral · Alternada |

| Característica | Onde aparece | Opções (em negrito, as que mudam a participação) |
| --- | --- | --- |
| Orientação da pegada | À vista | Pronada · Semipronada · Neutra · Semissupinada · Supinada · Gira durante o movimento |
| Pegador | À vista | Argola · Barra longa angulada · Barra longa reta · Barra multipegadas · Barra neutra aberta · Barra reta · Barra V · Barra W · Braçadeira · Corda · Par de manoplas · Triângulo |
| Altura da polia | À vista | Baixa · Na altura da mão · Média · Na altura do peito · Na altura do rosto · Alta |
| Abertura da pegada | Mais características | Fechada · Média · Aberta |
| Posição do corpo | Mais características | Ajoelhado · De bruços · Deitado · De lado · Em pé · Meio ajoelhado · Quatro apoios · Sentado · Suspenso |
| Inclinação do tronco | Mais características | Ereto · Inclinado · Horizontal |
| Ângulo do banco | Mais características | Declinado · 0° · 15° · 30° · 45° · 60° · 75° · 90° |
| Apoio do corpo | Mais características | Antebraço apoiado · Banco Scott · Braço apoiado · Costas apoiadas · Joelho apoiado · Mão apoiada · Mão e joelho apoiados · Peito apoiado · Quadril apoiado · Sem apoio |
| Caminho do cabo | Mais características | À frente do corpo · Atrás do corpo · Cruzando o corpo · Do mesmo lado · Entre as pernas |
| Amplitude | Mais características | Completa · Parado (isometria) · Parcial, músculo alongado · Parcial, músculo encurtado · Parcial, no meio |

**Como a participação fica**

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Ombro anterior** | — |

**Por quê**

| Regra | Quando | Efeito | Motivo mostrado no app | Ordem | Confiança | Evidência |
| --- | --- | --- | --- | --- | --- | --- |
| `FRONTAL` | Todos os tipos | **Ombro anterior 1**, principal | Subir o braço à frente é ação da frente do ombro. | perfil 0 | Alta | ANATOMY |

**As 5 variações prontas do catálogo**

| Nome | Variação | Conta 1 (principal em negrito) | Conta 0,5 | Como o app descreve |
| --- | --- | --- | --- | --- |
| Elevação frontal com halteres | Tradicional · Dois halteres | **Ombro anterior** | — | Em pé, eleve os halteres à frente do corpo até a altura dos ombros. |
| Elevação frontal com barra | Tradicional · Barra | **Ombro anterior** | — | Eleve a resistência à frente do corpo e retorne com controle. |
| Elevação frontal com anilha | Tradicional · Anilha ou peso extra | **Ombro anterior** | — | Eleve a resistência à frente do corpo e retorne com controle. |
| Elevação frontal alternada com halteres | Tradicional · Dois halteres · Alternada | **Ombro anterior** | — | Eleve a resistência à frente do corpo e retorne com controle. |
| Elevação frontal na polia baixa | Tradicional · Polia baixa · Polia | **Ombro anterior** | — | Eleve a resistência à frente do corpo e retorne com controle. |

### Elevação lateral

**Grupo:** Ombros · **Isolado** · **Também encontrado como:** Lateral raise

**O que dá para escolher**

| Tipo | Equipamentos comuns | Execução |
| --- | --- | --- |
| Em pé | Dois halteres · Duas polias · Máquina · Polia · Um halter | Bilateral · Unilateral |
| Sentada | Dois halteres | Bilateral |
| Por trás do corpo | Polia | Unilateral |

| Característica | Onde aparece | Opções (em negrito, as que mudam a participação) |
| --- | --- | --- |
| Altura da polia | À vista | Baixa · Na altura da mão · Média · Na altura do peito · Na altura do rosto · Alta |
| Caminho do cabo | À vista | À frente do corpo · Atrás do corpo · Cruzando o corpo · Do mesmo lado · Entre as pernas |
| Orientação da pegada | Mais características | Pronada · Semipronada · Neutra · Semissupinada · Supinada · Gira durante o movimento |
| Pegador | Mais características | Alça de nylon · Apoio almofadado · Argola · Barra longa angulada · Barra longa reta · Barra multipegadas · Barra neutra aberta · Barra reta · Barra V · Barra W · Braçadeira · Corda · Corda simples · Manopla giratória · Manopla individual · Par de manoplas · Pegador fixo da máquina · Triângulo |
| Posição do braço | Mais características | Aberto para o lado · Acima da cabeça · À frente do tronco · Ao lado do tronco · Atrás do tronco |
| Inclinação do tronco | Mais características | Ereto · Inclinado · Horizontal |
| Ângulo do banco | Mais características | Declinado · 0° · 15° · 30° · 45° · 60° · 75° · 90° |
| Apoio do corpo | Mais características | Antebraço apoiado · Banco Scott · Braço apoiado · Costas apoiadas · Joelho apoiado · Mão apoiada · Mão e joelho apoiados · Peito apoiado · Quadril apoiado · Sem apoio |
| Amplitude | Mais características | Completa · Parado (isometria) · Parcial, músculo alongado · Parcial, músculo encurtado · Parcial, no meio |

**Como a participação fica**

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Ombro lateral** | — |

**Por quê**

| Regra | Quando | Efeito | Motivo mostrado no app | Ordem | Confiança | Evidência |
| --- | --- | --- | --- | --- | --- | --- |
| `LATERAL` | Todos os tipos | **Ombro lateral 1**, principal | Abrir o braço para o lado é ação da lateral do ombro. | perfil 0 | Alta | LAT_RAISE_01 |
| `LATERAL_CABO` | Altura da polia: baixa, na altura da mão, média, na altura do peito, na altura do rosto ou alta | Não muda | A altura e o caminho do cabo mudam onde o movimento pesa mais, não o músculo: cabo e halter cresceram igual no estudo. | 5 | Média | LAT_RAISE_01 |
| `LATERAL_ROTA` | Caminho do cabo: à frente do corpo, atrás do corpo, cruzando o corpo ou do mesmo lado | Não muda | Cabo à frente ou atrás do corpo muda onde pesa mais, sem prova de que um faça crescer mais. | 5 | Baixa | ANATOMY |

**As 7 variações prontas do catálogo**

| Nome | Variação | Conta 1 (principal em negrito) | Conta 0,5 | Como o app descreve |
| --- | --- | --- | --- | --- |
| Elevação lateral com halteres | Em pé · Dois halteres | **Ombro lateral** | — | Em pé, eleve os halteres lateralmente até a altura dos ombros. |
| Elevação lateral sentada com halteres | Sentada · Dois halteres | **Ombro lateral** | — | Eleve os braços pelos lados com os cotovelos levemente flexionados e desça com controle. |
| Elevação lateral unilateral com halter | Em pé · Um halter · Unilateral | **Ombro lateral** | — | Eleve os braços pelos lados com os cotovelos levemente flexionados e desça com controle. |
| Elevação lateral unilateral na polia | Em pé · Polia · Unilateral | **Ombro lateral** | — | Eleve os braços pelos lados com os cotovelos levemente flexionados e desça com controle. |
| Elevação lateral na polia dupla | Em pé · Duas polias | **Ombro lateral** | — | Eleve os braços pelos lados com os cotovelos levemente flexionados e desça com controle. |
| Elevação lateral na polia por trás do corpo | Por trás do corpo · Polia · Unilateral | **Ombro lateral** | — | Eleve os braços pelos lados com os cotovelos levemente flexionados e desça com controle. |
| Elevação lateral na máquina | Em pé · Máquina | **Ombro lateral** | — | Eleve os braços pelos lados com os cotovelos levemente flexionados e desça com controle. |

### Elevação pélvica

**Grupo:** Glúteos · **Composto** · **Também encontrado como:** Hip thrust, Glute bridge, Ponte

**O que dá para escolher**

| Tipo | Equipamentos comuns | Execução |
| --- | --- | --- |
| No banco | Barra · Máquina · Peso corporal · Smith · Um halter | Bilateral · Unilateral |
| Ponte no solo | Barra · Peso corporal | Bilateral |

| Característica | Onde aparece | Opções (em negrito, as que mudam a participação) |
| --- | --- | --- |
| Joelhos | À vista | **Quase estendidos** · **Pouco dobrados** · Dobrados, perto de 90° |
| Apoio do corpo | Mais características | Antebraço apoiado · Banco Scott · Braço apoiado · Costas apoiadas · Joelho apoiado · Mão apoiada · Mão e joelho apoiados · Peito apoiado · Quadril apoiado · Sem apoio |
| Posição dos pés | Mais características | Altos · Centralizados · Baixos |
| Abertura dos pés | Mais características | Próximos · Largura do quadril · Largura dos ombros · Afastados |
| Pontas dos pés | Mais características | Para a frente · Para dentro · Para fora |
| Amplitude | Mais características | Completa · Parado (isometria) · Parcial, músculo alongado · Parcial, músculo encurtado · Parcial, no meio |

**Como a participação fica**

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Glúteo máximo** | — |
| *Em qualquer linha acima:* Joelhos: quase estendidos ou pouco dobrados | — | + Posteriores biarticulares |

**Por quê**

| Regra | Quando | Efeito | Motivo mostrado no app | Ordem | Confiança | Evidência |
| --- | --- | --- | --- | --- | --- | --- |
| `PELVICA` | Todos os tipos | **Glúteo máximo 1**, principal | O quadril estende contra a carga com o joelho dobrado: é trabalho do glúteo. | perfil 0 | Alta | GLUTE_01 |
| `PELVICA_PERNAS_LONGE` | Joelhos: quase estendidos ou pouco dobrados | Posteriores biarticulares 0,5 | Com os pés mais longe, o joelho dobra menos e os posteriores ajudam. | 20 | Média | ANATOMY |

**As 7 variações prontas do catálogo**

| Nome | Variação | Conta 1 (principal em negrito) | Conta 0,5 | Como o app descreve |
| --- | --- | --- | --- | --- |
| Elevação pélvica | No banco · Barra | **Glúteo máximo** | — | Com as costas apoiadas no banco e a barra no quadril, eleve o quadril até alinhar o tronco. |
| Elevação pélvica com halter | No banco · Um halter | **Glúteo máximo** | — | Eleve o quadril por extensão mantendo o tronco firme e retorne. |
| Elevação pélvica no Smith | No banco · Smith | **Glúteo máximo** | — | Eleve o quadril por extensão mantendo o tronco firme e retorne. |
| Elevação pélvica na máquina | No banco · Máquina | **Glúteo máximo** | — | Eleve o quadril por extensão mantendo o tronco firme e retorne. |
| Elevação pélvica unilateral no banco | No banco · Peso corporal · Unilateral | **Glúteo máximo** | — | Eleve o quadril por extensão mantendo o tronco firme e retorne. |
| Ponte de glúteos no solo | Ponte no solo · Peso corporal | **Glúteo máximo** | — | Eleve o quadril por extensão mantendo o tronco firme e retorne. |
| Ponte de glúteos com barra | Ponte no solo · Barra | **Glúteo máximo** | — | Eleve o quadril por extensão mantendo o tronco firme e retorne. |

### Encolhimento

**Grupo:** Trapézio · **Isolado** · **Também encontrado como:** Shrug, Trapézio

**O que dá para escolher**

| Tipo | Equipamentos comuns | Execução |
| --- | --- | --- |
| Tradicional | Barra · Barra hexagonal (trap bar) · Dois halteres · Máquina · Smith | Bilateral |

| Característica | Onde aparece | Opções (em negrito, as que mudam a participação) |
| --- | --- | --- |
| Orientação da pegada | À vista | Pronada · Semipronada · Neutra · Semissupinada · Supinada · Gira durante o movimento · Mista |
| Pegador | Mais características | Alça de nylon · Apoio almofadado · Argola · Barra longa angulada · Barra longa reta · Barra multipegadas · Barra neutra aberta · Barra reta · Barra V · Barra W · Braçadeira · Corda · Corda simples · Manopla giratória · Manopla individual · Par de manoplas · Pegador fixo da máquina · Triângulo |
| Forma de segurar | Mais características | Com o polegar em volta · Com straps · Gancho, sobre o polegar · Sem o polegar |
| Inclinação do tronco | Mais características | Ereto · **Inclinado** · **Horizontal** |
| Apoio do corpo | Mais características | Antebraço apoiado · Banco Scott · Braço apoiado · Costas apoiadas · Joelho apoiado · Mão apoiada · Mão e joelho apoiados · **Peito apoiado** · Quadril apoiado · Sem apoio |
| Posição da carga | Mais características | Acima da cabeça · À frente · Ao lado do corpo · Atrás do corpo · Nas costas, barra alta · Nas costas, barra baixa · No lado oposto · No lado que trabalha · No quadril |
| Amplitude | Mais características | Completa · Parado (isometria) · Parcial, músculo alongado · Parcial, músculo encurtado · Parcial, no meio |

**Como a participação fica**

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Trapézio superior** | — |
| Inclinação do tronco: inclinado ou horizontal<br>Apoio do corpo: peito apoiado | **Trapézio médio e inferior** | Romboides · Trapézio superior |

**Por quê**

| Regra | Quando | Efeito | Motivo mostrado no app | Ordem | Confiança | Evidência |
| --- | --- | --- | --- | --- | --- | --- |
| `ENCOLHIMENTO` | Todos os tipos | **Trapézio superior 1**, principal | Subir os ombros é ação do trapézio superior. | perfil 0 | Alta | ANATOMY |
| `ENCOLHIMENTO_TRONCO` | Inclinação do tronco: inclinado ou horizontal **ou** Apoio do corpo: peito apoiado | **Trapézio médio e inferior 1**, principal; Romboides 0,5; Trapézio superior 0,5 | Com o tronco inclinado, as escápulas vão para trás e não só para cima: o trapézio médio é o principal. | 20 | Média | ANATOMY |

**As 5 variações prontas do catálogo**

| Nome | Variação | Conta 1 (principal em negrito) | Conta 0,5 | Como o app descreve |
| --- | --- | --- | --- | --- |
| Encolhimento com halteres | Tradicional · Dois halteres | **Trapézio superior** | — | Em pé, eleve os ombros em direção às orelhas sem flexionar os cotovelos. |
| Encolhimento com barra | Tradicional · Barra | **Trapézio superior** | — | Eleve os ombros em direção às orelhas mantendo os cotovelos estendidos e retorne. |
| Encolhimento no Smith | Tradicional · Smith | **Trapézio superior** | — | Eleve os ombros em direção às orelhas mantendo os cotovelos estendidos e retorne. |
| Encolhimento na máquina | Tradicional · Máquina | **Trapézio superior** | — | Eleve os ombros em direção às orelhas mantendo os cotovelos estendidos e retorne. |
| Encolhimento com barra hexagonal | Tradicional · Barra hexagonal (trap bar) | **Trapézio superior** | — | Eleve os ombros em direção às orelhas, com os cotovelos retos, e volte devagar. |

### Escápulas

**Grupo:** Trapézio · **Isolado** · **Também encontrado como:** Escapular, Controle escapular, Cintura escapular

**O que dá para escolher**

| Tipo | Equipamentos comuns | Execução |
| --- | --- | --- |
| Retração | Polia | Bilateral |
| Protração | Polia | Unilateral |
| Depressão | Peso corporal | Bilateral |
| Elevação em Y | Dois halteres · Duas polias | Bilateral |
| Elevação em T | Dois halteres | Bilateral |

| Característica | Onde aparece | Opções (em negrito, as que mudam a participação) |
| --- | --- | --- |
| Posição do corpo | À vista | Ajoelhado · De bruços · Deitado · De lado · Em pé · Meio ajoelhado · Quatro apoios · Sentado · Suspenso |
| Orientação da pegada | Mais características | Pronada · Semipronada · Neutra · Semissupinada · Supinada · Gira durante o movimento |
| Pegador | Mais características | Alça de nylon · Argola · Barra longa angulada · Barra longa reta · Barra multipegadas · Barra neutra aberta · Barra reta · Barra V · Barra W · Braçadeira · Corda · Corda simples · Manopla giratória · Manopla individual · Par de manoplas · Triângulo |
| Inclinação do tronco | Mais características | Ereto · Inclinado · Horizontal |
| Ângulo do banco | Mais características | Declinado · 0° · 15° · 30° · 45° · 60° · 75° · 90° |
| Apoio do corpo | Mais características | Antebraço apoiado · Banco Scott · Braço apoiado · Costas apoiadas · Joelho apoiado · Mão apoiada · Mão e joelho apoiados · Peito apoiado · Quadril apoiado · Sem apoio |
| Altura da polia | Mais características | Baixa · Na altura da mão · Média · Na altura do peito · Na altura do rosto · Alta |
| Amplitude | Mais características | Completa · Parado (isometria) · Parcial, músculo alongado · Parcial, músculo encurtado · Parcial, no meio |

**Como a participação fica**

*Retração*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Romboides** · Trapézio médio e inferior | — |

*Protração*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Serrátil anterior** | — |

*Depressão*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Trapézio médio e inferior** | Dorsais |

*Elevação em Y*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Trapézio médio e inferior** | Ombro lateral |

*Elevação em T*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Trapézio médio e inferior** · Ombro posterior | Romboides |

**Por quê**

| Regra | Quando | Efeito | Motivo mostrado no app | Ordem | Confiança | Evidência |
| --- | --- | --- | --- | --- | --- | --- |
| `ESCAPULA_RETRACAO` | Retração | **Romboides 1**, principal; Trapézio médio e inferior 1 | Com os cotovelos retos, só as escápulas se juntam: romboides e trapézio médio. | perfil 0 | Alta | ANATOMY |
| `ESCAPULA_PROTRACAO` | Protração | **Serrátil anterior 1**, principal | Empurrar até as escápulas se afastarem é a ação do serrátil. | perfil 0 | Alta | ANATOMY |
| `ESCAPULA_DEPRESSAO` | Depressão | **Trapézio médio e inferior 1**, principal; Dorsais 0,5 | Descer as escápulas com os cotovelos retos é trabalho do trapézio inferior, com ajuda do dorsal. | perfil 0 | Média | ANATOMY |
| `ESCAPULA_Y` | Elevação em Y | **Trapézio médio e inferior 1**, principal; Ombro lateral 0,5 | Subir os braços em Y é a ação do trapézio inferior, com ajuda do ombro. | perfil 0 | Média | ANATOMY |
| `ESCAPULA_T` | Elevação em T | **Trapézio médio e inferior 1**, principal; Ombro posterior 1; Romboides 0,5 | Abrir os braços em T junta as escápulas e usa o ombro posterior. | perfil 0 | Média | ANATOMY |

**As 6 variações prontas do catálogo**

| Nome | Variação | Conta 1 (principal em negrito) | Conta 0,5 | Como o app descreve |
| --- | --- | --- | --- | --- |
| Retração de escápulas na polia | Retração · Sentado · Polia | **Romboides** · Trapézio médio e inferior | — | Sentado e com os cotovelos retos, junte as escápulas e volte devagar. |
| Protração de escápula na polia | Protração · Em pé · Polia · Unilateral | **Serrátil anterior** | — | Com o cotovelo reto, empurre à frente até a escápula se afastar da coluna. |
| Depressão de escápulas na barra | Depressão · Suspenso · Peso corporal | **Trapézio médio e inferior** | Dorsais | Pendurado e com os cotovelos retos, desça os ombros, subindo um pouco o corpo. |
| Elevação em Y com halteres | Elevação em Y · De bruços · Dois halteres | **Trapézio médio e inferior** | Ombro lateral | De bruços no banco inclinado, suba os braços em Y até a linha do tronco. |
| Elevação em Y na polia | Elevação em Y · Em pé · Duas polias | **Trapézio médio e inferior** | Ombro lateral | Com os cabos cruzados à frente, suba os braços em Y. |
| Elevação em T com halteres | Elevação em T · De bruços · Dois halteres | **Trapézio médio e inferior** · Ombro posterior | Romboides | De bruços no banco inclinado, abra os braços em T juntando as escápulas. |

### Extensão lombar

**Grupo:** Costas · **Isolado** · **Também encontrado como:** Hiperextensão, Back extension

**O que dá para escolher**

| Tipo | Equipamentos comuns | Execução |
| --- | --- | --- |
| Banco romano | Anilha ou peso extra · Peso corporal | Bilateral |
| Máquina | Máquina | Bilateral |

| Característica | Onde aparece | Opções (em negrito, as que mudam a participação) |
| --- | --- | --- |
| O que se move | À vista | **A coluna dobra** · **Só o quadril** |
| Joelhos | Mais características | Quase estendidos · Pouco dobrados · Dobrados, perto de 90° |
| Posição da carga | Mais características | Acima da cabeça · À frente · Ao lado do corpo · Atrás do corpo · Nas costas, barra alta · Nas costas, barra baixa · No lado oposto · No lado que trabalha · No quadril |
| Amplitude | Mais características | Completa · Parado (isometria) · Parcial, músculo alongado · Parcial, músculo encurtado · Parcial, no meio |

**O app pergunta, se não estiver informado:** o que se move.

**Como a participação fica**

*Banco romano*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Lombar** | Glúteo máximo · Posteriores biarticulares |
| O que se move: a coluna dobra | **Lombar** | — |
| O que se move: só o quadril | **Glúteo máximo** · Posteriores biarticulares | Lombar |

*Máquina*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Lombar** | — |
| O que se move: só o quadril | **Glúteo máximo** · Posteriores biarticulares | Lombar |

**Por quê**

| Regra | Quando | Efeito | Motivo mostrado no app | Ordem | Confiança | Evidência |
| --- | --- | --- | --- | --- | --- | --- |
| `LOMBAR` | Todos os tipos | **Lombar 1**, principal; Glúteo máximo 0,5; Posteriores biarticulares 0,5 | Sem saber se a coluna dobra, a lombar é a principal e quadril e posteriores ajudam. | perfil 0 | Média | ANATOMY |
| `LOMBAR_MAQUINA` | Máquina | **Lombar 1**, principal | Na máquina, o quadril fica preso e quem se move é a coluna. | perfil 1 | Média | ANATOMY |
| `LOMBAR_COLUNA` | O que se move: a coluna dobra | **Lombar 1**, principal; Glúteo máximo sai; Posteriores biarticulares sai | A coluna dobra e estica: é treino direto da lombar. | 20 | Média | ANATOMY |
| `LOMBAR_QUADRIL` | O que se move: só o quadril | **Glúteo máximo 1**, principal; Posteriores biarticulares 1; Lombar 0,5 | Com a coluna reta, quem sobe o tronco é o quadril: glúteo e posteriores trabalham direto. | 20 | Média | ANATOMY, GLUTE_02 |

**As 3 variações prontas do catálogo**

| Nome | Variação | Conta 1 (principal em negrito) | Conta 0,5 | Como o app descreve |
| --- | --- | --- | --- | --- |
| Hiperextensão lombar no banco | Banco romano · Peso corporal | **Lombar** | Glúteo máximo · Posteriores biarticulares | No banco romano, desça o tronco e suba até alinhá-lo com as pernas. |
| Extensão lombar a 45° com anilha | Banco romano · Anilha ou peso extra | **Lombar** | Glúteo máximo · Posteriores biarticulares | Flexione o tronco ou quadril conforme o apoio e retorne à posição alinhada. |
| Extensão lombar na máquina | Máquina · Máquina | **Lombar** | — | Flexione o tronco ou quadril conforme o apoio e retorne à posição alinhada. |

### Face pull

**Grupo:** Ombros · **Composto**

**O que dá para escolher**

| Tipo | Equipamentos comuns | Execução |
| --- | --- | --- |
| Tradicional | Polia | Bilateral |

| Característica | Onde aparece | Opções (em negrito, as que mudam a participação) |
| --- | --- | --- |
| Orientação da pegada | À vista | Pronada · Semipronada · Neutra · Semissupinada · Supinada · Gira durante o movimento |
| Pegador | À vista | Argola · Barra longa angulada · Barra longa reta · Barra multipegadas · Barra neutra aberta · Barra reta · Barra V · Barra W · Braçadeira · Corda · Par de manoplas · Triângulo |
| Giro no fim | À vista | **Com rotação externa** · Sem rotação |
| Altura da polia | À vista | Baixa · Na altura da mão · Média · Na altura do peito · Na altura do rosto · Alta |
| Posição do corpo | Mais características | Ajoelhado · De bruços · Deitado · De lado · Em pé · Meio ajoelhado · Quatro apoios · Sentado · Suspenso |
| Apoio do corpo | Mais características | Antebraço apoiado · Banco Scott · Braço apoiado · Costas apoiadas · Joelho apoiado · Mão apoiada · Mão e joelho apoiados · Peito apoiado · Quadril apoiado · Sem apoio |
| Escápulas | Mais características | Livres · Paradas · **Vão e voltam até o fim** |
| Amplitude | Mais características | Completa · Parado (isometria) · Parcial, músculo alongado · Parcial, músculo encurtado · Parcial, no meio |

**O app pergunta, se não estiver informado:** giro no fim.

**Como a participação fica**

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Ombro posterior** | Romboides · Trapézio médio e inferior |
| *Em qualquer linha acima:* Giro no fim: com rotação externa | + Rotadores externos do ombro | — |
| *Em qualquer linha acima:* Escápulas: vão e voltam até o fim | + Romboides · + Trapézio médio e inferior | — |

**Por quê**

| Regra | Quando | Efeito | Motivo mostrado no app | Ordem | Confiança | Evidência |
| --- | --- | --- | --- | --- | --- | --- |
| `FACE_PULL` | Todos os tipos | **Ombro posterior 1**, principal; Romboides 0,5; Trapézio médio e inferior 0,5 | Puxar ao rosto com os cotovelos altos trabalha o ombro posterior e o meio das costas. | perfil 0 | Média | ANATOMY |
| `FACE_PULL_ROTACAO` | Giro no fim: com rotação externa | Rotadores externos do ombro 1 | Girar as mãos para trás no fim é ação dos rotadores externos. | 20 | Média | ANATOMY |
| `FACE_PULL_ESCAPULAS` | Escápulas: vão e voltam até o fim | Romboides 1; Trapézio médio e inferior 1 | Juntar as escápulas até o fim faz o meio das costas trabalhar direto. | 20 | Média | ANATOMY |

**As 1 variações prontas do catálogo**

| Nome | Variação | Conta 1 (principal em negrito) | Conta 0,5 | Como o app descreve |
| --- | --- | --- | --- | --- |
| Face pull na polia | Tradicional · Polia | **Ombro posterior** | Romboides · Trapézio médio e inferior | Com a corda na polia alta, puxe em direção ao rosto afastando as mãos no final. |

### Flexão de braços

**Grupo:** Peito · **Composto** · **Também encontrado como:** Push-up, Apoio

**O que dá para escolher**

| Tipo | Equipamentos comuns | Execução |
| --- | --- | --- |
| Tradicional | Anilha ou peso extra · Peso corporal | Bilateral |
| Joelhos apoiados | Peso corporal | Bilateral |
| Inclinada | Peso corporal | Bilateral |
| Declinada | Peso corporal | Bilateral |
| Diamante | Peso corporal | Bilateral |

- **Variação e Onde se combinam.** Tradicional e Diamante são o jeito de fazer; os outros tipos da tabela são o lugar. Qualquer jeito vale em qualquer lugar, como Flexão diamante declinada.
- Fora do lugar comum, o jeito é a característica dele (Diamante, abertura da pegada fechada): na participação, valem as linhas dessa característica no tipo do lugar.

| Característica | Onde aparece | Opções (em negrito, as que mudam a participação) |
| --- | --- | --- |
| Abertura da pegada | À vista | **Fechada** · Média · Aberta |
| Escápulas | À vista | Livres · Paradas · **Vão e voltam até o fim** |
| Orientação da pegada | Mais características | Pronada · Semipronada · Neutra · Semissupinada · Supinada · Gira durante o movimento |
| Caminho do cotovelo | Mais características | Rente ao corpo · Intermediário · Aberto |
| Amplitude | Mais características | Completa · Parado (isometria) · Parcial, músculo alongado · Parcial, músculo encurtado · Parcial, no meio |
| Ajuda | Mais características | Da máquina · De outra pessoa · Do elástico |

**Como a participação fica**

*Tradicional*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial |
| *Em qualquer linha acima:* Escápulas: vão e voltam até o fim | + Serrátil anterior | — |

*Joelhos apoiados*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial |
| *Em qualquer linha acima:* Abertura da pegada: fechada | + Tríceps, lateral e medial | — |
| *Em qualquer linha acima:* Escápulas: vão e voltam até o fim | + Serrátil anterior | — |

*Inclinada*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Peito médio e inferior** | Ombro anterior · Tríceps, lateral e medial |
| *Em qualquer linha acima:* Abertura da pegada: fechada | + Tríceps, lateral e medial | — |
| *Em qualquer linha acima:* Escápulas: vão e voltam até o fim | + Serrátil anterior | — |

*Declinada*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Peito superior** | Ombro anterior · Peito médio e inferior · Tríceps, lateral e medial |
| *Em qualquer linha acima:* Abertura da pegada: fechada | + Tríceps, lateral e medial | — |
| *Em qualquer linha acima:* Escápulas: vão e voltam até o fim | + Serrátil anterior | — |

*Diamante*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Peito médio e inferior** · Tríceps, lateral e medial | Ombro anterior · Peito superior |
| *Em qualquer linha acima:* Escápulas: vão e voltam até o fim | + Serrátil anterior | — |

**Por quê**

| Regra | Quando | Efeito | Motivo mostrado no app | Ordem | Confiança | Evidência |
| --- | --- | --- | --- | --- | --- | --- |
| `FLEXAO` | Todos os tipos | **Peito médio e inferior 1**, principal; Ombro anterior 0,5; Peito superior 0,5; Tríceps, lateral e medial 0,5 | É um supino com o peso do corpo. | perfil 0 | Média | ANATOMY |
| `FLEXAO_MAOS_ELEVADAS` | Inclinada | **Peito médio e inferior 1**, principal; Ombro anterior 0,5; Tríceps, lateral e medial 0,5 | Com as mãos mais altas que os pés, o esforço vai para o peito médio e inferior e fica mais leve. | perfil 1 | Média | ANATOMY |
| `FLEXAO_PES_ELEVADOS` | Declinada | **Peito superior 1**, principal; Ombro anterior 0,5; Peito médio e inferior 0,5; Tríceps, lateral e medial 0,5 | Com os pés mais altos que as mãos, o ângulo é o de um supino inclinado. | perfil 1 | Média | ANATOMY |
| `FLEXAO_DIAMANTE` | Diamante | **Peito médio e inferior 1**, principal; Tríceps, lateral e medial 1; Ombro anterior 0,5; Peito superior 0,5 | Com as mãos juntas, o tríceps trabalha direto e o peito continua. | perfil 1 | Média | ANATOMY |
| `FLEXAO_FECHADA` | Abertura da pegada: fechada | Tríceps, lateral e medial 1 | Com as mãos próximas, o cotovelo dobra mais e o tríceps passa a trabalhar direto. | 20 | Média | ANATOMY |
| `FLEXAO_PLUS` | Escápulas: vão e voltam até o fim | Serrátil anterior 1 | Empurrar o chão até as escápulas se afastarem é a ação do serrátil. Sem esse fim, ele não conta. | 20 | Média | ANATOMY |

**As 7 variações prontas do catálogo**

| Nome | Variação | Conta 1 (principal em negrito) | Conta 0,5 | Como o app descreve |
| --- | --- | --- | --- | --- |
| Flexão de braços | Tradicional · Peso corporal | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial | Com o corpo alinhado, desça o peito até perto do chão e empurre. A carga é o peso adicional. |
| Flexão com joelhos apoiados | Joelhos apoiados · Peso corporal | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial | Flexione os cotovelos aproximando o peito do apoio e empurre de volta mantendo o tronco firme. |
| Flexão de braços inclinada | Inclinada · Peso corporal | **Peito médio e inferior** | Ombro anterior · Tríceps, lateral e medial | Flexione os cotovelos aproximando o peito do apoio e empurre de volta mantendo o tronco firme. |
| Flexão de braços declinada | Declinada · Peso corporal | **Peito superior** | Ombro anterior · Peito médio e inferior · Tríceps, lateral e medial | Flexione os cotovelos aproximando o peito do apoio e empurre de volta mantendo o tronco firme. |
| Flexão diamante | Diamante · Peso corporal | **Peito médio e inferior** · Tríceps, lateral e medial | Ombro anterior · Peito superior | Flexione os cotovelos aproximando o peito do apoio e empurre de volta mantendo o tronco firme. |
| Flexão com colete | Tradicional · Anilha ou peso extra | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial | Flexione os cotovelos aproximando o peito do apoio e empurre de volta mantendo o tronco firme. |
| Flexão de braços com protração | Tradicional · Escápulas até o fim · Peso corporal | **Peito médio e inferior** · Serrátil anterior | Ombro anterior · Peito superior · Tríceps, lateral e medial | Suba e, com os cotovelos retos, continue empurrando o chão até as escápulas se afastarem. |

### Flexão de quadril

**Grupo:** Flexores do quadril · **Isolado** · **Também encontrado como:** Hip flexion, Iliopsoas

**O que dá para escolher**

| Tipo | Equipamentos comuns | Execução |
| --- | --- | --- |
| Em pé | Caneleira · Polia | Unilateral |
| Sentada | Caneleira | Unilateral |

| Característica | Onde aparece | Opções (em negrito, as que mudam a participação) |
| --- | --- | --- |
| Pegador | Mais características | Alça de nylon · Manopla individual · Tornozeleira |
| Apoio do corpo | Mais características | Antebraço apoiado · Banco Scott · Braço apoiado · Costas apoiadas · Joelho apoiado · Mão apoiada · Mão e joelho apoiados · Peito apoiado · Quadril apoiado · Sem apoio |
| Joelhos | Mais características | Quase estendidos · Pouco dobrados · Dobrados, perto de 90° |
| Altura da polia | Mais características | Baixa · Na altura da mão · Média · Na altura do peito · Na altura do rosto · Alta |
| Amplitude | Mais características | Completa · Parado (isometria) · Parcial, músculo alongado · Parcial, músculo encurtado · Parcial, no meio |

**Como a participação fica**

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Flexores do quadril** | Reto femoral |

**Por quê**

| Regra | Quando | Efeito | Motivo mostrado no app | Ordem | Confiança | Evidência |
| --- | --- | --- | --- | --- | --- | --- |
| `FLEXAO_QUADRIL` | Todos os tipos | **Flexores do quadril 1**, principal; Reto femoral 0,5 | Subir a coxa é ação dos flexores do quadril; o reto femoral ajuda. | perfil 0 | Alta | ANATOMY |

**As 3 variações prontas do catálogo**

| Nome | Variação | Conta 1 (principal em negrito) | Conta 0,5 | Como o app descreve |
| --- | --- | --- | --- | --- |
| Flexão de quadril na polia | Em pé · Tornozeleira · Polia baixa · Polia · Unilateral | **Flexores do quadril** | Reto femoral | Em pé, com a tornozeleira na polia baixa, suba o joelho até a altura do quadril. |
| Flexão de quadril em pé com caneleira | Em pé · Caneleira · Unilateral | **Flexores do quadril** | Reto femoral | Em pé, suba o joelho até a altura do quadril e desça devagar. |
| Flexão de quadril sentada com caneleira | Sentada · Caneleira · Unilateral | **Flexores do quadril** | Reto femoral | Sentado, suba a coxa sem inclinar o tronco para trás. |

### Flexora

**Grupo:** Posteriores de coxa · **Isolado** · **Também encontrado como:** Flexão de joelhos, Leg curl

**O que dá para escolher**

| Tipo | Equipamentos comuns | Execução |
| --- | --- | --- |
| Mesa (deitada) | Máquina | Bilateral · Unilateral |
| Cadeira (sentada) | Máquina | Bilateral · Unilateral |
| Em pé | Caneleira · Máquina · Polia | Unilateral |
| Nórdica | Peso corporal | Bilateral |

| Característica | Onde aparece | Opções (em negrito, as que mudam a participação) |
| --- | --- | --- |
| Pegador | Mais características | Alça de nylon · Apoio almofadado · Manopla individual · Pegador fixo da máquina · Tornozeleira |
| Inclinação do tronco | Mais características | Ereto · Inclinado · Horizontal |
| Apoio do corpo | Mais características | Antebraço apoiado · Banco Scott · Braço apoiado · Costas apoiadas · Joelho apoiado · Mão apoiada · Mão e joelho apoiados · Peito apoiado · Quadril apoiado · Sem apoio |
| Pontas dos pés | Mais características | Para a frente · Para dentro · Para fora |
| Encosto | Mais características | Reto, perto de 90° · Intermediário · Reclinado |
| Altura da polia | Mais características | Baixa · Na altura da mão · Média · Na altura do peito · Na altura do rosto · Alta |
| Amplitude | Mais características | Completa · Parado (isometria) · Parcial, músculo alongado · Parcial, músculo encurtado · Parcial, no meio |
| Ajuda | Mais características | Da máquina · De outra pessoa · Do elástico |

**Como a participação fica**

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Posteriores biarticulares** · Bíceps femoral, cabeça curta | — |

**Por quê**

| Regra | Quando | Efeito | Motivo mostrado no app | Ordem | Confiança | Evidência |
| --- | --- | --- | --- | --- | --- | --- |
| `FLEXORA` | Todos os tipos | **Posteriores biarticulares 1**, principal; Bíceps femoral, cabeça curta 1 | Dobrar o joelho trabalha todos os posteriores, inclusive a cabeça curta. Sentada, os biarticulares crescem mais; a conta é a mesma. | perfil 0 | Alta | HAM_01 |

**As 8 variações prontas do catálogo**

| Nome | Variação | Conta 1 (principal em negrito) | Conta 0,5 | Como o app descreve |
| --- | --- | --- | --- | --- |
| Mesa flexora | Mesa (deitada) · Máquina | **Posteriores biarticulares** · Bíceps femoral, cabeça curta | — | Deitado de bruços na máquina, flexione os joelhos levando os calcanhares em direção ao glúteo. |
| Cadeira flexora | Cadeira (sentada) · Máquina | **Posteriores biarticulares** · Bíceps femoral, cabeça curta | — | Sentado na máquina, flexione os joelhos empurrando o apoio para baixo. |
| Mesa flexora unilateral | Mesa (deitada) · Máquina · Unilateral | **Posteriores biarticulares** · Bíceps femoral, cabeça curta | — | Flexione os joelhos aproximando os calcanhares do quadril e retorne. |
| Cadeira flexora unilateral | Cadeira (sentada) · Máquina · Unilateral | **Posteriores biarticulares** · Bíceps femoral, cabeça curta | — | Flexione os joelhos aproximando os calcanhares do quadril e retorne. |
| Flexora em pé unilateral | Em pé · Máquina · Unilateral | **Posteriores biarticulares** · Bíceps femoral, cabeça curta | — | Flexione os joelhos aproximando os calcanhares do quadril e retorne. |
| Flexão de joelho unilateral na polia | Em pé · Polia · Unilateral | **Posteriores biarticulares** · Bíceps femoral, cabeça curta | — | Flexione os joelhos aproximando os calcanhares do quadril e retorne. |
| Flexão de joelho com caneleira | Em pé · Caneleira · Unilateral | **Posteriores biarticulares** · Bíceps femoral, cabeça curta | — | Flexione os joelhos aproximando os calcanhares do quadril e retorne. |
| Flexão nórdica | Nórdica · Peso corporal | **Posteriores biarticulares** · Bíceps femoral, cabeça curta | — | Com tornozelos fixos, incline o corpo à frente controlando a extensão dos joelhos. |

### Glúteo coice

**Grupo:** Glúteos · **Isolado** · **Também encontrado como:** Extensão de quadril, Glúteo, Kickback

**O que dá para escolher**

| Tipo | Equipamentos comuns | Execução |
| --- | --- | --- |
| Em pé | Máquina · Polia | Bilateral · Unilateral |
| Quatro apoios | Caneleira · Peso corporal | Unilateral |

| Característica | Onde aparece | Opções (em negrito, as que mudam a participação) |
| --- | --- | --- |
| Joelhos | À vista | Quase estendidos · Pouco dobrados · **Dobrados, perto de 90°** |
| Pegador | Mais características | Alça de nylon · Apoio almofadado · Manopla individual · Pegador fixo da máquina · Tornozeleira |
| Pontas dos pés | Mais características | Para a frente · Para dentro · Para fora |
| Altura da polia | Mais características | Baixa · Na altura da mão · Média · Na altura do peito · Na altura do rosto · Alta |
| Caminho do cabo | Mais características | À frente do corpo · Atrás do corpo · Cruzando o corpo · Do mesmo lado · Entre as pernas |
| Amplitude | Mais características | Completa · Parado (isometria) · Parcial, músculo alongado · Parcial, músculo encurtado · Parcial, no meio |

**O app pergunta, se não estiver informado:** joelhos.

**Como a participação fica**

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Glúteo máximo** | Posteriores biarticulares |
| *Em qualquer linha acima:* Joelhos: dobrados, perto de 90° | — | sai Posteriores biarticulares |

**Por quê**

| Regra | Quando | Efeito | Motivo mostrado no app | Ordem | Confiança | Evidência |
| --- | --- | --- | --- | --- | --- | --- |
| `COICE` | Todos os tipos | **Glúteo máximo 1**, principal; Posteriores biarticulares 0,5 | Levar a coxa para trás é ação do glúteo; os posteriores ajudam quando o joelho fica esticado. | perfil 0 | Média | GLUTE_02, ANATOMY |
| `COICE_JOELHO` | Joelhos: dobrados, perto de 90° | Posteriores biarticulares sai | Com o joelho dobrado, os posteriores ficam encurtados e deixam de contar. | 20 | Média | ANATOMY |

**As 5 variações prontas do catálogo**

| Nome | Variação | Conta 1 (principal em negrito) | Conta 0,5 | Como o app descreve |
| --- | --- | --- | --- | --- |
| Glúteo na máquina | Em pé · Máquina | **Glúteo máximo** | Posteriores biarticulares | Na máquina de coice, estenda o quadril empurrando o apoio para trás. |
| Glúteo coice unilateral na polia | Em pé · Polia · Unilateral | **Glúteo máximo** | Posteriores biarticulares | Estenda o quadril levando a perna para trás sem compensar com o tronco. |
| Glúteo coice unilateral na máquina | Em pé · Máquina · Unilateral | **Glúteo máximo** | Posteriores biarticulares | Estenda o quadril levando a perna para trás sem compensar com o tronco. |
| Glúteo quatro apoios | Quatro apoios · Peso corporal · Unilateral | **Glúteo máximo** | Posteriores biarticulares | Estenda o quadril levando a perna para trás sem compensar com o tronco. |
| Glúteo quatro apoios com caneleira | Quatro apoios · Caneleira · Unilateral | **Glúteo máximo** | Posteriores biarticulares | Estenda o quadril levando a perna para trás sem compensar com o tronco. |

### Leg press

**Grupo:** Quadríceps · **Composto**

**O que dá para escolher**

| Tipo | Equipamentos comuns | Execução |
| --- | --- | --- |
| 45° | Máquina | Bilateral · Unilateral |
| Horizontal | Máquina | Bilateral · Unilateral |

| Característica | Onde aparece | Opções (em negrito, as que mudam a participação) |
| --- | --- | --- |
| Posição dos pés | À vista | Altos · Centralizados · Baixos |
| Abertura dos pés | À vista | Próximos · Largura do quadril · Largura dos ombros · Afastados |
| Profundidade | À vista | **Acima da paralela** · Até a paralela · **Abaixo da paralela** |
| Pontas dos pés | Mais características | Para a frente · Para dentro · Para fora |
| Encosto | Mais características | Reto, perto de 90° · Intermediário · Reclinado |
| Amplitude | Mais características | Completa · Parado (isometria) · Parcial, músculo alongado · Parcial, músculo encurtado · Parcial, no meio |

**O app pergunta, se não estiver informado:** profundidade.

**Como a participação fica**

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Vastos** | Adutor magno · Glúteo máximo |
| *Em qualquer linha acima:* Profundidade: acima da paralela | — | sai Adutor magno |
| *Em qualquer linha acima:* Profundidade: abaixo da paralela | + Glúteo máximo | — |

**Por quê**

| Regra | Quando | Efeito | Motivo mostrado no app | Ordem | Confiança | Evidência |
| --- | --- | --- | --- | --- | --- | --- |
| `LEG_PRESS` | Todos os tipos | **Vastos 1**, principal; Adutor magno 0,5; Glúteo máximo 0,5 | Vastos direto; glúteo e adutor magno também crescem. O reto femoral quase não cresce no leg press. | perfil 0 | Alta | LEG_01 |
| `LEG_PRESS_ALTURA` | Posição dos pés: altos, centralizados ou baixos | Não muda | Pés altos dobram mais o quadril e pés baixos, mais o joelho. Os estudos divergem sobre o efeito, por isso a participação é a mesma. | 5 | Média | LEG_02 |
| `LEG_PRESS_ABERTURA` | Abertura dos pés: próximos, largura do quadril, largura dos ombros ou afastados | Não muda | A distância entre os pés não mostrou um efeito claro nos estudos: a participação é a mesma. | 5 | Média | LEG_02 |
| `LEG_PRESS_PONTAS` | Pontas dos pés: para a frente, para dentro ou para fora | Não muda | Virar as pontas dos pés não isola uma parte da coxa. | 5 | Média | ANATOMY |
| `LEG_PRESS_ENCOSTO` | Encosto: reto, perto de 90°, intermediário ou reclinado | Não muda | O encosto mudou o sinal elétrico do vasto lateral e do posterior, mas não o do glúteo, e isso não mede crescimento. | 5 | Média | LEG_03 |
| `LEG_PRESS_FUNDO` | Profundidade: abaixo da paralela | Glúteo máximo 1 | Descendo até o quadril dobrar bem, o glúteo passa a trabalhar direto. | 20 | Média | LEG_01, SQUAT_01 |
| `LEG_PRESS_PARCIAL` | Profundidade: acima da paralela | Adutor magno sai | Descendo pouco, o quadril quase não dobra e o adutor magno deixa de contar. | 20 | Baixa | SQUAT_01 |

**As 8 variações prontas do catálogo**

| Nome | Variação | Conta 1 (principal em negrito) | Conta 0,5 | Como o app descreve |
| --- | --- | --- | --- | --- |
| Leg press 45° | 45° · Pés centralizados · Máquina | **Vastos** | Adutor magno · Glúteo máximo | No leg press, desça a plataforma flexionando os joelhos e empurre sem travar no final. |
| Leg press 45° unilateral | 45° · Pés centralizados · Máquina · Unilateral | **Vastos** | Adutor magno · Glúteo máximo | Flexione os joelhos e quadris e empurre a plataforma mantendo o tronco apoiado. |
| Leg press 45° com pés afastados | 45° · Pés afastados · Máquina | **Vastos** | Adutor magno · Glúteo máximo | Flexione os joelhos e quadris e empurre a plataforma mantendo o tronco apoiado. |
| Leg press 45° com pés próximos | 45° · Pés próximos · Máquina | **Vastos** | Adutor magno · Glúteo máximo | Flexione os joelhos e quadris e empurre a plataforma mantendo o tronco apoiado. |
| Leg press 45° com pés altos | 45° · Pés altos · Máquina | **Vastos** | Adutor magno · Glúteo máximo | Flexione os joelhos e quadris e empurre a plataforma mantendo o tronco apoiado. |
| Leg press 45° com pés baixos | 45° · Pés baixos · Máquina | **Vastos** | Adutor magno · Glúteo máximo | Flexione os joelhos e quadris e empurre a plataforma mantendo o tronco apoiado. |
| Leg press horizontal | Horizontal · Máquina | **Vastos** | Adutor magno · Glúteo máximo | Flexione os joelhos e quadris e empurre a plataforma mantendo o tronco apoiado. |
| Leg press horizontal unilateral | Horizontal · Máquina · Unilateral | **Vastos** | Adutor magno · Glúteo máximo | Flexione os joelhos e quadris e empurre a plataforma mantendo o tronco apoiado. |

### Levantamento terra

**Grupo:** Posteriores de coxa · **Composto** · **Também encontrado como:** Deadlift

**O que dá para escolher**

| Tipo | Equipamentos comuns | Execução |
| --- | --- | --- |
| Convencional | Barra · Dois halteres | Bilateral |
| Stiff | Barra · Dois halteres · Smith | Bilateral |
| Romeno | Barra · Dois halteres · Smith · Um halter | Bilateral · Unilateral |
| Sumô | Barra | Bilateral |
| Trap bar | Barra hexagonal (trap bar) | Bilateral |
| Parcial no rack | Barra | Bilateral |
| Good morning | Barra | Bilateral |

| Característica | Onde aparece | Opções (em negrito, as que mudam a participação) |
| --- | --- | --- |
| Abertura da pegada | À vista | Fechada · Média · Aberta |
| Orientação da pegada | À vista | Pronada · Semipronada · Neutra · Semissupinada · Supinada · Gira durante o movimento · Mista |
| Forma de segurar | Mais características | Com o polegar em volta · Com straps · Gancho, sobre o polegar · Sem o polegar |
| Inclinação do tronco | Mais características | Ereto · Inclinado · Horizontal |
| Apoio do corpo | Mais características | Antebraço apoiado · Banco Scott · Braço apoiado · Costas apoiadas · Joelho apoiado · Mão apoiada · Mão e joelho apoiados · Peito apoiado · Quadril apoiado · Sem apoio |
| Abertura dos pés | Mais características | Próximos · Largura do quadril · Largura dos ombros · Afastados |
| Pontas dos pés | Mais características | Para a frente · Para dentro · Para fora |
| Posição da carga | Mais características | Acima da cabeça · À frente · Ao lado do corpo · Atrás do corpo · Nas costas, barra alta · Nas costas, barra baixa · No lado oposto · No lado que trabalha · No quadril |
| Amplitude | Mais características | Completa · Parado (isometria) · Parcial, músculo alongado · Parcial, músculo encurtado · Parcial, no meio |

**Como a participação fica**

*Convencional*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Glúteo máximo** · Lombar | Adutor magno · Posteriores biarticulares · Vastos |

*Stiff · Romeno · Good morning*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Posteriores biarticulares** · Glúteo máximo | Adutor magno · Lombar |

*Sumô*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Glúteo máximo** | Adutor magno · Lombar · Posteriores biarticulares · Vastos |

*Trap bar*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Glúteo máximo** · Vastos | Adutor magno · Lombar · Posteriores biarticulares |

*Parcial no rack*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Glúteo máximo** · Lombar | Adutor magno · Posteriores biarticulares |

**Por quê**

| Regra | Quando | Efeito | Motivo mostrado no app | Ordem | Confiança | Evidência |
| --- | --- | --- | --- | --- | --- | --- |
| `QUADRIL_DOBRA` | Todos os tipos | **Posteriores biarticulares 1**, principal; Glúteo máximo 1; Adutor magno 0,5; Lombar 0,5 | O quadril dobra com o joelho quase parado: posteriores e glúteo trabalham direto e a lombar segura. A cabeça curta não participa. | perfil 0 | Média | ANATOMY |
| `TERRA` | Convencional · Parcial no rack | **Glúteo máximo 1**, principal; Lombar 1; Adutor magno 0,5; Posteriores biarticulares 0,5; Vastos 0,5 | Quadril e joelho estendem juntos com a carga à frente: o glúteo é o principal e a lombar segura muito peso. | perfil 1 | Baixa | ANATOMY, GLUTE_03 |
| `TERRA_SUMO` | Sumô | **Glúteo máximo 1**, principal; Adutor magno 0,5; Lombar 0,5; Posteriores biarticulares 0,5; Vastos 0,5 | Com os pés afastados, o tronco fica mais reto e a lombar segura menos. | perfil 1 | Baixa | ANATOMY |
| `TERRA_TRAP_BAR` | Trap bar | **Glúteo máximo 1**, principal; Vastos 1; Adutor magno 0,5; Lombar 0,5; Posteriores biarticulares 0,5 | Com a carga ao lado do corpo, o joelho dobra mais: vastos e glúteo trabalham direto. | perfil 1 | Média | GLUTE_03, ANATOMY |
| `TERRA_RACK` | Parcial no rack | Vastos sai | Saindo do alto, o joelho quase não dobra e os vastos deixam de contar. | 10 | Média | ANATOMY |

**As 13 variações prontas do catálogo**

| Nome | Variação | Conta 1 (principal em negrito) | Conta 0,5 | Como o app descreve |
| --- | --- | --- | --- | --- |
| Levantamento terra com barra | Convencional · Barra | **Glúteo máximo** · Lombar | Adutor magno · Posteriores biarticulares · Vastos | Com a barra junto às canelas e coluna neutra, levante estendendo quadril e joelhos juntos. |
| Stiff com barra | Stiff · Barra | **Posteriores biarticulares** · Glúteo máximo | Adutor magno · Lombar | Com os joelhos quase estendidos, desça a barra junto às pernas inclinando o quadril para trás. |
| Levantamento terra romeno com barra | Romeno · Barra | **Posteriores biarticulares** · Glúteo máximo | Adutor magno · Lombar | Com joelhos levemente flexionados, desça a barra até o meio das canelas e suba estendendo o quadril. |
| Levantamento terra sumô | Sumô · Barra | **Glúteo máximo** | Adutor magno · Lombar · Posteriores biarticulares · Vastos | Levante a resistência por extensão de quadril e retorne controlando a flexão do quadril. |
| Levantamento terra com trap bar | Trap bar · Barra hexagonal (trap bar) | **Glúteo máximo** · Vastos | Adutor magno · Lombar · Posteriores biarticulares | Levante a resistência por extensão de quadril e retorne controlando a flexão do quadril. |
| Levantamento terra parcial no rack | Parcial no rack · Barra | **Glúteo máximo** · Lombar | Adutor magno · Posteriores biarticulares | Levante a resistência por extensão de quadril e retorne controlando a flexão do quadril. |
| Levantamento terra com halteres | Convencional · Dois halteres | **Glúteo máximo** · Lombar | Adutor magno · Posteriores biarticulares · Vastos | Levante a resistência por extensão de quadril e retorne controlando a flexão do quadril. |
| Stiff com halteres | Stiff · Dois halteres | **Posteriores biarticulares** · Glúteo máximo | Adutor magno · Lombar | Com joelhos pouco flexionados, incline o tronco pelo quadril e retorne mantendo a resistência junto às pernas. |
| Stiff no Smith | Stiff · Smith | **Posteriores biarticulares** · Glúteo máximo | Adutor magno · Lombar | Com joelhos pouco flexionados, incline o tronco pelo quadril e retorne mantendo a resistência junto às pernas. |
| Levantamento terra romeno com halteres | Romeno · Dois halteres | **Posteriores biarticulares** · Glúteo máximo | Adutor magno · Lombar | Levante a resistência por extensão de quadril e retorne controlando a flexão do quadril. |
| Levantamento terra romeno no Smith | Romeno · Smith | **Posteriores biarticulares** · Glúteo máximo | Adutor magno · Lombar | Levante a resistência por extensão de quadril e retorne controlando a flexão do quadril. |
| Levantamento terra romeno unilateral com halter | Romeno · Um halter · Unilateral | **Posteriores biarticulares** · Glúteo máximo | Adutor magno · Lombar | Levante a resistência por extensão de quadril e retorne controlando a flexão do quadril. |
| Good morning com barra | Good morning · Barra | **Posteriores biarticulares** · Glúteo máximo | Adutor magno · Lombar | Incline o tronco pelo quadril com pouca flexão dos joelhos e retorne. |

### Mergulho

**Grupo:** Peito · **Composto** · **Também encontrado como:** Dips, Paralelas

**O que dá para escolher**

| Tipo | Equipamentos comuns | Execução |
| --- | --- | --- |
| Paralelas | Anilha ou peso extra · Máquina · Peso corporal | Bilateral |
| Banco | Peso corporal | Bilateral |
| Máquina | Máquina | Bilateral |

| Característica | Onde aparece | Opções (em negrito, as que mudam a participação) |
| --- | --- | --- |
| Inclinação do tronco | À vista | **Ereto** · **Inclinado** · Horizontal |
| Ajuda | À vista | Da máquina · De outra pessoa · Do elástico |
| Abertura da pegada | Mais características | Fechada · Média · Aberta |
| Orientação da pegada | Mais características | Pronada · Semipronada · Neutra · Semissupinada · Supinada · Gira durante o movimento |
| Caminho do cotovelo | Mais características | Rente ao corpo · Intermediário · Aberto |
| Amplitude | Mais características | Completa · Parado (isometria) · Parcial, músculo alongado · Parcial, músculo encurtado · Parcial, no meio |

**Como a participação fica**

*Paralelas*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Peito médio e inferior** · Tríceps, lateral e medial | Ombro anterior |
| Inclinação do tronco: ereto | **Tríceps, lateral e medial** | Ombro anterior · Peito médio e inferior |

*Banco*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Tríceps, lateral e medial** | Ombro anterior · Peito médio e inferior |

*Máquina*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Tríceps, lateral e medial** | Ombro anterior · Peito médio e inferior |
| Inclinação do tronco: inclinado | **Peito médio e inferior** · Tríceps, lateral e medial | Ombro anterior |

**Por quê**

| Regra | Quando | Efeito | Motivo mostrado no app | Ordem | Confiança | Evidência |
| --- | --- | --- | --- | --- | --- | --- |
| `MERGULHO` | Todos os tipos | **Peito médio e inferior 1**, principal; Tríceps, lateral e medial 1; Ombro anterior 0,5 | O corpo desce entre as mãos: peito e tríceps trabalham juntos. | perfil 0 | Média | ANATOMY |
| `MERGULHO_BANCO` | Banco | **Tríceps, lateral e medial 1**, principal; Ombro anterior 0,5; Peito médio e inferior 0,5 | Com as mãos atrás do corpo, o esforço fica no tríceps; peito e frente do ombro ajudam. | perfil 1 | Média | ANATOMY |
| `MERGULHO_MAQUINA` | Máquina | **Tríceps, lateral e medial 1**, principal; Ombro anterior 0,5; Peito médio e inferior 0,5 | Sentado e com o tronco reto, o tríceps é o principal. | perfil 1 | Média | ANATOMY |
| `MERGULHO_ERETO` | Inclinação do tronco: ereto | **Tríceps, lateral e medial 1**, principal; Peito médio e inferior 0,5 | Com o tronco reto, o ombro se move menos à frente e o tríceps é o principal. | 20 | Média | ANATOMY |
| `MERGULHO_INCLINADO` | Máquina · Paralelas — Inclinação do tronco: inclinado | **Peito médio e inferior 1**, principal | Com o tronco inclinado à frente, o peito trabalha mais. | 20 | Média | ANATOMY |

**As 5 variações prontas do catálogo**

| Nome | Variação | Conta 1 (principal em negrito) | Conta 0,5 | Como o app descreve |
| --- | --- | --- | --- | --- |
| Mergulho nas paralelas | Paralelas · Peso corporal | **Peito médio e inferior** · Tríceps, lateral e medial | Ombro anterior | Nas barras paralelas, desça flexionando os cotovelos com o tronco inclinado e suba. |
| Mergulho no banco | Banco · Peso corporal | **Tríceps, lateral e medial** | Ombro anterior · Peito médio e inferior | Com as mãos apoiadas num banco atrás do corpo, desça flexionando os cotovelos e suba. |
| Mergulho nas paralelas com carga | Paralelas · Anilha ou peso extra | **Peito médio e inferior** · Tríceps, lateral e medial | Ombro anterior | Flexione os cotovelos em apoio de mãos e empurre de volta. |
| Mergulho na máquina | Máquina · Máquina | **Tríceps, lateral e medial** | Ombro anterior · Peito médio e inferior | Flexione os cotovelos em apoio de mãos e empurre de volta. |
| Mergulho nas paralelas com ajuda da máquina | Paralelas · Com ajuda da máquina · Máquina | **Peito médio e inferior** · Tríceps, lateral e medial | Ombro anterior | Apoie os joelhos na plataforma, desça dobrando os cotovelos e empurre de volta. A carga anotada é a ajuda. |

### Panturrilha

**Grupo:** Panturrilhas · **Isolado** · **Também encontrado como:** Calf raise, Elevação de panturrilha, Gêmeos

**O que dá para escolher**

| Tipo | Equipamentos comuns | Execução |
| --- | --- | --- |
| Em pé | Dois halteres · Máquina · Smith · Um halter | Bilateral · Unilateral |
| Sentada | Dois halteres · Máquina | Bilateral · Unilateral |
| Leg press 45° | Máquina | Bilateral · Unilateral |
| Leg press horizontal | Máquina | Bilateral · Unilateral |
| Hack | Máquina | Bilateral |
| No degrau | Peso corporal | Bilateral · Unilateral |

| Característica | Onde aparece | Opções (em negrito, as que mudam a participação) |
| --- | --- | --- |
| Joelhos | À vista | **Quase estendidos** · **Pouco dobrados** · **Dobrados, perto de 90°** |
| Apoio do corpo | Mais características | Antebraço apoiado · Banco Scott · Braço apoiado · Costas apoiadas · Joelho apoiado · Mão apoiada · Mão e joelho apoiados · Peito apoiado · Quadril apoiado · Sem apoio |
| Abertura dos pés | Mais características | Próximos · Largura do quadril · Largura dos ombros · Afastados |
| Pontas dos pés | Mais características | Para a frente · Para dentro · Para fora |
| Posição da carga | Mais características | Acima da cabeça · À frente · Ao lado do corpo · Atrás do corpo · Nas costas, barra alta · Nas costas, barra baixa · No lado oposto · No lado que trabalha · No quadril |
| Amplitude | Mais características | Completa · Parado (isometria) · Parcial, músculo alongado · Parcial, músculo encurtado · Parcial, no meio |

**Como a participação fica**

*Em pé · Leg press 45° · Leg press horizontal · Hack · No degrau*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Gastrocnêmio** · Sóleo | — |
| Joelhos: pouco dobrados | **Sóleo** | Gastrocnêmio |
| Joelhos: dobrados, perto de 90° | **Sóleo** | — |

*Sentada*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Sóleo** | — |

**Por quê**

| Regra | Quando | Efeito | Motivo mostrado no app | Ordem | Confiança | Evidência |
| --- | --- | --- | --- | --- | --- | --- |
| `PANTURRILHA` | Todos os tipos | **Gastrocnêmio 1**, principal; Sóleo 1 | Com o joelho quase esticado, gastrocnêmio e sóleo trabalham direto, em pé ou no leg press. | perfil 0 | Alta | CALF_01 |
| `PANTURRILHA_SENTADA` | Sentada | **Sóleo 1**, principal | Com o joelho dobrado, o gastrocnêmio fica frouxo e quase não cresceu no estudo: conta só o sóleo. | perfil 1 | Alta | CALF_01 |
| `PANTURRILHA_PONTAS` | Pontas dos pés: para a frente, para dentro ou para fora | Não muda | Virar as pontas dos pés não tem prova suficiente de que separe um lado do outro. | 5 | Baixa | ANATOMY |
| `PANTURRILHA_RETA` | Joelhos: quase estendidos | **Gastrocnêmio 1**, principal; Sóleo 1 | Com o joelho quase esticado, gastrocnêmio e sóleo trabalham direto. | 20 | Alta | CALF_01 |
| `PANTURRILHA_MEIO` | Joelhos: pouco dobrados | **Sóleo 1**, principal; Gastrocnêmio 0,5 | Com o joelho um pouco dobrado, o gastrocnêmio trabalha menos. | 20 | Baixa | CALF_01 |
| `PANTURRILHA_DOBRADA` | Joelhos: dobrados, perto de 90° | **Sóleo 1**, principal; Gastrocnêmio sai | Com o joelho dobrado, o gastrocnêmio fica frouxo e quase não cresceu no estudo: conta só o sóleo. | 20 | Alta | CALF_01 |

**As 15 variações prontas do catálogo**

| Nome | Variação | Conta 1 (principal em negrito) | Conta 0,5 | Como o app descreve |
| --- | --- | --- | --- | --- |
| Panturrilha em pé na máquina | Em pé · Máquina | **Gastrocnêmio** · Sóleo | — | Em pé na máquina, eleve os calcanhares o máximo possível e desça alongando. |
| Panturrilha sentada na máquina | Sentada · Máquina | **Sóleo** | — | Sentado com o apoio sobre os joelhos, eleve os calcanhares e desça alongando. |
| Panturrilha no leg press | Leg press 45° · Máquina | **Gastrocnêmio** · Sóleo | — | No leg press, apoie a ponta dos pés na plataforma e empurre estendendo os tornozelos. |
| Panturrilha em pé unilateral na máquina | Em pé · Máquina · Unilateral | **Gastrocnêmio** · Sóleo | — | Eleve os calcanhares pela flexão plantar dos tornozelos e retorne. |
| Panturrilha sentada unilateral na máquina | Sentada · Máquina · Unilateral | **Sóleo** | — | Eleve os calcanhares pela flexão plantar dos tornozelos e retorne. |
| Panturrilha unilateral no leg press | Leg press 45° · Máquina · Unilateral | **Gastrocnêmio** · Sóleo | — | Eleve os calcanhares pela flexão plantar dos tornozelos e retorne. |
| Panturrilha em pé no Smith | Em pé · Smith | **Gastrocnêmio** · Sóleo | — | Eleve os calcanhares pela flexão plantar dos tornozelos e retorne. |
| Panturrilha no hack | Hack · Máquina | **Gastrocnêmio** · Sóleo | — | Eleve os calcanhares pela flexão plantar dos tornozelos e retorne. |
| Panturrilha em pé com halteres | Em pé · Dois halteres | **Gastrocnêmio** · Sóleo | — | Eleve os calcanhares pela flexão plantar dos tornozelos e retorne. |
| Panturrilha unilateral com halter | Em pé · Um halter · Unilateral | **Gastrocnêmio** · Sóleo | — | Eleve os calcanhares pela flexão plantar dos tornozelos e retorne. |
| Panturrilha sentada com halteres | Sentada · Dois halteres | **Sóleo** | — | Eleve os calcanhares pela flexão plantar dos tornozelos e retorne. |
| Panturrilha no degrau | No degrau · Peso corporal | **Gastrocnêmio** · Sóleo | — | Eleve os calcanhares pela flexão plantar dos tornozelos e retorne. |
| Panturrilha unilateral no degrau | No degrau · Peso corporal · Unilateral | **Gastrocnêmio** · Sóleo | — | Eleve os calcanhares pela flexão plantar dos tornozelos e retorne. |
| Panturrilha no leg press horizontal | Leg press horizontal · Máquina | **Gastrocnêmio** · Sóleo | — | No leg press horizontal, apoie a ponta dos pés na plataforma e empurre estendendo os tornozelos. |
| Panturrilha unilateral no leg press horizontal | Leg press horizontal · Máquina · Unilateral | **Gastrocnêmio** · Sóleo | — | No leg press horizontal, apoie a ponta de um pé na plataforma e empurre estendendo o tornozelo. |

### Pegada

**Grupo:** Antebraços · **Isolado** · **Também encontrado como:** Grip, Força de pegada

**O que dá para escolher**

| Tipo | Equipamentos comuns | Execução |
| --- | --- | --- |
| Sustentação na barra | Peso corporal | Bilateral |
| Pinça | Anilha ou peso extra | Unilateral |
| Rolo de punho | Anilha ou peso extra | Bilateral |

| Característica | Onde aparece | Opções (em negrito, as que mudam a participação) |
| --- | --- | --- |
| Forma de segurar | Mais características | Com o polegar em volta · Com straps · Gancho, sobre o polegar · Sem o polegar |
| Posição do braço | Mais características | Aberto para o lado · Acima da cabeça · À frente do tronco · Ao lado do tronco · Atrás do tronco |
| Amplitude | Mais características | Completa · Parado (isometria) · Parcial, músculo alongado · Parcial, músculo encurtado · Parcial, no meio |

**Como a participação fica**

*Sustentação na barra · Pinça*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Flexores do antebraço** | — |

*Rolo de punho*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Flexores do antebraço** · Extensores do antebraço | — |

**Por quê**

| Regra | Quando | Efeito | Motivo mostrado no app | Ordem | Confiança | Evidência |
| --- | --- | --- | --- | --- | --- | --- |
| `PEGADA` | Todos os tipos | **Flexores do antebraço 1**, principal | Segurar firme é ação dos flexores dos dedos, no antebraço. | perfil 0 | Média | ANATOMY |
| `PEGADA_ROLO` | Rolo de punho | **Flexores do antebraço 1**, principal; Extensores do antebraço 1 | Enrolar e desenrolar a corda usa os dois lados do antebraço. | perfil 1 | Média | ANATOMY |

**As 3 variações prontas do catálogo**

| Nome | Variação | Conta 1 (principal em negrito) | Conta 0,5 | Como o app descreve |
| --- | --- | --- | --- | --- |
| Sustentação na barra fixa | Sustentação na barra · Peso corporal | **Flexores do antebraço** | — | Fique pendurado na barra pelo tempo planejado. |
| Pegada em pinça com anilha | Pinça · Anilha ou peso extra · Unilateral | **Flexores do antebraço** | — | Segure a anilha com a ponta dos dedos pelo tempo planejado. |
| Rolo de punho com anilha | Rolo de punho · Anilha ou peso extra | **Flexores do antebraço** · Extensores do antebraço | — | Enrole a corda no bastão até a anilha subir e desenrole devagar. |

### Pullover

**Grupo:** Peito · **Isolado** · **Também encontrado como:** Pulldown braço reto

**O que dá para escolher**

| Tipo | Equipamentos comuns | Execução |
| --- | --- | --- |
| Tradicional | Máquina · Um halter | Bilateral |
| Braços estendidos | Polia | Bilateral |

| Característica | Onde aparece | Opções (em negrito, as que mudam a participação) |
| --- | --- | --- |
| Pegador | À vista | Alça de nylon · Apoio almofadado · Argola · Barra longa angulada · Barra longa reta · Barra multipegadas · Barra neutra aberta · Barra reta · Barra V · Barra W · Braçadeira · Corda · Corda simples · Manopla giratória · Manopla individual · Par de manoplas · Pegador fixo da máquina · Triângulo |
| Abertura da pegada | Mais características | Fechada · Média · Aberta |
| Orientação da pegada | Mais características | Pronada · Semipronada · Neutra · Semissupinada · Supinada · Gira durante o movimento |
| Caminho do cotovelo | Mais características | Rente ao corpo · Intermediário · Aberto |
| Posição do corpo | Mais características | Ajoelhado · De bruços · Deitado · De lado · Em pé · Meio ajoelhado · Quatro apoios · Sentado · Suspenso |
| Inclinação do tronco | Mais características | Ereto · Inclinado · Horizontal |
| Ângulo do banco | Mais características | Declinado · 0° · 15° · 30° · 45° · 60° · 75° · 90° |
| Altura da polia | Mais características | Baixa · Na altura da mão · Média · Na altura do peito · Na altura do rosto · Alta |
| Amplitude | Mais características | Completa · Parado (isometria) · Parcial, músculo alongado · Parcial, músculo encurtado · Parcial, no meio |

**Como a participação fica**

*Tradicional (Um halter)*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Peito médio e inferior** | Dorsais · Tríceps, cabeça longa |

*Tradicional (Máquina)*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Dorsais** | Peito médio e inferior · Tríceps, cabeça longa |

*Braços estendidos*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Dorsais** | Tríceps, cabeça longa |

**Por quê**

| Regra | Quando | Efeito | Motivo mostrado no app | Ordem | Confiança | Evidência |
| --- | --- | --- | --- | --- | --- | --- |
| `PULLOVER_LIVRE` | Todos os tipos | **Peito médio e inferior 1**, principal; Dorsais 0,5; Tríceps, cabeça longa 0,5 | Deitado com peso livre, o peito trabalha mais que o dorsal. | perfil 0 | Média | PULLOVER_01 |
| `PULLDOWN_RETO` | Braços estendidos | **Dorsais 1**, principal; Tríceps, cabeça longa 0,5 | Descer o braço quase reto contra o cabo é ação do dorsal, sem os flexores do cotovelo. | perfil 1 | Média | ANATOMY |
| `PULLOVER_GUIADO` | Tradicional — Equipamento: Duas polias, Elástico, Máquina ou Polia | **Dorsais 1**, principal; Peito médio e inferior 0,5 | Na máquina ou na polia, a resistência continua até o braço chegar ao tronco, onde o dorsal trabalha mais. | 10 | Média | ANATOMY |

**As 4 variações prontas do catálogo**

| Nome | Variação | Conta 1 (principal em negrito) | Conta 0,5 | Como o app descreve |
| --- | --- | --- | --- | --- |
| Pullover com halter | Tradicional · Um halter | **Peito médio e inferior** | Dorsais · Tríceps, cabeça longa | Deitado, leve o halter atrás da cabeça com os braços quase estendidos e retorne sobre o peito. |
| Pulldown com braços estendidos na polia | Braços estendidos · Barra reta · Polia | **Dorsais** | Tríceps, cabeça longa | Em pé na polia alta, leve a barra até as coxas com os cotovelos quase estendidos. |
| Pullover na máquina | Tradicional · Máquina | **Dorsais** | Peito médio e inferior · Tríceps, cabeça longa | Leve a resistência em arco entre a posição acima da cabeça e a frente do tronco com pouca flexão dos cotovelos. |
| Pulldown com braços estendidos e corda | Braços estendidos · Corda · Polia | **Dorsais** | Tríceps, cabeça longa | Leve a resistência em arco entre a posição acima da cabeça e a frente do tronco com pouca flexão dos cotovelos. |

### Punho e antebraço

**Grupo:** Antebraços · **Isolado** · **Também encontrado como:** Wrist curl, Flexão de punho

**O que dá para escolher**

| Tipo | Equipamentos comuns | Execução |
| --- | --- | --- |
| Rosca de punho | Barra · Um halter | Bilateral · Unilateral |
| Extensão de punho | Barra · Um halter | Bilateral · Unilateral |
| Pronação | Um halter | Unilateral |
| Supinação | Um halter | Unilateral |
| Desvio radial | Um halter | Unilateral |
| Desvio ulnar | Um halter | Unilateral |

| Característica | Onde aparece | Opções (em negrito, as que mudam a participação) |
| --- | --- | --- |
| Orientação da pegada | Mais características | Pronada · Semipronada · Neutra · Semissupinada · Supinada · Gira durante o movimento |
| Forma de segurar | Mais características | Com o polegar em volta · Com straps · Gancho, sobre o polegar · Sem o polegar |
| Posição do corpo | Mais características | Ajoelhado · De bruços · Deitado · De lado · Em pé · Meio ajoelhado · Quatro apoios · Sentado · Suspenso |
| Apoio do corpo | Mais características | Antebraço apoiado · Banco Scott · Braço apoiado · Costas apoiadas · Joelho apoiado · Mão apoiada · Mão e joelho apoiados · Peito apoiado · Quadril apoiado · Sem apoio |
| Amplitude | Mais características | Completa · Parado (isometria) · Parcial, músculo alongado · Parcial, músculo encurtado · Parcial, no meio |

**Como a participação fica**

*Rosca de punho*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Flexores do antebraço** | — |

*Extensão de punho*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Extensores do antebraço** | — |

*Pronação*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Pronadores do antebraço** | — |

*Supinação*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Supinador** | Bíceps |

*Desvio radial · Desvio ulnar*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Flexores do antebraço** · Extensores do antebraço | — |

**Por quê**

| Regra | Quando | Efeito | Motivo mostrado no app | Ordem | Confiança | Evidência |
| --- | --- | --- | --- | --- | --- | --- |
| `PUNHO` | Todos os tipos | **Flexores do antebraço 1**, principal | Dobrar o punho para a palma é ação dos flexores do antebraço. | perfil 0 | Alta | ANATOMY |
| `PUNHO_EXTENSAO` | Extensão de punho | **Extensores do antebraço 1**, principal | Levar o dorso da mão para trás é ação dos extensores do antebraço. | perfil 1 | Alta | ANATOMY |
| `PUNHO_PRONACAO` | Pronação | **Pronadores do antebraço 1**, principal | Virar a palma para baixo contra a carga é ação dos pronadores. | perfil 1 | Alta | ANATOMY |
| `PUNHO_SUPINACAO` | Supinação | **Supinador 1**, principal; Bíceps 0,5 | Virar a palma para cima contra a carga é ação do supinador, com ajuda do bíceps. | perfil 1 | Alta | ANATOMY |
| `PUNHO_DESVIO` | Desvio radial · Desvio ulnar | **Flexores do antebraço 1**, principal; Extensores do antebraço 1 | Inclinar o punho para um lado usa um flexor e um extensor ao mesmo tempo. | perfil 1 | Média | ANATOMY |

**As 8 variações prontas do catálogo**

| Nome | Variação | Conta 1 (principal em negrito) | Conta 0,5 | Como o app descreve |
| --- | --- | --- | --- | --- |
| Rosca de punho unilateral com halter | Rosca de punho · Um halter · Unilateral | **Flexores do antebraço** | — | Com o antebraço apoiado, mova o punho contra a resistência. |
| Extensão de punhos com barra | Extensão de punho · Barra | **Extensores do antebraço** | — | Com o antebraço apoiado, mova o punho contra a resistência. |
| Extensão unilateral de punho com halter | Extensão de punho · Um halter · Unilateral | **Extensores do antebraço** | — | Com o antebraço apoiado, mova o punho contra a resistência. |
| Rosca de punho com barra | Rosca de punho · Barra | **Flexores do antebraço** | — | Com os antebraços apoiados e as palmas para cima, flexione os punhos com a barra. |
| Pronação de antebraço com halter | Pronação · Um halter · Unilateral | **Pronadores do antebraço** | — | Segure o halter por uma ponta e vire a palma para baixo, devagar. |
| Supinação de antebraço com halter | Supinação · Um halter · Unilateral | **Supinador** | Bíceps | Segure o halter por uma ponta e vire a palma para cima, devagar. |
| Desvio radial de punho com halter | Desvio radial · Um halter · Unilateral | **Flexores do antebraço** · Extensores do antebraço | — | Com o braço ao lado do corpo, suba a ponta da frente do halter mexendo só o punho. |
| Desvio ulnar de punho com halter | Desvio ulnar · Um halter · Unilateral | **Flexores do antebraço** · Extensores do antebraço | — | Com o braço ao lado do corpo, suba a ponta de trás do halter mexendo só o punho. |

### Puxada

**Grupo:** Costas · **Composto** · **Também encontrado como:** Lat pulldown, Pulley, Pulley frente, Pulldown, Puxada alta

**O que dá para escolher**

| Tipo | Equipamentos comuns | Execução |
| --- | --- | --- |
| Frontal | Máquina · Polia | Bilateral · Unilateral |
| Por trás da cabeça | Polia | Bilateral |

| Característica | Onde aparece | Opções (em negrito, as que mudam a participação) |
| --- | --- | --- |
| Abertura da pegada | À vista | Fechada · Média · Aberta |
| Orientação da pegada | À vista | Pronada · Semipronada · Neutra · Semissupinada · Supinada · Gira durante o movimento |
| Pegador | À vista | Alça de nylon · Apoio almofadado · Argola · Barra longa angulada · Barra longa reta · Barra multipegadas · Barra neutra aberta · Barra reta · Barra V · Barra W · Braçadeira · Corda · Corda simples · Manopla giratória · Manopla individual · Par de manoplas · Pegador fixo da máquina · Triângulo |
| Forma de segurar | Mais características | Com o polegar em volta · Com straps · Gancho, sobre o polegar · Sem o polegar |
| Caminho do cotovelo | Mais características | Rente ao corpo · Intermediário · Aberto |
| Direção da puxada | Mais características | Ao quadril · Ao abdômen · Ao peito · Ao rosto |
| Posição do corpo | Mais características | Ajoelhado · De bruços · Deitado · De lado · Em pé · Meio ajoelhado · Quatro apoios · Sentado · Suspenso |
| Inclinação do tronco | Mais características | Ereto · **Inclinado** · Horizontal |
| Apoio do corpo | Mais características | Antebraço apoiado · Banco Scott · Braço apoiado · Costas apoiadas · Joelho apoiado · Mão apoiada · Mão e joelho apoiados · Peito apoiado · Quadril apoiado · Sem apoio |
| Escápulas | Mais características | Livres · Paradas · Vão e voltam até o fim |
| Amplitude | Mais características | Completa · Parado (isometria) · Parcial, músculo alongado · Parcial, músculo encurtado · Parcial, no meio |

**Como a participação fica**

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Dorsais** | Bíceps · Braquial · Braquiorradial · Romboides |
| *Em qualquer linha acima:* Inclinação do tronco: inclinado | — | + Ombro posterior · + Trapézio médio e inferior |

**Por quê**

| Regra | Quando | Efeito | Motivo mostrado no app | Ordem | Confiança | Evidência |
| --- | --- | --- | --- | --- | --- | --- |
| `PUXADA` | Todos os tipos | **Dorsais 1**, principal; Bíceps 0,5; Braquial 0,5; Braquiorradial 0,5; Romboides 0,5 | Puxar de cima para baixo é trabalho do dorsal. Os músculos que dobram o cotovelo e os romboides ajudam. | perfil 0 | Alta | PULL_01, PULL_02, PULL_03 |
| `PUXADA_PEGADA` | Abertura da pegada: fechada, média ou aberta | Não muda | Pegada aberta ou fechada quase não muda o trabalho do dorsal: a participação é a mesma. | 5 | Alta | PULL_01, PULL_02 |
| `PUXADA_ORIENTACAO` | Orientação da pegada: pronada, semipronada, neutra, semissupinada ou supinada | Não muda | Os estudos sobre a orientação da mão divergem e as diferenças são pequenas: a participação é a mesma. | 5 | Média | PULL_01, PULL_02 |
| `PUXADA_INCLINADA` | Inclinação do tronco: inclinado | Ombro posterior 0,5; Trapézio médio e inferior 0,5 | Com o tronco inclinado para trás, a puxada se aproxima de uma remada e o meio das costas ajuda mais. | 20 | Média | PULL_02 |

**As 9 variações prontas do catálogo**

| Nome | Variação | Conta 1 (principal em negrito) | Conta 0,5 | Como o app descreve |
| --- | --- | --- | --- | --- |
| Puxada frontal | Frontal · Pronada · Polia | **Dorsais** | Bíceps · Braquial · Braquiorradial · Romboides | Sentado na polia alta, puxe a barra até a parte alta do peito aproximando as escápulas. |
| Puxada frontal com pegada aberta | Frontal · Aberta · Polia | **Dorsais** | Bíceps · Braquial · Braquiorradial · Romboides | Traga a pegada em direção à parte superior do tronco conduzindo os cotovelos para baixo. |
| Puxada frontal com triângulo | Frontal · Triângulo · Polia | **Dorsais** | Bíceps · Braquial · Braquiorradial · Romboides | Traga a pegada em direção à parte superior do tronco conduzindo os cotovelos para baixo. |
| Puxada frontal supinada | Frontal · Supinada · Polia | **Dorsais** | Bíceps · Braquial · Braquiorradial · Romboides | Traga a pegada em direção à parte superior do tronco conduzindo os cotovelos para baixo. |
| Puxada frontal com pegada neutra média | Frontal · Neutra · Polia | **Dorsais** | Bíceps · Braquial · Braquiorradial · Romboides | Traga a pegada em direção à parte superior do tronco conduzindo os cotovelos para baixo. |
| Puxada unilateral na polia | Frontal · Pronada · Polia · Unilateral | **Dorsais** | Bíceps · Braquial · Braquiorradial · Romboides | Traga a pegada em direção à parte superior do tronco conduzindo os cotovelos para baixo. |
| Puxada vertical na máquina articulada | Frontal · Pronada · Máquina | **Dorsais** | Bíceps · Braquial · Braquiorradial · Romboides | Traga a pegada em direção à parte superior do tronco conduzindo os cotovelos para baixo. |
| Puxada vertical unilateral na máquina | Frontal · Pronada · Máquina · Unilateral | **Dorsais** | Bíceps · Braquial · Braquiorradial · Romboides | Traga a pegada em direção à parte superior do tronco conduzindo os cotovelos para baixo. |
| Puxada por trás da cabeça | Por trás da cabeça · Polia | **Dorsais** | Bíceps · Braquial · Braquiorradial · Romboides | Com o tronco levemente inclinado à frente, puxe a barra por trás da cabeça até a altura das orelhas, sem forçar o pescoço, e volte devagar. |

### Remada

**Grupo:** Costas · **Composto** · **Também encontrado como:** Row

**O que dá para escolher**

| Tipo | Equipamentos comuns | Execução |
| --- | --- | --- |
| Curvada | Barra · Dois halteres · Smith | Bilateral |
| Baixa | Polia | Bilateral · Unilateral |
| Serrote | Um halter | Unilateral |
| Cavalinho | Barra · Landmine (barra ancorada) | Bilateral |
| Cavalinho com apoio | Máquina | Bilateral |
| Apoiada no banco | Dois halteres | Bilateral |
| Sentada | Máquina | Bilateral · Unilateral |
| Alta (costas) | Máquina | Bilateral · Unilateral |
| Pendlay | Barra | Bilateral |
| Invertida | Argolas ou fita de suspensão · Peso corporal | Bilateral |

| Característica | Onde aparece | Opções (em negrito, as que mudam a participação) |
| --- | --- | --- |
| Abertura da pegada | À vista | **Fechada** · Média · **Aberta** |
| Orientação da pegada | À vista | Pronada · Semipronada · **Neutra** · **Semissupinada** · **Supinada** · Gira durante o movimento |
| Pegador | À vista | Alça de nylon · Apoio almofadado · Argola · Barra longa angulada · Barra longa reta · Barra multipegadas · Barra neutra aberta · Barra reta · Barra V · Barra W · Braçadeira · Corda · Corda simples · Manopla giratória · Manopla individual · Par de manoplas · Pegador fixo da máquina · **Triângulo** |
| Caminho do cotovelo | À vista | **Rente ao corpo** · **Intermediário** · **Aberto** |
| Direção da puxada | À vista | **Ao quadril** · **Ao abdômen** · **Ao peito** · **Ao rosto** |
| Apoio do corpo | À vista | Antebraço apoiado · Banco Scott · Braço apoiado · **Costas apoiadas** · Joelho apoiado · **Mão apoiada** · **Mão e joelho apoiados** · **Peito apoiado** · Quadril apoiado · **Sem apoio** |
| Forma de segurar | Mais características | Com o polegar em volta · Com straps · Gancho, sobre o polegar · Sem o polegar |
| Posição do corpo | Mais características | Ajoelhado · De bruços · Deitado · De lado · Em pé · Meio ajoelhado · Quatro apoios · Sentado · Suspenso |
| Inclinação do tronco | Mais características | Ereto · **Inclinado** · **Horizontal** |
| Ângulo do banco | Mais características | Declinado · 0° · 15° · 30° · 45° · 60° · 75° · 90° |
| Escápulas | Mais características | Livres · Paradas · Vão e voltam até o fim |
| Altura da polia | Mais características | Baixa · Na altura da mão · Média · Na altura do peito · Na altura do rosto · Alta |
| Trajeto da máquina | Mais características | Convergente · Divergente · Reto |
| Amplitude | Mais características | Completa · Parado (isometria) · Parcial, músculo alongado · Parcial, músculo encurtado · Parcial, no meio |

**O app pergunta, se não estiver informado:** caminho do cotovelo. Pegada fechada e neutra, ou triângulo, já vale como cotovelo rente, e aí não pergunta.

**Como a participação fica**

*Curvada · Pendlay*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Romboides** · Dorsais | Bíceps · Braquial · Braquiorradial · Lombar · Ombro posterior · Trapézio médio e inferior |
| Abertura da pegada: aberta<br>Caminho do cotovelo: aberto<br>Direção da puxada: ao peito ou ao rosto | **Romboides** · Trapézio médio e inferior | Bíceps · Braquial · Braquiorradial · Dorsais · Lombar · Ombro posterior |
| Orientação da pegada: semissupinada ou supinada<br>Caminho do cotovelo: rente ao corpo<br>Direção da puxada: ao quadril<br>Abertura da pegada: fechada + Orientação da pegada: neutra | **Dorsais** | Bíceps · Braquial · Braquiorradial · Lombar · Ombro posterior · Romboides · Trapézio médio e inferior |
| Caminho do cotovelo: intermediário + Direção da puxada: ao quadril | **Dorsais** · Romboides | Bíceps · Braquial · Braquiorradial · Lombar · Ombro posterior · Trapézio médio e inferior |
| Caminho do cotovelo: aberto + Direção da puxada: ao peito | **Romboides** · Ombro posterior · Trapézio médio e inferior | Bíceps · Braquial · Braquiorradial · Dorsais · Lombar |
| Caminho do cotovelo: aberto + Direção da puxada: ao rosto | **Ombro posterior** · Romboides · Trapézio médio e inferior | Bíceps · Braquial · Braquiorradial · Dorsais · Lombar |

*Baixa · Alta (costas)*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Dorsais** | Bíceps · Braquial · Braquiorradial · Ombro posterior · Romboides · Trapézio médio e inferior |
| Abertura da pegada: aberta<br>Caminho do cotovelo: aberto<br>Direção da puxada: ao peito ou ao rosto | **Romboides** · Trapézio médio e inferior | Bíceps · Braquial · Braquiorradial · Dorsais · Ombro posterior |
| Caminho do cotovelo: intermediário<br>Direção da puxada: ao abdômen | **Romboides** · Dorsais | Bíceps · Braquial · Braquiorradial · Ombro posterior · Trapézio médio e inferior |
| Caminho do cotovelo: intermediário + Direção da puxada: ao quadril | **Dorsais** · Romboides | Bíceps · Braquial · Braquiorradial · Ombro posterior · Trapézio médio e inferior |
| Caminho do cotovelo: aberto + Direção da puxada: ao peito | **Romboides** · Ombro posterior · Trapézio médio e inferior | Bíceps · Braquial · Braquiorradial · Dorsais |
| Caminho do cotovelo: aberto + Direção da puxada: ao rosto | **Ombro posterior** · Romboides · Trapézio médio e inferior | Bíceps · Braquial · Braquiorradial · Dorsais |
| *Em qualquer linha acima:* Inclinação do tronco: inclinado ou horizontal + Apoio do corpo: sem apoio | — | + Lombar |

*Serrote*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Dorsais** | Bíceps · Braquial · Braquiorradial · Ombro posterior · Romboides · Trapézio médio e inferior |
| Caminho do cotovelo: intermediário<br>Direção da puxada: ao abdômen | **Romboides** · Dorsais | Bíceps · Braquial · Braquiorradial · Ombro posterior · Trapézio médio e inferior |
| Caminho do cotovelo: aberto<br>Direção da puxada: ao peito ou ao rosto | **Romboides** · Trapézio médio e inferior | Bíceps · Braquial · Braquiorradial · Dorsais · Ombro posterior |
| Caminho do cotovelo: intermediário + Direção da puxada: ao quadril | **Dorsais** · Romboides | Bíceps · Braquial · Braquiorradial · Ombro posterior · Trapézio médio e inferior |
| Caminho do cotovelo: aberto + Direção da puxada: ao peito | **Romboides** · Ombro posterior · Trapézio médio e inferior | Bíceps · Braquial · Braquiorradial · Dorsais |
| Caminho do cotovelo: aberto + Direção da puxada: ao rosto | **Ombro posterior** · Romboides · Trapézio médio e inferior | Bíceps · Braquial · Braquiorradial · Dorsais |
| *Em qualquer linha acima:* Inclinação do tronco: inclinado ou horizontal + Apoio do corpo: sem apoio | — | + Lombar |

*Cavalinho (Barra)*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Romboides** · Dorsais | Bíceps · Braquial · Braquiorradial · Lombar · Ombro posterior · Trapézio médio e inferior |
| Abertura da pegada: aberta<br>Caminho do cotovelo: aberto<br>Direção da puxada: ao peito ou ao rosto | **Romboides** · Trapézio médio e inferior | Bíceps · Braquial · Braquiorradial · Dorsais · Lombar · Ombro posterior |
| Orientação da pegada: semissupinada ou supinada<br>Caminho do cotovelo: rente ao corpo<br>Direção da puxada: ao quadril<br>Abertura da pegada: fechada + Orientação da pegada: neutra | **Dorsais** | Bíceps · Braquial · Braquiorradial · Lombar · Ombro posterior · Romboides · Trapézio médio e inferior |
| Caminho do cotovelo: intermediário + Direção da puxada: ao quadril | **Dorsais** · Romboides | Bíceps · Braquial · Braquiorradial · Lombar · Ombro posterior · Trapézio médio e inferior |
| Caminho do cotovelo: aberto + Direção da puxada: ao peito | **Romboides** · Ombro posterior · Trapézio médio e inferior | Bíceps · Braquial · Braquiorradial · Dorsais · Lombar |
| Caminho do cotovelo: aberto + Direção da puxada: ao rosto | **Ombro posterior** · Romboides · Trapézio médio e inferior | Bíceps · Braquial · Braquiorradial · Dorsais · Lombar |
| *Em qualquer linha acima:* Apoio do corpo: costas apoiadas, mão apoiada ou mão e joelho apoiados | — | sai Lombar |

*Cavalinho (Landmine (barra ancorada))*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Romboides** · Dorsais | Bíceps · Braquial · Braquiorradial · Lombar · Ombro posterior · Trapézio médio e inferior |
| Abertura da pegada: aberta<br>Caminho do cotovelo: aberto<br>Direção da puxada: ao peito ou ao rosto | **Romboides** · Trapézio médio e inferior | Bíceps · Braquial · Braquiorradial · Dorsais · Lombar · Ombro posterior |
| Orientação da pegada: semissupinada ou supinada<br>Pegador: triângulo<br>Caminho do cotovelo: rente ao corpo<br>Direção da puxada: ao quadril<br>Abertura da pegada: fechada + Orientação da pegada: neutra | **Dorsais** | Bíceps · Braquial · Braquiorradial · Lombar · Ombro posterior · Romboides · Trapézio médio e inferior |
| Caminho do cotovelo: intermediário + Direção da puxada: ao quadril | **Dorsais** · Romboides | Bíceps · Braquial · Braquiorradial · Lombar · Ombro posterior · Trapézio médio e inferior |
| Caminho do cotovelo: aberto + Direção da puxada: ao peito | **Romboides** · Ombro posterior · Trapézio médio e inferior | Bíceps · Braquial · Braquiorradial · Dorsais · Lombar |
| Caminho do cotovelo: aberto + Direção da puxada: ao rosto | **Ombro posterior** · Romboides · Trapézio médio e inferior | Bíceps · Braquial · Braquiorradial · Dorsais · Lombar |
| *Em qualquer linha acima:* Apoio do corpo: costas apoiadas, mão apoiada ou mão e joelho apoiados | — | sai Lombar |

*Cavalinho com apoio*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Romboides** · Trapézio médio e inferior | Bíceps · Braquial · Braquiorradial · Dorsais · Ombro posterior |
| Orientação da pegada: semissupinada ou supinada<br>Pegador: triângulo<br>Caminho do cotovelo: rente ao corpo<br>Direção da puxada: ao quadril<br>Abertura da pegada: fechada + Orientação da pegada: neutra | **Dorsais** | Bíceps · Braquial · Braquiorradial · Ombro posterior · Romboides · Trapézio médio e inferior |
| Caminho do cotovelo: intermediário<br>Direção da puxada: ao abdômen | **Romboides** · Dorsais | Bíceps · Braquial · Braquiorradial · Ombro posterior · Trapézio médio e inferior |
| Caminho do cotovelo: intermediário + Direção da puxada: ao quadril | **Dorsais** · Romboides | Bíceps · Braquial · Braquiorradial · Ombro posterior · Trapézio médio e inferior |
| Caminho do cotovelo: aberto + Direção da puxada: ao peito | **Romboides** · Ombro posterior · Trapézio médio e inferior | Bíceps · Braquial · Braquiorradial · Dorsais |
| Caminho do cotovelo: aberto + Direção da puxada: ao rosto | **Ombro posterior** · Romboides · Trapézio médio e inferior | Bíceps · Braquial · Braquiorradial · Dorsais |

*Apoiada no banco · Invertida*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Romboides** · Dorsais | Bíceps · Braquial · Braquiorradial · Ombro posterior · Trapézio médio e inferior |
| Abertura da pegada: aberta<br>Caminho do cotovelo: aberto<br>Direção da puxada: ao peito ou ao rosto | **Romboides** · Trapézio médio e inferior | Bíceps · Braquial · Braquiorradial · Dorsais · Ombro posterior |
| Orientação da pegada: semissupinada ou supinada<br>Caminho do cotovelo: rente ao corpo<br>Direção da puxada: ao quadril<br>Abertura da pegada: fechada + Orientação da pegada: neutra | **Dorsais** | Bíceps · Braquial · Braquiorradial · Ombro posterior · Romboides · Trapézio médio e inferior |
| Caminho do cotovelo: intermediário + Direção da puxada: ao quadril | **Dorsais** · Romboides | Bíceps · Braquial · Braquiorradial · Ombro posterior · Trapézio médio e inferior |
| Caminho do cotovelo: aberto + Direção da puxada: ao peito | **Romboides** · Ombro posterior · Trapézio médio e inferior | Bíceps · Braquial · Braquiorradial · Dorsais |
| Caminho do cotovelo: aberto + Direção da puxada: ao rosto | **Ombro posterior** · Romboides · Trapézio médio e inferior | Bíceps · Braquial · Braquiorradial · Dorsais |

*Sentada*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Romboides** · Dorsais | Bíceps · Braquial · Braquiorradial · Ombro posterior · Trapézio médio e inferior |
| Abertura da pegada: aberta<br>Caminho do cotovelo: aberto<br>Direção da puxada: ao peito ou ao rosto | **Romboides** · Trapézio médio e inferior | Bíceps · Braquial · Braquiorradial · Dorsais · Ombro posterior |
| Orientação da pegada: semissupinada ou supinada<br>Pegador: triângulo<br>Caminho do cotovelo: rente ao corpo<br>Direção da puxada: ao quadril<br>Abertura da pegada: fechada + Orientação da pegada: neutra | **Dorsais** | Bíceps · Braquial · Braquiorradial · Ombro posterior · Romboides · Trapézio médio e inferior |
| Caminho do cotovelo: intermediário + Direção da puxada: ao quadril | **Dorsais** · Romboides | Bíceps · Braquial · Braquiorradial · Ombro posterior · Trapézio médio e inferior |
| Caminho do cotovelo: aberto + Direção da puxada: ao peito | **Romboides** · Ombro posterior · Trapézio médio e inferior | Bíceps · Braquial · Braquiorradial · Dorsais |
| Caminho do cotovelo: aberto + Direção da puxada: ao rosto | **Ombro posterior** · Romboides · Trapézio médio e inferior | Bíceps · Braquial · Braquiorradial · Dorsais |
| *Em qualquer linha acima:* Inclinação do tronco: inclinado ou horizontal + Apoio do corpo: sem apoio | — | + Lombar |

**Por quê**

| Regra | Quando | Efeito | Motivo mostrado no app | Ordem | Confiança | Evidência |
| --- | --- | --- | --- | --- | --- | --- |
| `REMADA` | Todos os tipos | **Romboides 1**, principal; Dorsais 1; Bíceps 0,5; Braquial 0,5; Braquiorradial 0,5; Ombro posterior 0,5; Trapézio médio e inferior 0,5 | Sem saber o caminho do cotovelo, a remada conta para dorsal e romboides por igual. | perfil 0 | Média | ROW_EMG_01, PULL_03 |
| `REMADA_JUNTO` | Alta (costas) · Baixa · Serrote | **Dorsais 1**, principal; Bíceps 0,5; Braquial 0,5; Braquiorradial 0,5; Ombro posterior 0,5; Romboides 0,5; Trapézio médio e inferior 0,5 | Nesta remada, o cotovelo costuma passar perto do corpo, o que favorece o dorsal. | perfil 1 | Média | ROW_EMG_01, PULL_03 |
| `REMADA_COM_APOIO_ABERTA` | Cavalinho com apoio | **Romboides 1**, principal; Trapézio médio e inferior 1; Bíceps 0,5; Braquial 0,5; Braquiorradial 0,5; Dorsais 0,5; Ombro posterior 0,5 | Com o peito apoiado e os pegadores afastados, o meio das costas trabalha mais. | perfil 1 | Média | ROW_EMG_01 |
| `REMADA_SEM_APOIO` | Cavalinho · Curvada · Pendlay | **Romboides 1**, principal; Dorsais 1; Bíceps 0,5; Braquial 0,5; Braquiorradial 0,5; Lombar 0,5; Ombro posterior 0,5; Trapézio médio e inferior 0,5 | Sem apoio, a lombar segura o tronco enquanto dorsal e romboides puxam. | perfil 1 | Média | ROW_EMG_01, ANATOMY |
| `REMADA_SUPINADA` | Orientação da pegada: semissupinada ou supinada | **Dorsais 1**, principal; Ombro posterior 0,5; Romboides 0,5; Trapézio médio e inferior 0,5 | Com a palma para cima, o cotovelo tende a passar perto do corpo. Informe o caminho para confirmar. | 20 | Baixa | ANATOMY |
| `REMADA_FECHADA_NEUTRA` | Abertura da pegada: fechada **ou** Pegador: triângulo + Orientação da pegada: neutra **ou** Pegador: triângulo | **Dorsais 1**, principal; Ombro posterior 0,5; Romboides 0,5; Trapézio médio e inferior 0,5 | Com pegada fechada e neutra, como no triângulo, o cotovelo passa rente ao corpo: o dorsal é o principal. | 21 | Baixa | ROW_EMG_01 |
| `REMADA_MAO_ABERTA` | Abertura da pegada: aberta | **Romboides 1**, principal; Trapézio médio e inferior 1; Dorsais 0,5; Ombro posterior 0,5 | Com as mãos afastadas, o cotovelo costuma abrir. Informe o caminho para confirmar. | 22 | Baixa | ROW_EMG_01 |
| `REMADA_AO_QUADRIL` | Direção da puxada: ao quadril | **Dorsais 1**, principal; Ombro posterior 0,5; Romboides 0,5; Trapézio médio e inferior 0,5 | Puxar ao quadril leva o braço para trás junto ao corpo: é ação do dorsal. | 25 | Média | ANATOMY |
| `REMADA_AO_ABDOMEN` | Direção da puxada: ao abdômen | **Romboides 1**, principal; Dorsais 1; Ombro posterior 0,5; Trapézio médio e inferior 0,5 | Puxar ao abdômen divide o trabalho entre dorsal e romboides. | 25 | Baixa | ANATOMY |
| `REMADA_AO_PEITO` | Direção da puxada: ao peito ou ao rosto | **Romboides 1**, principal; Trapézio médio e inferior 1; Dorsais 0,5; Ombro posterior 0,5 | Puxar ao peito ou ao rosto abre o cotovelo e leva o trabalho ao meio das costas. | 25 | Média | ANATOMY |
| `REMADA_FECHADA_ABDOMEN` | Abertura da pegada: fechada **ou** Pegador: triângulo + Orientação da pegada: neutra **ou** Pegador: triângulo + Direção da puxada: ao abdômen | **Dorsais 1**, principal; Ombro posterior 0,5; Romboides 0,5; Trapézio médio e inferior 0,5 | Com pegada fechada e neutra, puxar ao abdômen mantém o cotovelo rente ao corpo: o dorsal é o principal. | 26 | Baixa | ROW_EMG_01 |
| `REMADA_RENTE` | Caminho do cotovelo: rente ao corpo | **Dorsais 1**, principal; Ombro posterior 0,5; Romboides 0,5; Trapézio médio e inferior 0,5 | Cotovelo rente ao corpo: o dorsal é o principal, seja qual for a posição da mão. | 30 | Média | ROW_EMG_01 |
| `REMADA_MEIO` | Caminho do cotovelo: intermediário | **Romboides 1**, principal; Dorsais 1; Ombro posterior 0,5; Trapézio médio e inferior 0,5 | Cotovelo a meio caminho: dorsal e romboides trabalham por igual. | 30 | Baixa | ROW_EMG_01 |
| `REMADA_ABERTA` | Caminho do cotovelo: aberto | **Romboides 1**, principal; Trapézio médio e inferior 1; Dorsais 0,5; Ombro posterior 0,5 | Cotovelo aberto: romboides e trapézio médio trabalham direto e o dorsal só ajuda. | 30 | Média | ROW_EMG_01 |
| `REMADA_TRONCO_SOLTO` | Apoio do corpo: sem apoio + Inclinação do tronco: inclinado ou horizontal | Lombar 0,5 | Inclinado e sem apoio, a lombar segura o tronco. | 30 | Média | ANATOMY |
| `REMADA_MEIO_QUADRIL` | Caminho do cotovelo: intermediário + Direção da puxada: ao quadril | **Dorsais 1**, principal; Romboides 1 | Terminando no quadril, o dorsal passa a ser o principal. | 35 | Baixa | ANATOMY |
| `REMADA_POSTERIOR` | Caminho do cotovelo: aberto + Direção da puxada: ao rosto | **Ombro posterior 1**, principal | Aberta e ao rosto, a remada move o braço para o lado e para trás: o ombro posterior é o principal. | 35 | Baixa | ANATOMY |
| `REMADA_ABERTA_PEITO` | Caminho do cotovelo: aberto + Direção da puxada: ao peito | Ombro posterior 1 | Aberta e ao peito, o ombro posterior também trabalha direto. | 35 | Baixa | ANATOMY |
| `REMADA_TRONCO_APOIADO` | Apoio do corpo: costas apoiadas, mão apoiada, mão e joelho apoiados ou peito apoiado | Lombar sai | Com o tronco apoiado, a lombar deixa de contar. | 40 | Média | ANATOMY |

**As 23 variações prontas do catálogo**

| Nome | Variação | Conta 1 (principal em negrito) | Conta 0,5 | Como o app descreve |
| --- | --- | --- | --- | --- |
| Remada curvada com barra | Curvada · Pronada · Barra | **Romboides** · Dorsais | Bíceps · Braquial · Braquiorradial · Lombar · Ombro posterior · Trapézio médio e inferior | Com o tronco inclinado e coluna neutra, puxe a barra até o abdômen. |
| Remada baixa na polia | Baixa · Triângulo · Polia | **Dorsais** | Bíceps · Braquial · Braquiorradial · Ombro posterior · Romboides · Trapézio médio e inferior | Sentado, puxe o triângulo até o abdômen mantendo o tronco estável. |
| Remada unilateral com halter | Serrote · Um halter · Unilateral | **Dorsais** | Bíceps · Braquial · Braquiorradial · Ombro posterior · Romboides · Trapézio médio e inferior | Com um joelho e uma mão no banco, puxe o halter até o quadril. |
| Remada cavalinho | Cavalinho · Barra | **Romboides** · Dorsais | Bíceps · Braquial · Braquiorradial · Lombar · Ombro posterior · Trapézio médio e inferior | Com o tronco inclinado sobre a barra T, puxe a pegada até o peito. |
| Remada curvada com barra supinada | Curvada · Supinada · Barra | **Dorsais** | Bíceps · Braquial · Braquiorradial · Lombar · Ombro posterior · Romboides · Trapézio médio e inferior | Puxe a resistência para o tronco conduzindo os cotovelos para trás, depois retorne. |
| Remada Pendlay | Pendlay · Barra | **Romboides** · Dorsais | Bíceps · Braquial · Braquiorradial · Lombar · Ombro posterior · Trapézio médio e inferior | Puxe a resistência para o tronco conduzindo os cotovelos para trás, depois retorne. |
| Remada curvada com halteres | Curvada · Pronada · Dois halteres | **Romboides** · Dorsais | Bíceps · Braquial · Braquiorradial · Lombar · Ombro posterior · Trapézio médio e inferior | Puxe a resistência para o tronco conduzindo os cotovelos para trás, depois retorne. |
| Remada com halteres no banco inclinado | Apoiada no banco · Dois halteres | **Romboides** · Dorsais | Bíceps · Braquial · Braquiorradial · Ombro posterior · Trapézio médio e inferior | Puxe a resistência para o tronco conduzindo os cotovelos para trás, depois retorne. |
| Remada baixa com pegada aberta na polia | Baixa · Aberta · Polia | **Romboides** · Trapézio médio e inferior | Bíceps · Braquial · Braquiorradial · Dorsais · Ombro posterior | Puxe a resistência para o tronco conduzindo os cotovelos para trás, depois retorne. |
| Remada baixa supinada na polia | Baixa · Supinada · Polia | **Dorsais** | Bíceps · Braquial · Braquiorradial · Ombro posterior · Romboides · Trapézio médio e inferior | Puxe a resistência para o tronco conduzindo os cotovelos para trás, depois retorne. |
| Remada baixa unilateral na polia | Baixa · Polia · Unilateral | **Dorsais** | Bíceps · Braquial · Braquiorradial · Ombro posterior · Romboides · Trapézio médio e inferior | Puxe a resistência para o tronco conduzindo os cotovelos para trás, depois retorne. |
| Remada sentada na máquina | Sentada · Pronada · Máquina | **Romboides** · Dorsais | Bíceps · Braquial · Braquiorradial · Ombro posterior · Trapézio médio e inferior | Puxe a resistência para o tronco conduzindo os cotovelos para trás, depois retorne. |
| Remada unilateral na máquina | Sentada · Pronada · Máquina · Unilateral | **Romboides** · Dorsais | Bíceps · Braquial · Braquiorradial · Ombro posterior · Trapézio médio e inferior | Puxe a resistência para o tronco conduzindo os cotovelos para trás, depois retorne. |
| Remada alta na máquina | Alta (costas) · Máquina | **Dorsais** | Bíceps · Braquial · Braquiorradial · Ombro posterior · Romboides · Trapézio médio e inferior | Puxe a resistência para o tronco conduzindo os cotovelos para trás, depois retorne. |
| Remada alta unilateral na máquina | Alta (costas) · Máquina · Unilateral | **Dorsais** | Bíceps · Braquial · Braquiorradial · Ombro posterior · Romboides · Trapézio médio e inferior | Puxe a resistência para o tronco conduzindo os cotovelos para trás, depois retorne. |
| Remada cavalinho com apoio de peito | Cavalinho com apoio · Máquina | **Romboides** · Trapézio médio e inferior | Bíceps · Braquial · Braquiorradial · Dorsais · Ombro posterior | Puxe a resistência para o tronco conduzindo os cotovelos para trás, depois retorne. |
| Remada curvada no Smith | Curvada · Pronada · Smith | **Romboides** · Dorsais | Bíceps · Braquial · Braquiorradial · Lombar · Ombro posterior · Trapézio médio e inferior | Puxe a resistência para o tronco conduzindo os cotovelos para trás, depois retorne. |
| Remada invertida na barra | Invertida · Peso corporal | **Romboides** · Dorsais | Bíceps · Braquial · Braquiorradial · Ombro posterior · Trapézio médio e inferior | Puxe a resistência para o tronco conduzindo os cotovelos para trás, depois retorne. |
| Remada sentada na máquina com pegada neutra | Sentada · Neutra · Cotovelo rente · Máquina | **Dorsais** | Bíceps · Braquial · Braquiorradial · Ombro posterior · Romboides · Trapézio médio e inferior | Com o peito no apoio e as palmas voltadas uma para a outra, puxe levando os cotovelos para trás, junto ao corpo. |
| Remada sentada na máquina com pegada aberta | Sentada · Aberta · Cotovelo aberto · Máquina | **Romboides** · Trapézio médio e inferior | Bíceps · Braquial · Braquiorradial · Dorsais · Ombro posterior | Com o peito no apoio e as palmas voltadas para baixo, puxe com os cotovelos afastados do corpo. |
| Remada invertida em argolas ou fita | Invertida · Argolas ou fita de suspensão | **Romboides** · Dorsais | Bíceps · Braquial · Braquiorradial · Ombro posterior · Trapézio médio e inferior | Com o corpo reto e os calcanhares no chão, puxe o peito até as mãos. |
| Remada aberta com halteres no banco inclinado | Apoiada no banco · Cotovelo aberto · Puxando ao peito · Dois halteres | **Romboides** · Ombro posterior · Trapézio médio e inferior | Bíceps · Braquial · Braquiorradial · Dorsais | Com o peito no banco, puxe os halteres com os cotovelos abertos, na altura do peito. |
| Remada cavalinho no landmine | Cavalinho · Landmine (barra ancorada) | **Romboides** · Dorsais | Bíceps · Braquial · Braquiorradial · Lombar · Ombro posterior · Trapézio médio e inferior | Com o tronco inclinado, puxe a ponta da barra ancorada até o abdômen. |

### Remada alta

**Grupo:** Ombros · **Composto** · **Também encontrado como:** Upright row, Remada alta para ombros, Remada vertical

**O que dá para escolher**

| Tipo | Equipamentos comuns | Execução |
| --- | --- | --- |
| Tradicional | Barra · Dois halteres · Polia | Bilateral |

| Característica | Onde aparece | Opções (em negrito, as que mudam a participação) |
| --- | --- | --- |
| Abertura da pegada | À vista | Fechada · Média · Aberta |
| Pegador | À vista | Argola · Barra longa angulada · Barra longa reta · Barra multipegadas · Barra neutra aberta · Barra reta · Barra V · Barra W · Braçadeira · Corda · Par de manoplas · Triângulo |
| Orientação da pegada | Mais características | Pronada · Semipronada · Neutra · Semissupinada · Supinada · Gira durante o movimento |
| Forma de segurar | Mais características | Com o polegar em volta · Com straps · Gancho, sobre o polegar · Sem o polegar |
| Posição do corpo | Mais características | Ajoelhado · De bruços · Deitado · De lado · Em pé · Meio ajoelhado · Quatro apoios · Sentado · Suspenso |
| Altura da polia | Mais características | Baixa · Na altura da mão · Média · Na altura do peito · Na altura do rosto · Alta |
| Amplitude | Mais características | Completa · Parado (isometria) · Parcial, músculo alongado · Parcial, músculo encurtado · Parcial, no meio |

**Como a participação fica**

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Ombro lateral** | Trapézio superior |

**Por quê**

| Regra | Quando | Efeito | Motivo mostrado no app | Ordem | Confiança | Evidência |
| --- | --- | --- | --- | --- | --- | --- |
| `REMADA_ALTA` | Todos os tipos | **Ombro lateral 1**, principal; Trapézio superior 0,5 | Subir os cotovelos pela lateral é ação do ombro; o trapézio superior completa a subida. | perfil 0 | Média | ANATOMY |

**As 3 variações prontas do catálogo**

| Nome | Variação | Conta 1 (principal em negrito) | Conta 0,5 | Como o app descreve |
| --- | --- | --- | --- | --- |
| Remada alta com barra | Tradicional · Barra | **Ombro lateral** | Trapézio superior | Em pé, puxe a barra junto ao corpo até a altura do peito com os cotovelos acima das mãos. |
| Remada alta com halteres | Tradicional · Dois halteres | **Ombro lateral** | Trapézio superior | Puxe a resistência junto ao tronco elevando os cotovelos lateralmente. |
| Remada alta na polia | Tradicional · Polia | **Ombro lateral** | Trapézio superior | Puxe a resistência junto ao tronco elevando os cotovelos lateralmente. |

### Rosca

**Grupo:** Bíceps · **Isolado** · **Também encontrado como:** Rosca de bíceps, Bicep curl, Bíceps

**O que dá para escolher**

| Tipo | Equipamentos comuns | Execução |
| --- | --- | --- |
| Direta | Barra · Barra W · Dois halteres · Máquina · Polia · Um halter | Bilateral · Unilateral · Alternada |
| Martelo | Dois halteres · Polia | Bilateral · Alternada |
| Inclinada | Dois halteres | Bilateral · Alternada |
| Scott | Barra · Barra W · Dois halteres · Máquina · Um halter | Bilateral · Unilateral |
| Concentrada | Um halter | Unilateral |
| Spider | Dois halteres | Bilateral |
| Inversa | Barra · Barra W · Polia | Bilateral |
| Bayesian | Polia | Unilateral |
| Polia alta | Duas polias | Bilateral |

- **Variação e Onde se combinam.** Direta, Martelo e Inversa são o jeito de fazer; os outros tipos da tabela são o lugar. Qualquer jeito vale em qualquer lugar, como Rosca inversa na polia alta.
- Fora do lugar comum, o jeito é a característica dele (Martelo, orientação da pegada neutra; Inversa, orientação da pegada pronada): na participação, valem as linhas dessa característica no tipo do lugar.

| Característica | Onde aparece | Opções (em negrito, as que mudam a participação) |
| --- | --- | --- |
| Abertura da pegada | À vista | Fechada · Média · Aberta |
| Orientação da pegada | À vista | **Pronada** · **Semipronada** · **Neutra** · Semissupinada · Supinada · Gira durante o movimento |
| Pegador | À vista | Alça de nylon · Apoio almofadado · Argola · Barra longa angulada · Barra longa reta · Barra multipegadas · Barra neutra aberta · Barra reta · Barra V · Barra W · Braçadeira · Corda · Corda simples · Manopla giratória · Manopla individual · Par de manoplas · Pegador fixo da máquina · Triângulo |
| Posição do corpo | À vista | Ajoelhado · De bruços · Deitado · De lado · Em pé · Meio ajoelhado · Quatro apoios · Sentado · Suspenso |
| Forma de segurar | Mais características | Com o polegar em volta · Com straps · Gancho, sobre o polegar · Sem o polegar |
| Posição do braço | Mais características | Aberto para o lado · Acima da cabeça · À frente do tronco · Ao lado do tronco · Atrás do tronco |
| Inclinação do tronco | Mais características | Ereto · Inclinado · Horizontal |
| Ângulo do banco | Mais características | Declinado · 0° · 15° · 30° · 45° · 60° · 75° · 90° |
| Apoio do corpo | Mais características | Antebraço apoiado · Banco Scott · Braço apoiado · Costas apoiadas · Joelho apoiado · Mão apoiada · Mão e joelho apoiados · Peito apoiado · Quadril apoiado · Sem apoio |
| Altura da polia | Mais características | Baixa · Na altura da mão · Média · Na altura do peito · Na altura do rosto · Alta |
| Caminho do cabo | Mais características | À frente do corpo · Atrás do corpo · Cruzando o corpo · Do mesmo lado · Entre as pernas |
| Amplitude | Mais características | Completa · Parado (isometria) · Parcial, músculo alongado · Parcial, músculo encurtado · Parcial, no meio |

**O app pergunta, se não estiver informado:** orientação da pegada.

**Como a participação fica**

*Direta*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Bíceps** · Braquial | Braquiorradial |
| Orientação da pegada: semipronada | **Braquial** | Bíceps · Braquiorradial |

*Martelo*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Braquial** | Bíceps · Braquiorradial |

*Inclinada · Scott · Concentrada · Spider · Bayesian · Polia alta*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Bíceps** · Braquial | Braquiorradial |
| Orientação da pegada: pronada | **Braquiorradial** · Braquial | Bíceps |
| Orientação da pegada: semipronada ou neutra | **Braquial** | Bíceps · Braquiorradial |

*Inversa*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Braquiorradial** · Braquial | Bíceps |

**Por quê**

| Regra | Quando | Efeito | Motivo mostrado no app | Ordem | Confiança | Evidência |
| --- | --- | --- | --- | --- | --- | --- |
| `ROSCA` | Todos os tipos | **Bíceps 1**, principal; Braquial 1; Braquiorradial 0,5 | Dobrar o cotovelo com a palma para cima trabalha o bíceps e, por baixo dele, o braquial. | perfil 0 | Alta | CURL_01, CURL_02 |
| `ROSCA_ORIENTACAO` | Bayesian · Concentrada · Inclinada · Polia alta · Scott · Spider | **Bíceps 1**, principal; Braquial 1; Braquiorradial 0,5 | O apoio ou a posição do braço não isola uma cabeça do bíceps. O que muda a participação é a orientação da mão. | perfil 1 | Alta | CURL_01, CURL_02 |
| `ROSCA_MARTELO` | Martelo | **Braquial 1**, principal; Bíceps 0,5; Braquiorradial 0,5 | Com a mão neutra, o braquial é o principal; bíceps e braquiorradial ajudam. | perfil 1 | Média | CURL_03, CURL_04 |
| `ROSCA_INVERSA` | Inversa | **Braquiorradial 1**, principal; Braquial 1; Bíceps 0,5 | Com a palma para baixo, o bíceps perde força e o braquiorradial assume, junto do braquial. | perfil 1 | Média | CURL_04 |
| `ROSCA_POSICAO` | Posição do braço: aberto para o lado, acima da cabeça, à frente do tronco, ao lado do tronco ou atrás do tronco | Não muda | Braço à frente ou atrás do corpo não isola uma cabeça do bíceps: no estudo, as duas roscas cresceram igual. | 5 | Média | CURL_01 |
| `ROSCA_NEUTRA` | Orientação da pegada: semipronada ou neutra | **Braquial 1**, principal; Bíceps 0,5; Braquiorradial 0,5 | Com a mão neutra, o braquial é o principal; bíceps e braquiorradial ajudam. | 20 | Média | CURL_03, CURL_04 |
| `ROSCA_PRONADA` | Orientação da pegada: pronada | **Braquiorradial 1**, principal; Braquial 1; Bíceps 0,5 | Com a palma para baixo, o bíceps perde força e o braquiorradial assume, junto do braquial. | 20 | Média | CURL_04 |

**As 27 variações prontas do catálogo**

| Nome | Variação | Conta 1 (principal em negrito) | Conta 0,5 | Como o app descreve |
| --- | --- | --- | --- | --- |
| Rosca direta com barra | Direta · Barra | **Bíceps** · Braquial | Braquiorradial | Em pé, flexione os cotovelos levando a barra até os ombros sem balançar o tronco. |
| Rosca alternada com halteres | Direta · Dois halteres · Alternada | **Bíceps** · Braquial | Braquiorradial | Em pé, flexione um braço de cada vez girando a palma para cima durante a subida. |
| Rosca martelo com halteres | Martelo · Dois halteres | **Braquial** | Bíceps · Braquiorradial | Em pé, flexione os cotovelos com as palmas voltadas uma para a outra. |
| Rosca concentrada | Concentrada · Um halter · Unilateral | **Bíceps** · Braquial | Braquiorradial | Sentado, com o cotovelo apoiado na coxa, flexione o braço levando o halter ao ombro. |
| Rosca direta com barra W | Direta · Barra W | **Bíceps** · Braquial | Braquiorradial | Flexione os cotovelos para aproximar a resistência dos ombros mantendo os braços estáveis. |
| Rosca direta com halteres | Direta · Dois halteres | **Bíceps** · Braquial | Braquiorradial | Flexione os cotovelos para aproximar a resistência dos ombros mantendo os braços estáveis. |
| Rosca direta unilateral com halter | Direta · Um halter · Unilateral | **Bíceps** · Braquial | Braquiorradial | Flexione os cotovelos para aproximar a resistência dos ombros mantendo os braços estáveis. |
| Rosca direta na polia baixa | Direta · Polia baixa · Polia | **Bíceps** · Braquial | Braquiorradial | Flexione os cotovelos para aproximar a resistência dos ombros mantendo os braços estáveis. |
| Rosca unilateral na polia baixa | Direta · Polia baixa · Polia · Unilateral | **Bíceps** · Braquial | Braquiorradial | Flexione os cotovelos para aproximar a resistência dos ombros mantendo os braços estáveis. |
| Rosca bíceps na polia alta | Polia alta · Duas polias | **Bíceps** · Braquial | Braquiorradial | Flexione os cotovelos para aproximar a resistência dos ombros mantendo os braços estáveis. |
| Rosca Bayesian na polia | Bayesian · Polia · Unilateral | **Bíceps** · Braquial | Braquiorradial | Flexione os cotovelos para aproximar a resistência dos ombros mantendo os braços estáveis. |
| Rosca inclinada com halteres | Inclinada · Dois halteres | **Bíceps** · Braquial | Braquiorradial | Flexione os cotovelos para aproximar a resistência dos ombros mantendo os braços estáveis. |
| Rosca inclinada alternada com halteres | Inclinada · Dois halteres · Alternada | **Bíceps** · Braquial | Braquiorradial | Flexione os cotovelos para aproximar a resistência dos ombros mantendo os braços estáveis. |
| Rosca martelo alternada com halteres | Martelo · Dois halteres · Alternada | **Braquial** | Bíceps · Braquiorradial | Flexione os cotovelos para aproximar a resistência dos ombros mantendo os braços estáveis. |
| Rosca martelo com corda na polia | Martelo · Corda · Polia | **Braquial** | Bíceps · Braquiorradial | Flexione os cotovelos para aproximar a resistência dos ombros mantendo os braços estáveis. |
| Rosca Scott com barra W | Scott · Supinada · Barra W | **Bíceps** · Braquial | Braquiorradial | Flexione os cotovelos para aproximar a resistência dos ombros mantendo os braços estáveis. |
| Rosca Scott unilateral com halter | Scott · Supinada · Um halter · Unilateral | **Bíceps** · Braquial | Braquiorradial | Flexione os cotovelos para aproximar a resistência dos ombros mantendo os braços estáveis. |
| Rosca Scott na máquina | Scott · Supinada · Máquina | **Bíceps** · Braquial | Braquiorradial | Flexione os cotovelos para aproximar a resistência dos ombros mantendo os braços estáveis. |
| Rosca spider com halteres | Spider · Dois halteres | **Bíceps** · Braquial | Braquiorradial | Flexione os cotovelos para aproximar a resistência dos ombros mantendo os braços estáveis. |
| Rosca inversa com barra | Inversa · Barra | **Braquiorradial** · Braquial | Bíceps | Flexione os cotovelos para aproximar a resistência dos ombros mantendo os braços estáveis. |
| Rosca inversa na polia | Inversa · Polia | **Braquiorradial** · Braquial | Bíceps | Flexione os cotovelos para aproximar a resistência dos ombros mantendo os braços estáveis. |
| Rosca de bíceps na máquina | Direta · Máquina | **Bíceps** · Braquial | Braquiorradial | Flexione os cotovelos para aproximar a resistência dos ombros mantendo os braços estáveis. |
| Rosca martelo Scott unilateral com halter | Scott · Neutra · Um halter · Unilateral | **Braquial** | Bíceps · Braquiorradial | Com o braço apoiado no banco Scott e a palma voltada para dentro, flexione o cotovelo sem tirar o braço do apoio. |
| Rosca Scott com barra | Scott · Supinada · Barra | **Bíceps** · Braquial | Braquiorradial | Com os braços apoiados no banco Scott, flexione os cotovelos com a barra e desça até quase estender. |
| Rosca inversa com barra W | Inversa · Barra W | **Braquiorradial** · Braquial | Bíceps | Com as palmas voltadas para baixo na barra W, flexione os cotovelos sem mover os braços e desça devagar. |
| Rosca inclinada com halteres e pegada neutra | Inclinada · Neutra · Dois halteres | **Braquial** | Bíceps · Braquiorradial | No banco inclinado, dobre os cotovelos com as palmas voltadas uma para a outra. |
| Rosca martelo Scott com halteres | Scott · Neutra · Dois halteres | **Braquial** | Bíceps · Braquiorradial | Com os braços apoiados no banco Scott e as palmas voltadas uma para a outra, flexione os cotovelos e desça os halteres até quase estender. |

### Rotação de ombro

**Grupo:** Ombros · **Isolado** · **Também encontrado como:** Manguito, Manguito rotador, Rotadores

**O que dá para escolher**

| Tipo | Equipamentos comuns | Execução |
| --- | --- | --- |
| Externa | Elástico · Polia | Unilateral |
| Interna | Elástico · Polia | Unilateral |
| Externa deitado | Um halter | Unilateral |

| Característica | Onde aparece | Opções (em negrito, as que mudam a participação) |
| --- | --- | --- |
| Posição do braço | À vista | Aberto para o lado · Acima da cabeça · À frente do tronco · Ao lado do tronco · Atrás do tronco |
| Pegador | Mais características | Alça de nylon · Argola · Barra reta · Braçadeira · Corda · Corda simples · Manopla giratória · Manopla individual |
| Posição do corpo | Mais características | Ajoelhado · De bruços · Deitado · De lado · Em pé · Meio ajoelhado · Quatro apoios · Sentado · Suspenso |
| Apoio do corpo | Mais características | Antebraço apoiado · Banco Scott · Braço apoiado · Costas apoiadas · Joelho apoiado · Mão apoiada · Mão e joelho apoiados · Peito apoiado · Quadril apoiado · Sem apoio |
| Altura da polia | Mais características | Baixa · Na altura da mão · Média · Na altura do peito · Na altura do rosto · Alta |
| Amplitude | Mais características | Completa · Parado (isometria) · Parcial, músculo alongado · Parcial, músculo encurtado · Parcial, no meio |

**Como a participação fica**

*Externa · Externa deitado*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Rotadores externos do ombro** | — |

*Interna*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Subescapular** | — |

**Por quê**

| Regra | Quando | Efeito | Motivo mostrado no app | Ordem | Confiança | Evidência |
| --- | --- | --- | --- | --- | --- | --- |
| `ROTACAO_EXTERNA` | Todos os tipos | **Rotadores externos do ombro 1**, principal | Girar o braço para fora é ação do infraespinal e do redondo menor, não do deltoide. | perfil 0 | Alta | ANATOMY |
| `ROTACAO_INTERNA` | Interna | **Subescapular 1**, principal | Girar o braço para dentro é ação do subescapular, não do deltoide. | perfil 1 | Alta | ANATOMY |

**As 5 variações prontas do catálogo**

| Nome | Variação | Conta 1 (principal em negrito) | Conta 0,5 | Como o app descreve |
| --- | --- | --- | --- | --- |
| Rotação externa de ombro na polia | Externa · Polia · Unilateral | **Rotadores externos do ombro** | — | Gire o braço no ombro contra a resistência mantendo o cotovelo estável. |
| Rotação interna de ombro na polia | Interna · Polia · Unilateral | **Subescapular** | — | Gire o braço no ombro contra a resistência mantendo o cotovelo estável. |
| Rotação externa de ombro com elástico | Externa · Elástico · Unilateral | **Rotadores externos do ombro** | — | Gire o braço no ombro contra a resistência mantendo o cotovelo estável. |
| Rotação interna de ombro com elástico | Interna · Elástico · Unilateral | **Subescapular** | — | Gire o braço no ombro contra a resistência mantendo o cotovelo estável. |
| Rotação externa de ombro deitado com halter | Externa deitado · Um halter · Unilateral | **Rotadores externos do ombro** | — | Gire o braço no ombro contra a resistência mantendo o cotovelo estável. |

### Subida no banco

**Grupo:** Quadríceps · **Composto** · **Também encontrado como:** Step up

**O que dá para escolher**

| Tipo | Equipamentos comuns | Execução |
| --- | --- | --- |
| Tradicional | Dois halteres · Peso corporal | Unilateral |

| Característica | Onde aparece | Opções (em negrito, as que mudam a participação) |
| --- | --- | --- |
| Inclinação do tronco | À vista | Ereto · **Inclinado** · **Horizontal** |
| Apoio do corpo | Mais características | Antebraço apoiado · Banco Scott · Braço apoiado · Costas apoiadas · Joelho apoiado · Mão apoiada · Mão e joelho apoiados · Peito apoiado · Quadril apoiado · Sem apoio |
| Posição da carga | Mais características | Acima da cabeça · À frente · Ao lado do corpo · Atrás do corpo · Nas costas, barra alta · Nas costas, barra baixa · No lado oposto · No lado que trabalha · No quadril |
| Amplitude | Mais características | Completa · Parado (isometria) · Parcial, músculo alongado · Parcial, músculo encurtado · Parcial, no meio |
| Ajuda | Mais características | Da máquina · De outra pessoa · Do elástico |

**O app pergunta, se não estiver informado:** inclinação do tronco.

**Como a participação fica**

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo |
| Inclinação do tronco: inclinado ou horizontal | **Glúteo máximo** · Vastos | Adutor magno · Glúteo médio e mínimo |

**Por quê**

| Regra | Quando | Efeito | Motivo mostrado no app | Ordem | Confiança | Evidência |
| --- | --- | --- | --- | --- | --- | --- |
| `SUBIDA` | Todos os tipos | **Vastos 1**, principal; Glúteo máximo 1; Adutor magno 0,5; Glúteo médio e mínimo 0,5 | Subir com uma perna usa vastos e glúteo direto; o glúteo médio segura o quadril. | perfil 0 | Média | GLUTE_03, ANATOMY |
| `SUBIDA_INCLINADA` | Inclinação do tronco: inclinado ou horizontal | **Glúteo máximo 1**, principal | Com o tronco inclinado à frente, o quadril trabalha mais: o glúteo é o principal. | 20 | Média | ANATOMY |

**As 2 variações prontas do catálogo**

| Nome | Variação | Conta 1 (principal em negrito) | Conta 0,5 | Como o app descreve |
| --- | --- | --- | --- | --- |
| Subida no banco com peso corporal | Tradicional · Peso corporal · Unilateral | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo | Apoie um pé na plataforma, eleve o corpo pela perna de apoio e desça com controle. |
| Subida no banco com halteres | Tradicional · Dois halteres · Unilateral | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo | Apoie um pé na plataforma, eleve o corpo pela perna de apoio e desça com controle. |

### Supino

**Grupo:** Peito · **Composto** · **Também encontrado como:** Bench press

**O que dá para escolher**

| Tipo | Equipamentos comuns | Execução |
| --- | --- | --- |
| Reto | Barra · Barra multipegadas · Dois halteres · Smith | Bilateral |
| Inclinado | Barra · Dois halteres · Máquina · Smith | Bilateral |
| Declinado | Barra · Dois halteres · Máquina | Bilateral |
| Vertical | Máquina | Bilateral · Unilateral |
| Convergente | Máquina | Bilateral |

| Característica | Onde aparece | Opções (em negrito, as que mudam a participação) |
| --- | --- | --- |
| Abertura da pegada | À vista | **Fechada** · Média · Aberta |
| Orientação da pegada | À vista | Pronada · Semipronada · Neutra · Semissupinada · Supinada · Gira durante o movimento |
| Ângulo do banco | À vista | Declinado · 0° · 15° · 30° · 45° · **60°** · **75°** · **90°** |
| Pegador | Mais características | Alça de nylon · Apoio almofadado · Argola · Barra longa angulada · Barra longa reta · Barra multipegadas · Barra neutra aberta · Barra reta · Barra V · Barra W · Braçadeira · Corda · Corda simples · Manopla giratória · Manopla individual · Par de manoplas · Pegador fixo da máquina · Triângulo |
| Forma de segurar | Mais características | Com o polegar em volta · Com straps · Gancho, sobre o polegar · Sem o polegar |
| Caminho do cotovelo | Mais características | Rente ao corpo · Intermediário · Aberto |
| Posição do corpo | Mais características | Ajoelhado · De bruços · Deitado · De lado · Em pé · Meio ajoelhado · Quatro apoios · Sentado · Suspenso |
| Escápulas | Mais características | Livres · Paradas · Vão e voltam até o fim |
| Trajeto da máquina | Mais características | Convergente · Divergente · Reto |
| Amplitude | Mais características | Completa · Parado (isometria) · Parcial, músculo alongado · Parcial, músculo encurtado · Parcial, no meio |
| Ajuda | Mais características | Da máquina · De outra pessoa · Do elástico |

**O app pergunta, se não estiver informado:** ângulo do banco.

**Como a participação fica**

*Reto*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial |
| Abertura da pegada: fechada | **Tríceps, lateral e medial** · Peito médio e inferior | Ombro anterior · Peito superior |

*Inclinado*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Peito superior** | Ombro anterior · Peito médio e inferior · Tríceps, lateral e medial |
| Ângulo do banco: 60° | **Ombro anterior** · Peito superior | Tríceps, lateral e medial |
| Ângulo do banco: 75° ou 90° | **Ombro anterior** | Peito superior · Tríceps, lateral e medial |
| *Em qualquer linha acima:* Abertura da pegada: fechada | + Tríceps, lateral e medial | — |

*Declinado*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Peito médio e inferior** | Ombro anterior · Tríceps, lateral e medial |
| Abertura da pegada: fechada | **Tríceps, lateral e medial** · Peito médio e inferior | Ombro anterior |

*Vertical*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial |
| *Em qualquer linha acima:* Abertura da pegada: fechada | + Tríceps, lateral e medial | — |

*Convergente*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial |
| Ângulo do banco: 60° | **Ombro anterior** · Peito superior | Tríceps, lateral e medial |
| Ângulo do banco: 75° ou 90° | **Ombro anterior** | Peito superior · Tríceps, lateral e medial |
| *Em qualquer linha acima:* Abertura da pegada: fechada | + Tríceps, lateral e medial | — |

**Por quê**

| Regra | Quando | Efeito | Motivo mostrado no app | Ordem | Confiança | Evidência |
| --- | --- | --- | --- | --- | --- | --- |
| `SUPINO` | Todos os tipos | **Peito médio e inferior 1**, principal; Ombro anterior 0,5; Peito superior 0,5; Tríceps, lateral e medial 0,5 | Empurrar à frente trabalha o peito inteiro, com ajuda do tríceps e da frente do ombro. | perfil 0 | Alta | PRESS_01, PRESS_02 |
| `SUPINO_INCLINADO` | Inclinado | **Peito superior 1**, principal; Ombro anterior 0,5; Peito médio e inferior 0,5; Tríceps, lateral e medial 0,5 | Com o banco inclinado, o peito superior passa a ser o principal. | perfil 1 | Média | PRESS_01, PRESS_02 |
| `SUPINO_DECLINADO` | Declinado | **Peito médio e inferior 1**, principal; Ombro anterior 0,5; Tríceps, lateral e medial 0,5 | No banco declinado, o esforço fica no peito médio e inferior. | perfil 1 | Média | PRESS_02 |
| `SUPINO_BANCO_45` | Inclinado — Ângulo do banco: 45° | Não muda | A 45°, a frente do ombro trabalha mais que a 30°, mas falta estudo que justifique contar uma série inteira. | 5 | Média | PRESS_01 |
| `SUPINO_BANCO_BAIXO` | Inclinado — Ângulo do banco: 15° ou 30° | Não muda | Entre 15° e 30°, o peito superior trabalha bem sem que o ombro assuma. | 5 | Média | PRESS_01 |
| `SUPINO_PEGADA` | Orientação da pegada: pronada, semipronada ou neutra | Não muda | A orientação da mão muda o conforto do ombro; não há estudo que justifique outra participação. | 5 | Baixa | ANATOMY |
| `SUPINO_FECHADO` | Abertura da pegada: fechada | Tríceps, lateral e medial 1 | Com as mãos próximas, o cotovelo dobra mais e o tríceps passa a trabalhar direto. | 20 | Média | ANATOMY |
| `SUPINO_FECHADO_RETO` | Declinado · Reto — Abertura da pegada: fechada | **Tríceps, lateral e medial 1**, principal | É a versão que se usa para tríceps, por isso ele é o principal; o peito continua direto. | 25 | Média | ANATOMY |
| `SUPINO_BANCO_60` | Ângulo do banco: 60° | **Ombro anterior 1**, principal; Peito superior 1; Peito médio e inferior sai | A 60°, a frente do ombro assume o lugar principal, junto do peito superior. | 30 | Média | PRESS_01 |
| `SUPINO_BANCO_ALTO` | Ângulo do banco: 75° ou 90° | **Ombro anterior 1**, principal; Peito superior 0,5; Peito médio e inferior sai | Com o banco quase reto, o supino vira um desenvolvimento: ombro direto e peito superior indireto. | 30 | Média | PRESS_01 |

**As 18 variações prontas do catálogo**

| Nome | Variação | Conta 1 (principal em negrito) | Conta 0,5 | Como o app descreve |
| --- | --- | --- | --- | --- |
| Supino reto com barra | Reto · Pronada · Barra | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial | Deitado no banco reto, desça a barra até o meio do peito e empurre até estender os cotovelos. |
| Supino reto com halteres | Reto · Pronada · Dois halteres | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial | Deitado no banco reto, desça os halteres ao lado do peito e empurre aproximando-os no alto. |
| Supino inclinado com barra | Inclinado · Pronada · Barra | **Peito superior** | Ombro anterior · Peito médio e inferior · Tríceps, lateral e medial | No banco inclinado a 30–45°, desça a barra até a parte alta do peito e empurre. |
| Supino inclinado com halteres | Inclinado · Pronada · Dois halteres | **Peito superior** | Ombro anterior · Peito médio e inferior · Tríceps, lateral e medial | No banco inclinado a 30–45°, desça os halteres ao lado do peito e empurre para cima. |
| Supino declinado com barra | Declinado · Barra | **Peito médio e inferior** | Ombro anterior · Tríceps, lateral e medial | No banco declinado, desça a barra até a parte baixa do peito e empurre. |
| Supino declinado com halteres | Declinado · Dois halteres | **Peito médio e inferior** | Ombro anterior · Tríceps, lateral e medial | Empurre a resistência à frente do peito e retorne flexionando os cotovelos. |
| Supino vertical na máquina | Vertical · Pronada · Máquina | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial | Empurre a resistência à frente do peito e retorne flexionando os cotovelos. |
| Supino vertical unilateral na máquina | Vertical · Pronada · Máquina · Unilateral | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial | Empurre a resistência à frente do peito e retorne flexionando os cotovelos. |
| Supino convergente na máquina | Convergente · Máquina | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial | Empurre a resistência à frente do peito e retorne flexionando os cotovelos. |
| Supino inclinado na máquina | Inclinado · Pronada · Máquina | **Peito superior** | Ombro anterior · Peito médio e inferior · Tríceps, lateral e medial | Empurre a resistência à frente do peito e retorne flexionando os cotovelos. |
| Supino declinado na máquina | Declinado · Máquina | **Peito médio e inferior** | Ombro anterior · Tríceps, lateral e medial | Empurre a resistência à frente do peito e retorne flexionando os cotovelos. |
| Supino reto no Smith | Reto · Pronada · Smith | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial | Empurre a resistência à frente do peito e retorne flexionando os cotovelos. |
| Supino inclinado no Smith | Inclinado · Pronada · Smith | **Peito superior** | Ombro anterior · Peito médio e inferior · Tríceps, lateral e medial | Empurre a resistência à frente do peito e retorne flexionando os cotovelos. |
| Supino reto com halteres e pegada neutra | Reto · Neutra · Dois halteres | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial | Empurre a resistência à frente do peito e retorne flexionando os cotovelos. |
| Supino reto com barra e pegada fechada | Reto · Fechada · Barra | **Tríceps, lateral e medial** · Peito médio e inferior | Ombro anterior · Peito superior | Empurre a resistência à frente do peito e retorne flexionando os cotovelos. |
| Supino inclinado com halteres e pegada neutra | Inclinado · Neutra · Dois halteres | **Peito superior** | Ombro anterior · Peito médio e inferior · Tríceps, lateral e medial | No banco inclinado, com as palmas voltadas uma para a outra, desça os halteres ao lado do peito e empurre para cima. |
| Supino vertical na máquina com pegada neutra | Vertical · Neutra · Máquina | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial | Sentado, segure os apoios com as palmas voltadas uma para a outra e empurre à frente até quase estender os cotovelos. |
| Supino reto com barra multipegadas | Reto · Neutra · Barra multipegadas | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial | Deitado, desça a barra até perto do peito com as palmas voltadas uma para a outra e empurre de volta. |

### Tibial

**Grupo:** Tibial anterior · **Isolado** · **Também encontrado como:** Dorsiflexão, Tibial anterior, Tibialis raise, Tib bar, Tibialis trainer

**O que dá para escolher**

| Tipo | Equipamentos comuns | Execução |
| --- | --- | --- |
| Na parede | Peso corporal | Bilateral |
| Máquina | Máquina | Bilateral |
| Tib bar | Anilha ou peso extra | Bilateral · Unilateral |
| Sentado | Elástico · Polia | Unilateral |

| Característica | Onde aparece | Opções (em negrito, as que mudam a participação) |
| --- | --- | --- |
| Pegador | Mais características | Alça de nylon · Apoio almofadado · Manopla individual · Pegador fixo da máquina · Tornozeleira |
| Posição do corpo | Mais características | Ajoelhado · De bruços · Deitado · De lado · Em pé · Meio ajoelhado · Quatro apoios · Sentado · Suspenso |
| Apoio do corpo | Mais características | Antebraço apoiado · Banco Scott · Braço apoiado · Costas apoiadas · Joelho apoiado · Mão apoiada · Mão e joelho apoiados · Peito apoiado · Quadril apoiado · Sem apoio |
| Joelhos | Mais características | Quase estendidos · Pouco dobrados · Dobrados, perto de 90° |
| Altura da polia | Mais características | Baixa · Na altura da mão · Média · Na altura do peito · Na altura do rosto · Alta |
| Amplitude | Mais características | Completa · Parado (isometria) · Parcial, músculo alongado · Parcial, músculo encurtado · Parcial, no meio |

**Como a participação fica**

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Tibial anterior** | — |

**Por quê**

| Regra | Quando | Efeito | Motivo mostrado no app | Ordem | Confiança | Evidência |
| --- | --- | --- | --- | --- | --- | --- |
| `TIBIAL` | Todos os tipos | **Tibial anterior 1**, principal | Puxar a ponta do pé para cima é ação do tibial anterior, o contrário da panturrilha. | perfil 0 | Alta | ANATOMY |

**As 6 variações prontas do catálogo**

| Nome | Variação | Conta 1 (principal em negrito) | Conta 0,5 | Como o app descreve |
| --- | --- | --- | --- | --- |
| Elevação de tibial anterior na parede | Na parede · Peso corporal | **Tibial anterior** | — | Eleve a parte anterior do pé em direção à canela mantendo o calcanhar apoiado. |
| Elevação de tibial anterior na máquina | Máquina · Máquina | **Tibial anterior** | — | Eleve a parte anterior do pé em direção à canela mantendo o calcanhar apoiado. |
| Tibial com tib bar | Tib bar · Anilha ou peso extra | **Tibial anterior** | — | Sentado, com a barra presa nos pés, puxe as pontas dos pés para cima. |
| Tibial unilateral com tib bar | Tib bar · Anilha ou peso extra · Unilateral | **Tibial anterior** | — | Sentado, com a barra presa em um pé, puxe a ponta do pé para cima. |
| Tibial sentado com elástico | Sentado · Elástico · Unilateral | **Tibial anterior** | — | Sentado, com o elástico preso à frente, puxe a ponta do pé em direção à canela. |
| Tibial sentado na polia | Sentado · Polia · Unilateral | **Tibial anterior** | — | Sentado, com o cabo preso no pé, puxe a ponta do pé em direção à canela. |

### Tríceps

**Grupo:** Tríceps · **Isolado** · **Também encontrado como:** Extensão de tríceps, Triceps extension

**O que dá para escolher**

| Tipo | Equipamentos comuns | Execução |
| --- | --- | --- |
| Polia | Polia | Bilateral · Unilateral |
| Cruzado | Polia | Unilateral |
| Francês | Barra W · Polia · Um halter | Bilateral · Unilateral |
| Testa | Barra · Barra W · Dois halteres · Polia | Bilateral |
| Coice | Polia · Um halter | Unilateral |
| Máquina | Máquina | Bilateral |

| Característica | Onde aparece | Opções (em negrito, as que mudam a participação) |
| --- | --- | --- |
| Orientação da pegada | À vista | Pronada · Semipronada · Neutra · Semissupinada · Supinada · Gira durante o movimento |
| Pegador | À vista | Alça de nylon · Apoio almofadado · Argola · Barra longa angulada · Barra longa reta · Barra multipegadas · Barra neutra aberta · Barra reta · Barra V · Barra W · Braçadeira · Corda · Corda simples · Manopla giratória · Manopla individual · Par de manoplas · Pegador fixo da máquina · Triângulo |
| Posição do braço | À vista | Aberto para o lado · **Acima da cabeça** · À frente do tronco · **Ao lado do tronco** · **Atrás do tronco** |
| Posição do corpo | À vista | Ajoelhado · De bruços · Deitado · De lado · Em pé · Meio ajoelhado · Quatro apoios · Sentado · Suspenso |
| Abertura da pegada | Mais características | Fechada · Média · Aberta |
| Caminho do cotovelo | Mais características | Rente ao corpo · Intermediário · Aberto |
| Inclinação do tronco | Mais características | Ereto · Inclinado · Horizontal |
| Ângulo do banco | Mais características | Declinado · 0° · 15° · 30° · 45° · 60° · 75° · 90° |
| Apoio do corpo | Mais características | Antebraço apoiado · Banco Scott · Braço apoiado · Costas apoiadas · Joelho apoiado · Mão apoiada · Mão e joelho apoiados · Peito apoiado · Quadril apoiado · Sem apoio |
| Altura da polia | Mais características | Baixa · Na altura da mão · Média · Na altura do peito · Na altura do rosto · Alta |
| Caminho do cabo | Mais características | À frente do corpo · Atrás do corpo · Cruzando o corpo · Do mesmo lado · Entre as pernas |
| Amplitude | Mais características | Completa · Parado (isometria) · Parcial, músculo alongado · Parcial, músculo encurtado · Parcial, no meio |

**Como a participação fica**

*Polia · Cruzado · Máquina*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Tríceps, lateral e medial** · Tríceps, cabeça longa | — |
| Posição do braço: atrás do tronco | **Tríceps, lateral e medial** | Tríceps, cabeça longa |
| Posição do braço: acima da cabeça | **Tríceps, cabeça longa** · Tríceps, lateral e medial | — |

*Francês · Testa*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Tríceps, cabeça longa** · Tríceps, lateral e medial | — |

*Coice*

| Com | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Nada informado | **Tríceps, lateral e medial** | Tríceps, cabeça longa |

**Por quê**

| Regra | Quando | Efeito | Motivo mostrado no app | Ordem | Confiança | Evidência |
| --- | --- | --- | --- | --- | --- | --- |
| `TRICEPS` | Todos os tipos | **Tríceps, lateral e medial 1**, principal; Tríceps, cabeça longa 1 | Esticar o cotovelo trabalha o tríceps inteiro. | perfil 0 | Alta | TRICEPS_01 |
| `TRICEPS_ACIMA` | Francês · Testa | **Tríceps, cabeça longa 1**, principal; Tríceps, lateral e medial 1 | Com o braço elevado, a cabeça longa trabalha alongada, onde ela mais cresceu no estudo. | perfil 1 | Alta | TRICEPS_01 |
| `TRICEPS_ATRAS` | Coice | **Tríceps, lateral e medial 1**, principal; Tríceps, cabeça longa 0,5 | Com o braço atrás do corpo, a cabeça longa trabalha encurtada e ajuda menos. | perfil 1 | Média | ANATOMY |
| `TRICEPS_PEGADA` | Orientação da pegada: pronada, semipronada, neutra, semissupinada ou supinada | Não muda | Virar a mão não isola uma cabeça do tríceps, porque ele não gira o antebraço. | 5 | Média | ANATOMY |
| `TRICEPS_BRACO_ACIMA` | Posição do braço: acima da cabeça | **Tríceps, cabeça longa 1**, principal; Tríceps, lateral e medial 1 | Com o braço acima da cabeça, a cabeça longa trabalha alongada, onde ela mais cresceu no estudo. | 20 | Alta | TRICEPS_01 |
| `TRICEPS_BRACO_ATRAS` | Posição do braço: atrás do tronco | **Tríceps, lateral e medial 1**, principal; Tríceps, cabeça longa 0,5 | Com o braço atrás do corpo, a cabeça longa trabalha encurtada e ajuda menos. | 20 | Média | ANATOMY |
| `TRICEPS_BRACO_AO_LADO` | Posição do braço: ao lado do tronco | **Tríceps, lateral e medial 1**, principal; Tríceps, cabeça longa 1 | Com o braço ao lado do corpo, o tríceps inteiro trabalha; a cabeça longa cresce menos que com o braço elevado. | 20 | Média | TRICEPS_01 |

**As 18 variações prontas do catálogo**

| Nome | Variação | Conta 1 (principal em negrito) | Conta 0,5 | Como o app descreve |
| --- | --- | --- | --- | --- |
| Tríceps na polia | Polia · Barra reta · Polia | **Tríceps, lateral e medial** · Tríceps, cabeça longa | — | Em pé na polia alta, estenda os cotovelos mantendo os braços junto ao corpo. |
| Tríceps corda na polia | Polia · Corda · Polia | **Tríceps, lateral e medial** · Tríceps, cabeça longa | — | Com a corda na polia alta, estenda os cotovelos afastando as mãos no final. |
| Tríceps francês com halter | Francês · Um halter | **Tríceps, cabeça longa** · Tríceps, lateral e medial | — | Com o halter atrás da cabeça, estenda os cotovelos mantendo os braços apontados para cima. |
| Tríceps testa com barra | Testa · Barra | **Tríceps, cabeça longa** · Tríceps, lateral e medial | — | Deitado, desça a barra em direção à testa flexionando só os cotovelos e estenda. |
| Tríceps na polia com barra V | Polia · Barra V · Polia | **Tríceps, lateral e medial** · Tríceps, cabeça longa | — | Estenda os cotovelos contra a resistência mantendo a posição dos braços. |
| Tríceps na polia supinado | Polia · Supinada · Polia | **Tríceps, lateral e medial** · Tríceps, cabeça longa | — | Estenda os cotovelos contra a resistência mantendo a posição dos braços. |
| Tríceps unilateral na polia | Polia · Polia · Unilateral | **Tríceps, lateral e medial** · Tríceps, cabeça longa | — | Estenda os cotovelos contra a resistência mantendo a posição dos braços. |
| Tríceps cruzado unilateral na polia | Cruzado · Polia · Unilateral | **Tríceps, lateral e medial** · Tríceps, cabeça longa | — | Estenda os cotovelos contra a resistência mantendo a posição dos braços. |
| Tríceps francês unilateral com halter | Francês · Um halter · Unilateral | **Tríceps, cabeça longa** · Tríceps, lateral e medial | — | Estenda os cotovelos contra a resistência mantendo a posição dos braços. |
| Tríceps francês com barra W | Francês · Barra W | **Tríceps, cabeça longa** · Tríceps, lateral e medial | — | Estenda os cotovelos contra a resistência mantendo a posição dos braços. |
| Tríceps francês com corda na polia | Francês · Corda · Polia | **Tríceps, cabeça longa** · Tríceps, lateral e medial | — | Estenda os cotovelos contra a resistência mantendo a posição dos braços. |
| Tríceps francês unilateral na polia | Francês · Polia · Unilateral | **Tríceps, cabeça longa** · Tríceps, lateral e medial | — | Estenda os cotovelos contra a resistência mantendo a posição dos braços. |
| Tríceps testa com barra W | Testa · Barra W | **Tríceps, cabeça longa** · Tríceps, lateral e medial | — | Estenda os cotovelos contra a resistência mantendo a posição dos braços. |
| Tríceps testa com halteres | Testa · Dois halteres | **Tríceps, cabeça longa** · Tríceps, lateral e medial | — | Estenda os cotovelos contra a resistência mantendo a posição dos braços. |
| Tríceps testa na polia | Testa · Polia | **Tríceps, cabeça longa** · Tríceps, lateral e medial | — | Estenda os cotovelos contra a resistência mantendo a posição dos braços. |
| Tríceps coice unilateral com halter | Coice · Um halter · Unilateral | **Tríceps, lateral e medial** | Tríceps, cabeça longa | Estenda os cotovelos contra a resistência mantendo a posição dos braços. |
| Tríceps coice unilateral na polia | Coice · Polia · Unilateral | **Tríceps, lateral e medial** | Tríceps, cabeça longa | Estenda os cotovelos contra a resistência mantendo a posição dos braços. |
| Tríceps extensão na máquina | Máquina · Máquina | **Tríceps, lateral e medial** · Tríceps, cabeça longa | — | Estenda os cotovelos contra a resistência mantendo a posição dos braços. |

## 11. Fora da biblioteca

Saíram das escolhas, mas continuam contando para quem já os tem em treinos ou planos. **Prioridade baixa na avaliação.**

### 11.1 Exercícios

A tabela traz a participação de base; alguns tipos têm a sua.

| Exercício | Participação |
| --- | --- |
| Abdominal com roda | As variações foram para outro exercício |
| Abdominal oblíquo | As variações foram para outro exercício |
| Arremesso de bola medicinal | **Ombro anterior 1**, principal; Peito médio e inferior 0,5; Reto abdominal 0,5 |
| Bicicleta | **Quadríceps 1**, principal; Glúteos 0,5; Panturrilhas 0,5 |
| Bird dog | **Core profundo 1**, principal; Glúteo máximo 0,5; Lombar 0,5 |
| Burpee | **Vastos 1**, principal; Peito médio e inferior 0,5; Reto abdominal 0,5; Tríceps, lateral e medial 0,5 |
| Clean | **Vastos 1**, principal; Glúteo máximo 1; Lombar 0,5; Ombro anterior 0,5; Posteriores biarticulares 0,5; Trapézio superior 0,5 |
| Clean and jerk | **Vastos 1**, principal; Glúteo máximo 1; Lombar 0,5; Ombro anterior 0,5; Posteriores biarticulares 0,5; Trapézio superior 0,5; Tríceps, lateral e medial 0,5 |
| Corda naval | **Ombro anterior 1**, principal; Antebraços 0,5; Core profundo 0,5 |
| Dead bug | As variações foram para outro exercício |
| Elevação de pernas | As variações foram para outro exercício |
| Elíptico | **Quadríceps 1**, principal; Glúteos 0,5; Panturrilhas 0,5 |
| Escada | **Quadríceps 1**, principal; Glúteos 0,5; Panturrilhas 0,5 |
| Esteira | **Quadríceps 1**, principal; Glúteos 0,5; Panturrilhas 0,5 |
| Flexão vertical | **Ombro anterior 1**, principal; Ombro lateral 0,5; Tríceps, lateral e medial 0,5 |
| Jerk | **Vastos 1**, principal; Glúteo máximo 0,5; Ombro anterior 0,5; Tríceps, lateral e medial 0,5 |
| Lever | **Dorsais 1**, principal; Reto abdominal 1; Ombro posterior 0,5 |
| Mountain climber | **Reto abdominal 1**, principal; Core profundo 0,5; Flexores do quadril 0,5 |
| Muscle-up | **Dorsais 1**, principal; Bíceps 0,5; Braquial 0,5; Braquiorradial 0,5; Ombro anterior 0,5; Peito médio e inferior 0,5; Romboides 0,5; Tríceps, lateral e medial 0,5 |
| Pallof press | As variações foram para outro exercício |
| Parada de mãos | **Ombro anterior 1**, principal; Core profundo 0,5; Tríceps, lateral e medial 0,5 |
| Planche | **Ombro anterior 1**, principal; Reto abdominal 0,5; Serrátil anterior 0,5; Tríceps, lateral e medial 0,5 |
| Polichinelo | **Panturrilhas 1**, principal; Glúteo médio e mínimo 0,5; Ombro lateral 0,5 |
| Prancha | As variações foram para outro exercício |
| Pular corda | **Panturrilhas 1**, principal; Quadríceps 0,5 |
| Remo ergométrico | **Dorsais 1**, principal; Antebraços 0,5; Glúteos 0,5; Quadríceps 0,5; Romboides 0,5 |
| Rotação de tronco | As variações foram para outro exercício |
| Salto | **Vastos 1**, principal; Gastrocnêmio 0,5; Glúteo máximo 0,5; Sóleo 0,5 |
| Snatch | **Vastos 1**, principal; Glúteo máximo 1; Lombar 0,5; Ombro anterior 0,5; Posteriores biarticulares 0,5; Trapézio superior 0,5 |
| Swing | **Glúteo máximo 1**, principal; Posteriores biarticulares 1; Lombar 0,5 |
| Thruster | **Vastos 1**, principal; Glúteo máximo 1; Ombro anterior 1; Adutor magno 0,5; Tríceps, lateral e medial 0,5 |
| Transporte de carga | **Flexores do antebraço 1**, principal; Core profundo 0,5; Trapézio superior 0,5 |
| Trenó | **Vastos 1**, principal; Gastrocnêmio 0,5; Glúteo máximo 0,5; Sóleo 0,5 |
| Turkish get-up | **Core profundo 1**, principal; Glúteo máximo 0,5; Oblíquos 0,5; Ombro anterior 0,5; Vastos 0,5 |

### 11.2 Regras que só valem para o que saiu

| Regra | Exercício | Quando | Efeito | Motivo | Confiança | Evidência |
| --- | --- | --- | --- | --- | --- | --- |
| `ABDOMEN_SEGURA` | Abdominal | Hollow hold · Hollow rock · Abdominal tesoura vertical · Abdominal tesoura horizontal · L-sit · L-sit na barra fixa | **Reto abdominal 1**, principal; Flexores do quadril 1; Core profundo 0,5 | O abdômen segura a pelve enquanto os flexores do quadril sustentam as pernas. | Média | ANATOMY |
| `DRAGON_FLAG` | Abdominal | Dragon flag | **Reto abdominal 1**, principal; Core profundo 0,5; Oblíquos 0,5 | O abdômen sustenta o corpo reto durante toda a descida. | Média | ANATOMY |
| `PRANCHA_REVERSA` | Abdominal | Prancha reversa | **Glúteo máximo 1**, principal; Core profundo 0,5; Lombar 0,5 | De barriga para cima, quem sustenta o corpo é o quadril. | Média | ANATOMY |
| `ADUCAO_PRANCHA` | Adução de quadril | Prancha Copenhagen · Prancha Copenhagen com joelho apoiado · Adução Copenhagen dinâmica | **Adutores 1**, principal; Oblíquos 0,5 | Os adutores sustentam o corpo de lado, com ajuda dos oblíquos. | Média | ANATOMY |
| `AGACHAMENTO_PAREDE` | Agachamento | Isométrico na parede | **Vastos 1**, principal; Glúteo máximo 0,5 | Parado, os vastos seguram o corpo e o glúteo ajuda. | Média | ANATOMY |
| `AGACHAMENTO_LATERAL` | Agachamento | Agachamento cossaco · Agachamento cossaco com halter | **Vastos 1**, principal; Glúteo máximo 1; Adutores 0,5; Glúteo médio e mínimo 0,5 | Uma perna dobra e a outra estica para o lado, alongando todos os adutores. | Média | ANATOMY |
| `AGACHAMENTO_UMA_PERNA` | Agachamento | Pistol squat · Shrimp squat | **Vastos 1**, principal; Glúteo máximo 1; Adutor magno 0,5; Glúteo médio e mínimo 0,5 | Numa perna só, o glúteo médio também segura o quadril. | Média | ANATOMY |
| `ARREMESSO` | Arremesso de bola medicinal | Todos os tipos | **Ombro anterior 1**, principal; Peito médio e inferior 0,5; Reto abdominal 0,5 | Exercício de potência para a parte de cima do corpo. | Baixa | ANATOMY |
| `BARRA_ESCAPULAR` | Barra fixa | Barra fixa escapular | **Trapézio médio e inferior 1**, principal; Dorsais 0,5 | Com os cotovelos retos, só as escápulas descem: é trabalho do trapézio inferior, com ajuda do dorsal. | Média | ANATOMY |
| `CARDIO_BICICLETA` | Bicicleta | Todos os tipos | **Quadríceps 1**, principal; Glúteos 0,5; Panturrilhas 0,5 | Exercício de resistência: a participação serve só para localizar o exercício. | Baixa | ANATOMY |
| `BIRD_DOG` | Bird dog | Todos os tipos | **Core profundo 1**, principal; Glúteo máximo 0,5; Lombar 0,5 | O tronco fica parado enquanto braço e perna se afastam. | Média | ANATOMY |
| `BURPEE` | Burpee | Todos os tipos | **Vastos 1**, principal; Peito médio e inferior 0,5; Reto abdominal 0,5; Tríceps, lateral e medial 0,5 | Exercício de resistência que junta agachamento e flexão. | Baixa | ANATOMY |
| `EXTENSORA_NORDICA` | Cadeira extensora | Reverse Nordic curl | **Reto femoral 1**, principal; Vastos 1 | Com o quadril reto, o reto femoral trabalha bem alongado. | Média | LEG_04 |
| `EXTENSORA_TERMINAL` | Cadeira extensora | Extensão terminal de joelho com elástico | **Vastos 1**, principal | Só o final da extensão, em pé: é trabalho dos vastos. | Média | ANATOMY |
| `CLEAN` | Clean | Todos os tipos | **Vastos 1**, principal; Glúteo máximo 1; Lombar 0,5; Ombro anterior 0,5; Posteriores biarticulares 0,5; Trapézio superior 0,5 | Levantamento de potência: pernas e quadril aceleram a carga; as costas e os ombros a conduzem. | Baixa | ANATOMY |
| `CLEAN_JERK` | Clean and jerk | Todos os tipos | **Vastos 1**, principal; Glúteo máximo 1; Lombar 0,5; Ombro anterior 0,5; Posteriores biarticulares 0,5; Trapézio superior 0,5; Tríceps, lateral e medial 0,5 | Levantamento de potência: pernas e quadril aceleram a carga; ombros e tríceps a sustentam em cima. | Baixa | ANATOMY |
| `CORDA_NAVAL` | Corda naval | Todos os tipos | **Ombro anterior 1**, principal; Antebraços 0,5; Core profundo 0,5 | Exercício de resistência para ombros e braços. | Baixa | ANATOMY |
| `CRUCIFIXO_DECLINADO` | Crucifixo | Declinado | **Peito médio e inferior 1**, principal | No banco declinado, o esforço fica no peito médio e inferior. | Média | ANATOMY |
| `CARDIO_ELIPTICO` | Elíptico | Todos os tipos | **Quadríceps 1**, principal; Glúteos 0,5; Panturrilhas 0,5 | Exercício de resistência: a participação serve só para localizar o exercício. | Baixa | ANATOMY |
| `ENCOLHIMENTO_INCLINADO` | Encolhimento | Encolhimento com halteres no banco inclinado | **Trapézio médio e inferior 1**, principal; Romboides 0,5; Trapézio superior 0,5 | Com o tronco inclinado, as escápulas vão para trás e não só para cima: o trapézio médio é o principal. | Média | ANATOMY |
| `CARDIO_ESCADA_ERGOMETRICA` | Escada | Todos os tipos | **Quadríceps 1**, principal; Glúteos 0,5; Panturrilhas 0,5 | Exercício de resistência: a participação serve só para localizar o exercício. | Baixa | ANATOMY |
| `CARDIO` | Esteira | Todos os tipos | **Quadríceps 1**, principal; Glúteos 0,5; Panturrilhas 0,5 | Exercício de resistência: a participação serve só para localizar o exercício. | Baixa | ANATOMY |
| `LOMBAR_QUADRIL_FIXO` | Extensão lombar | Extensão de quadril no GHD · Hiperextensão reversa na máquina | **Glúteo máximo 1**, principal; Posteriores biarticulares 1; Lombar 0,5 | Quem se move é o quadril: glúteo e posteriores trabalham direto e a lombar segura. | Média | ANATOMY |
| `FLEXAO_VERTICAL` | Flexão vertical | Todos os tipos | **Ombro anterior 1**, principal; Ombro lateral 0,5; Tríceps, lateral e medial 0,5 | É um desenvolvimento com o peso do corpo. | Média | ANATOMY |
| `FLEXORA_QUADRIL` | Flexora | Flexão de joelhos na bola suíça · Flexão de joelho unilateral na bola suíça · Flexão de joelhos com discos deslizantes · Flexão de joelho unilateral com disco deslizante · Glute-ham raise | **Posteriores biarticulares 1**, principal; Bíceps femoral, cabeça curta 1; Glúteo máximo 0,5 | O joelho dobra enquanto o quadril fica elevado, com ajuda do glúteo. | Média | ANATOMY |
| `PULL_THROUGH` | Glúteo coice | Pull-through na polia | **Glúteo máximo 1**, principal; Posteriores biarticulares 1; Adutor magno 0,5 | É um movimento de quadril como o romeno, com o cabo entre as pernas. | Média | ANATOMY |
| `JERK` | Jerk | Todos os tipos | **Vastos 1**, principal; Glúteo máximo 0,5; Ombro anterior 0,5; Tríceps, lateral e medial 0,5 | As pernas dão o impulso; ombros e tríceps terminam o movimento. | Baixa | ANATOMY |
| `LEVER` | Lever | Todos os tipos | **Dorsais 1**, principal; Reto abdominal 1; Ombro posterior 0,5 | O dorsal segura os braços retos e o abdômen mantém o corpo na horizontal. | Média | ANATOMY |
| `BACK_LEVER` | Lever | Back lever | **Dorsais 1**, principal; Core profundo 0,5; Ombro anterior 0,5; Peito médio e inferior 0,5 | De costas para a barra, dorsal, peito e frente do ombro seguram o corpo. | Baixa | ANATOMY |
| `MERGULHO_VERTICAL` | Mergulho | Mergulho nas paralelas com tronco vertical | **Tríceps, lateral e medial 1**, principal; Ombro anterior 0,5; Peito médio e inferior 0,5 | Com o tronco reto, o ombro se move menos à frente e o tríceps é o principal. | Média | ANATOMY |
| `MOUNTAIN` | Mountain climber | Todos os tipos | **Reto abdominal 1**, principal; Core profundo 0,5; Flexores do quadril 0,5 | É uma prancha com as coxas subindo. | Baixa | ANATOMY |
| `MUSCLE_UP` | Muscle-up | Todos os tipos | **Dorsais 1**, principal; Bíceps 0,5; Braquial 0,5; Braquiorradial 0,5; Ombro anterior 0,5; Peito médio e inferior 0,5; Romboides 0,5; Tríceps, lateral e medial 0,5 | Junta uma barra fixa e um mergulho. | Média | ANATOMY |
| `PARADA_DE_MAOS` | Parada de mãos | Todos os tipos | **Ombro anterior 1**, principal; Core profundo 0,5; Tríceps, lateral e medial 0,5 | Ombros e tríceps seguram o corpo parado. | Média | ANATOMY |
| `PLANCHE` | Planche | Todos os tipos | **Ombro anterior 1**, principal; Reto abdominal 0,5; Serrátil anterior 0,5; Tríceps, lateral e medial 0,5 | Os ombros seguram o corpo na horizontal, à frente das mãos. | Média | ANATOMY |
| `POLICHINELO` | Polichinelo | Todos os tipos | **Panturrilhas 1**, principal; Glúteo médio e mínimo 0,5; Ombro lateral 0,5 | Exercício de resistência: a participação serve só para localizar o exercício. | Baixa | ANATOMY |
| `CORDA` | Pular corda | Todos os tipos | **Panturrilhas 1**, principal; Quadríceps 0,5 | Exercício de resistência: quem sustenta os saltos é a panturrilha. | Baixa | ANATOMY |
| `PUNHO_ROTACOES` | Punho e antebraço | Pronação e supinação de antebraço com halter | **Pronadores do antebraço 1**, principal; Supinador 1 | A mesma série vira a palma para baixo e para cima. | Alta | ANATOMY |
| `REMADA_PRANCHA` | Remada | Renegade row | **Dorsais 1**, principal; Bíceps 0,5; Braquial 0,5; Braquiorradial 0,5; Core profundo 0,5; Oblíquos 0,5; Ombro posterior 0,5; Romboides 0,5; Trapézio médio e inferior 0,5 | Além de puxar com o cotovelo perto do corpo, o tronco resiste ao giro. | Baixa | ANATOMY |
| `REMO` | Remo ergométrico | Todos os tipos | **Dorsais 1**, principal; Antebraços 0,5; Glúteos 0,5; Quadríceps 0,5; Romboides 0,5 | Exercício de resistência que junta remada e pernas. | Baixa | ANATOMY |
| `ROSCA_ZOTTMAN` | Rosca | Rosca Zottman com halteres | **Bíceps 1**, principal; Braquial 1; Braquiorradial 1 | Sobe com a palma para cima e desce com ela para baixo: bíceps e braquiorradial trabalham direto. | Média | ANATOMY |
| `ROTACAO_CUBANA` | Rotação de ombro | Rotação cubana com halteres | **Rotadores externos do ombro 1**, principal; Ombro lateral 0,5; Trapézio superior 0,5 | Junta a subida dos cotovelos com o giro do braço para fora. | Média | ANATOMY |
| `SALTO` | Salto | Todos os tipos | **Vastos 1**, principal; Gastrocnêmio 0,5; Glúteo máximo 0,5; Sóleo 0,5 | Exercício de potência para pernas. | Baixa | ANATOMY |
| `SNATCH` | Snatch | Todos os tipos | **Vastos 1**, principal; Glúteo máximo 1; Lombar 0,5; Ombro anterior 0,5; Posteriores biarticulares 0,5; Trapézio superior 0,5 | Levantamento de potência: pernas e quadril aceleram a carga; as costas e os ombros a conduzem. | Baixa | ANATOMY |
| `DESCIDA_STEP` | Subida no banco | Descida controlada do step | **Vastos 1**, principal; Glúteo máximo 0,5; Glúteo médio e mínimo 0,5 | Num degrau baixo, o joelho controla a descida; o quadril dobra pouco. | Média | ANATOMY |
| `SWING` | Swing | Todos os tipos | **Glúteo máximo 1**, principal; Posteriores biarticulares 1; Lombar 0,5 | O quadril dobra e estende rápido, como num romeno. | Média | ANATOMY |
| `THRUSTER` | Thruster | Todos os tipos | **Vastos 1**, principal; Glúteo máximo 1; Ombro anterior 1; Adutor magno 0,5; Tríceps, lateral e medial 0,5 | Junta agachamento e desenvolvimento na mesma repetição. | Média | ANATOMY |
| `CARREGAR` | Transporte de carga | Todos os tipos | **Flexores do antebraço 1**, principal; Core profundo 0,5; Trapézio superior 0,5 | Segurar a carga andando trabalha a pegada, o trapézio e o tronco. | Média | ANATOMY |
| `CARREGAR_DE_LADO` | Transporte de carga | Suitcase carry com halter · Suitcase carry com kettlebell | **Flexores do antebraço 1**, principal; Oblíquos 1; Core profundo 0,5; Trapézio superior 0,5 | Com a carga de um lado só, os oblíquos impedem o tronco de inclinar. | Média | ANATOMY |
| `CARREGAR_ALTO` | Transporte de carga | Front rack carry com kettlebells · Front rack carry unilateral · Transporte unilateral com halter acima da cabeça · Transporte com kettlebells acima da cabeça · Transporte de saco abraçado | **Core profundo 1**, principal; Ombro anterior 0,5; Trapézio superior 0,5 | Com a carga à frente ou acima da cabeça, o tronco e os ombros fazem o trabalho. | Baixa | ANATOMY |
| `TRENO` | Trenó | Todos os tipos | **Vastos 1**, principal; Gastrocnêmio 0,5; Glúteo máximo 0,5; Sóleo 0,5 | Exercício de resistência para pernas. | Baixa | ANATOMY |
| `TRENO_CORDA` | Trenó | Puxar trenó com corda | **Dorsais 1**, principal; Bíceps 0,5; Braquial 0,5; Braquiorradial 0,5; Romboides 0,5 | Puxar a corda com os braços é uma remada. | Baixa | ANATOMY |
| `TRENO_FRENTE` | Trenó | Arrastar trenó para frente | **Glúteo máximo 1**, principal; Gastrocnêmio 0,5; Posteriores biarticulares 0,5; Sóleo 0,5; Vastos 0,5 | Andar puxando a carga atrás do corpo exige mais do quadril. | Baixa | ANATOMY |
| `TURKISH` | Turkish get-up | Todos os tipos | **Core profundo 1**, principal; Glúteo máximo 0,5; Oblíquos 0,5; Ombro anterior 0,5; Vastos 0,5 | O tronco conduz o corpo do chão até em pé com a carga acima da cabeça. | Baixa | ANATOMY |

### 11.3 As 370 variações

| Variação | Exercício | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- | --- |
| Abdominal borboleta | Abdominal | **Reto abdominal** | Oblíquos |
| Abdominal canivete | Abdominal | **Reto abdominal** | Flexores do quadril · Oblíquos |
| Abdominal com roda em pé | Abdominal | **Reto abdominal** | Core profundo · Oblíquos |
| Abdominal com toque alternado nos calcanhares | Abdominal | **Oblíquos** | Reto abdominal |
| Abdominal crunch com elástico | Abdominal | **Reto abdominal** | Oblíquos |
| Abdominal em pé na polia | Abdominal | **Reto abdominal** | Oblíquos |
| Abdominal na bola suíça | Abdominal | **Reto abdominal** | Oblíquos |
| Abdominal no GHD | Abdominal | **Reto abdominal** | Flexores do quadril · Oblíquos |
| Abdominal tesoura horizontal | Abdominal | **Reto abdominal** · Flexores do quadril | Core profundo |
| Abdominal tesoura vertical | Abdominal | **Reto abdominal** · Flexores do quadril | Core profundo |
| Abdominal tuck-up | Abdominal | **Reto abdominal** | Flexores do quadril · Oblíquos |
| Abdução de quadril deitada | Abdução de quadril | **Glúteo médio e mínimo** | — |
| Abdução de quadril em pé com elástico | Abdução de quadril | **Glúteo médio e mínimo** | — |
| Abdução de quadril em quatro apoios | Abdução de quadril | **Glúteo médio e mínimo** | — |
| Abdução em quatro apoios com miniband | Abdução de quadril | **Glúteo médio e mínimo** | — |
| Adução Copenhagen dinâmica | Adução de quadril | **Adutores** | Oblíquos |
| Adução de quadril deitada | Adução de quadril | **Adutores** | — |
| Adução isométrica com bola entre os joelhos | Adução de quadril | **Adutores** | — |
| Adução unilateral de quadril com elástico | Adução de quadril | **Adutores** | — |
| Afundo alternado com salto | Afundo | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo |
| Afundo cruzado | Afundo | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo |
| Afundo cruzado com halteres | Afundo | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo |
| Afundo estático com pé da frente elevado | Afundo | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo |
| Afundo frontal com barra | Afundo | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo |
| Afundo reverso com barra | Afundo | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo |
| Afundo reverso com peso corporal | Afundo | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo |
| Agachamento búlgaro | Agachamento búlgaro | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo |
| Agachamento búlgaro na polia | Agachamento búlgaro | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo |
| Agachamento com barra acima da cabeça | Agachamento | **Vastos** · Glúteo máximo | Adutor magno |
| Agachamento com elástico | Agachamento | **Vastos** · Glúteo máximo | Adutor magno |
| Agachamento com safety bar | Agachamento | **Vastos** · Glúteo máximo | Adutor magno |
| Agachamento com salto | Agachamento | **Vastos** · Glúteo máximo | Adutor magno |
| Agachamento cossaco | Agachamento | **Vastos** · Glúteo máximo | Adutores · Glúteo médio e mínimo |
| Agachamento cossaco com halter | Agachamento | **Vastos** · Glúteo máximo | Adutores · Glúteo médio e mínimo |
| Agachamento frontal com halteres | Agachamento | **Vastos** · Glúteo máximo | Adutor magno |
| Agachamento frontal com kettlebells | Agachamento | **Vastos** · Glúteo máximo | Adutor magno |
| Agachamento frontal no Smith | Agachamento | **Vastos** · Glúteo máximo | Adutor magno |
| Agachamento high bar | Agachamento | **Vastos** · Glúteo máximo | Adutor magno |
| Agachamento invertido no hack | Agachamento | **Vastos** | Adutor magno · Glúteo máximo |
| Agachamento isométrico na parede | Agachamento | **Vastos** | Glúteo máximo |
| Agachamento landmine | Agachamento | **Vastos** · Glúteo máximo | Adutor magno |
| Agachamento livre com pausa | Agachamento | **Vastos** · Glúteo máximo | Adutor magno |
| Agachamento low bar | Agachamento | **Vastos** · Glúteo máximo | Adutor magno |
| Agachamento na caixa com barra | Agachamento | **Vastos** · Glúteo máximo | Adutor magno |
| Agachamento na polia baixa | Agachamento | **Vastos** · Glúteo máximo | Adutor magno |
| Agachamento sumô no Smith | Agachamento | **Vastos** · Glúteo máximo | Adutor magno |
| Agachamento Zercher | Agachamento | **Vastos** · Glúteo máximo | Adutor magno |
| Air bike | Bicicleta | **Quadríceps** | Glúteos · Panturrilhas |
| Arrastar trenó para frente | Trenó | **Glúteo máximo** | Gastrocnêmio · Posteriores biarticulares · Sóleo · Vastos |
| Arrastar trenó para trás | Trenó | **Vastos** | Gastrocnêmio · Glúteo máximo · Sóleo |
| Arremesso de bola medicinal à frente do peito | Arremesso de bola medicinal | **Ombro anterior** | Peito médio e inferior · Reto abdominal |
| Arremesso rotacional de bola medicinal | Arremesso de bola medicinal | **Ombro anterior** | Peito médio e inferior · Reto abdominal |
| Back lever | Lever | **Dorsais** | Core profundo · Ombro anterior · Peito médio e inferior |
| Barra fixa arqueiro | Barra fixa | **Dorsais** | Bíceps · Braquial · Braquiorradial · Romboides |
| Barra fixa escapular | Barra fixa | **Trapézio médio e inferior** | Dorsais |
| Barra fixa nas argolas | Barra fixa | **Dorsais** | Bíceps · Braquial · Braquiorradial · Romboides |
| Barra fixa supinada com carga | Barra fixa | **Dorsais** | Bíceps · Braquial · Braquiorradial · Romboides |
| Bicicleta ergométrica | Bicicleta | **Quadríceps** | Glúteos · Panturrilhas |
| Bird dog | Bird dog | **Core profundo** | Glúteo máximo · Lombar |
| Bird dog com aproximação de cotovelo e joelho | Bird dog | **Core profundo** | Glúteo máximo · Lombar |
| Bird dog com elástico | Bird dog | **Core profundo** | Glúteo máximo · Lombar |
| Bird dog isométrico | Bird dog | **Core profundo** | Glúteo máximo · Lombar |
| Burpee | Burpee | **Vastos** | Peito médio e inferior · Reto abdominal · Tríceps, lateral e medial |
| Burpee com flexão | Burpee | **Vastos** | Peito médio e inferior · Reto abdominal · Tríceps, lateral e medial |
| Burpee com salto na caixa | Burpee | **Vastos** | Peito médio e inferior · Reto abdominal · Tríceps, lateral e medial |
| Burpee com salto vertical | Burpee | **Vastos** | Peito médio e inferior · Reto abdominal · Tríceps, lateral e medial |
| Burpee sobre a barra | Burpee | **Vastos** | Peito médio e inferior · Reto abdominal · Tríceps, lateral e medial |
| Cadeira extensora alternada | Cadeira extensora | **Vastos** · Reto femoral | — |
| Cadeira flexora alternada | Flexora | **Posteriores biarticulares** · Bíceps femoral, cabeça curta | — |
| Caminhada lateral com miniband | Abdução de quadril | **Glúteo médio e mínimo** | — |
| Caminhada na esteira | Esteira | **Quadríceps** | Glúteos · Panturrilhas |
| Caminhada na esteira inclinada | Esteira | **Quadríceps** | Glúteos · Panturrilhas |
| Clamshell | Abdução de quadril | **Glúteo médio e mínimo** | — |
| Clamshell com miniband | Abdução de quadril | **Glúteo médio e mínimo** | — |
| Clean and jerk com barra | Clean and jerk | **Vastos** · Glúteo máximo | Lombar · Ombro anterior · Posteriores biarticulares · Trapézio superior · Tríceps, lateral e medial |
| Clean and jerk unilateral com halter | Clean and jerk | **Vastos** · Glúteo máximo | Lombar · Ombro anterior · Posteriores biarticulares · Trapézio superior · Tríceps, lateral e medial |
| Clean and jerk unilateral com kettlebell | Clean and jerk | **Vastos** · Glúteo máximo | Lombar · Ombro anterior · Posteriores biarticulares · Trapézio superior · Tríceps, lateral e medial |
| Clean com barra | Clean | **Vastos** · Glúteo máximo | Lombar · Ombro anterior · Posteriores biarticulares · Trapézio superior |
| Clean com dois kettlebells | Clean | **Vastos** · Glúteo máximo | Lombar · Ombro anterior · Posteriores biarticulares · Trapézio superior |
| Clean unilateral com halter | Clean | **Vastos** · Glúteo máximo | Lombar · Ombro anterior · Posteriores biarticulares · Trapézio superior |
| Clean unilateral com kettlebell | Clean | **Vastos** · Glúteo máximo | Lombar · Ombro anterior · Posteriores biarticulares · Trapézio superior |
| Corda naval com batidas | Corda naval | **Ombro anterior** | Antebraços · Core profundo |
| Corda naval com ondas alternadas | Corda naval | **Ombro anterior** | Antebraços · Core profundo |
| Corda naval com ondas laterais | Corda naval | **Ombro anterior** | Antebraços · Core profundo |
| Corda naval com ondas simultâneas | Corda naval | **Ombro anterior** | Antebraços · Core profundo |
| Corrida na esteira | Esteira | **Quadríceps** | Glúteos · Panturrilhas |
| Crucifixo declinado com halteres | Crucifixo | **Peito médio e inferior** | — |
| Crucifixo em pé com elástico | Crucifixo | **Peito médio e inferior** | Ombro anterior · Peito superior |
| Crucifixo inverso | Crucifixo inverso | **Ombro posterior** | Romboides · Trapézio médio e inferior |
| Crucifixo inverso com elástico | Crucifixo inverso | **Ombro posterior** | Romboides · Trapézio médio e inferior |
| Crucifixo unilateral na máquina | Crucifixo | **Peito médio e inferior** | Ombro anterior · Peito superior |
| Dead bug com bola suíça | Abdominal | **Core profundo** | Reto abdominal |
| Dead bug com elástico | Abdominal | **Core profundo** | Reto abdominal |
| Dead bug com halter | Abdominal | **Core profundo** | Reto abdominal |
| Dead bug com movimento alternado das pernas | Abdominal | **Core profundo** | Reto abdominal |
| Dead bug com toque alternado dos calcanhares | Abdominal | **Core profundo** | Reto abdominal |
| Dead bug isométrico | Abdominal | **Core profundo** | Reto abdominal |
| Dead hang com toalha | Pegada | **Flexores do antebraço** | — |
| Dead hang na barra fixa | Pegada | **Flexores do antebraço** | — |
| Dead hang unilateral | Pegada | **Flexores do antebraço** | — |
| Descida controlada do step | Subida no banco | **Vastos** | Glúteo máximo · Glúteo médio e mínimo |
| Desenvolvimento Arnold unilateral | Desenvolvimento | **Ombro anterior** | Ombro lateral · Tríceps, lateral e medial |
| Desenvolvimento com elástico | Desenvolvimento | **Ombro anterior** | Ombro lateral · Tríceps, lateral e medial |
| Desenvolvimento landmine semiajoelhado | Desenvolvimento | **Ombro anterior** | Ombro lateral · Peito superior · Tríceps, lateral e medial |
| Desenvolvimento na polia | Desenvolvimento | **Ombro anterior** | Ombro lateral · Tríceps, lateral e medial |
| Desenvolvimento unilateral com kettlebell | Desenvolvimento | **Ombro anterior** | Ombro lateral · Tríceps, lateral e medial |
| Desenvolvimento unilateral landmine | Desenvolvimento | **Ombro anterior** | Ombro lateral · Peito superior · Tríceps, lateral e medial |
| Desenvolvimento unilateral na polia | Desenvolvimento | **Ombro anterior** | Ombro lateral · Tríceps, lateral e medial |
| Dorsiflexão de tornozelo com elástico | Tibial | **Tibial anterior** | — |
| Double under | Pular corda | **Panturrilhas** | Quadríceps |
| Dragon flag | Abdominal | **Reto abdominal** | Core profundo · Oblíquos |
| Elevação de perna estendida unilateral | Flexão de quadril | **Flexores do quadril** | Reto femoral |
| Elevação de pernas estendidas no solo | Abdominal | **Reto abdominal** · Flexores do quadril | Oblíquos |
| Elevação de pernas no banco | Abdominal | **Reto abdominal** · Flexores do quadril | Oblíquos |
| Elevação de pernas no banco declinado | Abdominal | **Reto abdominal** · Flexores do quadril | Oblíquos |
| Elevação de tibial anterior com halter | Tibial | **Tibial anterior** | — |
| Elevação frontal com elástico | Elevação frontal | **Ombro anterior** | — |
| Elevação frontal unilateral com halter | Elevação frontal | **Ombro anterior** | — |
| Elevação frontal unilateral na polia | Elevação frontal | **Ombro anterior** | — |
| Elevação lateral alternada com halteres | Elevação lateral | **Ombro lateral** | — |
| Elevação lateral com elástico | Elevação lateral | **Ombro lateral** | — |
| Elevação lateral deitada no banco inclinado | Elevação lateral | **Ombro lateral** | — |
| Elevação lateral unilateral na máquina | Elevação lateral | **Ombro lateral** | — |
| Elevação pélvica com base escalonada | Elevação pélvica | **Glúteo máximo** | — |
| Elevação pélvica com elástico | Elevação pélvica | **Glúteo máximo** | — |
| Elevação pélvica unilateral com halter | Elevação pélvica | **Glúteo máximo** | — |
| Elíptico | Elíptico | **Quadríceps** | Glúteos · Panturrilhas |
| Empurrar trenó | Trenó | **Vastos** | Gastrocnêmio · Glúteo máximo · Sóleo |
| Encolhimento com barra atrás do corpo | Encolhimento | **Trapézio superior** | — |
| Encolhimento com halteres no banco inclinado | Encolhimento | **Trapézio médio e inferior** | Romboides · Trapézio superior |
| Encolhimento com trap bar | Encolhimento | **Trapézio superior** | — |
| Encolhimento na polia baixa | Encolhimento | **Trapézio superior** | — |
| Encolhimento unilateral com halter | Encolhimento | **Trapézio superior** | — |
| Escada ergométrica | Escada | **Quadríceps** | Glúteos · Panturrilhas |
| Extensão de joelho com elástico | Cadeira extensora | **Vastos** · Reto femoral | — |
| Extensão de punhos na polia | Punho e antebraço | **Extensores do antebraço** | — |
| Extensão de quadril com perna estendida na polia | Glúteo coice | **Glúteo máximo** | Posteriores biarticulares |
| Extensão de quadril com perna estendida no solo | Glúteo coice | **Glúteo máximo** | Posteriores biarticulares |
| Extensão de quadril no GHD | Extensão lombar | **Glúteo máximo** · Posteriores biarticulares | Lombar |
| Extensão lombar na bola suíça | Extensão lombar | **Lombar** | Glúteo máximo · Posteriores biarticulares |
| Extensão terminal de joelho com elástico | Cadeira extensora | **Vastos** | — |
| Extensão unilateral de joelho na polia | Cadeira extensora | **Vastos** · Reto femoral | — |
| Face pull ajoelhado na polia | Face pull | **Ombro posterior** | Romboides · Trapézio médio e inferior |
| Face pull com elástico | Face pull | **Ombro posterior** | Romboides · Trapézio médio e inferior |
| Face pull sentado na polia | Face pull | **Ombro posterior** | Romboides · Trapézio médio e inferior |
| Farmer's walk com halteres | Transporte de carga | **Flexores do antebraço** | Core profundo · Trapézio superior |
| Farmer's walk com kettlebells | Transporte de carga | **Flexores do antebraço** | Core profundo · Trapézio superior |
| Farmer's walk com trap bar | Transporte de carga | **Flexores do antebraço** | Core profundo · Trapézio superior |
| Flexão arqueiro | Flexão de braços | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial |
| Flexão com déficit | Flexão de braços | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial |
| Flexão com elástico | Flexão de braços | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial |
| Flexão com mãos afastadas | Flexão de braços | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial |
| Flexão de braços unilateral | Flexão de braços | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial |
| Flexão de joelho com elástico | Flexora | **Posteriores biarticulares** · Bíceps femoral, cabeça curta | — |
| Flexão de joelhos com discos deslizantes | Flexora | **Posteriores biarticulares** · Bíceps femoral, cabeça curta | Glúteo máximo |
| Flexão de joelhos na bola suíça | Flexora | **Posteriores biarticulares** · Bíceps femoral, cabeça curta | Glúteo máximo |
| Flexão de joelho unilateral com disco deslizante | Flexora | **Posteriores biarticulares** · Bíceps femoral, cabeça curta | Glúteo máximo |
| Flexão de joelho unilateral na bola suíça | Flexora | **Posteriores biarticulares** · Bíceps femoral, cabeça curta | Glúteo máximo |
| Flexão de quadril com caneleira | Flexão de quadril | **Flexores do quadril** | Reto femoral |
| Flexão de quadril com elástico | Flexão de quadril | **Flexores do quadril** | Reto femoral |
| Flexão de quadril unilateral na polia | Flexão de quadril | **Flexores do quadril** | Reto femoral |
| Flexão em parada de mãos | Flexão vertical | **Ombro anterior** | Ombro lateral · Tríceps, lateral e medial |
| Flexão lateral no banco romano | Abdominal | **Oblíquos** | Lombar |
| Flexão nas argolas | Flexão de braços | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial |
| Flexão pike | Flexão vertical | **Ombro anterior** | Ombro lateral · Tríceps, lateral e medial |
| Flexão plantar com elástico | Panturrilha | **Gastrocnêmio** · Sóleo | — |
| Flexão pliométrica | Flexão de braços | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial |
| Frog pump | Elevação pélvica | **Glúteo máximo** | — |
| Frog pump com halter | Elevação pélvica | **Glúteo máximo** | — |
| Front lever | Lever | **Dorsais** · Reto abdominal | Ombro posterior |
| Front lever agrupado | Lever | **Dorsais** · Reto abdominal | Ombro posterior |
| Front rack carry com kettlebells | Transporte de carga | **Core profundo** | Ombro anterior · Trapézio superior |
| Front rack carry unilateral | Transporte de carga | **Core profundo** | Ombro anterior · Trapézio superior |
| Glute-ham raise | Flexora | **Posteriores biarticulares** · Bíceps femoral, cabeça curta | Glúteo máximo |
| Glúteo quatro apoios com elástico | Glúteo coice | **Glúteo máximo** | Posteriores biarticulares |
| Good morning com elástico | Levantamento terra | **Posteriores biarticulares** · Glúteo máximo | Adutor magno · Lombar |
| Good morning com safety bar | Levantamento terra | **Posteriores biarticulares** · Glúteo máximo | Adutor magno · Lombar |
| Good morning no Smith | Levantamento terra | **Posteriores biarticulares** · Glúteo máximo | Adutor magno · Lombar |
| Good morning sentado com barra | Levantamento terra | **Posteriores biarticulares** · Glúteo máximo | Adutor magno · Lombar |
| Hand grip | Pegada | **Flexores do antebraço** | — |
| Hang clean com barra | Clean | **Vastos** · Glúteo máximo | Lombar · Ombro anterior · Posteriores biarticulares · Trapézio superior |
| Hang power clean com barra | Clean | **Vastos** · Glúteo máximo | Lombar · Ombro anterior · Posteriores biarticulares · Trapézio superior |
| Hang power snatch com barra | Snatch | **Vastos** · Glúteo máximo | Lombar · Ombro anterior · Posteriores biarticulares · Trapézio superior |
| Hang snatch com barra | Snatch | **Vastos** · Glúteo máximo | Lombar · Ombro anterior · Posteriores biarticulares · Trapézio superior |
| Hiperextensão reversa na máquina | Extensão lombar | **Glúteo máximo** · Posteriores biarticulares | Lombar |
| Hollow hold | Abdominal | **Reto abdominal** · Flexores do quadril | Core profundo |
| Hollow rock | Abdominal | **Reto abdominal** · Flexores do quadril | Core profundo |
| Jerk com kettlebells | Jerk | **Vastos** | Glúteo máximo · Ombro anterior · Tríceps, lateral e medial |
| Jerk unilateral com halter | Jerk | **Vastos** | Glúteo máximo · Ombro anterior · Tríceps, lateral e medial |
| Kettlebell swing alternado | Swing | **Glúteo máximo** · Posteriores biarticulares | Lombar |
| Kettlebell swing americano | Swing | **Glúteo máximo** · Posteriores biarticulares | Lombar |
| Kettlebell swing russo | Swing | **Glúteo máximo** · Posteriores biarticulares | Lombar |
| Kettlebell swing unilateral | Swing | **Glúteo máximo** · Posteriores biarticulares | Lombar |
| Leg press vertical | Leg press | **Vastos** | Adutor magno · Glúteo máximo |
| Leg press vertical unilateral | Leg press | **Vastos** | Adutor magno · Glúteo máximo |
| Levantamento terra com déficit | Levantamento terra | **Glúteo máximo** · Lombar | Adutor magno · Posteriores biarticulares · Vastos |
| Levantamento terra com kettlebell | Levantamento terra | **Glúteo máximo** · Lombar | Adutor magno · Posteriores biarticulares · Vastos |
| Levantamento terra com pausa | Levantamento terra | **Glúteo máximo** · Lombar | Adutor magno · Posteriores biarticulares · Vastos |
| Levantamento terra no Smith | Levantamento terra | **Glúteo máximo** · Lombar | Adutor magno · Posteriores biarticulares · Vastos |
| Levantamento terra romeno com elástico | Levantamento terra | **Posteriores biarticulares** · Glúteo máximo | Adutor magno · Lombar |
| Levantamento terra romeno em base escalonada | Levantamento terra | **Posteriores biarticulares** · Glúteo máximo | Adutor magno · Lombar |
| Levantamento terra romeno na polia | Levantamento terra | **Posteriores biarticulares** · Glúteo máximo | Adutor magno · Lombar |
| Levantamento terra romeno unilateral com kettlebell | Levantamento terra | **Posteriores biarticulares** · Glúteo máximo | Adutor magno · Lombar |
| Levantamento terra romeno unilateral na polia | Levantamento terra | **Posteriores biarticulares** · Glúteo máximo | Adutor magno · Lombar |
| L-sit | Abdominal | **Reto abdominal** · Flexores do quadril | Core profundo |
| L-sit na barra fixa | Abdominal | **Reto abdominal** · Flexores do quadril | Core profundo |
| Marcha de flexores do quadril com elástico | Flexão de quadril | **Flexores do quadril** | Reto femoral |
| Medicine ball slam | Arremesso de bola medicinal | **Ombro anterior** | Peito médio e inferior · Reto abdominal |
| Mergulho nas argolas | Mergulho | **Peito médio e inferior** · Tríceps, lateral e medial | Ombro anterior |
| Mergulho nas paralelas com tronco vertical | Mergulho | **Tríceps, lateral e medial** | Ombro anterior · Peito médio e inferior |
| Mesa flexora alternada | Flexora | **Posteriores biarticulares** · Bíceps femoral, cabeça curta | — |
| Monster walk com miniband | Abdução de quadril | **Glúteo médio e mínimo** | — |
| Mountain climber | Mountain climber | **Reto abdominal** | Core profundo · Flexores do quadril |
| Mountain climber com discos deslizantes | Mountain climber | **Reto abdominal** | Core profundo · Flexores do quadril |
| Mountain climber cruzado | Mountain climber | **Reto abdominal** | Core profundo · Flexores do quadril |
| Mountain climber por tempo | Mountain climber | **Reto abdominal** | Core profundo · Flexores do quadril |
| Muscle-up na barra fixa | Muscle-up | **Dorsais** | Bíceps · Braquial · Braquiorradial · Ombro anterior · Peito médio e inferior · Romboides · Tríceps, lateral e medial |
| Muscle-up nas argolas | Muscle-up | **Dorsais** | Bíceps · Braquial · Braquiorradial · Ombro anterior · Peito médio e inferior · Romboides · Tríceps, lateral e medial |
| Pallof press ajoelhado na polia | Abdominal | **Oblíquos** | Core profundo |
| Pallof press com elástico | Abdominal | **Oblíquos** | Core profundo |
| Pallof press isométrico com elástico | Abdominal | **Oblíquos** | Core profundo |
| Pallof press isométrico na polia | Abdominal | **Oblíquos** | Core profundo |
| Pallof press semiajoelhado na polia | Abdominal | **Oblíquos** | Core profundo |
| Panturrilha com peso corporal | Panturrilha | **Gastrocnêmio** · Sóleo | — |
| Panturrilha donkey | Panturrilha | **Gastrocnêmio** · Sóleo | — |
| Panturrilha em pé com barra | Panturrilha | **Gastrocnêmio** · Sóleo | — |
| Panturrilha unilateral com peso corporal | Panturrilha | **Gastrocnêmio** · Sóleo | — |
| Parada de mãos isométrica | Parada de mãos | **Ombro anterior** | Core profundo · Tríceps, lateral e medial |
| Parada de mãos livre | Parada de mãos | **Ombro anterior** | Core profundo · Tríceps, lateral e medial |
| Pinça com anilha | Pegada | **Flexores do antebraço** | — |
| Pistol squat | Agachamento | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo |
| Planche | Planche | **Ombro anterior** | Reto abdominal · Serrátil anterior · Tríceps, lateral e medial |
| Polichinelo | Polichinelo | **Panturrilhas** | Glúteo médio e mínimo · Ombro lateral |
| Polichinelo por tempo | Polichinelo | **Panturrilhas** | Glúteo médio e mínimo · Ombro lateral |
| Ponte de glúteos com halter | Elevação pélvica | **Glúteo máximo** | — |
| Ponte de glúteos com miniband | Elevação pélvica | **Glúteo máximo** | — |
| Ponte de glúteos isométrica | Elevação pélvica | **Glúteo máximo** | — |
| Ponte de glúteos unilateral | Elevação pélvica | **Glúteo máximo** | — |
| Power clean com barra | Clean | **Vastos** · Glúteo máximo | Lombar · Ombro anterior · Posteriores biarticulares · Trapézio superior |
| Power jerk com barra | Jerk | **Vastos** | Glúteo máximo · Ombro anterior · Tríceps, lateral e medial |
| Power snatch com barra | Snatch | **Vastos** · Glúteo máximo | Lombar · Ombro anterior · Posteriores biarticulares · Trapézio superior |
| Prancha alta | Abdominal | **Reto abdominal** · Core profundo | Oblíquos |
| Prancha body saw | Abdominal | **Reto abdominal** · Core profundo | Oblíquos |
| Prancha com arraste de halter | Abdominal | **Reto abdominal** · Core profundo | Oblíquos |
| Prancha com círculos na bola suíça | Abdominal | **Reto abdominal** · Core profundo | Oblíquos |
| Prancha com joelhos apoiados | Abdominal | **Reto abdominal** · Core profundo | Oblíquos |
| Prancha com toque alternado nos ombros | Abdominal | **Reto abdominal** · Core profundo | Oblíquos |
| Prancha Copenhagen | Adução de quadril | **Adutores** | Oblíquos |
| Prancha Copenhagen com joelho apoiado | Adução de quadril | **Adutores** | Oblíquos |
| Prancha lateral com braço estendido | Abdominal | **Oblíquos** | Core profundo |
| Prancha lateral com elevação de quadril | Abdominal | **Oblíquos** | Core profundo |
| Prancha lateral com halter | Abdominal | **Oblíquos** | Core profundo |
| Prancha lateral com joelho apoiado | Abdominal | **Oblíquos** | Core profundo |
| Prancha na bola suíça | Abdominal | **Reto abdominal** · Core profundo | Oblíquos |
| Prancha reversa | Abdominal | **Glúteo máximo** | Core profundo · Lombar |
| Prancha RKC | Abdominal | **Reto abdominal** · Core profundo | Oblíquos |
| Prancha sobe e desce | Abdominal | **Reto abdominal** · Core profundo | Oblíquos |
| Pronação e supinação de antebraço com halter | Punho e antebraço | **Pronadores do antebraço** · Supinador | — |
| Pular corda | Pular corda | **Panturrilhas** | Quadríceps |
| Pulldown unilateral com braço estendido | Pullover | **Dorsais** | Tríceps, cabeça longa |
| Pullover com barra | Pullover | **Peito médio e inferior** | Dorsais · Tríceps, cabeça longa |
| Pullover com elástico | Pullover | **Dorsais** | Peito médio e inferior · Tríceps, cabeça longa |
| Pullover deitado na polia | Pullover | **Dorsais** | Peito médio e inferior · Tríceps, cabeça longa |
| Pull-through na polia | Glúteo coice | **Glúteo máximo** · Posteriores biarticulares | Adutor magno |
| Push jerk com barra | Jerk | **Vastos** | Glúteo máximo · Ombro anterior · Tríceps, lateral e medial |
| Push press com barra | Desenvolvimento | **Ombro anterior** | Ombro lateral · Tríceps, lateral e medial |
| Puxada unilateral ajoelhada na polia | Puxada | **Dorsais** | Bíceps · Braquial · Braquiorradial · Romboides |
| Puxada vertical alternada na máquina | Puxada | **Dorsais** | Bíceps · Braquial · Braquiorradial · Romboides |
| Puxada vertical com elástico | Puxada | **Dorsais** | Bíceps · Braquial · Braquiorradial · Romboides |
| Puxada vertical unilateral com elástico | Puxada | **Dorsais** | Bíceps · Braquial · Braquiorradial · Romboides |
| Puxar trenó com corda | Trenó | **Dorsais** | Bíceps · Braquial · Braquiorradial · Romboides |
| Remada alta com elástico | Remada alta | **Ombro lateral** | Trapézio superior |
| Remada alta no Smith | Remada alta | **Ombro lateral** | Trapézio superior |
| Remada alternada na máquina | Remada | **Romboides** · Dorsais | Bíceps · Braquial · Braquiorradial · Ombro posterior · Trapézio médio e inferior |
| Remada com barra no banco elevado | Remada | **Romboides** · Dorsais | Bíceps · Braquial · Braquiorradial · Ombro posterior · Trapézio médio e inferior |
| Remada com elástico | Remada | **Dorsais** | Bíceps · Braquial · Braquiorradial · Ombro posterior · Romboides · Trapézio médio e inferior |
| Remada curvada alternada com halteres | Remada | **Romboides** · Dorsais | Bíceps · Braquial · Braquiorradial · Lombar · Ombro posterior · Trapézio médio e inferior |
| Remada em pé na polia | Remada | **Dorsais** | Bíceps · Braquial · Braquiorradial · Ombro posterior · Romboides · Trapézio médio e inferior |
| Remada invertida na fita de suspensão | Remada | **Romboides** · Dorsais | Bíceps · Braquial · Braquiorradial · Ombro posterior · Trapézio médio e inferior |
| Remada invertida nas argolas | Remada | **Romboides** · Dorsais | Bíceps · Braquial · Braquiorradial · Ombro posterior · Trapézio médio e inferior |
| Remada Meadows | Remada | **Romboides** · Dorsais | Bíceps · Braquial · Braquiorradial · Lombar · Ombro posterior · Trapézio médio e inferior |
| Remada unilateral com elástico | Remada | **Dorsais** | Bíceps · Braquial · Braquiorradial · Ombro posterior · Romboides · Trapézio médio e inferior |
| Remada unilateral com halter no banco inclinado | Remada | **Romboides** · Dorsais | Bíceps · Braquial · Braquiorradial · Ombro posterior · Trapézio médio e inferior |
| Remada unilateral com kettlebell | Remada | **Dorsais** | Bíceps · Braquial · Braquiorradial · Ombro posterior · Romboides · Trapézio médio e inferior |
| Remada unilateral em pé na polia | Remada | **Dorsais** | Bíceps · Braquial · Braquiorradial · Ombro posterior · Romboides · Trapézio médio e inferior |
| Remo ergométrico | Remo ergométrico | **Dorsais** | Antebraços · Glúteos · Quadríceps · Romboides |
| Renegade row | Remada | **Dorsais** | Bíceps · Braquial · Braquiorradial · Core profundo · Oblíquos · Ombro posterior · Romboides · Trapézio médio e inferior |
| Reverse Nordic curl | Cadeira extensora | **Reto femoral** · Vastos | — |
| Rollout abdominal com barra | Abdominal | **Reto abdominal** | Core profundo · Oblíquos |
| Rollout abdominal na bola suíça | Abdominal | **Reto abdominal** | Core profundo · Oblíquos |
| Rollout abdominal na fita de suspensão | Abdominal | **Reto abdominal** | Core profundo · Oblíquos |
| Rosca de punho | Punho e antebraço | **Flexores do antebraço** | — |
| Rosca de punho com barra atrás do corpo | Punho e antebraço | **Flexores do antebraço** | — |
| Rosca de punho na polia | Punho e antebraço | **Flexores do antebraço** | — |
| Rosca direta com elástico | Rosca | **Bíceps** · Braquial | Braquiorradial |
| Rosca direta na polia com barra W | Rosca | **Bíceps** · Braquial | Braquiorradial |
| Rosca drag com barra | Rosca | **Bíceps** · Braquial | Braquiorradial |
| Rosca martelo cruzada com halteres | Rosca | **Braquial** | Bíceps · Braquiorradial |
| Rosca martelo inclinada com halteres | Rosca | **Braquial** | Bíceps · Braquiorradial |
| Rosca martelo unilateral com halter | Rosca | **Braquial** | Bíceps · Braquiorradial |
| Rosca Scott | Rosca | **Bíceps** · Braquial | Braquiorradial |
| Rosca Scott na polia | Rosca | **Bíceps** · Braquial | Braquiorradial |
| Rosca spider com barra W | Rosca | **Bíceps** · Braquial | Braquiorradial |
| Rosca unilateral com elástico | Rosca | **Bíceps** · Braquial | Braquiorradial |
| Rosca Zottman com halteres | Rosca | **Bíceps** · Braquial · Braquiorradial | — |
| Rotação cubana com halteres | Rotação de ombro | **Rotadores externos do ombro** | Ombro lateral · Trapézio superior |
| Rotação de pernas deitado | Abdominal | **Oblíquos** | Reto abdominal |
| Rotação de pernas na barra fixa | Abdominal | **Oblíquos** | Reto abdominal |
| Rotação diagonal com bola medicinal | Abdominal | **Oblíquos** | Reto abdominal |
| Rotação diagonal com elástico | Abdominal | **Oblíquos** | Reto abdominal |
| Rotação diagonal na polia baixa | Abdominal | **Oblíquos** | Reto abdominal |
| Rotação externa de ombro a 90° na polia | Rotação de ombro | **Rotadores externos do ombro** | — |
| Russian twist com bola medicinal | Abdominal | **Oblíquos** | Reto abdominal |
| Salto em profundidade | Salto | **Vastos** | Gastrocnêmio · Glúteo máximo · Sóleo |
| Salto horizontal | Salto | **Vastos** | Gastrocnêmio · Glúteo máximo · Sóleo |
| Salto lateral do patinador | Salto | **Vastos** | Gastrocnêmio · Glúteo máximo · Sóleo |
| Salto na caixa | Salto | **Vastos** | Gastrocnêmio · Glúteo máximo · Sóleo |
| Saltos pogo | Salto | **Vastos** | Gastrocnêmio · Glúteo máximo · Sóleo |
| Salto unilateral na caixa | Salto | **Vastos** | Gastrocnêmio · Glúteo máximo · Sóleo |
| Salto vertical | Salto | **Vastos** | Gastrocnêmio · Glúteo máximo · Sóleo |
| Shrimp squat | Agachamento | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo |
| Sissy squat | Agachamento | **Vastos** · Reto femoral | — |
| Snatch alternado com halter | Snatch | **Vastos** · Glúteo máximo | Lombar · Ombro anterior · Posteriores biarticulares · Trapézio superior |
| Snatch com barra | Snatch | **Vastos** · Glúteo máximo | Lombar · Ombro anterior · Posteriores biarticulares · Trapézio superior |
| Snatch unilateral com halter | Snatch | **Vastos** · Glúteo máximo | Lombar · Ombro anterior · Posteriores biarticulares · Trapézio superior |
| Snatch unilateral com kettlebell | Snatch | **Vastos** · Glúteo máximo | Lombar · Ombro anterior · Posteriores biarticulares · Trapézio superior |
| Split jerk com barra | Jerk | **Vastos** | Glúteo máximo · Ombro anterior · Tríceps, lateral e medial |
| Subida alternada no banco | Subida no banco | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo |
| Subida lateral no banco | Subida no banco | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo |
| Subida no banco com barra | Subida no banco | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo |
| Subida no banco no Smith | Subida no banco | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo |
| Suitcase carry com halter | Transporte de carga | **Flexores do antebraço** · Oblíquos | Core profundo · Trapézio superior |
| Suitcase carry com kettlebell | Transporte de carga | **Flexores do antebraço** · Oblíquos | Core profundo · Trapézio superior |
| Superman | Extensão lombar | **Lombar** | Glúteo máximo · Posteriores biarticulares |
| Superman isométrico | Extensão lombar | **Lombar** | Glúteo máximo · Posteriores biarticulares |
| Supino declinado no Smith | Supino | **Peito médio e inferior** | Ombro anterior · Tríceps, lateral e medial |
| Supino em pé com elástico | Supino | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial |
| Supino em pé na polia | Supino | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial |
| Supino inclinado alternado com halteres | Supino | **Peito superior** | Ombro anterior · Peito médio e inferior · Tríceps, lateral e medial |
| Supino inclinado unilateral com halter | Supino | **Peito superior** | Ombro anterior · Peito médio e inferior · Tríceps, lateral e medial |
| Supino no chão com barra | Supino | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial |
| Supino no chão com halteres | Supino | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial |
| Supino reto alternado com halteres | Supino | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial |
| Supino reto com barra e pausa | Supino | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial |
| Supino reto com kettlebells | Supino | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial |
| Supino reto na polia | Supino | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial |
| Supino reto unilateral com halter | Supino | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial |
| Supino unilateral em pé na polia | Supino | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial |
| Supino unilateral no chão com halter | Supino | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial |
| Swing com halter | Swing | **Glúteo máximo** · Posteriores biarticulares | Lombar |
| Thruster com barra | Thruster | **Vastos** · Glúteo máximo · Ombro anterior | Adutor magno · Tríceps, lateral e medial |
| Thruster com halteres | Thruster | **Vastos** · Glúteo máximo · Ombro anterior | Adutor magno · Tríceps, lateral e medial |
| Thruster com kettlebells | Thruster | **Vastos** · Glúteo máximo · Ombro anterior | Adutor magno · Tríceps, lateral e medial |
| Thruster unilateral com halter | Thruster | **Vastos** · Glúteo máximo · Ombro anterior | Adutor magno · Tríceps, lateral e medial |
| Toes to bar | Abdominal | **Reto abdominal** · Flexores do quadril | Oblíquos |
| Transporte com kettlebells acima da cabeça | Transporte de carga | **Core profundo** | Ombro anterior · Trapézio superior |
| Transporte de saco abraçado | Transporte de carga | **Core profundo** | Ombro anterior · Trapézio superior |
| Transporte unilateral com halter acima da cabeça | Transporte de carga | **Core profundo** | Ombro anterior · Trapézio superior |
| Tríceps coice com halteres | Tríceps | **Tríceps, lateral e medial** | Tríceps, cabeça longa |
| Tríceps com elástico | Tríceps | **Tríceps, lateral e medial** · Tríceps, cabeça longa | — |
| Tríceps francês com elástico | Tríceps | **Tríceps, cabeça longa** · Tríceps, lateral e medial | — |
| Tríceps testa no banco inclinado com barra W | Tríceps | **Tríceps, cabeça longa** · Tríceps, lateral e medial | — |
| Tríceps testa unilateral com halter | Tríceps | **Tríceps, cabeça longa** · Tríceps, lateral e medial | — |
| Tríceps unilateral supinado na polia | Tríceps | **Tríceps, lateral e medial** · Tríceps, cabeça longa | — |
| Tuck planche | Planche | **Ombro anterior** | Reto abdominal · Serrátil anterior · Tríceps, lateral e medial |
| Turkish get-up com halter | Turkish get-up | **Core profundo** | Glúteo máximo · Oblíquos · Ombro anterior · Vastos |
| Turkish get-up com kettlebell | Turkish get-up | **Core profundo** | Glúteo máximo · Oblíquos · Ombro anterior · Vastos |
| Wall ball | Arremesso de bola medicinal | **Ombro anterior** | Peito médio e inferior · Reto abdominal |
| Wrist roller | Pegada | **Flexores do antebraço** · Extensores do antebraço | — |
| Z press com barra | Desenvolvimento | **Ombro anterior** | Ombro lateral · Tríceps, lateral e medial |

## 12. Escolhas de produto e lacunas conhecidas

**Escolhas de produto.** Podem ser criticadas, mas não são erro científico por si:

- O histórico é mostrado com a participação de hoje, para comparar épocas. A do dia de cada treino é uma opção.
- Só um músculo é o principal. Ele define onde o exercício aparece na biblioteca e a conta da aba Plano.
- O app não corrige sozinho uma participação que a pessoa ajustou.
- Fatores de fábrica são só 1 e 0,5, para não sugerir uma precisão que não existe.

**O que ficou de fora de propósito**

| Item | Motivo |
| --- | --- |
| Esforço (RIR), séries de aquecimento e cadência | O app não tem esses campos |
| Bi-set, drop-set e outros métodos | Fora do escopo atual |
| Fibulares, pescoço, levantador da escápula, tensor da fáscia lata, quadrado lombar, redondo maior e supraespinal | Sem exercício próprio na biblioteca ou sem estudo para o fator |
| Cabeças do bíceps nas regras | Sem estudo que as separe |
| Exercícios aeróbicos e de potência | Fora da biblioteca |
| Marcos de volume por músculo | O app não prescreve |

**Limites deste material**

- Nenhum profissional de educação física revisou as regras.
- Os estudos foram lidos pelo resumo.
- Os motivos são frases curtas para leigos. Eles simplificam, e a avaliação deve dizer quando a simplificação engana.

## 13. Códigos para propor mudanças

**Uma regra por linha**, com estes campos, separados por ` | `:

```
id | exercício | tipos | quando | efeito | ordem | confiança | evidência | motivo
```

- **tipos:** `*` para todos, ou os nomes dos tipos.
- **quando:** condições separadas por `;` (todas precisam valer). Dentro de uma, `|` quer dizer "ou". Vazio vale sempre.
- **efeito:** `MUSCULO:100` é 1, `:50` é 0,5 e `:0` tira. `!` marca o principal. `=` no começo substitui a participação inteira; sem ele, só mudam os músculos citados.
- **confiança:** `HIGH`, `MEDIUM` ou `LOW`.

Como a remada com o cotovelo rente está escrita hoje:

```
REMADA_RENTE | remada | * | elbow=tucked | LATS:100!,RHOMBOIDS:50,TRAPS_MID_LOWER:50,REAR_DELTS:50 | 30 | MEDIUM | ROW_EMG_01 | Cotovelo rente ao corpo: o dorsal é o principal, seja qual for a posição da mão.
```

**Músculos**

| Código | Nome no app |
| --- | --- |
| `CHEST` | Peito |
| `CHEST_UPPER` | Peito superior |
| `CHEST_MID_LOWER` | Peito médio e inferior |
| `BACK` | Costas |
| `LATS` | Dorsais |
| `UPPER_BACK` | Parte superior das costas (fora das escolhas) |
| `LOWER_BACK` | Lombar |
| `TRAPS` | Trapézio |
| `SHOULDERS` | Ombros |
| `FRONT_DELTS` | Ombro anterior |
| `SIDE_DELTS` | Ombro lateral |
| `REAR_DELTS` | Ombro posterior |
| `ROTATOR_CUFF` | Manguito rotador (fora das escolhas) |
| `BICEPS` | Bíceps |
| `TRICEPS` | Tríceps |
| `FOREARMS` | Antebraços |
| `ABS` | Abdômen |
| `QUADS` | Quadríceps |
| `HAMSTRINGS` | Posteriores de coxa |
| `GLUTES` | Glúteos |
| `CALVES` | Panturrilhas |
| `ADDUCTORS` | Adutores |
| `ABDUCTORS` | Abdutores (fora das escolhas) |
| `TRAPS_UPPER` | Trapézio superior |
| `TRAPS_MID_LOWER` | Trapézio médio e inferior |
| `BICEPS_LONG` | Bíceps, cabeça longa |
| `BICEPS_SHORT` | Bíceps, cabeça curta |
| `BRACHIALIS` | Braquial |
| `TRICEPS_LONG` | Tríceps, cabeça longa |
| `TRICEPS_LATERAL_MEDIAL` | Tríceps, lateral e medial |
| `FOREARM_FLEXORS` | Flexores do antebraço |
| `FOREARM_EXTENSORS` | Extensores do antebraço |
| `BRACHIORADIALIS` | Braquiorradial |
| `RECTUS_ABDOMINIS` | Reto abdominal |
| `OBLIQUES` | Oblíquos |
| `DEEP_CORE` | Core profundo |
| `RECTUS_FEMORIS` | Reto femoral |
| `VASTI` | Vastos |
| `GLUTE_MAX` | Glúteo máximo |
| `GLUTE_MED_MIN` | Glúteo médio e mínimo |
| `GASTROCNEMIUS` | Gastrocnêmio |
| `SOLEUS` | Sóleo |
| `TIBIALIS` | Tibial anterior |
| `RHOMBOIDS` | Romboides |
| `EXTERNAL_ROTATORS` | Rotadores externos do ombro |
| `SUBSCAPULARIS` | Subescapular |
| `SERRATUS` | Serrátil anterior |
| `PRONATORS` | Pronadores do antebraço |
| `SUPINATOR` | Supinador |
| `HIP_FLEXORS` | Flexores do quadril |
| `HAMSTRINGS_BIARTICULAR` | Posteriores biarticulares |
| `BICEPS_FEMORIS_SHORT` | Bíceps femoral, cabeça curta |
| `ADDUCTOR_MAGNUS` | Adutor magno |
| `ADDUCTORS_OTHER` | Outros adutores |

**Características**

| Característica | Códigos e opções |
| --- | --- |
| Abertura da pegada | `width=narrow` fechada · `width=medium` média · `width=wide` aberta |
| Como fica a sua mão? | `grip=pronated` pronada · `grip=semi_pronated` semipronada · `grip=neutral` neutra · `grip=semi_supinated` semissupinada · `grip=supinated` supinada · `grip=rotating` pegada que gira · `grip=mixed` mista |
| Pegador | `handle=straight_bar` barra reta · `handle=v_bar` barra v · `handle=rope` corda · `handle=triangle` triângulo · `handle=ring` argola · `handle=single` manopla individual · `handle=swivel` manopla giratória · `handle=strap` alça de nylon · `handle=long_bar` barra longa reta · `handle=angled_bar` barra longa angulada · `handle=w_bar` barra w · `handle=multi_bar` barra multipegadas · `handle=neutral_bar` barra neutra aberta · `handle=single_rope` corda simples · `handle=pair` par de manoplas · `handle=cuff` braçadeira · `handle=ankle_strap` tornozeleira · `handle=fixed` pegador fixo da máquina · `handle=pad` apoio almofadado |
| Forma de segurar | `grasp=thumb` com o polegar em volta · `grasp=thumbless` sem o polegar · `grasp=hook` pegada gancho · `grasp=straps` com straps |
| Por onde passa o seu cotovelo? | `elbow=tucked` cotovelo rente · `elbow=mid` cotovelo intermediário · `elbow=flared` cotovelo aberto |
| Para onde as mãos vão no fim da puxada. | `pull=hip` puxando ao quadril · `pull=abdomen` puxando ao abdômen · `pull=chest` puxando ao peito · `pull=face` puxando ao rosto |
| Onde o braço fica em relação ao tronco, do ombro ao cotovelo. | `arm=front` braço à frente · `arm=side` braço ao lado · `arm=behind` braço atrás · `arm=overhead` braço acima da cabeça · `arm=abducted` braço aberto para o lado |
| Posição do corpo | `position=standing` em pé · `position=seated` sentado · `position=lying` deitado · `position=kneeling` ajoelhado · `position=half_kneeling` meio ajoelhado · `position=all_fours` quatro apoios · `position=prone` de bruços · `position=side` de lado · `position=hanging` suspenso |
| Como fica o seu tronco? | `trunk=upright` tronco ereto · `position=inclined` tronco inclinado · `trunk=horizontal` tronco na horizontal |
| Qual é a inclinação do banco? | `bench=decline` banco declinado · `bench=0` banco a 0° · `bench=15` banco a 15° · `bench=30` banco a 30° · `bench=45` banco a 45° · `bench=60` banco a 60° · `bench=75` banco a 75° · `bench=90` banco a 90° |
| Apoio do corpo | `support=none` sem apoio · `position=chest_supported` peito apoiado · `support=back` costas apoiadas · `support=hand` mão apoiada · `support=forearm` antebraço apoiado · `support=arm` braço apoiado · `support=knee` joelho apoiado · `support=hand_knee` mão e joelho apoiados · `support=hip` quadril apoiado · `support=preacher` banco scott |
| Escápulas | `scapula=free` escápulas livres · `scapula=active` escápulas até o fim · `scapula=fixed` escápulas paradas |
| Você gira as mãos para trás no fim? | `rotation=external` rotação externa no fim · `rotation=none` sem rotação no fim |
| O que se move? | `motion=spine` dobrando a coluna · `motion=hip` movendo só o quadril |
| Posição dos pés | `feet=high` pés altos · `feet=centered` pés centralizados · `feet=low` pés baixos |
| Abertura dos pés | `feet=close` pés próximos · `stance=hip` pés na largura do quadril · `stance=shoulder` pés na largura dos ombros · `feet=wide` pés afastados |
| Pontas dos pés | `toes=forward` pontas para a frente · `toes=out` pontas para fora · `toes=in` pontas para dentro |
| Calcanhares | `heel=flat` calcanhares no chão · `heel=raised` calcanhares elevados |
| Qual é o tamanho da passada? | `step=short` passada curta · `step=medium` passada média · `step=long` passada longa |
| Como fica o seu joelho? | `knee=straight` joelhos quase estendidos · `knee=moderate` joelhos pouco dobrados · `knee=bent` joelhos dobrados |
| O ângulo entre o assento e o encosto, não o do trilho da máquina. | `backrest=90` encosto reto · `backrest=mid` encosto intermediário · `backrest=reclined` encosto reclinado |
| Posição da carga | `load=high_bar` barra alta nas costas · `load=low_bar` barra baixa nas costas · `load=front` carga à frente · `load=behind` carga atrás do corpo · `load=sides` carga ao lado do corpo · `load=same_side` carga no lado que trabalha · `load=opposite` carga no lado oposto · `load=overhead` carga acima da cabeça · `load=hip` carga no quadril |
| Até onde você desce? | `depth=partial` até acima da paralela · `depth=parallel` até a paralela · `depth=deep` até abaixo da paralela |
| Em que altura está a polia? | `pulley=low` polia baixa · `pulley=hand` polia na altura da mão · `pulley=mid` polia média · `pulley=chest` polia na altura do peito · `pulley=face` polia na altura do rosto · `pulley=high` polia alta |
| Caminho do cabo | `route=front` cabo à frente do corpo · `route=behind` cabo atrás do corpo · `route=cross` cabo cruzando o corpo · `route=same` cabo do mesmo lado · `route=legs` cabo entre as pernas |
| Trajeto da máquina | `path=converging` trajeto convergente · `path=diverging` trajeto divergente · `path=straight` trajeto reto |
| Amplitude | `range=full` amplitude completa · `range=lengthened` parcial alongada · `range=middle` parcial no meio · `range=shortened` parcial encurtada · `range=isometric` isometria |
| Alivia o peso do corpo. | `assist=machine` com ajuda da máquina · `assist=band` com ajuda do elástico · `assist=partner` com ajuda de outra pessoa |
