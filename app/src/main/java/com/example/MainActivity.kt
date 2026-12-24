package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.LocalPrefs
import com.example.core.PreferencesManager
import com.example.core.ThemeMode
import com.example.core.configureAppCheck
import com.example.data.AiGiftRepository
import com.example.data.ExternalApisRepository
import com.example.data.GiftyFirestoreRepository
import com.example.data.UiState
import com.example.data.performSignOut
import com.example.notifications.ReminderNotificationHelper
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BuilderScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.PlanScreen
import com.example.ui.screens.ProductDetailSheet
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SplashIntro
import com.example.ui.screens.StoresScreen
import com.example.ui.theme.GiftyTheme
import com.example.viewmodel.GiftyViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

private data class NavTab(
    val index: Int,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val NAV_TABS = listOf(
    NavTab(0, "Discover", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_discover"),
    NavTab(1, "Stores", Icons.Filled.Storefront, Icons.Outlined.Storefront, "nav_stores"),
    NavTab(2, "Builder", Icons.Filled.CardGiftcard, Icons.Outlined.CardGiftcard, "nav_builder"),
    NavTab(3, "Plan", Icons.Filled.Event, Icons.Outlined.Event, "nav_plan"),
    NavTab(4, "Profile", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile"),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Must execute FIRST with launch intent before setContent / ViewModels / Firebase ops.
        configureAppCheck(this, intent)
        ReminderNotificationHelper.ensureChannel(this)
        enableEdgeToEdge()

        setContent {
            val prefsManager = remember { PreferencesManager(applicationContext) }
            val prefs by prefsManager.preferences.collectAsStateWithLifecycle(initialValue = LocalPrefs())
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (prefs.themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM -> systemDark
            }

            GiftyTheme(
                darkTheme = darkTheme,
                colorPalette = prefs.colorPalette
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    GiftyRoot(
                        prefs = prefs,
                        prefsManager = prefsManager,
                    )
                }
            }
        }
    }
}

@Composable
private fun GiftyRoot(
    prefs: LocalPrefs,
    prefsManager: PreferencesManager,
) {
    val scope = rememberCoroutineScope()
    var showSplash by remember { mutableStateOf(true) }
    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    Crossfade(
        targetState = showSplash,
        animationSpec = tween(durationMillis = 500),
        label = "splash_crossfade"
    ) { splashing ->
        if (splashing) {
            SplashIntro(onFinished = { showSplash = false })
        } else {
            val user = currentUser
            if (user == null) {
                AuthScreen(
                    rememberSession = prefs.rememberSession,
                    onRememberSessionChange = { keep ->
                        scope.launch { prefsManager.setRememberSession(keep) }
                    },
                    onAuthSuccess = { currentUser = Firebase.auth.currentUser }
                )
            } else {
                key(user.uid) {
                    AuthenticatedGiftyApp(
                        user = user,
                        prefs = prefs,
                        prefsManager = prefsManager,
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedGiftyApp(
    user: FirebaseUser,
    prefs: LocalPrefs,
    prefsManager: PreferencesManager,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: GiftyViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                GiftyViewModel(
                    firestoreRepo = GiftyFirestoreRepository(context.applicationContext),
                    aiRepo = AiGiftRepository(),
                    externalApisRepo = ExternalApisRepository(),
                    userDisplayName = user.displayName ?: user.email?.substringBefore("@") ?: "Gifty Member",
                    userEmail = user.email,
                    userPhotoUrl = user.photoUrl?.toString(),
                )
            }
        }
    )

    val wishlistState by viewModel.wishlistState.collectAsStateWithLifecycle()
    val comparisonsState by viewModel.comparisonsState.collectAsStateWithLifecycle()
    val searchHistoryState by viewModel.searchHistoryState.collectAsStateWithLifecycle()
    val remindersState by viewModel.remindersState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val giftBoxesState by viewModel.giftBoxesState.collectAsStateWithLifecycle()
    val recipientsState by viewModel.recipientsState.collectAsStateWithLifecycle()
    val groupsState by viewModel.groupsState.collectAsStateWithLifecycle()
    val analyticsState by viewModel.analyticsState.collectAsStateWithLifecycle()
    val groupContributions by viewModel.selectedGroupContributions.collectAsStateWithLifecycle()

    val discoveryState by viewModel.discoveryState.collectAsStateWithLifecycle()
    val liveShoppingState by viewModel.liveShoppingState.collectAsStateWithLifecycle()
    val selectedCandidate by viewModel.selectedCandidate.collectAsStateWithLifecycle()
    val cardMessageState by viewModel.cardMessageState.collectAsStateWithLifecycle()
    val storesState by viewModel.storesState.collectAsStateWithLifecycle()
    val currentGeo by viewModel.currentGeo.collectAsStateWithLifecycle()

    val wishlist = (wishlistState as? UiState.Success)?.data.orEmpty()
    val comparisons = (comparisonsState as? UiState.Success)?.data.orEmpty()
    val searchHistory = (searchHistoryState as? UiState.Success)?.data.orEmpty()
    val reminders = (remindersState as? UiState.Success)?.data.orEmpty()
    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val giftBoxes = (giftBoxesState as? UiState.Success)?.data.orEmpty()
    val recipients = (recipientsState as? UiState.Success)?.data.orEmpty()
    val groups = (groupsState as? UiState.Success)?.data.orEmpty()
    val analytics = (analyticsState as? UiState.Success)?.data.orEmpty()
    val unreadCount = remember(notifications) { notifications.count { !it.read } }

    var activeTab by remember { mutableIntStateOf(0) }
    var profileInitialTab by remember { mutableIntStateOf(0) }
    var builderPrefillTitle by remember { mutableStateOf("") }
    var builderPrefillRecipient by remember { mutableStateOf("") }
    var builderPrefillOccasion by remember { mutableStateOf("") }
    var groupPrefillTitle by remember { mutableStateOf("") }
    var groupPrefillUrl by remember { mutableStateOf("") }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.feedback.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (activeTab != 0) {
        BackHandler { activeTab = 0 }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!isWideScreen) {
                    NavigationBar {
                        NAV_TABS.forEach { tab ->
                            val selected = activeTab == tab.index
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab.index },
                                modifier = Modifier.testTag(tab.testTag),
                                icon = {
                                    if (tab.index == 4 && unreadCount > 0) {
                                        BadgedBox(badge = { Badge { Text("$unreadCount") } }) {
                                            Icon(
                                                if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        }
                                    } else {
                                        Icon(
                                            if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    }
                                },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isWideScreen) {
                    NavigationRail {
                        NAV_TABS.forEach { tab ->
                            val selected = activeTab == tab.index
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab.index },
                                modifier = Modifier.testTag("rail_${tab.testTag}"),
                                icon = {
                                    if (tab.index == 4 && unreadCount > 0) {
                                        BadgedBox(badge = { Badge { Text("$unreadCount") } }) {
                                            Icon(
                                                if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        }
                                    } else {
                                        Icon(
                                            if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    }
                                },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.weight(1f).fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = Modifier.widthIn(max = 840.dp)
                    AnimatedContent(
                        targetState = activeTab,
                        transitionSpec = {
                            val dir = if (targetState > initialState) 1 else -1
                            (fadeIn(tween(240)) + slideInHorizontally(tween(260)) { width -> dir * (width / 10) })
                                .togetherWith(fadeOut(tween(180)) + slideOutHorizontally(tween(220)) { width -> -dir * (width / 14) })
                        },
                        label = "nav_tab_transition"
                    ) { tabIndex ->
                        when (tabIndex) {
                            0 -> DiscoverScreen(
                                currency = prefs.preferredCurrency,
                                discoveryState = discoveryState,
                                liveShoppingState = liveShoppingState,
                                isProductApiConfigured = viewModel.isProductApiConfigured,
                                recipients = recipients,
                                wishlist = wishlist,
                                comparisons = comparisons,
                                searchHistory = searchHistory,
                                unreadNotificationCount = unreadCount,
                                onSearch = { q, occ, rec, min, max, lastMin, mode ->
                                    viewModel.searchGifts(q, occ, rec, min, max, prefs.preferredCurrency, lastMin, mode)
                                },
                                onOpenCandidate = { viewModel.selectCandidate(it) },
                                onSaveWishlist = { viewModel.addToWishlist(it) },
                                onAddCompare = { viewModel.addToComparison(it) },
                                onOpenNotifications = {
                                    profileInitialTab = 2
                                    activeTab = 4
                                },
                                onOpenNearbyStores = { activeTab = 1 },
                                onNotifyMessage = { viewModel.emitFeedback(it) },
                                modifier = contentModifier
                            )

                            1 -> StoresScreen(
                                storesState = storesState,
                                currentGeo = currentGeo,
                                isPlacesApiConfigured = viewModel.isPlacesApiConfigured,
                                onLoadByCoords = { lat, lon, label, radius ->
                                    viewModel.loadNearbyStoresByCoords(lat, lon, label, radius)
                                },
                                onSearchCity = { city, radius ->
                                    viewModel.searchStoresByCity(city, radius)
                                },
                                onNotify = { viewModel.emitFeedback(it) },
                                modifier = contentModifier
                            )

                            2 -> BuilderScreen(
                                currency = prefs.preferredCurrency,
                                prefillItemTitle = builderPrefillTitle,
                                prefillRecipient = builderPrefillRecipient,
                                prefillOccasion = builderPrefillOccasion,
                                wishlist = wishlist,
                                savedBoxes = giftBoxes,
                                cardMessageState = cardMessageState,
                                onGenerateNote = { rec, occ, tone, gift ->
                                    viewModel.generateCardNote(rec, occ, tone, gift)
                                },
                                onClearPrefill = {
                                    builderPrefillTitle = ""
                                    builderPrefillRecipient = ""
                                    builderPrefillOccasion = ""
                                },
                                onSaveBox = { name, rec, occ, wrap, ribbon, note, tone, items, total ->
                                    viewModel.saveGiftBox(name, rec, occ, wrap, ribbon, note, tone, items, total, prefs.preferredCurrency)
                                },
                                onDeleteBox = { viewModel.deleteGiftBox(it) },
                                onNotify = { viewModel.emitFeedback(it) },
                                modifier = contentModifier
                            )

                            3 -> PlanScreen(
                                currency = prefs.preferredCurrency,
                                reminders = reminders,
                                groups = groups,
                                recipients = recipients,
                                selectedGroupContributions = groupContributions,
                                prefillGroupGiftTitle = groupPrefillTitle,
                                prefillGroupUrl = groupPrefillUrl,
                                onClearGroupPrefill = {
                                    groupPrefillTitle = ""
                                    groupPrefillUrl = ""
                                },
                                onSaveReminder = { title, rec, occ, dateMillis, budget, notes, notifyDays, onSaved ->
                                    viewModel.saveReminder(title, rec, occ, dateMillis, budget, prefs.preferredCurrency, notes, notifyDays, onSaved)
                                },
                                onToggleReminder = { id, done -> viewModel.toggleReminder(id, done) },
                                onDeleteReminder = { viewModel.deleteReminder(it) },
                                onCreateGroup = { title, rec, occ, giftTitle, giftUrl, target, dateMillis ->
                                    viewModel.createGroupGift(title, rec, occ, giftTitle, giftUrl, target, prefs.preferredCurrency, dateMillis)
                                },
                                onContributeGroup = { g, amt, msg -> viewModel.contributeToGroup(g, amt, msg) },
                                onMarkGroupPurchased = { viewModel.markGroupPurchased(it) },
                                onDeleteGroup = { viewModel.deleteGroup(it) },
                                onLoadContributions = { viewModel.observeContributions(it) },
                                onSaveRecipient = { n, rel, int, av, min, max, note ->
                                    viewModel.saveRecipient(n, rel, int, av, min, max, note)
                                },
                                onDeleteRecipient = { viewModel.deleteRecipient(it) },
                                onNotify = { viewModel.emitFeedback(it) },
                                modifier = contentModifier
                            )

                            4 -> ProfileScreen(
                                displayName = user.displayName ?: user.email?.substringBefore("@") ?: "Gifty Member",
                                email = user.email,
                                photoUrl = user.photoUrl?.toString(),
                                themeMode = prefs.themeMode,
                                colorPalette = prefs.colorPalette,
                                currency = prefs.preferredCurrency,
                                notificationsEnabled = prefs.notificationsEnabled,
                                rememberSession = prefs.rememberSession,
                                initialTab = profileInitialTab,
                                wishlist = wishlist,
                                comparisons = comparisons,
                                searchHistory = searchHistory,
                                notifications = notifications,
                                analytics = analytics,
                                isProductApiConfigured = viewModel.isProductApiConfigured,
                                isPlacesApiConfigured = viewModel.isPlacesApiConfigured,
                                onRemoveWishlist = { viewModel.removeWishlistItem(it) },
                                onRemoveComparison = { viewModel.removeComparison(it) },
                                onDeleteSearch = { viewModel.deleteSearchEntry(it) },
                                onMarkNotificationRead = { viewModel.markNotificationRead(it) },
                                onMarkAllRead = { viewModel.markAllNotificationsRead(it) },
                                onChangeTheme = { mode ->
                                    scope.launch { prefsManager.setThemeMode(mode) }
                                    viewModel.syncPreferencesToProfile(prefs.preferredCurrency, mode.name, prefs.notificationsEnabled, 25.0, 100.0)
                                },
                                onChangeColorPalette = { palette ->
                                    scope.launch { prefsManager.setColorPalette(palette) }
                                },
                                onChangeCurrency = { curr ->
                                    scope.launch { prefsManager.setCurrency(curr) }
                                    viewModel.syncPreferencesToProfile(curr, prefs.themeMode.name, prefs.notificationsEnabled, 25.0, 100.0)
                                },
                                onChangeNotifications = { enabled ->
                                    scope.launch { prefsManager.setNotificationsEnabled(enabled) }
                                    viewModel.syncPreferencesToProfile(prefs.preferredCurrency, prefs.themeMode.name, enabled, 25.0, 100.0)
                                },
                                onChangeRememberSession = { keep ->
                                    scope.launch { prefsManager.setRememberSession(keep) }
                                },
                                onSignOut = {
                                    performSignOut(credentialManager, scope)
                                },
                                modifier = contentModifier
                            )
                        }
                    }
                }
            }
        }

        // Full Product Detail Sheet Modal
        selectedCandidate?.let { candidate ->
            val savedTitles = remember(wishlist) { wishlist.map { it.title.lowercase() }.toSet() }
            val comparedTitles = remember(comparisons) { comparisons.map { it.title.lowercase() }.toSet() }
            ProductDetailSheet(
                candidate = candidate,
                isSaved = candidate.title.lowercase() in savedTitles,
                isCompared = candidate.title.lowercase() in comparedTitles,
                onDismiss = { viewModel.selectCandidate(null) },
                onSaveWishlist = { viewModel.addToWishlist(candidate) },
                onAddCompare = { viewModel.addToComparison(candidate) },
                onUseInBuilder = {
                    builderPrefillTitle = candidate.title
                    builderPrefillRecipient = candidate.recipientName
                    builderPrefillOccasion = candidate.occasion
                    viewModel.selectCandidate(null)
                    activeTab = 2
                },
                onStartGroupGift = {
                    groupPrefillTitle = candidate.title
                    groupPrefillUrl = candidate.purchaseUrl
                    viewModel.selectCandidate(null)
                    activeTab = 3
                }
            )
        }
    }
}
