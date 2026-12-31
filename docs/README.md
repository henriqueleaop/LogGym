# Documentação do LogGym

Este índice reúne as fontes de consulta para desenvolvimento, planejamento e validação. Os registros históricos de cada sprint descrevem o contexto, as versões e as verificações da época. Para o comportamento atual, consulte a arquitetura, a especificação em conjunto com as decisões posteriores e o código.

## Estado do projeto

Referência local em 20/12/2026. A S17 (`feat/melhorias-backlog`) e a S18 (`claude/refinamentos-treino-catalogo`, sobre ela) foram entregues juntas pelo [PR #2](https://github.com/henriqueleaop/LogGym/pull/2) e compõem a versão 0.7.0, publicada neste repositório. A S19 (backup automático) foi entregue pelo [PR #6](https://github.com/henriqueleaop/LogGym/pull/6) e compõe a versão 0.8.0, publicada na mesma data. A versão 0.8.1 reúne a [S20](decisoes/S20-anotacoes-cores-divisoes.md) e a correção de volume das [duas polias](decisoes/duas-polias.md); a release é publicada manualmente pelo responsável. A [S21](decisoes/S21-exercicios-grupos-backup.md) compõe a versão 0.9.0. A versão 0.9.1 reúne a [reordenação de exercícios e os ajustes de interface](decisoes/reordenacao-exercicios.md), sem mudança de dados. Depois dela foram implementados o [início da semana](decisoes/inicio-da-semana.md) e o [exercício entre divisões](decisoes/exercicio-entre-divisoes.md), e depois o [treino planejado](decisoes/treino-planejado.md), [catálogo e busca](decisoes/catalogo-e-busca.md) e [subgrupos](decisoes/subgrupos-musculares.md), que compõem a versão 0.9.2. As [telas de estatísticas](decisoes/estatisticas.md) estão implementadas, ainda sem versão definida.

| Item | Estado |
| --- | --- |
| Aplicativo | 1.2.0 / versionCode 18 no código, ainda não publicada. A última publicada é a 1.1.0, de 28/12/2026 |
| Entregas | S1 a S21 e patch 0.6.1; [cronologia](SPRINTS.md) |
| Banco | Room v10 na 0.8.1; v11 na 0.9.0; v12 na 0.9.2 e na 0.10.0; v15 na 1.0.0; v16 na 1.1.0; v17 na 1.2.0, com migrações sequenciais de 1 a 17 |
| Backup | Exportação v9 e importação v2–v9 na 0.8.1; exportação v10 e importação v2–v10 na 0.9.0; exportação v12 e importação v2–v12 na 0.9.2 e na 0.10.0; exportação v15 e importação v2–v15 na 1.0.0; exportação v16 e importação v2–v16 na 1.1.0; exportação v17 e importação v2–v17 na 1.2.0; catálogo nativo v5 na 0.10.0, v8 na 1.0.0, v11 na 1.1.0 e v12 na 1.2.0; backup automático (S19) |
| Distribuição | Releases v0.2.0 a v0.6.1 publicadas no repositório de origem; a 0.6.1, de 19/12/2026, inclui o APK. A 0.7.0 foi a primeira neste repositório e a mais recente é a [1.1.0](https://github.com/henriqueleaop/LogGym/releases/tag/v1.1.0), de 28/12/2026 |
| Próximas evoluções | [Backlog de UX e produto](BACKLOG-UX.md) |

### Verificações e pendências registradas

- S2 a S7 possuem registros de homologação individual nos respectivos documentos. O aceite coletivo e a avaliação abrangente com TalkBack ainda carecem de registro conclusivo.
- Os roteiros manuais da [S8](homologacao/HOMOLOGACAO-S8.md) e da [S10](homologacao/HOMOLOGACAO-S10.md) permanecem sem fechamento registrado.
- A [S16](SPRINTS.md#sprint-16--treino-em-andamento-integrada--pr-33) registra resultados locais de JVM, instrumentação e lint, inclusive falhas no Windows e instabilidade isolada. As falhas no Windows foram corrigidas depois ([Pipeline e testes](PIPELINE-TESTES.md)). A homologação manual do cronômetro com tela bloqueada, TalkBack, tema escuro e teste com o Rhuan ainda precisa de evidência conclusiva. A CI dos PRs #33 (S16) e #34 (0.6.1) e dos respectivos merges na main foi aprovada. Não há homologação específica do patch 0.6.1 registrada.
- A [entrega de release](RELEASE.md) mantém o procedimento de assinatura e custódia. A primeira publicação foi a 0.2.0 e a mais recente é a 1.1.0. As condições atuais de custódia da chave e de aceite precisam de confirmação própria.

## Onde encontrar cada assunto

| Área | Documentos |
| --- | --- |
| Produto | [Especificação funcional de referência](../especifica_o_funcional_loggym.md), [backlog de UX e produto](BACKLOG-UX.md) |
| Músculos e exercícios | [Variações e ativação muscular](VARIACOES-E-ATIVACAO.md): todas as combinações e o que cada uma muda |
| Planejamento e gestão | [Sprints](SPRINTS.md), [tarefas e política de integração](TAREFAS.md), [pauta S1-04](reunioes/S1-04-pauta.md) |
| Engenharia | [Arquitetura](ARQUITETURA.md), [decisões por sprint](decisoes/), [rastreabilidade de requisitos](RASTREABILIDADE.md) |
| Testes e CI | [Pipeline e testes](PIPELINE-TESTES.md) |
| Validação | [Registros de implementação](implementacao/), [roteiros e registros de homologação](homologacao/) |
| Entrega e apresentação | [Release](RELEASE.md), [demonstração](DEMONSTRACAO.md), [dados de exemplo](demo/README.md) |
| Experiência visual | [Identidade A5 e arquivos originais](loggym%20identidade%20visual/README.md) |
| Histórico de produto | [Propostas de UX e feedbacks na redação original](historico/BACKLOG-UX-REGISTROS.md) |

## Registros por sprint

| Sprint | Decisão | Implementação e verificação | Homologação |
| --- | --- | --- | --- |
| S1 | [Biblioteca e regras](decisoes/S1-04.md), [pauta](reunioes/S1-04-pauta.md) | [Planejamento](SPRINTS.md) | — |
| S2 | [Refinamento S1-04](decisoes/S1-04.md#refinamento-para-a-sprint-2) | [S2](implementacao/S2-IMPLEMENTACAO.md) | [Recuperação](homologacao/S2-06-recuperacao.md) |
| S3 | [Escopo](SPRINTS.md) | [S3](implementacao/S3-IMPLEMENTACAO.md) | [S3](homologacao/HOMOLOGACAO-S3.md) |
| S4 | [Refinamento S1-04](decisoes/S1-04.md#refinamento-aprovado-para-a-sprint-4--24102026) | [S4](implementacao/S4-IMPLEMENTACAO.md) | [S4](homologacao/HOMOLOGACAO-S4.md) |
| S5 | [Backup](decisoes/S5-backup.md) | [S5](implementacao/S5-IMPLEMENTACAO.md) | [S5](homologacao/HOMOLOGACAO-S5.md) |
| S6 | [Execução](decisoes/S6-execucao.md) | [S6](implementacao/S6-IMPLEMENTACAO.md) | [S6](homologacao/HOMOLOGACAO-S6.md) |
| S7 | [Usabilidade](decisoes/S7-usabilidade.md) | [S7](implementacao/S7-IMPLEMENTACAO.md) | [S7](homologacao/HOMOLOGACAO-S7.md) |
| S8 | [Identidade](decisoes/S8-identidade-a5.md) | [S8](implementacao/S8-IMPLEMENTACAO.md) | [S8](homologacao/HOMOLOGACAO-S8.md) |
| S9 | [UX](decisoes/S9-ux.md) | No registro da decisão | — |
| S10 | [Estatísticas](decisoes/S10-estatisticas.md) | No registro da decisão | [S10](homologacao/HOMOLOGACAO-S10.md) |
| S11 | [Execução em blocos](decisoes/S11-execucao-em-blocos.md) | No registro da decisão | — |
| S12 | [Navegação e estatísticas](decisoes/S12-etapa-a-navegacao-estatisticas.md) | [Sprints](SPRINTS.md) | — |
| S13 | [Home](decisoes/S13-etapa-b-home.md) | [Sprints](SPRINTS.md) | — |
| S14 | [Execução do treino](decisoes/S14-etapa-c-execucao.md) | [Sprints](SPRINTS.md) | Relato em Sprints |
| S15 | [Histórico](decisoes/S15-historico.md) | [Sprints](SPRINTS.md) | — |
| S16 | [Tempo, unilateral, cor e patch](decisoes/S16-treino-tempo-unilateral.md) | [Sprints](SPRINTS.md) | Pendências em Sprints |
| S17 | [Melhorias do backlog](decisoes/S17-melhorias-backlog.md) | [Sprints](SPRINTS.md) | [Aprovação geral](homologacao/HOMOLOGACAO-S17.md) |
| S18 | [Execução por lado e catálogo](decisoes/S18-refinamentos-treino-catalogo.md) | [S18](implementacao/S18-IMPLEMENTACAO.md) | [Aprovação geral](homologacao/HOMOLOGACAO-S18.md) |
| S19 | [Backup automático](decisoes/S19-backup-automatico.md) | [S19](implementacao/S19-IMPLEMENTACAO.md) | [Conclusão geral](homologacao/HOMOLOGACAO-S19.md) |
| S20 / 0.8.1 | [Anotações, cores e divisões](decisoes/S20-anotacoes-cores-divisoes.md), [duas polias](decisoes/duas-polias.md) | [S20](implementacao/S20-IMPLEMENTACAO.md) | [Ajustes e duas polias pendentes](homologacao/HOMOLOGACAO-S20.md) |
| S21 / 0.9.0 | [Nativos, grupos, participação e backup](decisoes/S21-exercicios-grupos-backup.md) | [S21](implementacao/S21-IMPLEMENTACAO.md) | [Aprovação geral](homologacao/HOMOLOGACAO-S21.md) |
| 0.9.1 | [Reordenação de exercícios](decisoes/reordenacao-exercicios.md) | [Reordenação](implementacao/REORDENACAO-IMPLEMENTACAO.md) | [Aprovação geral](homologacao/HOMOLOGACAO-REORDENACAO.md) |
| 0.9.2 | [Início da semana](decisoes/inicio-da-semana.md), [exercício entre divisões](decisoes/exercicio-entre-divisoes.md) | [Semana e divisões](implementacao/SEMANA-DIVISOES-IMPLEMENTACAO.md) | [Aprovação geral](homologacao/HOMOLOGACAO-SEMANA-DIVISOES.md) |
| 0.9.2 | [Treino planejado](decisoes/treino-planejado.md), [catálogo e busca](decisoes/catalogo-e-busca.md), [subgrupos](decisoes/subgrupos-musculares.md) | [Planejado, catálogo e subgrupos](implementacao/PLANEJADO-CATALOGO-SUBGRUPOS-IMPLEMENTACAO.md) | [Aprovação geral](homologacao/HOMOLOGACAO-PLANEJADO-CATALOGO-SUBGRUPOS.md) |
| 0.10.0 | [Telas de estatísticas](decisoes/estatisticas.md), [seletor de datas](decisoes/seletor-de-datas.md), [interação e janelas](decisoes/estatisticas-interacao-e-dialogos.md) | [Estatísticas](implementacao/ESTATISTICAS-IMPLEMENTACAO.md) | [Aprovação geral](homologacao/HOMOLOGACAO-ESTATISTICAS.md) |
| 1.0.0 | [Versões do plano](decisoes/versoes-do-plano.md), [ordem dos treinos](decisoes/ordem-dos-treinos.md), [Configurações e janelas](decisoes/configuracoes-e-janelas.md) | [Versões do plano e ajustes](implementacao/VERSOES-DO-PLANO-IMPLEMENTACAO.md) | [Aprovação geral](homologacao/HOMOLOGACAO-VERSOES-DO-PLANO.md) |
| 1.0.0 | [Exercícios pai e variações](decisoes/exercicios-pai-e-variacoes.md) | [Implementação](implementacao/EXERCICIOS-PAI-E-VARIACOES-IMPLEMENTACAO.md), [lista](implementacao/UX-FB-30-LISTA-DE-EXERCICIOS.md) | [Aprovação geral](homologacao/HOMOLOGACAO-EXERCICIOS-PAI-E-VARIACOES.md) |
| 1.0.0 | [Subgrupos, máquinas, observações e resumo](decisoes/detalhes-do-exercicio-e-resumo.md) | [Implementação](implementacao/DETALHES-DO-EXERCICIO-E-RESUMO-IMPLEMENTACAO.md) | [Homologação aprovada](homologacao/HOMOLOGACAO-DETALHES-DO-EXERCICIO-E-RESUMO.md) |
| 1.1.0 | [Destino do backup](decisoes/S19-backup-automatico.md#destino-que-não-responde), [telas vazias e nomes](decisoes/telas-vazias-e-nomes.md) | [Backup e telas](implementacao/BACKUP-E-TELAS-IMPLEMENTACAO.md) | [Aprovada](homologacao/HOMOLOGACAO-BACKUP-E-TELAS.md) |
| 1.1.0 | [Características da variação](decisoes/caracteristicas-da-variacao.md), [participação muscular](decisoes/participacao-muscular.md) | [Características da variação](implementacao/CARACTERISTICAS-DA-VARIACAO-IMPLEMENTACAO.md) | [Aprovada](homologacao/HOMOLOGACAO-CARACTERISTICAS-DA-VARIACAO.md) |
| 1.2.0 | [Músculos e séries diretas](decisoes/musculos-e-series-diretas.md) | [Antes e depois por exercício](implementacao/UX-FB-56-ANTES-E-DEPOIS.md) | [Pendente](homologacao/HOMOLOGACAO-1.2.0.md) |
| 1.2.0 | [Regras de participação, músculos e carga](decisoes/regras-de-participacao.md) | [Implementação](implementacao/UX-FB-60-IMPLEMENTACAO.md), [antes e depois](implementacao/UX-FB-60-ANTES-E-DEPOIS.md) | [Pendente](homologacao/HOMOLOGACAO-1.2.0.md) |
| 1.2.0 | [Ordem das listas](decisoes/ordem-das-listas.md) | [Sprints](SPRINTS.md#ordem-das-listas) | [Pendente](homologacao/HOMOLOGACAO-1.2.0.md) |
| 1.2.0 | [Outro lado, meta no treino e volume do plano](decisoes/lado-meta-e-volume-do-plano.md) | [Sprints](SPRINTS.md#outro-lado-meta-no-treino-e-volume-do-plano) | [Pendente](homologacao/HOMOLOGACAO-1.2.0.md) |
| 1.2.0 | [Tela do exercício e Onde](decisoes/tela-do-exercicio-e-onde.md) | [Sprints](SPRINTS.md#tela-do-exercício-e-onde) | [Pendente](homologacao/HOMOLOGACAO-1.2.0.md) |

## Manutenção

- Novos pedidos e sugestões entram no backlog com identificador, situação e critérios a refinar.
- Escopos aprovados entram nas sprints e decisões, relacionando os requisitos afetados.
- Resultados de execução e testes ficam junto aos registros da entrega; homologações humanas mantêm data, versão, responsável e evidência informada.
- Integrações e releases são atualizadas com os fatos comprovados. A política de autorização fica em [TAREFAS](TAREFAS.md#aprovação-e-integração-de-pull-requests).
- Quando uma decisão posterior altera uma regra, indique o novo contrato e preserve o registro original.
