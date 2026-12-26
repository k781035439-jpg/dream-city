package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.cloud.CloudRestaurantConfig
import com.example.data.cloud.CloudSyncRepository
import com.example.data.cloud.FirebaseInitHelper
import com.example.data.cloud.stableCloudLongId
import com.example.data.model.AppDestination
import com.example.data.model.CustomerTab
import com.example.ui.DreamCityViewModel
import com.example.ui.components.AtmosphereBackground
import com.example.ui.components.DishDetailDialog
import com.example.ui.components.DreamCityBottomBar
import com.example.ui.components.SplashScreenOverlay
import com.example.ui.components.TableChatDialog
import com.example.ui.screens.AppBlockedScreen
import com.example.ui.screens.CartScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.CategoryDetailScreen
import com.example.ui.screens.CloudAuthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OrderTrackingScreen
import com.example.ui.screens.OrdersListScreen
import com.example.ui.screens.SmartPickerScreen
import com.example.ui.screens.WelcomeOnboardingScreen
import com.example.ui.theme.DreamCityTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DreamCityApp()
        }
    }
}

@Composable
fun DreamCityApp(vm: DreamCityViewModel = viewModel()) {
    val context = LocalContext.current
    val themeMode by vm.themeMode.collectAsStateWithLifecycle()
    val showSplash by vm.showSplash.collectAsStateWithLifecycle()

    val onboardingCompleted by vm.onboardingCompleted.collectAsStateWithLifecycle()
    val firebaseReady = remember(context) { FirebaseInitHelper.ensureReady(context) }
    var currentUser by remember(firebaseReady) {
        mutableStateOf(if (firebaseReady) Firebase.auth.currentUser else null)
    }
    var showCloudAuthScreen by remember { mutableStateOf(false) }
    var guestSignInNotice by remember { mutableStateOf<String?>(null) }

    DisposableEffect(firebaseReady) {
        if (!firebaseReady) return@DisposableEffect onDispose {}
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                showCloudAuthScreen = false
                guestSignInNotice = null
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {}

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    DreamCityTheme(themeMode = themeMode) {
        AtmosphereBackground {
            when {
                !onboardingCompleted && currentUser == null -> {
                    WelcomeOnboardingScreen(
                        restaurantName = "مطاعم دريم سيتي",
                        tagline = "طعم أصيل .. جودة عالية",
                        onStartOrdering = {
                            vm.completeOnboarding()
                            showCloudAuthScreen = false
                        },
                        onGoogleSignIn = {
                            vm.completeOnboarding()
                            guestSignInNotice = null
                            showCloudAuthScreen = true
                        }
                    )
                }

                !firebaseReady -> {
                    if (onboardingCompleted && !showCloudAuthScreen) {
                        CustomerOfflineMenuContent(
                            vm = vm,
                            onRequestSignIn = { msg ->
                                guestSignInNotice = msg
                                showCloudAuthScreen = true
                            }
                        )
                    } else {
                        AppBlockedScreen(
                            title = "إعداد الاتصال السحابي غير مكتمل",
                            message = "تحتاج هذه النسخة إلى ملف إعدادات Firebase لإتمام الاتصال عبر الإنترنت.",
                            isMaintenance = true
                        )
                    }
                }

                currentUser == null && showCloudAuthScreen -> {
                    CloudAuthScreen(
                        appTitle = "مطاعم دريم سيتي",
                        subtitle = "سجّل الدخول بحساب Google لحفظ طلباتك ومتابعتها عبر الإنترنت لحظياً.",
                        onAuthSuccess = {
                            showCloudAuthScreen = false
                            guestSignInNotice = null
                            currentUser = Firebase.auth.currentUser
                        },
                        secondaryActionLabel = "العودة لتصفح المنيو كزائر",
                        onSecondaryAction = {
                            guestSignInNotice = null
                            showCloudAuthScreen = false
                        },
                        initialNotice = guestSignInNotice
                    )
                }

                currentUser == null -> {
                    CustomerOfflineMenuContent(
                        vm = vm,
                        onRequestSignIn = { msg ->
                            guestSignInNotice = msg
                            showCloudAuthScreen = true
                        }
                    )
                }

                else -> {
                    val uid = currentUser!!.uid
                    key(uid) {
                        CustomerSignedInContent(vm = vm)
                    }
                }
            }

            SplashScreenOverlay(
                restaurantName = "مطاعم دريم سيتي",
                tagline = "طعم أصيل .. جودة عالية",
                visible = showSplash,
                isStaffMode = false,
                onDismiss = vm::dismissSplash
            )
        }
    }
}

@Composable
private fun CustomerSignedInContent(vm: DreamCityViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cloudRepo = remember(context) { CloudSyncRepository(context) }

    val themeMode by vm.themeMode.collectAsStateWithLifecycle()
    val localSettings by vm.settings.collectAsStateWithLifecycle()
    var cloudConfig by remember { mutableStateOf<CloudRestaurantConfig?>(null) }

    // Sync Admin master switches live from Firestore
    LaunchedEffect(cloudRepo) {
        cloudRepo.observeConfig()
            .catch { error ->
                if (error is CancellationException && error.cause == null) throw error
            }
            .collect { cfg ->
                if (cfg != null) {
                    cloudConfig = cfg
                    vm.syncConfigFromCloud(cfg)
                }
            }
    }

    // Sync Admin menu edits, price changes, new items & availability live from Firestore
    LaunchedEffect(cloudRepo) {
        cloudRepo.observeMenuItems()
            .catch { error ->
                if (error is CancellationException && error.cause == null) throw error
            }
            .collect { cloudItems ->
                vm.syncMenuItemsFromCloud(cloudItems)
            }
    }

    LaunchedEffect(cloudRepo) {
        cloudRepo.observeDrivers()
            .catch { error ->
                if (error is CancellationException && error.cause == null) throw error
            }
            .collect { cloudDrivers ->
                vm.syncDriversFromCloud(cloudDrivers)
            }
    }

    var confirmedCloudOrderIds by remember { mutableStateOf<List<String>>(emptyList()) }

    LaunchedEffect(cloudRepo) {
        cloudRepo.observeCustomerOrders()
            .catch { error ->
                if (error is CancellationException && error.cause == null) throw error
            }
            .collect { cloudOrders ->
                confirmedCloudOrderIds = cloudOrders.mapNotNull { o ->
                    o.id.ifBlank { o.orderCode }.takeIf { it.isNotBlank() }
                }.sorted().take(25)
                vm.syncCloudOrders(
                    cloudOrders = cloudOrders,
                    notifyOnNew = false,
                    notifyOnStageChange = true
                )
            }
    }

    val settings = remember(localSettings, cloudConfig) {
        val c = cloudConfig ?: return@remember localSettings
        localSettings.copy(
            restaurantName = c.restaurantName,
            tagline = c.tagline,
            whatsappNumber = c.whatsappNumber.ifBlank { localSettings.whatsappNumber },
            defaultDeliveryFee = c.deliveryFee.toInt(),
            deliveryOnly = c.deliveryOnly,
            deliveryEnabled = c.deliveryEnabled,
            customerAppEnabled = c.customerAppEnabled,
            customerClosedMessage = c.customerClosedMessage,
            staffAppEnabled = c.staffAppEnabled,
            soundAlertsEnabled = c.soundAlertsEnabled
        )
    }

    val currentTab by vm.currentTab.collectAsStateWithLifecycle()
    val destination by vm.currentDestination.collectAsStateWithLifecycle()

    val menuItems by vm.menuItems.collectAsStateWithLifecycle()
    val categoriesWithCount by vm.categoriesWithCount.collectAsStateWithLifecycle()
    val popularItems by vm.popularItems.collectAsStateWithLifecycle()
    val offers by vm.offers.collectAsStateWithLifecycle()
    val timeOffers by vm.timeOffers.collectAsStateWithLifecycle()
    val activeTimeOffers by vm.activeTimeOffers.collectAsStateWithLifecycle()
    val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()
    val selectedTag by vm.selectedTag.collectAsStateWithLifecycle()
    val filteredSearchItems by vm.filteredSearchItems.collectAsStateWithLifecycle()
    val selectedDish by vm.selectedDish.collectAsStateWithLifecycle()

    val cartLines by vm.cartLines.collectAsStateWithLifecycle()
    val cartCount by vm.cartCount.collectAsStateWithLifecycle()
    val cartQuantities by vm.cartQuantities.collectAsStateWithLifecycle()
    val cartSubtotal by vm.cartSubtotal.collectAsStateWithLifecycle()
    val suggestedAddons = remember(menuItems, cartQuantities) {
        menuItems.filter {
            it.isAvailable &&
                !cartQuantities.containsKey(it.id) &&
                (it.category.contains("مشروب") || it.category.contains("حلويات") || it.category.contains("سلط") || it.category.contains("مقبلات"))
        }.take(8)
    }

    val orders by vm.orders.collectAsStateWithLifecycle()
    val allOrderMessages by vm.allOrderMessages.collectAsStateWithLifecycle()
    val kitchenMessages by vm.kitchenMessages.collectAsStateWithLifecycle()
    val drivers by vm.drivers.collectAsStateWithLifecycle()
    val smartResult by vm.smartResult.collectAsStateWithLifecycle()

    LaunchedEffect(cloudRepo, confirmedCloudOrderIds) {
        if (confirmedCloudOrderIds.isEmpty()) return@LaunchedEffect
        cloudRepo.observeOrderMessagesForOrders(confirmedCloudOrderIds)
            .catch { error ->
                if (error is CancellationException && error.cause == null) throw error
            }
            .collect { msgs ->
                vm.syncOrderMessagesFromCloud(
                    cloudMessages = msgs,
                    myUid = cloudRepo.currentUid()
                )
            }
    }

    LaunchedEffect(cloudRepo) {
        cloudRepo.observeTableMessages(isStaffOrAdmin = false)
            .catch { error ->
                if (error is CancellationException && error.cause == null) throw error
            }
            .collect { msgs ->
                vm.syncTableMessagesFromCloud(
                    cloudMessages = msgs,
                    isStaffOrAdmin = false
                )
            }
    }

    var showTableChat by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        vm.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (!settings.customerAppEnabled) {
        AppBlockedScreen(
            title = settings.restaurantName,
            message = settings.customerClosedMessage,
            isMaintenance = true
        )
        return
    }

    BackHandler(enabled = destination is AppDestination.Main && currentTab == CustomerTab.SMART_PICKER) {
        vm.selectTab(CustomerTab.HOME)
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = androidx.compose.material3.MaterialTheme.colorScheme.onBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (destination is AppDestination.Main) {
                DreamCityBottomBar(
                    currentTab = currentTab,
                    cartCount = cartCount,
                    onSelectTab = vm::selectTab
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (val dest = destination) {
                is AppDestination.Main -> {
                    when (currentTab) {
                        CustomerTab.HOME -> HomeScreen(
                            settings = settings,
                            themeMode = themeMode,
                            offers = offers,
                            timeOffers = timeOffers,
                            activeTimeOffers = activeTimeOffers,
                            popularItems = popularItems,
                            categoriesWithCount = categoriesWithCount,
                            searchQuery = searchQuery,
                            selectedTag = selectedTag,
                            filteredItems = filteredSearchItems,
                            onSearchChange = vm::updateSearchQuery,
                            onTagSelect = vm::selectTag,
                            onCycleTheme = vm::cycleTheme,
                            onOpenTableChat = { showTableChat = true },
                            onOpenSmartPicker = { vm.selectTab(CustomerTab.SMART_PICKER) },
                            onOpenCategory = { cat -> vm.navigateTo(AppDestination.CategoryDetail(cat)) },
                            onDishClick = { vm.showDishDetail(it) },
                            onAddToCart = vm::addToCart,
                            allMenuItems = menuItems,
                            cartCount = cartCount,
                            cartSubtotal = cartSubtotal,
                            cartQuantities = cartQuantities,
                            onUpdateCartQty = vm::updateCartQty,
                            onOpenCart = { vm.selectTab(CustomerTab.CART) }
                        )

                        CustomerTab.CATEGORIES -> CategoriesScreen(
                            categoriesWithCount = categoriesWithCount,
                            totalItemsCount = menuItems.size,
                            onOpenCategory = { cat -> vm.navigateTo(AppDestination.CategoryDetail(cat)) }
                        )

                        CustomerTab.SMART_PICKER -> SmartPickerScreen(
                            result = smartResult,
                            onMoodClick = vm::runMoodSuggestion,
                            onBuildMeal = vm::runSmartMeal,
                            onAddComboToCart = vm::addComboToCart
                        )

                        CustomerTab.CART -> CartScreen(
                            cartLines = cartLines,
                            subtotal = cartSubtotal,
                            settings = settings,
                            drivers = drivers,
                            suggestedAddons = suggestedAddons,
                            onAddAddon = vm::addToCart,
                            onUpdateQty = vm::updateCartQty,
                            onReadLocation = { vm.readLastKnownLocation(context) },
                            onBrowseMenu = { vm.selectTab(CustomerTab.HOME) },
                            onSubmitOrder = { type, table, cName, cPhone, addr, lat, lng, acc, reqDriver, onOk, onErr ->
                                val summary = cartLines.joinToString("\n") { "${it.menuItem.name} × ${it.quantity}" }
                                val subtotalVal = cartSubtotal.toLong()
                                val feeVal = if (type == "delivery") settings.defaultDeliveryFee.toLong() else 0L
                                vm.submitOrder(
                                    type, table, cName, cPhone, addr, lat, lng, acc, reqDriver,
                                    onSuccess = { orderId, isMerged ->
                                        scope.launch {
                                            cloudRepo.createCloudOrder(
                                                orderCode = orderId,
                                                type = type,
                                                tableNumber = table,
                                                customerName = cName,
                                                customerPhone = cPhone,
                                                address = addr,
                                                lat = lat,
                                                lng = lng,
                                                itemsSummary = summary,
                                                subtotal = subtotalVal,
                                                deliveryFee = feeVal
                                            )
                                        }
                                        onOk(orderId, isMerged)
                                    },
                                    onError = onErr
                                )
                            },
                            onOrderPlaced = { orderId ->
                                vm.selectTab(CustomerTab.ORDERS)
                                vm.navigateTo(AppDestination.OrderTracking(orderId))
                            }
                        )

                        CustomerTab.ORDERS -> OrdersListScreen(
                            orders = orders,
                            onOpenOrder = { id -> vm.navigateTo(AppDestination.OrderTracking(id)) },
                            onBrowseMenu = { vm.selectTab(CustomerTab.HOME) },
                            onReorder = { ord ->
                                vm.reorderFromOrder(ord)
                                vm.selectTab(CustomerTab.CART)
                            }
                        )
                    }
                }

                is AppDestination.CategoryDetail -> {
                    val catItems = remember(menuItems, dest.categoryName) {
                        menuItems.filter { it.category == dest.categoryName }
                    }
                    CategoryDetailScreen(
                        categoryName = dest.categoryName,
                        items = catItems,
                        onBack = vm::popBack,
                        onDishClick = { vm.showDishDetail(it) },
                        onAddToCart = vm::addToCart,
                        cartQuantities = cartQuantities,
                        onUpdateCartQty = vm::updateCartQty
                    )
                }

                is AppDestination.OrderTracking -> {
                    val order = orders.firstOrNull { it.id == dest.orderId }
                    val msgs = remember(allOrderMessages, dest.orderId) {
                        allOrderMessages.filter { it.orderId == dest.orderId }
                    }
                    OrderTrackingScreen(
                        order = order,
                        messages = msgs,
                        settings = settings,
                        drivers = drivers,
                        onBack = vm::popBack,
                        onSendMessage = { ch, txt ->
                            val docId = cloudRepo.newMessageDocId("c")
                            val senderName = order?.customerName.orEmpty().trim()
                                .ifBlank { Firebase.auth.currentUser?.displayName.orEmpty().trim() }
                                .ifBlank { "الزبون" }
                            vm.sendOrderMessage(dest.orderId, "customer", ch, txt, stableCloudLongId(docId), senderName)
                            scope.launch {
                                cloudRepo.sendCloudOrderMessage(dest.orderId, "customer", ch, txt, docId, senderName)
                            }
                        }
                    )
                }

                is AppDestination.Staff -> vm.popBack()
            }
        }
    }

    selectedDish?.let { dish ->
        val paired = remember(dish, menuItems) { vm.suggestDrinkFor(dish) }
        DishDetailDialog(
            item = dish,
            suggestedDrink = paired,
            onDismiss = { vm.showDishDetail(null) },
            onAddDish = vm::addToCart
        )
    }

    if (showTableChat) {
        TableChatDialog(
            messages = kitchenMessages,
            onSend = { tbl, txt ->
                val docId = cloudRepo.newMessageDocId("t")
                vm.sendKitchenMessage(tbl, txt, docId)
                scope.launch {
                    cloudRepo.sendCloudTableMessage(tbl, txt, docId)
                }
            },
            onDismiss = { showTableChat = false }
        )
    }
}

/**
 * Local Room-only menu browsing mode for signed-out guests.
 * Intentionally does NOT instantiate CloudSyncRepository or perform any Firestore reads/writes.
 */
@Composable
private fun CustomerOfflineMenuContent(
    vm: DreamCityViewModel,
    onRequestSignIn: (String?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val themeMode by vm.themeMode.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val currentTab by vm.currentTab.collectAsStateWithLifecycle()
    val destination by vm.currentDestination.collectAsStateWithLifecycle()

    val menuItems by vm.menuItems.collectAsStateWithLifecycle()
    val categoriesWithCount by vm.categoriesWithCount.collectAsStateWithLifecycle()
    val popularItems by vm.popularItems.collectAsStateWithLifecycle()
    val offers by vm.offers.collectAsStateWithLifecycle()
    val timeOffers by vm.timeOffers.collectAsStateWithLifecycle()
    val activeTimeOffers by vm.activeTimeOffers.collectAsStateWithLifecycle()
    val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()
    val selectedTag by vm.selectedTag.collectAsStateWithLifecycle()
    val filteredSearchItems by vm.filteredSearchItems.collectAsStateWithLifecycle()
    val selectedDish by vm.selectedDish.collectAsStateWithLifecycle()

    val cartLines by vm.cartLines.collectAsStateWithLifecycle()
    val cartCount by vm.cartCount.collectAsStateWithLifecycle()
    val cartQuantities by vm.cartQuantities.collectAsStateWithLifecycle()
    val cartSubtotal by vm.cartSubtotal.collectAsStateWithLifecycle()
    val suggestedAddons = remember(menuItems, cartQuantities) {
        menuItems.filter {
            it.isAvailable &&
                !cartQuantities.containsKey(it.id) &&
                (it.category.contains("مشروب") || it.category.contains("حلويات") || it.category.contains("سلط") || it.category.contains("مقبلات"))
        }.take(8)
    }
    val orders by vm.orders.collectAsStateWithLifecycle()
    val drivers by vm.drivers.collectAsStateWithLifecycle()
    val smartResult by vm.smartResult.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        vm.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    BackHandler(enabled = destination !is AppDestination.Main) {
        vm.popBack()
    }
    BackHandler(enabled = destination is AppDestination.Main) {
        onRequestSignIn(null)
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (destination is AppDestination.Main) {
                DreamCityBottomBar(
                    currentTab = currentTab,
                    cartCount = cartCount,
                    onSelectTab = vm::selectTab
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WifiOff,
                            contentDescription = "تصفح محلي بدون تسجيل دخول",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "وضع تصفح المنيو فقط",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    TextButton(
                        onClick = { onRequestSignIn(null) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("offline_banner_sign_in_button")
                    ) {
                        Text(
                            text = "تسجيل الدخول",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when (val dest = destination) {
                    is AppDestination.Main -> {
                        when (currentTab) {
                            CustomerTab.HOME -> HomeScreen(
                                settings = settings,
                                themeMode = themeMode,
                                offers = offers,
                                timeOffers = timeOffers,
                                activeTimeOffers = activeTimeOffers,
                                popularItems = popularItems,
                                categoriesWithCount = categoriesWithCount,
                                searchQuery = searchQuery,
                                selectedTag = selectedTag,
                                filteredItems = filteredSearchItems,
                                onSearchChange = vm::updateSearchQuery,
                                onTagSelect = vm::selectTag,
                                onCycleTheme = vm::cycleTheme,
                                onOpenTableChat = {
                                    onRequestSignIn("سجّل الدخول بحساب Google لإرسال رسالة مباشرة إلى المطعم.")
                                },
                                onOpenSmartPicker = { vm.selectTab(CustomerTab.SMART_PICKER) },
                                onOpenCategory = { cat -> vm.navigateTo(AppDestination.CategoryDetail(cat)) },
                                onDishClick = { vm.showDishDetail(it) },
                                onAddToCart = vm::addToCart,
                                allMenuItems = menuItems,
                                cartCount = cartCount,
                                cartSubtotal = cartSubtotal,
                                cartQuantities = cartQuantities,
                                onUpdateCartQty = vm::updateCartQty,
                                onOpenCart = { vm.selectTab(CustomerTab.CART) }
                            )

                            CustomerTab.CATEGORIES -> CategoriesScreen(
                                categoriesWithCount = categoriesWithCount,
                                totalItemsCount = menuItems.size,
                                onOpenCategory = { cat -> vm.navigateTo(AppDestination.CategoryDetail(cat)) }
                            )

                            CustomerTab.SMART_PICKER -> SmartPickerScreen(
                                result = smartResult,
                                onMoodClick = vm::runMoodSuggestion,
                                onBuildMeal = vm::runSmartMeal,
                                onAddComboToCart = vm::addComboToCart
                            )

                            CustomerTab.CART -> CartScreen(
                                cartLines = cartLines,
                                subtotal = cartSubtotal,
                                settings = settings,
                                drivers = drivers,
                                suggestedAddons = suggestedAddons,
                                onAddAddon = vm::addToCart,
                                onUpdateQty = vm::updateCartQty,
                                onReadLocation = { vm.readLastKnownLocation(context) },
                                onBrowseMenu = { vm.selectTab(CustomerTab.HOME) },
                                onSubmitOrder = { _, _, _, _, _, _, _, _, _, _, onErr ->
                                    onErr("لإرسال الطلب المباشر للمطعم، سجّل الدخول بحساب Google أولاً.")
                                    onRequestSignIn("سجّل الدخول بحساب Google لإرسال طلبك ومتابعته مباشرة مع المطعم.")
                                },
                                onOrderPlaced = {}
                            )

                            CustomerTab.ORDERS -> OrdersListScreen(
                                orders = orders,
                                onOpenOrder = {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("سجّل الدخول بحساب Google لمتابعة حالة الطلبات والتواصل مع المطعم.")
                                    }
                                },
                                onBrowseMenu = { vm.selectTab(CustomerTab.HOME) },
                                onReorder = { ord ->
                                    vm.reorderFromOrder(ord)
                                    vm.selectTab(CustomerTab.CART)
                                }
                            )
                        }
                    }

                    is AppDestination.CategoryDetail -> {
                        val catItems = remember(menuItems, dest.categoryName) {
                            menuItems.filter { it.category == dest.categoryName }
                        }
                        CategoryDetailScreen(
                            categoryName = dest.categoryName,
                            items = catItems,
                            onBack = vm::popBack,
                            onDishClick = { vm.showDishDetail(it) },
                            onAddToCart = vm::addToCart,
                            cartQuantities = cartQuantities,
                            onUpdateCartQty = vm::updateCartQty
                        )
                    }

                    is AppDestination.OrderTracking -> vm.popBack()
                    is AppDestination.Staff -> vm.popBack()
                }
            }
        }
    }

    selectedDish?.let { dish ->
        val paired = remember(dish, menuItems) { vm.suggestDrinkFor(dish) }
        DishDetailDialog(
            item = dish,
            suggestedDrink = paired,
            onDismiss = { vm.showDishDetail(null) },
            onAddDish = vm::addToCart
        )
    }
}
