# Implementação: versões do plano, ordem dos treinos, Configurações e janelas

Registro de 25/12/2026. Branch `feature/UX-FB-37-40-ajustes-e-versoes-do-plano`, sobre `dcf1dad` (0.10.0). Decisões: [versões do plano](../decisoes/versoes-do-plano.md), [ordem dos treinos](../decisoes/ordem-dos-treinos.md) e [Configurações e janelas](../decisoes/configuracoes-e-janelas.md).

## Alterações

- **Dados:** Room v13, com `plan_versions` e `plan_version_exercises`, e migração 12→13. Backup v13, com as versões, os sete dias da semana e a ordem dos treinos. Catálogo sem mudança.
- **Regras:** `PlanVersionRecorder` grava as versões na transação de cada escrita do plano; `PlanTargets` e `WorkoutOrdering` são funções puras.
- **Telas:** "Comparar com" e o traço da meta por semana em Músculos; ordem dos treinos no Início; Configurações em três grupos; janelas e folhas com cantos de 16 dp.

## Verificação automática

Windows 11, em 25/12/2026.

| Verificação | Resultado |
| --- | --- |
| `assembleDebug`, `lintDebug`, `assembleDebugAndroidTest` | Aprovados; lint com 0 erros e 28 avisos |
| `testDebugUnitTest` | 719 testes, 0 falhas, 0 erros, 2 ignorados (geradores de demonstração e de carga) |
| Suíte instrumentada | 348 testes aprovados em cada um dos dois tamanhos, sem falhas |

Emuladores com API 37, criados para este teste e sem janela, um em 411 dp e outro em 320×640 dp. A CI usa API 35 e não rodou nesta branch.

**Falhas nas rodadas anteriores**

- `BackupFlowTest` e dois casos de `StatisticsTabsFlowTest` esperavam textos e regras antigos. Foram ajustados: o grupo agora se chama "Dados e backup", o balão do gráfico mostra a meta, e um mês sem meta registrada não lista mais o músculo sem séries.
- `OnboardingPlanCreationFlowTest` excedeu o tempo em um emulador com janela, no qual outros testes chegaram a levar mais de 2 minutos. No mesmo emulador, sem janela, passou três vezes seguidas, em 16 a 36 s.

**Mutações:** sete regras quebradas de propósito, todas detectadas: média por dias, versão inicial já treinada, dias da semana por versão do arquivo, versões sobrepostas, versão inicial no arquivo sem histórico, treino parcial como concluído e semana fixa na ordenação.

## Uso com a massa de testes

`DemoBackupGenerator` ([como gerar](../demo/README.md)) criou um ano de uso com 201 treinos, 2.945 séries, 7 versões do plano e duas semanas sem plano, além de parciais, trocas, exercícios pulados e acrescentados, unilateral, tempo e grupo personalizado. Os valores foram comparados com uma conta em Python feita sobre o arquivo, sem usar o código do app.

| Verificação | Resultado |
| --- | --- |
| Costas em 30 e 90 dias | Séries e metas iguais à conta: 20,8 com plano 14,2; 16,7 com plano 12,8 |
| As sete versões, em Costas | Metas iguais à conta: 14,5; 12,5; 9,5; 9; 9,5; 16,5 e 10,5 |
| Aumentar 5 séries de costas no plano | De 01/04 a 31/05 a meta era 11,7 e continuou 11,7. Em 7 dias passou a 15,2, a média ponderada esperada |
| Duas edições seguidas | Uma versão nova |
| Período sem plano | Sem séries e sem meta |
| Ordem dos treinos | As três opções corretas. A divisão com treino só na semana anterior ficou entre as pendentes |
| Semana iniciada na quinta | "Esta semana" e gráfico começando na quinta |
| Atualizar da 0.10.0 por cima, com 84 treinos | As oito tabelas de planos, exercícios e treinos idênticas; versão inicial criada |
| Importar um arquivo v12 | 84 treinos e 1.288 séries, e aviso de desde quando há metas |
| Exportar, alterar e restaurar | As 11 tabelas e as preferências iguais às exportadas |
| Encerrar o processo durante um treino | Treino em andamento preservado |
| Girar a tela com uma janela aberta | Janela mantida |
| Abrir as Estatísticas com um ano de dados | Conteúdo estável em até 1,2 s, em uma medição no emulador |
| Falhas no logcat | Nenhuma nos fluxos de exportar, restaurar, encerrar o processo e girar a tela |

Telas revistas em 320 dp: Início, Músculos, detalhe, Configurações, exportar, comparar, datas, meta do exercício, série, anotação e histórico do exercício. Início, Configurações, Músculos, exportar e comparar também em tema escuro com fonte 2×, e o detalhe do músculo com fonte 1,3×. Foram corrigidos o espaço entre opções de duas linhas, o alinhamento do controle de ordem e o ícone de informação das Configurações.

## Limites

- TalkBack e aparelho físico não foram testados; estão no [roteiro](../homologacao/HOMOLOGACAO-VERSOES-DO-PLANO.md).
- Com fonte 2× em 320 dp, nomes longos de exercício ainda quebram no meio da palavra no Início. Esta entrega não mexe nesse trecho da tela.
