# Projeto prático: Evitando prop drilling no Compose

**Drilling Lab**: um terminal de negociação de criptomoedas montado cinco vezes, uma por solução de prop drilling (perfuração, slots, Action Holder, funil de eventos, CompositionLocal), mais um lab sobre o estado que desce. Cada tela tem contadores de composição ao vivo, e cada decisão tem um teste na JVM que conta composições, lê assinaturas ou confere o que chegou à corretora. Você vai ver uma compra sair com o preço velho, um debounce engolir uma ordem, e o app cair só quando a lista deixa de ser vazia.

O lab mora **dentro do seu projeto** `AvoidingPropertyDilling`, no pacote `com.br.avoidingpropertydilling.labs.drillinglab`, com um ícone próprio no build de debug. Ele lê a sua `UserListScreen` e reaproveita o seu `UserListViewModel`, sem alterá-los.

> Leia antes: [`01_teoria.md`](../../../../01_teoria.md). Treine depois: [`02_perguntas_e_respostas.md`](../../../../02_perguntas_e_respostas.md). Fonte: [`Evitando Prop Drilling no Compose.pdf`](../../../../Evitando%20Prop%20Drilling%20no%20Compose.pdf) (conversa com o Gemini).

## O que o app faz (quando você terminar)

1. **Perfuração × slot.** O terminal com 8 callbacks repassados e o mesmo com slots. Um experimento leva um preço que muda até uma folha por parâmetro, por slot que captura e por slot que lê: os contadores mostram a moldura parada em 1 com slots.
2. **Action Holder.** Cinco formas de criar o holder (`@Stable`, `remember`, `data class`) com o contador da folha. Três formas de o holder ler o preço: com a da fonte, a compra sai a 45000 com a tela em 45100.
3. **Funil de eventos.** `onEvent` tipado por região, a política "debounce no funil" que some com a compra, o toque duplo, o analytics com nomes estáveis e o formulário que sobrevive à rotação e à morte do processo.
4. **Estado que desce.** Estado inteiro, fatias, lista ordenada na tela, lista num `@Immutable` e preço adiado, com quatro contadores.
5. **CompositionLocal.** O dispatcher da sua lista de usuários num local (com um interruptor para tirar o provedor e ver o app cair) e um avisador de snackbar, o uso certo.

## O que você vai aprender

| Conceito | Passo | Teoria |
|---|---|---|
| Quando a perfuração dói, callbacks trocados | 1 | §2.1 |
| Slots: inversão de controle e a moldura que não recompõe | 2 | §2.2, §3.2 |
| Strong skipping: `@Stable` × `remember` × `data class` | 3 | §3.1 |
| Holder fatiado (ISP) e o valor capturado | 4 | §2.4, §3.5 |
| Funil com subtipos por região, contravariância, id no evento | 5 | §2.3, §3.4 |
| Debounce, toque duplo e analytics no dono certo | 6 | §4.2, §5 |
| Formulário: texto no estado, `SavedStateHandle`, `BigDecimal` | 7 | §4.3 |
| Fatias, lista instável e leitura adiada | 8 | §2.6 |
| CompositionLocal: o errado e o certo, e o placar das cinco abordagens | 9, 10 | §2.5, §4.1 |
| Testes de caracterização sobre o seu código | 11 | §8 |
| Regras de CI: ViewModel só na borda, orçamento de callbacks | 12 | §7 |
| Decisões deste projeto e desvios conscientes | todos | [`ARQUITETURA.md`](ARQUITETURA.md) |

## Pré-requisitos

- Android Studio com suporte a AGP 9.5 (o projeto usa `9.5.0-alpha07`) e o JDK que o seu projeto já usa.
- Emulador ou aparelho API 24+, para ver os contadores na tela. Os números do GUIA vêm dos testes na JVM; o emulador confirma a forma.
- Stack (a do seu projeto, sem nenhuma dependência nova): Kotlin 2.2.10, Compose BOM 2026.02.01, Material 3, Lifecycle 2.11, Coroutines, Robolectric 4.13.

## Como rodar

