# Mover exercício entre divisões do plano

UX-FB-32, pedido do Henrique em 22/12/2026, com plano aprovado pelo Rhuan em 24/12/2026. Implementado sobre a 0.9.1. Não altera o esquema do Room, o DataStore nem o catálogo.

## Regras

| Tema | Regra |
| --- | --- |
| Segurar a alça (RF-238) | No plano, o exercício ganha cor e cresce aos poucos durante o toque longo, até o destaque do arraste. Soltar antes ou rolar a lista desfaz o efeito. Com as animações do Android desligadas, só a cor muda |
| Arrastar para outra divisão (RF-239) | Fora da própria divisão, o exercício segue o dedo por cima da lista. A divisão de destino fica destacada e uma linha mostra onde ele vai entrar |
| Lista durante o arraste | Os cards não mudam de tamanho. A lista rola sozinha perto das bordas, também além da divisão de origem |
| Vazia ou com um só exercício | Divisão vazia recebe. Divisão com um exercício permite arrastar, se houver outra no plano |
| Soltar fora | Sem divisão embaixo, o exercício volta à origem e a ordem não muda |
| Repetido (RF-240) | A divisão que já tem o exercício não recebe. Ela aparece como indisponível, e ao soltar há um aviso |
| Sem arrastar (RF-241) | "Mover para outra divisão", no menu do exercício. Ele entra no fim. A opção não aparece em plano com uma só divisão |
| Meta | Vai inteira: séries, repetições ou tempo, descanso e descanso entre lados |
| Treino em andamento (RF-242) | Se a origem é a divisão do treino, pergunta se remove dele também e informa as séries concluídas. Se é o destino, pergunta se inclui, no fim. Recusar muda só o plano |

Dentro da própria divisão tudo continua como na [reordenação de exercícios](reordenacao-exercicios.md). No treino em andamento, o arraste não muda.

## Como funciona

- `PlanRepository.moveExerciseToWorkout` usa uma transação dentro do `PersistenceCoordinator`. Mantém o `id` da linha e renumera as duas divisões. Recusa divisão de outro plano e exercício repetido, mesmo que a tela já tenha filtrado.
- `ExerciseReorderState` continua dono da própria divisão. Com `canLeave`, aceita um item sozinho, informa a posição sem o limite do card e rola além dele. O treino não usa essa opção.
- `ExerciseTransferState` guarda a posição dos cards na tela e decide a divisão e a posição de destino pelo centro do exercício. Fora do card, ele é desenhado em uma camada acima da lista, porque o card corta o que sai dele.
- O card de origem fica preso à lista durante o arraste. Sem isso ele seria descartado ao sair da tela, e o gesto se perderia.
- O exercício encolhe um pouco fora da origem, para as pontas da linha aparecerem dos dois lados. Sem isso ele cobria a linha quase o tempo todo.
- O efeito ao segurar conta o tempo real do toque, e não o das animações do sistema, para terminar junto com ele.

## Fora desta entrega

Mover para outro plano e copiar exercício.

## O que substitui

- [Reordenação de exercícios](reordenacao-exercicios.md): no plano, o exercício deixa de ficar preso ao card da divisão. No treino, o limite continua.
