# Variações e ativação muscular

Como o LogGym organiza músculos, exercícios e variações, quais combinações existem e o que cada uma muda na conta das séries.

- **Vale para** a versão 1.2.0, com o catálogo v12. Tabelas tiradas em 30/12/2026 das [regras do app](../app/src/main/resources/com/loggym/data/seed/muscle_rules.tsv), pelo mesmo cálculo que ele usa. Se as regras mudarem, este documento precisa ser refeito.
- **Decisões por trás:** [regras de participação](decisoes/regras-de-participacao.md), [características](decisoes/caracteristicas-da-variacao.md) e [séries diretas](decisoes/musculos-e-series-diretas.md).

| Quero saber | Vá para |
| --- | --- |
| Como a série é contada | [A conta](#1-a-conta) |
| Quais músculos existem e o que treina cada um | [Músculos](#2-músculos) |
| O que forma uma variação | [Como uma variação é montada](#3-como-uma-variação-é-montada) |
| O que muda e o que não muda a ativação | [O que muda a ativação](#4-o-que-muda-a-ativação) |
| Todas as características e opções | [Características](#5-características) |
| Um exercício específico | [Exercício por exercício](#7-exercício-por-exercício) |

## 1. A conta

Cada série conta para cada músculo conforme a **participação** dele no exercício:

| Participação | Nome no app | Quando se usa |
| --- | --- | --- |
| 1 | Série **direta** | O músculo é o alvo ou trabalha tanto quanto ele |
| 0,5 | Série **indireta** | O músculo ajuda |
| Ausente | Não conta | O músculo não trabalha o bastante para contar |

- **Um exercício pode ter mais de um músculo com 1.** O **principal** é um só e define onde o exercício aparece na biblioteca.
- **Num grupo, vale a maior participação entre as partes dele, sem somar.** Quatro séries de tríceps contam 4 em Tríceps, e não 8, mesmo com cabeça longa e lateral e medial valendo 1.
- **A pessoa pode trocar qualquer valor**, de 0 a 1, com até duas casas. O app nunca desfaz o que ela ajustou.
- **1 e 0,5 são uma convenção para contar séries, não uma medida do músculo.** Nenhum estudo valida esses valores exercício por exercício.

Exemplo, com 3 séries de leg press sem profundidade informada: Vastos 3 diretas; Glúteo máximo e Adutor magno 1,5 indiretas cada. Com "abaixo da paralela", o Glúteo máximo passa a 3 diretas.

## 2. Músculos

Os grupos estão em negrito e as partes deles, com ↳. A tabela considera todas as combinações possíveis, e não só as variações prontas: o Adutor magno, por exemplo, só chega a 1 no agachamento abaixo da paralela.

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

- **Um grupo com traços** só recebe séries pelas partes dele. Ele também pode ser marcado direto; aí o app mostra "sem subgrupo".
- **Bíceps** fica sem dividir as cabeças, por falta de estudo que as separe em puxadas, remadas e roscas. As duas cabeças podem ser marcadas à mão.
- **Fora das escolhas**, mas mantidos onde já estavam marcados: Parte superior das costas, Manguito rotador e Abdutores.
- **Sem linha própria:** levantador da escápula, tensor da fáscia lata, quadrado lombar, fibulares, pescoço, redondo maior e supraespinal.

**Por função**, em Estatísticas › Músculos, junta músculos de grupos diferentes que fazem o mesmo trabalho. São as mesmas séries vistas de outro jeito, e não somam com os grupos.

| Função | Reúne |
| --- | --- |
| Flexores do cotovelo | Bíceps, Braquial e Braquiorradial |
| Meio das costas | Romboides e Trapézio médio e inferior |
| Extensores do quadril | Glúteo máximo, Posteriores biarticulares e Adutor magno |
| Abdutores do quadril | Glúteo médio e mínimo |
| Tronco | Abdômen e Lombar |

## 3. Como uma variação é montada

| Parte | O que é | Exemplo |
| --- | --- | --- |
| **Exercício** | O movimento. São 38 na biblioteca | Remada |
| **Tipo** | O jeito de fazer | Curvada, Baixa, Serrote |
| **Onde** | O lugar ou apoio, quando não define o tipo | Rosca martelo no Banco Scott |
| **Equipamento** | O que gera a carga. São 23, contando os detalhes da máquina | Polia |
| **Execução** | Bilateral, unilateral ou alternada | Unilateral |
| **Características** | Ajustes finos, todos opcionais. São 28, com 137 opções | Cotovelo rente, puxada ao quadril |

- **A mesma combinação é sempre a mesma variação**, com um histórico só. Mudar qualquer parte dá outra variação, com histórico próprio.
- **Na Rosca e na Flexão de braços, Variação e Onde se combinam.** Martelo no Banco Scott e Scott com a pegada neutra são a mesma variação. [Regra](decisoes/tela-do-exercicio-e-onde.md#ux-fb-65-martelo-no-banco-scott).
- **"Não informado" é diferente de qualquer opção.** O app não supõe a pegada nem o cotovelo.
- **Cada exercício mostra só as características que fazem sentido nele.** As principais ficam à vista, e as outras, em "Mais características".
- **Limites automáticos:** altura da polia e caminho do cabo só aparecem com polia; pegador, com polia, máquina, landmine ou elástico; trajeto, com máquina; abertura da pegada, fora do unilateral.
- **Também dá para sair do pronto:** escolher outro equipamento, criar um tipo ou criar um exercício. Num exercício criado, todas as características ficam disponíveis e a participação é a que a pessoa marcar.

**Quantas combinações existem**

- **328 variações prontas**, com nome, descrição e participação.
- **60.039.556.164 combinações possíveis**, só com os tipos, equipamentos e execuções comuns. O número é grande porque cada característica pode ficar em branco ou receber qualquer opção; muitas não fazem sentido na prática, e o app não impede.
- **Poucas ativações diferentes.** A última coluna mostra quantas participações distintas saem de tudo isso.

| Exercício | Grupo | Tipos | Variações prontas | Combinações possíveis | Ativações diferentes |
| --- | --- | --- | --- | --- | --- |
| [Abdominal](#abdominal) | Abdômen | 21 | 29 | 92.465.280 | 11 |
| [Abdução de quadril](#abdução-de-quadril) | Glúteos | 5 | 5 | 17.760 | 1 |
| [Adução de quadril](#adução-de-quadril) | Adutores | 3 | 3 | 4.200 | 1 |
| [Afundo](#afundo) | Quadríceps | 6 | 13 | 6.589.440 | 8 |
| [Agachamento](#agachamento) | Quadríceps | 9 | 15 | 45.745.920 | 4 |
| [Agachamento búlgaro](#agachamento-búlgaro) | Quadríceps | 1 | 4 | 2.027.520 | 4 |
| [Barra fixa](#barra-fixa) | Costas | 1 | 6 | 1.290.240 | 1 |
| [Cadeira extensora](#cadeira-extensora) | Quadríceps | 1 | 3 | 13.728 | 1 |
| [Crucifixo](#crucifixo) | Peito | 3 | 9 | 22.830.360 | 3 |
| [Crucifixo inverso](#crucifixo-inverso) | Ombros | 4 | 5 | 1.682.856 | 2 |
| [Desenvolvimento](#desenvolvimento) | Ombros | 4 | 12 | 122.921.280 | 4 |
| [Elevação frontal](#elevação-frontal) | Ombros | 1 | 5 | 365.808.960 | 1 |
| [Elevação lateral](#elevação-lateral) | Ombros | 3 | 7 | 117.455.184 | 1 |
| [Elevação pélvica](#elevação-pélvica) | Glúteos | 2 | 7 | 147.840 | 2 |
| [Encolhimento](#encolhimento) | Trapézio | 1 | 5 | 2.389.200 | 2 |
| [Escápulas](#escápulas) | Trapézio | 5 | 6 | 45.904.320 | 5 |
| [Extensão lombar](#extensão-lombar) | Costas | 2 | 3 | 2.160 | 3 |
| [Face pull](#face-pull) | Ombros | 1 | 1 | 5.045.040 | 4 |
| [Flexão de braços](#flexão-de-braços) | Peito | 5 | 7 | 51.072 | 12 |
| [Flexão de quadril](#flexão-de-quadril) | Flexores do quadril | 2 | 3 | 7.920 | 1 |
| [Flexora](#flexora) | Posteriores de coxa | 4 | 8 | 39.552 | 1 |
| [Glúteo coice](#glúteo-coice) | Glúteos | 2 | 5 | 17.472 | 2 |
| [Leg press](#leg-press) | Quadríceps | 2 | 8 | 30.720 | 3 |
| [Levantamento terra](#levantamento-terra) | Posteriores de coxa | 7 | 13 | 73.471.200 | 5 |
| [Mergulho](#mergulho) | Peito | 3 | 5 | 45.696 | 2 |
| [Panturrilha](#panturrilha) | Panturrilhas | 6 | 15 | 397.200 | 3 |
| [Pegada](#pegada) | Antebraços | 3 | 3 | 396 | 2 |
| [Pullover](#pullover) | Peito | 2 | 4 | 26.853.120 | 3 |
| [Punho e antebraço](#punho-e-antebraço) | Antebraços | 6 | 8 | 99.000 | 5 |
| [Puxada](#puxada) | Costas | 2 | 9 | 1.170.892.800 | 2 |
| [Remada](#remada) | Costas | 10 | 23 | 33.156.739.200 | 12 |
| [Remada alta](#remada-alta) | Ombros | 1 | 3 | 780.000 | 1 |
| [Rosca](#rosca) | Bíceps | 9 | 27 | 10.633.675.140 | 3 |
| [Rotação de ombro](#rotação-de-ombro) | Ombros | 3 | 5 | 570.276 | 2 |
| [Subida no banco](#subida-no-banco) | Quadríceps | 1 | 2 | 21.120 | 2 |
| [Supino](#supino) | Peito | 5 | 18 | 139.069.440 | 11 |
| [Tibial](#tibial) | Tibial anterior | 4 | 6 | 32.208 | 1 |
| [Tríceps](#tríceps) | Tríceps | 6 | 18 | 14.004.421.344 | 3 |
| **Total: 38** |  |  | **328** | **60.039.556.164** |  |

## 4. O que muda a ativação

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

## 5. Características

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

## 6. Equipamentos e carga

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

## 7. Exercício por exercício

Como ler cada ficha:

- **Conta 1** traz o principal em negrito e, depois dele, os outros músculos com 1.
- **Várias linhas na mesma célula** são caminhos diferentes para o mesmo resultado. O sinal **+** quer dizer "junto com".
- **"Em qualquer linha acima"** soma o efeito ao resultado que a pessoa já tem. "+ Tríceps" em Conta 1 põe o tríceps em 1, mesmo que ele estivesse em 0,5.
- **O que não aparece na tabela não muda a ativação.** Uma opção mais fraca também some quando outra mais forte já decide.
- **Em "Por quê"**, quando duas regras valem ao mesmo tempo, a de baixo vence.
- **"Execução"** junta as opções de todos os equipamentos daquele tipo.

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

| Quando | Efeito | Motivo | Confiança |
| --- | --- | --- | --- |
| Supra (crunch) | **Reto abdominal 1**, principal; Oblíquos 0,5 | Aproximar as costelas da pelve é ação do reto abdominal, com ajuda dos oblíquos. | Alta |
| Banco declinado · Completo · Remador | **Reto abdominal 1**, principal; Flexores do quadril 0,5; Oblíquos 0,5 | A coluna dobra e o quadril termina a subida, com ajuda dos flexores do quadril. | Média |
| Elevação de joelhos, barra fixa · Elevação de joelhos, cadeira romana · Elevação de pernas, barra fixa · Elevação de pernas, cadeira romana · Elevação de pernas, solo | **Reto abdominal 1**, principal; Flexores do quadril 1; Oblíquos 0,5 | Subir as pernas usa os flexores do quadril. O abdômen só trabalha direto se a pelve também subir. | Baixa |
| Infra (reverso) | **Reto abdominal 1**, principal; Flexores do quadril 0,5; Oblíquos 0,5 | A pelve sobe em direção às costelas: o reto abdominal trabalha direto. | Média |
| Oblíquo · Rotação de tronco · Rotação diagonal · Russian twist | **Oblíquos 1**, principal; Reto abdominal 0,5 | Girar ou inclinar o tronco é ação dos oblíquos. | Média |
| Bicicleta | **Oblíquos 1**, principal; Reto abdominal 1; Flexores do quadril 0,5 | O tronco dobra e gira ao mesmo tempo: oblíquos e reto abdominal trabalham direto. | Média |
| Flexão lateral | **Oblíquos 1**, principal; Lombar 0,5 | Inclinar o tronco de lado é ação dos oblíquos, com ajuda dos músculos ao lado da lombar. | Média |
| Prancha | **Reto abdominal 1**, principal; Core profundo 1; Oblíquos 0,5 | O abdômen inteiro impede a coluna de ceder. | Média |
| Prancha lateral | **Oblíquos 1**, principal; Core profundo 0,5 | De lado, os oblíquos impedem o quadril de cair. | Média |
| Com roda | **Reto abdominal 1**, principal; Core profundo 0,5; Oblíquos 0,5 | O abdômen impede a coluna de ceder enquanto os braços se afastam. | Média |
| Pallof press | **Oblíquos 1**, principal; Core profundo 0,5 | O tronco resiste ao giro do cabo: é trabalho dos oblíquos. | Média |
| Dead bug | **Core profundo 1**, principal; Reto abdominal 0,5 | O tronco fica parado enquanto braços e pernas se movem. | Média |
| Elevação de joelhos, barra fixa · Elevação de joelhos, cadeira romana · Elevação de pernas, barra fixa · Elevação de pernas, cadeira romana · Elevação de pernas, solo · Infra (reverso) — O que se move: a coluna dobra | **Reto abdominal 1**, principal; Flexores do quadril 0,5 | A pelve sobe e a coluna dobra: o reto abdominal trabalha direto. | Média |
| Elevação de joelhos, barra fixa · Elevação de joelhos, cadeira romana · Elevação de pernas, barra fixa · Elevação de pernas, cadeira romana · Elevação de pernas, solo · Infra (reverso) — O que se move: só o quadril | **Flexores do quadril 1**, principal; Reto abdominal 0,5; Oblíquos sai | Só a coxa sobe: os flexores do quadril trabalham direto e o abdômen só segura a pelve. | Média |

<details><summary>As 29 variações prontas do catálogo</summary>

| Variação | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Supra (crunch) · Polia | **Reto abdominal** | Oblíquos |
| Supra (crunch) · Peso corporal | **Reto abdominal** | Oblíquos |
| Elevação de pernas, solo · Peso corporal | **Reto abdominal** · Flexores do quadril | Oblíquos |
| Prancha · Peso corporal | **Reto abdominal** · Core profundo | Oblíquos |
| Prancha lateral · Peso corporal · Unilateral | **Oblíquos** | Core profundo |
| Completo · Peso corporal | **Reto abdominal** | Flexores do quadril · Oblíquos |
| Supra (crunch) · Anilha ou peso extra | **Reto abdominal** | Oblíquos |
| Supra (crunch) · Máquina | **Reto abdominal** | Oblíquos |
| Banco declinado · Peso corporal | **Reto abdominal** | Flexores do quadril · Oblíquos |
| Banco declinado · Anilha ou peso extra | **Reto abdominal** | Flexores do quadril · Oblíquos |
| Elevação de pernas, barra fixa · Peso corporal | **Reto abdominal** · Flexores do quadril | Oblíquos |
| Elevação de joelhos, barra fixa · Peso corporal | **Reto abdominal** · Flexores do quadril | Oblíquos |
| Elevação de joelhos, cadeira romana · Peso corporal | **Reto abdominal** · Flexores do quadril | Oblíquos |
| Elevação de pernas, cadeira romana · Peso corporal | **Reto abdominal** · Flexores do quadril | Oblíquos |
| Infra (reverso) · Peso corporal | **Reto abdominal** | Flexores do quadril · Oblíquos |
| Prancha · Anilha ou peso extra | **Reto abdominal** · Core profundo | Oblíquos |
| Dead bug · Peso corporal · Alternada | **Core profundo** | Reto abdominal |
| Pallof press · Polia · Unilateral | **Oblíquos** | Core profundo |
| Russian twist · Peso corporal · Alternada | **Oblíquos** | Reto abdominal |
| Russian twist · Anilha ou peso extra · Alternada | **Oblíquos** | Reto abdominal |
| Rotação diagonal · Polia alta · Polia · Unilateral | **Oblíquos** | Reto abdominal |
| Rotação de tronco · Máquina · Unilateral | **Oblíquos** | Reto abdominal |
| Rotação de tronco · Polia · Unilateral | **Oblíquos** | Reto abdominal |
| Oblíquo · Peso corporal · Unilateral | **Oblíquos** | Reto abdominal |
| Bicicleta · Peso corporal · Alternada | **Oblíquos** · Reto abdominal | Flexores do quadril |
| Flexão lateral · Um halter · Unilateral | **Oblíquos** | Lombar |
| Flexão lateral · Polia · Unilateral | **Oblíquos** | Lombar |
| Com roda · Peso corporal | **Reto abdominal** | Core profundo · Oblíquos |
| Remador · Peso corporal | **Reto abdominal** | Flexores do quadril · Oblíquos |

</details>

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

| Quando | Efeito | Motivo | Confiança |
| --- | --- | --- | --- |
| Todos os tipos | **Glúteo médio e mínimo 1**, principal | Abrir a coxa para o lado é ação do glúteo médio e mínimo. | Alta |
| Cadeira, tronco inclinado | **Glúteo médio e mínimo 1**, principal | Inclinar o tronco muda o ângulo do quadril, mas nenhum estudo mostra que isole uma parte do glúteo. | Média |

<details><summary>As 5 variações prontas do catálogo</summary>

| Variação | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Cadeira abdutora · Máquina | **Glúteo médio e mínimo** | — |
| Cadeira, tronco inclinado · Máquina | **Glúteo médio e mínimo** | — |
| Em pé · Polia · Unilateral | **Glúteo médio e mínimo** | — |
| Deitada · Caneleira · Unilateral | **Glúteo médio e mínimo** | — |
| Sentada · Elástico | **Glúteo médio e mínimo** | — |

</details>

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

| Quando | Efeito | Motivo | Confiança |
| --- | --- | --- | --- |
| Todos os tipos | **Adutores 1**, principal | Fechar a coxa trabalha todos os adutores. | Alta |

<details><summary>As 3 variações prontas do catálogo</summary>

| Variação | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Cadeira adutora · Máquina | **Adutores** | — |
| Em pé · Polia · Unilateral | **Adutores** | — |
| Deitada · Caneleira · Unilateral | **Adutores** | — |

</details>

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

| Quando | Efeito | Motivo | Confiança |
| --- | --- | --- | --- |
| Todos os tipos | **Vastos 1**, principal; Glúteo máximo 1; Adutor magno 0,5; Glúteo médio e mínimo 0,5 | Vastos e glúteo trabalham direto; o glúteo médio segura o quadril em cada passo. | Média |
| Lateral | **Vastos 1**, principal; Glúteo máximo 1; Adutores 0,5; Glúteo médio e mínimo 0,5 | O passo para o lado alonga todos os adutores da outra perna. | Média |
| Inclinação do tronco: inclinado ou horizontal | **Glúteo máximo 1**, principal | Com o tronco inclinado à frente, o quadril trabalha mais: o glúteo é o principal e os vastos continuam diretos. | Média |
| Passada: longa | **Glúteo máximo 1**, principal | Com a passada longa, o joelho avança menos e o quadril trabalha mais: o glúteo é o principal. | Média |
| Passada: longa + Inclinação do tronco: inclinado ou horizontal | **Glúteo máximo 1**, principal; Vastos 0,5 | Passada longa e tronco inclinado juntos fazem do glúteo o alvo; os vastos passam a ajudar. | Baixa |
| Passada: curta + Inclinação do tronco: ereto | **Vastos 1**, principal; Glúteo máximo 0,5 | Passada curta com o tronco reto leva o joelho à frente: os vastos são o alvo e o glúteo ajuda. | Baixa |

<details><summary>As 13 variações prontas do catálogo</summary>

| Variação | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Tradicional · Dois halteres | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo |
| Estático · Peso corporal · Unilateral | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo |
| Estático · Dois halteres · Unilateral | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo |
| Estático · Barra · Unilateral | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo |
| Estático · Smith · Unilateral | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo |
| Frontal · Dois halteres · Alternada | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo |
| Reverso · Dois halteres · Alternada | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo |
| Reverso · Smith · Unilateral | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo |
| Passada · Peso corporal · Alternada | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo |
| Passada · Dois halteres · Alternada | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo |
| Passada · Barra · Alternada | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo |
| Lateral · Peso corporal · Alternada | **Vastos** · Glúteo máximo | Adutores · Glúteo médio e mínimo |
| Lateral · Um halter · Unilateral | **Vastos** · Glúteo máximo | Adutores · Glúteo médio e mínimo |

</details>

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

| Quando | Efeito | Motivo | Confiança |
| --- | --- | --- | --- |
| Todos os tipos | **Vastos 1**, principal; Glúteo máximo 1; Adutor magno 0,5 | Quadril e joelho estendem juntos: vastos e glúteo trabalham direto e o adutor magno ajuda. O reto femoral quase não cresce assim. | Alta |
| Hack · Pêndulo · V-squat | **Vastos 1**, principal; Adutor magno 0,5; Glúteo máximo 0,5 | Com as costas apoiadas e os pés à frente, o joelho trabalha mais que o quadril. | Média |
| Sissy | **Vastos 1**, principal; Reto femoral 1 | O quadril fica reto e só o joelho dobra, como na extensora: o reto femoral trabalha direto. | Média |
| Posição dos pés: altos, centralizados ou baixos **ou** Abertura dos pés: próximos, largura do quadril, largura dos ombros ou afastados | Não muda | A posição dos pés muda o quanto joelho e quadril dobram, mas os estudos não mostram outra divisão entre os músculos. | Baixa |
| Pontas dos pés: para a frente, para dentro ou para fora | Não muda | Virar as pontas dos pés não isola uma parte da coxa. | Média |
| Belt squat · Frontal · Goblet · Hack · Livre · Pêndulo · Sumô · V-squat — Profundidade: acima da paralela | Glúteo máximo 0,5 | Acima da paralela, o glúteo cresceu bem menos no estudo; os vastos cresceram igual. | Alta |
| Belt squat · Frontal · Goblet · Hack · Livre · Pêndulo · Sumô · V-squat — Profundidade: abaixo da paralela | Adutor magno 1; Glúteo máximo 1 | Abaixo da paralela, glúteo e adutores cresceram mais que o dobro do agachamento parcial no estudo. | Alta |

<details><summary>As 15 variações prontas do catálogo</summary>

| Variação | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Livre · Barra | **Vastos** · Glúteo máximo | Adutor magno |
| Frontal · Barra | **Vastos** · Glúteo máximo | Adutor magno |
| Hack · Máquina | **Vastos** | Adutor magno · Glúteo máximo |
| Livre · Smith | **Vastos** · Glúteo máximo | Adutor magno |
| Sumô · Barra | **Vastos** · Glúteo máximo | Adutor magno |
| Sumô · Um halter | **Vastos** · Glúteo máximo | Adutor magno |
| Goblet · Um halter | **Vastos** · Glúteo máximo | Adutor magno |
| Goblet · Kettlebell | **Vastos** · Glúteo máximo | Adutor magno |
| Livre · Dois halteres | **Vastos** · Glúteo máximo | Adutor magno |
| Livre · Peso corporal | **Vastos** · Glúteo máximo | Adutor magno |
| Belt squat · Máquina | **Vastos** · Glúteo máximo | Adutor magno |
| Pêndulo · Máquina | **Vastos** | Adutor magno · Glúteo máximo |
| V-squat · Máquina | **Vastos** | Adutor magno · Glúteo máximo |
| Sissy · Máquina | **Vastos** · Reto femoral | — |
| Livre · Barra safety | **Vastos** · Glúteo máximo | Adutor magno |

</details>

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

| Quando | Efeito | Motivo | Confiança |
| --- | --- | --- | --- |
| Todos os tipos | **Vastos 1**, principal; Glúteo máximo 1; Adutor magno 0,5; Glúteo médio e mínimo 0,5 | Numa perna de cada vez, vastos e glúteo trabalham direto; o glúteo médio segura o quadril. | Média |
| Inclinação do tronco: inclinado ou horizontal | **Glúteo máximo 1**, principal | Com o tronco inclinado à frente, o quadril trabalha mais: o glúteo é o principal e os vastos continuam diretos. | Média |
| Passada: longa | **Glúteo máximo 1**, principal | Com a passada longa, o joelho avança menos e o quadril trabalha mais: o glúteo é o principal. | Média |
| Passada: longa + Inclinação do tronco: inclinado ou horizontal | **Glúteo máximo 1**, principal; Vastos 0,5 | Passada longa e tronco inclinado juntos fazem do glúteo o alvo; os vastos passam a ajudar. | Baixa |
| Passada: curta + Inclinação do tronco: ereto | **Vastos 1**, principal; Glúteo máximo 0,5 | Passada curta com o tronco reto leva o joelho à frente: os vastos são o alvo e o glúteo ajuda. | Baixa |

<details><summary>As 4 variações prontas do catálogo</summary>

| Variação | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Tradicional · Peso corporal · Unilateral | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo |
| Tradicional · Barra · Unilateral | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo |
| Tradicional · Smith · Unilateral | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo |
| Tradicional · Dois halteres · Unilateral | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo |

</details>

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

| Quando | Efeito | Motivo | Confiança |
| --- | --- | --- | --- |
| Todos os tipos | **Dorsais 1**, principal; Bíceps 0,5; Braquial 0,5; Braquiorradial 0,5; Romboides 0,5 | É uma puxada com o peso do corpo: dorsal direto; romboides e flexores do cotovelo ajudam. | Alta |
| Orientação da pegada: pronada, semipronada, neutra, semissupinada ou supinada | Não muda | A orientação da mão muda pouco: o dorsal continua direto em todas. | Média |
| Ajuda: da máquina, de outra pessoa ou do elástico | Não muda | A ajuda deixa o exercício mais leve, mas o movimento e os músculos são os mesmos. | Média |

<details><summary>As 6 variações prontas do catálogo</summary>

| Variação | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Tradicional · Pronada · Peso corporal | **Dorsais** | Bíceps · Braquial · Braquiorradial · Romboides |
| Tradicional · Supinada · Peso corporal | **Dorsais** | Bíceps · Braquial · Braquiorradial · Romboides |
| Tradicional · Neutra · Peso corporal | **Dorsais** | Bíceps · Braquial · Braquiorradial · Romboides |
| Tradicional · Aberta · Peso corporal | **Dorsais** | Bíceps · Braquial · Braquiorradial · Romboides |
| Tradicional · Pronada · Anilha ou peso extra | **Dorsais** | Bíceps · Braquial · Braquiorradial · Romboides |
| Tradicional · Com ajuda da máquina · Máquina | **Dorsais** | Bíceps · Braquial · Braquiorradial · Romboides |

</details>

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

| Quando | Efeito | Motivo | Confiança |
| --- | --- | --- | --- |
| Todos os tipos | **Vastos 1**, principal; Reto femoral 1 | Só o joelho se move: vastos e reto femoral trabalham direto. É o exercício que mais faz o reto femoral crescer. | Alta |
| Encosto: reto, perto de 90°, intermediário ou reclinado | Não muda | Reclinado, o reto femoral cresce mais que com o encosto reto; os vastos crescem igual. Os dois já contam uma série inteira. | Alta |

<details><summary>As 3 variações prontas do catálogo</summary>

| Variação | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Tradicional · Máquina | **Vastos** · Reto femoral | — |
| Tradicional · Máquina · Unilateral | **Vastos** · Reto femoral | — |
| Tradicional · Caneleira · Unilateral | **Vastos** · Reto femoral | — |

</details>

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

| Quando | Efeito | Motivo | Confiança |
| --- | --- | --- | --- |
| Todos os tipos | **Peito médio e inferior 1**, principal; Ombro anterior 0,5; Peito superior 0,5 | Fechar os braços à frente trabalha o peito sem o tríceps. | Média |
| Inclinado | **Peito superior 1**, principal; Ombro anterior 0,5; Peito médio e inferior 0,5 | Com o banco inclinado, o peito superior passa a ser o principal. | Média |
| Crossover | **Peito médio e inferior 1**, principal; Ombro anterior 0,5; Peito superior 0,5 | Fechar os braços à frente trabalha o peito sem o tríceps. A altura da polia muda qual parte. | Média |
| Crossover · Reto — Altura da polia: alta | **Peito médio e inferior 1**, principal; Ombro anterior sai; Peito superior sai | De cima para baixo, o braço desce contra o cabo: é ação do peito médio e inferior. | Média |
| Crossover · Reto — Altura da polia: baixa ou na altura da mão | **Peito superior 1**, principal; Ombro anterior 0,5; Peito médio e inferior 0,5 | De baixo para cima, o braço sobe contra o cabo: é ação do peito superior e da frente do ombro. | Média |

<details><summary>As 9 variações prontas do catálogo</summary>

| Variação | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Reto · Dois halteres | **Peito médio e inferior** | Ombro anterior · Peito superior |
| Reto · Máquina | **Peito médio e inferior** | Ombro anterior · Peito superior |
| Crossover · Polia alta · Duas polias | **Peito médio e inferior** | — |
| Inclinado · Dois halteres | **Peito superior** | Ombro anterior · Peito médio e inferior |
| Crossover · Polia baixa · Duas polias | **Peito superior** | Ombro anterior · Peito médio e inferior |
| Crossover · Polia média · Duas polias | **Peito médio e inferior** | Ombro anterior · Peito superior |
| Reto · Polia · Unilateral | **Peito médio e inferior** | Ombro anterior · Peito superior |
| Reto · Duas polias | **Peito médio e inferior** | Ombro anterior · Peito superior |
| Inclinado · Duas polias | **Peito superior** | Ombro anterior · Peito médio e inferior |

</details>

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

| Quando | Efeito | Motivo | Confiança |
| --- | --- | --- | --- |
| Todos os tipos | **Ombro posterior 1**, principal; Romboides 0,5; Trapézio médio e inferior 0,5 | Abrir os braços para trás é ação do ombro posterior. Quando as escápulas se juntam, o meio das costas ajuda. | Alta |
| Orientação da pegada: pronada ou neutra | Não muda | A mão neutra deu um pouco mais de sinal elétrico no ombro posterior, sem prova de crescimento maior. | Média |
| Escápulas: paradas | Romboides sai; Trapézio médio e inferior sai | Com as escápulas paradas, só o ombro posterior move o braço. | Média |

<details><summary>As 5 variações prontas do catálogo</summary>

| Variação | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Curvado · Dois halteres | **Ombro posterior** | Romboides · Trapézio médio e inferior |
| Apoiado no banco · Dois halteres | **Ombro posterior** | Romboides · Trapézio médio e inferior |
| Sentado · Máquina | **Ombro posterior** | Romboides · Trapézio médio e inferior |
| Em pé · Duas polias | **Ombro posterior** | Romboides · Trapézio médio e inferior |
| Em pé · Polia · Unilateral | **Ombro posterior** | Romboides · Trapézio médio e inferior |

</details>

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

| Quando | Efeito | Motivo | Confiança |
| --- | --- | --- | --- |
| Todos os tipos | **Ombro anterior 1**, principal; Ombro lateral 0,5; Tríceps, lateral e medial 0,5 | Empurrar acima da cabeça trabalha a frente do ombro, com ajuda da lateral e do tríceps. | Alta |
| Equipamento: Landmine (barra ancorada) | Peito superior 0,5 | A barra ancorada sobe na diagonal, entre um supino inclinado e um desenvolvimento. | Média |
| Caminho do cotovelo: aberto | Ombro lateral 1 | Com os cotovelos apontando para os lados, o braço sobe pela lateral e ela passa a trabalhar direto. | Baixa |
| Ângulo do banco: 45° ou 60° | Peito superior 0,5 | Com o banco menos reto, o peito superior também ajuda. | Média |

<details><summary>As 12 variações prontas do catálogo</summary>

| Variação | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Sentado · Pronada · Dois halteres | **Ombro anterior** | Ombro lateral · Tríceps, lateral e medial |
| Em pé (militar) · Barra | **Ombro anterior** | Ombro lateral · Tríceps, lateral e medial |
| Sentado · Pronada · Barra | **Ombro anterior** | Ombro lateral · Tríceps, lateral e medial |
| Em pé (militar) · Dois halteres | **Ombro anterior** | Ombro lateral · Tríceps, lateral e medial |
| Sentado · Neutra · Dois halteres | **Ombro anterior** | Ombro lateral · Tríceps, lateral e medial |
| Sentado · Pronada · Um halter · Unilateral | **Ombro anterior** | Ombro lateral · Tríceps, lateral e medial |
| Sentado · Pronada · Dois halteres · Alternada | **Ombro anterior** | Ombro lateral · Tríceps, lateral e medial |
| Arnold · Dois halteres | **Ombro anterior** | Ombro lateral · Tríceps, lateral e medial |
| Sentado · Pronada · Máquina | **Ombro anterior** | Ombro lateral · Tríceps, lateral e medial |
| Sentado · Pronada · Máquina · Unilateral | **Ombro anterior** | Ombro lateral · Tríceps, lateral e medial |
| Sentado · Pronada · Smith | **Ombro anterior** | Ombro lateral · Tríceps, lateral e medial |
| Landmine · Landmine (barra ancorada) · Unilateral | **Ombro anterior** | Ombro lateral · Peito superior · Tríceps, lateral e medial |

</details>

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

| Quando | Efeito | Motivo | Confiança |
| --- | --- | --- | --- |
| Todos os tipos | **Ombro anterior 1**, principal | Subir o braço à frente é ação da frente do ombro. | Alta |

<details><summary>As 5 variações prontas do catálogo</summary>

| Variação | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Tradicional · Dois halteres | **Ombro anterior** | — |
| Tradicional · Barra | **Ombro anterior** | — |
| Tradicional · Anilha ou peso extra | **Ombro anterior** | — |
| Tradicional · Dois halteres · Alternada | **Ombro anterior** | — |
| Tradicional · Polia baixa · Polia | **Ombro anterior** | — |

</details>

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

| Quando | Efeito | Motivo | Confiança |
| --- | --- | --- | --- |
| Todos os tipos | **Ombro lateral 1**, principal | Abrir o braço para o lado é ação da lateral do ombro. | Alta |
| Altura da polia: baixa, na altura da mão, média, na altura do peito, na altura do rosto ou alta | Não muda | A altura e o caminho do cabo mudam onde o movimento pesa mais, não o músculo: cabo e halter cresceram igual no estudo. | Média |
| Caminho do cabo: à frente do corpo, atrás do corpo, cruzando o corpo ou do mesmo lado | Não muda | Cabo à frente ou atrás do corpo muda onde pesa mais, sem prova de que um faça crescer mais. | Baixa |

<details><summary>As 7 variações prontas do catálogo</summary>

| Variação | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Em pé · Dois halteres | **Ombro lateral** | — |
| Sentada · Dois halteres | **Ombro lateral** | — |
| Em pé · Um halter · Unilateral | **Ombro lateral** | — |
| Em pé · Polia · Unilateral | **Ombro lateral** | — |
| Em pé · Duas polias | **Ombro lateral** | — |
| Por trás do corpo · Polia · Unilateral | **Ombro lateral** | — |
| Em pé · Máquina | **Ombro lateral** | — |

</details>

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

| Quando | Efeito | Motivo | Confiança |
| --- | --- | --- | --- |
| Todos os tipos | **Glúteo máximo 1**, principal | O quadril estende contra a carga com o joelho dobrado: é trabalho do glúteo. | Alta |
| Joelhos: quase estendidos ou pouco dobrados | Posteriores biarticulares 0,5 | Com os pés mais longe, o joelho dobra menos e os posteriores ajudam. | Média |

<details><summary>As 7 variações prontas do catálogo</summary>

| Variação | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| No banco · Barra | **Glúteo máximo** | — |
| No banco · Um halter | **Glúteo máximo** | — |
| No banco · Smith | **Glúteo máximo** | — |
| No banco · Máquina | **Glúteo máximo** | — |
| No banco · Peso corporal · Unilateral | **Glúteo máximo** | — |
| Ponte no solo · Peso corporal | **Glúteo máximo** | — |
| Ponte no solo · Barra | **Glúteo máximo** | — |

</details>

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

| Quando | Efeito | Motivo | Confiança |
| --- | --- | --- | --- |
| Todos os tipos | **Trapézio superior 1**, principal | Subir os ombros é ação do trapézio superior. | Alta |
| Inclinação do tronco: inclinado ou horizontal **ou** Apoio do corpo: peito apoiado | **Trapézio médio e inferior 1**, principal; Romboides 0,5; Trapézio superior 0,5 | Com o tronco inclinado, as escápulas vão para trás e não só para cima: o trapézio médio é o principal. | Média |

<details><summary>As 5 variações prontas do catálogo</summary>

| Variação | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Tradicional · Dois halteres | **Trapézio superior** | — |
| Tradicional · Barra | **Trapézio superior** | — |
| Tradicional · Smith | **Trapézio superior** | — |
| Tradicional · Máquina | **Trapézio superior** | — |
| Tradicional · Barra hexagonal (trap bar) | **Trapézio superior** | — |

</details>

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

| Quando | Efeito | Motivo | Confiança |
| --- | --- | --- | --- |
| Retração | **Romboides 1**, principal; Trapézio médio e inferior 1 | Com os cotovelos retos, só as escápulas se juntam: romboides e trapézio médio. | Alta |
| Protração | **Serrátil anterior 1**, principal | Empurrar até as escápulas se afastarem é a ação do serrátil. | Alta |
| Depressão | **Trapézio médio e inferior 1**, principal; Dorsais 0,5 | Descer as escápulas com os cotovelos retos é trabalho do trapézio inferior, com ajuda do dorsal. | Média |
| Elevação em Y | **Trapézio médio e inferior 1**, principal; Ombro lateral 0,5 | Subir os braços em Y é a ação do trapézio inferior, com ajuda do ombro. | Média |
| Elevação em T | **Trapézio médio e inferior 1**, principal; Ombro posterior 1; Romboides 0,5 | Abrir os braços em T junta as escápulas e usa o ombro posterior. | Média |

<details><summary>As 6 variações prontas do catálogo</summary>

| Variação | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Retração · Sentado · Polia | **Romboides** · Trapézio médio e inferior | — |
| Protração · Em pé · Polia · Unilateral | **Serrátil anterior** | — |
| Depressão · Suspenso · Peso corporal | **Trapézio médio e inferior** | Dorsais |
| Elevação em Y · De bruços · Dois halteres | **Trapézio médio e inferior** | Ombro lateral |
| Elevação em Y · Em pé · Duas polias | **Trapézio médio e inferior** | Ombro lateral |
| Elevação em T · De bruços · Dois halteres | **Trapézio médio e inferior** · Ombro posterior | Romboides |

</details>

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

| Quando | Efeito | Motivo | Confiança |
| --- | --- | --- | --- |
| Todos os tipos | **Lombar 1**, principal; Glúteo máximo 0,5; Posteriores biarticulares 0,5 | Sem saber se a coluna dobra, a lombar é a principal e quadril e posteriores ajudam. | Média |
| Máquina | **Lombar 1**, principal | Na máquina, o quadril fica preso e quem se move é a coluna. | Média |
| O que se move: a coluna dobra | **Lombar 1**, principal; Glúteo máximo sai; Posteriores biarticulares sai | A coluna dobra e estica: é treino direto da lombar. | Média |
| O que se move: só o quadril | **Glúteo máximo 1**, principal; Posteriores biarticulares 1; Lombar 0,5 | Com a coluna reta, quem sobe o tronco é o quadril: glúteo e posteriores trabalham direto. | Média |

<details><summary>As 3 variações prontas do catálogo</summary>

| Variação | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Banco romano · Peso corporal | **Lombar** | Glúteo máximo · Posteriores biarticulares |
| Banco romano · Anilha ou peso extra | **Lombar** | Glúteo máximo · Posteriores biarticulares |
| Máquina · Máquina | **Lombar** | — |

</details>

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

| Quando | Efeito | Motivo | Confiança |
| --- | --- | --- | --- |
| Todos os tipos | **Ombro posterior 1**, principal; Romboides 0,5; Trapézio médio e inferior 0,5 | Puxar ao rosto com os cotovelos altos trabalha o ombro posterior e o meio das costas. | Média |
| Giro no fim: com rotação externa | Rotadores externos do ombro 1 | Girar as mãos para trás no fim é ação dos rotadores externos. | Média |
| Escápulas: vão e voltam até o fim | Romboides 1; Trapézio médio e inferior 1 | Juntar as escápulas até o fim faz o meio das costas trabalhar direto. | Média |

<details><summary>As 1 variações prontas do catálogo</summary>

| Variação | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Tradicional · Polia | **Ombro posterior** | Romboides · Trapézio médio e inferior |

</details>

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

| Quando | Efeito | Motivo | Confiança |
| --- | --- | --- | --- |
| Todos os tipos | **Peito médio e inferior 1**, principal; Ombro anterior 0,5; Peito superior 0,5; Tríceps, lateral e medial 0,5 | É um supino com o peso do corpo. | Média |
| Inclinada | **Peito médio e inferior 1**, principal; Ombro anterior 0,5; Tríceps, lateral e medial 0,5 | Com as mãos mais altas que os pés, o esforço vai para o peito médio e inferior e fica mais leve. | Média |
| Declinada | **Peito superior 1**, principal; Ombro anterior 0,5; Peito médio e inferior 0,5; Tríceps, lateral e medial 0,5 | Com os pés mais altos que as mãos, o ângulo é o de um supino inclinado. | Média |
| Diamante | **Peito médio e inferior 1**, principal; Tríceps, lateral e medial 1; Ombro anterior 0,5; Peito superior 0,5 | Com as mãos juntas, o tríceps trabalha direto e o peito continua. | Média |
| Abertura da pegada: fechada | Tríceps, lateral e medial 1 | Com as mãos próximas, o cotovelo dobra mais e o tríceps passa a trabalhar direto. | Média |
| Escápulas: vão e voltam até o fim | Serrátil anterior 1 | Empurrar o chão até as escápulas se afastarem é a ação do serrátil. Sem esse fim, ele não conta. | Média |

<details><summary>As 7 variações prontas do catálogo</summary>

| Variação | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Tradicional · Peso corporal | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial |
| Joelhos apoiados · Peso corporal | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial |
| Inclinada · Peso corporal | **Peito médio e inferior** | Ombro anterior · Tríceps, lateral e medial |
| Declinada · Peso corporal | **Peito superior** | Ombro anterior · Peito médio e inferior · Tríceps, lateral e medial |
| Diamante · Peso corporal | **Peito médio e inferior** · Tríceps, lateral e medial | Ombro anterior · Peito superior |
| Tradicional · Anilha ou peso extra | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial |
| Tradicional · Escápulas até o fim · Peso corporal | **Peito médio e inferior** · Serrátil anterior | Ombro anterior · Peito superior · Tríceps, lateral e medial |

</details>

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

| Quando | Efeito | Motivo | Confiança |
| --- | --- | --- | --- |
| Todos os tipos | **Flexores do quadril 1**, principal; Reto femoral 0,5 | Subir a coxa é ação dos flexores do quadril; o reto femoral ajuda. | Alta |

<details><summary>As 3 variações prontas do catálogo</summary>

| Variação | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Em pé · Tornozeleira · Polia baixa · Polia · Unilateral | **Flexores do quadril** | Reto femoral |
| Em pé · Caneleira · Unilateral | **Flexores do quadril** | Reto femoral |
| Sentada · Caneleira · Unilateral | **Flexores do quadril** | Reto femoral |

</details>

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

| Quando | Efeito | Motivo | Confiança |
| --- | --- | --- | --- |
| Todos os tipos | **Posteriores biarticulares 1**, principal; Bíceps femoral, cabeça curta 1 | Dobrar o joelho trabalha todos os posteriores, inclusive a cabeça curta. Sentada, os biarticulares crescem mais; a conta é a mesma. | Alta |

<details><summary>As 8 variações prontas do catálogo</summary>

| Variação | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Mesa (deitada) · Máquina | **Posteriores biarticulares** · Bíceps femoral, cabeça curta | — |
| Cadeira (sentada) · Máquina | **Posteriores biarticulares** · Bíceps femoral, cabeça curta | — |
| Mesa (deitada) · Máquina · Unilateral | **Posteriores biarticulares** · Bíceps femoral, cabeça curta | — |
| Cadeira (sentada) · Máquina · Unilateral | **Posteriores biarticulares** · Bíceps femoral, cabeça curta | — |
| Em pé · Máquina · Unilateral | **Posteriores biarticulares** · Bíceps femoral, cabeça curta | — |
| Em pé · Polia · Unilateral | **Posteriores biarticulares** · Bíceps femoral, cabeça curta | — |
| Em pé · Caneleira · Unilateral | **Posteriores biarticulares** · Bíceps femoral, cabeça curta | — |
| Nórdica · Peso corporal | **Posteriores biarticulares** · Bíceps femoral, cabeça curta | — |

</details>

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

| Quando | Efeito | Motivo | Confiança |
| --- | --- | --- | --- |
| Todos os tipos | **Glúteo máximo 1**, principal; Posteriores biarticulares 0,5 | Levar a coxa para trás é ação do glúteo; os posteriores ajudam quando o joelho fica esticado. | Média |
| Joelhos: dobrados, perto de 90° | Posteriores biarticulares sai | Com o joelho dobrado, os posteriores ficam encurtados e deixam de contar. | Média |

<details><summary>As 5 variações prontas do catálogo</summary>

| Variação | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Em pé · Máquina | **Glúteo máximo** | Posteriores biarticulares |
| Em pé · Polia · Unilateral | **Glúteo máximo** | Posteriores biarticulares |
| Em pé · Máquina · Unilateral | **Glúteo máximo** | Posteriores biarticulares |
| Quatro apoios · Peso corporal · Unilateral | **Glúteo máximo** | Posteriores biarticulares |
| Quatro apoios · Caneleira · Unilateral | **Glúteo máximo** | Posteriores biarticulares |

</details>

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

| Quando | Efeito | Motivo | Confiança |
| --- | --- | --- | --- |
| Todos os tipos | **Vastos 1**, principal; Adutor magno 0,5; Glúteo máximo 0,5 | Vastos direto; glúteo e adutor magno também crescem. O reto femoral quase não cresce no leg press. | Alta |
| Posição dos pés: altos, centralizados ou baixos | Não muda | Pés altos dobram mais o quadril e pés baixos, mais o joelho. Os estudos divergem sobre o efeito, por isso a participação é a mesma. | Média |
| Abertura dos pés: próximos, largura do quadril, largura dos ombros ou afastados | Não muda | A distância entre os pés não mostrou um efeito claro nos estudos: a participação é a mesma. | Média |
| Pontas dos pés: para a frente, para dentro ou para fora | Não muda | Virar as pontas dos pés não isola uma parte da coxa. | Média |
| Encosto: reto, perto de 90°, intermediário ou reclinado | Não muda | O encosto mudou o sinal elétrico do vasto lateral e do posterior, mas não o do glúteo, e isso não mede crescimento. | Média |
| Profundidade: abaixo da paralela | Glúteo máximo 1 | Descendo até o quadril dobrar bem, o glúteo passa a trabalhar direto. | Média |
| Profundidade: acima da paralela | Adutor magno sai | Descendo pouco, o quadril quase não dobra e o adutor magno deixa de contar. | Baixa |

<details><summary>As 8 variações prontas do catálogo</summary>

| Variação | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| 45° · Pés centralizados · Máquina | **Vastos** | Adutor magno · Glúteo máximo |
| 45° · Pés centralizados · Máquina · Unilateral | **Vastos** | Adutor magno · Glúteo máximo |
| 45° · Pés afastados · Máquina | **Vastos** | Adutor magno · Glúteo máximo |
| 45° · Pés próximos · Máquina | **Vastos** | Adutor magno · Glúteo máximo |
| 45° · Pés altos · Máquina | **Vastos** | Adutor magno · Glúteo máximo |
| 45° · Pés baixos · Máquina | **Vastos** | Adutor magno · Glúteo máximo |
| Horizontal · Máquina | **Vastos** | Adutor magno · Glúteo máximo |
| Horizontal · Máquina · Unilateral | **Vastos** | Adutor magno · Glúteo máximo |

</details>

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

| Quando | Efeito | Motivo | Confiança |
| --- | --- | --- | --- |
| Todos os tipos | **Posteriores biarticulares 1**, principal; Glúteo máximo 1; Adutor magno 0,5; Lombar 0,5 | O quadril dobra com o joelho quase parado: posteriores e glúteo trabalham direto e a lombar segura. A cabeça curta não participa. | Média |
| Convencional · Parcial no rack | **Glúteo máximo 1**, principal; Lombar 1; Adutor magno 0,5; Posteriores biarticulares 0,5; Vastos 0,5 | Quadril e joelho estendem juntos com a carga à frente: o glúteo é o principal e a lombar segura muito peso. | Baixa |
| Sumô | **Glúteo máximo 1**, principal; Adutor magno 0,5; Lombar 0,5; Posteriores biarticulares 0,5; Vastos 0,5 | Com os pés afastados, o tronco fica mais reto e a lombar segura menos. | Baixa |
| Trap bar | **Glúteo máximo 1**, principal; Vastos 1; Adutor magno 0,5; Lombar 0,5; Posteriores biarticulares 0,5 | Com a carga ao lado do corpo, o joelho dobra mais: vastos e glúteo trabalham direto. | Média |
| Parcial no rack | Vastos sai | Saindo do alto, o joelho quase não dobra e os vastos deixam de contar. | Média |

<details><summary>As 13 variações prontas do catálogo</summary>

| Variação | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Convencional · Barra | **Glúteo máximo** · Lombar | Adutor magno · Posteriores biarticulares · Vastos |
| Stiff · Barra | **Posteriores biarticulares** · Glúteo máximo | Adutor magno · Lombar |
| Romeno · Barra | **Posteriores biarticulares** · Glúteo máximo | Adutor magno · Lombar |
| Sumô · Barra | **Glúteo máximo** | Adutor magno · Lombar · Posteriores biarticulares · Vastos |
| Trap bar · Barra hexagonal (trap bar) | **Glúteo máximo** · Vastos | Adutor magno · Lombar · Posteriores biarticulares |
| Parcial no rack · Barra | **Glúteo máximo** · Lombar | Adutor magno · Posteriores biarticulares |
| Convencional · Dois halteres | **Glúteo máximo** · Lombar | Adutor magno · Posteriores biarticulares · Vastos |
| Stiff · Dois halteres | **Posteriores biarticulares** · Glúteo máximo | Adutor magno · Lombar |
| Stiff · Smith | **Posteriores biarticulares** · Glúteo máximo | Adutor magno · Lombar |
| Romeno · Dois halteres | **Posteriores biarticulares** · Glúteo máximo | Adutor magno · Lombar |
| Romeno · Smith | **Posteriores biarticulares** · Glúteo máximo | Adutor magno · Lombar |
| Romeno · Um halter · Unilateral | **Posteriores biarticulares** · Glúteo máximo | Adutor magno · Lombar |
| Good morning · Barra | **Posteriores biarticulares** · Glúteo máximo | Adutor magno · Lombar |

</details>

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

| Quando | Efeito | Motivo | Confiança |
| --- | --- | --- | --- |
| Todos os tipos | **Peito médio e inferior 1**, principal; Tríceps, lateral e medial 1; Ombro anterior 0,5 | O corpo desce entre as mãos: peito e tríceps trabalham juntos. | Média |
| Banco | **Tríceps, lateral e medial 1**, principal; Ombro anterior 0,5; Peito médio e inferior 0,5 | Com as mãos atrás do corpo, o esforço fica no tríceps; peito e frente do ombro ajudam. | Média |
| Máquina | **Tríceps, lateral e medial 1**, principal; Ombro anterior 0,5; Peito médio e inferior 0,5 | Sentado e com o tronco reto, o tríceps é o principal. | Média |
| Inclinação do tronco: ereto | **Tríceps, lateral e medial 1**, principal; Peito médio e inferior 0,5 | Com o tronco reto, o ombro se move menos à frente e o tríceps é o principal. | Média |
| Máquina · Paralelas — Inclinação do tronco: inclinado | **Peito médio e inferior 1**, principal | Com o tronco inclinado à frente, o peito trabalha mais. | Média |

<details><summary>As 5 variações prontas do catálogo</summary>

| Variação | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Paralelas · Peso corporal | **Peito médio e inferior** · Tríceps, lateral e medial | Ombro anterior |
| Banco · Peso corporal | **Tríceps, lateral e medial** | Ombro anterior · Peito médio e inferior |
| Paralelas · Anilha ou peso extra | **Peito médio e inferior** · Tríceps, lateral e medial | Ombro anterior |
| Máquina · Máquina | **Tríceps, lateral e medial** | Ombro anterior · Peito médio e inferior |
| Paralelas · Com ajuda da máquina · Máquina | **Peito médio e inferior** · Tríceps, lateral e medial | Ombro anterior |

</details>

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

| Quando | Efeito | Motivo | Confiança |
| --- | --- | --- | --- |
| Todos os tipos | **Gastrocnêmio 1**, principal; Sóleo 1 | Com o joelho quase esticado, gastrocnêmio e sóleo trabalham direto, em pé ou no leg press. | Alta |
| Sentada | **Sóleo 1**, principal | Com o joelho dobrado, o gastrocnêmio fica frouxo e quase não cresceu no estudo: conta só o sóleo. | Alta |
| Pontas dos pés: para a frente, para dentro ou para fora | Não muda | Virar as pontas dos pés não tem prova suficiente de que separe um lado do outro. | Baixa |
| Joelhos: quase estendidos | **Gastrocnêmio 1**, principal; Sóleo 1 | Com o joelho quase esticado, gastrocnêmio e sóleo trabalham direto. | Alta |
| Joelhos: pouco dobrados | **Sóleo 1**, principal; Gastrocnêmio 0,5 | Com o joelho um pouco dobrado, o gastrocnêmio trabalha menos. | Baixa |
| Joelhos: dobrados, perto de 90° | **Sóleo 1**, principal; Gastrocnêmio sai | Com o joelho dobrado, o gastrocnêmio fica frouxo e quase não cresceu no estudo: conta só o sóleo. | Alta |

<details><summary>As 15 variações prontas do catálogo</summary>

| Variação | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Em pé · Máquina | **Gastrocnêmio** · Sóleo | — |
| Sentada · Máquina | **Sóleo** | — |
| Leg press 45° · Máquina | **Gastrocnêmio** · Sóleo | — |
| Em pé · Máquina · Unilateral | **Gastrocnêmio** · Sóleo | — |
| Sentada · Máquina · Unilateral | **Sóleo** | — |
| Leg press 45° · Máquina · Unilateral | **Gastrocnêmio** · Sóleo | — |
| Em pé · Smith | **Gastrocnêmio** · Sóleo | — |
| Hack · Máquina | **Gastrocnêmio** · Sóleo | — |
| Em pé · Dois halteres | **Gastrocnêmio** · Sóleo | — |
| Em pé · Um halter · Unilateral | **Gastrocnêmio** · Sóleo | — |
| Sentada · Dois halteres | **Sóleo** | — |
| No degrau · Peso corporal | **Gastrocnêmio** · Sóleo | — |
| No degrau · Peso corporal · Unilateral | **Gastrocnêmio** · Sóleo | — |
| Leg press horizontal · Máquina | **Gastrocnêmio** · Sóleo | — |
| Leg press horizontal · Máquina · Unilateral | **Gastrocnêmio** · Sóleo | — |

</details>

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

| Quando | Efeito | Motivo | Confiança |
| --- | --- | --- | --- |
| Todos os tipos | **Flexores do antebraço 1**, principal | Segurar firme é ação dos flexores dos dedos, no antebraço. | Média |
| Rolo de punho | **Flexores do antebraço 1**, principal; Extensores do antebraço 1 | Enrolar e desenrolar a corda usa os dois lados do antebraço. | Média |

<details><summary>As 3 variações prontas do catálogo</summary>

| Variação | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Sustentação na barra · Peso corporal | **Flexores do antebraço** | — |
| Pinça · Anilha ou peso extra · Unilateral | **Flexores do antebraço** | — |
| Rolo de punho · Anilha ou peso extra | **Flexores do antebraço** · Extensores do antebraço | — |

</details>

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

| Quando | Efeito | Motivo | Confiança |
| --- | --- | --- | --- |
| Todos os tipos | **Peito médio e inferior 1**, principal; Dorsais 0,5; Tríceps, cabeça longa 0,5 | Deitado com peso livre, o peito trabalha mais que o dorsal. | Média |
| Braços estendidos | **Dorsais 1**, principal; Tríceps, cabeça longa 0,5 | Descer o braço quase reto contra o cabo é ação do dorsal, sem os flexores do cotovelo. | Média |
| Tradicional — Equipamento: Duas polias, Elástico, Máquina ou Polia | **Dorsais 1**, principal; Peito médio e inferior 0,5 | Na máquina ou na polia, a resistência continua até o braço chegar ao tronco, onde o dorsal trabalha mais. | Média |

<details><summary>As 4 variações prontas do catálogo</summary>

| Variação | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Tradicional · Um halter | **Peito médio e inferior** | Dorsais · Tríceps, cabeça longa |
| Braços estendidos · Barra reta · Polia | **Dorsais** | Tríceps, cabeça longa |
| Tradicional · Máquina | **Dorsais** | Peito médio e inferior · Tríceps, cabeça longa |
| Braços estendidos · Corda · Polia | **Dorsais** | Tríceps, cabeça longa |

</details>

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

| Quando | Efeito | Motivo | Confiança |
| --- | --- | --- | --- |
| Todos os tipos | **Flexores do antebraço 1**, principal | Dobrar o punho para a palma é ação dos flexores do antebraço. | Alta |
| Extensão de punho | **Extensores do antebraço 1**, principal | Levar o dorso da mão para trás é ação dos extensores do antebraço. | Alta |
| Pronação | **Pronadores do antebraço 1**, principal | Virar a palma para baixo contra a carga é ação dos pronadores. | Alta |
| Supinação | **Supinador 1**, principal; Bíceps 0,5 | Virar a palma para cima contra a carga é ação do supinador, com ajuda do bíceps. | Alta |
| Desvio radial · Desvio ulnar | **Flexores do antebraço 1**, principal; Extensores do antebraço 1 | Inclinar o punho para um lado usa um flexor e um extensor ao mesmo tempo. | Média |

<details><summary>As 8 variações prontas do catálogo</summary>

| Variação | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Rosca de punho · Um halter · Unilateral | **Flexores do antebraço** | — |
| Extensão de punho · Barra | **Extensores do antebraço** | — |
| Extensão de punho · Um halter · Unilateral | **Extensores do antebraço** | — |
| Rosca de punho · Barra | **Flexores do antebraço** | — |
| Pronação · Um halter · Unilateral | **Pronadores do antebraço** | — |
| Supinação · Um halter · Unilateral | **Supinador** | Bíceps |
| Desvio radial · Um halter · Unilateral | **Flexores do antebraço** · Extensores do antebraço | — |
| Desvio ulnar · Um halter · Unilateral | **Flexores do antebraço** · Extensores do antebraço | — |

</details>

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

| Quando | Efeito | Motivo | Confiança |
| --- | --- | --- | --- |
| Todos os tipos | **Dorsais 1**, principal; Bíceps 0,5; Braquial 0,5; Braquiorradial 0,5; Romboides 0,5 | Puxar de cima para baixo é trabalho do dorsal. Os músculos que dobram o cotovelo e os romboides ajudam. | Alta |
| Abertura da pegada: fechada, média ou aberta | Não muda | Pegada aberta ou fechada quase não muda o trabalho do dorsal: a participação é a mesma. | Alta |
| Orientação da pegada: pronada, semipronada, neutra, semissupinada ou supinada | Não muda | Os estudos sobre a orientação da mão divergem e as diferenças são pequenas: a participação é a mesma. | Média |
| Inclinação do tronco: inclinado | Ombro posterior 0,5; Trapézio médio e inferior 0,5 | Com o tronco inclinado para trás, a puxada se aproxima de uma remada e o meio das costas ajuda mais. | Média |

<details><summary>As 9 variações prontas do catálogo</summary>

| Variação | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Frontal · Pronada · Polia | **Dorsais** | Bíceps · Braquial · Braquiorradial · Romboides |
| Frontal · Aberta · Polia | **Dorsais** | Bíceps · Braquial · Braquiorradial · Romboides |
| Frontal · Triângulo · Polia | **Dorsais** | Bíceps · Braquial · Braquiorradial · Romboides |
| Frontal · Supinada · Polia | **Dorsais** | Bíceps · Braquial · Braquiorradial · Romboides |
| Frontal · Neutra · Polia | **Dorsais** | Bíceps · Braquial · Braquiorradial · Romboides |
| Frontal · Pronada · Polia · Unilateral | **Dorsais** | Bíceps · Braquial · Braquiorradial · Romboides |
| Frontal · Pronada · Máquina | **Dorsais** | Bíceps · Braquial · Braquiorradial · Romboides |
| Frontal · Pronada · Máquina · Unilateral | **Dorsais** | Bíceps · Braquial · Braquiorradial · Romboides |
| Por trás da cabeça · Polia | **Dorsais** | Bíceps · Braquial · Braquiorradial · Romboides |

</details>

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

| Quando | Efeito | Motivo | Confiança |
| --- | --- | --- | --- |
| Todos os tipos | **Romboides 1**, principal; Dorsais 1; Bíceps 0,5; Braquial 0,5; Braquiorradial 0,5; Ombro posterior 0,5; Trapézio médio e inferior 0,5 | Sem saber o caminho do cotovelo, a remada conta para dorsal e romboides por igual. | Média |
| Alta (costas) · Baixa · Serrote | **Dorsais 1**, principal; Bíceps 0,5; Braquial 0,5; Braquiorradial 0,5; Ombro posterior 0,5; Romboides 0,5; Trapézio médio e inferior 0,5 | Nesta remada, o cotovelo costuma passar perto do corpo, o que favorece o dorsal. | Média |
| Cavalinho com apoio | **Romboides 1**, principal; Trapézio médio e inferior 1; Bíceps 0,5; Braquial 0,5; Braquiorradial 0,5; Dorsais 0,5; Ombro posterior 0,5 | Com o peito apoiado e os pegadores afastados, o meio das costas trabalha mais. | Média |
| Cavalinho · Curvada · Pendlay | **Romboides 1**, principal; Dorsais 1; Bíceps 0,5; Braquial 0,5; Braquiorradial 0,5; Lombar 0,5; Ombro posterior 0,5; Trapézio médio e inferior 0,5 | Sem apoio, a lombar segura o tronco enquanto dorsal e romboides puxam. | Média |
| Orientação da pegada: semissupinada ou supinada | **Dorsais 1**, principal; Ombro posterior 0,5; Romboides 0,5; Trapézio médio e inferior 0,5 | Com a palma para cima, o cotovelo tende a passar perto do corpo. Informe o caminho para confirmar. | Baixa |
| Pegada fechada e neutra, ou triângulo | **Dorsais 1**, principal; Ombro posterior 0,5; Romboides 0,5; Trapézio médio e inferior 0,5 | Com pegada fechada e neutra, como no triângulo, o cotovelo passa rente ao corpo: o dorsal é o principal. | Baixa |
| Abertura da pegada: aberta | **Romboides 1**, principal; Trapézio médio e inferior 1; Dorsais 0,5; Ombro posterior 0,5 | Com as mãos afastadas, o cotovelo costuma abrir. Informe o caminho para confirmar. | Baixa |
| Direção da puxada: ao quadril | **Dorsais 1**, principal; Ombro posterior 0,5; Romboides 0,5; Trapézio médio e inferior 0,5 | Puxar ao quadril leva o braço para trás junto ao corpo: é ação do dorsal. | Média |
| Direção da puxada: ao abdômen | **Romboides 1**, principal; Dorsais 1; Ombro posterior 0,5; Trapézio médio e inferior 0,5 | Puxar ao abdômen divide o trabalho entre dorsal e romboides. | Baixa |
| Direção da puxada: ao peito ou ao rosto | **Romboides 1**, principal; Trapézio médio e inferior 1; Dorsais 0,5; Ombro posterior 0,5 | Puxar ao peito ou ao rosto abre o cotovelo e leva o trabalho ao meio das costas. | Média |
| Pegada fechada e neutra, ou triângulo + Direção da puxada: ao abdômen | **Dorsais 1**, principal; Ombro posterior 0,5; Romboides 0,5; Trapézio médio e inferior 0,5 | Com pegada fechada e neutra, puxar ao abdômen mantém o cotovelo rente ao corpo: o dorsal é o principal. | Baixa |
| Caminho do cotovelo: rente ao corpo | **Dorsais 1**, principal; Ombro posterior 0,5; Romboides 0,5; Trapézio médio e inferior 0,5 | Cotovelo rente ao corpo: o dorsal é o principal, seja qual for a posição da mão. | Média |
| Caminho do cotovelo: intermediário | **Romboides 1**, principal; Dorsais 1; Ombro posterior 0,5; Trapézio médio e inferior 0,5 | Cotovelo a meio caminho: dorsal e romboides trabalham por igual. | Baixa |
| Caminho do cotovelo: aberto | **Romboides 1**, principal; Trapézio médio e inferior 1; Dorsais 0,5; Ombro posterior 0,5 | Cotovelo aberto: romboides e trapézio médio trabalham direto e o dorsal só ajuda. | Média |
| Apoio do corpo: sem apoio + Inclinação do tronco: inclinado ou horizontal | Lombar 0,5 | Inclinado e sem apoio, a lombar segura o tronco. | Média |
| Caminho do cotovelo: intermediário + Direção da puxada: ao quadril | **Dorsais 1**, principal; Romboides 1 | Terminando no quadril, o dorsal passa a ser o principal. | Baixa |
| Caminho do cotovelo: aberto + Direção da puxada: ao rosto | **Ombro posterior 1**, principal | Aberta e ao rosto, a remada move o braço para o lado e para trás: o ombro posterior é o principal. | Baixa |
| Caminho do cotovelo: aberto + Direção da puxada: ao peito | Ombro posterior 1 | Aberta e ao peito, o ombro posterior também trabalha direto. | Baixa |
| Apoio do corpo: costas apoiadas, mão apoiada, mão e joelho apoiados ou peito apoiado | Lombar sai | Com o tronco apoiado, a lombar deixa de contar. | Média |

<details><summary>As 23 variações prontas do catálogo</summary>

| Variação | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Curvada · Pronada · Barra | **Romboides** · Dorsais | Bíceps · Braquial · Braquiorradial · Lombar · Ombro posterior · Trapézio médio e inferior |
| Baixa · Triângulo · Polia | **Dorsais** | Bíceps · Braquial · Braquiorradial · Ombro posterior · Romboides · Trapézio médio e inferior |
| Serrote · Um halter · Unilateral | **Dorsais** | Bíceps · Braquial · Braquiorradial · Ombro posterior · Romboides · Trapézio médio e inferior |
| Cavalinho · Barra | **Romboides** · Dorsais | Bíceps · Braquial · Braquiorradial · Lombar · Ombro posterior · Trapézio médio e inferior |
| Curvada · Supinada · Barra | **Dorsais** | Bíceps · Braquial · Braquiorradial · Lombar · Ombro posterior · Romboides · Trapézio médio e inferior |
| Pendlay · Barra | **Romboides** · Dorsais | Bíceps · Braquial · Braquiorradial · Lombar · Ombro posterior · Trapézio médio e inferior |
| Curvada · Pronada · Dois halteres | **Romboides** · Dorsais | Bíceps · Braquial · Braquiorradial · Lombar · Ombro posterior · Trapézio médio e inferior |
| Apoiada no banco · Dois halteres | **Romboides** · Dorsais | Bíceps · Braquial · Braquiorradial · Ombro posterior · Trapézio médio e inferior |
| Baixa · Aberta · Polia | **Romboides** · Trapézio médio e inferior | Bíceps · Braquial · Braquiorradial · Dorsais · Ombro posterior |
| Baixa · Supinada · Polia | **Dorsais** | Bíceps · Braquial · Braquiorradial · Ombro posterior · Romboides · Trapézio médio e inferior |
| Baixa · Polia · Unilateral | **Dorsais** | Bíceps · Braquial · Braquiorradial · Ombro posterior · Romboides · Trapézio médio e inferior |
| Sentada · Pronada · Máquina | **Romboides** · Dorsais | Bíceps · Braquial · Braquiorradial · Ombro posterior · Trapézio médio e inferior |
| Sentada · Pronada · Máquina · Unilateral | **Romboides** · Dorsais | Bíceps · Braquial · Braquiorradial · Ombro posterior · Trapézio médio e inferior |
| Alta (costas) · Máquina | **Dorsais** | Bíceps · Braquial · Braquiorradial · Ombro posterior · Romboides · Trapézio médio e inferior |
| Alta (costas) · Máquina · Unilateral | **Dorsais** | Bíceps · Braquial · Braquiorradial · Ombro posterior · Romboides · Trapézio médio e inferior |
| Cavalinho com apoio · Máquina | **Romboides** · Trapézio médio e inferior | Bíceps · Braquial · Braquiorradial · Dorsais · Ombro posterior |
| Curvada · Pronada · Smith | **Romboides** · Dorsais | Bíceps · Braquial · Braquiorradial · Lombar · Ombro posterior · Trapézio médio e inferior |
| Invertida · Peso corporal | **Romboides** · Dorsais | Bíceps · Braquial · Braquiorradial · Ombro posterior · Trapézio médio e inferior |
| Sentada · Neutra · Cotovelo rente · Máquina | **Dorsais** | Bíceps · Braquial · Braquiorradial · Ombro posterior · Romboides · Trapézio médio e inferior |
| Sentada · Aberta · Cotovelo aberto · Máquina | **Romboides** · Trapézio médio e inferior | Bíceps · Braquial · Braquiorradial · Dorsais · Ombro posterior |
| Invertida · Argolas ou fita de suspensão | **Romboides** · Dorsais | Bíceps · Braquial · Braquiorradial · Ombro posterior · Trapézio médio e inferior |
| Apoiada no banco · Cotovelo aberto · Puxando ao peito · Dois halteres | **Romboides** · Ombro posterior · Trapézio médio e inferior | Bíceps · Braquial · Braquiorradial · Dorsais |
| Cavalinho · Landmine (barra ancorada) | **Romboides** · Dorsais | Bíceps · Braquial · Braquiorradial · Lombar · Ombro posterior · Trapézio médio e inferior |

</details>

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

| Quando | Efeito | Motivo | Confiança |
| --- | --- | --- | --- |
| Todos os tipos | **Ombro lateral 1**, principal; Trapézio superior 0,5 | Subir os cotovelos pela lateral é ação do ombro; o trapézio superior completa a subida. | Média |

<details><summary>As 3 variações prontas do catálogo</summary>

| Variação | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Tradicional · Barra | **Ombro lateral** | Trapézio superior |
| Tradicional · Dois halteres | **Ombro lateral** | Trapézio superior |
| Tradicional · Polia | **Ombro lateral** | Trapézio superior |

</details>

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

| Quando | Efeito | Motivo | Confiança |
| --- | --- | --- | --- |
| Todos os tipos | **Bíceps 1**, principal; Braquial 1; Braquiorradial 0,5 | Dobrar o cotovelo com a palma para cima trabalha o bíceps e, por baixo dele, o braquial. | Alta |
| Bayesian · Concentrada · Inclinada · Polia alta · Scott · Spider | **Bíceps 1**, principal; Braquial 1; Braquiorradial 0,5 | O apoio ou a posição do braço não isola uma cabeça do bíceps. O que muda a participação é a orientação da mão. | Alta |
| Martelo | **Braquial 1**, principal; Bíceps 0,5; Braquiorradial 0,5 | Com a mão neutra, o braquial é o principal; bíceps e braquiorradial ajudam. | Média |
| Inversa | **Braquiorradial 1**, principal; Braquial 1; Bíceps 0,5 | Com a palma para baixo, o bíceps perde força e o braquiorradial assume, junto do braquial. | Média |
| Posição do braço: aberto para o lado, acima da cabeça, à frente do tronco, ao lado do tronco ou atrás do tronco | Não muda | Braço à frente ou atrás do corpo não isola uma cabeça do bíceps: no estudo, as duas roscas cresceram igual. | Média |
| Orientação da pegada: semipronada ou neutra | **Braquial 1**, principal; Bíceps 0,5; Braquiorradial 0,5 | Com a mão neutra, o braquial é o principal; bíceps e braquiorradial ajudam. | Média |
| Orientação da pegada: pronada | **Braquiorradial 1**, principal; Braquial 1; Bíceps 0,5 | Com a palma para baixo, o bíceps perde força e o braquiorradial assume, junto do braquial. | Média |

<details><summary>As 27 variações prontas do catálogo</summary>

| Variação | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Direta · Barra | **Bíceps** · Braquial | Braquiorradial |
| Direta · Dois halteres · Alternada | **Bíceps** · Braquial | Braquiorradial |
| Martelo · Dois halteres | **Braquial** | Bíceps · Braquiorradial |
| Concentrada · Um halter · Unilateral | **Bíceps** · Braquial | Braquiorradial |
| Direta · Barra W | **Bíceps** · Braquial | Braquiorradial |
| Direta · Dois halteres | **Bíceps** · Braquial | Braquiorradial |
| Direta · Um halter · Unilateral | **Bíceps** · Braquial | Braquiorradial |
| Direta · Polia baixa · Polia | **Bíceps** · Braquial | Braquiorradial |
| Direta · Polia baixa · Polia · Unilateral | **Bíceps** · Braquial | Braquiorradial |
| Polia alta · Duas polias | **Bíceps** · Braquial | Braquiorradial |
| Bayesian · Polia · Unilateral | **Bíceps** · Braquial | Braquiorradial |
| Inclinada · Dois halteres | **Bíceps** · Braquial | Braquiorradial |
| Inclinada · Dois halteres · Alternada | **Bíceps** · Braquial | Braquiorradial |
| Martelo · Dois halteres · Alternada | **Braquial** | Bíceps · Braquiorradial |
| Martelo · Corda · Polia | **Braquial** | Bíceps · Braquiorradial |
| Scott · Supinada · Barra W | **Bíceps** · Braquial | Braquiorradial |
| Scott · Supinada · Um halter · Unilateral | **Bíceps** · Braquial | Braquiorradial |
| Scott · Supinada · Máquina | **Bíceps** · Braquial | Braquiorradial |
| Spider · Dois halteres | **Bíceps** · Braquial | Braquiorradial |
| Inversa · Barra | **Braquiorradial** · Braquial | Bíceps |
| Inversa · Polia | **Braquiorradial** · Braquial | Bíceps |
| Direta · Máquina | **Bíceps** · Braquial | Braquiorradial |
| Scott · Neutra · Um halter · Unilateral | **Braquial** | Bíceps · Braquiorradial |
| Scott · Supinada · Barra | **Bíceps** · Braquial | Braquiorradial |
| Inversa · Barra W | **Braquiorradial** · Braquial | Bíceps |
| Inclinada · Neutra · Dois halteres | **Braquial** | Bíceps · Braquiorradial |
| Scott · Neutra · Dois halteres | **Braquial** | Bíceps · Braquiorradial |

</details>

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

| Quando | Efeito | Motivo | Confiança |
| --- | --- | --- | --- |
| Todos os tipos | **Rotadores externos do ombro 1**, principal | Girar o braço para fora é ação do infraespinal e do redondo menor, não do deltoide. | Alta |
| Interna | **Subescapular 1**, principal | Girar o braço para dentro é ação do subescapular, não do deltoide. | Alta |

<details><summary>As 5 variações prontas do catálogo</summary>

| Variação | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Externa · Polia · Unilateral | **Rotadores externos do ombro** | — |
| Interna · Polia · Unilateral | **Subescapular** | — |
| Externa · Elástico · Unilateral | **Rotadores externos do ombro** | — |
| Interna · Elástico · Unilateral | **Subescapular** | — |
| Externa deitado · Um halter · Unilateral | **Rotadores externos do ombro** | — |

</details>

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

| Quando | Efeito | Motivo | Confiança |
| --- | --- | --- | --- |
| Todos os tipos | **Vastos 1**, principal; Glúteo máximo 1; Adutor magno 0,5; Glúteo médio e mínimo 0,5 | Subir com uma perna usa vastos e glúteo direto; o glúteo médio segura o quadril. | Média |
| Inclinação do tronco: inclinado ou horizontal | **Glúteo máximo 1**, principal | Com o tronco inclinado à frente, o quadril trabalha mais: o glúteo é o principal. | Média |

<details><summary>As 2 variações prontas do catálogo</summary>

| Variação | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Tradicional · Peso corporal · Unilateral | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo |
| Tradicional · Dois halteres · Unilateral | **Vastos** · Glúteo máximo | Adutor magno · Glúteo médio e mínimo |

</details>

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

| Quando | Efeito | Motivo | Confiança |
| --- | --- | --- | --- |
| Todos os tipos | **Peito médio e inferior 1**, principal; Ombro anterior 0,5; Peito superior 0,5; Tríceps, lateral e medial 0,5 | Empurrar à frente trabalha o peito inteiro, com ajuda do tríceps e da frente do ombro. | Alta |
| Inclinado | **Peito superior 1**, principal; Ombro anterior 0,5; Peito médio e inferior 0,5; Tríceps, lateral e medial 0,5 | Com o banco inclinado, o peito superior passa a ser o principal. | Média |
| Declinado | **Peito médio e inferior 1**, principal; Ombro anterior 0,5; Tríceps, lateral e medial 0,5 | No banco declinado, o esforço fica no peito médio e inferior. | Média |
| Inclinado — Ângulo do banco: 45° | Não muda | A 45°, a frente do ombro trabalha mais que a 30°, mas falta estudo que justifique contar uma série inteira. | Média |
| Inclinado — Ângulo do banco: 15° ou 30° | Não muda | Entre 15° e 30°, o peito superior trabalha bem sem que o ombro assuma. | Média |
| Orientação da pegada: pronada, semipronada ou neutra | Não muda | A orientação da mão muda o conforto do ombro; não há estudo que justifique outra participação. | Baixa |
| Abertura da pegada: fechada | Tríceps, lateral e medial 1 | Com as mãos próximas, o cotovelo dobra mais e o tríceps passa a trabalhar direto. | Média |
| Declinado · Reto — Abertura da pegada: fechada | **Tríceps, lateral e medial 1**, principal | É a versão que se usa para tríceps, por isso ele é o principal; o peito continua direto. | Média |
| Ângulo do banco: 60° | **Ombro anterior 1**, principal; Peito superior 1; Peito médio e inferior sai | A 60°, a frente do ombro assume o lugar principal, junto do peito superior. | Média |
| Ângulo do banco: 75° ou 90° | **Ombro anterior 1**, principal; Peito superior 0,5; Peito médio e inferior sai | Com o banco quase reto, o supino vira um desenvolvimento: ombro direto e peito superior indireto. | Média |

<details><summary>As 18 variações prontas do catálogo</summary>

| Variação | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Reto · Pronada · Barra | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial |
| Reto · Pronada · Dois halteres | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial |
| Inclinado · Pronada · Barra | **Peito superior** | Ombro anterior · Peito médio e inferior · Tríceps, lateral e medial |
| Inclinado · Pronada · Dois halteres | **Peito superior** | Ombro anterior · Peito médio e inferior · Tríceps, lateral e medial |
| Declinado · Barra | **Peito médio e inferior** | Ombro anterior · Tríceps, lateral e medial |
| Declinado · Dois halteres | **Peito médio e inferior** | Ombro anterior · Tríceps, lateral e medial |
| Vertical · Pronada · Máquina | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial |
| Vertical · Pronada · Máquina · Unilateral | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial |
| Convergente · Máquina | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial |
| Inclinado · Pronada · Máquina | **Peito superior** | Ombro anterior · Peito médio e inferior · Tríceps, lateral e medial |
| Declinado · Máquina | **Peito médio e inferior** | Ombro anterior · Tríceps, lateral e medial |
| Reto · Pronada · Smith | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial |
| Inclinado · Pronada · Smith | **Peito superior** | Ombro anterior · Peito médio e inferior · Tríceps, lateral e medial |
| Reto · Neutra · Dois halteres | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial |
| Reto · Fechada · Barra | **Tríceps, lateral e medial** · Peito médio e inferior | Ombro anterior · Peito superior |
| Inclinado · Neutra · Dois halteres | **Peito superior** | Ombro anterior · Peito médio e inferior · Tríceps, lateral e medial |
| Vertical · Neutra · Máquina | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial |
| Reto · Neutra · Barra multipegadas | **Peito médio e inferior** | Ombro anterior · Peito superior · Tríceps, lateral e medial |

</details>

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

| Quando | Efeito | Motivo | Confiança |
| --- | --- | --- | --- |
| Todos os tipos | **Tibial anterior 1**, principal | Puxar a ponta do pé para cima é ação do tibial anterior, o contrário da panturrilha. | Alta |

<details><summary>As 6 variações prontas do catálogo</summary>

| Variação | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Na parede · Peso corporal | **Tibial anterior** | — |
| Máquina · Máquina | **Tibial anterior** | — |
| Tib bar · Anilha ou peso extra | **Tibial anterior** | — |
| Tib bar · Anilha ou peso extra · Unilateral | **Tibial anterior** | — |
| Sentado · Elástico · Unilateral | **Tibial anterior** | — |
| Sentado · Polia · Unilateral | **Tibial anterior** | — |

</details>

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

| Quando | Efeito | Motivo | Confiança |
| --- | --- | --- | --- |
| Todos os tipos | **Tríceps, lateral e medial 1**, principal; Tríceps, cabeça longa 1 | Esticar o cotovelo trabalha o tríceps inteiro. | Alta |
| Francês · Testa | **Tríceps, cabeça longa 1**, principal; Tríceps, lateral e medial 1 | Com o braço elevado, a cabeça longa trabalha alongada, onde ela mais cresceu no estudo. | Alta |
| Coice | **Tríceps, lateral e medial 1**, principal; Tríceps, cabeça longa 0,5 | Com o braço atrás do corpo, a cabeça longa trabalha encurtada e ajuda menos. | Média |
| Orientação da pegada: pronada, semipronada, neutra, semissupinada ou supinada | Não muda | Virar a mão não isola uma cabeça do tríceps, porque ele não gira o antebraço. | Média |
| Posição do braço: acima da cabeça | **Tríceps, cabeça longa 1**, principal; Tríceps, lateral e medial 1 | Com o braço acima da cabeça, a cabeça longa trabalha alongada, onde ela mais cresceu no estudo. | Alta |
| Posição do braço: atrás do tronco | **Tríceps, lateral e medial 1**, principal; Tríceps, cabeça longa 0,5 | Com o braço atrás do corpo, a cabeça longa trabalha encurtada e ajuda menos. | Média |
| Posição do braço: ao lado do tronco | **Tríceps, lateral e medial 1**, principal; Tríceps, cabeça longa 1 | Com o braço ao lado do corpo, o tríceps inteiro trabalha; a cabeça longa cresce menos que com o braço elevado. | Média |

<details><summary>As 18 variações prontas do catálogo</summary>

| Variação | Conta 1 (principal em negrito) | Conta 0,5 |
| --- | --- | --- |
| Polia · Barra reta · Polia | **Tríceps, lateral e medial** · Tríceps, cabeça longa | — |
| Polia · Corda · Polia | **Tríceps, lateral e medial** · Tríceps, cabeça longa | — |
| Francês · Um halter | **Tríceps, cabeça longa** · Tríceps, lateral e medial | — |
| Testa · Barra | **Tríceps, cabeça longa** · Tríceps, lateral e medial | — |
| Polia · Barra V · Polia | **Tríceps, lateral e medial** · Tríceps, cabeça longa | — |
| Polia · Supinada · Polia | **Tríceps, lateral e medial** · Tríceps, cabeça longa | — |
| Polia · Polia · Unilateral | **Tríceps, lateral e medial** · Tríceps, cabeça longa | — |
| Cruzado · Polia · Unilateral | **Tríceps, lateral e medial** · Tríceps, cabeça longa | — |
| Francês · Um halter · Unilateral | **Tríceps, cabeça longa** · Tríceps, lateral e medial | — |
| Francês · Barra W | **Tríceps, cabeça longa** · Tríceps, lateral e medial | — |
| Francês · Corda · Polia | **Tríceps, cabeça longa** · Tríceps, lateral e medial | — |
| Francês · Polia · Unilateral | **Tríceps, cabeça longa** · Tríceps, lateral e medial | — |
| Testa · Barra W | **Tríceps, cabeça longa** · Tríceps, lateral e medial | — |
| Testa · Dois halteres | **Tríceps, cabeça longa** · Tríceps, lateral e medial | — |
| Testa · Polia | **Tríceps, cabeça longa** · Tríceps, lateral e medial | — |
| Coice · Um halter · Unilateral | **Tríceps, lateral e medial** | Tríceps, cabeça longa |
| Coice · Polia · Unilateral | **Tríceps, lateral e medial** | Tríceps, cabeça longa |
| Máquina · Máquina | **Tríceps, lateral e medial** · Tríceps, cabeça longa | — |

</details>

## 8. Fora da biblioteca

Saíram das escolhas, mas continuam valendo para quem já os tem em treinos ou planos. A tabela traz a participação de base; alguns tipos têm a sua.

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

## 9. Limites

- A participação é uma estimativa para comparar séries. Não mede o corpo de cada pessoa nem prevê crescimento.
- Boa parte das regras vem de anatomia, sem estudo específico. A [lista de estudos](decisoes/regras-de-participacao.md#evidência) diz o que foi conferido e o que não foi.
- **Falta a revisão por um profissional de educação física.**
