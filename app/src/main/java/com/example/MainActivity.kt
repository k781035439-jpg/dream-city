package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.AppDestination
import com.example.data.model.CustomerTab
import com.example.data.model.OrderStage
import com.example.data.model.StaffRole
import com.example.ui.DreamCityViewModel
import com.example.ui.components.AtmosphereBackground
import com.example.ui.components.DishDetailDialog
import com.example.ui.components.DreamCityBottomBar
import com.example.ui.components.SplashScreenOverlay
import com.example.ui.components.TableChatDialog
import com.example.ui.screens.AdminMenuScreen
import com.example.ui.screens.CartScreen
import com.example.ui.screens.CashierDeliveryScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.CategoryDetailScreen
import com.example.ui.screens.DriverScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.KitchenScreen
import com.example.ui.screens.OrderTrackingScreen
import com.example.ui.screens.OrdersListScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SmartPickerScreen
import com.example.ui.screens.StaffPinGate
import com.example.ui.screens.StaffPortalScreen
import com.example.ui.theme.DreamCityTheme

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
    val settings by vm.settings.collectAsStateWithLifecycle()
    val showSplash by vm.showSplash.collectAsStateWithLifecycle()
    val currentTab by vm.currentTab.collectAsStateWithLifecycle()
    val destination by vm.currentDestination.collectAsStateWithLifecycle()

    val menuItems by vm.menuItems.collectAsStateWithLifecycle()
    val categoriesWithCount by vm.categoriesWithCount.collectAsStateWithLifecycle()
    val popularItems by vm.popularItems.collectAsStateWithLifecycle()
    val offers by vm.offers.collectAsStateWithLifecycle()
    val activeTimeOffers by vm.activeTimeOffers.collectAsStateWithLifecycle()
    val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()
    val selectedTag by vm.selectedTag.collectAsStateWithLifecycle()
    val filteredSearchItems by vm.filteredSearchItems.collectAsStateWithLifecycle()
    val selectedDish by vm.selectedDish.collectAsStateWithLifecycle()

    val cartLines by vm.cartLines.collectAsStateWithLifecycle()
    val cartCount by vm.cartCount.collectAsStateWithLifecycle()
    val cartSubtotal by vm.cartSubtotal.collectAsStateWithLifecycle()

    val orders by vm.orders.collectAsStateWithLifecycle()
    val allOrderMessages by vm.allOrderMessages.collectAsStateWithLifecycle()
    val kitchenMessages by vm.kitchenMessages.collectAsStateWithLifecycle()
    val drivers by vm.drivers.collectAsStateWithLifecycle()
    val dailyReport by vm.dailyReport.collectAsStateWithLifecycle()
    val smartResult by vm.smartResult.collectAsStateWithLifecycle()

    val cashierLoggedIn by vm.cashierLoggedIn.collectAsStateWithLifecycle()
    val adminLoggedIn by vm.adminLoggedIn.collectAsStateWithLifecycle()
    val loggedInDriver by vm.loggedInDriverName.collectAsStateWithLifecycle()

    var showTableChat by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        vm.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    DreamCityTheme(themeMode = themeMode) {
        AtmosphereBackground {
            Scaffold(
                containerColor = Color.Transparent,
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
                                    activeTimeOffers = activeTimeOffers,
                                    popularItems = popularItems,
                                    categoriesWithCount = categoriesWithCount,
                                    searchQuery = searchQuery,
                                    selectedTag = selectedTag,
                                    filteredItems = filteredSearchItems,
                                    onSearchChange = vm::updateSearchQuery,
                                    onTagSelect = vm::selectTag,
                                    onCycleTheme = vm::cycleTheme,
                                    onOpenStaff = { vm.openStaffRole(StaffRole.PORTAL) },
                                    onOpenTableChat = { showTableChat = true },
                                    onOpenSmartPicker = { vm.selectTab(CustomerTab.SMART_PICKER) },
                                    onOpenCategory = { cat -> vm.navigateTo(AppDestination.CategoryDetail(cat)) },
                                    onDishClick = { vm.showDishDetail(it) },
                                    onAddToCart = vm::addToCart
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
                                    onUpdateQty = vm::updateCartQty,
                                    onReadLocation = { vm.readLastKnownLocation(context) },
                                    onBrowseMenu = { vm.selectTab(CustomerTab.HOME) },
                                    onSubmitOrder = vm::submitOrder,
                                    onOrderPlaced = { orderId ->
                                        vm.selectTab(CustomerTab.ORDERS)
                                        vm.navigateTo(AppDestination.OrderTracking(orderId))
                                    }
                                )

                                CustomerTab.ORDERS -> OrdersListScreen(
                                    orders = orders,
                                    onOpenOrder = { id -> vm.navigateTo(AppDestination.OrderTracking(id)) },
                                    onBrowseMenu = { vm.selectTab(CustomerTab.HOME) }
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
                                onAddToCart = vm::addToCart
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
                                    vm.sendOrderMessage(dest.orderId, "customer", ch, txt)
                                }
                            )
                        }

                        is AppDestination.Staff -> {
                            when (dest.role) {
                                StaffRole.PORTAL -> StaffPortalScreen(
                                    openDeliveryCount = orders.count { it.type == "delivery" && it.status != OrderStage.CLOSED.key },
                                    openKitchenCount = orders.count { it.type == "table" && it.status != OrderStage.CLOSED.key },
                                    unansweredMsgCount = kitchenMessages.count { it.reply.isBlank() },
                                    onSelectRole = vm::openStaffRole,
                                    onBack = vm::popBack
                                )

                                StaffRole.CASHIER -> {
                                    if (!cashierLoggedIn) {
                                        StaffPinGate(
                                            title = "دخول المحاسب والتوصيل",
                                            hint = "أدخل كلمة مرور المحاسب (الافتراضية: 2468)",
                                            onBack = vm::popBack,
                                            onVerify = vm::loginCashier
                                        )
                                    } else {
                                        CashierDeliveryScreen(
                                            orders = orders,
                                            allMessages = allOrderMessages,
                                            drivers = drivers,
                                            onBack = vm::popBack,
                                            onLogout = { vm.logoutCashier(); vm.popBack() },
                                            onTransfer = vm::transferOrderToDriver,
                                            onUpdateStage = vm::updateOrderStage,
                                            onRecordReceipt = vm::recordCashierReceipt,
                                            onSendMessage = { oid, ch, txt ->
                                                vm.sendOrderMessage(oid, "cashier", ch, txt)
                                            }
                                        )
                                    }
                                }

                                StaffRole.DRIVER -> DriverScreen(
                                    loggedInDriver = loggedInDriver,
                                    drivers = drivers,
                                    orders = orders,
                                    allMessages = allOrderMessages,
                                    onLogin = vm::loginDriver,
                                    onLogout = vm::logoutDriver,
                                    onBack = vm::popBack,
                                    onReadLocation = { vm.readLastKnownLocation(context) },
                                    onShareDriverLocation = vm::updateDriverLocation,
                                    onAckOrder = vm::driverAckOrder,
                                    onUpdateStage = vm::updateOrderStage,
                                    onConfirmDelivery = vm::driverConfirmDelivery,
                                    onSendMessage = { oid, ch, txt ->
                                        vm.sendOrderMessage(oid, "driver", ch, txt)
                                    }
                                )

                                StaffRole.KITCHEN -> {
                                    if (!cashierLoggedIn && !adminLoggedIn) {
                                        StaffPinGate(
                                            title = "دخول شاشة المطبخ",
                                            hint = "أدخل رمز المحاسب أو الإدارة (الافتراضي: 2468)",
                                            onBack = vm::popBack,
                                            onVerify = { pin -> vm.loginCashier(pin) || vm.loginAdmin(pin) }
                                        )
                                    } else {
                                        KitchenScreen(
                                            orders = orders,
                                            kitchenMessages = kitchenMessages,
                                            onBack = vm::popBack,
                                            onLogout = { vm.logoutCashier(); vm.popBack() },
                                            onUpdateStage = vm::updateOrderStage,
                                            onClearClosed = vm::clearClosedOrders,
                                            onReplyMessage = vm::replyKitchenMessage
                                        )
                                    }
                                }

                                StaffRole.ADMIN -> {
                                    if (!adminLoggedIn) {
                                        StaffPinGate(
                                            title = "دخول الإدارة",
                                            hint = "أدخل كلمة مرور الإدارة (الافتراضية: 1234)",
                                            onBack = vm::popBack,
                                            onVerify = vm::loginAdmin
                                        )
                                    } else {
                                        AdminMenuScreen(
                                            menuItems = menuItems,
                                            onBack = vm::popBack,
                                            onLogout = { vm.logoutAdmin(); vm.popBack() },
                                            onAddItem = vm::addMenuItem,
                                            onUpdateItem = vm::updateMenuItem,
                                            onDeleteItem = vm::deleteMenuItem
                                        )
                                    }
                                }

                                StaffRole.SETTINGS -> {
                                    if (!adminLoggedIn) {
                                        StaffPinGate(
                                            title = "دخول الإعدادات",
                                            hint = "أدخل كلمة مرور الإدارة (الافتراضية: 1234)",
                                            onBack = vm::popBack,
                                            onVerify = vm::loginAdmin
                                        )
                                    } else {
                                        SettingsScreen(
                                            settings = settings,
                                            drivers = drivers,
                                            onBack = vm::popBack,
                                            onSaveSettings = vm::saveSettings,
                                            onAddDriver = vm::addDriver,
                                            onDeleteDriver = vm::deleteDriver
                                        )
                                    }
                                }

                                StaffRole.REPORTS -> {
                                    if (!adminLoggedIn && !cashierLoggedIn) {
                                        StaffPinGate(
                                            title = "دخول تقارير اليوم",
                                            hint = "أدخل كلمة مرور الإدارة (الافتراضية: 1234)",
                                            onBack = vm::popBack,
                                            onVerify = { pin -> vm.loginAdmin(pin) || vm.loginCashier(pin) }
                                        )
                                    } else {
                                        ReportsScreen(
                                            report = dailyReport,
                                            orders = orders,
                                            onBack = vm::popBack
                                        )
                                    }
                                }
                            }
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

            if (showTableChat) {
                TableChatDialog(
                    messages = kitchenMessages,
                    onSend = vm::sendKitchenMessage,
                    onDismiss = { showTableChat = false }
                )
            }

            SplashScreenOverlay(
                restaurantName = settings.restaurantName,
                tagline = settings.tagline,
                visible = showSplash,
                onDismiss = vm::dismissSplash
            )
        }
    }
}
