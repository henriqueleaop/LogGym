# Histórico de propostas e feedbacks de UX

Registro cronológico preservado. O [backlog atualizado](../produto/BACKLOG-UX.md) acompanha o estado dos itens e as próximas decisões.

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

## Pedidos de 23/12/2026 (Rhuan e Henrique)

**Atualização de 24/12/2026:** o UX-FB-33, o UX-FB-34 e a etapa 1 do UX-FB-35 tiveram plano aprovado e foram implementados. Valem as regras das decisões sobre [catálogo e busca](../decisoes/catalogo-e-busca.md), [subgrupos](../decisoes/subgrupos-musculares.md) e [treino planejado](../decisoes/treino-planejado.md). O texto abaixo é o registro original.

**Backlog registrado, sem implementação autorizada.** Os três itens saíram de uma conversa entre os dois sobre estatísticas. A ordem combinada foi limpar a base (UX-FB-33), dividir os grupos (UX-FB-34) e só depois fazer as estatísticas (UX-FB-35). Assim, os exercícios são reclassificados uma vez só, e os números por músculo já nascem com os subgrupos.

O que aparece como "sugestão" ainda não foi decidido.

### Limpeza da base de exercícios (Henrique, 23/12/2026)

| ID | Proposta |
| --- | --- |
| UX-FB-33 | Limpar a base de exercícios antes de criar os subgrupos. O Rhuan concordou |

"Base" foi entendida como o catálogo de exercícios nativos. A conversa não disse o que sai.

Situação no código em 23/12/2026 (0.9.1):
- São 652 variações em 71 famílias, e 590 delas entraram de uma vez no catálogo v3. Falta a revisão por profissional de educação física ([catálogo](../decisoes/catalogo-exercicios.md)).
- Há 61 conjuntos, com 148 variações, iguais em família, equipamento, execução e etiquetas. Nem todos são repetição: rotação interna e externa de ombro estão nesse caso. A lista serve de ponto de partida para a revisão.
- O catálogo inclui itens distantes da musculação comum, como levantamento olímpico (12 variações), pliometria (16) e aparelhos de cardio.
- Os músculos foram marcados de forma ampla: 451 variações têm dois ou mais grupos, e cada grupo secundário vale 0,5 por padrão. Marcação em excesso infla as estatísticas por músculo.
- Se um nativo sai do catálogo, a sincronização o apaga quando não tem uso nem anotação. Quando tem, ele vira personalizado.

Pontos a refinar:
- **Critério de corte.** Sugestão: retirar repetições reais e itens fora do uso comum em academia, e manter tudo que muda o músculo trabalhado, o equipamento ou a evolução de carga.
- **Retirar ou esconder.** Sugestão: tirar da biblioteca e da busca, mas manter a chave no catálogo. Assim, planos, histórico e backups antigos continuam ligados ao mesmo exercício.
- **O que já está em uso.** Sugestão: continua funcionando onde está, sem virar personalizado e sem troca automática por outro exercício.
- **Variações repetidas.** Definir se são unidas. Unir junta históricos e evolução de carga e exige tabela de equivalência. Sugestão: não unir, só esconder.
- **Classificação.** Revisar grupo principal, secundários e participação do que ficar, já com a lista de subgrupos do UX-FB-34 em mãos.
- **Escopo com o UX-FB-30.** Os dois passam pelas mesmas variações. Sugestão: fazer aqui a revisão da lista e dos exercícios-base, e deixar no UX-FB-30 a nova tela de configuração.
- **Revisão humana.** Sugestão: gerar uma planilha com as 652 variações e a proposta para cada uma (manter, esconder, reclassificar), para aprovação antes de mexer no app.

Critérios de aceite iniciais:
- Toda variação tem destino definido e aprovado; nenhuma chave publicada desaparece.
- Planos, treino em andamento, histórico, evolução e modelos de plano ficam iguais antes e depois, em uma base com histórico real.
- Backups v2 em diante continuam abrindo, inclusive com exercícios escondidos.
- Exercícios personalizados e nativos editados não são alterados.
- A busca não mostra o que foi escondido, salvo se já estiver em uso, conforme a regra definida.

### Grupos musculares em dois níveis (Rhuan, 23/12/2026)

| ID | Proposta |
| --- | --- |
| UX-FB-34 | Dividir os grupos musculares em grupo e subgrupo. Costas, por exemplo, em romboides, trapézio, latíssimo e redondos. Manter os dois níveis, para quem quiser ver no geral. O Henrique concordou |

