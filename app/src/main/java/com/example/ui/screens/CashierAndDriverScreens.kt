package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Send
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.DriverEntity
import com.example.data.local.OrderEntity
import com.example.data.local.OrderMessageEntity
import com.example.data.model.OrderStage
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusPill
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.util.ExternalIntents
import com.example.util.FormatAndJson

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CashierDeliveryScreen(
    orders: List<OrderEntity>,
    allMessages: List<OrderMessageEntity>,
    drivers: List<DriverEntity>,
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع") }
                    Text("لوحة المحاسب والتوصيل", style = MaterialTheme.typography.titleLarge)
                }
                Row {
                    IconButton(onClick = onTestSound) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = "اختبار التنبيه", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = onLogout) { Icon(Icons.Rounded.Logout, contentDescription = "خروج") }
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
                        label = { Text("النشطة (${active.size})") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
                item {
                    FilterChip(
                        selected = tab == "cash",
                        onClick = { tab = "cash" },
                        label = { Text("عهدة تحتاج استلام (${pendingCash.size})") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
                item {
                    FilterChip(
                        selected = tab == "all",
                        onClick = { tab = "all" },
                        label = { Text("كل الطلبات (${deliveryOrders.size})") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
        }

        if (shown.isEmpty()) {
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
                val due = (order.driverCollected - order.cashierReceived).coerceAtLeast(0)
                val ccMsgs = remember(allMessages, order.id) { allMessages.filter { it.orderId == order.id && it.channel == "cc" } }
                val dcMsgs = remember(allMessages, order.id) { allMessages.filter { it.orderId == order.id && it.channel == "dc" } }

                var chosenDriver by remember(order.id, order.driverName) { mutableStateOf(order.driverName) }
                var driverExpanded by remember(order.id) { mutableStateOf(false) }
                var invoice by remember(order.id, order.invoiceNumber) { mutableStateOf(order.invoiceNumber) }
                var feeText by remember(order.id, order.deliveryFee) { mutableStateOf(if (order.deliveryFee > 0) "${order.deliveryFee}" else "") }
                var receiptText by remember(order.id) { mutableStateOf("") }
                var customerMsg by remember(order.id) { mutableStateOf("") }
                var driverMsg by remember(order.id) { mutableStateOf("") }

                Card(
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(order.customerName.ifBlank { "زبون توصيل" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("#${order.orderNumber} • ${FormatAndJson.formatTime(order.createdAt)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusPill(stage = stage)
                        }

                        Text("📍 ${order.address}", style = MaterialTheme.typography.bodyMedium)
                        Text("الجوال: ${order.customerPhone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                        lines.forEach {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("• ${it.name} × ${it.quantity}", style = MaterialTheme.typography.bodySmall)
                                Text(FormatAndJson.formatPriceYr(it.price * it.quantity), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("الإجمالي مع التوصيل", style = MaterialTheme.typography.titleSmall)
                            Text(FormatAndJson.formatPriceYr(order.subtotal + order.deliveryFee), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        }

                        if (!order.transferred) {
                            ExposedDropdownMenuBox(expanded = driverExpanded, onExpandedChange = { driverExpanded = it }) {
                                OutlinedTextField(
                                    value = chosenDriver.ifBlank { "اختر السائق" },
                                    onValueChange = {},
                                    readOnly = true,
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = driverExpanded) },
                                    modifier = Modifier
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                        .fillMaxWidth()
                                )
                                ExposedDropdownMenu(expanded = driverExpanded, onDismissRequest = { driverExpanded = false }) {
                                    drivers.forEach { d ->
                                        DropdownMenuItem(text = { Text(d.name) }, onClick = { chosenDriver = d.name; driverExpanded = false })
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
                                    onTransfer(order.id, chosenDriver, invoice, feeText.toIntOrNull() ?: 0) { err ->
                                        flash = err
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                            ) {
                                Text("اعتماد وتحويل للسائق")
                            }
                        } else {
                            Surface(color = StatusSuccess.copy(alpha = 0.14f), shape = RoundedCornerShape(12.dp)) {
                                Text(
                                    text = "محوّل إلى: ${order.driverName} • فاتورة #${order.invoiceNumber} • ${if (order.driverAck) "استلم الفاتورة" else "بانتظار استلام السائق"}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = StatusSuccess,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        if (stage != OrderStage.CLOSED) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                val nextStages = listOf(
                                    OrderStage.RECEIVED to "استلام",
                                    OrderStage.PREPARING to "تحضير",
                                    OrderStage.OUT to "خرج للتوصيل",
                                    OrderStage.CLOSED to "تم التسليم"
                                )
                                items(nextStages) { (st, lbl) ->
                                    OutlinedButton(
                                        onClick = { onUpdateStage(order.id, st) },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text(lbl)
                                    }
                                }
                            }
                        }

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
                                        onRecordReceipt(order.id, amt) { err ->
                                            flash = err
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

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { ExternalIntents.dialPhone(context, order.customerPhone) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("اتصال")
                            }
                            OutlinedButton(
                                onClick = { ExternalIntents.openMapDirections(context, order.latitude, order.longitude, order.address) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("الموقع")
                            }
                        }

                        // Customer Chat
                        StaffQuickChatBox(
                            title = "محادثة الزبون (${ccMsgs.size})",
                            messages = ccMsgs,
                            draft = customerMsg,
                            onDraftChange = { customerMsg = it },
                            placeholder = "رسالة للزبون…",
                            onSend = {
                                onSendMessage(order.id, "cc", customerMsg)
                                customerMsg = ""
                            }
                        )

                        // Driver Internal Chat
                        StaffQuickChatBox(
                            title = "محادثة السائق الداخلية (${dcMsgs.size})",
                            messages = dcMsgs,
                            draft = driverMsg,
                            onDraftChange = { driverMsg = it },
                            placeholder = "رسالة للسائق…",
                            onSend = {
                                onSendMessage(order.id, "dc", driverMsg)
                                driverMsg = ""
                            }
                        )
                    }
                }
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
                    IconButton(onClick = onLogout) { Icon(Icons.Rounded.Logout, contentDescription = "خروج") }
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
                                        colors = ButtonDefaults.buttonColors(containerColor = StatusWarning, contentColor = Color.Black),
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
            messages.takeLast(4).forEach { m ->
                Text(
                    text = "${labelMap[m.sender] ?: m.sender}: ${m.text}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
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
                    Icon(Icons.Rounded.Send, contentDescription = "إرسال", tint = if (draft.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
