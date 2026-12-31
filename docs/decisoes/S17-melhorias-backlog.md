# S17 — Melhorias do backlog: variações, catálogo, troca de exercício, filtros e evolução

Registro: 19/12/2026. Plano aprovado pelo responsável (Rhuan) e implementado na branch `feat/melhorias-backlog`, sobre a 0.6.1. A aprovação do plano não inclui push, PR, merge, mudança de versão ou release (ver [TAREFAS](../projeto/TAREFAS.md#aprovação-e-integração-de-pull-requests)).

> Biblioteca por grupo, botão de descanso entre lados e menu do plano foram substituídos pela [S18](S18-refinamentos-treino-catalogo.md). O texto abaixo preserva a entrega original.

## Decisões do responsável

- **Fora do escopo:** RF-135 (fotos), RF-136 (distância) e RF-139 (kg/lb) continuam no [backlog](../produto/BACKLOG-UX.md).
- **Volume:** dois halteres, execução alternada e unilateral contam × 2, sem acumular. Vale também para treinos já feitos.
- **Catálogo:** cerca de 200 exercícios nativos, agrupados por grupo muscular.
- **Descanso entre lados:** opcional, configurado por exercício do plano.

## A — Frequência (UX-FB-10, 11 e 12)

- A média semanal divide pelas semanas completas desde a semana do primeiro treino, no máximo 4. Antes da primeira semana completa, mostra os dias treinados na semana atual.
- O mapa usa a cor cheia da divisão. Os quatro tons por carga da S16 saíram. O registro parcial mantém cor suave e contorno.
- Todas as células têm o mesmo lado, em pixels inteiros. O desalinhamento vinha provavelmente do arredondamento por coluna; isso foi deduzido do código, pois não houve captura do aparelho em que ele aparece.
- Tocar em um dia treinado do mapa abre o Histórico nesse dia.

## B — Exercícios (UX-FB-13, 14, 16, 19 e 20)

- **Equipamento:** barra, dois halteres, um halter, máquina, polia ou não informado. "Um halter" existe porque pullover e goblet não devem dobrar.
- **Execução:** bilateral, unilateral ou alternada, mutuamente exclusivas.
- **Revisão da S1-04:** a decisão 1.6 ("sem campo de equipamento") deixa de valer. A convenção de nomes e a carga de um halter/lado continuam.
- **Volume:** `SetVolume` é a fonte única e `SET_VOLUME_SQL` a replica, com teste de paridade.

| Caso | Volume da série |
| --- | --- |
| Barra, um halter, máquina, polia ou não informado, bilateral | carga × repetições |
| Dois halteres, alternada ou unilateral | carga × repetições × 2 (nunca × 4) |
| Registro dividido Esq/Dir | esquerda + direita |
| Tempo | não entra |

> Na 0.8.1, "Duas polias" também conta × 2 ([regra](duas-polias.md)).

- **Retroatividade:** as marcações acompanham o exercício nos treinos já feitos, como a unilateral desde a 0.6.1. O volume histórico de exercícios com dois halteres e alternados aumenta. Cargas e repetições gravadas não mudam. Desde a [UX-FB-60](regras-de-participacao.md#5-mudar-um-exercício-que-já-tem-treinos), o app pergunta antes.
- **Personalizados** existentes ficam sem equipamento e mantêm o volume atual até serem editados.
- **Catálogo v3:** 220 nativos, com grupo principal, equipamento e descrição. Chaves e hashes v1/v2 não mudaram. Um nome já usado por exercício personalizado continua prevalecendo.
- **Lista e seletor** têm seções pelo grupo principal, com cabeçalho fixo, e filtros em ordem alfabética. O grupo principal aparece primeiro na descrição do exercício.
- **Edição** usa a mesma tela do cadastro e confirma a saída com alterações não salvas. No plano, o menu oferece editar a meta, editar o exercício e trocar. Nativos seguem não editáveis (RF-18).
- **Pré-preenchimento por exercício:** seguir a preferência geral, sempre ou nunca, inclusive em nativos.

## C — Trocar exercício (UX-FB-17)

- **No plano:** mesma posição. A meta é mantida se o tipo de registro for igual; entre carga e tempo, pede nova meta. Com treino em andamento, oferece aplicar também a ele.
- **No treino em andamento:** não altera o plano. As séries concluídas ficam no exercício original. As pendentes saem, e o novo entra logo abaixo com as séries restantes, no mínimo uma.
- **Em treino concluído:** corrige a identidade e mantém as séries, só entre exercícios do mesmo tipo.

## D — Treino em andamento (UX-FB-15 e 18)

- Depois de reordenar, a lista rola até o exercício movido e o destaca por cerca de 2 s.
- **Descanso entre lados:** de 0 a 600 s, só em unilaterais.
  - Em exercícios de tempo, substitui a troca de 5 s. Sem valor, continuam 5 s; zero passa direto ao outro lado.
  - Em carga e repetições, aparece o botão "Descansar entre lados". Ele não conclui a série.
- **Correções:** editar só o lado direito agora é salvo, adicionar série copia os dois lados e a contagem de séries incompletas considera o lado direito.

## E — Histórico e evolução (UX-FB-08, UX-FB-09 e limites da S15)

- **Filtros combináveis:** período, grupo, exercício e divisão. O resultado mostra séries, treinos e volume, e a lista separada por mês.
  - O grupo considera apenas o **grupo principal**: supino não conta como série de tríceps.
  - A semana vai de segunda a domingo. Uma série unilateral conta como uma. Tempo conta série, não volume.
  - Parciais ficam fora por padrão. A tela informa quantos ficaram ocultos e permite incluí-los.
- **Evolução por exercício:** maior carga, volume ou maior duração por treino, em 3 meses, 6 meses, 1 ano ou tudo. Parciais ficam fora.
- **Edição de treino concluído:** adicionar, trocar e reordenar exercícios.
- **Desfazer exclusão:** vale enquanto o aviso está visível. A cópia fica só em memória; sair da tela ou fechar o app torna a exclusão definitiva.

## Compactação dos cards (backlog S4–S7)

Reavaliada nas capturas desta entrega, em tema claro e escuro. Com os redesenhos da S7 e da S11, não há excesso evidente que justifique nova mudança. Item encerrado sem alteração.

## Dados e compatibilidade

- **Room v7** (`MIGRATION_6_7`): só colunas novas, com padrões neutros.

| Tabela | Colunas |
| --- | --- |
| `exercises` | `equipment`, `is_alternating`, `primary_group`, `prefill_override` |
| `session_exercises` | `equipment`, `is_alternating`, `side_rest_seconds` |
| `workout_exercises` | `side_rest_seconds` |
| `sessions` | `set_timer_switch_seconds`, `rest_between_sides` |

- **Backup público v6**, com importação de v2 a v6. Versões anteriores do app não abrem arquivos v6.

## Limitações

- Nomes, descrições, grupos e equipamentos dos 158 nativos novos **precisam de revisão humana** por alguém com conhecimento técnico.
- Homologação humana com aprovação geral, sem resultado por grupo: [roteiro S17](../homologacao/HOMOLOGACAO-S17.md).

Resultados de verificação em [SPRINTS](../projeto/SPRINTS.md#sprint-17--melhorias-do-backlog).
