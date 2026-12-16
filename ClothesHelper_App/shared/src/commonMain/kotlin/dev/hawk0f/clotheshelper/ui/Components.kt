package dev.hawk0f.clotheshelper.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.hawk0f.clotheshelper.domain.*
import dev.hawk0f.clotheshelper.platform.*
import dev.hawk0f.clotheshelper.resources.Res
import kotlinx.coroutines.*

object EditorialPalette {
    val Background = Color(0xFFF6F3EC)
    val Surface = Color(0xFFFCFBF8)
    val SurfaceVariant = Color(0xFFEDE8DF)
    val TaupePanel = Color(0xFFD5CEC4)
    val SageAccent = Color(0xFF8C9B8E)
    val RoseAccent = Color(0xFFB5948B)
    val Ink = Color(0xFF2B2622)
    val MutedInk = Color(0xFF6E655D)
    val Border = Color(0xFFE0D8CC)
}

@Composable
fun <T> Choice(
    label: String,
    selected: T,
    values: List<T>,
    title: (T) -> String,
    onSelect: (T) -> Unit,
    enabled: Boolean = true
) {
    var expanded by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.1.sp, color = EditorialPalette.MutedInk)
        )
        Box {
            OutlinedButton(
                onClick = { expanded = true },
                enabled = enabled,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, EditorialPalette.Border),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = EditorialPalette.Surface,
                    contentColor = EditorialPalette.Ink
                )
            ) {
                Text(title(selected), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                values.forEach { value ->
                    DropdownMenuItem(
                        text = { Text(title(value), color = EditorialPalette.Ink) },
                        onClick = {
                            expanded = false
                            onSelect(value)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun <T> PillSelector(
    label: String,
    selected: T,
    values: List<T>,
    title: (T) -> String,
    onSelect: (T) -> Unit,
    enabled: Boolean = true
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (label.isNotEmpty()) {
            Text(
                label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.1.sp, color = EditorialPalette.MutedInk)
            )
        }
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            values.forEach { value ->
                val active = value == selected
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (active) EditorialPalette.Ink else EditorialPalette.Surface,
                    border = BorderStroke(1.dp, if (active) EditorialPalette.Ink else EditorialPalette.Border),
                    modifier = Modifier.clickable(enabled = enabled) { onSelect(value) }
                ) {
                    Text(
                        text = title(value),
                        color = if (active) EditorialPalette.Surface else EditorialPalette.Ink,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun PhotoTile(
    photoId: String?,
    photos: PhotoStorage,
    modifier: Modifier = Modifier,
    bytes: ByteArray? = null,
    contentScale: ContentScale = ContentScale.Crop
) {
    var bitmap by remember(photoId, bytes) { mutableStateOf<ImageBitmap?>(null) }
    var failed by remember(photoId, bytes) { mutableStateOf(false) }
    LaunchedEffect(photoId, bytes) {
        failed = false
        try {
            val source = when {
                bytes != null -> bytes
                photoId != null && photoId.startsWith("demo:") ->
                    Res.readBytes("files/demo/${photoId.removePrefix("demo:")}")
                photoId != null && photoId.startsWith("trend:") ->
                    Res.readBytes("files/trends/${photoId.removePrefix("trend:")}")
                photoId != null -> photos.read(photoId)
                else -> null
            }
            bitmap = source?.let { withContext(Dispatchers.Default) { decodePreview(it) } }
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            failed = true
        }
    }
    Box(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(EditorialPalette.SurfaceVariant)
            .border(1.dp, EditorialPalette.Border, RoundedCornerShape(12.dp))
    ) {
        val image = bitmap
        if (image != null) {
            Image(
                image,
                contentDescription = "Фотография вещи",
                modifier = Modifier.fillMaxSize(),
                contentScale = contentScale
            )
        } else {
            Text(
                if (failed) "Фото недоступно" else "Без фото",
                modifier = Modifier.align(Alignment.Center).padding(8.dp),
                color = EditorialPalette.MutedInk,
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun ClothingCard(
    item: ClothingItem,
    services: PlatformServices,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    readOnly: Boolean
) {
    var confirmDelete by remember { mutableStateOf(false) }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = EditorialPalette.Surface,
        border = BorderStroke(1.dp, EditorialPalette.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box {
                PhotoTile(item.photoId, services.photos, Modifier.fillMaxWidth().height(175.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = EditorialPalette.Surface.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, EditorialPalette.Border),
                    modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
                ) {
                    Text(
                        item.category.title.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.8.sp),
                        color = EditorialPalette.Ink,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    item.name,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Medium,
                        color = EditorialPalette.Ink
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${item.style.title} · ${item.warmth.title}" + if (item.rainSuitable) " · От дождя" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = EditorialPalette.MutedInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(15.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF000000L or item.color.rgb.toLong()))
                            .border(1.dp, EditorialPalette.Border, CircleShape)
                    )
                    Text(item.color.title, style = MaterialTheme.typography.labelMedium, color = EditorialPalette.Ink)
                }
                if (!readOnly) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = onEdit, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
                            Text("Изм.", color = EditorialPalette.Ink, style = MaterialTheme.typography.labelMedium)
                        }
                        TextButton(onClick = { confirmDelete = true }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
                            Text("Удал.", color = EditorialPalette.RoseAccent, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = EditorialPalette.Surface,
            title = { Text("Удалить вещь?", fontFamily = FontFamily.Serif) },
            text = { Text(item.name) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete()
                }) { Text("Удалить", color = EditorialPalette.Ink) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Отмена", color = EditorialPalette.MutedInk) }
            }
        )
    }
}

@Composable
fun OutfitLookbookCard(
    index: Int,
    outfit: Outfit,
    occasion: Occasion,
    services: PlatformServices
) {
    val numberLabel = (index + 1).toString().padStart(2, '0')
    val distinctColors = outfit.items.map { it.color }.distinct()
    val hasAccessory = outfit.items.any { it.category == Category.ACCESSORY }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = EditorialPalette.Surface,
        border = BorderStroke(1.dp, EditorialPalette.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "$numberLabel.",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Normal,
                            color = EditorialPalette.Ink
                        )
                    )
                    Column {
                        Text(
                            "ОБРАЗ ДЛЯ СОБЫТИЯ «${occasion.title.uppercase()}»",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                            color = EditorialPalette.MutedInk
                        )
                        Text(
                            if (hasAccessory) "Полный комплект с аксессуаром" else "Базовый комплект",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Serif),
                            color = EditorialPalette.Ink
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy((-4).dp)) {
                        distinctColors.forEach { color ->
                            Box(
                                Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF000000L or color.rgb.toLong()))
                                    .border(1.5.dp, EditorialPalette.Surface, CircleShape)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = EditorialPalette.SurfaceVariant
                    ) {
                        Text(
                            "Индекс ${outfit.score}",
                            style = MaterialTheme.typography.labelSmall,
                            color = EditorialPalette.Ink,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = EditorialPalette.Border)

            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                outfit.items.forEach { item ->
                    val isAccessory = item.category == Category.ACCESSORY
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isAccessory) EditorialPalette.SurfaceVariant.copy(alpha = 0.7f) else EditorialPalette.Background,
                        border = BorderStroke(1.dp, EditorialPalette.Border),
                        modifier = Modifier.width(134.dp)
                    ) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            PhotoTile(item.photoId, services.photos, Modifier.fillMaxWidth().height(112.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (isAccessory) EditorialPalette.SageAccent.copy(alpha = 0.25f) else EditorialPalette.TaupePanel.copy(alpha = 0.45f)
                            ) {
                                Text(
                                    item.category.title.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.7.sp),
                                    color = EditorialPalette.Ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                item.name,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = EditorialPalette.Ink,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF000000L or item.color.rgb.toLong()))
                                        .border(0.5.dp, EditorialPalette.Border, CircleShape)
                                )
                                Text(
                                    "${item.color.title} · ${item.style.title}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EditorialPalette.MutedInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = EditorialPalette.Border)

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "ОБОСНОВАНИЕ ПОДБОРА",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.1.sp),
                    color = EditorialPalette.MutedInk
                )
                outfit.reasons.forEach { reason ->
                    Text(
                        "— $reason",
                        style = MaterialTheme.typography.bodySmall,
                        color = EditorialPalette.Ink
                    )
                }
            }
        }
    }
}
