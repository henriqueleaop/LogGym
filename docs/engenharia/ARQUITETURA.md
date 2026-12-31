# Arquitetura e contratos de dados

Referência do código 1.2.1, que inclui a [S21](../decisoes/S21-exercicios-grupos-backup.md), a [S17](../decisoes/S17-melhorias-backlog.md), a [S18](../decisoes/S18-refinamentos-treino-catalogo.md), a [S19](../decisoes/S19-backup-automatico.md), a [S20](../decisoes/S20-anotacoes-cores-divisoes.md) e as [duas polias](../decisoes/duas-polias.md). A [especificação funcional](../produto/ESPECIFICACAO-FUNCIONAL.md) preserva os requisitos originais e [as decisões](../decisoes/) registram suas evoluções.

## Camadas

O projeto usa Clean Architecture simplificada e MVVM na apresentação.

~~~text
Compose → ViewModel → Repository (domain) → RepositoryImpl (data) → DAO → Room
                    ↘ domain/logic
~~~

- `ui` observa `Flow`/`StateFlow`, navega por rotas tipadas e delega operações ao ViewModel.
- `domain` reúne modelos, contratos, regras puras de cálculo e validação, incluindo PersistenceCoordinator.
- `data` implementa repositórios, persistência, backup, preferências e integração com os serviços de descanso.
- `di` fornece dependências com Hilt, incluindo Clock para cálculos de horário e ZoneId para o agrupamento em dias locais.

A UI delega o acesso aos dados aos ViewModels e aos contratos de repositórios.

| Pacote em app/src/main/java/com/loggym | Responsabilidade |
| --- | --- |
| domain/model, domain/logic | Modelos e regras de prescrição, séries, tempo, volume e estatísticas |
| domain/repository, domain/backup, domain/rest | Contratos dos repositórios, coordenação de persistência e temporizadores |
| data/local | Room, DAOs, entidades, relações, migrações e sincronização do catálogo nativo |
| data/seed, data/mapper | Catálogo de exercícios, templates e transformação de entidades |
| data/repository, data/preferences | Repositórios, DataStore de preferências e de tempo do rascunho |
| data/backup, data/rest | Formato, validação, restauração, alarmes, serviço e som |
| domain/backup/auto, data/backup/auto | Regras, configuração local, destinos SAF, gravação segura e agendamento do backup automático |
| ui/navigation, ui/theme, ui/components | Destinos tipados, identidade visual e componentes comuns |
| ui/onboarding, ui/home, ui/plans, ui/exercises | Primeiro acesso, plano ativo, prescrições e biblioteca |
| ui/session, ui/history, ui/statistics, ui/settings | Execução, histórico, métricas, preferências e backup |

Origem do código em [app/src/main/java/com/loggym](../../app/src/main/java/com/loggym/).

## Modelo de dados

| Conceito | Entidade | Papel |
| --- | --- | --- |
| Exercise | exercises | Definição reutilizável do movimento |
| WorkoutExercise | workout_exercises | Prescrição de um exercício numa divisão |
| SessionExercise / SessionSet | session_exercises / session_sets | Snapshot da ocorrência e valores registrados na execução |

~~~text
plans ─1:N─ workouts ─1:N─ workout_exercises ─N:1─ exercises
  (CASCADE)            (CASCADE)                 (CASCADE)

sessions ─1:N─ session_exercises ─1:N─ session_sets
         (CASCADE)                (CASCADE)
   │                     │
   └ source_plan_id,     └ exercise_id  (referências fracas, sem FK)
     source_workout_id
~~~

[Entidades Room](../../app/src/main/java/com/loggym/data/local/entity/), [DAOs](../../app/src/main/java/com/loggym/data/local/dao/) e [modelo de domínio](../../app/src/main/java/com/loggym/domain/model/).

### Identidade, snapshots e ciclo de vida

