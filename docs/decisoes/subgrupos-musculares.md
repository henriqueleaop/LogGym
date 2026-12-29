# Grupos musculares em dois níveis

UX-FB-34, com plano aprovado pelo Rhuan em 24/12/2026. Usa o Room v12, o [backup v12](treino-planejado.md#backup-v12) e o [catálogo v5](catalogo-e-busca.md). Em 26/12/2026, [mais oito grupos foram divididos](detalhes-do-exercicio-e-resumo.md#subgrupos-novos), com as mesmas regras.

> A lista atual de músculos está na [UX-FB-60](regras-de-participacao.md#2-músculos). As regras de contagem abaixo continuam.

## Regras

| Tema | Regra |
| --- | --- |
| Subgrupos nativos (RF-248) | Costas: Dorsais, Parte superior das costas e Lombar. Ombros: Anterior, Lateral e Posterior. Peito: Superior, Médio e inferior. Trapézio continua à parte |
| Contagem (RF-249) | No grupo vale a **maior** participação entre os subgrupos, e não a soma. Uma remada com Dorsais 1 e Parte superior 0,5 conta 1 série de Costas |
| Marcação | Cada exercício marca o grupo ou seus subgrupos, nunca os dois. Quem marca só o grupo conta nele e aparece como "sem subgrupo" no detalhe |
| Subgrupos próprios (RF-250) | Em "Grupos musculares", o campo "Faz parte de" liga um grupo da pessoa a um nativo ou a outro grupo dela |
| Níveis | São só dois. Quem tem subgrupos não vira subgrupo. Os personalizados existentes continuam no primeiro nível |
| Excluir (RF-252, RF-253) | Sempre possível, mesmo em uso. O aviso mostra antes os subgrupos que saem junto e cada exercício afetado: planos, quantidade de treinos feitos, treino em andamento e como fica a classificação. Arquivar continua como alternativa. Pedidos do Rhuan em 24/12/2026, nos testes das duas primeiras versões, que recusavam a exclusão |
| Pesos ao excluir um subgrupo | O fator passa para o grupo principal quando é maior que o das outras partes dele marcadas no exercício. Se já houver parte com fator igual ou maior, ele só sai. Assim, o total do grupo não muda, e os outros subgrupos também não. É o único caso em que o exercício pode ficar com o grupo e um subgrupo marcados juntos: Redondo 1 e Dorsais 0,4 viram Costas (sem subgrupo) 1 e Dorsais 0,4 |
| Pesos ao excluir um grupo principal | A participação nele e nos subgrupos dele sai, e as dos outros grupos não mudam. Os fatores não somam 1, portanto aumentar os restantes criaria séries que não foram feitas. Sem outra participação, o exercício fica sem grupo |
| Principal do exercício | Se era o excluído, passa para a maior participação restante no mesmo grupo e, na falta dela, para a maior do exercício |
| Alcance e consistência | Vale para cadastro, treino em andamento, histórico e planejado, em uma transação. Na confirmação, os impactos são recalculados: se algo mudou, nada é excluído, e o aviso é refeito |
| Arquivar | Um principal arquivado tira os subgrupos das novas escolhas; quem já usa continua |
| Telas | Grupos principais por padrão. Cadastro, filtro da biblioteca e filtro do histórico mostram os subgrupos depois de tocar no grupo |
| Treinos já feitos | A nova classificação vale para eles também, como na [S21](S21-exercicios-grupos-backup.md). Nativos com grupos editados e personalizados mantêm a escolha da pessoa |
| Totais dos grupos | Não mudam: um teste compara cada variação mantida com a classificação publicada, nos 14 grupos |

Um grupo próprio chamado "Lombar", criado antes, continua com esse nome. Um novo com nome de subgrupo nativo é recusado.

A regra de contagem fica só em `MuscleHierarchy`, usada pelo histórico, pela biblioteca e pelo cadastro.

## Classificação do catálogo

As 181 variações mantidas que usam Costas, Ombros ou Peito. A primeira parte recebe a participação do principal, quando o grupo é o principal do exercício; as demais, 0,5. Falta a revisão por profissional de educação física.

"Ombros (sem subgrupo)" ficou onde o ombro só estabiliza, é usado por inteiro ou o alvo é o manguito rotador: nesses casos nenhuma parte do deltoide é o alvo.

| Família | Partes, da principal para as secundárias | Variações |
| --- | --- | --- |
| Arremesso de bola medicinal | Ombros (sem subgrupo), Peito | todas |
| Barra fixa | Dorsais, Parte superior das costas | todas |
| Bird dog | Lombar | todas |
| Burpee | Médio e inferior | todas |
| Clean | Ombros (sem subgrupo) | todas |
| Corda naval | Ombros (sem subgrupo) | todas |
| Crucifixo | Médio e inferior | as demais |
| Crucifixo | Superior, Médio e inferior | Crucifixo inclinado com halteres, Crossover na polia baixa |
| Crucifixo inverso | Posterior, Parte superior das costas | todas |
| Desenvolvimento | Anterior, Lateral | todas |
| Elevação frontal | Anterior | todas |
| Elevação lateral | Lateral | todas |
| Extensão lombar | Lombar | todas |
| Face pull | Posterior | Face pull na polia |
| Face pull | Posterior, Parte superior das costas | Face pull com elástico |
| Flexão de braços | Médio e inferior, Superior, Anterior | as demais |
| Flexão de braços | Médio e inferior, Anterior | Flexão de braços inclinada |
| Flexão de braços | Superior, Médio e inferior, Anterior | Flexão de braços declinada |
| Flexão vertical | Anterior, Lateral | todas |
| Good morning | Lombar | todas |
| Levantamento terra | Lombar | todas |
| Mergulho | Médio e inferior, Anterior | as demais |
| Mergulho | Médio e inferior | Mergulho no banco |
| Mountain climber | Ombros (sem subgrupo) | todas |
| Muscle-up | Dorsais, Parte superior das costas, Médio e inferior, Anterior | todas |
| Polichinelo | Ombros (sem subgrupo) | todas |
| Prancha | Ombros (sem subgrupo) | todas |
| Pullover | Dorsais, Médio e inferior | as demais |
| Pullover | Médio e inferior, Dorsais | Pullover com halter |
| Pullover | Dorsais | Pulldown com braços estendidos na polia |
| Puxada vertical | Dorsais, Parte superior das costas | todas |
| Remada | Dorsais, Parte superior das costas, Posterior | as demais |
| Remada | Parte superior das costas, Dorsais, Posterior | Remada Pendlay, Remada com halteres no banco inclinado, Remada baixa com pegada aberta na polia, Remada cavalinho com apoio de peito, Remada invertida na barra, Remada invertida na fita de suspensão |
| Remada | Dorsais, Parte superior das costas | Remada curvada com barra, Remada baixa na polia, Remada unilateral com halter |
| Remada | Parte superior das costas, Dorsais | Remada cavalinho |
| Remada alta para ombros | Lateral | todas |
| Remo ergométrico | Dorsais, Parte superior das costas | todas |
| Rotação de ombro | Ombros (sem subgrupo). *Desde a UX-FB-56, [Manguito rotador](musculos-e-series-diretas.md)* | todas |
| Supino | Médio e inferior, Superior, Anterior | as demais |
| Supino | Superior, Médio e inferior, Anterior | Supino inclinado com barra, Supino inclinado com halteres, Supino inclinado na máquina, Supino inclinado no Smith, Supino inclinado unilateral com halter |
| Supino | Médio e inferior, Anterior | Supino declinado com halteres, Supino declinado na máquina, Supino declinado no Smith |
| Supino | Médio e inferior | Supino declinado com barra |
| Swing | Lombar | todas |
| Thruster | Anterior | todas |
| Turkish get-up | Ombros (sem subgrupo) | todas |
