# Regras de participação, músculos e carga

UX-FB-60, pedido do Henrique em 29/12/2026: aplicar por inteiro a revisão externa que ele enviou, com atenção às mudanças da variação que alteram a participação e à organização dos músculos. Completa a [UX-FB-56](musculos-e-series-diretas.md), a 58 e a 59.

- Resultado por exercício: [antes e depois](../implementacao/UX-FB-60-ANTES-E-DEPOIS.md) e [planilha com as 697 variações](../implementacao/UX-FB-60-CATALOGO.csv).
- **Todas as combinações e o efeito de cada uma:** [variações e ativação muscular](../VARIACOES-E-ATIVACAO.md).
- O que foi feito e o que ficou de fora, item por item: [implementação](../implementacao/UX-FB-60-IMPLEMENTACAO.md).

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
| Joelhos | Panturrilha com joelhos dobrados: só Sóleo 1. Estendidos: Gastrocnêmio e Sóleo 1 |
| O que se move | Elevação de pernas dobrando a coluna: Reto abdominal. Só o quadril: Flexores do quadril |
| Profundidade | Leg press abaixo da paralela: Glúteo máximo 1. Acima da paralela: sem Adutor magno |
| Tronco e passada | Búlgaro e afundo inclinados ou longos: Glúteo máximo principal, sem zerar os Vastos |
| Escápulas | Flexão com protração: Serrátil anterior 1 |

**O que é registrado e não muda a participação**, porque os estudos se contradizem ou não existem: posição e abertura dos pés, pontas dos pés, encosto, pegada nas puxadas, pegador, forma de segurar, trajeto da máquina, caminho do cabo e amplitude. Continuam separando o histórico.

**Na tela**

