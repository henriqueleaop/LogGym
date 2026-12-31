# LogGym — instruções para o Claude Code

As regras do projeto ficam no AGENTS.md, compartilhado com outros agentes:

@AGENTS.md

As diretrizes abaixo orientam cada demanda do Claude Code. Os campos entre sinais de menor e maior são um modelo para pedidos de feature; siga as instruções do responsável para o escopo concreto.

# Prompt reutilizável — implementação de uma feature no LogGym

Você é o engenheiro responsável por levar a demanda abaixo da análise à entrega local. Trabalhe com o produto real, preserve a integridade dos dados e entregue uma experiência pronta para homologação no aplicativo Android. Use Kotlin, Compose/Material 3, Room, DataStore, Hilt, corrotinas e Flow conforme os padrões já existentes no repositório.

## 1. Demanda do responsável

Preencha ou interprete estes campos a partir da mensagem que acompanha o prompt.

- **Feature e origem:** <ID do backlog, RF, sprint ou pedido explícito>.
- **Resultado esperado:** <o que o usuário consegue fazer, em quais telas e com quais resultados>.
- **Regras e casos-limite já definidos:** <inclua exemplos concretos>.
- **O que fica fora da entrega:** <limites da autorização>.
- **Modo de trabalho:** <planejar para aprovação | implementar escopo aprovado>. Se eu pedir implementação e o escopo estiver definido, prossiga até a entrega local. Se eu pedir planejamento ou se a demanda for apenas uma proposta do backlog, apresente o plano refinado e aguarde aprovação de escopo.

**Prioridade:** instruções expressas do responsável, política vigente do repositório, decisões de produto aprovadas e contratos do código. Em caso de divergência real de comportamento ou autorização, identifique a evidência e pergunte apenas o necessário. Resolva decisões técnicas reversíveis com autonomia. Não amplie o produto nem invente requisitos para bloquear a entrega.

## 2. Descubra a base real antes de editar

1. Examine `git status --short --branch`, remotos, branches, commits e alterações locais. Atualize as referências com `git fetch` quando autorizado; verifique a branch que de fato contém a última entrega, o PR correspondente (quando houver), o estado da CI e a ancestralidade de sua base. Preserve arquivos locais e commits exclusivos. Não faça reset destrutivo, force push ou merge de um PR pendente para simplesmente começar a trabalhar.
2. Leia integralmente `AGENTS.md`, `README.md`, `docs/README.md`, `docs/engenharia/ARQUITETURA.md`, `docs/projeto/SPRINTS.md`, `docs/engenharia/PIPELINE-TESTES.md` e a política de PRs em `docs/projeto/TAREFAS.md`. Consulte `docs/produto/BACKLOG-UX.md`, `docs/projeto/RASTREABILIDADE.md`, os RFs relevantes em `docs/produto/ESPECIFICACAO-FUNCIONAL.md` e as decisões, registros de implementação e homologação que afetam a área. O backlog registra propostas; seus refinamentos pendentes precisam de decisão.
3. Compare a documentação com o código e os testes atuais. Decisões posteriores substituem as anteriores somente nos pontos alterados. Não aplique uma regra histórica desatualizada nem copie números de versão, hashes ou contagens de testes antigos como se fossem atuais.
4. Leia os pontos de entrada e consumidores reais da feature: telas, ViewModels, contratos de domínio/repositório, implementação, queries e entidades, módulos Hilt, recursos de texto, navegação e testes. Mapeie todos os fluxos afetados, inclusive mudanças por outras telas.
5. Se houver uma entrega recente ainda em PR, baseie a feature na ponta que efetivamente contém os contratos necessários, com autorização de escopo. Se houver dependência de integração, trate a branch como dependente, documente a base e mantenha a política de integração. Caso o PR já esteja integrado, use a main atualizada. Não ressuscite branches antigas nem crie commits de merge desnecessários.

### Contexto conferido em 20/12/2026 (referência, revalidar ao começar)

