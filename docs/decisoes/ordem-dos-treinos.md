# Ordem dos treinos na tela inicial

UX-FB-41, pedido do Henrique em 25/12/2026. Muda só a exibição: posições, divisões e treinos do plano ficam como estão.

| Tema | Regra |
| --- | --- |
| Opções | Ordem do plano (padrão), Concluídos por último, Há mais tempo sem treinar e Alfabética |
| Onde escolher | No cabeçalho do plano, na tela inicial. Saiu de Configurações em 28/12/2026, a pedido do Henrique |
| Concluído | A divisão teve um treino completo nesta semana. Escolha do Henrique |
| Aparência no Início | Só um ícone de ordenação, desde 26/12/2026, a pedido do Henrique. O menu marca a opção atual, e o leitor de tela a anuncia |
| Há mais tempo sem treinar | Uma fila, pedida pelo Henrique em 27/12/2026. Não considera a semana: concluir um treino leva a divisão ao fim, e a primeira é a que está há mais tempo sem treino completo |
| Divisão nunca treinada | Vem antes das outras na fila. Empates seguem a ordem do plano |
| Volta a pendente | Quando a semana vira, conforme o [início escolhido](inicio-da-semana.md) |
| Treino parcial ou em andamento | A divisão continua pendente e não muda de lugar na fila |
| Ordem dentro de cada parte | A do plano |
| Alfabética | Regras do português: acentos não deslocam o nome |
| Indicação | Em Concluídos por último, o cartão mostra "Feito nesta semana". Na fila, "Último treino em" e a data, ou "Ainda não treinado" |
| Plano com uma divisão só | O controle não aparece na tela inicial |
| Persistência | Preferência do aparelho, no DataStore. Vai no backup v13; arquivo sem o campo usa a ordem do plano. Uma versão do app sem a fila não abre os backups atuais, que são v15 |

A data do último treino completo de cada divisão vem de `observeLastCompletedWorkouts`, e a ordenação é uma função pura, `WorkoutOrdering`.
