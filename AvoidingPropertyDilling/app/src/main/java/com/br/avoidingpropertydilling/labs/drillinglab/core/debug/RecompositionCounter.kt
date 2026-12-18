package com.br.avoidingpropertydilling.labs.drillinglab.core.debug

import androidx.compose.runtime.Composable
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableIntStateOf

/**
 * Conta quantas vezes um composable foi (re)composto. Instrumento: não é o assunto do lab.
 *
 * Uso: `counter.Track()` na PRIMEIRA linha do composable medido. Mostre o número com
 * CounterBadge, que é outro escopo: se o próprio medido lesse [count], cada incremento o
 * recomporia de novo (loop).
 */
@Stable
class RecompositionCounter {
    private val state = mutableIntStateOf(0)

    val count: Int get() = state.intValue

    fun reset() {
        state.intValue = 0
    }

    /** Sem @NonRestartableComposable, Track() seria pulável e o contador ficaria em 1. */
    @Composable
    @NonRestartableComposable
    fun Track() {
        SideEffect { state.intValue++ }
    }
}
