package com.energytop.app.data

class EnergyRepository {
    private val catalog: List<EnergyDrink> = listOf(
        EnergyDrink(
            id = 1,
            name = "Red Bull Pink Edition",
            category = EnergyCategory.BERRY,
            priceUah = 62,
            caffeineMg = 80,
            volumeMl = 250,
            description = "Ягідний профіль і класичний драйв.",
            ratingScore = 100
        ),
        EnergyDrink(
            id = 2,
            name = "Monster Original",
            category = EnergyCategory.CITRUS,
            priceUah = 65,
            caffeineMg = 160,
            volumeMl = 500,
            description = "Класичний смак із цукром і високим зарядом кофеїну.",
            ratingScore = 95
        ),
        EnergyDrink(
            id = 3,
            name = "Monster Limited",
            category = EnergyCategory.BERRY,
            priceUah = 68,
            caffeineMg = 150,
            volumeMl = 500,
            description = "Лімітована серія з яскравим смаком.",
            ratingScore = 88
        ),
        EnergyDrink(
            id = 4,
            name = "Red Bull Limited",
            category = EnergyCategory.CITRUS,
            priceUah = 64,
            caffeineMg = 80,
            volumeMl = 250,
            description = "Лімітований випуск у компактній банці.",
            ratingScore = 85
        ),
        EnergyDrink(
            id = 5,
            name = "Hell Classic",
            category = EnergyCategory.CITRUS,
            priceUah = 38,
            caffeineMg = 160,
            volumeMl = 250,
            description = "Щоденний варіант із різким цитрусово-фруктовим смаком.",
            ratingScore = 78
        ),
        EnergyDrink(
            id = 6,
            name = "Non Stop Original",
            category = EnergyCategory.BERRY,
            priceUah = 36,
            caffeineMg = 160,
            volumeMl = 500,
            description = "Базовий знайомий смак у великому об'ємі.",
            ratingScore = 74
        )
    )

    fun getAllDrinks(): List<EnergyDrink> = catalog

    fun filterDrinks(
        category: EnergyCategory = EnergyCategory.ALL,
        query: String = ""
    ): List<EnergyDrink> {
        val cleanQuery = query.trim().lowercase()
        return catalog.filter { drink ->
            val matchesCategory = category == EnergyCategory.ALL || drink.category == category
            val matchesQuery = cleanQuery.isEmpty() ||
                drink.name.lowercase().contains(cleanQuery) ||
                drink.description.lowercase().contains(cleanQuery)
            matchesCategory && matchesQuery
        }
    }

    fun calculateTotalPrice(pack: List<PackItem>): Int =
        pack.sumOf { it.drink.priceUah * it.quantity }

    fun calculateTotalCaffeine(pack: List<PackItem>): Int =
        pack.sumOf { it.drink.caffeineMg * it.quantity }
}
