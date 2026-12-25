# Seletor de datas único

Pedido pelo Rhuan em 25/12/2026, com capturas do calendário do celular dele como referência visual e de interação (RF-268 a RF-271). Substitui os calendários do Material usados no Histórico, nas Estatísticas e na edição de um treino. O [cabeçalho do UX-FB-28](S21-exercicios-grupos-backup.md#ux-fb-28-seletor-de-período) e a forma de aplicar o [início da semana](inicio-da-semana.md) ao seletor deixam de valer; o resultado de cada um foi mantido.

## Onde vale

| Lugar | Tipo | Limite | Limpar |
| --- | --- | --- | --- |
| Filtro Período do Histórico | Período | Nenhum novo | Tira o período; os outros filtros ficam |
| Músculos e detalhe do músculo | Período | Até hoje | Volta aos 30 dias, que é o padrão |
| Data de um treino concluído | Data única | Nenhum novo | Não há: um treino não pode ficar sem data |

O calendário mensal do Histórico não é um seletor: ele mostra os treinos por cor e continua igual. Só ganhou as mesmas rodas, com mês e ano, entre o primeiro treino e o mês atual. Tocar no título abria o mês atual; essa ação passou para um botão junto das rodas.

O relógio de início e término do treino também continua o mesmo, porque escolhe horas e não datas.

## Regras

| Tema | Regra |
| --- | --- |
| Duas visualizações | Tocar no título troca o calendário por rodas de dia, mês e ano, e de volta |
| Campo ativo | Início e Fim são tocáveis. O destacado recebe a próxima data |
| Toque no calendário | O início escolhido passa a vez para o fim. Um fim antes do início recomeça o período nesse dia |
| Só o início | Vale um dia, e o campo mostra uma data só |
| Rodas | A data do centro vale assim que aparece. Um dia que não existe no mês vira o último dele. Dia e mês dão a volta, sem mudar o mês ou o ano |
| Início depois do fim | Só pode acontecer nas rodas. O app avisa e não deixa aplicar, sem descartar a outra data |
| Marcar e aplicar | Nada muda na tela antes de "Aplicar". "Cancelar" mantém o que estava aplicado |
| Ao abrir | Mostra o período aplicado. No Histórico, "Esta semana" e os outros prontos abrem com as datas deles |
| "X" no campo | Aparece só com período aplicado. Remove na hora e não abre o seletor |
| "Limpar" no seletor | Esvazia a escolha e, se havia período aplicado, já o remove da tela. A janela continua aberta para uma nova escolha, e "Cancelar" vira "Fechar" |

## Diferenças em relação à referência

- As cores são as do LogGym. Domingo não fica em vermelho, que no app indica erro.
- O ano aparece junto da data, no lugar do horário, para não confundir datas antigas.
- Com letra grande em tela estreita, cada campo ocupa uma linha, e os dias da semana ficam só com a inicial.
- Com o celular deitado, as datas e os botões ficam ao lado do calendário.

## Implementação

- `DateSelection` tem as regras de toque, rodas e limpeza, sem depender da tela.
- `DateRangeDialog` e `SingleDateDialog` abrem a mesma janela. `DateFilterChip` é o campo com o "X". Todos ficam em `ui/components`.
- O início da semana vem de `WeekStart`, sem recorrer à região do idioma.
- Room, backup, catálogo e DataStore não mudam.
