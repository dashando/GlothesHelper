package dev.hawk0f.clotheshelper.domain

import dev.hawk0f.clotheshelper.data.DemoData
import kotlin.test.*

class RecommendationTest {
    private val recommender = RulesOutfitRecommender()
    private fun item(
        id: String,
        category: Category,
        warmth: Warmth = Warmth.MILD,
        style: Style = Style.CASUAL,
        rain: Boolean = false,
        color: GarmentColor = GarmentColor.BLUE
    ) = ClothingItem(id, id, category, color, warmth, style, rain)

    private fun weather(temperature: Double, rain: Int = 0, wind: Double = 0.0) =
        WeatherConditions(temperature, rain, wind, 0)

    @Test
    fun emptyWardrobeReportsMissingCategories() {
        val result = recommender.recommend(emptyList(), weather(20.0), Occasion.STUDY)
        assertTrue(result.outfits.isEmpty())
        assertEquals(setOf(Category.TOP, Category.BOTTOM, Category.SHOES), result.missing)
    }

    @Test
    fun dressReplacesBothTopAndBottom() {
        val result = recommender.recommend(
            listOf(item("dress", Category.DRESS), item("shoes", Category.SHOES)),
            weather(20.0),
            Occasion.DATE
        )
        assertEquals(setOf(Category.DRESS, Category.SHOES), result.outfits.single().items.map { it.category }.toSet())
        assertTrue(result.missing.isEmpty())
    }

    @Test
    fun coldRequiresWarmClothesAndOuterwear() {
        val clothes = listOf(
            item("top", Category.TOP, Warmth.INSULATED),
            item("bottom", Category.BOTTOM, Warmth.INSULATED),
            item("shoes", Category.SHOES, Warmth.INSULATED)
        )
        assertEquals(setOf(Category.OUTERWEAR), recommender.recommend(clothes, weather(-10.0), Occasion.WALK).missing)
        val withCoat = clothes + item("coat", Category.OUTERWEAR, Warmth.INSULATED)
        assertEquals(4, recommender.recommend(withCoat, weather(-10.0), Occasion.WALK).outfits.single().items.size)
    }

    @Test
    fun heatRejectsWinterThings() {
        val clothes = listOf(
            item("top", Category.TOP, Warmth.LIGHT),
            item("bottom", Category.BOTTOM, Warmth.LIGHT),
            item("winter-shoes", Category.SHOES, Warmth.INSULATED)
        )
        assertEquals(setOf(Category.SHOES), recommender.recommend(clothes, weather(32.0), Occasion.WALK).missing)
    }

    @Test
    fun rainRequiresSuitableShoesAndCoat() {
        val clothes = listOf(
            item("top", Category.TOP),
            item("bottom", Category.BOTTOM),
            item("shoes", Category.SHOES),
            item("coat", Category.OUTERWEAR)
        )
        val result = recommender.recommend(clothes, weather(15.0, 80), Occasion.WALK)
        assertEquals(setOf(Category.SHOES, Category.OUTERWEAR), result.missing)
        val protected = clothes.map { it.copy(rainSuitable = true) }
        assertTrue(recommender.recommend(protected, weather(15.0, 80), Occasion.WALK).outfits.single().reasons.any { it.contains("дождя") })
    }

    @Test
    fun gymUsesSportItemsAtIndoorTemperature() {
        val clothes = listOf(
            item("sport-top", Category.TOP, Warmth.LIGHT, Style.SPORT),
            item("sport-bottom", Category.BOTTOM, Warmth.LIGHT, Style.SPORT),
            item("sport-shoes", Category.SHOES, Warmth.LIGHT, Style.SPORT),
            item("coat", Category.OUTERWEAR, Warmth.WARM)
        )
        assertEquals(1, recommender.recommend(clothes, weather(5.0), Occasion.GYM).outfits.size)
        assertTrue(recommender.recommend(clothes, weather(22.0), Occasion.WORK).outfits.isEmpty())
    }

    @Test
    fun returnsAtMostThreeDistinctExistingOutfits() {
        val clothes = listOf(
            item("top-1", Category.TOP),
            item("top-2", Category.TOP),
            item("bottom-1", Category.BOTTOM),
            item("bottom-2", Category.BOTTOM),
            item("shoe-1", Category.SHOES),
            item("shoe-2", Category.SHOES)
        )
        val outfits = recommender.recommend(clothes, weather(20.0), Occasion.STUDY).outfits
        assertEquals(3, outfits.size)
        assertEquals(3, outfits.map { outfit -> outfit.items.map { it.id }.toSet() }.distinct().size)
        assertTrue(outfits.flatMap { it.items }.all { it in clothes })
    }

    @Test
    fun occasionsProduceDistinctOutfits() {
        val w = weather(16.0, rain = 0, wind = 3.0)
        val workTop = recommender.recommend(DemoData.items, w, Occasion.WORK).outfits.first().items.map { it.id }.toSet()
        val dateTop = recommender.recommend(DemoData.items, w, Occasion.DATE).outfits.first().items.map { it.id }.toSet()
        val studyTop = recommender.recommend(DemoData.items, w, Occasion.STUDY).outfits.first().items.map { it.id }.toSet()
        val walkTop = recommender.recommend(DemoData.items, w, Occasion.WALK).outfits.first().items.map { it.id }.toSet()

        assertEquals(4, setOf(workTop, dateTop, studyTop, walkTop).size, "Work, Date, Study, Walk must produce distinct primary outfits")
        assertTrue("demo-red-dress" in dateTop || "demo-blue-dress" in dateTop, "Date outfit should prioritize dress")
        assertTrue("demo-white-shirt" in workTop, "Work outfit should prioritize classic shirt")
    }

    @Test
    fun accessoriesParticipateInOutfits() {
        val w = weather(6.0, rain = 80, wind = 12.0)
        val result = recommender.recommend(DemoData.items, w, Occasion.WORK)
        assertTrue(result.outfits.isNotEmpty())
        assertTrue(result.outfits.first().items.any { it.category == Category.ACCESSORY })
        assertTrue(result.outfits.first().reasons.any { it.contains("Аксессуар") || it.contains("аксессуар") })
    }
}
