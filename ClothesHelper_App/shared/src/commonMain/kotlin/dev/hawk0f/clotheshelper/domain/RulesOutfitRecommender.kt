package dev.hawk0f.clotheshelper.domain

class RulesOutfitRecommender : OutfitRecommender {
    override fun recommend(items: List<ClothingItem>, weather: WeatherConditions, occasion: Occasion): RecommendationResult {
        val needsCoat = weather.apparentTemperature < 12 || weather.rainy || weather.windSpeed >= 12

        fun fitsThermal(item: ClothingItem): Boolean {
            if (item.category == Category.ACCESSORY) {
                return when {
                    weather.rainy && item.rainSuitable -> true
                    item.warmth == Warmth.INSULATED || item.warmth == Warmth.WARM ->
                        weather.apparentTemperature < 12.0 || weather.windSpeed >= 10.0
                    item.warmth == Warmth.LIGHT -> weather.apparentTemperature >= 12.0
                    else -> weather.apparentTemperature in -10.0..38.0
                }
            }
            val temperature = if (occasion == Occasion.GYM && item.category != Category.OUTERWEAR) 22.0 else weather.apparentTemperature
            return temperature in item.warmth.minimum..item.warmth.maximum
        }

        fun fitsStyle(item: ClothingItem): Boolean = when (occasion) {
            Occasion.GYM -> item.category == Category.OUTERWEAR || item.style == Style.SPORT
            Occasion.WORK, Occasion.DATE, Occasion.STUDY -> item.style != Style.SPORT
            Occasion.WALK -> true
        }

        fun fitsRain(item: ClothingItem): Boolean =
            !weather.rainy || item.category !in setOf(Category.OUTERWEAR, Category.SHOES) || item.rainSuitable

        fun fits(item: ClothingItem): Boolean = fitsThermal(item) && fitsStyle(item) && fitsRain(item)

        val byCategory = items.filter(::fits)
            .sortedWith(compareByDescending<ClothingItem> { occasionItemAffinity(it, occasion, weather) }.thenBy { it.id })
            .groupBy { it.category }
            .mapValues { it.value.take(12) }

        fun available(category: Category) = byCategory[category].orEmpty()

        val tops = available(Category.TOP)
        val bottoms = available(Category.BOTTOM)
        val dresses = if (occasion == Occasion.GYM) emptyList() else available(Category.DRESS)
        val shoes = available(Category.SHOES)
        val coats = if (needsCoat) available(Category.OUTERWEAR) else emptyList()
        val accessories = available(Category.ACCESSORY)

        val missing = mutableSetOf<Category>()
        if (dresses.isEmpty()) {
            if (tops.isEmpty()) missing.add(Category.TOP)
            if (bottoms.isEmpty()) missing.add(Category.BOTTOM)
        }
        if (shoes.isEmpty()) missing.add(Category.SHOES)
        if (needsCoat && coats.isEmpty()) missing.add(Category.OUTERWEAR)
        if (missing.isNotEmpty()) return RecommendationResult(emptyList(), missing)

        val bases = buildList {
            tops.forEach { top -> bottoms.forEach { bottom -> add(listOf(top, bottom)) } }
            dresses.forEach { add(listOf(it)) }
        }

        val candidates = buildList {
            bases.forEach { base ->
                shoes.forEach { shoe ->
                    val layers = if (needsCoat) coats.map { listOf(it) } else listOf(emptyList())
                    layers.forEach { layer ->
                        val coreClothes = base + shoe + layer
                        val accessoryOptions: List<List<ClothingItem>> = if (accessories.isEmpty()) {
                            listOf(emptyList())
                        } else {
                            accessories
                                .sortedByDescending { accessoryAffinity(it, coreClothes, occasion, weather) }
                                .take(3)
                                .map { listOf(it) }
                        }
                        accessoryOptions.forEach { accLayer ->
                            val clothes = coreClothes + accLayer
                            val harmony = colorHarmony(clothes)
                            val occasionScore = occasionOutfitScore(clothes, occasion, weather)
                            val styleConsistency = styleConsistencyScore(clothes, occasion)
                            val accScore = accLayer.sumOf { accessoryAffinity(it, coreClothes, occasion, weather) }
                            val totalScore = 100 + occasionScore + styleConsistency + harmony + accScore
                            val reasons = buildReasons(clothes, accLayer.firstOrNull(), occasion, weather, needsCoat, harmony)
                            add(Outfit(clothes, reasons, totalScore))
                        }
                    }
                }
            }
        }.sortedWith(compareByDescending<Outfit> { it.score }.thenBy { it.items.joinToString { item -> item.id } })

        val selected = mutableListOf<Outfit>()
        val remaining = candidates.toMutableList()
        while (selected.size < 3 && remaining.isNotEmpty()) {
            val next = remaining.maxBy { candidate ->
                val coreOverlapPenalty = selected.sumOf { previous ->
                    candidate.items.count { item ->
                        item.category != Category.ACCESSORY && previous.items.any { it.id == item.id }
                    } * 12 +
                    candidate.items.count { item ->
                        item.category == Category.ACCESSORY && previous.items.any { it.id == item.id }
                    } * 5
                }
                candidate.score - coreOverlapPenalty
            }
            if (selected.none { prev -> prev.items.map { it.id }.toSet() == next.items.map { it.id }.toSet() }) {
                selected.add(next)
            }
            remaining.remove(next)
        }
        return RecommendationResult(selected, emptySet())
    }

