package com.br.avoidingpropertydilling.labs.drillinglab.core.terminal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.br.avoidingpropertydilling.labs.drillinglab.core.exchange.Order

/*
 * As folhas do terminal: os composables que de fato desenham os botões. Cada uma recebe só o dado
 * que mostra e só o callback que dispara. Vêm prontas porque são iguais em todos os labs: o assunto
 * é COMO a ação chega até elas.
 */

val TradingPairs = listOf("BTC/USD", "ETH/USD", "SOL/USD")

@Composable
fun PairSelector(pair: String, onPairSelected: (String) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TradingPairs.forEach { option ->
            FilterChip(
                selected = option == pair,
                onClick = { onPairSelected(option) },
                label = { Text(option) },
                modifier = Modifier.testTag("pair_$option"),
            )
        }
    }
}

@Composable
fun ChartToggle(isCandlestick: Boolean, onToggleChart: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    TextButton(onClick = { onToggleChart(!isCandlestick) }, modifier = modifier.testTag("chart")) {
        Text(if (isCandlestick) "Gráfico: velas" else "Gráfico: linha")
    }
}

@Composable
fun QuickTradeButtons(onBuy: () -> Unit, onSell: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = onBuy, modifier = Modifier.testTag("buy")) { Text("Comprar") }
        OutlinedButton(onClick = onSell, modifier = Modifier.testTag("sell")) { Text("Vender") }
    }
}

@Composable
fun OrderRow(order: Order, onCancel: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val side = if (order.isBuy) "Compra" else "Venda"
        Text("$side ${order.amount.toPlainString()} ${order.pair} @ ${order.price.toPlainString()}")
        TextButton(onClick = onCancel, modifier = Modifier.testTag("cancel_${order.id}")) { Text("Cancelar") }
    }
}
