package dev.hawk0f.clotheshelper.data

import dev.hawk0f.clotheshelper.domain.*

object DemoData {
    val city = City(-1, "Санкт-Петербург (Демо)", "Россия", "", 59.93, 30.33, "Europe/Moscow")
    val items = listOf(
        ClothingItem("demo-white-shirt", "Молочный минималистичный джемпер", Category.TOP, GarmentColor.WHITE, Warmth.MILD, Style.SMART, photoId = "demo:white_shirt.jpg"),
        ClothingItem("demo-black-tshirt", "Чёрная базовая футболка", Category.TOP, GarmentColor.BLACK, Warmth.LIGHT, Style.CASUAL, photoId = "demo:black_tshirt.png"),
        ClothingItem("demo-green-top", "Шалфейный шёлковый блейзер-топ", Category.TOP, GarmentColor.GREEN, Warmth.MILD, Style.CASUAL, photoId = "demo:green_top.jpg"),
        ClothingItem("demo-grey-hoodie", "Серый меланжевый свитшот", Category.TOP, GarmentColor.GRAY, Warmth.MILD, Style.SPORT, photoId = "demo:grey_hoodie.jpg"),
        ClothingItem("demo-grey-trousers", "Шерстяные брюки палаццо", Category.BOTTOM, GarmentColor.GRAY, Warmth.MILD, Style.SMART, photoId = "demo:grey_trousers.jpg"),
        ClothingItem("demo-blue-jeans", "Прямые винтажные джинсы", Category.BOTTOM, GarmentColor.BLUE, Warmth.MILD, Style.CASUAL, photoId = "demo:blue_jeans.jpg"),
        ClothingItem("demo-sport-pants", "Чёрные спортивные брюки", Category.BOTTOM, GarmentColor.BLACK, Warmth.MILD, Style.SPORT, photoId = "demo:sport_pants.jpg"),
        ClothingItem("demo-red-dress", "Алое атласное платье", Category.DRESS, GarmentColor.RED, Warmth.MILD, Style.SMART, photoId = "demo:red_dress.jpg"),
        ClothingItem("demo-blue-dress", "Голубое платье-блейзер", Category.DRESS, GarmentColor.BLUE, Warmth.MILD, Style.SMART, photoId = "demo:blue_dress.jpg"),
        ClothingItem("demo-beige-coat", "Бежевое шерстяное пальто", Category.OUTERWEAR, GarmentColor.BEIGE, Warmth.MILD, Style.SMART, rainSuitable = true, photoId = "demo:beige_coat.jpg"),
        ClothingItem("demo-winter-jacket", "Чёрная кожаная куртка-косуха", Category.OUTERWEAR, GarmentColor.BLACK, Warmth.WARM, Style.CASUAL, rainSuitable = true, photoId = "demo:winter_jacket.jpg"),
        ClothingItem("demo-navy-oxfords", "Синие кожаные лоферы", Category.SHOES, GarmentColor.BLUE, Warmth.MILD, Style.SMART, rainSuitable = true, photoId = "demo:navy_oxfords.png"),
        ClothingItem("demo-brown-boots", "Коричневые кожаные ботинки", Category.SHOES, GarmentColor.BROWN, Warmth.MILD, Style.CASUAL, rainSuitable = true, photoId = "demo:brown_boots.jpg"),
        ClothingItem("demo-white-sneakers", "Минималистичные светлые кеды", Category.SHOES, GarmentColor.WHITE, Warmth.MILD, Style.SPORT, rainSuitable = true, photoId = "demo:white_sneakers.jpg"),
        ClothingItem("demo-black-bag", "Чёрная структурная сумка", Category.ACCESSORY, GarmentColor.BLACK, Warmth.MILD, Style.SMART, rainSuitable = true, photoId = "demo:black_bag.jpg"),
        ClothingItem("demo-wool-scarf", "Серый кашемировый шарф", Category.ACCESSORY, GarmentColor.GRAY, Warmth.WARM, Style.CASUAL, photoId = "demo:wool_scarf.jpg"),
        ClothingItem("demo-watch-black", "Часы на чёрном кожаном ремешке", Category.ACCESSORY, GarmentColor.BLACK, Warmth.MILD, Style.SMART, photoId = "demo:watch_black.jpg"),
        ClothingItem("demo-sunglasses", "Солнцезащитные очки в тонкой оправе", Category.ACCESSORY, GarmentColor.BLACK, Warmth.LIGHT, Style.CASUAL, photoId = "demo:sunglasses.jpg")
    )
    val weather = WeatherConditions(11.0, 60, 4.0, 0)
}
