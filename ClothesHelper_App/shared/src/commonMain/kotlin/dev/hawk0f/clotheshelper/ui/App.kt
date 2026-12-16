package dev.hawk0f.clotheshelper.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.*
import dev.hawk0f.clotheshelper.data.DemoData
import dev.hawk0f.clotheshelper.domain.*
import dev.hawk0f.clotheshelper.platform.*
import kotlinx.serialization.Serializable

@Serializable
data object WardrobeRoute

@Serializable
data object SuggestRoute

@Serializable
data object EditRoute

@Serializable
data object TrendsRoute

private val editorialColorScheme = lightColorScheme(
    primary = EditorialPalette.Ink,
    onPrimary = EditorialPalette.Surface,
    secondary = EditorialPalette.SageAccent,
    onSecondary = EditorialPalette.Surface,
    background = EditorialPalette.Background,
    onBackground = EditorialPalette.Ink,
    surface = EditorialPalette.Surface,
    onSurface = EditorialPalette.Ink,
    surfaceVariant = EditorialPalette.SurfaceVariant,
    onSurfaceVariant = EditorialPalette.MutedInk,
    outline = EditorialPalette.Border
)

@Composable
fun App(services: PlatformServices) {
    MaterialTheme(colorScheme = editorialColorScheme) {
        val model = viewModel { WardrobeViewModel(services) }
        val state by model.state.collectAsStateWithLifecycle()
        val navigation = rememberNavController()
        val backStack by navigation.currentBackStackEntryAsState()
        val route = backStack?.destination?.route.orEmpty()
        val wardrobeSelected = route.contains("WardrobeRoute") || route.contains("EditRoute")
        val suggestSelected = route.contains("SuggestRoute")
        val trendsSelected = route.contains("TrendsRoute")

        BoxWithConstraints(Modifier.fillMaxSize().background(EditorialPalette.Background)) {
            val wide = maxWidth >= 840.dp
            Row(Modifier.fillMaxSize()) {
                if (wide) {
                    NavigationRail(
                        containerColor = EditorialPalette.Surface,
                        modifier = Modifier.border(BorderStroke(1.dp, EditorialPalette.Border))
                    ) {
                        Spacer(Modifier.height(26.dp))
                        Text(
                            "W·AI",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.SemiBold,
                                color = EditorialPalette.Ink
                            )
                        )
                        Spacer(Modifier.height(28.dp))
                        NavigationRailItem(
                            selected = wardrobeSelected,
                            onClick = {
                                navigation.navigate(WardrobeRoute) {
                                    popUpTo<WardrobeRoute>()
                                    launchSingleTop = true
                                }
                            },
                            icon = { Text("▦") },
                            label = { Text("Гардероб") }
                        )
                        NavigationRailItem(
                            selected = suggestSelected,
                            onClick = {
                                navigation.navigate(SuggestRoute) {
                                    popUpTo<WardrobeRoute>()
                                    launchSingleTop = true
                                }
                            },
                            icon = { Text("✦") },
                            label = { Text("Образы") }
                        )
                        NavigationRailItem(
                            selected = trendsSelected,
                            onClick = {
                                navigation.navigate(TrendsRoute) {
                                    popUpTo<WardrobeRoute>()
                                    launchSingleTop = true
                                }
                            },
                            icon = { Text("◈") },
                            label = { Text("Тренды") }
                        )
                    }
                }
                Scaffold(
                    containerColor = EditorialPalette.Background,
                    modifier = Modifier.weight(1f),
                    bottomBar = {
                        if (!wide && !route.contains("EditRoute")) {
                            NavigationBar(containerColor = EditorialPalette.Surface) {
                                NavigationBarItem(
                                    selected = wardrobeSelected,
                                    onClick = {
                                        navigation.navigate(WardrobeRoute) {
                                            popUpTo<WardrobeRoute>()
                                            launchSingleTop = true
                                        }
                                    },
                                    icon = { Text("▦") },
                                    label = { Text("Гардероб") }
                                )
                                NavigationBarItem(
                                    selected = suggestSelected,
                                    onClick = {
                                        navigation.navigate(SuggestRoute) {
                                            popUpTo<WardrobeRoute>()
                                            launchSingleTop = true
                                        }
                                    },
                                    icon = { Text("✦") },
                                    label = { Text("Образы") }
                                )
                                NavigationBarItem(
                                    selected = trendsSelected,
                                    onClick = {
                                        navigation.navigate(TrendsRoute) {
                                            popUpTo<WardrobeRoute>()
                                            launchSingleTop = true
                                        }
                                    },
                                    icon = { Text("◈") },
                                    label = { Text("Тренды") }
                                )
                            }
                        }
                    }
                ) { padding ->
                    Column(
                        Modifier
                            .padding(padding)
                            .fillMaxSize()
                            .padding(horizontal = if (wide) 36.dp else 16.dp)
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    "WARDROBE-AI",
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontFamily = FontFamily.Serif,
                                        letterSpacing = 1.4.sp,
                                        color = EditorialPalette.Ink
                                    )
                                )
                                Text(
                                    "Умный гардероб · ${services.platformName}",
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
                                    color = EditorialPalette.MutedInk
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = EditorialPalette.Surface,
                                border = BorderStroke(1.dp, EditorialPalette.Border)
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        "ДЕМО",
                                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.0.sp),
                                        color = EditorialPalette.Ink
                                    )
                                    Switch(
                                        checked = state.demo,
                                        onCheckedChange = model::toggleDemo,
                                        enabled = !state.saving
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = EditorialPalette.Border)
                        Spacer(Modifier.height(14.dp))
                        if (state.demo) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = EditorialPalette.TaupePanel.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, EditorialPalette.Border),
                                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                            ) {
                                Text(
                                    "Демонстрационный гардероб с реальными фотографиями и эталонным прогнозом погоды. Личная база не затрагивается.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EditorialPalette.Ink,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                        }
                        NavHost(navigation, startDestination = WardrobeRoute, modifier = Modifier.weight(1f)) {
                            composable<WardrobeRoute> {
                                WardrobeScreen(
                                    state = state,
                                    services = services,
                                    wide = wide,
                                    onAdd = {
                                        model.edit()
                                        navigation.navigate(EditRoute)
                                    },
                                    onEdit = {
                                        model.edit(it)
                                        navigation.navigate(EditRoute)
                                    },
                                    onDelete = model::delete
                                )
                            }
                            composable<SuggestRoute> { SuggestScreen(state, model, services, wide) }
                            composable<TrendsRoute> {
                                TrendsScreen(
                                    state = state,
                                    model = model,
                                    services = services,
                                    wide = wide,
                                    onSelectLookOccasion = { occasion ->
                                        model.applyTrendOccasion(occasion)
                                        navigation.navigate(SuggestRoute) {
                                            popUpTo<WardrobeRoute>()
                                            launchSingleTop = true
                                        }
                                    },
                                    onAddTrendItem = { category, color, name ->
                                        model.applyTrendToDraft(category, color, name)
                                        navigation.navigate(EditRoute)
                                    }
                                )
                            }
                            composable<EditRoute> {
                                DisposableEffect(Unit) {
                                    onDispose { model.cancelRecognition() }
                                }
                                val baseline = remember { state.savedVersion }
                                LaunchedEffect(state.savedVersion) {
                                    if (state.savedVersion > baseline) navigation.popBackStack()
                                }
                                EditorScreen(state, model, services, wide) {
                                    model.cancelRecognition()
                                    navigation.popBackStack()
                                }
                            }
                        }
                    }
                }
            }
        }
        state.error?.let { error ->
            AlertDialog(
                onDismissRequest = model::clearError,
                containerColor = EditorialPalette.Surface,
                title = { Text("Не удалось выполнить действие", fontFamily = FontFamily.Serif) },
                text = { Text(error) },
                confirmButton = {
                    TextButton(onClick = model::clearError) {
                        Text("Понятно", color = EditorialPalette.Ink)
                    }
                }
            )
        }
    }
}

