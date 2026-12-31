# S20: caderninho de anotações, cores e reordenação das divisões

Registro: 20/12/2026. Pedidos UX-FB-24, 25 e 26 do responsável (Rhuan), com plano aprovado na mesma data. Implementado na branch `feature/S20-anotacoes-cores-divisoes`, criada de `origin/main` em `413e473` (0.8.0). Não inclui push, PR, merge, mudança de versão ou release (ver [TAREFAS](../projeto/TAREFAS.md#aprovação-e-integração-de-pull-requests)).

## Decisões do responsável

- **Caderninho ao lado do histórico.** A alça de arrastar vai um pouco para a esquerda, alinhada com o quadro da série 1, para sobrar espaço para o nome.
- **O caderninho vale no treino em andamento e no detalhe do treino concluído.**
- **Cores antigas não mudam.** Divisões e treinos mantêm a cor exata que mostravam, inclusive os que usavam a cor automática.
- **Cor personalizada igual nos dois temas.**

## UX-FB-26: reordenação das divisões

- As setas do editor de plano continuam iguais. A divisão desliza para a nova posição (`animateItem`), recebe o mesmo destaque de quando é criada (some sozinho em 2,8 s) e a lista rola só o necessário para mostrá-la inteira. Se o card for mais alto que a tela, a lista mostra o topo.
- Como na S18 para exercícios, o destaque só aparece **depois** que a nova ordem é gravada. Se a gravação falhar, não há destaque, e a lista mostra a ordem gravada.
- O TalkBack anuncia "Movida para a posição N".
- Sem mudança de dados.

## UX-FB-24: caderninho de anotações

- **Botão.** Um ícone de caderno fica entre o histórico e os três pontos, cheio quando o exercício tem anotação neste treino. O TalkBack lê "Anotações de X" ou "Anotações de X, com anotação".
- **Saiu:** o texto da anotação abaixo do nome e o item "Anotação" do menu de três pontos. A folha de histórico do exercício continua mostrando a anotação de cada treino.
- **Folha do caderninho** (com fonte grande, Salvar desce para a linha de baixo):
  1. **Neste treino:** campo editável com até 300 caracteres, com Salvar e Remover, como o diálogo anterior. O contador fica alinhado com a borda esquerda do campo.
  2. **Anotações anteriores:** só leitura, da mais recente para a mais antiga, com data e treino. Carrega 20 por vez com "Ver mais", e mostra carregando, vazio e erro com nova tentativa. Respostas atrasadas de um exercício anterior são descartadas.
- **Quais anotações entram:** treinos **concluídos**, mesmo exercício (`exercise_id`), anotação não vazia. No treino em andamento, o rascunho não entra porque não está concluído. No detalhe do histórico, entram só os treinos anteriores ao aberto, pela ordem (início, sessão, ocorrência). Exercício excluído (sem `exercise_id`) mostra só a anotação deste treino.
- **Histórico:** o caderninho abre mesmo fora da edição, só para leitura. Editar a anotação continua exigindo "Editar treino".
- **Alça de arrastar:** mantém o alvo de toque de 48 dp, mas ocupa 28 dp no layout. O desenho é deslocado 7 dp para a esquerda, de modo que a primeira coluna de pontos fica na borda esquerda do quadro da série 1. O nome ganha 20 dp.
- Sem mudança de dados: a anotação já estava em `session_exercises.note`. A observação fixa do exercício (RF-133) não entra no caderninho.

## UX-FB-25: cores das divisões

### Representação

- A cor passa a ser **RGB `0xRRGGBB`**, gravado nas mesmas colunas `workouts.color` e `sessions.workout_color`. Não há mais índice nem "automática": todo registro novo tem cor.
- A regra antiga fica congelada em `LegacyWorkoutColors`: as 20 cores claras e as 20 escuras e a regra da automática, ou seja, o índice gravado, senão a posição da divisão (módulo 16), senão o hash do nome. É a única conversão, usada na migração, na importação de backups antigos e ao ler registros nulos.
- **Tema escuro.** As 20 cores antigas continuam com a variante escura que tinham. As cores novas e as personalizadas aparecem iguais nos dois temas.
- **Divisão nova** (inclusive nos modelos de plano) recebe a primeira cor da paleta nova que nenhuma outra divisão do plano usa. Se todas estiverem em uso, recomeça a partir da primeira. A mesma cor pode ser usada por mais de uma divisão.
- Trocar a cor continua valendo para os treinos já feitos daquela divisão, inclusive o rascunho (regra da 0.6.1).
- Cor fora de 0 a 0xFFFFFF é recusada pelo repositório ("Cor inválida").

### Paleta

24 tons médios, em 5 colunas, nesta ordem: Vermelho, Laranja, Âmbar, Oliva, Verde-folha, Verde, Esmeralda, Petróleo, Ciano, Azul-oceano, Azul, Índigo, Lavanda, Violeta, Orquídea, Magenta, Rosa, Framboesa, Marrom, Areia, Ardósia, Malva, Cinza e Grafite.

- Cada cor tem contraste de pelo menos 3:1 contra a superfície clara e contra a escura do tema, conferido em teste.
- Nenhuma cor é igual a uma das 20 antigas, então uma cor antiga nunca é tratada como nova no tema escuro.

### Telas

- **Acesso:** o lápis ou o círculo da cor, à esquerda do nome da divisão, abrem a mesma edição. O círculo tem alvo de 48 dp e o TalkBack lê "Cor de X". Isso revê a S18, em que o círculo só identificava a divisão.
- **"Editar divisão":** nome e grade, sem "Automática". A grade mostra a paleta, depois as cores de fora da paleta já usadas no plano e a cor atual (sem repetir), e por fim o "+". A cor selecionada tem contorno e um símbolo de confirmação claro ou escuro conforme o fundo. Cada amostra tem nome para o TalkBack e é lida como opção selecionável.
- **"Cor personalizada"** (pelo "+"), feito em Compose, sem biblioteca: área de saturação e brilho (toque e arraste), controle de matiz, prévia, campo "Hexadecimal" (`#RRGGBB`) com validação imediata, Cancelar e Salvar. O estado sobrevive à rotação, e o seletor continua por cima de "Editar divisão" quando a tela é recriada. Com o teclado aberto, o diálogo encolhe acima dele e o campo do código volta à vista. Salvar volta para "Editar divisão" com a cor selecionada. A gravação acontece no Salvar de "Editar divisão", junto com o nome. Cancelar em qualquer um dos dois não muda nada.

### Dados e compatibilidade

- **Room v10.** A migração 9→10 converte, em Kotlin e de forma explícita, cada divisão e cada treino para o RGB que a tela mostrava. Nos treinos, a posição é a da divisão de origem e, sem ela, o nome. O esquema das tabelas não muda. Sem fallback destrutivo.
- **Backup v9.** `color` e `workout_color` são RGB obrigatórios de 0 a 0xFFFFFF. Arquivos v2–v8 continuam importáveis: a cor (índice de 0 a 19 ou nula) é convertida depois da leitura, pela mesma regra da migração. O app 0.8.0 não abre arquivos v9.
- Nada muda em DataStore, catálogo, rascunho, histórico ou volume. A mudança de catálogo e volume da 0.8.1 tem [decisão própria](duas-polias.md).

## Verificação e homologação

Resultados e matriz no [registro de implementação](../implementacao/S20-IMPLEMENTACAO.md). Roteiro para o responsável na [homologação](../homologacao/HOMOLOGACAO-S20.md), aprovada em 20/12/2026 com três ajustes já incluídos acima.
