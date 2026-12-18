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
import com.br.avoidingpropertydilling.labs.drillinglab.core.ui.LabPlaceholder
import com.br.avoidingpropertydilling.labs.drillinglab.core.ui.LabScaffold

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
    when (current) {
        null -> DrillingLabHome(onOpen = { current = it })
        DrillingLab.DRILLING -> LabPlaceholder(DrillingLab.DRILLING.title, guideStep = 1, onBack = back)
        DrillingLab.HOLDER -> LabPlaceholder(DrillingLab.HOLDER.title, guideStep = 3, onBack = back)
        DrillingLab.FUNNEL -> LabPlaceholder(DrillingLab.FUNNEL.title, guideStep = 5, onBack = back)
        DrillingLab.STATE -> LabPlaceholder(DrillingLab.STATE.title, guideStep = 8, onBack = back)
        DrillingLab.AMBIENT -> LabPlaceholder(DrillingLab.AMBIENT.title, guideStep = 9, onBack = back)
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
