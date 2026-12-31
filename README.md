# LogGym

[![Android CI](https://github.com/henriqueleaop/LogGym/actions/workflows/android.yml/badge.svg)](https://github.com/henriqueleaop/LogGym/actions/workflows/android.yml)
[![Versão](https://img.shields.io/github/v/release/henriqueleaop/LogGym?label=vers%C3%A3o)](https://github.com/henriqueleaop/LogGym/releases/latest)

Aplicativo Android para planejar e registrar treinos de musculação. Funciona offline, sem conta: os dados ficam no aparelho.

**[Baixar o APK](https://github.com/henriqueleaop/LogGym/releases/latest)** · Android 8.0 ou superior

<p align="center">
  <img src="docs/imagens/inicio.png" width="24%" alt="Início, com as divisões do plano ativo">
  <img src="docs/imagens/treino.png" width="24%" alt="Treino em andamento, com séries e descanso">
  <img src="docs/imagens/musculos.png" width="24%" alt="Séries por semana de cada músculo">
  <img src="docs/imagens/historico.png" width="24%" alt="Histórico de treinos em calendário">
</p>

## O que faz

- **Planos:** divisões com séries, repetições, tempo e descanso, a partir de um catálogo de exercícios editável.
- **Treino:** valores do último treino já preenchidos, séries por lado, cronômetro de descanso e recuperação se o app fechar.
- **Histórico:** calendário, filtros e edição de treinos concluídos.
- **Estatísticas:** frequência, séries por músculo, recordes e comparação com o plano.
- **Backup:** manual ou automático, em um arquivo na pasta que você escolher.

## Desenvolvimento

Kotlin, Jetpack Compose com Material 3, Room, DataStore, Hilt e Coroutines/Flow.

Você precisa do JDK 17 ou superior e do Android SDK 37. Abra a pasta no Android Studio e execute a configuração `app`, ou use a linha de comando:

~~~bash
./gradlew assembleDebug testDebugUnitTest lintDebug   # build, testes e lint
./gradlew connectedDebugAndroidTest                   # testes em emulador ou aparelho
~~~

No Windows, use `gradlew.bat`.

## Documentação

- [Arquitetura e dados](docs/engenharia/ARQUITETURA.md)
- [Testes e CI](docs/engenharia/PIPELINE-TESTES.md)
- [Especificação funcional](docs/produto/ESPECIFICACAO-FUNCIONAL.md)
- [Índice completo](docs/README.md), com sprints, decisões, backlog e release

Para contribuir, leia a [política de tarefas e PRs](docs/projeto/TAREFAS.md).

## Autores

[Antônio Carlos](https://github.com/antonio-carlosjr), [Henrique Leão](https://github.com/henriqueleaop) e [Rhuan Azevedo](https://github.com/RhuanAzevedo).

O desenvolvimento até a versão 0.6.1 está no [repositório de origem](https://github.com/antonio-carlosjr/LogGym).
