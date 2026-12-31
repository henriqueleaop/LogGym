# LogGym — instruções para agentes

## Fontes de verdade

- Leia [README](README.md), [sprints](docs/projeto/SPRINTS.md) e [tarefas/política de PRs](docs/projeto/TAREFAS.md).
- Consulte a [especificação](docs/produto/ESPECIFICACAO-FUNCIONAL.md), as [decisões](docs/decisoes/) e os registros de implementação/homologação da sprint pertinente antes de alterar regras.
- O [backlog de UX](docs/produto/BACKLOG-UX.md) contém propostas, não autorização de implementação.

## Arquitetura e dados

- Preserve Compose → ViewModel → domínio/repositórios → dados; use Hilt e os contratos existentes. Não acesse Room/DataStore diretamente nos composables.
- Preserve snapshots, identidades históricas, rascunhos, tipos de exercício e a distinção entre nulo e zero. Reutilize validações e Clock injetado.
- Mudanças de esquema exigem migração e testes de preservação; não use fallback destrutivo. Room e DataStore não constituem uma transação conjunta.
- Respeite o protocolo de coordenação/recuperação documentado na sprint; não introduza gravações que o contornem.

## Execução e verificação

- Trabalhe autonomamente dentro do escopo autorizado, com commits lógicos em português no padrão Conventional Commits. Documentação e patches simples vão direto na `main`, sem branch nem PR; branch e PR ficam para features grandes e mudanças sensíveis ([critério](docs/projeto/TAREFAS.md#quando-usar-branch-e-pr)).
- Preserve alterações locais alheias à tarefa. Não versione credenciais, chaves, arquivos locais ou artefatos de build.
- Execute build e testes pertinentes conforme README e [CI](.github/workflows/android.yml). Documente resultados, ambiente e impedimentos; não presuma sucesso nem ignore testes para ocultar falhas.
- Separe automação, homologação humana, integração e entrega de release. Não atribua testes ou aprovação a pessoas sem confirmação.

## Pull requests

- O agente implementa, testa, revisa tecnicamente e apresenta entregas, resultados e limitações. Tem autonomia técnica para executar `git push`, criar/atualizar PRs e realizar merges, **somente mediante autorização explícita do responsável**.
- Aprovação da implementação ou homologação manual **não** autoriza automaticamente `git push`, criação/atualização de PR ou merge. Quando o responsável aprovar sem especificar as operações no GitHub, pergunte explicitamente quais delas estão autorizadas e execute apenas as autorizadas.
- Sem autorização explícita de merge, não execute merge nem habilite auto-merge. Mesmo com autorização, o merge exige homologação do responsável, verificações obrigatórias executadas, CI aprovada (quando aplicável), ausência de conflitos ou problemas conhecidos, convenção de merge do repositório (merge commit) e preservação de alterações locais; se qualquer condição falhar, interrompa e informe.
- Não use force push, desative proteções ou simule revisões. Publicar release exige autorização própria.
- Preserve os registros históricos; a política vigente detalhada fica em [TAREFAS.md](docs/projeto/TAREFAS.md), sem duplicá-la aqui.
