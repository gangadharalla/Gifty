package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.net.URLEncoder

enum class PriceSource { LIVE_API, AI_ESTIMATE }
enum class SearchMode { TEXT, VOICE, LAST_MINUTE }
enum class NotificationType { REMINDER, GROUP, DISCOVERY, SYSTEM }

sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

// --- Firestore Persisted Models ---

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Gifty Member",
    val email: String? = null,
    val photoUrl: String? = null,
    val preferredCurrency: String = "USD",
    val defaultBudgetMin: Double = 25.0,
    val defaultBudgetMax: Double = 100.0,
    val themeMode: String = "SYSTEM",
    val notificationsEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WishlistItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val merchant: String = "",
    val priceLabel: String = "",
    val priceValue: Double = 0.0,
    val currency: String = "USD",
    val imageUrl: String = "",
    val purchaseUrl: String = "",
    val availability: String = "Check retailer",
    val category: String = "Curated",
    val occasion: String = "",
    val recipientName: String = "",
    val priceSource: String = PriceSource.AI_ESTIMATE.name,
    val notes: String = "",
    val rating: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ComparisonItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val merchant: String = "",
    val priceLabel: String = "",
    val priceValue: Double = 0.0,
    val currency: String = "USD",
    val imageUrl: String = "",
    val purchaseUrl: String = "",
    val availability: String = "Check retailer",
    val category: String = "Curated",
    val matchReason: String = "",
    val priceSource: String = PriceSource.AI_ESTIMATE.name,
    val rating: Double = 0.0,
    val personalizable: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SearchHistoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val query: String = "",
    val occasion: String = "",
    val recipientName: String = "",
    val budgetLabel: String = "",
    val mode: String = SearchMode.TEXT.name,
    val resultCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class GiftReminder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val recipientName: String = "",
    val occasion: String = "",
    val dateEpochMillis: Long = 0L,
    val budget: Double = 0.0,
    val currency: String = "USD",
    val notes: String = "",
    val notifyDaysBefore: Long = 3L,
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val type: String = NotificationType.SYSTEM.name,
    val read: Boolean = false,
    val relatedId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class GiftBox(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val recipientName: String = "",
    val occasion: String = "",
    val wrapStyle: String = "Blush Linen",
    val ribbonColor: String = "Berry Plum",
    val cardMessage: String = "",
    val messageTone: String = "Heartfelt",
    val itemTitles: String = "",
    val totalEstimatedPrice: Double = 0.0,
    val currency: String = "USD",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class RecipientProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val relationship: String = "",
    val interests: String = "",
    val avoids: String = "",
    val budgetMin: Double = 25.0,
    val budgetMax: Double = 100.0,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class GroupGift(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val title: String = "",
    val recipientName: String = "",
    val occasion: String = "",
    val giftTitle: String = "",
    val giftUrl: String = "",
    val targetAmount: Double = 100.0,
    val collectedAmount: Double = 0.0,
    val currency: String = "USD",
    val eventDateMillis: Long? = null,
    val status: String = "active",
    val shareCode: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class GroupContribution(
    @DocumentId val id: String = "",
    val contributorUid: String = "",
    val contributorName: String = "",
    val groupOwnerId: String = "",
    val memberUids: List<String> = emptyList(),
    val amount: Double = 0.0,
    val message: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AnalyticsEvent(
    @DocumentId val id: String = "",
    val userId: String = "",
    val eventName: String = "",
    val screenName: String = "",
    val detail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

// --- Discovery & External Integration Models ---

data class RetailerLink(
    val merchant: String,
    val url: String,
    val priceLabel: String,
    val isLiveVerified: Boolean,
)

data class GiftCandidate(
    val localId: String,
    val title: String,
    val description: String,
    val whyItFits: String,
    val searchKeywords: String,
    val category: String,
    val occasion: String,
    val recipientName: String,
    val merchant: String,
    val priceLabel: String,
    val priceValue: Double,
    val currency: String,
    val imageUrl: String,
    val purchaseUrl: String,
    val availability: String,
    val priceSource: PriceSource,
    val rating: Double,
    val personalizable: Boolean,
    val personalizationTip: String,
    val deliveryEstimate: String,
    val retailerLinks: List<RetailerLink>,
)

data class NearbyStore(
    val id: String,
    val name: String,
    val category: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val distanceKm: Double,
    val openingHours: String = "",
    val phone: String = "",
    val website: String = "",
    val source: String = "OpenStreetMap",
    val stockNotice: String = "Call or visit store to confirm live stock.",
    val rating: Double = 0.0,
    val userRatingCount: Int = 0,
)

fun currencySymbol(code: String): String = when (code.uppercase()) {
    "EUR" -> "€"
    "GBP" -> "£"
    "INR" -> "₹"
    "CAD" -> "CA$"
    "AUD" -> "A$"
    else -> "$"
}

fun buildRetailerLinks(
    title: String,
    keywords: String,
    priceLabel: String,
    personalizable: Boolean
): List<RetailerLink> {
    val q = URLEncoder.encode(keywords.ifBlank { title }, "UTF-8")
    val list = mutableListOf(
        RetailerLink("Google Shopping", "https://www.google.com/search?tbm=shop&q=$q", priceLabel, false),
        RetailerLink("Amazon", "https://www.amazon.com/s?k=$q", "Check live price", false),
        RetailerLink("Target", "https://www.target.com/s?searchTerm=$q", "Check live price", false),
    )
    if (personalizable) {
        list.add(1, RetailerLink("Etsy", "https://www.etsy.com/search?q=$q", "Custom options", false))
    } else {
        list.add(RetailerLink("Etsy", "https://www.etsy.com/search?q=$q", "Check live price", false))
    }
    return list
}

fun formatMoney(amount: Double, currency: String): String {
    val sym = currencySymbol(currency)
    return if (amount % 1.0 == 0.0) "$sym${amount.toInt()}" else "$sym${"%.2f".format(amount)}"
}
