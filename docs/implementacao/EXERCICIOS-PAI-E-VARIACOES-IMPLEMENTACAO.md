# Implementação: exercícios pai e variações

Registro de 25/12/2026. Branch `feature/UX-FB-30-exercicios-pai-e-variacoes`, sobre `feature/UX-FB-37-40-ajustes-e-versoes-do-plano`. [Decisão](../decisoes/exercicios-pai-e-variacoes.md) e [lista de exercícios](UX-FB-30-LISTA-DE-EXERCICIOS.md).

## Alterações

- **Catálogo v6:** `bases.tsv` e `variations.tsv` no lugar de `families.tsv`. As chaves publicadas e as assinaturas v1–v5 são as mesmas.
- **Dados:** Room v14, com `custom_exercise_bases` e as colunas de pai, tipo e biblioteca em `exercises`. Backup v14. `ExerciseBaseConversion` atende à migração e à importação de arquivos v2–v13.
- **Regras:** `VariationStore` encontra ou cria a variação na transação de quem a usa. `VariationOptions` monta as opções da folha.
- **Telas:** `ExercisePicker`, comum ao plano, ao treino e ao histórico; biblioteca de pais; tela do pai; cadastro com pai e tipo; "Trocar variação".

## Verificação automática

Windows 11, em 25/12/2026.

| Verificação | Resultado |
| --- | --- |
| `assembleDebug`, `lintDebug`, `assembleDebugAndroidTest` | Aprovados; lint com 0 erros e 28 avisos |
| `testDebugUnitTest` | 752 testes, 0 falhas, 2 ignorados (geradores de demonstração e de carga) |
| Suíte instrumentada | 352 testes em cada tamanho: 350 aprovados na rodada completa e 2 depois de adaptados à escolha guiada, repetidos com a classe inteira nos dois tamanhos. O código do app não mudou entre as duas rodadas |

Emuladores com API 37, sem janela, um em 411 dp e outro em 320×640 dp. A CI usa API 35 e não rodou nesta branch.

**Falhas nas rodadas anteriores**

- Os testes de tela que seguiam a lista antiga foram reescritos para a escolha guiada. Um deles revelou que o filtro por subgrupo só encontrava pais com variações já salvas; foi corrigido.
- `BackupRepositoryTest` excedeu 5 s em uma rodada, com os emuladores e o lint em paralelo. Isolado, passou três vezes seguidas.

**Mutações:** três regras quebradas de propósito, todas detectadas: combinação única, variação nova fora da biblioteca e personalizados salvos na conversão.

## Uso com a massa de testes

| Verificação | Resultado |
| --- | --- |
| Atualizar por cima da versão anterior (v13), com 201 treinos e 2.945 séries | As 12 tabelas de planos, treinos, versões e grupos idênticas |
| Pontos de evolução (séries, volume e maior carga por exercício e treino) | 977 antes e 977 depois, iguais |
| Linhas em `exercises` | De 424 para 24: os 24 em uso, com os mesmos IDs e dados; 18 salvos e 6 fora da biblioteca |
| Importar o mesmo conteúdo de um arquivo v13 | Igual ao banco atualizado |
| Importar um arquivo v12 | 84 treinos e 1.288 séries |
| Montar pela busca "Rosca": Martelo, kettlebell | Entrou no plano como variação nova, fora da biblioteca |
| Girar a tela e encerrar o processo com a folha aberta | Escolha mantida |
| Trocar a variação durante um treino | Meta mantida e séries sem os valores da variação anterior |
| Falhas no logcat | Nenhuma ao atualizar, encerrar o processo e trocar a variação |

Telas revistas: biblioteca, exercício pai, cadastro e folha da variação em 411 dp claro e em 320 dp escuro com fonte 2×; seletor e folha também em 411 dp escuro com fonte 1,3×.

## Limites

- TalkBack, aparelho físico e revisão da lista por profissional de educação física estão no [roteiro](../homologacao/HOMOLOGACAO-EXERCICIOS-PAI-E-VARIACOES.md).
- Um exercício personalizado antigo vira um pai próprio, mesmo quando parece variação de outro. A pessoa pode movê-lo em Editar, Mudar.
