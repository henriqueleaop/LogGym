# Regras de participação, músculos e carga

UX-FB-60, pedido do Henrique em 29/12/2026: aplicar por inteiro a revisão externa que ele enviou, com atenção às mudanças da variação que alteram a participação e à organização dos músculos. Completa a [UX-FB-56](musculos-e-series-diretas.md), a 58 e a 59.

- Resultado por exercício: [antes e depois](../implementacao/UX-FB-60-ANTES-E-DEPOIS.md) e [planilha com as 697 variações](../implementacao/UX-FB-60-CATALOGO.csv).
- **Todas as combinações e o efeito de cada uma:** [variações e ativação muscular](../produto/VARIACOES-E-ATIVACAO.md).
- O que foi feito e o que ficou de fora, item por item: [implementação](../implementacao/UX-FB-60-IMPLEMENTACAO.md).
- Regras corrigidas pela segunda revisão científica: [UX-FB-68](#7-revisão-científica-ux-fb-68). As tabelas abaixo já estão com os valores novos; o antes e depois e a planilha são o retrato de 29/12/2026.

## 1. A participação vem de regras, não do nome

**Estado:** aceito pelo Henrique ao pedir a implementação completa.

**Problema.** Cada exercício do catálogo tinha a participação escrita à mão. Uma variação nova copiava a mais parecida, então mudar o cotovelo, o banco ou o apoio quase nunca mudava os músculos.

**Decisão.** [`muscle_rules.tsv`](../../app/src/main/resources/com/loggym/data/seed/muscle_rules.tsv) tem 219 regras. Cada uma diz o exercício, o tipo, a condição, o efeito, a prioridade, a confiança, a evidência e o motivo em português.

- Uma regra de **perfil** dá a participação do movimento. As demais mudam só o que a característica muda.
- A mesma conta gera o catálogo inteiro e a sugestão de uma combinação que ninguém cadastrou. Um teste confere todas as linhas.
- Duas regras de mesma prioridade não podem discordar. Um teste percorre mais de 50 mil combinações e não encontra nenhuma.
- Num tipo criado pela pessoa, valem a variação mais parecida e as regras das características. Num exercício criado por ela, não há sugestão.
- Tudo roda no aparelho, sem internet.

**O que muda a participação**

| Característica | Exemplo |
| --- | --- |
| Caminho do cotovelo | Remada rente: Dorsais, principal. Aberta: Romboides, principal, e trapézio médio e inferior 1; Dorsais 0,5 |
| Direção da puxada | Cotovelo aberto com puxada ao peito: ombro posterior passa a 1. Ao rosto, vira o principal |
| Apoio do corpo | Remada com o peito apoiado perde a Lombar |
| Ângulo do banco | Supino a 60°: ombro anterior passa a principal, com peito superior 1 |
| Orientação da pegada | Rosca neutra: Braquial. Pronada: Braquiorradial. Supinada: Bíceps |
| Joelhos | Panturrilha com joelhos dobrados: só Sóleo 1. Estendidos ou pouco dobrados: Gastrocnêmio e Sóleo 1 |
| O que se move | Elevação de pernas dobrando a coluna: Reto abdominal. Só o quadril: Flexores do quadril |
| Profundidade | Leg press acima da paralela: Glúteo máximo e Adutor magno caem de 1 para 0,5 |
| Tronco e passada | Búlgaro e afundo inclinados ou longos: Glúteo máximo principal, sem zerar os Vastos |
| Escápulas | Flexão com protração: Serrátil anterior 1 |

**O que é registrado e não muda a participação**, porque os estudos se contradizem ou não existem: posição e abertura dos pés, pontas dos pés, encosto, pegada nas puxadas, pegador, forma de segurar, trajeto da máquina, caminho do cabo e amplitude. Continuam separando o histórico.

**Na tela**

- Nas remadas, pegada bem aberta ou supinada é só um indício do caminho do braço. O cotovelo e a direção, quando informados, valem mais que ela.
- Pegada fechada e neutra, ou triângulo, [já vale como cotovelo rente](caracteristicas-da-variacao.md#cotovelo-deduzido-da-pegada).
- Se falta a característica que decide a conta, o app faz **uma pergunta**, como "Por onde passa o seu cotovelo?". "Não sei" mantém a sugestão, com confiança menor.
- **Por que esses músculos?** mostra o motivo de cada regra e se a evidência é alta, média ou baixa. A mesma linha abre e recolhe, os motivos vêm em tópicos, e a evidência traz três traços, um por nível (UX-FB-78, 31/12/2026).
- A participação ajustada pela pessoa nunca é trocada. **Usar a participação sugerida** volta à regra.

## 2. Músculos

**Estado:** aceito. Substitui os subgrupos da UX-FB-56 nos pontos abaixo.

| Antes | Agora | Motivo |
| --- | --- | --- |
| Parte superior das costas | **Romboides** | Juntava romboides e trapézio, que já tinha linha própria |
| Manguito rotador | **Rotadores externos do ombro** e **Subescapular** | Fazem movimentos opostos |
| Posteriores de coxa, sem divisão | **Posteriores biarticulares** e **Bíceps femoral, cabeça curta** | A cabeça curta só dobra o joelho: não trabalha em stiff |
| Adutores, sem divisão | **Adutor magno** e **Adutores longo e curto** (antes, Outros adutores) | Só o magno também estende o quadril |
| — | **Serrátil anterior** e **Flexores do quadril**, como grupos | Não cabiam em nenhum grupo |
| — | **Pronadores** e **Supinador**, em Antebraços | Exercícios próprios |

- Parte superior das costas, Manguito rotador e Abdutores **saem das escolhas** e continuam onde a pessoa já marcou.
- **Bíceps continua agregado em puxadas e remadas.** Não há estudo que separe as cabeças nelas. Nas estatísticas, aparece como "Bíceps (sem subgrupo)".
- **Ficam agregados**, por falta de evidência para dividir: trapézio médio e inferior, glúteo médio e mínimo, vastos, e tríceps lateral e medial.
- **Não têm linha própria:** levantador da escápula, tensor da fáscia lata, quadrado lombar, fibulares, pescoço, redondo maior e supraespinal.

**Por função**, em Estatísticas › Músculos, reúne músculos que trabalham juntos em grupos diferentes: flexores do cotovelo, meio das costas, extensores e abdutores do quadril, e tronco. São as mesmas séries vistas de outro jeito, e não somam com os grupos.

## 3. Características e equipamentos

**Estado:** aceito. São 28 características, todas opcionais. [Lista completa](caracteristicas-da-variacao.md#todas-as-características).

- Cada exercício mostra só as que fazem sentido nele. As outras não aparecem, e isso é diferente de "Não informado".
- **Desenhos próprios** ajudam a escolher cotovelo, orientação da pegada, pegador, posição e abertura dos pés e, desde a UX-FB-66, o equipamento.
  - **Pegada:** as duas mãos como a pessoa as vê. Palma para baixo mostra o dorso; palma para cima, os dedos; neutra, a mão de lado, com o polegar em cima. Antes eram traços girados com um ponto no polegar, difíceis de ler.
  - **Equipamento:** um desenho para cada um dos 18 da lista.
  - **Cores:** o que diferencia a opção fica na cor principal, e o resto, na secundária. O leitor de tela lê só o nome.
- **Equipamentos novos:** trap bar, barra multipegadas, barra safety, landmine e suspensão. Antes, a trap bar era "Barra".
- **Catálogo:** 31 variações novas e 8 que voltam a ser oferecidas. São 327 em 38 exercícios; a [UX-FB-65](tela-do-exercicio-e-onde.md#ux-fb-65-martelo-no-banco-scott) acrescenta uma.
- **Compostos e Isolados** entram em Exercícios › Mostrar. O critério é quantas articulações se movem, e não quais músculos contam como diretos.

## 4. O que o número da carga quer dizer

**Estado:** aceito. **Problema:** dois halteres anotados pelo total dobravam o volume, e a ajuda da barra fixa na máquina contava como peso levantado.

| Opção | Volume | Recorde de carga |
| --- | --- | --- |
| O padrão do equipamento | Como sempre foi | Como sempre foi |
| O total levantado | Conta uma vez | Compara com o mesmo modo |
| Só um lado | Conta os dois | Compara com o mesmo modo |
| A ajuda da máquina | Fora | Ao contrário: menos ajuda é recorde ([UX-FB-73](#menos-ajuda-é-evolução-ux-fb-73)) |
| Placas ou níveis, sem quilos | Fora | Fora |

- Quem não escolher nada continua com os mesmos números.
- **Cada treino guarda o jeito que valia no dia.** Recordes não comparam cargas anotadas de jeitos diferentes.
- "Ajuda da máquina" passa a valer sozinha quando a pessoa informa essa ajuda na variação.

### Menos ajuda é evolução (UX-FB-73)

**Estado:** aceito, pedido do Henrique em 30/12/2026. **Problema:** no graviton, baixar de 50 para 45 kg deixa a série mais difícil, mas o app não reconhecia recorde nem evolução.

Quando a carga anotada é a ajuda da máquina, toda comparação de carga fica ao contrário:

| Onde | Como fica |
| --- | --- |
| Recorde de carga | A menor ajuda até hoje, com o nome "Menos ajuda" |
| Recorde de repetições | Mais do que já foi feito com aquela ajuda ou com uma menor |
| Melhor série | A menor ajuda e, com ela, mais repetições |
| Mais repetições com cada ajuda | Da menor ajuda para a maior |
| Evolução | "Menor ajuda" no lugar de "Maior carga". O gráfico sobe quando a ajuda cai, e a queda aparece em verde. Sem "Volume", que não existe para ajuda |
| Resumo do treino | Seta para cima quando a ajuda cai, com "−5 kg de ajuda" |

- Ajuda zero é a mais difícil, e não "sem carga".
- O número anotado, o volume, o banco e o backup não mudam. Vale também para os treinos já feitos com esse jeito de anotar.
- Elástico e ajuda de outra pessoa não têm número de ajuda: continuam seguindo a carga anotada.
- "Placas ou níveis, sem quilos" continua fora: não se sabe a ordem dos níveis de cada máquina.

## 5. Mudar um exercício que já tem treinos

**Estado:** aceito. **Problema:** corrigir o equipamento recalculava o passado sem avisar.

Ao salvar uma mudança que alcança treinos feitos, o app pergunta:

1. **Criar outra variação**, com histórico próprio. Só aparece quando a combinação muda.
2. **Corrigir daqui para a frente.** Os treinos feitos mantêm o volume.
3. **Corrigir e recalcular os treinos feitos.**

- Séries, cargas, repetições e datas nunca mudam. Completar uma característica que não afeta a conta não pergunta nada.
- **Substitui** a regra retroativa automática de equipamento e execução da [S16](S16-treino-tempo-unilateral.md#ajustes-da-061-feedback-do-henrique-19122026) e da S17. O treino em andamento continua acompanhando o cadastro.
- **Uma vez só**, na atualização, os treinos feitos com exercícios do catálogo recebem o equipamento corrigido, para o histórico não ficar metade "Barra" e metade "Trap bar". O volume deles não muda.

## 6. Participação de hoje ou do dia do treino

**Estado:** aceito, **com o padrão diferente do que a revisão recomendava**.

- A revisão sugeria mostrar o histórico com a participação do dia. O app continua mostrando com a **de hoje**, a regra que o Henrique já tinha escolhido na [UX-FB-23](S21-exercicios-grupos-backup.md#ux-fb-23-participação-de-cada-grupo): assim, os números de épocas diferentes podem ser comparados.
- **Participação usada**, em Estatísticas › Músculos, troca para a do dia. Vale para treinos, previstos e metas juntos.
- O filtro do Histórico usa sempre a de hoje.

## 7. Revisão científica (UX-FB-68)

**Estado:** aceito pelo Henrique em 30/12/2026, a partir de uma revisão independente que ele trouxe. Vale na 1.2.0.

**Problema.** Algumas regras zeravam um músculo só porque outro trabalhava mais. Outras tratavam o mesmo achado de jeitos diferentes: o glúteo cresceu no leg press e contava 0,5, mas valia 1 no agachamento.

**Critério.** Uma característica só tira um músculo da conta quando há estudo ou anatomia clara para isso. Sem estudo, ele continua como ajuda.

| Exercício | Antes | Agora | Motivo |
| --- | --- | --- | --- |
| Leg press | Glúteo máximo e Adutor magno 0,5 | **Os dois 1**; acima da paralela, 0,5 | Os dois cresceram no treino de 12 semanas (`LEG_01`) |
| Hack, pêndulo e V-squat | Glúteo máximo 0,5 | **1**; acima da paralela, 0,5 | Mesmo movimento do agachamento. Sem estudo próprio: confiança baixa |
| Afundo e búlgaro | O músculo que não era o principal caía para 0,5 | **Vastos e Glúteo máximo sempre 1**; a passada e o tronco só trocam o principal | Nenhum estudo de treino mediu essa queda |
| Adução de quadril | Adutores 1, sem separar | **Adutores longo e curto 1, principal; Adutor magno 0,5** | O magno tem mais que o dobro da força para estender o quadril (`ADD_01`), mas também trabalha na adução deitada (`ADD_02`) |
| Supino e crucifixo declinados, e flexão com as mãos elevadas | Sem Peito superior | **Peito superior 0,5** | Ele já ajuda no banco reto, e a inclinação não o desliga |
| Crossover com a polia alta | Só Peito médio e inferior | **Peito superior e Ombro anterior 0,5** | Idem |
| Supino a 60° | Sem Peito médio e inferior | **0,5** | Idem |
| Puxada com o tronco inclinado para trás | Ombro posterior e Trapézio médio e inferior 0,5 | **Só Ombro posterior 0,5** | Foi o único músculo que mudou no estudo (`PULL_02`) |
| Rosca martelo e pegada neutra | Braquiorradial 0,5 | **1**, com o Braquial principal | A mão neutra é a posição em que ele puxa melhor |
| Tríceps coice | Cabeça longa 0,5 | **1** | Trabalhar encurtada não a impede de crescer (`LENGTH_01`) |
| Panturrilha com joelhos pouco dobrados | Gastrocnêmio 0,5 | **1** | O estudo só mostrou perda com o joelho a 90° |
| Face pull juntando as escápulas | Romboides e Trapézio médio e inferior 1 | **0,5, igual sem juntar** | Juntar de propósito não aumentou a ativação (`PULL_03`) |
| Crucifixo inverso com escápulas paradas | Só Ombro posterior | **Romboides e Trapézio médio e inferior 0,5** | Segurar a escápula parada também é trabalho |
| Elevação de pernas só com o quadril | Sem Oblíquos | **Oblíquos 0,5** | Seguram a pelve junto do Reto abdominal |

- **27 das 328 variações prontas mudam.** Outras 12, fora das escolhas, acompanham a regra.
- **Confiança menor e texto mais honesto** onde o motivo dizia mais que o estudo: crucifixo inclinado, desenvolvimento com banco a 45° ou 60°, roscas neutra e pronada, remada aberta, pullover livre e tríceps com o braço atrás. Onde não há estudo de treino, o motivo diz isso.
- **"Outros adutores" vira "Adutores longo e curto".** O código gravado é o mesmo.

**Planos prontos.** Todo plano passa a ter série direta de posterior de coxa e de abdômen, e os divididos por região, também de ombro posterior.

| Plano | Mudança |
| --- | --- |
| Full Body 3x | Levantamento terra romeno no lugar do levantamento terra, em B; Cadeira flexora em C. Posterior de coxa vai de 0 a 6 séries diretas |
| Push / Pull / Legs | Abdominal na polia em Legs |
| Bro Split | Abdominal na polia em Braços |
| Upper / Lower | Crucifixo inverso curvado com halteres em Upper B |

Seguem de 4 a 6 exercícios e de 12 a 20 séries por treino. Um plano já criado não muda.

**Não adotado da revisão**

| Sugestão | Por quê |
| --- | --- |
| Adutor magno como principal da adução | Ele rende mais estendendo o quadril; o app não teria onde contar os outros adutores |
| Perguntar o cotovelo na remada fechada e neutra | O Henrique já decidiu que essa pegada vale como cotovelo rente |
| Profundidade só no agachamento livre | Hack, pêndulo e V-squat também mudam de profundidade |
| Peito médio e inferior no supino a 75° ou 90° | Ali já é um desenvolvimento, que também não o conta |
| Reto abdominal 0,5 na elevação de pernas | Quando a pelve sobe, ele é o principal; só com o quadril já é 0,5 |
| Posteriores 0,5 no coice com joelho dobrado | Quase não cresceram na elevação pélvica, que é parecida (`GLUTE_01`) |
| Trapézio superior na remada aberta, rotadores externos no crucifixo inverso neutro, lombar 0,5 no terra convencional | Sem estudo que justifique mudar |

Série de aquecimento e músculos sem linha própria ficam no [backlog](../produto/BACKLOG-UX.md).

## Dados

| Parte | Mudança |
| --- | --- |
| Room 16→17 | Coluna `load_mode` em `exercises` e `session_exercises`, vazia para todos |
| Backup v17 | Leva a carga e a participação usada. Importa v2 a v17. Versões anteriores do app não abrem arquivos v17 |
| Catálogo v12 | Sai na 1.2.0. As assinaturas v1 a v11 não mudam |
| Códigos gravados | Nenhum publicado mudou |

IDs, treinos, séries, planos e personalizações ficam. A participação ajustada pela pessoa também.

## Evidência

A evidência de cada regra está na coluna `evidence`. `ANATOMY` é ação muscular descrita em livro de anatomia, sem estudo específico. **Nenhum estudo valida os valores 1 e 0,5 em cada exercício:** são uma convenção para contar séries.

| Códigos | Assunto | Estudos |
| --- | --- | --- |
| `PRESS_01`, `PRESS_02` | Inclinação do banco | [Rodríguez-Ridao](https://www.mdpi.com/1660-4601/17/19/7339), [ângulo do banco](https://pubmed.ncbi.nlm.nih.gov/25799093/) |
| `PRESS_03` | Supino inclinado e crescimento do peito superior | [Chaves](https://pubmed.ncbi.nlm.nih.gov/32922646/) |
| `ROW_EMG_01` | Remada fechada e aberta | [Padovan](https://pubmed.ncbi.nlm.nih.gov/43081124/) |
| `PULL_01` a `PULL_03` | Puxadas | [Lusk](https://pubmed.ncbi.nlm.nih.gov/20543740/), [pegadas](https://pmc.ncbi.nlm.nih.gov/articles/PMC12452428/), [Lehman](https://pmc.ncbi.nlm.nih.gov/articles/PMC449729/) |
| `REAR_01`, `LAT_RAISE_01` | Ombro posterior e lateral | [Posição da mão](https://pubmed.ncbi.nlm.nih.gov/23302754/), [Larsen](https://pubmed.ncbi.nlm.nih.gov/40692697/) |
| `PULLOVER_01`, `TRICEPS_01` | Pullover e tríceps | [Marchetti](https://pubmed.ncbi.nlm.nih.gov/21975179/), [Maeo](https://pubmed.ncbi.nlm.nih.gov/35819335/) |
| `PULL_04` | Orientação da mão na barra fixa | [Youdas](https://pubmed.ncbi.nlm.nih.gov/21068680/) |
| `TRICEPS_02`, `LENGTH_01` | Cabeça longa por exercício; treinar alongado ou encurtado | [Brandão](https://pubmed.ncbi.nlm.nih.gov/32149887/), [Varovic](https://pubmed.ncbi.nlm.nih.gov/40570881/) |
| `CURL_05`, `CURL_06` | Posição do braço nas roscas | [Larsen](https://pubmed.ncbi.nlm.nih.gov/41988507/), [Kassiano](https://pubmed.ncbi.nlm.nih.gov/39809454/) |
| `ADD_01`, `ADD_02` | Adutores | [Takahashi](https://pubmed.ncbi.nlm.nih.gov/40139264/), [Collings](https://pubmed.ncbi.nlm.nih.gov/41931009/) |
| `ABS_01` | Abdominais | [Escamilla](https://pubmed.ncbi.nlm.nih.gov/16649890/) |
| `CURL_01` a `CURL_04` | Roscas | [Scott e Bayesian](https://pubmed.ncbi.nlm.nih.gov/40082069/), [inclinada e Scott](https://doi.org/10.1080/02640414.2026.2741751), [Coratella](https://pmc.ncbi.nlm.nih.gov/articles/PMC10054060/), [posição da mão](https://pmc.ncbi.nlm.nih.gov/articles/PMC4526813/) |
| `LEG_01` a `LEG_04`, `SQUAT_01`, `BSS_01` | Leg press, extensora, agachamento e búlgaro | [Kinoshita](https://pubmed.ncbi.nlm.nih.gov/41630124/), [variações do leg press](https://pmc.ncbi.nlm.nih.gov/articles/PMC7369968/), [encosto](https://pubmed.ncbi.nlm.nih.gov/37184975/), [quadril na extensora](https://pubmed.ncbi.nlm.nih.gov/39699974/), [Kubo](https://pubmed.ncbi.nlm.nih.gov/31230110/), [búlgaro](https://pmc.ncbi.nlm.nih.gov/articles/PMC12382192/) |
| `GLUTE_01` a `GLUTE_03`, `HAM_01`, `CALF_01` | Glúteos, posteriores e panturrilhas | [Plotkin](https://pubmed.ncbi.nlm.nih.gov/37877099/), [glúteo máximo](https://pmc.ncbi.nlm.nih.gov/articles/PMC12018462/), [ativação](https://pmc.ncbi.nlm.nih.gov/articles/PMC7039033/), [Maeo](https://pmc.ncbi.nlm.nih.gov/articles/PMC7969179/), [Kinoshita](https://pmc.ncbi.nlm.nih.gov/articles/PMC10753835/) |

- **O que foi conferido:** os resumos no PubMed, em 29 e 30/12/2026. As referências existem e tratam do que a tabela diz. De `ABS_01`, só a existência e o título. **Os textos completos não foram lidos.**
- **O que não foi conferido:** `PRESS_01` e as fontes de anatomia.
- **Ativação medida por eletrodo não prevê crescimento** ([Vigotsky](https://pubmed.ncbi.nlm.nih.gov/35006527/)). Por isso, uma regra só com esse tipo de estudo não passa de confiança média, salvo quando a ação muscular é bem conhecida.

## Limites

- A participação é uma estimativa para contar séries, não uma medida do corpo de cada pessoa.
- **Falta a revisão por profissional de educação física.**
