# GUIA: Evitando prop drilling no Compose, passo a passo

> Você vai escrever o código. O guia dá o caminho, o porquê e os trechos de referência.
> **💥 Quebre de propósito**: faça sempre. Ver o bug acontecer é o que fixa o conceito.
> **✍️ Exercício**: tente antes de abrir a solução em `<details>`.
> Marque os checkboxes à medida que avança (no Studio ou no VS Code, troque `[ ]` por `[x]`).

**Convenções**
- O lab mora **dentro do seu projeto** `AvoidingPropertyDilling`, no pacote `com.br.avoidingpropertydilling.labs.drillinglab`. Os caminhos dos arquivos partem de `app/src/main/java/com/br/avoidingpropertydilling/labs/drillinglab/` (main) e de `app/src/test/java/com/br/avoidingpropertydilling/labs/drillinglab/` (marcados "(teste)"). Os comandos rodam na raiz do projeto, a pasta que tem o `gradlew`.
- `📚` aponta para a [teoria](../../../../01_teoria.md); `🎤` para as [perguntas](../../../../02_perguntas_e_respostas.md); as decisões deste projeto estão em [`ARQUITETURA.md`](ARQUITETURA.md).
- **Os números vêm de testes na JVM** (Robolectric, `sdk=34`): contam composições, são determinísticos e rodam em segundos. A composição inicial conta 1, então "11" quer dizer "1 + recompôs nas 10 mudanças".
- 🔬 = verificado também no emulador Pixel Tablet, API 36, com o app instalado e tocado de verdade. Lá os toques chegam em rajada e alguns caem no mesmo quadro, então os contadores ficam abaixo de 11. **A forma** (quem fica em 1, quem sobe) é o que importa, e ela foi a mesma dos testes.
- O lab não muda nada do seu código. Ele **lê** a sua `UserListScreen` nos passos 9 e 11 e reaproveita o seu `UserListViewModel`.

## Progresso

- [ ] Passo 0: Preparação
- [ ] Passo 1: Lab 1 I, o terminal perfurado
- [ ] Passo 2: Lab 1 II, slots
- [ ] Passo 3: Lab 2 I, `@Stable` não é `remember`
- [ ] Passo 4: Lab 2 II, o holder fatiado e o preço velho
- [ ] Passo 5: Lab 3 I, o funil tipado por região
- [ ] Passo 6: Lab 3 II, debounce, toque duplo e analytics
- [ ] Passo 7: Lab 3 III, o formulário
- [ ] Passo 8: Lab 4, o estado também desce
- [ ] Passo 9: Lab 5 I, o dispatcher num CompositionLocal
- [ ] Passo 10: Lab 5 II, o CompositionLocal certo e o placar
- [ ] Passo 11: O seu código, com testes de caracterização
- [ ] Passo 12: Regras no CI
- [ ] Passo 13: Bônus nível staff

## Sumário

