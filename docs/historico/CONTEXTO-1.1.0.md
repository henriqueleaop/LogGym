# LogGym: contexto do app

> Retrato da 1.1.0, de 29/12/2026. Não é atualizado: para a versão atual, veja [variações e ativação](../produto/VARIACOES-E-ATIVACAO.md) e o [índice](../README.md).

Este arquivo explica como o LogGym funciona, com foco em como ele organiza exercícios, variações, músculos e participações. Os números e o catálogo foram tirados do código da versão 1.1.0, em 29/12/2026.

**Para quem vai responder com base nele:** trate o que está aqui como o comportamento atual. Se uma regra não estiver descrita, diga que não sabe em vez de supor. Ao sugerir mudanças, separe o que já existe do que seria novo, e use os nomes de grupos, subgrupos e exercícios como aparecem aqui.

**Sumário:** 1. O app · 2. Mapa dos conceitos · 3. Exercício pai, tipo e variação · 4. Características · 5. Equipamento, execução e carga · 6. Grupos e subgrupos · 7. Participação muscular · 8. Como as séries são contadas · 9. Critérios da participação · 10. O que muda em treinos já feitos · 11. Pontos ambíguos e limites · 12. Ideias em aberto · 13. Exercícios pai · 14. Catálogo completo

## 1. O app

O LogGym é um aplicativo Android para planejar e registrar treinos de musculação. Funciona offline e sem conta: os dados ficam no aparelho. O ciclo é **montar o plano → fazer o treino → consultar o resultado**.

| Área | O que faz |
| --- | --- |
| Planos | Um plano tem divisões (Push, Pull, Legs), e cada divisão tem exercícios com séries, faixa de repetições ou duração, e descanso. Só um plano fica ativo |
| Treino | Blocos de série com carga e repetições, valores do último treino já preenchidos, cronômetro de descanso e troca de exercício. Só há um treino em andamento por vez |
| Histórico | Calendário, filtros e edição de treinos concluídos |
| Estatísticas | Quatro abas: Geral, Músculos, Exercícios e Plano |
| Exercícios | Biblioteca com catálogo editável e exercícios próprios |
| Backup | Arquivo manual ou automático |

Tecnologia: Kotlin, Jetpack Compose, Material 3, Room, DataStore, Hilt, Coroutines e Flow.

## 2. Mapa dos conceitos

```text
Exercício pai            Remada                       o que a lista mostra; nunca é executado sozinho
└─ Tipo                  Cavalinho com apoio          o movimento dentro do pai
   └─ Variação           + equipamento + execução + características
      │                                               é o que entra no plano e no treino
      ├─ Participação    Parte superior das costas 1 (principal), Dorsais 0,5...
      ├─ Histórico, recordes e evolução próprios
      └─ Observação própria

Grupo muscular           Costas
└─ Subgrupo              Dorsais, Parte superior das costas, Lombar

Meta (séries, repetições, descanso): pertence ao exercício dentro do plano, não à variação.
```

| Catálogo atual | Quantidade |
| --- | ---: |
| Exercícios pai | 35 |
| Tipos | 134 |
| Variações oferecidas | 288 |
| Variações retiradas, que só continuam para quem já as usa | 378 |
| Grupos principais | 14 |
| Subgrupos | 27 |

## 3. Exercício pai, tipo e variação

**Exercício pai** é o nome amplo: Rosca, Supino, Remada, Puxada. Serve para encontrar e agrupar. Não tem histórico.

**Tipo** é o movimento dentro do pai: na Rosca, por exemplo, Martelo, Scott e Inversa.

**Variação** é o exercício de verdade. Ela é identificada por esta combinação:

> pai + tipo + equipamento + execução + características

| Situação | Resultado |
| --- | --- |
| Mesma combinação | É a mesma variação, com o mesmo histórico |
| Escolheu outro equipamento, execução ou característica | É outra variação. Cargas, recordes e evolução não se misturam |
| Mudou só a meta, a observação ou a participação | Continua a mesma variação |

Exemplo: a Remada baixa na polia com triângulo e a com pegada aberta são duas variações.

**Martelo e inversa são tipos, não pegadas.** São nomes que todos usam. Por isso, uma rosca direta não oferece "pegada neutra": isso já é a martelo. A exceção no catálogo é a Rosca martelo Scott, que é do tipo Scott com pegada neutra.

**Origem das variações**

- **Do catálogo:** a pessoa pode editar nome, descrição, equipamento, execução, características e músculos. O campo editado deixa de acompanhar o catálogo até "Restaurar padrão original".
- **Criada pela pessoa:** em um pai do catálogo ou em um pai próprio. O tipo pode ter nome livre, de até 40 caracteres.
- **Biblioteca:** uma variação pode estar salva ou não. Fora da biblioteca, funciona igual no plano, no treino e nas estatísticas.

**Nome na tela:** título curto e uma linha de detalhes, como "Remada cavalinho com apoio de peito" e "Aberta · Semipronada · Máquina de anilhas". Um nome digitado pela pessoa aparece como foi escrito.

## 4. Características

Todas são opcionais, com no máximo uma opção de cada. "Não informado" é diferente de qualquer opção: o app nunca supõe a pegada.

| Característica | Opções | Quando aparece |
| --- | --- | --- |
| Abertura da pegada | Fechada, Média, Aberta | Sempre |
| Orientação da pegada | Pronada, Semipronada, Neutra, Semissupinada, Supinada | Sempre |
| Pegador | Barra reta, Barra V, Corda, Triângulo, Argola | Polia e máquina |
| Posição do corpo | Em pé, Sentado, Deitado, Inclinado, Peito apoiado | Sempre, se o tipo já não disser |
| Pés | Centralizados, Altos, Baixos, Afastados, Próximos | Sempre |
| Altura da polia | Alta, Média, Baixa | Só polia |

As mais úteis para cada pai ficam à vista; as outras, em "Mais características". No catálogo, 73 das 288 variações já trazem alguma.

**O app não calcula músculos pela pegada.** Uma variação nova recebe a participação da variação conhecida mais parecida, como sugestão, e a pessoa pode editar.

## 5. Equipamento, execução e carga

**Equipamentos:** Barra, Barra W, Dois halteres, Um halter, Kettlebell, Máquina, Smith, Polia, Duas polias, Elástico, Anilha ou peso extra, Caneleira e Peso corporal.

Máquina pode ter detalhes: de placas ou de anilhas, com ou sem lados independentes. Cada combinação é outra variação, porque 40 kg de placas e 40 kg de anilhas são progressões diferentes.

**Execução:** bilateral, unilateral (um lado por vez) ou alternada (troca de lado a cada repetição). Unilateral e alternada não se combinam. No catálogo há 74 unilaterais e 13 alternadas.

**Registro:** carga e repetições, ou tempo. No catálogo, só estas são por tempo: Prancha, Prancha lateral, Prancha com anilha.

**Volume** = carga × repetições das séries concluídas.

| Caso | Carga anotada | Volume |
| --- | --- | --- |
| Barra, Smith, um halter, uma polia, máquina comum | Total | × 1 |
| Dois halteres, duas polias, máquina com lados independentes | De um lado | × 2 |
| Unilateral ou alternada | De um lado | × 2 |
| Unilateral com valores diferentes por lado | Uma por lado | Esquerda + direita |
| Exercício por tempo | Só referência | Não conta |

- As multiplicações não se acumulam: uma rosca alternada com dois halteres vale × 2, não × 4.
- Uma série unilateral, com os dois lados feitos, conta como **uma** série.
- Campo vazio é diferente de zero.

## 6. Grupos e subgrupos

São dois níveis: 14 grupos principais e 27 subgrupos.

- **Principal em:** variações oferecidas em que ele é o músculo principal.
- **Participa de:** variações oferecidas em que ele foi marcado, como principal ou não.

