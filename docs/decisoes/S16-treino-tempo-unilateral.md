# S16 — Treino em andamento: reordenação, séries de tempo, unilateral, fim do treino e cor por divisão

Registro: 19/12/2026. Implementação autorizada pelo responsável (plano aprovado) na branch `feature/S16-treino`, a partir do feedback do Rhuan e do Henrique sobre a 0.5.0. Push, PR, merge e release dependem de autorização própria (ver [TAREFAS](../projeto/TAREFAS.md#aprovação-e-integração-de-pull-requests)).

## Motivação

1. Reordenar exercícios durante o treino era instável. No editor de plano o arraste funcionava bem.
2. Séries de tempo eram só um número digitado, sem cronômetro, mostradas em segundos crus ("90/90 s") e sem carga.
3. Não havia exercício unilateral (antecipado da S18).
4. Ao concluir a última série nada acontecia: o descanso começava à toa.
5. As divisões (Push, Pull, Legs…) não tinham identidade visual no mapa de frequência nem no calendário.

## Decisões da 0.6.0

A seção do [patch 0.6.1](#ajustes-da-061-feedback-do-henrique-19122026) atualiza os contratos de cor, unilateral e anotação.

### A — Reordenação
- O estado do editor de plano virou componente compartilhado (`ui/components/ExerciseReorderState`).
- A sessão renderiza os exercícios num único item da lista, igual ao plano. Durante o arraste, os cards recolhem para o cabeçalho ("3/4 séries") e expandem ao soltar. Desde 22/12/2026 os cards não recolhem mais ([reordenação](reordenacao-exercicios.md)).
- Acessibilidade (mover para cima/baixo), háptico, ordem otimista e o protocolo de rascunho continuam os mesmos.

### B — Séries de tempo com cronômetro
- **Modelo:** baseado em instantes, como o descanso.
  - Colunas `sessions.set_timer_set_id`, `set_timer_started_at` e `set_timer_target_seconds`; um cronômetro por treino.
  - `SetTimer` (puro) calcula as fases: preparação 3-2-1 → contagem → (unilateral: troca de 5 s → direita) → tempo extra.
- **Fluxo:**
  - Tocar numa série de tempo pendente inicia o cronômetro e encerra o descanso.
  - **Parar** conclui a série com o tempo real (arredondado; o extra fica no último lado) e inicia o descanso. Na última série, não há descanso.
  - **Cancelar** descarta.
  - Parar ainda na preparação não registra nada.
  - Segurar o tile continua abrindo o editor, que também tem "Iniciar cronômetro".
- **Segundo plano:** o pipeline do descanso foi generalizado com `TimerKind` (`REST` | `SET`): alarme exato na meta, serviço, som/vibração e notificação com a ação **Parar**. A contagem extra continua no app.
- **Apresentação:** durações em `m:ss` na sessão, no editor, no histórico e na meta do plano ("3 × 0:45"). As descrições do TalkBack continuam em segundos.
- **Carga opcional em tempo:** serve de referência ("0:45 · 20 kg") e não entra no volume. Repetições continuam proibidas em tempo.

### C — Unilateral
- **Marcação:** `exercises.is_unilateral`, com snapshot em `session_exercises.is_unilateral`. Personalizados ganham o switch no cadastro; nativos vêm do catálogo versionado (v2). Mudar a marcação vale só para treinos iniciados depois.
- **Registro:**
  - Sem divisão, os valores valem **por lado**.
  - Com divisão "Esq/Dir" (`session_sets.sides_split`), os campos-base são a esquerda e `weight_kg_right`/`reps_right`/`duration_seconds_right` são a direita.
  - A divisão só é aceita em exercício unilateral. Nulo ≠ zero continua valendo em cada lado.
- **Volume (`SetVolume`, fonte única):**
  - bilateral: carga × reps;
  - unilateral: carga × reps × 2;
  - com divisão: esquerda + direita (lado incompleto não contribui);
  - tempo: fora.
  O SQL de `observeHistoryRows` replica a regra, e um teste de paridade compara SQL e Kotlin.
- **Contagem:** a série unilateral conta como 1 série. A carga anotada é a de um lado (halter de 20 kg → 20).
- **Exibição:** meta "3 × 10/lado"; tile "10/8–12" com "20 kg/lado" ou "E10 D8"; histórico "20 kg × 10/lado" ou "E 20 kg × 10 · D 18 kg × 8"; a edição do histórico tem o mesmo controle de lados.
- **Pré-preenchimento:** copia o modo e os valores por lado. Se o exercício deixou de ser unilateral, a divisão é descartada.
- **Nativos:**
  - unilaterais: remada unilateral, rosca alternada, rosca concentrada e agachamento búlgaro;
  - novos: **Prancha** (tempo) e **Prancha lateral** (tempo + unilateral, E → 5 s → D).

### D — Fim do treino
- Ao concluir a última série: sem descanso, som de conclusão, confete e a pergunta "Deseja finalizar o treino agora?".
- **Continuar treinando** deixa um botão compacto "Finalizar treino" no rodapé. Desmarcar uma série ou adicionar outra faz o estado voltar.
- Ao finalizar, a Home mostra um resumo com a duração, as séries, o volume e a variação percentual contra o último treino não parcial da mesma divisão, além de um link para o histórico. Substituído em 26/12/2026 pela [tela de resumo](detalhes-do-exercicio-e-resumo.md#resumo-do-treino).

### E — Cor por divisão
- **Dados:** `workouts.color`, um índice de uma paleta fixa de 8 cores, com nulo = automática (estável pelo nome). O snapshot fica em `sessions.workout_color`, então o histórico mantém a cor.
- **Editor do plano:** bolinha de cor no cabeçalho da divisão, que abre o seletor com 8 cores e "Automática".
- **Mapa de frequência:**
  - a célula usa a cor da divisão principal do dia (maior volume; sem volume, mais séries);
  - o tom tem 4 níveis pelos quartis dos dias treinados do período exibido. Dias só de tempo são comparados entre si pelas séries; um único dia ou valores iguais ficam no nível máximo; parcial fica no nível mínimo com contorno;
  - legenda "menos → mais" e lista das divisões presentes;
  - o TalkBack cita a divisão mais frequente.
- **Calendário do histórico:** usa a mesma cor, com o texto claro ou escuro conforme a luminância.

## Dados e compatibilidade
- **Room v5** (`MIGRATION_4_5`): só `ALTER TABLE ADD COLUMN` com padrões neutros (0/NULL), coberto por teste de preservação.
- **Backup público v4:** as colunas novas usam `since = 4` e padrões; arquivos v2/v3 continuam importáveis.
- **Hash do catálogo nativo versionado:**
  - v1 é o hash legado;
  - v2 inclui o tipo de registro e a marcação unilateral;
  - um arquivo com catálogo mais novo pede atualização do app.
- **`NativeCatalogSync`:** roda na criação, na abertura e após restauração. Insere os nativos ausentes, salvo quando o nome já pertence a um exercício personalizado, e atualiza só a marcação unilateral dos nativos. Nunca muda o tipo de registro de um exercício existente.

## Verificação
Os resultados de automação e do emulador ficam registrados na seção S16 de [SPRINTS](../projeto/SPRINTS.md). A homologação manual é do responsável.

## Ajustes da 0.6.1 (feedback do Henrique, 19/12/2026)

> Desde a [UX-FB-60](regras-de-participacao.md#5-mudar-um-exercício-que-já-tem-treinos), a marcação unilateral só chega aos treinos feitos se a pessoa pedir. A cor continua como abaixo.
- **A cor segue a divisão:** trocar a cor no plano atualiza `sessions.workout_color` de todos os treinos daquela divisão (`source_workout_id`), inclusive o rascunho. Histórico, mapa de frequência e calendário mudam junto. Se a divisão for excluída, os treinos mantêm a última cor.
- **Paleta com 16 cores.** Os índices 0–7 não mudam.
- **Cor automática pela posição da divisão no plano** (1ª, 2ª, 3ª…). Antes era um hash do nome, e divisões diferentes repetiam a cor (no demo, Pull e Legs ficavam iguais). O histórico obtém a posição pela divisão de origem; se ela não existe mais, volta ao nome.
- **Legenda "menos / mais" removida** do mapa. O tom continua indicando a intensidade.
- **Tons do mapa mais fortes:** 45/65/85/100% (antes 35/55/75/100%).
- **Cadastro de exercício:** a chave de unilateral foi trocada por chips "Execução: Bilateral / Unilateral", no padrão de tipo de registro e grupos musculares. A explicação só aparece com Unilateral marcado.
- **"Unilateral" nas listagens:** biblioteca, escolha de exercício e detalhe mostram "Unilateral" discreto ao lado dos grupos musculares.
- **"Unilateral" segue o exercício:** ao editar um exercício, `session_exercises.is_unilateral` de todos os treinos dele (inclusive o rascunho) acompanha a mudança. Volume, histórico e backup refletem o valor atual. Para nativos, a sincronização do catálogo reconcilia os treinos ao abrir o app (idempotente). Valores por lado já gravados são mantidos; nada é apagado.
- **Anotação do exercício no treino:** item "Anotação" no menu ⋮ do exercício durante o treino e botão "Anotação" no modo de edição do histórico. Até 300 caracteres; em branco apaga. Aparece em itálico abaixo da prescrição no treino, no detalhe do histórico e no histórico do exercício (ícone de relógio), onde serve de lembrete no treino seguinte. Cada treino começa sem anotação.
- **Banco v6** (`MIGRATION_5_6`: coluna nula `session_exercises.note`, nenhum dado muda) e **backup v5** (campo `note`; arquivos v2–v4 seguem aceitos, sem anotação). O backup já levava `is_unilateral` em exercícios e treinos desde a v4.

