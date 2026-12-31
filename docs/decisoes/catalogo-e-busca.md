# Limpeza do catálogo e nova busca

UX-FB-33, com plano e lista de retirada aprovados pelo Rhuan em 24/12/2026. Catálogo nativo v5, substituído pela v6 dos [exercícios pai](exercicios-pai-e-variacoes.md): a lista e o agrupamento abaixo mudaram; a regra de relevância continua. Estrutura dos arquivos em [catálogo de exercícios](catalogo-exercicios.md).

## Biblioteca

A biblioteca passa de 652 para 421 variações, em 65 famílias: 418 mantidas e 3 novas.

| Tema | Regra |
| --- | --- |
| Critério de corte | Sai o que é pouco comum em academia convencional, exige material raro ou só muda um detalhe de técnica. Fica o que muda ângulo, equipamento, pegada relevante ou evolução de carga |
| Protegidos | Os 62 dos catálogos v1 e v2, os usados nos planos prontos e os 44 com uso real nos dois backups analisados |
| Retirado em uso (RF-246) | Continua normal onde houver plano, treino, treino planejado, observação, edição ou preenchimento próprio. Sem nenhum uso, sai do banco na abertura do app |
| Identidade | A chave continua no catálogo, marcada como retirada. Planos, treinos e backups antigos seguem ligados ao mesmo exercício. Nenhum histórico é unido |
| Personalizados e editados | Não mudam. O nome editado prevalece, e treinos feitos mantêm o nome registrado |

**Nomes completados**, porque omitiam o equipamento:

| Antes | Agora |
| --- | --- |
| Elevação lateral, Elevação frontal, Rosca martelo | … com halteres |
| Stiff, Levantamento terra, Levantamento terra romeno | … com barra |
| Tríceps francês | Tríceps francês com halter |
| Panturrilha em pé, Panturrilha sentado | Panturrilha em pé na máquina, Panturrilha sentada na máquina |
| Remada alta (e unilateral) na máquina para costas | Remada alta (e unilateral) na máquina |

**Novos:** Panturrilha no leg press horizontal, Panturrilha unilateral no leg press horizontal e Rosca martelo Scott unilateral com halter. Eram personalizados sem equivalente nativo.

## Busca (RF-247)

Vale na biblioteca, no plano, no treino e no histórico. A regra fica em `ExerciseSearch`.

1. Ignora acentos, maiúsculas, hífens, plural, gênero e palavras de ligação. "Deadbug", "dead-bug" e "Dead Bug" são iguais.
2. Compara pelo começo das palavras, nunca pelo meio. Todos os termos precisam bater, em qualquer ordem.
3. Ordena: nome ou apelido exato; começo do nome; todos os termos no nome; todos em um apelido; combinação com família, equipamento, posição e pegada. No empate, os exercícios do catálogo original vêm antes.
4. Equivalentes em português e inglês só de equipamento e execução, em uma lista curta e revisada.
5. Só quando não há nenhum resultado, aceita um erro de digitação em palavras com 5 letras ou mais.

Os resultados seguem agrupados por família, com a mais compatível primeiro. Sem pesquisa, a ordem alfabética não muda.

**Apelidos.** Saíram traduções literais e descrições genéricas, como "Inseto morto", "Exercício concha" e "Bom dia". Entraram nomes usados na academia, como puxada alta, cross, voador, búlgaro, high row e barra T. Etiquetas internas, como "repetições" e "bilateral", deixaram de ser pesquisáveis.

## Compatibilidade

`exercises.tsv` guarda o nome e os grupos já publicados ao lado dos novos. As assinaturas v1 a v4 continuam idênticas, e um backup antigo é conferido pela regra da época dele. Depois de restaurar, os nativos são alinhados à v5.

## O que substitui

- [S18](S18-refinamentos-treino-catalogo.md): a busca por etiqueta e a biblioteca com 652 variações.
- O [UX-FB-30](../produto/BACKLOG-UX.md) continuava em aberto; esta entrega não muda a tela de prescrição.

## Variações retiradas

São 234. A revisão por profissional de educação física continua pendente.

**Famílias inteiras (22):** Snatch (7), Jerk (5), Clean and jerk (3), Front e back lever (3), Planche (2) e Parada de mãos (2).

