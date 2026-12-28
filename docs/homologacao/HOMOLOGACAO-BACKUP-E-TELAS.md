# Homologação: destino do backup, campos de nome e telas vazias

Situação: **aprovada pelo Henrique em 28/12/2026**, na conversa, para a 1.1.0. Ele não informou resultado por passo; TalkBack e Google Drive real seguem sem registro. Roteiro de 28/12/2026 para o Henrique, a fazer na 1.1.0. Regras em [backup automático](../decisoes/S19-backup-automatico.md#destino-que-não-responde) e [telas vazias e nomes](../decisoes/telas-vazias-e-nomes.md).

Se o aviso do backup ainda estiver no celular, tire uma captura **antes** de escolher o destino de novo.

| # | Passo | Esperado |
| --- | --- | --- |
| B01 | Com o destino no Google Drive, atualize o app por cima da versão instalada e abra-o | O destino e as opções continuam iguais |
| B02 | Desative a conta Google no aparelho, altere um dado e espere. Ative a conta de novo | O app diz que o Google Drive não respondeu e tenta de novo sozinho. O destino continua |
| B03 | Apague o arquivo pelo Drive e toque em "Fazer backup agora" | O app avisa na hora que o destino não encontrou o arquivo, sem trocar de destino |
| B04 | Quando aparecer "Reconectar", escolha outro arquivo e depois o certo | O outro é recusado e fica intacto. O certo volta a ser usado, sem duplicar no Drive |
| B05 | Abra "Detalhes do último problema" | Mostra data, etapa, causa e permissão, sem conta nem endereço. "Copiar" funciona |
| B06 | Edite um exercício e escreva um nome bem longo | O nome quebra em até 3 linhas e dá para editar até o fim. Enter conclui |
| B07 | Veja esse exercício no treino, no plano e no histórico | No máximo 2 linhas |
| B08 | Num app sem dados, abra Planos, Estatísticas e Histórico | Desenho, frase e botão. Estatísticas não mostra as abas |
| B09 | TalkBack nas telas vazias e no campo de nome | Lê título, frase e botão, sem anunciar o desenho |
