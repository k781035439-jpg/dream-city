package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.FiberNew
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.cloud.CloudDriver
import com.example.data.local.DriverEntity
import com.example.data.local.OrderEntity
import com.example.data.local.OrderMessageEntity
import com.example.data.model.OrderStage
import com.example.ui.components.CashierFleetLiveMap
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusPill
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.util.ExternalIntents
import com.example.util.FormatAndJson
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CashierDeliveryScreen(
    orders: List<OrderEntity>,
    allMessages: List<OrderMessageEntity>,
    drivers: List<DriverEntity>,
    cloudDrivers: List<CloudDriver> = emptyList(),
    storeLat: Double = 15.3694,
    storeLng: Double = 44.1910,
    onBack: () -> Unit,
    onLogout: () -> Unit,
    onTestSound: () -> Unit = {},
    onTransfer: (orderId: String, driver: String, invoice: String, fee: Int, onResult: (String?) -> Unit) -> Unit,
    onUpdateStage: (String, OrderStage) -> Unit,
    onRecordReceipt: (orderId: String, amount: Int, onResult: (String?) -> Unit) -> Unit,
    onSendMessage: (orderId: String, channel: String, text: String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var tab by remember { mutableStateOf("active") } // active, cash, all
    var flash by remember { mutableStateOf<String?>(null) }
    var selectedOrderId by remember { mutableStateOf<String?>(null) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    val deliveryOrders = remember(orders) { orders.filter { it.type == "delivery" } }
    val active = remember(deliveryOrders) { deliveryOrders.filter { it.status != OrderStage.CLOSED.key } }
    val pendingCash = remember(deliveryOrders) { deliveryOrders.filter { (it.driverCollected - it.cashierReceived) > 0 } }
    val shown = when (tab) {
        "cash" -> pendingCash
        "all" -> deliveryOrders
        else -> active
    }
    val totalCollected = remember(deliveryOrders) { deliveryOrders.sumOf { it.driverCollected } }
    val totalReceived = remember(deliveryOrders) { deliveryOrders.sumOf { it.cashierReceived } }
    val totalDue = (totalCollected - totalReceived).coerceAtLeast(0)
    val selectedOrder = remember(deliveryOrders, selectedOrderId) {
        deliveryOrders.firstOrNull { it.id == selectedOrderId }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("تسجيل الخروج؟") },
            text = { Text("إذا خرجت ستحتاج لتسجيل الدخول بحساب Google مرة أخرى.") },
            confirmButton = {
                TextButton(onClick = { showLogoutDialog = false; onLogout() }) {
                    Text("خروج", color = StatusDanger)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) { Text("إلغاء") }
            }
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "رجوع",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Text(
                        text = "لوحة المحاسب والتوصيل",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onTestSound) {
                        Icon(
                            Icons.Rounded.NotificationsActive,
                            contentDescription = "اختبار التنبيه",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = { showLogoutDialog = true }) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = "خروج",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }
        }

        if (flash != null) {
            item {
                Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(flash!!, modifier = Modifier.padding(12.dp), color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KpiMiniCard("النشطة", "${active.size}", StatusInfo, Modifier.weight(1f))
                    KpiMiniCard("جديدة", "${deliveryOrders.count { it.status == "new" }}", StatusDanger, Modifier.weight(1f))
                    KpiMiniCard("مسلمة", "${deliveryOrders.count { it.status == "closed" }}", StatusSuccess, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KpiMiniCard("سجله السائقون", FormatAndJson.formatPrice(totalCollected), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                    KpiMiniCard("استلمه المحاسب", FormatAndJson.formatPrice(totalReceived), StatusSuccess, Modifier.weight(1f))
                    KpiMiniCard("بعهدة السائقين", FormatAndJson.formatPrice(totalDue), BrandOrange, Modifier.weight(1f))
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = tab == "active",
                        onClick = { tab = "active" },
                        leadingIcon = { Icon(Icons.Rounded.DeliveryDining, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        label = { Text("النشطة (${active.size})") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
                item {
                    FilterChip(
                        selected = tab == "cash",
                        onClick = { tab = "cash" },
                        leadingIcon = { Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        label = { Text("عهدة (${pendingCash.size})") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
                item {
                    FilterChip(
                        selected = tab == "map",
                        onClick = { tab = "map" },
                        leadingIcon = { Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        label = { Text("الخريطة الحية") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
                item {
                    FilterChip(
                        selected = tab == "all",
                        onClick = { tab = "all" },
                        leadingIcon = { Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        label = { Text("الكل (${deliveryOrders.size})") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
        }

        if (tab == "map") {
            item {
                CashierFleetLiveMap(
                    activeOrders = active,
                    cloudDrivers = cloudDrivers,
                    storeLat = storeLat,
                    storeLng = storeLng,
                    onOpenOrderDetails = { selectedOrderId = it.id }
                )
            }
        } else if (shown.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Rounded.ReceiptLong,
                    title = "لا توجد طلبات في هذا القسم",
                    subtitle = "ستظهر طلبات التوصيل الجديدة هنا تلقائياً"
                )
            }
        } else {
            items(shown, key = { it.id }) { order ->
                val stage = OrderStage.fromKey(order.status)
                val lines = remember(order.itemsJson) { FormatAndJson.parseOrderItems(order.itemsJson) }
                val itemsCount = remember(lines) { lines.sumOf { it.quantity } }
                val due = (order.driverCollected - order.cashierReceived).coerceAtLeast(0)
                val msgCount = remember(allMessages, order.id) {
                    allMessages.count { it.orderId == order.id && (it.channel == "cc" || it.channel == "dc") }
                }
                val (stageIcon, stageAccent) = cashierStageIconAndColor(stage)

                Card(
                    onClick = { selectedOrderId = order.id },
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(
                        width = if (stage == OrderStage.NEW) 1.5.dp else 1.dp,
                        color = if (stage == OrderStage.NEW) stageAccent.copy(alpha = 0.65f)
                        else MaterialTheme.colorScheme.outlineVariant
                    ),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(stageAccent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = stageIcon,
                                    contentDescription = stage.labelAr,
                                    tint = stageAccent,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = order.customerName.ifBlank { "زبون توصيل" },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    StatusPill(stage = stage)
                                }
                                Text(
                                    text = "#${order.orderNumber} • ${FormatAndJson.formatTime(order.createdAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (order.address.isNotBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            text = order.address,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OrderMiniInfoChip(Icons.Rounded.ShoppingBag, "$itemsCount صنف", MaterialTheme.colorScheme.primary)
                            OrderMiniInfoChip(
                                Icons.Rounded.DeliveryDining,
                                if (order.transferred) order.driverName else "غير محوّل",
                                if (order.transferred) StatusSuccess else BrandOrange
                            )
                            if (due > 0) {
                                OrderMiniInfoChip(Icons.Rounded.Payments, FormatAndJson.formatPrice(due), StatusDanger)
                            }
                            if (msgCount > 0) {
                                OrderMiniInfoChip(Icons.Rounded.ChatBubbleOutline, "$msgCount", StatusInfo)
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = FormatAndJson.formatPriceYr(order.subtotal + order.deliveryFee),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { ExternalIntents.dialPhone(context, order.customerPhone) }) {
                                    Icon(Icons.Rounded.Phone, contentDescription = "اتصال بالزبون", tint = StatusSuccess)
                                }
                                IconButton(onClick = { ExternalIntents.openMapDirections(context, order.latitude, order.longitude, order.address) }) {
                                    Icon(Icons.Rounded.Map, contentDescription = "موقع الزبون", tint = StatusInfo)
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("فتح", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "فتح تفاصيل الطلب", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (selectedOrder != null) {
        CashierOrderDetailSheet(
            order = selectedOrder,
            allMessages = allMessages,
            drivers = drivers,
            onDismiss = { selectedOrderId = null },
            onTransfer = { drv, invoice, fee, onRes ->
                onTransfer(selectedOrder.id, drv, invoice, fee) { err ->
                    flash = err
                    onRes(err)
                }
            },
            onUpdateStage = { stage -> onUpdateStage(selectedOrder.id, stage) },
            onRecordReceipt = { amt, onRes ->
                onRecordReceipt(selectedOrder.id, amt) { err ->
                    flash = err
                    onRes(err)
                }
            },
            onSendMessage = { ch, txt -> onSendMessage(selectedOrder.id, ch, txt) }
        )
    }
}

private fun cashierStageIconAndColor(stage: OrderStage): Pair<ImageVector, Color> = when (stage) {
    OrderStage.NEW -> Icons.Rounded.FiberNew to StatusDanger
    OrderStage.RECEIVED -> Icons.Rounded.AssignmentTurnedIn to StatusInfo
    OrderStage.PREPARING -> Icons.Rounded.Restaurant to StatusWarning
    OrderStage.READY -> Icons.Rounded.CheckCircle to StatusSuccess
    OrderStage.OUT -> Icons.Rounded.DeliveryDining to BrandOrange
    OrderStage.CLOSED -> Icons.Rounded.TaskAlt to StatusSuccess
}

@Composable
private fun OrderMiniInfoChip(icon: ImageVector, label: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.13f),
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = color, maxLines = 1)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CashierOrderDetailSheet(
    order: OrderEntity,
    allMessages: List<OrderMessageEntity>,
    drivers: List<DriverEntity>,
    onDismiss: () -> Unit,
    onTransfer: (driver: String, invoice: String, fee: Int, onResult: (String?) -> Unit) -> Unit,
    onUpdateStage: (OrderStage) -> Unit,
    onRecordReceipt: (amount: Int, onResult: (String?) -> Unit) -> Unit,
    onSendMessage: (channel: String, text: String) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val stage = OrderStage.fromKey(order.status)
    val lines = remember(order.itemsJson) { FormatAndJson.parseOrderItems(order.itemsJson) }
    val due = (order.driverCollected - order.cashierReceived).coerceAtLeast(0)
    val ccMsgs = remember(allMessages, order.id) { allMessages.filter { it.orderId == order.id && it.channel == "cc" } }
    val dcMsgs = remember(allMessages, order.id) { allMessages.filter { it.orderId == order.id && it.channel == "dc" } }

    var chosenDriver by remember(order.id, order.driverName) { mutableStateOf(order.driverName) }
    var driverExpanded by remember(order.id) { mutableStateOf(false) }
    var invoice by remember(order.id, order.invoiceNumber) { mutableStateOf(order.invoiceNumber) }
    var feeText by remember(order.id, order.deliveryFee) { mutableStateOf(if (order.deliveryFee > 0) "${order.deliveryFee}" else "") }
    var receiptText by remember(order.id) { mutableStateOf("") }
    var chatTab by remember(order.id) { mutableStateOf("cc") }
    var customerMsg by remember(order.id) { mutableStateOf("") }
    var driverMsg by remember(order.id) { mutableStateOf("") }
    var sheetError by remember(order.id) { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                    Column {
                        Text(order.customerName.ifBlank { "زبون توصيل" }, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("طلب #${order.orderNumber} • ${FormatAndJson.formatTime(order.createdAt)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusPill(stage = stage)
                OrderMiniInfoChip(Icons.Rounded.Phone, order.customerPhone.ifBlank { "غير مسجل" }, StatusSuccess)
            }

            if (order.address.isNotBlank()) {
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text(order.address, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { ExternalIntents.dialPhone(context, order.customerPhone) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("اتصال")
                }
                OutlinedButton(
                    onClick = { ExternalIntents.openMapDirections(context, order.latitude, order.longitude, order.address) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("الموقع")
                }
            }

            if (sheetError != null) {
                Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(sheetError!!, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(10.dp), style = MaterialTheme.typography.bodySmall)
                }
            }

            // Items
            Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.ShoppingBag, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text("أصناف الطلب (${lines.sumOf { it.quantity }})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    lines.forEach {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("• ${it.name} × ${it.quantity}", style = MaterialTheme.typography.bodySmall)
                            Text(FormatAndJson.formatPriceYr(it.price * it.quantity), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("الإجمالي مع التوصيل", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(FormatAndJson.formatPriceYr(order.subtotal + order.deliveryFee), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Driver Assignment
            if (!order.transferred) {
                ExposedDropdownMenuBox(expanded = driverExpanded, onExpandedChange = { driverExpanded = it }) {
                    OutlinedTextField(
                        value = chosenDriver.ifBlank { if (drivers.isEmpty()) "لا يوجد سائقون مضافون" else "اختر السائق" },
                        onValueChange = {},
                        readOnly = true,
                        leadingIcon = { Icon(Icons.Rounded.DeliveryDining, contentDescription = null) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = driverExpanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = driverExpanded, onDismissRequest = { driverExpanded = false }) {
                        drivers.forEach { d ->
                            DropdownMenuItem(
                                text = { Text(if (d.phone.isNotBlank()) "${d.name} (${d.phone})" else d.name) },
                                onClick = { chosenDriver = d.name; driverExpanded = false }
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = invoice,
                        onValueChange = { invoice = it },
                        label = { Text("رقم الفاتورة") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = feeText,
                        onValueChange = { feeText = FormatAndJson.normalizeDigits(it).filter(Char::isDigit) },
                        label = { Text("رسوم التوصيل") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.9f)
                    )
                }
                Button(
                    onClick = {
                        onTransfer(chosenDriver, invoice, feeText.toIntOrNull() ?: 0) { err ->
                            sheetError = err
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)
                ) {
                    Icon(Icons.Rounded.DeliveryDining, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("اعتماد وتحويل للسائق")
                }
            } else {
                Surface(color = StatusSuccess.copy(alpha = 0.14f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StatusSuccess)
                        Text(
                            text = "محوّل إلى: ${order.driverName} • فاتورة #${order.invoiceNumber} • ${if (order.driverAck) "استلم الفاتورة" else "بانتظار الاستلام"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = StatusSuccess
                        )
                    }
                }
            }

            // Stage Buttons
            if (stage != OrderStage.CLOSED) {
                Text("تحديث حالة الطلب", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val nextStages = listOf(
                        Triple(OrderStage.RECEIVED, "استلام", Icons.Rounded.AssignmentTurnedIn),
                        Triple(OrderStage.PREPARING, "تحضير", Icons.Rounded.Restaurant),
                        Triple(OrderStage.OUT, "خرج للتوصيل", Icons.Rounded.DeliveryDining),
                        Triple(OrderStage.CLOSED, "تم التسليم", Icons.Rounded.TaskAlt)
                    )
                    items(nextStages) { (st, lbl, ic) ->
                        OutlinedButton(
                            onClick = { onUpdateStage(st) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(ic, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(lbl)
                        }
                    }
                }
            }

            // Cash Receipt
            if (due > 0) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                Text("المتبقي على السائق: ${FormatAndJson.formatPriceYr(due)}", color = BrandOrange, style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = receiptText,
                        onValueChange = { receiptText = FormatAndJson.normalizeDigits(it).filter(Char::isDigit) },
                        label = { Text("المبلغ المستلم الآن") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val amt = receiptText.toIntOrNull() ?: 0
                            onRecordReceipt(amt) { err ->
                                sheetError = err
                                if (err == null) receiptText = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess),
                        modifier = Modifier.heightIn(min = 50.dp)
                    ) {
                        Text("استلام")
                    }
                }
            }

            // Tabbed Chat
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = chatTab == "cc",
                    onClick = { chatTab = "cc" },
                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("الزبون (${ccMsgs.size})") },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
                FilterChip(
                    selected = chatTab == "dc",
                    onClick = { chatTab = "dc" },
                    leadingIcon = { Icon(Icons.Rounded.DeliveryDining, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("السائق (${dcMsgs.size})") },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
            if (chatTab == "cc") {
                StaffQuickChatBox(
                    title = "محادثة الزبون",
                    messages = ccMsgs,
                    draft = customerMsg,
                    onDraftChange = { customerMsg = it },
                    placeholder = "رسالة للزبون…",
                    onSend = {
                        onSendMessage("cc", customerMsg)
                        customerMsg = ""
                    }
                )
            } else {
                StaffQuickChatBox(
                    title = "محادثة السائق الداخلية",
                    messages = dcMsgs,
                    draft = driverMsg,
                    onDraftChange = { driverMsg = it },
                    placeholder = "رسالة للسائق…",
                    onSend = {
                        onSendMessage("dc", driverMsg)
                        driverMsg = ""
                    }
                )
            }
        }
    }
}

@Composable
fun DriverScreen(
    loggedInDriver: String?,
    drivers: List<DriverEntity>,
    orders: List<OrderEntity>,
    allMessages: List<OrderMessageEntity>,
    onLogin: (name: String, pin: String) -> Boolean,
    onLogout: () -> Unit,
    onTestSound: () -> Unit = {},
    onBack: () -> Unit,
    onReadLocation: () -> android.location.Location?,
    onShareDriverLocation: (orderId: String, lat: Double, lng: Double) -> Unit,
    onAckOrder: (orderId: String, driverName: String) -> Unit,
    onUpdateStage: (orderId: String, stage: OrderStage) -> Unit,
    onConfirmDelivery: (orderId: String, collected: Int) -> Unit,
    onSendMessage: (orderId: String, channel: String, text: String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    if (loggedInDriver == null) {
        var name by remember { mutableStateOf(drivers.firstOrNull()?.name.orEmpty()) }
        var pin by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }

        Column(modifier = Modifier.fillMaxSize().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع") }
                Text("دخول السائق", style = MaterialTheme.typography.titleLarge)
            }
            Spacer(modifier = Modifier.weight(0.3f))
            Card(
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("تسجيل دخول السائق", style = MaterialTheme.typography.headlineSmall)
                    if (drivers.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(drivers, key = { it.id }) { d ->
                                FilterChip(
                                    selected = name == d.name,
                                    onClick = { name = d.name; err = null },
                                    label = { Text(d.name) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it; err = null },
                        label = { Text("اسم السائق") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { pin = FormatAndJson.normalizeDigits(it); err = null },
                        label = { Text("الرقم السري") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (err != null) Text(err!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    Button(
                        onClick = { if (!onLogin(name, pin)) err = "الاسم أو الرقم السري غير صحيح" },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                    ) {
                        Text("دخول")
                    }
                }
            }
            Spacer(modifier = Modifier.weight(0.7f))
        }
        return
    }

    var pendingOrderIdForGps by remember { mutableStateOf<String?>(null) }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        val ok = res[Manifest.permission.ACCESS_FINE_LOCATION] == true || res[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        val oid = pendingOrderIdForGps
        if (ok && oid != null) {
            val loc = onReadLocation()
            if (loc != null) onShareDriverLocation(oid, loc.latitude, loc.longitude)
        }
        pendingOrderIdForGps = null
    }

    fun shareLocation(orderId: String) {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (fine || coarse) {
            val loc = onReadLocation()
            if (loc != null) onShareDriverLocation(orderId, loc.latitude, loc.longitude)
        } else {
            pendingOrderIdForGps = orderId
            permLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        }
    }

    val mine = remember(orders, loggedInDriver) {
        orders.filter { it.type == "delivery" && it.driverName == loggedInDriver && it.transferred }
    }
    val active = mine.filter { it.status != OrderStage.CLOSED.key }
    val collected = mine.sumOf { it.driverCollected }
    val handed = mine.sumOf { it.cashierReceived }
    val due = (collected - handed).coerceAtLeast(0)

    var liveShareEnabled by remember { mutableStateOf(false) }
    val activeIds = remember(active) { active.map { it.id } }

    LaunchedEffect(liveShareEnabled, activeIds) {
        if (!liveShareEnabled || activeIds.isEmpty()) return@LaunchedEffect
        while (true) {
            val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
            val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
            if (fine || coarse) {
                val loc = onReadLocation()
                if (loc != null) {
                    activeIds.forEach { oid ->
                        onShareDriverLocation(oid, loc.latitude, loc.longitude)
                    }
                }
            }
            delay(20_000L)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع") }
                    Text("السائق: $loggedInDriver", style = MaterialTheme.typography.titleLarge)
                }
                Row {
                    IconButton(onClick = onTestSound) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = "اختبار التنبيه", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = onLogout) { Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "خروج") }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KpiMiniCard("النشطة", "${active.size}", StatusInfo, Modifier.weight(1f))
                KpiMiniCard("المحصل", FormatAndJson.formatPrice(collected), StatusSuccess, Modifier.weight(1f))
                KpiMiniCard("بعهدتك", FormatAndJson.formatPrice(due), BrandOrange, Modifier.weight(1f))
            }
        }
        if (active.isNotEmpty()) {
            item {
                Surface(
                    color = if (liveShareEnabled) StatusSuccess.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (liveShareEnabled) "بث الموقع المباشر مفعّل" else "بث الموقع التلقائي متوقف",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (liveShareEnabled) StatusSuccess else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "يرسل موقعك للمحاسب والزبون تلقائياً كل 20 ثانية",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilterChip(
                            selected = liveShareEnabled,
                            onClick = {
                                if (!liveShareEnabled) {
                                    val firstId = active.firstOrNull()?.id
                                    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                                    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                                    if (!fine && !coarse && firstId != null) {
                                        pendingOrderIdForGps = firstId
                                        permLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                                    }
                                    liveShareEnabled = true
                                } else {
                                    liveShareEnabled = false
                                }
                            },
                            leadingIcon = { Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(if (liveShareEnabled) "إيقاف" else "تفعيل") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        }

        if (mine.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Rounded.DeliveryDining,
                    title = "لا توجد طلبات محولة لك",
                    subtitle = "عندما يقوم المحاسب بتحويل طلب لك سيظهر هنا مباشرة"
                )
            }
        } else {
            items(mine, key = { it.id }) { order ->
                val stage = OrderStage.fromKey(order.status)
                val closed = stage == OrderStage.CLOSED
                val lines = remember(order.itemsJson) { FormatAndJson.parseOrderItems(order.itemsJson) }
                val cdMsgs = remember(allMessages, order.id) { allMessages.filter { it.orderId == order.id && it.channel == "cd" } }
                val dcMsgs = remember(allMessages, order.id) { allMessages.filter { it.orderId == order.id && it.channel == "dc" } }
                var collectedText by remember(order.id) { mutableStateOf("${order.subtotal + order.deliveryFee}") }
                var custDraft by remember(order.id) { mutableStateOf("") }
                var cashDraft by remember(order.id) { mutableStateOf("") }

                Card(
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(order.customerName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            StatusPill(stage = stage)
                        }
                        Text("📍 ${order.address}", style = MaterialTheme.typography.bodyMedium)
                        Text("فاتورة #${order.invoiceNumber} • الإجمالي: ${FormatAndJson.formatPriceYr(order.subtotal + order.deliveryFee)}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        lines.forEach {
                            Text("• ${it.name} × ${it.quantity}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { ExternalIntents.openMapDirections(context, order.latitude, order.longitude, order.address) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("الاتجاهات")
                            }
                            OutlinedButton(
                                onClick = { ExternalIntents.dialPhone(context, order.customerPhone) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("اتصال")
                            }
                        }

                        if (!closed) {
                            Button(
                                onClick = { shareLocation(order.id) },
                                colors = ButtonDefaults.buttonColors(containerColor = StatusInfo),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (order.driverLat != null) "تحديث موقعي للزبون" else "مشاركة موقعي للزبون")
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (!order.driverAck) {
                                    OutlinedButton(
                                        onClick = { onAckOrder(order.id, loggedInDriver) },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) { Text("استلمت الفاتورة") }
                                }
                                if (stage != OrderStage.OUT) {
                                    Button(
                                        onClick = { onUpdateStage(order.id, OrderStage.OUT) },
                                        colors = ButtonDefaults.buttonColors(containerColor = StatusWarning, contentColor = Color(0xFF171104)),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) { Text("خرجت للتوصيل") }
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = collectedText,
                                    onValueChange = { collectedText = FormatAndJson.normalizeDigits(it).filter(Char::isDigit) },
                                    label = { Text("النقد المستلم (YR)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = { onConfirmDelivery(order.id, collectedText.toIntOrNull() ?: 0) },
                                    colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess),
                                    modifier = Modifier.heightIn(min = 50.dp)
                                ) {
                                    Text("تم التسليم")
                                }
                            }
                        } else {
                            Text(
                                text = "المحصل: ${FormatAndJson.formatPriceYr(order.driverCollected)} • استلم المحاسب: ${FormatAndJson.formatPriceYr(order.cashierReceived)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = StatusSuccess
                            )
                        }

                        StaffQuickChatBox(
                            title = "محادثة الزبون (${cdMsgs.size})",
                            messages = cdMsgs,
                            draft = custDraft,
                            onDraftChange = { custDraft = it },
                            placeholder = "رسالة للزبون…",
                            onSend = {
                                onSendMessage(order.id, "cd", custDraft)
                                custDraft = ""
                            }
                        )
                        StaffQuickChatBox(
                            title = "محادثة المحاسب (${dcMsgs.size})",
                            messages = dcMsgs,
                            draft = cashDraft,
                            onDraftChange = { cashDraft = it },
                            placeholder = "رسالة للمحاسب…",
                            onSend = {
                                onSendMessage(order.id, "dc", cashDraft)
                                cashDraft = ""
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StaffQuickChatBox(
    title: String,
    messages: List<OrderMessageEntity>,
    draft: String,
    onDraftChange: (String) -> Unit,
    placeholder: String,
    onSend: () -> Unit
) {
    val labelMap = mapOf("customer" to "الزبون", "cashier" to "المحاسب", "driver" to "السائق", "system" to "•")
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            if (messages.isEmpty()) {
                Text(
                    text = "لا توجد رسائل بعد",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                messages.takeLast(12).forEach { m ->
                    val isCustomer = m.sender == "customer"
                    val isDriver = m.sender == "driver"
                    val bubbleBg = when {
                        isCustomer -> MaterialTheme.colorScheme.surface
                        isDriver -> StatusInfo.copy(alpha = 0.14f)
                        else -> MaterialTheme.colorScheme.primaryContainer
                    }
                    val badgeColor = when {
                        isCustomer -> BrandOrange
                        isDriver -> StatusInfo
                        else -> MaterialTheme.colorScheme.primary
                    }
                    Surface(
                        color = bubbleBg,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.6.dp, badgeColor.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val roleLbl = labelMap[m.sender] ?: m.sender
                                val displaySender = when {
                                    m.sender == "system" -> "•"
                                    m.senderName.isNotBlank() -> "${m.senderName} ($roleLbl)"
                                    else -> roleLbl
                                }
                                Text(
                                    text = displaySender,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeColor
                                )
                                Text(
                                    text = FormatAndJson.formatTime(m.createdAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = m.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(listOf("تم استلام الطلب", "جاري التحضير", "أنا في الطريق", "أنا عند الباب", "شكراً لك")) { quick ->
                    FilterChip(
                        selected = false,
                        onClick = { onDraftChange(quick) },
                        label = { Text(quick, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = onDraftChange,
                    placeholder = { Text(placeholder) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onSend,
                    enabled = draft.isNotBlank()
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "إرسال", tint = if (draft.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