| Grupo | Subgrupo | Chave | Principal em | Participa de |
| --- | --- | --- | ---: | ---: |
| **Peito** | *marcado sem subgrupo* | `chest` | 0 | 0 |
| Peito | Peito superior | `chest_upper` | 9 | 27 |
| Peito | Peito médio e inferior | `chest_mid_lower` | 25 | 38 |
| **Costas** | *marcado sem subgrupo* | `back` | 0 | 0 |
| Costas | Dorsais | `lats` | 25 | 38 |
| Costas | Parte superior das costas — definição ambígua, ver seção 11 | `upper_back` | 12 | 40 |
| Costas | Lombar | `lower_back` | 7 | 22 |
| **Trapézio** | *marcado sem subgrupo* | `traps` | 0 | 0 |
| Trapézio | Trapézio superior | `traps_upper` | 4 | 7 |
| Trapézio | Trapézio médio e inferior | `traps_mid_lower` | 0 | 26 |
| **Ombros** | *marcado sem subgrupo* | `shoulders` | 2 | 2 |
| Ombros | Ombro anterior | `front_delts` | 16 | 50 |
| Ombros | Ombro lateral | `side_delts` | 10 | 21 |
| Ombros | Ombro posterior | `rear_delts` | 6 | 26 |
| **Bíceps** | *marcado sem subgrupo* | `biceps` | 0 | 34 |
| Bíceps | Bíceps, cabeça longa | `biceps_long` | 11 | 25 |
| Bíceps | Bíceps, cabeça curta | `biceps_short` | 7 | 25 |
| Bíceps | Braquial | `brachialis` | 4 | 25 |
| **Tríceps** | *marcado sem subgrupo* | `triceps` | 0 | 0 |
| Tríceps | Tríceps, cabeça longa | `triceps_long` | 9 | 22 |
| Tríceps | Tríceps, lateral e medial — Cabeças lateral e medial juntas | `triceps_lateral_medial` | 12 | 56 |
| **Antebraços** | *marcado sem subgrupo* | `forearms` | 0 | 0 |
| Antebraços | Flexores do antebraço | `forearm_flexors` | 2 | 2 |
| Antebraços | Extensores do antebraço — Extensores do punho **e braquiorradial** | `forearm_extensors` | 5 | 9 |
| **Abdômen** | *marcado sem subgrupo* | `abs` | 0 | 0 |
| Abdômen | Reto abdominal | `rectus_abdominis` | 15 | 26 |
| Abdômen | Oblíquos | `obliques` | 11 | 28 |
| Abdômen | Core profundo | `deep_core` | 2 | 5 |
| **Quadríceps** | *marcado sem subgrupo* | `quads` | 0 | 0 |
| Quadríceps | Reto femoral | `rectus_femoris` | 0 | 14 |
| Quadríceps | Vastos — Vasto lateral, medial e intermédio | `vasti` | 42 | 46 |
| **Posteriores de coxa** | *não tem subgrupos* | `hamstrings` | 16 | 28 |
| **Glúteos** | *marcado sem subgrupo* | `glutes` | 0 | 0 |
| Glúteos | Glúteo máximo | `glute_max` | 13 | 65 |
| Glúteos | Glúteo médio e mínimo | `glute_med_min` | 0 | 21 |
| **Panturrilhas** | *marcado sem subgrupo* | `calves` | 0 | 0 |
| Panturrilhas | Gastrocnêmio | `gastrocnemius` | 11 | 11 |
| Panturrilhas | Sóleo | `soleus` | 3 | 14 |
| Panturrilhas | Tibial anterior | `tibialis` | 2 | 2 |
| **Adutores** | *não tem subgrupos* | `adductors` | 3 | 42 |
| **Abdutores** | *não tem subgrupos* | `abductors` | 4 | 4 |

**Regras**

- Um exercício marca o grupo **ou** os subgrupos dele, não os dois. Quem marca só o grupo aparece como "sem subgrupo" no detalhe.
- Um grupo e seus subgrupos não se somam: vale a **maior** participação entre eles (seção 8).
- Trapézio é um grupo à parte, e não um subgrupo de Costas.
- Braquial fica dentro de Bíceps. Braquiorradial fica dentro de Extensores do antebraço.
- A pessoa pode criar grupos e subgrupos, arquivar ou excluir. Quem já tem subgrupos não pode virar subgrupo.
- Excluir um subgrupo não muda o total do grupo: se ele tinha a maior participação, ela passa para o grupo. Só nesse caso um exercício pode ficar com o grupo e um subgrupo marcados juntos.

## 7. Participação muscular

Cada variação tem uma lista de músculos, e cada músculo tem um **fator de 0 a 1**, com até duas casas. O fator diz quanto de uma série conta para ele.

| Regra | Detalhe |
| --- | --- |
| Principal | Um só por variação. Define se a série é direta e em qual músculo ela conta na aba Plano. O grupo do exercício pai na biblioteca é definido à parte (seção 13) |
| Padrão | Principal 1, demais 0,5 |
| Mais de um músculo em 1 | É permitido. No Agachamento, Vastos e Glúteo máximo valem 1, mas só um é o principal |
| Soma | Pode passar de 1. Os fatores não são percentuais que dividem a série |
| Fator 0 | Fica marcado, mas não conta |
| Catálogo | Usa só 1 e 0,5. A pessoa pode usar outros valores |

**Principal e fator 1 são coisas diferentes.** O principal é um só; o fator 1 pode se repetir.

A participação vale para a variação inteira, em todos os treinos e planos. Não existe uma participação diferente só para um dia.

## 8. Como as séries são contadas

> séries equivalentes = séries feitas × fator

**No grupo vale a maior participação entre os subgrupos, e não a soma.**

Exemplo com 4 séries de **Remada curvada com barra**:

| Músculo marcado | Fator | Séries equivalentes |
| --- | ---: | ---: |
| Parte superior das costas (principal) | 1 | 4 |
| Dorsais | 1 | 4 |
| Trapézio médio e inferior | 0,5 | 2 |
| Ombro posterior | 0,5 | 2 |
| Bíceps | 0,5 | 2 |
| Lombar | 0,5 | 2 |

| Total por grupo | Séries | Por quê |
| --- | ---: | --- |
| Costas | **4**, e não 10 | Maior entre Parte superior 1, Dorsais 1 e Lombar 0,5 |
| Trapézio | 2 | É outro grupo |
| Ombros | 2 | |
| Bíceps | 2 | |

**Diretas e indiretas:** a série é direta para o músculo principal e para o grupo dele. Nos outros, é indireta, mesmo com fator 1. No exemplo, as 4 séries são diretas para Costas e para Parte superior das costas, e indiretas para Dorsais.

**Cada tela conta de um jeito**

| Onde | Conta |
| --- | --- |
| Estatísticas > Músculos | Séries equivalentes por semana, separadas em diretas e indiretas, em 7, 14, 30 ou 90 dias ou em datas escolhidas. A meta semanal vem de uma volta completa pelas divisões do plano, com a mesma conta |
| Estatísticas > Plano | Séries reais, cada uma só no músculo principal. Mede se o previsto foi feito |
| Histórico com filtro de músculo | Séries equivalentes e volume atribuído (volume × fator) |
| Histórico sem filtro | Séries e volume reais |

- A meta por grupo aparece; por subgrupo, ainda não.
- A soma de todos os grupos passa do total de séries do treino. Isso é esperado.
- Treino parcial conta no volume por músculo e no plano, mas não em recordes, evolução e duração.

**Recordes**, sempre por variação e no máximo um por treino:

- **Carga:** maior que todas as anteriores.
- **Repetições:** mais do que já foi feito com aquela carga ou com uma maior.
- **Tempo:** maior duração.

O primeiro treino é a base de comparação, não um recorde.

## 9. Critérios da participação

A participação do catálogo foi revista em 28/12/2026 com base em estudos.

| Valor | Quando |
| --- | --- |
| 1 | Músculo principal, ou outro que cresceu ou foi ativado de forma comparável |
| 0,5 | Ajuda de forma relevante |
| Fora | Só estabiliza, ou não cresceu nos estudos de treino |

Estudo de treino vale mais que eletromiografia, porque ativação não é o mesmo que crescimento.

| Exercícios | Decisão |
| --- | --- |
| Agachamentos | Vastos principal; glúteo máximo 1 nos livres, no Smith e no belt squat; adutores 0,5; sem reto femoral. No hack, no pêndulo e no V-squat, glúteo máximo 0,5. O sissy squat é a exceção: só vastos e reto femoral, em 1 |
| Leg press | Vastos 1; glúteo máximo e adutores 0,5; sem reto femoral |
| Elevação pélvica | Sem posteriores de coxa |
| Terra convencional e sumô | Lombar (principal) e glúteo máximo 1; posteriores e vastos 0,5 |
| Panturrilha | Em pé, gastrocnêmio e sóleo 1. Sentada, só sóleo |
| Tríceps na polia, francês e testa | Cabeça longa e lateral/medial em 1 |
| Supino fechado e mergulhos | Sem a cabeça longa do tríceps |
| Roscas supinadas | As duas cabeças do bíceps em 1; braquial 0,5 |
| Rosca martelo | Braquial principal; cabeças do bíceps e extensores do antebraço 0,5 |
| Rosca inversa | Extensores do antebraço principal; braquial e bíceps 0,5 |
| Puxadas e barra fixa | Dorsais principal; parte superior das costas e bíceps 0,5. A pegada quase não muda a conta |

**Remadas: vale o caminho do cotovelo**

| Remada | Dorsais | Parte superior das costas | Trapézio médio e inferior |
| --- | ---: | ---: | ---: |
| **Cotovelo aberto:** baixa e sentada com pegada aberta, cavalinho com apoio de peito | 0,5 | 1 (principal) | 1 |
| **Intermediária:** curvada pronada, cavalinho, Pendlay, máquina, invertida, halteres no banco inclinado | 1 | 1 (principal) | 0,5 |
| **Junto ao corpo:** fechada, neutra, supinada, serrote, remada alta na máquina | 1 (principal) | 0,5 | 0,5 |

Em todas, ombro posterior e bíceps valem 0,5. A lombar entra com 0,5 nas curvadas sem apoio.

## 10. O que muda em treinos já feitos

| Ao mudar | Efeito no passado |
| --- | --- |
| Participação ou músculo principal | Muda as estatísticas por músculo de todos os treinos daquela variação |
| Execução ou equipamento, ao editar o cadastro da variação | Também vale para os treinos já feitos, e pode mudar o volume |
| Nome do exercício, do plano ou da divisão | O treino guarda o nome da época |
| Séries, repetições ou descanso no plano | Não muda treinos feitos. Cada período é comparado com a meta que valia nele |
| Trocar para outra variação | O histórico anterior fica com a variação antiga |

Cargas e repetições registradas nunca mudam por causa da classificação muscular.

## 11. Pontos ambíguos e limites

