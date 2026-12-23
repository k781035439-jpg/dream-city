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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.DreamCityViewModel
import com.example.ui.components.AtmosphereBackground
import com.example.ui.components.SplashScreenOverlay
import com.example.ui.screens.AppBlockedScreen
import com.example.ui.screens.CashierDeliveryScreen
import com.example.ui.screens.DriverScreen
import com.example.ui.screens.KitchenScreen
import com.example.ui.screens.StaffApprovalGateScreen
import com.example.ui.theme.DreamCityTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth

/**
 * Operations App ("عمليات دريم سيتي"):
 * Dedicated STRICTLY to Cashier, Drivers, and Kitchen.
 * ZERO access to Admin, Settings, Prices, Offers, or Reports.
 * Requires live Admin Approval before unlocking the employee's authorized role.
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
    val settings by vm.settings.collectAsStateWithLifecycle()
    val showSplash by vm.showSplash.collectAsStateWithLifecycle()

    val accessRequests by vm.accessRequests.collectAsStateWithLifecycle()
    val activeRequestId by vm.activeStaffRequestId.collectAsStateWithLifecycle()
    val activeRequest = remember(accessRequests, activeRequestId) {
        if (activeRequestId == 0L) null else accessRequests.firstOrNull { it.id == activeRequestId }
    }

    val orders by vm.orders.collectAsStateWithLifecycle()
    val allOrderMessages by vm.allOrderMessages.collectAsStateWithLifecycle()
    val kitchenMessages by vm.kitchenMessages.collectAsStateWithLifecycle()
    val drivers by vm.drivers.collectAsStateWithLifecycle()

    var cashierSubTab by remember { mutableStateOf("delivery") } // "delivery" or "kitchen"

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
                snackbarHost = { SnackbarHost(snackbarHostState) }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    when {
                        !settings.staffAppEnabled -> {
                            AppBlockedScreen(
                                title = "تطبيق العمليات موقوف مؤقتاً",
                                message = "قامت الإدارة بإيقاف تشغيل تطبيق الموظفين مؤقتاً. يرجى المراجعة مع المدير.",
                                isMaintenance = false
                            )
                        }

                        activeRequest == null || activeRequest.status != "approved" -> {
                            StaffApprovalGateScreen(
                                activeRequest = activeRequest,
                                onSubmitRequest = vm::submitStaffAccessRequest,
                                onResetRequest = vm::clearActiveStaffRequest
                            )
                        }

                        activeRequest.role == "driver" -> {
                            DriverScreen(
                                loggedInDriver = activeRequest.staffName,
                                drivers = drivers,
                                orders = orders,
                                allMessages = allOrderMessages,
                                onLogin = { _, _ -> true },
                                onLogout = vm::clearActiveStaffRequest,
                                onTestSound = vm::testAlertSound,
                                onBack = vm::clearActiveStaffRequest,
                                onReadLocation = { vm.readLastKnownLocation(context) },
                                onShareDriverLocation = vm::updateDriverLocation,
                                onAckOrder = vm::driverAckOrder,
                                onUpdateStage = vm::updateOrderStage,
                                onConfirmDelivery = vm::driverConfirmDelivery,
                                onSendMessage = { oid, ch, txt -> vm.sendOrderMessage(oid, "driver", ch, txt) }
                            )
                        }

                        activeRequest.role == "kitchen" -> {
                            KitchenScreen(
                                orders = orders,
                                kitchenMessages = kitchenMessages,
                                onBack = vm::clearActiveStaffRequest,
                                onLogout = vm::clearActiveStaffRequest,
                                onTestSound = vm::testAlertSound,
                                onUpdateStage = vm::updateOrderStage,
                                onClearClosed = vm::clearClosedOrders,
                                onReplyMessage = vm::replyKitchenMessage
                            )
                        }

                        else -> {
                            // Approved Cashier: Delivery Orders + Kitchen tab ONLY (zero Admin access)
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
                                            onBack = vm::clearActiveStaffRequest,
                                            onLogout = vm::clearActiveStaffRequest,
                                            onTestSound = vm::testAlertSound,
                                            onTransfer = vm::transferOrderToDriver,
                                            onUpdateStage = vm::updateOrderStage,
                                            onRecordReceipt = vm::recordCashierReceipt,
                                            onSendMessage = { oid, ch, txt -> vm.sendOrderMessage(oid, "cashier", ch, txt) }
                                        )
                                    } else {
                                        KitchenScreen(
                                            orders = orders,
                                            kitchenMessages = kitchenMessages,
                                            onBack = { cashierSubTab = "delivery" },
                                            onLogout = vm::clearActiveStaffRequest,
                                            onTestSound = vm::testAlertSound,
                                            onUpdateStage = vm::updateOrderStage,
                                            onClearClosed = vm::clearClosedOrders,
                                            onReplyMessage = vm::replyKitchenMessage
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            SplashScreenOverlay(
                restaurantName = settings.restaurantName,
                tagline = "تطبيق العمليات • المحاسب والسائق والمطبخ",
                visible = showSplash,
                isStaffMode = true,
                onDismiss = vm::dismissSplash
            )
        }
    }
}
