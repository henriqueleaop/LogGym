# S19: backup automático

Registro: 20/12/2026. Pedido do responsável (Rhuan), com plano aprovado e cinco refinamentos na mesma data. Implementado na branch `feature/S19-backup-automatico`, criada de `origin/main` em `7bbf9c7` (0.7.0). Não inclui push, PR, merge, mudança de versão ou release (ver [TAREFAS](../projeto/TAREFAS.md#aprovação-e-integração-de-pull-requests)).

O backup automático grava uma cópia `.loggym` em um destino escolhido pela pessoa: uma pasta do aparelho ou um arquivo em um app de armazenamento, como o Google Drive. O envio é de mão única. Editar e restaurar continuam no app. Tudo nasce **desligado**.

## Decisões do responsável

- **Destino pelo seletor do Android** (Storage Access Framework), sem login, sem biblioteca do Google e sem a permissão `INTERNET`. Se o teste real mostrar que o Drive não é confiável por esse caminho, a equipe para e consulta o responsável antes de usar a API do Google.
- **Somente `.loggym`.** O arquivo já traz os dados estruturados em JSONL e será consultado pelo GPT com o conector do Google Drive. CSV e outros formatos ficaram fora. Se o conector recusar o arquivo por extensão ou tipo, a causa é investigada e as alternativas são apresentadas antes de qualquer mudança de formato.
- **Teste real feito pelo responsável**, com um APK de homologação instalado ao lado do app atual.
- Refinamentos de 20/12/2026: persistir a revisão exata do arquivo publicado; reconciliar agendamentos interrompidos, inclusive com o app fechado; invalidar trabalhos antigos ao trocar o destino, desligar ou restaurar; preservar a última cópia íntegra em falhas de regravação, inclusive após reiniciar o aparelho; documentar para o GPT a regra completa de volume.

## O que a pessoa vê

**Ajustes > Backup automático** (abaixo de Backup e restauração): situação, última gravação, "Fazer backup agora" e "Configurar backup automático". Exportar e importar manualmente não mudaram.

**Tela Backup automático.** Cada escolha vale na hora:

| Opção | Valores | Padrão |
| --- | --- | --- |
| Gravar automaticamente | ligado ou desligado | desligado |
| Destino | pasta ou arquivo único | nenhum |
| Quando gravar | após finalizar um treino; a cada alteração; em intervalos de 1, 6, 12 ou 24 h | após finalizar um treino |
| Conteúdo | completo ou sem histórico | completo |
| Nome do arquivo | 1 a 60 caracteres, sem `/ \ : * ? " < > |` e sem ponto no início ou no fim; a extensão é fixa | `LogGym-backup` |
| Cópias anteriores (só pasta) | nenhuma, 3 ou 7 | 3 |
| Só em rede sem cobrança por dados (só destino remoto) | sim ou não | não |
| Só com o aparelho carregando | sim ou não | não |

- **Ligar sem destino** abre a escolha. Cancelar o seletor não muda nada. Escolher um destino pelo botão próprio não liga a automação.
- **Escolha do destino:** "Em uma pasta" (indicado para o aparelho, permite cópias anteriores) ou "Em um arquivo único" (para serviços que não oferecem pastas, como o Drive). Antes de aceitar, o app testa o destino de verdade: cria, lê de volta, regrava com conteúdo menor e, na pasta, renomeia e apaga um arquivo de teste. Destino reprovado não muda nada e explica o motivo.
- **"Fazer backup agora"** funciona com a automação desligada e ignora as condições de rede e carregador. Ele salva antes o que está na tela; valor inválido no treino em andamento é avisado e nada é gravado.
- **Explicações no "i"** desde a [UX-FB-72](configuracoes-e-janelas.md#explicações-e-avisos). O aviso de privacidade ficou mais curto e igual nos dois conteúdos: "O arquivo não é criptografado. Quem tiver acesso ao destino poderá ler tudo."
- **Textos:** o sucesso é "Arquivo gravado no destino", nunca "enviado ao Drive", porque o seletor não informa quando o upload termina. A tela avisa que o arquivo não é criptografado e contém treinos, anotações e, no modo completo, o treino em andamento.
- **Situações:** desligado; escolha onde gravar; gravando; pausado após a restauração; acesso perdido; destino não encontrado; nome já usado na pasta; falha (com nova tentativa automática); aguardando conexão, rede sem cobrança ou carregador; há alterações para gravar; arquivo gravado; ligado sem arquivo ainda.
- **Nome ocupado na pasta** por um arquivo que o app não criou: a automação para e oferece "Alterar nome" ou "Substituir arquivo". Substituir pede confirmação e explica que o arquivo antigo vira cópia anterior (ou é apagado, se nenhuma cópia é mantida).
- **Após restaurar** um backup ou [limpar o histórico](configuracoes-e-janelas.md#limpar-histórico), a gravação fica pausada até "Gravar dados atuais" (até 27/12/2026, "Gravar dados restaurados"). Restauração desfeita por falha não pausa.

## Regras

### O que conta como alteração (Room v9)

- Tabela `backup_revision`, de uma linha, com três contadores: cadastro (exercícios, planos, divisões e prescrições), histórico (sessões, ocorrências e séries) e treinos finalizados.
- Gatilhos SQLite incrementam os contadores **na mesma transação** da alteração, qualquer que seja a origem. `UPDATE` só conta se uma coluna exportada mudou. Finalizar é a passagem de `status` para `COMPLETED`.
- Os gatilhos são recriados na abertura do banco a partir de `BackupColumns`, antes da sincronização do catálogo. A migração 8→9 só cria a tabela.
- Preferências não têm contador: entram como assinatura dos valores exportados.
- **Pendente** é sempre calculado (dados atuais diferentes do último arquivo publicado), então uma queda entre salvar e agendar se resolve sozinha. No modo "após treino", só um treino finalizado depois de ligar conta. "Sem histórico" ignora mudanças em treinos.

### Revisão exata do arquivo

- A revisão gravada como publicada é a lida **junto com os dados do arquivo**, nunca a do momento em que a gravação termina. Alteração feita durante a gravação continua pendente e gera outra.
- **Leitura sem travar o treino:** a captura automática não usa o mutex global nem transação. Ela lê a revisão, grava o arquivo e lê a revisão de novo. Se nada mudou (nem a geração dos dados), o arquivo corresponde exatamente àquela revisão. Se mudou, a leitura é descartada. Após três leituras descartadas, a tentativa é adiada, sem bloquear a edição. A captura automática também não pede que os editores salvem nem muda a fase de persistência: o que está sendo digitado entra na gravação seguinte, quando for salvo.
- O backup manual mantém o protocolo S5 (salva os editores e lê com exclusividade).

### Agendamento (WorkManager)

- **A cada alteração:** a primeira mudança já agenda uma gravação para no máximo 90 s, para sobreviver ao fechamento do app. Uma pausa de 15 s sem novas mudanças antecipa a gravação.
- **Após treino:** grava logo que o treino é finalizado. Ligar o modo não grava os treinos antigos; para isso há "Fazer backup agora".
- **Em intervalos:** um trabalho periódico. Trocar de modo substitui o agendamento anterior.
- **Reconciliação** a cada 6 h enquanto ligado, também com o app fechado, e ao abrir o app: compara o publicado com o atual e repõe o agendamento que faltar, sem gravar quando não há mudança. Após reiniciar o aparelho, o WorkManager retoma os trabalhos. Depois de "Forçar parada", o Android só permite retomar quando o app for aberto.
- **Trabalhos antigos:** cada trabalho leva uma época. Trocar destino, ligar, desligar ou restaurar aumenta a época na mesma gravação da configuração. A época é conferida antes de capturar, abrir o destino, promover o arquivo e registrar sucesso; um trabalho antigo para sem gravar nem alterar o estado. Uma regravação já iniciada é terminada, porque pará-la no meio deixaria o arquivo inutilizável, mas não é registrada como sucesso.
- Restrição de rede só vale para destino remoto. Falha temporária usa a espera crescente do WorkManager. Acesso revogado e nome ocupado param e esperam a pessoa.
- **Acesso revogado** (correção de 27/12/2026, aprovada pelo Henrique): só quando o Android não guarda mais a permissão do destino. Uma recusa do serviço com a permissão guardada, como a do Drive sem a conta disponível, é falha temporária. Quem já estava parado por essa recusa volta a gravar ao abrir o app.
- **Destino que não responde** (correção de 28/12/2026): ver a [seção própria](#destino-que-não-responde).

### Gravação segura

- **Pasta:** grava um temporário, relê e confere o SHA-256, renomeia o atual para um nome datado e promove o novo. Só apaga arquivos que o próprio app criou ou adotou, pelo identificador registrado. A retenção remove as cópias mais antigas além do limite.
- **Arquivo único:** antes de regravar, registra a operação e guarda no aparelho (`noBackupFilesDir/auto-backup`) a última cópia íntegra. Depois de regravar, relê e confere. Se a gravação falhar ou o processo cair no meio, a próxima execução relê o destino e, se estiver incompleto, regrava a partir da cópia local. A cópia anterior só é descartada depois que a nova é conferida.
- O tipo do arquivo é `application/octet-stream`, o mesmo da exportação manual.
- Permissões persistentes do seletor; ao trocar de destino, a permissão do anterior é devolvida.

### Configuração local

- DataStore próprio `auto_backup`, com um único registro JSON: configuração, época, revisão publicada, identificadores dos arquivos, última tentativa, último sucesso e falha.
- Fica fora da exportação, do undo e da restauração. A substituição das preferências do app não o apaga. Registro ilegível volta ao padrão (desligado).

### Formato público v8

- O som do descanso (`restSoundEnabled`) se perdia ao restaurar ou reverter; agora está no cabeçalho, obrigatório no v8.
- Arquivos v2 a v7 continuam aceitos e mantêm o valor do aparelho. **O app 0.7.0 não abre arquivos v8.**
- A recuperação após falha virou única e idempotente (`BackupEngine` singleton), chamada também pelo trabalho sem tela.

### Restauração

A pausa é gravada antes de a restauração começar e invalida o que estiver na fila. Se a restauração for concluída, a gravação espera confirmação. Se for desfeita, a pausa sai. Uma restauração interrompida é decidida pela recuperação, como antes. Estados intermediários nunca são gravados no destino.

## Remoção da conclusão automática

Pedido do Rhuan em 20/12/2026, depois da entrega do backup automático: avaliar e, se pertinente, retirar a opção **Concluir séries automaticamente** de Ajustes.

**Análise.** A opção nasceu na [S6](S6-execucao.md#conclusão-automática-opcional), quando as séries eram editadas na própria lista: concluía ao tocar em Concluído no teclado ou ao passar para outra série. Desde a S11 a série é editada numa folha com dois botões, **Salvar** e **Concluir série**, e a opção passou a agir só no Salvar. Ligada, os dois botões faziam a mesma coisa e não havia como guardar valores sem concluir. O texto de ajuda descrevia gestos que não existem mais. A remoção foi considerada pertinente.

**Novo contrato.** A conclusão é sempre explícita: "Concluir série" (ou o lado, no unilateral) e o toque de conclusão no bloco da série. Salvar e fechar a folha só guardam os valores. A RF-162 deixa de valer e a RF-80 fica só com a marcação manual (RF-212).

**Dados.**
- Ajustes, `SettingsViewModel`, o repositório de preferências e `UserSettings` não têm mais a preferência. O estado e os eventos de conclusão automática saíram de `SessionViewModel`.
- A chave `auto_complete_enabled` que já exista no DataStore passa a ser ignorada e some na próxima restauração, que reescreve as preferências.
- O backup mantém `autoCompleteEnabled` no cabeçalho, porque o campo é obrigatório nos formatos v2–v8. Ele é gravado como `false` e ignorado ao importar. Nenhum formato muda e arquivos antigos com o valor ligado continuam importáveis.
- A assinatura das preferências do backup automático não inclui mais o campo; depois de atualizar, a primeira comparação pode apontar uma alteração e gerar uma gravação.

## Impactos

| Contrato | Mudança |
| --- | --- |
| Room | v9: tabela `backup_revision` e gatilhos; migração 8→9 sem perda |
| Backup público | v8 exporta o som do descanso; importa v2–v8 |
| DataStore | novo arquivo `auto_backup`, local ao aparelho |
| Catálogo, histórico, rascunho e undo | sem mudança de formato |
| Preferências | conclusão automática removida; campo do backup mantido por compatibilidade |
| Permissões | o WorkManager acrescenta `ACCESS_NETWORK_STATE`, `RECEIVE_BOOT_COMPLETED` e `WAKE_LOCK`; `INTERNET` não entrou |
| Dependências | `androidx.work:work-runtime` e `work-testing` |

## Limites conhecidos

- O app não sabe quando o Drive termina de enviar; só que o arquivo foi gravado e conferido no provedor.
- Os horários são aproximados: o Android pode adiar trabalhos para economizar bateria. No emulador, com o app fechado, a gravação "a cada alteração" ocorreu cerca de 3 min depois da mudança.
- Em uma base de 10 anos (1.427 treinos e 21.880 séries, arquivo de 9,5 MB), a captura e a validação levaram cerca de 15 s em segundo plano; a edição feita durante a captura não esperou.
- Arquivo sem criptografia, como no backup manual.

## Verificação

Resultados, matriz B01–B17 e mutações no [registro de implementação](../implementacao/S19-IMPLEMENTACAO.md). O roteiro do teste no celular, com o Drive e a consulta pelo GPT, está na [homologação](../homologacao/HOMOLOGACAO-S19.md).

## Destino que não responde

UX-FB-44, de 28/12/2026, com plano aprovado pelo Henrique. Substitui o tratamento de "destino não encontrado" para serviços na nuvem.

| Situação | O que o app faz |
| --- | --- |
| O serviço não responde, responde vazio ou dá erro | Diz que ele não respondeu, mantém o destino e tenta de novo sozinho |
| O arquivo não aparece por 24 h, em pelo menos 3 tentativas automáticas | "Destino não encontrado", com **Reconectar** |
| O Android não guarda mais a permissão | "Sem acesso ao destino", com **Reconectar** |

- No armazenamento do aparelho não há espera: a falta do arquivo é avisada na hora.
- **Reconectar** abre o seletor para escolher **o mesmo** arquivo ou pasta. O app não escreve durante a conferência, recusa um arquivo com outro nome ou que não seja do LogGym e mantém as opções.
- **Fazer backup agora** responde na hora com a causa e não conta como tentativa automática.
- Um "não encontrado" gravado pela 1.0.0 é reavaliado ao abrir a versão nova.
- **Ver o que aconteceu**, antes Detalhes do último problema, mostra data, etapa, causa, tipo do erro, permissão e versão, com Copiar. Não inclui conta, endereço nem nome de arquivo.
- **Limite:** se o Android descartar a permissão, só a pessoa pode devolvê-la, reconectando.
