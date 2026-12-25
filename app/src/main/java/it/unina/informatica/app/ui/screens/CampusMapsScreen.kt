package it.unina.informatica.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import it.unina.informatica.app.data.model.CampusDto
import it.unina.informatica.app.data.model.CampusPlaceDto
import it.unina.informatica.app.data.model.CampusPlacesPayload
import it.unina.informatica.app.data.repository.ContentHelpers
import it.unina.informatica.app.ui.components.HeroTranslucentButton
import it.unina.informatica.app.ui.components.PillSegmentedControl
import it.unina.informatica.app.ui.components.SystemIntents
import it.unina.informatica.app.ui.components.UninaActionPill
import it.unina.informatica.app.ui.components.UninaDivider
import it.unina.informatica.app.ui.components.UninaEmptyState
import it.unina.informatica.app.ui.components.UninaFileIconTile
import it.unina.informatica.app.ui.components.UninaFilterChip
import it.unina.informatica.app.ui.components.UninaSearchPill
import it.unina.informatica.app.ui.components.UninaSubBar
import it.unina.informatica.app.ui.components.findActivityWindow
import it.unina.informatica.app.ui.theme.ArchivoFonts
import it.unina.informatica.app.ui.theme.DarkCanvasBg
import it.unina.informatica.app.ui.theme.LocalDesignColors
import it.unina.informatica.app.ui.theme.LocalIsDarkTheme

private val MAP_CATEGORIES = listOf(
    "Tutti" to "Tutti",
    "Aula" to "Aule",
    "Laboratorio" to "Laboratori",
    "Servizi" to "Servizi",
    "Studio" to "Studio",
    "Trasporti" to "Trasporti",
)

private val SHORT_ROOM_REGEX = Regex("""^[A-Z]\d+$""")