- **Parte superior das costas × Trapézio médio e inferior.** São regiões vizinhas em grupos diferentes. A primeira foi definida antes de o trapézio ser dividido e, na época, incluía o trapézio médio e inferior. Hoje a leitura mais coerente é que ela represente os romboides, mas isso **não está registrado como decisão**. No catálogo, as 26 variações com Trapézio médio e inferior também marcam Parte superior das costas, que está em 40.
- **Braquiorradial não tem subgrupo próprio.** Rosca martelo e inversa somam com extensão de punho em Extensores do antebraço.
- **Bíceps "sem subgrupo".** Puxadas e remadas marcam o grupo Bíceps inteiro (34 variações), e as roscas marcam as cabeças. O total do grupo inclui os dois; os números das cabeças, só as roscas.
- **Direta × fator 1.** Um músculo pode valer 1 e, ainda assim, contar como indireto.
- **Plano × Músculos.** As duas abas mostram números diferentes para o mesmo treino, porque uma conta séries reais no principal e a outra, séries equivalentes.
- **O fator é uma média.** Técnica, amplitude e anatomia mudam o resultado de cada pessoa.
- **Falta a revisão da classificação por profissional de educação física.**

## 12. Ideias em aberto

Nenhuma destas existe no app nem foi aprovada para implementação:

- Séries por músculo do plano, por grupo e subgrupo, sem depender de treinos feitos.
- Escolher entre contagem fracionada (1 e 0,5) ou única, por grupo ou subgrupo.
- Bi-set, drop-set e outros métodos.
- Queda de rendimento entre séries, descanso real e comparação entre lados.
- 1RM estimado, RIR e peso corporal.

## 13. Exercícios pai

O grupo é onde o pai aparece na biblioteca. O músculo principal pode variar entre as variações dele.

| Exercício pai | Grupo onde aparece | Tipos | Variações | Também encontrado por |
| --- | --- | ---: | ---: | --- |
| Supino | Peito | 5 | 17 | Bench press |
| Crucifixo | Peito | 3 | 9 | Fly |
| Flexão de braços | Peito | 5 | 6 | Push-up, Apoio |
| Mergulho | Peito | 3 | 4 | Dips |
| Pullover | Peito | 2 | 4 | — |
| Puxada | Costas | 2 | 9 | Puxada alta, Pulldown |
| Barra fixa | Costas | 1 | 5 | Pull-up |
| Remada | Costas | 10 | 20 | Row |
| Encolhimento | Trapézio | 1 | 4 | Shrug, Trapézio |
| Extensão lombar | Costas | 2 | 3 | — |
| Desenvolvimento | Ombros | 3 | 11 | Shoulder press |
| Elevação lateral | Ombros | 3 | 7 | — |
| Elevação frontal | Ombros | 1 | 5 | — |
| Crucifixo inverso | Ombros | 4 | 5 | — |
| Face pull | Ombros | 1 | 1 | — |
| Remada alta | Ombros | 1 | 3 | Upright row |
| Rotação de ombro | Ombros | 2 | 2 | — |
| Rosca | Bíceps | 9 | 25 | Rosca de bíceps, Bicep curl, Bíceps |
| Tríceps | Tríceps | 6 | 18 | Extensão de tríceps, Triceps extension |
| Punho e antebraço | Antebraços | 2 | 4 | — |
| Agachamento | Quadríceps | 9 | 14 | Squat |
| Agachamento búlgaro | Quadríceps | 1 | 4 | Bulgarian split squat, Búlgaro |
| Afundo | Quadríceps | 5 | 11 | Avanço, Lunge |
| Subida no banco | Quadríceps | 1 | 2 | — |
| Leg press | Quadríceps | 2 | 8 | — |
| Cadeira extensora | Quadríceps | 1 | 3 | Extensão de joelhos, Leg extension |
| Flexora | Posteriores de coxa | 4 | 8 | Flexão de joelhos, Leg curl |
| Levantamento terra | Posteriores de coxa | 7 | 13 | Deadlift |
| Elevação pélvica | Glúteos | 2 | 7 | Hip thrust |
| Glúteo coice | Glúteos | 2 | 5 | Extensão de quadril, Glúteo, Kickback |
| Abdução de quadril | Abdutores | 4 | 4 | — |
| Adução de quadril | Adutores | 3 | 3 | — |
| Panturrilha | Panturrilhas | 5 | 14 | Calf raise |
| Tibial | Panturrilhas | 2 | 2 | Dorsiflexão, Tibial anterior |
| Abdominal | Abdômen | 20 | 28 | Abdômen, Core, Abs |

## 14. Catálogo completo

As 288 variações oferecidas. Na participação, o músculo em **negrito** é o principal. Os que vêm antes de "0,5" valem 1, e o ponto e vírgula separa os demais.

### Peito

#### Supino (17)

| Tipo | Variação | Equipamento | Execução | Características | Participação |
| --- | --- | --- | --- | --- | --- |
| Reto | Supino reto com barra | Barra | Bilateral | Pegada: pronada | **Peito médio e inferior** · *0,5:* Peito superior; Tríceps, lateral e medial; Ombro anterior |
| Reto | Supino reto com halteres | Dois halteres | Bilateral | Pegada: pronada | **Peito médio e inferior** · *0,5:* Peito superior; Tríceps, lateral e medial; Ombro anterior |
| Reto | Supino reto no Smith | Smith | Bilateral | Pegada: pronada | **Peito médio e inferior** · *0,5:* Peito superior; Tríceps, lateral e medial; Ombro anterior |
| Reto | Supino reto com halteres e pegada neutra | Dois halteres | Bilateral | Pegada: neutra | **Peito médio e inferior** · *0,5:* Peito superior; Tríceps, lateral e medial; Ombro anterior |
| Reto | Supino reto com barra e pegada fechada | Barra | Bilateral | Abertura: fechada | **Tríceps, lateral e medial** · *0,5:* Peito médio e inferior; Peito superior; Ombro anterior |
| Inclinado | Supino inclinado com barra | Barra | Bilateral | Pegada: pronada | **Peito superior** · *0,5:* Peito médio e inferior; Ombro anterior; Tríceps, lateral e medial |
| Inclinado | Supino inclinado com halteres | Dois halteres | Bilateral | Pegada: pronada | **Peito superior** · *0,5:* Peito médio e inferior; Ombro anterior; Tríceps, lateral e medial |
| Inclinado | Supino inclinado na máquina | Máquina | Bilateral | Pegada: pronada | **Peito superior** · *0,5:* Peito médio e inferior; Tríceps, lateral e medial; Ombro anterior |
| Inclinado | Supino inclinado no Smith | Smith | Bilateral | Pegada: pronada | **Peito superior** · *0,5:* Peito médio e inferior; Tríceps, lateral e medial; Ombro anterior |
| Inclinado | Supino inclinado com halteres e pegada neutra | Dois halteres | Bilateral | Pegada: neutra | **Peito superior** · *0,5:* Peito médio e inferior; Ombro anterior; Tríceps, lateral e medial |
| Declinado | Supino declinado com barra | Barra | Bilateral | — | **Peito médio e inferior** · *0,5:* Tríceps, lateral e medial; Ombro anterior |
| Declinado | Supino declinado com halteres | Dois halteres | Bilateral | — | **Peito médio e inferior** · *0,5:* Tríceps, lateral e medial; Ombro anterior |
| Declinado | Supino declinado na máquina | Máquina | Bilateral | — | **Peito médio e inferior** · *0,5:* Tríceps, lateral e medial; Ombro anterior |
| Vertical | Supino vertical na máquina | Máquina | Bilateral | Pegada: pronada | **Peito médio e inferior** · *0,5:* Peito superior; Tríceps, lateral e medial; Ombro anterior |
| Vertical | Supino vertical unilateral na máquina | Máquina | Unilateral | Pegada: pronada | **Peito médio e inferior** · *0,5:* Peito superior; Tríceps, lateral e medial; Ombro anterior |
| Vertical | Supino vertical na máquina com pegada neutra | Máquina | Bilateral | Pegada: neutra | **Peito médio e inferior** · *0,5:* Peito superior; Tríceps, lateral e medial; Ombro anterior |
| Convergente | Supino convergente na máquina | Máquina | Bilateral | — | **Peito médio e inferior** · *0,5:* Peito superior; Tríceps, lateral e medial; Ombro anterior |

#### Crucifixo (9)

| Tipo | Variação | Equipamento | Execução | Características | Participação |
| --- | --- | --- | --- | --- | --- |
| Reto | Crucifixo com halteres | Dois halteres | Bilateral | — | **Peito médio e inferior** · *0,5:* Peito superior; Ombro anterior |
| Reto | Crucifixo na máquina | Máquina | Bilateral | — | **Peito médio e inferior** · *0,5:* Peito superior; Ombro anterior |
| Reto | Crucifixo unilateral na polia | Polia | Unilateral | — | **Peito médio e inferior** · *0,5:* Peito superior; Ombro anterior |
| Reto | Crucifixo reto na polia | Duas polias | Bilateral | — | **Peito médio e inferior** · *0,5:* Peito superior; Ombro anterior |
| Inclinado | Crucifixo inclinado com halteres | Dois halteres | Bilateral | — | **Peito superior** · *0,5:* Peito médio e inferior; Ombro anterior |
| Inclinado | Crucifixo inclinado na polia | Duas polias | Bilateral | — | **Peito superior** · *0,5:* Peito médio e inferior; Ombro anterior |
| Crossover | Crossover na polia | Duas polias | Bilateral | Polia: alta | **Peito médio e inferior** |
| Crossover | Crossover na polia baixa | Duas polias | Bilateral | Polia: baixa | **Peito superior** · *0,5:* Peito médio e inferior; Ombro anterior |
| Crossover | Crossover na polia média | Duas polias | Bilateral | Polia: média | **Peito médio e inferior** · *0,5:* Peito superior; Ombro anterior |

