package com.br.avoidingpropertydilling.labs.drillinglab.core.legacy

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.br.avoidingpropertydilling.labs.drillinglab.core.exchange.FakeExchange
import com.br.avoidingpropertydilling.labs.drillinglab.core.exchange.Order
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LegacyTradingState(
    val pair: String = "BTC/USD",
    val price: Double = 45_000.0,
    val isCandlestick: Boolean = true,
    val orders: List<Order> = emptyList(),
)

/**
 * O "código legado" da fonte: um método público por botão da tela. Vem pronto porque é o ponto
 * de partida dos labs 1 e 2 (no lab 2, a regra do exercício é não poder alterá-lo).
 */
class LegacyTradingViewModel(private val exchange: FakeExchange) : ViewModel() {
    private val _state = MutableStateFlow(LegacyTradingState())
    val state: StateFlow<LegacyTradingState> = _state.asStateFlow()

    fun selectCryptoPair(pair: String) = _state.update { it.copy(pair = pair) }

    fun placeOrder(amount: Double, price: Double, isBuy: Boolean) {
        val pair = _state.value.pair
        viewModelScope.launch {
            val order = exchange.place(pair, amount.toBigDecimal(), price.toBigDecimal(), isBuy)
            _state.update { it.copy(orders = it.orders + order) }
        }
    }

    fun cancelOrder(orderId: String) =
        _state.update { s -> s.copy(orders = s.orders.filterNot { it.id == orderId }) }

    fun toggleChartType(isCandlestick: Boolean) = _state.update { it.copy(isCandlestick = isCandlestick) }

    /** Não é ação do usuário: simula o feed de cotações (cada chamada sobe o preço em 10). */
    fun tick() = _state.update { it.copy(price = it.price + 10.0) }
}