| # | Passo | Conceito principal | Teoria | Perguntas |
|---|---|---|---|---|
| 0 | [Preparação](#passo-0-preparação) | instrumentos, contador de composições, sonda de assinaturas | §1 | |
| 1 | [Terminal perfurado](#passo-1-lab-1-i-o-terminal-perfurado) | o custo da perfuração, callbacks trocados | §2.1 | Q1, Q2 |
| 2 | [Slots](#passo-2-lab-1-ii-slots) | inversão de controle, moldura que não recompõe | §2.2, §3.2 | Q3, Q4 |
| 3 | [`@Stable` × `remember`](#passo-3-lab-2-i-stable-não-é-remember) | identidade, strong skipping | §3.1 | Q5, Q6 |
| 4 | [Holder fatiado](#passo-4-lab-2-ii-o-holder-fatiado-e-o-preço-velho) | ISP, valor capturado, `rememberUpdatedState` | §2.4, §3.5 | Q7, Q8 |
| 5 | [Funil tipado](#passo-5-lab-3-i-o-funil-tipado-por-região) | `sealed interface`, contravariância, id no evento | §2.3, §3.4 | Q9 a Q11 |
| 6 | [Debounce, toque duplo, analytics](#passo-6-lab-3-ii-debounce-toque-duplo-e-analytics) | onde mora cada política | §4.2, §5 | Q12 a Q14 |
| 7 | [Formulário](#passo-7-lab-3-iii-o-formulário) | texto no estado, `SavedStateHandle`, `BigDecimal` | §4.3 | Q15 |
| 8 | [Estado que desce](#passo-8-lab-4-o-estado-também-desce) | fatias, lista instável, leitura adiada | §2.6 | Q16, Q17 |
| 9 | [Dispatcher num local](#passo-9-lab-5-i-o-dispatcher-num-compositionlocal) | a dependência invisível | §2.5 | Q18 |
| 10 | [O local certo e o placar](#passo-10-lab-5-ii-o-compositionlocal-certo-e-o-placar) | infraestrutura com padrão sensato | §2.5, §4.1 | Q19, Q20 |
| 11 | [O seu código](#passo-11-o-seu-código-com-testes-de-caracterização) | testes de caracterização, 4 defeitos | §8 | Q21 |
| 12 | [Regras no CI](#passo-12-regras-no-ci) | ViewModel só na borda, orçamento de callbacks | §7 | Q23 |
| 13 | [Bônus staff](#passo-13-bônus-nível-staff) | migração, idempotência, compose-rules | §7 | Q22, Q24 |

---

## Passo 0: Preparação

🎯 **Objetivo:** abrir o lab dentro do seu projeto, rodar, e saber onde cada coisa vai morar.

🛠️ **Faça**
1. Abra `AvoidingPropertyDilling` no Android Studio e espere o sync. Nada no seu `build.gradle.kts` mudou: o lab usa só as dependências que o projeto já tinha.
2. Rode o lab. O app passou a ter um segundo ícone, **Drilling Lab**, que só existe no build `debug` (vem de `app/src/debug/AndroidManifest.xml`). No Studio, em *Run/Debug Configurations → app → Launch*, escolha *Specified Activity* e `com.br.avoidingpropertydilling.labs.drillinglab.DrillingLabActivity`. Pelo terminal:
   ```bash
   ./gradlew :app:installDebug
   adb shell am start -n com.br.avoidingpropertydilling/.labs.drillinglab.DrillingLabActivity
   ```
   A Home lista os cinco labs. Cada um é um placeholder que diz em que passo nasce.
3. Rode os testes: `./gradlew :app:testDebugUnitTest`. São **29**: os 25 que o projeto já tinha e 4 de fumaça dos instrumentos.
4. Leia [`ARQUITETURA.md`](ARQUITETURA.md) e a teoria [§1](../../../../01_teoria.md#1-visão-geral-e-por-que-importa).

```
app/src/debug/
├── AndroidManifest.xml                     ✅ ícone "Drilling Lab" (só no debug)
└── java/…/labs/drillinglab/DrillingLabActivity.kt   ✅
app/src/main/java/…/labs/drillinglab/
├── core/
│   ├── analytics/Analytics.kt              ✅ interface + RecordingAnalytics (grava em lista observável)
│   ├── debug/RecompositionCounter.kt       ✅ conta composições
│   ├── exchange/{Order,FakeExchange}.kt    ✅ corretora falsa: guarda tudo o que CHEGOU, duplicatas incluídas
│   ├── legacy/LegacyTradingViewModel.kt    ✅ o ViewModel "legado" da fonte, um método por botão
│   ├── navigation/DrillingLabNavigation.kt ✅ Home + placeholders (cada passo troca um)
│   ├── terminal/TerminalLeaves.kt          ✅ as folhas: seletor de par, gráfico, comprar/vender, linha de ordem
│   ├── ui/{LabScaffold,LabPanels}.kt       ✅ moldura, chips, CounterBadge, MetricTile, LogPanel
│   └── messenger/                          passo 10
└── feature/
    ├── drilling/                           passos 1 e 2
    ├── holder/                             passos 3 e 4
    ├── funnel/                             passos 5 a 7
    ├── statedrill/                         passo 8
    └── ambient/                            passos 9 e 10
app/src/test/java/…/labs/drillinglab/
├── core/InstrumentsSmokeTest.kt            ✅ 4 testes
├── testing/{MainDispatcherRule,SignatureProbe}.kt   ✅
├── feature/…                               passos 1 a 11
├── scoreboard/                             passo 10
└── rules/                                  passo 12
app/src/test/resources/…/drillinglab/robolectric.properties   ✅ sdk=34, graphicsMode=NATIVE
```

- **Pronto (instrumentos):** contador de composições, sonda de assinaturas, corretora e analytics falsos, ViewModel legado, folhas do terminal, moldura e painéis, regra de dispatcher.
- **Você escreve (o assunto):** as cinco formas de levar ação e dado até as folhas, os testes que as medem e as regras de CI.

Dois instrumentos merecem leitura antes de começar, porque todos os números do lab saem deles:

**`RecompositionCounter`.** `counter.Track()` na primeira linha do composable medido incrementa um contador num `SideEffect`, que roda a cada composição que chega ao fim. O número aparece num `CounterBadge`, que é **outro** escopo: se o próprio composable medido lesse o contador, cada incremento o recomporia, num laço.

**`SignatureProbe`.** Lê o bytecode do arquivo (`pacote.ArquivoKt`) e conta, em cada composable, quantos parâmetros são lambdas comuns (callbacks), quantos são lambdas `@Composable` (slots: o compilador acrescenta um `Composer` ao tipo delas) e quantos são `ViewModel`. Transforma "a assinatura está poluída" num número que um teste confere.

✍️ **Exercício:** abra `core/debug/RecompositionCounter.kt`. Por que `Track()` precisa de `@NonRestartableComposable`? Dica: com strong skipping, uma função `@Composable` sem parâmetros instáveis pode ser pulada.

<details><summary>Solução</summary>

Sem a anotação, `Track()` é um composable reiniciável **sem parâmetros**, e um composable sem parâmetros é sempre pulável: os "parâmetros" nunca mudam. Quando o composable medido recompõe, a chamada a `Track()` seria pulada, o `SideEffect` não rodaria de novo e o contador ficaria parado em 1. Com `@NonRestartableComposable`, `Track()` deixa de ter escopo próprio e passa a fazer parte do escopo de quem a chama: roda sempre que ele roda. O teste `InstrumentsSmokeTest` confere exatamente isso.

</details>

☑️ **Checklist do passo 0**
- [ ] O projeto sincroniza e o ícone **Drilling Lab** abre a Home dos labs.
- [ ] `./gradlew :app:testDebugUnitTest`: **29** verdes.
- [ ] Li a ARQUITETURA, a teoria §1 e sei explicar por que `Track()` é `@NonRestartableComposable`.

---

## Passo 1: Lab 1 I, o terminal perfurado

🎯 **Objetivo:** montar a tela de negociação do jeito que a fonte chama de "ponto de partida": cada lambda atravessa quatro composables até a folha que a usa. Depois, medir isso e provocar o defeito típico.

📚 **Conceito:** quatro ações saem da tela (`onPairSelected`, `onPlaceOrder`, `onCancelOrder`, `onToggleChart`). As camadas do meio (`DrilledHeader`, `DrilledTradePanel`, `DrilledOrderBook`) não chamam nenhuma delas: só repassam. O guia oficial considera a perfuração **preferível** a embrulhar tudo numa classe, e isso vale enquanto ela não dói. Aqui ela começa a doer: callbacks do mesmo tipo e ação nova tocando várias assinaturas · Teoria [§2.1](../../../../01_teoria.md#21-o-que-é-perfuração-e-quando-ela-é-aceitável).

🛠️ **Implementação**

O ViewModel legado já está pronto em `core/legacy/LegacyTradingViewModel.kt`: um método público por botão, preço em `Double`, `tick()` para simular a cotação. Nos labs 1 e 2 ele é o "código que você não pode mudar".

`feature/drilling/presentation/component/DrilledTerminal.kt`:

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.drilling.presentation.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.br.avoidingpropertydilling.labs.drillinglab.core.exchange.Order
import com.br.avoidingpropertydilling.labs.drillinglab.core.legacy.LegacyTradingState
import com.br.avoidingpropertydilling.labs.drillinglab.core.terminal.ChartToggle
import com.br.avoidingpropertydilling.labs.drillinglab.core.terminal.OrderRow
import com.br.avoidingpropertydilling.labs.drillinglab.core.terminal.PairSelector
import com.br.avoidingpropertydilling.labs.drillinglab.core.terminal.QuickTradeButtons

/*
 * O "ponto de partida" da fonte: cada lambda atravessa as camadas até a folha que a usa.
 * Nenhum composable deste arquivo CHAMA um callback. Todos só repassam.
 */

@Composable
fun DrilledTerminal(
    state: LegacyTradingState,
    onPairSelected: (String) -> Unit,
    onPlaceOrder: (Double, Double, Boolean) -> Unit,
    onCancelOrder: (String) -> Unit,
    onToggleChart: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        DrilledHeader(state.pair, onPairSelected)
        ChartToggle(state.isCandlestick, onToggleChart)
        DrilledTradePanel(state.price, state.orders, onPlaceOrder, onCancelOrder)
    }
}

@Composable
fun DrilledHeader(pair: String, onPairSelected: (String) -> Unit) {
    Column {
        Text("Par: $pair")
        PairSelector(pair, onPairSelected)
    }
}

@Composable
fun DrilledTradePanel(
    price: Double,
    orders: List<Order>,
    onPlaceOrder: (Double, Double, Boolean) -> Unit,
    onCancelOrder: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Preço: $price")
        QuickTradeButtons(
            onBuy = { onPlaceOrder(1.5, price, true) },
            onSell = { onPlaceOrder(1.5, price, false) },
        )
        DrilledOrderBook(orders, onCancelOrder)
    }
}

@Composable
fun DrilledOrderBook(orders: List<Order>, onCancelOrder: (String) -> Unit) {
    Column {
        Text("Ordens: ${orders.size}")
        orders.forEach { order -> OrderRow(order, onCancel = { onCancelOrder(order.id) }) }
    }
}
```

A tela (`Route`) é a borda: só ela conhece o ViewModel. Note as referências de função (`viewModel::selectCryptoPair`): a tela só **liga** o que vem do ViewModel ao que o terminal pede.

`feature/drilling/presentation/screen/DrillingScreen.kt`:

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.drilling.presentation.screen

import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.br.avoidingpropertydilling.labs.drillinglab.core.exchange.FakeExchange
import com.br.avoidingpropertydilling.labs.drillinglab.core.legacy.LegacyTradingViewModel
import com.br.avoidingpropertydilling.labs.drillinglab.core.ui.LabScaffold
import com.br.avoidingpropertydilling.labs.drillinglab.feature.drilling.presentation.component.DrilledTerminal

@Composable
fun DrillingRoute(
    onBack: () -> Unit,
    viewModel: LegacyTradingViewModel = viewModel(key = "drilling") { LegacyTradingViewModel(FakeExchange()) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LabScaffold(title = "1. Perfuração × slot", onBack = onBack) {
        OutlinedButton(onClick = viewModel::tick) { Text("Tique de preço (+10)") }
        DrilledTerminal(
            state = state,
            onPairSelected = viewModel::selectCryptoPair,
            onPlaceOrder = viewModel::placeOrder,
            onCancelOrder = viewModel::cancelOrder,
            onToggleChart = viewModel::toggleChartType,
        )
    }
}
```

Troque o placeholder do lab 1 em `core/navigation/DrillingLabNavigation.kt`:

```kotlin
import com.br.avoidingpropertydilling.labs.drillinglab.feature.drilling.presentation.screen.DrillingRoute
// …
DrillingLab.DRILLING -> DrillingRoute(onBack = back)
```

O teste faz duas coisas. Toca em cada botão e confere que a ação certa chegou ao callback certo. Depois usa a `SignatureProbe` para transformar a perfuração em número: **8** callbacks em camadas que não os usam.

`feature/drilling/DrilledTerminalTest.kt` (teste):

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.drilling

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.br.avoidingpropertydilling.labs.drillinglab.core.exchange.Order
import com.br.avoidingpropertydilling.labs.drillinglab.core.legacy.LegacyTradingState
import com.br.avoidingpropertydilling.labs.drillinglab.feature.drilling.presentation.component.DrilledTerminal
import com.br.avoidingpropertydilling.labs.drillinglab.testing.SignatureProbe
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DrilledTerminalTest {

    @get:Rule
    val rule = createComposeRule()

    private val order = Order("ord-1", "BTC/USD", BigDecimal("1.5"), BigDecimal("45000"), isBuy = true)

    @Test
    fun `cada acao chega ao callback certo`() {
        val calls = mutableListOf<String>()
        rule.setContent {
            DrilledTerminal(
                state = LegacyTradingState(orders = listOf(order)),
                onPairSelected = { calls += "par $it" },
                onPlaceOrder = { amount, price, isBuy -> calls += "ordem $amount $price $isBuy" },
                onCancelOrder = { calls += "cancela $it" },
                onToggleChart = { calls += "velas $it" },
            )
        }
        listOf("pair_ETH/USD", "chart", "buy", "cancel_ord-1").forEach { rule.onNodeWithTag(it).performClick() }
        assertEquals(listOf("par ETH/USD", "velas false", "ordem 1.5 45000.0 true", "cancela ord-1"), calls)
    }

    @Test
    fun `oito callbacks atravessam camadas que nao os usam`() {
        val expected = mapOf(
            "DrilledTerminal" to 4,
            "DrilledHeader" to 1,
            "DrilledTradePanel" to 2,
            "DrilledOrderBook" to 1,
        )
        val actual = SignatureProbe.callbacks(FILE)
        assertEquals(expected, actual)
        assertEquals(8, actual.values.sum())
    }

    private companion object {
        const val FILE = "com.br.avoidingpropertydilling.labs.drillinglab.feature.drilling.presentation.component.DrilledTerminalKt"
    }
}
```

✅ **Como verificar**
- `./gradlew :app:testDebugUnitTest --tests '*DrilledTerminalTest*'`: 2 verdes (**31** no total).
- Na tela: troque o par, o gráfico, compre e cancele. "Tique de preço" sobe a cotação em 10.

💥 **Quebre de propósito**
1. Em `DrilledTerminal`, troque o último argumento de `DrilledTradePanel(state.price, state.orders, onPlaceOrder, onCancelOrder)` por `onPairSelected`. É o erro de um refactor apressado: os dois são `(String) -> Unit`.
2. Compila. Rode `--tests '*DrilledTerminalTest*'`.
3. Resultado real:
   ```text
   cada acao chega ao callback certo :: expected:<[par ETH/USD, velas false, ordem 1.5 45000.0 true, cancela ord-1]>
                                       but was:<[par ETH/USD, velas false, ordem 1.5 45000.0 true, par ord-1]>
   ```
   Cancelar a ordem `ord-1` "selecionou o par" `ord-1`.
4. Por que: o compilador só confere tipos, e quatro camadas de repasse multiplicam as chances de trocar dois callbacks iguais. Argumentos nomeados ajudam; eventos tipados (passo 5) eliminam. Desfaça.

✍️ **Exercício:** o produto pediu "editar ordem" em cada linha. Sem escrever, conte: quantas assinaturas e quantos arquivos mudam para levar `onEditOrder: (String) -> Unit` da tela até `OrderRow`?

<details><summary>Solução</summary>

Quatro assinaturas (`DrilledTerminal`, `DrilledTradePanel`, `DrilledOrderBook` e a própria `OrderRow`) e a chamada na tela: dois arquivos aqui, mas num app real cada camada costuma estar num arquivo, às vezes num módulo de outro time. Três das quatro mudanças são em composables que **não fazem nada** com a ação. No passo 12 uma regra de CI pega exatamente essa mudança (`DrilledTerminal` passaria a ter 5 callbacks).

</details>

🎤 **Pergunta de entrevista:** prop drilling é sempre ruim? → [Q2](../../../../02_perguntas_e_respostas.md#2-sênior-prop-drilling-é-sempre-ruim-o-que-o-google-recomenda).

☑️ **Checklist do passo 1**
- [ ] Criei `DrilledTerminal.kt`, `DrillingScreen.kt` e troquei o placeholder.
- [ ] `DrilledTerminalTest` verde (**31** no total).
- [ ] Fiz o 💥: a troca de callbacks compilou e o teste pegou.
- [ ] Sei responder [Q1](../../../../02_perguntas_e_respostas.md#1-sênior-o-que-é-prop-drilling-e-por-que-incomoda-no-compose) e [Q2](../../../../02_perguntas_e_respostas.md#2-sênior-prop-drilling-é-sempre-ruim-o-que-o-google-recomenda) em voz alta.

---

## Passo 2: Lab 1 II, slots

🎯 **Objetivo:** reescrever o terminal com slots, conferir que as molduras ficam sem callback, e medir um efeito que a fonte não menciona: o slot também impede a moldura de recompor quando o dado muda.

📚 **Conceito:** com slots, o dono monta a folha já ligada e a entrega pronta (`header = { PairSelector(state.pair, onPairSelected) }`). A moldura só posiciona. As lambdas não somem: continuam na assinatura de quem monta os slots. O slot elimina o **repasse**, não a ligação. E há um efeito de performance: a lambda `@Composable` que o dono passa fica guardada num objeto que permanece o mesmo entre recomposições, então a moldura é pulada · Teoria [§2.2](../../../../01_teoria.md#22-slots-descer-a-ui-pronta) e [§3.2](../../../../01_teoria.md#32-por-que-o-slot-não-recompõe-a-moldura).

🛠️ **Implementação**

`feature/drilling/presentation/component/SlottedTerminal.kt`:

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.drilling.presentation.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.br.avoidingpropertydilling.labs.drillinglab.core.legacy.LegacyTradingState
import com.br.avoidingpropertydilling.labs.drillinglab.core.terminal.ChartToggle
import com.br.avoidingpropertydilling.labs.drillinglab.core.terminal.OrderRow
import com.br.avoidingpropertydilling.labs.drillinglab.core.terminal.PairSelector
import com.br.avoidingpropertydilling.labs.drillinglab.core.terminal.QuickTradeButtons

/**
 * O dono das ações monta as folhas aqui, já ligadas, e entrega UI pronta às molduras.
 * As quatro lambdas continuam na assinatura DELE: o slot elimina o repasse, não a ligação.
 */
@Composable
fun SlottedTerminal(
    state: LegacyTradingState,
    onPairSelected: (String) -> Unit,
    onPlaceOrder: (Double, Double, Boolean) -> Unit,
    onCancelOrder: (String) -> Unit,
    onToggleChart: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    TerminalFrame(
        modifier = modifier,
        header = {
            Text("Par: ${state.pair}")
            PairSelector(state.pair, onPairSelected)
        },
        chart = { ChartToggle(state.isCandlestick, onToggleChart) },
        trade = {
            TradeFrame(
                entry = {
                    Text("Preço: ${state.price}")
                    QuickTradeButtons(
                        onBuy = { onPlaceOrder(1.5, state.price, true) },
                        onSell = { onPlaceOrder(1.5, state.price, false) },
                    )
                },
                book = {
                    Text("Ordens: ${state.orders.size}")
                    state.orders.forEach { order -> OrderRow(order, onCancel = { onCancelOrder(order.id) }) }
                },
            )
        },
    )
}

/** Só posiciona. Não conhece par, preço, ordem nem ação. */
@Composable
fun TerminalFrame(
    header: @Composable () -> Unit,
    chart: @Composable () -> Unit,
    trade: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column { header() }
        chart()
        trade()
    }
}

@Composable
fun TradeFrame(entry: @Composable () -> Unit, book: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        entry()
        Column { book() }
    }
}
```

O experimento isola a pergunta "quem recompõe quando o preço muda?". Três donos levam o mesmo preço à mesma folha, passando pela mesma moldura: por parâmetro, por um slot que captura o valor lido no dono, e por um slot que lê o `State` lá dentro.

`feature/drilling/presentation/component/DescentStage.kt`:

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.drilling.presentation.component

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import com.br.avoidingpropertydilling.labs.drillinglab.core.debug.RecompositionCounter

/** Três jeitos de um preço que muda sempre chegar a uma folha, com uma moldura no meio do caminho. */
enum class DescentMode(val label: String) {
    PARAMETER("Parâmetro"),
    SLOT_CAPTURES_VALUE("Slot captura o valor"),
    SLOT_READS_STATE("Slot lê o State"),
}

class DescentCounters {
    val owner = RecompositionCounter()
    val frame = RecompositionCounter()
    val leaf = RecompositionCounter()
}

@Composable
fun DescentStage(mode: DescentMode, price: State<Double>, counters: DescentCounters) {
    when (mode) {
        DescentMode.PARAMETER -> ParameterOwner(price, counters)
        DescentMode.SLOT_CAPTURES_VALUE -> CapturingOwner(price, counters)
        DescentMode.SLOT_READS_STATE -> ReadingOwner(price, counters)
    }
}

@Composable
private fun ParameterOwner(price: State<Double>, counters: DescentCounters) {
    counters.owner.Track()
    ParameterFrame(price.value, counters)
}

/** A moldura recebe um dado que não usa, só para entregá-lo à folha. */
@Composable
private fun ParameterFrame(price: Double, counters: DescentCounters) {
    counters.frame.Track()
    Column {
        Text("Cotação")
        PriceLeaf(price, counters)
    }
}

@Composable
private fun CapturingOwner(price: State<Double>, counters: DescentCounters) {
    counters.owner.Track()
    val value = price.value // leitura no dono
    SlotFrame(counters) { PriceLeaf(value, counters) }
}

@Composable
private fun ReadingOwner(price: State<Double>, counters: DescentCounters) {
    counters.owner.Track()
    SlotFrame(counters) { PriceLeaf(price.value, counters) } // leitura dentro do slot
}

@Composable
private fun SlotFrame(counters: DescentCounters, content: @Composable () -> Unit) {
    counters.frame.Track()
    Column {
        Text("Cotação")
        content()
    }
}

@Composable
private fun PriceLeaf(price: Double, counters: DescentCounters) {
    counters.leaf.Track()
    Text("US$ $price")
}
```

A tela ganha a escolha "Perfurado / Slots" e o experimento:

`feature/drilling/presentation/screen/DrillingScreen.kt`:

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.drilling.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.br.avoidingpropertydilling.labs.drillinglab.core.exchange.FakeExchange
import com.br.avoidingpropertydilling.labs.drillinglab.core.legacy.LegacyTradingViewModel
import com.br.avoidingpropertydilling.labs.drillinglab.core.ui.ChoiceRow
import com.br.avoidingpropertydilling.labs.drillinglab.core.ui.CounterBadge
import com.br.avoidingpropertydilling.labs.drillinglab.core.ui.LabScaffold
import com.br.avoidingpropertydilling.labs.drillinglab.feature.drilling.presentation.component.DescentCounters
import com.br.avoidingpropertydilling.labs.drillinglab.feature.drilling.presentation.component.DescentMode
import com.br.avoidingpropertydilling.labs.drillinglab.feature.drilling.presentation.component.DescentStage
import com.br.avoidingpropertydilling.labs.drillinglab.feature.drilling.presentation.component.DrilledTerminal
import com.br.avoidingpropertydilling.labs.drillinglab.feature.drilling.presentation.component.SlottedTerminal

@Composable
fun DrillingRoute(
    onBack: () -> Unit,
    viewModel: LegacyTradingViewModel = viewModel(key = "drilling") { LegacyTradingViewModel(FakeExchange()) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var useSlots by rememberSaveable { mutableStateOf(false) }
    LabScaffold(title = "1. Perfuração × slot", onBack = onBack) {
        ChoiceRow(
            title = "Como a ação desce",
            options = listOf(false, true),
            selected = useSlots,
            onSelect = { useSlots = it },
            label = { if (it) "Slots" else "Perfurado" },
        )
        OutlinedButton(onClick = viewModel::tick) { Text("Tique de preço (+10)") }
        if (useSlots) {
            SlottedTerminal(
                state = state,
                onPairSelected = viewModel::selectCryptoPair,
                onPlaceOrder = viewModel::placeOrder,
                onCancelOrder = viewModel::cancelOrder,
                onToggleChart = viewModel::toggleChartType,
            )
        } else {
            DrilledTerminal(
                state = state,
                onPairSelected = viewModel::selectCryptoPair,
                onPlaceOrder = viewModel::placeOrder,
                onCancelOrder = viewModel::cancelOrder,
                onToggleChart = viewModel::toggleChartType,
            )
        }
        HorizontalDivider()
        DescentExperiment()
    }
}

@Composable
private fun DescentExperiment() {
    var mode by rememberSaveable { mutableStateOf(DescentMode.PARAMETER) }
    val price = remember { mutableDoubleStateOf(45_000.0) }
    ChoiceRow("Como o dado desce", DescentMode.entries, mode, { mode = it }, label = { it.label })
    key(mode) {
        val counters = remember { DescentCounters() }
        OutlinedButton(onClick = { price.doubleValue += 10.0 }) { Text("Mudar a cotação") }
        DescentStage(mode, price, counters)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CounterBadge("dono", counters.owner)
            CounterBadge("moldura", counters.frame)
            CounterBadge("folha", counters.leaf)
        }
    }
}
```

`key(mode)` recria contadores e estado quando você troca o modo: cada medição começa do zero.

`feature/drilling/SlottedTerminalTest.kt` (teste):

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.drilling

import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.ui.test.junit4.createComposeRule
import com.br.avoidingpropertydilling.labs.drillinglab.feature.drilling.presentation.component.DescentCounters
import com.br.avoidingpropertydilling.labs.drillinglab.feature.drilling.presentation.component.DescentMode
import com.br.avoidingpropertydilling.labs.drillinglab.feature.drilling.presentation.component.DescentStage
import com.br.avoidingpropertydilling.labs.drillinglab.testing.SignatureProbe
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SlottedTerminalTest {

    @get:Rule
    val rule = createComposeRule()

    /** Muda o preço 10 vezes e devolve (dono, moldura, folha). Composição inicial incluída: 1 + 10. */
    private fun recompositions(mode: DescentMode): Triple<Int, Int, Int> {
        val price = mutableDoubleStateOf(45_000.0)
        val counters = DescentCounters()
        rule.setContent { DescentStage(mode, price, counters) }
        repeat(10) { rule.runOnIdle { price.doubleValue += 10.0 } }
        rule.waitForIdle()
        return Triple(counters.owner.count, counters.frame.count, counters.leaf.count)
    }

    @Test
    fun `as molduras nao tem nenhum callback`() {
        val expected = mapOf("SlottedTerminal" to 4, "TerminalFrame" to 0, "TradeFrame" to 0)
        assertEquals(expected, SignatureProbe.callbacks(FILE))
    }

    @Test
    fun `parametro - a moldura recompoe por um dado que nao usa`() {
        assertEquals(Triple(11, 11, 11), recompositions(DescentMode.PARAMETER))
    }

    @Test
    fun `slot que captura o valor - a moldura nao recompoe`() {
        assertEquals(Triple(11, 1, 11), recompositions(DescentMode.SLOT_CAPTURES_VALUE))
    }

    @Test
    fun `slot que le o State - so a folha recompoe`() {
        assertEquals(Triple(1, 1, 11), recompositions(DescentMode.SLOT_READS_STATE))
    }

    private companion object {
        const val FILE = "com.br.avoidingpropertydilling.labs.drillinglab.feature.drilling.presentation.component.SlottedTerminalKt"
    }
}
```

✅ **Como verificar**
- `--tests '*SlottedTerminalTest*'`: 4 verdes (**35** no total).

| Como o preço desce | dono / moldura / folha (10 mudanças) |
|---|---|
| parâmetro | 11 / 11 / 11 |
| slot que captura o valor | 11 / **1** / 11 |
| slot que lê o `State` | **1** / **1** / 11 |

- 🔬 No emulador, 10 toques em "Mudar a cotação": parâmetro, moldura 8 e folha 8; slot que captura, moldura **1** e folha 10; slot que lê, moldura **1** e folha 8.

💥 **Quebre de propósito**
1. Em `DescentStage.kt`, troque `private fun SlotFrame(` por `private inline fun SlotFrame(`.
2. Rode `--tests '*SlottedTerminalTest*'`.
3. Resultado real:
   ```text
   slot que captura o valor - a moldura nao recompoe :: expected:<(11, 1, 11)> but was:<(11, 11, 11)>
   slot que le o State - so a folha recompoe       :: expected:<(1, 1, 11)> but was:<(11, 11, 11)>
   ```
4. Por que: uma função `inline` não tem escopo de recomposição próprio; o corpo dela é colado em quem a chama. É o caso de `Column`, `Row` e `Box`. O ganho do slot depende de a moldura ser um composable de verdade. Desfaça.

🎤 **Pergunta de entrevista:** um slot captura um valor que muda. A moldura recompõe? → [Q4](../../../../02_perguntas_e_respostas.md#4-sênior-um-slot-captura-um-valor-que-muda-a-moldura-recompõe).

> **Depois deste lab:** a moldura com slots aceita qualquer composable, até um `Slider` no lugar do seletor de par. O [Typed Slots Lab](../../../../../slots_type_safe/typed-slots-lab/GUIA.md#passo-1--o-slot-aberto-e-o-intruso) parte deste mesmo terminal, fecha os slots com tipos e mede o que isso custa em recomposição.

☑️ **Checklist do passo 2**
- [ ] Criei `SlottedTerminal.kt`, `DescentStage.kt` e atualizei `DrillingScreen.kt`.
- [ ] `SlottedTerminalTest` verde (**35** no total); as molduras têm 0 callbacks.
- [ ] Vi na tela os três modos e a moldura parada em 1 nos dois slots.
- [ ] Fiz o 💥 do `inline` e sei explicar por que a moldura voltou a 11.

---

## Passo 3: Lab 2 I, `@Stable` não é `remember`

🎯 **Objetivo:** testar a frase da fonte "`@Stable` garante que o Compose não fará recomposições desnecessárias" e descobrir o que realmente evita a recomposição de quem recebe um Action Holder.

📚 **Conceito:** com strong skipping (padrão desde o Kotlin 2.0.20), parâmetro estável se compara por `equals` e instável por `===`. Um `object : Actions { }` criado a cada recomposição é uma instância nova, e o `equals` dele é o de identidade. Anotar a interface com `@Stable` troca `===` por `equals`, que dá falso do mesmo jeito. O que resolve é **a mesma instância** (`remember`) ou um `equals` por conteúdo (`data class`) · Teoria [§3.1](../../../../01_teoria.md#31-como-o-compose-decide-pular).

🛠️ **Implementação**

O mesmo contrato três vezes: sem anotação, com `@Stable` e como `data class` de lambdas. O dono lê `ownerTicks` (como uma tela que mostra a cotação), então recompõe e executa de novo a linha que cria o holder.

`feature/holder/presentation/component/HolderStage.kt`:

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.holder.presentation.component

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import com.br.avoidingpropertydilling.labs.drillinglab.core.debug.RecompositionCounter

/** O mesmo contrato três vezes: sem anotação, com @Stable (como a fonte) e como data class de lambdas. */
interface PlainActions {
    fun onBuy()
}

@Stable
interface StableActions {
    fun onBuy()
}

data class LambdaActions(val onBuy: () -> Unit)

enum class HolderMode(val label: String) {
    OBJECT("object"),
    OBJECT_STABLE("object + @Stable"),
    OBJECT_REMEMBER("object + remember"),
    OBJECT_STABLE_REMEMBER("object + @Stable + remember"),
    DATA_CLASS("data class de lambdas"),
}

/**
 * O dono lê [ownerTicks] (como uma tela que mostra a cotação), então recompõe a cada tique e
 * executa de novo a linha que cria o holder. A folha só mostra um botão: não precisaria recompor.
 */
@Composable
fun HolderStage(mode: HolderMode, ownerTicks: Int, onBuy: () -> Unit, leaf: RecompositionCounter) {
    Column {
        Text("Dono recomposto $ownerTicks vezes")
        when (mode) {
            HolderMode.OBJECT -> PlainLeaf(plainActions(onBuy), leaf)
            HolderMode.OBJECT_STABLE -> StableLeaf(stableActions(onBuy), leaf)
            HolderMode.OBJECT_REMEMBER -> PlainLeaf(remember(onBuy) { plainActions(onBuy) }, leaf)
            HolderMode.OBJECT_STABLE_REMEMBER -> StableLeaf(remember(onBuy) { stableActions(onBuy) }, leaf)
            HolderMode.DATA_CLASS -> LambdaLeaf(LambdaActions(onBuy = onBuy), leaf)
        }
    }
}

private fun plainActions(buy: () -> Unit) = object : PlainActions {
    override fun onBuy() = buy()
}

private fun stableActions(buy: () -> Unit) = object : StableActions {
    override fun onBuy() = buy()
}

@Composable
private fun PlainLeaf(actions: PlainActions, counter: RecompositionCounter) {
    counter.Track()
    Button(onClick = actions::onBuy) { Text("Comprar") }
}

@Composable
private fun StableLeaf(actions: StableActions, counter: RecompositionCounter) {
    counter.Track()
    Button(onClick = actions::onBuy) { Text("Comprar") }
}

@Composable
private fun LambdaLeaf(actions: LambdaActions, counter: RecompositionCounter) {
    counter.Track()
    Button(onClick = actions.onBuy) { Text("Comprar") }
}
```

`feature/holder/presentation/screen/HolderScreen.kt`:

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.holder.presentation.screen

import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.br.avoidingpropertydilling.labs.drillinglab.core.debug.RecompositionCounter
import com.br.avoidingpropertydilling.labs.drillinglab.core.ui.ChoiceRow
import com.br.avoidingpropertydilling.labs.drillinglab.core.ui.CounterBadge
import com.br.avoidingpropertydilling.labs.drillinglab.core.ui.LabScaffold
import com.br.avoidingpropertydilling.labs.drillinglab.feature.holder.presentation.component.HolderMode
import com.br.avoidingpropertydilling.labs.drillinglab.feature.holder.presentation.component.HolderStage

@Composable
fun HolderRoute(onBack: () -> Unit) {
    LabScaffold(title = "2. Action Holder", onBack = onBack) {
        StabilityExperiment()
    }
}

@Composable
private fun StabilityExperiment() {
    var mode by rememberSaveable { mutableStateOf(HolderMode.OBJECT_STABLE) }
    ChoiceRow("Como o holder nasce", HolderMode.entries, mode, { mode = it }, label = { it.label })
    key(mode) {
        var ticks by remember { mutableIntStateOf(0) }
        val leaf = remember { RecompositionCounter() }
        OutlinedButton(onClick = { ticks++ }) { Text("Recompor o dono") }
        HolderStage(mode, ticks, onBuy = {}, leaf)
        CounterBadge("folha", leaf)
    }
}
```

Troque o placeholder do lab 2:

```kotlin
import com.br.avoidingpropertydilling.labs.drillinglab.feature.holder.presentation.screen.HolderRoute
// …
DrillingLab.HOLDER -> HolderRoute(onBack = back)
```

`feature/holder/HolderStabilityTest.kt` (teste):

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.holder

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import com.br.avoidingpropertydilling.labs.drillinglab.core.debug.RecompositionCounter
import com.br.avoidingpropertydilling.labs.drillinglab.feature.holder.presentation.component.HolderMode
import com.br.avoidingpropertydilling.labs.drillinglab.feature.holder.presentation.component.HolderStage
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** O dono recompõe 10 vezes. Quantas vezes a folha, que não mudou, foi composta? (1 = só a inicial) */
@RunWith(RobolectricTestRunner::class)
class HolderStabilityTest {

    @get:Rule
    val rule = createComposeRule()

    private fun leafCompositions(mode: HolderMode): Int {
        var ticks by mutableIntStateOf(0)
        val leaf = RecompositionCounter()
        val buy = {}
        rule.setContent { HolderStage(mode, ticks, buy, leaf) }
        repeat(10) { rule.runOnIdle { ticks++ } }
        rule.waitForIdle()
        return leaf.count
    }

    @Test
    fun `object novo a cada recomposicao recompoe a folha`() =
        assertEquals(11, leafCompositions(HolderMode.OBJECT))

    @Test
    fun `@Stable sem remember nao evita nada`() =
        assertEquals(11, leafCompositions(HolderMode.OBJECT_STABLE))

    @Test
    fun `remember sem @Stable ja basta`() =
        assertEquals(1, leafCompositions(HolderMode.OBJECT_REMEMBER))

    @Test
    fun `@Stable com remember da o mesmo resultado`() =
        assertEquals(1, leafCompositions(HolderMode.OBJECT_STABLE_REMEMBER))

    @Test
    fun `data class de lambdas dispensa remember`() =
        assertEquals(1, leafCompositions(HolderMode.DATA_CLASS))
}
```

✅ **Como verificar**
- `--tests '*HolderStabilityTest*'`: 5 verdes (**40** no total).

| Holder | Folha composta (dono recompôs 10×) |
|---|---|
| `object` | 11 |
| `object` + `@Stable` (como na fonte) | 11 |
| `object` + `remember` | **1** |
| `object` + `@Stable` + `remember` | **1** |
| `data class` de lambdas, sem `remember` | **1** |

- 🔬 No emulador, 10 toques em "Recompor o dono": `object` 9, `object + @Stable` 8, `object + remember` **1**, `data class` **1**.

💥 **Quebre de propósito**
1. Em `HolderStage`, troque `LambdaActions(onBuy = onBuy)` por `LambdaActions(onBuy = { if (ownerTicks >= 0) onBuy() })`. A condição é sempre verdadeira; o que importa é que a lambda agora **captura** `ownerTicks`.
2. Rode `--tests '*HolderStabilityTest*'`.
3. Resultado real:
   ```text
   data class de lambdas dispensa remember :: expected:<1> but was:<11>
   ```
4. Por que: o compilador lembra a lambda com as capturas como chave. `ownerTicks` muda a cada tique, então a lambda é outra, o `equals` da `data class` dá falso, e a folha recompõe. A `data class` só "dispensa `remember`" enquanto as lambdas dentro dela não capturam nada que muda. Desfaça.

✍️ **Exercício:** sem rodar, diga quanto daria `OBJECT_STABLE_REMEMBER` se a interface fosse **instável** e a instância fosse a mesma. E se fosse `@Stable` mas o `remember` tivesse a chave errada, `remember(ownerTicks)`?

<details><summary>Solução</summary>

Instável e mesma instância: **1**. `===` entre a mesma instância é verdadeiro; é o caso `OBJECT_REMEMBER`. `@Stable` com `remember(ownerTicks)`: **11**. A chave muda a cada tique, o bloco roda de novo e devolve outro `object`, e `equals` de identidade dá falso. A anotação não muda nada nos dois casos: quem decide é a identidade.

</details>

🎤 **Pergunta de entrevista:** `@Stable` numa interface de ações evita recomposição? → [Q5](../../../../02_perguntas_e_respostas.md#5-sênior-stable-numa-interface-de-ações-evita-recomposição).

☑️ **Checklist do passo 3**
- [ ] Criei `HolderStage.kt`, `HolderScreen.kt` e troquei o placeholder.
- [ ] `HolderStabilityTest` verde (**40** no total).
- [ ] Vi na tela o `@Stable` sem `remember` subir junto com o dono.
- [ ] Fiz o 💥 da captura e sei responder [Q5](../../../../02_perguntas_e_respostas.md#5-sênior-stable-numa-interface-de-ações-evita-recomposição) e [Q6](../../../../02_perguntas_e_respostas.md#6-sênior-data-class-de-lambdas-ou-object-de-uma-interface).

---

## Passo 4: Lab 2 II, o holder fatiado e o preço velho

🎯 **Objetivo:** resolver o exercício da fonte (encapsular as ações sem tocar no ViewModel legado), aplicar a sugestão que ela deixou sem código (segregar a interface) e reproduzir o bug mais caro do lab: a compra pelo preço de minutos atrás.

📚 **Conceito:** o holder da fonte é `remember(viewModel) { object : TradingActions { … placeOrder(amount, price, …) } }`. O bloco do `remember` roda **uma vez**, e o `price` que ele guardou é o da primeira composição. Há três saídas: pôr o preço na chave (correto, mas o holder muda a cada cotação e os botões recompõem), ler o preço por `rememberUpdatedState` (correto e estável), ou não capturar nada: o ViewModel já sabe o preço (passo 7) · Teoria [§2.4](../../../../01_teoria.md#24-action-holder) e [§3.5](../../../../01_teoria.md#35-remember-e-o-valor-capturado).

🛠️ **Implementação**

Uma interface por região da tela, e a soma só no topo. Cada composable recebe a fatia que usa: o livro de ordens não consegue comprar.

`feature/holder/presentation/action/TradingActions.kt`:

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.holder.presentation.action

/*
 * Segregação de interfaces: cada região da tela conhece só o que pode disparar.
 * TradingActions é a soma, e só o topo da tela a vê inteira.
 */

interface PairActions {
    fun onPairSelected(pair: String)
}

interface ChartActions {
    fun onToggleChart(isCandlestick: Boolean)
}

interface OrderEntryActions {
    fun onBuyNow(amount: Double)
    fun onSellNow(amount: Double)
}

interface OrderBookActions {
    fun onCancelOrder(orderId: String)
}

interface TradePanelActions : OrderEntryActions, OrderBookActions

interface TradingActions : PairActions, ChartActions, TradePanelActions

/** Para @Preview e para testes que não olham as ações. */
object NoOpTradingActions : TradingActions {
    override fun onPairSelected(pair: String) = Unit
    override fun onToggleChart(isCandlestick: Boolean) = Unit
    override fun onBuyNow(amount: Double) = Unit
    override fun onSellNow(amount: Double) = Unit
    override fun onCancelOrder(orderId: String) = Unit
}
```

O adaptador mora numa função `remember…`, e não na tela. As três formas de enxergar o preço ficam lado a lado para o experimento.

`feature/holder/presentation/action/RememberTradingActions.kt`:

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.holder.presentation.action

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.br.avoidingpropertydilling.labs.drillinglab.core.legacy.LegacyTradingViewModel

/** Como o holder enxerga o preço, que muda o tempo todo e não é chave do ViewModel. */
enum class PriceCapture(val label: String) {
    /** `remember(viewModel)`, como na fonte: guarda o preço da PRIMEIRA composição. */
    FIRST_COMPOSITION("remember(viewModel)"),

    /** Correto, mas o holder é outro a cada preço. */
    KEYED("remember(viewModel, price)"),

    /** Correto, e o holder é sempre o mesmo. */
    UPDATED_STATE("rememberUpdatedState"),
}

@Composable
fun rememberTradingActions(
    viewModel: LegacyTradingViewModel,
    price: Double,
    capture: PriceCapture,
): TradingActions {
    val latestPrice by rememberUpdatedState(price)
    return when (capture) {
        PriceCapture.FIRST_COMPOSITION -> remember(viewModel) { LegacyTradingActions(viewModel) { price } }
        PriceCapture.KEYED -> remember(viewModel, price) { LegacyTradingActions(viewModel) { price } }
        PriceCapture.UPDATED_STATE -> remember(viewModel) { LegacyTradingActions(viewModel) { latestPrice } }
    }
}

/** Adapta os métodos soltos do ViewModel legado, sem tocar nele. */
private class LegacyTradingActions(
    private val viewModel: LegacyTradingViewModel,
    private val price: () -> Double,
) : TradingActions {
    override fun onPairSelected(pair: String) = viewModel.selectCryptoPair(pair)
    override fun onToggleChart(isCandlestick: Boolean) = viewModel.toggleChartType(isCandlestick)
    override fun onBuyNow(amount: Double) = viewModel.placeOrder(amount, price(), isBuy = true)
    override fun onSellNow(amount: Double) = viewModel.placeOrder(amount, price(), isBuy = false)
    override fun onCancelOrder(orderId: String) = viewModel.cancelOrder(orderId)
}
```

O terminal recebe o holder e passa adiante **fatias**. As folhas continuam recebendo lambdas simples (`actions::onPairSelected`): nem sabem que existe um holder.

`feature/holder/presentation/component/HolderTerminal.kt`:

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.holder.presentation.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.br.avoidingpropertydilling.labs.drillinglab.core.debug.RecompositionCounter
import com.br.avoidingpropertydilling.labs.drillinglab.core.exchange.Order
import com.br.avoidingpropertydilling.labs.drillinglab.core.legacy.LegacyTradingState
import com.br.avoidingpropertydilling.labs.drillinglab.core.terminal.ChartToggle
import com.br.avoidingpropertydilling.labs.drillinglab.core.terminal.OrderRow
import com.br.avoidingpropertydilling.labs.drillinglab.core.terminal.PairSelector
import com.br.avoidingpropertydilling.labs.drillinglab.core.terminal.QuickTradeButtons
import com.br.avoidingpropertydilling.labs.drillinglab.feature.holder.presentation.action.NoOpTradingActions
import com.br.avoidingpropertydilling.labs.drillinglab.feature.holder.presentation.action.OrderBookActions
import com.br.avoidingpropertydilling.labs.drillinglab.feature.holder.presentation.action.OrderEntryActions
import com.br.avoidingpropertydilling.labs.drillinglab.feature.holder.presentation.action.TradePanelActions
import com.br.avoidingpropertydilling.labs.drillinglab.feature.holder.presentation.action.TradingActions

@Composable
fun HolderTerminal(
    state: LegacyTradingState,
    actions: TradingActions,
    entryCounter: RecompositionCounter,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Par: ${state.pair}")
        // Referência de função: a folha nem sabe que existe um holder.
        PairSelector(state.pair, actions::onPairSelected)
        ChartToggle(state.isCandlestick, actions::onToggleChart)
        Text("Preço: ${state.price}")
        HolderTradePanel(state.orders, actions, entryCounter)
    }
}

@Composable
fun HolderTradePanel(orders: List<Order>, actions: TradePanelActions, entryCounter: RecompositionCounter) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HolderOrderEntry(actions, entryCounter)
        HolderOrderBook(orders, actions)
    }
}

@Composable
fun HolderOrderEntry(actions: OrderEntryActions, counter: RecompositionCounter) {
    counter.Track()
    QuickTradeButtons(onBuy = { actions.onBuyNow(1.5) }, onSell = { actions.onSellNow(1.5) })
}

@Composable
fun HolderOrderBook(orders: List<Order>, actions: OrderBookActions) {
    Column {
        Text("Ordens: ${orders.size}")
        orders.forEach { order -> OrderRow(order, onCancel = { actions.onCancelOrder(order.id) }) }
    }
}

@Preview(showBackground = true)
@Composable
private fun HolderTerminalPreview() {
    HolderTerminal(LegacyTradingState(), NoOpTradingActions, RecompositionCounter())
}
```

`feature/holder/presentation/screen/HolderScreen.kt`:

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.holder.presentation.screen

import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.br.avoidingpropertydilling.labs.drillinglab.core.debug.RecompositionCounter
import com.br.avoidingpropertydilling.labs.drillinglab.core.exchange.FakeExchange
import com.br.avoidingpropertydilling.labs.drillinglab.core.legacy.LegacyTradingViewModel
import com.br.avoidingpropertydilling.labs.drillinglab.core.ui.ChoiceRow
import com.br.avoidingpropertydilling.labs.drillinglab.core.ui.CounterBadge
import com.br.avoidingpropertydilling.labs.drillinglab.core.ui.LabScaffold
import com.br.avoidingpropertydilling.labs.drillinglab.feature.holder.presentation.action.PriceCapture
import com.br.avoidingpropertydilling.labs.drillinglab.feature.holder.presentation.action.rememberTradingActions
import com.br.avoidingpropertydilling.labs.drillinglab.feature.holder.presentation.component.HolderMode
import com.br.avoidingpropertydilling.labs.drillinglab.feature.holder.presentation.component.HolderStage
import com.br.avoidingpropertydilling.labs.drillinglab.feature.holder.presentation.component.HolderTerminal

@Composable
fun HolderRoute(
    onBack: () -> Unit,
    viewModel: LegacyTradingViewModel = viewModel(key = "holder") { LegacyTradingViewModel(FakeExchange()) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var capture by rememberSaveable { mutableStateOf(PriceCapture.FIRST_COMPOSITION) }
    LabScaffold(title = "2. Action Holder", onBack = onBack) {
        StabilityExperiment()
        HorizontalDivider()
        ChoiceRow("Como o holder lê o preço", PriceCapture.entries, capture, { capture = it }, label = { it.label })
        OutlinedButton(onClick = viewModel::tick) { Text("Tique de preço (+10)") }
        key(capture) {
            val entry = remember { RecompositionCounter() }
            HolderTerminal(state, rememberTradingActions(viewModel, state.price, capture), entry)
            CounterBadge("botões", entry)
        }
    }
}

@Composable
private fun StabilityExperiment() {
    var mode by rememberSaveable { mutableStateOf(HolderMode.OBJECT_STABLE) }
    ChoiceRow("Como o holder nasce", HolderMode.entries, mode, { mode = it }, label = { it.label })
    key(mode) {
        var ticks by remember { mutableIntStateOf(0) }
        val leaf = remember { RecompositionCounter() }
        OutlinedButton(onClick = { ticks++ }) { Text("Recompor o dono") }
        HolderStage(mode, ticks, onBuy = {}, leaf)
        CounterBadge("folha", leaf)
    }
}
```

O teste sobe o preço 10 vezes (de 45000 para 45100) e **só então** compra. Com o preço fixo, o bug passaria.

`feature/holder/TradingActionsTest.kt` (teste):

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.holder

import androidx.compose.runtime.getValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.br.avoidingpropertydilling.labs.drillinglab.core.debug.RecompositionCounter
import com.br.avoidingpropertydilling.labs.drillinglab.core.exchange.FakeExchange
import com.br.avoidingpropertydilling.labs.drillinglab.core.legacy.LegacyTradingViewModel
import com.br.avoidingpropertydilling.labs.drillinglab.feature.holder.presentation.action.PriceCapture
import com.br.avoidingpropertydilling.labs.drillinglab.feature.holder.presentation.action.rememberTradingActions
import com.br.avoidingpropertydilling.labs.drillinglab.feature.holder.presentation.component.HolderTerminal
import com.br.avoidingpropertydilling.labs.drillinglab.testing.SignatureProbe
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** O preço sobe de 45000 para 45100 em 10 tiques. Só depois o usuário toca em Comprar. */
@RunWith(RobolectricTestRunner::class)
class TradingActionsTest {

    @get:Rule
    val rule = createComposeRule()

    private val exchange = FakeExchange()
    private val viewModel = LegacyTradingViewModel(exchange)
    private val entry = RecompositionCounter()

    private fun buyAfterTenTicks(capture: PriceCapture): Pair<String, Int> {
        rule.setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            HolderTerminal(state, rememberTradingActions(viewModel, state.price, capture), entry)
        }
        repeat(10) { rule.runOnIdle { viewModel.tick() } }
        rule.onNodeWithTag("buy").performClick()
        rule.waitForIdle()
        return exchange.placed.single().price.toPlainString() to entry.count
    }

    @Test
    fun `remember so com o ViewModel compra pelo preco velho`() =
        assertEquals("45000.0" to 1, buyAfterTenTicks(PriceCapture.FIRST_COMPOSITION))

    @Test
    fun `preco como chave acerta o preco e recompoe os botoes`() =
        assertEquals("45100.0" to 11, buyAfterTenTicks(PriceCapture.KEYED))

    @Test
    fun `rememberUpdatedState acerta o preco sem recompor os botoes`() =
        assertEquals("45100.0" to 1, buyAfterTenTicks(PriceCapture.UPDATED_STATE))

    @Test
    fun `nenhuma camada do holder tem callback na assinatura`() {
        val file = "com.br.avoidingpropertydilling.labs.drillinglab.feature.holder.presentation.component.HolderTerminalKt"
        assertEquals(setOf(0), SignatureProbe.callbacks(file).values.toSet())
    }
}
```

✅ **Como verificar**
- `--tests '*TradingActionsTest*'`: 4 verdes (**44** no total).

| Como o holder lê o preço | Preço da ordem | Botões recompostos (10 tiques) |
|---|---|---|
| `remember(viewModel)` (fonte) | 45000.0 ❌ | 1 |
| `remember(viewModel, price)` | 45100.0 | 11 |
| `rememberUpdatedState` | 45100.0 | **1** |

- 🔬 No emulador, com `remember(viewModel)`: 10 tiques, a tela mostra `Preço: 45100.0`, e a ordem criada é `Compra 1.5 BTC/USD @ 45000.0`.

💥 **Quebre de propósito**
1. Em `rememberTradingActions`, no ramo `UPDATED_STATE`, troque `{ latestPrice }` por `{ price }`.
2. Rode `--tests '*TradingActionsTest*'`.
3. Resultado real:
   ```text
   rememberUpdatedState acerta o preco sem recompor os botoes :: expected:<(45100.0, 1)> but was:<(45000.0, 1)>
   ```
4. Por que: `rememberUpdatedState` só ajuda se a lambda lê **o `State`** que ele devolve. `{ price }` captura o parâmetro da primeira composição, exatamente como na fonte. O nome da variável é a única diferença entre o certo e o errado, o que é um bom motivo para não capturar preço nenhum. Desfaça.

✍️ **Exercício:** se você **pudesse** mudar o ViewModel, qual seria o holder mais simples? Escreva a assinatura.

<details><summary>Solução</summary>

O próprio ViewModel implementa a interface: `class LegacyTradingViewModel(…) : ViewModel(), TradingActions`. A tela passa `viewModel` como `TradingActions` (o tipo da assinatura continua sendo a interface, então a regra do passo 12 não reclama, porque o parâmetro não é declarado como `ViewModel`). Não há objeto para lembrar, nem preço para capturar: `onBuyNow(amount)` lê o preço do próprio estado. O custo é acoplar o contrato da UI à classe do ViewModel; numa migração, é o passo anterior ao funil.

</details>

🎤 **Pergunta de entrevista:** a compra foi enviada com um preço de minutos atrás. Como investiga? → [Q7](../../../../02_perguntas_e_respostas.md#7-staff-a-compra-foi-enviada-com-um-preço-de-minutos-atrás-como-investiga).

☑️ **Checklist do passo 4**
- [ ] Criei `TradingActions.kt`, `RememberTradingActions.kt`, `HolderTerminal.kt` e atualizei `HolderScreen.kt`.
- [ ] `TradingActionsTest` verde (**44** no total).
- [ ] Vi a ordem sair a 45000.0 com a tela em 45100.0.
- [ ] Fiz o 💥 e sei responder [Q7](../../../../02_perguntas_e_respostas.md#7-staff-a-compra-foi-enviada-com-um-preço-de-minutos-atrás-como-investiga) e [Q8](../../../../02_perguntas_e_respostas.md#8-sênior-como-aplicar-segregação-de-interfaces-ao-action-holder).

---

## Passo 5: Lab 3 I, o funil tipado por região

🎯 **Objetivo:** reescrever a tela com um funil de eventos (`sealed interface` + um `onEvent`), corrigindo o defeito que a fonte deixa passar: folhas que recebem `(TradingEvent) -> Unit` podem emitir **qualquer** evento.

📚 **Conceito:** os eventos seguem as regiões da tela (`PairEvent`, `ChartEvent`, `TradePanelEvent` com `OrderEntryEvent` e `OrderBookEvent`). Cada composable pede o tipo da sua região. A tela passa um só `(TradingEvent) -> Unit`, e ele é aceito onde se pede `(OrderBookEvent) -> Unit` porque o parâmetro de uma função é contravariante: quem trata **todos** os eventos trata também os do livro. Não há adaptador nem custo · Teoria [§2.3](../../../../01_teoria.md#23-funil-de-eventos) e [§3.4](../../../../01_teoria.md#34-contravariância-um-funil-vários-tipos).

🛠️ **Implementação**

Nesta versão o evento de compra ainda leva quantidade e preço, como na fonte. O passo 7 corrige isso.

`feature/funnel/presentation/event/TradingEvent.kt`:

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event

/**
 * Tudo o que o usuário pode fazer na tela. Os subtipos seguem as REGIÕES da tela, para que cada
 * composable declare só o que pode emitir (veja FunnelTerminal).
 */
sealed interface TradingEvent

sealed interface PairEvent : TradingEvent {
    data class Selected(val pair: String) : PairEvent
}

sealed interface ChartEvent : TradingEvent {
    data class Toggled(val isCandlestick: Boolean) : ChartEvent
}

/** O painel de negociação contém o formulário e o livro: emite os eventos dos dois. */
sealed interface TradePanelEvent : TradingEvent

sealed interface OrderEntryEvent : TradePanelEvent {
    data class PlaceOrder(val amount: Double, val price: Double, val isBuy: Boolean) : OrderEntryEvent
}

sealed interface OrderBookEvent : TradePanelEvent {
    data class CancelClicked(val orderId: String) : OrderBookEvent
}
```

`feature/funnel/presentation/state/TradingUiState.kt`:

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.state

import com.br.avoidingpropertydilling.labs.drillinglab.core.exchange.Order

data class TradingUiState(
    val pair: String = "BTC/USD",
    val price: Double = 45_000.0,
    val isCandlestick: Boolean = true,
    val orders: List<Order> = emptyList(),
)
```

O `when` é exaustivo: evento novo sem tratamento não compila.

`feature/funnel/presentation/viewmodel/TradingViewModel.kt`:

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.br.avoidingpropertydilling.labs.drillinglab.core.exchange.FakeExchange
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event.ChartEvent
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event.OrderBookEvent
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event.OrderEntryEvent
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event.PairEvent
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event.TradingEvent
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.state.TradingUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class TradingViewModel(private val exchange: FakeExchange) : ViewModel() {
    private val _state = MutableStateFlow(TradingUiState())
    val state: StateFlow<TradingUiState> = _state.asStateFlow()

    /** Única porta de entrada da UI. O `when` é exaustivo: evento novo sem tratamento não compila. */
    fun onEvent(event: TradingEvent) {
        when (event) {
            is PairEvent.Selected -> _state.update { it.copy(pair = event.pair) }
            is ChartEvent.Toggled -> _state.update { it.copy(isCandlestick = event.isCandlestick) }
            is OrderEntryEvent.PlaceOrder -> placeOrder(event)
            is OrderBookEvent.CancelClicked -> cancelOrder(event.orderId)
        }
    }

    private fun placeOrder(event: OrderEntryEvent.PlaceOrder) {
        val pair = _state.value.pair
        viewModelScope.launch {
            val order =
                exchange.place(pair, event.amount.toBigDecimal(), event.price.toBigDecimal(), event.isBuy)
            _state.update { it.copy(orders = it.orders + order) }
        }
    }

    private fun cancelOrder(orderId: String) =
        _state.update { s -> s.copy(orders = s.orders.filterNot { it.id == orderId }) }
}
```

O formulário da fonte, copiado como está (quantidade em `Double`, num `remember`, começando em 0.0). Ele entra agora para a tela funcionar; o passo 7 mede os defeitos dele e o substitui.

`feature/funnel/presentation/component/SourceOrderForm.kt`:

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.component

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.br.avoidingpropertydilling.labs.drillinglab.core.terminal.QuickTradeButtons

/** O formulário da fonte: quantidade em Double, num `remember`, começando em 0.0. */
@Composable
fun SourceOrderForm(price: Double, onPlace: (amount: Double, price: Double, isBuy: Boolean) -> Unit) {
    var amount by remember { mutableDoubleStateOf(0.0) }
    Column {
        OutlinedTextField(
            value = amount.toString(),
            onValueChange = { amount = it.toDoubleOrNull() ?: 0.0 },
            label = { Text("Quantidade") },
            modifier = Modifier.testTag("amount"),
        )
        QuickTradeButtons(
            onBuy = { onPlace(amount, price, true) },
            onSell = { onPlace(amount, price, false) },
        )
    }
}
```

`feature/funnel/presentation/component/FunnelTerminal.kt`:

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.br.avoidingpropertydilling.labs.drillinglab.core.exchange.Order
import com.br.avoidingpropertydilling.labs.drillinglab.core.terminal.ChartToggle
import com.br.avoidingpropertydilling.labs.drillinglab.core.terminal.OrderRow
import com.br.avoidingpropertydilling.labs.drillinglab.core.terminal.PairSelector
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event.ChartEvent
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event.OrderBookEvent
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event.OrderEntryEvent
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event.PairEvent
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event.TradePanelEvent
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event.TradingEvent
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.state.TradingUiState

/*
 * Um canal por região. (TradingEvent) -> Unit é aceito onde se pede (OrderBookEvent) -> Unit porque
 * o parâmetro de uma função é contravariante: quem trata TODOS os eventos trata também os do livro.
 */

@Composable
fun FunnelTerminal(state: TradingUiState, onEvent: (TradingEvent) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Par: ${state.pair}")
        PairSelector(state.pair, onPairSelected = { onEvent(PairEvent.Selected(it)) })
        ChartToggle(state.isCandlestick, onToggleChart = { onEvent(ChartEvent.Toggled(it)) })
        FunnelTradePanel(state, onEvent)
    }
}

@Composable
fun FunnelTradePanel(state: TradingUiState, onEvent: (TradePanelEvent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Preço: ${state.price}")
        SourceOrderForm(state.price) { amount, price, isBuy ->
            onEvent(OrderEntryEvent.PlaceOrder(amount, price, isBuy))
        }
        FunnelOrderBook(state.orders, onEvent)
    }
}

@Composable
fun FunnelOrderBook(orders: List<Order>, onEvent: (OrderBookEvent) -> Unit) {
    Column {
        Text("Ordens: ${orders.size}")
        orders.forEach { order ->
            OrderRow(order, onCancel = { onEvent(OrderBookEvent.CancelClicked(order.id)) })
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun FunnelTerminalPreview() {
    FunnelTerminal(TradingUiState(), onEvent = {})
}
```

`feature/funnel/presentation/screen/FunnelScreen.kt`:

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.br.avoidingpropertydilling.labs.drillinglab.core.exchange.FakeExchange
import com.br.avoidingpropertydilling.labs.drillinglab.core.ui.LabScaffold
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.component.FunnelTerminal
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.viewmodel.TradingViewModel

@Composable
fun FunnelRoute(onBack: () -> Unit, viewModel: TradingViewModel = viewModel { TradingViewModel(FakeExchange()) }) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LabScaffold(title = "3. Funil de eventos", onBack = onBack) {
        FunnelTerminal(state, viewModel::onEvent)
    }
}
```

Troque o placeholder do lab 3:

```kotlin
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.screen.FunnelRoute
// …
DrillingLab.FUNNEL -> FunnelRoute(onBack = back)
```

Três testes. O de tela confere que cada região emite o seu evento e conta **um callback por camada**; esse teste não muda até o fim do lab, embora os eventos mudem no passo 7. O segundo copia o exemplo "completo e moderno" da fonte e prova o defeito dele. O terceiro testa o ViewModel.

`feature/funnel/FunnelTerminalTest.kt` (teste):

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.br.avoidingpropertydilling.labs.drillinglab.core.exchange.Order
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.component.FunnelTerminal
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event.ChartEvent
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event.OrderBookEvent
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event.PairEvent
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event.TradingEvent
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.state.TradingUiState
import com.br.avoidingpropertydilling.labs.drillinglab.testing.SignatureProbe
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class FunnelTerminalTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun `cada regiao emite o seu evento`() {
        val events = mutableListOf<TradingEvent>()
        val order = Order("ord-7", "BTC/USD", BigDecimal("1"), BigDecimal("45000"), isBuy = true)
        rule.setContent { FunnelTerminal(TradingUiState(orders = listOf(order)), onEvent = { events += it }) }
        listOf("pair_SOL/USD", "chart", "cancel_ord-7").forEach { rule.onNodeWithTag(it).performClick() }
        assertEquals(
            listOf(PairEvent.Selected("SOL/USD"), ChartEvent.Toggled(false), OrderBookEvent.CancelClicked("ord-7")),
            events,
        )
    }

    /** Este teste não muda até o fim do lab: eventos novos não mexem em nenhuma assinatura. */
    @Test
    fun `um callback por camada, por mais acoes que a tela tenha`() {
        val file = "com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.component.FunnelTerminalKt"
        val expected = mapOf("FunnelTerminal" to 1, "FunnelTradePanel" to 1, "FunnelOrderBook" to 1)
        assertEquals(expected, SignatureProbe.callbacks(file).filterKeys { !it.endsWith("Preview") })
    }
}
```

`feature/funnel/SourceTaskViewModelTest.kt` (teste):

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.junit.Assert.assertEquals
import org.junit.Test

/** O exemplo "completo e moderno" da fonte, copiado: o evento de apagar leva o TEXTO da tarefa. */
private data class TaskState(val taskName: String = "", val tasks: List<String> = emptyList())

private sealed interface TaskEvent {
    data class OnTaskNameChanged(val name: String) : TaskEvent
    data object OnAddTaskClick : TaskEvent
    data class OnDeleteTaskClick(val task: String) : TaskEvent
}

private class SourceTaskHolder {
    val state = MutableStateFlow(TaskState())

    fun onEvent(event: TaskEvent) = when (event) {
        is TaskEvent.OnTaskNameChanged -> state.update { it.copy(taskName = event.name) }
        TaskEvent.OnAddTaskClick -> state.update { it.copy(tasks = it.tasks + it.taskName, taskName = "") }
        is TaskEvent.OnDeleteTaskClick -> state.update { it.copy(tasks = it.tasks.filter { t -> t != event.task }) }
    }
}

class SourceTaskViewModelTest {

    @Test
    fun `apagar por texto apaga as duas tarefas iguais`() {
        val holder = SourceTaskHolder()
        repeat(2) {
            holder.onEvent(TaskEvent.OnTaskNameChanged("Comprar pão"))
            holder.onEvent(TaskEvent.OnAddTaskClick)
        }
        assertEquals(2, holder.state.value.tasks.size)

        holder.onEvent(TaskEvent.OnDeleteTaskClick("Comprar pão")) // o usuário tocou em UMA
        assertEquals(emptyList<String>(), holder.state.value.tasks)
    }
}
```

`feature/funnel/TradingViewModelTest.kt` (teste):

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel

import com.br.avoidingpropertydilling.labs.drillinglab.core.exchange.FakeExchange
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event.ChartEvent
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event.OrderBookEvent
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event.OrderEntryEvent
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event.PairEvent
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.viewmodel.TradingViewModel
import com.br.avoidingpropertydilling.labs.drillinglab.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TradingViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val exchange = FakeExchange()
    private val buy = OrderEntryEvent.PlaceOrder(amount = 1.5, price = 45_000.0, isBuy = true)

    @Test
    fun `cada evento muda so a sua parte do estado`() = runTest {
        val viewModel = TradingViewModel(exchange)
        viewModel.onEvent(PairEvent.Selected("ETH/USD"))
        viewModel.onEvent(ChartEvent.Toggled(isCandlestick = false))
        viewModel.onEvent(buy)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals("ETH/USD", state.pair)
        assertEquals(false, state.isCandlestick)
        assertEquals(listOf("ETH/USD"), state.orders.map { it.pair })
    }

    @Test
    fun `cancelar leva o id e tira uma so de duas ordens iguais`() = runTest {
        val viewModel = TradingViewModel(exchange)
        repeat(2) {
            viewModel.onEvent(buy)
            advanceUntilIdle()
        }
        viewModel.onEvent(OrderBookEvent.CancelClicked("ord-1"))
        assertEquals(listOf("ord-2"), viewModel.state.value.orders.map { it.id })
    }
}
```

✅ **Como verificar**
- `--tests '*Funnel*' --tests '*SourceTask*' --tests '*TradingViewModel*'`: 5 verdes (**49** no total).
- Na tela: o terminal funciona igual aos anteriores, agora com um campo de quantidade.

💥 **Quebre de propósito** (três vezes, desfazendo entre elas)
1. **O livro tenta comprar.** Em `FunnelOrderBook`, troque o `onCancel` por `{ onEvent(OrderEntryEvent.PlaceOrder(1.0, 1.0, true)) }`. Resultado real, de compilação:
   ```text
   e: FunnelTerminal.kt:53:50 Argument type mismatch: actual type is 'OrderEntryEvent.PlaceOrder', but 'OrderBookEvent' was expected.
   ```
   Com `(TradingEvent) -> Unit` em todo lugar, como na fonte, isso compilaria.
2. **Evento sem tratamento.** Em `TradingViewModel.onEvent`, apague o ramo `is OrderBookEvent.CancelClicked -> …`:
   ```text
   e: TradingViewModel.kt:24:9 'when' expression must be exhaustive. Add the 'is CancelClicked' branch or an 'else' branch.
   ```
   Não ponha `else ->`: ele desliga essa proteção para sempre.
3. **Apagar pelo conteúdo.** Em `cancelOrder`, troque o filtro por id por um que remove as ordens **iguais** à tocada: `s.orders.filterNot { o -> s.orders.any { it.id == orderId && it.copy(id = o.id) == o } }`. Resultado real:
   ```text
   cancelar leva o id e tira uma so de duas ordens iguais :: expected:<[ord-2]> but was:<[]>
   ```
   É o defeito do `OnDeleteTaskClick(task: String)` da fonte, que o `SourceTaskViewModelTest` também mostra: o usuário tocou numa, as duas sumiram.

✍️ **Exercício:** o seu `UserAction` tem `DeleteUserOnClick(id)`, mas a fonte usa `OnDeleteClick` sem dado e `OnItemClick("123")` fixo. Reescreva os dois.

<details><summary>Solução</summary>

```kotlin
sealed interface UserListEvent {
    data class ItemClicked(val userId: String) : UserListEvent
    data class DeleteClicked(val userId: String) : UserListEvent
}
```

O evento diz **qual** item. A folha recebe só `onClick: () -> Unit` e quem monta a lista liga `{ onEvent(ItemClicked(user.id)) }`. E a lista usa `items(users, key = { it.id })`, que a fonte também esquece.

</details>

🎤 **Pergunta de entrevista:** como impedir que o livro de ordens emita um evento de compra? → [Q10](../../../../02_perguntas_e_respostas.md#10-sênior-como-impedir-que-o-livro-de-ordens-emita-um-evento-de-compra).

☑️ **Checklist do passo 5**
- [ ] Criei os eventos, o estado, o ViewModel, o formulário da fonte, o terminal e a tela; troquei o placeholder.
- [ ] 3 classes de teste verdes (**49** no total).
- [ ] Fiz os três 💥 e vi dois deles virarem erro de compilação.
- [ ] Sei responder [Q9](../../../../02_perguntas_e_respostas.md#9-sênior-funil-de-eventos-o-que-você-ganha-e-o-que-paga), [Q10](../../../../02_perguntas_e_respostas.md#10-sênior-como-impedir-que-o-livro-de-ordens-emita-um-evento-de-compra) e [Q11](../../../../02_perguntas_e_respostas.md#11-sênior-o-que-o-evento-deve-carregar).

---

## Passo 6: Lab 3 II, debounce, toque duplo e analytics

🎯 **Objetivo:** testar as duas promessas da fonte para o funil ("facilita debounces" e "facilita logs") e pôr cada política no seu dono.

📚 **Conceito:** debounce guarda só o **último** evento de cada janela. Aplicado ao funil inteiro, descarta ações legítimas: comprar e trocar de par em 100 ms perde a compra. O toque duplo se resolve na ação: o ViewModel marca `submitting` **antes** de lançar a corrotina. E o funil é mesmo o melhor lugar para medir, desde que o nome venha de um mapa explícito, nunca de `toString()` · Teoria [§4.2](../../../../01_teoria.md#42-debounce-no-lugar-errado--no-lugar-certo) e [§5](../../../../01_teoria.md#5-armadilhas-comuns--antipadrões).

🛠️ **Implementação**

`feature/funnel/presentation/viewmodel/FunnelPolicy.kt`:

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.viewmodel

/** O que o funil faz com cada evento antes de tratá-lo. */
enum class FunnelPolicy(val label: String) {
    /** Trata todo evento na hora. Espera e repetição são problema de cada ação. */
    DIRECT("Direto"),

    /** A sugestão da fonte ("facilita debounces"), aplicada ao funil inteiro. */
    GLOBAL_DEBOUNCE("Debounce de 300 ms no funil"),
}
```

O nome que vai para o analytics. `when` exaustivo: quem cria um evento decide se ele é medido.

`feature/funnel/presentation/event/TradingAnalytics.kt`:

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event

/**
 * Nome estável que vai para o analytics, ou null para não registrar.
 * Nunca `event.toString()`: levaria quantidade e preço do usuário para fora do aparelho.
 * Nunca `event::class.simpleName`: o R8 renomeia a classe e o nome muda a cada versão.
 * O `when` exaustivo obriga quem cria um evento a decidir se ele é medido.
 */
fun TradingEvent.analyticsName(): String? = when (this) {
    is PairEvent.Selected -> "pair_selected"
    is ChartEvent.Toggled -> "chart_toggled"
    is OrderEntryEvent.PlaceOrder -> if (isBuy) "buy_clicked" else "sell_clicked"
    is OrderBookEvent.CancelClicked -> "order_cancel_clicked"
}
```

`feature/funnel/presentation/state/TradingUiState.kt`:

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.state

import com.br.avoidingpropertydilling.labs.drillinglab.core.exchange.Order

data class TradingUiState(
    val pair: String = "BTC/USD",
    val price: Double = 45_000.0,
    val isCandlestick: Boolean = true,
    val orders: List<Order> = emptyList(),
    val submitting: Boolean = false,
)
```

`feature/funnel/presentation/viewmodel/TradingViewModel.kt`:

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.br.avoidingpropertydilling.labs.drillinglab.core.analytics.Analytics
import com.br.avoidingpropertydilling.labs.drillinglab.core.exchange.FakeExchange
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event.ChartEvent
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event.OrderBookEvent
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event.OrderEntryEvent
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event.PairEvent
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event.TradingEvent
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event.analyticsName
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.state.TradingUiState
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(FlowPreview::class)
class TradingViewModel(
    private val exchange: FakeExchange,
    private val analytics: Analytics,
    private val policy: FunnelPolicy = FunnelPolicy.DIRECT,
) : ViewModel() {
    private val _state = MutableStateFlow(TradingUiState())
    val state: StateFlow<TradingUiState> = _state.asStateFlow()

    private val debounced = MutableSharedFlow<TradingEvent>(extraBufferCapacity = 64)

    init {
        debounced.debounce(300.milliseconds).onEach(::handle).launchIn(viewModelScope)
    }

    /** Única porta de entrada da UI: um lugar só para medir tudo o que acontece na tela. */
    fun onEvent(event: TradingEvent) {
        event.analyticsName()?.let(analytics::track)
        when (policy) {
            FunnelPolicy.DIRECT -> handle(event)
            FunnelPolicy.GLOBAL_DEBOUNCE -> debounced.tryEmit(event)
        }
    }

    private fun handle(event: TradingEvent) {
        when (event) {
            is PairEvent.Selected -> _state.update { it.copy(pair = event.pair) }
            is ChartEvent.Toggled -> _state.update { it.copy(isCandlestick = event.isCandlestick) }
            is OrderEntryEvent.PlaceOrder -> placeOrder(event)
            is OrderBookEvent.CancelClicked -> cancelOrder(event.orderId)
        }
    }

    private fun placeOrder(event: OrderEntryEvent.PlaceOrder) {
        // Toque duplo se resolve aqui, na ação, e ANTES do launch: o segundo toque já vê true.
        if (_state.value.submitting) return
        val pair = _state.value.pair
        _state.update { it.copy(submitting = true) }
        viewModelScope.launch {
            try {
                val order =
                    exchange.place(pair, event.amount.toBigDecimal(), event.price.toBigDecimal(), event.isBuy)
                _state.update { it.copy(orders = it.orders + order) }
            } finally {
                _state.update { it.copy(submitting = false) }
            }
        }
    }

    private fun cancelOrder(orderId: String) =
        _state.update { s -> s.copy(orders = s.orders.filterNot { it.id == orderId }) }
}
```

A tela ganha a escolha de política e três medidores. Corretora e analytics moram num `ViewModel` de instrumentos: assim sobrevivem à rotação junto com os `TradingViewModel` que os usam. Num `remember`, a rotação criaria outros, e os ViewModels antigos continuariam gravando nos de antes.

`feature/funnel/presentation/screen/FunnelScreen.kt`:

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.br.avoidingpropertydilling.labs.drillinglab.core.analytics.RecordingAnalytics
import com.br.avoidingpropertydilling.labs.drillinglab.core.exchange.FakeExchange
import com.br.avoidingpropertydilling.labs.drillinglab.core.ui.ChoiceRow
import com.br.avoidingpropertydilling.labs.drillinglab.core.ui.LabScaffold
import com.br.avoidingpropertydilling.labs.drillinglab.core.ui.LogPanel
import com.br.avoidingpropertydilling.labs.drillinglab.core.ui.MetricTile
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.component.FunnelTerminal
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.viewmodel.FunnelPolicy
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.viewmodel.TradingViewModel

/** A corretora e o registro sobrevivem à rotação junto com os ViewModels que os usam. */
class FunnelInstruments : ViewModel() {
    val exchange = FakeExchange()
    val analytics = RecordingAnalytics()
}

@Composable
fun FunnelRoute(onBack: () -> Unit) {
    var policy by rememberSaveable { mutableStateOf(FunnelPolicy.DIRECT) }
    val instruments = viewModel { FunnelInstruments() }
    val exchange = instruments.exchange
    val analytics = instruments.analytics
    // Uma chave por política: cada chip tem o seu ViewModel.
    val viewModel = viewModel(key = "funnel_$policy") { TradingViewModel(exchange, analytics, policy) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    LabScaffold(title = "3. Funil de eventos", onBack = onBack) {
        ChoiceRow("Política do funil", FunnelPolicy.entries, policy, { policy = it }, label = { it.label })
        FunnelTerminal(state, viewModel::onEvent)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricTile("eventos medidos", analytics.events.size.toString())
            MetricTile("ordens na corretora", exchange.placed.size.toString())
        }
        LogPanel(analytics.events, title = "Analytics")
    }
}
```

`feature/funnel/TradingViewModelTest.kt` (teste):

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel

import com.br.avoidingpropertydilling.labs.drillinglab.core.analytics.RecordingAnalytics
import com.br.avoidingpropertydilling.labs.drillinglab.core.exchange.FakeExchange
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event.ChartEvent
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event.OrderBookEvent
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event.OrderEntryEvent
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event.PairEvent
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.viewmodel.FunnelPolicy
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.viewmodel.TradingViewModel
import com.br.avoidingpropertydilling.labs.drillinglab.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TradingViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val exchange = FakeExchange()
    private val analytics = RecordingAnalytics()
    private val buy = OrderEntryEvent.PlaceOrder(amount = 1.5, price = 45_000.0, isBuy = true)

    private fun viewModel(policy: FunnelPolicy = FunnelPolicy.DIRECT) = TradingViewModel(exchange, analytics, policy)

    @Test
    fun `cada evento muda so a sua parte do estado`() = runTest {
        val viewModel = viewModel()
        viewModel.onEvent(PairEvent.Selected("ETH/USD"))
        viewModel.onEvent(ChartEvent.Toggled(isCandlestick = false))
        viewModel.onEvent(buy)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals("ETH/USD", state.pair)
        assertEquals(false, state.isCandlestick)
        assertEquals(listOf("ETH/USD"), state.orders.map { it.pair })
    }

    @Test
    fun `cancelar leva o id e tira uma so de duas ordens iguais`() = runTest {
        val viewModel = viewModel()
        repeat(2) {
            viewModel.onEvent(buy)
            advanceUntilIdle()
        }
        viewModel.onEvent(OrderBookEvent.CancelClicked("ord-1"))
        assertEquals(listOf("ord-2"), viewModel.state.value.orders.map { it.id })
    }

    /** Compra e, 100 ms depois, troca de par: dois gestos legítimos. */
    private fun buyThenSwitchPair(policy: FunnelPolicy) = runTest {
        val viewModel = viewModel(policy)
        viewModel.onEvent(buy)
        advanceTimeBy(100)
        viewModel.onEvent(PairEvent.Selected("ETH/USD"))
        advanceUntilIdle()
    }

    @Test
    fun `funil direto - a ordem e a troca de par acontecem`() {
        buyThenSwitchPair(FunnelPolicy.DIRECT)
        assertEquals(1, exchange.placed.size)
    }

    @Test
    fun `debounce no funil - a compra some sem erro`() {
        buyThenSwitchPair(FunnelPolicy.GLOBAL_DEBOUNCE)
        assertEquals("ordens na corretora", 0, exchange.placed.size)
        assertEquals("o analytics jura que houve", listOf("buy_clicked", "pair_selected"), analytics.events)
    }

    @Test
    fun `toque duplo manda uma ordem, e a seguinte continua possivel`() = runTest {
        val viewModel = viewModel()
        viewModel.onEvent(buy)
        viewModel.onEvent(buy)
        advanceUntilIdle()
        assertEquals(1, exchange.placed.size)

        viewModel.onEvent(buy)
        advanceUntilIdle()
        assertEquals(2, exchange.placed.size)
    }

    @Test
    fun `nenhum valor digitado pelo usuario sai no analytics`() = runTest {
        viewModel().onEvent(buy)
        assertEquals(emptyList<String>(), analytics.events.filter { event -> event.any(Char::isDigit) })
    }
}
```

✅ **Como verificar**
- `--tests '*TradingViewModelTest*'`: 6 verdes (**53** no total).
- 🔬 No emulador, digitei a quantidade, toquei em **Comprar** e em **ETH/USD** com 44 ms de intervalo:

| Política | Par | Ordens na tela | Ordens na corretora | Analytics |
|---|---|---|---|---|
| Direto | ETH/USD | 1 | 1 | `buy_clicked`, `pair_selected` |
| Debounce de 300 ms no funil | ETH/USD | **0** | **0** | `buy_clicked`, `pair_selected` |

  O analytics "jura" que houve compra. Nenhum erro, nenhum log: só a diferença entre ações tocadas e ações concluídas denuncia.
- 🔬 Toque duplo em **Comprar** (política direta): 2 `buy_clicked` no analytics e **1** ordem na corretora.

💥 **Quebre de propósito** (três vezes, desfazendo entre elas)
1. **Sem guarda.** Apague `if (_state.value.submitting) return`:
   ```text
   toque duplo manda uma ordem, e a seguinte continua possivel :: expected:<1> but was:<2>
   ```
2. **Guarda no lugar errado.** Volte a guarda, mas mova `_state.update { it.copy(submitting = true) }` para **dentro** do `launch`, antes do `try`. O resultado é o mesmo `expected:<1> but was:<2>`: o segundo evento chega antes de a corrotina começar e ainda vê `false`. No `viewModelScope` (`Dispatchers.Main.immediate`) o atraso é menor, mas existe; o teste usa um dispatcher que não executa na hora para torná-lo visível.
3. **O atalho do log.** Troque `event.analyticsName()?.let(analytics::track)` por `analytics.track(event.toString())`:
   ```text
   debounce no funil - a compra some sem erro :: o analytics jura que houve
       expected:<[buy_clicked, pair_selected]> but was:<[PlaceOrder(amount=1.5, price=45000.0, isBuy=true), Selected(pair=ETH/USD)]>
   nenhum valor digitado pelo usuario sai no analytics :: expected:<[]> but was:<[PlaceOrder(amount=1.5, price=45000.0, isBuy=true)]>
   ```
   Quantidade e preço do cliente saindo do aparelho. `event::class.simpleName` também não serve: o R8 renomeia a classe.

✍️ **Exercício:** o time quer evitar que a busca dispare a cada tecla. Onde fica o debounce?

<details><summary>Solução</summary>

No **trabalho derivado**, dentro do ViewModel: `state.map { it.query }.distinctUntilChanged().debounce(300).collectLatest { search(it) }`. O evento `QueryChanged` é tratado na hora (o campo responde a cada tecla) e só a requisição espera. O passo 7 faz isso com a consulta de taxa.

</details>

🎤 **Pergunta de entrevista:** sugeriram um debounce no `onEvent` para evitar cliques repetidos. Aprova? → [Q12](../../../../02_perguntas_e_respostas.md#12-staff-sugeriram-um-debounce-no-onevent-para-evitar-cliques-repetidos-aprova).

☑️ **Checklist do passo 6**
- [ ] Criei `FunnelPolicy.kt`, `TradingAnalytics.kt` e atualizei estado, ViewModel e tela.
- [ ] `TradingViewModelTest` verde (**53** no total).
- [ ] Vi na tela a compra sumir com o debounce e o analytics registrá-la.
- [ ] Fiz os três 💥 e sei responder [Q12](../../../../02_perguntas_e_respostas.md#12-staff-sugeriram-um-debounce-no-onevent-para-evitar-cliques-repetidos-aprova), [Q13](../../../../02_perguntas_e_respostas.md#13-sênior-como-evitar-ordem-duplicada-com-toque-duplo) e [Q14](../../../../02_perguntas_e_respostas.md#14-staff-analytics-no-funil-como-fazer-sem-vazar-dado-do-usuário).

---

## Passo 7: Lab 3 III, o formulário

🎯 **Objetivo:** medir os defeitos do formulário da fonte e trocar o evento-comando `PlaceOrder(amount, price, isBuy)` por eventos que descrevem o gesto (`AmountChanged(text)`, `SubmitClicked(isBuy)`).

📚 **Conceito:** a fonte guarda a quantidade num `remember { mutableDoubleStateOf(0.0) }`. Perde na rotação, compra 0.0, apaga "1,5" (o teclado brasileiro tem vírgula) e usa `Double` para dinheiro. O texto do campo é estado de regra de negócio: vai para o ViewModel, como **texto** ("1," é um estado válido enquanto se digita), salvo no `SavedStateHandle`. A conversão para `BigDecimal` acontece no envio · Teoria [§4.3](../../../../01_teoria.md#43-o-formulário-da-fonte--o-do-lab).

🛠️ **Implementação**

Primeiro, a prova dos defeitos do formulário da fonte. Os testes ficam verdes porque **descrevem** o defeito.

`feature/funnel/OrderFormTest.kt` (teste):

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel

import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.component.SourceOrderForm
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Os dois defeitos do formulário da fonte. Os testes ficam verdes porque DESCREVEM o defeito. */
@RunWith(RobolectricTestRunner::class)
class OrderFormTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun `formulario da fonte - girar a tela zera a quantidade e a compra sai com zero`() {
        val placed = mutableListOf<Double>()
        val restoration = StateRestorationTester(rule)
        restoration.setContent { SourceOrderForm(45_000.0) { amount, _, _ -> placed += amount } }
        rule.onNodeWithTag("amount").performTextReplacement("1.5")

        restoration.emulateSavedInstanceStateRestore() // rotação ou morte do processo
        rule.onNodeWithTag("buy").performClick()
        assertEquals(listOf(0.0), placed)
    }

    @Test
    fun `formulario da fonte - a virgula apaga o que foi digitado`() {
        rule.setContent { SourceOrderForm(45_000.0) { _, _, _ -> } }
        rule.onNodeWithTag("amount").performTextReplacement("1,5") // teclado brasileiro
        rule.onNodeWithTag("amount").assertTextContains("0.0")
    }
}
```

O parser é Kotlin puro: aceita vírgula ou ponto, até 8 casas (1 satoshi), recusa zero.

`feature/funnel/domain/engine/AmountParser.kt`:

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.domain.engine

import java.math.BigDecimal

sealed interface AmountResult {
    data class Valid(val amount: BigDecimal) : AmountResult
    data class Invalid(val reason: String) : AmountResult
}

/** Texto do campo → quantidade. Aceita vírgula ou ponto decimal, com até 8 casas (1 satoshi). */
object AmountParser {
    private val format = Regex("""\d+([.,]\d{1,8})?""")

    fun parse(text: String): AmountResult {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return AmountResult.Invalid("Informe a quantidade")
        if (!format.matches(trimmed)) return AmountResult.Invalid("Use só números, ex.: 0,5")
        val amount = trimmed.replace(',', '.').toBigDecimal()
        return if (amount.signum() > 0) {
            AmountResult.Valid(amount)
        } else {
            AmountResult.Invalid("A quantidade tem de ser maior que zero")
        }
    }
}
```

`feature/funnel/AmountParserTest.kt` (teste):

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel

import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.domain.engine.AmountParser
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.domain.engine.AmountResult
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AmountParserTest {

    @Test
    fun `aceita ponto e virgula decimal`() {
        listOf("0.5", "0,5", " 0,5 ").forEach {
            assertEquals(AmountResult.Valid(BigDecimal("0.5")), AmountParser.parse(it))
        }
    }

    @Test
    fun `recusa o que nao e uma quantidade`() {
        listOf("", "0", "0,0", "-1", "1,", "1.000,50", "1e5", "NaN", "0,123456789").forEach {
            assertTrue("$it deveria ser inválido", AmountParser.parse(it) is AmountResult.Invalid)
        }
    }

    @Test
    fun `tres compras de 0,1 somam 0,3 em BigDecimal e nao em Double`() {
        val exact = List(3) { (AmountParser.parse("0,1") as AmountResult.Valid).amount }.reduce(BigDecimal::add)
        assertEquals(BigDecimal("0.3"), exact)
        assertEquals("0.30000000000000004", (0.1 + 0.1 + 0.1).toString())
    }
}
```

Os eventos agora descrevem o gesto. Note que `FunnelTerminal` não muda de assinatura: o teste de callbacks do passo 5 continua verde.

`feature/funnel/presentation/event/TradingEvent.kt`:

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event

/**
 * Tudo o que o usuário pode fazer na tela. Os subtipos seguem as REGIÕES da tela, para que cada
 * composable declare só o que pode emitir (veja FunnelTerminal).
 */
sealed interface TradingEvent

sealed interface PairEvent : TradingEvent {
    data class Selected(val pair: String) : PairEvent
}

sealed interface ChartEvent : TradingEvent {
    data class Toggled(val isCandlestick: Boolean) : ChartEvent
}

/** O painel de negociação contém o formulário e o livro: emite os eventos dos dois. */
sealed interface TradePanelEvent : TradingEvent

sealed interface OrderEntryEvent : TradePanelEvent {
    data class AmountChanged(val text: String) : OrderEntryEvent
    data class SubmitClicked(val isBuy: Boolean) : OrderEntryEvent
}

sealed interface OrderBookEvent : TradePanelEvent {
    data class CancelClicked(val orderId: String) : OrderBookEvent
}
```

`feature/funnel/presentation/event/TradingAnalytics.kt`:

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event

/**
 * Nome estável que vai para o analytics, ou null para não registrar.
 * Nunca `event.toString()`: levaria quantidade e preço do usuário para fora do aparelho.
 * Nunca `event::class.simpleName`: o R8 renomeia a classe e o nome muda a cada versão.
 * O `when` exaustivo obriga quem cria um evento a decidir se ele é medido.
 */
fun TradingEvent.analyticsName(): String? = when (this) {
    is PairEvent.Selected -> "pair_selected"
    is ChartEvent.Toggled -> "chart_toggled"
    is OrderEntryEvent.AmountChanged -> null // uma tecla não é uma métrica
    is OrderEntryEvent.SubmitClicked -> if (isBuy) "buy_clicked" else "sell_clicked"
    is OrderBookEvent.CancelClicked -> "order_cancel_clicked"
}
```

`feature/funnel/presentation/state/TradingUiState.kt`:

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.state

import com.br.avoidingpropertydilling.labs.drillinglab.core.exchange.Order
import java.math.BigDecimal

data class TradingUiState(
    val pair: String = "BTC/USD",
    val price: BigDecimal = BigDecimal("45000"),
    val isCandlestick: Boolean = true,
    val orders: List<Order> = emptyList(),
    /** O que o usuário digitou, do jeito que digitou ("1," é um estado válido do campo). */
    val amountText: String = "",
    val fee: BigDecimal? = null,
    val error: String? = null,
    val submitting: Boolean = false,
)
```

O campo mostra o texto do estado e não converte nada:

`feature/funnel/presentation/component/FunnelOrderForm.kt`:

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.component

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.br.avoidingpropertydilling.labs.drillinglab.core.terminal.QuickTradeButtons
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event.OrderEntryEvent
import java.math.BigDecimal

/** O campo mostra o texto do estado. Não converte nem valida: quem decide é o ViewModel. */
@Composable
fun FunnelOrderForm(
    amountText: String,
    fee: BigDecimal?,
    error: String?,
    submitting: Boolean,
    onEvent: (OrderEntryEvent) -> Unit,
) {
    Column {
        OutlinedTextField(
            value = amountText,
            onValueChange = { onEvent(OrderEntryEvent.AmountChanged(it)) },
            label = { Text("Quantidade") },
            isError = error != null,
            supportingText = { Text(error ?: fee?.let { "Taxa: US$ ${it.toPlainString()}" } ?: "") },
            modifier = Modifier.testTag("amount"),
        )
        QuickTradeButtons(
            onBuy = { onEvent(OrderEntryEvent.SubmitClicked(isBuy = true)) },
            onSell = { onEvent(OrderEntryEvent.SubmitClicked(isBuy = false)) },
        )
        if (submitting) Text("Enviando…")
    }
}
```

`feature/funnel/presentation/component/FunnelTerminal.kt`:

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.br.avoidingpropertydilling.labs.drillinglab.core.exchange.Order
import com.br.avoidingpropertydilling.labs.drillinglab.core.terminal.ChartToggle
import com.br.avoidingpropertydilling.labs.drillinglab.core.terminal.OrderRow
import com.br.avoidingpropertydilling.labs.drillinglab.core.terminal.PairSelector
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event.ChartEvent
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event.OrderBookEvent
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event.PairEvent
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event.TradePanelEvent
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event.TradingEvent
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.state.TradingUiState

/*
 * Um canal por região. (TradingEvent) -> Unit é aceito onde se pede (OrderBookEvent) -> Unit porque
 * o parâmetro de uma função é contravariante: quem trata TODOS os eventos trata também os do livro.
 */

@Composable
fun FunnelTerminal(state: TradingUiState, onEvent: (TradingEvent) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Par: ${state.pair}")
        PairSelector(state.pair, onPairSelected = { onEvent(PairEvent.Selected(it)) })
        ChartToggle(state.isCandlestick, onToggleChart = { onEvent(ChartEvent.Toggled(it)) })
        FunnelTradePanel(state, onEvent)
    }
}

@Composable
fun FunnelTradePanel(state: TradingUiState, onEvent: (TradePanelEvent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Preço: ${state.price.toPlainString()}")
        FunnelOrderForm(state.amountText, state.fee, state.error, state.submitting, onEvent)
        FunnelOrderBook(state.orders, onEvent)
    }
}

@Composable
fun FunnelOrderBook(orders: List<Order>, onEvent: (OrderBookEvent) -> Unit) {
    Column {
        Text("Ordens: ${orders.size}")
        orders.forEach { order ->
            OrderRow(order, onCancel = { onEvent(OrderBookEvent.CancelClicked(order.id)) })
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun FunnelTerminalPreview() {
    FunnelTerminal(TradingUiState(), onEvent = {})
}
```

O ViewModel ganha o `SavedStateHandle`, a validação no envio e o debounce no lugar certo: na consulta da taxa, que depende do texto.

`feature/funnel/presentation/viewmodel/TradingViewModel.kt`:

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.br.avoidingpropertydilling.labs.drillinglab.core.analytics.Analytics
import com.br.avoidingpropertydilling.labs.drillinglab.core.exchange.FakeExchange
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.domain.engine.AmountParser
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.domain.engine.AmountResult
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event.ChartEvent
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event.OrderBookEvent
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event.OrderEntryEvent
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event.PairEvent
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event.TradingEvent
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event.analyticsName
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.state.TradingUiState
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(FlowPreview::class)
class TradingViewModel(
    private val exchange: FakeExchange,
    private val analytics: Analytics,
    private val savedState: SavedStateHandle,
    private val policy: FunnelPolicy = FunnelPolicy.DIRECT,
) : ViewModel() {
    private val _state = MutableStateFlow(TradingUiState(amountText = savedState[KEY_AMOUNT] ?: ""))
    val state: StateFlow<TradingUiState> = _state.asStateFlow()

    private val debounced = MutableSharedFlow<TradingEvent>(extraBufferCapacity = 64)

    init {
        debounced.debounce(300.milliseconds).onEach(::handle).launchIn(viewModelScope)
        viewModelScope.launch { keepFeeUpdated() }
    }

    /** Única porta de entrada da UI: um lugar só para medir tudo o que acontece na tela. */
    fun onEvent(event: TradingEvent) {
        event.analyticsName()?.let(analytics::track)
        when (policy) {
            FunnelPolicy.DIRECT -> handle(event)
            FunnelPolicy.GLOBAL_DEBOUNCE -> debounced.tryEmit(event)
        }
    }

    private fun handle(event: TradingEvent) {
        when (event) {
            is PairEvent.Selected -> _state.update { it.copy(pair = event.pair) }
            is ChartEvent.Toggled -> _state.update { it.copy(isCandlestick = event.isCandlestick) }
            is OrderEntryEvent.AmountChanged -> changeAmount(event.text)
            is OrderEntryEvent.SubmitClicked -> submit(event.isBuy)
            is OrderBookEvent.CancelClicked -> cancelOrder(event.orderId)
        }
    }

    private fun changeAmount(text: String) {
        savedState[KEY_AMOUNT] = text
        _state.update { it.copy(amountText = text, fee = null, error = null) }
    }

    /**
     * O lugar certo do debounce: no trabalho DERIVADO do texto (uma requisição), não no evento.
     * O campo responde a cada tecla; só a consulta da taxa espera o usuário parar de digitar.
     */
    private suspend fun keepFeeUpdated() {
        _state.map { it.amountText }
            .distinctUntilChanged()
            .debounce(300.milliseconds)
            .collectLatest { text ->
                val result = AmountParser.parse(text)
                if (result is AmountResult.Valid) {
                    val fee = exchange.estimateFee(result.amount, _state.value.price)
                    _state.update { it.copy(fee = fee) }
                }
            }
    }

    private fun submit(isBuy: Boolean) {
        val current = _state.value
        // Toque duplo se resolve aqui, na ação, e ANTES do launch: o segundo toque já vê true.
        if (current.submitting) return
        when (val result = AmountParser.parse(current.amountText)) {
            is AmountResult.Invalid -> _state.update { it.copy(error = result.reason) }
            is AmountResult.Valid -> {
                _state.update { it.copy(submitting = true) }
                viewModelScope.launch {
                    try {
                        val order = exchange.place(current.pair, result.amount, current.price, isBuy)
                        _state.update { it.copy(orders = it.orders + order) }
                    } finally {
                        _state.update { it.copy(submitting = false) }
                    }
                }
            }
        }
    }

    private fun cancelOrder(orderId: String) =
        _state.update { s -> s.copy(orders = s.orders.filterNot { it.id == orderId }) }

    private companion object {
        const val KEY_AMOUNT = "amount_text"
    }
}
```

`feature/funnel/presentation/screen/FunnelScreen.kt`:

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.br.avoidingpropertydilling.labs.drillinglab.core.analytics.RecordingAnalytics
import com.br.avoidingpropertydilling.labs.drillinglab.core.exchange.FakeExchange
import com.br.avoidingpropertydilling.labs.drillinglab.core.ui.ChoiceRow
import com.br.avoidingpropertydilling.labs.drillinglab.core.ui.LabScaffold
import com.br.avoidingpropertydilling.labs.drillinglab.core.ui.LogPanel
import com.br.avoidingpropertydilling.labs.drillinglab.core.ui.MetricTile
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.component.FunnelTerminal
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.viewmodel.FunnelPolicy
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.viewmodel.TradingViewModel

/** A corretora e o registro sobrevivem à rotação junto com os ViewModels que os usam. */
class FunnelInstruments : ViewModel() {
    val exchange = FakeExchange()
    val analytics = RecordingAnalytics()
}

@Composable
fun FunnelRoute(onBack: () -> Unit) {
    var policy by rememberSaveable { mutableStateOf(FunnelPolicy.DIRECT) }
    val instruments = viewModel { FunnelInstruments() }
    val exchange = instruments.exchange
    val analytics = instruments.analytics
    // Uma chave por política: cada chip tem o seu ViewModel.
    val viewModel = viewModel(key = "funnel_$policy") {
        TradingViewModel(exchange, analytics, createSavedStateHandle(), policy)
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    LabScaffold(title = "3. Funil de eventos", onBack = onBack) {
        ChoiceRow("Política do funil", FunnelPolicy.entries, policy, { policy = it }, label = { it.label })
        FunnelTerminal(state, viewModel::onEvent)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricTile("eventos medidos", analytics.events.size.toString())
            MetricTile("ordens na corretora", exchange.placed.size.toString())
            MetricTile("consultas de taxa", exchange.feeRequests.toString())
        }
        LogPanel(analytics.events, title = "Analytics")
    }
}
```

`feature/funnel/TradingViewModelTest.kt` (teste):

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel

import androidx.lifecycle.SavedStateHandle
import com.br.avoidingpropertydilling.labs.drillinglab.core.analytics.RecordingAnalytics
import com.br.avoidingpropertydilling.labs.drillinglab.core.exchange.FakeExchange
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event.ChartEvent
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event.OrderBookEvent
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event.OrderEntryEvent
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.event.PairEvent
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.viewmodel.FunnelPolicy
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.viewmodel.TradingViewModel
import com.br.avoidingpropertydilling.labs.drillinglab.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TradingViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val exchange = FakeExchange()
    private val analytics = RecordingAnalytics()
    private val savedState = SavedStateHandle(mapOf("amount_text" to "1,5"))
    private val buy = OrderEntryEvent.SubmitClicked(isBuy = true)

    private fun viewModel(policy: FunnelPolicy = FunnelPolicy.DIRECT) =
        TradingViewModel(exchange, analytics, savedState, policy)

    @Test
    fun `cada evento muda so a sua parte do estado`() = runTest {
        val viewModel = viewModel()
        viewModel.onEvent(PairEvent.Selected("ETH/USD"))
        viewModel.onEvent(ChartEvent.Toggled(isCandlestick = false))
        viewModel.onEvent(buy)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals("ETH/USD", state.pair)
        assertEquals(false, state.isCandlestick)
        assertEquals(listOf("ETH/USD"), state.orders.map { it.pair })
    }

    @Test
    fun `cancelar leva o id e tira uma so de duas ordens iguais`() = runTest {
        val viewModel = viewModel()
        repeat(2) {
            viewModel.onEvent(buy)
            advanceUntilIdle()
        }
        viewModel.onEvent(OrderBookEvent.CancelClicked("ord-1"))
        assertEquals(listOf("ord-2"), viewModel.state.value.orders.map { it.id })
    }

    /** Compra e, 100 ms depois, troca de par: dois gestos legítimos. */
    private fun buyThenSwitchPair(policy: FunnelPolicy) = runTest {
        val viewModel = viewModel(policy)
        viewModel.onEvent(buy)
        advanceTimeBy(100)
        viewModel.onEvent(PairEvent.Selected("ETH/USD"))
        advanceUntilIdle()
    }

    @Test
    fun `funil direto - a ordem e a troca de par acontecem`() {
        buyThenSwitchPair(FunnelPolicy.DIRECT)
        assertEquals(1, exchange.placed.size)
    }

    @Test
    fun `debounce no funil - a compra some sem erro`() {
        buyThenSwitchPair(FunnelPolicy.GLOBAL_DEBOUNCE)
        assertEquals("ordens na corretora", 0, exchange.placed.size)
        assertEquals("o analytics jura que houve", listOf("buy_clicked", "pair_selected"), analytics.events)
    }

    @Test
    fun `toque duplo manda uma ordem, e a seguinte continua possivel`() = runTest {
        val viewModel = viewModel()
        viewModel.onEvent(buy)
        viewModel.onEvent(buy)
        advanceUntilIdle()
        assertEquals(1, exchange.placed.size)

        viewModel.onEvent(buy)
        advanceUntilIdle()
        assertEquals(2, exchange.placed.size)
    }

    @Test
    fun `nenhum valor digitado pelo usuario sai no analytics`() = runTest {
        val viewModel = viewModel()
        viewModel.onEvent(OrderEntryEvent.AmountChanged("12345"))
        viewModel.onEvent(buy)
        assertEquals(listOf("buy_clicked"), analytics.events)
        assertEquals(emptyList<String>(), analytics.events.filter { event -> event.any(Char::isDigit) })
    }

    @Test
    fun `digitar rapido e comprar - uma ordem com o ultimo valor e uma consulta de taxa`() = runTest {
        val viewModel = viewModel()
        listOf("2", "2,", "2,5").forEach {
            viewModel.onEvent(OrderEntryEvent.AmountChanged(it))
            advanceTimeBy(50)
        }
        viewModel.onEvent(buy) // 50 ms depois da última tecla: antes de qualquer debounce
        advanceUntilIdle()

        assertEquals(listOf("2.5"), exchange.placed.map { it.amount.toPlainString() })
        assertEquals(1, exchange.feeRequests)
        assertEquals("112.50", viewModel.state.value.fee?.toPlainString())
    }

    @Test
    fun `quantidade invalida nao chega a corretora e vira mensagem`() = runTest {
        val viewModel = viewModel()
        viewModel.onEvent(OrderEntryEvent.AmountChanged("0"))
        viewModel.onEvent(buy)
        advanceUntilIdle()
        assertEquals(0, exchange.placed.size)
        assertEquals("A quantidade tem de ser maior que zero", viewModel.state.value.error)
    }

    @Test
    fun `o texto sobrevive a morte do processo`() = runTest {
        viewModel().onEvent(OrderEntryEvent.AmountChanged("0,75"))
        // Processo novo: outro ViewModel, o mesmo SavedStateHandle devolvido pelo sistema.
        assertEquals("0,75", viewModel().state.value.amountText)
    }
}
```

✅ **Como verificar**
- `--tests '*OrderForm*' --tests '*AmountParser*' --tests '*TradingViewModel*'`: 14 verdes (**61** no total).
- Três teclas em 100 ms e Comprar 50 ms depois: **1** ordem de **2.5**, **1** consulta de taxa, taxa 112.50.
- 🔬 No emulador: digitei `2.5`, a taxa apareceu (`US$ 112.50`), comprei. Girei a tela: campo `2.5`, 1 ordem, contadores intactos. Mandei o app para o fundo e matei o processo (`adb shell am kill`): ao voltar, o campo ainda tinha `2.5` (veio do `SavedStateHandle`). As ordens sumiram, como esperado: a corretora falsa vive na memória.
- 🔬 Bônus com a política de debounce no funil: digitei `2.5` e o campo **ficou vazio**. O campo é controlado pelo estado, o estado só muda 300 ms depois, e as teclas intermediárias se perdem. Mais um motivo para não atrasar eventos.

💥 **Quebre de propósito** (duas vezes, desfazendo entre elas)
1. **Debounce na digitação.** Em `onEvent`, troque `FunnelPolicy.DIRECT -> handle(event)` por `FunnelPolicy.DIRECT -> if (event is OrderEntryEvent.AmountChanged) debounced.tryEmit(event) else handle(event)`:
   ```text
   digitar rapido e comprar - uma ordem com o ultimo valor e uma consulta de taxa :: expected:<[2.5]> but was:<[1.5]>
   quantidade invalida nao chega a corretora e vira mensagem :: expected:<0> but was:<1>
   o texto sobrevive a morte do processo :: expected:<[0,7]5> but was:<[1,]5>
   ```
   A compra usou o texto **anterior** (o `1,5` restaurado), e uma quantidade "0" foi enviada.
2. **Sem debounce na taxa.** Em `keepFeeUpdated`, apague a linha `.debounce(300.milliseconds)`:
   ```text
   digitar rapido e comprar - uma ordem com o ultimo valor e uma consulta de taxa :: expected:<1> but was:<2>
   ```
   Uma requisição a mais por pausa curta na digitação. Com o `collectLatest`, as anteriores são canceladas, mas já saíram.

🎤 **Pergunta de entrevista:** onde fica o estado do formulário: composable ou ViewModel? → [Q15](../../../../02_perguntas_e_respostas.md#15-sênior-onde-fica-o-estado-do-formulário-composable-ou-viewmodel).

☑️ **Checklist do passo 7**
- [ ] Criei `AmountParser.kt`, `FunnelOrderForm.kt` e atualizei eventos, estado, ViewModel, terminal e tela.
- [ ] `OrderFormTest`, `AmountParserTest` e `TradingViewModelTest` verdes (**61** no total).
- [ ] Girei a tela e matei o processo; o texto voltou.
- [ ] Fiz os dois 💥 e sei responder [Q15](../../../../02_perguntas_e_respostas.md#15-sênior-onde-fica-o-estado-do-formulário-composable-ou-viewmodel).

---

## Passo 8: Lab 4, o estado também desce

🎯 **Objetivo:** medir a perfuração que a fonte não trata: o **dado**. Comparar estado inteiro, fatias, lista transformada na tela, lista num `@Immutable` e leitura adiada.

📚 **Conceito:** passar `state` inteiro é correto para a tela, mas cada filho que o recebe recompõe quando **qualquer** campo muda. Fatias resolvem para campos estáveis (`String`, `Double`). `List` é instável e se compara por instância: transformar a lista na composição (`sortedBy`) cria outra a cada vez. E a leitura adiada (`price: () -> Double`) tira a leitura do dono, que deixa de recompor · Teoria [§2.6](../../../../01_teoria.md#26-o-estado-também-desce).

🛠️ **Implementação**

`feature/statedrill/presentation/component/BoardStage.kt`:

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.statedrill.presentation.component

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.br.avoidingpropertydilling.labs.drillinglab.core.debug.RecompositionCounter
import com.br.avoidingpropertydilling.labs.drillinglab.core.exchange.Order
import java.math.BigDecimal

data class BoardState(
    val pair: String = "BTC/USD",
    val price: Double = 45_000.0,
    val orders: List<Order> = emptyList(),
)

/**
 * Duas ordens, e não uma lista vazia: ordenar uma lista de 0 ou 1 item não cria o problema
 * do lab da mesma forma (a vazia é sempre a mesma instância), e o contador enganaria você.
 */
val SampleBoard = BoardState(
    orders = listOf(
        Order("ord-1", "BTC/USD", BigDecimal("1"), BigDecimal("45000"), isBuy = true),
        Order("ord-2", "BTC/USD", BigDecimal("2"), BigDecimal("45100"), isBuy = false),
    ),
)

/** A lista com igualdade por CONTEÚDO: o Compose compara com equals, não por instância. */
@Immutable
data class OrderBookUi(val orders: List<Order>)

enum class BoardMode(val label: String) {
    WHOLE_STATE("Estado inteiro"),
    SLICES("Só a fatia"),
    SLICES_SORTED_LIST("Fatia + lista ordenada na tela"),
    SLICES_IMMUTABLE_LIST("Fatia + lista @Immutable"),
    DEFERRED_PRICE("Preço adiado"),
}

class BoardCounters {
    val layout = RecompositionCounter()
    val header = RecompositionCounter()
    val price = RecompositionCounter()
    val book = RecompositionCounter()
}

@Composable
fun BoardStage(mode: BoardMode, state: State<BoardState>, counters: BoardCounters) {
    when (mode) {
        BoardMode.WHOLE_STATE -> WholeStateBoard(state.value, counters)
        BoardMode.DEFERRED_PRICE -> DeferredBoard(state, counters)
        else -> SlicedBoard(mode, state.value, counters)
    }
}

/** Como na fonte: cada filho recebe `state`. O preço muda, e todos recebem um objeto diferente. */
@Composable
private fun WholeStateBoard(state: BoardState, counters: BoardCounters) {
    counters.layout.Track()
    Column {
        WholeStateHeader(state, counters)
        PriceLabel(state.price, counters)
        WholeStateBook(state, counters)
    }
}

@Composable
private fun WholeStateHeader(state: BoardState, counters: BoardCounters) {
    counters.header.Track()
    Text("Par: ${state.pair}")
}

@Composable
private fun WholeStateBook(state: BoardState, counters: BoardCounters) {
    counters.book.Track()
    Text("Ordens: ${state.orders.size}")
}

@Composable
private fun SlicedBoard(mode: BoardMode, state: BoardState, counters: BoardCounters) {
    counters.layout.Track()
    Column {
        HeaderLabel(state.pair, counters)
        PriceLabel(state.price, counters)
        when (mode) {
            // Lista nova a cada recomposição: List é instável, e instável se compara por instância.
            BoardMode.SLICES_SORTED_LIST -> BookLabel(state.orders.sortedByDescending { it.price }, counters)
            BoardMode.SLICES_IMMUTABLE_LIST ->
                ImmutableBookLabel(OrderBookUi(state.orders.sortedByDescending { it.price }), counters)
            else -> BookLabel(state.orders, counters)
        }
    }
}

/** O dono não lê o preço: passa uma lambda que SABE ler. As outras fatias vêm de derivedStateOf. */
@Composable
private fun DeferredBoard(state: State<BoardState>, counters: BoardCounters) {
    counters.layout.Track()
    val pair by remember(state) { derivedStateOf { state.value.pair } }
    val orders by remember(state) { derivedStateOf { state.value.orders } }
    Column {
        HeaderLabel(pair, counters)
        DeferredPriceLabel(price = { state.value.price }, counters)
        BookLabel(orders, counters)
    }
}

@Composable
private fun HeaderLabel(pair: String, counters: BoardCounters) {
    counters.header.Track()
    Text("Par: $pair")
}

@Composable
private fun PriceLabel(price: Double, counters: BoardCounters) {
    counters.price.Track()
    Text("Preço: $price")
}

@Composable
private fun DeferredPriceLabel(price: () -> Double, counters: BoardCounters) {
    counters.price.Track()
    Text("Preço: ${price()}")
}

@Composable
private fun BookLabel(orders: List<Order>, counters: BoardCounters) {
    counters.book.Track()
    Text("Ordens: ${orders.size}")
}

@Composable
private fun ImmutableBookLabel(book: OrderBookUi, counters: BoardCounters) {
    counters.book.Track()
    Text("Ordens: ${book.orders.size}")
}
```

Sem ViewModel: o experimento é sobre o que acontece **depois** que o estado chega à tela.

`feature/statedrill/presentation/screen/StateDrillScreen.kt`:

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.statedrill.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import com.br.avoidingpropertydilling.labs.drillinglab.core.ui.ChoiceRow
import com.br.avoidingpropertydilling.labs.drillinglab.core.ui.CounterBadge
import com.br.avoidingpropertydilling.labs.drillinglab.core.ui.LabScaffold
import com.br.avoidingpropertydilling.labs.drillinglab.feature.statedrill.presentation.component.BoardCounters
import com.br.avoidingpropertydilling.labs.drillinglab.feature.statedrill.presentation.component.BoardMode
import com.br.avoidingpropertydilling.labs.drillinglab.feature.statedrill.presentation.component.BoardStage
import com.br.avoidingpropertydilling.labs.drillinglab.feature.statedrill.presentation.component.SampleBoard

/** Sem ViewModel: o experimento é sobre o que acontece DEPOIS que o estado chega à tela. */
@Composable
fun StateDrillRoute(onBack: () -> Unit) {
    var mode by rememberSaveable { mutableStateOf(BoardMode.WHOLE_STATE) }
    LabScaffold(title = "4. Estado que desce", onBack = onBack) {
        ChoiceRow("O que cada filho recebe", BoardMode.entries, mode, { mode = it }, label = { it.label })
        key(mode) {
            val state = remember { mutableStateOf(SampleBoard) }
            val counters = remember { BoardCounters() }
            OutlinedButton(onClick = { state.value = state.value.copy(price = state.value.price + 10.0) }) {
                Text("Tique de preço (+10)")
            }
            BoardStage(mode, state, counters)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CounterBadge("layout", counters.layout)
                CounterBadge("cabeçalho", counters.header)
                CounterBadge("preço", counters.price)
                CounterBadge("livro", counters.book)
            }
        }
    }
}
```

Troque o placeholder do lab 4:

```kotlin
import com.br.avoidingpropertydilling.labs.drillinglab.feature.statedrill.presentation.screen.StateDrillRoute
// …
DrillingLab.STATE -> StateDrillRoute(onBack = back)
```

`feature/statedrill/BoardStageTest.kt` (teste):

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.statedrill

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createComposeRule
import com.br.avoidingpropertydilling.labs.drillinglab.feature.statedrill.presentation.component.BoardCounters
import com.br.avoidingpropertydilling.labs.drillinglab.feature.statedrill.presentation.component.BoardMode
import com.br.avoidingpropertydilling.labs.drillinglab.feature.statedrill.presentation.component.BoardStage
import com.br.avoidingpropertydilling.labs.drillinglab.feature.statedrill.presentation.component.BoardState
import com.br.avoidingpropertydilling.labs.drillinglab.feature.statedrill.presentation.component.SampleBoard
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Só o PREÇO muda, 10 vezes. O cabeçalho e o livro de ordens não deveriam saber. */
@RunWith(RobolectricTestRunner::class)
class BoardStageTest {

    @get:Rule
    val rule = createComposeRule()

    private fun compositions(mode: BoardMode, initial: BoardState = SampleBoard): Map<String, Int> {
        val state = mutableStateOf(initial)
        val counters = BoardCounters()
        rule.setContent { BoardStage(mode, state, counters) }
        repeat(10) { rule.runOnIdle { state.value = state.value.copy(price = state.value.price + 10.0) } }
        rule.waitForIdle()
        return mapOf(
            "layout" to counters.layout.count,
            "cabeçalho" to counters.header.count,
            "preço" to counters.price.count,
            "livro" to counters.book.count,
        )
    }

    private fun counts(layout: Int, header: Int, price: Int, book: Int) =
        mapOf("layout" to layout, "cabeçalho" to header, "preço" to price, "livro" to book)

    @Test
    fun `estado inteiro - todos recompoem`() =
        assertEquals(counts(11, 11, 11, 11), compositions(BoardMode.WHOLE_STATE))

    @Test
    fun `so a fatia - quem nao usa o preco e pulado`() =
        assertEquals(counts(11, 1, 11, 1), compositions(BoardMode.SLICES))

    @Test
    fun `lista ordenada na composicao - a fatia deixa de adiantar`() =
        assertEquals(counts(11, 1, 11, 11), compositions(BoardMode.SLICES_SORTED_LIST))

    /** Por que o defeito passa na demonstração: com a lista vazia, ordenar devolve a mesma instância. */
    @Test
    fun `lista vazia esconde o defeito da ordenacao`() =
        assertEquals(counts(11, 1, 11, 1), compositions(BoardMode.SLICES_SORTED_LIST, BoardState()))

    @Test
    fun `lista dentro de um @Immutable - volta a ser pulada`() =
        assertEquals(counts(11, 1, 11, 1), compositions(BoardMode.SLICES_IMMUTABLE_LIST))

    @Test
    fun `preco adiado - nem o layout recompoe`() =
        assertEquals(counts(1, 1, 11, 1), compositions(BoardMode.DEFERRED_PRICE))
}
```

✅ **Como verificar**
- `--tests '*BoardStageTest*'`: 6 verdes (**67** no total).

| O filho recebe | layout / cabeçalho / preço / livro (10 tiques) | 🔬 emulador |
|---|---|---|
| o estado inteiro | 11 / 11 / 11 / 11 | 8 / 8 / 8 / 8 |
| a fatia | 11 / **1** / 11 / **1** | 9 / 1 / 9 / 1 |
| fatia + lista ordenada na tela | 11 / 1 / 11 / **11** | 7 / 1 / 7 / 7 |
| fatia + lista num `@Immutable` | 11 / 1 / 11 / **1** | 9 / 1 / 9 / 1 |
| preço adiado | **1** / 1 / 11 / 1 | 1 / 1 / 8 / 1 |

- **A armadilha da demonstração:** a primeira versão deste lab abria a tela com a lista **vazia**, e no emulador a lista ordenada ficou em 1. `emptyList().sortedBy { }` devolve a mesma instância vazia, então o defeito não aparece. Por isso a tela começa com `SampleBoard` (duas ordens), e o teste `lista vazia esconde o defeito da ordenacao` documenta o caso. Meça com dados parecidos com os de produção.

💥 **Quebre de propósito** (duas vezes, desfazendo entre elas)
1. Apague `@Immutable` de `OrderBookUi`:
   ```text
   lista dentro de um @Immutable - volta a ser pulada :: expected:<{layout=11, cabeçalho=1, preço=11, livro=1}>
                                                       but was:<{layout=11, cabeçalho=1, preço=11, livro=11}>
   ```
   Sem a anotação, `OrderBookUi` tem um campo `List` e é instável: comparado por instância. Com ela, por `equals` de `data class`, que compara as ordens. É uma **promessa**: se alguém mutar a lista por baixo, a tela não atualiza.
2. Em `DeferredBoard`, troque `val pair by remember(state) { derivedStateOf { state.value.pair } }` por `val pair = state.value.pair`:
   ```text
   preco adiado - nem o layout recompoe :: expected:<{layout=1, cabeçalho=1, preço=11, livro=1}>
                                         but was:<{layout=11, cabeçalho=1, preço=11, livro=1}>
   ```
   Ler `state.value` no dono, por qualquer campo, inscreve o dono em todas as mudanças do objeto.

🎤 **Pergunta de entrevista:** passar o `uiState` inteiro para os filhos é problema? → [Q16](../../../../02_perguntas_e_respostas.md#16-sênior-passar-o-uistate-inteiro-para-os-filhos-é-problema).

☑️ **Checklist do passo 8**
- [ ] Criei `BoardStage.kt`, `StateDrillScreen.kt` e troquei o placeholder.
- [ ] `BoardStageTest` verde (**67** no total).
- [ ] Vi os cinco modos na tela.
- [ ] Fiz os dois 💥 e sei responder [Q16](../../../../02_perguntas_e_respostas.md#16-sênior-passar-o-uistate-inteiro-para-os-filhos-é-problema) e [Q17](../../../../02_perguntas_e_respostas.md#17-staff-quando-usar-leitura-adiada----double-em-vez-do-valor).

---

## Passo 9: Lab 5 I, o dispatcher num CompositionLocal

🎯 **Objetivo:** implementar a terceira solução da fonte sobre a **sua** lista de usuários (o `CompositionLocalSolution.kt` do projeto ficou vazio) e ver onde ela falha.

📚 **Conceito:** `staticCompositionLocalOf<(UserAction) -> Unit>` no topo do `App`, como na fonte. As assinaturas ficam limpas, e a dependência some delas. Não há padrão sensato: `error()` derruba o app, `{ }` engole o clique. A própria fonte diz para usar CompositionLocal só para infraestrutura, e `UserAction` é de uma tela · Teoria [§2.5](../../../../01_teoria.md#25-compositionlocal).

🛠️ **Implementação**

`User` e `UserAction` vêm do seu `PatternEventSolution.kt`; o lab só importa.

`feature/ambient/presentation/component/AmbientUserList.kt`:

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.ambient.presentation.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.br.avoidingpropertydilling.feature.sample.propdrilling.patterneventsolution.User
import com.br.avoidingpropertydilling.feature.sample.propdrilling.patterneventsolution.UserAction

/**
 * A terceira solução da fonte, sobre a SUA lista de usuários (o arquivo
 * compositionlocalsolution/CompositionLocalSolution.kt do projeto ficou vazio).
 */
val LocalUserActions = staticCompositionLocalOf<(UserAction) -> Unit> {
    error("Dispatcher não providenciado")
}

@Composable
fun AmbientUserList(users: List<User>, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text("Usuários: ${users.size}")
        users.forEach { AmbientUserRow(it) }
    }
}

/** Assinatura limpa: só o dado. A dependência do dispatcher não aparece em lugar nenhum dela. */
@Composable
fun AmbientUserRow(user: User) {
    val dispatch = LocalUserActions.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(user.name)
        TextButton(
            onClick = { dispatch(UserAction.DeleteUserOnClick(user.id)) },
            modifier = Modifier.testTag("ambient_delete_${user.id}"),
        ) { Text("Excluir") }
    }
}
```

A tela reaproveita o seu `UserListViewModel` (com a `factory` que você escreveu) e oferece um interruptor para tirar o provedor.

`feature/ambient/presentation/screen/AmbientScreen.kt`:

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.ambient.presentation.screen

import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.br.avoidingpropertydilling.feature.sample.propdrilling.patterneventsolution.User
import com.br.avoidingpropertydilling.feature.sample.propdrilling.patterneventsolution.UserAction
import com.br.avoidingpropertydilling.feature.sample.propdrilling.patterneventsolution.UserListUIState
import com.br.avoidingpropertydilling.feature.sample.propdrilling.patterneventsolution.UserListViewModel
import com.br.avoidingpropertydilling.labs.drillinglab.core.ui.ChoiceRow
import com.br.avoidingpropertydilling.labs.drillinglab.core.ui.LabScaffold
import com.br.avoidingpropertydilling.labs.drillinglab.feature.ambient.presentation.component.AmbientUserList
import com.br.avoidingpropertydilling.labs.drillinglab.feature.ambient.presentation.component.LocalUserActions

/** Reaproveita o UserListViewModel do projeto, sem mudar nada nele. */
@Composable
fun AmbientRoute(
    onBack: () -> Unit,
    viewModel: UserListViewModel = viewModel(factory = UserListViewModel.factory),
) {
    val state by viewModel.userListUIState.collectAsStateWithLifecycle()
    val users = (state as? UserListUIState.OnSuccess)?.data?.users.orEmpty()
    var provided by rememberSaveable { mutableStateOf(true) }

    LabScaffold(title = "5. CompositionLocal", onBack = onBack) {
        ChoiceRow(
            title = "Provedor (sem ele, adicione um usuário e veja o app cair)",
            options = listOf(true, false),
            selected = provided,
            onSelect = { provided = it },
            label = { if (it) "Com provedor" else "Sem provedor" },
        )
        OutlinedButton(onClick = { viewModel.onEvent(UserAction.AddUserOnClick(newUser(users))) }) {
            Text("Adicionar usuário")
        }
        if (provided) {
            CompositionLocalProvider(LocalUserActions provides viewModel::onEvent) { AmbientUserList(users) }
        } else {
            AmbientUserList(users)
        }
    }
}

private fun newUser(users: List<User>): User {
    val next = (users.mapNotNull { it.id.toIntOrNull() }.maxOrNull() ?: 0) + 1
    return User(id = next.toString(), name = "Usuário $next")
}
```

Troque o último placeholder. Agora `LabPlaceholder` não é mais usado na navegação: apague o import dele.

```kotlin
import com.br.avoidingpropertydilling.labs.drillinglab.feature.ambient.presentation.screen.AmbientRoute
// …
DrillingLab.AMBIENT -> AmbientRoute(onBack = back)
```

`feature/ambient/AmbientUserListTest.kt` (teste):

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.ambient

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.br.avoidingpropertydilling.feature.sample.propdrilling.patterneventsolution.User
import com.br.avoidingpropertydilling.feature.sample.propdrilling.patterneventsolution.UserAction
import com.br.avoidingpropertydilling.labs.drillinglab.feature.ambient.presentation.component.AmbientUserList
import com.br.avoidingpropertydilling.labs.drillinglab.feature.ambient.presentation.component.LocalUserActions
import com.br.avoidingpropertydilling.labs.drillinglab.testing.SignatureProbe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AmbientUserListTest {

    @get:Rule
    val rule = createComposeRule()

    private val ana = User(id = "1", name = "Ana")
    private val bia = User(id = "2", name = "Bia")

    @Test
    fun `com provedor o clique chega ao dispatcher`() {
        val actions = mutableListOf<UserAction>()
        rule.setContent {
            CompositionLocalProvider(LocalUserActions provides { actions += it }) { AmbientUserList(listOf(ana)) }
        }
        rule.onNodeWithTag("ambient_delete_1").performClick()
        assertEquals(listOf<UserAction>(UserAction.DeleteUserOnClick("1")), actions)
    }

    @Test
    fun `sem provedor a lista vazia passa e o app cai quando chega o primeiro usuario`() {
        var users by mutableStateOf(emptyList<User>())
        rule.setContent { AmbientUserList(users) }
        rule.onNodeWithText("Usuários: 0").assertExists() // preview e teste de tela vazia: tudo certo

        val crash = assertThrows(IllegalStateException::class.java) {
            rule.runOnIdle { users = listOf(ana) }
            rule.waitForIdle()
        }
        assertEquals("Dispatcher não providenciado", crash.message)
    }

    @Test
    fun `o provedor mais proximo leva a acao, mesmo que seja o de outra tela`() {
        val page = mutableListOf<UserAction>()
        val sheet = mutableListOf<UserAction>()
        rule.setContent {
            CompositionLocalProvider(LocalUserActions provides { page += it }) {
                Column {
                    AmbientUserList(listOf(ana))
                    CompositionLocalProvider(LocalUserActions provides { sheet += it }) {
                        AmbientUserList(listOf(bia))
                    }
                }
            }
        }
        rule.onNodeWithTag("ambient_delete_2").performClick()
        assertEquals("página", emptyList<UserAction>(), page)
        assertEquals("folha", listOf<UserAction>(UserAction.DeleteUserOnClick("2")), sheet)
    }

    @Test
    fun `para a sonda de assinaturas esta tela e perfeita`() {
        val file = "com.br.avoidingpropertydilling.labs.drillinglab.feature.ambient.presentation.component.AmbientUserListKt"
        assertEquals(mapOf("AmbientUserList" to 0, "AmbientUserRow" to 0), SignatureProbe.callbacks(file))
    }
}
```

✅ **Como verificar**
- `--tests '*AmbientUserListTest*'`: 4 verdes (**71** no total).
- 🔬 No emulador, "Sem provedor": a tela abre com `Usuários: 0`, sem erro. Ao tocar em "Adicionar usuário", o app cai. `adb logcat -b crash`:
  ```text
  E AndroidRuntime: java.lang.IllegalStateException: Dispatcher não providenciado
  E AndroidRuntime:   at …ambient.presentation.component.AmbientUserListKt.LocalUserActions$lambda$0(AmbientUserList.kt:23)
  E AndroidRuntime:   at …ambient.presentation.component.AmbientUserListKt.AmbientUserRow(AmbientUserList.kt:94)
  ```
  O preview e o teste da tela vazia passariam no CI. A queda espera o primeiro usuário real.

💥 **Quebre de propósito**
1. Troque o padrão do local por um que "não cai": `staticCompositionLocalOf<(UserAction) -> Unit> { {} }`.
2. Rode `--tests '*AmbientUserListTest*'`:
   ```text
   sem provedor a lista vazia passa e o app cai quando chega o primeiro usuario ::
       expected java.lang.IllegalStateException to be thrown, but nothing was thrown
   ```
3. Por que é pior: agora o botão Excluir não faz nada, em silêncio, para sempre. A queda pelo menos aparece no Crashlytics. Desfaça.

🎤 **Pergunta de entrevista:** por que não colocar o dispatcher da tela num CompositionLocal? → [Q18](../../../../02_perguntas_e_respostas.md#18-sênior-por-que-não-colocar-o-dispatcher-da-tela-num-compositionlocal).

☑️ **Checklist do passo 9**
- [ ] Criei `AmbientUserList.kt`, `AmbientScreen.kt` e troquei o último placeholder.
- [ ] `AmbientUserListTest` verde (**71** no total).
- [ ] Vi o app cair sem provedor só quando chegou o primeiro usuário.
- [ ] Fiz o 💥 e sei responder [Q18](../../../../02_perguntas_e_respostas.md#18-sênior-por-que-não-colocar-o-dispatcher-da-tela-num-compositionlocal).

---

## Passo 10: Lab 5 II, o CompositionLocal certo e o placar

🎯 **Objetivo:** usar CompositionLocal onde ele cabe (um avisador de snackbar, infraestrutura da árvore com padrão sensato) e montar o placar das cinco abordagens.

📚 **Conceito:** os critérios oficiais: um **bom valor padrão** e um conceito **da árvore**, não de uma tela. "Não mostrar nada" é um padrão sensato para um avisador: preview e testes funcionam sem provedor. E o placar mostra o ponto cego da métrica: as duas abordagens que zeram os callbacks são as que mais escondem · Teoria [§2.5](../../../../01_teoria.md#25-compositionlocal) e [§4.1](../../../../01_teoria.md#41-a-mesma-tela-em-cinco-abordagens).

🛠️ **Implementação**

`core/messenger/Messenger.kt`:

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.core.messenger

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch

/** Infraestrutura da tela: mostra um aviso curto. Não conhece nenhuma regra de negócio. */
fun interface Messenger {
    fun show(text: String)
}

/**
 * Um bom candidato a CompositionLocal: vale para a árvore inteira, não é de nenhuma feature e tem
 * um padrão SENSATO (não mostrar nada), então @Preview e testes funcionam sem provedor.
 */
val LocalMessenger = staticCompositionLocalOf { Messenger { } }

/** O shell do app: uma vez só, no topo. */
@Composable
fun MessengerHost(content: @Composable () -> Unit) {
    val host = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val messenger = remember(host, scope) { Messenger { text -> scope.launch { host.showSnackbar(text) } } }
    CompositionLocalProvider(LocalMessenger provides messenger) {
        Box(Modifier.fillMaxSize()) {
            content()
            SnackbarHost(host, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
        }
    }
}
```

A folha mais funda avisa sem callback:

`feature/ambient/presentation/component/AmbientUserList.kt`:

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.ambient.presentation.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.br.avoidingpropertydilling.feature.sample.propdrilling.patterneventsolution.User
import com.br.avoidingpropertydilling.feature.sample.propdrilling.patterneventsolution.UserAction
import com.br.avoidingpropertydilling.labs.drillinglab.core.messenger.LocalMessenger

/**
 * A terceira solução da fonte, sobre a SUA lista de usuários (o arquivo
 * compositionlocalsolution/CompositionLocalSolution.kt do projeto ficou vazio).
 */
val LocalUserActions = staticCompositionLocalOf<(UserAction) -> Unit> {
    error("Dispatcher não providenciado")
}

@Composable
fun AmbientUserList(users: List<User>, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text("Usuários: ${users.size}")
        users.forEach { AmbientUserRow(it) }
    }
}

/** Assinatura limpa: só o dado. A dependência do dispatcher não aparece em lugar nenhum dela. */
@Composable
fun AmbientUserRow(user: User) {
    val dispatch = LocalUserActions.current
    val messenger = LocalMessenger.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(user.name)
        TextButton(
            onClick = { messenger.show("Id ${user.id} copiado") },
            modifier = Modifier.testTag("ambient_copy_${user.id}"),
        ) { Text("Copiar id") }
        TextButton(
            onClick = { dispatch(UserAction.DeleteUserOnClick(user.id)) },
            modifier = Modifier.testTag("ambient_delete_${user.id}"),
        ) { Text("Excluir") }
    }
}
```

O host fica uma vez só, no topo da navegação:

`core/navigation/DrillingLabNavigation.kt`:

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.core.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.br.avoidingpropertydilling.labs.drillinglab.core.messenger.MessengerHost
import com.br.avoidingpropertydilling.labs.drillinglab.core.ui.LabScaffold
import com.br.avoidingpropertydilling.labs.drillinglab.feature.ambient.presentation.screen.AmbientRoute
import com.br.avoidingpropertydilling.labs.drillinglab.feature.drilling.presentation.screen.DrillingRoute
import com.br.avoidingpropertydilling.labs.drillinglab.feature.funnel.presentation.screen.FunnelRoute
import com.br.avoidingpropertydilling.labs.drillinglab.feature.holder.presentation.screen.HolderRoute
import com.br.avoidingpropertydilling.labs.drillinglab.feature.statedrill.presentation.screen.StateDrillRoute

enum class DrillingLab(val title: String, val summary: String) {
    DRILLING("1. Perfuração × slot", "Quantas assinaturas a ação atravessa, e quem recompõe"),
    HOLDER("2. Action Holder", "@Stable × remember, e a compra pelo preço velho"),
    FUNNEL("3. Funil de eventos", "onEvent tipado, debounce, toque duplo e formulário"),
    STATE("4. Estado que desce", "Estado inteiro × fatias × leitura adiada"),
    AMBIENT("5. CompositionLocal", "A dependência que a assinatura não mostra"),
}

/**
 * Entrada dos labs. O projeto não usa biblioteca de navegação, então um estado salvo basta.
 * Cada passo do GUIA troca um LabPlaceholder pela Route do lab.
 */
@Composable
fun DrillingLabNavigation() {
    var current by rememberSaveable { mutableStateOf<DrillingLab?>(null) }
    val back = { current = null }
    BackHandler(enabled = current != null, onBack = back)
    MessengerHost {
        when (current) {
            null -> DrillingLabHome(onOpen = { current = it })
            DrillingLab.DRILLING -> DrillingRoute(onBack = back)
            DrillingLab.HOLDER -> HolderRoute(onBack = back)
            DrillingLab.FUNNEL -> FunnelRoute(onBack = back)
            DrillingLab.STATE -> StateDrillRoute(onBack = back)
            DrillingLab.AMBIENT -> AmbientRoute(onBack = back)
        }
    }
}

@Composable
private fun DrillingLabHome(onOpen: (DrillingLab) -> Unit) {
    LabScaffold(title = "Drilling Lab", onBack = null) {
        DrillingLab.entries.forEach { lab ->
            Card(onClick = { onOpen(lab) }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(lab.title, style = MaterialTheme.typography.titleMedium)
                    Text(lab.summary, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
```

`feature/ambient/MessengerTest.kt` (teste):

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.ambient

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.br.avoidingpropertydilling.feature.sample.propdrilling.patterneventsolution.User
import com.br.avoidingpropertydilling.labs.drillinglab.core.messenger.MessengerHost
import com.br.avoidingpropertydilling.labs.drillinglab.feature.ambient.presentation.component.AmbientUserRow
import com.br.avoidingpropertydilling.labs.drillinglab.feature.ambient.presentation.component.LocalUserActions
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MessengerTest {

    @get:Rule
    val rule = createComposeRule()

    private val ana = User(id = "1", name = "Ana")

    @Test
    fun `sem host o botao funciona e nao mostra nada`() {
        rule.setContent { CompositionLocalProvider(LocalUserActions provides {}) { AmbientUserRow(ana) } }
        rule.onNodeWithTag("ambient_copy_1").performClick()
        rule.onNodeWithText("Id 1 copiado").assertDoesNotExist()
    }

    @Test
    fun `com host a folha mais funda mostra o aviso sem callback`() {
        rule.setContent {
            MessengerHost { CompositionLocalProvider(LocalUserActions provides {}) { AmbientUserRow(ana) } }
        }
        rule.onNodeWithTag("ambient_copy_1").performClick()
        rule.onNodeWithText("Id 1 copiado").assertExists()
    }
}
```

`scoreboard/ScoreboardTest.kt` (teste):

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.scoreboard

import com.br.avoidingpropertydilling.labs.drillinglab.testing.SignatureProbe
import org.junit.Assert.assertEquals
import org.junit.Test

/** Callbacks nas assinaturas das camadas que ficam ENTRE a tela e as folhas, em cada abordagem. */
class ScoreboardTest {

    private fun total(feature: String, file: String) =
        SignatureProbe.callbacks("com.br.avoidingpropertydilling.labs.drillinglab.feature.$feature.presentation.component.$file")
            .filterKeys { !it.endsWith("Preview") }
            .values.sum()

    @Test
    fun `placar das cinco abordagens`() {
        val board = mapOf(
            "perfurado" to total("drilling", "DrilledTerminalKt"),
            "slots" to total("drilling", "SlottedTerminalKt"),
            "action holder" to total("holder", "HolderTerminalKt"),
            "funil de eventos" to total("funnel", "FunnelTerminalKt"),
            "CompositionLocal" to total("ambient", "AmbientUserListKt"),
        )
        val expected = mapOf(
            "perfurado" to 8,
            "slots" to 4,
            "action holder" to 0,
            "funil de eventos" to 3,
            "CompositionLocal" to 0,
        )
        assertEquals(expected, board)
    }
}
```

✅ **Como verificar**
- `--tests '*MessengerTest*' --tests '*ScoreboardTest*'`: 3 verdes (**74** no total).

| Abordagem | Callbacks nas camadas do meio | O que fica escondido |
|---|---|---|
| perfurado | 8 | nada |
| slots | 4 (só no dono) | nada |
| funil de eventos | 3 (um por camada) | nada, com os subtipos do passo 5 |
| Action Holder | 0 | o que a camada usa do holder, se ele for largo |
| CompositionLocal | 0 | **a própria dependência** |

- 🔬 No emulador, "Copiar id" mostrou o snackbar `Id 1 copiado`.

💥 **Quebre de propósito**
1. Troque o padrão por `staticCompositionLocalOf<Messenger> { error("Messenger não providenciado") }`.
2. Rode `--tests '*MessengerTest*'`:
   ```text
   sem host o botao funciona e nao mostra nada :: java.lang.IllegalStateException: Messenger não providenciado
   ```
3. Por que: para infraestrutura com um padrão inofensivo, exigir provedor só quebra previews e testes. Compare com o passo 9: lá não existe padrão inofensivo, e é por isso que aquele local está errado. Desfaça.

🎤 **Pergunta de entrevista:** como escolher entre as cinco abordagens? → [Q20](../../../../02_perguntas_e_respostas.md#20-staff-como-escolher-entre-as-cinco-abordagens-dê-um-critério-que-o-time-consiga-aplicar).

☑️ **Checklist do passo 10**
- [ ] Criei `Messenger.kt`, atualizei `AmbientUserList.kt` e a navegação.
- [ ] `MessengerTest` e `ScoreboardTest` verdes (**74** no total).
- [ ] Vi o snackbar sair de uma folha sem callback.
- [ ] Fiz o 💥 e sei responder [Q19](../../../../02_perguntas_e_respostas.md#19-sênior-que-dependência-merece-um-compositionlocal) e [Q20](../../../../02_perguntas_e_respostas.md#20-staff-como-escolher-entre-as-cinco-abordagens-dê-um-critério-que-o-time-consiga-aplicar).

---

## Passo 11: O seu código, com testes de caracterização

🎯 **Objetivo:** aplicar o que o lab mediu à sua `UserListScreen` (`feature/sample/propdrilling/patterneventsolution/PatternEventSolution.kt`), sem mudar nada nela: primeiro, testes que **descrevem o que ela faz hoje**, defeitos incluídos.

📚 **Conceito:** a sua tela já usa o funil (`UserAction` + `onEvent`) e separa a tela do conteúdo. Os defeitos estão nas bordas: efeitos que emitem eventos sem gesto do usuário, estado de erro que perde informação, carga que se repete. Teste de caracterização fixa o comportamento atual antes de mudar: quando você corrigir, ele falha, e você troca a expectativa pela correta, de propósito · Teoria [§8](../../../../01_teoria.md#secao-8-fontes).

🛠️ **Implementação**

O repositório falso devolve a resposta na mão do teste, uma por chamada: dá para ver o estado **enquanto** a busca está pendente.

`feature/existing/ExistingUserListTest.kt` (teste):

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.feature.existing

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.SavedStateHandle
import com.br.avoidingpropertydilling.feature.sample.propdrilling.patterneventsolution.RequestResult
import com.br.avoidingpropertydilling.feature.sample.propdrilling.patterneventsolution.User
import com.br.avoidingpropertydilling.feature.sample.propdrilling.patterneventsolution.UserAction
import com.br.avoidingpropertydilling.feature.sample.propdrilling.patterneventsolution.UserListScreen
import com.br.avoidingpropertydilling.feature.sample.propdrilling.patterneventsolution.UserListUI
import com.br.avoidingpropertydilling.feature.sample.propdrilling.patterneventsolution.UserListUIState
import com.br.avoidingpropertydilling.feature.sample.propdrilling.patterneventsolution.UserListViewModel
import com.br.avoidingpropertydilling.feature.sample.propdrilling.patterneventsolution.UserRepository
import com.br.avoidingpropertydilling.feature.sample.propdrilling.patterneventsolution.safeRequest
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Testes de CARACTERIZAÇÃO da sua UserListScreen: descrevem o que ela faz HOJE, com os defeitos.
 * Quando você corrigir o arquivo original, eles falham: troque a expectativa pela correta.
 */
@RunWith(RobolectricTestRunner::class)
class ExistingUserListTest {

    @get:Rule
    val rule = createComposeRule()

    private val ana = User(id = "1", name = "Ana")

    /** Repositório com a resposta na mão do teste: uma resposta por chamada. */
    private class ManualRepository : UserRepository {
        val calls = mutableListOf<CompletableDeferred<RequestResult<List<User>>>>()
        override suspend fun getUsers() =
            CompletableDeferred<RequestResult<List<User>>>().also { calls += it }.await()
    }

    private val repository = ManualRepository()
    private val viewModel = UserListViewModel(repository, SavedStateHandle())

    private fun passDebounce() {
        rule.waitForIdle() // sem isto, o relógio anda antes de o snapshotFlow ver o texto novo
        rule.mainClock.advanceTimeBy(500)
        rule.waitForIdle()
    }

    @Test
    fun `HOJE - o filtro vazio do debounce troca o carregando por uma lista vazia`() {
        rule.setContent { UserListScreen(viewModel = viewModel) }
        passDebounce()
        assertEquals("a busca ainda não respondeu", false, repository.calls.single().isCompleted)
        assertEquals(UserListUIState.OnSuccess(UserListUI()), viewModel.userListUIState.value)
    }

    @Test
    fun `HOJE - erro com filtro digitado apaga o campo e some sozinho`() {
        rule.setContent { UserListScreen(viewModel = viewModel) }
        rule.runOnIdle { repository.calls.last().complete(RequestResult.Success(listOf(ana))) }
        rule.onNodeWithText("Filtrar por nome").performTextInput("An")
        passDebounce()
        assertEquals(UserListUIState.OnSuccess(UserListUI(listOf(ana), filter = "An")), viewModel.userListUIState.value)

        rule.runOnIdle { viewModel.onEvent(UserAction.Refresh) }
        rule.waitForIdle()
        rule.runOnIdle { repository.calls.last().complete(RequestResult.Failure(RuntimeException("Sem rede"))) }
        passDebounce()
        assertEquals(UserListUIState.OnSuccess(UserListUI(listOf(ana), filter = "")), viewModel.userListUIState.value)
    }

    @Test
    fun `HOJE - voltar para a tela recarrega e joga fora o que o usuario fez`() {
        var visible by mutableStateOf(true)
        rule.setContent { if (visible) UserListScreen(viewModel = viewModel) }
        rule.runOnIdle { repository.calls.last().complete(RequestResult.Success(listOf(ana))) }
        rule.runOnIdle { viewModel.onEvent(UserAction.AddUserOnClick(User(id = "2", name = "Bia"))) }

        rule.runOnIdle { visible = false } // como na rotação: a composição morre, o ViewModel não
        rule.runOnIdle { visible = true }
        rule.waitForIdle()
        assertEquals("buscas", 2, repository.calls.size)
        rule.runOnIdle { repository.calls.last().complete(RequestResult.Success(listOf(ana))) }
        rule.waitForIdle()
        assertEquals(UserListUIState.OnSuccess(UserListUI(listOf(ana))), viewModel.userListUIState.value)
    }

    @Test
    fun `HOJE - safeRequest engole o cancelamento`() = runTest {
        var result: RequestResult<Nothing>? = null
        val job = launch { result = safeRequest { awaitCancellation() } }
        runCurrent()
        job.cancelAndJoin()
        assertTrue("a corrotina cancelada seguiu adiante: $result", result is RequestResult.Failure)
    }
}
```

✅ **Como verificar**
- `--tests '*ExistingUserListTest*'`: 4 verdes (**78** no total). Cada um prova um defeito:

| Teste | O que acontece hoje |
|---|---|
| filtro vazio do debounce | aos 300 ms, `FilterByName("")` troca o "carregando" por uma lista vazia, antes de a busca responder |
| erro com filtro digitado | `Error` não leva o filtro; o campo é limpo, isso emite `FilterByName("")`, e o erro some sozinho |
| voltar para a tela | `LaunchedEffect(Unit) { getUsers() }` busca de novo e descarta o que o usuário adicionou |
| `safeRequest` | captura `Throwable`, engole o `CancellationException`, e a corrotina cancelada segue adiante |

- 🔬 No emulador, na sua tela: excluí "John Doe" e girei. A lista voltou com "John Doe": a busca rodou de novo.
- Os seus 25 testes originais continuam verdes. O `UserListContentTest` testa o conteúdo com estado fixo, e os defeitos estão no ciclo entre tela e ViewModel, por isso ele não os pega.

✍️ **Exercício:** corrija os quatro defeitos no **seu** arquivo, com a menor mudança possível. Depois inverta as expectativas dos quatro testes e rode tudo: os seus 25 testes originais têm de continuar verdes.

<details><summary>Dica</summary>

1. Relance o cancelamento antes de capturar o resto.
2. `Error` passa a carregar o filtro, e a tela o mostra.
3. Uma função que só carrega se o estado ainda for `Idle`.
4. O campo só avisa o ViewModel do que ele ainda não sabe: compare o texto com o filtro aplicado, lido por `rememberUpdatedState`.

</details>

<details><summary>Solução (validada: 82 testes verdes, incluídos os seus 25)</summary>

```diff
--- a/PatternEventSolution.kt
+++ b/PatternEventSolution.kt
@@ -22,4 +22,5 @@
 import androidx.compose.runtime.LaunchedEffect
 import androidx.compose.runtime.getValue
+import androidx.compose.runtime.rememberUpdatedState
 import androidx.compose.runtime.snapshotFlow
 import androidx.compose.ui.Alignment
@@ -39,4 +40,5 @@
 import kotlin.random.Random
 import kotlin.time.Duration.Companion.milliseconds
+import kotlinx.coroutines.CancellationException
 import kotlinx.coroutines.FlowPreview
 import kotlinx.coroutines.delay
@@ -80,5 +82,5 @@
     data class OnLoading(val data: UserListUI) : UserListUIState()
     data class OnSuccess(val data: UserListUI) : UserListUIState()
-    data class Error(val message: String) : UserListUIState()
+    data class Error(val message: String, val filter: String = "") : UserListUIState()
 }
 
@@ -108,4 +110,6 @@
     return try {
         RequestResult.Success(block())
+    } catch (cancellation: CancellationException) {
+        throw cancellation
     } catch (throwable: Throwable) {
         RequestResult.Failure(throwable)
@@ -174,4 +178,9 @@
         }
 
+    /** Carrega so na primeira vez: girar a tela nao pode descartar o que o usuario fez. */
+    fun loadIfNeeded() {
+        if (mutableUserListUI.value is UserListUIState.Idle) getUsers()
+    }
+
     fun getUsers() {
         viewModelScope.launch {
@@ -191,5 +200,6 @@
                     mutableUserListUI.update {
                         UserListUIState.Error(
-                            result.exception.message ?: "Erro ao carregar usuarios"
+                            message = result.exception.message ?: "Erro ao carregar usuarios",
+                            filter = currentFilter,
                         )
                     }
@@ -274,5 +284,5 @@
     // Carrega os usuarios uma unica vez quando a tela entra em composicao.
     LaunchedEffect(Unit) {
-        viewModel.getUsers()
+        viewModel.loadIfNeeded()
     }
 
@@ -299,4 +309,5 @@
         is UserListUIState.OnLoading -> uiState.data.filter
         is UserListUIState.OnSuccess -> uiState.data.filter
+        is UserListUIState.Error -> uiState.filter
         else -> ""
     }
@@ -374,4 +385,5 @@
     // - debounce: espera o usuario parar de digitar antes de filtrar.
     // - distinctUntilChanged: evita refiltrar quando o texto nao mudou.
+    val appliedFilter by rememberUpdatedState(filterText)
     LaunchedEffect(queryState) {
         snapshotFlow { queryState.text.toString() }
@@ -379,5 +391,6 @@
             .distinctUntilChanged()
             .collect { text ->
-                onAction(UserAction.FilterByName(text))
+                // So avisa o que a ViewModel ainda nao sabe (o texto inicial e igual ao filtro dela).
+                if (text != appliedFilter) onAction(UserAction.FilterByName(text))
             }
     }
```

E nos testes de caracterização, as expectativas passam a ser:

| Teste | Antes (defeito) | Depois (corrigido) |
|---|---|---|
| filtro vazio | `OnSuccess(UserListUI())` | `OnLoading(UserListUI())` |
| erro com filtro | `OnSuccess(…, filter = "")` | `Error("Sem rede", filter = "An")` |
| voltar para a tela | 2 buscas, e a lista volta só com Ana | 1 busca, e a lista fica com Ana e Bia |
| `safeRequest` | `result is RequestResult.Failure` | `result == null`: a corrotina parou ali |

A primeira tentativa usou `.drop(1)` no `snapshotFlow` para ignorar o texto inicial. Funciona na primeira composição e falha depois do erro, quando o campo é recriado com o filtro restaurado: o teste do erro pegou. Comparar com o filtro aplicado cobre os dois casos.

</details>

🎤 **Pergunta de entrevista:** um erro de rede aparece e some sozinho em menos de um segundo. Por quê? → [Q21](../../../../02_perguntas_e_respostas.md#21-sênior-um-erro-de-rede-aparece-e-some-sozinho-em-menos-de-um-segundo-por-quê).

☑️ **Checklist do passo 11**
- [ ] Criei `ExistingUserListTest.kt` (**78** no total).
- [ ] Vi a lista voltar depois de girar a minha tela.
- [ ] Fiz o exercício (opcional) e os meus 25 testes continuaram verdes.

---

## Passo 12: Regras no CI

🎯 **Objetivo:** transformar duas decisões do lab em regras que rodam em todo PR, sobre o **app inteiro** (as suas telas incluídas): ViewModel só na borda e no máximo 4 callbacks por composable.

📚 **Conceito:** regra sem teste do próprio contraexemplo não prova nada: ela pode não estar olhando para lugar nenhum. Por isso o teste confere três coisas: a varredura achou os composables, o app passa, e os contraexemplos falham. Em produção, prefira o compose-rules (`vm-forwarding-check`, `compositionlocal-allowlist`); esta versão por reflexão mostra o mecanismo · Teoria [§7](../../../../01_teoria.md#7-nível-staff-produção-escala-e-organização).

🛠️ **Implementação**

`rules/ComposableRules.kt` (teste):

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.rules

import com.br.avoidingpropertydilling.labs.drillinglab.testing.SignatureProbe
import java.io.File
import java.util.jar.JarFile

/** Regras de assinatura, para rodar no PR. Cada uma devolve a lista de violações. */
object ComposableRules {
    const val MAX_CALLBACKS = 4

    /** Só a borda da tela conhece o ViewModel. Daí para baixo: estado e eventos. */
    fun viewModelForwarding(types: List<Class<*>>): List<String> = violations(types) { signature ->
        val allowed = signature.name.endsWith("Route") || signature.name.endsWith("Screen") ||
            signature.name.startsWith("remember")
        signature.viewModels > 0 && !allowed
    }

    /** Mais de [MAX_CALLBACKS] lambdas: hora de slot, holder ou funil. */
    fun callbackBudget(types: List<Class<*>>): List<String> =
        violations(types) { it.callbacks > MAX_CALLBACKS }

    private fun violations(types: List<Class<*>>, broken: (SignatureProbe.Signature) -> Boolean) =
        types.flatMap { type -> SignatureProbe.of(type).filter(broken).map { "${type.simpleName}.${it.name}" } }

    /** Todas as classes de produção do app, sejam elas uma pasta ou um jar (depende da versão do AGP). */
    fun productionClasses(anchor: Class<*>, rootPackage: String): List<Class<*>> {
        val location = File(anchor.protectionDomain.codeSource.location.toURI())
        val names = if (location.isDirectory) {
            location.walk().filter { it.isFile }.map { it.relativeTo(location).invariantSeparatorsPath }.toList()
        } else {
            JarFile(location).use { jar -> jar.entries().asSequence().map { it.name }.toList() }
        }
        return names
            .filter { it.endsWith(".class") }
            .map { it.removeSuffix(".class").replace('/', '.') }
            .filter { it.startsWith(rootPackage) }
            .map { Class.forName(it, false, anchor.classLoader) }
    }
}
```

`rules/ComposableRulesTest.kt` (teste):

```kotlin
package com.br.avoidingpropertydilling.labs.drillinglab.rules

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModel
import com.br.avoidingpropertydilling.MainActivity
import com.br.avoidingpropertydilling.labs.drillinglab.testing.SignatureProbe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ComposableRulesTest {

    /** O app inteiro, não só o lab: as suas telas também são conferidas. */
    private val production =
        ComposableRules.productionClasses(MainActivity::class.java, "com.br.avoidingpropertydilling")

    @Test
    fun `a varredura encontra os composables do app`() {
        val names = production.flatMap { SignatureProbe.of(it) }.map { it.name }
        assertTrue("achou ${names.size}", names.size >= 40)
        assertTrue("UserListContent" in names && "FunnelTerminal" in names)
    }

    @Test
    fun `nenhum composable interno recebe ViewModel`() =
        assertEquals(emptyList<String>(), ComposableRules.viewModelForwarding(production))

    @Test
    fun `nenhum composable passa do orcamento de callbacks`() =
        assertEquals(emptyList<String>(), ComposableRules.callbackBudget(production))

    @Test
    fun `as regras pegam os contraexemplos`() {
        val bad = listOf(Class.forName("com.br.avoidingpropertydilling.labs.drillinglab.rules.ComposableRulesTestKt"))
        assertEquals(listOf("ComposableRulesTestKt.BadProfileCard"), ComposableRules.viewModelForwarding(bad))
        assertEquals(listOf("ComposableRulesTestKt.BadOrderForm"), ComposableRules.callbackBudget(bad))
    }
}

private class ProfileViewModel : ViewModel()

@Composable
private fun BadProfileCard(viewModel: ProfileViewModel) {
    Text(viewModel.toString())
}

@Composable
private fun BadOrderForm(onA: () -> Unit, onB: () -> Unit, onC: () -> Unit, onD: () -> Unit, onE: () -> Unit) {
    Text(listOf(onA, onB, onC, onD, onE).size.toString())
}
```

✅ **Como verificar**
- `./gradlew :app:testDebugUnitTest`: **82** verdes. É o total do lab.

💥 **Quebre de propósito** (duas vezes, desfazendo entre elas)
1. **ViewModel descendo.** Em `HolderTerminal.kt`, acrescente:
   ```kotlin
   @Composable
   private fun OrderSummaryCard(viewModel: LegacyTradingViewModel) {
       Text(viewModel.state.value.pair)
   }
   ```
   Resultado real: `nenhum composable interno recebe ViewModel :: expected:<[]> but was:<[HolderTerminalKt.OrderSummaryCard]>`.
2. **A ação do passo 1.** Acrescente `onEditOrder: (String) -> Unit = {}` a `DrilledTerminal`: `nenhum composable passa do orcamento de callbacks :: expected:<[]> but was:<[DrilledTerminalKt.DrilledTerminal]>`.

**O ponto cego:** as duas regras leem assinaturas. `viewModel()` chamado dentro de uma folha e um CompositionLocal não aparecem nelas. Para o primeiro, o compose-rules tem `vm-injection-check`; para o segundo, `compositionlocal-allowlist`.

🎤 **Pergunta de entrevista:** como impedir que ViewModels desçam pela árvore em 40 módulos? → [Q23](../../../../02_perguntas_e_respostas.md#23-staff-como-impedir-que-viewmodels-desçam-pela-árvore-em-40-módulos).

☑️ **Checklist do passo 12**
- [ ] Criei `ComposableRules.kt` e `ComposableRulesTest.kt`.
- [ ] **82** testes verdes.
- [ ] Fiz os dois 💥 e sei dizer o que as regras não enxergam.

---

## Passo 13: Bônus nível staff

Variações sem código completo, com o critério de pronto. Ligadas às perguntas [Staff].

### 13.1 O ViewModel legado implementa `TradingActions`
Faça `LegacyTradingViewModel` implementar a interface do passo 4 e apague o adaptador. **Pronto quando:** `TradingActionsTest` passa sem `rememberTradingActions`, e a compra sai pelo preço atual sem nenhum `rememberUpdatedState`. Anote o que ficou acoplado. · [Q24](../../../../02_perguntas_e_respostas.md#24-staff-planeje-a-migração-de-uma-tela-legada-com-20-métodos-públicos-no-viewmodel)

### 13.2 Chave de idempotência
O `submitting` cobre o toque duplo, não o retry de rede. Gere um `clientOrderId` no `SubmitClicked`, guarde-o no `SavedStateHandle` até a resposta, e faça a `FakeExchange` recusar o segundo pedido com a mesma chave. **Pronto quando:** um teste que repete o `place` depois de uma falha simulada termina com 1 ordem. · [Q13](../../../../02_perguntas_e_respostas.md#13-sênior-como-evitar-ordem-duplicada-com-toque-duplo)

### 13.3 compose-rules no lugar da reflexão
Adicione o [compose-rules](https://mrmans0n.github.io/compose-rules/rules/) (detekt ou ktlint) e ligue `vm-forwarding-check`, `vm-injection-check` e `compositionlocal-allowlist` (com `LocalMessenger` na lista). **Pronto quando:** o `LocalUserActions` do passo 9 é apontado, e o `LocalMessenger` não. · [Q23](../../../../02_perguntas_e_respostas.md#23-staff-como-impedir-que-viewmodels-desçam-pela-árvore-em-40-módulos)

### 13.4 Migração incremental
Trate o lab 1 como uma tela legada e migre-a em PRs separados: `Route`/`Screen`, fatias de estado, holder fatiado, funil por região. **Pronto quando:** cada PR passa sozinho nos testes, e os testes das folhas não mudam entre o holder e o funil. · [Q24](../../../../02_perguntas_e_respostas.md#24-staff-planeje-a-migração-de-uma-tela-legada-com-20-métodos-públicos-no-viewmodel)

### 13.5 Métrica de produto
No funil, registre `action_tapped` e `action_completed` com o mesmo nome estável e compare. **Pronto quando:** a política de debounce do passo 6 aparece como uma diferença entre os dois, sem olhar o código. · [Q12](../../../../02_perguntas_e_respostas.md#12-staff-sugeriram-um-debounce-no-onevent-para-evitar-cliques-repetidos-aprova)

### 13.6 Perguntas para treinar em voz alta
1. Três times mantêm uma tela de checkout com 30 ações. Como você organiza eventos e estado?
2. Usuários relatam compras com preço errado só no tablet. Por onde começa?
3. Faça a revisão de código da [Q22](../../../../02_perguntas_e_respostas.md#22-staff-code-review-o-que-está-errado) e ordene os problemas por dano.

☑️ **Checklist do passo 13**
- [ ] Fiz pelo menos uma variação de 13.1 a 13.5 e medi o resultado.
- [ ] Respondi as perguntas de 13.6 em voz alta, com os números deste projeto.

---

## Checklist final

- [ ] Vi uma troca de callbacks compilar e cancelar a ordem errada (passo 1).
- [ ] Medi a moldura parada em 1 com slots, e em 11 com parâmetro ou `inline` (passo 2).
- [ ] Mostrei que `@Stable` sem `remember` recompõe 11 vezes (passo 3).
- [ ] Vi a compra sair a 45000 com a tela em 45100, e corrigi sem recompor os botões (passo 4).
- [ ] Vi o compilador recusar uma compra vinda do livro de ordens (passo 5).
- [ ] Vi o debounce no funil engolir uma compra que o analytics registrou (passo 6).
- [ ] Girei a tela e matei o processo sem perder o texto da quantidade (passo 7).
- [ ] Medi estado inteiro, fatias, lista instável e leitura adiada (passo 8).
- [ ] Vi o app cair sem provedor só com dados (passo 9).
- [ ] Provei quatro defeitos da minha tela sem mudá-la (passo 11).
- [ ] **82** testes verdes, com duas regras de CI sobre o app inteiro (passo 12).
- [ ] Consigo contar a história do projeto (problema → medição → causa → correção → validação → números) em 3 minutos: modelo no [simulado](../../../../02_perguntas_e_respostas.md#simulado-conte-a-história-do-projeto).
- [ ] Parei o que o lab ligou e liberei o disco que ele ocupou ([abaixo](#ao-terminar-parar-e-liberar-recursos)).

## Ao terminar: parar e liberar recursos

O lab deixa ligado: o daemon do Gradle (um processo Java de ~1 a 2 GB de RAM) e o emulador, se você o abriu. Ocupa disco em: `app/build/` (~55 MB depois dos 82 testes), `build/` (até ~3 MB) e `.gradle/` (~3 a 4 MB), dentro do projeto. Esses diretórios são do **projeto inteiro**, não só do lab: o próximo build os recria.

**1. Pausar** (volto depois, com tudo como está):

```bash
./gradlew --stop                    # para os daemons do Gradle desta versão; o próximo build sobe outro (~10 s a mais)
adb -s emulator-5554 emu kill       # desliga o emulador; o AVD e o app instalado ficam
```

**2. Liberar o disco do lab** (mantém o código, as ferramentas e os caches compartilhados):

```bash
du -sh app/build build .gradle      # quanto ocupa
./gradlew --stop && rm -rf app/build build .gradle .kotlin   # o próximo build recompila tudo (~2 min)
```

**3. Apagar tudo** (o lab acabou):

```bash
adb -s emulator-5554 uninstall com.br.avoidingpropertydilling   # tira o app do emulador: é o SEU app, com o lab dentro
```

O código do lab mora em pastas só dele. Para removê-lo do projeto, apague `app/src/debug/`, `labs/drillinglab/`, `app/src/test/resources/com/br/avoidingpropertydilling/labs/` e as pastas `labs/drillinglab/` de `app/src/main/java/…` e `app/src/test/java/…`; nenhum outro arquivo seu foi alterado (`git status` confirma).

Confira no fim: `jps` sem `GradleDaemon` e `adb devices` sem o emulador.

> Caches compartilhados com outros projetos (Gradle em `~/.gradle`, imagens do emulador, builds de outros labs): `python3 ../../../../../../create-lab-handson/scripts/limpar.py --listar` mostra tudo com tamanho e risco, e limpa só o que você escolher.
