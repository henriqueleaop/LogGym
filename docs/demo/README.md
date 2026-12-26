# Dados de demonstração

`loggym-demo-historico.loggym` é um backup completo (formato público v2, importável no app 0.6.1) com o plano Push / Pull / Legs ativo e 20 treinos concluídos entre 09/10/2026 e 02/12/2026 (306 séries, carga progressiva). Não contém dados pessoais.

## Importar no app

1. Copie o arquivo para o aparelho (ex.: pasta Downloads). No emulador: `adb push docs/demo/loggym-demo-historico.loggym /sdcard/Download/`.
2. Configurações → Dados e backup → Importar backup → escolha o arquivo.
3. Confira o resumo e toque em **Substituir dados**. Todos os dados atuais do app são substituídos.

## Gerar de novo com outra data final

As janelas "últimos 7/30 dias" dependem da data da apresentação. Para o último treino cair perto dela:

```powershell
$env:LOGGYM_DEMO_OUT = "docs/demo/loggym-demo-historico.loggym"; $env:LOGGYM_DEMO_END = "2026-12-15"; ./gradlew testDebugUnitTest --tests com.loggym.demo.DemoBackupGenerator --rerun
```

`LOGGYM_DEMO_WEEKS` (padrão 8) controla o período. Sem `LOGGYM_DEMO_OUT`, o gerador é ignorado na suíte normal.

## Gerar a massa de carga

Para testar com volume, o mesmo gerador cria um ano de treinos com várias versões do plano, um período sem plano, parciais, trocas, unilateral e tempo. O arquivo não é versionado:

```powershell
$env:LOGGYM_LOAD_OUT = "C:/caminho/carga.loggym"; ./gradlew testDebugUnitTest --tests com.loggym.demo.DemoBackupGenerator --rerun
```