#### Flexão de braços (6)

| Tipo | Variação | Equipamento | Execução | Características | Participação |
| --- | --- | --- | --- | --- | --- |
| Tradicional | Flexão de braços | Peso corporal | Bilateral | — | **Peito médio e inferior** · *0,5:* Peito superior; Tríceps, lateral e medial; Ombro anterior |
| Tradicional | Flexão com colete | Anilha ou peso extra | Bilateral | — | **Peito médio e inferior** · *0,5:* Peito superior; Tríceps, lateral e medial; Ombro anterior |
| Joelhos apoiados | Flexão com joelhos apoiados | Peso corporal | Bilateral | — | **Peito médio e inferior** · *0,5:* Peito superior; Tríceps, lateral e medial; Ombro anterior |
| Inclinada | Flexão de braços inclinada | Peso corporal | Bilateral | — | **Peito médio e inferior** · *0,5:* Tríceps, lateral e medial; Ombro anterior |
| Declinada | Flexão de braços declinada | Peso corporal | Bilateral | — | **Peito superior** · *0,5:* Peito médio e inferior; Tríceps, lateral e medial; Ombro anterior |
| Diamante | Flexão diamante | Peso corporal | Bilateral | — | **Peito médio e inferior** + Tríceps, lateral e medial · *0,5:* Peito superior; Ombro anterior |

#### Mergulho (4)

| Tipo | Variação | Equipamento | Execução | Características | Participação |
| --- | --- | --- | --- | --- | --- |
| Paralelas | Mergulho nas paralelas | Peso corporal | Bilateral | — | **Peito médio e inferior** + Tríceps, lateral e medial · *0,5:* Ombro anterior |
| Paralelas | Mergulho nas paralelas com carga | Anilha ou peso extra | Bilateral | — | **Peito médio e inferior** + Tríceps, lateral e medial · *0,5:* Ombro anterior |
| Banco | Mergulho no banco | Peso corporal | Bilateral | — | **Tríceps, lateral e medial** · *0,5:* Peito médio e inferior |
| Máquina | Mergulho na máquina | Máquina | Bilateral | — | **Tríceps, lateral e medial** · *0,5:* Peito médio e inferior; Ombro anterior |

#### Pullover (4)

| Tipo | Variação | Equipamento | Execução | Características | Participação |
| --- | --- | --- | --- | --- | --- |
| Tradicional | Pullover com halter | Um halter | Bilateral | — | **Peito médio e inferior** · *0,5:* Dorsais; Tríceps, cabeça longa |
| Tradicional | Pullover na máquina | Máquina | Bilateral | — | **Dorsais** · *0,5:* Peito médio e inferior; Tríceps, cabeça longa |
| Braços estendidos | Pulldown com braços estendidos na polia | Polia | Bilateral | Pegador: barra reta | **Dorsais** · *0,5:* Tríceps, cabeça longa |
| Braços estendidos | Pulldown com braços estendidos e corda | Polia | Bilateral | Pegador: corda | **Dorsais** · *0,5:* Tríceps, cabeça longa |

### Costas

#### Puxada (9)

| Tipo | Variação | Equipamento | Execução | Características | Participação |
| --- | --- | --- | --- | --- | --- |
| Frontal | Puxada frontal | Polia | Bilateral | Pegada: pronada | **Dorsais** · *0,5:* Parte superior das costas; Bíceps |
| Frontal | Puxada frontal com pegada aberta | Polia | Bilateral | Abertura: aberta | **Dorsais** · *0,5:* Parte superior das costas; Bíceps |
| Frontal | Puxada frontal com triângulo | Polia | Bilateral | Pegador: triângulo | **Dorsais** · *0,5:* Parte superior das costas; Bíceps |
| Frontal | Puxada frontal supinada | Polia | Bilateral | Pegada: supinada | **Dorsais** · *0,5:* Parte superior das costas; Bíceps |
| Frontal | Puxada frontal com pegada neutra média | Polia | Bilateral | Pegada: neutra | **Dorsais** · *0,5:* Parte superior das costas; Bíceps |
| Frontal | Puxada unilateral na polia | Polia | Unilateral | Pegada: pronada | **Dorsais** · *0,5:* Parte superior das costas; Bíceps |
| Frontal | Puxada vertical na máquina articulada | Máquina | Bilateral | Pegada: pronada | **Dorsais** · *0,5:* Parte superior das costas; Bíceps |
| Frontal | Puxada vertical unilateral na máquina | Máquina | Unilateral | Pegada: pronada | **Dorsais** · *0,5:* Parte superior das costas; Bíceps |
| Por trás da cabeça | Puxada por trás da cabeça | Polia | Bilateral | — | **Dorsais** · *0,5:* Parte superior das costas; Bíceps |

#### Barra fixa (5)

| Tipo | Variação | Equipamento | Execução | Características | Participação |
| --- | --- | --- | --- | --- | --- |
| Tradicional | Barra fixa | Peso corporal | Bilateral | Pegada: pronada | **Dorsais** · *0,5:* Parte superior das costas; Bíceps |
| Tradicional | Barra fixa supinada | Peso corporal | Bilateral | Pegada: supinada | **Dorsais** · *0,5:* Parte superior das costas; Bíceps |
| Tradicional | Barra fixa com pegada neutra | Peso corporal | Bilateral | Pegada: neutra | **Dorsais** · *0,5:* Parte superior das costas; Bíceps |
| Tradicional | Barra fixa com pegada aberta | Peso corporal | Bilateral | Abertura: aberta | **Dorsais** · *0,5:* Parte superior das costas; Bíceps |
| Tradicional | Barra fixa com carga | Anilha ou peso extra | Bilateral | Pegada: pronada | **Dorsais** · *0,5:* Parte superior das costas; Bíceps |

#### Remada (20)

| Tipo | Variação | Equipamento | Execução | Características | Participação |
| --- | --- | --- | --- | --- | --- |
| Curvada | Remada curvada com barra | Barra | Bilateral | Pegada: pronada | **Parte superior das costas** + Dorsais · *0,5:* Trapézio médio e inferior; Ombro posterior; Bíceps; Lombar |
| Curvada | Remada curvada com barra supinada | Barra | Bilateral | Pegada: supinada | **Dorsais** · *0,5:* Parte superior das costas; Bíceps; Ombro posterior; Trapézio médio e inferior; Lombar |
| Curvada | Remada curvada com halteres | Dois halteres | Bilateral | Pegada: pronada | **Parte superior das costas** + Dorsais · *0,5:* Trapézio médio e inferior; Ombro posterior; Bíceps; Lombar |
| Curvada | Remada curvada no Smith | Smith | Bilateral | Pegada: pronada | **Parte superior das costas** + Dorsais · *0,5:* Trapézio médio e inferior; Ombro posterior; Bíceps; Lombar |
| Baixa | Remada baixa na polia | Polia | Bilateral | Pegador: triângulo | **Dorsais** · *0,5:* Parte superior das costas; Bíceps; Ombro posterior; Trapézio médio e inferior |
| Baixa | Remada baixa com pegada aberta na polia | Polia | Bilateral | Abertura: aberta | **Parte superior das costas** + Trapézio médio e inferior · *0,5:* Dorsais; Ombro posterior; Bíceps |
| Baixa | Remada baixa supinada na polia | Polia | Bilateral | Pegada: supinada | **Dorsais** · *0,5:* Parte superior das costas; Bíceps; Ombro posterior; Trapézio médio e inferior |
| Baixa | Remada baixa unilateral na polia | Polia | Unilateral | Pegador: triângulo | **Dorsais** · *0,5:* Parte superior das costas; Bíceps; Ombro posterior; Trapézio médio e inferior |
| Serrote | Remada unilateral com halter | Um halter | Unilateral | — | **Dorsais** · *0,5:* Parte superior das costas; Bíceps; Ombro posterior; Trapézio médio e inferior |
| Cavalinho | Remada cavalinho | Barra | Bilateral | — | **Parte superior das costas** + Dorsais · *0,5:* Trapézio médio e inferior; Ombro posterior; Bíceps; Lombar |
| Cavalinho com apoio | Remada cavalinho com apoio de peito | Máquina | Bilateral | — | **Parte superior das costas** + Trapézio médio e inferior · *0,5:* Dorsais; Ombro posterior; Bíceps |
| Apoiada no banco | Remada com halteres no banco inclinado | Dois halteres | Bilateral | — | **Parte superior das costas** + Dorsais · *0,5:* Trapézio médio e inferior; Ombro posterior; Bíceps |
| Sentada | Remada sentada na máquina | Máquina | Bilateral | Pegada: pronada | **Parte superior das costas** + Dorsais · *0,5:* Trapézio médio e inferior; Ombro posterior; Bíceps |
| Sentada | Remada unilateral na máquina | Máquina | Unilateral | Pegada: pronada | **Parte superior das costas** + Dorsais · *0,5:* Trapézio médio e inferior; Ombro posterior; Bíceps |
| Sentada | Remada sentada na máquina com pegada neutra | Máquina | Bilateral | Pegada: neutra | **Dorsais** · *0,5:* Parte superior das costas; Bíceps; Ombro posterior; Trapézio médio e inferior |
| Sentada | Remada sentada na máquina com pegada aberta | Máquina | Bilateral | Abertura: aberta | **Parte superior das costas** + Trapézio médio e inferior · *0,5:* Dorsais; Ombro posterior; Bíceps |
| Alta (costas) | Remada alta na máquina | Máquina | Bilateral | — | **Dorsais** · *0,5:* Parte superior das costas; Bíceps; Ombro posterior; Trapézio médio e inferior |
| Alta (costas) | Remada alta unilateral na máquina | Máquina | Unilateral | — | **Dorsais** · *0,5:* Parte superior das costas; Bíceps; Ombro posterior; Trapézio médio e inferior |
| Pendlay | Remada Pendlay | Barra | Bilateral | — | **Parte superior das costas** + Dorsais · *0,5:* Trapézio médio e inferior; Ombro posterior; Bíceps; Lombar |
| Invertida | Remada invertida na barra | Peso corporal | Bilateral | — | **Parte superior das costas** + Dorsais · *0,5:* Trapézio médio e inferior; Ombro posterior; Bíceps |

