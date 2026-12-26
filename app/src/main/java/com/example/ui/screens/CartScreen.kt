package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdded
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
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.AppSettingsEntity
import com.example.data.local.DriverEntity
import com.example.data.local.MenuItemEntity
import com.example.ui.CartDisplayLine
import com.example.ui.components.DishImage
import com.example.ui.components.EmptyStateView
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandEmeraldSoft
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.BrandOrangeDark
import com.example.ui.theme.BrandOrangeSoft
import com.example.ui.theme.StatusSuccess
import com.example.util.ExternalIntents
import com.example.util.FormatAndJson
import kotlin.math.roundToInt

private const val PREFS_CUSTOMER_PROFILE = "dream_city_customer_profile"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartScreen(
    cartLines: List<CartDisplayLine>,
    subtotal: Int,
    settings: AppSettingsEntity,
    drivers: List<DriverEntity>,
    suggestedAddons: List<MenuItemEntity> = emptyList(),
    onAddAddon: (MenuItemEntity) -> Unit = {},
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
    val prefs = remember(context) {
        context.getSharedPreferences(PREFS_CUSTOMER_PROFILE, Context.MODE_PRIVATE)
    }

    val deliveryBlocked = !settings.deliveryEnabled
    val bothUnavailable = deliveryBlocked && settings.deliveryOnly

    val savedMode = remember(prefs) { prefs.getString("order_mode", "delivery") ?: "delivery" }
    var mode by remember(settings.deliveryOnly, settings.deliveryEnabled) {
        mutableStateOf(
            when {
                deliveryBlocked && !settings.deliveryOnly -> "table"
                settings.deliveryOnly -> "delivery"
                else -> savedMode
            }
        )
    }
    var tableNumber by remember { mutableStateOf(prefs.getString("table_number", "") ?: "") }
    var name by remember { mutableStateOf(prefs.getString("customer_name", "") ?: "") }
    var phone by remember { mutableStateOf(prefs.getString("customer_phone", "") ?: "") }
    var address by remember { mutableStateOf(prefs.getString("customer_address", "") ?: "") }
    var selectedDriver by remember { mutableStateOf("") }
    var driverMenuExpanded by remember { mutableStateOf(false) }
    var lat by remember { mutableStateOf<Double?>(null) }
    var lng by remember { mutableStateOf<Double?>(null) }
    var accuracy by remember { mutableStateOf(0) }
    var locationStatus by remember { mutableStateOf("اضغط لتحديد موقعك بدقة لوصول أسرع (اختياري)") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    // Automatically persist customer details for future orders
    LaunchedEffect(name, phone, address, tableNumber, mode) {
        prefs.edit()
            .putString("customer_name", name.trim())
            .putString("customer_phone", phone.trim())
            .putString("customer_address", address.trim())
            .putString("table_number", tableNumber.trim())
            .putString("order_mode", mode)
            .apply()
    }

    val hasSavedDetails = name.isNotBlank() || phone.isNotBlank() || address.isNotBlank()
    val deliveryFee = if (mode == "delivery") settings.defaultDeliveryFee else 0
    val grandTotal = subtotal + deliveryFee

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
                locationStatus = "تم تحديد موقعك بنجاح (دقة تقريبية ${accuracy}م)"
            } else {
                locationStatus = "لم يتم العثور على إشارة GPS حالياً، يمكنك إكمال الطلب بالعنوان"
            }
        } else {
            locationStatus = "لم يتم منح إذن الموقع، يمكنك إكمال الطلب بالعنوان"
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
                locationStatus = "تم تحديد موقعك بنجاح (دقة تقريبية ${accuracy}م)"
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
        return "$header\n\n$body\n\nالمجموع: ${FormatAndJson.formatPriceYr(grandTotal)}"
    }

    if (cartLines.isEmpty()) {
        EmptyStateView(
            icon = Icons.Rounded.ShoppingCart,
            title = "سلتك فارغة حالياً",
            subtitle = "تصفح المنيو وأضف وجباتك المفضلة لإرسال طلبك بسهولة",
            actionLabel = "تصفح المنيو",
            onAction = onBrowseMenu,
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        )
        return
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = BrandEmerald,
        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        focusedLabelColor = BrandEmerald,
        cursorColor = BrandEmerald
    )

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header row
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "سلة الطلبات",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Surface(
                    color = BrandOrangeSoft,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "${cartLines.sumOf { it.quantity }} وجبات",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = BrandOrangeDark,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // Delivery vs Dine-In Pill Switcher
        if (!settings.deliveryOnly && !deliveryBlocked) {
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
                        val delSelected = mode == "delivery"
                        Surface(
                            onClick = { mode = "delivery"; errorMsg = null },
                            color = if (delSelected) BrandEmerald else Color.Transparent,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("mode_delivery_button")
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeliveryDining,
                                    contentDescription = null,
                                    tint = if (delSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "توصيل للبيت",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (delSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        val tblSelected = mode == "table"
                        Surface(
                            onClick = { mode = "table"; errorMsg = null },
                            color = if (tblSelected) BrandEmerald else Color.Transparent,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("mode_table_button")
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Restaurant,
                                    contentDescription = null,
                                    tint = if (tblSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "داخل المطعم",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (tblSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Cart Items Cards
        items(cartLines, key = { it.menuItem.id }) { line ->
            Card(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    DishImage(
                        imagePath = line.menuItem.imageUri,
                        category = line.menuItem.category,
                        contentDescription = line.menuItem.name,
                        dishName = line.menuItem.name,
                        modifier = Modifier
                            .size(66.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = line.menuItem.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = FormatAndJson.formatPriceYr(line.menuItem.price),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = FormatAndJson.formatPriceYr(line.lineTotal),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Black,
                            color = BrandEmerald
                        )
                    }

                    Surface(
                        color = BrandOrangeSoft,
                        border = BorderStroke(1.dp, BrandOrange.copy(alpha = 0.35f)),
                        shape = RoundedCornerShape(50)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onUpdateQty(line.menuItem.id, -1) },
                                modifier = Modifier.testTag("cart_dec_${line.menuItem.id}")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Color.White),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Remove,
                                        contentDescription = "تقليل",
                                        tint = BrandOrange,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${line.quantity}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Black,
                                color = BrandOrangeDark
                            )
                            IconButton(
                                onClick = { onUpdateQty(line.menuItem.id, 1) },
                                modifier = Modifier.testTag("cart_inc_${line.menuItem.id}")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(BrandOrange),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "زيادة",
                                        tint = Color.White,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Complete your meal horizontal add-on strip
        if (suggestedAddons.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "أكمل وجبتك",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(suggestedAddons, key = { "addon_${it.id}" }) { addon ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier.width(146.dp)
                            ) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(78.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    ) {
                                        DishImage(
                                            imagePath = addon.imageUri,
                                            category = addon.category,
                                            contentDescription = addon.name,
                                            dishName = addon.name,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = addon.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = FormatAndJson.formatPriceYr(addon.price),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Black,
                                            color = BrandEmerald
                                        )
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(BrandOrange)
                                                .clickable { onAddAddon(addon) }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Add,
                                                contentDescription = "إضافة ${addon.name}",
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Checkout & Customer Details Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "بيانات التوصيل والطلب",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (hasSavedDetails) {
                            Surface(
                                color = BrandEmeraldSoft,
                                shape = RoundedCornerShape(50)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.BookmarkAdded,
                                        contentDescription = null,
                                        tint = BrandEmerald,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "محفوظة",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = BrandEmerald
                                    )
                                }
                            }
                        }
                    }

                    if (deliveryBlocked) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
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

                    if (mode == "table") {
                        OutlinedTextField(
                            value = tableNumber,
                            onValueChange = { tableNumber = FormatAndJson.normalizeDigits(it) },
                            label = { Text("رقم الطاولة") },
                            leadingIcon = { Icon(Icons.Rounded.TableRestaurant, contentDescription = null, tint = BrandEmerald) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cart_table_input")
                        )
                        Text(
                            text = "إذا كان لديك طلب مفتوح لنفس الطاولة سيتم دمجه تلقائياً.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("الاسم الكامل") },
                            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, tint = BrandEmerald) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cart_name_input")
                        )
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = FormatAndJson.normalizeDigits(it) },
                            label = { Text("رقم الجوال") },
                            leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null, tint = BrandEmerald) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cart_phone_input")
                        )
                        OutlinedTextField(
                            value = address,
                            onValueChange = { address = it },
                            label = { Text("العنوان بالتفصيل") },
                            leadingIcon = { Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = BrandEmerald) },
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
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
                                    value = selectedDriver.ifBlank { "اختر السائق المفضل (اختياري)" },
                                    onValueChange = {},
                                    readOnly = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = fieldColors,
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
                            color = if (lat != null) BrandEmeraldSoft else BrandOrangeSoft,
                            border = BorderStroke(1.dp, if (lat != null) StatusSuccess else BrandOrange.copy(alpha = 0.6f)),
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
                                    tint = if (lat != null) StatusSuccess else BrandOrange
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = if (lat != null) "تحديث موقعي الحالي (GPS)" else "تحديد موقعي (GPS)",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (lat != null) BrandEmerald else BrandOrangeDark
                                    )
                                    Text(
                                        text = locationStatus,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Text(
                            text = "بياناتك محفوظة تلقائياً لتسهيل طلباتك القادمة",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandEmerald
                        )
                    }
                }
            }
        }

        // Transparent Order Summary Card + Primary Emerald Submit CTA
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "ملخص الفاتورة",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("المجموع الفرعي", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(FormatAndJson.formatPriceYr(subtotal), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    }
                    if (mode == "delivery") {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("رسوم التوصيل", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = if (deliveryFee > 0) FormatAndJson.formatPriceYr(deliveryFee) else "حسب الموقع / مجاني",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (deliveryFee > 0) MaterialTheme.colorScheme.onSurface else BrandEmerald
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("الإجمالي النهائي", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                        Text(
                            text = FormatAndJson.formatPriceYr(grandTotal),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                            color = BrandEmerald
                        )
                    }

                    if (errorMsg != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMsg!!,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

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
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandEmerald,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .testTag("submit_order_button")
                    ) {
                        Text(
                            text = if (bothUnavailable) "الطلبات متوقفة مؤقتاً" else "تأكيد وإرسال الطلب • ${FormatAndJson.formatPriceYr(grandTotal)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { ExternalIntents.openWhatsApp(context, settings.whatsappNumber, buildOrderShareText()) },
                            border = BorderStroke(1.dp, Color(0xFF25D366)),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Chat, contentDescription = null, tint = Color(0xFF16A34A), modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("واتساب", color = Color(0xFF16A34A), fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { ExternalIntents.sendSms(context, settings.whatsappNumber, buildOrderShareText()) },
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("رسالة SMS", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(18.dp)) }
    }
}
