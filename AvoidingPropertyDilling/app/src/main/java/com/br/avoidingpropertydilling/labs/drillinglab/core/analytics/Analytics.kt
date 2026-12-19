package com.br.avoidingpropertydilling.labs.drillinglab.core.analytics

import androidx.compose.runtime.mutableStateListOf

/** Destino das métricas de uso. Instrumento: no app real seria o SDK de analytics. */
fun interface Analytics {
    fun track(event: String)
}

/** Guarda em memória o que SAIRIA do aparelho. */
class RecordingAnalytics : Analytics {
    private val recorded = mutableStateListOf<String>()

    val events: List<String> get() = recorded.toList()

    override fun track(event: String) {
        recorded += event
    }
}
