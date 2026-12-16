package dev.hawk0f.clotheshelper.data

import dev.hawk0f.clotheshelper.domain.*
import dev.hawk0f.clotheshelper.platform.configuredClient
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.*
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.*
import kotlin.test.*
import kotlin.time.Instant

class TrendsTest {
    @Test
    fun seasonFromDateRespectsCalendarAndHemisphere() {
        assertEquals(Season.WINTER, Season.fromDate(LocalDate(2026, 12, 16), 59.93))
        assertEquals(Season.SPRING, Season.fromDate(LocalDate(2026, 4, 10), 59.93))
        assertEquals(Season.SUMMER, Season.fromDate(LocalDate(2026, 7, 15), 59.93))
        assertEquals(Season.AUTUMN, Season.fromDate(LocalDate(2026, 10, 5), 59.93))

        assertEquals(Season.SUMMER, Season.fromDate(LocalDate(2026, 12, 16), -33.86))
        assertEquals(Season.WINTER, Season.fromDate(LocalDate(2026, 7, 15), -33.86))
    }

    @Test
    fun catalogRotatesLooksAcrossWeeks() {
        val tz = TimeZone.UTC
        val week1 = LocalDate(2026, 1, 2).atTime(10, 0).toInstant(tz)
        val week2 = LocalDate(2026, 1, 9).atTime(10, 0).toInstant(tz)

        val report1 = SeasonTrendsCatalog.build(Season.WINTER, week1, tz)
        val report2 = SeasonTrendsCatalog.build(Season.WINTER, week2, tz)

        assertEquals(1, report1.weekIndex)
        assertEquals(2, report2.weekIndex)
        assertNotEquals(report1.looks.first().id, report2.looks.first().id)
        assertEquals(report1.looks.map { it.id }.toSet(), report2.looks.map { it.id }.toSet())
    }

    @Test
    fun remoteFeedOverridesPaletteAndFallsBackWhenOffline() = runTest {
        val tz = TimeZone.UTC
        val now = LocalDate(2026, 12, 16).atTime(12, 0).toInstant(tz)

        val onlineClient = configuredClient(HttpClient(MockEngine {
            respond(
                content = """
                    {
                      "version": 2,
                      "seasons": {
                        "WINTER": {
                          "headline": "Обновлённый гид: бордо и шоколад",
                          "summary": "Свежий выпуск ленты трендов",
                          "palette": [
                            {"name": "Вишня", "hex": 8388608, "garmentColor": "RED", "note": "Акцент недели"}
                          ],
                          "keyPieces": ["Пальто макси"]
                        }
                      }
                    }
                """.trimIndent(),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }))
        try {
            val report = RemoteTrendsRepository(onlineClient).fetchTrends(Season.WINTER, now, tz)
            assertTrue(report.fromRemoteFeed)
            assertEquals("Обновлённый гид: бордо и шоколад", report.seasonHeadline)
            assertEquals("Вишня", report.palette.single().name)
            assertEquals(listOf("Пальто макси"), report.keyPieces)
            assertTrue(report.looks.isNotEmpty())
        } finally {
            onlineClient.close()
        }

        val offlineClient = configuredClient(HttpClient(MockEngine {
            respond("Service unavailable", HttpStatusCode.InternalServerError)
        }))
        try {
            val fallback = RemoteTrendsRepository(offlineClient).fetchTrends(Season.WINTER, now, tz)
            assertFalse(fallback.fromRemoteFeed)
            assertTrue(fallback.palette.isNotEmpty())
            assertTrue(fallback.looks.isNotEmpty())
        } finally {
            offlineClient.close()
        }
    }
}
