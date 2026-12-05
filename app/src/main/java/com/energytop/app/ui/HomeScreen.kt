package com.energytop.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.energytop.app.util.Period

@Composable
fun HomeScreen(vm: MainViewModel, pad: PaddingValues) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val today by vm.today.collectAsStateWithLifecycle()
    val month by vm.month.collectAsStateWithLifecycle()
    val total by vm.total.collectAsStateWithLifecycle()
    val period by vm.period.collectAsStateWithLifecycle()
    val top by vm.topDrinks.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(pad),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Привіт, ${settings.emoji} ${settings.nickname}".replace("  ", " "),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatRow(today, month, total)
            }
        }
        item {
            Text(
                text = "Твій топ напоїв",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Period.entries.forEach { p ->
                    FilterChip(
                        selected = period == p,
                        onClick = { vm.setPeriod(p) },
                        label = { Text(p.label) }
                    )
                }
            }
        }
        if (top.isEmpty()) {
            item {
                Text(
                    text = "Поки порожньо. Відскануй штрихкод своєї першої банки на вкладці «Скан».",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            itemsIndexed(top, key = { _, d -> d.barcode }) { index, d ->
                DrinkRow(
                    rank = index + 1,
                    name = d.name,
                    brand = d.brand,
                    imageUrl = d.imageUrl,
                    trailing = "×${d.cnt}"
                )
            }
        }
    }
}