1. Abra `AvoidingPropertyDilling` no Android Studio. Rode `DrillingLabActivity` (instruções no passo 0) ou toque no ícone **Drilling Lab**.
2. Testes: `./gradlew :app:testDebugUnitTest` (29 no esqueleto: 25 seus e 4 de fumaça; **82** ao terminar o guia).
3. Siga o [`GUIA.md`](GUIA.md) a partir do passo 0 e marque o progresso lá.

## Ao terminar: parar e liberar recursos

| Quero | Comando |
|---|---|
| pausar (volto depois) | `./gradlew --stop`; `adb -s emulator-5554 emu kill` |
| liberar o disco do lab | `./gradlew --stop && rm -rf app/build build .gradle .kotlin` (~60 MB; o próximo build refaz) |
| tirar o app do emulador | `adb -s emulator-5554 uninstall com.br.avoidingpropertydilling` |
| ver o resto da máquina | `python3 ../../../../../../create-lab-handson/scripts/limpar.py --listar` |

Detalhes: [GUIA, "Ao terminar"](GUIA.md#ao-terminar-parar-e-liberar-recursos).

## Mapa dos documentos

| Arquivo | Para quê |
|---|---|
| [`GUIA.md`](GUIA.md) | passo a passo com código, verificações, experimentos 💥 e checkboxes |
| [`ARQUITETURA.md`](ARQUITETURA.md) | o que é específico deste lab dentro do seu projeto; o padrão geral está em [`create-lab-handson/ARQUITETURA.md`](../../../../../../create-lab-handson/ARQUITETURA.md) |

## O que já vem pronto × o que você escreve

| Pronto no esqueleto (instrumentos) | Você escreve (o assunto) |
|---|---|
| `RecompositionCounter`, `CounterBadge`, `MetricTile`, `LogPanel`, `LabScaffold`, `ChoiceRow` | os cinco terminais e o experimento de cada lab |
| `SignatureProbe` (lê assinaturas no bytecode), `MainDispatcherRule` | todos os testes de assinatura, de recomposição e de ViewModel |
| `FakeExchange`, `RecordingAnalytics`, `LegacyTradingViewModel` | holder, eventos, `TradingViewModel`, parser de quantidade |
| folhas do terminal (`PairSelector`, `QuickTradeButtons`, `OrderRow`…) | `LocalUserActions`, `LocalMessenger` e o host |
| Activity de debug, navegação com placeholders, `robolectric.properties` | testes de caracterização da sua tela e as regras de CI |

## Arquivos do projeto alterados

**Nenhum.** O lab só acrescenta arquivos em pastas novas:

- `app/src/debug/` (manifesto de debug com o ícone e a `DrillingLabActivity`; o Gradle o mescla ao seu manifesto só no build de debug);
- `app/src/main/java/com/br/avoidingpropertydilling/labs/drillinglab/`;
- `app/src/test/java/com/br/avoidingpropertydilling/labs/drillinglab/`;
- `app/src/test/resources/com/br/avoidingpropertydilling/labs/drillinglab/robolectric.properties`;
- `labs/drillinglab/` (estes documentos).

O exercício do passo 11 propõe mudar o seu `PatternEventSolution.kt`, mas a mudança é sua: a solução validada está no GUIA, num `<details>`.

## Perguntas de entrevista que este projeto cobre

| Pergunta | Passo |
|---|---|
| Q1 o que é prop drilling · Q2 é sempre ruim? | 1 |
| Q3 o que o slot elimina · Q4 a moldura recompõe? | 2 |
| Q5 `@Stable` evita recomposição? · Q6 `data class` ou `object` | 3 |
| Q7 a compra com preço velho · Q8 ISP no holder | 4 |
| Q9 ganhos e custos do funil · Q10 o livro não compra · Q11 o que o evento carrega | 5 |
| Q12 debounce no `onEvent` · Q13 toque duplo · Q14 analytics sem vazar dados | 6 |
| Q15 onde mora o estado do formulário | 7 |
| Q16 `uiState` inteiro nos filhos · Q17 leitura adiada | 8 |
| Q18 dispatcher num local · Q19 o que merece um local · Q20 escolher entre as cinco | 9, 10 |
| Q21 o erro que some sozinho | 11 |
| Q22 code review · Q23 regras em 40 módulos · Q24 plano de migração | 12, 13 |
