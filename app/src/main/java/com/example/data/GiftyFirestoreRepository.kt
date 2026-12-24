package com.example.data

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class GiftyFirestoreRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    private fun <T> observeUserCollection(
        collection: String,
        clazz: Class<T>,
        orderByField: String? = "createdAt",
        descending: Boolean = true,
        limitCount: Long = 100L,
    ): Flow<List<T>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/$collection"
        var query: Query = db.collection("users").document(uid).collection(collection)
        if (orderByField != null) {
            query = query.orderBy(
                orderByField,
                if (descending) Query.Direction.DESCENDING else Query.Direction.ASCENDING
            )
        }
        query = query.limit(limitCount)
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    // --- User Profile ---

    fun observeProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid).snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(
        displayName: String,
        email: String?,
        photoUrl: String?,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName.trim().ifBlank { "Gifty Member" }.take(100),
                    "email" to email?.take(160),
                    "photoUrl" to photoUrl?.take(500),
                    "preferredCurrency" to "USD",
                    "defaultBudgetMin" to 25.0,
                    "defaultBudgetMax" to 100.0,
                    "themeMode" to "SYSTEM",
                    "notificationsEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfilePreferences(
        preferredCurrency: String,
        themeMode: String,
        notificationsEnabled: Boolean,
        defaultBudgetMin: Double,
        defaultBudgetMax: Double,
    ): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).update(
                mapOf(
                    "preferredCurrency" to preferredCurrency.take(10),
                    "themeMode" to themeMode,
                    "notificationsEnabled" to notificationsEnabled,
                    "defaultBudgetMin" to defaultBudgetMin.coerceIn(0.0, 1000000.0),
                    "defaultBudgetMax" to defaultBudgetMax.coerceIn(defaultBudgetMin, 1000000.0),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Wishlist ---

    fun observeWishlist(): Flow<List<WishlistItem>> =
        observeUserCollection("wishlist", WishlistItem::class.java)

    suspend fun addToWishlist(candidate: GiftCandidate, notes: String = ""): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/wishlist"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("wishlist").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to candidate.title.trim().ifBlank { "Gift Idea" }.take(180),
                "description" to candidate.description.take(1000),
                "merchant" to candidate.merchant.trim().ifBlank { "Retailer Search" }.take(120),
                "priceLabel" to candidate.priceLabel.trim().ifBlank { "Check price" }.take(60),
                "priceValue" to candidate.priceValue.coerceIn(0.0, 1000000.0),
                "currency" to candidate.currency.ifBlank { "USD" }.take(10),
                "imageUrl" to candidate.imageUrl.take(600),
                "purchaseUrl" to candidate.purchaseUrl.take(800),
                "availability" to candidate.availability.take(120),
                "category" to candidate.category.take(80),
                "occasion" to candidate.occasion.take(80),
                "recipientName" to candidate.recipientName.take(100),
                "priceSource" to candidate.priceSource.name,
                "notes" to notes.take(500),
                "rating" to candidate.rating.coerceIn(0.0, 5.0),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateWishlistNote(itemId: String, notes: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/wishlist/$itemId"
        return try {
            val uid = requireUserId()
            require(itemId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("wishlist").document(itemId)
            path = docRef.path
            docRef.update(
                mapOf("notes" to notes.take(500), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeFromWishlist(itemId: String): Result<Unit> =
        deleteUserDoc("wishlist", itemId)

    // --- Comparison ---

    fun observeComparisons(): Flow<List<ComparisonItem>> =
        observeUserCollection("comparisons", ComparisonItem::class.java, limitCount = 12L)

    suspend fun addToComparison(candidate: GiftCandidate): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/comparisons"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("comparisons").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to candidate.title.trim().ifBlank { "Gift Idea" }.take(180),
                "merchant" to candidate.merchant.trim().ifBlank { "Retailer Search" }.take(120),
                "priceLabel" to candidate.priceLabel.trim().ifBlank { "Check price" }.take(60),
                "priceValue" to candidate.priceValue.coerceIn(0.0, 1000000.0),
                "currency" to candidate.currency.ifBlank { "USD" }.take(10),
                "imageUrl" to candidate.imageUrl.take(600),
                "purchaseUrl" to candidate.purchaseUrl.take(800),
                "availability" to candidate.availability.take(120),
                "category" to candidate.category.take(80),
                "matchReason" to candidate.whyItFits.take(400),
                "priceSource" to candidate.priceSource.name,
                "rating" to candidate.rating.coerceIn(0.0, 5.0),
                "personalizable" to candidate.personalizable,
                "createdAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeComparison(compId: String): Result<Unit> =
        deleteUserDoc("comparisons", compId)

    // --- Search History ---

    fun observeSearchHistory(): Flow<List<SearchHistoryEntry>> =
        observeUserCollection("searches", SearchHistoryEntry::class.java, limitCount = 50L)

    suspend fun logSearch(
        query: String,
        occasion: String,
        recipientName: String,
        budgetLabel: String,
        mode: SearchMode,
        resultCount: Int,
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/searches"
        return try {
            val uid = requireUserId()
            val trimmed = query.trim().take(300)
            if (trimmed.isBlank()) return Result.success(Unit)
            val docRef = db.collection("users").document(uid).collection("searches").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "query" to trimmed,
                    "occasion" to occasion.take(80),
                    "recipientName" to recipientName.take(100),
                    "budgetLabel" to budgetLabel.take(60),
                    "mode" to mode.name,
                    "resultCount" to resultCount.coerceIn(0, 200),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSearchEntry(searchId: String): Result<Unit> =
        deleteUserDoc("searches", searchId)

    // --- Reminders ---

    fun observeReminders(): Flow<List<GiftReminder>> =
        observeUserCollection("reminders", GiftReminder::class.java, orderByField = "dateEpochMillis", descending = false)

    suspend fun saveReminder(
        title: String,
        recipientName: String,
        occasion: String,
        dateEpochMillis: Long,
        budget: Double,
        currency: String,
        notes: String,
        notifyDaysBefore: Int,
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/reminders"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("reminders").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to title.trim().ifBlank { "$recipientName's $occasion" }.take(140),
                    "recipientName" to recipientName.trim().ifBlank { "Friend" }.take(100),
                    "occasion" to occasion.trim().ifBlank { "Special Day" }.take(80),
                    "dateEpochMillis" to dateEpochMillis.coerceAtLeast(1L),
                    "budget" to budget.coerceIn(0.0, 1000000.0),
                    "currency" to currency.ifBlank { "USD" }.take(10),
                    "notes" to notes.take(500),
                    "notifyDaysBefore" to notifyDaysBefore.coerceIn(0, 90),
                    "completed" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleReminderCompleted(reminderId: String, completed: Boolean): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/reminders/$reminderId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("reminders").document(reminderId)
            path = docRef.path
            docRef.update(
                mapOf("completed" to completed, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteReminder(reminderId: String): Result<Unit> =
        deleteUserDoc("reminders", reminderId)

    // --- Notifications ---

    fun observeNotifications(): Flow<List<AppNotification>> =
        observeUserCollection("notifications", AppNotification::class.java, limitCount = 50L)

    suspend fun addNotification(
        title: String,
        body: String,
        type: NotificationType,
        relatedId: String = "",
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notifications"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("notifications").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to title.trim().ifBlank { "GIFTY Update" }.take(140),
                    "body" to body.trim().ifBlank { "You have a new update." }.take(500),
                    "type" to type.name,
                    "read" to false,
                    "relatedId" to relatedId.take(128),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notifId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notifications/$notifId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("notifications").document(notifId)
            path = docRef.path
            docRef.update(mapOf("read" to true)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markAllNotificationsRead(unreadIds: List<String>): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notifications"
        return try {
            val uid = requireUserId()
            if (unreadIds.isEmpty()) return Result.success(Unit)
            val batch = db.batch()
            unreadIds.take(400).forEach { id ->
                val ref = db.collection("users").document(uid).collection("notifications").document(id)
                batch.update(ref, mapOf("read" to true))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Gift Builder Boxes ---

    fun observeGiftBoxes(): Flow<List<GiftBox>> =
        observeUserCollection("giftBoxes", GiftBox::class.java)

    suspend fun saveGiftBox(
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
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/giftBoxes"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("giftBoxes").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "name" to name.trim().ifBlank { "Curated Gift Box" }.take(140),
                    "recipientName" to recipientName.take(100),
                    "occasion" to occasion.take(80),
                    "wrapStyle" to wrapStyle.take(80),
                    "ribbonColor" to ribbonColor.take(40),
                    "cardMessage" to cardMessage.take(1000),
                    "messageTone" to messageTone.take(40),
                    "itemTitles" to itemTitles.take(1000),
                    "totalEstimatedPrice" to totalEstimatedPrice.coerceIn(0.0, 1000000.0),
                    "currency" to currency.ifBlank { "USD" }.take(10),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteGiftBox(boxId: String): Result<Unit> =
        deleteUserDoc("giftBoxes", boxId)

    // --- Recipient Profiles ---

    fun observeRecipients(): Flow<List<RecipientProfile>> =
        observeUserCollection("recipients", RecipientProfile::class.java)

    suspend fun saveRecipient(
        name: String,
        relationship: String,
        interests: String,
        avoids: String,
        budgetMin: Double,
        budgetMax: Double,
        note: String,
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/recipients"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("recipients").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "name" to name.trim().ifBlank { "Recipient" }.take(100),
                    "relationship" to relationship.trim().ifBlank { "Friend" }.take(60),
                    "interests" to interests.take(400),
                    "avoids" to avoids.take(300),
                    "budgetMin" to budgetMin.coerceIn(0.0, 1000000.0),
                    "budgetMax" to budgetMax.coerceIn(budgetMin, 1000000.0),
                    "note" to note.take(400),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteRecipient(recipientId: String): Result<Unit> =
        deleteUserDoc("recipients", recipientId)

    // --- Group Gifting (Shared Multi-User Collection) ---

    fun observeGroups(): Flow<List<GroupGift>> = flow {
        val uid = requireUserId()
        val path = "groups"
        emitAll(
            db.collection("groups")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(GroupGift::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeGroupContributions(groupId: String): Flow<List<GroupContribution>> = flow {
        val uid = requireUserId()
        val path = "groups/$groupId/contributions"
        emitAll(
            db.collection("groups").document(groupId).collection("contributions")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(GroupContribution::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createGroupGift(
        title: String,
        recipientName: String,
        occasion: String,
        giftTitle: String,
        giftUrl: String,
        targetAmount: Double,
        currency: String,
        eventDateMillis: Long?,
    ): Result<String> {
        var path = "groups"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("groups").document()
            path = docRef.path
            val shareCode = "GFT-" + UUID.randomUUID().toString().take(6).uppercase()
            val payload = mutableMapOf<String, Any?>(
                "ownerId" to uid,
                "memberUids" to listOf(uid),
                "title" to title.trim().ifBlank { "$recipientName's Group Gift" }.take(140),
                "recipientName" to recipientName.trim().ifBlank { "Friend" }.take(100),
                "occasion" to occasion.trim().ifBlank { "Celebration" }.take(80),
                "giftTitle" to giftTitle.trim().ifBlank { "Shared Gift" }.take(180),
                "giftUrl" to giftUrl.take(800),
                "targetAmount" to targetAmount.coerceIn(1.0, 1000000.0),
                "collectedAmount" to 0.0,
                "currency" to currency.ifBlank { "USD" }.take(10),
                "status" to "active",
                "shareCode" to shareCode,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (eventDateMillis != null && eventDateMillis > 0L) {
                payload["eventDateMillis"] = eventDateMillis
            }
            docRef.set(payload.filterValues { it != null }).await()
            Result.success(shareCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addGroupContribution(
        group: GroupGift,
        amount: Double,
        message: String,
        contributorName: String,
    ): Result<Unit> {
        val path = "groups/${group.id}"
        return try {
            val uid = requireUserId()
            require(group.id.isNotBlank() && amount > 0.0) { "Contribution must be positive." }
            val newTotal = group.collectedAmount + amount
            val newStatus = if (newTotal >= group.targetAmount) "funded" else "active"
            val groupRef = db.collection("groups").document(group.id)
            val contribRef = groupRef.collection("contributions").document()

            val batch = db.batch()
            batch.set(
                contribRef,
                mapOf(
                    "contributorUid" to uid,
                    "contributorName" to contributorName.trim().ifBlank { "Friend" }.take(100),
                    "groupOwnerId" to group.ownerId,
                    "memberUids" to group.memberUids,
                    "amount" to amount.coerceIn(0.01, 100000.0),
                    "message" to message.take(300),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                groupRef,
                mapOf(
                    "collectedAmount" to newTotal.coerceAtMost(1000000.0),
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun markGroupPurchased(groupId: String): Result<Unit> {
        val path = "groups/$groupId"
        return try {
            requireUserId()
            db.collection("groups").document(groupId).update(
                mapOf("status" to "purchased", "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteGroup(groupId: String): Result<Unit> {
        val path = "groups/$groupId"
        return try {
            requireUserId()
            db.collection("groups").document(groupId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Analytics ---

    fun observeAnalytics(): Flow<List<AnalyticsEvent>> = flow {
        val uid = requireUserId()
        val path = "analytics"
        emitAll(
            db.collection("analytics")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AnalyticsEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun trackEvent(eventName: String, screenName: String, detail: String = ""): Result<Unit> {
        var path = "analytics"
        return try {
            val uid = auth.currentUser?.uid ?: return Result.success(Unit)
            val docRef = db.collection("analytics").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "eventName" to eventName.take(80),
                    "screenName" to screenName.take(80),
                    "detail" to detail.take(240),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private suspend fun deleteUserDoc(collection: String, docId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/$collection/$docId"
        return try {
            val uid = requireUserId()
            require(docId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection(collection).document(docId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
