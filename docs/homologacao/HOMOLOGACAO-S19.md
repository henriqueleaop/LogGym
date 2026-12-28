# Homologação S19: backup automático

Situação: **concluída pelo responsável (Rhuan) em 21/12/2026**, sem resultado por item. Roteiro preparado em 20/12/2026 para o responsável (Rhuan). Contrato: [S19](../decisoes/S19-backup-automatico.md).

O Rhuan informou a conclusão sem detalhar os itens do roteiro abaixo. Os resultados automatizados e os testes no emulador estão no [registro de implementação](../implementacao/S19-IMPLEMENTACAO.md).

## Preparação

1. Instale o APK de homologação. Ele aparece como **LogGym Teste S19** (`com.loggym.homologs19`) e fica ao lado do LogGym normal, com dados separados. O seu LogGym e os seus treinos não são tocados.
2. O APK é de teste (assinatura de depuração), gerado por uma configuração fora do repositório. Não o distribua.
3. Se quiser dados parecidos com os reais, exporte um backup do LogGym normal (0.7.0, formato v7) e importe-o no LogGym Teste S19.
4. Tenha o app do Google Drive instalado e conectado à conta que o GPT vai consultar.

## Roteiro

Marque cada item com OK, Falhou ou Não testado, e anote o que viu.

| # | Passo | Esperado |
| --- | --- | --- |
| H01 | Ajustes > Configurar backup automático. Ligue "Gravar automaticamente" | Abre "Onde gravar?" |
| H02 | Escolha "Em um arquivo único". No seletor, vá ao Drive e salve `LogGym-backup.loggym` | Mensagem "Testando o destino…" e, depois, destino "Arquivo único · Google Drive", ligado |
| H03 | Repita H01 e cancele o seletor | Nada muda |
| H04 | Toque em "Fazer backup agora" | "Arquivo gravado no destino" e a hora da última gravação. O arquivo aparece no Drive |
| H05 | Escolha "A cada alteração". Mude uma preferência de treino, saia do app e espere de 3 a 5 min | O **mesmo** arquivo do Drive foi atualizado (data de modificação), sem duplicata |
| H06 | Ative o modo avião. Altere um dado e espere 2 min | Situação "Aguardando conexão". Ao desligar o modo avião, o arquivo é atualizado |
| H07 | Reinicie o celular sem abrir o app. Depois, altere um dado, feche o app e espere | O arquivo é atualizado sem escolher o destino de novo |
| H08 | Durante uma regravação (logo após uma alteração), ative o modo avião e feche o app pela lista de recentes. Reabra depois de reconectar | O arquivo do Drive volta a ser um backup íntegro: importe-o em Ajustes > Importar backup e confira o resumo (não confirme a substituição) |
| H09 | Restaure um backup qualquer | Ajustes mostra "Pausado após a restauração". Nada é gravado até tocar em "Gravar dados restaurados" |
| H10 | Remova a permissão do app no Drive ou apague o arquivo pelo Drive e altere um dado | Situação "O LogGym perdeu o acesso…" ou "O destino não foi encontrado…", sem travar o app |
| H11 | Escolha "Em uma pasta" do aparelho (por exemplo, Documentos) com 3 cópias anteriores e grave 5 vezes | A pasta tem o arquivo atual e as 3 cópias mais novas |
| H12 | Escolha "Sem histórico" e grave | Ao importar o arquivo, o resumo mostra 0 treinos concluídos |
| H13 | Tema escuro, fonte grande e TalkBack na tela Backup automático | Textos legíveis, nada cortado; o leitor anuncia estado dos interruptores e a situação |
| H14 | Durante um treino com "A cada alteração" ligado, registre séries normalmente | O registro não fica lento nem perde valores |
| H15 | Ajustes, e depois uma série no treino: altere a carga e toque em Salvar; em seguida, em Concluir série | Ajustes não mostra "Concluir séries automaticamente". Salvar guarda a carga e deixa a série pendente; só Concluir série a conclui |

