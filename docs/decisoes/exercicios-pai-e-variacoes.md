# Exercícios pai e variações

UX-FB-30, registrado pelo Rhuan em 21/12/2026 e pedido de novo pelo Henrique em 25/12/2026, com plano e [lista de exercícios](../implementacao/UX-FB-30-LISTA-DE-EXERCICIOS.md) aprovados pelo Henrique na mesma data. As opções "Outro" e "Criar outra" foram trocadas em 26/12/2026 pela [lista completa e por "Nova"](detalhes-do-exercicio-e-resumo.md#escolha-das-opções). Muda o Room (v14), o backup (v14) e o catálogo (v6). Desde 27/12/2026 vale o [catálogo v8](#catálogo-v8-só-exercícios-de-força).

## Problema

A biblioteca listava 421 variações. "Rosca de bíceps" sozinha tinha 27 linhas, e escolher um exercício exigia procurar entre nomes longos e parecidos.

## Escolhas do Henrique

| Tema | Decisão |
| --- | --- |
| Variação criada ao montar o treino | Chave "Salvar na biblioteca" desligada por padrão |
| Limpeza | Foco em musculação. O que já tem uso nunca é apagado |
| Combinações | As comuns primeiro; "Outro" libera o resto |

O registro do Rhuan previa pais mais estreitos (Supino reto, Supino inclinado) e só combinações válidas. Aqui o pai é mais amplo, e nenhuma combinação é bloqueada.

## Conceitos

| Conceito | Regra |
| --- | --- |
| Exercício pai | O que a lista mostra: Rosca, Supino, Remada. Nunca é executado sozinho |
| Variação | Pai, tipo (Martelo), equipamento e execução. Tem participação muscular, observação, histórico, recordes e evolução próprios |
| Mesma combinação | É a variação que já existe, com o histórico dela |
| Outro equipamento ou execução | É outra variação. As cargas não se misturam |
| Variação fora da biblioteca | Funciona igual no plano, no treino e nas estatísticas. Só não aparece entre as salvas |
| Pai criado pela pessoa | Some quando a última variação dele é excluída |

## Escolha no plano, no treino e no histórico

1. A lista mostra só pais. A busca usa também o nome e os apelidos das variações: "rosca martelo" traz Rosca com Martelo já escolhido.
2. Uma folha reúne variações salvas, tipo, equipamento, execução, participação e situação; a meta é a [segunda etapa](detalhes-do-exercicio-e-resumo.md#folha-em-duas-etapas), desde 27/12/2026. Nada é gravado até confirmar.
3. "Criar outra" aceita um tipo com nome livre.
4. A participação só é editável na folha quando a variação é nova. *Substituído em 28/12/2026: [também vale para uma existente](caracteristicas-da-variacao.md#participação-na-troca).*
5. **Trocar variação** abre a folha no pai atual. Valem as regras da troca de exercício: mesma meta no mesmo tipo de registro, e séries concluídas ficam na variação original.
6. No histórico, a escolha é a mesma, sem a meta.

A variação e o lugar dela no plano ou no treino são gravados na mesma transação. A escolha sobrevive à rotação e ao processo encerrado.

## Catálogo v8: só exercícios de força

Pedido do Henrique em 27/12/2026: limpar mais a base, conferir os principais exercícios de musculação, agrupar os abdominais e retirar o cardio. De 48 para **35** exercícios pai e de 357 para **288** variações comuns.

| Tema | Regra |
| --- | --- |
| Abdominais | Oito exercícios pai viraram um, **Abdominal**, com 20 tipos: supra, infra, oblíquo, prancha, elevação de pernas, roda, Pallof press e outros |
| Cardio | Saem esteira, bicicleta, elíptico, escada, remo ergométrico e pular corda |
| Outras saídas | Variações com elástico e miniband e as quase repetidas ou de pouco uso, como dead bug, terra no Smith e agachamento na caixa |
| Entradas | Puxada por trás da cabeça, Crucifixo inclinado na polia, Rosca inversa com barra W, Abdominal remador e quatro opções de pegada em supino e remada |
| Pegada | Escolha [separada da variação](#pegada-separada-da-variação) |
| Busca | Nomes usados na academia: supino articulado, pulley frente, remada serrote, tríceps banco, manguito e outros |
| Muitos tipos | Acima de 12, a escolha da variação é um menu, e não uma fila de botões |

### Pegada separada da variação

Desde 28/12/2026, a pegada é gravada à parte: valem as [características da variação](caracteristicas-da-variacao.md).

Pedido do Henrique em 27/12/2026. "Baixa", "Baixa pegada aberta" e "Baixa supinada" eram três botões entre as variações da Remada. Agora a variação é **Baixa**, e a pegada aparece logo abaixo.

| Escolha | Onde aparece |
| --- | --- |
| Pegada | Supino reto, inclinado e vertical; Puxada frontal; Barra fixa; Remada curvada, baixa e sentada; Desenvolvimento sentado; Rosca Scott; Tríceps na polia; Pullover com braços estendidos |
| Posição dos pés | Leg press 45° |
| Altura da polia | Crossover |
| Onde | Elevação de pernas e de joelhos |

- As opções aparecem em ordem alfabética e com o nome real. "Tradicional" virou **Pronada**, **Barra reta** (tríceps) ou **Centralizados** (pés no leg press).
- Só aparece onde há mais de uma opção. Rosca martelo e Rosca inversa continuam como variações, porque são nomes que todos usam.
- Trocar a pegada mantém equipamento e execução. Trocar a variação mantém a pegada, se ela existir na nova.
- **Cada pegada continua com histórico, recordes e evolução próprios.** A separação é só na tela: o tipo gravado, as chaves e os dados não mudam, e não há mudança no Room nem no backup.
- `variations.tsv` ganhou `movement`, `detail_kind` e `detail`. No cadastro, a pegada é uma linha abaixo de Variação.

### Regras de atualização

- Quem já usa um exercício retirado continua com ele, com plano, histórico e evolução. Os retirados também podem ser recriados pela escolha livre.
- Ao atualizar ou importar um arquivo, os abdominais antigos passam para o pai único. Nenhum histórico é unido. A observação de um pai antigo passa para as variações dele que não ultrapassem os 80 caracteres.
- `exercises.tsv` guarda o pai e o tipo publicados até a v7, em `published_parent` e `published_variation`. As assinaturas v1–v7 continuam as mesmas.
- **Fora desta versão:** barra fixa e paralelas no gravitron. Nelas o peso é ajuda, e anotá-lo como carga distorceria volume e recordes.
- Falta a revisão por profissional de educação física.

## Biblioteca e cadastro

- A aba Exercícios lista só pais, com busca e filtro por grupo. Um subgrupo também encontra o pai pelas variações comuns do catálogo.
- O pai mostra **Variações salvas**, **Fora da biblioteca** (recolhida) e **Criar variação**. Cada variação abre [uma folha com as ações dela](detalhes-do-exercicio-e-resumo.md#folha-do-exercício-e-estatísticas-completas).
- **Novo exercício** cria um pai e a primeira variação. Na linha **Exercício pai**, a pessoa escolhe um existente. [Como é a tela](detalhes-do-exercicio-e-resumo.md#tela-de-cadastro).
- Numa variação nova, nome, participação e tipo de registro acompanham a combinação até serem editados.
- Uma variação personalizada pode mudar de pai com o mesmo histórico. Um nativo não muda de pai nem de tipo.
- Pais criados pela pessoa podem ser renomeados. Renomear o único exercício de um pai com o mesmo nome renomeia os dois. Dois pais não podem ter o mesmo nome.

## Dados

- `exercises` ganha `base_key`, `variation_key`, `variation_name` e `in_library`. Os IDs, `native_key` e as referências de planos e treinos não mudam.
- `custom_exercise_bases` guarda os pais da pessoa, com chave estável. Os nativos ficam no catálogo do app.
- Uma variação nativa só ocupa linha no banco quando é usada ou salva.
- A combinação é única, conferida na transação que cria ou edita (`VariationStore`).
- Equipamentos novos: Smith, barra W, kettlebell, elástico, anilha ou peso extra, caneleira e peso corporal. Nenhum dobra o volume, então os totais antigos não mudam.

**Migração 13→14**, sem unir históricos nem deduzir nada pelo nome:

| Antes | Depois |
| --- | --- |
| Nativo em plano, editado, com observação ou preenchimento próprio | Ligado ao pai e salvo |
| Nativo só com histórico | Ligado ao pai, fora da biblioteca |
| Nativo sem uso | Sai do banco e continua disponível na escolha |
| Nativo retirado, com uso | Continua com o pai antigo, visível só para quem o usa |
| Personalizado | Vira um pai próprio com uma variação salva; a pessoa pode movê-lo |

**Backup v14:** leva os pais da pessoa e os campos novos, e deixa de exigir os nativos originais. Arquivos v2–v13 passam pela mesma conversão. O arquivo é recusado se citar um pai inexistente ou repetir uma combinação. Versões anteriores do app não abrem arquivos v14.

## Fora desta entrega

- Somar ou comparar cargas de variações diferentes no mesmo gráfico.
- Unir automaticamente personalizados parecidos com nativos.

## O que substitui

- [S18](S18-refinamentos-treino-catalogo.md): a árvore por família na biblioteca e no seletor.
- [Catálogo e busca](catalogo-e-busca.md): a lista de 421 variações e os resultados agrupados por família. A regra de relevância da busca continua.
- [Catálogo de exercícios](catalogo-exercicios.md): `families.tsv`, trocado por `bases.tsv` e `variations.tsv`.
