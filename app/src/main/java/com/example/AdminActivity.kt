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
import com.example.ui.screens.refreshFirebaseUserToken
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
    var cloudError by remember { mutableStateOf<String?>(null) }
    var accessRequests by remember { mutableStateOf<List<CloudStaffRequest>>(emptyList()) }
    var prevPendingCount by remember { mutableIntStateOf(0) }
    var currentTab by remember { mutableStateOf(AdminNavTab.CONTROL) }
    val snackbarHostState = remember { SnackbarHostState() }

    var adminEmail by remember(cloudRepo) { mutableStateOf(cloudRepo.currentEmail()) }
    val pendingCount = remember(accessRequests) { accessRequests.count { it.status == "pending" } }

    LaunchedEffect(cloudRepo) {
        refreshFirebaseUserToken()
        adminEmail = cloudRepo.currentEmail()
    }

    fun describeCloudError(err: Throwable, fallback: String): String {
        val msg = err.localizedMessage.orEmpty()
        return if (msg.contains("PERMISSION_DENIED", ignoreCase = true) || msg.contains("permission", ignoreCase = true)) {
            "صلاحية المدير مرفوضة من الخادم. يرجى تسجيل الدخول بحساب الإدارة المعتمد (k781035439@gmail.com)."
        } else {
            msg.ifBlank { fallback }
        }
    }

    fun buildConfigFromBase(
        updated: com.example.data.local.AppSettingsEntity = settings,
        webUrl: String = cloudConfig?.menuWebUrl ?: DEFAULT_WEB_MENU_URL,
        offersOverride: String? = null,
        timeOffersOverride: String? = null
    ): CloudRestaurantConfig {
        val base = cloudConfig
        return CloudRestaurantConfig(
            restaurantName = updated.restaurantName.ifBlank { base?.restaurantName ?: "مطاعم دريم سيتي" },
            tagline = updated.tagline.ifBlank { base?.tagline ?: "طعم أصيل .. جودة عالية" },
            whatsappNumber = updated.whatsappNumber.ifBlank { base?.whatsappNumber.orEmpty() },
            deliveryFee = updated.defaultDeliveryFee.toLong(),
            deliveryOnly = updated.deliveryOnly,
            deliveryEnabled = updated.deliveryEnabled,
            customerAppEnabled = updated.customerAppEnabled,
            customerClosedMessage = updated.customerClosedMessage,
            staffAppEnabled = updated.staffAppEnabled,
            soundAlertsEnabled = updated.soundAlertsEnabled,
            menuWebUrl = webUrl.ifBlank { base?.menuWebUrl ?: DEFAULT_WEB_MENU_URL },
            offersJson = offersOverride ?: updated.offersJson.ifBlank { base?.offersJson.orEmpty() },
            timeOffersJson = timeOffersOverride ?: updated.timeOffersJson.ifBlank { base?.timeOffersJson.orEmpty() }
        )
    }

    LaunchedEffect(cloudRepo) {
        cloudRepo.observeConfig()
            .catch { error ->
                if (error is CancellationException && error.cause == null) throw error
                cloudError = describeCloudError(error, "تعذر قراءة إعدادات المطعم من السحابة.")
            }
            .collect { cfg ->
                if (cfg != null) {
                    cloudConfig = cfg
                    vm.syncConfigFromCloud(cfg)
                }
            }
    }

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
        var initialRequestsLoaded = false
        cloudRepo.observeAllStaffRequests()
            .catch { error ->
                if (error is CancellationException && error.cause == null) throw error
                val friendly = describeCloudError(error, "تعذر تحميل طلبات الإذن: تأكد من الدخول بحساب الإدارة المعتمد.")
                cloudError = friendly
                snackbarHostState.showSnackbar(friendly)
            }
            .collect { list ->
                cloudError = null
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
                val friendly = describeCloudError(error, "تعذر تحميل الطلبات السحابية.")
                cloudError = friendly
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
                        adminEmail = adminEmail,
                        cloudError = cloudError,
                        menuItemsCount = menuItems.size,
                        onSyncAllMenuToCloud = {
                            scope.launch {
                                val res = cloudRepo.batchUpsertCloudMenuItems(menuItems)
                                res.onSuccess { count ->
                                    cloudError = null
                                    snackbarHostState.showSnackbar("تمت مزامنة $count صنف أونلاين لتطبيق الزبون بنجاح")
                                }.onFailure { err ->
                                    val friendly = describeCloudError(err, "تعذر مزامنة أصناف المنيو")
                                    cloudError = friendly
                                    snackbarHostState.showSnackbar(friendly)
                                }
                            }
                        },
                        onSaveSettings = { updated, webUrl ->
                            vm.saveSettings(updated)
                            scope.launch {
                                val res = cloudRepo.saveConfig(buildConfigFromBase(updated, webUrl))
                                res.onSuccess {
                                    cloudError = null
                                    snackbarHostState.showSnackbar("تم نشر التغييرات أونلاين لكل التطبيقات فوراً")
                                }.onFailure { err ->
                                    val friendly = describeCloudError(err, "تعذر الحفظ السحابي")
                                    cloudError = friendly
                                    snackbarHostState.showSnackbar(friendly)
                                }
                            }
                        },
                        onUpdateStaffStatus = { uid, status, role ->
                            scope.launch {
                                val res = cloudRepo.adminUpdateStaffStatus(uid, status, role)
                                res.onSuccess {
                                    cloudError = null
                                    val req = accessRequests.firstOrNull { it.uid == uid }
                                    val effectiveRole = role ?: req?.role
                                    if (status == "approved" && effectiveRole == "driver" && req != null) {
                                        cloudRepo.upsertCloudDriver(req.staffName, req.phone)
                                    }
                                    snackbarHostState.showSnackbar("تم تحديث صلاحية الموظف فوراً أونلاين")
                                }.onFailure { err ->
                                    val friendly = describeCloudError(err, "تعذر تحديث الصلاحية")
                                    cloudError = friendly
                                    snackbarHostState.showSnackbar(friendly)
                                }
                            }
                        },
                        onDeleteStaffRequest = { uid ->
                            scope.launch {
                                cloudRepo.adminDeleteStaffRequest(uid)
                                    .onSuccess { snackbarHostState.showSnackbar("تم حذف سجل الموظف") }
                                    .onFailure { err ->
                                        snackbarHostState.showSnackbar(describeCloudError(err, "تعذر حذف سجل الموظف"))
                                    }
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
                        onAddItem = { name, price, category, desc, tags, popular, img, available ->
                            vm.addMenuItem(name, price, category, desc, tags, popular, img, available)
                            scope.launch {
                                val newItem = com.example.data.local.MenuItemEntity(
                                    name = name.trim(),
                                    price = price.coerceAtLeast(0),
                                    category = category.trim().ifBlank { "أخرى" },
                                    description = desc.trim(),
                                    tagsCsv = tags.trim(),
                                    isPopular = popular,
                                    imageUri = img,
                                    isAvailable = available
                                )
                                cloudRepo.upsertCloudMenuItem(newItem)
                                    .onSuccess { snackbarHostState.showSnackbar("تم نشر الصنف الجديد لتطبيق الزبون") }
                                    .onFailure { err ->
                                        snackbarHostState.showSnackbar(describeCloudError(err, "تم الحفظ محلياً فقط - تعذرت المزامنة"))
                                    }
                            }
                        },
                        onUpdateItem = { updatedItem ->
                            val previousName = menuItems.firstOrNull { it.id == updatedItem.id }?.name
                            vm.updateMenuItem(updatedItem)
                            scope.launch {
                                cloudRepo.upsertCloudMenuItem(updatedItem, previousName = previousName)
                                    .onSuccess { snackbarHostState.showSnackbar("تم تحديث الصنف أونلاين لتطبيق الزبون") }
                                    .onFailure { err ->
                                        snackbarHostState.showSnackbar(describeCloudError(err, "تعذر تحديث الصنف سحابياً"))
                                    }
                            }
                        },
                        onDeleteItem = { item ->
                            vm.deleteMenuItem(item)
                            scope.launch {
                                cloudRepo.deleteCloudMenuItem(item.name)
                                    .onSuccess { snackbarHostState.showSnackbar("تم حذف الصنف من السحابة") }
                                    .onFailure { err ->
                                        snackbarHostState.showSnackbar(describeCloudError(err, "تعذر حذف الصنف سحابياً"))
                                    }
                            }
                        },
                        onRenameCategory = { oldName, newName ->
                            vm.renameCategory(oldName, newName)
                            scope.launch {
                                val renamed = menuItems.filter { it.category == oldName }.map { it.copy(category = newName.trim()) }
                                cloudRepo.batchUpsertCloudMenuItems(renamed)
                                    .onSuccess { snackbarHostState.showSnackbar("تم تحديث اسم القسم أونلاين") }
                                    .onFailure { err ->
                                        snackbarHostState.showSnackbar(describeCloudError(err, "تعذرت مزامنة القسم"))
                                    }
                            }
                        },
                        onBulkAdjustPrices = { pct ->
                            vm.bulkAdjustPrices(pct)
                            scope.launch {
                                val factor = 1.0 + (pct / 100.0)
                                val adjusted = menuItems.map { item ->
                                    val newPrice = (kotlin.math.round(item.price * factor / 50.0) * 50.0).toInt().coerceAtLeast(0)
                                    item.copy(price = newPrice)
                                }
                                cloudRepo.batchUpsertCloudMenuItems(adjusted)
                                    .onSuccess { snackbarHostState.showSnackbar("تم نشر الأسعار الجديدة لكل التطبيقات") }
                                    .onFailure { err ->
                                        snackbarHostState.showSnackbar(describeCloudError(err, "تعذر نشر الأسعار سحابياً"))
                                    }
                            }
                        },
                        onSaveOffers = { newOffers ->
                            vm.saveOffers(newOffers)
                            val serialized = com.example.util.FormatAndJson.serializeOffers(newOffers)
                            scope.launch {
                                cloudRepo.saveConfig(buildConfigFromBase(offersOverride = serialized))
                                    .onSuccess { snackbarHostState.showSnackbar("تم نشر العروض أونلاين لتطبيق الزبون") }
                                    .onFailure { err ->
                                        snackbarHostState.showSnackbar(describeCloudError(err, "تعذر نشر العروض سحابياً"))
                                    }
                            }
                        },
                        onSaveTimeOffers = { newTimeOffers ->
                            vm.saveTimeOffers(newTimeOffers)
                            val serialized = com.example.util.FormatAndJson.serializeTimeOffers(newTimeOffers)
                            scope.launch {
                                cloudRepo.saveConfig(buildConfigFromBase(timeOffersOverride = serialized))
                                    .onSuccess { snackbarHostState.showSnackbar("تم نشر عروض الوقت أونلاين لتطبيق الزبون") }
                                    .onFailure { err ->
                                        snackbarHostState.showSnackbar(describeCloudError(err, "تعذر نشر عروض الوقت سحابياً"))
                                    }
                            }
                        },
                        onDeleteOrder = { oid ->
                            vm.deleteOrder(oid)
                            scope.launch {
                                cloudRepo.deleteCloudOrder(oid)
                                    .onSuccess { snackbarHostState.showSnackbar("تم حذف الطلب من السحابة") }
                                    .onFailure { err ->
                                        snackbarHostState.showSnackbar(describeCloudError(err, "تعذر حذف الطلب سحابياً"))
                                    }
                            }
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
                                cloudRepo.saveConfig(buildConfigFromBase(updated))
                                    .onSuccess {
                                        cloudError = null
                                        snackbarHostState.showSnackbar("تم حفظ ونشر الإعدادات أونلاين لكل التطبيقات")
                                    }
                                    .onFailure { err ->
                                        val friendly = describeCloudError(err, "تعذر نشر الإعدادات سحابياً")
                                        cloudError = friendly
                                        snackbarHostState.showSnackbar(friendly)
                                    }
                                if (updated.recoveryEmail.isNotBlank()) {
                                    cloudRepo.savePrivateRecoveryEmail(updated.recoveryEmail)
                                        .onFailure { err ->
                                            snackbarHostState.showSnackbar(describeCloudError(err, "تعذر حفظ بريد الاستعادة"))
                                        }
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
                                    snackbarHostState.showSnackbar(describeCloudError(err, "تعذر مزامنة السائق"))
                                }
                            }
                        },
                        onDeleteDriver = { drv ->
                            vm.deleteDriver(drv)
                            scope.launch {
                                cloudRepo.deleteCloudDriver(drv.name)
                                    .onSuccess { snackbarHostState.showSnackbar("تم حذف السائق من السحابة") }
                                    .onFailure { err ->
                                        snackbarHostState.showSnackbar(describeCloudError(err, "تعذر حذف السائق سحابياً"))
                                    }
                            }
                        }
                    )
                }
            }
        }
    }
}