Situação no código em 23/12/2026 (0.9.1):
- A lista é de um nível só, com 14 grupos nativos (`MuscleGroup`) e os personalizados da [S21](../decisoes/S21-exercicios-grupos-backup.md). Trapézio já é um grupo, separado de Costas.
- Cada exercício guarda seus grupos com participação de 0 a 1 e um principal. O histórico aplica a participação sem regravar treinos, então uma reclassificação vale também para o passado.
- 118 variações do catálogo usam Costas e 203 usam Ombros. Não dá para saber o subgrupo pela marcação atual: cada uma precisa ser reclassificada.
- Os grupos fazem parte da assinatura do catálogo e do backup, que recusa grupo desconhecido.

Os músculos citados são exemplo, não uma lista a seguir. O Henrique esclareceu na mesma data que o objetivo é achar a divisão mais útil na prática.

**Critério sugerido.** Um subgrupo só existe se passar nas três perguntas:
1. Dá para treinar essa parte com exercícios diferentes?
2. Ver o número dela mudaria o que a pessoa faz no treino?
3. Dá para dizer com segurança quais exercícios a trabalham?

**Divisão sugerida**, a validar com vocês e com a revisão profissional do catálogo:

| Grupo | Subgrupos | Por quê |
| --- | --- | --- |
| Costas | **Dorsais** (latíssimo e redondo maior), **Parte superior das costas** (romboides e trapézio médio e inferior), **Lombar** | Separa puxada, remada e extensão ou terra. Romboides e trapézio médio trabalham juntos nas remadas, assim como latíssimo e redondo maior nas puxadas; separá-los daria números quase iguais |
| Ombros | **Anterior**, **Lateral**, **Posterior** | É onde a divisão mais ajuda: o anterior já recebe trabalho nos supinos, e o total de Ombros esconde falta de lateral ou posterior |
| Peito | **Superior**, **Médio e inferior** | O banco inclinado dá mais ênfase à parte superior. Separar médio de inferior mudaria pouco o treino |

**Sem subgrupo**, continuam como hoje:
- **Trapézio:** segue como grupo próprio, para encolhimentos e a parte superior. O trapézio médio e inferior entra em Costas.
- **Glúteos e Abdutores:** o grupo Abdutores já mostra o trabalho de glúteo médio. Dividir Glúteos repetiria a informação.
- **Bíceps, tríceps, antebraços, quadríceps, posteriores, adutores e panturrilhas:** dividir por cabeça ou porção exige um detalhe que o catálogo não tem e pouca gente usaria.
- **Abdômen:** reto e oblíquos é a próxima divisão a avaliar, se fizer falta.

São 8 subgrupos em 3 grupos; os outros 11 não mudam. No catálogo atual, 297 das 652 variações usam Costas, Ombros ou Peito e precisariam de revisão, número que cai se a limpeza do UX-FB-33 vier antes. Novos subgrupos podem entrar depois, mas retirar um já usado é mais difícil. Por isso, a sugestão é começar com poucos.

Pontos a refinar:
- **Soma no grupo.** Uma remada pode marcar dorsais 1 e parte superior 0,5. Somar daria 1,5 série de Costas para cada série feita. Sugestão: no grupo, vale a maior participação entre os subgrupos, para uma série nunca contar mais de uma vez.
- **Trapézio.** Confirmar se continua separado. Colocá-lo dentro de Costas mudaria os números de Costas também em treinos antigos.
- **Lombar.** Confirmar se conta no total de Costas, como hoje. Com isso, levantamento terra aumenta o total de Costas sem trabalhar os dorsais do mesmo jeito; a visão detalhada deixa isso claro.
- **Marcar só o grupo.** Sugestão: permitir, mostrando na visão detalhada como "Costas, sem subgrupo". Isso cobre personalizados e nativos editados, que não podem ser reclassificados sozinhos.
- **Grupos personalizados.** Definir se podem ficar dentro de um grupo nativo e ter subgrupos. Sugestão: podem ser subgrupo de um nativo; os existentes continuam no primeiro nível.
- **Telas.** Sugestão: visão geral por padrão, com o detalhe ao tocar no grupo, no cadastro do exercício, nos filtros e nas estatísticas.
- **Nomes.** Preferir nomes conhecidos por quem treina, com os músculos incluídos em um texto de ajuda.

