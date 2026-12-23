# Histórico de propostas e feedbacks de UX

Registro cronológico preservado. O [backlog atualizado](../BACKLOG-UX.md) acompanha o estado dos itens e as próximas decisões.

## UX-NAV-01 — navegação principal inferior

**Registro:** 25/10/2026, solicitação do responsável pelo projeto. **Estado:** proposta para refinamento, sem implementação autorizada. É uma nova funcionalidade de UX; não é defeito da Sprint 4 nem parte de seus 32 pontos. A referência visual informada foi o padrão de navegação inferior de apps como o LiftLog.

**Objetivo:** avaliar substituir os botões de navegação principal na lista da Home por uma barra inferior, tornando os destinos principais acessíveis de forma consistente.

### Enquadramento e decisões antes da implementação

A candidatura passa à **Sprint 7**, fora do compromisso e da reserva da Sprint 6. O backup da S5 foi entregue após refinamento para 34 pontos, sem criptografia e com aviso claro. A ordem poderá ser revista pelo responsável após refinamento; este registro não aprova execução nem altera os demais itens do backlog.

- Destinos propostos para avaliação: Início, Planos, Exercícios e Histórico. Recomenda-se manter Configurações como ação na barra superior, evitando uma quinta aba inicialmente. Confirmar quantidade, nomes, ordem e acesso às configurações com o responsável.
- Recomenda-se mostrar a barra apenas nos destinos principais; onboarding, execução, editores, cadastro contextual e detalhes manteriam navegação focada com Voltar. Confirmar em quais telas a barra aparece antes de implementar.
- Definir se cada aba retoma seu contexto ou volta à raiz, como o Voltar do sistema percorre a navegação e o que acontece ao selecionar novamente a aba atual. Proposta inicial: restaurar busca/rolagem de cada destino principal, evitar entradas duplicadas e fazer Voltar de um fluxo interno retornar ao seu destino de origem.
- Definir comportamento com teclado aberto, paisagem, fonte ampliada e recriação. Uma adaptação para navigation rail em telas grandes exige refinamento próprio, sem inclusão automática.
- Aprovar esboço/contratos e critérios de navegação antes de mudar a Home. A referência a outro aplicativo não define sozinha essas decisões de produto.

### Base existente e impacto técnico previsto

- `HomeScreen` hoje reúne plano ativo, rascunho e botões para Planos, Exercícios, Histórico e Configurações dentro de uma lista. Preservar o conteúdo de treino e as ações Iniciar/Retomar/Descartar; reorganizar somente o acesso aos destinos aprovados.
- `LogGymNavHost` usa um único `NavHostController` e rotas tipadas em `Routes.kt`. Reutilizar esses contratos e o Material 3 já presente no projeto; avaliar `NavigationBar`/`NavigationBarItem` em uma estrutura comum aos destinos principais, sem criar controladores paralelos por padrão.
- Derivar a aba selecionada da rota efetiva. Planejar navegação sem duplicações e restauração de estado usando os mecanismos do controlador existente; não introduzir um índice de aba independente da pilha real.
- As telas possuem seus próprios `Scaffold`s. Coordenar barra compartilhada, barras superiores, padding e insets uma única vez para evitar espaços duplicados, sobreposição com o teclado ou com a navegação do sistema. Preservar tema e tratamento das barras em `MainActivity`/`LogGymApp`.
- Preservar o escopo dos ViewModels e os estados de busca/rolagem/formulário, inclusive `SavedStateHandle` do seletor/cadastro. A troca de aba não deve criar novos rascunhos, reinicializar preferências ou perder contexto do plano.
- A execução continua usando as saídas existentes de `SessionViewModel`, que coordenam buffers, debounce e gravações. Não oferecer troca direta de aba que contorne salvamento/erros da sessão. A faixa de descanso e o aviso final de cerca de 5 s mantêm seus timestamps.
- **Room:** nenhuma mudança de entidade, repositório de dados ou migração prevista. **DataStore:** nenhuma nova preferência necessária para a barra; a escolha de aba não vira configuração persistente automaticamente. Reavaliar esses impactos se as decisões de produto ampliarem o escopo.

### Decomposição e estimativa inicial (histórico)

Revisão no planejamento da S6: **13 pontos**, candidata à S7, sem implementação autorizada. O responsável escolheu cinco abas — Início, Planos, Exercícios, Histórico e Configurações — e Voltar das raízes para Início. Barra somente nas raízes; fluxos internos permanecem focados. A reestimativa considera estados de Configurações/backup e descarte de todas as pilhas salvas na troca de geração. A tabela abaixo preserva a candidatura inicial de 11 pontos; a divisão da S7 será refinada em planejamento próprio. A S6 aprovada contém apenas histórico e automação, 27 pontos e 12 de reserva.

