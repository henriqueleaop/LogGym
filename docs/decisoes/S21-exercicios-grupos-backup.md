# S21: edição de nativos, grupos e fatores musculares, tipo do backup, seletor de período e repetições entre lados

Registro: 21/12/2026. Pedidos UX-FB-21, 22, 23, 27 e 28 do responsável (Rhuan), com plano aprovado na mesma data. Implementado na branch `feature/S21-exercicios-grupos-backup`, sobre `origin/main` em `33776fa` (0.8.1). O UX-FB-29 foi incluído na mesma data, a pedido dele, depois dos cinco primeiros. Não inclui UX-FB-30. A versão 0.9.0, o push, o PR e o merge foram autorizados na mesma data; a release é publicada por ele (ver [TAREFAS](../projeto/TAREFAS.md#aprovação-e-integração-de-pull-requests)).

## UX-FB-28: seletor de período

*Substituído em 25/12/2026 pelo [seletor de datas único](seletor-de-datas.md).*

- O cabeçalho do seletor de datas mostra "Início" e "Fim", cada um com sua data. Quando não cabem lado a lado, ficam em duas linhas. A data não quebra no meio de uma palavra e a fonte não é reduzida.
- Abaixo de 360 dp de largura, a grade de dias encolhe na proporção da tela. Antes, a coluna de sábado ficava cortada.
- Um único dia tocado vale como início e fim. A conversão de datas (UTC do seletor para o dia local) não muda.

## UX-FB-27: tipo do arquivo de backup

- O backup pode sair como `.loggym` ou `.txt`. **O conteúdo é idêntico**; mudam só a extensão e o tipo declarado ao Android (`application/octet-stream` ou `text/plain`). O `.txt` existe para ser aberto por outros apps, como Gemini e ChatGPT.
- A importação aceita os dois e decide pelo conteúdo e pelo checksum, nunca pela extensão.
- **Exportação manual:** o tipo é escolhido no mesmo diálogo do conteúdo, com `.loggym` por padrão.
- **Automático:** configuração nova usa `.txt`. Quem já tinha destino continua em `.loggym` até trocar.
- **Trocar o tipo em uma pasta** pede uma nova gravação mesmo sem dados novos, em qualquer frequência, respeitando conexão e carregador. O arquivo atual vira cópia anterior, conserva a própria extensão e segue a retenção, só depois que o novo é conferido. Com o automático desligado, a troca espera "Fazer backup agora".
- **Trocar o tipo em um arquivo único** abre o seletor, porque o nome é dado ali. Arquivo e tipo mudam juntos, depois do teste. Cancelar ou falhar mantém tudo.
- Um nome que não termine com o tipo escolhido é recusado, antes de o arquivo ser tocado.
- Ao autorizar a substituição de um arquivo com o mesmo nome, o que era o atual passa a cópia anterior, em vez de ficar esquecido na pasta.

## UX-FB-21: editar exercícios nativos

- O lápis da biblioteca e o "Editar" do menu do plano valem para nativos, no mesmo formulário dos personalizados: nome, descrição, equipamento, execução, grupos, principal e fatores. O tipo de registro não muda e nativos continuam sem exclusão.
- O nativo mantém a identidade. Planos, treinos e histórico seguem ligados a ele, e ele aparece como "Nativo · editado".
- **Atualizações do catálogo:** o app guarda quais campos foram alterados. Esses campos ficam como o usuário deixou, inclusive vazios. Os demais continuam acompanhando o catálogo.
- **"Restaurar padrão original"** volta ao catálogo vigente. A observação e o pré-preenchimento ficam. Se o nome original já for de outro exercício, a restauração é recusada com aviso.
- Um nome novo do catálogo que já pertença a outro exercício não é aplicado até ficar livre.
- Mudar equipamento ou execução vale para os treinos já feitos (regra da 0.6.1 e da S17). Desde a [UX-FB-60](regras-de-participacao.md#5-mudar-um-exercício-que-já-tem-treinos), só se a pessoa pedir. Durante um treino, cargas, lados e confirmações ficam. Se a mudança for entre unilateral e bilateral com o cronômetro daquela série rodando, só esse cronômetro é encerrado.
- Mudar grupos ou principal move a variação para o filtro do novo principal. Mudar apenas um fator não a tira do filtro da família.

## UX-FB-22: grupos musculares personalizados

- Tela "Grupos musculares", aberta pela aba Exercícios ou pelo formulário, sem perder o que foi digitado.
- Nome de até 60 caracteres, único contra nativos e personalizados, inclusive arquivados, sem diferenciar maiúsculas, acentos e espaços repetidos. Os nativos não são editáveis.
- Cada grupo tem identidade própria (`custom:<uuid>`). Renomear atualiza todas as telas e não muda registros.
- **Em uso** (cadastro, treino em andamento ou histórico), o grupo não pode ser excluído, só arquivado. Arquivado, continua onde já está e nos filtros em que tem uso, identificado, e não aparece para novas associações. Pode ser reativado. **Substituído em 24/12/2026:** o grupo em uso pode ser excluído depois de ver os impactos ([subgrupos musculares](subgrupos-musculares.md)). As regras de arquivar continuam.
- A exclusão confere o uso dentro da mesma transação que apaga.
- Desfazer a exclusão de um treino é recusado se um grupo dele tiver sido excluído nesse intervalo.

## UX-FB-23: participação de cada grupo

- Cada grupo do exercício tem um fator de 0 a 1, com até duas casas, digitado com vírgula ou ponto. Um dos grupos é o principal.
- **Padrão:** principal 1, demais 0,5, nos nativos, nos personalizados existentes e nos importados. Trocar o principal sugere novos fatores sem mexer nos que o usuário escolheu.
- **Histórico com filtro de grupo:** entram os exercícios em que o grupo tem fator acima de zero, e não só como principal. O resumo mostra **séries equivalentes** (séries × fator) e **volume atribuído** (volume × fator), junto com as séries realmente feitas. Três séries de puxada alta com fator 0,5 valem 1,5 série de bíceps.
- O fator multiplica o volume já calculado pela regra vigente (`SetVolume`), sem acumular outros multiplicadores. Tempo conta séries e não volume. Fator zero e grupo ausente não contam.
- Sem filtro de grupo, os números são os reais, como antes. A soma dos grupos pode passar do total do treino, e a tela explica isso.
- **Vale para treinos já feitos.** A consulta usa a classificação atual do exercício. Nada é regravado ao mudar um fator. Ao excluir um personalizado, a última classificação fica gravada nos treinos.

## UX-FB-29: repetições no outro lado

> Substituída na 1.2.0 pela [UX-FB-62](lado-meta-e-volume-do-plano.md#ux-fb-62-repetir-no-outro-lado): carga e repetições vão ao outro lado ao marcar, com opção em Ajustes.

- Na folha de um lado do exercício unilateral há a opção **"Usar estas repetições no outro lado"**. As repetições vão só para o outro lado da **mesma série**, que continua por confirmar e pode ser editado.
- Os pontos em aberto do backlog seguiram as sugestões registradas nele:
  - vem ligada quando o outro lado está sem repetições, e desligada quando já tem;
  - só substitui repetições existentes se a pessoa ligar a opção;
  - o toque rápido no bloco não preenche.
- Salvar ou fechar a folha não preenche: a opção só vale ao confirmar.
- Não aparece no segundo lado, em lado confirmado nem em exercício por tempo. Lado confirmado nunca muda.
- Repetições vazias não preenchem nada; zero preenche.
- Confirmação, preenchimento e descanso são gravados na mesma transação. Repetir a confirmação não tem efeito.
- Sem mudança de esquema, backup ou preferência: a opção não é lembrada entre aberturas da folha.

## Dados e compatibilidade

- **Room v11.** Tabela `custom_muscle_groups`; coluna `exercises.overrides`; coluna `session_exercises.primary_group`. `muscle_groups` guarda grupo e fator juntos, em centésimos (`back=100,biceps=50`). A migração 10→11 converte cada registro pelo principal já gravado ou exibido. Sem grupo, continua sem grupo. Sem fallback destrutivo.
- **Backup v10.** Inclui grupos personalizados, fatores e campos alterados, também sem histórico. Arquivos v2–v9 continuam importáveis, com a mesma conversão da migração. A 0.8.1 não abre arquivos v10.
- A validação recusa, antes de tocar na base: grupo desconhecido, repetido ou com nome inválido; fator inválido; principal fora dos grupos; e nativo diferente do catálogo em campo não marcado como alterado.
- O catálogo nativo continua v4 e as assinaturas publicadas não mudam.
- Grupos e fatores contam como alteração para o backup automático.
- O tipo do arquivo automático é uma preferência do aparelho e não entra no backup.

## O que esta decisão substitui

- RF-18 (nativos não editáveis): substituída pela RF-223.
- RF-130 e RF-131 (lista fixa de grupos): substituídas pelas RF-225 e RF-226.
- S17, filtro do histórico só pelo grupo principal: substituído pela RF-228.
- S18, "repetições nunca passam de um lado ao outro": passa a valer só sem a opção da RF-230.
- RF-202 e RF-204: complementadas pelas RF-221 e RF-222.

## Verificação e homologação

Resultados e matriz no [registro de implementação](../implementacao/S21-IMPLEMENTACAO.md). Roteiro para o responsável na [homologação](../homologacao/HOMOLOGACAO-S21.md).
