# Subgrupos, máquinas, observações e resumo do treino

UX-FB-42, pedido do Henrique em 26/12/2026, depois de usar os [exercícios pai](exercicios-pai-e-variacoes.md). Muda o Room (v15), o backup (v15) e o catálogo (v7).

## Escolhas do Henrique

| Tema | Decisão |
| --- | --- |
| Subgrupos | Lista prática, abaixo. Os totais de cada grupo não mudam |
| Placas, anilhas e lados independentes | Cada combinação é uma variação, com histórico próprio. Quem não informa continua em "Máquina", com o histórico de hoje |
| Carga com lados independentes | A carga anotada é a de **um** lado, e o volume conta os dois, como nos halteres |
| Fim do treino | Tela de resumo no lugar do cartão do Início |

## Subgrupos novos

> Desde a UX-FB-56, Braquial e Tibial anterior são grupos, e o braquiorradial tem [subgrupo próprio](musculos-e-series-diretas.md).

| Grupo | Subgrupos |
| --- | --- |
| Bíceps | Cabeça longa, Cabeça curta, Braquial |
| Tríceps | Cabeça longa, Lateral e medial |
| Antebraços | Flexores, Extensores (com o braquiorradial) |
| Trapézio | Superior, Médio e inferior |
| Abdômen | Reto abdominal, Oblíquos, Core profundo |
| Quadríceps | Reto femoral, Vastos |
| Glúteos | Máximo, Médio e mínimo |
| Panturrilhas | Gastrocnêmio, Sóleo, Tibial anterior |

Peito, Costas e Ombros continuam como na [primeira divisão](subgrupos-musculares.md). Posteriores, Adutores e Abdutores não se dividem. As regras de contagem são as mesmas: no grupo vale a maior participação entre os subgrupos.

- A classificação nova vale também para os treinos já feitos. Nativos com grupos editados e personalizados mantêm a escolha da pessoa.
- Um grupo criado pela pessoa com o nome de um subgrupo novo, como "Oblíquos", continua existindo. Um novo com esse nome é recusado.

## Máquina

Com "Máquina" escolhida, aparecem dois detalhes opcionais: **Placas** ou **Anilhas**, e **Lados independentes**. Tocar de novo na opção marcada a desmarca. São seis combinações, gravadas em `equipment`, sem coluna nova.

- Mudar o detalhe muda a variação. A folha mostra o nome e se ela já foi treinada.
- Lados independentes dobram a carga anotada **uma vez**, também quando a execução é unilateral ou alternada.
- Uma máquina nova começa com a participação muscular da "Máquina" do mesmo tipo.
- Nenhum exercício do catálogo ganhou detalhe: só a pessoa sabe qual máquina usa. Os volumes antigos não mudam.

## Escolha das opções

Substitui as opções "Outro" e "Outra".

- **Equipamento:** os comuns para o tipo. **Ver todos** abre a lista completa, em pesos livres, máquinas e polias, corpo e acessórios. O escolhido passa a aparecer entre os comuns.
- **Execução:** as três sempre à vista.
- **Variação:** **Nova** abre o campo de nome livre no lugar das opções.
- A opção marcada tem fundo e contorno da cor principal.

## Folha em duas etapas

