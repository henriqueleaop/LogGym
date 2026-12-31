# Configurações agrupadas, semana com sete dias e padrão das janelas

UX-FB-37, 38 e 39, pedidos do Rhuan em 25/12/2026, com plano aprovado pelo Henrique na mesma data.

## Configurações

| Grupo | Conteúdo |
| --- | --- |
| Treino | [Ordem dos treinos](ordem-dos-treinos.md), pré-preenchimento e som do descanso |
| Geral | Tema e início da semana, cada um em uma linha com o valor atual e a lista de opções |
| Backup | Backup automático com a situação, exportar e importar |
| Apagar dados | [Limpar histórico](#limpar-histórico) |

A ordem mudou em 27/12/2026: do que mais se ajusta ao que quase nunca se usa. O que apaga dados fica por último e separado do backup. As explicações ficaram mais curtas.

- Tudo continua em uma tela só. Com fonte grande, o valor desce para a linha de baixo.
- "Fazer backup agora" fica na tela do backup automático, que usa os mesmos grupos e linhas.
- Exportar pergunta o conteúdo e o formato em uma janela com Cancelar e Exportar. Antes, "Sem histórico" ocupava o lugar do Cancelar.

### Explicações e avisos

UX-FB-72, pedida pelo Henrique em 30/12/2026: a tela tinha texto explicativo demais, principalmente a de backup.

- **No "i":** o que só explica uma opção, em Ajustes, no backup automático e em Exportar. Tocar no "i" não muda a opção.
- **Sempre à vista:** arquivo sem criptografia, cópias antigas que são apagadas, o que será substituído ou removido, a situação do backup e os erros.
- **Na escolha do destino**, a frase curta de cada opção continua, porque é ela que diferencia pasta e arquivo único.
- **Posição:** nas linhas de escolha e de chave, o "i" fica na ponta direita. Perto do centro, ele recebia o toque de quem queria marcar a opção.
- "Início da semana", "Som ao concluir descanso" e os tipos `.loggym` e `.txt` perderam a explicação própria. A dos tipos está em "Tipo do arquivo".
- "Sobre backup e restauração" deixa de ser uma janela e passa a ser um "i" como os outros.

### Falhas do backup

UX-FB-77, pedida pelo Henrique em 31/12/2026, para a 1.2.1: a falha era uma frase vermelha solta, longe da ação que a resolvia.

- **Um bloco só**, com contorno de erro: o problema em poucas palavras, o que fazer e, embaixo, os botões que resolvem. Vale para o backup manual e para o automático.
- **Em Ajustes**, a linha do backup automático traz só o nome do problema. A orientação fica na tela dele.
- **Falha do backup manual** pode ser fechada no "X".
- **Ver o que aconteceu** lista causa, data, etapa, permissão, código do erro e versão, um por linha. Copiar continua levando tudo.
- **"Nada foi alterado"** passa a ser o título quando a escolha de um destino é recusada.

## Limpar histórico

UX-FB-43, pedido do Henrique em 27/12/2026: uma "autodestruição" bem protegida. Sem mudança no Room nem no formato do backup.

| Tema | Regra |
| --- | --- |
| O que sai | Todos os treinos concluídos, com séries, recordes e evolução. Não há como desfazer |
| O que fica | Planos e suas versões, exercícios, observações, configurações e o treino em andamento |
| Antes de tocar | A linha mostra quantos treinos existem. Sem treinos, fica desativada |
| Na janela | Quantidade e datas do que será apagado, o que continua e **Exportar backup antes** |
| Confirmação | O botão só funciona depois de digitar LIMPAR. Maiúsculas e minúsculas valem igual |
| Backup automático completo | Fica pausado, como após uma restauração. A última cópia só é trocada quando a pessoa toca em "Gravar dados atuais" |
| Backup automático sem histórico | Continua, porque a cópia não leva treinos |
| Depois | A linha informa quantos treinos foram apagados. "Desfazer" de uma exclusão anterior deixa de valer |

A pausa é gravada antes de apagar. Se o app fechar no meio, o backup automático continua pausado.

## Boas-vindas e planos prontos

UX-FB-43, pedidos do Henrique em 27/12/2026.

- **Boas-vindas:** título "Escolha seu plano", os quatro planos e "Pular" no alto. Tocar em um plano marca e mostra as divisões dele; "Usar este plano" fica sempre à vista. Antes, um toque já criava o plano.
- **Planos prontos**, em Planos: a mesma lista, em uma folha, no lugar da janela.
- O aviso de saúde continua no fim da tela de boas-vindas.

## Início da semana

As opções passam de três para os sete dias, na ordem de domingo a sábado. O padrão continua segunda-feira. O backup aceita os quatro dias novos a partir da v13; em arquivos v11 e v12 eles continuam recusados.

## Janelas

- Janelas e folhas inferiores têm cantos de 16 dp, em um só lugar: `shapes.extraLarge`. Antes, 28 dp.
- As folhas inferiores usam `LogGymSheet`: mesma alça, título, margens e área do teclado.
- Valem as demais regras das [janelas](estatisticas-interacao-e-dialogos.md#janelas): Cancelar sempre no mesmo lugar e cor de erro só no que apaga ou descarta.

### Texto abaixo de um campo

Pedido do Henrique em 27/12/2026: ajuda, contador e erro alinham com a borda esquerda da caixa, em todo o app. Os campos usam `SupportedField` no lugar do `supportingText` do Material, que tem recuo. Um teste recusa o parâmetro antigo.

## O que substitui

- [Início da semana](inicio-da-semana.md): a lista de três opções.
- [Interação e janelas](estatisticas-interacao-e-dialogos.md#janelas): o arredondamento de 28 dp.
