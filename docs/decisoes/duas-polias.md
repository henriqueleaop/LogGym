# Volume com duas polias

Pedido do Rhuan em 20/12/2026, entregue na 0.8.1. Complementa a regra de volume da [S17](S17-melhorias-backlog.md) (RF-181) com a RF-220.

## Problema

O crossover era "polia" e contava carga × repetições. A carga anotada, porém, é a de uma polia só, como a de um halter. Com 25 kg em cada polia e 10 repetições, o app somava 250 kg em vez de 500 kg.

## Regra

| Caso | Volume da série |
| --- | --- |
| Duas polias, bilateral | carga × repetições × 2 |
| Duas polias, unilateral ou alternada | carga × repetições × 2 (nunca × 4) |
| Registro dividido Esq/Dir | esquerda + direita |
| Uma polia, bilateral | carga × repetições |

`SetVolume` e a consulta do histórico (`SET_VOLUME_SQL`) seguem a mesma regra, com teste de paridade. A chave gravada é `cables`; "polia" continua `cable`.

## Catálogo

Critério: cada mão segura um cabo próprio, e as duas trabalham ao mesmo tempo. Dez variações passam a "duas polias" e continuam bilaterais:

- Crossover na polia, na polia média e na polia baixa.
- Crucifixo reto e crucifixo inverso na polia.
- Elevação lateral na polia dupla.
- Supino reto e supino em pé na polia.
- Desenvolvimento na polia.
- Rosca bíceps na polia alta.

Nas quatro últimas o nome não diz como os cabos são montados; vale a montagem usual, com uma alça em cada mão. Quem usa uma barra presa a um cabo só deve criar um exercício personalizado com "polia".

As demais variações na polia usam um cabo só (barra, corda, triângulo ou uma alça) e não mudam. As unilaterais já contavam × 2.

## Histórico

A sincronização do catálogo, que roda ao abrir o app e depois de importar um backup, atualiza o equipamento dos nativos e dos treinos já feitos com eles. O volume é sempre calculado, então se corrige sozinho. Cargas, repetições, séries, datas e identidades não são tocadas. Estatísticas de volume que incluem esses exercícios aumentam.

Personalizados não são reclassificados, porque o app não sabe se usam uma ou duas polias. Ao escolher "Duas polias" na edição, os treinos já feitos deles também mudam, como nos outros equipamentos.

## Compatibilidade

- **Banco:** Room continua v10, sem migração, porque o equipamento é texto.
- **Catálogo v4:** a assinatura do catálogo nos backups inclui o equipamento. A da v3, usada pela 0.7.0 e pela 0.8.0, continua reproduzida com "polia" nesses dez exercícios e está fixada em teste, assim como v1 e v2.
- **Backup:** continua v9, formato que nenhuma versão publicada usou ainda. Arquivos v2–v8 continuam importáveis e chegam com o volume corrigido.