Novos em 27/12/2026, cobertos pela aprovação geral da 1.0.0 pelo Henrique na mesma data, sem resultado por item. Em H10, desde então, "perdeu o acesso" só aparece se o Android não guardar mais a permissão. Desde 28/12/2026, H10 e H16 seguem o [roteiro do destino do backup](HOMOLOGACAO-BACKUP-E-TELAS.md).

| Passo | Como fazer | Esperado |
| --- | --- | --- |
| H16 | Com destino no Drive, desative a conta Google no aparelho, altere um dado e espere. Ative a conta de novo | Enquanto a permissão existir, a situação é "Não foi possível gravar. Uma nova tentativa será feita automaticamente.", e o backup volta sem escolher o destino |
| H17 | Com destino escolhido, atualize o app por cima da versão instalada | O destino e "Gravar automaticamente" continuam iguais |

Se o Drive falhar em H02, H05, H07 ou H08, pare e registre o que ocorreu: pelo plano, o suporte ao Drive só é documentado após este teste, e o uso da API do Google depende de nova decisão.

## Consulta pelo GPT (conector do Google Drive)

1. Em uma conversa com o conector do Google Drive ligado, peça para localizar `LogGym-backup.loggym`.
2. Confirme que ele leu o conteúdo, e não só o nome. Se recusar o arquivo, anote a mensagem: extensão, tipo ou tamanho. **Nada muda no formato antes de uma decisão.**
3. Cole a explicação abaixo e faça perguntas cuja resposta você confere no app: quantos treinos concluídos existem, a última carga de um exercício e o volume de um treino específico.
4. Faça uma alteração, espere a atualização e repita uma pergunta, para ver se ele lê a versão nova.

### Texto para colar na conversa

> O arquivo `.loggym` do LogGym tem uma linha JSON por registro (`recordType` e `data`). A primeira linha é o cabeçalho, a última (`end`) traz contagens e o SHA-256.
>
> - `sessions`: um treino. Use só `status = "COMPLETED"`; `"DRAFT"` é o treino em andamento. `is_partial = 1` marca treino parcial. Horários em milissegundos desde 1970 (UTC).
> - `session_exercises`: exercício dentro do treino (`session_id`), com `exercise_name`, `tracking_type` (`"WEIGHT_REPS"` ou `"TIME"`), `is_unilateral`, `is_alternating` e `equipment` (`"barbell"`, `"dumbbells"`, `"dumbbell"`, `"machine"`, `"cable"` ou, a partir da 0.8.1, `"cables"`, que são duas polias).
> - `session_sets`: série (`session_exercise_id`), com `weight_kg`, `reps`, `duration_seconds`, `is_completed` e, quando os lados foram registrados separadamente (`sides_split = 1`), `weight_kg_right` e `reps_right` para o lado direito.
> - Campo vazio (`null`) não é zero: significa que o valor não foi registrado.
>
> **Volume** de uma série (em kg):
> 1. Conta somente série com `is_completed = 1`.
> 2. Exercício com `tracking_type = "TIME"` fica fora, mesmo que tenha carga.
> 3. Se `weight_kg` ou `reps` estiver vazio, a série não contribui. Zero é um valor válido.
> 4. Com `sides_split = 1`: `weight_kg × reps` + `weight_kg_right × reps_right`, sem nenhum multiplicador. Se faltar valor de um dos lados, a série não contribui.
> 5. Nos demais casos: `weight_kg × reps`, multiplicado por 2 se o exercício for unilateral, alternado **ou** usar dois halteres (`equipment = "dumbbells"`) ou duas polias (`equipment = "cables"`). O × 2 vale uma única vez, mesmo que mais de uma condição seja verdadeira.
> 6. Uma série unilateral conta como uma série, não duas.
>
> Volume do treino = soma do volume das séries dos exercícios daquele treino.

## Registro

| Data | Versão | Responsável | Resultado | Evidência |
| --- | --- | --- | --- | --- |
| 21/12/2026 | Não informada | Rhuan | Concluída | Informou que o backup automático com Google Drive já foi concluído com a opção de exportação automática. Sem aparelho, resultado por item, TalkBack ou consulta pelo GPT registrados |
