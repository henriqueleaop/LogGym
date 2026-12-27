# Versões do plano e meta de cada época

UX-FB-40, pedido do Henrique em 25/12/2026, com plano aprovado por ele na mesma data. Muda o Room (v13) e o backup (v13).

## Problema

A aba Músculos comparava qualquer período com o plano ativo de hoje. Quem trocava 10 séries de costas por 15 via os meses anteriores como se a meta sempre tivesse sido 15. A aba Plano e o detalhe do treino não tinham esse erro: usam a cópia do [previsto](treino-planejado.md) feita ao iniciar cada treino. Essa cópia não serve para Músculos, porque não diz qual era o plano inteiro nem quando ele mudou.

## Escolhas do Henrique

| Tema | Decisão |
| --- | --- |
| Padrão | Cada período é comparado com a meta que valia nele |
| Seletor | Permite comparar com uma versão específica do plano |
| Período | Escolher uma versão leva o período para as datas em que ela valeu |

## Quando nasce uma versão

| Tema | Regra |
| --- | --- |
| Conteúdo | Exercícios e séries do plano ativo. Nome, cor, ordem, divisão, repetições e descanso não criam versão, porque não mudam o volume |
| Momento | Na mesma transação que muda o plano ou troca o plano ativo |
| Edições seguidas | Sem treino iniciado desde o começo da versão vigente, ela é atualizada no lugar. Ajustar dez exercícios gera uma versão, e não dez |
| Mudança desfeita | Voltar ao conteúdo anterior, sem treino no meio, remove a versão nova e reabre a anterior |
| Sem plano ativo | A versão vigente termina e o intervalo fica sem meta |
| Plano ou exercício excluído | As versões continuam, com o nome e a classificação gravados |

## Meta do período

| Tema | Regra |
| --- | --- |
| Conta | Média das metas, ponderada pelos dias em que cada uma valeu. 14 dias com 10 e 14 com 15 dão 12,5 |
| Dia da mudança | Vale a versão que estava em vigor no fim do dia |
| Dias sem registro | Saem da média. Se nenhum dia do período tem registro, não há marca do plano |
| Classificação muscular | A atual do exercício, ou a gravada se ele não existe mais |
| Gráfico semanal | Um traço por semana, com o valor no toque e no TalkBack. Por mês não há traço, porque a meta é semanal |
| Versão escolhida | Vale para qualquer período até ser limpa. O detalhe do músculo abre com a escolha da lista, e mudar nele não altera a lista |

**Limite:** mudanças feitas antes desta entrega não podem ser recuperadas. Ao atualizar, o app grava o plano ativo como primeira versão. Quando parte do período é anterior a ela, a tela informa desde quando há metas.

## Dados

- Room v13: `plan_versions` e `plan_version_exercises`, com migração 12→13. As referências ao plano e ao exercício são fracas.
- `PlanVersionRecorder` compara o plano ativo com a versão vigente dentro da transação de cada escrita. `PlanTargets`, no domínio, faz a média.
- Backup v13: as versões fazem parte do histórico e ficam fora do backup sem histórico. Arquivos v2–v12, ou sem histórico, começam com uma versão do plano ativo na data do arquivo.
- O arquivo é recusado se tiver mais de uma versão vigente, períodos sobrepostos ou fim antes do início.
- O app 0.10.0 não abre arquivos v13.

## O que substitui

- [Telas de estatísticas](estatisticas.md): a linha "Plano" de Músculos, que usava o plano ativo atual. O histórico de mudanças do plano deixa de estar fora do escopo.
