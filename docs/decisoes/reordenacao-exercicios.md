# Reordenação de exercícios e ajustes de interface

Pedido do Rhuan em 22/12/2026, implementado sobre a 0.9.0 e ainda sem versão definida. Não altera Room, DataStore, backup, catálogo nem a gravação da ordem.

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
| Soltar (RF-233) | O exercício desliza até o lugar final enquanto os cards abrem. A ordem é gravada uma vez, como antes |
| Descartar treino (RF-234) | O item do menu tem ícone de lixeira |

## Como funciona

- `exerciseDragHandle` mede o dedo em coordenadas da tela, igual nas duas telas. No plano espera o toque longo.
- `ExerciseReorderState` soma tudo o que o dedo andou e tudo o que a lista rolou. A posição sai dessa soma e da ordem que está desenhada. No plano o item fica dentro do card da divisão; no treino segue o dedo livremente.
- `SessionReorderMotion` recolhe e abre os cards na fase de layout. Durante o arraste, a área dos exercícios mantém a altura que tinha, e o grupo recolhido se reúne em torno do exercício escolhido. Por isso ele não sai debaixo do dedo, mesmo no começo ou no fim da lista.
- "Adicionar exercício" e o resumo somem durante o arraste e voltam ao soltar.

Um overlay separado foi avaliado e descartado: exigiria desenhar o exercício duas vezes e sincronizar as duas cópias, sem ganho sobre mover o próprio item.

## O que substitui

- [S14, etapa C](S14-etapa-c-execucao.md): o início imediato pela alça deixa de valer no **plano**. No treino continua.
- [S16](S16-treino-tempo-unilateral.md): os cards continuam recolhendo para o cabeçalho, agora reunidos em torno do dedo.
- [S18](S18-refinamentos-treino-catalogo.md): continua valendo que, ao soltar, o exercício termina no máximo a 40% da altura visível.
