package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.AppDestination
import com.example.data.model.OrderStage
import com.example.data.model.StaffRole
import com.example.ui.DreamCityViewModel
import com.example.ui.components.AtmosphereBackground
import com.example.ui.components.SplashScreenOverlay
import com.example.ui.screens.AdminMenuScreen
import com.example.ui.screens.CashierDeliveryScreen
import com.example.ui.screens.DriverScreen
import com.example.ui.screens.KitchenScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StaffPinGate
import com.example.ui.screens.StaffPortalScreen
import com.example.ui.theme.DreamCityTheme

class StaffActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DreamCityStaffApp()
        }
    }
}

@Composable
fun DreamCityStaffApp(vm: DreamCityViewModel = viewModel()) {
    val context = LocalContext.current
    val themeMode by vm.themeMode.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val showSplash by vm.showSplash.collectAsStateWithLifecycle()
    val destination by vm.currentDestination.collectAsStateWithLifecycle()

    val menuItems by vm.menuItems.collectAsStateWithLifecycle()
    val categoriesWithCount by vm.categoriesWithCount.collectAsStateWithLifecycle()
    val offers by vm.offers.collectAsStateWithLifecycle()
    val timeOffers by vm.timeOffers.collectAsStateWithLifecycle()
    val orders by vm.orders.collectAsStateWithLifecycle()
    val allOrderMessages by vm.allOrderMessages.collectAsStateWithLifecycle()
    val kitchenMessages by vm.kitchenMessages.collectAsStateWithLifecycle()
    val drivers by vm.drivers.collectAsStateWithLifecycle()
    val dailyReport by vm.dailyReport.collectAsStateWithLifecycle()

    val cashierLoggedIn by vm.cashierLoggedIn.collectAsStateWithLifecycle()
    val adminLoggedIn by vm.adminLoggedIn.collectAsStateWithLifecycle()
    val loggedInDriver by vm.loggedInDriverName.collectAsStateWithLifecycle()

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

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        vm.toastMessage.collect { snackbarHostState.showSnackbar(it) }
    }

    val activeRole = (destination as? AppDestination.Staff)?.role ?: StaffRole.PORTAL

    DreamCityTheme(themeMode = themeMode) {
        AtmosphereBackground {
            Scaffold(
                containerColor = Color.Transparent,
                snackbarHost = { SnackbarHost(snackbarHostState) }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    when (activeRole) {
                        StaffRole.PORTAL -> StaffPortalScreen(
                            openDeliveryCount = orders.count { it.type == "delivery" && it.status != OrderStage.CLOSED.key },
                            openKitchenCount = orders.count { it.type == "table" && it.status != OrderStage.CLOSED.key },
                            unansweredMsgCount = kitchenMessages.count { it.reply.isBlank() },
                            showBackButton = false,
                            onSelectRole = vm::openStaffRole,
                            onTestSound = vm::testAlertSound,
                            onBack = vm::popBack
                        )

                        StaffRole.CASHIER -> {
                            if (!cashierLoggedIn) {
                                StaffPinGate(
                                    title = "دخول المحاسب والتوصيل",
                                    recoveryTarget = "cashier",
                                    registeredEmail = settings.recoveryEmail,
                                    onRequestResetCode = vm::generatePinResetCode,
                                    onResetPinWithCode = vm::resetPinWithCode,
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
                                    onTestSound = vm::testAlertSound,
                                    onTransfer = vm::transferOrderToDriver,
                                    onUpdateStage = vm::updateOrderStage,
                                    onRecordReceipt = vm::recordCashierReceipt,
                                    onSendMessage = { oid, ch, txt -> vm.sendOrderMessage(oid, "cashier", ch, txt) }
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
                            onTestSound = vm::testAlertSound,
                            onBack = vm::popBack,
                            onReadLocation = { vm.readLastKnownLocation(context) },
                            onShareDriverLocation = vm::updateDriverLocation,
                            onAckOrder = vm::driverAckOrder,
                            onUpdateStage = vm::updateOrderStage,
                            onConfirmDelivery = vm::driverConfirmDelivery,
                            onSendMessage = { oid, ch, txt -> vm.sendOrderMessage(oid, "driver", ch, txt) }
                        )

                        StaffRole.KITCHEN -> {
                            if (!cashierLoggedIn && !adminLoggedIn) {
                                StaffPinGate(
                                    title = "دخول شاشة المطبخ",
                                    recoveryTarget = "cashier",
                                    registeredEmail = settings.recoveryEmail,
                                    onRequestResetCode = vm::generatePinResetCode,
                                    onResetPinWithCode = vm::resetPinWithCode,
                                    onBack = vm::popBack,
                                    onVerify = { pin -> vm.loginCashier(pin) || vm.loginAdmin(pin) }
                                )
                            } else {
                                KitchenScreen(
                                    orders = orders,
                                    kitchenMessages = kitchenMessages,
                                    onBack = vm::popBack,
                                    onLogout = { vm.logoutCashier(); vm.popBack() },
                                    onTestSound = vm::testAlertSound,
                                    onUpdateStage = vm::updateOrderStage,
                                    onClearClosed = vm::clearClosedOrders,
                                    onReplyMessage = vm::replyKitchenMessage
                                )
                            }
                        }

                        StaffRole.ADMIN -> {
                            if (!adminLoggedIn) {
                                StaffPinGate(
                                    title = "دخول مركز الإدارة",
                                    recoveryTarget = "admin",
                                    registeredEmail = settings.recoveryEmail,
                                    onRequestResetCode = vm::generatePinResetCode,
                                    onResetPinWithCode = vm::resetPinWithCode,
                                    onBack = vm::popBack,
                                    onVerify = vm::loginAdmin
                                )
                            } else {
                                AdminMenuScreen(
                                    menuItems = menuItems,
                                    categoriesWithCount = categoriesWithCount,
                                    offers = offers,
                                    timeOffers = timeOffers,
                                    orders = orders,
                                    onBack = vm::popBack,
                                    onLogout = { vm.logoutAdmin(); vm.popBack() },
                                    onAddItem = vm::addMenuItem,
                                    onUpdateItem = vm::updateMenuItem,
                                    onDeleteItem = vm::deleteMenuItem,
                                    onRenameCategory = vm::renameCategory,
                                    onBulkAdjustPrices = vm::bulkAdjustPrices,
                                    onSaveOffers = vm::saveOffers,
                                    onSaveTimeOffers = vm::saveTimeOffers,
                                    onDeleteOrder = vm::deleteOrder,
                                    onClearClosedOrders = vm::clearClosedOrders
                                )
                            }
                        }

                        StaffRole.SETTINGS -> {
                            if (!adminLoggedIn) {
                                StaffPinGate(
                                    title = "دخول الإعدادات",
                                    recoveryTarget = "admin",
                                    registeredEmail = settings.recoveryEmail,
                                    onRequestResetCode = vm::generatePinResetCode,
                                    onResetPinWithCode = vm::resetPinWithCode,
                                    onBack = vm::popBack,
                                    onVerify = vm::loginAdmin
                                )
                            } else {
                                SettingsScreen(
                                    settings = settings,
                                    drivers = drivers,
                                    onBack = vm::popBack,
                                    onTestSound = vm::testAlertSound,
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
                                    recoveryTarget = "admin",
                                    registeredEmail = settings.recoveryEmail,
                                    onRequestResetCode = vm::generatePinResetCode,
                                    onResetPinWithCode = vm::resetPinWithCode,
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

            SplashScreenOverlay(
                restaurantName = settings.restaurantName,
                tagline = settings.tagline,
                visible = showSplash,
                isStaffMode = true,
                onDismiss = vm::dismissSplash
            )
        }
    }
}
