package dev.hawk0f.clotheshelper.data

import dev.hawk0f.clotheshelper.domain.*
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

object SeasonTrendsCatalog {
    private data class SeasonTemplate(
        val headline: String,
        val summary: String,
        val palette: List<TrendColor>,
        val keyPieces: List<String>,
        val looks: List<TrendLook>
    )

    private val templates: Map<Season, SeasonTemplate> = mapOf(
        Season.WINTER to SeasonTemplate(
            headline = "Тихая роскошь, бордо и многослойная шерсть",
            summary = "Зимний фокус сместился на глубокие винные акценты, оттенки горького шоколада и тёплый тауп в сочетании с кашемиром и структурным кроем.",
            palette = listOf(
                TrendColor("Бургунди и винный", 0x6E1F2A, GarmentColor.RED, "Главный акцент зимы для платьев, сумок и помады"),
                TrendColor("Горький шоколад", 0x4B3429, GarmentColor.BROWN, "Глубокая альтернатива чёрному в коже и обуви"),
                TrendColor("Кемел и тауп", 0xC9AD88, GarmentColor.BEIGE, "Мягкая база для длинных пальто и кашемира"),
                TrendColor("Графитовый меланж", 0x5D6066, GarmentColor.GRAY, "Холодный нейтральный тон для шерстяных брюк и шарфов")
            ),
            keyPieces = listOf(
                "Длинное шерстяное пальто с поясом в оттенке кемел или тауп",
                "Атласное платье цвета бордо для вечерних выходов",
                "Кожаная косуха или утеплённый жакет в многослойных образах",
                "Кашемировый шарф с бахромой и структурная сумка-тоут",
                "Кожаные ботинки-челси и минималистичные часы"
            ),
            looks = listOf(
                TrendLook(
                    id = "win-taupe",
                    title = "Тауп и структурный жакет",
                    subtitle = "Архитектурный жакет на запáх, сумка-тоут и контрастная обувь",
                    tags = listOf("Quiet Luxury", "Работа", "Тауп"),
                    keyItems = listOf("Жакет на запáх", "Структурная сумка", "Лоферы или лодочки"),
                    colors = listOf(GarmentColor.BEIGE, GarmentColor.BROWN, GarmentColor.BLACK),
                    occasion = Occasion.WORK,
                    suggestedCategory = Category.OUTERWEAR,
                    photoId = "trend:trend_winter_taupe.jpg",
                    sourceLabel = "Pinterest · Quiet Luxury"
                ),
                TrendLook(
                    id = "win-burgundy",
                    title = "Глубокий бордо на выход",
                    subtitle = "Драпированный шёлк в винном тоне для свиданий и зимних вечеров",
                    tags = listOf("Bordeaux", "Свидание", "Шёлк"),
                    keyItems = listOf("Бордовое платье", "Чёрная или винная сумка", "Каблук или ботильоны"),
                    colors = listOf(GarmentColor.RED, GarmentColor.BLACK),
                    occasion = Occasion.DATE,
                    suggestedCategory = Category.DRESS,
                    photoId = "trend:trend_winter_burgundy.jpg",
                    sourceLabel = "Pinterest · Evening Edit"
                ),
                TrendLook(
                    id = "win-camel",
                    title = "Кемел и кашемир",
                    subtitle = "Тёплое шерстяное пальто поверх чёрной водолазки или джемпера",
                    tags = listOf("Camel Coat", "Учёба", "Прогулка"),
                    keyItems = listOf("Шерстяное пальто", "Тёмные брюки", "Кашемировый шарф"),
                    colors = listOf(GarmentColor.BEIGE, GarmentColor.BLACK, GarmentColor.GRAY),
                    occasion = Occasion.STUDY,
                    suggestedCategory = Category.OUTERWEAR,
                    photoId = "demo:beige_coat.jpg",
                    sourceLabel = "Pinterest · Winter Capsule"
                )
            )
        ),
        Season.SPRING to SeasonTemplate(
            headline = "Шалфейный шёлк, небесный голубой и лёгкий крой",
            summary = "Весной палитра становится воздушной: на первый план выходят приглушённый шалфей, пастельный голубой и сливочный экрю.",
            palette = listOf(
                TrendColor("Шалфейный зелёный", 0x7E9680, GarmentColor.GREEN, "Свежий природный тон для жакетов, блуз и платьев"),
                TrendColor("Небесно-голубой", 0x82B0D2, GarmentColor.BLUE, "Воздушный пастельный акцент в сатине и рубашках"),
                TrendColor("Сливочный экрю", 0xF2EDE2, GarmentColor.WHITE, "Мягкая светлая база под любую палитру"),
                TrendColor("Пыльная роза", 0xC4949B, GarmentColor.PINK, "Деликатный акцент в вечерних деталях и аксессуарах")
            ),
            keyPieces = listOf(
                "Шёлковое платье или блейзер в оттенке шалфей и олива",
                "Двубортное платье-жакет или рубашка пастельно-голубого тона",
                "Прямые винтажные джинсы со светлым трикотажем",
                "Лёгкий бежевый тренч и белые кожаные кеды"
            ),
            looks = listOf(
                TrendLook(
                    id = "spr-sage",
                    title = "Шалфей и олива в шёлке",
                    subtitle = "Монохромный образ в природных оттенках с мягким поясом",
                    tags = listOf("Sage Green", "Свидание", "Шёлк"),
                    keyItems = listOf("Шалфейный верх или платье", "Оливковая сумка", "Замшевая обувь"),
                    colors = listOf(GarmentColor.GREEN, GarmentColor.BEIGE),
                    occasion = Occasion.DATE,
                    suggestedCategory = Category.TOP,
                    photoId = "trend:trend_spring_sage.jpg",
                    sourceLabel = "Pinterest · Spring Pastel"
                ),
                TrendLook(
                    id = "spr-sky",
                    title = "Небесно-голубой силуэт",
                    subtitle = "Приталенный сатиновый крой с отложным воротником и воланом",
                    tags = listOf("Sky Blue", "Работа", "Учёба"),
                    keyItems = listOf("Голубое платье-блейзер", "Лаконичная сумка", "Светлые аксессуары"),
                    colors = listOf(GarmentColor.BLUE, GarmentColor.WHITE),
                    occasion = Occasion.WORK,
                    suggestedCategory = Category.DRESS,
                    photoId = "trend:trend_spring_sky.jpg",
                    sourceLabel = "Pinterest · Pastel Tailoring"
                ),
                TrendLook(
                    id = "spr-ecru",
                    title = "Сливочный деним на каждый день",
                    subtitle = "Молочный джемпер, прямые джинсы и светлые кеды для прогулок",
                    tags = listOf("Ecru", "Прогулка", "База"),
                    keyItems = listOf("Молочный джемпер", "Прямые джинсы", "Светлые кеды"),
                    colors = listOf(GarmentColor.WHITE, GarmentColor.BLUE),
                    occasion = Occasion.WALK,
                    suggestedCategory = Category.TOP,
                    photoId = "demo:white_shirt.jpg",
                    sourceLabel = "Pinterest · Scandi Minimal"
                )
            )
        ),
        Season.SUMMER to SeasonTemplate(
            headline = "Прованский лён, терракотовый закат и невесомый силуэт",
            summary = "Летом доминируют дышащие натуральные ткани, светлые кремовые основы и тёплая терракота с плетёными и кожаными фактурами.",
            palette = listOf(
                TrendColor("Тёплая терракота", 0xB85D3B, GarmentColor.RED, "Выразительный закатный оттенок для шёлка и сатина"),
                TrendColor("Молочный лён", 0xF5F0E6, GarmentColor.WHITE, "Базовый цвет лета для платьев и лёгких топов"),
                TrendColor("Персиковый нюд", 0xDEC2A2, GarmentColor.BEIGE, "Мягкий нейтральный тон для обуви и мини-сумок"),
                TrendColor("Морской деним", 0x4F7AA6, GarmentColor.BLUE, "Освежающий контраст к белому и бежевому")
            ),
            keyPieces = listOf(
                "Лёгкое платье на пуговицах с цветочным или льняным рисунком",
                "Шёлковое платье на запáх в оттенке терракоты или бронзы",
                "Базовая хлопковая футболка и свободные дышащие брюки",
                "Солнцезащитные очки и лёгкие кожаные кеды"
            ),
            looks = listOf(
                TrendLook(
                    id = "sum-provence",
                    title = "Кремовый прованс и пудра",
                    subtitle = "Воздушное платье миди на пуговицах с тёплыми нюдовыми деталями",
                    tags = listOf("Summer Linen", "Прогулка", "Романтика"),
                    keyItems = listOf("Светлое платье", "Пудровая мини-сумка", "Лёгкая обувь"),
                    colors = listOf(GarmentColor.WHITE, GarmentColor.PINK, GarmentColor.BEIGE),
                    occasion = Occasion.WALK,
                    suggestedCategory = Category.DRESS,
                    photoId = "trend:trend_summer_provence.jpg",
                    sourceLabel = "Pinterest · Riviera Summer"
                ),
                TrendLook(
                    id = "sum-terracotta",
                    title = "Закатный шёлк и терракота",
                    subtitle = "Струящийся фасон с акцентом на талии для летнего вечера",
                    tags = listOf("Terracotta", "Свидание", "Вечер"),
                    keyItems = listOf("Атласное платье", "Золотые акценты", "Босоножки или мюли"),
                    colors = listOf(GarmentColor.BROWN, GarmentColor.RED, GarmentColor.BEIGE),
                    occasion = Occasion.DATE,
                    suggestedCategory = Category.DRESS,
                    photoId = "trend:trend_summer_terracotta.jpg",
                    sourceLabel = "Pinterest · Sunset Silk"
                ),
                TrendLook(
                    id = "sum-mono",
                    title = "Летний смарт-кэжуал",
                    subtitle = "Тёмная футболка, светлые кеды и солнцезащитные очки",
                    tags = listOf("Smart Casual", "Учёба", "Город"),
                    keyItems = listOf("Базовая футболка", "Очки", "Светлые кеды"),
                    colors = listOf(GarmentColor.BLACK, GarmentColor.WHITE),
                    occasion = Occasion.STUDY,
                    suggestedCategory = Category.ACCESSORY,
                    photoId = "demo:sunglasses.jpg",
                    sourceLabel = "Pinterest · City Summer"
                )
            )
        ),
        Season.AUTUMN to SeasonTemplate(
            headline = "Жареный эспрессо, карминовый шёлк и фактурная кожа",
            summary = "Осенние тренды строятся на согретых кофейных оттенках, матовой коже, строгих жакетах и выразительных рубиновых акцентах.",
            palette = listOf(
                TrendColor("Жареный эспрессо", 0x4E3629, GarmentColor.BROWN, "Ключевой тёмный оттенок осени для жакетов и челси"),
                TrendColor("Кармин и рубин", 0x8F2430, GarmentColor.RED, "Насыщенный красный акцент в шёлковых и трикотажных вещах"),
                TrendColor("Оливковый мох", 0x667054, GarmentColor.GREEN, "Благородный природный тон для многослойности"),
                TrendColor("Тёплый серый", 0x8C8781, GarmentColor.GRAY, "Мягкая шерстяная основа для офисных образов")
            ),
            keyPieces = listOf(
                "Приталенный жакет цвета эспрессо с шёлковым топом",
                "Кожаная куртка-косуха для прохладных и дождливых дней",
                "Драпированное платье оттенка кармин с бахромой",
                "Коричневые челси и структурная кожаная сумка"
            ),
            looks = listOf(
                TrendLook(
                    id = "aut-espresso",
                    title = "Эспрессо и графитовый блейзер",
                    subtitle = "Лаконичный жакет, шёлковый топ цвета мокко и чёрная сумка-тоут",
                    tags = listOf("Espresso", "Работа", "Old Money"),
                    keyItems = listOf("Шоколадный топ", "Тёмный блейзер", "Чёрная кожаная сумка"),
                    colors = listOf(GarmentColor.BROWN, GarmentColor.BLACK),
                    occasion = Occasion.WORK,
                    suggestedCategory = Category.TOP,
                    photoId = "trend:trend_autumn_espresso.jpg",
                    sourceLabel = "Pinterest · Autumn Chic"
                ),
                TrendLook(
                    id = "aut-crimson",
                    title = "Карминовый шёлк и бахрома",
                    subtitle = "Эффектный вечерний силуэт в красном и рубиновом тоне",
                    tags = listOf("Crimson", "Свидание", "Акцент"),
                    keyItems = listOf("Красное платье", "Вечерний клатч", "Лаконичная обувь"),
                    colors = listOf(GarmentColor.RED, GarmentColor.BROWN),
                    occasion = Occasion.DATE,
                    suggestedCategory = Category.DRESS,
                    photoId = "trend:trend_autumn_crimson.jpg",
                    sourceLabel = "Pinterest · Editorial"
                ),
                TrendLook(
                    id = "aut-leather",
                    title = "Матовая кожа и деним",
                    subtitle = "Косуха поверх базового трикотажа и коричневые ботинки",
                    tags = listOf("Leather Jacket", "Прогулка", "Учёба"),
                    keyItems = listOf("Кожаная косуха", "Прямые джинсы", "Кожаные ботинки"),
                    colors = listOf(GarmentColor.BLACK, GarmentColor.BLUE, GarmentColor.BROWN),
                    occasion = Occasion.WALK,
                    suggestedCategory = Category.OUTERWEAR,
                    photoId = "demo:winter_jacket.jpg",
                    sourceLabel = "Pinterest · Street Minimal"
                )
            )
        )
    )