| Candidato | Entrega verificável | Responsabilidade técnica proposta | Pontos |
| --- | --- | --- | ---: |
| UX-NAV-01A | Refinar destinos/Voltar/estado e aprovar esboços e contrato de visibilidade | Dev 3 | 3 |
| UX-NAV-01B | Integrar estrutura comum e rotas, preservando estados e fluxos existentes | Dev 2 | 5 |
| UX-NAV-01C | Regressão integrada, acessibilidade, documentação e homologação | Dev 1, com Dev 3 na revisão visual | 3 |
| **Total preliminar** | Estimativa inclui testes; depende das decisões acima | Papéis técnicos, sem pressupor disponibilidade simultânea | **11** |

Confirmar capacidade e reestimar após o refinamento. Não retirar testes nem deslocar entregas aprovadas de S4/S5 para acomodar esta proposta.

### Critérios de aceite propostos

1. Cada item abre o destino correto, indica seleção pela rota e mantém ícone e rótulo compreensíveis. Repetir a seleção não duplica telas.
2. Voltar, troca de abas, recriação e retorno de editores/cadastro respeitam o contrato aprovado, preservando busca, rolagem e divisão de origem. Onboarding continua concluído uma única vez.
3. Iniciar/Retomar/Descartar, limpeza, finalização parcial e histórico mantêm os comportamentos homologados. Nenhum caminho ignora falhas de salvamento ou recria o treino em andamento.
4. Barra e conteúdo respeitam teclado/insets e não cobrem campos, mensagens ou ações. Temas claro/escuro, cores dinâmicas, tela compacta, paisagem e fonte ampliada permanecem utilizáveis.
5. Alvos de toque de pelo menos 48 dp, rótulos textuais, seleção anunciada e ordem de foco coerente no TalkBack. Estado não depende só de cor; verificar contraste e ausência de foco duplicado.
6. Banco e preferências existentes permanecem intactos; eventual necessidade real de persistência adicional exige decisão e testes próprios antes da integração.

### Verificações previstas

- JVM: regras de seleção/visibilidade e tratamento de erros, caso sejam extraídas regras próprias; verificar retenção de estado dos ViewModels afetados sem criar testes que apenas repitam callbacks triviais.
- Compose/instrumentados: percorrer todos os destinos, repetir seleção, usar Voltar, restaurar busca/rolagem, recriar Activity e retornar do cadastro contextual à mesma divisão. Reexecutar os fluxos S3/S4 de treino misto, limpeza, finalização parcial e histórico.
- Persistência/recuperação: verificar treino existente antes/depois das transições e recuperação após morte do processo, incluindo valores zero/nulos/tempo, descanso por timestamp e preferência de pré-preenchimento aplicada somente a novas sessões.
- Manual: TalkBack, fonte ampliada, temas/cores dinâmicas, teclado, orientação, área de gestos e navegação do sistema. Registrar cada resultado humano separadamente; nenhum desses testes foi executado por este planejamento.
- Build, JVM, lint, instrumentação e CI do commit entregue, seguidos de homologação individual e aprovação explícita do responsável antes do merge.

Histórico individual, marcação automática, compactação dos cards, pré-preenchimento por exercício, fotos, distância e kg/lb continuam separados deste item. Navegação inferior não implementa essas funcionalidades implicitamente.


## Refinamento aprovado na S7 — 25/10/2026

UX-NAV-01 incorporada ao plano B autorizado: cinco raízes, rótulo Ajustes/título Configurações, Voltar secundário ao Início, estado preservado e invalidação de pilhas após restauração. As recomendações iniciais acima ficam como histórico. Compromisso total S7: 33 pontos e 6 de reserva, incluindo linhas compactas, padronização pontual, duas microinterações e regressão. [Contrato vigente](../decisoes/S7-usabilidade.md).

Estatísticas candidatas à S8, internas à aba Histórico e sem sexta aba, dependem de planejamento próprio. Preferências por exercício, distância, kg/lb e fotos seguem separados.

## Encerramento da entrega S7 — 27/10/2026

UX-NAV-01 foi entregue na S7, integrada pelo PR #16 e homologada individualmente pelo responsável, incluindo o ajuste de cadastro compartilhado. [Evidências e limites](../implementacao/S7-IMPLEMENTACAO.md). As candidaturas e estimativas anteriores permanecem como histórico; demais itens do backlog não são automaticamente aprovados ou concluídos por este encerramento.

## Priorização S8 — 27/10/2026

A S8 foi destinada à identidade A5 e consistência visual (32 pontos/7 de reserva). Estatísticas, antes candidatas à S8, ficam para sprint posterior dentro de Histórico, sem sexta aba e sem execução autorizada. Novas animações de adição/remoção/deslocamento, biblioteca extensa de componentes e matriz ampliada de tablets não entram na reserva. Fotos, distância, kg/lb e preferências individuais continuam separados. [Escopo aprovado](../decisoes/S8-identidade-a5.md).

## S9 — registro rápido e limpeza visual — 10/11/2026

Solicitação do responsável: melhorar a entrada de cargas/repetições na execução e reduzir textos desnecessários. Escolhida a tabela compacta. [Escopo e limites](../decisoes/S9-ux.md).

## S10 — estatísticas básicas no Histórico — 04/12/2026

A candidatura de estatísticas internas ao Histórico (S7/S8) foi planejada como S10, somente nível A: contagens, frequência em janela móvel e duração, sem recordes ou gráficos. [Contrato aprovado](../decisoes/S10-estatisticas.md).

