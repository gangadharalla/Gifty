package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.ColorPalette
import com.example.core.ThemeMode
import com.example.data.AnalyticsEvent
import com.example.data.AppNotification
import com.example.data.ComparisonItem
import com.example.data.SearchHistoryEntry
import com.example.data.WishlistItem
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.RichGradientButton
import com.example.ui.components.StatusBanner
import com.example.ui.components.openExternalUrl
import com.example.ui.theme.BotanicalSage
import com.example.ui.theme.palettePreviewSwatches

private val CURRENCIES = listOf("USD", "EUR", "GBP", "INR", "CAD", "AUD")

@Composable
fun ProfileScreen(
    displayName: String,
    email: String?,
    photoUrl: String?,
    themeMode: ThemeMode,
    colorPalette: ColorPalette,
    currency: String,
    notificationsEnabled: Boolean,
    rememberSession: Boolean,
    initialTab: Int,
    wishlist: List<WishlistItem>,
    comparisons: List<ComparisonItem>,
    searchHistory: List<SearchHistoryEntry>,
    notifications: List<AppNotification>,
    analytics: List<AnalyticsEvent>,
    isProductApiConfigured: Boolean,
    isPlacesApiConfigured: Boolean,
    onRemoveWishlist: (String) -> Unit,
    onRemoveComparison: (String) -> Unit,
    onDeleteSearch: (String) -> Unit,
    onMarkNotificationRead: (String) -> Unit,
    onMarkAllRead: (List<String>) -> Unit,
    onChangeTheme: (ThemeMode) -> Unit,
    onChangeColorPalette: (ColorPalette) -> Unit,
    onChangeCurrency: (String) -> Unit,
    onChangeNotifications: (Boolean) -> Unit,
    onChangeRememberSession: (Boolean) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var activeTab by remember { mutableIntStateOf(initialTab) }
    var showSignOutDialog by remember { mutableStateOf(false) }

    LaunchedEffect(initialTab) {
        activeTab = initialTab
    }

    val unreadIds = remember(notifications) { notifications.filter { !it.read }.map { it.id } }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            title = { Text("Sign out of GIFTY?") },
            text = { Text("Your wishlist, gift boxes, reminders, and group gifts remain safely synced to your Google account.") },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutDialog = false
                        onSignOut()
                    }
                ) { Text("Sign Out") }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) { Text("Cancel") }
            }
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Profile Header Card
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!photoUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = photoUrl,
                        contentDescription = displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(52.dp).clip(CircleShape)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            displayName.take(1).uppercase(),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(displayName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (!email.isNullOrBlank()) {
                        Text(email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                IconButton(
                    onClick = { showSignOutDialog = true },
                    modifier = Modifier.testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign out", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }

        ScrollableTabRow(selectedTabIndex = activeTab, edgePadding = 12.dp) {
            Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text("Wishlist (${wishlist.size})") })
            Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text("Compare (${comparisons.size})") })
            Tab(selected = activeTab == 2, onClick = { activeTab = 2 }, text = { Text("Alerts (${unreadIds.size})") })
            Tab(selected = activeTab == 3, onClick = { activeTab = 3 }, text = { Text("History") })
            Tab(selected = activeTab == 4, onClick = { activeTab = 4 }, text = { Text("Insights") })
            Tab(selected = activeTab == 5, onClick = { activeTab = 5 }, text = { Text("Settings") })
        }

        when (activeTab) {
            // Wishlist
            0 -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (wishlist.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Outlined.FavoriteBorder,
                            title = "Your wishlist is empty",
                            subtitle = "Save thoughtful ideas from Discover to compare, pack into boxes, and buy anytime."
                        )
                    }
                } else {
                    items(wishlist, key = { it.id }) { item ->
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.title, style = MaterialTheme.typography.titleSmall)
                                        Text("${item.priceLabel} · ${item.merchant}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                        if (item.recipientName.isNotBlank()) {
                                            Text("For ${item.recipientName} (${item.occasion})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    IconButton(onClick = { onRemoveWishlist(item.id) }) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove from wishlist", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                                Button(
                                    onClick = { openExternalUrl(context, item.purchaseUrl) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Check Price & Buy")
                                    Spacer(Modifier.width(6.dp))
                                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Side-by-side Product Comparison
            1 -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (comparisons.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Outlined.Balance,
                            title = "Nothing pinned to compare",
                            subtitle = "Tap the scale icon on gift cards to compare price, rating, and personalization side by side."
                        )
                    }
                } else {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            comparisons.forEach { comp ->
                                Card(
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.width(230.dp)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                                            Text(comp.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                            IconButton(onClick = { onRemoveComparison(comp.id) }) {
                                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove comparison", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                        Text(comp.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        CompareRow("Price", comp.priceLabel)
                                        CompareRow("Source", if (comp.priceSource == "LIVE_API") "Live API" else "AI Estimate")
                                        CompareRow("Merchant", comp.merchant)
                                        CompareRow("Rating", "%.1f / 5.0".format(comp.rating))
                                        CompareRow("Custom", if (comp.personalizable) "Yes" else "Standard")
                                        CompareRow("Delivery", comp.availability)
                                        Button(
                                            onClick = { openExternalUrl(context, comp.purchaseUrl) },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("Buy")
                                            Spacer(Modifier.width(4.dp))
                                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Notifications Center
            2 -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (unreadIds.isNotEmpty()) {
                    item {
                        OutlinedButton(
                            onClick = { onMarkAllRead(unreadIds) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Mark all read (${unreadIds.size})")
                        }
                    }
                }
                if (notifications.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Outlined.Notifications,
                            title = "All caught up",
                            subtitle = "Alerts for reminders, wishlist saves, and group gifts appear here."
                        )
                    }
                } else {
                    items(notifications, key = { it.id }) { notif ->
                        Card(
                            onClick = { if (!notif.read) onMarkNotificationRead(notif.id) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (notif.read) MaterialTheme.colorScheme.surfaceContainerLowest
                                else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(notif.title, style = MaterialTheme.typography.titleSmall)
                                    Text(notif.type, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                }
                                Text(notif.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // Search History
            3 -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (searchHistory.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Outlined.History,
                            title = "No searches yet",
                            subtitle = "Your AI and voice gift discovery queries sync here."
                        )
                    }
                } else {
                    items(searchHistory, key = { it.id }) { entry ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.query, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${entry.mode} · ${entry.occasion} · ${entry.budgetLabel} (${entry.resultCount} ideas)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onDeleteSearch(entry.id) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete history item")
                                }
                            }
                        }
                    }
                }
            }

            // Analytics Insights
            4 -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile("Events", "${analytics.size}", Modifier.weight(1f))
                        StatTile("Saved", "${wishlist.size}", Modifier.weight(1f))
                        StatTile("Searches", "${searchHistory.size}", Modifier.weight(1f))
                    }
                }
                val grouped = analytics.groupBy { it.eventName }.entries.sortedByDescending { it.value.size }
                if (grouped.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Outlined.Analytics,
                            title = "No activity tracked yet",
                            subtitle = "Your gifting discovery patterns appear as you explore."
                        )
                    }
                } else {
                    items(grouped) { (name, list) ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(name.replace('_', ' ').replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.bodyMedium)
                                Text("${list.size}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }

            // Settings & API Integration Status
            5 -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 5 Color Palette Picker
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Outlined.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text("Color Combination", style = MaterialTheme.typography.titleMedium)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ColorPalette.entries.forEach { palette ->
                                    val (c1, c2) = palettePreviewSwatches(palette)
                                    val selected = colorPalette == palette
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .width(126.dp)
                                            .clickable { onChangeColorPalette(palette) }
                                            .testTag("palette_${palette.name.lowercase()}")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                            horizontalAlignment = Alignment.Start
                                        ) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Box(Modifier.size(22.dp).clip(CircleShape).background(c1).border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape))
                                                Box(Modifier.size(22.dp).clip(CircleShape).background(c2).border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape))
                                            }
                                            Text(
                                                palette.displayName,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                palette.description,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Outlined.Settings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text("Appearance & Preferences", style = MaterialTheme.typography.titleMedium)
                            }
                            Text("Brightness Mode", style = MaterialTheme.typography.labelLarge)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ThemeMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = themeMode == mode,
                                        onClick = { onChangeTheme(mode) },
                                        label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) }
                                    )
                                }
                            }
                            Text("Preferred Currency", style = MaterialTheme.typography.labelLarge)
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CURRENCIES.forEach { code ->
                                    FilterChip(
                                        selected = currency == code,
                                        onClick = { onChangeCurrency(code) },
                                        label = { Text(code) }
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Remember my sign-in", style = MaterialTheme.typography.bodyMedium)
                                    Text("Auto-restore your session when launching GIFTY", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(checked = rememberSession, onCheckedChange = onChangeRememberSession)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Reminder notifications", style = MaterialTheme.typography.bodyMedium)
                                    Text("Local alerts for birthdays & events", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(checked = notificationsEnabled, onCheckedChange = onChangeNotifications)
                            }
                        }
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Connected Services & API Status", style = MaterialTheme.typography.titleMedium)
                            IntegrationStatusRow("Firebase AI Logic (Gemini)", true, "Active via App Check")
                            IntegrationStatusRow("Cloud Firestore & Google Auth", true, "Active (zero-trust isolated)")
                            IntegrationStatusRow("OpenStreetMap Nearby Stores", true, "Active (3 mirrors + fallback)")
                            IntegrationStatusRow(
                                "Live Shopping Prices (SerpAPI)",
                                isProductApiConfigured,
                                if (isProductApiConfigured) "Active" else "Optional: PRODUCT_SEARCH_API_KEY"
                            )
                            IntegrationStatusRow(
                                "Google Places Enrichment",
                                isPlacesApiConfigured,
                                if (isPlacesApiConfigured) "Active" else "Optional: GOOGLE_PLACES_API_KEY"
                            )
                        }
                    }
                }

                item {
                    StatusBanner(
                        icon = Icons.Outlined.Info,
                        message = "GIFTY never fabricates live inventory, coupons, or checkout pages. Purchases open directly at verified retailers."
                    )
                }

                item {
                    RichGradientButton(
                        onClick = { showSignOutDialog = true },
                        modifier = Modifier.fillMaxWidth().testTag("settings_sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Sign out of GIFTY")
                    }
                }
            }
        }
    }
}

@Composable
private fun CompareRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
    ) {
        Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}

@Composable
private fun IntegrationStatusRow(name: String, active: Boolean, subtitle: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(
            imageVector = if (active) Icons.Filled.CheckCircle else Icons.Outlined.Info,
            contentDescription = if (active) "Active" else "Optional configuration needed",
            tint = if (active) BotanicalSage else MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(20.dp)
        )
    }
}