    private fun occasionItemAffinity(item: ClothingItem, occasion: Occasion, weather: WeatherConditions): Int {
        var score = 0
        when (occasion) {
            Occasion.WORK -> {
                score += when (item.style) {
                    Style.SMART -> 28
                    Style.CASUAL -> -6
                    Style.SPORT -> -40
                }
                if (item.color in setOf(GarmentColor.BLACK, GarmentColor.WHITE, GarmentColor.GRAY, GarmentColor.BEIGE, GarmentColor.BLUE, GarmentColor.BROWN)) score += 10
                if (item.color in setOf(GarmentColor.YELLOW, GarmentColor.PINK)) score -= 6
            }
            Occasion.DATE -> {
                score += when (item.style) {
                    Style.SMART -> 20
                    Style.CASUAL -> 6
                    Style.SPORT -> -40
                }
                if (item.category == Category.DRESS) score += 26
                if (item.color in setOf(GarmentColor.RED, GarmentColor.PINK, GarmentColor.PURPLE, GarmentColor.BLACK, GarmentColor.WHITE, GarmentColor.BEIGE)) score += 12
            }
            Occasion.STUDY -> {
                score += when (item.style) {
                    Style.CASUAL -> 18
                    Style.SMART -> 10
                    Style.SPORT -> -30
                }
                if (item.category == Category.DRESS) score -= 4
                if (item.color in setOf(GarmentColor.BLUE, GarmentColor.GREEN, GarmentColor.BEIGE, GarmentColor.GRAY, GarmentColor.BLACK, GarmentColor.WHITE)) score += 8
            }
            Occasion.WALK -> {
                score += when (item.style) {
                    Style.CASUAL -> 22
                    Style.SPORT -> 14
                    Style.SMART -> -6
                }
                if (item.category == Category.DRESS) score -= 8
                if (weather.rainy && item.rainSuitable) score += 10
            }
            Occasion.GYM -> {
                score += if (item.style == Style.SPORT) 30 else 0
            }
        }
        return score
    }

    private fun occasionOutfitScore(clothes: List<ClothingItem>, occasion: Occasion, weather: WeatherConditions): Int {
        var score = clothes.sumOf { occasionItemAffinity(it, occasion, weather) }
        val hasDress = clothes.any { it.category == Category.DRESS }
        val allSmart = clothes.filter { it.category != Category.ACCESSORY }.all { it.style == Style.SMART }
        val hasCasual = clothes.any { it.style == Style.CASUAL }
        val hasSmart = clothes.any { it.style == Style.SMART }

        when (occasion) {
            Occasion.WORK -> {
                if (allSmart) score += 20
                if (hasDress && clothes.first { it.category == Category.DRESS }.style == Style.SMART) score += 10
            }
            Occasion.DATE -> {
                if (hasDress) score += 22
                if (clothes.any { it.color in setOf(GarmentColor.RED, GarmentColor.PINK, GarmentColor.PURPLE) }) score += 10
            }
            Occasion.STUDY -> {
                if (hasCasual && hasSmart) score += 14 // Smart-casual layering bonus
                if (!hasDress) score += 6
            }
            Occasion.WALK -> {
                if (clothes.filter { it.category != Category.OUTERWEAR }.all { it.style != Style.SMART }) score += 14
            }
            Occasion.GYM -> Unit
        }
        return score
    }