#### Extensão lombar (3)

| Tipo | Variação | Equipamento | Execução | Características | Participação |
| --- | --- | --- | --- | --- | --- |
| Banco romano | Hiperextensão lombar no banco | Peso corporal | Bilateral | — | **Lombar** · *0,5:* Posteriores de coxa; Glúteo máximo |
| Banco romano | Extensão lombar a 45° com anilha | Anilha ou peso extra | Bilateral | — | **Lombar** · *0,5:* Posteriores de coxa; Glúteo máximo |
| Máquina | Extensão lombar na máquina | Máquina | Bilateral | — | **Lombar** |

### Trapézio

#### Encolhimento (4)

| Tipo | Variação | Equipamento | Execução | Características | Participação |
| --- | --- | --- | --- | --- | --- |
| Tradicional | Encolhimento com halteres | Dois halteres | Bilateral | — | **Trapézio superior** |
| Tradicional | Encolhimento com barra | Barra | Bilateral | — | **Trapézio superior** |
| Tradicional | Encolhimento no Smith | Smith | Bilateral | — | **Trapézio superior** |
| Tradicional | Encolhimento na máquina | Máquina | Bilateral | — | **Trapézio superior** |

### Ombros

#### Desenvolvimento (11)

| Tipo | Variação | Equipamento | Execução | Características | Participação |
| --- | --- | --- | --- | --- | --- |
| Sentado | Desenvolvimento com halteres | Dois halteres | Bilateral | Pegada: pronada | **Ombro anterior** · *0,5:* Ombro lateral; Tríceps, lateral e medial |
| Sentado | Desenvolvimento sentado com barra | Barra | Bilateral | Pegada: pronada | **Ombro anterior** · *0,5:* Ombro lateral; Tríceps, lateral e medial |
| Sentado | Desenvolvimento com halteres e pegada neutra | Dois halteres | Bilateral | Pegada: neutra | **Ombro anterior** · *0,5:* Ombro lateral; Tríceps, lateral e medial |
| Sentado | Desenvolvimento unilateral com halter | Um halter | Unilateral | Pegada: pronada | **Ombro anterior** · *0,5:* Ombro lateral; Tríceps, lateral e medial |
| Sentado | Desenvolvimento alternado com halteres | Dois halteres | Alternada | Pegada: pronada | **Ombro anterior** · *0,5:* Ombro lateral; Tríceps, lateral e medial |
| Sentado | Desenvolvimento na máquina | Máquina | Bilateral | Pegada: pronada | **Ombro anterior** · *0,5:* Ombro lateral; Tríceps, lateral e medial |
| Sentado | Desenvolvimento unilateral na máquina | Máquina | Unilateral | Pegada: pronada | **Ombro anterior** · *0,5:* Ombro lateral; Tríceps, lateral e medial |
| Sentado | Desenvolvimento sentado no Smith | Smith | Bilateral | Pegada: pronada | **Ombro anterior** · *0,5:* Ombro lateral; Tríceps, lateral e medial |
| Em pé (militar) | Desenvolvimento militar com barra | Barra | Bilateral | — | **Ombro anterior** · *0,5:* Ombro lateral; Tríceps, lateral e medial |
| Em pé (militar) | Desenvolvimento em pé com halteres | Dois halteres | Bilateral | — | **Ombro anterior** · *0,5:* Ombro lateral; Tríceps, lateral e medial |
| Arnold | Desenvolvimento Arnold | Dois halteres | Bilateral | — | **Ombro anterior** · *0,5:* Ombro lateral; Tríceps, lateral e medial |

#### Elevação lateral (7)

| Tipo | Variação | Equipamento | Execução | Características | Participação |
| --- | --- | --- | --- | --- | --- |
| Em pé | Elevação lateral com halteres | Dois halteres | Bilateral | — | **Ombro lateral** |
| Em pé | Elevação lateral unilateral com halter | Um halter | Unilateral | — | **Ombro lateral** |
| Em pé | Elevação lateral unilateral na polia | Polia | Unilateral | — | **Ombro lateral** |
| Em pé | Elevação lateral na polia dupla | Duas polias | Bilateral | — | **Ombro lateral** |
| Em pé | Elevação lateral na máquina | Máquina | Bilateral | — | **Ombro lateral** |
| Sentada | Elevação lateral sentada com halteres | Dois halteres | Bilateral | — | **Ombro lateral** |
| Por trás do corpo | Elevação lateral na polia por trás do corpo | Polia | Unilateral | — | **Ombro lateral** |

#### Elevação frontal (5)

| Tipo | Variação | Equipamento | Execução | Características | Participação |
| --- | --- | --- | --- | --- | --- |
| Tradicional | Elevação frontal com halteres | Dois halteres | Bilateral | — | **Ombro anterior** |
| Tradicional | Elevação frontal com barra | Barra | Bilateral | — | **Ombro anterior** |
| Tradicional | Elevação frontal com anilha | Anilha ou peso extra | Bilateral | — | **Ombro anterior** |
| Tradicional | Elevação frontal alternada com halteres | Dois halteres | Alternada | — | **Ombro anterior** |
| Tradicional | Elevação frontal na polia baixa | Polia | Bilateral | Polia: baixa | **Ombro anterior** |

#### Crucifixo inverso (5)

| Tipo | Variação | Equipamento | Execução | Características | Participação |
| --- | --- | --- | --- | --- | --- |
| Curvado | Crucifixo inverso curvado com halteres | Dois halteres | Bilateral | — | **Ombro posterior** · *0,5:* Parte superior das costas; Trapézio médio e inferior |
| Apoiado no banco | Crucifixo inverso com halteres no banco inclinado | Dois halteres | Bilateral | — | **Ombro posterior** · *0,5:* Parte superior das costas; Trapézio médio e inferior |
| Em pé | Crucifixo inverso na polia | Duas polias | Bilateral | — | **Ombro posterior** · *0,5:* Parte superior das costas; Trapézio médio e inferior |
| Em pé | Crucifixo inverso unilateral na polia | Polia | Unilateral | — | **Ombro posterior** · *0,5:* Parte superior das costas; Trapézio médio e inferior |
| Sentado | Crucifixo inverso na máquina | Máquina | Bilateral | — | **Ombro posterior** · *0,5:* Parte superior das costas; Trapézio médio e inferior |

#### Face pull (1)

| Tipo | Variação | Equipamento | Execução | Características | Participação |
| --- | --- | --- | --- | --- | --- |
| Tradicional | Face pull na polia | Polia | Bilateral | — | **Ombro posterior** · *0,5:* Trapézio médio e inferior; Parte superior das costas |

#### Remada alta (3)

| Tipo | Variação | Equipamento | Execução | Características | Participação |
| --- | --- | --- | --- | --- | --- |
| Tradicional | Remada alta com barra | Barra | Bilateral | — | **Ombro lateral** · *0,5:* Trapézio superior |
| Tradicional | Remada alta com halteres | Dois halteres | Bilateral | — | **Ombro lateral** · *0,5:* Trapézio superior |
| Tradicional | Remada alta na polia | Polia | Bilateral | — | **Ombro lateral** · *0,5:* Trapézio superior |

#### Rotação de ombro (2)

| Tipo | Variação | Equipamento | Execução | Características | Participação |
| --- | --- | --- | --- | --- | --- |
| Externa | Rotação externa de ombro na polia | Polia | Unilateral | — | **Ombros** |
| Interna | Rotação interna de ombro na polia | Polia | Unilateral | — | **Ombros** |

### Bíceps

#### Rosca (25)

