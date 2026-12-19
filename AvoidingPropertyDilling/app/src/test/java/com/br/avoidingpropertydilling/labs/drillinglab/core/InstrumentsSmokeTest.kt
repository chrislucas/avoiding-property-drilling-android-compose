package com.br.avoidingpropertydilling.labs.drillinglab.core

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.br.avoidingpropertydilling.labs.drillinglab.core.debug.RecompositionCounter
import com.br.avoidingpropertydilling.labs.drillinglab.core.exchange.FakeExchange
import com.br.avoidingpropertydilling.labs.drillinglab.core.navigation.DrillingLab
import com.br.avoidingpropertydilling.labs.drillinglab.core.navigation.DrillingLabNavigation
import com.br.avoidingpropertydilling.labs.drillinglab.testing.SignatureProbe
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import java.math.BigDecimal
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Fumaça dos instrumentos: se algo aqui falhar, os números dos labs não valem nada. */
@RunWith(RobolectricTestRunner::class)
class InstrumentsSmokeTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun `contador sobe uma vez por recomposicao`() {
        val counter = RecompositionCounter()
        var tick by mutableIntStateOf(0)
        rule.setContent { Measured(tick, counter) }
        repeat(3) { rule.runOnIdle { tick++ } }
        rule.waitForIdle()
        assertEquals(4, counter.count)
    }

    @Test
    fun `sonda separa callback de slot`() {
        val leaves = SignatureProbe.of("$LAB.core.terminal.TerminalLeavesKt").associateBy { it.name }
        assertEquals(1, leaves.getValue("PairSelector").callbacks)
        assertEquals(2, leaves.getValue("QuickTradeButtons").callbacks)
        val scaffold = SignatureProbe.of("$LAB.core.ui.LabScaffoldKt").single { it.name == "LabScaffold" }
        assertEquals("onBack", 1, scaffold.callbacks)
        assertEquals("content", 1, scaffold.slots)
    }

    @Test
    fun `corretora guarda a ordem antes de responder`() = runTest {
        val exchange = FakeExchange()
        val order = exchange.place("BTC/USD", BigDecimal("1.5"), BigDecimal("45000"), isBuy = true)
        assertEquals(listOf(order), exchange.placed)
    }

    @Test
    fun `todos os labs abrem e fecham pela home`() {
        rule.setContent { DrillingLabNavigation() }
        DrillingLab.entries.forEach { lab ->
            rule.onNodeWithText(lab.title).performClick()
            rule.onNodeWithText("Voltar").performClick()
            rule.onNodeWithText(lab.title).assertExists()
        }
    }

    private companion object {
        const val LAB = "com.br.avoidingpropertydilling.labs.drillinglab"
    }
}

@Composable
private fun Measured(tick: Int, counter: RecompositionCounter) {
    counter.Track()
    Text("tick $tick")
}