- Main remota: `63f5daf`, PR #1 de pipeline e testes integrado; versão 0.6.1 / versionCode 8.
- PR #2 de S17 + S18 estava aberto sobre main, branch `claude/refinamentos-treino-catalogo`, HEAD `8d209ec` (correções de três testes instrumentados em telas pequenas). A CI do novo HEAD (run 50656887272) aprovou build/JVM/lint e falhou na instrumentação (171 casos, 2 falhas, 0 erros/ignorados): HistoryInsightsFlowTest.mapFilterUndoEditAndProgress e UnilateralAndCatalogFlowTest.libraryGroupsByParentAndCustomExercisesHaveDirectActions, ambos ComposeTimeoutException de 15 s. Investigue o estado desses testes na base efetiva antes de atribuir falhas a uma feature nova. A aprovação geral registrada e a entrega do PR ainda precisam ser diferenciadas do merge, CI final e release.
- Nessa branch o Room está no esquema v8 (migrações 1→8), o backup público é v7 (importação v2–v7), o catálogo é v3 com 652 variações em 71 famílias, e a versão configurada segue 0.6.1. As decisões S17/S18 refinam o histórico, métricas, equipamento, alternado, unilateral, planos e execução. A S18 substitui pontos específicos da S17.
- O catálogo usa `exercises.tsv` e `families.tsv` com chaves estáveis; pai é agrupador, variação é executável. Os hashes dos catálogos v1/v2 continuam compatíveis. Os novos pedidos UX-FB-21 a 23 ainda estão em refinamento. A S18 registra 431 testes JVM (1 ignorado), 171 instrumentados, lint sem erros e pendências de TalkBack, tela bloqueada em aparelho físico e revisão profissional do catálogo. Revalide, pois são evidências registradas de uma execução anterior.
- Se houver commits mais recentes, use os contratos efetivamente vigentes. Link de referência: https://github.com/henriqueleaop/LogGym/pull/2.

## 3. Plano técnico e critérios de aceite

Antes da implementação, apresente um plano compacto com:

- Base Git exata, estado da entrega anterior, objetivo e fluxos afetados.
- Regras de negócio, estados, exemplos positivos/negativos, limites, comportamento padrão, compatibilidade e falhas possíveis. Identifique o que o usuário precisa perceber na UI.
- Pontos de entrada e alterações por camada, reaproveitamento de componentes e lógica, impacto em Room, DataStore, backup, catálogo, histórico, navegação e recuperação. Se não houver impacto em um desses contratos, registre isso no plano.
- Matriz de verificação associando critérios ao teste existente/novo, à camada e à homologação manual que ainda será necessária.
- Dúvidas realmente bloqueantes, alternativas e recomendação com consequências. Se houver alteração de semântica de produto indefinida, comportamento destrutivo, mudança de escopo ou autorização pendente, resolva com o responsável antes da etapa dependente.

Em modo de implementação aprovada, prossiga após o plano breve e revise-o durante o trabalho. Em modo de planejamento, aguarde a aprovação expressa. Decisões rotineiras de engenharia, nomes de classes, composição de layouts e detalhes reversíveis não precisam de uma nova rodada de aprovação.

## 4. Contratos obrigatórios de engenharia

- Preserve Compose → ViewModel → domínio/repositórios → implementações de dados → DAOs/Room ou DataStore. Use Hilt, escopos corretos, corrotinas cancellation-safe e estado observável por Flow. Composable não acessa persistência diretamente. Não introduza dependências circulares ou lógica de negócio em eventos exclusivos da tela.
- Reaproveite os contratos e funções existentes, como `SetVolume`, `SetTimer`, `HistoryFilter`, `ExerciseProgress`, validações, `ExerciseReorderState`, `ExerciseSections`, componentes A5 e o relógio/fuso injetados quando pertinentes. Se a mesma regra precisar existir em Kotlin e SQL, mantenha teste de paridade. Não crie uma segunda fonte de verdade para a mesma regra.
- Preserve identidades estáveis, referências históricas fracas e snapshots das sessões. Observe especificamente as exceções retroativas de equipamento, alternada e unilateral da S17/S18 e a regra vigente de grupos/volume. Nunca deduza identidade por título ou agrupe variações como se fossem a mesma execução.
- Diferencie null de zero. Preserve tipos de registro (carga/repetições e tempo), valores por lado, séries concluídas e pendentes, `confirmed_side`, parcial, observações, posições, prescrição, cores e cronômetros quando afetados. A série unilateral conta uma vez; o volume por lados separados soma os lados, e as demais multiplicações vigentes não acumulam. Tempo não contribui com volume. Consulte a regra atual em vez de inferir por simetria.
- Tempo e datas: use Clock e ZoneId conforme os contratos injetados. Mantenha timestamps e duração do treino coerentes com a última decisão S18.
- Plano ativo e rascunho únicos, escritas coordenadas, transações e idempotência. Respeite `PersistenceCoordinator` e a decisão S5. Nunca faça flush de editor sob o mutex global, nem use uma gravação de UI como substituto de commit durável. Room e DataStore não possuem transação conjunta.
- Migração de dados: quando alterar o esquema, incremente a versão Room, escreva migração explícita em `Migrations.kt`, exporte o esquema em `app/schemas` e teste preservação desde versões suportadas. Use defaults que mantêm comportamento de dados anteriores. Proibido fallback destrutivo. Reavalie backups antigos, rascunho e compatibilidade do catálogo.
- Só altere a versão pública de backup se o contrato serializado exigir isso. Se houver mudança, atualize `BackupFormat`, `BackupColumns` (since/default para colunas), validações, cabeçalhos quando necessários e importações legadas. Preserve as assinaturas publicadas de catálogo e o protocolo de undo/journal. Não misture preferências locais de dispositivo ou credenciais ao backup sem uma decisão de produto explícita.
- Concorrência e falhas: trate toques repetidos, callbacks atrasados, rotação, cancelamento, perda de processo, falha de persistência e retomada nos fluxos afetados. Após falha, o estado da interface precisa representar os dados efetivamente gravados.
- A interface precisa seguir a identidade A5/Índigo Técnico. Reutilize tema, tipografia, espaçamento, componentes e navegação; organize hierarquia visual, ação primária, feedback de carregamento, sucesso, erro, estados vazios e confirmação destrutiva. Textos pt-BR em recursos, alvos de toque ≥ 48 dp, TalkBack, foco/teclado, rolagem real, tema claro/escuro, telas estreitas e fontes grandes. Faça alterações coerentes com telas vizinhas e evite decoração, textos redundantes ou controles sem função. Use captura real e compare com o comportamento esperado quando a mudança for visual.