| Tipo | Variação | Equipamento | Execução | Características | Participação |
| --- | --- | --- | --- | --- | --- |
| Direta | Rosca direta com barra | Barra | Bilateral | — | **Bíceps, cabeça longa** + Bíceps, cabeça curta · *0,5:* Braquial |
| Direta | Rosca alternada com halteres | Dois halteres | Alternada | — | **Bíceps, cabeça longa** + Bíceps, cabeça curta · *0,5:* Braquial |
| Direta | Rosca direta com barra W | Barra W | Bilateral | — | **Bíceps, cabeça longa** + Bíceps, cabeça curta · *0,5:* Braquial |
| Direta | Rosca direta com halteres | Dois halteres | Bilateral | — | **Bíceps, cabeça longa** + Bíceps, cabeça curta · *0,5:* Braquial |
| Direta | Rosca direta unilateral com halter | Um halter | Unilateral | — | **Bíceps, cabeça longa** + Bíceps, cabeça curta · *0,5:* Braquial |
| Direta | Rosca direta na polia baixa | Polia | Bilateral | Polia: baixa | **Bíceps, cabeça longa** + Bíceps, cabeça curta · *0,5:* Braquial |
| Direta | Rosca unilateral na polia baixa | Polia | Unilateral | Polia: baixa | **Bíceps, cabeça longa** + Bíceps, cabeça curta · *0,5:* Braquial |
| Direta | Rosca de bíceps na máquina | Máquina | Bilateral | — | **Bíceps, cabeça longa** + Bíceps, cabeça curta · *0,5:* Braquial |
| Martelo | Rosca martelo com halteres | Dois halteres | Bilateral | — | **Braquial** · *0,5:* Bíceps, cabeça longa; Extensores do antebraço; Bíceps, cabeça curta |
| Martelo | Rosca martelo alternada com halteres | Dois halteres | Alternada | — | **Braquial** · *0,5:* Bíceps, cabeça longa; Extensores do antebraço; Bíceps, cabeça curta |
| Martelo | Rosca martelo com corda na polia | Polia | Bilateral | Pegador: corda | **Braquial** · *0,5:* Bíceps, cabeça longa; Extensores do antebraço; Bíceps, cabeça curta |
| Inclinada | Rosca inclinada com halteres | Dois halteres | Bilateral | — | **Bíceps, cabeça longa** + Bíceps, cabeça curta · *0,5:* Braquial |
| Inclinada | Rosca inclinada alternada com halteres | Dois halteres | Alternada | — | **Bíceps, cabeça longa** + Bíceps, cabeça curta · *0,5:* Braquial |
| Scott | Rosca Scott com barra W | Barra W | Bilateral | Pegada: supinada | **Bíceps, cabeça curta** + Bíceps, cabeça longa · *0,5:* Braquial |
| Scott | Rosca Scott unilateral com halter | Um halter | Unilateral | Pegada: supinada | **Bíceps, cabeça curta** + Bíceps, cabeça longa · *0,5:* Braquial |
| Scott | Rosca Scott na máquina | Máquina | Bilateral | Pegada: supinada | **Bíceps, cabeça curta** + Bíceps, cabeça longa · *0,5:* Braquial |
| Scott | Rosca martelo Scott unilateral com halter | Um halter | Unilateral | Pegada: neutra | **Braquial** · *0,5:* Bíceps, cabeça longa; Extensores do antebraço; Bíceps, cabeça curta |
| Scott | Rosca Scott com barra | Barra | Bilateral | Pegada: supinada | **Bíceps, cabeça curta** + Bíceps, cabeça longa · *0,5:* Braquial |
| Concentrada | Rosca concentrada | Um halter | Unilateral | — | **Bíceps, cabeça curta** + Bíceps, cabeça longa · *0,5:* Braquial |
| Spider | Rosca spider com halteres | Dois halteres | Bilateral | — | **Bíceps, cabeça curta** + Bíceps, cabeça longa · *0,5:* Braquial |
| Inversa | Rosca inversa com barra | Barra | Bilateral | — | **Extensores do antebraço** · *0,5:* Braquial; Bíceps, cabeça longa; Bíceps, cabeça curta |
| Inversa | Rosca inversa na polia | Polia | Bilateral | — | **Extensores do antebraço** · *0,5:* Braquial; Bíceps, cabeça longa; Bíceps, cabeça curta |
| Inversa | Rosca inversa com barra W | Barra W | Bilateral | — | **Extensores do antebraço** · *0,5:* Braquial; Bíceps, cabeça longa; Bíceps, cabeça curta |
| Bayesian | Rosca Bayesian na polia | Polia | Unilateral | — | **Bíceps, cabeça longa** + Bíceps, cabeça curta · *0,5:* Braquial |
| Polia alta | Rosca bíceps na polia alta | Duas polias | Bilateral | — | **Bíceps, cabeça curta** + Bíceps, cabeça longa · *0,5:* Braquial |

### Tríceps

#### Tríceps (18)

| Tipo | Variação | Equipamento | Execução | Características | Participação |
| --- | --- | --- | --- | --- | --- |
| Polia | Tríceps na polia | Polia | Bilateral | Pegador: barra reta | **Tríceps, lateral e medial** + Tríceps, cabeça longa |
| Polia | Tríceps corda na polia | Polia | Bilateral | Pegador: corda | **Tríceps, lateral e medial** + Tríceps, cabeça longa |
| Polia | Tríceps na polia com barra V | Polia | Bilateral | Pegador: barra V | **Tríceps, lateral e medial** + Tríceps, cabeça longa |
| Polia | Tríceps na polia supinado | Polia | Bilateral | Pegada: supinada | **Tríceps, lateral e medial** + Tríceps, cabeça longa |
| Polia | Tríceps unilateral na polia | Polia | Unilateral | Pegador: barra reta | **Tríceps, lateral e medial** + Tríceps, cabeça longa |
| Cruzado | Tríceps cruzado unilateral na polia | Polia | Unilateral | — | **Tríceps, lateral e medial** + Tríceps, cabeça longa |
| Francês | Tríceps francês com halter | Um halter | Bilateral | — | **Tríceps, cabeça longa** + Tríceps, lateral e medial |
| Francês | Tríceps francês unilateral com halter | Um halter | Unilateral | — | **Tríceps, cabeça longa** + Tríceps, lateral e medial |
| Francês | Tríceps francês com barra W | Barra W | Bilateral | — | **Tríceps, cabeça longa** + Tríceps, lateral e medial |
| Francês | Tríceps francês com corda na polia | Polia | Bilateral | Pegador: corda | **Tríceps, cabeça longa** + Tríceps, lateral e medial |
| Francês | Tríceps francês unilateral na polia | Polia | Unilateral | — | **Tríceps, cabeça longa** + Tríceps, lateral e medial |
| Testa | Tríceps testa com barra | Barra | Bilateral | — | **Tríceps, cabeça longa** + Tríceps, lateral e medial |
| Testa | Tríceps testa com barra W | Barra W | Bilateral | — | **Tríceps, cabeça longa** + Tríceps, lateral e medial |
| Testa | Tríceps testa com halteres | Dois halteres | Bilateral | — | **Tríceps, cabeça longa** + Tríceps, lateral e medial |
| Testa | Tríceps testa na polia | Polia | Bilateral | — | **Tríceps, cabeça longa** + Tríceps, lateral e medial |
| Coice | Tríceps coice unilateral com halter | Um halter | Unilateral | — | **Tríceps, lateral e medial** · *0,5:* Tríceps, cabeça longa |
| Coice | Tríceps coice unilateral na polia | Polia | Unilateral | — | **Tríceps, lateral e medial** · *0,5:* Tríceps, cabeça longa |
| Máquina | Tríceps extensão na máquina | Máquina | Bilateral | — | **Tríceps, lateral e medial** + Tríceps, cabeça longa |

### Antebraços

#### Punho e antebraço (4)

| Tipo | Variação | Equipamento | Execução | Características | Participação |
| --- | --- | --- | --- | --- | --- |
| Rosca de punho | Rosca de punho unilateral com halter | Um halter | Unilateral | — | **Flexores do antebraço** |
| Rosca de punho | Rosca de punho com barra | Barra | Bilateral | — | **Flexores do antebraço** |
| Extensão de punho | Extensão de punhos com barra | Barra | Bilateral | — | **Extensores do antebraço** |
| Extensão de punho | Extensão unilateral de punho com halter | Um halter | Unilateral | — | **Extensores do antebraço** |

### Abdômen

#### Abdominal (28)