## Feedback de 09/12/2026 (Rhuan)

**Entregue nesta rodada** (branch `fix/feedback-rhuan-dez`): nome da divisão alinhado às ações no editor de plano; arraste para reordenar exercícios dentro da divisão (setas mantidas só para a ordem das divisões; TalkBack conserva "mover para cima/baixo"); atalhos de repetições destacam a faixa da meta com fundo tonal e deixam os valores de fora apenas contornados, sem borda de "marcado", nos temas claro e escuro.

**Backlog registrado, sem implementação autorizada.** O solicitante indicou os itens 4 e 5 como prioritários e de execução rápida.

| ID | Proposta |
| --- | --- |
| UX-FB-01 | Timer de descanso em segundo plano com notificação |
| UX-FB-02 | Mensagem breve (toast/snackbar) ao finalizar treino e quando o descanso acabar ou for pulado |
| UX-FB-03 | Aviso sonoro (canal de mídia) ao fim do descanso |
| UX-FB-04 | **Prioritário.** "Exercícios livres" numa sessão em andamento, reutilizando o diálogo de adicionar exercício à divisão |
| UX-FB-05 | **Prioritário.** Com rascunho em andamento, ao alterar a mesma divisão na tela de plano, perguntar se a mudança deve valer também para o treino atual |
| UX-FB-06 | Excluir treino do histórico |
| UX-FB-07 | Calendário no histórico com os dias treinados |
| UX-FB-08 | Estatísticas detalhadas: gráfico de evolução de carga por exercício |

Pontos a refinar antes de implementar: UX-FB-04/05 mexem em snapshots da sessão (preservar identidades históricas e o protocolo de rascunho); UX-FB-01/03 exigem serviço/notificação e permissão `POST_NOTIFICATIONS`; UX-FB-06 precisa definir o efeito sobre estatísticas e pré-preenchimento.

## Pedido de 19/12/2026 (Henrique)

**Backlog registrado, sem implementação autorizada.**

| ID | Proposta |
| --- | --- |
| UX-FB-09 | Filtros e consultas no Histórico. Exemplos: ver só o histórico de cargas de um exercício; responder perguntas como "quantas séries de panturrilha fiz esta semana" (por exercício, grupo muscular, divisão e período) |

Pontos a refinar antes de implementar:
- **Escopo do filtro:** exercício, grupo muscular, divisão, período, e se é possível combinar filtros.
- **Apresentação:** lista filtrada, totais ou gráfico.
- **Relação com outros itens:** o UX-FB-08 (evolução de carga) e o histórico por exercício que já existe na sessão.
- **Regras de contagem (S16):** a série unilateral conta como 1 série; séries de tempo ficam fora do volume; treinos parciais entram ou não.
- **Identidade do exercício:** usar a identidade histórica (snapshot), não o nome atual.
- **Desempenho:** consultas agregadas em SQL.

## Feedback de 19/12/2026 (Rhuan e Henrique) — atendido na S16

| Pedido | Situação |
| --- | --- |
| Reordenar exercícios no treino em andamento estava ruim | Implementado na S16 (mesmo componente do editor de plano) |
| Exercícios de tempo com experiência ruim: sem cronômetro, segundos crus, sem carga | Implementado na S16 (cronômetro, m:ss, carga opcional) |
| Exercícios unilaterais | Antecipado da S18 e implementado na S16 |
| Fim do treino ao concluir tudo (som, comemoração, pergunta) | Implementado na S16 |
| Cor por divisão no mapa de frequência | Implementado na S16 |

Detalhes e regras em [S16-treino-tempo-unilateral](../decisoes/S16-treino-tempo-unilateral.md).

## Mensagens de 19/12/2026 (hlp)

**Backlog registrado, sem implementação autorizada.** Pedidos enviados por mensagem entre 18:42 e 18:58.

| ID | Proposta |
| --- | --- |
| UX-FB-10 | Calcular a média semanal a partir do primeiro treino registrado |
| UX-FB-11 | Tirar os tons por carga do mapa de frequência |
| UX-FB-12 | Alinhar os quadradinhos nas Estatísticas |
| UX-FB-13 | Expandir enormemente a base de exercícios e agrupá-los |
| UX-FB-14 | Ter marcações para cada variação (bilateral, unilateral, alternada, polia, halter, máquina, barra) que alterem o cálculo de volume |
| UX-FB-15 | Opção de descanso entre os lados em exercícios unilaterais |
| UX-FB-16 | Atalho para editar um exercício pela tela do plano |
| UX-FB-17 | Opção de trocar um exercício por outro |
| UX-FB-18 | Após reordenar um exercício no treino em andamento, focar nele, pois a lista volta sozinha ao topo; talvez com um indicativo visual leve e discreto |