Impacto previsto nos dados: nova versão do catálogo e do backup, com leitura dos arquivos antigos. A versão 0.9.1 não abriria os novos arquivos. Confirmar no planejamento se é preciso migrar o Room, inclusive para grupos personalizados com pai. As chaves atuais não podem mudar.

Critérios de aceite iniciais:
- Dá para ver o mesmo período por grupo e por subgrupo, e uma série nunca conta mais de uma vez no mesmo grupo.
- Um exercício marcado só no grupo continua contando no total dele.
- Os números de grupos não divididos ficam iguais aos de antes. Onde mudarem, a mudança está prevista na decisão.
- Nativos editados e personalizados mantêm a classificação do usuário.
- Backups v2 em diante são importados sem perda de grupos nem de participação.
- Cadastro, filtros e biblioteca funcionam em 320 dp, com fonte grande e TalkBack.

### Novas estatísticas (Rhuan e Henrique, 23/12/2026)

| ID | Proposta |
| --- | --- |
| UX-FB-35 | Ampliar as Estatísticas a partir das sugestões que o Rhuan trouxe de uma conversa com o ChatGPT. O Henrique pediu para esquematizar antes de implementar |

As sugestões organizam a tela em torno de três perguntas: estou progredindo, estou treinando cada músculo o suficiente e estou cumprindo o plano. A recomendação é evitar um amontoado de gráficos sem uso prático.

#### Sugestões e o que já existe

| Assunto | Sugestão recebida | Situação em 23/12/2026 (0.9.1) |
| --- | --- | --- |
| Volume por músculo | Séries diretas e indiretas separadas; planejado e feito; 7, 14, 30 e 90 dias; média semanal móvel; exercícios que contribuíram | O Histórico filtra um grupo por vez, com séries equivalentes e volume atribuído. Falta ver todos juntos |
| Progressão por exercício | Maior carga, recorde de repetições em cada carga, melhor série do treino, repetições totais com a mesma carga, 1RM estimado opcional, volume, métricas de tempo | A aba Evolução já tem maior carga, volume e maior duração. Falta comparar repetições na mesma carga |
| Aderência ao plano | Séries planejadas e feitas, exercícios mais pulados, treinos completos e parciais, frequência por músculo, série antecipada para outro dia | O treino guarda a marca de parcial e a meta dos exercícios feitos. O exercício pulado por inteiro é apagado ao concluir |
| Consistência | Treinos por semana, mês e ano, tempo total, duração por divisão, intervalo entre estímulos do mesmo músculo | Já há mapa de frequência, sequência, média semanal, 7 e 30 dias e duração média geral |
| Queda de desempenho | Comparar as séries dentro do treino e com treinos anteriores | Carga e repetições de cada série já são gravadas |
| Outros, prioridade alta na conversa | Recordes, histórico de mudanças do plano, evolução do volume por músculo, comparação entre lados, anotações de execução | As anotações por exercício já existem (S20), e os lados já são gravados. O plano não guarda versões anteriores |
| Outros, prioridade média | RIR opcional, descanso efetivo, peso corporal | Nenhum desses dados é gravado hoje |
| Outros, prioridade baixa | Volume total geral, calorias | Sugestão: deixar fora. Não há dados para estimar calorias |

#### Divisão sugerida em entregas

1. **Guardar o planejado.** Ao iniciar o treino, registrar quantas séries de cada exercício estavam previstas, e manter isso ao concluir. Não muda a tela, mas **o que não for gravado não pode ser recuperado depois**. Por isso, avaliar fazer esta parte antes dos outros itens.
2. **Músculos.** Lista de todos os grupos no período, com séries diretas e indiretas, abrindo os subgrupos e os exercícios que contribuíram. Depende do UX-FB-34.
3. **Exercícios.** Recordes e comparação de repetições na mesma carga. Não depende dos outros itens.
4. **Aderência.** Planejado e feito por treino e por semana, e exercícios mais pulados. Depende da primeira entrega.
5. **Depois, se fizer falta.** Queda entre séries, comparação entre lados, histórico do plano, RIR, peso corporal e descanso efetivo.

A tela teria as áreas Visão geral, Músculos e Exercícios. A quarta área sugerida na conversa, Histórico, já é uma aba do app.

#### Pontos a refinar