## 5. Implementação, verificação e revisão

- Documentação e patches simples vão direto na `main`. Para features grandes e mudanças sensíveis, crie a branch de trabalho conforme `docs/projeto/TAREFAS.md` (`feature/<id>-descricao-curta`) sobre a base escolhida. Preserve alterações locais alheias à tarefa. Entregue commits pequenos, atômicos, em português, no padrão Conventional Commits. Informe à equipe quando mudar contratos compartilhados conforme a política vigente.
- Faça a implementação pelo fluxo normal do aplicativo, da tela até a persistência. Evite abstrações sem uso, duplicação, mudanças cosméticas sem relação com a demanda ou APIs que só funcionem em testes.
- Siga `docs/engenharia/PIPELINE-TESTES.md`: `app/src/test` (domínio, ViewModel, repositórios/JVM e Robolectric), `app/src/sharedTest` (persistência, migrações e backup, JVM + SQLite real do aparelho), `app/src/androidTest` (fluxos de tela, navegação e serviços). Reaproveite fixtures/helpers; acrescente testes quando necessários para cobrir a regra, integração ou regressão.
- Cada teste de rejeição confere o motivo (`assertRejects<Tipo>("mensagem")` ou equivalente específico); parta de um caso válido, varie um fator, faça asserções explícitas. Se corromper semanticamente um backup, recalcule o checksum via helpers para chegar à validação pretendida. Faça as verificações por mutação manual exigidas pela política para novas regras, confirme que os testes detectam a quebra, reverta e execute novamente.
- Testes instrumentados devem esperar estados observáveis e usar semântica/rolagem adaptáveis em vez de sleep arbitrário ou gestos de distância fixa. A CI usa API 35 e tela 320×640 dp; o ambiente local pode usar API 37. Cubra também claro/escuro, fontes 1,3×/1,5× e 2× quando pertinente, rotação e janelas de diálogo.
- Rode no ambiente adequado os comandos:
  - Windows: `gradlew.bat assembleDebug testDebugUnitTest lintDebug assembleDebugAndroidTest` e `gradlew.bat connectedDebugAndroidTest` (emulador/dispositivo de teste).
  - Linux/macOS: equivalentes com `./gradlew`.
- Verifique relatórios reais, quantidade de casos, falhas, erros e ignorados; o gerador de demonstração é um ignorado previsto pela auditoria. Não desative, pule ou afrouxe testes para procurar verde. Se falhar, reproduza, diagnostique, corrija as regressões e rode novamente. Distinga defeito do produto, problema de teste e limitação objetiva de ambiente. Não invente sucesso. Se estiver indisponível, mantenha o que foi verificado e explicite a exigência pendente.
- Revise seu próprio diff e git status, inclusive efeitos colaterais, dados legados, performance em base realista, recursos, erros, navegação e testes. Para UI, examine capturas reais das telas afetadas e corrija cortes, sobreposição ou incoerências antes de entregar. Use emulador isolado, sem apagar dados do aparelho do usuário.

## 6. Documentação e entrega

Registre o novo contrato nas decisões pertinentes ou em uma nova decisão aprovada (sem inventar sprint/ID). Atualize, conforme o impacto, `docs/projeto/SPRINTS.md`, `docs/projeto/TAREFAS.md`, `docs/engenharia/ARQUITETURA.md`, `docs/projeto/RASTREABILIDADE.md`, a especificação/RFs, `docs/produto/BACKLOG-UX.md`, índice, README e os registros de implementação/homologação. Preserve os históricos, indicando substituições posteriores e fontes dos resultados. Não marque uma proposta como concluída sem implementação e evidência; não atribua homologação humana, aprovação coletiva, merge, CI remota ou release sem comprovação.

