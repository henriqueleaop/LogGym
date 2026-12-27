# Homologação: exercícios pai e variações

Situação: **aprovada pelo responsável (Henrique) em 27/12/2026**, em aprovação geral, sem marcação item a item. Sai na 1.0.0. Regras em [exercícios pai e variações](../decisoes/exercicios-pai-e-variacoes.md).

Faça um backup manual antes. O APK de debug só instala por cima de outro APK de debug feito no mesmo computador. Se o Android recusar, **não desinstale: isso apaga os dados**. Use um emulador e importe nele o backup. Um backup feito nesta versão não abre nas anteriores. Marque cada item com OK, Falhou ou Não testado.

## Depois de atualizar

| # | Passo | Esperado |
| --- | --- | --- |
| E01 | Abra o plano, o histórico e a evolução de um exercício | Tudo como antes de atualizar |
| E02 | Abra Planos, Exercícios | Só exercícios pai, com a quantidade de variações salvas |
| E03 | Procure um exercício personalizado seu | Aparece como pai, com uma variação |

## Montar o treino

| # | Passo | Esperado |
| --- | --- | --- |
| E04 | Em uma divisão, adicione um exercício, busque "Rosca" e toque em Rosca | Folha com variação, equipamento, execução e meta |
| E05 | Escolha Martelo, "Ver todos" em Equipamento, Kettlebell, Definir meta e Adicionar | Entra no plano como "Rosca martelo com kettlebell" |
| E06 | Abra Rosca na biblioteca | A variação está em "Fora da biblioteca" |
| E07 | Repita o E04 com Martelo e dois halteres, ligando "Salvar na biblioteca" | Entra no plano e aparece em "Variações salvas" |
| E08 | Busque "rosca martelo" | Rosca abre com Martelo escolhido |
| E09 | Use "Nova", ao lado de Variação, e dê um nome | A variação entra com esse nome |
| E10 | No menu do exercício, toque em Trocar variação | Troca mantendo posição e meta |

## Treino e histórico

| # | Passo | Esperado |
| --- | --- | --- |
| E11 | Treine duas variações de Rosca com cargas diferentes | Cada uma tem a própria evolução e o próprio "último treino" |
| E12 | No treino, conclua uma série e troque a variação | A série concluída continua na variação original |
| E13 | Edite um treino antigo e acrescente um exercício | A mesma escolha, sem meta |

## Biblioteca

| # | Passo | Esperado |
| --- | --- | --- |
| E14 | Crie uma variação dentro de Supino e mude a participação muscular | Só ela muda; as outras continuam iguais |
| E15 | Remova da biblioteca uma variação que está no plano | Sai das salvas e continua no plano, com histórico |
| E16 | Edite um personalizado e mude o exercício pai para Remada | Passa para Remada com o histórico junto |
| E17 | Cadastre um exercício com o nome de um pai existente | O app recusa e explica como criar uma variação |

## Verificação humana

| # | Passo | Esperado |
| --- | --- | --- |
| E18 | Com TalkBack, faça o E04 e o E05 | Cada opção diz o nome e se está escolhida; a mudança de variação é anunciada |
| E19 | Use em um aparelho físico, com fonte grande e tema escuro | Nada cortado ou sobreposto |
| E20 | Peça a revisão da lista a um profissional de educação física | Nomes, combinações e participações corretos |