| Tipo | Variação | Equipamento | Execução | Características | Participação |
| --- | --- | --- | --- | --- | --- |
| Supra (crunch) | Abdominal na polia | Polia | Bilateral | — | **Reto abdominal** · *0,5:* Oblíquos |
| Supra (crunch) | Abdominal crunch | Peso corporal | Bilateral | — | **Reto abdominal** · *0,5:* Oblíquos |
| Supra (crunch) | Abdominal crunch com anilha | Anilha ou peso extra | Bilateral | — | **Reto abdominal** · *0,5:* Oblíquos |
| Supra (crunch) | Abdominal na máquina | Máquina | Bilateral | — | **Reto abdominal** · *0,5:* Oblíquos |
| Completo | Abdominal completo no solo | Peso corporal | Bilateral | — | **Reto abdominal** · *0,5:* Oblíquos; Reto femoral |
| Remador | Abdominal remador | Peso corporal | Bilateral | — | **Reto abdominal** · *0,5:* Oblíquos; Reto femoral |
| Banco declinado | Abdominal no banco declinado | Peso corporal | Bilateral | — | **Reto abdominal** · *0,5:* Oblíquos; Reto femoral |
| Banco declinado | Abdominal declinado com anilha | Anilha ou peso extra | Bilateral | — | **Reto abdominal** · *0,5:* Oblíquos; Reto femoral |
| Infra (reverso) | Abdominal reverso | Peso corporal | Bilateral | — | **Reto abdominal** · *0,5:* Oblíquos; Reto femoral |
| Elevação de pernas, solo | Elevação de pernas | Peso corporal | Bilateral | — | **Reto abdominal** · *0,5:* Oblíquos; Reto femoral |
| Elevação de pernas, barra fixa | Elevação de pernas estendidas na barra fixa | Peso corporal | Bilateral | — | **Reto abdominal** · *0,5:* Oblíquos; Reto femoral |
| Elevação de joelhos, barra fixa | Elevação de joelhos na barra fixa | Peso corporal | Bilateral | — | **Reto abdominal** · *0,5:* Oblíquos; Reto femoral |
| Elevação de pernas, cadeira romana | Elevação de pernas na cadeira romana | Peso corporal | Bilateral | — | **Reto abdominal** · *0,5:* Oblíquos; Reto femoral |
| Elevação de joelhos, cadeira romana | Elevação de joelhos na cadeira romana | Peso corporal | Bilateral | — | **Reto abdominal** · *0,5:* Oblíquos; Reto femoral |
| Oblíquo | Abdominal oblíquo no solo | Peso corporal | Unilateral | — | **Oblíquos** · *0,5:* Reto abdominal |
| Bicicleta | Abdominal bicicleta | Peso corporal | Alternada | — | **Oblíquos** · *0,5:* Reto abdominal |
| Russian twist | Russian twist | Peso corporal | Alternada | — | **Oblíquos** · *0,5:* Reto abdominal |
| Russian twist | Russian twist com anilha | Anilha ou peso extra | Alternada | — | **Oblíquos** · *0,5:* Reto abdominal |
| Rotação de tronco | Rotação de tronco na máquina | Máquina | Unilateral | — | **Oblíquos** · *0,5:* Reto abdominal |
| Rotação de tronco | Rotação horizontal de tronco na polia | Polia | Unilateral | — | **Oblíquos** · *0,5:* Reto abdominal |
| Rotação diagonal | Rotação diagonal na polia alta | Polia | Unilateral | Polia: alta | **Oblíquos** · *0,5:* Reto abdominal |
| Flexão lateral | Flexão lateral de tronco com halter | Um halter | Unilateral | — | **Oblíquos** · *0,5:* Reto abdominal |
| Flexão lateral | Flexão lateral de tronco na polia | Polia | Unilateral | — | **Oblíquos** · *0,5:* Reto abdominal |
| Prancha | Prancha | Peso corporal | Bilateral, por tempo | — | **Core profundo** · *0,5:* Reto abdominal; Oblíquos |
| Prancha | Prancha com anilha | Anilha ou peso extra | Bilateral, por tempo | — | **Core profundo** · *0,5:* Reto abdominal; Oblíquos |
| Prancha lateral | Prancha lateral | Peso corporal | Unilateral, por tempo | — | **Oblíquos** · *0,5:* Core profundo |
| Com roda | Abdominal com roda | Peso corporal | Bilateral | — | **Reto abdominal** · *0,5:* Core profundo; Oblíquos |
| Pallof press | Pallof press na polia | Polia | Unilateral | — | **Oblíquos** · *0,5:* Core profundo |

### Quadríceps

#### Agachamento (14)

| Tipo | Variação | Equipamento | Execução | Características | Participação |
| --- | --- | --- | --- | --- | --- |
| Livre | Agachamento livre | Barra | Bilateral | — | **Vastos** + Glúteo máximo · *0,5:* Adutores |
| Livre | Agachamento no Smith | Smith | Bilateral | — | **Vastos** + Glúteo máximo · *0,5:* Adutores |
| Livre | Agachamento com halteres nas laterais | Dois halteres | Bilateral | — | **Vastos** + Glúteo máximo · *0,5:* Adutores |
| Livre | Agachamento com peso corporal | Peso corporal | Bilateral | — | **Vastos** + Glúteo máximo · *0,5:* Adutores |
| Frontal | Agachamento frontal | Barra | Bilateral | — | **Vastos** + Glúteo máximo · *0,5:* Adutores |
| Hack | Agachamento no hack | Máquina | Bilateral | — | **Vastos** · *0,5:* Glúteo máximo; Adutores |
| Sumô | Agachamento sumô com barra | Barra | Bilateral | — | **Vastos** + Glúteo máximo · *0,5:* Adutores |
| Sumô | Agachamento sumô com halter | Um halter | Bilateral | — | **Vastos** + Glúteo máximo · *0,5:* Adutores |
| Goblet | Agachamento goblet com halter | Um halter | Bilateral | — | **Vastos** + Glúteo máximo · *0,5:* Adutores |
| Goblet | Agachamento goblet com kettlebell | Kettlebell | Bilateral | — | **Vastos** + Glúteo máximo · *0,5:* Adutores |
| Belt squat | Belt squat | Máquina | Bilateral | — | **Vastos** + Glúteo máximo · *0,5:* Adutores |
| Pêndulo | Agachamento pêndulo | Máquina | Bilateral | — | **Vastos** · *0,5:* Glúteo máximo; Adutores |
| V-squat | Agachamento na máquina V-squat | Máquina | Bilateral | — | **Vastos** · *0,5:* Glúteo máximo; Adutores |
| Sissy | Sissy squat na máquina | Máquina | Bilateral | — | **Vastos** + Reto femoral |

#### Agachamento búlgaro (4)

| Tipo | Variação | Equipamento | Execução | Características | Participação |
| --- | --- | --- | --- | --- | --- |
| Tradicional | Agachamento búlgaro com peso corporal | Peso corporal | Unilateral | — | **Vastos** + Glúteo máximo · *0,5:* Glúteo médio e mínimo; Adutores |
| Tradicional | Agachamento búlgaro com barra | Barra | Unilateral | — | **Vastos** + Glúteo máximo · *0,5:* Glúteo médio e mínimo; Adutores |
| Tradicional | Agachamento búlgaro no Smith | Smith | Unilateral | — | **Vastos** + Glúteo máximo · *0,5:* Glúteo médio e mínimo; Adutores |
| Tradicional | Agachamento búlgaro com halteres | Dois halteres | Unilateral | — | **Vastos** + Glúteo máximo · *0,5:* Glúteo médio e mínimo; Adutores |

#### Afundo (11)

| Tipo | Variação | Equipamento | Execução | Características | Participação |
| --- | --- | --- | --- | --- | --- |
| Tradicional | Afundo com halteres | Dois halteres | Bilateral | — | **Vastos** + Glúteo máximo · *0,5:* Glúteo médio e mínimo; Adutores |
| Estático | Afundo estático com peso corporal | Peso corporal | Unilateral | — | **Vastos** + Glúteo máximo · *0,5:* Glúteo médio e mínimo; Adutores |
| Estático | Afundo estático com halteres | Dois halteres | Unilateral | — | **Vastos** + Glúteo máximo · *0,5:* Glúteo médio e mínimo; Adutores |
| Estático | Afundo estático com barra | Barra | Unilateral | — | **Vastos** + Glúteo máximo · *0,5:* Glúteo médio e mínimo; Adutores |
| Estático | Afundo estático no Smith | Smith | Unilateral | — | **Vastos** + Glúteo máximo · *0,5:* Glúteo médio e mínimo; Adutores |
| Frontal | Afundo frontal alternado com halteres | Dois halteres | Alternada | — | **Vastos** + Glúteo máximo · *0,5:* Glúteo médio e mínimo; Adutores |
| Reverso | Afundo reverso alternado com halteres | Dois halteres | Alternada | — | **Vastos** + Glúteo máximo · *0,5:* Glúteo médio e mínimo; Adutores |
| Reverso | Afundo reverso no Smith | Smith | Unilateral | — | **Vastos** + Glúteo máximo · *0,5:* Glúteo médio e mínimo; Adutores |
| Passada | Passada caminhando | Peso corporal | Alternada | — | **Vastos** + Glúteo máximo · *0,5:* Glúteo médio e mínimo; Adutores |
| Passada | Passada caminhando com halteres | Dois halteres | Alternada | — | **Vastos** + Glúteo máximo · *0,5:* Glúteo médio e mínimo; Adutores |
| Passada | Passada caminhando com barra | Barra | Alternada | — | **Vastos** + Glúteo máximo · *0,5:* Glúteo médio e mínimo; Adutores |

#### Subida no banco (2)

| Tipo | Variação | Equipamento | Execução | Características | Participação |
| --- | --- | --- | --- | --- | --- |
| Tradicional | Subida no banco com peso corporal | Peso corporal | Unilateral | — | **Vastos** + Glúteo máximo · *0,5:* Glúteo médio e mínimo; Adutores |
| Tradicional | Subida no banco com halteres | Dois halteres | Unilateral | — | **Vastos** + Glúteo máximo · *0,5:* Glúteo médio e mínimo; Adutores |

#### Leg press (8)

| Tipo | Variação | Equipamento | Execução | Características | Participação |
| --- | --- | --- | --- | --- | --- |
| 45° | Leg press 45° | Máquina | Bilateral | Pés: centralizados | **Vastos** · *0,5:* Glúteo máximo; Adutores |
| 45° | Leg press 45° unilateral | Máquina | Unilateral | Pés: centralizados | **Vastos** · *0,5:* Glúteo máximo; Adutores |
| 45° | Leg press 45° com pés afastados | Máquina | Bilateral | Pés: afastados | **Vastos** · *0,5:* Glúteo máximo; Adutores |
| 45° | Leg press 45° com pés próximos | Máquina | Bilateral | Pés: próximos | **Vastos** · *0,5:* Glúteo máximo; Adutores |
| 45° | Leg press 45° com pés altos | Máquina | Bilateral | Pés: altos | **Vastos** · *0,5:* Glúteo máximo; Adutores |
| 45° | Leg press 45° com pés baixos | Máquina | Bilateral | Pés: baixos | **Vastos** · *0,5:* Glúteo máximo; Adutores |
| Horizontal | Leg press horizontal | Máquina | Bilateral | — | **Vastos** · *0,5:* Glúteo máximo; Adutores |
| Horizontal | Leg press horizontal unilateral | Máquina | Unilateral | — | **Vastos** · *0,5:* Glúteo máximo; Adutores |

