# Pipeline e testes

Auditoria de 19/12/2026, sobre a versão 0.6.1.

## Camadas

| Pasta | Onde roda | Uso |
| --- | --- | --- |
| `app/src/test` | JVM (Robolectric quando há Android) | Domínio, ViewModels, repositórios e formatação |
| `app/src/sharedTest` | JVM e emulador | Persistência, migrações e backup, que precisam valer também no SQLite do aparelho |
| `app/src/androidTest` | Emulador | Fluxos de tela, navegação e serviços |

## Regras para manter os testes íntegros

- Um teste de rejeição confere o motivo: use `assertRejects<Tipo>("mensagem") { ... }`. Só `isFailure` aceita qualquer erro, até um alheio à regra.
- Arquivo de backup alterado de propósito deve ter o checksum refeito (`editBackupText` ou `rewriteBackupHeader`). Sem isso, a integridade rejeita o arquivo antes da regra testada.
- Parta de um caso válido e mude um único fator por vez.
- Todo teste precisa de uma verificação explícita do resultado.
- Ao criar um teste de regra, quebre a regra no código e confirme que ele falha. Depois, desfaça a alteração.

## O que a auditoria mudou

- As asserções genéricas de falha em backup, sessão, editor e coordenador passaram a exigir tipo e, quando disponível, mensagem. Vários casos do formato de backup podiam ser rejeitados só pelo checksum.
- Cobertura nova: histórico que acompanha o unilateral do catálogo (0.6.1), domínio dos campos e consistência das sessões no backup, lados e tempo no histórico, anotação e inclusão de série em treino concluído, recusas de início na Home, resumo final, preferências e pausas sucessivas do cronômetro.
- Os 4 testes de `DataStoreDraftTimerStoreTest` falhavam no Windows porque, fora do Robolectric, o DataStore usa uma troca de arquivo antiga que não sobrescreve nesse sistema. Agora rodam sob Robolectric.
- Verificação por mutação manual: 16 regras quebradas, uma por vez. Os testes detectaram 15; a restante (soma do cronômetro em nova pausa) ganhou um teste, que passou a detectá-la.

Os dois ignorados esperados são de `DemoBackupGenerator`, que só gera arquivos com `LOGGYM_DEMO_OUT` (demonstração) ou `LOGGYM_LOAD_OUT` (carga) definido.

## CI

Os jobs de build e de emulador rodam em paralelo. Na referência (execução 50536887536, 0.6.1), levaram cerca de 3 min e 6 min 25 s.

| Mudança | Motivo |
| --- | --- |
| Compilar os APKs durante o download e o boot do emulador | A compilação (~105 s) esperava o emulador, que ficava ocioso |
| Ignorar mudanças só em Markdown e `docs/` | Um PR de documentação gastava o pipeline inteiro |
| Resolver pelo Gradle os jars do Android usados pelo Robolectric | Uma execução da main (50427935665) falhou por rede durante o download feito pelos testes |
| Cancelar execuções substituídas só em PRs | Todo merge na main é verificado até o fim |
| Publicar relatórios também no sucesso | Permite acompanhar tempos e testes ignorados |

O ganho na CI ainda precisa ser medido em uma execução real. Se houver verificações obrigatórias na proteção de branch, o filtro de caminhos precisa ser revisto: um PR só de documentação ficaria aguardando uma verificação que não roda.

Avaliado e descartado:

- Paralelizar os testes JVM: 34 s com 1 processo, 35 s com 2 e 36 s com 3.
- Tirar `sharedTest` do emulador: são 78 dos 132 testes, mas só 30 s dos 274 s, e cobrem o SQLite real.

## Resultado local

Windows 11, 19/12/2026:

- `assembleDebug testDebugUnitTest lintDebug assembleDebugAndroidTest`: aprovado; 365 testes JVM, nenhuma falha, 1 ignorado.
- `connectedDebugAndroidTest` em emulador API 37: 132 testes, nenhuma falha ou ignorado. A CI usa API 35.

Não houve homologação manual nesta etapa, e o código do aplicativo não mudou.

## Notas da S19

- O backup automático usa `work-testing` para conferir trabalhos, restrições e substituições sem esperar o tempo real, e um provedor de documentos com falhas sob Robolectric para os destinos SAF.
- No Windows, fora do aparelho, `AtomicFile` não substitui um arquivo existente ao renomear. Testes e código que regravam o mesmo arquivo devem apagá-lo antes, para não depender desse comportamento.
- Resultados da S19 no [registro de implementação](../implementacao/S19-IMPLEMENTACAO.md).
