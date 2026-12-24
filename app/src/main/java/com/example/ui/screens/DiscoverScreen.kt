package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ComparisonItem
import com.example.data.GiftCandidate
import com.example.data.LiveShoppingResult
import com.example.data.RecipientProfile
import com.example.data.SearchHistoryEntry
import com.example.data.SearchMode
import com.example.data.UiState
import com.example.data.WishlistItem
import com.example.data.formatMoney
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GiftCandidateCard
import com.example.ui.components.GiftyWordmark
import com.example.ui.components.ProcessStepHeader
import com.example.ui.components.StatusBanner

private val OCCASIONS = listOf("Birthday", "Anniversary", "Wedding", "Housewarming", "Thank You", "Graduation", "Holiday")

private val STARTER_PROMPTS = listOf(
    "Cozy coffee lover turning 30, likes minimalist ceramics",
    "Thoughtful housewarming gift for a couple who loves plants",
    "Tech-savvy traveler who works from cafes",
    "Self-care birthday gift set under \$60"
)

@Composable
fun DiscoverScreen(
    currency: String,
    discoveryState: UiState<Pair<String, List<GiftCandidate>>>,
    liveShoppingState: LiveShoppingResult?,
    isProductApiConfigured: Boolean,
    recipients: List<RecipientProfile>,
    wishlist: List<WishlistItem>,
    comparisons: List<ComparisonItem>,
    searchHistory: List<SearchHistoryEntry>,
    unreadNotificationCount: Int,
    onSearch: (query: String, occasion: String, recipient: RecipientProfile?, min: Double, max: Double, lastMinute: Boolean, mode: SearchMode) -> Unit,
    onOpenCandidate: (GiftCandidate) -> Unit,
    onSaveWishlist: (GiftCandidate) -> Unit,
    onAddCompare: (GiftCandidate) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenNearbyStores: () -> Unit,
    onNotifyMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    var selectedOccasion by remember { mutableStateOf("Birthday") }
    var selectedRecipient by remember { mutableStateOf<RecipientProfile?>(null) }
    var lastMinute by remember { mutableStateOf(false) }
    var showBudgetFilters by remember { mutableStateOf(false) }
    var budgetRange by remember { mutableStateOf(25f..120f) }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull().orEmpty()
            if (spoken.isNotBlank()) {
                query = spoken
                onSearch(
                    spoken,
                    selectedOccasion,
                    selectedRecipient,
                    budgetRange.start.toDouble(),
                    budgetRange.endInclusive.toDouble(),
                    lastMinute,
                    SearchMode.VOICE
                )
            }
        }
    }

    val savedTitles = remember(wishlist) { wishlist.map { it.title.lowercase() }.toSet() }
    val comparedTitles = remember(comparisons) { comparisons.map { it.title.lowercase() }.toSet() }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GiftyWordmark(showTagline = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenNearbyStores,
                        modifier = Modifier.testTag("header_stores_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Storefront,
                            contentDescription = "Nearby gift shops",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier.testTag("header_notifications_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadNotificationCount > 0) {
                                    Badge { Text("$unreadNotificationCount") }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Notifications,
                                contentDescription = "Notifications",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        item {
            val step = when {
                wishlist.isNotEmpty() || comparisons.isNotEmpty() -> 2
                discoveryState is UiState.Success -> 1
                else -> 0
            }
            ProcessStepHeader(
                steps = listOf("Describe", "Compare", "Buy"),
                activeStep = step
            )
        }

        // Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(26.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_gifty_1798031280123),
                    contentDescription = "Curated pastel gift boxes",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xD93E1828),
                                    Color(0x883E1828),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = Color.White.copy(alpha = 0.22f)
                    ) {
                        Text(
                            text = "AI GIFT CONCIERGE",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Find a gift they'll\nactually remember.",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Describe them. Check real shops. Buy with confidence.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }
        }

        // Search Box + Voice + Filter
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                tonalElevation = 1.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = {
                            Text(
                                "e.g., Sister who loves matcha, pottery & slow Sundays",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        },
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { showBudgetFilters = !showBudgetFilters },
                                    modifier = Modifier.testTag("toggle_budget_button")
                                ) {
                                    Icon(
                                        Icons.Outlined.Tune,
                                        contentDescription = "Budget filter",
                                        tint = if (showBudgetFilters) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Describe the gift you need")
                                        }
                                        try {
                                            voiceLauncher.launch(intent)
                                        } catch (_: Exception) {
                                            onNotifyMessage("Voice search is unavailable on this device.")
                                        }
                                    },
                                    modifier = Modifier.testTag("voice_search_button")
                                ) {
                                    Icon(
                                        Icons.Filled.Mic,
                                        contentDescription = "Voice gift search",
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        ),
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("gift_search_input")
                    )

                    // Occasion Pills + Last Minute
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = lastMinute,
                            onClick = { lastMinute = !lastMinute },
                            label = { Text("Last-Minute") },
                            leadingIcon = {
                                Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ),
                            modifier = Modifier.testTag("last_minute_chip")
                        )
                        OCCASIONS.forEach { occ ->
                            FilterChip(
                                selected = selectedOccasion == occ,
                                onClick = { selectedOccasion = occ },
                                label = { Text(occ) }
                            )
                        }
                    }

                    // Saved Recipient Selector
                    if (recipients.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Outlined.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            FilterChip(
                                selected = selectedRecipient == null,
                                onClick = { selectedRecipient = null },
                                label = { Text("Anyone") }
                            )
                            recipients.forEach { rec ->
                                FilterChip(
                                    selected = selectedRecipient?.id == rec.id,
                                    onClick = {
                                        selectedRecipient = rec
                                        budgetRange = rec.budgetMin.toFloat().coerceIn(10f, 450f)..rec.budgetMax.toFloat().coerceIn(20f, 500f)
                                    },
                                    label = { Text(rec.name) }
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = showBudgetFilters) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            val minBudget = budgetRange.start.toInt().toDouble()
                            val maxBudget = budgetRange.endInclusive.toInt().toDouble()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Budget Range", style = MaterialTheme.typography.labelMedium)
                                Text(
                                    "${formatMoney(minBudget, currency)} – ${formatMoney(maxBudget, currency)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            RangeSlider(
                                value = budgetRange,
                                onValueChange = {
                                    budgetRange = it.start.toInt().toFloat()..it.endInclusive.toInt().toFloat()
                                },
                                valueRange = 10f..500f
                            )
                        }
                    }

                    val minBudget = budgetRange.start.toInt().toDouble()
                    val maxBudget = budgetRange.endInclusive.toInt().toDouble()
                    Button(
                        onClick = {
                            onSearch(
                                query,
                                selectedOccasion,
                                selectedRecipient,
                                minBudget,
                                maxBudget,
                                lastMinute,
                                SearchMode.TEXT
                            )
                        },
                        enabled = discoveryState !is UiState.Loading,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("discover_gifts_button")
                    ) {
                        if (discoveryState is UiState.Loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Curating thoughtful ideas…")
                        } else {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Discover Gifts (${formatMoney(minBudget, currency)}–${formatMoney(maxBudget, currency)})")
                        }
                    }
                }
            }
        }

        // Honest pricing source notice
        if (!isProductApiConfigured) {
            item {
                StatusBanner(
                    message = "AI-curated ideas include estimated prices and live retailer search links. Tap any gift to check current merchant pricing.",
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Results Section
        when (discoveryState) {
            is UiState.Idle -> {
                item {
                    Text(
                        "Try a prompt",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(STARTER_PROMPTS) { prompt ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                query = prompt
                                onSearch(
                                    prompt,
                                    selectedOccasion,
                                    selectedRecipient,
                                    budgetRange.start.toDouble(),
                                    budgetRange.endInclusive.toDouble(),
                                    lastMinute,
                                    SearchMode.TEXT
                                )
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(prompt, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        }
                    }
                }
                if (searchHistory.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.History, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Recent searches", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            searchHistory.take(6).forEach { entry ->
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        query = entry.query
                                        onSearch(
                                            entry.query,
                                            entry.occasion.ifBlank { selectedOccasion },
                                            selectedRecipient,
                                            budgetRange.start.toDouble(),
                                            budgetRange.endInclusive.toDouble(),
                                            entry.mode == SearchMode.LAST_MINUTE.name,
                                            SearchMode.TEXT
                                        )
                                    },
                                    label = { Text(entry.query.take(28)) }
                                )
                            }
                        }
                    }
                }
            }

            is UiState.Loading -> {
                item {
                    EmptyStatePanel(
                        icon = Icons.Filled.AutoAwesome,
                        title = "Personalizing recommendations…",
                        subtitle = "Matching interests, occasion, budget, and delivery speed with Gemini."
                    )
                }
            }

            is UiState.Error -> {
                item {
                    StatusBanner(
                        message = discoveryState.message,
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }

            is UiState.Success -> {
                val (summary, ideas) = discoveryState.data
                // Live Verified Listings if API configured
                if (liveShoppingState != null && liveShoppingState.items.isNotEmpty()) {
                    item {
                        Text(
                            text = "Live Merchant Offers (${liveShoppingState.providerName})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    items(liveShoppingState.items.take(6), key = { "live_${it.localId}" }) { item ->
                        GiftCandidateCard(
                            candidate = item,
                            isSaved = item.title.lowercase() in savedTitles,
                            isCompared = item.title.lowercase() in comparedTitles,
                            onCardClick = { onOpenCandidate(item) },
                            onSaveClick = { onSaveWishlist(item) },
                            onCompareClick = { onAddCompare(item) }
                        )
                    }
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "AI-Curated Picks",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                items(ideas, key = { it.localId }) { candidate ->
                    GiftCandidateCard(
                        candidate = candidate,
                        isSaved = candidate.title.lowercase() in savedTitles,
                        isCompared = candidate.title.lowercase() in comparedTitles,
                        onCardClick = { onOpenCandidate(candidate) },
                        onSaveClick = { onSaveWishlist(candidate) },
                        onCompareClick = { onAddCompare(candidate) }
                    )
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
