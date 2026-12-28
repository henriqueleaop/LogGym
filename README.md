# LogGym

[![Android CI](https://github.com/henriqueleaop/LogGym/actions/workflows/android.yml/badge.svg)](https://github.com/henriqueleaop/LogGym/actions/workflows/android.yml)

Aplicativo Android para registrar treinos de musculação, com armazenamento local, usuário único e funcionamento offline.

## Funcionalidades

- Biblioteca de exercícios nativos e personalizados, ambos editáveis, com grupos musculares próprios e participação por grupo, planos e divisões com prescrição de séries, repetições, tempo e descanso.
- Treino em andamento com pré-preenchimento, exercícios livres, reordenação, séries bilaterais/unilaterais, cronômetro de tempo e descanso com som e notificações.
- Recuperação de rascunho, conclusão parcial ou completa, anotações por exercício e resumo ao finalizar.
- Histórico por calendário, consulta individual, edição de horários e séries, exclusão e filtros.
- Estatísticas de frequência, volume por músculo, recordes por exercício e aderência ao plano.
- Temas claro/escuro, backup e restauração de dados via arquivo local e, desde a S19, backup automático para uma pasta ou arquivo escolhido.

A versão configurada no código é **1.1.0** (versionCode 17), ainda não publicada. Consulte o [estado da documentação e da entrega](docs/README.md) e o [backlog de produto](docs/BACKLOG-UX.md).

## Stack

| Camada | Tecnologia |
| --- | --- |
| Linguagem e build | Kotlin 2.4, AGP 9, Gradle 9.8 (wrapper) |
| UI e navegação | Jetpack Compose, Material 3, Navigation Compose, identidade A5 / Índigo Técnico |
| Persistência | Room 2.8 / SQLite (esquema v16), DataStore Preferences |
| Backup | Arquivo `.loggym` ou `.txt` v16, importação v2–v16 via SAF; backup automático com WorkManager |
| Injeção e assincronismo | Hilt, KSP, Coroutines e Flow |
| Testes | JUnit 4, Robolectric e Compose UI Test |

Android 8.0+ (minSdk 26), compileSdk/targetSdk 37. As versões exatas constam em [gradle/libs.versions.toml](gradle/libs.versions.toml) e [app/build.gradle.kts](app/build.gradle.kts).

## Como abrir e executar

**Pré-requisitos** JDK 17 ou superior (a CI usa 21), Android SDK com a plataforma 37 e Android Studio.

1. Abra a pasta do projeto no Android Studio e aguarde o Gradle Sync.
2. Execute a configuração `app` em um emulador ou dispositivo.
3. Pela linha de comando, configure `local.properties` com `sdk.dir` apontando para o SDK e execute:

~~~bash
./gradlew assembleDebug testDebugUnitTest lintDebug
~~~

Para os testes instrumentados, conecte um emulador ou dispositivo:

~~~bash
./gradlew connectedDebugAndroidTest
~~~

No Windows, use `gradlew.bat`. A [CI](.github/workflows/android.yml) executa build, testes e lint no Ubuntu, além da instrumentação em emulador API 35. Mudanças só de documentação não disparam a CI. As regras para escrever testes estão em [Pipeline e testes](docs/PIPELINE-TESTES.md).

O desenvolvimento até a 0.6.1 ocorreu no [repositório de origem](https://github.com/antonio-carlosjr/LogGym), onde permanecem os PRs #1 a #35 e as releases até a 0.6.1. A partir da 0.7.0, as releases saem neste repositório.

## Documentação

| Documento | Finalidade |
| --- | --- |
| [Índice da documentação](docs/README.md) | Estado atual, organização, evidências e pendências |
| [Especificação funcional](especifica_o_funcional_loggym.md) | Requisitos de referência e seus refinamentos |
| [Arquitetura e dados](docs/ARQUITETURA.md) | Camadas, contratos, persistência e recuperação |
| [Sprints e entregas](docs/SPRINTS.md) | Cronologia, escopo e integrações |
| [Backlog](docs/BACKLOG-UX.md) | Propostas de evolução e situação dos pedidos |
| [Tarefas e política de PRs](docs/TAREFAS.md) | Planejamento detalhado e regras de integração |
| [Rastreabilidade](docs/RASTREABILIDADE.md) | Relação RF → código → teste |
| [Demonstração](docs/DEMONSTRACAO.md) | Roteiro funcional e dados de exemplo |
| [Release](docs/RELEASE.md) | Assinatura, APK e distribuição |

Para contribuir, leia também as [instruções do repositório](AGENTS.md).