    private fun styleConsistencyScore(clothes: List<ClothingItem>, occasion: Occasion): Int {
        val core = clothes.filter { it.category != Category.ACCESSORY }
        val distinctStyles = core.map { it.style }.distinct().size
        return when {
            occasion == Occasion.STUDY && distinctStyles == 2 && core.all { it.style != Style.SPORT } -> 12
            distinctStyles == 1 -> 14
            else -> 2
        }
    }

    private fun accessoryAffinity(
        accessory: ClothingItem,
        coreClothes: List<ClothingItem>,
        occasion: Occasion,
        weather: WeatherConditions
    ): Int {
        var score = 0
        if (weather.rainy && accessory.rainSuitable) score += 24
        if ((weather.apparentTemperature < 10.0 || weather.windSpeed >= 10.0) &&
            accessory.warmth in setOf(Warmth.WARM, Warmth.INSULATED)
        ) score += 20
        if (weather.apparentTemperature >= 18.0 && accessory.warmth == Warmth.LIGHT) score += 10

        score += when (occasion) {
            Occasion.WORK -> if (accessory.style == Style.SMART) 16 else 2
            Occasion.DATE -> if (accessory.style == Style.SMART) 14 else 6
            Occasion.STUDY -> if (accessory.style == Style.CASUAL) 14 else 8
            Occasion.WALK -> if (accessory.style in setOf(Style.CASUAL, Style.SPORT)) 14 else 2
            Occasion.GYM -> if (accessory.style == Style.SPORT) 18 else 0
        }
        val neutral = setOf(GarmentColor.BLACK, GarmentColor.WHITE, GarmentColor.GRAY, GarmentColor.BEIGE, GarmentColor.BROWN)
        if (accessory.color in neutral || coreClothes.any { it.color == accessory.color }) score += 8
        return score
    }

    private fun buildReasons(
        clothes: List<ClothingItem>,
        accessory: ClothingItem?,
        occasion: Occasion,
        weather: WeatherConditions,
        needsCoat: Boolean,
        harmony: Int
    ): List<String> = buildList {
        add(
            when (occasion) {
                Occasion.WORK -> "Деловой дресс-код: строгие фасоны и сдержанная палитра для работы"
                Occasion.DATE -> "Свидание: выразительный силуэт и акцентное сочетание оттенков"
                Occasion.STUDY -> "Учёба: практичный smart-casual комплект для комфортного дня"
                Occasion.WALK -> "Прогулка: свободная посадка и удобная обувь на каждый день"
                Occasion.GYM -> "Спортзал: спортивные вещи для тренировки в помещении"
            }
        )
        add("Учтена ощущаемая температура ${weather.apparentTemperature.toInt()} °C и ветер ${weather.windSpeed.toInt()} м/с")
        if (needsCoat) add("Добавлена верхняя одежда для защиты от прохлады, ветра или осадков")
        if (weather.rainy) add("Обувь и верхняя одежда пригодны для дождя")
        if (accessory != null) {
            add(
                when {
                    weather.rainy && accessory.rainSuitable -> "Аксессуар «${accessory.name}» защитит от дождя"
                    (weather.apparentTemperature < 10.0 || weather.windSpeed >= 10.0) &&
                        accessory.warmth in setOf(Warmth.WARM, Warmth.INSULATED) ->
                        "Тёплый аксессуар «${accessory.name}» добавлен для защиты от холода и ветра"
                    else -> "Аксессуар «${accessory.name}» завершает образ по стилю и цвету"
                }
            )
        }
        if (harmony >= 15) add("Цвета гармонично сбалансированы по правилам палитры")
        if (weather.manual) add("Использованы погодные условия, введённые вручную")
    }

    private fun colorHarmony(items: List<ClothingItem>): Int {
        val neutral = setOf(GarmentColor.BLACK, GarmentColor.WHITE, GarmentColor.GRAY, GarmentColor.BEIGE)
        val accents = items.map { it.color }.filter { it !in neutral }.distinct()
        return when {
            accents.size <= 1 -> 20
            accents.toSet() in listOf(
                setOf(GarmentColor.BLUE, GarmentColor.BROWN),
                setOf(GarmentColor.GREEN, GarmentColor.BROWN),
                setOf(GarmentColor.BLUE, GarmentColor.PINK),
                setOf(GarmentColor.RED, GarmentColor.BLUE),
                setOf(GarmentColor.PURPLE, GarmentColor.PINK)
            ) -> 15
            accents.size == 2 -> 6
            else -> 0
        }
    }
}