@Composable
private fun WardrobeScreen(
    state: AppState,
    services: PlatformServices,
    wide: Boolean,
    onAdd: () -> Unit,
    onEdit: (ClothingItem) -> Unit,
    onDelete: (ClothingItem) -> Unit
) {
    var filter by remember { mutableStateOf<Category?>(null) }
    val allItems = if (state.demo) DemoData.items else state.items
    val items = allItems.filter { filter == null || it.category == filter }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Цифровой шкаф",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = FontFamily.Serif,
                        color = EditorialPalette.Ink
                    )
                )
                Text(
                    "Вещи, из которых складывается ваш день · ${items.size} из ${allItems.size}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = EditorialPalette.MutedInk
                )
            }
            Button(
                onClick = onAdd,
                enabled = !state.demo,
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EditorialPalette.Ink,
                    contentColor = EditorialPalette.Surface
                )
            ) {
                Text("+ Добавить вещь", modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
            }
        }

        PillSelector(
            label = "",
            selected = filter,
            values = listOf(null) + Category.entries,
            title = { it?.title ?: "Все вещи" },
            onSelect = { filter = it }
        )

        if (state.loading && !state.demo) {
            Box(Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = EditorialPalette.Ink)
            }
        } else if (items.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = EditorialPalette.Surface,
                border = BorderStroke(1.dp, EditorialPalette.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Здесь появятся ваши вещи. Добавьте фотографию отдельной вещи или снимок на человеке — либо заполните карточку вручную.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = EditorialPalette.MutedInk,
                    modifier = Modifier.padding(24.dp)
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(if (wide) 225.dp else 165.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(items, key = { it.id }) { item ->
                    ClothingCard(item, services, { onEdit(item) }, { onDelete(item) }, state.demo)
                }
            }
        }
    }
}

