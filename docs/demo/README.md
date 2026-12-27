# Dados de demonstração

`loggym-demo-historico.loggym` é um backup completo (formato público v2, importável no app 0.6.1) com o plano Push / Pull / Legs ativo e 20 treinos concluídos entre 09/10/2026 e 02/12/2026 (306 séries, carga progressiva). Não contém dados pessoais.

## Importar no app

1. Copie o arquivo para o aparelho (ex.: pasta Downloads). No emulador: `adb push docs/demo/loggym-demo-historico.loggym /sdcard/Download/`.
2. Configurações → Backup → Importar backup → escolha o arquivo.
3. Confira o resumo e toque em **Substituir dados**. Todos os dados atuais do app são substituídos.

## Gerar de novo com outra data final

As janelas "últimos 7/30 dias" dependem da data da apresentação. Para o último treino cair perto dela:

```powershell
$env:LOGGYM_DEMO_OUT = "docs/demo/loggym-demo-historico.loggym"; $env:LOGGYM_DEMO_END = "2026-12-15"; ./gradlew testDebugUnitTest --tests com.loggym.demo.DemoBackupGenerator --rerun
```

`LOGGYM_DEMO_WEEKS` (padrão 8) controla o período. Sem `LOGGYM_DEMO_OUT`, o gerador é ignorado na suíte normal.

## Gerar a massa da homologação manual

Pequena, com a biblioteca de quem acabou de instalar e um caso de cada regra recente. O arquivo não é versionado:

```powershell
$env:LOGGYM_MANUAL_OUT = "C:/caminho/loggym-teste-manual.loggym"; ./gradlew testDebugUnitTest --tests com.loggym.demo.DemoBackupGenerator --rerun
```

| O que há no arquivo | Para conferir |
| --- | --- |
| Cinco divisões, com "Braços (novo)" nunca treinada | Fila: Braços (novo), Legs, Push, Core e braços, Pull |
| Push parcial na véspera do último treino | O parcial não muda a posição na fila |
| Supino inclinado na máquina de anilhas com lados independentes | O volume soma os dois lados |
| Observações em Supino, Abdominal, "Banco no furo 3" e "Assento no 5" | Aparecem no treino |
| Exercício próprio, "Remada no aparelho azul" | Histórico e edição |
| Esteira e dead bug, que saíram do catálogo | Continuam no histórico, sem aparecer na busca |
| Rosca martelo alternada, no plano e fora da biblioteca | Pode ser salva na biblioteca |
| Meta do supino reto mudada no meio do período | Duas ou mais versões do plano nas Estatísticas |

## Gerar a massa de carga

Para testar com volume, o mesmo gerador cria um ano de treinos com várias versões do plano, um período sem plano, parciais, trocas, unilateral e tempo. O arquivo não é versionado:

```powershell
$env:LOGGYM_LOAD_OUT = "C:/caminho/carga.loggym"; ./gradlew testDebugUnitTest --tests com.loggym.demo.DemoBackupGenerator --rerun
```