Complemento de 27/12/2026. O Henrique pediu menos texto, explicações sob demanda e, talvez, mais uma etapa. A solução ficou a critério da implementação. Substitui a folha única dos [exercícios pai](exercicios-pai-e-variacoes.md#escolha-no-plano-no-treino-e-no-histórico).

| Etapa | Conteúdo | Botão |
| --- | --- | --- |
| Variação | Salvas, variação, equipamento, execução, nome com o último treino, **Salvar na biblioteca** e **Mais detalhes** | **Definir meta** |
| Meta | Padrão, séries, repetições e descanso | **Adicionar** ou **Trocar** |

- Quando não há meta a pedir, como na troca com o mesmo tipo de registro e no histórico, a primeira etapa já confirma.
- A seta e o gesto de voltar retornam à variação sem perder o que foi digitado. O "X" sai da folha. A etapa sobrevive à rotação e ao processo encerrado.
- **Mais detalhes** começa recolhido, com a participação muscular e a observação de uma variação nova.
- As explicações ficam no ícone "i": histórico por combinação, carga por halter ou polia, lados independentes, salvar na biblioteca, participação de uma variação existente e descanso entre lados. Erros e impedimentos continuam à vista.
- A janela de editar a meta usa os mesmos campos.

## Meta em toques

UX-FB-43, pedido do Henrique em 27/12/2026. Antes, era preciso tocar em cada campo e digitar.

| Campo | Opções em um toque |
| --- | --- |
| Séries | 1 a 5 |
| Repetições | Faixas de 4–6 a 15–20 ou, em "Fixas", de 5 a 20 |
| Duração | De 20 s a 1:30 |
| Descanso | De 30 s a 3 min |
| Descanso entre lados | Sem, 5, 10, 15 e 30 s |

- **A meta já começa em 3 × 8–12, ou 3 × 30 s, com 1:30 de descanso.** Quem usa o padrão só toca em Adicionar. Isso substitui a RF-143, que começava vazia e exigia tocar em "Usar padrão".
- **Outro** abre − e + ao lado do número, que ainda pode ser digitado. Um valor fora das opções já abre assim.
- Nos toques, mínimo e máximo nunca se invertem: um acompanha o outro.
- Editar a meta no plano usa a mesma folha, no lugar da janela com campos.
- As validações continuam as mesmas. Valem para o que for digitado.

## Tela de cadastro

Refeita em 26/12/2026: o Henrique achou ruim a tela anterior, uma sequência longa de botões de opção. As regras do cadastro não mudaram.

- O nome vem primeiro. Exercício pai, variação, tipo de registro, execução e equipamento são linhas com o valor atual, no padrão das Configurações. Tocar abre as opções.
- **Equipamento:** os sugeridos vêm antes, e a lista completa logo abaixo. "Não informado" retira a escolha.
- **Grupos musculares:** a tela mostra só os marcados, com o principal e a participação. **Escolher músculos** abre a lista completa, com os subgrupos sob o grupo marcado. A participação muscular da folha usa os mesmos campos.
- **Descrição e observação:** uma linha cada, que vira campo ao tocar.

## Observações

| Onde | Regra |
| --- | --- |
| Exercício pai | Vale para todas as variações. É escrita na tela do pai, na biblioteca |
| Variação | Vale só para ela. É escrita na folha, quando a variação é nova, ou no cadastro |
| No treino | As duas aparecem sob a prescrição, na ordem pai e variação |

São opcionais e têm até 80 caracteres. Não substituem a anotação do dia, que continua no caderno do exercício. Uma observação não conta como edição de um exercício nativo.

## Folha do exercício e estatísticas completas

Pedidos do Henrique em 27/12/2026, sobre a tela de um exercício pai.

- **Folha do exercício:** tocar em uma variação abre uma folha, no lugar da janela. No alto, o que ela é; abaixo, uma linha por ação: histórico, observação, preenchimento, biblioteca e, nos personalizados, excluir. **Editar exercício** é um botão, para não parecer mais uma informação.
- **Observação:** a mesma janela para o exercício pai e para a variação. Abre com o teclado e o cursor no fim do texto. Salvar só funciona com mudança, e **Apagar** aparece quando já há uma gravada.
- **Histórico na biblioteca:** visão rápida, só com a evolução. **Ver estatísticas completas** abre a tela com Evolução, Recordes e Treinos, a mesma das Estatísticas, e Voltar retorna à visão rápida. No treino, a folha continua com as três abas.
- **Trocar variação e Trocar exercício:** setas opostas para a variação e seta circular para o exercício, no plano, no treino e na correção do histórico.
- **Criar dentro de uma lista:** a opção tem "+" e fica no fim, separada por uma linha. As existentes vêm antes, para a pessoa vê-las antes de criar uma repetida. Vale para "Nova" variação, no cadastro e na escolha, e para "Novo exercício" em Exercício pai, onde fica sempre à vista.
- **Equipamento:** ordem alfabética dentro de cada grupo, também nos sugeridos. "Não informado" não entra na ordem. Os pares ficam juntos, um antes de dois: Um halter e Dois halteres; Polia e Duas polias.

## Resumo do treino

Concluir abre a tela de resumo. **Concluir** ou Voltar leva ao Início, e **Ver no histórico** abre o treino.

| Parte | Conteúdo |
| --- | --- |
| Números | Duração, séries feitas e volume. As séries não concluídas são descartadas ao finalizar, então não há "feitas/total" |
| Volume dos últimos treinos | Até seis treinos completos da mesma divisão, com este em destaque e a variação sobre o último. Tocar em uma coluna mostra data e valor |
| Recordes | O valor superado, o novo e o ganho. As regras de recorde são as das [estatísticas](estatisticas.md) |
| Exercícios | A melhor série de cada um e a diferença para o treino completo anterior com ele: primeiro a carga, depois as repetições |

- O sentido aparece em seta e texto, nunca só na cor. Uma queda não usa a cor de erro.
- Um treino parcial lista o que foi feito, sem gráfico, recorde ou comparação.
- Um exercício sem treino anterior aparece sem comparação.

## Dados

- **Room 14→15:** só cria `exercise_base_notes`, com a chave do pai e o texto. Nenhuma linha existente muda. Excluir um pai criado pela pessoa apaga a observação dele.
- **Catálogo v7:** `exercises.tsv` ganha `groups_before_parts`, com a classificação publicada até a v6. As assinaturas v1–v6 são as mesmas.
- **Catálogo v8:** desde 27/12/2026, [só exercícios de força](exercicios-pai-e-variacoes.md#catálogo-v8-só-exercícios-de-força). A tabela de classificação abaixo é a da v7.
- **Backup v15:** leva as observações dos pais. Arquivos v2–v14 continuam importáveis. O arquivo é recusado se citar um pai inexistente ou trouxer observação vazia ou longa demais. Versões anteriores do app não abrem arquivos v15.

## Classificação do catálogo

> Registro da v7. Desde 28/12/2026 vale a [participação revista por evidência](participacao-muscular.md).

Só as partes novas, nas variações oferecidas. "(1)" marca a participação inteira; as demais valem 0,5. Falta a revisão por profissional de educação física.

| Exercício pai | Partes | Variações |
| --- | --- | --- |
| Supino | Tríceps lateral e medial | as demais |
| Supino | Tríceps lateral e medial (1), Cabeça longa do tríceps | Supino reto com barra e pegada fechada |
| Flexão de braços | Tríceps lateral e medial | todas |
| Mergulho | Tríceps lateral e medial | Mergulho nas paralelas |
| Mergulho | Tríceps lateral e medial (1), Cabeça longa do tríceps | as demais |
| Barra fixa | Flexores do antebraço | todas |
| Encolhimento | Trapézio superior (1) | todas |
| Desenvolvimento | Tríceps lateral e medial | todas |
| Crucifixo inverso | Trapézio médio e inferior | todas |
| Face pull | Trapézio médio e inferior | todas |
| Remada alta | Trapézio superior | todas |
| Rosca | Cabeça longa do bíceps (1), Cabeça curta do bíceps (1), Braquial | Rosca direta com barra, Rosca alternada com halteres |
| Rosca | Braquial (1), Cabeça longa do bíceps, Extensores do antebraço | Rosca martelo com halteres, Rosca martelo alternada com halteres, Rosca martelo unilateral com halter, Rosca martelo com corda na polia, Rosca martelo Scott unilateral com halter |
| Rosca | Cabeça curta do bíceps (1), Cabeça longa do bíceps, Braquial | Rosca concentrada |
| Rosca | Cabeça longa do bíceps (1), Cabeça curta do bíceps (1), Braquial, Flexores do antebraço | as demais |
| Rosca | Cabeça curta do bíceps (1), Cabeça longa do bíceps, Braquial, Flexores do antebraço | Rosca bíceps na polia alta, Rosca Scott com barra W, Rosca Scott unilateral com halter, Rosca Scott na máquina, Rosca spider com halteres, Rosca Scott com barra |
| Rosca | Cabeça longa do bíceps (1), Cabeça curta do bíceps, Braquial, Flexores do antebraço | Rosca Bayesian na polia, Rosca inclinada com halteres, Rosca inclinada alternada com halteres |
| Rosca | Extensores do antebraço (1), Braquial | Rosca inversa com barra, Rosca inversa na polia |
| Tríceps | Tríceps lateral e medial (1), Cabeça longa do tríceps | as demais |
| Tríceps | Cabeça longa do tríceps (1), Tríceps lateral e medial | Tríceps francês com halter, Tríceps testa com barra, Tríceps francês unilateral com halter, Tríceps francês com barra W, Tríceps francês com corda na polia, Tríceps francês unilateral na polia, Tríceps testa com barra W, Tríceps testa com halteres, Tríceps testa na polia |
| Punho e antebraço | Flexores do antebraço (1) | as demais |
| Punho e antebraço | Extensores do antebraço (1) | Extensão de punhos com barra, Extensão unilateral de punho com halter |
| Agachamento | Vastos (1), Reto femoral, Glúteo máximo | as demais |
| Agachamento | Vastos (1), Reto femoral (1), Glúteo máximo | Sissy squat, Sissy squat na máquina |
| Afundo | Vastos (1), Reto femoral, Glúteo máximo, Glúteo médio e mínimo | todas |
| Agachamento búlgaro | Vastos (1), Reto femoral, Glúteo máximo, Glúteo médio e mínimo | todas |
| Subida no banco | Vastos (1), Reto femoral, Glúteo máximo, Glúteo médio e mínimo | todas |
| Leg press | Vastos (1), Reto femoral, Glúteo máximo | todas |
| Cadeira extensora | Vastos (1), Reto femoral (1) | todas |
| Levantamento terra | Glúteo máximo | todas |
| Extensão lombar | Glúteo máximo | todas |
| Elevação pélvica | Glúteo máximo (1) | todas |
| Glúteo coice | Glúteo máximo (1) | todas |
| Abdução de quadril | Glúteo médio e mínimo | todas |
| Panturrilha | Gastrocnêmio (1), Sóleo | as demais |
| Panturrilha | Sóleo (1), Gastrocnêmio | Panturrilha sentada na máquina, Panturrilha sentada unilateral na máquina, Panturrilha sentada com halteres |
| Tibial | Tibial anterior (1) | todas |
| Abdominal | Reto abdominal (1), Oblíquos | todas |
| Elevação de pernas | Reto abdominal (1), Oblíquos | Elevação de pernas |
| Elevação de pernas | Reto abdominal (1), Oblíquos, Reto femoral | as demais |
| Prancha | Core profundo (1), Reto abdominal | as demais |
| Prancha | Oblíquos (1), Core profundo | Prancha lateral, Prancha lateral com joelho apoiado, Prancha lateral com elevação de quadril |
| Dead bug | Core profundo (1), Reto abdominal | todas |
| Pallof press | Oblíquos (1), Core profundo | todas |
| Rotação de tronco | Oblíquos (1), Reto abdominal | todas |
| Abdominal oblíquo | Oblíquos (1), Reto abdominal | todas |
| Abdominal com roda | Reto abdominal (1), Core profundo | todas |

## O que substitui

- [S16](S16-treino-tempo-unilateral.md): o cartão de resumo no Início.
- [Exercícios pai e variações](exercicios-pai-e-variacoes.md): as opções "Outro", "Outra" e "Criar outra".
- [Subgrupos](subgrupos-musculares.md): a lista de grupos divididos.