Pontos a refinar antes de implementar:
- **UX-FB-10:** hoje a média divide sempre por 4 (as semanas completas anteriores à atual), mesmo que o primeiro treino seja mais recente. Definir se a janela de 4 semanas continua, limitada ao primeiro treino, ou se a média passa a cobrir todo o período; e como contar a semana do primeiro treino e a atual.
- **UX-FB-11:** reverte a regra da S16 em que o tom indica a intensidade. Definir se o registro parcial continua com aparência própria.
- **UX-FB-12:** obter uma captura do desalinhamento e o aparelho em que ocorre.
- **UX-FB-13:** definir quantidade, fonte do conteúdo e critério de agrupamento (movimento, grupo muscular ou equipamento). Seguir o catálogo nativo versionado e as chaves estáveis (RF-148), sem duplicar exercícios personalizados.
- **UX-FB-14:** hoje só existe a marcação unilateral, que dobra o volume. Definir a regra de cada variação (por exemplo, se a carga do halter é de um ou dos dois), quais podem ser combinadas e o efeito sobre treinos já feitos. A S1-04 decidiu não ter campo de equipamento, então essa decisão precisa ser revista. Exige migração, backup e paridade entre SQL e Kotlin. Convém decidir junto com o UX-FB-13.
- **UX-FB-15:** hoje as séries de tempo têm uma troca fixa de 5 s entre os lados. Definir se a opção vale também para carga/repetições, a duração e se a configuração é por exercício ou geral.
- **UX-FB-16:** a tela do plano já permite editar a meta do exercício; confirmar se o pedido é editar o cadastro (nome, grupos, execução). Exercícios nativos não são editáveis.
- **UX-FB-17:** definir onde a troca vale (plano, treino em andamento ou ambos), se a meta é mantida e o que acontece com séries já concluídas, preservando os snapshots.
- **UX-FB-18:** reproduzir a volta ao topo e tratá-la como defeito; o indicativo visual é complementar.

## Pedidos de 19/12/2026 (Rhuan)

**Backlog registrado, sem implementação autorizada.**

| ID | Proposta |
| --- | --- |
| UX-FB-19 | Na edição de um exercício, usar a mesma tela do cadastro de novo exercício, em vez de um modal no centro da tela |
| UX-FB-20 | Na aba Exercícios, dentro de Planos, deixar em ordem alfabética os botões que filtram por grupo muscular |

Pontos a refinar antes de implementar:
- **UX-FB-19:** os campos do formulário já são compartilhados (`ExerciseEditorFields`); falta levar a edição para a tela própria. Manter as regras atuais (nativos não editáveis, tipo de registro imutável), o tratamento de alterações não salvas e o retorno à mesma posição, busca e filtro da lista. Planejar junto com o UX-FB-16, que pode abrir a mesma tela.
- **UX-FB-20:** hoje os botões seguem a ordem fixa de `MuscleGroup`. Ordenar pelo rótulo exibido, considerando acentos, e manter "Todos" em primeiro. Não mudar a ordem do enum, que também define a exibição dos grupos em outras telas. Definir se os chips do cadastro seguem a mesma ordem.

## Pedidos de 20/12/2026 (Rhuan)

**Backlog registrado, sem implementação autorizada.**

| ID | Proposta |
| --- | --- |
| UX-FB-21 | Permitir a edição de exercícios nativos |
| UX-FB-22 | Permitir a criação de grupos musculares personalizados |
| UX-FB-23 | Em exercícios que trabalham mais de um grupo muscular, permitir personalizar a participação de cada grupo. Exemplo: puxada alta, fator 1 para costas e 0,5 para bíceps |
| UX-FB-24 | Caderninho para anotação: mostrar o histórico de anotações do exercício, colocar o caderninho fora dos três pontinhos e não mostrar a anotação embaixo do nome, e sim nesse novo modal |

Pontos a refinar antes de implementar:
- **UX-FB-21:** hoje os nativos não são editáveis (RF-18), e a atualização do catálogo regrava os dados deles. Definir quais campos mudam, se a edição sobrevive às atualizações, se há "restaurar original" e o efeito nos treinos já feitos.
- **UX-FB-22:** os grupos são um enum fixo (`MuscleGroup`), gravado no banco e no backup. Definir como um grupo novo aparece nos filtros, na árvore do catálogo e no histórico, e o que ocorre ao renomear ou excluir um grupo em uso. Exige migração e nova versão do backup.
- **UX-FB-23:** hoje os filtros do histórico contam só o grupo principal. Definir se o fator vale para séries, volume ou ambos, os valores permitidos, o padrão dos nativos e se treinos antigos são recalculados. Exige migração, backup e paridade entre SQL e Kotlin. Convém planejar junto com o UX-FB-22.
- **UX-FB-24:** hoje a anotação é do exercício naquele treino (até 300 caracteres). Ela é editada pelo menu de três pontos e aparece abaixo do exercício, no treino em andamento e no detalhe do histórico. As anteriores já ficam gravadas em cada treino, então o histórico pode ser montado sem migração. Definir:
  - se a mudança vale também no detalhe do treino concluído e no histórico do exercício, que também mostra a anotação;
  - se o botão indica que já há anotação, já que o texto deixa de ficar visível;
  - se o histórico mostra data e treino, quantas anotações aparecem e se as antigas podem ser editadas ali;
  - se a observação fixa do exercício (RF-133) aparece no mesmo modal.

