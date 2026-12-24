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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.cloud.CloudRestaurantConfig
import com.example.data.cloud.CloudStaffRequest
import com.example.data.cloud.CloudSyncRepository
import com.example.data.cloud.DEFAULT_WEB_MENU_URL
import com.example.data.cloud.FirebaseInitHelper
import com.example.ui.DreamCityViewModel
import com.example.ui.components.AtmosphereBackground
import com.example.ui.components.SplashScreenOverlay
import com.example.ui.screens.AdminControlHubScreen
import com.example.ui.screens.AdminMenuScreen
import com.example.ui.screens.AppBlockedScreen
import com.example.ui.screens.CloudAuthScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StaffPinGate
import com.example.ui.screens.signOutGoogleAccount
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.DreamCityTheme
import com.example.util.AlertNotifier
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

private enum class AdminNavTab(val label: String) {
    CONTROL("التحكم"),
    MENU("المنيو"),
    REPORTS("التقارير"),
    SETTINGS("الإعدادات")
}

/**
 * Dedicated Admin Super-App ("مدير دريم سيتي"):
 * Protected by verified Google Sign-In (Admin account) + Admin PIN with email recovery.
 * Controls all 3 apps, live online staff entry approvals, menu & photos, offers, orders, and reports.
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
    val showSplash by vm.showSplash.collectAsStateWithLifecycle()

    val firebaseReady = remember(context) { FirebaseInitHelper.ensureReady(context) }
    var currentUser by remember(firebaseReady) {
        mutableStateOf(if (firebaseReady) Firebase.auth.currentUser else null)
    }
    DisposableEffect(firebaseReady) {
        if (!firebaseReady) return@DisposableEffect onDispose {}
        val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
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
            if (!firebaseReady) {
                AppBlockedScreen(
                    title = "إعداد الاتصال السحابي غير مكتمل",
                    message = "تحتاج هذه النسخة إلى ملف إعدادات Firebase لإتمام الاتصال عبر الإنترنت.",
                    isMaintenance = false
                )
            } else if (currentUser == null) {
                CloudAuthScreen(
                    appTitle = "مدير دريم سيتي",
                    subtitle = "سجّل الدخول بحساب Google المخصص للإدارة للتحكم الكامل بالتطبيقات الثلاثة عبر الإنترنت.",
                    onAuthSuccess = { currentUser = Firebase.auth.currentUser }
                )
            } else {
                val uid = currentUser!!.uid
                key(uid) {
                    AdminSignedInContent(vm = vm, onSignedOut = { currentUser = null })
                }
            }

            SplashScreenOverlay(
                restaurantName = "مطاعم دريم سيتي",
                tagline = "التطبيق الرئيسي للإدارة والتحكم الشامل",
                visible = showSplash,
                isStaffMode = true,
                onDismiss = vm::dismissSplash
            )
        }
    }
}

@Composable
private fun AdminSignedInContent(
    vm: DreamCityViewModel,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val cloudRepo = remember(context) { CloudSyncRepository(context) }

    val settings by vm.settings.collectAsStateWithLifecycle()
    val adminLoggedIn by vm.adminLoggedIn.collectAsStateWithLifecycle()
    val menuItems by vm.menuItems.collectAsStateWithLifecycle()
    val categoriesWithCount by vm.categoriesWithCount.collectAsStateWithLifecycle()
    val offers by vm.offers.collectAsStateWithLifecycle()
    val timeOffers by vm.timeOffers.collectAsStateWithLifecycle()
    val orders by vm.orders.collectAsStateWithLifecycle()
    val drivers by vm.drivers.collectAsStateWithLifecycle()
    val dailyReport by vm.dailyReport.collectAsStateWithLifecycle()

    var cloudConfig by remember { mutableStateOf<CloudRestaurantConfig?>(null) }
    var accessRequests by remember { mutableStateOf<List<CloudStaffRequest>>(emptyList()) }
    var prevPendingCount by remember { mutableIntStateOf(0) }
    var currentTab by remember { mutableStateOf(AdminNavTab.CONTROL) }
    val snackbarHostState = remember { SnackbarHostState() }

    val pendingCount = remember(accessRequests) { accessRequests.count { it.status == "pending" } }

    LaunchedEffect(cloudRepo) {
        cloudRepo.observeConfig()
            .catch { error ->
                if (error is CancellationException && error.cause == null) throw error
            }
            .collect { cfg -> if (cfg != null) cloudConfig = cfg }
    }

    LaunchedEffect(cloudRepo) {
        var initialRequestsLoaded = false
        cloudRepo.observeAllStaffRequests()
            .catch { error ->
                if (error is CancellationException && error.cause == null) throw error
                snackbarHostState.showSnackbar("تعذر تحميل طلبات الإذن: تأكد من الدخول بحساب الإدارة المعتمد.")
            }
            .collect { list ->
                val newPending = list.count { it.status == "pending" }
                if (initialRequestsLoaded && newPending > prevPendingCount) {
                    AlertNotifier.postNotification(
                        context = context,
                        notificationId = 9100,
                        title = "طلب إذن دخول جديد",
                        body = "يوجد $newPending طلب/طلبات موظفين بانتظار موافقتك الآن.",
                        openAdminApp = true,
                        soundEnabled = settings.soundAlertsEnabled
                    )
                }
                initialRequestsLoaded = true
                prevPendingCount = newPending
                accessRequests = list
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

    LaunchedEffect(cloudRepo) {
        cloudRepo.observeAllOrders()
            .catch { error ->
                if (error is CancellationException && error.cause == null) throw error
            }
            .collect { cloudOrders ->
                vm.syncCloudOrders(
                    cloudOrders = cloudOrders,
                    notifyOnNew = true,
                    notifyOnStageChange = false,
                    openAdminApp = true
                )
            }
    }

    LaunchedEffect(Unit) {
        vm.toastMessage.collect { snackbarHostState.showSnackbar(it) }
    }

    fun handleSignOut() {
        vm.logoutAdmin()
        signOutGoogleAccount(credentialManager, scope, onComplete = onSignedOut)
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = androidx.compose.material3.MaterialTheme.colorScheme.onBackground,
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
                        menuWebUrl = cloudConfig?.menuWebUrl ?: DEFAULT_WEB_MENU_URL,
                        accessRequests = accessRequests,
                        onSaveSettings = { updated, webUrl ->
                            vm.saveSettings(updated)
                            scope.launch {
                                val res = cloudRepo.saveConfig(
                                    CloudRestaurantConfig(
                                        restaurantName = updated.restaurantName,
                                        tagline = updated.tagline,
                                        whatsappNumber = updated.whatsappNumber,
                                        deliveryFee = updated.defaultDeliveryFee.toLong(),
                                        deliveryOnly = updated.deliveryOnly,
                                        deliveryEnabled = updated.deliveryEnabled,
                                        customerAppEnabled = updated.customerAppEnabled,
                                        customerClosedMessage = updated.customerClosedMessage,
                                        staffAppEnabled = updated.staffAppEnabled,
                                        soundAlertsEnabled = updated.soundAlertsEnabled,
                                        menuWebUrl = webUrl,
                                        offersJson = updated.offersJson,
                                        timeOffersJson = updated.timeOffersJson
                                    )
                                )
                                res.onSuccess {
                                    snackbarHostState.showSnackbar("تم نشر التغييرات أونلاين لكل التطبيقات")
                                }.onFailure { err ->
                                    snackbarHostState.showSnackbar(err.localizedMessage ?: "تعذر الحفظ السحابي")
                                }
                            }
                        },
                        onUpdateStaffStatus = { uid, status, role ->
                            scope.launch {
                                val res = cloudRepo.adminUpdateStaffStatus(uid, status, role)
                                res.onSuccess {
                                    val req = accessRequests.firstOrNull { it.uid == uid }
                                    val effectiveRole = role ?: req?.role
                                    if (status == "approved" && effectiveRole == "driver" && req != null) {
                                        cloudRepo.upsertCloudDriver(req.staffName, req.phone)
                                    }
                                    snackbarHostState.showSnackbar("تم تحديث صلاحية الموظف فوراً أونلاين")
                                }.onFailure { err ->
                                    snackbarHostState.showSnackbar(err.localizedMessage ?: "تعذر تحديث الصلاحية")
                                }
                            }
                        },
                        onDeleteStaffRequest = { uid ->
                            scope.launch {
                                cloudRepo.adminDeleteStaffRequest(uid)
                                    .onSuccess { snackbarHostState.showSnackbar("تم حذف سجل الموظف") }
                            }
                        },
                        onSignOut = ::handleSignOut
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
                        onSaveOffers = { newOffers ->
                            vm.saveOffers(newOffers)
                            val serialized = com.example.util.FormatAndJson.serializeOffers(newOffers)
                            scope.launch {
                                cloudRepo.saveConfig(
                                    CloudRestaurantConfig(
                                        restaurantName = settings.restaurantName,
                                        tagline = settings.tagline,
                                        whatsappNumber = settings.whatsappNumber,
                                        deliveryFee = settings.defaultDeliveryFee.toLong(),
                                        deliveryOnly = settings.deliveryOnly,
                                        deliveryEnabled = settings.deliveryEnabled,
                                        customerAppEnabled = settings.customerAppEnabled,
                                        customerClosedMessage = settings.customerClosedMessage,
                                        staffAppEnabled = settings.staffAppEnabled,
                                        soundAlertsEnabled = settings.soundAlertsEnabled,
                                        menuWebUrl = cloudConfig?.menuWebUrl ?: DEFAULT_WEB_MENU_URL,
                                        offersJson = serialized,
                                        timeOffersJson = settings.timeOffersJson
                                    )
                                )
                            }
                        },
                        onSaveTimeOffers = { newTimeOffers ->
                            vm.saveTimeOffers(newTimeOffers)
                            val serialized = com.example.util.FormatAndJson.serializeTimeOffers(newTimeOffers)
                            scope.launch {
                                cloudRepo.saveConfig(
                                    CloudRestaurantConfig(
                                        restaurantName = settings.restaurantName,
                                        tagline = settings.tagline,
                                        whatsappNumber = settings.whatsappNumber,
                                        deliveryFee = settings.defaultDeliveryFee.toLong(),
                                        deliveryOnly = settings.deliveryOnly,
                                        deliveryEnabled = settings.deliveryEnabled,
                                        customerAppEnabled = settings.customerAppEnabled,
                                        customerClosedMessage = settings.customerClosedMessage,
                                        staffAppEnabled = settings.staffAppEnabled,
                                        soundAlertsEnabled = settings.soundAlertsEnabled,
                                        menuWebUrl = cloudConfig?.menuWebUrl ?: DEFAULT_WEB_MENU_URL,
                                        offersJson = settings.offersJson,
                                        timeOffersJson = serialized
                                    )
                                )
                            }
                        },
                        onDeleteOrder = { oid ->
                            vm.deleteOrder(oid)
                            scope.launch { cloudRepo.deleteCloudOrder(oid) }
                        },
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
                        onSaveSettings = { updated ->
                            vm.saveSettings(updated)
                            scope.launch {
                                cloudRepo.saveConfig(
                                    CloudRestaurantConfig(
                                        restaurantName = updated.restaurantName,
                                        tagline = updated.tagline,
                                        whatsappNumber = updated.whatsappNumber,
                                        deliveryFee = updated.defaultDeliveryFee.toLong(),
                                        deliveryOnly = updated.deliveryOnly,
                                        deliveryEnabled = updated.deliveryEnabled,
                                        customerAppEnabled = updated.customerAppEnabled,
                                        customerClosedMessage = updated.customerClosedMessage,
                                        staffAppEnabled = updated.staffAppEnabled,
                                        soundAlertsEnabled = updated.soundAlertsEnabled,
                                        menuWebUrl = cloudConfig?.menuWebUrl ?: DEFAULT_WEB_MENU_URL,
                                        offersJson = updated.offersJson,
                                        timeOffersJson = updated.timeOffersJson
                                    )
                                )
                                if (updated.recoveryEmail.isNotBlank()) {
                                    cloudRepo.savePrivateRecoveryEmail(updated.recoveryEmail)
                                }
                            }
                        },
                        onAddDriver = { name, pin, phone ->
                            vm.addDriver(name, pin, phone)
                            scope.launch {
                                val res = cloudRepo.upsertCloudDriver(name, phone)
                                res.onSuccess {
                                    snackbarHostState.showSnackbar("تم نشر السائق أونلاين للمحاسب والزبون")
                                }.onFailure { err ->
                                    snackbarHostState.showSnackbar(err.localizedMessage ?: "تعذر مزامنة السائق")
                                }
                            }
                        },
                        onDeleteDriver = { drv ->
                            vm.deleteDriver(drv)
                            scope.launch {
                                cloudRepo.deleteCloudDriver(drv.name)
                            }
                        }
                    )
                }
            }
        }
    }
}
