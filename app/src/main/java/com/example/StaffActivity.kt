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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.cloud.CloudRestaurantConfig
import com.example.data.cloud.CloudStaffRequest
import com.example.data.cloud.CloudSyncRepository
import com.example.data.cloud.FirebaseInitHelper
import com.example.data.cloud.localStageKeyToCloud
import com.example.data.cloud.stableCloudLongId
import com.example.ui.DreamCityViewModel
import com.example.ui.components.AtmosphereBackground
import com.example.ui.components.SplashScreenOverlay
import com.example.ui.screens.AppBlockedScreen
import com.example.ui.screens.CashierDeliveryScreen
import com.example.ui.screens.CloudAuthScreen
import com.example.ui.screens.DriverScreen
import com.example.ui.screens.KitchenScreen
import com.example.ui.screens.StaffApprovalGateScreen
import com.example.ui.screens.refreshFirebaseUserToken
import com.example.ui.screens.signOutGoogleAccount
import com.example.ui.theme.DreamCityTheme
import com.example.util.AlertNotifier
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

/**
 * Operations App ("عمليات دريم سيتي"):
 * Dedicated STRICTLY to Cashier, Drivers, and Kitchen.
 * Requires verified Google Sign-In AND live online Admin Approval in Firestore.
 * ZERO access to Admin, Settings, Prices, Offers, or Reports.
 */
class StaffActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DreamCityOperationsApp()
        }
    }
}

@Composable
fun DreamCityOperationsApp(vm: DreamCityViewModel = viewModel()) {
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
                    appTitle = "عمليات دريم سيتي",
                    subtitle = "سجّل الدخول بحساب Google الموثّق لطلب إذن الدخول من الإدارة واستقبال الطلبات أونلاين.",
                    onAuthSuccess = { currentUser = Firebase.auth.currentUser }
                )
            } else {
                val uid = currentUser!!.uid
                key(uid) {
                    StaffSignedInContent(vm = vm, onSignedOut = { currentUser = null })
                }
            }

            SplashScreenOverlay(
                restaurantName = "مطاعم دريم سيتي",
                tagline = "تطبيق العمليات • المحاسب والسائق والمطبخ",
                visible = showSplash,
                isStaffMode = true,
                onDismiss = vm::dismissSplash
            )
        }
    }
}