- **Direta e indireta.** Sugestão: direta quando o músculo é o principal; indireta nos demais, multiplicada pela participação. Mostrar as duas e o total.
- **"O suficiente".** Definir se o app só mostra o número ou se compara com uma meta. Sugestão: comparar com o próprio plano, sem recomendar volume ideal.
- **Volume planejado.** O plano não tem dias fixos. Definir como chegar ao planejado por semana: uma volta completa pelas divisões ou a frequência real.
- **Janelas e semana.** Sugestão: 7, 14, 30 e 90 dias corridos, com média por semana. O início da semana segue o UX-FB-31, se for feito.
- **Série antecipada.** Sugestão: medir a aderência da semana pelo exercício, em qualquer divisão, em vez de criar uma transferência de séries entre treinos.
- **Aderência em treinos antigos.** Mostrar como sem dado, e não como 100%.
- **Mudança durante o treino.** Definir o que é o planejado quando o exercício é trocado, retirado ou acrescentado durante o treino.
- **Treinos parciais.** Definir onde entram. Sugestão: contam no volume por músculo e na aderência, e ficam fora da evolução, como hoje.
- **Recordes.** Comparar só a mesma variação. Definir a regra para séries por lado, carga zero e tempo.
- **1RM estimado.** Definir se entra, com qual fórmula e até quantas repetições. Se entrar, identificar como estimativa.
- **Especificação.** A [seção 18](../produto/ESPECIFICACAO-FUNCIONAL.md#18-escopo-explicitamente-fora-do-mvp) deixa fora do MVP volume semanal, estatísticas musculares, 1RM, recordes e RIR. Aprovar este item exige registrar a mudança.

Impacto previsto nos dados: músculos, recordes e comparação de séries usam o que já está gravado. Guardar o planejado deve exigir migração do Room e nova versão do backup, com treinos antigos marcados como sem dado. RIR, peso corporal e descanso efetivo também exigiriam novos campos.

#### Critérios de aceite iniciais

- Cada número tem definição escrita e pode ser conferido abrindo os treinos ou exercícios que o formam.
- Volume e séries por músculo batem com o filtro do Histórico para o mesmo grupo, período e tratamento de parciais.
- Carga, repetições e volume nunca se misturam entre variações, e tempo não entra em volume.
- Falta de dado aparece como falta de dado, e não como zero.
- Mudar o plano não altera a aderência de treinos já feitos.
- A tela abre sem travar com histórico longo e funciona em 320 dp, com fonte grande, TalkBack e nos temas claro e escuro. Os gráficos têm o valor também em texto.

### Legenda no calendário do Histórico (Rhuan, 25/12/2026)

| ID | Proposta |
| --- | --- |
| UX-FB-36 | "incluir legenda para as cores de treino no calendário do histórico semelhante a do calendário de estatísticas" |

As cores do calendário indicam a divisão do dia, mas só o mapa das Estatísticas diz qual cor é de qual divisão. No mesmo dia, o Rhuan decidiu incluir a legenda na entrega das telas de estatísticas.

### Ordenação personalizada dos treinos (Henrique, 25/12/2026)

Registrado como UX-FB-41. O UX-FB-40 já está em uso na branch das versões do plano.

> O usuário deverá ter autonomia para escolher como deseja visualizar e organizar seus treinos, com as seguintes opções:
>
> - Ordem padrão: manter a ordenação atual do sistema.
> - Concluídos por último: exibir os treinos ainda não realizados primeiro e mover os treinos já concluídos para o final da lista.
> - Alfabética: ordem dos treinos pelo nome ASC.
>
> Requisitos de comportamento:
>
> 1. Disponibilizar um controle de ordenação diretamente na tela de Treino, com acesso fácil e intuitivo.
> 2. Permitir alternar entre os critérios de ordenação sem alterar a estrutura ou os dados dos treinos.
>
> Objetivo: proporcionar maior flexibilidade e personalização na organização dos treinos, facilitando a visualização das atividades pendentes e permitindo que cada usuário organize sua rotina da maneira que preferir.

Complemento de 27/12/2026:

> deve haver uma opção de ordenação em que não leva em conta a semana, mas sim ordena de modo que os concluidos recentes vão pro final e os que foram concluidos mais no passado para o início, entendeu? tipo, eu concluo o push hoje e ele vai pro final da fila, a reordenando. então amanhã, o primeiro treino vai ser o que eu fiquei a mais tempo sem concluir

Virou a opção [Há mais tempo sem treinar](../decisoes/ordem-dos-treinos.md).

#### Situação atual

A "tela de Treino" foi entendida como a tela inicial (aba Início), que lista as divisões do plano ativo na ordem do plano. Essa é a ordem padrão. Os cartões não indicam se a divisão já foi feita.

#### Pontos a refinar

- **Concluído.** O plano não tem dias fixos, então falta definir até quando uma divisão conta como feita. Sugestão: a semana atual, com o início escolhido nas Configurações. Alternativa: a volta atual do plano, que recomeça quando todas as divisões são feitas.
- **Treino parcial e treino em andamento.** Definir se o parcial conta como concluído. Sugestão: conta, e o que está em andamento continua pendente.
- **Indicação no cartão.** Sem uma marca de concluído, a pessoa não entende por que o cartão mudou de lugar.
- **Ordem dentro de cada parte.** Sugestão: em "Concluídos por último", pendentes e concluídos mantêm entre si a ordem do plano.
- **Persistência.** Definir se a escolha fica guardada ao fechar o app e se entra no backup, o que mudaria o formato do arquivo.

#### Critérios de aceite iniciais

- O controle fica na própria tela, mostra a ordem em uso e oferece as três opções.
- Trocar a ordem não grava nada no plano, no editor, no treino em andamento nem no histórico; voltar à padrão restaura a ordem do plano.
- A ordem alfabética segue o português: acentos e maiúsculas não deslocam o nome, e nomes iguais mantêm a ordem do plano.
- Concluir um treino atualiza a lista em "Concluídos por último".
- Funciona em 320 dp, com fonte grande, TalkBack e nos temas claro e escuro.

## Subgrupos, máquinas, observações e resumo do treino (Henrique, 26/12/2026)

Registrado como UX-FB-42, depois do uso dos exercícios pai. Texto do pedido:

> eu acho que pode dar uma incrementada e uma especificada melhor nos subgrupos. também colocar observação opcional pra exercícío ou variação. talvez também especificar se a máquina tem lados independentes, se é anilha ou placa, etc. coisas do tipo. além disso, não gostei da solução do "Outro" nas opções. tipo, gostei da solução de não mostrar tudo e já ter configurações sugeridas, mas ficou muito feio do jeito que foi implementado. melhore. além disso, ao concluir o treino, aparece uns textos soltos informando da progressão. deveria ser algo mais visual, não desse jeito.

As escolhas feitas a partir dele estão na [decisão](../decisoes/detalhes-do-exercicio-e-resumo.md#escolhas-do-henrique).

Complemento do mesmo dia, com uma captura de "Cadastrar exercício":

> tire esse "Ordem do plano" da tela inicial ou coloque apenas um ícone discreto de sort. a UI dessa parte também tá uma bosta

Ficou o ícone, e a tela de cadastro foi [refeita](../decisoes/detalhes-do-exercicio-e-resumo.md#tela-de-cadastro).

Complemento de 27/12/2026, com capturas da folha de variação e de Estatísticas, Músculos:

> dê uma limpada nesses textos. acho que pra ter melhor UX/UI, vale a pena simplificar, usar hint com tooltip explicativo, coisas do tipo. a interface tem que ser a mais intuitiva possível sem ficar poluída. talvez colocar mais um step na parte de atribuição de exercício. sei lá, você é melhor que eu então ache a melhor solução possível. essa parte de selecionar o período nas estatísticas está estranha também, melhore

A folha passou a ter [duas etapas](../decisoes/detalhes-do-exercicio-e-resumo.md#folha-em-duas-etapas), e o período virou [um botão](../decisoes/estatisticas-interacao-e-dialogos.md#período-e-lista-de-músculos).

Complemento do mesmo dia:

> limpe ainda mais a base e verifique se contempla os principais exercícios de musculação. pode agrupar abdominais e incluir tiop específico na veriação. escada e esteira também não faz sentido. acho que remo também não. a ideia é realmente ser mais voltado a exercícios de força

Resultado no [catálogo v8](../decisoes/exercicios-pai-e-variacoes.md#catálogo-v8-só-exercícios-de-força). Bicicleta, elíptico e pular corda saíram pelo mesmo motivo.

### Limpar histórico (Henrique, 27/12/2026)

Registrado como UX-FB-43.

> inclua um botão de "autodestruição" nas configurações bem protegido, obviamente. é pra ser um "Limpa Histórico". organize a tela de configurações da melhor maneira possível e entenda onde é o lugar ideal para incluir essa opção

Regras em [Configurações](../decisoes/configuracoes-e-janelas.md#limpar-histórico).

Complementos do mesmo dia, com capturas das duas telas:

> aplique os mesmo principios de UX/UI nessa tela de boas-vindas. ta uma bosta

> ta meio feinha essa lista de plano prontos. dá um tapa

Resultado em [boas-vindas e planos prontos](../decisoes/configuracoes-e-janelas.md#boas-vindas-e-planos-prontos).

> deixe a parte de atribuição melhor, semelhante a como ta a parte de criação de variação. ta muito ruim desse jeito. também facilite e melhore a UX enormemenete. atualmente tem que clicar no input e digitar as séries. deveria ter como fazer isso mais raído e e de forma intuitiva. revise as variações. a pegada, dependendo do exercício, pode ser algo a parte.

Resultado em [meta em toques](../decisoes/detalhes-do-exercicio-e-resumo.md#meta-em-toques) e [pegada separada](../decisoes/exercicios-pai-e-variacoes.md#pegada-separada-da-variação).

> * ter tela para redirecionar para estatisticas completas (com botao de voltar no canto superior esquerdo para retornar a essa tela)
> * melhorar esse modal (alinhar limite de caracter na esquerda)
> * melhorar modal que aparece ao clicar em cima do exercício

> * fazer um botao diferente entre trocar exercicio e trocar variação. pode seguir o mesmo modelo atual, mas quero que sejam diferentes
> * alinhe left a descrição do input com a caixa do input. Esse desalinhamento é frequente nas implementacoes e quase sempre preciso pedir para você corrigir. Também adicione um ícone de + no "Novo" e avalie se faz mais sentido ele ser a primeira opção ou continuar sendo a última
> * ordene ASC as Pegadas [...]
> * dentro de Equipamento, para os sub-items (Polia, Máquina, Barra, Barra W, ...), gostaria que eles ficassem em ordem alfabética

> também melhore o modal de editar observação do exercício

> 1. alinhe o texto das caixinhas. numeros que nao sao dezenas nao estao centralizados
> 2. dá um destaque diferente ao "Editar exercício" pois olhando rápido ele parece ser só mais uma descrição
> 3. quero que os ícones fiquem assim
> 4. implemente esse visual do "+ Nova" em dropdowns que tenha a opção de adicionar um Novo. Nao precisa ser identico, onde tiver descrição pode manter ela, mas gostei da linha dividindo e do icone do +

> Pedi para ordenar ASC, mas quero que Um halter e Dois halteres fiquem juntos, nessa ordem

Resultado na [folha do exercício](../decisoes/detalhes-do-exercicio-e-resumo.md#folha-do-exercício-e-estatísticas-completas) e no [texto abaixo de um campo](../decisoes/configuracoes-e-janelas.md#texto-abaixo-de-um-campo).

### Cabeçalho do treino e outras ideias (Henrique e Rhuan, 28/12/2026)

Conversa enviada pelo Henrique com uma captura do treino em andamento, em que a Remada sentada ocupava três linhas de detalhes. A primeira parte virou o UX-FB-52.

Henrique:

> cara, to pensando em criar um item no menu ou um ícone de olhinho direto pra ver detalhes do exercício e deixar só o nome nessa tela, tlgd?

> ta meio poluído

> se pá botar o histórico no menu e o olho no lugar do histórico

> dá também pra deixar uma linha só, com um "+" caso seja muito grande ou omitir detalhes não tão importantes

> deixar só "Máquina", mas nos detalhes conseguir ver que é máquina de anilhas com lados independentes

> isso n é relevante na hora do treino, mas pode ser pra analisar posteriormente, então não acho que devemos retirar totalmente

Rhuan:

> Talvez um + embaixo ou limitar em uma linha e ter reticências no final, aí se o usuario clicar, mostra o texto completo

Retorno do Henrique em 29/12/2026, sobre a primeira versão:

> ficou uma bosta, tanto a visualização dos detalhes como na tela do treino. esse "i" no exercício também ficu ruim.

Entre dois desenhos, ele escolheu "Nome e uma linha", com a nova folha de detalhes e sem o "i".

Resultado em [No treino em andamento](../decisoes/caracteristicas-da-variacao.md#no-treino-em-andamento).

As outras ideias, enviadas pelo Henrique na mesma conversa, foram registradas como UX-FB-53, 54 e 55, sem autorização de implementação:

> Aba de Plano nas estatísticas para mostrar informações sobre o plano, principalmente numero de series por musculo (nivel macro e nivel detalhado)

> Implementar nas configurações se o usuario deseja trabalhar com volume fracionado (0,5 serie para musculos antagonistas) ou com volume unico por exercício

> Nesse vies, opcao separada para trabalhar com subgrupos de grupos macros ou grupos unicos

> e bi-set, drop-set, etc

### Volume do plano (Rhuan e Henrique, 29/12/2026)

Conversa enviada pelo Henrique com uma captura da edição do plano "PPL UL", no treino Legs, de 19 séries. Refina o UX-FB-53, sem autorização de implementação.

Rhuan:

> Alguma visão pra ver o volume de treino de um plano (nível de músculo ou subgrupo)

> Na tela de um plano ou na estatísticas do plano

Henrique:

> a barrinha vertical peca do treino ativo

Rhuan:

> Só grupo macro

> E pega somente quando tem um treino registrado

> Talvez seria legal na tela de edição do plano

> Ter uma unica aba pra ver numero de serie dividido por grupo muscular, podendo alternar entre grupo pai e subgrupo

Refinamento registrado no backlog em 29/12/2026, antes da implementação:

**Pedido:** ver quantas séries o plano tem para cada músculo, enquanto ele é montado. O Rhuan sugeriu a tela de edição do plano, em uma única aba, com a troca entre grupo e subgrupo.

**O que falta hoje**

- A meta do plano só aparece como o traço vertical da aba Músculos, nas Estatísticas.
- Sem nenhum treino concluído, a aba não mostra nada.
- O traço existe só no grupo. Os subgrupos, no detalhe do músculo, não têm meta.
- Um plano que nunca foi ativo não aparece nas Estatísticas. Os que já foram só entram como [versão de comparação](../decisoes/versoes-do-plano.md).

**Proposta daquele momento**

- Duas abas na tela do plano: **Treinos**, a lista atual, e **Volume**.
- Em Volume, uma linha por músculo com o total de séries e a barra de diretas e indiretas da aba Músculos. No alto, a escolha entre **Grupos** e **Subgrupos**.
- Vale para qualquer plano, ativo ou não, sem depender de treinos feitos, e acompanha cada edição.
- A conta é a das Estatísticas: séries × participação e, no grupo, a maior participação entre os subgrupos.

Exemplo: o treino Legs da captura, com 19 séries e a participação do catálogo.

| Grupo | Séries | Subgrupos |
| --- | --- | --- |
| Quadríceps | 9 | Vastos 9, Reto femoral 3 |
| Glúteos | 7,5 | Glúteo máximo 4,5; Glúteo médio e mínimo 4,5 |
| Panturrilhas | 4 | Gastrocnêmio 4, Sóleo 4 |
| Posteriores de coxa | 3 | — |
| Adutores | 3 | — |

Com a [UX-FB-56](../decisoes/musculos-e-series-diretas.md), a abdução conta só em Glúteos, e a linha de Abdutores deixa de existir.

**A definir**

- **Período:** a soma é de uma volta por todas as divisões. Só equivale a uma semana para quem faz cada divisão uma vez.
- **Por divisão:** mostrar só o plano inteiro ou também cada treino.
- **Contagem:** com auxiliares em 0,5, como nas Estatísticas, ou só pelo principal. Depende da UX-FB-54.
- **Exercício marcado só no grupo:** no modo Subgrupos, aparece como "sem subgrupo", como já é no detalhe do músculo.

Sem mudança prevista em Room, backup ou catálogo.

Implementado na 1.2.0: [volume do plano](../decisoes/lado-meta-e-volume-do-plano.md#ux-fb-53-volume-do-plano).

### Legenda de parcial nas Estatísticas (Henrique, 29/12/2026)

Registrado como UX-FB-57. Autorizado e implementado em 31/12/2026, depois da 1.2.1.

> tirar legenda de parcial em estatísticas quando não há nenhum treino marcado como parcial

### Outro lado, meta no treino e volume (Henrique, 29/12/2026)

> tem que ter alguma opção (ativa por default) para que quando eu marco a (…) de um exercício unilateral de um lado, o outro já fica pré-preenchido com o mesmo tanto de carga e reps. como faço pra editar o descanso / range de um exercício no treino em andamento? não está intuitivo (…). além disso, implemente o mockup que seu fork criou. tudo isso vai entrar na 1.2.0.

O desenho citado é o da aba Volume (UX-FB-53). Os outros dois pedidos viraram UX-FB-62 e UX-FB-63. Resultado em [outro lado, meta no treino e volume do plano](../decisoes/lado-meta-e-volume-do-plano.md).

### Tela do exercício e martelo no Scott (Henrique, 29/12/2026)

> essa tela também ta horrosa, corrige aí da melhor maneira possível. aah, atualmente também eu não consigo colocar, por exemplo "Rosca Martelo no Scott" '-'

O print mostrava a tela do exercício Supino. Viraram UX-FB-64 e UX-FB-65. Resultado em [tela do exercício e Onde](../decisoes/tela-do-exercicio-e-onde.md).

### Desenhos da pegada e dos equipamentos, e cotovelo (Henrique, 30/12/2026)

> os elementos visuais da orientação da pegada estão esquisitos. também não daria pra fazer algo semelhante com os equipamentos?

> a abertura da pegada em relação ao caminho do cotovelo ta estranho. uma pegada fechada neutra já não implica cotovelo indo até o quadril na remada baixa?

Viraram UX-FB-66 e UX-FB-67. Resultado em [regras de participação](../decisoes/regras-de-participacao.md) e [cotovelo deduzido da pegada](../decisoes/caracteristicas-da-variacao.md#cotovelo-deduzido-da-pegada).

### Revisão científica independente (Henrique, 30/12/2026)

> agora gere um .md contendo absolutamente tudo pro meu gpt avaliar se o sistema está realmente coerente com o que há de maior respaldo científico

O Henrique trouxe a revisão e aprovou aplicar tudo o que foi aceito dela: cerca de 20 regras e os quatro planos prontos. Virou a UX-FB-68. Resultado, com o que não foi adotado, em [revisão científica](../decisoes/regras-de-participacao.md#7-revisão-científica-ux-fb-68). As ideias que ficaram para depois são a UX-FB-69 e a UX-FB-70.

### Cores do treino e textos de Ajustes (Henrique, 30/12/2026)

> essa coloração ta muito estranha no tema claro.

> a tela de configurações ta com textos explicativos demais, em especial na tela de backup. passá-los pra tooltips, a não ser que seja um aviso realmente importante se segurança ou coisa do tipo

Viraram UX-FB-71 e UX-FB-72. Resultado em [no treino em andamento](../decisoes/caracteristicas-da-variacao.md#no-treino-em-andamento) e [explicações e avisos](../decisoes/configuracoes-e-janelas.md#explicações-e-avisos).

### Lógica invertida para a ajuda da máquina (Henrique, 30/12/2026)

> Graviton. Inclusive, incluir lógica invertida para exercícios em que "mais carga deixa mais leve"

Virou a UX-FB-73. Resultado em [menos ajuda é evolução](../decisoes/regras-de-participacao.md#menos-ajuda-é-evolução-ux-fb-73).

### Patch 1.2.1 (Henrique, 31/12/2026)

> - Lógica de "carga invertida";
> - split -> volume -> select de split: tirar "Só" e permitir seleção múltipla (Filtrar só por upper e pull, por exemplo);
> - split -> volume: expansão de um grupo / subgrupo: texto corrido, pouco visual. Refazer, bem intuitivo;
> - Tirar "Ver detalhes" dos 3 pontinhos;
> - Mensagem de falha de backup muito feia e jogada de qualquer jeito;
> - "Por que esses músculos" não colapsa, apenas expande. Corrigir e melhorar UI

O terceiro item está resumido. Viraram UX-FB-73 a 78, nesta ordem. Resultado no [backlog](../produto/BACKLOG-UX.md#implementados-na-121).

### Anotações com foto e vídeo (Henrique, 31/12/2026)

Registrado como UX-FB-79 e UX-FB-80, sem autorização de implementação.

> - Melhorar sistema de anotações;
> - Permitir criar foto ou vídeo pelo app -> mídia vai pra uma pasta com o nome LogGym com .nomedia pra não poluir galeria. Tirar foto da configuração do equipamento ou vídeo de alguma coisa específica seria bem últil. botão sutil pra adicionar mídia no momento de criar uma observação / anotação.
