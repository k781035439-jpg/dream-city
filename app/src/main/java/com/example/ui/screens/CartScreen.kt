package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.TableRestaurant
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.AppSettingsEntity
import com.example.data.local.DriverEntity
import com.example.ui.CartDisplayLine
import com.example.ui.components.EmptyStateView
import com.example.ui.components.SectionHeader
import com.example.ui.theme.StatusSuccess
import com.example.util.ExternalIntents
import com.example.util.FormatAndJson
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartScreen(
    cartLines: List<CartDisplayLine>,
    subtotal: Int,
    settings: AppSettingsEntity,
    drivers: List<DriverEntity>,
    onUpdateQty: (menuItemId: Int, delta: Int) -> Unit,
    onReadLocation: () -> android.location.Location?,
    onBrowseMenu: () -> Unit,
    onSubmitOrder: (
        type: String,
        tableNumber: String,
        customerName: String,
        customerPhone: String,
        address: String,
        lat: Double?,
        lng: Double?,
        accuracy: Int,
        requestedDriver: String,
        onSuccess: (String, Boolean) -> Unit,
        onError: (String) -> Unit
    ) -> Unit,
    onOrderPlaced: (orderId: String) -> Unit
) {
    val context = LocalContext.current
    val deliveryBlocked = !settings.deliveryEnabled
    val bothUnavailable = deliveryBlocked && settings.deliveryOnly
    var mode by remember(settings.deliveryOnly, settings.deliveryEnabled) {
        mutableStateOf(if (deliveryBlocked && !settings.deliveryOnly) "table" else "delivery")
    }
    var tableNumber by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var selectedDriver by remember { mutableStateOf("") }
    var driverMenuExpanded by remember { mutableStateOf(false) }
    var lat by remember { mutableStateOf<Double?>(null) }
    var lng by remember { mutableStateOf<Double?>(null) }
    var accuracy by remember { mutableStateOf(0) }
    var locationStatus by remember { mutableStateOf("اضغط لتحديد موقعك حتى يصل السائق إليك بدقة (اختياري)") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            val loc = onReadLocation()
            if (loc != null) {
                lat = loc.latitude
                lng = loc.longitude
                accuracy = loc.accuracy.roundToInt()
                locationStatus = "✓ تم تحديد موقعك (دقة تقريبية ${accuracy}م)"
            } else {
                locationStatus = "لم يتم العثور على إشارة GPS حالياً، يمكنك إكمال الطلب بالعنوان المكتوب"
            }
        } else {
            locationStatus = "لم يتم منح إذن الموقع، يمكنك إكمال الطلب بالعنوان المكتوب"
        }
    }

    fun requestLocation() {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (fine || coarse) {
            val loc = onReadLocation()
            if (loc != null) {
                lat = loc.latitude
                lng = loc.longitude
                accuracy = loc.accuracy.roundToInt()
                locationStatus = "✓ تم تحديد موقعك (دقة تقريبية ${accuracy}م)"
            } else {
                locationStatus = "شغّل GPS أو أكمل الطلب بالعنوان المكتوب"
            }
        } else {
            locationPermissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    fun buildOrderShareText(): String {
        val header = if (mode == "delivery") {
            buildString {
                appendLine("طلب توصيل - ${settings.restaurantName}")
                appendLine("الاسم: $name")
                appendLine("الجوال: $phone")
                appendLine("العنوان: $address")
                if (lat != null && lng != null) {
                    appendLine("الموقع: https://maps.google.com/?q=$lat,$lng")
                }
            }
        } else {
            "طلب طاولة $tableNumber - ${settings.restaurantName}"
        }
        val body = cartLines.joinToString("\n") { "• ${it.menuItem.name} × ${it.quantity} = ${FormatAndJson.formatPriceYr(it.lineTotal)}" }
        return "$header\n\n$body\n\nالمجموع: ${FormatAndJson.formatPriceYr(subtotal)}"
    }

    if (cartLines.isEmpty()) {
        EmptyStateView(
            icon = Icons.Rounded.ShoppingCart,
            title = "سلتك فاضية حالياً",
            subtitle = "تصفح المنيو وأضف وجباتك المفضلة لإرسال طلبك",
            actionLabel = "تصفح المنيو",
            onAction = onBrowseMenu,
            modifier = Modifier.fillMaxSize()
        )
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            SectionHeader(title = "سلة الطلب (${cartLines.sumOf { it.quantity }})")
        }

        items(cartLines, key = { it.menuItem.id }) { line ->
            Card(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    com.example.ui.components.DishImage(
                        imagePath = line.menuItem.imageUri,
                        category = line.menuItem.category,
                        contentDescription = line.menuItem.name,
                        dishName = line.menuItem.name,
                        modifier = Modifier
                            .size(58.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = line.menuItem.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${FormatAndJson.formatPriceYr(line.menuItem.price)} للوحدة",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = FormatAndJson.formatPriceYr(line.lineTotal),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onUpdateQty(line.menuItem.id, -1) },
                            modifier = Modifier.testTag("cart_dec_${line.menuItem.id}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "تقليل", modifier = Modifier.size(18.dp))
                            }
                        }
                        Text(
                            text = "${line.quantity}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        IconButton(
                            onClick = { onUpdateQty(line.menuItem.id, 1) },
                            modifier = Modifier.testTag("cart_inc_${line.menuItem.id}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Add,
                                    contentDescription = "زيادة",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Order Type + Form
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionHeader(title = "تفاصيل الطلب")

                    if (deliveryBlocked) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (bothUnavailable) {
                                    "خدمة التوصيل متوقفة مؤقتاً من الإدارة ولا يمكن إرسال طلبات حالياً."
                                } else {
                                    "خدمة التوصيل متوقفة مؤقتاً من الإدارة. يمكنك الطلب داخل المطعم فقط."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    if (!settings.deliveryOnly && !deliveryBlocked) {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = mode == "delivery",
                                onClick = { mode = "delivery"; errorMsg = null },
                                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                                icon = { Icon(Icons.Rounded.DeliveryDining, contentDescription = null, modifier = Modifier.size(18.dp)) }
                            ) {
                                Text("توصيل للبيت")
                            }
                            SegmentedButton(
                                selected = mode == "table",
                                onClick = { mode = "table"; errorMsg = null },
                                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                                icon = { Icon(Icons.Rounded.Restaurant, contentDescription = null, modifier = Modifier.size(18.dp)) }
                            ) {
                                Text("داخل المطعم")
                            }
                        }
                    }

                    if (mode == "table") {
                        OutlinedTextField(
                            value = tableNumber,
                            onValueChange = { tableNumber = FormatAndJson.normalizeDigits(it) },
                            label = { Text("رقم الطاولة") },
                            leadingIcon = { Icon(Icons.Rounded.TableRestaurant, contentDescription = null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cart_table_input")
                        )
                        Text(
                            text = "إذا عندك طلب مفتوح لنفس الطاولة سيتم دمج الأصناف الجديدة تلقائياً.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("الاسم الكامل") },
                            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cart_name_input")
                        )
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = FormatAndJson.normalizeDigits(it) },
                            label = { Text("رقم الجوال") },
                            leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cart_phone_input")
                        )
                        OutlinedTextField(
                            value = address,
                            onValueChange = { address = it },
                            label = { Text("العنوان بالتفصيل") },
                            leadingIcon = { Icon(Icons.Rounded.LocationOn, contentDescription = null) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cart_address_input")
                        )

                        if (drivers.isNotEmpty()) {
                            ExposedDropdownMenuBox(
                                expanded = driverMenuExpanded,
                                onExpandedChange = { driverMenuExpanded = it }
                            ) {
                                OutlinedTextField(
                                    value = selectedDriver.ifBlank { "اختر السائق (اختياري)" },
                                    onValueChange = {},
                                    readOnly = true,
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = driverMenuExpanded) },
                                    modifier = Modifier
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                        .fillMaxWidth()
                                )
                                ExposedDropdownMenu(
                                    expanded = driverMenuExpanded,
                                    onDismissRequest = { driverMenuExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("بدون تحديد") },
                                        onClick = { selectedDriver = ""; driverMenuExpanded = false }
                                    )
                                    drivers.forEach { d ->
                                        DropdownMenuItem(
                                            text = { Text(d.name) },
                                            onClick = { selectedDriver = d.name; driverMenuExpanded = false }
                                        )
                                    }
                                }
                            }
                        }

                        Surface(
                            onClick = { requestLocation() },
                            shape = RoundedCornerShape(14.dp),
                            color = if (lat != null) StatusSuccess.copy(alpha = 0.14f) else MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, if (lat != null) StatusSuccess else MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("cart_gps_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.MyLocation,
                                    contentDescription = "تحديد الموقع",
                                    tint = if (lat != null) StatusSuccess else MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = if (lat != null) "تحديث موقعي الحالي" else "تحديد موقعي الحالي (GPS)",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (lat != null) StatusSuccess else MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = locationStatus,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("المجموع (بدون رسوم التوصيل)", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = FormatAndJson.formatPriceYr(subtotal),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (errorMsg != null) {
                        Text(
                            text = errorMsg!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Button(
                        onClick = {
                            onSubmitOrder(
                                mode, tableNumber, name, phone, address, lat, lng, accuracy, selectedDriver,
                                { orderId, _ ->
                                    errorMsg = null
                                    onOrderPlaced(orderId)
                                },
                                { err -> errorMsg = err }
                            )
                        },
                        enabled = !bothUnavailable,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp)
                            .testTag("submit_order_button")
                    ) {
                        Text(
                            if (bothUnavailable) "الطلبات متوقفة مؤقتاً" else "إرسال الطلب الآن",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { ExternalIntents.openWhatsApp(context, settings.whatsappNumber, buildOrderShareText()) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366), contentColor = Color.White),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("واتساب")
                        }
                        OutlinedButton(
                            onClick = { ExternalIntents.sendSms(context, settings.whatsappNumber, buildOrderShareText()) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("رسالة SMS")
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
