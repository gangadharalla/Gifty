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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.GiftBox
import com.example.data.UiState
import com.example.data.WishlistItem
import com.example.data.formatMoney
import com.example.ui.components.AnimatedGiftBoxPreview
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ProcessStepHeader
import com.example.ui.components.RichGradientButton
import com.example.ui.components.StatusBanner
import com.example.ui.components.shareText

private val WRAP_SWATCHES = listOf(
    "Blush Linen" to Color(0xFFE7B8C3),
    "Botanical Sage" to Color(0xFF8EB09B),
    "Warm Kraft" to Color(0xFFCFA981),
    "Soft Lavender" to Color(0xFFC4B3DC),
    "Ivory Silk" to Color(0xFFEFE4D8),
    "Midnight Navy" to Color(0xFF33476E),
    "Emerald Velvet" to Color(0xFF2D6551),
    "Terracotta Clay" to Color(0xFFBA6D58),
)

private val RIBBON_SWATCHES = listOf(
    "Berry Plum" to Color(0xFF6D2E46),
    "Coral Rose" to Color(0xFFC86472),
    "Sage Green" to Color(0xFF4C6F5C),
    "Champagne" to Color(0xFFC79A5A),
    "Ivory Pearl" to Color(0xFFEDE2DC),
    "Midnight Blue" to Color(0xFF22335C),
)

private val NOTE_TONES = listOf("Heartfelt", "Funny", "Romantic", "Poetic", "Short & Sweet", "Formal")

private fun wrapColorFor(name: String): Color =
    WRAP_SWATCHES.firstOrNull { it.first.equals(name, ignoreCase = true) }?.second ?: Color(0xFFE7B8C3)

private fun ribbonColorFor(name: String): Color =
    RIBBON_SWATCHES.firstOrNull { it.first.equals(name, ignoreCase = true) }?.second ?: Color(0xFF6D2E46)