@Composable
private fun StaffSignedInContent(
    vm: DreamCityViewModel,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val cloudRepo = remember(context) { CloudSyncRepository(context) }

    var cloudConfig by remember { mutableStateOf<CloudRestaurantConfig?>(null) }
    var myRequest by remember { mutableStateOf<CloudStaffRequest?>(null) }
    var lastStatus by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(cloudRepo) {
        refreshFirebaseUserToken()
    }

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

    LaunchedEffect(cloudRepo) {
        var initialReqLoaded = false
        cloudRepo.observeMyStaffRequest()
            .catch { error ->
                if (error is CancellationException && error.cause == null) throw error
            }
            .collect { req ->
                val newStatus = req?.status
                if (initialReqLoaded && lastStatus != newStatus && newStatus != null) {
                    val msg = when (newStatus) {
                        "approved" -> "تمت موافقة الإدارة! مرحباً بك."
                        "revoked" -> "تم إيقاف صلاحيتك من الإدارة."
                        "rejected" -> "تم رفض طلب الدخول من الإدارة."
                        else -> "تم تحديث حالة طلبك."
                    }
                    AlertNotifier.postNotification(
                        context = context,
                        notificationId = 8100,
                        title = "تحديث إذن الدخول",
                        body = msg,
                        openStaffApp = true,
                        soundEnabled = true
                    )
                    snackbarHostState.showSnackbar(msg)
                }
                initialReqLoaded = true
                lastStatus = newStatus
                myRequest = req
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

    val isApproved = myRequest?.status == "approved"
    var confirmedCloudOrderIds by remember { mutableStateOf<List<String>>(emptyList()) }
    LaunchedEffect(cloudRepo, isApproved) {
        if (!isApproved) return@LaunchedEffect
        cloudRepo.observeAllOrders()
            .catch { error ->
                if (error is CancellationException && error.cause == null) throw error
            }
            .collect { cloudOrders ->
                confirmedCloudOrderIds = cloudOrders.mapNotNull { o ->
                    o.id.ifBlank { o.orderCode }.takeIf { it.isNotBlank() }
                }.sorted().take(25)
                vm.syncCloudOrders(
                    cloudOrders = cloudOrders,
                    notifyOnNew = true,
                    notifyOnStageChange = false,
                    openStaffApp = true
                )
            }
    }

    val orders by vm.orders.collectAsStateWithLifecycle()
    val allOrderMessages by vm.allOrderMessages.collectAsStateWithLifecycle()
    val kitchenMessages by vm.kitchenMessages.collectAsStateWithLifecycle()
    val drivers by vm.drivers.collectAsStateWithLifecycle()
    val cloudDrivers by vm.cloudDrivers.collectAsStateWithLifecycle()
    val localSettings by vm.settings.collectAsStateWithLifecycle()
    var cashierSubTab by remember { mutableStateOf("delivery") }

    LaunchedEffect(cloudRepo, isApproved, confirmedCloudOrderIds) {
        if (!isApproved || confirmedCloudOrderIds.isEmpty()) return@LaunchedEffect
        cloudRepo.observeOrderMessagesForOrders(confirmedCloudOrderIds)
            .catch { error ->
                if (error is CancellationException && error.cause == null) throw error
            }
            .collect { msgs ->
                vm.syncOrderMessagesFromCloud(
                    cloudMessages = msgs,
                    myUid = cloudRepo.currentUid(),
                    openStaffApp = true
                )
            }
    }

    LaunchedEffect(cloudRepo, isApproved) {
        if (!isApproved) return@LaunchedEffect
        cloudRepo.observeTableMessages(isStaffOrAdmin = true)
            .catch { error ->
                if (error is CancellationException && error.cause == null) throw error
            }
            .collect { msgs ->
                vm.syncTableMessagesFromCloud(
                    cloudMessages = msgs,
                    isStaffOrAdmin = true,
                    openStaffApp = true
                )
            }
    }

    LaunchedEffect(Unit) {
        vm.toastMessage.collect { snackbarHostState.showSnackbar(it) }
    }

    fun handleSignOut() {
        signOutGoogleAccount(credentialManager, scope, onComplete = onSignedOut)
    }

    val staffEnabled = cloudConfig?.staffAppEnabled ?: true

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = androidx.compose.material3.MaterialTheme.colorScheme.onBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when {
                !staffEnabled -> {
                    AppBlockedScreen(
                        title = "تطبيق العمليات موقوف مؤقتاً",
                        message = "قامت الإدارة بإيقاف تشغيل تطبيق الموظفين مؤقتاً. يرجى المراجعة مع المدير.",
                        isMaintenance = false
                    )
                }

                myRequest == null || myRequest?.status != "approved" -> {
                    StaffApprovalGateScreen(
                        verifiedEmail = cloudRepo.currentEmail(),
                        activeRequest = myRequest,
                        onSubmitRequest = { name, role, phone, isResubmit ->
                            scope.launch {
                                val res = cloudRepo.submitOrResubmitStaffRequest(
                                    staffName = name,
                                    phone = phone,
                                    role = role,
                                    isResubmitFromRejected = isResubmit
                                )
                                res.onSuccess {
                                    snackbarHostState.showSnackbar("تم إرسال طلب إذن الدخول للإدارة أونلاين")
                                }.onFailure { err ->
                                    snackbarHostState.showSnackbar(err.localizedMessage ?: "تعذر إرسال الطلب")
                                }
                            }
                        },
                        onSignOut = ::handleSignOut
                    )
                }

                myRequest?.role == "driver" -> {
                    DriverScreen(
                        loggedInDriver = myRequest!!.staffName,
                        drivers = drivers,
                        orders = orders,
                        allMessages = allOrderMessages,
                        onLogin = { _, _ -> true },
                        onLogout = ::handleSignOut,
                        onTestSound = vm::testAlertSound,
                        onBack = { (context as? StaffActivity)?.finish() },
                        onReadLocation = { vm.readLastKnownLocation(context) },
                        onShareDriverLocation = { oid, lat, lng ->
                            vm.updateDriverLocation(oid, lat, lng)
                            scope.launch {
                                cloudRepo.updateCloudDriverLocation(
                                    orderId = oid,
                                    driverName = myRequest?.staffName,
                                    lat = lat,
                                    lng = lng
                                )
                            }
                        },
                        onAckOrder = { oid, drv ->
                            vm.driverAckOrder(oid, drv)
                        },
                        onUpdateStage = { oid, stage ->
                            vm.updateOrderStage(oid, stage)
                            scope.launch {
                                cloudRepo.updateCloudOrderStage(
                                    orderId = oid,
                                    newStage = localStageKeyToCloud(stage.key),
                                    driverUid = cloudRepo.currentUid(),
                                    driverName = myRequest!!.staffName
                                ).onFailure { err ->
                                    snackbarHostState.showSnackbar(err.localizedMessage ?: "تعذر تحديث حالة الطلب أونلاين")
                                }
                            }
                        },
                        onConfirmDelivery = { oid, collected ->
                            vm.driverConfirmDelivery(oid, collected)
                            scope.launch {
                                cloudRepo.updateCloudOrderStage(
                                    orderId = oid,
                                    newStage = "delivered",
                                    driverUid = cloudRepo.currentUid(),
                                    driverName = myRequest!!.staffName
                                ).onFailure { err ->
                                    snackbarHostState.showSnackbar(err.localizedMessage ?: "تعذر تأكيد التسليم أونلاين")
                                }
                            }
                        },
                        onSendMessage = { oid, ch, txt ->
                            val docId = cloudRepo.newMessageDocId("d")
                            val driverName = myRequest?.staffName.orEmpty().trim().ifBlank { "السائق" }
                            vm.sendOrderMessage(oid, "driver", ch, txt, stableCloudLongId(docId), driverName)
                            scope.launch {
                                cloudRepo.sendCloudOrderMessage(oid, "driver", ch, txt, docId, driverName)
                                    .onFailure { err ->
                                        snackbarHostState.showSnackbar(err.localizedMessage ?: "تعذر إرسال الرسالة أونلاين")
                                    }
                            }
                        }
                    )
                }

                myRequest?.role == "kitchen" -> {
                    KitchenScreen(
                        orders = orders,
                        kitchenMessages = kitchenMessages,
                        onBack = { (context as? StaffActivity)?.finish() },
                        onLogout = ::handleSignOut,
                        onTestSound = vm::testAlertSound,
                        onUpdateStage = { oid, stage ->
                            vm.updateOrderStage(oid, stage)
                            scope.launch {
                                cloudRepo.updateCloudOrderStage(oid, localStageKeyToCloud(stage.key))
                                    .onFailure { err ->
                                        snackbarHostState.showSnackbar(err.localizedMessage ?: "تعذر تحديث حالة الطلب أونلاين")
                                    }
                            }
                        },
                        onClearClosed = vm::clearClosedOrders,
                        onReplyMessage = { msg, reply ->
                            val replier = myRequest?.staffName.orEmpty().trim().ifBlank { "المطبخ" }
                            vm.replyKitchenMessage(msg, reply, replier)
                            scope.launch {
                                vm.resolveTableMsgDocId(msg.id)?.let { docId ->
                                    cloudRepo.replyCloudTableMessage(
                                        msgDocId = docId,
                                        reply = reply,
                                        repliedBy = replier
                                    )
                                }
                            }
                        }
                    )
                }

                else -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = cashierSubTab == "delivery",
                                onClick = { cashierSubTab = "delivery" },
                                label = { Text("طلبات التوصيل") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                            FilterChip(
                                selected = cashierSubTab == "kitchen",
                                onClick = { cashierSubTab = "kitchen" },
                                label = { Text("الطاولات والمطبخ") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            if (cashierSubTab == "delivery") {
                                CashierDeliveryScreen(
                                    orders = orders,
                                    allMessages = allOrderMessages,
                                    drivers = drivers,
                                    cloudDrivers = cloudDrivers,
                                    storeLat = localSettings.storeLat ?: 15.3694,
                                    storeLng = localSettings.storeLng ?: 44.1910,
                                    onBack = { (context as? StaffActivity)?.finish() },
                                    onLogout = ::handleSignOut,
                                    onTestSound = vm::testAlertSound,
                                    onTransfer = { oid, drv, invoice, fee, onRes ->
                                        val ord = orders.firstOrNull { it.id == oid }
                                        vm.transferOrderToDriver(oid, drv, invoice, fee) { err ->
                                            if (err == null) {
                                                scope.launch {
                                                    cloudRepo.updateCloudOrderStage(
                                                        orderId = oid,
                                                        newStage = "assigned",
                                                        driverName = drv,
                                                        deliveryFee = fee.toLong(),
                                                        total = ord?.let { (it.subtotal + fee).toLong() }
                                                    )
                                                }
                                            }
                                            onRes(err)
                                        }
                                    },
                                    onUpdateStage = { oid, stage ->
                                        vm.updateOrderStage(oid, stage)
                                        scope.launch { cloudRepo.updateCloudOrderStage(oid, localStageKeyToCloud(stage.key)) }
                                    },
                                    onRecordReceipt = vm::recordCashierReceipt,
                                    onSendMessage = { oid, ch, txt ->
                                        val docId = cloudRepo.newMessageDocId("k")
                                        val cashierName = myRequest?.staffName.orEmpty().trim().ifBlank { "المحاسب" }
                                        vm.sendOrderMessage(oid, "cashier", ch, txt, stableCloudLongId(docId), cashierName)
                                        scope.launch {
                                            cloudRepo.sendCloudOrderMessage(oid, "cashier", ch, txt, docId, cashierName)
                                        }
                                    }
                                )
                            } else {
                                KitchenScreen(
                                    orders = orders,
                                    kitchenMessages = kitchenMessages,
                                    onBack = { cashierSubTab = "delivery" },
                                    onLogout = ::handleSignOut,
                                    onTestSound = vm::testAlertSound,
                                    onUpdateStage = { oid, stage ->
                                        vm.updateOrderStage(oid, stage)
                                        scope.launch { cloudRepo.updateCloudOrderStage(oid, localStageKeyToCloud(stage.key)) }
                                    },
                                    onClearClosed = vm::clearClosedOrders,
                                    onReplyMessage = { msg, reply ->
                                        val replier = myRequest?.staffName.orEmpty().trim().ifBlank { "الكاشير" }
                                        vm.replyKitchenMessage(msg, reply, replier)
                                        scope.launch {
                                            vm.resolveTableMsgDocId(msg.id)?.let { docId ->
                                                cloudRepo.replyCloudTableMessage(
                                                    msgDocId = docId,
                                                    reply = reply,
                                                    repliedBy = replier
                                                )
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