@Composable
fun CampusMapsScreen(
    campusData: CampusPlacesPayload,
    initialQuery: String = "",
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val ext = LocalDesignColors.current
    val campuses = campusData.campuses

    val initialMatch = remember(campusData.places, initialQuery) {
        val needle = initialQuery.trim()
        if (needle.isBlank()) null
        else campusData.places.firstOrNull {
            it.id.equals(needle, ignoreCase = true) ||
                it.name.equals(needle, ignoreCase = true) ||
                it.name.equals("Aula $needle", ignoreCase = true) ||
                it.name.contains(needle, ignoreCase = true)
        }
    }

    val initialCampusIndex = remember(campuses, initialMatch) {
        if (initialMatch == null || campuses.isEmpty()) 0
        else {
            val idx = campuses.indexOfFirst { c ->
                c.id.equals(initialMatch.campus, true) || c.name.contains(initialMatch.campus, true)
            }
            if (idx >= 0) idx else 0
        }
    }

    var selectedCampusIdx by rememberSaveable(initialCampusIndex) { mutableIntStateOf(initialCampusIndex) }
    var focusedPlaceId by rememberSaveable(initialMatch?.id) { mutableStateOf(initialMatch?.id) }
    val focusedPlace = remember(campusData.places, focusedPlaceId) {
        focusedPlaceId?.let { id -> campusData.places.firstOrNull { it.id == id } }
    }
    var query by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf("Tutti") }
    var fullscreenCampus by remember { mutableStateOf<CampusDto?>(null) }
    var mapRetryNonce by remember(selectedCampusIdx) { mutableIntStateOf(0) }

    val currentCampus = campuses.getOrNull(selectedCampusIdx)

    val filteredPlaces = remember(campusData.places, currentCampus, focusedPlace, query, selectedCategory) {
        val q = query.trim().lowercase()
        campusData.places.filter { p ->
            if (focusedPlace != null && p.id == focusedPlace!!.id && q.isBlank()) return@filter false
            val okCampus = q.isNotBlank() || currentCampus == null ||
                p.campus.equals(currentCampus.id, true) || currentCampus.name.contains(p.campus, true)
            val okCat = selectedCategory == "Tutti" || p.category.equals(selectedCategory, true)
            val okQ = q.isBlank() ||
                p.id.lowercase().contains(q) ||
                p.name.lowercase().contains(q) ||
                p.building.lowercase().contains(q) ||
                p.campus.lowercase().contains(q) ||
                p.notes.lowercase().contains(q)
            okCampus && okCat && okQ
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        UninaSubBar(title = "Mappe e aule", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 4.dp, bottom = 44.dp),
        ) {
            if (campuses.isNotEmpty()) {
                item {
                    PillSegmentedControl(
                        options = campuses.map { c ->
                            if (c.id.equals("MSA", true)) "Monte Sant'Angelo" else c.id
                        },
                        selectedIndex = selectedCampusIdx.coerceIn(0, campuses.lastIndex),
                        onSelect = { idx ->
                            selectedCampusIdx = idx
                            focusedPlaceId = null
                        },
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                    Spacer(Modifier.height(16.dp))
                }
            }

            // Hero blu profondo per l'aula/luogo selezionato (.luogo)
            focusedPlace?.let { p ->
                item(key = "focused_${p.id}") {
                    val badgeCode = p.id.replace("Aula ", "", ignoreCase = true).trim()
                    val codeFont = when {
                        badgeCode.length <= 2 -> 72.sp
                        badgeCode.length <= 4 -> 48.sp
                        else -> 28.sp
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .background(ext.deep)
                            .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 18.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 14.dp)) {
                                Text(
                                    text = p.name,
                                    fontFamily = ArchivoFonts.displayWide,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 21.sp,
                                    lineHeight = 26.sp,
                                    color = Color.White,
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = listOf(p.building, p.floor).filter { it.isNotBlank() }.joinToString("\n"),
                                    fontFamily = ArchivoFonts.body,
                                    fontSize = 15.sp,
                                    lineHeight = 21.sp,
                                    color = Color.White.copy(alpha = 0.88f),
                                )
                            }
                            Text(
                                text = badgeCode,
                                fontFamily = ArchivoFonts.ultraCondensedNum,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = codeFont,
                                lineHeight = codeFont * 0.9f,
                                color = Color.White,
                                maxLines = 1,
                            )
                        }
                        Spacer(Modifier.height(20.dp))
                        HeroTranslucentButton(
                            text = "Portami lì",
                            icon = Icons.Rounded.Directions,
                            onFill = Color.White,
                            onClick = {
                                SystemIntents.openGoogleMaps(context, p.lat, p.lng, "${p.name} - ${p.campus}")
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Spacer(Modifier.height(20.dp))
                }
            }

            // Anteprima Mappa 260dp arrotondata 26dp con stato loading/offline/retry e pulsante fullscreen
            currentCampus?.let { c ->
                item(key = "campus_map_${c.id}") {
                    var mapLoaded by remember(c.mapImageUrl, mapRetryNonce) { mutableStateOf(false) }
                    val mapRequest = remember(c.mapImageUrl, mapRetryNonce) {
                        ImageRequest.Builder(context)
                            .data(c.mapImageUrl)
                            .setParameter("retry", mapRetryNonce, memoryCacheKey = null)
                            .crossfade(true)
                            .build()
                    }
                    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .clip(RoundedCornerShape(26.dp))
                            .background(ext.tile),
                    ) {
                        SubcomposeAsyncImage(
                            model = mapRequest,
                            contentDescription = "Mappa ${c.name}",
                            contentScale = ContentScale.Crop,
                            onLoading = { mapLoaded = false },
                            onError = { mapLoaded = false },
                            onSuccess = { mapLoaded = true },
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable(enabled = mapLoaded) { fullscreenCampus = c },
                            loading = {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(30.dp),
                                        strokeWidth = 3.dp,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = "Carico la mappa...",
                                        fontFamily = ArchivoFonts.body,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            },
                            error = {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Icon(
                                        Icons.Rounded.CloudOff,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(32.dp),
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = "Mappa non disponibile offline",
                                        fontFamily = ArchivoFonts.body,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 15.sp,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        textAlign = TextAlign.Center,
                                    )
                                    Spacer(Modifier.height(14.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        UninaActionPill(
                                            text = "Riprova",
                                            icon = Icons.Rounded.Refresh,
                                            onClick = { mapRetryNonce++ },
                                        )
                                        UninaActionPill(
                                            text = "Google Maps",
                                            icon = Icons.Rounded.Directions,
                                            onClick = { SystemIntents.openGoogleMaps(context, c.lat, c.lng, c.name) },
                                        )
                                    }
                                }
                            },
                        )
                        if (mapLoaded) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(12.dp)
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.background)
                                    .clickable { fullscreenCampus = c },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Rounded.Fullscreen,
                                    contentDescription = "Apri la mappa a schermo intero",
                                    tint = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { SystemIntents.openGoogleMaps(context, c.lat, c.lng, c.name) }
                            .padding(vertical = 18.dp),
                    ) {
                        Text(
                            text = c.name,
                            fontFamily = ArchivoFonts.body,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = c.address,
                            fontFamily = ArchivoFonts.body,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    }
                }
            }

            // Barra ricerca + 6 categorie
            item {
                UninaSearchPill(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = "Cerca aula, mensa, bus",
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                Spacer(Modifier.height(12.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(MAP_CATEGORIES) { (key, label) ->
                        UninaFilterChip(
                            label = label,
                            selected = selectedCategory == key,
                            onClick = { selectedCategory = key },
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            if (filteredPlaces.isEmpty()) {
                item {
                    UninaEmptyState(
                        icon = Icons.Rounded.LocationOn,
                        title = "Nessun luogo qui",
                        subtitle = "Prova un'altra categoria o l'altro campus.",
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }
            } else {
                itemsIndexed(filteredPlaces, key = { _, p -> p.id }) { idx, place ->
                    val isShortRoom = SHORT_ROOM_REGEX.matches(place.id)
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                        if (idx > 0) UninaDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    focusedPlaceId = place.id
                                    val cIdx = campuses.indexOfFirst {
                                        it.id.equals(place.campus, true) || it.name.contains(place.campus, true)
                                    }
                                    if (cIdx >= 0) selectedCampusIdx = cIdx
                                }
                                .padding(vertical = 15.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            if (isShortRoom) {
                                Text(
                                    text = place.id,
                                    fontFamily = ArchivoFonts.condensedNum,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 32.sp,
                                    lineHeight = 32.sp,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    textAlign = TextAlign.Center,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    modifier = Modifier.width(48.dp),
                                )
                            } else {
                                UninaFileIconTile(
                                    icon = when (place.category.lowercase()) {
                                        "trasporti" -> Icons.Rounded.Directions
                                        "servizi" -> Icons.Rounded.Dns
                                        "studio" -> Icons.Rounded.AutoStories
                                        "laboratorio" -> Icons.Rounded.Code
                                        else -> Icons.Rounded.LocationOn
                                    },
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = place.name,
                                    fontFamily = ArchivoFonts.body,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.5.sp,
                                    lineHeight = 20.sp,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val locationLabel = ContentHelpers.formatPlaceLocation(place.building, place.floor)
                                if (locationLabel.isNotEmpty()) {
                                    Text(
                                        text = locationLabel,
                                        fontFamily = ArchivoFonts.body,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    SystemIntents.openGoogleMaps(context, place.lat, place.lng, "${place.name} - ${place.campus}")
                                },
                                modifier = Modifier.size(44.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.Directions,
                                    contentDescription = "Indicazioni per ${place.name}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    fullscreenCampus?.let { campus ->
        FullscreenMapDialog(campus = campus, onDismiss = { fullscreenCampus = null })
    }
}

@Composable
private fun FullscreenMapDialog(
    campus: CampusDto,
    onDismiss: () -> Unit,
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var retryNonce by remember(campus.id) { mutableIntStateOf(0) }
    val context = LocalContext.current
    val mapRequest = remember(campus.mapImageUrl, retryNonce) {
        ImageRequest.Builder(context)
            .data(campus.mapImageUrl)
            .setParameter("retry", retryNonce, memoryCacheKey = null)
            .crossfade(true)
            .build()
    }
    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        val nextScale = (scale * zoomChange).coerceIn(1f, 4f)
        scale = nextScale
        offset = if (nextScale > 1.05f) {
            val maxPan = (nextScale - 1f) * 520f
            Offset(
                (offset.x + panChange.x).coerceIn(-maxPan, maxPan),
                (offset.y + panChange.y).coerceIn(-maxPan, maxPan),
            )
        } else {
            Offset.Zero
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val dialogView = LocalView.current
        val isDark = LocalIsDarkTheme.current
        DisposableEffect(dialogView, isDark) {
            val dialogWindow = (dialogView.parent as? DialogWindowProvider)?.window
            val activityWindow = dialogView.context.findActivityWindow()
            dialogWindow?.let { w ->
                WindowCompat.getInsetsController(w, dialogView).apply {
                    isAppearanceLightStatusBars = false
                    isAppearanceLightNavigationBars = false
                }
            }
            activityWindow?.let { w ->
                WindowCompat.getInsetsController(w, w.decorView).apply {
                    isAppearanceLightStatusBars = false
                    isAppearanceLightNavigationBars = false
                }
            }
            onDispose {
                activityWindow?.let { w ->
                    WindowCompat.getInsetsController(w, w.decorView).apply {
                        isAppearanceLightStatusBars = !isDark
                        isAppearanceLightNavigationBars = !isDark
                    }
                }
            }
        }
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = DarkCanvasBg,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                UninaSubBar(
                    title = if (campus.id.equals("MSA", true)) "Monte Sant'Angelo" else campus.id,
                    onBack = onDismiss,
                    contentColor = Color(0xFFF1F5F9),
                    subtitleColor = Color(0xFFA3B3C9),
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .transformable(transformState)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (scale > 1.2f) {
                                        scale = 1f
                                        offset = Offset.Zero
                                    } else {
                                        scale = 2.4f
                                    }
                                }
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    SubcomposeAsyncImage(
                        model = mapRequest,
                        contentDescription = campus.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offset.x
                                translationY = offset.y
                            },
                        loading = {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(34.dp),
                                    strokeWidth = 3.dp,
                                    color = Color(0xFFF1F5F9),
                                )
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = "Carico la mappa...",
                                    fontFamily = ArchivoFonts.body,
                                    fontSize = 14.5.sp,
                                    color = Color(0xFFA3B3C9),
                                )
                            }
                        },
                        error = {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    Icons.Rounded.CloudOff,
                                    contentDescription = null,
                                    tint = Color(0xFFA3B3C9),
                                    modifier = Modifier.size(36.dp),
                                )
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = "Mappa non disponibile offline",
                                    fontFamily = ArchivoFonts.body,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 16.sp,
                                    color = Color(0xFFF1F5F9),
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(Modifier.height(16.dp))
                                HeroTranslucentButton(
                                    text = "Riprova",
                                    icon = Icons.Rounded.Refresh,
                                    onFill = Color.White,
                                    onClick = { retryNonce++ },
                                )
                            }
                        },
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DarkCanvasBg)
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Pizzica per ingrandire",
                        fontFamily = ArchivoFonts.body,
                        fontSize = 14.5.sp,
                        color = Color(0xFFA3B3C9),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                scale = (scale - 0.5f).coerceAtLeast(1f)
                                if (scale == 1f) offset = Offset.Zero
                            },
                        ) {
                            Icon(Icons.Rounded.ZoomOut, "Riduci", tint = Color(0xFFF1F5F9))
                        }
                        Text(
                            text = "${(scale * 100).toInt()}%",
                            fontFamily = ArchivoFonts.body,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.5.sp,
                            color = Color(0xFFF1F5F9),
                            style = TextStyle(fontFeatureSettings = "tnum"),
                        )
                        IconButton(onClick = { scale = (scale + 0.5f).coerceAtMost(4f) }) {
                            Icon(Icons.Rounded.ZoomIn, "Ingrandisci", tint = Color(0xFFF1F5F9))
                        }
                    }
                }
            }
        }
    }
}
