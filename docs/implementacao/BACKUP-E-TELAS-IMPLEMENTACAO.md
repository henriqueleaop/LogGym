# Implementação: destino do backup, campos de nome e telas vazias

Registro de 28/12/2026. UX-FB-44 a 47, na branch `fix/UX-FB-44-47-backup-e-telas`. Decisões: [backup automático](../decisoes/S19-backup-automatico.md#destino-que-não-responde) e [telas vazias e nomes](../decisoes/telas-vazias-e-nomes.md).

## Alterações

- **Destino do backup:** `SafDocumentStore` separa "o arquivo não existe" de "o serviço não respondeu". `AutoBackupRules.failed` só confirma a falta de um arquivo na nuvem depois de 24 h e 3 tentativas. `DestinationResolver.reconnect` confere o arquivo sem escrever nele.
- **Detalhes do problema:** `AutoBackupProblem`, no estado local do aparelho, com etapa, causa, tipo do erro, permissão e versão. Não guarda endereço, conta nem nome de arquivo.
- **Telas:** `NameField`, `ExerciseNameText`, `EmptyScreen` e `EmptyState` em `ui/components`.
- **Teste instável da CI:** `MainDispatcherRule` espera a resposta do Room terminar antes de trocar o dispatcher principal. Se o uso não parar em 2 s, a falha aparece.

## Causa do UX-FB-44

O código anterior tratava qualquer resposta vazia do serviço como destino apagado e pedia outro. Uma atualização que muda o catálogo deixa um backup pendente, e o app tenta gravar ao abrir. **É uma hipótese:** a falha não foi reproduzida com o Google Drive real, e o Henrique não lembra qual aviso apareceu. Os detalhes do problema servem para confirmar a causa se ela voltar.

## Verificação automática

Windows 11, em 28/12/2026.

| Verificação | Resultado |
| --- | --- |
| `assembleDebug`, `lintDebug`, `assembleDebugAndroidTest` | Sucesso. Lint com 0 erros e 27 avisos |
| `testDebugUnitTest` | 795 testes, 0 falhas, 0 erros e 3 ignorados (geradores de massa de teste, que só rodam por comando próprio) |
| Suíte instrumentada | 372 testes em 411 dp e 372 em 320×640 dp, sem falhas. O APK é anterior ao último commit, que só troca uma chamada pela extensão equivalente do AndroidX |
| Mutações: contagem de tentativas, conferência do arquivo ao reconectar e reavaliação do acesso perdido | As três foram detectadas e revertidas |

Ao rodar a suíte JVM junto com os dois emuladores, 2 testes de backup passaram do limite de 5 s. Repetida depois, a suíte inteira passou.

Emuladores com API 37, sem janela, um em 411 dp e outro em 320×640 dp. A CI usa API 35 e não rodou nesta branch.

## Verificação no emulador

- **Atualização:** a 1.0.0, montada a partir da tag `v1.0.0`, recebeu um destino em arquivo no aparelho e gravou nele. Depois de instalar esta versão por cima, o destino, as opções e a última gravação continuaram iguais.
- **Reconectar:** com o arquivo fora do lugar, apareceu "O destino não foi encontrado". Outro backup foi recusado sem alteração, e o arquivo original voltou a ser usado, com o mesmo conteúdo.
- **Nomes:** um nome de 126 caracteres foi editado até o fim e ocupou 2 linhas no treino.
- **Telas vazias:** claro com fonte 1×, escuro com 1,5× em 411 dp e escuro com 2× em 320 dp.

O Google Drive real, um aparelho físico e o TalkBack dependem da [homologação](../homologacao/HOMOLOGACAO-BACKUP-E-TELAS.md).