### Seletor de cores e reordenação das divisões (Rhuan, 20/12/2026)

**Backlog registrado, sem implementação autorizada.** Pedido com três imagens de referência: o diálogo atual "Editar divisão", uma grade compacta de amostras circulares com um botão "+" e um seletor de cor personalizada.

| ID | Proposta |
| --- | --- |
| UX-FB-25 | **Seletor de cor da divisão.** Remover a opção "Automática", sem equivalente, e marcar a cor escolhida na própria amostra (contorno ou símbolo de confirmação). Trocar a paleta atual por uma grade compacta de amostras circulares, mais harmoniosa, com tons quentes, frios e neutros, tamanho e espaçamento consistentes e sem poluir a tela. Acrescentar um botão "+" que abre um seletor de cor personalizada com área de saturação e luminosidade, controle deslizante de matiz, campo hexadecimal e os botões Cancelar e Salvar. Ao salvar, a cor é aplicada à divisão, aparece selecionada e continua gravada ao reabrir o plano. Cancelar não muda a cor anterior. Divisões que usavam a automática recebem uma cor válida, sem perda de dados |
| UX-FB-26 | **Reordenação das divisões.** Hoje a divisão muda de lugar sem transição. Pedido: animação curta ao trocar de posição (por exemplo `animateItem` do Compose), destaque temporário e sutil da divisão movida, que some sozinho, e rolagem suave até ela quando a nova posição sai da tela. A lógica de reordenação e a gravação da ordem não mudam |

Critérios de aceite informados: os da descrição acima, mais a ausência de regressão na reordenação e a ordem final gravada corretamente. Orientações: reaproveitar componentes e o Design System A5, sem dependências externas desnecessárias, considerando acessibilidade e desempenho.

Pontos a refinar antes de implementar:
- **UX-FB-25:**
  - Hoje a cor é um índice de 0 a 19 da `WorkoutPalette`, gravado na divisão (`workouts.color`) e copiado para cada treino (`sessions.workout_color`). Nulo significa automática, calculada pela posição da divisão. Trocar a paleta muda o significado dos índices, então é preciso definir como as cores atuais são convertidas, para que nenhuma divisão nem treino antigo mude de cor sem querer.
  - Para remover a automática sem mudar o que se vê, a migração precisa gravar a cor que cada divisão e cada treino exibem hoje.
  - A cor personalizada exige guardar um valor ARGB, e não um índice. Isso pede migração do Room, uma nova versão do backup e uma regra para versões que não conhecem esse valor.
  - Definir o contraste da bolinha e do mapa no tema claro e escuro, quantas cores personalizadas ficam na grade e se a mesma cor pode ser usada por mais de uma divisão.
  - Verificar se dá para construir o seletor sem biblioteca externa.
- **UX-FB-26:**
  - Hoje a divisão é movida pelas setas para cima e para baixo do editor de plano (`moveWorkout`), e a lista já rola até uma divisão em outros fluxos.
  - A S18 implementou destaque e acompanhamento para os exercícios (`ExerciseReorderState`). Convém reaproveitar esse padrão, inclusive a regra de destacar só depois que a nova ordem é gravada.
  - Definir a duração do destaque e o anúncio para o TalkBack.

### Tipo do arquivo de backup (Rhuan, 21/12/2026)

**Backlog registrado, sem implementação autorizada.**

| ID | Proposta |
| --- | --- |
| UX-FB-27 | Permitir definir o tipo de arquivo na exportação do backup, entre `.loggym` e `.txt`. Os dois precisam poder ser importados |

Contexto: o Gemini não leu o backup direto do Google Drive, nem depois de o arquivo ser renomeado para `.txt`. Segundo ele, o motivo é o tipo registrado no Drive, `application/octet-stream`. O app cria todos os backups com esse tipo, e renomear não o altera.

Critérios de aceite:
- `.loggym` é criado como `application/octet-stream`, como hoje; `.txt`, como `text/plain` já na criação, e não só com outro nome.
- O conteúdo é idêntico nos dois casos (JSON Lines em UTF-8, com a mesma versão e verificação SHA-256).
- Arquivos `.loggym` e `.txt` são importados com o mesmo resultado, com teste automatizado de ida e volta para cada um. Backups antigos, inclusive renomeados, continuam aceitos.

Situação no código em 21/12/2026: a importação já oferece qualquer arquivo no seletor e valida só o conteúdo, sem olhar extensão nem tipo. Falta o teste que garanta isso para o `.txt`.

Pontos a refinar antes de implementar:
- Se a escolha vale também para o backup automático, que é o que grava no Drive, e qual é o padrão.
- No destino de arquivo único, o app regrava o mesmo documento, que deve manter o tipo original. Trocar o tipo pediria escolher o destino de novo.
- No destino de pasta, o tipo participa dos nomes temporários e das cópias anteriores, e o Android pode acrescentar `.txt` a um nome com outra extensão.
- Conferir em aparelho o tipo que o Drive registra e a leitura pelo Gemini. Um arquivo convertido para Google Docs não é mais um backup importável.

