# Catálogo de exercícios

**Vigente: v12**, da 1.2.0, gerada pelas [regras de participação](regras-de-participacao.md), depois da v11, da 1.1.0 ([características](caracteristicas-da-variacao.md)).

Antes delas, a v8, de 27/12/2026, só com exercícios de força: 35 exercícios pai e 288 variações comuns ([regras](exercicios-pai-e-variacoes.md#catálogo-v8-só-exercícios-de-força)).

Antes dela, a v7, de 26/12/2026, que só acrescenta a [classificação por subgrupo](detalhes-do-exercicio-e-resumo.md#subgrupos-novos) à v6, de 25/12/2026, com 48 exercícios pai e 357 variações comuns ([regras](exercicios-pai-e-variacoes.md) e [lista](../implementacao/UX-FB-30-LISTA-DE-EXERCICIOS.md)). `families.tsv` deu lugar a `bases.tsv` e `variations.tsv`.

Antes delas, a v5, de 24/12/2026, com 421 variações na biblioteca e 234 retiradas ([regras e lista](catalogo-e-busca.md)). O texto abaixo descreve a v4; o que mudou está na tabela de campos e na decisão da v5.

Documento trazido do commit `128ce96`, de Henrique Leão, e atualizado na [S18](S18-refinamentos-treino-catalogo.md). O catálogo v4, da 0.8.1, não tem exercícios novos: só troca o equipamento de dez variações para "duas polias" ([regra e lista](duas-polias.md)).

Ampliação da biblioteca nativa solicitada em 19/12/2026, com 652 exercícios executáveis em 71 famílias. A fonte de dados é [exercises.tsv](../../app/src/main/resources/com/loggym/data/seed/exercises.tsv), em UTF-8, com uma linha por variação.

O exercício pai representa um movimento ou uma família de movimentos. Por exemplo, Supino reúne as variações reto, inclinado, declinado, vertical, máquina, Smith, polia e halteres. O pai tem chave própria e nome, e cada variação tem sua própria chave para planos, execução e histórico. O seletor e a biblioteca seguem essa hierarquia e a busca aceita nomes, famílias, aliases e tags.

## Campos

| Campo | Finalidade |
| --- | --- |
| `key` | Identidade estável da variação |
| `parent_key`, `parent` | Identidade e nome da família |
| `name`, `aliases` | Nome em uso no Brasil e sinônimos para busca, separados por ponto e vírgula |
| `muscle_groups` | Grupos do enum de domínio, separados por vírgula |
| `tracking_type`, `is_unilateral` | Tipo de registro do LogGym e indicação de registro por lado |
| `tags` | Equipamentos, execução, posição, pegada e outras características, separados por vírgula |
| `description` | Descrição curta, adequada à família ou à variação |
| `catalog_version`, `catalog_order` | Versão de inclusão e ordem estável para compatibilidade do backup |
| `equipment`, `is_alternating` | Acrescentados na S18 para a regra de volume da S17 |
| `published_name`, `published_groups` | Na v5: nome e grupos até a v4, para conferir backups antigos e manter as assinaturas |
| `retired` | Na v5: fora da biblioteca, com a chave ainda válida |

O grupo principal de cada família fica em `families.tsv` (até a v5). Na v5, o arquivo também traz os apelidos da família inteira.

Na S18, unilateral e alternado passaram a ser exclusivos, como na S17: as 50 variações v3 marcadas como unilaterais e com a tag `alternado` são registradas como alternadas. Para movimentos legados de classificação ambígua (afundo com halteres e glúteo na máquina), a tag representa o movimento e o valor publicado de registro por lado é preservado. O grupo de filtro Panturrilhas inclui dorsiflexões porque o enum atual reúne a região da perna inferior; a tag `tibial_anterior` identifica o músculo específico.

## Nomenclatura

O nome principal usa o termo empregado na musculação brasileira quando há equivalente usual (remada, supino, flexão nórdica, levantamento terra). Nomes técnicos conhecidos como Dead bug, Bird dog, Pallof press, Face pull, Stiff, Pullover, Frog pump e Farmer's walk são preservados. O catálogo inclui os aliases internacionais para busca. As descrições são redação própria e não reproduzem bibliotecas de terceiros.

Referências pontuais consultadas para nomenclatura:

- [Dead bug, biblioteca Maxterius](https://www.maxterius.com.br/exercicios/dead-bug/)
- [Guia de exercícios com elásticos, Editora Científica Digital](https://downloads.editoracientifica.com.br/books/978-65-5360-644-9.pdf#page=63) (Pallof press e Bird dog).
- [Confederação Brasileira de Levantamento de Pesos](https://www.cblp.org.br/feita-de-titanio-nathasha-rosa-fatura-uma-prata-e-dois-bronzes-nos-49kg-do-pan-americano-de-levantamento-de-pesos/) (arranco e arremesso).
- [Farmer's walk e Suitcase carry, RepCount](https://www.repcountapp.com/pt-br/exercises/farmers-walk).

## Compatibilidade

O catálogo v3 acrescenta 590 exercícios aos 62 das versões anteriores, com as mesmas chaves, nomes, descrições, grupos, tipos de registro e ordem publicada para v1 e v2. As duas assinaturas anteriores continuam reproduzíveis. Pai, etiquetas e apelidos são resolvidos pelo catálogo local, usando `native_key`, e não vão para o banco. O sincronizador inclui os novos registros preservando anotações e a precedência de nomes personalizados.

## Diferenças em relação ao arquivo de origem

| Mudança | Motivo |
| --- | --- |
| 50 variações unilaterais viraram alternadas | Evitar dois registros por lado em movimento alternado |
| Equipamento em 379 variações | Regra de volume: dois halteres × 2 |
| Apelidos "Inseto morto" (Dead bug) e "French press" (Tríceps francês) | Busca; o nome exibido segue o usual |
| Grupo principal por família | Filtro sem repetir a família em grupos coadjuvantes |

Nenhuma variação foi removida ou renomeada.

O conteúdo foi revisado editorialmente e os dados são validados por testes de estrutura e compatibilidade. A revisão individual por profissional de educação física e a homologação manual do aplicativo pelo responsável são etapas próprias.

## Verificação na branch de origem (19/12/2026)

- Dados: 652 chaves e nomes únicos, 71 famílias, 103 tags distintas, 67 variações por tempo. As assinaturas dos catálogos v1 e v2 foram conferidas contra a versão publicada.
- Windows, JDK 25: `assembleDebug` e `lintDebug` aprovados.
- `testDebugUnitTest`: 353 testes, 348 aprovados, 1 ignorado e 4 falhas de renomeação de arquivos temporários em `DataStoreDraftTimerStoreTest`. Esse impedimento no Windows está registrado em [SPRINTS](../projeto/SPRINTS.md). Os 57 testes de catálogo, busca, repositório de exercícios, seed e backup foram aprovados.
- Android, emulador API 37: três cenários instrumentados executados separadamente e aprovados (`libraryFindsNativeVariationByFamilyEquipmentAndExecution`, `libraryScrollSurvivesTabSwitchAndActivityRecreation` e `libraryQueryFilterSurviveTabsBackAndRecreation`).
