# Outro lado, meta no treino e volume do plano

Três pedidos do Henrique em 29/12/2026, para a 1.2.0: UX-FB-62, UX-FB-63 e a implementação da UX-FB-53. [Texto original](../historico/BACKLOG-UX-REGISTROS.md#outro-lado-meta-no-treino-e-volume-henrique-29122026).

## UX-FB-62: repetir no outro lado

**Estado:** aceito pelo Henrique. Substitui a [UX-FB-29](S21-exercicios-grupos-backup.md#ux-fb-29-repetições-no-outro-lado).

**Problema.** Ao marcar um lado, só a carga ia para o outro, e só se ele estivesse vazio. As repetições dependiam de abrir a folha e ligar uma opção.

**Decisão**

- **Marcar um lado leva a carga e as repetições ao outro lado da mesma série**, pelo toque no bloco ou pela folha. O outro lado continua por confirmar e pode ser editado.
- **Ajustes › Treino › Repetir no outro lado** liga ou desliga. Vem **ligada**, também para quem atualiza.
- Na folha de um lado, **Repetir carga e repetições no outro lado** vale só para aquela vez e começa como está em Ajustes.
- **Troca o que veio do treino anterior.** É o que o pedido descreve: o outro lado fica com os mesmos valores.
- **Não troca o que a pessoa digitou no outro lado neste treino.** A folha mostra a chave desligada nesse caso, e ligar troca.
- Lado confirmado nunca muda. O que está em branco no lado marcado não apaga o do outro.
- Exercícios por tempo ficam como estavam.
- Com a opção desligada, vale a sugestão de carga da [S18](S18-refinamentos-treino-catalogo.md), só para o lado sem carga.

**Limite.** O app lembra o que foi digitado enquanto a tela do treino existir. Se o Android encerrar o app no meio do treino, marcar um lado pode trocar o que estava digitado no outro.

## UX-FB-63: meta e descanso durante o treino

**Estado:** aceito pelo Henrique.

**Problema.** Descanso, faixa de repetições e número de séries só mudavam no plano. No treino, não havia como.

**Decisão**

- **Três caminhos para a mesma folha:**
  - menu ⋮ do exercício › **Editar meta e descanso**;
  - toque no nome do exercício › **Editar**, ao lado de Meta;
  - **lápis no cartão do descanso**, que abre já no campo do descanso.
- **Vale só para o treino de hoje**, a menos que a pessoa ligue **Mudar também no plano**. A chave aparece quando o exercício ainda está na divisão do plano.
- **Descanso correndo:** passa a durar o novo tempo, contado do mesmo início. Se esse tempo já passou, o descanso termina.
- **Séries:** aumentar cria séries novas; diminuir tira as que faltam fazer. **Séries feitas nunca saem.**
- As outras ocorrências do mesmo exercício no treino não mudam.

## UX-FB-53: volume do plano

**Estado:** aceito pelo Henrique, com o desenho apresentado em 29/12/2026.

- A tela do plano tem duas abas: **Treinos**, a lista de sempre, e **Volume**.
- Volume mostra as **séries por músculo**, com a barra de diretas e indiretas das Estatísticas, em **Grupos** ou **Subgrupos**.
- **Mostrar** troca entre o plano inteiro e uma ou mais divisões ([UX-FB-74](#escolher-mais-de-uma-divisão-ux-fb-74)).
- **Tocar num músculo** abre os exercícios que contam para ele ([UX-FB-75](#de-onde-vêm-as-séries-ux-fb-75)).
- Vale para qualquer plano, ativo ou não, sem depender de treinos feitos, e acompanha cada edição.

**O que estava em aberto no backlog**

| Ponto | Decisão |
| --- | --- |
| Período | Uma volta por todas as divisões. Não é a semana de quem repete ou pula divisões |
| Por divisão | Sim, em Mostrar |
| Contagem | Com indiretas em 0,5, como nas Estatísticas. Escolher outra contagem continua na UX-FB-54 |
| Exercício marcado só no grupo | Aparece em Subgrupos como "sem subgrupo" |

- **No grupo vale a maior participação entre as partes, sem somar.** Por isso os subgrupos não somam o total do grupo.
- **Ordem:** músculos do maior para o menor, com empate alfabético. Exercícios e divisões seguem o plano.

### Escolher mais de uma divisão (UX-FB-74)

**Estado:** pedido do Henrique em 31/12/2026, para a 1.2.1.

- O menu de **Mostrar** tem uma caixa por divisão, com a cor dela, e continua aberto para marcar outras. Os nomes aparecem sem "Só".
- O campo diz o que está valendo, como "Pull e Upper", e o total diz "17 séries em 2 divisões".
- **Plano inteiro** desmarca as divisões. Marcar todas, ou desmarcar a última, dá no mesmo.
- Uma divisão excluída sai da escolha. Com uma só divisão no plano, o campo não aparece.

### De onde vêm as séries (UX-FB-75)

**Estado:** pedido do Henrique em 31/12/2026, para a 1.2.1. **Problema:** a expansão era texto corrido, com o nome, a divisão e uma fórmula na mesma linha.

- **Seta** em cada músculo, para mostrar que ele abre e recolhe.
- **Um bloco por divisão**, com a cor, o nome e o subtotal dela. O subtotal só aparece com dois ou mais exercícios. Mostrando uma divisão só, o nome dela não se repete.
- **Um quadradinho por série do plano.** Cheio quando a série conta inteira; pela metade quando vale 0,5, com "vale 0,5 cada" ao lado. O número à direita é o que o exercício soma.
- **Nome curto** do exercício. As características só entram quando dois da mesma divisão ficariam iguais.
- O leitor de tela ouve uma frase, como "Remada baixa, 3 séries que valem 0,5 cada: 1,5".

A conta não muda.

## Dados

| Parte | Mudança |
| --- | --- |
| Room | Nenhuma. Continua v17 |
| Preferências | `mirror_sides_enabled`, ligada quando ausente |
| Backup | A opção entra na **v17**, da 1.2.0. Arquivos até a v16 importam com ela ligada |
| Histórico | Nada muda em treinos feitos |

## Verificação

Resultados em [Sprints](../projeto/SPRINTS.md#outro-lado-meta-no-treino-e-volume-do-plano). Homologação pendente, com [roteiro](../homologacao/HOMOLOGACAO-1.2.0.md).