### Cabeçalho do seletor de período (Rhuan, 21/12/2026)

**Defeito registrado, sem implementação autorizada.** Relatado com captura de tela do aparelho do responsável, no tema escuro.

| ID | Defeito |
| --- | --- |
| UX-FB-28 | Em Histórico, no filtro por período personalizado, ao tocar na data inicial o cabeçalho mostra "25 de dez. de 2026 -" e o texto "Data de término" espremido em uma coluna, quebrado letra a letra. O cabeçalho cresce e empurra o calendário |

Causa provável, pela leitura do código (ainda não reproduzida): a tela já usa o `DateRangePicker` nativo do Material 3, em `RangeDialog` ([HistoryFilters.kt](../../app/src/main/java/com/loggym/ui/history/HistoryFilters.kt)). O cabeçalho padrão dele põe as duas datas e o lápis em uma só linha, com letra grande. Em português, a data inicial por extenso ocupa quase toda a largura e sobra pouco para o término. Com as duas datas escolhidas, o problema deve se repetir.

Correção sugerida, a confirmar na implementação:
- Manter o componente nativo e passar um `headline` próprio, com "Início" e "Fim" em duas áreas de largura igual, data curta (`25/12/2026`) e letra menor. Sem data, mostrar um traço.
- Manter o lápis, que alterna para a digitação das datas, e os textos em recursos.
- Alternativas menos indicadas: só reduzir a letra do cabeçalho padrão, que voltaria a quebrar com fonte grande; ou abrir em tela cheia, que ganha pouca largura no celular.

Critérios de aceite:
- Nenhuma palavra ou data quebrada no meio nos três estados (sem data, só o início, as duas datas), em 320 dp, com fonte 1×, 1,3× e 2×, nos temas claro e escuro, em calendário e em digitação.
- O cabeçalho não muda de altura ao escolher as datas, e o calendário continua visível.
- O TalkBack lê o início e o fim com seus rótulos.
- O filtro não muda: um único dia tocado continua valendo como início e fim.
- Teste instrumentado que falhe com o cabeçalho atual.

### Repetições do outro lado no unilateral (Rhuan, 21/12/2026)

**Backlog registrado, sem implementação autorizada.**

| ID | Proposta |
| --- | --- |
| UX-FB-29 | No treino, ao marcar um lado do exercício unilateral, ter a opção de preencher o outro lado com o número de repetições. Funciona como "Usar esta carga nas próximas séries", mas as repetições vão somente para o outro lado |

Situação no código em 21/12/2026:
- A folha do lado tem a opção "Usar esta carga nas próximas séries", que leva a carga ao mesmo lado das séries pendentes.
- Ao confirmar um lado, a carga já é sugerida ao outro lado da mesma série, se ele estiver sem carga.
- As repetições nunca passam de um lado ao outro, por regra da [S18](../decisoes/S18-refinamentos-treino-catalogo.md). Este pedido muda essa regra.

Critérios de aceite:
- As repetições vão só para o outro lado da **mesma série**; as próximas séries não mudam.
- O outro lado é apenas preenchido: continua por confirmar e pode ser editado antes.
- Um lado já confirmado nunca é alterado, e a opção não aparece ao marcar o segundo lado.
- Preenchimento, confirmação e descanso são gravados em uma só operação. Repetir o toque não tem efeito.
- Nulo e zero continuam diferentes: repetições vazias não preenchem nada.
- A opção existe só em exercício unilateral de carga e repetições; os por tempo ficam como estão.

Pontos a refinar antes de implementar:
- Se a opção vem ligada. Sugestão: ligada quando o outro lado está sem repetições, como já ocorre com a carga.
- Se substitui repetições que já estavam no outro lado, por exemplo vindas do último treino. Sugestão: só quando a pessoa liga a opção.
- Se vale no toque rápido no bloco, que confirma sem abrir a folha e hoje não propaga a carga para as próximas séries.
- O texto da opção, por exemplo "Usar estas repetições no outro lado".

### Reorganização do catálogo e seleção de variações na prescrição (Rhuan, 21/12/2026)

**Backlog registrado e refinado, sem implementação autorizada.**

| ID | Proposta |
| --- | --- |
| UX-FB-30 | Simplificar a biblioteca, com exercícios-base de granularidade suficiente para distinguir movimentos relevantes, como Supino reto, Supino inclinado e Supino declinado. Ao adicionar um exercício ao plano, ou como exercício livre no treino, escolher tudo na mesma configuração: variação e equipamento (barra, halteres, Smith, máquina, polia), tipo de execução quando aplicável, séries, repetições fixas ou em faixa, e descanso entre séries e entre lados quando aplicável |

Requisitos informados:
- Oferecer somente combinações válidas para cada exercício.
- Preservar a identidade das variações nos históricos, planos e backups, inclusive para a análise da evolução de carga.

