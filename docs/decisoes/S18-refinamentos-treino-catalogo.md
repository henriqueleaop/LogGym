# S18 — Refinamentos: execução por lado, catálogo por exercício pai e reordenação

Registro: 20/12/2026. Pedido do responsável (Rhuan), implementado na branch `claude/refinamentos-treino-catalogo`, sobre a [S17](S17-melhorias-backlog.md). Não inclui push, PR, merge, mudança de versão ou release (ver [TAREFAS](../projeto/TAREFAS.md#aprovação-e-integração-de-pull-requests)).

Este registro substitui a S17 em quatro pontos: seções por grupo muscular na biblioteca, botão "Descansar entre lados", opções "Ver exercício" e "Editar meta" no menu do plano, e descanso entre lados vazio como valor à parte.

## A — Reordenar na sessão

- Ao soltar, os cards expandem e a lista acompanha o exercício movido, entre a barra superior e o cartão de descanso.
- O destaque é uma moldura tonal com folga em volta do bloco. Dura cerca de 1,6 s, some com transição e não muda a altura.
- Ele só aparece depois que a nova ordem foi **gravada**. Cancelar, soltar no mesmo lugar ou falhar não mostra destaque. Em falha, a tela volta à ordem gravada e avisa.
- Mover pelo leitor de tela também rola, destaca e anuncia a nova posição.

## B — Catálogo por exercício pai

- **Fonte:** o TSV do commit `128ce96`, de Henrique Leão, com 652 variações em 71 famílias. Agora são dois arquivos: [exercises.tsv](../../app/src/main/resources/com/loggym/data/seed/exercises.tsv) (variações) e families.tsv (pais). Detalhes em [catálogo de exercícios](catalogo-exercicios.md).
- **Pai não é executável.** Ele aparece em ordem alfabética, com a quantidade de variações, e só abre ou fecha. Biblioteca, seletor do plano e exercício livre usam a mesma árvore.
- **Grupo principal único por família.** Supino aparece no filtro Peito, não em Tríceps nem em Ombros. Os grupos coadjuvantes continuam nos detalhes. É o grupo que mais vezes vem primeiro nas variações, com três escolhas manuais: Mergulho (tríceps), Pullover (costas) e Levantamento terra (posteriores).
- **Busca** por nome, apelido, pai e etiqueta, sem diferenciar acento e maiúscula, com as palavras em qualquer ordem. O resultado continua dentro do pai.
- **Personalizados** ficam em seção própria. Nenhum é associado a um pai por semelhança de nome.
- **Voltar** recolhe a família aberta antes de sair. Busca, filtro, família e rolagem sobrevivem à troca de aba e à recriação da tela.

## C — Biblioteca

Personalizados mostram lápis e lixeira, com 48 dp e descrição "Editar X" e "Excluir X". Tocar na linha abre os detalhes. Nativos não têm essas ações.

> Substituída na 1.2.0 pela [UX-FB-64](tela-do-exercicio-e-onde.md#ux-fb-64-tela-do-exercício): editar e excluir ficam nos detalhes, abertos pelo toque na linha.

## D — Menu do exercício no plano

- Tocar na linha edita a **meta**. O menu tem Editar exercício, Trocar e Remover.
- "Editar exercício" abre o **cadastro**, que vale para todos os planos. Em nativos fica desabilitado, com a explicação no próprio item.

## E — Meta: descanso entre lados

- Campo "Entre lados (s)", junto ao descanso normal, só em unilaterais. Aceita inteiros de 0 a 600, com erro imediato no campo e Salvar desabilitado.
- **Vazio equivale a zero:** sem descanso entre lados.
- **Tempo:** quem já usava a troca fixa de 5 s vê "5" no campo. Nada muda até editar.

## F — Execução por lado

Cada série unilateral é uma coluna com dois blocos: **E em cima, D embaixo**. Continua sendo uma única série.

| Ação | Resultado |
| --- | --- |
| Confirmar o primeiro lado | Grava só esse lado e inicia o descanso entre lados, se houver |
| Confirmar o segundo lado | Conclui a série uma vez e inicia o descanso normal, exceto na última série do treino |
| Repetir o toque em lado confirmado | Abre a folha daquele lado; nada é contado de novo |
| Desmarcar um lado | Mantém valores e o outro lado; encerra o descanso nascido naquela série |
| Remover a série | Remove os dois lados e encerra o descanso dela |
| Finalizar com um lado só | Avisa; a série incompleta não é registrada |

- **Ordem livre:** é possível começar pelo direito. O primeiro confirmado descansa; o segundo conclui.
- **Carga nas próximas séries** (opção ligada na folha): vai para o mesmo lado das séries pendentes, inclusive zero. O lado oposto só recebe sugestão se estiver sem carga. Lado confirmado, repetições e duração nunca mudam. O toque rápido no bloco não propaga.
- **Volume:** esquerda + direita. Exemplo: 15 kg × 10 + 12 kg × 8 = 246 kg.
- **Tempo:** tocar em E conta esquerda, troca e direita. Parar antes do direito confirma só o esquerdo e inicia o descanso entre lados. Tocar em D, ou com um lado já feito, conta só o que falta.
- **Cartão de descanso:** "Descanso entre lados" ou "Descanso", com Pular. O próximo lado aparece só no bloco destacado e é falado pelo leitor de tela. Enquanto outra série está sendo cronometrada, nenhum descanso começa.
- **Conclusão automática:** confirma só o lado editado.
- **Bilateral:** continua com um bloco por série. Desmarcar uma série bilateral também passa a encerrar o descanso dela.

## G — Ajustes após o primeiro uso

Pedidos do Rhuan em 20/12/2026, depois de usar esta versão.

### Treino

- **Tempo congelado:** ao concluir a última série, o cronômetro para enquanto "Treino completo!" está aberto. "Continuar treinando" ou desmarcar uma série retoma de onde parou.
- **Tempo salvo:** com tudo concluído, a duração no histórico é a do cronômetro. O término gravado passa a ser início + duração, sem passar do horário atual. Por isso, se a tela do treino ficou fechada no meio, o término fica antes do horário real.
- Finalizar com séries pendentes continua gravando o horário atual.
- O botão de adicionar série tem o tamanho dos blocos e começa na mesma linha deles.

### Divisões

- A cor fica à esquerda do nome e só identifica a divisão. Ela não é mais um botão.
- O lápis abre "Editar divisão", com nome e cor. Os dois são gravados ao salvar; cancelar descarta ambos.
- A linha do exercício continua abrindo a meta (seção D).
- **Paleta:** 20 cores em 5 colunas × 4 linhas, por matiz, da esquerda para a direita. As novas são oliva, fúcsia, vinho e grafite.
- As 16 cores anteriores mantêm o número gravado, e a escolha automática continua só entre elas. Nenhuma divisão ou treino existente muda de cor.

## Dados e compatibilidade

- **Room v8** (`MIGRATION_7_8`), três colunas novas e nulas:

| Tabela | Coluna | Uso |
| --- | --- | --- |
| `session_sets` | `confirmed_side` | Único lado confirmado de uma série **pendente** |
| `sessions` | `rest_set_id` | Série que originou o descanso |
| `sessions` | `set_timer_side` | Lado cronometrado sozinho |

- Série concluída vale como os dois lados confirmados, sem preencher nada retroativamente. Histórico e volume não mudam.
- A confirmação, os valores, a propagação e o descanso são gravados em uma única transação.
- **Backup público v7**, com importação de v2 a v7. Versões anteriores do app não abrem arquivos v7. Um arquivo v7 com uma das quatro cores novas também não abre nas primeiras compilações da S18, que nunca foram publicadas.
- Chaves, nomes e assinaturas dos 62 nativos v1/v2 foram preservados. Dos 158 nativos que só existiram na branch da S17, os de chave ou nome igual foram adotados pelo novo catálogo. Os demais viram personalizados se estiverem em uso ou com observação, e somem se não estiverem.

## Limitações

- A classificação e os textos dos nativos tiveram revisão editorial e testes de estrutura, **não revisão de profissional de educação física**.
- Homologação humana com aprovação geral, sem resultado por grupo: [roteiro S18](../homologacao/HOMOLOGACAO-S18.md).

Resultados e matriz V01–V20 no [registro de implementação](../implementacao/S18-IMPLEMENTACAO.md).