    fun build(season: Season, now: Instant, timezone: TimeZone, fromRemoteFeed: Boolean = false): SeasonTrendsReport {
        val local = now.toLocalDateTime(timezone)
        val week = ((local.date.dayOfYear - 1) / 7) + 1
        val tpl = templates.getValue(season)
        return SeasonTrendsReport(
            season = season,
            seasonHeadline = tpl.headline,
            seasonSummary = tpl.summary,
            weekIndex = week,
            updatedAtLabel = formatUpdatedLabel(now, timezone, fromRemoteFeed),
            palette = rotateList(tpl.palette, week - 1),
            keyPieces = tpl.keyPieces,
            looks = rotateList(tpl.looks, week - 1),
            fromRemoteFeed = fromRemoteFeed
        )
    }

    fun <T> rotateList(items: List<T>, shift: Int): List<T> {
        if (items.size <= 1) return items
        val offset = ((shift % items.size) + items.size) % items.size
        return items.drop(offset) + items.take(offset)
    }

    fun formatUpdatedLabel(now: Instant, timezone: TimeZone, fromRemoteFeed: Boolean): String {
        val local = now.toLocalDateTime(timezone)
        val hh = local.hour.toString().padStart(2, '0')
        val mm = local.minute.toString().padStart(2, '0')
        val source = if (fromRemoteFeed) "Онлайн-лента" else "Локальный прогноз"
        return "${local.date} в $hh:$mm · $source"
    }
}