@Composable
fun BuilderScreen(
    currency: String,
    prefillItemTitle: String,
    prefillRecipient: String,
    prefillOccasion: String,
    wishlist: List<WishlistItem>,
    savedBoxes: List<GiftBox>,
    cardMessageState: UiState<String>,
    onGenerateNote: (recipient: String, occasion: String, tone: String, giftSummary: String) -> Unit,
    onClearPrefill: () -> Unit,
    onSaveBox: (name: String, recipient: String, occasion: String, wrap: String, ribbon: String, note: String, tone: String, items: String, total: Double) -> Unit,
    onDeleteBox: (String) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var boxName by remember { mutableStateOf("") }
    var recipient by remember { mutableStateOf(prefillRecipient) }
    var occasion by remember { mutableStateOf(prefillOccasion.ifBlank { "Birthday" }) }
    var selectedWrap by remember { mutableStateOf(WRAP_SWATCHES.first().first) }
    var selectedRibbon by remember { mutableStateOf(RIBBON_SWATCHES[3].first) }
    var selectedTone by remember { mutableStateOf(NOTE_TONES.first()) }
    var customItems by remember { mutableStateOf(prefillItemTitle) }
    var estimatedPriceText by remember { mutableStateOf("65") }
    var cardNote by remember { mutableStateOf("") }
    var isLidOpen by remember { mutableStateOf(false) }

    val parsedItems = remember(customItems) {
        customItems.split(",").map { it.trim() }.filter { it.isNotBlank() }
    }

    val activeProcessStep = when {
        parsedItems.isEmpty() -> 0
        cardNote.isBlank() -> 1
        else -> 2
    }

    LaunchedEffect(prefillItemTitle, prefillRecipient, prefillOccasion) {
        if (prefillItemTitle.isNotBlank()) {
            customItems = if (customItems.isBlank()) prefillItemTitle else "$customItems, $prefillItemTitle"
            if (prefillRecipient.isNotBlank()) recipient = prefillRecipient
            if (prefillOccasion.isNotBlank()) occasion = prefillOccasion
            isLidOpen = true
            onClearPrefill()
        }
    }

    LaunchedEffect(cardMessageState) {
        if (cardMessageState is UiState.Success) {
            cardNote = cardMessageState.data
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Gift Box Builder", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Pick items, preview your animated box & craft a personal card note.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ProcessStepHeader(
                    steps = listOf("Items", "Wrap & Bow", "Card Note"),
                    activeStep = activeProcessStep
                )
            }
        }

        // Interactive Animated 3D Gift Box Preview showing selected color, ribbon & items!
        item {
            AnimatedGiftBoxPreview(
                wrapName = selectedWrap,
                boxBaseColor = wrapColorFor(selectedWrap),
                ribbonName = selectedRibbon,
                ribbonColor = ribbonColorFor(selectedRibbon),
                occasion = occasion.ifBlank { "Special Gift" },
                items = parsedItems,
                isLidOpen = isLidOpen,
                onToggleLid = { isLidOpen = !isLidOpen }
            )
        }

        // Wrap Color & Ribbon Swatches
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("1. Box Wrap Color", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        WRAP_SWATCHES.forEach { (label, color) ->
                            val active = selectedWrap == label
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable {
                                    selectedWrap = label
                                    isLidOpen = false
                                }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .border(
                                            width = if (active) 2.5.dp else 1.dp,
                                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                            shape = CircleShape
                                        )
                                        .padding(5.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = label.substringBefore(" "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }

                    Text("2. Ribbon & Bow Color", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RIBBON_SWATCHES.forEach { (label, color) ->
                            val active = selectedRibbon == label
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable {
                                    selectedRibbon = label
                                    isLidOpen = false
                                }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .border(
                                            width = if (active) 2.5.dp else 1.dp,
                                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                            shape = CircleShape
                                        )
                                        .padding(5.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = label.substringBefore(" "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = boxName,
                        onValueChange = { boxName = it },
                        label = { Text("Box name") },
                        placeholder = { Text("e.g., Sunday Calm Birthday Box") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("builder_box_name_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = recipient,
                            onValueChange = { recipient = it },
                            label = { Text("For who?") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = occasion,
                            onValueChange = { occasion = it },
                            label = { Text("Occasion") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = customItems,
                        onValueChange = {
                            customItems = it
                            if (it.isNotBlank() && !isLidOpen) isLidOpen = true
                        },
                        label = { Text("Items packed inside (comma separated)") },
                        placeholder = { Text("Ceramic mug, spiced chai candle, linen card") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("builder_items_input")
                    )

                    if (wishlist.isNotEmpty()) {
                        Text("Tap to pack from Wishlist", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            wishlist.take(10).forEach { w ->
                                val alreadyIn = parsedItems.any { it.equals(w.title, ignoreCase = true) }
                                FilterChip(
                                    selected = alreadyIn,
                                    onClick = {
                                        val updated = if (alreadyIn) {
                                            parsedItems.filterNot { it.equals(w.title, ignoreCase = true) }
                                        } else {
                                            parsedItems + w.title
                                        }
                                        customItems = updated.joinToString(", ")
                                        isLidOpen = true
                                    },
                                    label = { Text((if (alreadyIn) "✓ " else "+ ") + w.title.take(22)) }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = estimatedPriceText,
                        onValueChange = { input -> estimatedPriceText = input.filter { it.isDigit() || it == '.' } },
                        label = { Text("Estimated total ($currency)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // AI Gift Message Generator
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("3. AI Gift Message Generator", style = MaterialTheme.typography.titleMedium)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NOTE_TONES.forEach { tone ->
                            FilterChip(
                                selected = selectedTone == tone,
                                onClick = { selectedTone = tone },
                                label = { Text(tone) }
                            )
                        }
                    }

                    if (cardMessageState is UiState.Error) {
                        StatusBanner(
                            message = cardMessageState.message,
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }

                    OutlinedTextField(
                        value = cardNote,
                        onValueChange = { cardNote = it },
                        label = { Text("Card message") },
                        placeholder = { Text("Tap Generate Note to write a heartfelt message…") },
                        minLines = 3,
                        maxLines = 6,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("builder_card_note_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onGenerateNote(recipient, occasion, selectedTone, customItems) },
                            enabled = cardMessageState !is UiState.Loading,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).testTag("generate_note_button")
                        ) {
                            if (cardMessageState is UiState.Loading) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                Spacer(Modifier.width(6.dp))
                                Text("Writing…")
                            } else {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Generate Note")
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                if (cardNote.isNotBlank()) {
                                    clipboard.setText(AnnotatedString(cardNote))
                                    onNotify("Message copied to clipboard")
                                }
                            },
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copy message", modifier = Modifier.size(18.dp))
                        }
                        OutlinedButton(
                            onClick = {
                                if (cardNote.isNotBlank()) shareText(context, "Gift Card Note", cardNote)
                            },
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = "Share message", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        item {
            RichGradientButton(
                onClick = {
                    val price = estimatedPriceText.toDoubleOrNull() ?: 0.0
                    val name = boxName.ifBlank { "${recipient.ifBlank { "Special" }} $occasion Box" }
                    onSaveBox(name, recipient, occasion, selectedWrap, selectedRibbon, cardNote, selectedTone, customItems, price)
                    boxName = ""
                },
                modifier = Modifier.fillMaxWidth().testTag("save_gift_box_button")
            ) {
                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Save Gift Box to Cloud")
            }
        }

        // Saved Boxes List with color-matched mini gift box badge & tap-to-preview
        item {
            Spacer(Modifier.height(4.dp))
            Text("Saved Gift Boxes (${savedBoxes.size})", style = MaterialTheme.typography.titleMedium)
        }
        if (savedBoxes.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Filled.CardGiftcard,
                    title = "No saved gift boxes yet",
                    subtitle = "Design a custom hamper above and save it to preview anytime."
                )
            }
        } else {
            items(savedBoxes, key = { it.id }) { box ->
                val bColor = wrapColorFor(box.wrapStyle)
                val rColor = ribbonColorFor(box.ribbonColor)
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selectedWrap = box.wrapStyle
                            selectedRibbon = box.ribbonColor
                            recipient = box.recipientName
                            occasion = box.occasion
                            customItems = box.itemTitles
                            cardNote = box.cardMessage
                            isLidOpen = true
                            onNotify("Loaded \"${box.name}\" into preview")
                        }
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Mini color-matched box swatch
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(bColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(modifier = Modifier.width(8.dp).fillMaxSize().background(rColor))
                                Box(modifier = Modifier.fillMaxWidth().height(8.dp).background(rColor))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(box.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${box.wrapStyle} · ${box.ribbonColor} · ${formatMoney(box.totalEstimatedPrice, box.currency)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onDeleteBox(box.id) }) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete gift box", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                        if (box.itemTitles.isNotBlank()) {
                            Text("Packed: ${box.itemTitles}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (box.cardMessage.isNotBlank()) {
                            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)) {
                                Text(
                                    "\"${box.cardMessage}\"",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
