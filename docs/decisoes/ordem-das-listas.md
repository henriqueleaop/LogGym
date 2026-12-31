# Ordem das listas

UX-FB-61, pedido do Henrique em 29/12/2026: listas em ordem alfabética, salvo quando outra ordem for claramente melhor para quem usa. Muda só a exibição. Nada muda em Room, backup, catálogo ou histórico.

## Regra

- **Ordem alfabética do português, pelo nome mostrado na tela.** Acentos e maiúsculas não deslocam o nome: "Água" vem antes de "Barra", e "Ênfase", antes de "Força".
- **O que não é uma opção como as outras fica fora da ordem:** "Todos", "Não informado", "Nenhum" e o padrão vêm primeiro; criar uma opção, como "Nova", vem por último.
- **Empate também é alfabético.** Numa lista por volume, dois músculos com o mesmo número saem pelo nome.
- **Um comparador só**, `alphabetical()`, em [Alphabetical.kt](../../app/src/main/java/com/loggym/domain/logic/Alphabetical.kt). O SQL não ordena nomes para a tela, porque ignora as regras dos acentos.

## O que passou a ser alfabético

| Lista | Antes |
| --- | --- |
| Pegador, forma de segurar, posição do corpo, apoio, braço, escápulas, carga, cabo, trajeto, amplitude e as outras características que são só nomes | Ordem interna do código |
| Linhas de "Mais características" | Ordem interna. Agora vêm depois das que já estavam à vista, e informar uma delas não a tira do lugar |
| Tipos de um exercício | Ordem do catálogo |
| Variações comuns ainda não salvas | Ordem do catálogo |
| Execução, jeito de anotar a carga e carga da máquina | Ordem interna |
| Seções da lista de equipamentos | Ordem fixa. "Sugeridos" continua primeiro |
| Mostrar, na biblioteca | Ordem fixa |
| Exercícios, exercícios criados e planos | Alfabética, mas com os acentos no fim. O plano ativo continua primeiro |
| Planos prontos | Ordem fixa. O recomendado para começar continua primeiro e marcado |
| Menus de ordenar | Ordem fixa. O padrão continua primeiro. A opção se chama **Alfabética** em todas as telas; antes era também "A–Z" e "Nome" |
| Empates em Estatísticas, recordes, plano e participação | Ordem interna ou acentos no fim |

## O que fica em outra ordem, e por quê

| Lista | Ordem | Motivo |
| --- | --- | --- |
| Abertura da pegada e dos pés, orientação da pegada, cotovelo, direção da puxada, tronco, banco, altura dos pés e da polia, passada, joelhos, encosto e profundidade | A da medida, como Fechada, Média e Aberta | Alfabética separaria valores vizinhos: Aberta, Fechada, Média |
| Características à vista | Pegada, pegador, corpo, pés e carga | São poucas, e as que andam juntas ficam lado a lado |
| Músculos de um exercício | Principal e, depois, da maior para a menor participação | O número é a informação |
| Músculos, exercícios e divisões em Estatísticas | Pelo número ou pela data; Alfabética no menu | Responde "o que treinei mais" |
| Volume do plano | Músculos, do maior para o menor, com empate alfabético; exercícios e divisões, a do plano | Mostra primeiro o que o plano mais treina. Os exercícios ficam como na aba Treinos |
| Variações da pessoa | Treinadas há menos tempo | A de hoje costuma ser uma das últimas |
| Busca | Relevância e, no empate, o mais comum primeiro | "Supino" traz Supino reto com barra antes de Supino convergente. A ordem alfabética foi testada aqui e piorou os resultados |
| Exercícios de um treino, divisões de um plano e séries | A definida pela pessoa | É a ordem de execução |
| Histórico e recordes | Data | São uma linha do tempo |
| Períodos, dias da semana e frequência do backup | A do tempo | São medidas |
| Menus de ações | Uso, com excluir por último | Evita um toque errado em excluir |

## Efeito no código

- `TraitKind.isScale` diz quais características são uma medida. As chaves gravadas não mudam.
- `Centralizados` passou para o meio de `Altos` e `Baixos` na declaração, que só define a exibição. O texto gravado usa a chave.
- A ordem de `MuscleGroup` continua fixa no código e no banco. Só as telas usam o nome.
