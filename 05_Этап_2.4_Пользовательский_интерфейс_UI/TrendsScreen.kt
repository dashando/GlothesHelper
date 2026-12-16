package dev.hawk0f.clotheshelper.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.hawk0f.clotheshelper.data.DemoData
import dev.hawk0f.clotheshelper.domain.*
import dev.hawk0f.clotheshelper.platform.PlatformServices

@Composable
fun TrendsScreen(
    state: AppState,
    model: WardrobeViewModel,
    services: PlatformServices,
    wide: Boolean,
    onSelectLookOccasion: (Occasion) -> Unit,
    onAddTrendItem: (Category, GarmentColor, String) -> Unit
) {
    LaunchedEffect(Unit) {
        model.refreshTrends(force = false)
    }

    val wardrobeItems = if (state.demo) DemoData.items else state.items
    val report = state.trends
    val seasonOptions: List<Season?> = listOf(null, Season.WINTER, Season.SPRING, Season.SUMMER, Season.AUTUMN)

    if (report == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = EditorialPalette.Ink)
        }
        return
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(if (wide) 320.dp else 280.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 32.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            TrendsHeroHeader(
                report = report,
                selectedSeason = state.selectedSeason,
                loading = state.trendsLoading,
                seasonOptions = seasonOptions,
                onSelectSeason = model::selectSeason,
                onRefresh = { model.refreshTrends(force = true) }
            )
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            TrendColorsSection(
                palette = report.palette,
                wardrobeItems = wardrobeItems,
                onAddTrendColor = { trendColor ->
                    onAddTrendItem(
                        Category.TOP,
                        trendColor.garmentColor,
                        "Вещь цвета «${trendColor.name}»"
                    )
                }
            )
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            TrendGarmentsSection(report.keyPieces, wardrobeItems)
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "ПОДБОРКА ОБРАЗОВ · PINTEREST AESTHETIC",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                        color = EditorialPalette.MutedInk
                    )
                    Text(
                        "Актуальные сочетания · Неделя ${report.weekIndex}",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = FontFamily.Serif,
                            color = EditorialPalette.Ink
                        )
                    )
                }
            }
        }

        items(report.looks, key = { it.id }) { look ->
            TrendLookCard(
                look = look,
                wardrobeItems = wardrobeItems,
                services = services,
                onSelectOccasion = { onSelectLookOccasion(look.occasion) },
                onAddItem = {
                    val primaryColor = look.colors.firstOrNull() ?: GarmentColor.BEIGE
                    onAddTrendItem(look.suggestedCategory, primaryColor, look.keyItems.firstOrNull() ?: look.title)
                }
            )
        }
    }
}

@Composable
private fun TrendsHeroHeader(
    report: SeasonTrendsReport,
    selectedSeason: Season?,
    loading: Boolean,
    seasonOptions: List<Season?>,
    onSelectSeason: (Season?) -> Unit,
    onRefresh: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = EditorialPalette.Surface,
        border = BorderStroke(1.dp, EditorialPalette.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "ТРЕНДЫ СЕЗОНА · ${report.season.title.uppercase()} (${report.season.periodTitle.uppercase()})",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.1.sp),
                        color = EditorialPalette.SageAccent
                    )
                    Text(
                        report.seasonHeadline,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = FontFamily.Serif,
                            color = EditorialPalette.Ink
                        )
                    )
                }
                Spacer(Modifier.width(12.dp))
                OutlinedButton(
                    onClick = onRefresh,
                    enabled = !loading,
                    border = BorderStroke(1.dp, EditorialPalette.Border),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    if (loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = EditorialPalette.Ink
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        if (loading) "Обновление..." else "↻ Обновить",
                        color = EditorialPalette.Ink,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
            Text(
                report.seasonSummary,
                style = MaterialTheme.typography.bodyMedium,
                color = EditorialPalette.MutedInk
            )
            PillSelector(
                label = "Сезон (автоматически определяется по дате и городу)",
                selected = selectedSeason,
                values = seasonOptions,
                title = { season -> if (season == null) "Авто (${report.season.title})" else season.title },
                onSelect = onSelectSeason
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = EditorialPalette.SurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Автообновление: ${report.updatedAtLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = EditorialPalette.Ink
                    )
                    Text(
                        if (report.fromRemoteFeed) "● Live" else "● Авто-ротация",
                        style = MaterialTheme.typography.labelSmall,
                        color = EditorialPalette.SageAccent
                    )
                }
            }
        }
    }
}

