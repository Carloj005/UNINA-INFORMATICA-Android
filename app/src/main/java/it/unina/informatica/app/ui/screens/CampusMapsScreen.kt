package it.unina.informatica.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import it.unina.informatica.app.data.model.CampusPlacesPayload
import it.unina.informatica.app.ui.components.InfoBadge
import it.unina.informatica.app.ui.components.SystemIntents

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampusMapsScreen(
    campusData: CampusPlacesPayload,
    initialQuery: String = "",
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var selectedCampusIdx by remember { mutableIntStateOf(0) }
    var query by remember(initialQuery) { mutableStateOf(initialQuery) }
    var selectedCategory by remember { mutableStateOf("Tutti") }

    val campuses = campusData.campuses
    val currentCampus = campuses.getOrNull(selectedCampusIdx)

    var scale by remember(selectedCampusIdx) { mutableFloatStateOf(1f) }
    var offset by remember(selectedCampusIdx) { mutableStateOf(Offset.Zero) }
    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        scale = (scale * zoomChange).coerceIn(1f, 3.5f)
        offset = if (scale > 1.05f) offset + panChange else Offset.Zero
    }

    val categories = listOf("Tutti", "Aula", "Laboratorio", "Servizi", "Studio", "Trasporti")
    val filteredPlaces = remember(campusData.places, query, selectedCategory) {
        val q = query.trim().lowercase()
        campusData.places.filter { p ->
            val okCat = selectedCategory == "Tutti" || p.category.equals(selectedCategory, true)
            val okQ = q.isBlank() ||
                p.id.lowercase().contains(q) ||
                p.name.lowercase().contains(q) ||
                p.building.lowercase().contains(q) ||
                p.campus.lowercase().contains(q) ||
                p.notes.lowercase().contains(q)
            okCat && okQ
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Mappe & Aule Campus") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Indietro") }
                },
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (campuses.isNotEmpty()) {
                item {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        campuses.forEachIndexed { idx, c ->
                            SegmentedButton(
                                selected = selectedCampusIdx == idx,
                                onClick = { selectedCampusIdx = idx },
                                shape = SegmentedButtonDefaults.itemShape(idx, campuses.size),
                                label = { Text(c.id) },
                            )
                        }
                    }
                }
            }

            currentCampus?.let { c ->
                item {
                    Card {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(c.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(c.address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                AssistChip(
                                    onClick = { SystemIntents.openGoogleMaps(context, c.lat, c.lng, c.name) },
                                    leadingIcon = { Icon(Icons.Rounded.Directions, null, Modifier.size(16.dp)) },
                                    label = { Text("Naviga") },
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .transformable(transformState),
                                contentAlignment = Alignment.Center,
                            ) {
                                AsyncImage(
                                    model = c.mapImageUrl,
                                    contentDescription = "Mappa ${c.name}",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = scale
                                            scaleY = scale
                                            translationX = offset.x
                                            translationY = offset.y
                                        },
                                )
                            }
                            Text(
                                "Pizzica con due dita per ingrandire la mappa (${(scale * 100).toInt()}%)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("Cerca aula, edificio, mensa, bus (es. CL-T-2, A5, T7)...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.take(4).forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) },
                        )
                    }
                }
            }

            items(filteredPlaces, key = { it.id }) { place ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Rounded.Place, null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(place.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                InfoBadge(text = place.campus)
                            }
                            Text("${place.building} • ${place.floor}", style = MaterialTheme.typography.bodySmall)
                            if (place.notes.isNotBlank()) {
                                Text(place.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(onClick = { SystemIntents.openGoogleMaps(context, place.lat, place.lng, "${place.name} - ${place.campus}") }) {
                            Icon(Icons.Rounded.Directions, "Apri in Google Maps")
                        }
                    }
                }
            }
        }
    }
}
