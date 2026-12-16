package dev.hawk0f.clotheshelper.data

import dev.hawk0f.clotheshelper.domain.*
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.CancellationException
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.time.Instant

class RemoteTrendsRepository(
    private val client: HttpClient,
    private val feedUrl: String = DEFAULT_FEED_URL
) : TrendsRepository {
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun fetchTrends(season: Season, now: Instant, timezone: TimeZone): SeasonTrendsReport {
        val fallback = SeasonTrendsCatalog.build(season, now, timezone, fromRemoteFeed = false)
        val remote = try {
            val raw = client.get(feedUrl).bodyAsText()
            json.decodeFromString<RemoteTrendsFeed>(raw)
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            null
        } ?: return fallback

        val override = remote.seasons[season.name] ?: return fallback
        val local = now.toLocalDateTime(timezone)
        val week = ((local.date.dayOfYear - 1) / 7) + 1
        return SeasonTrendsReport(
            season = season,
            seasonHeadline = override.headline.ifBlank { fallback.seasonHeadline },
            seasonSummary = override.summary.ifBlank { fallback.seasonSummary },
            weekIndex = week,
            updatedAtLabel = SeasonTrendsCatalog.formatUpdatedLabel(now, timezone, fromRemoteFeed = true),
            palette = if (override.palette.isNotEmpty()) SeasonTrendsCatalog.rotateList(override.palette, week - 1) else fallback.palette,
            keyPieces = override.keyPieces.ifEmpty { fallback.keyPieces },
            looks = if (override.looks.isNotEmpty()) SeasonTrendsCatalog.rotateList(override.looks, week - 1) else fallback.looks,
            fromRemoteFeed = true
        )
    }

    companion object {
        const val DEFAULT_FEED_URL =
            "https://raw.githubusercontent.com/dashando/GlothesHelper/main/ClothesHelper_App/trends/season_trends.json"
    }
}

@Serializable
data class RemoteTrendsFeed(
    val version: Int = 1,
    val seasons: Map<String, RemoteSeasonData> = emptyMap()
)

@Serializable
data class RemoteSeasonData(
    val headline: String = "",
    val summary: String = "",
    val palette: List<TrendColor> = emptyList(),
    val keyPieces: List<String> = emptyList(),
    val looks: List<TrendLook> = emptyList()
)