@Composable
private fun TrendColorsSection(
    palette: List<TrendColor>,
    wardrobeItems: List<ClothingItem>,
    onAddTrendColor: (TrendColor) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            "КЛЮЧЕВЫЕ ЦВЕТА СЕЗОНА",
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
            color = EditorialPalette.MutedInk
        )
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            palette.forEach { swatch ->
                val countInWardrobe = wardrobeItems.count { it.color == swatch.garmentColor }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = EditorialPalette.Surface,
                    border = BorderStroke(1.dp, EditorialPalette.Border),
                    modifier = Modifier.width(215.dp)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(64.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF000000L or swatch.hex.toLong()))
                                .border(1.dp, EditorialPalette.Border, RoundedCornerShape(10.dp))
                        )
                        Text(
                            swatch.name,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Medium,
                                color = EditorialPalette.Ink
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            swatch.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = EditorialPalette.MutedInk,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (countInWardrobe > 0) EditorialPalette.SageAccent.copy(alpha = 0.18f)
                                else EditorialPalette.SurfaceVariant
                            ) {
                                Text(
                                    if (countInWardrobe > 0) "В гардеробе: $countInWardrobe" else "Не хватает",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EditorialPalette.Ink,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                "+ Добавить",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = EditorialPalette.Ink,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { onAddTrendColor(swatch) }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrendGarmentsSection(
    keyPieces: List<String>,
    wardrobeItems: List<ClothingItem>
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = EditorialPalette.Surface,
        border = BorderStroke(1.dp, EditorialPalette.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "АКТУАЛЬНАЯ ОДЕЖДА И СИЛУЭТЫ",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                    color = EditorialPalette.MutedInk
                )
                Text(
                    "Вещей в базе: ${wardrobeItems.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = EditorialPalette.SageAccent
                )
            }
            keyPieces.forEach { piece ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text("◆", color = EditorialPalette.SageAccent, style = MaterialTheme.typography.bodySmall)
                    Text(piece, style = MaterialTheme.typography.bodySmall, color = EditorialPalette.Ink)
                }
            }
        }
    }
}

@Composable
private fun TrendLookCard(
    look: TrendLook,
    wardrobeItems: List<ClothingItem>,
    services: PlatformServices,
    onSelectOccasion: () -> Unit,
    onAddItem: () -> Unit
) {
    val matchingColors = look.colors.count { color -> wardrobeItems.any { it.color == color } }
    val matchPercent = if (look.colors.isEmpty()) 0 else (matchingColors * 100) / look.colors.size

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = EditorialPalette.Surface,
        border = BorderStroke(1.dp, EditorialPalette.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box {
                PhotoTile(
                    photoId = look.photoId,
                    photos = services.photos,
                    modifier = Modifier.fillMaxWidth().height(250.dp),
                    contentScale = ContentScale.Crop
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = EditorialPalette.Surface.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, EditorialPalette.Border),
                    modifier = Modifier.align(Alignment.TopStart).padding(10.dp)
                ) {
                    Text(
                        look.sourceLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = EditorialPalette.Ink,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (matchPercent >= 50) EditorialPalette.SageAccent else EditorialPalette.Ink,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp)
                ) {
                    Text(
                        "Совпадение: $matchPercent%",
                        style = MaterialTheme.typography.labelSmall,
                        color = EditorialPalette.Surface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    look.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Medium,
                        color = EditorialPalette.Ink
                    )
                )
                Text(
                    look.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = EditorialPalette.MutedInk
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                look.tags.forEach { tag ->
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = EditorialPalette.SurfaceVariant
                    ) {
                        Text(
                            tag,
                            style = MaterialTheme.typography.labelSmall,
                            color = EditorialPalette.Ink,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Палитра:", style = MaterialTheme.typography.labelSmall, color = EditorialPalette.MutedInk)
                look.colors.forEach { color ->
                    Box(
                        Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF000000L or color.rgb.toLong()))
                            .border(1.dp, EditorialPalette.Border, CircleShape)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                look.keyItems.forEach { part ->
                    Text("· $part", style = MaterialTheme.typography.bodySmall, color = EditorialPalette.Ink)
                }
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onSelectOccasion,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EditorialPalette.Ink,
                        contentColor = EditorialPalette.Surface
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Подобрать образ", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onAddItem,
                    border = BorderStroke(1.dp, EditorialPalette.Border),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("+ Вещь", color = EditorialPalette.Ink)
                }
            }
        }
    }
}
