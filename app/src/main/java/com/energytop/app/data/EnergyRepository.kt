package com.energytop.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.energytop.app.data.EnergyCategory
import com.energytop.app.data.EnergyDrink
import com.energytop.app.data.EnergyRepository
import com.energytop.app.data.PackItem

private enum class MenuTab(val title: String) {
    CATALOG("Каталог"),
    PACK("Пак")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EnergyMenuScreen(
    repository: EnergyRepository,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(MenuTab.CATALOG) }
    var selectedCategory by remember { mutableStateOf(EnergyCategory.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var pack by remember { mutableStateOf<List<PackItem>>(emptyList()) }

    val drinks = remember(selectedCategory, searchQuery) {
        repository.filterDrinks(category = selectedCategory, query = searchQuery)
    }

    val totalCount = pack.sumOf { it.quantity }
    val totalPrice = repository.calculateTotalPrice(pack)
    val totalCaffeine = repository.calculateTotalCaffeine(pack)

    fun addDrink(drink: EnergyDrink) {
        val current = pack.toMutableList()
        val index = current.indexOfFirst { it.drink.id == drink.id }
        if (index >= 0) {
            current[index] = current[index].copy(quantity = current[index].quantity + 1)
        } else {
            current.add(PackItem(drink = drink, quantity = 1))
        }
        pack = current
    }

    fun updateQty(drinkId: Int, delta: Int) {
        val current = pack.toMutableList()
        val index = current.indexOfFirst { it.drink.id == drinkId }
        if (index < 0) return
        val nextQty = current[index].quantity + delta
        if (nextQty <= 0) {
            current.removeAt(index)
        } else {
            current[index] = current[index].copy(quantity = nextQty)
        }
        pack = current
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("EnergyTop", fontWeight = FontWeight.Bold) }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MenuTab.entries.forEach { tab ->
                    val label = if (tab == MenuTab.PACK) "${tab.title} ($totalCount)" else tab.title
                    if (selectedTab == tab) {
                        Button(
                            onClick = { selectedTab = tab },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(label)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { selectedTab = tab },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(label)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            when (selectedTab) {
                MenuTab.CATALOG -> {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Пошук напою") }
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(EnergyCategory.entries) { category ->
                            FilterChip(
                                selected = selectedCategory == category,
                                onClick = { selectedCategory = category },
                                label = { Text(category.label) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(drinks, key = { it.id }) { drink ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = drink.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${drink.priceUah} грн",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = drink.description,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${drink.volumeMl} мл • ${drink.caffeineMg} мг",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        Button(onClick = { addDrink(drink) }) {
                                            Text("+ У пак")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                MenuTab.PACK -> {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Сума: $totalPrice грн", fontWeight = FontWeight.Bold)
                            Text("Кофеїн: $totalCaffeine мг")
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (pack.isEmpty()) {
                        Text("Пак поки порожній.")
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(pack, key = { it.drink.id }) { item ->
                                Card(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.drink.name, fontWeight = FontWeight.Bold)
                                            Text(
                                                "${item.drink.priceUah * item.quantity} грн • ${item.drink.caffeineMg * item.quantity} мг",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            OutlinedButton(
                                                onClick = { updateQty(item.drink.id, -1) },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Text("-")
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("${item.quantity}", fontWeight = FontWeight.Bold)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            OutlinedButton(
                                                onClick = { updateQty(item.drink.id, 1) },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Text("+")
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedButton(
                            onClick = { pack = emptyList() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Очистити пак")
                        }
                    }
                }
            }
        }
    }
}
