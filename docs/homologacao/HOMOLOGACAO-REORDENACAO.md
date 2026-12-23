# Homologação: reordenação de exercícios e ajustes de interface

Situação: **aprovada pelo responsável (Rhuan) em 22/12/2026**, depois da correção do limite do arraste (R13). Foi uma aprovação geral, sem marcação item a item. [Decisão](../decisoes/reordenacao-exercicios.md) e [resultados automatizados](../implementacao/REORDENACAO-IMPLEMENTACAO.md).

Instale um APK desta branch por cima do atual. Use um plano com uma divisão de oito exercícios ou mais. Marque cada item com OK, Falhou ou Não testado.

| # | Passo | Esperado |
| --- | --- | --- |
| R01 | Abra o plano e olhe os nomes das divisões | Abaixo de cada nome aparece o total de séries; divisão vazia mostra "Nenhuma série" |
| R02 | No plano, passe o dedo rápido sobre a alça de um exercício | Nada é reordenado |
| R03 | Segure a alça sem mover | O celular vibra e o exercício fica destacado antes de se mover |
| R04 | Arraste e solte em outra posição. Saia do plano e volte | A nova ordem continua |
| R05 | Inicie o treino, vá até o último exercício e arraste pela alça até o primeiro lugar | O exercício fica sob o dedo o tempo todo e a lista rola sozinha. Os outros continuam abertos, sem vazio no topo ou no rodapé |
| R06 | Faça o caminho contrário, do primeiro para o último | Mesmo comportamento |
| R07 | Pare o dedo perto da borda por alguns segundos e depois volte | A lista rola sem o exercício saltar, e ele volta junto com o dedo |
| R08 | Solte o exercício no meio da lista | O cabeçalho desliza até as séries dele, sem tranco |
| R09 | Reordene com séries já concluídas e o descanso rodando | Cargas, repetições, séries concluídas e descanso continuam |
| R10 | No treino, abra o menu de três pontos | "Descartar treino" tem uma lixeira |
| R11 | Repita R03 e R05 no tema escuro e com fonte grande | Destaque visível e nomes sem corte |
| R12 | Com o TalkBack, use as ações de mover exercício | A ordem muda sem precisar arrastar |
| R13 | Role até o fim do treino e arraste o último exercício para baixo, sobre "Adicionar exercício" e o resumo | O exercício para antes do botão. Ao voltar o dedo, ele acompanha de novo |
| R14 | Conclua a última série de um exercício e espere o fim do descanso com o app em segundo plano | A notificação diz "Pronto para a próxima série.", sem nome de exercício |
