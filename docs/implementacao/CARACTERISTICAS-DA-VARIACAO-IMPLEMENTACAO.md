# Implementação: características da variação e tela de Exercícios

Registro de 28/12/2026. UX-FB-47 (parte 2), 48 e 49, na branch `feature/UX-FB-48-caracteristicas-da-variacao`, criada a partir de `fix/UX-FB-44-47-backup-e-telas`. Decisão: [características da variação](../decisoes/caracteristicas-da-variacao.md).

## Alterações

- **Modelo:** `VariationTraits`, no domínio, com forma única de gravação. `VariationKey`, `VariationOptions` e `VariationNames` passam a considerá-la.
- **Dados:** migração 15→16, `NativeExercises.separateTraits` para o que já existia, `NativeField` novo e backup v16.
- **Título curto:** `Exercise.title`, calculado ao ler o banco. `ExerciseTitle` e `titleLine`, em `ui/components`, são usados por todas as telas.
- **Folhas de troca:** `ExerciseLibrary.alternativesTo` escolhe as alternativas, e `ExerciseDao.observeTraining` traz último treino, melhor série e quantidade de treinos.
- **Tela de Exercícios:** `LibraryFilter` guarda ordem e filtros, que sobrevivem à rotação e ao processo encerrado.

## Verificação automática

Windows 11, em 28/12/2026.

| Verificação | Resultado |
| --- | --- |
| `assembleDebug`, `lintDebug`, `assembleDebugAndroidTest` | Sucesso. Lint com 0 erros e 28 avisos |
| `testDebugUnitTest` | 810 testes, 0 falhas, 0 erros e 3 ignorados (geradores de massa de teste, que só rodam por comando próprio) |
| Suíte instrumentada | 376 testes em 411 dp e 376 em 320×640 dp, sem falhas |
| Mutações: identidade com características, conversão na migração, título curto de nome digitado, soma dos filtros e exercício atual entre as alternativas | As cinco foram detectadas e desfeitas |

- Um teste novo da tela de Exercícios falhou uma vez porque aceitava o estado de carregamento. A espera foi corrigida; a classe passou cinco vezes seguidas com a suíte inteira rodando ao lado.
- Emuladores com API 37, sem janela. A CI usa API 35 e não rodou nesta branch.

## Dados reais e atualização

- **Atualização da 1.0.0:** com 202 treinos e 2.949 séries, a versão nova foi instalada por cima. Todos os valores das tabelas ficaram iguais; só a coluna nova foi acrescentada.
- **Backup:** seis arquivos (v12, v13, v14 e v15, entre eles os do Henrique) foram importados pela versão antiga e pela nova. Exercícios, treinos, séries, volumes e planos foram iguais nas duas. Exportar e importar no v16 também preservou tudo, com e sem histórico.

## Verificação no emulador

Folhas de troca, cadastro, plano e tela de Exercícios revisados por captura: claro com fonte 1× em 411 dp, escuro com 1,5× em 411 dp e escuro com 1,3× em 320 dp.

## Ajustes da homologação

Pedidos do Henrique em 28/12/2026, depois de instalar a 1.1.0: [nomes curtos, cor do treino e ordem só no Início, observação atrás de um ícone no treino e variações agrupadas pelo exercício pai](../decisoes/caracteristicas-da-variacao.md#ajustes-depois-do-primeiro-uso).

- `cardTitles` e `recordedCardTitles` montam os nomes do Início; `LibraryFilter.groups` monta a lista agrupada; `ExerciseBaseRoute` pode levar a variação cujos detalhes abrem.
- Sem mudança no Room, no backup nem no catálogo. A preferência da ordem dos treinos continua a mesma.
- **Testes:** 812 de unidade, sem falhas e com os mesmos 3 ignorados; 376 de tela em 411 dp e 376 em 320×640 dp, sem falhas; lint com 0 erros.
- **Capturas:** claro com fonte 1× em 411 dp e escuro com 1,3× em 320 dp.

## Participação muscular (UX-FB-50)

[Decisão, critérios e fontes](../decisoes/participacao-muscular.md). Catálogo v10, com 154 das 288 variações revistas.

- **Testes:** 816 de unidade, sem falhas e com os mesmos 3 ignorados; 378 de tela em 411 dp e 378 em 320×640 dp (API 37), sem falhas; lint com 0 erros.
- **Mutações:** tratar a revisão como parte da v9 derrubou 5 testes; devolver o gastrocnêmio à panturrilha sentada derrubou 1.
- **Atualização:** por cima do catálogo v9, com 202 treinos e 2.949 séries, só mudou a participação de 12 exercícios em uso.

### Correção da revisão (catálogo v11)

O Henrique apontou erros na v10: reto femoral no leg press e remada aberta com mais dorsais que parte superior das costas. A v11 corrigiu 72 variações: leg press, afundos, remadas, barra fixa, terra, extensão lombar, tríceps testa e roscas. Na massa de dados dele, seis exercícios mudaram, e as demais tabelas ficaram iguais.

## Participação na troca e filtros em uma linha (UX-FB-51)

[Folha de troca](../decisoes/caracteristicas-da-variacao.md#participação-na-troca) e [tela de Exercícios](../decisoes/caracteristicas-da-variacao.md#tela-de-exercícios). Sem mudança no Room nem no formato do backup.

- **Mesmas linhas:** `VariationRows` passa a servir o cadastro e a escolha; as caixinhas antigas saíram.
- **Participação:** `ParticipationGroup` mostra e edita. `ExerciseChoice.Existing` leva a participação nova, e `VariationStore` a grava na mesma transação da troca. Num nativo, os campos ficam marcados como alterados, então a sincronização do catálogo não os desfaz.
- **Na própria variação**, o treino em andamento e o histórico mantêm o mesmo item, com as mesmas séries.
- **Filtros:** `MuscleGroupFilters` é usado na lista, na escolha de exercício e nas Estatísticas.
- **Testes JVM e lint:** 819 casos, 0 falhas, 0 erros e 3 ignorados; lint com 0 erros e 28 avisos.
- **Testes de tela (320 e 411 dp):** na execução completa, 378 de 380 passaram em cada tamanho. As duas falhas eram expectativas antigas dos testes: esperar a contagem no alto da lista já rolada, o rótulo "Halteres", hoje "Dois halteres", e o texto do rodapé de uma variação que já está no treino. Corrigidas, as duas classes passaram inteiras (24 de 24) nos dois tamanhos. A suíte completa não foi repetida depois disso; no app, só saíram um texto e imports sem uso.
- **Mutações:** quatro, todas detectadas e desfeitas: tratar a v11 como parte da v10, não marcar a participação do nativo, levar o que foi digitado para outra variação e recriar o item ao mudar só a participação.

Aparelho físico, TalkBack e revisão do catálogo por profissional dependem da [homologação](../homologacao/HOMOLOGACAO-CARACTERISTICAS-DA-VARIACAO.md).

