package com.br.avoidingpropertydilling.labs.drillinglab.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.br.avoidingpropertydilling.labs.drillinglab.core.debug.RecompositionCounter

/** Título e uma linha de chips de escolha única. */
@Composable
fun <T> ChoiceRow(
    title: String,
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    label: (T) -> String = { it.toString() },
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { option ->
                FilterChip(
                    selected = option == selected,
                    onClick = { onSelect(option) },
                    label = { Text(label(option)) },
                )
            }
        }
    }
}

/** Um número com rótulo. `alert = true` pinta de vermelho. */
@Composable
fun MetricTile(label: String, value: String, modifier: Modifier = Modifier, alert: Boolean = false) {
    val container =
        if (alert) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant
    Card(modifier.widthIn(min = 96.dp), colors = CardDefaults.cardColors(containerColor = container)) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}

/** Mostra um [RecompositionCounter] em escopo próprio: ler aqui não recompõe o composable medido. */
@Composable
fun CounterBadge(label: String, counter: RecompositionCounter, modifier: Modifier = Modifier) {
    val value = counter.count
    MetricTile(label, value.toString(), modifier.testTag("badge_$label"), alert = value > 5)
}

/** Log simples, mais recente no topo. */
@Composable
fun LogPanel(lines: List<String>, modifier: Modifier = Modifier, title: String = "Log") {
    Card(modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            if (lines.isEmpty()) Text("(vazio)", style = MaterialTheme.typography.bodySmall)
            lines.asReversed().forEach { line ->
                Text(line, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
            }
        }
    }
}
