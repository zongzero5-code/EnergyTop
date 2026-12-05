package com.energytop.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun CatalogScreen(vm: MainViewModel, pad: PaddingValues) {
    val query by vm.query.collectAsStateWithLifecycle()
    val list by vm.catalog.collectAsStateWithLifecycle()
    val total by vm.drinkCount.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .padding(pad)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = vm::setQuery,
            label = { Text("Пошук напою або бренду") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "У базі: $total",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = vm::refreshCatalog) { Text("Оновити з інтернету") }
        }
        if (list.isEmpty()) {
            Text(
                text = if (total == 0) {
                    "Каталог завантажується з Open Food Facts. Потрібен інтернет, це займе хвилину."
                } else {
                    "Нічого не знайдено"
                },
                style = MaterialTheme.typography.bodyMedium
            )
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(list, key = { it.barcode }) { d ->
                DrinkRow(null, d.name, d.brand, d.imageUrl, null)
            }
        }
    }
}
