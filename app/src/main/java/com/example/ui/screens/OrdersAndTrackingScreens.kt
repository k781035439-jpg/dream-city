package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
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
import com.example.ui.components.OrderTrackingLiveMap
import com.example.ui.components.StatusPill
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandEmeraldSoft
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.BrandOrangeSoft
import com.example.ui.theme.StatusSuccess
import com.example.util.ExternalIntents
import com.example.util.FormatAndJson

@Composable
fun OrdersListScreen(
    orders: List<OrderEntity>,
    onOpenOrder: (String) -> Unit,
    onBrowseMenu: () -> Unit,
    onReorder: ((OrderEntity) -> Unit)? = null
) {
    var selectedSegment by remember { mutableStateOf("active") }
    var phoneQuery by remember { mutableStateOf("") }
    var searchFeedback by remember { mutableStateOf<String?>(null) }

    val activeOrders = remember(orders) { orders.filter { OrderStage.fromKey(it.status) != OrderStage.CLOSED } }
    val pastOrders = remember(orders) { orders.filter { OrderStage.fromKey(it.status) == OrderStage.CLOSED } }

    val segmented = if (selectedSegment == "active") activeOrders else pastOrders
    val filtered = remember(segmented, phoneQuery) {
        val clean = FormatAndJson.normalizeDigits(phoneQuery).filter(Char::isDigit)
        if (clean.isEmpty()) segmented
        else segmented.filter {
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
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        item {
            Text(
                text = "طلباتي",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Sleek Active / Past Pill Toggle Tabs
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp)
                ) {
                    val activeSel = selectedSegment == "active"
                    Surface(
                        onClick = { selectedSegment = "active" },
                        color = if (activeSel) BrandEmerald else Color.Transparent,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("orders_tab_active")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                            Text(
                                text = "الحالية (${activeOrders.size})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (activeSel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    val pastSel = selectedSegment == "past"
                    Surface(
                        onClick = { selectedSegment = "past" },
                        color = if (pastSel) BrandEmerald else Color.Transparent,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("orders_tab_past")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                            Text(
                                text = "السابقة (${pastOrders.size})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (pastSel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Quick Search Bar
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = phoneQuery,
                        onValueChange = { phoneQuery = it; searchFeedback = null },
                        placeholder = { Text("ابحث برقم الجوال أو الطلب") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = BrandEmerald) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = RoundedCornerShape(50),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BrandEmerald,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("track_number_input")
                    )
                    Button(
                        onClick = { triggerTrack() },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandEmerald),
                        modifier = Modifier
                            .heightIn(min = 52.dp)
                            .testTag("track_order_button")
                    ) {
                        Text("متابعة", fontWeight = FontWeight.Bold)
                    }
                }
                if (searchFeedback != null) {
                    Surface(
                        color = BrandEmeraldSoft,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = searchFeedback!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = BrandEmerald,
                            fontWeight = FontWeight.SemiBold,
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
                    title = if (selectedSegment == "active") "لا توجد طلبات حالية" else "لا توجد طلبات سابقة",
                    subtitle = if (selectedSegment == "active") "أضف وجباتك إلى السلة وأرسل طلبك لتتابعه هنا لحظة بلحظة" else "ستظهر طلباتك المكتملة هنا لسهولة إعادة الطلب",
                    actionLabel = "تصفح المنيو",
                    onAction = onBrowseMenu
                )
            }
        } else {
            items(filtered, key = { it.id }) { order ->
                val stage = OrderStage.fromKey(order.status)
                val isClosed = stage == OrderStage.CLOSED
                val lines = remember(order.itemsJson) { FormatAndJson.parseOrderItems(order.itemsJson) }
                val stepIndex = when (stage) {
                    OrderStage.NEW -> 0
                    OrderStage.RECEIVED -> 1
                    OrderStage.PREPARING, OrderStage.READY -> 1
                    OrderStage.OUT -> 2
                    OrderStage.CLOSED -> 3
                }

                Card(
                    onClick = { onOpenOrder(order.id) },
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("order_card_${order.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (order.type == "delivery") BrandOrangeSoft else BrandEmeraldSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (order.type == "delivery") Icons.Rounded.DeliveryDining else Icons.Rounded.Restaurant,
                                        contentDescription = null,
                                        tint = if (order.type == "delivery") BrandOrange else BrandEmerald,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = if (order.type == "delivery") "طلب توصيل #${order.orderNumber}" else "طاولة ${order.tableNumber} • #${order.orderNumber}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Black
                                    )
                                    Text(
                                        text = FormatAndJson.formatTime(order.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            StatusPill(stage = stage)
                        }

                        // Compact 4-step emerald/orange progress bar on active orders
                        if (!isClosed) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val stepLabels = listOf("استلام", "تجهيز", "في الطريق", "تم التسليم")
                                stepLabels.forEachIndexed { idx, lbl ->
                                    val done = idx < stepIndex
                                    val active = idx == stepIndex
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(5.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(
                                                    when {
                                                        done -> BrandEmerald
                                                        active -> BrandOrange
                                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                                    }
                                                )
                                        )
                                        Text(
                                            text = lbl,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (active || done) FontWeight.Bold else FontWeight.Normal,
                                            color = when {
                                                done -> BrandEmerald
                                                active -> BrandOrange
                                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = lines.joinToString("، ") { "${it.name} × ${it.quantity}" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = FormatAndJson.formatPriceYr(order.subtotal + order.deliveryFee),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = BrandEmerald
                            )
                            if (isClosed && onReorder != null) {
                                Button(
                                    onClick = { onReorder(order) },
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandEmerald),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("إعادة الطلب", fontWeight = FontWeight.Bold)
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { onOpenOrder(order.id) },
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, BrandEmerald),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ChatBubbleOutline,
                                        contentDescription = null,
                                        tint = BrandEmerald,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("مراسلة ومتابعة", color = BrandEmerald, fontWeight = FontWeight.Bold)
                                }
                            }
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
                                                done -> BrandEmerald
                                                active -> BrandOrange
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

                        OrderTrackingLiveMap(
                            order = order,
                            storeLat = settings.storeLat ?: 15.3694,
                            storeLng = settings.storeLng ?: 44.1910,
                            etaMinutes = etaMinutes,
                            height = 270.dp
                        )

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
                                val roleLbl = senderLabel[msg.sender] ?: msg.sender
                                val displaySender = when {
                                    msg.sender == "customer" -> "أنت"
                                    msg.sender == "system" -> "•"
                                    msg.senderName.isNotBlank() -> "${msg.senderName} ($roleLbl)"
                                    else -> roleLbl
                                }
                                Text(
                                    text = displaySender,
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
