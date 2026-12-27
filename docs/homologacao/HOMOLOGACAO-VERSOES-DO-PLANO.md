# Homologação: versões do plano, ordem dos treinos, Configurações e janelas

Situação: **aprovada pelo responsável (Henrique) em 27/12/2026**, em aprovação geral, sem marcação item a item. Sai na 1.0.0. Regras em [versões do plano](../decisoes/versoes-do-plano.md), [ordem dos treinos](../decisoes/ordem-dos-treinos.md) e [Configurações e janelas](../decisoes/configuracoes-e-janelas.md).

O APK de debug só instala por cima de outro APK de debug feito no mesmo computador. Se o Android recusar, **não desinstale: isso apaga os dados**. Use um emulador e importe nele um backup manual. Um backup feito nesta versão não abre na 0.10.0. Marque cada item com OK, Falhou ou Não testado.

## Meta de cada época

| # | Passo | Esperado |
| --- | --- | --- |
| V01 | Em Estatísticas, Músculos, escolha datas de um mês passado e anote o valor do plano de Costas. No plano ativo, aumente as séries de um exercício de costas, faça um treino e volte às mesmas datas | O valor do plano daquele mês não mudou |
| V02 | Escolha 7 dias | O plano já considera a meta nova nos dias em que ela vale |
| V03 | Toque em "Versão do plano" e escolha uma versão antiga | O período vai para as datas dela, e o plano usa as séries dela |
| V04 | Com a versão escolhida, mude o período e abra Costas | A versão continua; o detalhe abre com a mesma escolha |
| V05 | Limpe a comparação | Volta à meta de cada época |
| V06 | No detalhe, toque em uma coluna do gráfico semanal | Mostra a semana, as séries e a meta daquela semana |
| V07 | Altere as séries de três exercícios seguidos, sem treinar | Aparece uma versão nova, e não três |

## Ordem dos treinos

| # | Passo | Esperado |
| --- | --- | --- |
| V08 | No Início, escolha Concluídos por último e finalize um treino completo | A divisão vai para o fim, com "Feito nesta semana" |
| V09 | Finalize outro como parcial | A divisão continua entre as pendentes |
| V10 | Escolha Alfabética e abra o plano | O Início muda; a ordem no plano é a mesma de antes |
| V11 | Confira Configurações, Treino, Ordem dos treinos | A mesma escolha do Início |

## Configurações e janelas

| # | Passo | Esperado |
| --- | --- | --- |
| V12 | Abra Configurações | Três grupos, cada opção com o valor atual |
| V13 | Escolha quinta-feira como início da semana | Calendário, "Esta semana" e estatísticas passam a começar na quinta |
| V14 | Exporte um backup sem histórico, cancele, e exporte um completo | Cancelar não gera arquivo; o completo é salvo |
| V15 | Abra janelas e folhas inferiores: nome do plano, filtro, datas, anotação, histórico do exercício | Mesmo canto, margens e lugar do Cancelar |

## Verificação humana

| # | Passo | Esperado |
| --- | --- | --- |
| V16 | Com TalkBack, percorra Configurações, Versão do plano, ordem dos treinos e o gráfico semanal | Cada controle diz o nome, o valor e o que faz |
| V17 | Use o app em um aparelho físico, com fonte grande e tema escuro | Nada cortado ou sobreposto |
| V18 | Restaure um backup da 0.10.0 | Os dados voltam. A tela informa desde quando há metas |
