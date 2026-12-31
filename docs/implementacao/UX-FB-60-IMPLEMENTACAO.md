# Implementação: regras de participação, músculos e carga

UX-FB-60, em 29/12/2026, na branch `feature/ux-fb-56-musculos`. Decisão: [regras de participação](../decisoes/regras-de-participacao.md). Pedido do Henrique: implementar tudo o que faltava da revisão externa.

A revisão é um arquivo pessoal dele e não está no repositório. As seções citadas são as dela.

## O que a revisão pedia

### Problemas da seção 1.2

| Problema | Prioridade | Situação |
| --- | --- | --- |
| Parte superior das costas repetia o trapézio | P0 | Feito: Romboides no lugar |
| Braquiorradial nos extensores; braquial em Bíceps; tibial em Panturrilhas; abdução em dobro | P0 | Feito na UX-FB-56 |
| Bíceps genérico em remadas e cabeças nas roscas | P0 | Feito: Bíceps agregado em todo o catálogo, com braquial e braquiorradial à parte |
| Só o principal contava como direto | P0 | Feito na UX-FB-56 |
| Abertura das mãos confundida com cotovelo | P0 | Feito na UX-FB-59 e nas regras |
| "Pés" com uma opção só | P0 | Feito na UX-FB-58 |
| Posição do corpo misturava conceitos | P0 | Feito na UX-FB-59; agora com ajoelhado, quatro apoios, de bruços, de lado e suspenso |
| Pegadores incompletos | P0 | Feito: 19 pegadores |
| Carga ambígua | P0 | Feito: [o que o número quer dizer](../decisoes/regras-de-participacao.md#4-o-que-o-número-da-carga-quer-dizer) |
| Histórico recalculado sem avisar | P0 | Feito: o app pergunta |
| Corrigir cadastro ou criar outra variação | P0 | Feito: três opções ao salvar |
| Tipos híbridos, como martelo Scott | P1 | Feito: Scott, inclinada e Bayesian perguntam a orientação da pegada |
| Trap bar como "Barra" | P1 | Feito |
| Classificação sem origem | P1 | Feito: regra, evidência, confiança e motivo |
| Nomes ambíguos | P1 | Feito em parte: a busca mostra os dois sentidos de "remada alta". "Supino vertical" mantém o nome, e "chest press" e "supino sentado" chegam nele |

### Critérios de aceite da seção 14

| Critério | Situação |
| --- | --- |
| R01 a R39 | [MuscleRulesTest](../../app/src/test/java/com/loggym/domain/logic/MuscleRulesTest.kt), [ExerciseSearchTest](../../app/src/test/java/com/loggym/domain/logic/ExerciseSearchTest.kt), [ExercisePickerTest](../../app/src/test/java/com/loggym/ui/exercises/picker/ExercisePickerTest.kt) e [NativeCatalogSyncTest](../../app/src/test/java/com/loggym/data/local/NativeCatalogSyncTest.kt) |
| R40, variação com histórico | [ExerciseEditorViewModelTest](../../app/src/test/java/com/loggym/ui/exercises/ExerciseEditorViewModelTest.kt) e [ExerciseMusclesFlowTest](../../app/src/androidTest/java/com/loggym/e2e/ExerciseMusclesFlowTest.kt) |
| Todas as variações com perfil válido, sem regras em conflito | `MuscleRulesTest`: 697 linhas e mais de 50 mil combinações |
| Soma por série, buckets, ordem dos registros e base grande | [MuscleStatisticsTest](../../app/src/test/java/com/loggym/domain/logic/MuscleStatisticsTest.kt): mil treinos e 28 mil séries |
| Carga por lado, total, ajuda e sem quilos | [SetVolumeTest](../../app/src/test/java/com/loggym/domain/logic/SetVolumeTest.kt), [ExerciseRecordsTest](../../app/src/test/java/com/loggym/domain/logic/ExerciseRecordsTest.kt), [SessionRepositoryTest](../../app/src/sharedTest/java/com/loggym/data/repository/SessionRepositoryTest.kt), que confere Kotlin e SQL |
| Migração sem perda | [SessionMigrationTest](../../app/src/sharedTest/java/com/loggym/data/local/SessionMigrationTest.kt) |
| Backup de ida e volta e arquivos antigos | [BackupEngineTest](../../app/src/sharedTest/java/com/loggym/data/backup/BackupEngineTest.kt), [BackupFormatTest](../../app/src/sharedTest/java/com/loggym/data/backup/BackupFormatTest.kt), [BackupValidationTest](../../app/src/sharedTest/java/com/loggym/data/backup/BackupValidationTest.kt) |
| Hoje e no dia do treino | [StatisticsDataTest](../../app/src/sharedTest/java/com/loggym/data/repository/StatisticsDataTest.kt) |
| Relatório de todas as linhas | [Planilha](UX-FB-60-CATALOGO.csv) e [resumo](UX-FB-60-ANTES-E-DEPOIS.md) |
| Plano PPL/UL do proprietário | Conferido com o backup real dele, em banco isolado: [comparação](#comparação-com-o-plano-dele) |
| Teste manual com o aparelho e os pegadores dele | Pendente: só ele pode fazer |

## O que foi feito diferente

| A revisão sugeria | O que foi feito | Por quê |
| --- | --- | --- |
| Histórico com a participação do dia, por padrão | Padrão: a de hoje. A do dia é uma opção | É a regra já escolhida pelo Henrique na UX-FB-23. Trocar o padrão mudaria os números sem ele pedir |
| Papel direto ou indireto guardado à parte do fator | O papel vem do fator: principal ou 1 é direto | Dois campos podem se contradizer, e a contagem não ganharia nada |
| Tabelas de músculos, regras e revisões no banco | Regras em arquivo do app; cada treino guarda a participação do dia | A própria revisão aceita a forma em arquivo. O banco ganha só uma coluna |
| Atualização de catálogo separada do backup | O catálogo já vem com o app e se atualiza sozinho, sem tocar em treinos | Não há arquivo separado a importar |
| Pegadores altos e baixos da trap bar, fabricante e modelo, ângulos livres em graus | Fora. A observação da variação serve para anotar | Não mudam a participação e aumentariam a escolha |

## O que ficou de fora

| Item | Por quê |
| --- | --- |
| Carregar peso andando (farmer e suitcase carry) nas escolhas | O app não registra distância. As variações continuam para quem já usa |
| Hand grip | Não há equipamento que represente a carga da mola |
| Fibulares, pescoço, levantador da escápula, tensor da fáscia lata, quadrado lombar, redondo maior e supraespinal | Sem exercício oferecido que os treine sozinhos, ou sem estudo para o fator |
| Rotação do ombro durante o exercício e plano do movimento | A revisão os trata como derivados. O tipo já diz, como em Rotação de ombro |
| Séries de aquecimento e esforço (RIR) | A revisão só pede se o app tiver esses campos |
| Volume por ciclo do plano | A meta semanal já segue a versão do plano. Outra unidade depende da [UX-FB-53](../produto/BACKLOG-UX.md) |

## Comparação com o plano dele

Um backup v15 real do Henrique foi restaurado em um banco de teste, só no computador dele. O arquivo e a lista não entram no repositório.

| Conferência | Resultado |
| --- | --- |
| Exercícios, divisões e posições | 25, 5 e 35: iguais |
| Séries, faixas de repetição e descansos | Iguais |
| Metas da versão do plano | Iguais |
| Músculos que acompanham o catálogo | 15 mudam e 4 ficam iguais |
| Músculos ajustados por ele | 6, todos preservados |

O arquivo não tem treinos. O histórico é coberto pelos testes de migração e de backup com dados fictícios.

## Verificação

Em 29/12/2026, no Windows 11, junto com a [ordem das listas](../decisoes/ordem-das-listas.md).

| Verificação | Resultado |
| --- | --- |
| Testes JVM | 885 casos, nenhuma falha e 3 ignorados, todos do `DemoBackupGenerator` |
| Lint | Sem erros, 28 avisos e 3 sugestões |
| Testes de tela | 399 casos, todos aprovados em uma rodada, sem ignorados, divididos entre dois emuladores com API 37 e tela 320×640 dp |
| Mutações | 20 quebras propositais nesta entrega e 6 na ordem das listas, todas detectadas. Uma, a carga inválida no backup, só passou a ser detectada com um teste novo |
| Capturas | 320 dp, claro com fonte 1× e escuro com fonte 1,5× |

O que falhou no caminho:

- **Primeira rodada de tela:** 396 casos, com 4 falhas, todas nos testes. Três estavam desatualizados em relação às telas novas. Na quarta, as preferências falsas não conheciam a opção "Participação usada"; o app gravava certo. A interface tinha um corpo vazio que escondia isso, e ele saiu.
- **Segunda rodada:** 399 casos, com 1 falha: o teste esperava a ordem antiga dos músculos.
- **JVM com o lint ao mesmo tempo:** `BackupRepositoryTest` passou de 5 s uma vez. Sem o lint, a suíte inteira passou duas vezes.
- **Achado nas capturas e corrigido:** uma remada na polia oferecia "Pegador fixo da máquina" e "Tornozeleira". Agora cada pegador só aparece onde existe.

## Como conferir

1. Em Planos, abrir um treino e trocar a variação de uma remada. Responder por onde passa o cotovelo e ver os músculos mudarem, com o motivo.
2. No leg press, mudar só a posição dos pés e depois só a abertura.
3. Abrir Pegador numa remada na polia: ordem alfabética, com desenho e sem opção de máquina.
4. Editar um exercício já treinado e mudar "O que você anota como carga". O app pergunta antes de mexer nos treinos feitos.
5. Em Estatísticas, aba Músculos, ver "Por função" e trocar "Participação usada".

## Pendências

- Homologação do Henrique.
- TalkBack, aparelho físico e CI.
- Revisão por profissional de educação física.
