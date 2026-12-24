package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiGiftRepository
import com.example.data.AnalyticsEvent
import com.example.data.AppNotification
import com.example.data.ComparisonItem
import com.example.data.ExternalApisRepository
import com.example.data.GeoPoint
import com.example.data.GiftBox
import com.example.data.GiftCandidate
import com.example.data.GiftReminder
import com.example.data.GiftyFirestoreRepository
import com.example.data.GroupContribution
import com.example.data.GroupGift
import com.example.data.LiveShoppingResult
import com.example.data.NearbyStore
import com.example.data.NotificationType
import com.example.data.RecipientProfile
import com.example.data.SearchHistoryEntry
import com.example.data.SearchMode
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WishlistItem
import com.example.data.formatMoney
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "GiftyViewModel"

class GiftyViewModel(
    private val firestoreRepo: GiftyFirestoreRepository,
    private val aiRepo: AiGiftRepository,
    private val externalApisRepo: ExternalApisRepository,
    private val userDisplayName: String,
    private val userEmail: String?,
    private val userPhotoUrl: String?,
) : ViewModel() {

    private fun <T> Flow<T>.toUiStateFlow(initial: UiState<T> = UiState.Loading): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.e(TAG, "Stream error", root)
                emit(UiState.Error(root.message ?: "Unable to sync data right now."))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), initial)

    val profileState: StateFlow<UiState<UserProfile?>> =
        firestoreRepo.observeProfile().toUiStateFlow()

    val wishlistState: StateFlow<UiState<List<WishlistItem>>> =
        firestoreRepo.observeWishlist().toUiStateFlow()

    val comparisonsState: StateFlow<UiState<List<ComparisonItem>>> =
        firestoreRepo.observeComparisons().toUiStateFlow()

    val searchHistoryState: StateFlow<UiState<List<SearchHistoryEntry>>> =
        firestoreRepo.observeSearchHistory().toUiStateFlow()

    val remindersState: StateFlow<UiState<List<GiftReminder>>> =
        firestoreRepo.observeReminders().toUiStateFlow()

    val notificationsState: StateFlow<UiState<List<AppNotification>>> =
        firestoreRepo.observeNotifications().toUiStateFlow()

    val giftBoxesState: StateFlow<UiState<List<GiftBox>>> =
        firestoreRepo.observeGiftBoxes().toUiStateFlow()

    val recipientsState: StateFlow<UiState<List<RecipientProfile>>> =
        firestoreRepo.observeRecipients().toUiStateFlow()

    val groupsState: StateFlow<UiState<List<GroupGift>>> =
        firestoreRepo.observeGroups().toUiStateFlow()

    val analyticsState: StateFlow<UiState<List<AnalyticsEvent>>> =
        firestoreRepo.observeAnalytics().toUiStateFlow()

    private val _selectedGroupContributions = MutableStateFlow<List<GroupContribution>>(emptyList())
    val selectedGroupContributions: StateFlow<List<GroupContribution>> = _selectedGroupContributions.asStateFlow()

    // Discovery State
    private val _discoveryState = MutableStateFlow<UiState<Pair<String, List<GiftCandidate>>>>(UiState.Idle)
    val discoveryState: StateFlow<UiState<Pair<String, List<GiftCandidate>>>> = _discoveryState.asStateFlow()

    private val _liveShoppingState = MutableStateFlow<LiveShoppingResult?>(null)
    val liveShoppingState: StateFlow<LiveShoppingResult?> = _liveShoppingState.asStateFlow()

    private val _selectedCandidate = MutableStateFlow<GiftCandidate?>(null)
    val selectedCandidate: StateFlow<GiftCandidate?> = _selectedCandidate.asStateFlow()

    // Gift Message Streaming
    private val _cardMessageState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val cardMessageState: StateFlow<UiState<String>> = _cardMessageState.asStateFlow()

    // Nearby Stores State
    private val _storesState = MutableStateFlow<UiState<List<NearbyStore>>>(UiState.Idle)
    val storesState: StateFlow<UiState<List<NearbyStore>>> = _storesState.asStateFlow()

    private val _currentGeo = MutableStateFlow<GeoPoint?>(null)
    val currentGeo: StateFlow<GeoPoint?> = _currentGeo.asStateFlow()

    private val _feedback = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val feedback: SharedFlow<String> = _feedback.asSharedFlow()

    val isProductApiConfigured: Boolean get() = externalApisRepo.isProductApiConfigured
    val isPlacesApiConfigured: Boolean get() = externalApisRepo.isPlacesApiConfigured

    init {
        viewModelScope.launch {
            firestoreRepo.ensureUserProfile(userDisplayName, userEmail, userPhotoUrl)
            firestoreRepo.trackEvent("session_start", "App", "Signed in session")
        }
    }

    fun selectCandidate(candidate: GiftCandidate?) {
        _selectedCandidate.value = candidate
        if (candidate != null) {
            track("view_product_detail", "ProductDetail", candidate.title)
        }
    }

    // --- AI Discovery + Live Shopping ---

    fun searchGifts(
        query: String,
        occasion: String,
        recipient: RecipientProfile?,
        budgetMin: Double,
        budgetMax: Double,
        currency: String,
        lastMinute: Boolean,
        mode: SearchMode,
    ) {
        val cleanQuery = query.trim()
        if (cleanQuery.isBlank()) {
            _feedback.tryEmit("Describe who you're shopping for first.")
            return
        }
        viewModelScope.launch {
            _discoveryState.value = UiState.Loading
            _liveShoppingState.value = null
            try {
                // Parallel live shopping lookup (returns honest status if API key isn't configured)
                launch {
                    val live = externalApisRepo.searchLiveProducts(
                        query = cleanQuery,
                        currency = currency,
                        occasion = occasion,
                        recipientName = recipient?.name.orEmpty(),
                    )
                    _liveShoppingState.value = live
                }

                val (summary, ideas) = aiRepo.discoverGifts(
                    query = cleanQuery,
                    occasion = occasion,
                    recipient = recipient,
                    budgetMin = budgetMin,
                    budgetMax = budgetMax,
                    currency = currency,
                    lastMinute = lastMinute,
                )
                _discoveryState.value = UiState.Success(summary to ideas)
                val budgetLabel = "${formatMoney(budgetMin, currency)} - ${formatMoney(budgetMax, currency)}"
                firestoreRepo.logSearch(
                    query = cleanQuery,
                    occasion = occasion,
                    recipientName = recipient?.name.orEmpty(),
                    budgetLabel = budgetLabel,
                    mode = if (lastMinute) SearchMode.LAST_MINUTE else mode,
                    resultCount = ideas.size,
                )
                track(
                    eventName = if (lastMinute) "search_last_minute" else "search_ai_gifts",
                    screenName = "Discover",
                    detail = cleanQuery
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI discovery timed out", e)
                _discoveryState.value = UiState.Error("Gift concierge timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI discovery failed", e)
                _discoveryState.value = UiState.Error(
                    e.localizedMessage ?: "Could not generate recommendations right now."
                )
            }
        }
    }

    // --- Streaming Gift Message Generator ---

    fun generateCardNote(
        recipientName: String,
        occasion: String,
        tone: String,
        giftSummary: String,
    ) {
        viewModelScope.launch {
            _cardMessageState.value = UiState.Loading
            try {
                val finalNote = aiRepo.streamGiftMessage(
                    recipientName = recipientName,
                    occasion = occasion,
                    tone = tone,
                    giftSummary = giftSummary,
                    senderName = userDisplayName,
                    onChunk = { partial ->
                        _cardMessageState.value = UiState.Success(partial)
                    }
                )
                if (finalNote.isNotBlank()) {
                    _cardMessageState.value = UiState.Success(finalNote)
                    track("generate_gift_note", "Builder", tone)
                } else {
                    _cardMessageState.value = UiState.Error("AI returned an empty note.")
                }
            } catch (e: TimeoutCancellationException) {
                _cardMessageState.value = UiState.Error("Note generation timed out. Try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Card note failed", e)
                _cardMessageState.value = UiState.Error(e.localizedMessage ?: "Could not generate note.")
            }
        }
    }

    fun resetCardNoteState() {
        _cardMessageState.value = UiState.Idle
    }

    // --- Nearby Stores (Real OpenStreetMap Overpass API) ---

    fun loadNearbyStoresByCoords(latitude: Double, longitude: Double, label: String, radiusMeters: Int = 5000) {
        viewModelScope.launch {
            _currentGeo.value = GeoPoint(latitude, longitude, label)
            _storesState.value = UiState.Loading
            try {
                val stores = externalApisRepo.fetchNearbyGiftStores(latitude, longitude, radiusMeters)
                _storesState.value = UiState.Success(stores)
                track("search_nearby_stores", "Stores", "$label (${stores.size} shops)")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Store lookup failed", e)
                _storesState.value = UiState.Error(e.localizedMessage ?: "Could not fetch nearby shops.")
            }
        }
    }

    fun searchStoresByCity(cityQuery: String, radiusMeters: Int = 5000) {
        if (cityQuery.isBlank()) {
            _feedback.tryEmit("Enter a city or neighborhood.")
            return
        }
        viewModelScope.launch {
            _storesState.value = UiState.Loading
            val geo = externalApisRepo.geocodeLocation(cityQuery)
            if (geo == null) {
                _storesState.value = UiState.Error("Could not find \"$cityQuery\". Try another city or area.")
                return@launch
            }
            loadNearbyStoresByCoords(geo.latitude, geo.longitude, geo.label, radiusMeters)
        }
    }

    // --- Wishlist & Comparison ---

    fun addToWishlist(candidate: GiftCandidate, notes: String = "") {
        viewModelScope.launch {
            firestoreRepo.addToWishlist(candidate, notes)
                .onSuccess {
                    _feedback.tryEmit("Saved \"${candidate.title}\" to Wishlist")
                    firestoreRepo.addNotification(
                        title = "Saved to Wishlist",
                        body = "${candidate.title} (${candidate.priceLabel}) was saved for ${candidate.recipientName.ifBlank { "later" }}.",
                        type = NotificationType.DISCOVERY,
                    )
                    track("wishlist_add", "Discover", candidate.title)
                }
                .onFailure { _feedback.tryEmit(it.message ?: "Failed to save to wishlist.") }
        }
    }

    fun updateWishlistNote(itemId: String, notes: String) {
        viewModelScope.launch {
            firestoreRepo.updateWishlistNote(itemId, notes)
                .onSuccess { _feedback.tryEmit("Note updated") }
                .onFailure { _feedback.tryEmit(it.message ?: "Could not update note.") }
        }
    }

    fun removeWishlistItem(itemId: String) {
        viewModelScope.launch {
            firestoreRepo.removeFromWishlist(itemId)
                .onSuccess { _feedback.tryEmit("Removed from Wishlist") }
                .onFailure { _feedback.tryEmit(it.message ?: "Could not remove item.") }
        }
    }

    fun addToComparison(candidate: GiftCandidate) {
        viewModelScope.launch {
            firestoreRepo.addToComparison(candidate)
                .onSuccess {
                    _feedback.tryEmit("Added \"${candidate.title}\" to Compare")
                    track("compare_add", "Discover", candidate.title)
                }
                .onFailure { _feedback.tryEmit(it.message ?: "Could not add to comparison.") }
        }
    }

    fun removeComparison(compId: String) {
        viewModelScope.launch {
            firestoreRepo.removeComparison(compId)
                .onFailure { _feedback.tryEmit(it.message ?: "Could not remove comparison item.") }
        }
    }

    fun deleteSearchEntry(searchId: String) {
        viewModelScope.launch {
            firestoreRepo.deleteSearchEntry(searchId)
        }
    }

    // --- Gift Builder ---

    fun saveGiftBox(
        name: String,
        recipientName: String,
        occasion: String,
        wrapStyle: String,
        ribbonColor: String,
        cardMessage: String,
        messageTone: String,
        itemTitles: String,
        totalEstimatedPrice: Double,
        currency: String,
    ) {
        viewModelScope.launch {
            firestoreRepo.saveGiftBox(
                name, recipientName, occasion, wrapStyle, ribbonColor,
                cardMessage, messageTone, itemTitles, totalEstimatedPrice, currency
            ).onSuccess {
                _feedback.tryEmit("Gift box saved!")
                track("gift_box_saved", "Builder", name)
            }.onFailure {
                _feedback.tryEmit(it.message ?: "Failed to save gift box.")
            }
        }
    }

    fun deleteGiftBox(boxId: String) {
        viewModelScope.launch {
            firestoreRepo.deleteGiftBox(boxId)
                .onSuccess { _feedback.tryEmit("Gift box deleted") }
        }
    }

    // --- Recipients ---

    fun saveRecipient(
        name: String,
        relationship: String,
        interests: String,
        avoids: String,
        budgetMin: Double,
        budgetMax: Double,
        note: String,
    ) {
        viewModelScope.launch {
            firestoreRepo.saveRecipient(name, relationship, interests, avoids, budgetMin, budgetMax, note)
                .onSuccess {
                    _feedback.tryEmit("Saved profile for $name")
                    track("recipient_saved", "Plan", relationship)
                }
                .onFailure { _feedback.tryEmit(it.message ?: "Failed to save recipient.") }
        }
    }

    fun deleteRecipient(id: String) {
        viewModelScope.launch {
            firestoreRepo.deleteRecipient(id)
                .onSuccess { _feedback.tryEmit("Recipient removed") }
        }
    }

    // --- Reminders ---

    fun saveReminder(
        title: String,
        recipientName: String,
        occasion: String,
        dateEpochMillis: Long,
        budget: Double,
        currency: String,
        notes: String,
        notifyDaysBefore: Int,
        onSaved: (String) -> Unit = {},
    ) {
        viewModelScope.launch {
            firestoreRepo.saveReminder(
                title, recipientName, occasion, dateEpochMillis, budget, currency, notes, notifyDaysBefore
            ).onSuccess { id ->
                _feedback.tryEmit("Reminder saved")
                firestoreRepo.addNotification(
                    title = "Reminder set: $title",
                    body = "We'll alert you $notifyDaysBefore day(s) before $recipientName's $occasion.",
                    type = NotificationType.REMINDER,
                    relatedId = id,
                )
                track("reminder_created", "Plan", occasion)
                onSaved(id)
            }.onFailure {
                _feedback.tryEmit(it.message ?: "Could not save reminder.")
            }
        }
    }

    fun toggleReminder(id: String, completed: Boolean) {
        viewModelScope.launch {
            firestoreRepo.toggleReminderCompleted(id, completed)
        }
    }

    fun deleteReminder(id: String) {
        viewModelScope.launch {
            firestoreRepo.deleteReminder(id)
                .onSuccess { _feedback.tryEmit("Reminder deleted") }
        }
    }

    // --- Group Gifting ---

    fun createGroupGift(
        title: String,
        recipientName: String,
        occasion: String,
        giftTitle: String,
        giftUrl: String,
        targetAmount: Double,
        currency: String,
        eventDateMillis: Long?,
    ) {
        viewModelScope.launch {
            firestoreRepo.createGroupGift(
                title, recipientName, occasion, giftTitle, giftUrl, targetAmount, currency, eventDateMillis
            ).onSuccess { shareCode ->
                _feedback.tryEmit("Group gift created! Code: $shareCode")
                firestoreRepo.addNotification(
                    title = "Group Gift Created",
                    body = "Share code $shareCode for \"$title\" (${formatMoney(targetAmount, currency)} goal).",
                    type = NotificationType.GROUP,
                )
                track("group_created", "Plan", title)
            }.onFailure {
                _feedback.tryEmit(it.message ?: "Failed to create group gift.")
            }
        }
    }

    fun contributeToGroup(group: GroupGift, amount: Double, message: String) {
        viewModelScope.launch {
            firestoreRepo.addGroupContribution(group, amount, message, userDisplayName)
                .onSuccess {
                    _feedback.tryEmit("Contributed ${formatMoney(amount, group.currency)}!")
                    firestoreRepo.addNotification(
                        title = "Contribution added",
                        body = "You chipped in ${formatMoney(amount, group.currency)} for ${group.title}.",
                        type = NotificationType.GROUP,
                        relatedId = group.id,
                    )
                    track("group_contribution", "Plan", group.title)
                }
                .onFailure { _feedback.tryEmit(it.message ?: "Contribution failed.") }
        }
    }

    fun markGroupPurchased(groupId: String) {
        viewModelScope.launch {
            firestoreRepo.markGroupPurchased(groupId)
                .onSuccess { _feedback.tryEmit("Marked as purchased!") }
                .onFailure { _feedback.tryEmit(it.message ?: "Could not update status.") }
        }
    }

    fun deleteGroup(groupId: String) {
        viewModelScope.launch {
            firestoreRepo.deleteGroup(groupId)
                .onSuccess { _feedback.tryEmit("Group gift removed") }
        }
    }

    fun observeContributions(groupId: String) {
        viewModelScope.launch {
            firestoreRepo.observeGroupContributions(groupId)
                .catch { _selectedGroupContributions.value = emptyList() }
                .collect { _selectedGroupContributions.value = it }
        }
    }

    // --- Notifications & Settings ---

    fun markNotificationRead(id: String) {
        viewModelScope.launch { firestoreRepo.markNotificationRead(id) }
    }

    fun markAllNotificationsRead(unreadIds: List<String>) {
        viewModelScope.launch {
            firestoreRepo.markAllNotificationsRead(unreadIds)
                .onSuccess { _feedback.tryEmit("All notifications marked read") }
        }
    }

    fun syncPreferencesToProfile(
        currency: String,
        themeMode: String,
        notificationsEnabled: Boolean,
        minBudget: Double,
        maxBudget: Double,
    ) {
        viewModelScope.launch {
            firestoreRepo.updateProfilePreferences(currency, themeMode, notificationsEnabled, minBudget, maxBudget)
        }
    }

    fun emitFeedback(msg: String) {
        _feedback.tryEmit(msg)
    }

    fun track(eventName: String, screenName: String, detail: String = "") {
        viewModelScope.launch {
            firestoreRepo.trackEvent(eventName, screenName, detail)
        }
    }
}
