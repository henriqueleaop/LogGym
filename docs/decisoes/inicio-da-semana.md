# Início da semana nas Configurações

UX-FB-31, pedido do Rhuan em 21/12/2026, com plano aprovado por ele em 24/12/2026. Implementado sobre a 0.9.1. Muda o DataStore (uma preferência) e o backup público (v11). Room e catálogo não mudam.

## Regras

| Tema | Regra |
| --- | --- |
| Opções (RF-235) | Domingo, segunda-feira ou sábado, em Configurações. *Ampliado para os [sete dias](configuracoes-e-janelas.md#início-da-semana) em 25/12/2026* |
| Padrão (RF-235) | Segunda-feira, que já aparece marcada. Sem valor, ou com um valor desconhecido no aparelho, vale segunda. O padrão fica em um só lugar: `WeekStart.DEFAULT` |
| Alcance (RF-236) | Calendário do Histórico, filtro "Esta semana", seletor de período e Estatísticas (dias na semana, média, semanas seguidas e mapa) |
| Efeito | Imediato. Treinos, datas e cores não mudam; média e semanas seguidas podem mudar, porque os dias se agrupam de outro jeito |
| Backup (RF-237) | O arquivo v11 leva a escolha. Arquivos v2–v10, ou com o campo ausente ou nulo, deixam a semana na segunda. Um valor que não existe recusa o arquivo |

Restaurar um backup antigo desfaz a escolha feita no aparelho. A confirmação da restauração já avisa que as configurações atuais são substituídas.

## Como funciona

- `WeekStart` guarda a chave estável e a regra `weekOf`, usada por `HistoryFilter`, `ActivityStatistics` e pelo calendário.
- O seletor de período é o do Material 3, que tira o primeiro dia da região do idioma. `rangeLocale` escolhe uma região em português que comece no dia desejado; os textos continuam iguais. O teste confere os dois pontos no aparelho. *Substituído em 25/12/2026 pelo [seletor próprio](seletor-de-datas.md), que usa `WeekStart` direto.*
- A preferência entra na comparação do backup automático. A primeira execução depois de atualizar pode gravar uma cópia a mais.

## O que substitui

- [S15](S15-historico.md): a semana deixa de começar sempre na segunda.
- [S5](S5-backup.md) e posteriores: a lista de preferências do backup ganha `weekStart`. O app 0.9.1 não abre arquivos v11.
