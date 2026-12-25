# Homologação: telas de estatísticas

Situação: **aprovada pelo responsável (Rhuan) em 25/12/2026**, em aprovação geral, sem marcação item a item. Sai na 0.10.0. Regras na [decisão](../decisoes/estatisticas.md).

O APK de debug só instala por cima de outro APK de debug feito no mesmo computador. Se o Android recusar, porque o aparelho tem a versão publicada, **não desinstale: isso apaga os dados**. Use um emulador e importe nele um backup manual. Os dados não mudam de formato, então os backups da 0.9.2 continuam valendo nos dois sentidos. Marque cada item com OK, Falhou ou Não testado.

A aba Plano só usa treinos feitos a partir da 0.9.2. Para testá-la, faça ao menos um treino completo.

## Geral e Músculos

| # | Passo | Esperado |
| --- | --- | --- |
| F01 | Abra Estatísticas | Quatro abas. Em Geral, séries, recordes e plano da semana; a frequência e o resumo continuam como antes |
| F02 | Toque em cada número de "Esta semana" | Abre a aba que o explica |
| F03 | Em Músculos, alterne entre 7, 14, 30 e 90 dias | Os números fazem sentido para o que você treina, com diretas e indiretas separadas e o traço do plano |
| F04 | Abra um músculo e toque em "Ver treinos" | O Histórico abre filtrado, com a seta de voltar, e "Séries equivalentes" é igual ao "Total no período" do músculo |
| F05 | Volte a Músculos e abra Costas, Ombros ou Peito | Mostra os subgrupos e os exercícios que contribuíram |

## Exercícios e recordes

| # | Passo | Esperado |
| --- | --- | --- |
| F06 | Em Exercícios, confira a melhor série de três exercícios que você conhece bem | Correta |
| F07 | Abra um exercício em que você subiu repetições sem subir a carga | Em Recordes, aparece como recorde de repetições. Em Evolução, "Repetições na carga" mostra a subida |
| F08 | Abra o histórico do mesmo exercício pela biblioteca e durante um treino | As mesmas três abas |
| F09 | Conclua um treino batendo uma carga | O resumo na Home mostra o recorde |
| F10 | Conclua um treino como parcial | Nenhum recorde é mostrado |

## Plano e Histórico

| # | Passo | Esperado |
| --- | --- | --- |
| F11 | Faça um treino pulando um exercício e trocando outro. Veja a aba Plano | O pulado aparece em "Mais pulados"; as séries do substituto contam como feitas |
| F12 | Adiante em uma divisão um exercício de outra, na mesma semana, e depois faça a outra sem ele | A semana conta o exercício como feito; o detalhe do segundo treino continua dizendo que faltou |
| F13 | Abra no Histórico um treino novo e um antigo | O novo mostra as séries previstas; o antigo não mostra nada sobre isso |
| F14 | No calendário do Histórico, mude de mês | A legenda mostra só as divisões daquele mês, e "Parcial" quando houver |

## Refinamentos de navegação e filtros

| # | Passo | Esperado |
| --- | --- | --- |
| F18 | Em um músculo, escolha 90 dias, toque em "Ver treinos", abra um treino e volte duas vezes. Faça uma vez pela seta e outra pelo gesto do Android | Retorna ao mesmo músculo, com 90 dias e no mesmo ponto da tela. A aba Histórico continua sem filtro |
| F19 | Olhe um músculo com séries diretas e indiretas, na lista e no gráfico por semana | Uma barra só, com encontro reto e pontas arredondadas apenas por fora |
| F20 | Em Músculos, troque a ordem para Diretas, Indiretas e Alfabética | A lista muda de ordem e continua assim ao abrir um músculo e voltar |
| F21 | Em Personalizado, escolha duas datas e abra um músculo | O botão mostra as datas nas duas telas. Números, gráfico e exercícios são só desse período. Dias futuros não podem ser escolhidos |
| F22 | Escolha um período em que você não treinou | Séries zeradas ou mensagem de vazio, sem erro |
| F23 | Em Exercícios, escolha Costas e depois um subgrupo. Combine com a busca e com a ordem | Só aparece o que atende a tudo. "Todos" remove o filtro, e sem resultado há "Limpar filtros" |
| F24 | Role a lista filtrada, abra um exercício e volte pela seta e pelo gesto | Abre em tela cheia, com Evolução, Recordes e Treinos. A lista volta igual e no mesmo ponto |

