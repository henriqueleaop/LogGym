# Músculos e séries diretas

UX-FB-56, a partir de uma revisão externa enviada pelo Henrique em 29/12/2026. Plano aprovado por ele na mesma data. A lista completa está no [antes e depois por exercício](../implementacao/UX-FB-56-ANTES-E-DEPOIS.md).

> A [UX-FB-60](regras-de-participacao.md#2-músculos) divide o Manguito rotador e troca Parte superior das costas por Romboides. A regra das séries diretas continua.

## Regras

| # | Antes | Agora |
| --- | --- | --- |
| 1 | Só o músculo principal contava como série direta | Direta quando o músculo é o principal **ou** participa com 1. O principal com fator menor que 1 continua direto |
| 2 | Braquiorradial dentro de "Extensores do antebraço" | Subgrupo **Braquiorradial**, em Antebraços. Substitui os extensores nas roscas martelo e inversa |
| 3 | Braquial dentro de Bíceps | **Braquial** é um grupo |
| 4 | Abdução em "Abdutores" e em "Glúteo médio e mínimo" | Só em **Glúteo médio e mínimo** |
| 5 | Tibial anterior dentro de Panturrilhas | **Tibial anterior** é um grupo |
| 6 | Rotação de ombro em "Ombros", sem subgrupo | Subgrupo **Manguito rotador**, em Ombros |

A regra 1 não muda nenhum total, só a separação entre diretas e indiretas, a frequência e a última série direta. O critério do valor 1 no catálogo já era "o principal, ou outro comparável a ele".

Exemplos:

- 4 séries de agachamento: Glúteos tinha 4 indiretas e passa a ter 4 diretas.
- 3 séries de rosca martelo: Bíceps vai de 3 diretas para 1,5 indireta, e Braquial fica com 3 diretas.
- 3 séries de supino, com tríceps 0,5: tríceps continua com 1,5 indireta.

## Onde aparece

- **Músculos, nas Estatísticas:** linhas próprias para Braquial e Tibial anterior.
- **Plano, nas Estatísticas:** a conta segue só pelo principal. Martelo passa para Braquial, abdução para Glúteos e tibial para Tibial anterior.
- **Filtros e escolhas:** a rosca martelo aparece em Bíceps, com as outras roscas, e também em Braquial. Abdução fica em Glúteos.
- **Trocar exercício:** a martelo e uma rosca criada pela pessoa continuam uma como opção para a outra.
- **Abdutores** sai das novas escolhas. Continua onde a pessoa já marcou, inclusive como grupo principal de um subgrupo dela.

## Efeito nos dados

- **As estatísticas de treinos já feitos mudam**, porque usam a [classificação atual do exercício](S21-exercicios-grupos-backup.md#ux-fb-23-participação-de-cada-grupo). Cargas, repetições, volume em kg e recordes não mudam.
- **Catálogo v12.** Muda a participação de 27 variações: 13 oferecidas e 14 retiradas. `exercises.tsv` ganha `groups_before_split`, com a participação da v11, e as assinaturas v1 a v11 não mudam. A da v11 passou a ter teste próprio.
- **Room v16 e backup v16, sem mudança.** As chaves atuais continuam; entram `brachioradialis` e `rotator_cuff`. Um arquivo com o catálogo v12 não abre em versões anteriores do app, que pedem atualização.
- **O que a pessoa marcou fica como está**, em exercícios próprios e em nativos editados. Os que usam Braquial ou Tibial anterior passam a contar no grupo novo, e não mais em Bíceps ou Panturrilhas.
- **Grupo próprio com o nome de um nativo novo**, como "Braquial", continua valendo, e o backup dele também. A importação só recusa os nomes dos 14 grupos originais.

## Limites

- Os valores 1 e 0,5 não foram revistos. Os estudos citados na revisão externa não foram conferidos.
- Trocar "extensores" por "braquiorradial" nas roscas separa um rótulo que já reunia os dois. Não vem de um estudo novo.
- "Manguito rotador" reúne as rotações interna e externa, que usam partes diferentes dele.
- Continua faltando a revisão por profissional de educação física.

## Decisões substituídas

- [Telas de estatísticas](estatisticas.md#músculos-rf-255-rf-256): a definição de séries diretas e indiretas, aprovada pelo Rhuan em 25/12/2026.
- [Subgrupos novos](detalhes-do-exercicio-e-resumo.md#subgrupos-novos): Braquial em Bíceps, braquiorradial nos extensores e Tibial anterior em Panturrilhas.
- [Subgrupos musculares](subgrupos-musculares.md): rotação de ombro em "Ombros (sem subgrupo)".
- [Participação muscular](participacao-muscular.md): as linhas de abdução e de rosca martelo e inversa.
