# Tela do exercício e Onde

Dois pedidos do Henrique em 29/12/2026, para a 1.2.0: UX-FB-64 e UX-FB-65. [Texto original](../historico/BACKLOG-UX-REGISTROS.md#tela-do-exercício-e-martelo-no-scott-henrique-29122026).

## UX-FB-64: tela do exercício

**Estado:** implementado, à espera de homologação.

**Problema.** Texto solto, um botão grande no topo, lápis e lixeira repetidos em cada linha e os mesmos músculos escritos em todas as variações.

**Decisão**

- **Um cartão por assunto:** Suas variações, Fora da biblioteca e Variações comuns. Os dois últimos podem ser recolhidos.
- **Cada variação diz só o que a diferencia:** o tipo, e embaixo as características, o equipamento e a execução. À direita, a última carga e a data; com letra grande, elas descem.
- **Tocar na linha abre os detalhes**, com histórico, observação, músculos, editar e excluir. Substitui as ações diretas na linha, da [S18](S18-refinamentos-treino-catalogo.md#c--biblioteca) (RF-197).
- **Criar** fica no título de Suas variações.
- **Variações comuns** aparecem por tipo, em ordem alfabética. Os músculos da maioria são ditos uma vez, no topo do cartão; um tipo ou uma linha só diz os seus quando são outros.
- A **observação do exercício** fica no topo, num quadro próprio, e abre a edição com um toque.
- Um nome dado pela pessoa continua aparecendo inteiro, e "Nativo · editado" continua na linha.

## UX-FB-65: Martelo no banco Scott

**Estado:** implementado, à espera de homologação.

**Problema.** Na Rosca, Martelo e Scott eram opções do mesmo campo, então escolher um desfazia o outro. Martelo é o jeito de segurar; Scott é onde se faz. A Flexão de braços tinha o mesmo defeito com Diamante e Declinada.

**Decisão**

- **Variação e Onde são dois campos**, e todas as combinações existem:

| Exercício | Variação | Onde |
| --- | --- | --- |
| Rosca | Direta, Inversa, Martelo | Banco inclinado, Banco Scott, Bayesian, Concentrada, Livre, Polia alta, Spider |
| Flexão de braços | Diamante, Tradicional | Joelhos apoiados, Mãos e pés no chão, Mãos elevadas, Pés elevados |

- **O nome diz as duas coisas:** "Rosca martelo Scott", "Rosca inversa inclinada", "Flexão diamante declinada".
- **É uma variação só, venha de onde vier.** Escolher Scott e depois a pegada neutra chega à mesma variação que escolher Martelo e depois Banco Scott, com um histórico só.
- **Trocar um campo mantém o outro.** O equipamento e a execução também ficam, se existirem na nova combinação; senão, vale o comum dela.
- Os **músculos** seguem a pegada em qualquer posição: neutra, o braquial; pronada, o braquiorradial.
- **Rosca martelo Scott com halteres** entra pronta no catálogo. Já havia a de um halter.
- Na Rosca livre, "Banco Scott" e "apoio de peito" saem de Mais características, porque agora são o Onde. Quem já os gravou continua com eles.

**Como é gravado.** O tipo continua sendo a posição (`scott`), e o jeito é a característica que já existia (`grip=neutral`). As colunas `style` e `place` de [variations.tsv](../../app/src/main/resources/com/loggym/data/seed/variations.tsv) dizem o que é jeito e o que é posição. Nenhuma chave muda, então não há migração, e Room e backup continuam na v17. O catálogo continua na v12, ainda não publicado.

**Limites**

- Uma variação criada pela pessoa, com nome próprio de tipo, não se combina com Onde.
- Os outros exercícios já combinavam pelas características. O agachamento goblet na caixa, por exemplo, é Na caixa com Posição da carga.