- Nas remadas, pegada bem aberta ou supinada é só um indício do caminho do braço. O cotovelo e a direção, quando informados, valem mais que ela.
- Pegada fechada e neutra, ou triângulo, [já vale como cotovelo rente](caracteristicas-da-variacao.md#cotovelo-deduzido-da-pegada).
- Se falta a característica que decide a conta, o app faz **uma pergunta**, como "Por onde passa o seu cotovelo?". "Não sei" mantém a sugestão, com confiança menor.
- **Por que esses músculos?** mostra o motivo de cada regra e se a evidência é alta, média ou baixa.
- A participação ajustada pela pessoa nunca é trocada. **Usar a participação sugerida** volta à regra.

## 2. Músculos

**Estado:** aceito. Substitui os subgrupos da UX-FB-56 nos pontos abaixo.

| Antes | Agora | Motivo |
| --- | --- | --- |
| Parte superior das costas | **Romboides** | Juntava romboides e trapézio, que já tinha linha própria |
| Manguito rotador | **Rotadores externos do ombro** e **Subescapular** | Fazem movimentos opostos |
| Posteriores de coxa, sem divisão | **Posteriores biarticulares** e **Bíceps femoral, cabeça curta** | A cabeça curta só dobra o joelho: não trabalha em stiff |
| Adutores, sem divisão | **Adutor magno** e **Outros adutores** | Só o magno também estende o quadril |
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
| A ajuda da máquina | Fora | Fora |
| Placas ou níveis, sem quilos | Fora | Fora |

- Quem não escolher nada continua com os mesmos números.
- **Cada treino guarda o jeito que valia no dia.** Recordes não comparam cargas anotadas de jeitos diferentes.
- "Ajuda da máquina" passa a valer sozinha quando a pessoa informa essa ajuda na variação.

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

## Dados

| Parte | Mudança |
| --- | --- |
| Room 16→17 | Coluna `load_mode` em `exercises` e `session_exercises`, vazia para todos |
| Backup v17 | Leva a carga e a participação usada. Importa v2 a v17. Versões anteriores do app não abrem arquivos v17 |
| Catálogo v12 | Ainda não publicado. As assinaturas v1 a v11 não mudam |
| Códigos gravados | Nenhum publicado mudou |

IDs, treinos, séries, planos e personalizações ficam. A participação ajustada pela pessoa também.

## Evidência

A evidência de cada regra está na coluna `evidence`. `ANATOMY` é ação muscular descrita em livro de anatomia, sem estudo específico. **Nenhum estudo valida os valores 1 e 0,5 em cada exercício:** são uma convenção para contar séries.

| Códigos | Assunto | Estudos |
| --- | --- | --- |
| `PRESS_01`, `PRESS_02` | Inclinação do banco | [Rodríguez-Ridao](https://www.mdpi.com/1660-4601/17/19/7339), [ângulo do banco](https://pubmed.ncbi.nlm.nih.gov/25799093/) |
| `ROW_EMG_01` | Remada fechada e aberta | [Padovan](https://pubmed.ncbi.nlm.nih.gov/43081124/) |
| `PULL_01` a `PULL_03` | Puxadas | [Lusk](https://pubmed.ncbi.nlm.nih.gov/20543740/), [pegadas](https://pmc.ncbi.nlm.nih.gov/articles/PMC12452428/), [Lehman](https://pmc.ncbi.nlm.nih.gov/articles/PMC449729/) |
| `REAR_01`, `LAT_RAISE_01` | Ombro posterior e lateral | [Posição da mão](https://pubmed.ncbi.nlm.nih.gov/23302754/), [Larsen](https://pubmed.ncbi.nlm.nih.gov/40692697/) |
| `PULLOVER_01`, `TRICEPS_01` | Pullover e tríceps | [Marchetti](https://pubmed.ncbi.nlm.nih.gov/21975179/), [Maeo](https://pubmed.ncbi.nlm.nih.gov/35819335/) |
| `CURL_01` a `CURL_04` | Roscas | [Scott e Bayesian](https://pubmed.ncbi.nlm.nih.gov/40082069/), [inclinada e Scott](https://doi.org/10.1080/02640414.2026.2741751), [Coratella](https://pmc.ncbi.nlm.nih.gov/articles/PMC10054060/), [posição da mão](https://pmc.ncbi.nlm.nih.gov/articles/PMC4526813/) |
| `LEG_01` a `LEG_04`, `SQUAT_01`, `BSS_01` | Leg press, extensora, agachamento e búlgaro | [Kinoshita](https://pubmed.ncbi.nlm.nih.gov/41630124/), [variações do leg press](https://pmc.ncbi.nlm.nih.gov/articles/PMC7369968/), [encosto](https://pubmed.ncbi.nlm.nih.gov/37184975/), [quadril na extensora](https://pubmed.ncbi.nlm.nih.gov/39699974/), [Kubo](https://pubmed.ncbi.nlm.nih.gov/31230110/), [búlgaro](https://pmc.ncbi.nlm.nih.gov/articles/PMC12382192/) |
| `GLUTE_01` a `GLUTE_03`, `HAM_01`, `CALF_01` | Glúteos, posteriores e panturrilhas | [Plotkin](https://pubmed.ncbi.nlm.nih.gov/37877099/), [glúteo máximo](https://pmc.ncbi.nlm.nih.gov/articles/PMC12018462/), [ativação](https://pmc.ncbi.nlm.nih.gov/articles/PMC7039033/), [Maeo](https://pmc.ncbi.nlm.nih.gov/articles/PMC7969179/), [Kinoshita](https://pmc.ncbi.nlm.nih.gov/articles/PMC10753835/) |

Em 29/12/2026 conferi no PubMed os resumos de 26 referências da revisão: existem e sustentam o que ela diz. **Não conferi** `PRESS_01`, `CURL_02` e as fontes de anatomia. Não li os textos completos.

## Limites

- A participação é uma estimativa para contar séries, não uma medida do corpo de cada pessoa.
- **Falta a revisão por profissional de educação física.**
