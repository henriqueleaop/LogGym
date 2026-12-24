# Reordenação de exercícios e ajustes de interface

Pedido do Rhuan em 22/12/2026, implementado sobre a 0.9.0 e entregue na 0.9.1. Não altera Room, DataStore, backup, catálogo nem a gravação da ordem.

## O que estava errado no treino

- Os cards recolhiam ao pegar um exercício. A lista encurtava e, perto do fim, a rolagem não conseguia compensar: o exercício ia para longe do dedo.
- O movimento era medido dentro do próprio item, que muda de tamanho e de lugar durante o arraste.
- O que o dedo andava além do limite da lista era descartado, e o item voltava desalinhado.
- O topo da lista vinha cortado pela área visível, o que atrapalhava a rolagem automática.
- Uma troca durante a rolagem automática fazia o item saltar por um quadro.

## Regras

| Tema | Regra |
| --- | --- |
| Séries da divisão (RF-231) | Na tela do plano, a soma das séries planejadas aparece abaixo do nome de cada divisão: "1 série", "12 séries" ou "Nenhuma série" |
| Início no plano (RF-232) | O arraste só começa depois de segurar a alça pelo tempo de toque longo do Android. Mover antes disso não reordena |
| Destaque (RF-232) | O exercício escolhido ganha fundo, borda e alça na cor principal, com sombra e vibração, antes mesmo de se mover. Os demais ficam atenuados |
| Início no treino | Continua imediato pela alça, como na S14. O pedido de toque longo é só do plano |
| Posição (RF-233) | No treino, o exercício mantém em relação ao dedo a mesma distância do início do arraste, inclusive com a lista rolando sozinha |
| Lista durante o arraste (RF-233) | Nada recolhe. Só o cabeçalho do exercício sai na mão; as séries dele ficam esmaecidas onde ele vai entrar. A lista mantém o tamanho, sem vazio no topo ou no rodapé |
| Limite (RF-233) | O exercício na mão vai do topo do primeiro lugar à base do último. Não passa por baixo de "Adicionar exercício" nem do resumo. Se o dedo for além, o exercício espera no limite e volta a acompanhá-lo no mesmo ponto |
| Troca | Acontece quando o dedo anda metade da altura do vizinho |
| Soltar (RF-233) | O cabeçalho desliza até as séries. Se o lugar estiver fora da tela, a lista rola até ele. A ordem é gravada uma vez, como antes |
| Descartar treino (RF-234) | O item do menu tem ícone de lixeira |

## Como funciona

- `exerciseDragHandle` mede o dedo em coordenadas da tela, igual nas duas telas. No plano espera o toque longo.
- `ExerciseReorderState` soma tudo o que o dedo andou e tudo o que a lista rolou. A posição sai dessa soma e da ordem que está desenhada. O item fica sempre dentro do contêiner: o card da divisão no plano, a área dos exercícios no treino.
- No treino, `SessionExerciseBlock` desloca só o cabeçalho. As séries continuam no fluxo normal da lista e surgem no lugar novo a cada troca, enquanto o vizinho desliza.
- A rolagem automática do treino chega a 1.700 dp/s, contra 1.050 dp/s no plano, porque os cards são mais altos.

## Alternativas avaliadas

- **Recolher todos os cards** foi a primeira versão. O exercício ficava sob o dedo, mas a lista encolhida deixava um vazio entre o topo e o rodapé, apontado pelo Rhuan em 22/12/2026.
- **Recolher só os outros** manteria o vazio.
- **Arrastar o card inteiro** cobriria boa parte da tela e esconderia o destino.
- **Overlay separado** exigiria desenhar o exercício duas vezes, sem ganho sobre mover o próprio cabeçalho.

## Revisão posterior

Em 24/12/2026, o limite do card foi revisto **no plano**: o exercício pode ir para outra divisão ([UX-FB-32](exercicio-entre-divisoes.md)). No treino em andamento, o limite continua.

## O que substitui

- [S14, etapa C](S14-etapa-c-execucao.md): o início imediato pela alça deixa de valer no **plano**. No treino continua.
- [S16](S16-treino-tempo-unilateral.md): os cards deixam de recolher durante o arraste.
- [S18](S18-refinamentos-treino-catalogo.md): continua valendo que, ao soltar, o exercício termina no máximo a 40% da altura visível.
