# Homologação S20: anotações, cores e reordenação das divisões

Situação: **aprovada pelo responsável (Rhuan) em 20/12/2026, com três ajustes pedidos**, já implementados e ainda não conferidos por ele. Contrato: [S20](../decisoes/S20-anotacoes-cores-divisoes.md).

Os resultados automatizados e os testes no emulador estão no [registro de implementação](../implementacao/S20-IMPLEMENTACAO.md).

## Preparação

1. Use um APK de depuração desta branch em um aparelho ou emulador de teste. A atualização converte as cores para o Room v10, e o app 0.8.0 não abre a base nem os backups v9 depois disso.
2. Para conferir a preservação das cores, antes de atualizar, instale a 0.8.0 com um plano de várias divisões: algumas com cor escolhida, outras na automática, e alguns treinos concluídos. Tire capturas do plano, do mapa e do histórico nos temas claro e escuro. Exporte também um backup (v8).

## Roteiro

Marque cada item com OK, Falhou ou Não testado, e anote o que viu.

| # | Passo | Esperado |
| --- | --- | --- |
| H01 | Atualize para esta versão e abra o plano, o mapa, o histórico e a Home, nos dois temas | Toda divisão e todo treino têm a **mesma** cor de antes, inclusive os que estavam na automática |
| H02 | Importe o backup v8 do passo 2 da preparação | As cores ficam iguais às do H01 |
| H03 | No plano, toque no lápis de uma divisão | "Editar divisão" sem "Automática". Grade compacta com a cor atual marcada (contorno e símbolo) |
| H04 | Escolha outra cor da grade e toque em Salvar | A divisão e os treinos já feitos dela mudam para a nova cor |
| H05 | Abra o lápis, toque em "+", arraste na área de saturação e no matiz | A prévia e o código `#RRGGBB` acompanham |
| H06 | Digite um código inválido (por exemplo `#12345`) | Mensagem de erro e Salvar desativado |
| H07 | Digite um código válido, toque em Cancelar no seletor e depois em Cancelar em "Editar divisão" | Nada muda |
| H08 | Repita com Salvar nos dois diálogos | A cor personalizada aparece na grade, selecionada. Ela é igual nos temas claro e escuro e também aparece na grade das outras divisões do plano |
| H09 | Gire o aparelho com o seletor de cor aberto | Os valores escolhidos continuam |
| H10 | Crie uma divisão nova e crie um plano por modelo | Cada divisão nova recebe uma cor ainda não usada no plano |
| H11 | Em um plano com várias divisões, mova uma divisão para baixo várias vezes até ela sair da tela | Ela desliza, fica destacada por alguns segundos e a lista rola até ela. Ao reabrir o plano, a ordem é a mesma |
| H12 | Com o TalkBack, mova uma divisão | Anuncia "Movida para a posição N" |
| H13 | Inicie um treino de um exercício que já teve anotações em treinos concluídos | Não há texto de anotação abaixo do nome. O ícone de caderno fica ao lado do histórico, e a alça de arrastar começa alinhada com o quadro da série 1 |
| H14 | Toque no caderno | A folha mostra "Neste treino" e "Anotações anteriores", da mais recente para a mais antiga, com data e treino |
| H15 | Escreva uma anotação e salve. Depois, remova | O ícone fica cheio com anotação e vazio sem ela. O menu de três pontos não tem mais "Anotação" |
| H16 | No Histórico, abra um treino concluído e toque no caderno, sem editar | A folha só mostra. As anteriores são só de treinos anteriores ao aberto |
| H17 | Toque em "Editar treino" e abra o caderno | A anotação deste treino pode ser editada e salva |
| H18 | Tema escuro, fonte grande (Ajustes do Android) e paisagem nas telas acima | Nada cortado ou sobreposto |

## Resultado

Em 20/12/2026, o Rhuan informou que os demais testes funcionaram. Não informou aparelho, versão do Android nem resultado por item, então TalkBack e paisagem não têm evidência própria.

Ajustes pedidos na mesma mensagem, implementados em seguida:

| # | Pedido | Como conferir |
| --- | --- | --- |
| A01 | Alinhar o contador "0/300" com o campo da anotação | No caderninho, o contador começa na borda esquerda do campo |
| A02 | Trocar "Código (#RRGGBB)" por "Hexadecimal" | Em "Cor personalizada", o rótulo do campo é "Hexadecimal" |
| A03 | Tocar no círculo da cor abre a mesma tela do lápis | No plano, tocar no círculo à esquerda do nome abre "Editar divisão" |

## Duas polias (0.8.1)

Situação: **pendente**. Regra e lista de exercícios em [duas polias](../decisoes/duas-polias.md).

| # | Passo | Esperado |
| --- | --- | --- |
| P01 | Na 0.8.0, anote o volume de um treino com crossover e de um com puxada frontal. Atualize para a 0.8.1 e abra os dois | A parte do crossover dobra; a da puxada não muda. Cargas, repetições e séries são as mesmas |
| P02 | Registre um crossover com 25 kg × 10 | A série soma 500 kg de volume |
| P03 | Importe um backup exportado pela 0.8.0 | Importa normalmente, com o crossover já corrigido |
| P04 | Edite um exercício personalizado e escolha "Duas polias" | Aparece a dica da carga de uma polia. Ao salvar, os treinos já feitos dele também dobram |
