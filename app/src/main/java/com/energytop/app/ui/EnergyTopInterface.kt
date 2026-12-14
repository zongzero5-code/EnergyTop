package com.energytop.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.energytop.app.data.EnergyCategory
import com.energytop.app.data.EnergyDrink
import com.energytop.app.data.EnergyRepository
import com.energytop.app.data.PackItem

private object UiPalette {
    val Bg = Color(0xFF0A0D14)
    val Surface = Color(0xFF111622)
    val SurfaceElev = Color(0xFF182032)
    val Accent = Color(0xFF00E5C3)
    val AccentAlt = Color(0xFFFF3B8D)
    val TextMain = Color(0xFFF4F7FC)
    val TextSub = Color(0xFF94A0B8)
    val Border = Color(0x22FFFFFF)
    val OnAccent = Color(0xFF051318)
}

private enum class InterfaceTab(val label: String) {
    CATALOG("Каталог"),
    PACK("Пак"),
    TOP("Топ")
}

@Composable
fun EnergyTopInterface(
    repository: EnergyRepository = remember { EnergyRepository() },
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableStateOf(InterfaceTab.CATALOG) }
    var selectedCategory by remember { mutableStateOf(EnergyCategory.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var pack by remember { mutableStateOf<List<PackItem>>(emptyList()) }

    val allDrinks = remember { repository.getAllDrinks() }

    val filteredDrinks = remember(allDrinks, selectedCategory, searchQuery) {
        repository.filterDrinks(category = selectedCategory, query = searchQuery)
    }

    val topDrinks = remember(allDrinks) {
        allDrinks.sortedByDescending { it.ratingScore }
    }

    val totalCans = remember(pack) { pack.sumOf { it.quantity } }
    val totalPrice = remember(pack) { repository.calculateTotalPrice(pack) }
    val totalCaffeine = remember(pack) { repository.calculateTotalCaffeine(pack) }

    fun addToPack(drink: EnergyDrink) {
        val current = pack.toMutableList()
        val index = current.indexOfFirst { it.drink.id == drink.id }
        if (index >= 0) {
            current[index] = current[index].copy(quantity = current[index].quantity + 1)
        } else {
            current.add(PackItem(drink = drink, quantity = 1))
        }
        pack = current
    }

    fun updateQuantity(drinkId: Int, delta: Int) {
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
        containerColor = UiPalette.Bg,
        topBar = {
            InterfaceTopBar(
                cansCount = totalCans,
                caffeineMg = totalCaffeine,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = UiPalette.Surface,
                tonalElevation = 0.dp
            ) {
                InterfaceTab.entries.forEach { tab ->
                    val title = if (tab == InterfaceTab.PACK && totalCans > 0) {
                        "${tab.label} ($totalCans)"
                    } else {
                        tab.label
                    }
                    NavigationBarItem(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        label = {
                            Text(
                                text = title,
                                fontWeight = if (activeTab == tab) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = UiPalette.Accent,
                            selectedTextColor = UiPalette.Accent,
                            unselectedIconColor = UiPalette.TextSub,
                            unselectedTextColor = UiPalette.TextSub,
                            indicatorColor = UiPalette.SurfaceElev
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            when (activeTab) {
                InterfaceTab.CATALOG -> {
                    CatalogTabContent(
                        drinks = filteredDrinks,
                        selectedCategory = selectedCategory,
                        searchQuery = searchQuery,
                        onCategorySelect = { selectedCategory = it },
                        onSearchChange = { searchQuery = it },
                        onAddDrink = ::addToPack
                    )
                }

                InterfaceTab.PACK -> {
                    PackTabContent(
                        pack = pack,
                        totalPrice = totalPrice,
                        totalCaffeine = totalCaffeine,
                        onChangeQty = ::updateQuantity,
                        onClearPack = { pack = emptyList() },
                        onGoToCatalog = { activeTab = InterfaceTab.CATALOG }
                    )
                }

                InterfaceTab.TOP -> {
                    TopTabContent(
                        drinks = topDrinks,
                        onAddDrink = ::addToPack
                    )
                }
            }
        }
    }
}

@Composable
private fun InterfaceTopBar(
    cansCount: Int,
    caffeineMg: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(UiPalette.Accent)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "EnergyTop",
                color = UiPalette.TextMain,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = UiPalette.Surface,
            border = BorderStroke(1.dp, UiPalette.Border)
        ) {
            Text(
                text = "$cansCount бан. • $caffeineMg мг",
                color = UiPalette.Accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun CatalogTabContent(
    drinks: List<EnergyDrink>,
    selectedCategory: EnergyCategory,
    searchQuery: String,
    onCategorySelect: (EnergyCategory) -> Unit,
    onSearchChange: (String) -> Unit,
    onAddDrink: (EnergyDrink) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            placeholder = { Text("Знайти напій...", color = UiPalette.TextSub) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = UiPalette.Accent,
                unfocusedBorderColor = UiPalette.Border,
                focusedTextColor = UiPalette.TextMain,
                unfocusedTextColor = UiPalette.TextMain,
                cursorColor = UiPalette.Accent,
                focusedContainerColor = UiPalette.Surface,
                unfocusedContainerColor = UiPalette.Surface
            )
        )

        Spacer(modifier = Modifier.height(10.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(EnergyCategory.entries) { category ->
                val isSelected = selectedCategory == category
                FilterChip(
                    selected = isSelected,
                    onClick = { onCategorySelect(category) },
                    label = { Text(category.label) },
                    shape = RoundedCornerShape(999.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = UiPalette.Surface,
                        labelColor = UiPalette.TextSub,
                        selectedContainerColor = UiPalette.SurfaceElev,
                        selectedLabelColor = UiPalette.Accent
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = UiPalette.Border,
                        selectedBorderColor = UiPalette.Accent
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (drinks.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text("За цим фільтром напоїв немає", color = UiPalette.TextSub)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(drinks, key = { it.id }) { drink ->
                    DrinkItemCard(
                        drink = drink,
                        rank = null,
                        onAdd = { onAddDrink(drink) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PackTabContent(
    pack: List<PackItem>,
    totalPrice: Int,
    totalCaffeine: Int,
    onChangeQty: (Int, Int) -> Unit,
    onClearPack: () -> Unit,
    onGoToCatalog: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = UiPalette.Surface,
            border = BorderStroke(1.dp, UiPalette.Border)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("СУМА ПАКУ", color = UiPalette.TextSub, fontSize = 11.sp)
                    Text(
                        text = "$totalPrice грн",
                        color = UiPalette.Accent,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("КОФЕЇН", color = UiPalette.TextSub, fontSize = 11.sp)
                    Text(
                        text = "$totalCaffeine мг",
                        color = UiPalette.AccentAlt,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (pack.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("Пак поки порожній", color = UiPalette.TextSub)
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onGoToCatalog,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = UiPalette.Accent,
                        contentColor = UiPalette.OnAccent
                    )
                ) {
                    Text("Перейти в каталог", fontWeight = FontWeight.Bold)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(pack, key = { it.drink.id }) { item ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = UiPalette.Surface,
                        border = BorderStroke(1.dp, UiPalette.Border)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.drink.name,
                                    color = UiPalette.TextMain,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${item.drink.priceUah * item.quantity} грн • ${item.drink.caffeineMg * item.quantity} мг",
                                    color = UiPalette.TextSub,
                                    fontSize = 12.sp
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedButton(
                                    onClick = { onChangeQty(item.drink.id, -1) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("-", color = UiPalette.TextMain)
                                }
                                Text(
                                    text = "${item.quantity}",
                                    color = UiPalette.Accent,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp)
                                )
                                OutlinedButton(
                                    onClick = { onChangeQty(item.drink.id, 1) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("+", color = UiPalette.TextMain)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = onClearPack,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, UiPalette.AccentAlt)
            ) {
                Text("Очистити пак", color = UiPalette.AccentAlt, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun TopTabContent(
    drinks: List<EnergyDrink>,
    onAddDrink: (EnergyDrink) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(drinks.size) { index ->
            val drink = drinks[index]
            DrinkItemCard(
                drink = drink,
                rank = index + 1,
                onAdd = { onAddDrink(drink) }
            )
        }
    }
}

@Composable
private fun DrinkItemCard(
    drink: EnergyDrink,
    rank: Int?,
    onAdd: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = UiPalette.Surface,
        border = BorderStroke(1.dp, UiPalette.Border)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val titleText = if (rank != null) "#$rank ${drink.name}" else drink.name
                Text(
                    text = titleText,
                    color = UiPalette.TextMain,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${drink.priceUah} грн",
                    color = UiPalette.Accent,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = drink.description,
                color = UiPalette.TextSub,
                fontSize = 13.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${drink.volumeMl} мл • ${drink.caffeineMg} мг • ★ ${drink.ratingScore}",
                    color = UiPalette.TextSub,
                    fontSize = 12.sp
                )
                Button(
                    onClick = onAdd,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = UiPalette.SurfaceElev,
                        contentColor = UiPalette.Accent
                    )
                ) {
                    Text("+ У пак", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}
