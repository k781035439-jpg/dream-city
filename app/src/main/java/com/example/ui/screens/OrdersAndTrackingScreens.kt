package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AppSettingsEntity
import com.example.data.local.DriverEntity
import com.example.data.local.OrderEntity
import com.example.data.local.OrderMessageEntity
import com.example.data.model.OrderStage
import com.example.ui.components.EmptyStateView
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.util.ExternalIntents
import com.example.util.FormatAndJson

@Composable
fun OrdersListScreen(
    orders: List<OrderEntity>,
    onOpenOrder: (String) -> Unit,
    onBrowseMenu: () -> Unit
) {
    var phoneQuery by remember { mutableStateOf("") }
    var searchFeedback by remember { mutableStateOf<String?>(null) }
    val filtered = remember(orders, phoneQuery) {
        val clean = FormatAndJson.normalizeDigits(phoneQuery).filter(Char::isDigit)
        if (clean.isEmpty()) orders
        else orders.filter {
            it.customerPhone.filter(Char::isDigit).contains(clean.takeLast(8)) ||
                it.tableNumber.contains(clean) ||
                it.orderNumber.toString().contains(clean)
        }
    }

    fun triggerTrack() {
        val clean = FormatAndJson.normalizeDigits(phoneQuery).filter(Char::isDigit)
        if (clean.isEmpty()) {
            searchFeedback = "أدخل رقم الجوال أو رقم الطلب أو رقم الطاولة أولاً"
            return
        }
        val matches = orders.filter {
            it.customerPhone.filter(Char::isDigit).contains(clean.takeLast(8)) ||
                it.tableNumber == clean ||
                it.orderNumber.toString() == clean ||
                it.orderNumber.toString().contains(clean)
        }
        when {
            matches.isEmpty() -> searchFeedback = "لم نجد طلباً بهذا الرقم، تأكد من الرقم وحاول مرة أخرى"
            matches.size == 1 -> {
                searchFeedback = null
                onOpenOrder(matches.first().id)
            }
            else -> searchFeedback = "تم العثور على ${matches.size} طلبات — اضغط على الطلب لمتابعته"
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item { SectionHeader(title = "طلباتي ومتابعة التوصيل") }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = phoneQuery,
                        onValueChange = { phoneQuery = it; searchFeedback = null },
                        placeholder = { Text("رقم الجوال أو الطلب أو الطاولة") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("track_number_input")
                    )
                    Button(
                        onClick = { triggerTrack() },
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .heightIn(min = 54.dp)
                            .testTag("track_order_button")
                    ) {
                        Text("متابعة")
                    }
                }
                if (searchFeedback != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = searchFeedback!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Rounded.Inventory2,
                    title = if (orders.isEmpty()) "ما عندك طلبات بعد" else "ما لقينا طلب بهالرقم",
                    subtitle = if (orders.isEmpty()) "أضف وجباتك إلى السلة وأرسل طلبك لتتابعه هنا لحظة بلحظة" else "تأكد من رقم الجوال أو امسح خانة البحث",
                    actionLabel = if (orders.isEmpty()) "تصفح المنيو" else null,
                    onAction = if (orders.isEmpty()) onBrowseMenu else null
                )
            }
        } else {
            items(filtered, key = { it.id }) { order ->
                val stage = OrderStage.fromKey(order.status)
                val lines = remember(order.itemsJson) { FormatAndJson.parseOrderItems(order.itemsJson) }
                Card(
                    onClick = { onOpenOrder(order.id) },
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("order_card_${order.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (order.type == "delivery") Icons.Rounded.DeliveryDining else Icons.Rounded.Restaurant,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (order.type == "delivery") "طلب توصيل #${order.orderNumber}" else "طاولة ${order.tableNumber} • #${order.orderNumber}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            StatusPill(stage = stage)
                        }

                        Text(
                            text = lines.joinToString("، ") { "${it.name} × ${it.quantity}" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${FormatAndJson.formatTime(order.createdAt)}${if (order.driverName.isNotBlank()) " • السائق: ${order.driverName}" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = FormatAndJson.formatPriceYr(order.subtotal + order.deliveryFee),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
fun OrderTrackingScreen(
    order: OrderEntity?,
    messages: List<OrderMessageEntity>,
    settings: AppSettingsEntity,
    drivers: List<DriverEntity>,
    onBack: () -> Unit,
    onSendMessage: (channel: String, text: String) -> Unit
) {
    BackHandler(onBack = onBack)

    if (order == null) {
        EmptyStateView(
            icon = Icons.Rounded.Inventory2,
            title = "الطلب غير موجود",
            subtitle = "قد يكون تم إغلاق أو حذف الطلب",
            actionLabel = "رجوع",
            onAction = onBack,
            modifier = Modifier.fillMaxSize()
        )
        return
    }

    val context = LocalContext.current
    val stage = OrderStage.fromKey(order.status)
    val lines = remember(order.itemsJson) { FormatAndJson.parseOrderItems(order.itemsJson) }
    val driverPhone = remember(drivers, order.driverName) {
        drivers.firstOrNull { it.name == order.driverName }?.phone.orEmpty()
    }
    val cashierMsgs = remember(messages) { messages.filter { it.channel == "cc" } }
    val driverMsgs = remember(messages) { messages.filter { it.channel == "cd" } }
    var cashierDraft by remember { mutableStateOf("") }
    var driverDraft by remember { mutableStateOf("") }

    val etaMinutes = remember(order.driverLat, order.driverLng, order.latitude, order.longitude) {
        if (order.driverLat != null && order.driverLng != null && order.latitude != null && order.longitude != null) {
            val km = FormatAndJson.haversineKm(order.driverLat, order.driverLng, order.latitude, order.longitude)
            FormatAndJson.estimateEtaMinutes(km)
        } else null
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("tracking_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                    Column {
                        Text(
                            text = "متابعة طلب #${order.orderNumber}",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "وقت الطلب ${FormatAndJson.formatTime(order.createdAt)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                StatusPill(stage = stage)
            }
        }

        // Progress Stepper
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    val steps = listOf("استلام الطلب", "التجهيز", "في الطريق", "تم التسليم")
                    val currentStep = when (stage) {
                        OrderStage.NEW -> 0
                        OrderStage.RECEIVED -> 1
                        OrderStage.PREPARING, OrderStage.READY -> 1
                        OrderStage.OUT -> 2
                        OrderStage.CLOSED -> 4
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        steps.forEachIndexed { idx, label ->
                            val done = idx < currentStep || stage == OrderStage.CLOSED
                            val active = idx == currentStep && stage != OrderStage.CLOSED
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                done -> StatusSuccess
                                                active -> StatusInfo
                                                else -> MaterialTheme.colorScheme.surfaceVariant
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (done) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    } else {
                                        Text(
                                            text = "${idx + 1}",
                                            color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (done || active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
        }

        // Delivery Route & Driver Card
        if (order.type == "delivery") {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("مسار التوصيل والسائق", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = when {
                                    etaMinutes != null -> "الوصول خلال ~$etaMinutes دقيقة"
                                    order.driverName.isNotBlank() -> "بانتظار مشاركة موقع السائق"
                                    else -> "بانتظار تعيين سائق"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        // Stylized Canvas Route Visualization
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFF10211B))
                                .padding(16.dp)
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val start = Offset(size.width * 0.14f, size.height * 0.52f)
                                val end = Offset(size.width * 0.86f, size.height * 0.52f)
                                val progress = when (stage) {
                                    OrderStage.NEW -> 0.08f
                                    OrderStage.RECEIVED -> 0.22f
                                    OrderStage.PREPARING, OrderStage.READY -> 0.35f
                                    OrderStage.OUT -> 0.72f
                                    OrderStage.CLOSED -> 1f
                                }
                                val driverPos = Offset(
                                    start.x + (end.x - start.x) * progress,
                                    size.height * 0.52f
                                )
                                drawLine(
                                    color = Color(0x55FFFFFF),
                                    start = start,
                                    end = end,
                                    strokeWidth = 6f,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f))
                                )
                                drawLine(
                                    color = StatusInfo,
                                    start = start,
                                    end = driverPos,
                                    strokeWidth = 8f
                                )
                                // Store pin
                                drawCircle(color = BrandOrange, radius = 14f, center = start)
                                drawCircle(color = Color.White, radius = 6f, center = start)
                                // Customer pin
                                drawCircle(color = StatusSuccess, radius = 14f, center = end)
                                drawCircle(color = Color.White, radius = 6f, center = end)
                                // Driver pin
                                drawCircle(color = Color(0xFFFFC04D), radius = 18f, center = driverPos)
                                drawCircle(color = Color(0xFF17110A), radius = 8f, center = driverPos)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.BottomCenter),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("المطعم", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFFD88A))
                                if (order.driverName.isNotBlank()) {
                                    Text(order.driverName, style = MaterialTheme.typography.labelSmall, color = Color.White)
                                }
                                Text("موقعك", style = MaterialTheme.typography.labelSmall, color = Color(0xFFA5D6A7))
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    ExternalIntents.openMapDirections(
                                        context,
                                        order.latitude ?: settings.storeLat,
                                        order.longitude ?: settings.storeLng,
                                        order.address
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("الخريطة")
                            }
                            if (driverPhone.isNotBlank()) {
                                Button(
                                    onClick = { ExternalIntents.dialPhone(context, driverPhone) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("اتصال بالسائق")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Order Summary Receipt
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("تفاصيل الفاتورة", style = MaterialTheme.typography.titleMedium)
                    if (order.invoiceNumber.isNotBlank()) {
                        Text(
                            text = "رقم الفاتورة: ${order.invoiceNumber}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    lines.forEach { it ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("• ${it.name} × ${it.quantity}", style = MaterialTheme.typography.bodyMedium)
                            Text(FormatAndJson.formatPriceYr(it.price * it.quantity), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    if (order.deliveryFee > 0) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("رسوم التوصيل", style = MaterialTheme.typography.bodyMedium)
                            Text(FormatAndJson.formatPriceYr(order.deliveryFee), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("الإجمالي", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = FormatAndJson.formatPriceYr(order.subtotal + order.deliveryFee),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Cashier Chat Channel (cc)
        item {
            ChatChannelCard(
                title = "محادثة المحاسب",
                messages = cashierMsgs,
                draft = cashierDraft,
                onDraftChange = { cashierDraft = it },
                placeholder = "اكتب رسالة للمحاسب…",
                onSend = {
                    if (cashierDraft.isNotBlank()) {
                        onSendMessage("cc", cashierDraft)
                        cashierDraft = ""
                    }
                }
            )
        }

        // Driver Chat Channel (cd)
        if (order.driverName.isNotBlank()) {
            item {
                ChatChannelCard(
                    title = "محادثة السائق (${order.driverName})",
                    messages = driverMsgs,
                    draft = driverDraft,
                    onDraftChange = { driverDraft = it },
                    placeholder = "اكتب رسالة للسائق…",
                    onSend = {
                        if (driverDraft.isNotBlank()) {
                            onSendMessage("cd", driverDraft)
                            driverDraft = ""
                        }
                    }
                )
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun ChatChannelCard(
    title: String,
    messages: List<OrderMessageEntity>,
    draft: String,
    onDraftChange: (String) -> Unit,
    placeholder: String,
    onSend: () -> Unit
) {
    val senderLabel = mapOf(
        "customer" to "أنت",
        "cashier" to "المحاسب",
        "driver" to "السائق",
        "system" to "•"
    )
    Card(
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            if (messages.isEmpty()) {
                Text(
                    text = "لا توجد رسائل بعد",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                messages.forEach { msg ->
                    val isMe = msg.sender == "customer"
                    Surface(
                        color = if (isMe) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = senderLabel[msg.sender] ?: msg.sender,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = FormatAndJson.formatTime(msg.createdAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(msg.text, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                listOf("وين وصل الطلب؟", "اتصل بي عند الوصول", "شكراً").forEach { quick ->
                    Surface(
                        onClick = { onDraftChange(quick) },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(quick, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = onDraftChange,
                    placeholder = { Text(placeholder) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = onSend,
                    enabled = draft.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.heightIn(min = 52.dp)
                ) {
                    Icon(Icons.Rounded.Send, contentDescription = "إرسال")
                }
            }
        }
    }
}
