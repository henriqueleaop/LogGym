# Especificação Funcional Consolidada: LogGym

Abaixo encontra-se a especificação funcional consolidada do aplicativo **LogGym**, estruturada para organizar as premissas, requisitos funcionais, regras arquiteturais e lacunas de produto. 

Este documento preserva a especificação de referência do MVP e seus refinamentos iniciais. Para o comportamento vigente na versão 0.8.1, consulte também as [decisões por sprint](../decisoes/), a [arquitetura atual](../engenharia/ARQUITETURA.md) e a [rastreabilidade](../projeto/RASTREABILIDADE.md). Em particular, a S12 moveu as estatísticas gerais para uma aba dedicada, a S15 reviu o RF-128 para permitir edição/exclusão de histórico e a S16 acrescentou cronômetro de série, unilateral e as evoluções do patch 0.6.1. A [S17](#melhorias-do-backlog--s17) reviu o equipamento, o volume por variação e o tamanho do catálogo.

Para facilitar a leitura e o rastreio das decisões, foram utilizadas as seguintes marcações de origem:
* **[D]** = Definido explicitamente no contexto original.
* **[I]** = Preenchido por inferência ou senso comum para fechar o MVP.
* **[P]** = Requer uma decisão explícita de produto (pendente).

---

## 1. Premissas Consolidadas do MVP

O **LogGym** foi concebido como um aplicativo local, *single-user* e *offline-first*, sem autenticação, backend remoto ou sincronização entre dispositivos no escopo do MVP **[I]**.

### Modelo Conceitual Principal
```text
Plano → Treinos/Divisões → Exercícios configurados → Sessão → Séries realizadas
```

* **Exemplo de Estrutura:**
  * **Plano:** PPL (Push / Pull / Legs)
    * **Push**
      * Supino reto
        * Meta: 3 séries
        * Repetições: 6–10
        * Descanso: 180 s
    * **Pull**
    * **Legs**

> **Regra Fundamental:** O plano representa a **prescrição futura**, enquanto a sessão representa o que **efetivamente aconteceu**. Essa separação garante que alterações futuras em um plano não modifiquem o histórico de treinos passados.

---

## 2. Inicialização e Onboarding

| ID | Requisito | Origem |
| :--- | :--- | :---: |
| **RF-01** | O sistema deve identificar a primeira criação do banco local e realizar a carga inicial dos exercícios nativos. | `[D]` |
| **RF-02** | A carga inicial de exercícios nativos deve ocorrer apenas uma vez, sem criar duplicatas nas inicializações posteriores. | `[I]` |
| **RF-03** | No primeiro acesso, o sistema deve apresentar uma tela de onboarding. | `[D]` |
| **RF-04** | O onboarding deve permitir ao usuário selecionar um plano pré-definido. | `[D]` |
| **RF-05** | O onboarding deve permitir ao usuário iniciar a criação de um plano personalizado. | `[D]` |
| **RF-06** | O usuário poderá ignorar a escolha de plano durante o onboarding. | `[I]` |
| **RF-07** | Caso não exista plano ativo, o sistema deve impedir o início de um treino e direcionar o usuário para criação ou seleção de um plano. | `[I]` |
| **RF-08** | O onboarding não deve ser exibido novamente após sua conclusão, salvo se os dados locais do aplicativo forem apagados. | `[I]` |

> **Nota Técnica:** O efeito funcional do RF-01 pode ser implementado de forma limpa utilizando o `RoomDatabase.Callback`.

---

## 3. Biblioteca de Exercícios

| ID | Requisito | Origem |
| :--- | :--- | :---: |
| **RF-09** | O sistema deve disponibilizar uma biblioteca local de exercícios. | `[D]` |
| **RF-10** | A biblioteca deve conter exercícios nativos fornecidos pelo aplicativo. | `[D]` |
| **RF-11** | A biblioteca deve conter também exercícios personalizados criados pelo usuário. | `[D]` |
| **RF-12** | O sistema deve distinguir exercícios nativos de exercícios personalizados. | `[I]` |
| **RF-13** | O usuário deve poder criar um exercício personalizado. | `[D]` |
| **RF-14** | Todo exercício personalizado deve possuir pelo menos um nome. | `[I]` |
| **RF-15** | O usuário deve poder editar exercícios personalizados. | `[D]` |
| **RF-16** | O usuário deve poder excluir exercícios personalizados. | `[D]` |
| **RF-17** | A exclusão de um exercício personalizado deve exigir confirmação. | `[I]` |
| **RF-18** | Exercícios nativos não podem ser editados pelo usuário. Substituída na S21 pela RF-223. | `[D]` |
| **RF-19** | Exercícios nativos não podem ser excluídos pelo usuário. | `[D]` |
| **RF-20** | Um exercício personalizado excluído não deve desaparecer de sessões históricas em que tenha sido utilizado. | `[I]` |
| **RF-21** | Caso um exercício personalizado excluído esteja presente em planos existentes, o sistema deve avisar o usuário e removê-lo apenas dessas configurações futuras após confirmação. | `[I]` |

---

## 4. Planos de Treino

### 4.1 Gerenciamento de Planos
| ID | Requisito | Origem |
| :--- | :--- | :---: |
| **RF-22** | O sistema deve permitir a existência de múltiplos planos de treino armazenados. | `[I]` |
| **RF-23** | O usuário deve poder criar um plano personalizado. | `[D]` |
| **RF-24** | Todo plano deve possuir um nome. | `[I]` |
| **RF-25** | O usuário deve poder editar um plano personalizado existente. | `[I]` |
| **RF-26** | O usuário deve poder excluir um plano. | `[I]` |
| **RF-27** | A exclusão de um plano deve exigir confirmação. | `[I]` |
| **RF-28** | Apenas um plano pode estar ativo por vez. | `[D]` |
| **RF-29** | Ao ativar um plano, qualquer outro plano anteriormente ativo deve ser automaticamente desativado. | `[I]` |
| **RF-30** | O sistema deve indicar visualmente qual plano está atualmente ativo. | `[I]` |
| **RF-31** | O usuário deve poder trocar o plano ativo. | `[I]` |
| **RF-32** | A troca do plano ativo deve afetar apenas sessões iniciadas posteriormente. | `[D]` |
| **RF-33** | A exclusão do plano ativo pode deixar o sistema temporariamente sem plano ativo. | `[I]` |
| **RF-34** | Enquanto não houver plano ativo, nenhuma nova sessão de treino poderá ser iniciada. | `[I]` |

### 4.2 Planos Pré-definidos
| ID | Requisito | Origem |
| :--- | :--- | :---: |
| **RF-35** | O sistema deve oferecer planos pré-definidos durante o onboarding e posteriormente na área de planos. | `[D]` |
| **RF-36** | O sistema deve oferecer suporte a estruturas como **Bro Split**, **Push/Pull/Legs** e **Upper/Lower**. | `[D]` |
| **RF-37** | Ao selecionar um plano pré-definido, o sistema deve criar uma instância local do plano para o usuário. | `[I]` |
| **RF-38** | A instância criada a partir de um plano pré-definido deve poder ser posteriormente personalizada sem alterar o template original do aplicativo. | `[I]` |

---

## 5. Divisões / Treinos dentro de um Plano

Um plano precisa possuir unidades executáveis (ex.: divisões como *Push, Pull, Legs* ou *Peito, Costas, Pernas*).

| ID | Requisito | Origem |
| :--- | :--- | :---: |
| **RF-39** | Um plano deve conter um ou mais treinos/divisões. | `[I]` |
| **RF-40** | Cada treino/divisão deve possuir um nome. | `[I]` |
| **RF-41** | O usuário deve poder adicionar divisões a um plano personalizado. | `[I]` |
| **RF-42** | O usuário deve poder renomear divisões. | `[I]` |
| **RF-43** | O usuário deve poder excluir divisões. | `[I]` |
| **RF-44** | O usuário deve poder alterar a ordem das divisões dentro do plano. | `[I]` |
| **RF-45** | Cada divisão deve conter uma lista ordenada de exercícios. | `[I]` |
| **RF-46** | O usuário deve poder adicionar exercícios da biblioteca a uma divisão. | `[I]` |
| **RF-47** | O usuário deve poder remover exercícios de uma divisão. | `[I]` |
| **RF-48** | O usuário deve poder alterar a ordem dos exercícios de uma divisão. | `[I]` |

> **Nota de Escopo:** Não há presunção de agenda semanal fixa (ex.: *Push* não precisa obrigatoriamente acontecer na segunda-feira). O usuário escolhe manualmente qual treino do plano ativo deseja executar.

---

## 6. Configuração de um Exercício dentro do Plano

As metas de séries, repetições e descanso pertencem à **relação do exercício com aquele treino específico**, e não ao exercício globalmente.

| ID | Requisito | Origem |
| :--- | :--- | :---: |
| **RF-49** | Para cada exercício adicionado a um treino, o usuário deve definir uma meta de séries. | `[D]` |
| **RF-50** | A meta de séries deve ser um inteiro positivo. | `[I]` |
| **RF-51** | Para cada exercício, deve ser definida uma faixa mínima e máxima de repetições. | `[D]` |
| **RF-52** | A repetição mínima não pode ser maior que a repetição máxima. | `[I]` |
| **RF-53** | Em modo fixo, repetições inteiras positivas; em faixa, mínimo ≥ 0 (vazio → 0), máximo obrigatório positivo e mínimo ≤ máximo. | `[I]` |
| **RF-54** | Cada exercício do treino deve possuir seu próprio tempo de descanso. | `[D]` |
| **RF-55** | O descanso deve ser armazenado como duração, independentemente do restante dos exercícios. | `[I]` |
| **RF-56** | Um descanso igual a zero deve significar cronômetro desativado para aquele exercício. | `[I]` |
| **RF-57** | A configuração de um mesmo exercício pode ser diferente em treinos diferentes (ex.: *Supino no Upper A* pode ter parâmetros diferentes do *Upper B*). | `[I]` |

---

## 7. Início de uma Sessão

| ID | Requisito | Origem |
| :--- | :--- | :---: |
| **RF-58** | O usuário deve poder iniciar uma sessão a partir de uma divisão do plano ativo. | `[I]` |
| **RF-59** | Ao iniciar a sessão, o sistema deve registrar data e horário de início. | `[I]` |
| **RF-60** | O sistema deve criar imediatamente um rascunho persistente da sessão. | `[D]` |
| **RF-61** | A sessão deve receber uma cópia (*snapshot*) dos dados relevantes da configuração utilizada naquele momento. | `[I]` |
| **RF-62** | Alterações realizadas no plano após o início da sessão não devem alterar a sessão já iniciada. | `[I]` |
| **RF-63** | Apenas uma sessão de treino pode permanecer em andamento simultaneamente. | `[I]` |
| **RF-64** | Se já existir uma sessão em andamento, o sistema não deve iniciar outra até que a anterior seja retomada e finalizada ou descartada. | `[I]` |

---

## 8. Pré-preenchimento das Séries

| ID | Requisito | Origem |
| :--- | :--- | :---: |
| **RF-65** | Ao iniciar um exercício, suas séries devem ser inicialmente preenchidas com os valores registrados na sessão concluída mais recente daquele exercício. | `[D]` |
| **RF-66** | Apenas sessões efetivamente finalizadas devem ser utilizadas como fonte do pré-preenchimento. | `[I]` |
| **RF-67** | Rascunhos e sessões descartadas não devem ser considerados como treino anterior. | `[I]` |
| **RF-68** | A associação do histórico deve ocorrer pela identidade do exercício, e não apenas pelo seu nome. | `[I]` |
| **RF-69** | As séries anteriores devem ser associadas às séries atuais pela sua posição ordinal. | `[I]` |
| **RF-70** | Se houver menos séries históricas que séries previstas atualmente, as séries adicionais devem iniciar vazias. | `[I]` |
| **RF-71** | Se houver mais séries históricas que séries previstas atualmente, apenas as séries correspondentes existentes no treino atual devem ser pré-preenchidas. | `[I]` |
| **RF-72** | Se nunca houver sido concluída uma sessão contendo aquele exercício, carga e repetições devem iniciar vazias. | `[I]` |

---

## 9. Execução das Séries

| ID | Requisito | Origem |
| :--- | :--- | :---: |
| **RF-73** | Cada série deve permitir o registro da carga utilizada. | `[I]` |
| **RF-74** | Cada série deve permitir o registro da quantidade de repetições executada. | `[I]` |
| **RF-75** | A carga deve aceitar valores decimais e valor zero. | `[I]` |
| **RF-76** | O valor zero deve permitir registrar exercícios sem carga externa. | `[I]` |
| **RF-77** | A quantidade de repetições deve ser um número inteiro não negativo. | `[I]` |
| **RF-78** | O usuário deve poder alterar os valores pré-preenchidos antes de concluir a série. | `[I]` |
| **RF-79** | Cada série deve possuir um estado indicando se foi concluída. | `[D]` |
| **RF-80** | O usuário pode marcar explicitamente uma série por check; comportamento padrão manual. A automação opcional segue RF-162 (removida na S19; ver RF-212). | `[D]` |
| **RF-81** | Uma série não marcada como concluída não deve ser considerada executada no registro final. | `[I]` |
| **RF-82** | O usuário deve poder desmarcar uma série marcada acidentalmente. | `[I]` |
| **RF-83** | O usuário deve poder adicionar uma série extra durante uma sessão. | `[I]` |
| **RF-84** | O usuário deve poder remover uma série ainda não concluída durante a sessão. | `[I]` |
| **RF-85** | Séries adicionadas ou removidas durante uma sessão devem alterar apenas aquela sessão, sem modificar automaticamente o plano. | `[I]` |
| **RF-86** | O usuário pode finalizar um treino mesmo sem realizar todas as séries previstas. | `[I]` |

---

## 10. Cronômetro de Descanso

| ID | Requisito | Origem |
| :--- | :--- | :---: |
| **RF-87** | Ao marcar uma série como concluída, o sistema deve iniciar automaticamente o cronômetro correspondente ao descanso configurado para aquele exercício. | `[D]` |
| **RF-88** | O cronômetro deve exibir o tempo restante. | `[I]` |
| **RF-89** | Se o descanso configurado for zero, nenhum cronômetro deve ser iniciado. | `[I]` |
| **RF-90** | Deve existir no máximo um cronômetro de descanso ativo por sessão. | `[I]` |
| **RF-91** | Caso outra série seja concluída enquanto houver cronômetro ativo, o cronômetro deve ser reiniciado usando o descanso correspondente à nova série concluída. | `[I]` |
| **RF-92** | O usuário deve poder encerrar/pular manualmente o descanso. | `[I]` |
| **RF-93** | O tempo de descanso deve continuar logicamente transcorrendo caso o aplicativo vá para segundo plano. | `[D]` |
| **RF-94** | Ao retornar à tela, o sistema deve reconstruir o tempo restante a partir do instante final armazenado, em vez de depender de um contador continuamente executado. | `[I]` |
| **RF-95** | Caso o horário final já tenha passado, o sistema deve apresentar o descanso como concluído. | `[I]` |

> **Decisão Técnica (Timer):** Utiliza-se **timestamp** como fonte da verdade em vez de um `ForegroundService`. 
> * $\text{restStartedAt} = \text{agora}$
> * $\text{restEndsAt} = \text{agora} + 180\text{ s}$
> * Interface calcula: $\text{remaining} = \text{restEndsAt} - \text{agora}$
> 
> Isso torna o timer resistente à recomposição do Jetpack Compose, troca de tela e encerramentos de processo, eliminando a complexidade de serviços em background no MVP.

---

## 11. Rascunho da Sessão

| ID | Requisito | Origem |
| :--- | :--- | :---: |
| **RF-96** | Toda sessão iniciada deve existir inicialmente como rascunho. | `[D]` |
| **RF-97** | Mudanças relevantes da sessão devem ser persistidas durante sua execução de forma contínua. | `[I]` |
| **RF-98** | O rascunho deve preservar séries, cargas, repetições, checks e demais dados necessários para reconstruir a sessão. | `[D/I]` |
| **RF-99** | O fechamento inesperado do aplicativo não deve eliminar o rascunho existente. | `[D]` |
| **RF-100** | Reiniciar o dispositivo ou perder bateria não deve transformar o rascunho em sessão concluída. | `[I]` |
| **RF-101** | Ao abrir o aplicativo e encontrar um rascunho, o sistema deve informar que existe uma sessão em andamento. | `[D]` |
| **RF-102** | O usuário deve poder retomar a sessão. | `[D]` |
| **RF-103** | O usuário deve poder descartar a sessão em andamento. | `[I]` |
| **RF-104** | O descarte deve exigir confirmação explícita. | `[I]` |
| **RF-105** | Um rascunho descartado não deve aparecer no histórico. | `[I]` |
| **RF-106** | Alterações realizadas posteriormente no plano ou nos exercícios não devem modificar o rascunho já criado. | `[I]` |

---

## 12. Finalização da Sessão

| ID | Requisito | Origem |
| :--- | :--- | :---: |
| **RF-107** | A sessão somente pode se tornar um registro definitivo quando o usuário selecionar explicitamente "Finalizar Treino". | `[D]` |
| **RF-108** | Fechar a tela, navegar para outra tela ou fechar o aplicativo não deve finalizar automaticamente a sessão. | `[D/I]` |
| **RF-109** | O sistema deve permitir finalizar uma sessão parcialmente executada. | `[I]` |
| **RF-110** | Caso existam séries previstas e não concluídas, o sistema deve solicitar confirmação antes da finalização. | `[I]` |
| **RF-111** | Uma sessão sem nenhuma série realizada não deve ser salva como treino concluído. | `[I]` |
| **RF-112** | Ao finalizar, o sistema deve registrar o horário de término da sessão. | `[I]` |
| **RF-113** | O sistema deve preservar data/hora de início e término da sessão. | `[I]` |
| **RF-114** | Após a finalização bem-sucedida, o rascunho correspondente deve deixar de existir. | `[I]` |
| **RF-115** | A conversão de rascunho para sessão concluída deve ser atomicamente consistente, evitando perda do treino ou duplicação entre histórico e rascunho. | `[I]` |

---

## 13. Histórico

| ID | Requisito | Origem |
| :--- | :--- | :---: |
| **RF-116** | O sistema deve manter um histórico das sessões concluídas. | `[D]` |
| **RF-117** | O histórico deve apresentar apenas sessões explicitamente finalizadas. | `[D]` |
| **RF-118** | O usuário deve poder visualizar a lista de sessões anteriores. | `[I]` |
| **RF-119** | As sessões devem ser identificáveis por data e treino realizado. | `[I]` |
| **RF-120** | O usuário deve poder abrir uma sessão anterior para consultar seus detalhes. | `[I]` |
| **RF-121** | Os detalhes devem apresentar os exercícios realizados. | `[I]` |
| **RF-122** | Os detalhes devem apresentar as séries efetivamente realizadas, incluindo carga e repetições. | `[I]` |
| **RF-123** | O histórico deve preservar os nomes e configurações relevantes existentes quando a sessão foi executada. | `[D]` |
| **RF-124** | Renomear posteriormente um exercício não deve modificar seu nome exibido em treinos antigos. | `[I]` |
| **RF-125** | Excluir posteriormente um exercício não deve remover seus registros históricos. | `[I]` |
| **RF-126** | Alterar número de séries, faixa de repetições ou descanso de um exercício não deve alterar sessões anteriores. | `[D]` |
| **RF-127** | Alterar ou excluir o plano de origem não deve alterar sessões anteriores. | `[D/I]` |
| **RF-128** | O histórico concluído será somente leitura no MVP. | `[I]` |

---

## 14. Regra Central de Isolamento Temporal

* **RF-129:** Uma sessão deve representar imutavelmente o estado relevante do treino no momento exato em que foi executada **[D/I]**.
  * *Explicação:* O relacionamento histórico não deve apontar diretamente para a entidade mutável `Exercise` atual. Caso um exercício mude de nome ou seja apagado, o histórico permanece perfeitamente preservado através de dados estáticos (*snapshots*).

---

## 15. Fluxo Funcional Completo

```text
Primeiro Acesso 
  → Carga de Exercícios Nativos 
  → Onboarding 
  → Selecionar/Criar Plano 
  → Plano Ativo 
  → Selecionar Divisão (Push/Pull/Legs/A/B) 
  → Iniciar Treino 
  → Criar Draft + Snapshot 
  → Buscar Último Histórico de cada Exercício 
  → Pré-preencher Séries 
  → Usuário Altera Carga/Reps 
  → Check da Série 
  → Salvar Draft 
  → Iniciar Descanso 
  → Finalizar Treino 
  → Persistir Sessão Concluída 
  → Remover Draft 
  → Histórico
```

* **Cenário de Interrupção (App Morre):**
  `Treino em execução` → `Draft já persistido` → `App encerra` → `App abre novamente` → `Alerta de sessão em andamento` → `Retomar / Descartar`.

---

## 16. Resumo das Lacunas Preenchidas por Inferência

| Aspecto | Decisão Adotada para o MVP |
| :--- | :--- |
| **Login / Conta** | Inexistente. Um único usuário local por instalação. |
| **Backend** | Inexistente. Dados armazenados localmente via Room. |
| **Planos salvos** | Permitidos múltiplos planos, mas apenas um ativo por vez. |
| **Sem plano ativo** | Permitido no app, mas impede o início de novos treinos. |
| **Escolha do treino do dia** | Manual. O usuário escolhe qual divisão quer executar. |
| **Templates pré-definidos** | Servem como modelo e geram cópias locais editáveis. |
| **Exercício sem histórico** | Séries começam totalmente vazias. |
| **Diferença de séries (passado vs. atual)** | Correspondência por posição ordinal; faltantes ficam vazias. |
| **Rascunho como histórico anterior** | Não. Apenas sessões finalizadas contam como treino anterior. |
| **Séries não marcadas** | Não são consideradas executadas no registro final. |
| **Meta de séries** | O usuário pode fazer menos ou mais séries (via adição manual), sem alterar o plano original. |
| **Carga zero** | Permitida para exercícios sem carga externa. |
| **Alteração de plano/exercício/histórico** | Isoladas; não afetam sessões em andamento ou finalizadas. |
| **Sessões simultâneas** | Não permitidas. Apenas uma por vez. |
| **Sessão vazia** | Não pode ser finalizada. |
| **Cronômetro** | Baseado em timestamp persistido (sem Foreground Service). |

---

## 17. Lacunas Pendentes (Decisões de Produto)

Itens que não possuem resposta óbvia por senso comum e dependem de diretrizes de escopo. Os itens 1 a 3 foram decididos na reunião da S1-04 ([registro da decisão](../decisoes/S1-04.md)); os requisitos resultantes estão na seção 20.

1. **Conteúdo da biblioteca nativa [D]:** cerca de 60 exercícios nativos. Grupos musculares vêm de uma lista fixa, e cada exercício pode ter um ou mais. Cada exercício tem descrição/instrução e uma observação curta do usuário; os nativos também têm foto. Não há campo de equipamento: o nome segue o padrão "Movimento + variação + equipamento". Exercícios por tempo ou distância passam a fazer parte do MVP.
2. **Conteúdo exato dos planos pré-definidos [D]:** PPL, Upper/Lower, Bro Split e Full Body 3x, para público iniciante a intermediário, com 4 a 6 exercícios e 12 a 20 séries por treino. O conteúdo é definido pela equipe.
3. **Unidade de carga padrão [D]:** kg como padrão, com opção de lb escolhida pelo usuário.
4. **Alertas de descanso fora do app [P]:** Decidir se o celular deve vibrar/tocar exatamente ao fim do descanso caso o usuário feche o aplicativo (o que exigiria `AlarmManager` ou permissões adicionais). *Recomendado manter fora do MVP*. Não foi discutido na S1-04.

---

## 18. Escopo Explicitamente Fora do MVP

Para evitar o crescimento descontrolado do projeto, os seguintes itens estão descartados nesta fase:
* Autenticação e cadastro de usuários / nuvem / sincronização
* Compartilhamento social, amigos e perfis de personal trainers
* Gráficos complexos de progresso, cálculo de $1\text{RM}$ e rastreio de recordes pessoais (PRs)
* Volume semanal, estatísticas musculares e calendário/agenda semanal obrigatória
* Notificações push de "hora de treinar"
* Importação/exportação de dados; vídeos de exercícios; fotos em exercícios personalizados (as fotos dos exercícios nativos foram incluídas pela decisão S1-04)
* Integração com smartwatches ou Google Fit / Health Connect
* Métodos avançados (Supersets, Drop sets, RPE/RIR, notas por série)
* Edição retroativa de histórico

> **Atualização de 25/12/2026:** volume semanal, estatísticas musculares e recordes deixaram de estar fora do escopo com as [telas de estatísticas](../decisoes/estatisticas.md). Cálculo de 1RM, RPE/RIR e agenda semanal obrigatória continuam fora. A importação e exportação de dados e a edição do histórico já tinham sido incluídas por decisões anteriores.

---

## 19. A Regra Arquitetural Mais Importante do Projeto

O domínio do LogGym resume-se a três conceitos fundamentais que **jamais** devem ser mapeados na mesma entidade de banco de dados ou domínio:

1. `Exercise` $\rightarrow$ Definição reutilizável do movimento base.
2. `WorkoutExercise` $\rightarrow$ Prescrição daquele exercício dentro de uma rotina específica.
3. `PerformedExercise` / `SessionExercise` $\rightarrow$ Fotografia histórica (*snapshot*) da prescrição unida à execução real.

> **Por que isso importa?** Essa separação arquitetural resolve de forma nativa e elegante a imutabilidade do histórico, o pré-preenchimento inteligente, a exclusão/renomeação segura de exercícios e a integridade de rascunhos sem acoplamento indevido.

---

## 20. Requisitos Adicionados pela Decisão S1-04

Origem: [registro da decisão S1-04](../decisoes/S1-04.md). Os itens marcados com *(pendente)* têm detalhes ainda em esclarecimento, listados na seção 3 daquele registro.

| ID | Requisito | Origem |
| :--- | :--- | :---: |
| **RF-130** | Grupos musculares devem vir de uma lista fixa, e um exercício pode ter um ou mais grupos. Substituída na S21 pela RF-225. | `[D]` |
| **RF-131** | O grupo muscular de um exercício personalizado é opcional e escolhido na mesma lista fixa. Substituída na S21 pelas RF-225 e RF-226. | `[D]` |
| **RF-132** | Não pode haver exercício personalizado com nome igual a outro exercício, ignorando maiúsculas e espaços. | `[D]` |
| **RF-133** | O usuário pode escrever uma observação curta para um exercício. | `[D]` |
| **RF-134** | Exercícios podem ter uma descrição ou instrução de execução. | `[D]` |
| **RF-135** | Apenas exercícios nativos possuem foto; o usuário não pode adicionar foto a exercícios personalizados. *(pendente: P4)* | `[D]` |
| **RF-136** | O sistema deve suportar exercícios registrados por tempo ou distância, além de carga e repetições. *(S2 parcial: tempo manual entregue; distância pendente)* | `[D]` |
| **RF-137** | A carga registrada é a carga externa adicional; carga negativa não é suportada. Em exercícios assistidos, anota-se a ajuda da máquina, e menos ajuda conta como evolução (UX-FB-73). | `[D]` |
| **RF-138** | Cada série possui um único campo de carga, por halter/lado conforme o equipamento (P5 fechada na S2). | `[D]` |
| **RF-139** | O usuário pode escolher entre kg e lb; kg é o padrão. *(pendente: P7)* | `[D]` |
| **RF-140** | A carga aceita até 2 casas decimais, digitada com vírgula ou ponto e exibida no formato pt-BR, sem zeros à direita. | `[D]` |
| **RF-141** | Não há limite superior de regra para carga, repetições executadas, séries ou repetições prescritas. | `[D]` |
| **RF-142** | O descanso aceita segundos inteiros de 0 a 600, por digitação ou botões de ±15 sem arredondamento (refinamento S4). | `[D]` |
| **RF-143** | Ao adicionar um exercício a uma divisão, a configuração começa no padrão (3 séries, 8–12 repetições ou 30 s, 90 s de descanso), marcado na tela e alterável em um toque. | `[D]` |
| **RF-144** | Os planos pré-definidos são PPL, Upper/Lower, Bro Split e Full Body 3x, com 4 a 6 exercícios e 12 a 20 séries por treino. | `[D]` |
| **RF-145** | Escolher o mesmo template mais de uma vez gera instâncias distintas e totalmente editáveis. | `[D]` |
| **RF-146** | Ao criar um plano a partir de template fora do onboarding, o sistema pergunta se o novo plano deve ser ativado. | `[D]` |
| **RF-147** | O onboarding exibe um aviso de que o app não substitui orientação profissional. | `[D]` |
| **RF-148** | Novos exercícios nativos e correções em versões futuras devem ser aplicados por migração, identificados por uma chave estável e imutável. | `[D]` |

## 21. Refinamento da Sprint 2

O escopo de RF-136 está **parcialmente implementado**: carga/repetições e tempo manual em segundos. Distância permanece pendente. Tipo definido na criação do personalizado e imutável; nativos existentes preservam carga/repetições. A prescrição por tempo tem séries e segundos positivos, com descanso de 0 a 600 s em passos de 15. O padrão opcional é 3 × 30 s, descanso 90 s.

RF-73/RF-74 descrevem os campos disponíveis para carga/repetições; exercícios por tempo apresentam duração em seu lugar. RF-65 a RF-72 também se aplicam à duração, por identidade e tipo compatível do exercício.

Marcar campos incompletos é permitido com aviso persistente na série e snackbar. Nulos são preservados; zero não representa ausência. Duração preenchida deve ser positiva; carga/repetições preenchidas seguem ≥ 0. Finalização confirma tanto séries pendentes quanto marcadas incompletas. Entrada inválida impede check e saída/finalização até correção ou descarte.

Carga continua em kg na S2 e significa peso de um halter/lado conforme o equipamento. RF-139/kg-lb segue pendente de refinamento posterior, sem inclusão automática na S3. Recuperação garante dados já persistidos; digitação interrompida antes de debounce/commit pode não ser recuperada. Contratos e testes estão em [registro de implementação S2](../implementacao/S2-IMPLEMENTACAO.md).

## 22. Entrega e limites da Sprint 3

O histórico usa somente sessões concluídas e seus snapshots, incluindo duração manual, com campos ausentes distintos de zero. A faixa de descanso é fixa; o aviso de conclusão é ocultado cerca de 5 segundos após o instante final, sem alterar os timestamps persistidos. O banco permanece na versão 2.

Na entrega histórica da Sprint 3, RF-53 ainda exigia repetições prescritas positivas e RF-142 mantinha passos de 15 s. O refinamento aprovado da S4 abaixo passa a valer para esses requisitos; RF-80 continua exigindo check manual. Fotos, distância e kg/lb continuam pendentes.

## 23. Refinamento da Sprint 4

RF-53 e RF-142 seguem as regras fixo/faixa e descanso livre aprovadas em S1-04. Extremos iguais são apresentados como fixos; não há nova coluna nem migração. Campos inválidos impedem salvar, sem transformar frações em inteiros por remoção de caracteres. Snapshots anteriores permanecem iguais.

| ID | Requisito | Origem |
| --- | --- | --- |
| RF-149 | Preferência persistente de aparência: automático/sistema (padrão), claro ou escuro; trocar tema preserva navegação/edição e mantém barras legíveis. | S4-07 |
| RF-150 | Preferência persistente de pré-preenchimento do último treino, ativada por padrão e aplicada somente ao criar novo rascunho. | S4-08 |
| RF-151 | Cadastrar exercício em tela própria pelo seletor; salvar retorna à mesma divisão buscando o novo nome, sem inclusão automática; cancelar preserva busca/posição. | S4-03 |
| RF-152 | Limpar valores/checks de uma ocorrência do exercício no rascunho, com confirmação, preservando séries, descanso, outros exercícios, plano e histórico. | S4-05 |

RF-65 a RF-72 descrevem o pré-preenchimento quando RF-150 está ativado. Desativado, novos valores começam nulos e checks desmarcados. Retomar/limpar não reaplica histórico. Adicionar série extra mantém a cópia da última série do treino atual. Tempo manual preserva suas regras; distância, fotos, kg/lb, histórico individual e check automático não foram implementados nesta sprint.

Backup completo/sem histórico permanece planejado para S5, sem criptografia e com aviso claro ao usuário. Nenhuma exportação/importação foi implementada na S4.

## 24. Backup e restauração — Sprint 5

Refinamento aprovado em 25/10/2026. Regras e limites na [decisão S5](../decisoes/S5-backup.md), preservando o escopo histórico das sprints anteriores.

| ID | Requisito |
| --- | --- |
| RF-153 | Backup e restauração nas Configurações via SAF, sem permissões amplas ou nova navegação principal. |
| RF-154 | Exportar completo (catálogo/notas, personalizados, planos, prescrições, preferências, histórico/rascunho) ou sem histórico (nenhuma sessão/série executada), em formato lógico versionado. |
| RF-155 | Aguardar autossalvamentos válidos inclusive debounce antes da captura de ambas as modalidades; não confirmar formulários explícitos nem alterar checks/descanso. |
| RF-156 | Validar integralmente entrada externa e apresentar resumo antes da confirmação da substituição total; sem histórico avisa que remove histórico/rascunho atuais. |
| RF-157 | Repor estado anterior em falha/interrupção antes de COMMITTED, incluindo Room/DataStore, com journal/undo duráveis e inicialização bloqueada durante recuperação pendente. |
| RF-158 | Avisar que o arquivo não é criptografado e pode ser lido por quem tiver acesso; sem senha nesta versão. |
| RF-159 | Preservar IDs/pisos de alocação, relações fortes/fracas, snapshots, extras, posições, preferências e nulo/zero. |
| RF-160 | Transferências manuais com estados/cancelamento/erros, tolerância à rotação e prevenção de callbacks duplicados; reiniciar transferência após morte do processo, sem retomada em background. |

## 25. Execução e histórico individual — Sprint 6

| ID | Requisito |
| --- | --- |
| RF-161 | Consultar histórico por identidade original/tipo em painel sobre a execução, paginado em 25 sessões e agrupado por ocorrência, usando snapshots sem alterar buffers/posição/descanso. |
| RF-162 | Preferência persistente de conclusão automática, desativada por padrão. Uma alteração efetiva basta; todos os valores aplicáveis devem estar preenchidos/válidos. Concluído ou foco em outra série podem concluir; pré-preenchimento, blur, histórico, debounce e ciclo de vida não. Desmarcação exige nova edição; duplicações/limpeza não podem produzir check/reinício indevido. **Removida na S19 (RF-212).** |

Refinamento de RF-154 a RF-160: formato público vigente v2, com preferência automática obrigatória booleana. Sem leitor público v1/conversão; versões incompatíveis são rejeitadas antes de modificar dados. Adaptador privado de undo v1 existe apenas para recuperação de journal S5 pendente, com SHA validado. Manter integralmente os limites, validações, substituição e recuperação entre Room/DataStore. Room v3 e dados locais existentes permanecem preservados. [Decisão S6](../decisoes/S6-execucao.md).


## 26. Navegação e usabilidade — Sprint 7

| ID | Requisito |
| --- | --- |
| RF-163 | Cinco raízes com seleção por rota, estado de busca/filtro/rolagem recuperável, Voltar secundário ao Início, barra somente nas raízes sem IME; bloqueios de operações/SAF e descarte de todas as pilhas/ViewModels na substituição da geração. |
| RF-164 | Execução com linhas agrupadas por exercício, campos adaptativos com identidade/foco preservados, alvos ≥48 dp, ações diretas e avisos explícitos; sem alterar comandos S6, descanso ou persistência. |
| RF-165 | Hierarquia, espaçamentos, superfícies e estados de carregamento/vazio/erro consistentes, preservando temas, cores dinâmicas, formatos históricos e acessibilidade. |
| RF-166 | Fade de 120 ms apenas entre raízes e cor de conclusão em 150 ms, respeitando escala de movimento, sem bloquear comandos nem efeitos adicionais em recuperação. |

Plano B aprovado: 33 pontos e 6 de reserva; [contratos](../decisoes/S7-usabilidade.md). Estatísticas e demais expansões permanecem fora desta entrega.

## Refinamento de apresentação S8 — A5

| RF | Requisito |
| --- | --- |
| RF-167 | A interface usa a identidade A5 e paleta Índigo técnico aprovada, preservando Sistema/Claro/Escuro, estados acessíveis e funcionalidades existentes. Cores dinâmicas não substituem a marca; não há nova preferência persistente. |
| RF-168 | O launcher usa A5 adaptativo com camada monocromática própria, proporções/margens/escala aprovadas e recursos redondos. Mudança de escala exige aprovação. Marca interna restrita ao onboarding e Home. |

[Contrato e limites S8](../decisoes/S8-identidade-a5.md). Refinamento visual, sem novas regras, Room/DataStore/backup ou animações. Homologação humana e release continuam separadas.

## Estatísticas básicas no Histórico — S10

| RF | Requisito |
| --- | --- |
| RF-169 | A aba Histórico apresenta, acima da lista, resumo fixo com total de treinos concluídos, quantidade iniciada nos últimos 7 e 30 dias (janelas móveis), duração média e último treino, calculados apenas sobre sessões finalizadas. Sem sessões finalizadas, prevalece o estado vazio. |
| RF-170 | O painel de histórico individual apresenta quantidade de sessões e última execução do exercício por identidade/tipo, considerando apenas sessões finalizadas com ao menos uma série concluída. |

[Contrato S10](../decisoes/S10-estatisticas.md). Somente leitura; seção 18 inalterada (sem recordes, gráficos, volume ou estatísticas musculares). Sem Room/DataStore/backup novos.

## Melhorias do backlog — S17

| RF | Requisito |
| --- | --- |
| RF-181 | O exercício pode informar equipamento (barra, dois halteres, um halter, máquina, polia) e execução bilateral, unilateral ou alternada. Dois halteres, alternada ou unilateral contam carga × repetições × 2, sem acumular, também nos treinos já feitos. |
| RF-182 | A biblioteca nativa tem cerca de 200 exercícios, agrupados pelo grupo muscular principal, na lista e no seletor. |
| RF-183 | Criar e editar exercício personalizado usam a mesma tela, acessível também pelo plano. Sair com alterações não salvas pede confirmação. |
| RF-184 | O usuário pode trocar um exercício por outro no plano e no treino em andamento. Séries concluídas permanecem no exercício original. |
| RF-185 | Exercícios unilaterais podem ter descanso entre lados, de 0 a 600 s, opcional e por exercício do plano. |
| RF-186 | O histórico pode ser filtrado por período, grupo principal, exercício e divisão, com totais de séries, treinos e volume. Parciais ficam fora por padrão. |
| RF-187 | O histórico do exercício apresenta a evolução da maior carga, do volume ou da maior duração por treino. |
| RF-188 | Em treino concluído, o usuário pode adicionar, trocar (mesmo tipo de registro) e reordenar exercícios. |
| RF-189 | A exclusão de um treino concluído pode ser desfeita enquanto o aviso estiver visível. |
| RF-190 | O pré-preenchimento pode ser definido por exercício: preferência geral, sempre ou nunca. |
| RF-191 | Tocar em um dia treinado do mapa de frequência abre o histórico nesse dia. |

[Contrato S17](../decisoes/S17-melhorias-backlog.md). A S18 substitui o RF-182 e complementa o RF-185. RF-135, RF-136 (distância) e RF-139 não foram implementados e saíram do backlog em 20/12/2026, por decisão do responsável.

## Refinamentos — S18

| RF | Requisito |
| --- | --- |
| RF-192 | A biblioteca e os seletores apresentam exercícios pai em ordem alfabética, com suas variações. O pai não pode ser executado nem prescrito. Cada família tem um único grupo principal. |
| RF-193 | A busca encontra variações por nome, apelido, pai e etiqueta, sem diferenciar acento e maiúscula. |
| RF-194 | Em exercício unilateral, cada lado é exibido, editado, confirmado e corrigido separadamente. A série é concluída e contada uma vez, quando os dois lados estão confirmados. |
| RF-195 | Confirmar o primeiro lado inicia o descanso entre lados; confirmar o segundo inicia o descanso entre séries, exceto na última série do treino. |
| RF-196 | Descanso entre lados vazio ou zero desativa o intervalo. |
| RF-197 | Exercícios personalizados podem ser editados e excluídos na biblioteca, pelos detalhes (RF-317). No plano, a linha edita a meta e o menu edita o cadastro. |
| RF-198 | Após reordenar, o exercício movido permanece à vista e é destacado por instantes, somente se a nova ordem foi gravada. |
| RF-199 | Ao concluir a última série, o tempo do treino para enquanto a pergunta de finalizar está aberta, e é esse tempo que define a duração salva. Continuar treinando o retoma. |
| RF-200 | A cor identifica a divisão à esquerda do nome. Nome e cor são editados juntos, pelo lápis ou, desde a S20, pelo toque no círculo da cor. |
| RF-201 | A paleta de divisões tem 20 cores em 5 colunas e 4 linhas, por matiz. As cores já escolhidas e as automáticas não mudam. Substituída na S20 pelas RF-216 a RF-218. |

[Contrato S18](../decisoes/S18-refinamentos-treino-catalogo.md).

## Backup automático — S19

| RF | Requisito |
| --- | --- |
| RF-202 | O usuário pode ligar o backup automático, desligado por padrão, que grava um arquivo `.loggym` em uma pasta ou arquivo escolhido pelo seletor do sistema, sem login. Ligar sem destino abre a escolha; cancelar não muda nada. |
| RF-203 | O backup automático grava após finalizar um treino, a cada alteração salva ou em intervalos de 1, 6, 12 ou 24 horas, com conteúdo completo ou sem histórico. |
| RF-204 | O usuário define o nome do arquivo e, em pasta, quantas cópias anteriores manter (nenhuma, 3 ou 7). O app só apaga arquivos que ele mesmo criou ou que o usuário mandou substituir. |
| RF-205 | A gravação pode exigir rede sem cobrança por dados (destino remoto) e aparelho carregando. Sem conexão, o destino remoto aguarda. |
| RF-206 | "Fazer backup agora" grava na hora, também com o automático desligado. |
| RF-207 | O destino sempre contém um backup íntegro: falhas e interrupções não substituem a última cópia conferida, e só é informado "Arquivo gravado no destino" depois da conferência. |
| RF-208 | Alterações feitas durante uma gravação não se perdem: continuam pendentes e geram outra gravação. A gravação automática não atrasa o registro do treino. |
| RF-209 | Após restaurar um backup, a gravação automática fica pausada até o usuário confirmar. |
| RF-210 | A tela mostra a situação do backup automático e explica o que falta: destino, acesso, conexão, carregador ou confirmação. |
| RF-211 | O arquivo de backup inclui a preferência do som do descanso (formato v8). Arquivos v2–v7 continuam importáveis. |
| RF-212 | A conclusão de uma série é sempre explícita, por "Concluir série" ou pelo toque de conclusão. Salvar ou fechar a edição guarda os valores sem concluir. A opção de conclusão automática (RF-162) foi removida. |

[Contrato S19](../decisoes/S19-backup-automatico.md). O RF-211 complementa o backup da S5. A seção 18 continua valendo para sincronização: o backup automático é de mão única.

## Anotações, cores e reordenação das divisões — S20

| RF | Requisito |
| --- | --- |
| RF-213 | No treino em andamento e no detalhe do treino concluído, cada exercício tem um botão de caderninho ao lado do histórico, cheio quando há anotação neste treino. A anotação não aparece mais abaixo do nome nem no menu de três pontos. |
| RF-214 | O caderninho abre uma folha com a anotação deste treino (até 300 caracteres, editável no treino em andamento e na edição do histórico) e as anotações anteriores do mesmo exercício em treinos concluídos, da mais recente para a mais antiga, 20 por vez, com data e treino. |
| RF-215 | A alça de arrastar o exercício fica alinhada com o quadro da série 1, mantendo o alvo de toque de 48 dp. |
| RF-216 | A cor da divisão é escolhida em uma grade de 24 cores, sem a opção automática, com a cor selecionada marcada na própria amostra. Uma divisão nova recebe a primeira cor ainda não usada no plano. |
| RF-217 | O botão "+" da grade abre a escolha de uma cor personalizada por saturação, brilho e matiz ou por código `#RRGGBB`. A cor personalizada aparece igual nos temas claro e escuro e fica disponível na grade das divisões do plano. |
| RF-218 | Atualizar o app ou importar um backup v2–v8 mantém a cor que cada divisão e treino mostrava, inclusive a automática. O backup v9 grava a cor em RGB. |
| RF-219 | Ao mover uma divisão no editor de plano, ela desliza para a nova posição, fica destacada por alguns segundos e a lista rola até ela, só depois que a nova ordem é gravada. |
| RF-220 | O equipamento "Duas polias" identifica o exercício feito com um cabo independente em cada mão. A carga anotada é a de uma polia, e o volume conta as duas (carga × repetições × 2, sem acumular com unilateral ou alternada), também nos treinos já feitos. Uma polia só continua contando carga × repetições. |

[Contrato S20](../decisoes/S20-anotacoes-cores-divisoes.md). A RF-220 complementa a RF-181 ([duas polias](../decisoes/duas-polias.md)). As RF-216 a RF-218 substituem a RF-201; a RF-200 continua valendo, com o círculo da cor também abrindo a edição.

## Exercícios, grupos musculares e tipo do backup — S21

| RF | Requisito |
| --- | --- |
| RF-221 | O usuário escolhe o tipo do arquivo de backup, `.loggym` ou `.txt`, na exportação manual e no backup automático. O conteúdo é o mesmo e a importação aceita os dois. O automático novo usa `.txt`; o que já tinha destino continua em `.loggym`. |
| RF-222 | Trocar o tipo do backup automático grava um novo arquivo sem apagar o atual antes da conferência. Em arquivo único, a troca exige escolher o novo arquivo, e cancelar mantém tudo. |
| RF-223 | Exercícios nativos podem ser editados: nome, descrição, equipamento, execução, grupos e participação. O tipo de registro não muda e nativos continuam sem exclusão. Os campos alterados deixam de acompanhar o catálogo; os demais continuam. |
| RF-224 | O usuário pode restaurar o padrão original de um nativo editado. Observação e pré-preenchimento ficam, e a restauração é recusada se o nome original estiver em uso. |
| RF-225 | Além dos grupos nativos, o usuário pode criar, renomear, arquivar, reativar e excluir grupos musculares. O nome é único, sem diferenciar maiúsculas e acentos. A exclusão de um grupo em uso segue a RF-252. |
| RF-226 | Cada exercício pode ter nenhum, um ou mais grupos, nativos ou personalizados. Havendo grupos, um deles é o principal. |
| RF-227 | Cada grupo do exercício tem uma participação de 0 a 1, com até duas casas. O padrão é 1 para o principal e 0,5 para os demais. |
| RF-228 | O filtro de grupo do histórico inclui os exercícios em que o grupo participa e mostra séries equivalentes e volume atribuído (valores × participação), junto com as séries feitas. Vale para treinos já feitos, sem mudar o que foi registrado. |
| RF-229 | O seletor de período do histórico mostra início e fim legíveis em telas estreitas e com fonte grande. |
| RF-230 | Ao confirmar um lado de um exercício unilateral de repetições, o usuário pode levar as repetições ao outro lado da mesma série, que continua por confirmar. A opção vem ligada só quando o outro lado está sem repetições. *Substituída pela RF-314.* |

[Contrato S21](../decisoes/S21-exercicios-grupos-backup.md). As RF-221 e RF-222 complementam as RF-202 e RF-204.

## Reordenação de exercícios e ajustes de interface

| RF | Requisito |
| --- | --- |
| RF-231 | A tela do plano mostra, abaixo do nome de cada divisão, a quantidade de séries planejadas. |
| RF-232 | No plano, reordenar um exercício exige segurar a alça por um toque longo. Ao completar o tempo, o exercício escolhido fica destacado antes de se mover. |
| RF-233 | No treino em andamento, o exercício arrastado acompanha o dedo do início ao fim, inclusive durante a rolagem automática, e desliza até o lugar final ao ser solto. Os demais exercícios continuam abertos, e as séries do arrastado mostram onde ele vai entrar. |
| RF-234 | "Descartar treino", no menu do treino em andamento, tem ícone de lixeira. |

[Decisão](../decisoes/reordenacao-exercicios.md).

## Início da semana e exercícios entre divisões

| RF | Requisito |
| --- | --- |
| RF-235 | O usuário escolhe nas Configurações se a semana começa no domingo, na segunda-feira ou no sábado. O padrão é segunda-feira, também quando não há valor informado. |
| RF-236 | O dia escolhido vale para o calendário do histórico, o filtro "Esta semana", o seletor de período e as estatísticas por semana, sem alterar treinos ou datas. |
| RF-237 | O backup leva o dia de início da semana. Backups que não o informam são aceitos e deixam a semana na segunda-feira. |
| RF-238 | No plano, segurar a alça de um exercício mostra, de forma progressiva, que o arraste está prestes a ser liberado. Desistir antes desfaz o efeito sem reordenar. |
| RF-239 | No plano, um exercício pode ser arrastado para outra divisão, que abre lugar para ele com a mesma animação da reordenação e recebe a meta inteira. Solto fora de uma divisão, volta à origem. |
| RF-240 | Uma divisão que já tem o exercício não o recebe de novo; o app avisa e o exercício continua onde estava. |
| RF-241 | O menu do exercício permite movê-lo para o fim de outra divisão sem arrastar, quando o plano tem mais de uma. |
| RF-242 | Ao mover um exercício da divisão do treino em andamento, ou para ela, o app pergunta se a mudança vale também para o treino. |

Decisões sobre a [semana](../decisoes/inicio-da-semana.md) e as [divisões](../decisoes/exercicio-entre-divisoes.md). A RF-239 revê, no plano, o limite da divisão adotado com a RF-232.

## Treino planejado, catálogo e subgrupos

| RF | Requisito |
| --- | --- |
| RF-243 | Ao iniciar um treino, o app guarda o que a divisão previa para cada exercício. Essa cópia não muda com alterações no treino ou no plano e é apagada se o treino for descartado. |
| RF-244 | O treino guarda qual exercício previsto originou cada exercício feito. Trocado mantém o vínculo, acrescentado não tem, e o pulado continua registrado como previsto. |
| RF-245 | O app guarda a hora em que cada série foi concluída durante o treino. Quando não há essa informação, ela fica ausente. |
| RF-246 | Um exercício nativo retirado da biblioteca continua funcionando onde já houver uso ou personalização e some para quem nunca o usou. |
| RF-247 | A busca de exercícios compara pelo começo das palavras, aceita nomes usuais em português e inglês e mostra primeiro as correspondências exatas. |
| RF-248 | Costas, Ombros e Peito têm subgrupos nativos. Um exercício marca o grupo ou os subgrupos dele. |
| RF-249 | No total de um grupo vale a maior participação entre os subgrupos, para uma série não contar mais de uma vez. |
| RF-250 | O usuário pode criar subgrupos próprios dentro de um grupo principal, em no máximo dois níveis. |
| RF-251 | O backup leva o planejado, a hora das séries e os subgrupos. Backups anteriores são aceitos, com essas informações ausentes. |
| RF-252 | Um grupo próprio pode ser excluído mesmo em uso. Antes de confirmar, o app lista os subgrupos que saem junto e os exercícios afetados, com os planos, os treinos e a classificação que cada um terá. Se algo mudar até a confirmação, nada é excluído, e o aviso é refeito. |
| RF-253 | Ao excluir um grupo próprio, os exercícios continuam cadastrados. O fator de um subgrupo excluído passa para o grupo principal sem alterar o total dele. Ao excluir um grupo principal, a participação nele sai, sem alterar as demais. A mudança vale também para os treinos já feitos. |

Decisões: [treino planejado](../decisoes/treino-planejado.md), [catálogo e busca](../decisoes/catalogo-e-busca.md) e [subgrupos](../decisoes/subgrupos-musculares.md).

## Estatísticas

| RF | Requisito |
| --- | --- |
| RF-254 | A aba Estatísticas se divide em Geral, Músculos, Exercícios e Plano. A aba Geral resume a semana e leva às demais. |
| RF-255 | O app mostra as séries por semana de cada músculo em 7, 14, 30 ou 90 dias ou entre duas datas, separadas em diretas (músculo principal ou com participação 1) e indiretas, ao lado de uma volta do plano ativo. |
| RF-256 | O detalhe de um músculo mostra 12 semanas ou o período escolhido, subgrupos, frequência, exercícios que contribuíram e, com histórico suficiente, a mudança em relação ao período anterior. Dele se abre o Histórico com o mesmo filtro. |
| RF-257 | O app identifica recordes de carga, de repetições em uma carga já usada e de tempo. O primeiro treino é a base, e treinos parciais não contam. |
| RF-258 | O histórico de um exercício mostra os recordes e a evolução das repetições em uma carga escolhida. |
| RF-259 | O app informa quando todas as séries do último treino chegaram ao máximo de repetições da meta, sem recomendar carga. |
| RF-260 | O app compara séries previstas e feitas por treino, semana e músculo. O substituto conta como o previsto, e séries do mesmo exercício feitas em outra divisão contam na mesma semana. |
| RF-261 | Treinos sem o previsto guardado ficam fora da comparação e são informados à parte. |
| RF-262 | O calendário do Histórico mostra a legenda de cores das divisões do mês visível. |
| RF-263 | A Home mostra os recordes do treino recém-finalizado, e a aba Geral, o tempo de treino e a média por divisão em 30 dias. |
| RF-264 | A lista de músculos pode ser ordenada por volume total, séries diretas, séries indiretas ou nome. |
| RF-265 | A lista de exercícios das Estatísticas pode ser filtrada por grupo e subgrupo, junto com a busca e a ordem. |
| RF-266 | Das Estatísticas, o Histórico filtrado e o histórico de um exercício abrem em telas com retorno ao ponto de origem, sem perder período, filtros e posição. |
| RF-267 | Nas barras de séries diretas e indiretas, só as pontas externas são arredondadas. |

Decisão: [telas de estatísticas](../decisoes/estatisticas.md).

## Seletor de datas

| RF | Requisito |
| --- | --- |
| RF-268 | Toda escolha de data usa o mesmo seletor, com calendário por mês e rodas de dia, mês e ano, para datas únicas e períodos. |
| RF-269 | O campo de um filtro de data aplicado mostra um "X", que remove o filtro sem abrir o seletor. |
| RF-270 | O seletor permite limpar a escolha. Se havia um filtro aplicado, ele sai na hora, sem outra confirmação. |
| RF-271 | O calendário do Histórico permite ir a um mês pelas rodas de mês e ano, entre o primeiro treino e o mês atual. |

Decisão: [seletor de datas](../decisoes/seletor-de-datas.md).

## Interação das estatísticas e janelas

| RF | Requisito |
| --- | --- |
| RF-272 | As explicações das estatísticas abrem em um ícone de informação ou no item da legenda, ancoradas a ele, e fecham no segundo toque. |
| RF-273 | Tocar em uma coluna de um gráfico destaca-a e mostra os valores perto dela; tocar de novo ou fora fecha. |
| RF-274 | A lista de exercícios das Estatísticas pode ser filtrada pelo plano e pela divisão em que o exercício foi feito, inclusive de planos inativos e excluídos. Cada filtro tem um "X". |
| RF-275 | A lista de exercícios pode ser ordenada por nome. |
| RF-276 | A evolução compara o treino mais recente com o primeiro do período e com o anterior, na métrica escolhida, e informa quando não há mudança ou dados. |
| RF-277 | Cada ponto da evolução tem a cor da divisão e, ao toque, mostra divisão, valor, data e plano. |
| RF-278 | O histórico de um exercício abre em Evolução, seguida de Recordes e Treinos. |
| RF-279 | O detalhe do músculo separa os exercícios de séries diretas e indiretas e mostra a conta de cada um. |
| RF-280 | A evolução de um exercício pode ser limitada a um período de datas escolhidas. |

Decisão: [interação das estatísticas e janelas](../decisoes/estatisticas-interacao-e-dialogos.md).

## Versões do plano, ordem dos treinos e Configurações

| RF | Requisito |
| --- | --- |
| RF-281 | O app guarda uma versão do plano ativo quando os exercícios ou as séries dele mudam, ou quando outro plano é ativado. Edições seguidas, sem treino no meio, formam uma versão só. |
| RF-282 | O volume por músculo é comparado com a meta que valia em cada dia do período. Dias sem registro ficam fora da média. |
| RF-283 | A pessoa pode comparar com uma versão específica do plano; ao escolhê-la, o período passa a ser o da vigência dela. |
| RF-284 | O gráfico semanal do músculo mostra a meta de cada semana. |
| RF-285 | O backup leva as versões do plano. Arquivos anteriores começam com uma versão do plano ativo. |
| RF-286 | O início da semana pode ser qualquer um dos sete dias. |
| RF-287 | Configurações reúne as opções em Treino, Geral, Backup e Apagar dados. |
| RF-288 | Janelas e folhas inferiores têm o mesmo canto, margens e posição das ações. |
| RF-289 | A tela inicial mostra as divisões na ordem do plano, com as concluídas na semana por último, a partir da que está há mais tempo sem treino ou em ordem alfabética, sem alterar o plano. A escolha também aparece em Configurações e vai no backup. |

Decisões: [versões do plano](../decisoes/versoes-do-plano.md), [ordem dos treinos](../decisoes/ordem-dos-treinos.md), [Configurações e janelas](../decisoes/configuracoes-e-janelas.md).

## Exercícios pai e variações

| RF | Requisito |
| --- | --- |
| RF-290 | A biblioteca e a escolha de exercício mostram só exercícios pai. Cada um reúne as suas variações. |
| RF-291 | Ao adicionar um exercício ao plano, ao treino ou ao histórico, a pessoa escolhe tipo, equipamento e execução na mesma folha da meta. As combinações comuns vêm primeiro, e nenhuma é bloqueada. |
| RF-292 | Cada variação tem participação muscular, histórico e evolução próprios. A mesma combinação é sempre a mesma variação. |
| RF-293 | Uma variação criada na escolha só entra na biblioteca se a pessoa pedir. Fora dela, continua valendo no plano, no treino e nas estatísticas. |
| RF-294 | Um exercício do plano ou do treino pode trocar de variação mantendo posição e meta. Séries concluídas ficam na variação original. |
| RF-295 | A pessoa pode cadastrar um exercício pai, criar variações em qualquer pai e mover uma variação personalizada para outro, com o histórico. |
| RF-296 | Atualizar o app ou importar um arquivo anterior mantém planos, treinos, séries e evolução. Exercícios retirados do catálogo continuam para quem os usa. |
| RF-297 | O backup leva os exercícios pai criados pela pessoa e as variações gravadas. |
| RF-298 | Bíceps, Tríceps, Antebraços, Trapézio, Abdômen, Quadríceps, Glúteos e Panturrilhas têm subgrupos nativos. Os totais de cada grupo não mudam. |
| RF-299 | Uma máquina pode ser de placas ou de anilhas e ter lados independentes. Cada combinação é outra variação; com lados independentes, a carga anotada é a de um lado e o volume conta os dois. |
| RF-300 | O exercício pai e a variação aceitam uma observação opcional, mostrada durante o treino. |
| RF-301 | A escolha mostra os equipamentos comuns para o tipo e dá acesso à lista completa, organizada por categoria. |
| RF-302 | Ao concluir um treino, um resumo mostra duração, séries, volume dos últimos treinos da divisão, recordes e a evolução de cada exercício. |
| RF-303 | A pessoa pode apagar todos os treinos concluídos, depois de ver o que será apagado, receber a oferta de um backup e digitar uma palavra. Planos, exercícios e o treino em andamento continuam. |
| RF-304 | Limpar o histórico pausa o backup automático completo até a pessoa confirmar, para a última cópia não ser trocada por uma vazia. |
| RF-305 | A participação muscular sugerida vem do exercício, do tipo, do equipamento e das características da variação, por regras com motivo e nível de evidência. |
| RF-306 | Quando falta uma característica que muda a participação, o app faz uma pergunta. A pessoa pode responder que não sabe. |
| RF-307 | A participação ajustada pela pessoa nunca é trocada. O app oferece voltar à sugerida. |
| RF-308 | Estatísticas mostra os músculos por grupo, por subgrupo e por função. As funções não somam com os grupos. |
| RF-309 | A variação aceita até 28 características, e cada exercício mostra só as que fazem sentido nele. |
| RF-310 | A pessoa pode dizer o que o número da carga representa: total, um lado, ajuda da máquina ou sem quilos. Os dois últimos ficam fora do volume. Sem quilos fica fora também dos recordes de carga; na ajuda, menos ajuda é recorde (UX-FB-73). Substitui a conta dos RF-181 e RF-220 quando informado. |
| RF-311 | Ao mudar um exercício com treinos feitos, a pessoa escolhe entre criar outra variação, corrigir daqui para a frente ou recalcular os treinos. Substitui a mudança automática dos RF-181 e RF-220. |
| RF-312 | Estatísticas usa a participação de hoje, com a opção de usar a do dia de cada treino. |
| RF-313 | As listas aparecem em ordem alfabética do português, sem que acentos desloquem o nome, salvo quando a ordem é uma medida, uma data, um número, a relevância da busca ou a definida pela pessoa. |
| RF-314 | Ao confirmar um lado de um exercício unilateral de repetições, a carga e as repetições vão ao outro lado da mesma série, que continua por confirmar. A opção fica em Ajustes, vem ligada e pode ser trocada em cada série. O que a pessoa digitou no outro lado e um lado confirmado não mudam. Substitui a RF-230. |
| RF-315 | Durante o treino, a pessoa pode mudar séries, faixa de repetições, carga ou tempo e descanso de um exercício. A mudança vale para o treino de hoje e, se ela pedir, também para o plano. Séries feitas nunca saem, e um descanso em andamento passa a durar o novo tempo. |
| RF-316 | A tela do plano mostra as séries por músculo, em grupos ou subgrupos, do plano inteiro ou de uma divisão, com os exercícios que contam para cada um. Não depende de treinos feitos. |
| RF-317 | A tela do exercício agrupa as variações salvas, as fora da biblioteca e as comuns. Cada variação mostra o que a diferencia e a última carga; histórico, observação, editar e excluir ficam nos detalhes, abertos pelo toque na linha. |
| RF-318 | Na Rosca e na Flexão de braços, o jeito de fazer e o lugar são escolhidos em campos separados e se combinam livremente. A mesma combinação é sempre a mesma variação, por qualquer caminho. |
| RF-319 | Cada opção de equipamento, orientação da pegada, pegador, caminho do cotovelo e posição e abertura dos pés traz um desenho ao lado do nome. O leitor de tela lê só o nome. |
| RF-320 | Na remada, pegada fechada e neutra, ou triângulo, vale como cotovelo rente enquanto a pessoa não informa o caminho. A dedução aparece no campo e na participação, não é gravada e não muda a identidade da variação. |

Decisões: [exercícios pai e variações](../decisoes/exercicios-pai-e-variacoes.md), [subgrupos, máquinas, observações e resumo](../decisoes/detalhes-do-exercicio-e-resumo.md) e, dos RF-305 a RF-312, [regras de participação](../decisoes/regras-de-participacao.md) e, do RF-313, [ordem das listas](../decisoes/ordem-das-listas.md). Os RF-314 a RF-316 estão em [outro lado, meta no treino e volume do plano](../decisoes/lado-meta-e-volume-do-plano.md).
