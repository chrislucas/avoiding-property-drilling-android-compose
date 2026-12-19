package com.br.avoidingpropertydilling.labs.drillinglab.core.exchange

import java.math.BigDecimal

/** Uma ordem aceita pela corretora. Dinheiro é BigDecimal: o passo 7 mostra por quê. */
data class Order(
    val id: String,
    val pair: String,
    val amount: BigDecimal,
    val price: BigDecimal,
    val isBuy: Boolean,
)
