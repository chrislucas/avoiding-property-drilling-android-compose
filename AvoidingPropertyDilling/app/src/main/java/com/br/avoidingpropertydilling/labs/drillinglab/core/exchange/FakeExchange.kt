package com.br.avoidingpropertydilling.labs.drillinglab.core.exchange

import androidx.compose.runtime.mutableStateListOf
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

/**
 * Corretora falsa. Instrumento: guarda tudo o que CHEGOU ao servidor, inclusive duplicatas.
 * [placed] cresce antes da latência, como num servidor real que já gravou a ordem quando a
 * resposta ainda está a caminho.
 */
class FakeExchange(private val latency: Duration = 400.milliseconds) {
    private val received = mutableStateListOf<Order>()

    val placed: List<Order> get() = received.toList()

    var feeRequests: Int = 0
        private set

    suspend fun place(pair: String, amount: BigDecimal, price: BigDecimal, isBuy: Boolean): Order {
        val order = Order("ord-${received.size + 1}", pair, amount, price, isBuy)
        received += order
        delay(latency)
        return order
    }

    /** Taxa de 0,1%. Cada chamada conta como uma requisição. */
    suspend fun estimateFee(amount: BigDecimal, price: BigDecimal): BigDecimal {
        feeRequests++
        delay(latency)
        return (amount * price * BigDecimal("0.001")).setScale(2, RoundingMode.HALF_UP)
    }
}