#### Cadeira extensora (3)

| Tipo | Variação | Equipamento | Execução | Características | Participação |
| --- | --- | --- | --- | --- | --- |
| Tradicional | Cadeira extensora | Máquina | Bilateral | — | **Vastos** + Reto femoral |
| Tradicional | Cadeira extensora unilateral | Máquina | Unilateral | — | **Vastos** + Reto femoral |
| Tradicional | Extensão de joelho com caneleira | Caneleira | Unilateral | — | **Vastos** + Reto femoral |

### Posteriores de coxa

#### Flexora (8)

| Tipo | Variação | Equipamento | Execução | Características | Participação |
| --- | --- | --- | --- | --- | --- |
| Mesa (deitada) | Mesa flexora | Máquina | Bilateral | — | **Posteriores de coxa** |
| Mesa (deitada) | Mesa flexora unilateral | Máquina | Unilateral | — | **Posteriores de coxa** |
| Cadeira (sentada) | Cadeira flexora | Máquina | Bilateral | — | **Posteriores de coxa** |
| Cadeira (sentada) | Cadeira flexora unilateral | Máquina | Unilateral | — | **Posteriores de coxa** |
| Em pé | Flexora em pé unilateral | Máquina | Unilateral | — | **Posteriores de coxa** |
| Em pé | Flexão de joelho unilateral na polia | Polia | Unilateral | — | **Posteriores de coxa** |
| Em pé | Flexão de joelho com caneleira | Caneleira | Unilateral | — | **Posteriores de coxa** |
| Nórdica | Flexão nórdica | Peso corporal | Bilateral | — | **Posteriores de coxa** |

#### Levantamento terra (13)

| Tipo | Variação | Equipamento | Execução | Características | Participação |
| --- | --- | --- | --- | --- | --- |
| Convencional | Levantamento terra com barra | Barra | Bilateral | — | **Lombar** + Glúteo máximo · *0,5:* Posteriores de coxa; Vastos |
| Convencional | Levantamento terra com halteres | Dois halteres | Bilateral | — | **Lombar** + Glúteo máximo · *0,5:* Posteriores de coxa; Vastos |
| Stiff | Stiff com barra | Barra | Bilateral | — | **Posteriores de coxa** · *0,5:* Glúteo máximo; Lombar |
| Stiff | Stiff com halteres | Dois halteres | Bilateral | — | **Posteriores de coxa** · *0,5:* Glúteo máximo; Lombar |
| Stiff | Stiff no Smith | Smith | Bilateral | — | **Posteriores de coxa** · *0,5:* Glúteo máximo; Lombar |
| Romeno | Levantamento terra romeno com barra | Barra | Bilateral | — | **Posteriores de coxa** · *0,5:* Glúteo máximo; Lombar |
| Romeno | Levantamento terra romeno com halteres | Dois halteres | Bilateral | — | **Posteriores de coxa** · *0,5:* Glúteo máximo; Lombar |
| Romeno | Levantamento terra romeno no Smith | Smith | Bilateral | — | **Posteriores de coxa** · *0,5:* Glúteo máximo; Lombar |
| Romeno | Levantamento terra romeno unilateral com halter | Um halter | Unilateral | — | **Posteriores de coxa** · *0,5:* Glúteo máximo; Lombar |
| Sumô | Levantamento terra sumô | Barra | Bilateral | — | **Lombar** + Glúteo máximo · *0,5:* Posteriores de coxa; Vastos; Adutores |
| Trap bar | Levantamento terra com trap bar | Barra | Bilateral | — | **Glúteo máximo** + Vastos · *0,5:* Lombar; Posteriores de coxa |
| Parcial no rack | Levantamento terra parcial no rack | Barra | Bilateral | — | **Lombar** + Glúteo máximo · *0,5:* Posteriores de coxa |
| Good morning | Good morning com barra | Barra | Bilateral | — | **Posteriores de coxa** · *0,5:* Glúteo máximo; Lombar |

### Glúteos

#### Elevação pélvica (7)

| Tipo | Variação | Equipamento | Execução | Características | Participação |
| --- | --- | --- | --- | --- | --- |
| No banco | Elevação pélvica | Barra | Bilateral | — | **Glúteo máximo** |
| No banco | Elevação pélvica com halter | Um halter | Bilateral | — | **Glúteo máximo** |
| No banco | Elevação pélvica no Smith | Smith | Bilateral | — | **Glúteo máximo** |
| No banco | Elevação pélvica na máquina | Máquina | Bilateral | — | **Glúteo máximo** |
| No banco | Elevação pélvica unilateral no banco | Peso corporal | Unilateral | — | **Glúteo máximo** |
| Ponte no solo | Ponte de glúteos no solo | Peso corporal | Bilateral | — | **Glúteo máximo** |
| Ponte no solo | Ponte de glúteos com barra | Barra | Bilateral | — | **Glúteo máximo** |

#### Glúteo coice (5)

| Tipo | Variação | Equipamento | Execução | Características | Participação |
| --- | --- | --- | --- | --- | --- |
| Em pé | Glúteo na máquina | Máquina | Bilateral | — | **Glúteo máximo** · *0,5:* Posteriores de coxa |
| Em pé | Glúteo coice unilateral na polia | Polia | Unilateral | — | **Glúteo máximo** · *0,5:* Posteriores de coxa |
| Em pé | Glúteo coice unilateral na máquina | Máquina | Unilateral | — | **Glúteo máximo** · *0,5:* Posteriores de coxa |
| Quatro apoios | Glúteo quatro apoios | Peso corporal | Unilateral | — | **Glúteo máximo** · *0,5:* Posteriores de coxa |
| Quatro apoios | Glúteo quatro apoios com caneleira | Caneleira | Unilateral | — | **Glúteo máximo** · *0,5:* Posteriores de coxa |

### Panturrilhas

#### Panturrilha (14)

| Tipo | Variação | Equipamento | Execução | Características | Participação |
| --- | --- | --- | --- | --- | --- |
| Em pé | Panturrilha em pé na máquina | Máquina | Bilateral | — | **Gastrocnêmio** + Sóleo |
| Em pé | Panturrilha em pé unilateral na máquina | Máquina | Unilateral | — | **Gastrocnêmio** + Sóleo |
| Em pé | Panturrilha em pé no Smith | Smith | Bilateral | — | **Gastrocnêmio** + Sóleo |
| Em pé | Panturrilha em pé com halteres | Dois halteres | Bilateral | — | **Gastrocnêmio** + Sóleo |
| Em pé | Panturrilha unilateral com halter | Um halter | Unilateral | — | **Gastrocnêmio** + Sóleo |
| Sentada | Panturrilha sentada na máquina | Máquina | Bilateral | — | **Sóleo** |
| Sentada | Panturrilha sentada unilateral na máquina | Máquina | Unilateral | — | **Sóleo** |
| Sentada | Panturrilha sentada com halteres | Dois halteres | Bilateral | — | **Sóleo** |
| Leg press 45° | Panturrilha no leg press | Máquina | Bilateral | — | **Gastrocnêmio** + Sóleo |
| Leg press 45° | Panturrilha unilateral no leg press | Máquina | Unilateral | — | **Gastrocnêmio** + Sóleo |
| Leg press horizontal | Panturrilha no leg press horizontal | Máquina | Bilateral | — | **Gastrocnêmio** + Sóleo |
| Leg press horizontal | Panturrilha unilateral no leg press horizontal | Máquina | Unilateral | — | **Gastrocnêmio** + Sóleo |
| No degrau | Panturrilha no degrau | Peso corporal | Bilateral | — | **Gastrocnêmio** + Sóleo |
| No degrau | Panturrilha unilateral no degrau | Peso corporal | Unilateral | — | **Gastrocnêmio** + Sóleo |

#### Tibial (2)

| Tipo | Variação | Equipamento | Execução | Características | Participação |
| --- | --- | --- | --- | --- | --- |
| Na parede | Elevação de tibial anterior na parede | Peso corporal | Bilateral | — | **Tibial anterior** |
| Máquina | Elevação de tibial anterior na máquina | Máquina | Bilateral | — | **Tibial anterior** |

### Adutores

#### Adução de quadril (3)

| Tipo | Variação | Equipamento | Execução | Características | Participação |
| --- | --- | --- | --- | --- | --- |
| Cadeira adutora | Cadeira adutora | Máquina | Bilateral | — | **Adutores** |
| Em pé | Adução unilateral de quadril na polia | Polia | Unilateral | — | **Adutores** |
| Deitada | Adução de quadril deitada com caneleira | Caneleira | Unilateral | — | **Adutores** |

### Abdutores

#### Abdução de quadril (4)

| Tipo | Variação | Equipamento | Execução | Características | Participação |
| --- | --- | --- | --- | --- | --- |
| Cadeira abdutora | Cadeira abdutora | Máquina | Bilateral | — | **Abdutores** + Glúteo médio e mínimo |
| Cadeira, tronco inclinado | Cadeira abdutora com tronco inclinado | Máquina | Bilateral | — | **Abdutores** + Glúteo médio e mínimo |
| Em pé | Abdução unilateral de quadril na polia | Polia | Unilateral | — | **Abdutores** + Glúteo médio e mínimo |
| Deitada | Abdução de quadril deitada com caneleira | Caneleira | Unilateral | — | **Abdutores** + Glúteo médio e mínimo |