- **Supino:** no chão (barra, halteres, unilateral); unilateral em pé na polia; em pé com elástico; com kettlebells; com pausa; alternado reto e inclinado
- **Crucifixo e flexão:** crucifixo em pé com elástico; flexão arqueiro, unilateral, pliométrica, nas argolas, com déficit, em parada de mãos
- **Mergulho e pullover:** mergulho nas argolas e com tronco vertical; pullover com elástico e deitado na polia
- **Puxada e barra fixa:** puxada alternada na máquina e unilateral com elástico; barra fixa supinada com carga, nas argolas, arqueiro e escapular; muscle-up nas argolas
- **Remada:** curvada alternada; unilateral no banco inclinado; com barra no banco elevado; em pé na polia (bilateral e unilateral); alternada na máquina; Meadows; invertida nas argolas; unilateral com elástico e com kettlebell; Renegade row
- **Encolhimento:** barra atrás do corpo; unilateral; trap bar; halteres no banco inclinado
- **Ombros:** Arnold unilateral; desenvolvimento na polia (bilateral e unilateral), landmine semiajoelhado, unilateral com kettlebell; Z press; elevação lateral deitada; face pull ajoelhado e sentado; remada alta no Smith e com elástico; rotação cubana
- **Bíceps:** polia com barra W; martelo inclinada; Scott na polia; spider com barra W; drag; Zottman; unilateral com elástico
- **Tríceps:** unilateral supinado na polia; testa unilateral; testa no banco inclinado; francês com elástico
- **Antebraço e pegada:** rosca de punho na polia e atrás do corpo; extensão de punhos na polia; pinça com anilha; dead hang unilateral e com toalha
- **Agachamento:** high bar; low bar; frontal no Smith, com halteres e com kettlebells; sumô no Smith; landmine; polia baixa; elástico; com pausa; Zercher; acima da cabeça; safety bar; Shrimp; cossaco com halter
- **Afundo e subida no banco:** afundo reverso com barra; búlgaro na polia; pé da frente elevado; alternado com salto; subida com barra, no Smith, alternada e lateral; descida controlada
- **Leg press e joelhos:** leg press vertical (bilateral e unilateral); extensora alternada; extensão terminal com elástico; Reverse Nordic; mesa e cadeira flexora alternadas; flexão unilateral na bola; discos deslizantes (2); glute-ham raise
- **Terra e good morning:** terra com déficit, pausa e kettlebell; romeno com elástico, unilateral com kettlebell, unilateral na polia e base escalonada; good morning com safety bar, elástico e sentado
- **Lombar e glúteos:** extensão no GHD e na bola; hiperextensão reversa; Superman isométrico; elevação pélvica unilateral com halter, com elástico e base escalonada; ponte com halter e isométrica; frog pump com halter; quatro apoios com elástico; extensão com perna estendida no solo
- **Quadril:** monster walk; clamshell e quatro apoios com miniband; adução com elástico e com bola; Copenhagen com joelho apoiado e dinâmica; flexão com elástico; perna estendida unilateral; marcha com elástico
- **Panturrilha e tibial:** em pé com barra; unilateral com peso corporal; flexão plantar com elástico; dorsiflexão com elástico; tibial com halter
- **Abdominal e pernas:** em pé na polia; crunch com elástico; borboleta; GHD; tuck-up; Dragon flag
- **Prancha:** bola suíça; lateral com braço estendido e com halter; arraste de halter; body saw; RKC; reversa; círculos na bola
- **Dead bug, bird dog e Pallof:** ficam Dead bug, Dead bug com halter, Bird dog, Pallof na polia e com elástico; saem as outras 12
- **Rotação e antiextensão:** rotação diagonal com elástico e com bola medicinal; rotação de pernas na barra; roda em pé; rollout com barra, bola e fita; hollow rock; L-sit na barra
- **Transporte e kettlebell:** farmer's walk com trap bar; suitcase com kettlebell; front rack (2); acima da cabeça (2); saco abraçado; swing americano, unilateral e alternado; Turkish get-up com halter
- **Clean e thruster:** ficam Clean com barra, Thruster com barra e com halteres; saem as outras 8
- **Condicionamento:** salto unilateral na caixa, horizontal, em profundidade, pogo e patinador; burpee com caixa e sobre a barra; mountain climber com discos; double under; corda naval com batidas e ondas laterais; trenó para frente e puxado com corda; arremesso de bola à frente e rotacional
