# Roteiro de demonstração

Roteiro atualizado para o código 0.6.1, em modo offline. Duração sugerida de 8 a 10 minutos. Ensaios e aceite humano são registrados nos [documentos de homologação](../README.md#verificações-e-pendências-registradas).

## Preparação

1. Instale o build em aparelho ou emulador Android 8.0+.
2. Para apresentar histórico já preenchido, copie e importe o [backup de demonstração](README.md) em um ambiente de teste. A importação substitui os dados existentes. Regenere a data final se precisar mostrar atividade nas janelas de 7 e 30 dias.
3. Mantenha o dispositivo offline e confira o tema adequado à projeção. Ative as notificações e a preferência de som para demonstrar o descanso.
4. Para a recuperação de processo, tenha o `adb` e o serial do dispositivo disponíveis.

## Fluxo

### 1. Primeiro acesso e navegação

- Em instalação limpa, apresente onboarding, marca A5, aviso de saúde e seleção de plano pronto ou criação posterior.
- Mostre as abas Início, Planos, Estatísticas, Histórico e Ajustes.

### 2. Prescrição e biblioteca

- Em Planos, alterne entre as sub-abas Planos e Exercícios, busque e filtre por grupo muscular.
- Abra o editor de uma divisão e configure repetições fixas/faixa, duração e descanso de 0 a 600 s.
- Mostre a cor da divisão e os tipos de execução bilateral/unilateral no cadastro de exercício personalizado.
- Retorne ao Início e mostre o cartão da divisão e o atalho de edição focada.

### 3. Treino em andamento

- Inicie uma divisão com exercícios de carga/repetições e tempo. Mostre a barra de progresso e os blocos de série.
- Conclua uma série prevista tocando no bloco. Abra a edição para ajustar carga e repetições, incluindo 0 kg e campo vazio.
- Inicie o cronômetro de uma série de tempo (por exemplo, Prancha); mostre preparação, duração em m:ss e ação Parar. Em exercício unilateral, demonstre os valores por lado ou separados.
- Mostre descanso, som e ação Pular. Opcionalmente, vá ao segundo plano ou bloqueie a tela para apresentar a notificação, respeitando a permissão do sistema.
- Use a alça para reordenar exercícios, adicione um exercício livre e consulte o histórico de um movimento pelo ícone de relógio.
- No menu do exercício, registre uma anotação e mostre o resumo de duração, séries e volume ao final da lista.

### 4. Rascunho e recuperação

- Volte ao Início e mostre o cartão de treino em andamento com progresso e exercícios concluídos.
- Retome e confirme a continuidade da duração ativa. O cronômetro de duração pausa ao sair da tela dentro do app e continua contando em segundo plano.
- Opcionalmente, aguarde o salvamento, coloque o app em segundo plano, execute `adb -s <serial> shell am kill com.loggym` e reabra o rascunho.

### 5. Conclusão e consulta

- Finalize uma sessão com séries pendentes e mostre a opção de registro parcial. Alternativamente, conclua todas as séries para apresentar a comemoração e a pergunta de finalização.
- Mostre o resumo de treino concluído na Home.
- Em Estatísticas, apresente frequência por cor de divisão, sequência de semanas, média semanal e resumo das janelas de tempo.
- Em Histórico, filtre pelo calendário, abra o detalhe, mostre a anotação, altere horário ou série no modo de edição e demonstre a opção de marcar parcial.
- Em Planos, altere a cor da divisão para demonstrar a atualização no calendário e mapa de frequência. Mostre o efeito da configuração unilateral no volume em um exercício personalizado conhecido.

### 6. Ajustes e backup

- Mostre temas Sistema/Claro/Escuro, pré-preenchimento, conclusão automática opcional e som do descanso.
- Em Backup, nas Configurações, apresente o formato `.loggym` v6, legível e sem criptografia, e as modalidades Completo e Sem histórico.
- Se demonstrar restauração, use somente os dados de teste preparados e confira o resumo antes de confirmar.

## Encerramento

Explique a relação entre exercício da biblioteca, prescrição e sessão registrada, o funcionamento offline e o backup local. Para as funcionalidades ainda em planejamento, consulte o [backlog](../produto/BACKLOG-UX.md), e para a situação da distribuição, consulte [release](../engenharia/RELEASE.md).
