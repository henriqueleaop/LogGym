# Homologação S21: nativos, grupos, fatores, tipo do backup e seletor de período

Situação: **aprovada pelo responsável (Rhuan) em 21/12/2026**. Contrato: [S21](../decisoes/S21-exercicios-grupos-backup.md). Os resultados automatizados estão no [registro de implementação](../implementacao/S21-IMPLEMENTACAO.md) e não substituem este roteiro.

## Preparação

1. Na 0.8.1, exporte um backup completo e guarde o arquivo. Depois da atualização, a 0.8.1 não abre mais a base nem os backups novos.
2. Instale um APK desta branch por cima.
3. Anote o volume de dois treinos, para comparar.

## Roteiro

Marque cada item com OK, Falhou ou Não testado.

| # | Passo | Esperado |
| --- | --- | --- |
| H01 | Abra o app atualizado e confira planos, histórico e os dois treinos anotados | Tudo igual, com os mesmos volumes |
| H02 | Histórico → Filtros → período personalizado | "Início" e "Fim" legíveis, sem quebra letra a letra, e os sete dias da semana visíveis |
| H03 | Escolha um único dia e aplique; depois, um intervalo | O filtro mostra só os treinos dos dias escolhidos |
| H04 | Exercícios → lápis em "Puxada frontal" ou outro nativo. Mude o nome e a descrição e salve | Aparece "Nativo · editado". O nome novo vale na biblioteca e no plano |
| H05 | Abra de novo e toque em "Restaurar padrão original" | Volta ao original. Uma observação sua no exercício continua |
| H06 | Exercícios → Grupos → crie "Lombar". Tente criar "lombar" e "Bíceps" | O primeiro é criado; os outros avisam que o nome já existe |
| H07 | Edite um exercício, marque "Lombar" e dê fator 0,3. Tente também 1,5 | 0,3 é aceito; 1,5 mostra o erro e não salva |
| H08 | Tente excluir "Lombar" e depois arquive | A exclusão é recusada por estar em uso. Arquivado, some das novas escolhas e continua no exercício |
| H09 | Histórico → filtro de grupo "Bíceps" | Treinos de costas com puxada aparecem. Três séries com fator 0,5 valem 1,5 em "Séries equivalentes" |
| H10 | Mude o fator de bíceps da "Puxada frontal" e volte ao mesmo filtro | Os valores do filtro mudam; o volume do treino não |
| H11 | Durante um treino, edite um exercício dele pelo plano e volte | Cargas, repetições e séries concluídas continuam |
| H12 | Configurações → exportar backup, tipo `.txt` | O seletor sugere um nome terminado em `.txt` |
| H13 | Importe esse `.txt` e depois o `.loggym` guardado na preparação | Os dois importam |
| H14 | Backup automático já configurado antes da atualização | Continua gravando `.loggym` |
| H15 | Troque o tipo para `.txt` em um destino de pasta | Um novo `.txt` aparece e o `.loggym` fica como cópia anterior, conforme a quantidade escolhida |
| H16 | Com um arquivo único no Google Drive, troque para `.txt`; antes, cancele o seletor uma vez | Cancelar não muda nada. Depois de escolher, o `.txt` aparece no Drive |
| H17 | Registre uma carga fácil de reconhecer, espere o backup e peça ao Gemini ou ao ChatGPT, com o arquivo do Drive, a data e a carga desse treino | A resposta bate com o app. Anote a data e a ferramenta |
| H18 | Tema escuro, fonte grande e TalkBack nas telas de grupos, no formulário e no filtro | Nada cortado; campos e botões anunciados com o nome do grupo |
| H19 | No treino, em um exercício unilateral sem repetições preenchidas, segure ou toque para editar um lado, informe 9 e confirme com a opção "Usar estas repetições no outro lado" ligada | O outro lado mostra 9, ainda por confirmar. A próxima série não muda |
| H20 | Em uma série com repetições já preenchidas, edite um lado | A opção vem desligada. Confirmando assim, o outro lado não muda; ligando antes, é substituído |
| H21 | Abra o segundo lado, depois de confirmar o primeiro | A opção não aparece |

## Resultado

Em 21/12/2026, o Rhuan informou que realizou os testes manuais e aprovou todos. Não informou aparelho, versão do Android nem resultado por item; por isso, TalkBack e a leitura do `.txt` por Gemini ou ChatGPT não têm evidência própria.
