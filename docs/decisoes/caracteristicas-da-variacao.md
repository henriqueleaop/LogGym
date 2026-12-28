# Características da variação e tela de Exercícios

UX-FB-47 (parte 2), 48 e 49, pedidos do Henrique em 28/12/2026. O plano da 47 e da 48 foi aprovado por ele na mesma data; a 49 foi pedida durante a implementação. Muda o Room (v16), o backup (v16) e o catálogo (v9; a [v10](participacao-muscular.md) só revê a participação muscular).

## Problema

A pegada vinha presa ao tipo da variação. Na Remada cavalinho com apoio não dava para dizer "aberta e pronada" nem "semipronada", e as duas dividiam o mesmo histórico.

## Características

| Característica | Opções | Onde aparece |
| --- | --- | --- |
| Abertura da pegada | Fechada, média, aberta | Exercícios de mão |
| Pegada | Pronada, semipronada, neutra, semissupinada, supinada | Exercícios de mão |
| Pegador | Barra reta, barra V, corda, triângulo, argola | Polia e máquina |
| Posição do corpo | Em pé, sentado, deitado, inclinado, peito apoiado | Quando o tipo ainda não diz |
| Pés | Centralizados, altos, baixos, afastados, próximos | Leg press e agachamentos |
| Altura da polia | Alta, média, baixa | Polia |

- Todas são **opcionais** e no máximo uma de cada. As pertinentes ficam à vista; **Mais características** libera as outras.
- **Cada combinação é uma variação**, com histórico, recordes e evolução próprios.
- **Não informado é diferente de qualquer opção.** O app não supõe "pronada". Tocar na opção marcada volta a não informado.
- **Completar uma variação já treinada mantém o histórico nela.** Em Editar exercício, a Cavalinho com apoio pode virar "Aberta · Pronada", e a semipronada nasce como outra. Se a combinação já existir, o app avisa e não junta as duas.
- A participação muscular sugerida vem da variação mais parecida e pode ser editada. O app não deduz músculo pela pegada.

## Trocar variação e trocar exercício

| Folha | Conteúdo |
| --- | --- |
| Trocar variação | A atual marcada; as já feitas do mesmo exercício, com a última carga; e **Ajustar**, com as características preenchidas pela atual |
| Trocar exercício | Busca e, abaixo, exercícios do mesmo músculo principal, com os já treinados primeiro. O exercício atual não aparece |

O nome e a situação ("Já treinada" ou "Variação nova") ficam fixos acima do botão. Não dá para trocar uma variação por ela mesma. As regras da troca não mudam: a meta segue no mesmo tipo de registro, e séries concluídas ficam na variação original.

## Título curto com detalhes

> **Remada cavalinho com apoio de peito**
> Aberta · Semipronada · Máquina de anilhas

- Vale para nomes do catálogo e para os sugeridos pelo app. **Nome digitado pela pessoa aparece como foi escrito.**
- Duas variações do catálogo nunca ficam com título e detalhes iguais; um teste garante isso.
- O nome gravado no histórico não é alterado. Se o exercício de origem mudou de nome ou não existe mais, aparece o nome gravado.
- **Início:** só o título, sem os detalhes, a pedido do Henrique em 28/12/2026. Eles entram apenas quando dois exercícios do mesmo cartão ficariam com o mesmo nome.
- Diálogos, notificações e o leitor de tela continuam com o nome completo.

## Tela de Exercícios

- **Busca:** campo com botão de limpar. Entende características e nomes usados na academia, como semipronado, triângulo, peito apoiado e polia baixa.
- **Ordem:** nome, treinados recentemente ou mais treinados.
- **Filtros:** músculo, equipamento, já treinados, salvos e criados por mim. Eles se somam, mostram quantos exercícios restaram e saem juntos em **Limpar filtros**, que mantém a ordem.
- **Dentro de um exercício:** variações por treino mais recente, com a última carga, e **Variações comuns**, que podem ser salvas sem passar por um treino.
- **Ver variações:** lista as variações da pessoa agrupadas pelo exercício pai, que fica no topo enquanto elas passam. Os filtros valem para cada variação, e um pai sem nenhuma não aparece. O toque abre os detalhes da variação. Pedido do Henrique em 28/12/2026.
- A última carga é a melhor série do treino concluído mais recente. O treino em andamento não conta.

## Ajustes depois do primeiro uso

Pedidos do Henrique em 28/12/2026, ao homologar a 1.1.0, além dos dois acima.

- **Observação no treino:** a do exercício e a da variação ficam atrás de um ícone "i" ao lado da meta. O texto não ocupa mais o cabeçalho.
- **Cor do treino:** uma bolinha antes do nome nos cartões do Início, a mesma cor do plano, do calendário e do mapa.
- **Ordem dos treinos:** [só no Início](ordem-dos-treinos.md), e não mais em Configurações.

## Dados

| Parte | Mudança |
| --- | --- |
| Room 15→16 | Coluna `traits` em `exercises`, texto em ordem fixa (`grip=semi_pronated,width=wide`), com padrão vazio |
| Identidade | A combinação única passa a incluir as características, conferida na transação que grava |
| Catálogo v9 | "Sentada pegada aberta" vira o tipo Sentada com abertura Aberta. Chaves nativas e assinaturas v1–v8 não mudam |
| Conversão | Tipos antigos viram tipo mais características. IDs, nomes, planos e históricos ficam iguais, e nada é unido |
| Nativo editado | O catálogo não desfaz as características informadas pela pessoa. **Restaurar** volta ao original |
| Backup v16 | Leva `traits`. Arquivos v2–v15 continuam abrindo e passam pela mesma conversão. Uma característica desconhecida é recusada. Versões anteriores do app não abrem arquivos v16 |

## O que substitui

A [pegada separada só na tela](exercicios-pai-e-variacoes.md#pegada-separada-da-variação), do catálogo v8: agora ela é gravada à parte e combina com as outras.
