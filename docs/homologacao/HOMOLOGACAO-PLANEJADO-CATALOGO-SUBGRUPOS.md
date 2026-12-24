# Homologação: treino planejado, catálogo e subgrupos

Situação: **aprovada pelo responsável (Rhuan) em 24/12/2026**, em aprovação geral, sem marcação item a item. Decisões sobre o [treino planejado](../decisoes/treino-planejado.md), o [catálogo e a busca](../decisoes/catalogo-e-busca.md) e os [subgrupos](../decisoes/subgrupos-musculares.md); [resultados automatizados](../implementacao/PLANEJADO-CATALOGO-SUBGRUPOS-IMPLEMENTACAO.md).

Instale um APK desta branch por cima do atual. Faça antes um backup manual: o 0.9.1 não abre os backups gerados por esta versão. Marque cada item com OK, Falhou ou Não testado.

## Atualização

| # | Passo | Esperado |
| --- | --- | --- |
| E01 | Abra o app atualizado e veja plano, histórico e evolução | Tudo como antes, com os mesmos treinos, cargas e números |
| E02 | No Histórico, filtre por Costas, Ombros e Peito | Mesmos totais da versão anterior |

## Biblioteca e busca

| # | Passo | Esperado |
| --- | --- | --- |
| E03 | Busque "inseto" | Nenhum exercício |
| E04 | Busque "Dead Bug", "deadbug" e "dead-bug" | Dead bug primeiro, depois a versão com halter |
| E05 | Busque os nomes que você cadastrou à mão, como "puxada alta pronada", "cross polia alta" e "high row" | Aparece o equivalente nativo |
| E06 | Repita uma busca ao adicionar exercício no plano e durante o treino | Mesmo resultado |
| E07 | Percorra as famílias que você usa | Nada que você usa sumiu; nomes claros |

## Subgrupos

| # | Passo | Esperado |
| --- | --- | --- |
| E08 | Em Exercícios, filtre por Costas e depois por Dorsais | Os subgrupos aparecem depois de tocar no grupo |
| E09 | Em "Grupos musculares", crie um grupo e escolha "Faz parte de": Costas | Ele aparece dentro de Costas |
| E10 | Edite um exercício e marque o seu subgrupo | Fica marcado o subgrupo, e não o grupo |
| E11 | No Histórico, abra Costas no filtro e escolha um subgrupo | Séries e volume só daquela parte. O total de Costas não passa das séries feitas |
| E12 | Crie um grupo com dois subgrupos sem uso e exclua o grupo | O aviso lista os subgrupos e informa que também serão excluídos. Ao confirmar, os três somem |
| E12b | Crie um subgrupo de Costas, marque-o em um exercício que já tenha treino feito e exclua o subgrupo | O aviso mostra o exercício, os planos, os treinos e como ele fica. Depois, ele conta em Costas (sem subgrupo), e o total de Costas no histórico não muda |
| E12c | Crie um grupo principal, marque-o em um exercício junto com outro grupo e exclua-o | O exercício continua no plano, com as mesmas metas e só com o outro grupo, de fator igual. Marcado apenas no grupo excluído, fica sem grupo |
| E12d | No aviso, toque em Cancelar | Nada muda |
| E12e | Ao editar um exercício, abra "Gerenciar grupos", exclua um grupo marcado nele e volte | O formulário mostra a nova classificação e mantém o que foi digitado |

## Treino e backup

| # | Passo | Esperado |
| --- | --- | --- |
| E13 | Faça um treino trocando, pulando e acrescentando um exercício, e conclua | Tudo como antes; nenhuma tela nova |
| E14 | Exporte um backup, crie outro treino e restaure o arquivo | Volta ao estado do arquivo, com os subgrupos |
| E15 | Restaure um backup feito antes desta versão | Abre sem perda |
| E16 | Repita E04, E08 e E10 no tema escuro, com fonte grande e com o TalkBack | Nada cortado; grupos e subgrupos são lidos com o estado de marcado |
