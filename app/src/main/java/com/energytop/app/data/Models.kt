package com.energytop.app.data

enum class EnergyCategory(val label: String) {
    ALL("Усі"),
    CITRUS("Цитрус"),
    BERRY("Ягоди / Манго"),
    ZERO("Zero Sugar")
}

data class EnergyDrink(
    val id: Int,
    val name: String,
    val category: EnergyCategory,
    val priceUah: Int,
    val caffeineMg: Int,
    val volumeMl: Int,
    val description: String,
    val ratingScore: Int = 0
)

data class PackItem(
    val drink: EnergyDrink,
    val quantity: Int = 1
)