@Composable
private fun EditorScreen(
    state: AppState,
    model: WardrobeViewModel,
    services: PlatformServices,
    wide: Boolean,
    onBack: () -> Unit
) {
    val draft = state.draft
    val pick = rememberPhotoPicker(model::setPhoto, model::showError)

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    if (draft.original == null) "Новая позиция гардероба" else "Редактирование вещи",
                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = FontFamily.Serif)
                )
                Text(
                    "Локальный анализ распознаёт как отдельную вещь, так и одежду на человеке.",
                    style = MaterialTheme.typography.bodySmall,
                    color = EditorialPalette.MutedInk
                )
            }
        }

        item {
            if (wide) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    Column(Modifier.weight(0.9f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        EditorPhotoSection(state, model, services, pick)
                    }
                    Column(Modifier.weight(1.1f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        EditorFieldsSection(state, model, onBack)
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    EditorPhotoSection(state, model, services, pick)
                    EditorFieldsSection(state, model, onBack)
                }
            }
        }
    }
}

@Composable
private fun EditorPhotoSection(
    state: AppState,
    model: WardrobeViewModel,
    services: PlatformServices,
    pick: () -> Unit
) {
    val draft = state.draft
    PhotoTile(
        photoId = draft.original?.photoId?.takeUnless { draft.removePhoto },
        photos = services.photos,
        modifier = Modifier.fillMaxWidth().height(260.dp),
        bytes = draft.photo?.bytes
    )

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(
            onClick = pick,
            enabled = !state.saving && !state.demo,
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(1.dp, EditorialPalette.Ink)
        ) {
            Text("Выбрать фото", color = EditorialPalette.Ink)
        }
        TextButton(
            onClick = model::removePhoto,
            enabled = !state.saving && (draft.photo != null || (draft.original?.photoId != null && !draft.removePhoto))
        ) {
            Text("Убрать фото", color = EditorialPalette.MutedInk)
        }
    }

    PillSelector(
        label = "Режим распознавания",
        selected = state.recognitionMode,
        values = RecognitionMode.entries,
        title = { it.title },
        onSelect = model::setRecognitionMode,
        enabled = !state.saving && !state.recognizing
    )

    if (state.progress.isNotEmpty()) {
        Text(state.progress, style = MaterialTheme.typography.bodySmall, color = EditorialPalette.Ink)
    }

    if (state.recognizing) {
        LinearProgressIndicator(Modifier.fillMaxWidth(), color = EditorialPalette.Ink)
        TextButton(onClick = model::cancelRecognition) {
            Text("Отменить анализ и заполнить вручную", color = EditorialPalette.MutedInk)
        }
    } else if (draft.photo != null) {
        TextButton(onClick = model::recognize) {
            Text("Распознать повторно", color = EditorialPalette.Ink)
        }
    }

    val recognition = state.recognition
    if (recognition != null && recognition.detectedItems.isNotEmpty()) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = EditorialPalette.Surface,
            border = BorderStroke(1.dp, EditorialPalette.Border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (recognition.isPersonPhoto) "НАЙДЕНО НА ЧЕЛОВЕКЕ · ВЫБЕРИТЕ ВЕЩЬ"
                    else "РЕЗУЛЬТАТ ЛОКАЛЬНОГО АНАЛИЗА",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.0.sp),
                    color = EditorialPalette.MutedInk
                )
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    recognition.detectedItems.forEach { garment ->
                        val selected = draft.category == garment.category && draft.color == garment.color
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) EditorialPalette.Ink else EditorialPalette.SurfaceVariant,
                            border = BorderStroke(1.dp, if (selected) EditorialPalette.Ink else EditorialPalette.Border),
                            modifier = Modifier.clickable { model.applyDetectedGarment(garment) }
                        ) {
                            Row(
                                Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    Modifier
                                        .size(11.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF000000L or garment.color.rgb.toLong()))
                                )
                                Text(
                                    "${garment.zoneLabel}: ${garment.category.title} · ${garment.color.title}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) EditorialPalette.Surface else EditorialPalette.Ink
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorFieldsSection(
    state: AppState,
    model: WardrobeViewModel,
    onBack: () -> Unit
) {
    val draft = state.draft
    OutlinedTextField(
        value = draft.name,
        onValueChange = { value -> model.updateDraft { it.copy(name = value, autoFilledName = false) } },
        label = { Text("Название вещи") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        enabled = !state.saving
    )

    PillSelector(
        label = "Категория",
        selected = draft.category,
        values = Category.entries,
        title = { it.title },
        onSelect = { value -> model.updateDraft { it.copy(category = value) } },
        enabled = !state.saving
    )

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            "ОСНОВНОЙ ЦВЕТ",
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.1.sp, color = EditorialPalette.MutedInk)
        )
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GarmentColor.entries.forEach { color ->
                val active = draft.color == color
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (active) EditorialPalette.Ink else EditorialPalette.Surface,
                    border = BorderStroke(1.dp, if (active) EditorialPalette.Ink else EditorialPalette.Border),
                    modifier = Modifier.clickable(enabled = !state.saving) {
                        model.updateDraft { it.copy(color = color) }
                    }
                ) {
                    Row(
                        Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF000000L or color.rgb.toLong()))
                                .border(0.5.dp, EditorialPalette.Border, CircleShape)
                        )
                        Text(
                            color.title,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) EditorialPalette.Surface else EditorialPalette.Ink
                        )
                    }
                }
            }
        }
    }

    PillSelector(
        label = "Теплота",
        selected = draft.warmth,
        values = Warmth.entries,
        title = { it.title },
        onSelect = { value -> model.updateDraft { it.copy(warmth = value) } },
        enabled = !state.saving
    )

    PillSelector(
        label = "Стиль",
        selected = draft.style,
        values = Style.entries,
        title = { it.title },
        onSelect = { value -> model.updateDraft { it.copy(style = value) } },
        enabled = !state.saving
    )

    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(
            checked = draft.rainSuitable,
            onCheckedChange = { value -> model.updateDraft { it.copy(rainSuitable = value) } },
            enabled = !state.saving
        )
        Text("Подходит для дождливой погоды", style = MaterialTheme.typography.bodyMedium)
    }

    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(
            onClick = model::save,
            enabled = !state.saving && !state.recognizing && !state.demo,
            shape = RoundedCornerShape(999.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = EditorialPalette.Ink,
                contentColor = EditorialPalette.Surface
            )
        ) {
            Text(if (state.saving) "Сохраняем…" else "Сохранить вещь", modifier = Modifier.padding(horizontal = 8.dp))
        }
        OutlinedButton(
            onClick = onBack,
            enabled = !state.saving,
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(1.dp, EditorialPalette.Border)
        ) {
            Text("Отмена", color = EditorialPalette.Ink)
        }
    }
}

