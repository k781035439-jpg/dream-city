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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.DreamCityViewModel
import com.example.ui.components.AtmosphereBackground
import com.example.ui.components.SplashScreenOverlay
import com.example.ui.screens.AdminControlHubScreen
import com.example.ui.screens.AdminMenuScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StaffPinGate
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.DreamCityTheme

private enum class AdminNavTab(val label: String) {
    CONTROL("التحكم"),
    MENU("المنيو"),
    REPORTS("التقارير"),
    SETTINGS("الإعدادات")
}

/**
 * Dedicated Admin Super-App ("مدير دريم سيتي"):
 * Master control over all 3 apps (Customer, Operations, Admin), staff entry approvals,
 * menu & real photos, categories, bulk prices, offers, orders, drivers, reports, and recovery email.
 */
class AdminActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DreamCityAdminApp()
        }
    }
}

@Composable
fun DreamCityAdminApp(vm: DreamCityViewModel = viewModel()) {
    val context = LocalContext.current
    val themeMode by vm.themeMode.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val showSplash by vm.showSplash.collectAsStateWithLifecycle()
    val adminLoggedIn by vm.adminLoggedIn.collectAsStateWithLifecycle()

    val accessRequests by vm.accessRequests.collectAsStateWithLifecycle()
    val pendingCount = remember(accessRequests) { accessRequests.count { it.status == "pending" } }
    val menuItems by vm.menuItems.collectAsStateWithLifecycle()
    val categoriesWithCount by vm.categoriesWithCount.collectAsStateWithLifecycle()
    val offers by vm.offers.collectAsStateWithLifecycle()
    val timeOffers by vm.timeOffers.collectAsStateWithLifecycle()
    val orders by vm.orders.collectAsStateWithLifecycle()
    val drivers by vm.drivers.collectAsStateWithLifecycle()
    val dailyReport by vm.dailyReport.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(AdminNavTab.CONTROL) }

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

    DreamCityTheme(themeMode = themeMode) {
        AtmosphereBackground {
            Scaffold(
                containerColor = Color.Transparent,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (adminLoggedIn) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.navigationBarsPadding()
                        ) {
                            val items = listOf(
                                AdminNavTab.CONTROL to Icons.Rounded.Security,
                                AdminNavTab.MENU to Icons.Rounded.RestaurantMenu,
                                AdminNavTab.REPORTS to Icons.Rounded.BarChart,
                                AdminNavTab.SETTINGS to Icons.Rounded.Settings
                            )
                            items.forEach { (tab, icon) ->
                                NavigationBarItem(
                                    selected = currentTab == tab,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        if (tab == AdminNavTab.CONTROL && pendingCount > 0) {
                                            BadgedBox(
                                                badge = {
                                                    Badge(containerColor = BrandOrange, contentColor = Color.White) {
                                                        Text("$pendingCount")
                                                    }
                                                }
                                            ) {
                                                Icon(icon, contentDescription = tab.label)
                                            }
                                        } else {
                                            Icon(icon, contentDescription = tab.label)
                                        }
                                    },
                                    label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (!adminLoggedIn) {
                        StaffPinGate(
                            title = "مدير دريم سيتي",
                            recoveryTarget = "admin",
                            registeredEmail = settings.recoveryEmail,
                            onRequestResetCode = vm::generatePinResetCode,
                            onResetPinWithCode = vm::resetPinWithCode,
                            onBack = { (context as? AdminActivity)?.finish() },
                            onVerify = vm::loginAdmin
                        )
                    } else {
                        when (currentTab) {
                            AdminNavTab.CONTROL -> AdminControlHubScreen(
                                settings = settings,
                                accessRequests = accessRequests,
                                onSaveSettings = vm::saveSettings,
                                onApproveRequest = vm::approveStaffAccessRequest,
                                onUpdateStatus = vm::updateStaffAccessStatus,
                                onDeleteRequest = vm::deleteStaffAccessRequest
                            )

                            AdminNavTab.MENU -> AdminMenuScreen(
                                menuItems = menuItems,
                                categoriesWithCount = categoriesWithCount,
                                offers = offers,
                                timeOffers = timeOffers,
                                orders = orders,
                                onBack = { currentTab = AdminNavTab.CONTROL },
                                onLogout = vm::logoutAdmin,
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

                            AdminNavTab.REPORTS -> ReportsScreen(
                                report = dailyReport,
                                orders = orders,
                                onBack = { currentTab = AdminNavTab.CONTROL }
                            )

                            AdminNavTab.SETTINGS -> SettingsScreen(
                                settings = settings,
                                drivers = drivers,
                                onBack = { currentTab = AdminNavTab.CONTROL },
                                onTestSound = vm::testAlertSound,
                                onSaveSettings = vm::saveSettings,
                                onAddDriver = vm::addDriver,
                                onDeleteDriver = vm::deleteDriver
                            )
                        }
                    }
                }
            }

            SplashScreenOverlay(
                restaurantName = settings.restaurantName,
                tagline = "التطبيق الرئيسي للإدارة والتحكم الشامل",
                visible = showSplash,
                isStaffMode = true,
                onDismiss = vm::dismissSplash
            )
        }
    }
}
