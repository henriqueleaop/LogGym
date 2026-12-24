# Homologação: início da semana e exercícios entre divisões

Situação: **aprovada pelo responsável (Rhuan) em 24/12/2026**, em aprovação geral, sem marcação item a item. Sai na 0.9.2; as telas de estatísticas ficaram para depois, por decisão dele na mesma data. Decisões sobre a [semana](../decisoes/inicio-da-semana.md) e as [divisões](../decisoes/exercicio-entre-divisoes.md); [resultados automatizados](../implementacao/SEMANA-DIVISOES-IMPLEMENTACAO.md).

Instale um APK desta branch por cima do atual. Faça antes um backup manual: o 0.9.1 não abre os backups gerados por esta versão. Marque cada item com OK, Falhou ou Não testado.

## Início da semana

| # | Passo | Esperado |
| --- | --- | --- |
| D01 | Abra Configurações | "Início da semana" mostra segunda-feira marcada |
| D02 | Escolha domingo e abra o Histórico | O calendário começa em D, com cada dia na coluna certa. Treinos e cores não mudam |
| D03 | Em Período, use "Esta semana" e depois abra o seletor de datas | Os dois seguem o domingo |
| D04 | Abra Estatísticas | O mapa e "dias nesta semana" seguem o domingo; média e semanas seguidas podem mudar |
| D05 | Feche o app, abra de novo e gire a tela | A escolha continua |
| D06 | Exporte um backup, mude para sábado e restaure o arquivo | Volta para domingo |
| D07 | Restaure um backup de versão anterior | A semana fica na segunda |

## Exercícios entre divisões

Use um plano com três divisões, uma delas vazia.

| # | Passo | Esperado |
| --- | --- | --- |
| D08 | Segure a alça de um exercício | Ele ganha cor e cresce aos poucos; o celular vibra e o arraste começa sem salto |
| D09 | Segure e solte antes da vibração; depois segure e role a lista | O efeito some e nada é reordenado |
| D10 | Arraste até o meio de outra divisão | A divisão fica destacada, os exercícios abrem lugar com a mesma animação da reordenação e ele entra ali, com a mesma meta |
| D11 | Arraste até a divisão vazia | O exercício entra nela |
| D12 | Arraste até uma divisão fora da tela, com o dedo perto da borda | A lista rola sozinha e o exercício continua na mão |
| D13 | Solte fora de qualquer divisão | Ele volta à origem e a ordem não muda |
| D14 | Arraste para uma divisão que já tem o exercício | Aparece "Já está em…"; ao soltar, ele volta e um aviso é mostrado |
| D15 | No menu do exercício, use "Mover para outra divisão" | Ele entra no fim da divisão escolhida |
| D16 | Com um treino em andamento, mova um exercício da divisão dele e outro para ela | O app pergunta se muda também o treino. Recusar altera só o plano |
| D17 | Reordene dentro da mesma divisão e no treino em andamento | Tudo como na 0.9.1 |
| D18 | Com o TalkBack, mova um exercício pelo menu | As divisões e o aviso final são lidos |
| D19 | Repita D08 e D10 no tema escuro e com fonte grande | Destaque e linha visíveis, nomes sem corte |
