# Configurações agrupadas, semana com sete dias e padrão das janelas

UX-FB-37, 38 e 39, pedidos do Rhuan em 25/12/2026, com plano aprovado pelo Henrique na mesma data.

## Configurações

| Grupo | Conteúdo |
| --- | --- |
| Geral | Tema e início da semana, cada um em uma linha com o valor atual e a lista de opções |
| Treino | [Ordem dos treinos](ordem-dos-treinos.md), pré-preenchimento e som do descanso |
| Dados e backup | Backup automático com a situação, exportar e importar |

- Tudo continua em uma tela só. Com fonte grande, o valor desce para a linha de baixo.
- "Fazer backup agora" fica na tela do backup automático, que usa os mesmos grupos e linhas.
- Exportar pergunta o conteúdo e o formato em uma janela com Cancelar e Exportar. Antes, "Sem histórico" ocupava o lugar do Cancelar.

## Início da semana

As opções passam de três para os sete dias, na ordem de domingo a sábado. O padrão continua segunda-feira. O backup aceita os quatro dias novos a partir da v13; em arquivos v11 e v12 eles continuam recusados.

## Janelas

- Janelas e folhas inferiores têm cantos de 16 dp, em um só lugar: `shapes.extraLarge`. Antes, 28 dp.
- As folhas inferiores usam `LogGymSheet`: mesma alça, título, margens e área do teclado.
- Valem as demais regras das [janelas](estatisticas-interacao-e-dialogos.md#janelas): Cancelar sempre no mesmo lugar e cor de erro só no que apaga ou descarta.

## O que substitui

- [Início da semana](inicio-da-semana.md): a lista de três opções.
- [Interação e janelas](estatisticas-interacao-e-dialogos.md#janelas): o arredondamento de 28 dp.