- RF-61/62 e RF-123–129: nome do plano, divisão e exercício, grupo muscular, tipo de registro e prescrição são copiados quando a sessão se inicia. Renomear ou excluir as origens preserva o histórico e os IDs fracos.
- Alterações na divisão com rascunho ativo podem ser aplicadas ao treino atual por confirmação explícita (UX-FB-05). Há ainda exercícios livres na sessão (UX-FB-04).
- Desde 0.6.1, a cor da divisão propaga-se para as ocorrências anteriores e para o rascunho. Unilateral, alternada e equipamento também se propagavam; desde a [UX-FB-60](../decisoes/regras-de-participacao.md#5-mudar-um-exercício-que-já-tem-treinos), chegam só ao rascunho, e a pessoa decide sobre os treinos feitos. Os nomes e valores efetivamente registrados permanecem preservados. Consulte o [patch da S16](../decisoes/S16-treino-tempo-unilateral.md#ajustes-da-061-feedback-do-henrique-19122026).
- Um único plano ativo e um único rascunho são garantidos pelos repositórios dentro das transações.
- `sessions.status` vale `DRAFT` ou `COMPLETED`. Finalizar remove séries não concluídas e exercícios sem séries e atualiza o status atomicamente. Descartar remove o rascunho.
- Desde a S15, sessões concluídas permitem editar horários, editar/adicionar/remover séries, alternar o registro parcial e excluir o treino. A S16 acrescentou anotação por exercício no patch 0.6.1. A S17 acrescentou incluir, trocar e reordenar exercícios e desfazer a exclusão, com a cópia só em memória. As operações respeitam os filtros por status e o coordenador. [Decisão S15](../decisoes/S15-historico.md).
- Templates criam cópias locais de planos, com referência a `native_key` estável. O catálogo nativo v12 oferece 38 exercícios pai com 328 variações comuns, lidos de arquivos TSV. Uma variação só ocupa linha em `exercises` quando é usada ou salva ([regra](../decisoes/exercicios-pai-e-variacoes.md)). NativeCatalogSync alinha os nativos a ele na criação, abertura e restauração do banco, de forma idempotente, menos nos campos alterados pelo usuário (`exercises.overrides`, S21) e em um nome já usado por outro exercício.

### Características da variação

- `VariationTraits` guarda o que se combina com o tipo: 28 características, como pegada, cotovelo, apoio, pés e altura da polia, no máximo uma opção de cada. Faz parte da identidade da variação, e o ausente é "não informado". [Decisão](../decisoes/caracteristicas-da-variacao.md).
- `MuscleRules.suggest` calcula a participação pelo exercício, tipo, equipamento e características, com `muscle_rules.tsv`. Gera o catálogo e a sugestão de combinações novas; o que a pessoa ajustou não muda. [Decisão](../decisoes/regras-de-participacao.md).
- `Exercise.title` é o título curto do que o app nomeou, calculado ao ler o banco; o nome digitado e o nome gravado no histórico não mudam.
- `NativeExercises.separateTraits` converte os tipos antigos, com a mesma regra na migração, na sincronização e na importação.

### Treino planejado e busca

- `session_planned_exercises` guarda o que a divisão previa ao iniciar o treino e não muda depois. `session_exercises.planned_id` e `session_sets.completed_at` completam o registro; nulo quer dizer sem dado. [Decisão](../decisoes/treino-planejado.md).
- `ExerciseSearch`, no domínio, é a única busca de exercícios do app. A lista já sai em ordem de relevância. [Decisão](../decisoes/catalogo-e-busca.md).

### Estatísticas

- `StatisticsSource` reúne o que as telas leem. As regras são funções puras no domínio: `MuscleStatistics`, `ExerciseRecords` e `PlanAdherence`, todas a partir de `PerformedExercise` (séries concluídas de treinos concluídos). [Decisão](../decisoes/estatisticas.md).
- Só a aba aberta é calculada, em `Dispatchers.Default`. Nenhum resultado é gravado: uma correção no histórico ou na classificação muda os números na hora.
- "Ver treinos" abre `MuscleHistoryRoute` por cima do músculo: é a mesma `HistoryScreen`, com estado próprio, e o grupo e o período vêm da rota. `ExerciseHistoryRoute` faz o mesmo com o histórico de um exercício.
- Ao voltar para uma lista, o ViewModel mantém o último resultado enquanto refaz a conta. Passar por "carregando" encurtaria a lista e perderia a rolagem.

- `PerformedExercise.origin` leva o plano e a divisão gravados no treino. `TrainingOrigins` filtra pela identidade, nunca pelo plano atual ou só pelo nome.
- `VariationStore` é o único ponto que encontra ou cria uma variação, na transação do plano ou do treino que a usa, e garante uma linha por combinação. A escolha guiada fica em `ExercisePicker`, comum ao plano, ao treino e ao histórico. [Decisão](../decisoes/exercicios-pai-e-variacoes.md).
- `PlanVersionRecorder` grava uma versão do plano ativo na transação que muda exercícios ou séries dele. Toda escrita nova em planos precisa passar por ele. `PlanTargets` calcula a meta de um período a partir das versões. [Decisão](../decisoes/versoes-do-plano.md).
- Uma explicação fixa vai em `InfoTip`, e o valor tocado de um gráfico, em `ChartCallout`. [Decisão](../decisoes/estatisticas-interacao-e-dialogos.md).

### Janelas

- Toda janela usa `LogGymDialog` e `DialogAction`; só o seletor de datas e "Tudo feito" têm arranjo próprio. Não use `AlertDialog` direto em uma tela.
- Toda folha inferior usa `LogGymSheet`, e toda linha de Configurações e do cadastro de exercício, os componentes de `FormRows`. [Decisão](../decisoes/configuracoes-e-janelas.md).

### Datas

- Toda escolha de data passa por `DateRangeDialog` ou `SingleDateDialog`, e todo campo de filtro de data, por `DateFilterChip`. Não use o seletor do Material direto em uma tela. [Decisão](../decisoes/seletor-de-datas.md).

### Grupos musculares e participação (S21)

- `MuscleHierarchy` reúne os dois níveis de grupos e a regra de contagem: no grupo vale a maior participação entre os subgrupos. [Decisão](../decisoes/subgrupos-musculares.md).
- `MuscleGroupId` é uma chave nativa (`MuscleGroup`) ou personalizada (`custom:<uuid>`, tabela `custom_muscle_groups`). `MuscleParticipations` reúne grupos, fatores em centésimos e o principal; a coluna `muscle_groups` guarda `back=100,biceps=50`.
- O histórico lê a classificação atual do exercício. A cópia em `session_exercises` só vale quando o exercício não existe mais e é atualizada na exclusão de um personalizado.
- `session_exercises` guarda a participação do dia do treino, usada só em Estatísticas quando a pessoa escolhe essa opção (`MuscleClassification`).
- `MuscleGroup.legacy` reúne as chaves que saíram das escolhas e continuam em dados antigos. `MuscleView` junta músculos por função e não soma com os grupos.
- O fator é aplicado em `HistoryFilter` e em `MuscleStatistics`, sobre séries e volume já calculados, e um teste confere que os dois dão o mesmo total em todos os grupos. Não há fórmula de fator em SQL.
- Os rótulos vêm de `LocalMuscleGroups`, alimentado na raiz do app. Excluir um grupo reclassifica quem o usa, no cadastro, nos treinos e no planejado, com a regra de `MuscleHierarchy.without`. `MuscleGroupRepository` só exclui se os impactos confirmados ainda forem os atuais, na mesma transação.

### Séries, pré-preenchimento e volume

- Valores ausentes (null) e zero têm significados diferentes. Exercícios de carga/repetições e de tempo têm validações próprias.
- O pré-preenchimento usa o treino concluído mais recente com o mesmo `exercise_id` e tipo de registro, por posição de série. Séries excedentes são ignoradas e posições faltantes começam vazias.
- `SetVolume` é a fonte Kotlin da regra de volume; a consulta agregada do histórico replica o cálculo. Regra geral: carga × repetições. Dois halteres, duas polias, alternada ou unilateral: × 2, sem acumular, ou soma de esquerda e direita quando os lados são registrados separadamente. Cada série unilateral conta como uma série. Exercícios por tempo podem ter carga de referência e ficam fora do volume.
- `LoadMode` diz o que o número da carga representa: total, um lado, ajuda da máquina ou sem quilos. Vazio mantém a regra geral. Ajuda e sem quilos ficam fora do volume. Sem quilos fica fora também dos recordes; na ajuda, menos é mais difícil, e toda comparação de carga usa `LoadMode.effort` (UX-FB-73), com a mesma regra em SQL em `getExerciseProgress`. O treino concluído guarda o modo, o equipamento e a execução do dia; só mudam se a pessoa pedir para recalcular.
- Registro parcial conta presença e é excluído da duração média e das comparações de treino completo. As séries realmente registradas continuam utilizáveis no pré-preenchimento.

### Tempo e recuperação

- O descanso usa `rest_started_at`/`rest_ends_at` e `RestTimer`; a tela e a notificação derivam a contagem do mesmo instante final. A série final não inicia descanso.
- SetTimer calcula preparação, contagem, troca de lado quando aplicável e tempo extra. As colunas `set_timer_*` guardam o estado temporal necessário à reconstrução.
- RestTimerCoordinator coordena o acompanhamento de descanso e série (TimerKind), com RestTimerService, RestTimerAlarmReceiver e RestNotificationBridge. A notificação depende da permissão do Android; o agendamento usa alarme exato quando disponível e alternativa quando indisponível. A integração cobre segundo plano e tela bloqueada. Encerrar pela lista de recentes cancela o acompanhamento.
- O cronômetro de duração ativa do treino é mantido em DataStore dedicado (`draft_session_timer`). Ele pausa ao navegar para fora da execução dentro do app e continua em segundo plano ou com tela bloqueada.
- Campos editados durante a sessão usam debounce de 500 ms; uma interrupção antes do commit pode perder a última digitação. Veja o [roteiro de recuperação](../homologacao/HOMOLOGACAO-S2-RECUPERACAO.md).

## Persistência e backup

| Marco | Room | Backup público | Mudança |
| --- | --- | --- | --- |
| S2 | v2 | — | Execução e snapshots |
| S5 | v3 | v1 | Journal de restauração |
| S6–S14 | v3 | v2 | Preferência de conclusão automática e formato público vigente à época |
| S15 | v4 | v3 | Registro parcial |
| S16 / 0.6.0 | v5 | v4 | Tempo, unilateral e cor por divisão |
| 0.6.1 | v6 | v5 | Anotação da ocorrência do exercício |
| S17 / 0.7.0 | v7 | v6 | Equipamento, alternada, grupo principal, pré-preenchimento por exercício e descanso entre lados |
| S18 / 0.7.0 | v8 | v7 | Lado confirmado da série pendente e origem do descanso |
| S19 / 0.8.0 | v9 | v8 | Contadores de alteração para o backup automático; som do descanso no backup |
| S20 / 0.8.1 | v10 | v9 | Cor da divisão e do treino em RGB, convertida da paleta antiga e da automática; equipamento "duas polias" (catálogo v4) |
| S21 / 0.9.0 | v11 | v10 | Grupos musculares personalizados, participação por grupo e campos alterados dos nativos |
| 0.9.2 (só em testes) | v11 | v11 | Dia de início da semana nas preferências; ausente nos arquivos anteriores, vale segunda-feira |
| 0.9.2 | v12 | v12 | Treino planejado, hora da série e grupo principal de um personalizado; ausentes nos arquivos anteriores |
| Antes da 1.0.0 (só em testes) | v13 | v13 | Versões do plano, os sete dias de início da semana e ordem dos treinos; arquivos anteriores começam com uma versão do plano ativo |
| Antes da 1.0.0 (só em testes) | v14 | v14 | Exercícios pai e variações, catálogo v6; o arquivo leva só os exercícios gravados |
| 1.0.0 | v15 | v15 | Observação do exercício pai (`exercise_base_notes`), detalhes da máquina e catálogo v8, com mais subgrupos e só exercícios de força |
| 1.1.0 | v16 | v16 | Características da variação (`exercises.traits`) e catálogo v11, com a [participação muscular revista](../decisoes/participacao-muscular.md) |
| 1.2.0 | v17 | v17 | Jeito de anotar a carga (`load_mode`) e catálogo v12, com [músculos separados](../decisoes/musculos-e-series-diretas.md) e [regras de participação](../decisoes/regras-de-participacao.md); no backup, também a participação usada nas Estatísticas e [Repetir no outro lado](../decisoes/lado-meta-e-volume-do-plano.md) |

- [Banco](../../app/src/main/java/com/loggym/data/local/LogGymDatabase.kt), [migrações](../../app/src/main/java/com/loggym/data/local/Migrations.kt) e [esquemas exportados](../../app/schemas/com.loggym.data.local.LogGymDatabase/) cobrem a sequência 1→17, sem fallback destrutivo.
- [BackupFormat](../../app/src/main/java/com/loggym/data/backup/BackupFormat.kt) exporta formato v17 e importa v2–v17 (cores de v2–v8 convertidas por `LegacyWorkoutColorConversion` e grupos de v2–v9 por `LegacyMuscleGroupConversion`, as mesmas regras das migrações 9→10 e 10→11; exercícios de v2–v13 por `ExerciseBaseConversion`, a mesma regra da 13→14; a lista de tabelas depende da versão); [BackupColumns](../../app/src/main/java/com/loggym/data/backup/BackupColumns.kt) declara colunas e defaults compatíveis. O v1 público é incompatível; a recuperação privada do undo legado continua prevista.
- Backup completo inclui histórico e rascunho. Backup sem histórico omite todas as sessões. Restaurar substitui integralmente os dados após validação, resumo e confirmação.
- O arquivo JSONL é legível, sem criptografia. SHA-256 detecta corrupção; limites de 64 MiB por arquivo, 1 MiB por registro e 500 mil registros.
- O [protocolo S5](../decisoes/S5-backup.md) continua sendo a base de coordenação: participantes e flush aguardável, geração, staging, journal e undo durável. Room e DataStore são armazenamentos distintos; respeitar o protocolo nas operações que coordenam os dois.

### Backup automático (S19)

- **Alteração:** gatilhos SQLite contam, na mesma transação, cada mudança nas colunas exportadas (`backup_revision`). Preferências entram como assinatura. Pendente é sempre o atual diferente do publicado.
- **Captura:** o automático lê sem transação nem mutex global e confere a revisão antes e depois; leitura com mudança no meio é descartada. O manual segue o protocolo S5.
- **Gravação:** `AutoBackupPublisher` grava em pasta (temporário, conferência, promoção e retenção) ou em arquivo único (regravação conferida, com cópia íntegra local para reparo). A revisão registrada é a do arquivo.
- **Agendamento:** `AutoBackupManager` observa dados e configuração e agenda trabalhos únicos ou periódicos no WorkManager, com reconciliação a cada 6 h. A época invalida trabalhos antigos.
- **Tipo do arquivo (S21):** `BackupFileFormat` define extensão e MIME. Trocar o tipo aumenta a época e marca uma republicação; em arquivo único, só vale junto com o novo destino.
- **Destino que não responde (UX-FB-44):** só `FileNotFoundException` ou resposta vazia contam como arquivo ausente e, na nuvem, só depois de 24 h e 3 tentativas. O último problema fica no estado local.
- **Configuração:** DataStore `auto_backup`, local ao aparelho, fora de exportação, undo e restauração.

## Testes e integração

- app/src/test contém testes de domínio, ViewModels, repositórios e Robolectric.
- app/src/sharedTest reúne testes usados tanto na JVM quanto no dispositivo, inclusive preservação de migrações e backup.
- app/src/androidTest contém testes de fluxo Compose e integração em ambiente Android.
- O backup automático é testado com destino em memória (`FakeDocumentStore`), provedor de documentos com falhas no Robolectric e `work-testing`; os testes de tela usam destino e agenda simulados pelo `TestDatabaseModule`.
- A [CI](../../.github/workflows/android.yml) executa assembleDebug, testDebugUnitTest, lintDebug e connectedDebugAndroidTest.
- A [matriz de rastreabilidade](../projeto/RASTREABILIDADE.md) aponta para os contratos e testes. A [política de integração](../projeto/TAREFAS.md#aprovação-e-integração-de-pull-requests) rege a entrega.