Situação no código em 21/12/2026:
- O catálogo tem 652 variações em 71 famílias ([S18](../decisoes/S18-refinamentos-treino-catalogo.md)). A família só agrupa; quem vai para o plano e para o histórico é a variação, com chave própria. Supino, por exemplo, reúne 29 variações de todos os ângulos.
- A escolha é em duas etapas: primeiro a variação, na árvore; depois a meta. Repetições fixas ou em faixa e descanso entre lados já existem na meta.
- Família + equipamento + execução não identifica uma variação: são 281 combinações para 652 variações, e 516 delas dividem a combinação com outra. Pegada, pausa, posição e aparelho só aparecem no nome e nas etiquetas.
- Smith não é um equipamento: as 20 variações são "máquina" com a etiqueta `smith`. Outras 273 variações não têm equipamento informado, como as de peso corporal, elástico e kettlebell.
- Quinze famílias misturam exercícios de carga e de tempo.

#### Critérios de agrupamento a refinar

- **Quando separar em bases diferentes.** Sugestão: separar quando muda o ângulo ou o padrão do movimento de forma relevante (reto, inclinado, declinado; romeno e convencional). Equipamento, execução e pegada ficam como escolha dentro da base.
- **Tipo de registro.** Sugestão: uma base nunca mistura carga e tempo, porque os campos da meta são outros.
- **Combinações repetidas.** Quando equipamento e execução não bastam (supino reto com barra: normal, pegada fechada, com pausa), definir se há um terceiro seletor "Variação" ou se elas viram bases próprias. Nenhuma variação pode ficar inalcançável.
- **Rótulos de equipamento.** Definir como mostrar Smith, elástico, kettlebell e peso corporal. Sugestão: rótulo só de apresentação, sem mudar o equipamento gravado, que define o cálculo do volume.
- **Níveis.** Se a família continua acima da base ou some da navegação, e como ficam filtros, busca e apelidos.
- **Exercícios personalizados.** Se continuam em seção própria, como hoje, ou podem ser ligados a uma base.
- **Revisão.** A lista de bases e o destino das 652 variações precisam de revisão humana antes de entrar no app.

#### Compatibilidade a refinar

- **Identidade.** Sugestão: a variação continua sendo a unidade gravada, com a mesma chave; a base é só agrupamento e nunca aparece como exercício executado. Assim, histórico, volume e evolução de carga não se misturam entre barra, halteres e máquina.
- **Evolução de carga.** Continua por variação. Definir se vale oferecer uma visão da base com as variações separadas, sem somar cargas de equipamentos diferentes.
- **Trocar a variação de um exercício já no plano ou no treino.** Definir se segue as regras de "Trocar exercício" da [S17](../decisoes/S17-melhorias-backlog.md): mantém a meta no mesmo tipo de registro e deixa as séries concluídas na variação original.
- **Nomes.** Renomear uma variação muda a assinatura do catálogo usada nos backups. Sugestão: manter os nomes publicados e montar o texto curto só na tela.
- **Backups e planos por modelo.** Arquivos antigos e modelos continuam apontando para as mesmas chaves e precisam abrir sem perda.

#### Migração a refinar

- **Se a base for só um agrupamento do catálogo local** (caminho sugerido), a previsão é não precisar de migração do Room nem de nova versão do backup: a base ficaria no arquivo do catálogo, resolvida pela chave, como a família é hoje. A assinatura do catálogo não inclui a família. Confirmar no planejamento.
- **Se a base virar um dado gravado** ou se variações forem unidas, renomeadas ou retiradas, serão necessárias migração, nova versão do catálogo e do backup e uma tabela de equivalência das chaves. Nenhuma chave publicada pode desaparecer.
- **Conferência.** Comparar antes e depois, em base com histórico real: mesma quantidade de treinos, séries, planos e pontos de evolução por variação.

#### Critérios de aceite iniciais

- Plano e exercício livre usam a mesma configuração, com variação e meta em uma só tela.
- Escolher um equipamento limita as execuções às que existem para ele, e vice-versa. Não é possível salvar uma combinação inexistente.
- Base com uma única variação não mostra seletores sem função.
- Toda variação do catálogo é alcançável, com teste automatizado.
- Séries, repetições e descansos mantêm as validações atuais, e o descanso entre lados só aparece em unilateral.
- Históricos, planos, rascunho e backups v2 em diante mantêm a variação, as cargas e a evolução.
- A tela funciona em 320 dp, com fonte grande, teclado aberto e TalkBack.

#### Relação com outros itens

- UX-FB-21 (editar nativos), UX-FB-22 (grupos personalizados) e UX-FB-23 (participação dos grupos) mexem no mesmo catálogo. Convém definir as bases antes deles.
- Pelo tamanho, sugere-se dividir em duas entregas: primeiro a lista de bases revisada e a biblioteca; depois a configuração única.

### Início da semana nas Configurações (Rhuan, 21/12/2026)

**Backlog registrado, sem implementação autorizada.**

| ID | Proposta |
| --- | --- |
| UX-FB-31 | Permitir definir o dia de início da semana nas Configurações, para refletir no calendário do Histórico. Atualmente ele começa na segunda-feira |