## Seletor de datas

| # | Passo | Esperado |
| --- | --- | --- |
| F25 | Em Histórico, Período, Personalizado, toque em dois dias de semanas diferentes e aplique | Faixa contínua entre os dias. A lista e o campo mostram o período |
| F26 | Abra de novo e toque no título do mês. Leve as rodas a uma data de um ano atrás e volte ao calendário | Dia, mês e ano mudam sem passar mês a mês, e o calendário volta nessa data |
| F27 | Nas rodas, deixe o início depois do fim | Aviso, e "Aplicar" desligado até corrigir |
| F28 | Com um grupo e um período aplicados, toque no "X" do período | O período sai na hora, sem abrir o seletor. O grupo continua |
| F29 | Aplique um período em Músculos, abra o seletor e toque em "Limpar" e "Fechar" | A tela volta aos 30 dias sem outra confirmação |
| F30 | Aplique períodos diferentes na lista de músculos, no detalhe e na aba Histórico | Um não muda o outro |
| F31 | Edite a data de um treino concluído | O mesmo seletor, com uma data só e sem "Limpar" |
| F32 | No calendário do Histórico, toque no título | Rodas de mês e ano, só entre o primeiro treino e o mês atual, e "Ir para o mês atual" |

## Interação e janelas

| # | Passo | Esperado |
| --- | --- | --- |
| F33 | Em Músculos, toque no "i" e depois em Diretas, Indiretas e Plano | A explicação abre junto do que foi tocado e fecha no segundo toque. O "i" fica cheio enquanto aberta |
| F34 | Abra um músculo e toque em duas colunas do gráfico, depois de novo na segunda | Os valores aparecem acima da coluna, mudam com ela e somem |
| F35 | No mesmo músculo, veja "Exercícios que contribuíram" | Diretas e indiretas separadas, com a conta de cada exercício |
| F36 | Em Exercícios, escolha um plano inativo e um treino dele. Combine com um grupo e ordene por nome | Só aparece o que foi feito nele. O "X" de cada filtro tira só aquele |
| F37 | Abra um exercício com vários treinos e alterne as métricas e os períodos | Abre em Evolução. As diferenças conferem com os treinos, e nenhuma mostra "0 kg" |
| F38 | Toque em pontos do gráfico de um exercício feito em mais de uma divisão | Cores iguais às das divisões, com nome, valor, data e plano |
| F39 | Abra "Novo grupo", "Novo plano", a edição de uma divisão e uma exclusão | Espaçamento igual, nada encostado e ações no mesmo lugar |
| F40 | Na Evolução de um exercício, toque em "Personalizado", aplique um período e depois toque no "X" | O gráfico e a comparação usam só as datas escolhidas. O "X" volta aos 6 meses |
| F41 | Edite um exercício, toque no equipamento marcado e salve | Fica sem equipamento. Nenhum campo mostra "(opcional)" ou "Não informado", e "Gerenciar grupos" está alinhado aos títulos |
| F42 | Em Grupos musculares, toque em Costas duas vezes | Os subgrupos aparecem e somem. Grupos sem subgrupos não têm seta |

## Backup

| # | Passo | Esperado |
| --- | --- | --- |
| F17 | Exporte um backup completo. Exporte outro **sem histórico**, escolhendo o mesmo arquivo para substituir. Importe-o e pare na prévia | O arquivo é aceito e a prévia mostra um backup sem histórico. Cancele para não substituir seus dados |

## Aparência

| # | Passo | Esperado |
| --- | --- | --- |
| F15 | Repita F03, F05, F07, F11, F25 e F26 no tema escuro e com fonte grande | Nada cortado |
| F16 | Use o TalkBack em Músculos e no gráfico por semana. No seletor de datas, passe pelos dias e pelas rodas | Lê o músculo com os números e os valores de cada semana. Lê a data inteira e o que ela é no período; as rodas mudam de valor pelo gesto de ajuste |