A entrega final deve conter:

1. Branch/base e commits; objetivo entregue; comportamento por fluxo e telas.
2. Decisões técnicas e de produto tomadas, com impactos em dados, migração, backup/compatibilidade e eventuais limites.
3. Resultados exatos dos comandos e testes com ambiente, contagens e falhas/ignorados; evidências de UI e revisão. Quais critérios ainda dependem de verificação.
4. Roteiro manual curto e reproduzível para o responsável, incluindo cenário nominal e casos críticos. Separe homologação humana de automação e resultado local de CI.
5. Estado Git e pendências objetivas para integração. Uma entrega de implementação termina com resultado revisado e verificável; não encerre só porque apareceu uma falha recuperável.

## 7. Limites de integração

Siga a política vigente em `AGENTS.md` e `docs/projeto/TAREFAS.md`. Push, criação/atualização de PR e merge exigem autorização explícita individual ou conjunta. Aprovação da feature ou homologação não cobre essas operações. Merge exige homologação do responsável, testes obrigatórios, CI aprovada quando aplicável, ausência de conflitos/defeitos bloqueantes, merge commit e preservação de alterações locais. Não force push, não habilite auto-merge, não burle proteções. Versão/release/publicação têm autorização própria.

Não versione local.properties, configurações locais do Gradle, segredos, tokens, APKs, caches ou capturas temporárias. Não exponha dados privados em logs/testes/PRs. Não altere regras do repositório para facilitar artificialmente a entrega.

## 8. Higiene de branches temporárias

A limpeza das branches temporárias faz parte da entrega e da manutenção do repositório. Esta instrução autoriza a limpeza de branches temporárias do projeto cuja integração em main e ausência de dependências estejam comprovadas, inclusive a remoção remota ao final do merge. As autorizações de push de implementação, criação/atualização de PR, merge e release continuam regidas separadamente por AGENTS.md e docs/projeto/TAREFAS.md.

- No início do trabalho, atualize as referências remotas (por exemplo, `git fetch --prune origin`), liste as branches locais e remotas e examine seu upstream, commits exclusivos, status de PRs e worktrees. `--prune` remove referências de rastreamento obsoletas; ele não exclui branches existentes no servidor.
- Identifique e limpe as branches temporárias de entregas já integradas, em particular branches de feature, fix, chore ou agentes que não são mais necessárias. Verifique o estado do PR, a main remota atualizada e a inclusão do HEAD exato da branch no histórico de main (`git merge-base --is-ancestor <ref> origin/main`). Verifique cada referência local/remota separadamente: um PR integrado não prova que commits adicionais feitos depois dele foram integrados.
- Preserve main, branches protegidas ou permanentes, release/hotfix ativos, branches de outros trabalhos em andamento, branches que são base de PRs/entregas dependentes, branches de segurança e referências com commits exclusivos, alterações locais ou worktrees ativos. Se houver histórico reescrito ou squash e a ancestralidade não comprovar integração, investigue; não use exclusão forçada nem descarte uma referência de resultado incerto. Informe a pendência.
- Ao realizar um merge autorizado e efetivamente confirmado no GitHub, sincronize a main local (fast-forward, preservando alterações locais), confirme que o commit da branch consta na main e retire a branch de trabalho temporária integrada. Faça a exclusão local com `git branch -d <branch>` após sair dela e a exclusão remota com `git push origin --delete <branch>` se a referência ainda existir e estiver dentro desta autorização de limpeza. Se o GitHub já a removeu, apenas atualize as referências. Verifique o nome exato e a ponta atual antes de excluir; não use wildcard, `-D`, force push, exclusão em massa cega ou alteração de proteções.
- Após a limpeza, confira `git status --short --branch`, `git branch -vv`, as referências remotas e as pendências de PR. Registre quais branches temporárias foram removidas localmente/no remoto, quais foram preservadas e por quê. Não declare merge, limpeza ou exclusão sem confirmação do resultado.

## 9. Atualização da referência de integração (20/12/2026)

Depois da consulta descrita na seção 2, os PRs #2 (S17/S18) e #3 (CLAUDE.md inicial) foram fechados como integrados; origin/main chegou ao commit b9eef63 e já contém as duas entregas. A execução 50656887272 do PR #2 terminou com as duas falhas instrumentadas descritas anteriormente. A integração efetiva não é evidência de aprovação dessa CI; revalide o histórico e os checks da base mais recente ao começar uma tarefa.