Situação no código em 21/12/2026:
- O calendário (`TrainingMonthCalendar`) começa na segunda por regra fixa da [S15](../decisoes/S15-historico.md).
- A mesma regra está em outros dois pontos: o filtro "Esta semana" do Histórico (`HistoryFilter`) e as Estatísticas (`ActivityStatistics`: dias na semana, média semanal, semanas seguidas e mapa de frequência).
- O seletor de datas do filtro "Período" é o do Material 3 e não usa essa regra. Conferir qual dia ele mostra primeiro.
- As preferências que entram no backup têm lista fechada de campos no cabeçalho. Incluir uma nova exige nova versão do formato.

Pontos a refinar:
- **Dias oferecidos.** Sugestão: domingo, segunda e sábado.
- **Padrão.** Sugestão: segunda-feira, para nada mudar em quem já usa o app.
- **Alcance.** O pedido cita só o calendário. Sugestão: aplicar também em "Esta semana" e nas Estatísticas, para o app não ter duas semanas diferentes. Nesse caso, média e semanas seguidas podem mudar ao trocar o dia.
- **Seletor de período.** Definir se acompanha a escolha.
- **Backup.** Definir se a preferência vai no arquivo, com nova versão e segunda-feira como padrão ao importar os antigos, ou se fica só no aparelho.

Critérios de aceite iniciais:
- Trocar o dia atualiza de imediato o cabeçalho e a posição dos dias no calendário, sem mudar treinos, datas ou cores.
- Os meses ficam corretos para qualquer início, inclusive quando o dia 1 cai no primeiro ou no último dia da semana.
- A escolha é mantida ao fechar o app e ao girar a tela.
- A opção é legível em 320 dp, com fonte grande e TalkBack.

### Arrastar exercício para outra divisão (Henrique, 22/12/2026)

**Backlog registrado, sem implementação autorizada.**

| ID | Proposta |
| --- | --- |
| UX-FB-32 | Na tela de edição de treinos, permitir que um exercício seja arrastado para outro treino |

"Outro treino" foi entendido como outra divisão do mesmo plano (por exemplo, do Treino A para o Treino B), porque a tela de edição mostra um plano por vez.

Situação no código em 22/12/2026 (0.9.1):
- Cada divisão tem o próprio controle de arraste (`ExerciseReorderState`, em `WorkoutCard`), e o exercício fica preso ao card dela. A rolagem automática também para no fim da divisão. O limite do card está na [decisão de reordenação](../decisoes/reordenacao-exercicios.md), que precisaria ser revista.
- Divisão com um só exercício não permite arraste, pois não há o que reordenar.
- Para mudar um exercício de divisão, é preciso removê-lo, adicioná-lo na outra e refazer a meta.
- O repositório só reordena dentro da divisão (`reorderWorkoutExercises`); falta uma operação para mover.
- A lista para adicionar ou trocar exercício esconde os que já estão na divisão. Mover pode criar uma repetição que essa lista evita.
- Alterações no plano perguntam se valem também para o treino em andamento da mesma divisão (UX-FB-05).

Pontos a refinar:
- **Mover ou copiar.** Sugestão: só mover, levando a meta inteira (séries, repetições ou tempo, descanso e descanso entre lados).
- **Exercício que já existe no destino.** Sugestão: não mover e avisar, mantendo as duas metas como estão.
- **Posição.** Sugestão: entra onde for solto, com o lugar de destino visível antes de soltar. Divisão vazia também recebe.
- **Destino fora da tela.** Os cards podem ser altos. Sugestão: a lista rola sozinha até as outras divisões. Avaliar se isso atrapalha a reordenação comum perto das bordas do card.
- **Cancelar.** Definir o que acontece ao soltar fora de uma divisão. Sugestão: o exercício volta ao lugar de origem.
- **Alternativa sem arraste.** Sugestão: "Mover para outra divisão" no menu do exercício, que também atende o TalkBack e trajetos longos.
- **Treino em andamento.** Definir o que perguntar quando o rascunho é da divisão de origem ou da de destino. Sugestão: seguir os avisos atuais de remover e adicionar, sem perder séries concluídas sem confirmação.
- **Outro plano.** Fora do pedido, salvo decisão em contrário.

Impacto previsto nos dados: o vínculo com a divisão e a posição já existem em `workout_exercises`, então não se espera migração do Room nem nova versão do backup. Confirmar no planejamento. As posições das duas divisões precisam ser regravadas na mesma transação, porque a restauração do backup recusa posições repetidas na mesma divisão. Treinos já feitos não mudam, porque guardam a própria cópia.

Critérios de aceite iniciais:
- Arrastar um exercício do Treino A para o Treino B o retira do A e o coloca no B, na posição escolhida e com a mesma meta.
- A mudança é gravada de uma vez: em caso de falha, o exercício continua só na divisão de origem.
- A ordem dos demais exercícios e o total de séries das duas divisões ficam corretos, inclusive após sair e voltar.
- Funciona com divisão de um só exercício na origem e com divisão vazia no destino.
- Reordenar dentro da mesma divisão continua como na 0.9.1, com toque longo na alça.
- Histórico, estatísticas e treinos concluídos não mudam.
- É possível mover sem arrastar, com TalkBack, e o arraste funciona em 320 dp, com fonte grande e nos temas claro e escuro.