@Composable
private fun SuggestScreen(
    state: AppState,
    model: WardrobeViewModel,
    services: PlatformServices,
    wide: Boolean
) {
    var query by remember { mutableStateOf("") }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Подбор образов",
                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = FontFamily.Serif)
                )
                Text(
                    "Персональный лукбук с учётом погоды, формата события и аксессуаров",
                    style = MaterialTheme.typography.bodyMedium,
                    color = EditorialPalette.MutedInk
                )
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = EditorialPalette.Surface,
                border = BorderStroke(1.dp, EditorialPalette.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    if (!state.demo) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = query,
                                onValueChange = { query = it },
                                label = { Text("Город для прогноза") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            OutlinedButton(
                                onClick = { model.searchCities(query) },
                                enabled = !state.searching,
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, EditorialPalette.Ink)
                            ) {
                                Text(if (state.searching) "Ищем…" else "Найти", color = EditorialPalette.Ink)
                            }
                        }
                        state.city?.let {
                            Text("Выбран город: ${it.title}", style = MaterialTheme.typography.bodySmall, color = EditorialPalette.Ink)
                        }
                        if (state.cities.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                state.cities.forEach { city ->
                                    TextButton(onClick = { model.selectCity(city) }) {
                                        Text(city.title, color = EditorialPalette.Ink)
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        PillSelector(
                            label = "День",
                            selected = state.tomorrow,
                            values = listOf(false, true),
                            title = { if (it) "Завтра" else "Сегодня" },
                            onSelect = { value -> model.changeSelection { it.copy(tomorrow = value) } }
                        )
                        Choice(
                            label = "Время выхода",
                            selected = state.hour,
                            values = (0..23).toList(),
                            title = { "${it.toString().padStart(2, '0')}:00" },
                            onSelect = { value -> model.changeSelection { it.copy(hour = value) } }
                        )
                    }

                    Text(
                        "${model.selectedDate()} · ${state.city?.timezone ?: "местное время"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = EditorialPalette.MutedInk
                    )

                    PillSelector(
                        label = "Событие",
                        selected = state.occasion,
                        values = Occasion.entries,
                        title = { it.title },
                        onSelect = { value -> model.changeSelection { it.copy(occasion = value) } }
                    )

                    if (!state.demo) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = state.manualWeather,
                                onCheckedChange = { value -> model.changeSelection { it.copy(manualWeather = value) } }
                            )
                            Text("Ввести погодные условия вручную", style = MaterialTheme.typography.bodyMedium)
                        }
                        if (state.manualWeather) {
                            if (wide) {
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = state.temperatureText,
                                        onValueChange = { value -> model.changeSelection { it.copy(temperatureText = value) } },
                                        label = { Text("Ощущается, °C") },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                    OutlinedTextField(
                                        value = state.windText,
                                        onValueChange = { value -> model.changeSelection { it.copy(windText = value) } },
                                        label = { Text("Ветер, м/с") },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(
                                            checked = state.rain,
                                            onCheckedChange = { value -> model.changeSelection { it.copy(rain = value) } }
                                        )
                                        Text("Осадки")
                                    }
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(
                                        value = state.temperatureText,
                                        onValueChange = { value -> model.changeSelection { it.copy(temperatureText = value) } },
                                        label = { Text("Ощущаемая температура, °C") },
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true
                                    )
                                    OutlinedTextField(
                                        value = state.windText,
                                        onValueChange = { value -> model.changeSelection { it.copy(windText = value) } },
                                        label = { Text("Ветер, м/с") },
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(
                                            checked = state.rain,
                                            onCheckedChange = { value -> model.changeSelection { it.copy(rain = value) } }
                                        )
                                        Text("Ожидаются осадки")
                                    }
                                }
                            }
                        }
                    }

                    Button(
                        onClick = model::recommend,
                        enabled = !state.recommending,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EditorialPalette.Ink,
                            contentColor = EditorialPalette.Surface
                        )
                    ) {
                        Text(
                            if (state.recommending) "Собираем лукбук…" else "Подобрать комплекты",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        state.weather?.let { weather ->
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EditorialPalette.SageAccent.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, EditorialPalette.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "ПОГОДА: ощущается как ${weather.apparentTemperature.toInt()} °C · осадки ${weather.precipitationProbability}% · ветер ${weather.windSpeed} м/с",
                        style = MaterialTheme.typography.labelMedium,
                        color = EditorialPalette.Ink,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }

        state.result?.let { result ->
            if (result.missing.isNotEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = EditorialPalette.RoseAccent.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, EditorialPalette.Border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Не хватает подходящих вещей: ${result.missing.joinToString { it.title }}. Добавьте их или проверьте сезонность и влагозащиту.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = EditorialPalette.Ink,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
            itemsIndexed(result.outfits) { index, outfit ->
                OutfitLookbookCard(index = index, outfit = outfit, occasion = state.occasion, services = services)
            }
        }

        item {
            Text(
                "Погода: Open-Meteo · города: GeoNames. Подбор выполняется правилами с учётом события, климата и аксессуаров. Данные хранятся локально.",
                style = MaterialTheme.typography.labelSmall,
                color = EditorialPalette.MutedInk
            )
        }
    }
}
