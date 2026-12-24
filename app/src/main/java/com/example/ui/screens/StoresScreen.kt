package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.GeoPoint
import com.example.data.NearbyStore
import com.example.data.UiState
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ProcessStepHeader
import com.example.ui.components.StatusBanner
import com.example.ui.components.openExternalUrl
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlin.math.cos
import kotlin.math.hypot

@SuppressLint("MissingPermission")
@Composable
fun StoresScreen(
    storesState: UiState<List<NearbyStore>>,
    currentGeo: GeoPoint?,
    isPlacesApiConfigured: Boolean,
    onLoadByCoords: (lat: Double, lon: Double, label: String, radiusMeters: Int) -> Unit,
    onSearchCity: (city: String, radiusMeters: Int) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var cityInput by remember { mutableStateOf("") }
    var radiusMeters by remember { mutableIntStateOf(5000) }
    var selectedCategory by remember { mutableStateOf("All") }
    var selectedStore by remember { mutableStateOf<NearbyStore?>(null) }
    var zoomScale by remember { mutableFloatStateOf(1f) }

    val fusedClient = remember(context) { LocationServices.getFusedLocationProviderClient(context) }

    fun fetchCurrentGps() {
        val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) {
            onNotify("Location permission required to find nearby shops.")
            return
        }
        fusedClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
            .addOnSuccessListener { loc ->
                if (loc != null) {
                    onLoadByCoords(loc.latitude, loc.longitude, "Your current location", radiusMeters)
                } else {
                    fusedClient.lastLocation.addOnSuccessListener { last ->
                        if (last != null) {
                            onLoadByCoords(last.latitude, last.longitude, "Last known location", radiusMeters)
                        } else {
                            onNotify("GPS fix unavailable. Enter a city below to discover real shops.")
                        }
                    }
                }
            }
            .addOnFailureListener {
                onNotify("Could not read GPS location. Try searching a city.")
            }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        if (perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            fetchCurrentGps()
        } else {
            onNotify("Location denied. You can still search any city below.")
        }
    }

    val storesList = (storesState as? UiState.Success)?.data.orEmpty()
    val categories = remember(storesList) {
        listOf("All") + storesList.map { it.category }.distinct().sorted().take(8)
    }
    val filteredStores = remember(storesList, selectedCategory) {
        if (selectedCategory == "All") storesList else storesList.filter { it.category == selectedCategory }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Nearby Gift Shops", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                Text(
                    if (isPlacesApiConfigured)
                        "Real physical boutiques, florists, bookshops & gift stores via Google Places."
                    else
                        "Real physical boutiques, florists, bookshops & gift stores via OpenStreetMap.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val step = when {
                    selectedStore != null -> 2
                    filteredStores.isNotEmpty() -> 1
                    else -> 0
                }
                ProcessStepHeader(
                    steps = listOf("Locate", "Browse", "Go"),
                    activeStep = step
                )
            }
        }

        // Boutique Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(124.dp)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_nearby_boutique_1798031280261),
                    contentDescription = "Boutique gift shop",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.horizontalGradient(listOf(Color(0xCC28171E), Color.Transparent)))
                )
                Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("Local Pickup & Directions", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text(
                        currentGeo?.label ?: "Allow GPS or search a city",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
            }
        }

        // Location Search Controls
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = cityInput,
                            onValueChange = { cityInput = it },
                            placeholder = { Text("City or area (e.g., Austin, TX)") },
                            singleLine = true,
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f).testTag("store_city_input")
                        )
                        Button(
                            onClick = { onSearchCity(cityInput, radiusMeters) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(52.dp).testTag("store_search_button")
                        ) {
                            Text("Go")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                                if (granted) fetchCurrentGps()
                                else permissionLauncher.launch(
                                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("use_my_location_button")
                        ) {
                            Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Use GPS")
                        }
                        listOf(2000 to "2 km", 5000 to "5 km", 10000 to "10 km").forEach { (r, label) ->
                            FilterChip(
                                selected = radiusMeters == r,
                                onClick = {
                                    radiusMeters = r
                                    currentGeo?.let { onLoadByCoords(it.latitude, it.longitude, it.label, r) }
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }
        }

        // Honest stock confirmation notice
        item {
            StatusBanner(
                message = "Live in-store stock isn't available from public map data. Call or visit the shop to confirm item availability."
            )
        }

        // Interactive Spatial Map (when coordinates are known)
        if (currentGeo != null && filteredStores.isNotEmpty()) {
            item {
                InteractiveStoreMap(
                    center = currentGeo,
                    stores = filteredStores,
                    selectedStore = selectedStore,
                    radiusMeters = radiusMeters,
                    zoomScale = zoomScale,
                    onZoomChange = { zoomScale = it.coerceIn(0.6f, 2.8f) },
                    onSelectStore = { selectedStore = it }
                )
            }
        }

        if (categories.size > 1) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) }
                        )
                    }
                }
            }
        }

        when (storesState) {
            is UiState.Idle -> {
                item {
                    EmptyStatePanel(
                        icon = Icons.Outlined.Storefront,
                        title = "Discover real gift stores",
                        subtitle = "Tap \"Use GPS\" or enter your city to plot nearby boutiques, florists, bookshops, and craft stores."
                    )
                }
            }
            is UiState.Loading -> {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
            is UiState.Error -> {
                item {
                    StatusBanner(
                        message = storesState.message,
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
            is UiState.Success -> {
                if (filteredStores.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Outlined.Storefront,
                            title = "No shops found in this radius",
                            subtitle = "Try expanding to 10 km or searching a nearby city center."
                        )
                    }
                } else {
                    items(filteredStores, key = { it.id }) { store ->
                        StoreCard(
                            store = store,
                            highlighted = selectedStore?.id == store.id,
                            onSelect = { selectedStore = store },
                            onDirections = {
                                val navUrl = "https://www.google.com/maps/dir/?api=1&destination=${store.latitude},${store.longitude}"
                                openExternalUrl(context, navUrl)
                            },
                            onCall = {
                                try {
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${store.phone}")))
                                } catch (_: Exception) {
                                    onNotify("Could not open dialer.")
                                }
                            },
                            onWebsite = {
                                val url = if (store.website.startsWith("http")) store.website else "https://${store.website}"
                                openExternalUrl(context, url)
                            }
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun InteractiveStoreMap(
    center: GeoPoint,
    stores: List<NearbyStore>,
    selectedStore: NearbyStore?,
    radiusMeters: Int,
    zoomScale: Float,
    onZoomChange: (Float) -> Unit,
    onSelectStore: (NearbyStore) -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerLow
    val ringColor = MaterialTheme.colorScheme.outline

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = surfaceColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(stores, center, zoomScale, radiusMeters) {
                            detectTapGestures { tapOffset ->
                                val w = size.width.toFloat()
                                val h = size.height.toFloat()
                                val maxKm = (radiusMeters / 1000.0).coerceAtLeast(1.0)
                                val scale = (minOf(w, h) * 0.42f * zoomScale) / maxKm.toFloat()
                                val hit = stores.minByOrNull { s ->
                                    val dxKm = (s.longitude - center.longitude) * 111.32 * cos(Math.toRadians(center.latitude))
                                    val dyKm = (s.latitude - center.latitude) * 110.574
                                    val px = w / 2f + dxKm.toFloat() * scale
                                    val py = h / 2f - dyKm.toFloat() * scale
                                    hypot(tapOffset.x - px, tapOffset.y - py)
                                }
                                if (hit != null) onSelectStore(hit)
                            }
                        }
                ) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val maxRadius = minOf(size.width, size.height) * 0.42f * zoomScale
                    val maxKm = (radiusMeters / 1000.0).coerceAtLeast(1.0)
                    val pxPerKm = maxRadius / maxKm.toFloat()

                    // Distance rings
                    listOf(0.33f, 0.66f, 1.0f).forEach { factor ->
                        drawCircle(
                            color = ringColor.copy(alpha = 0.35f),
                            radius = maxRadius * factor,
                            center = Offset(cx, cy),
                            style = Stroke(width = 1.5f)
                        )
                    }

                    // Store pins
                    stores.forEach { s ->
                        val dxKm = (s.longitude - center.longitude) * 111.32 * cos(Math.toRadians(center.latitude))
                        val dyKm = (s.latitude - center.latitude) * 110.574
                        val px = cx + dxKm.toFloat() * pxPerKm
                        val py = cy - dyKm.toFloat() * pxPerKm
                        val isSelected = s.id == selectedStore?.id
                        if (isSelected) {
                            drawCircle(color = secondary.copy(alpha = 0.28f), radius = 26f, center = Offset(px, py))
                        }
                        drawCircle(
                            color = if (isSelected) secondary else primary,
                            radius = if (isSelected) 13f else 9f,
                            center = Offset(px, py)
                        )
                        drawCircle(color = Color.White, radius = 3.5f, center = Offset(px, py))
                    }

                    // User center pin
                    drawCircle(color = tertiary.copy(alpha = 0.25f), radius = 22f, center = Offset(cx, cy))
                    drawCircle(color = tertiary, radius = 10f, center = Offset(cx, cy))
                    drawCircle(color = Color.White, radius = 4f, center = Offset(cx, cy))
                }

                // Zoom Controls
                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)) {
                        IconButton(onClick = { onZoomChange(zoomScale + 0.3f) }) {
                            Icon(Icons.Filled.Add, contentDescription = "Zoom in")
                        }
                    }
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)) {
                        IconButton(onClick = { onZoomChange(zoomScale - 0.3f) }) {
                            Icon(Icons.Filled.Remove, contentDescription = "Zoom out")
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                    modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)
                ) {
                    Text(
                        "${stores.size} shops · tap pin",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            if (selectedStore != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(selectedStore.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${selectedStore.category} · ${"%.1f".format(selectedStore.distanceKm)} km away", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun StoreCard(
    store: NearbyStore,
    highlighted: Boolean,
    onSelect: () -> Unit,
    onDirections: () -> Unit,
    onCall: () -> Unit,
    onWebsite: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect() }
            .testTag("store_card_${store.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (highlighted) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        border = BorderStroke(
            width = if (highlighted) 1.5.dp else 1.dp,
            color = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(store.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                        if (store.rating > 0.0) {
                            Text(
                                "★ ${"%.1f".format(store.rating)}" + if (store.userRatingCount > 0) " (${store.userRatingCount})" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Text(store.name, style = MaterialTheme.typography.titleMedium)
                    Text(store.address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.tertiaryContainer) {
                    Text(
                        "${"%.1f".format(store.distanceKm)} km",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            if (store.openingHours.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(store.openingHours, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onDirections,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Directions")
                }
                if (store.phone.isNotBlank()) {
                    OutlinedButton(onClick = onCall, shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Filled.Call, contentDescription = "Call store", modifier = Modifier.size(16.dp))
                    }
                }
                if (store.website.isNotBlank()) {
                    OutlinedButton(onClick = onWebsite, shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Outlined.Language, contentDescription = "Store website", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}
