package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.AppSettingsEntity
import com.example.data.local.DriverEntity
import com.example.data.local.MenuItemEntity
import com.example.data.local.OrderEntity
import com.example.data.model.DailyReportSummary
import com.example.data.model.DreamCityCatalog
import com.example.data.model.OrderStage
import com.example.data.model.ThemeMode
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.util.FormatAndJson

@Composable
fun AdminMenuScreen(
    menuItems: List<MenuItemEntity>,
    onBack: () -> Unit,
    onLogout: () -> Unit,
    onAddItem: (name: String, price: Int, cat: String, desc: String, tagsCsv: String, popular: Boolean) -> Unit,
    onUpdateItem: (MenuItemEntity) -> Unit,
    onDeleteItem: (MenuItemEntity) -> Unit
) {
    BackHandler(onBack = onBack)
    var search by remember { mutableStateOf("") }
    var editingItem by remember { mutableStateOf<MenuItemEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val filtered = remember(menuItems, search) {
        val q = search.trim()
        if (q.isEmpty()) menuItems
        else menuItems.filter { it.name.contains(q, true) || it.category.contains(q, true) }
    }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "إضافة صنف")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = innerPadding.calculateTopPadding() + 12.dp,
                bottom = innerPadding.calculateBottomPadding() + 88.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع") }
                        Column {
                            Text("إدارة المنيو والأسعار", style = MaterialTheme.typography.titleLarge)
                            Text("عدد الأصناف: ${menuItems.size}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    IconButton(onClick = onLogout) { Icon(Icons.Rounded.Logout, contentDescription = "خروج") }
                }
            }
            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("ابحث عن صنف لتعديله أو حذفه…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            items(filtered, key = { it.id }) { item ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("${item.category} • ${FormatAndJson.formatPriceYr(item.price)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { editingItem = item }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "تعديل ${item.name}", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { onDeleteItem(item) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "حذف ${item.name}", tint = StatusDanger)
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        MenuItemEditorDialog(
            title = "إضافة صنف جديد",
            initial = null,
            onDismiss = { showAddDialog = false },
            onSave = { name, price, cat, desc, tags, popular ->
                onAddItem(name, price, cat, desc, tags, popular)
                showAddDialog = false
            }
        )
    }
    editingItem?.let { current ->
        MenuItemEditorDialog(
            title = "تعديل الصنف",
            initial = current,
            onDismiss = { editingItem = null },
            onSave = { name, price, cat, desc, tags, popular ->
                onUpdateItem(
                    current.copy(
                        name = name,
                        price = price,
                        category = cat,
                        description = desc,
                        tagsCsv = tags,
                        isPopular = popular
                    )
                )
                editingItem = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MenuItemEditorDialog(
    title: String,
    initial: MenuItemEntity?,
    onDismiss: () -> Unit,
    onSave: (name: String, price: Int, cat: String, desc: String, tags: String, popular: Boolean) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var priceText by remember { mutableStateOf(initial?.price?.toString().orEmpty()) }
    var category by remember { mutableStateOf(initial?.category ?: DreamCityCatalog.CATEGORY_ORDER.first()) }
    var desc by remember { mutableStateOf(initial?.description.orEmpty()) }
    var tags by remember { mutableStateOf(initial?.tagsCsv.orEmpty()) }
    var popular by remember { mutableStateOf(initial?.isPopular ?: false) }
    var catExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم الصنف") }, singleLine = true)
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = FormatAndJson.normalizeDigits(it).filter(Char::isDigit) },
                    label = { Text("السعر (YR)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                ExposedDropdownMenuBox(expanded = catExpanded, onExpandedChange = { catExpanded = it }) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("القسم") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                        DreamCityCatalog.CATEGORY_ORDER.forEach { cat ->
                            DropdownMenuItem(text = { Text(cat) }, onClick = { category = cat; catExpanded = false })
                        }
                    }
                }
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("وصف قصير (اختياري)") })
                OutlinedTextField(value = tags, onValueChange = { tags = it }, label = { Text("وسوم: مميز,حار,عائلة") }, singleLine = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = popular, onCheckedChange = { popular = it })
                    Text("إظهار في «الأكثر طلباً»")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, priceText.toIntOrNull() ?: 0, category, desc, tags, popular) },
                enabled = name.isNotBlank() && (priceText.toIntOrNull() ?: 0) > 0
            ) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
fun SettingsScreen(
    settings: AppSettingsEntity,
    drivers: List<DriverEntity>,
    onBack: () -> Unit,
    onSaveSettings: (AppSettingsEntity) -> Unit,
    onAddDriver: (name: String, pin: String, phone: String) -> Unit,
    onDeleteDriver: (DriverEntity) -> Unit
) {
    BackHandler(onBack = onBack)

    var name by remember(settings) { mutableStateOf(settings.restaurantName) }
    var tagline by remember(settings) { mutableStateOf(settings.tagline) }
    var whatsapp by remember(settings) { mutableStateOf(settings.whatsappNumber) }
    var deliveryOnly by remember(settings) { mutableStateOf(settings.deliveryOnly) }
    var themeMode by remember(settings) { mutableStateOf(ThemeMode.fromKey(settings.themeMode)) }
    var cashierPin by remember(settings) { mutableStateOf(settings.cashierPin) }
    var adminPin by remember(settings) { mutableStateOf(settings.adminPin) }

    var newDrvName by remember { mutableStateOf("") }
    var newDrvPin by remember { mutableStateOf("") }
    var newDrvPhone by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع") }
                Text("إعدادات المنيو والسائقين", style = MaterialTheme.typography.titleLarge)
            }
        }

        item {
            Card(shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(title = "الهوية والمظهر")
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم المطعم") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = tagline, onValueChange = { tagline = it }, label = { Text("العبارة الترحيبية") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = whatsapp,
                        onValueChange = { whatsapp = FormatAndJson.normalizeDigits(it).filter(Char::isDigit) },
                        label = { Text("رقم واتساب (بالمفتاح الدولي مثال 967...)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("جو التطبيق الافتراضي", style = MaterialTheme.typography.labelLarge)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        ThemeMode.entries.forEachIndexed { idx, mode ->
                            SegmentedButton(
                                selected = themeMode == mode,
                                onClick = { themeMode = mode },
                                shape = SegmentedButtonDefaults.itemShape(idx, ThemeMode.entries.size)
                            ) { Text(mode.labelAr) }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("التوصيل فقط (إخفاء خيار الطاولة)", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = deliveryOnly, onCheckedChange = { deliveryOnly = it })
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    Text("رموز الدخول السرية", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = cashierPin,
                            onValueChange = { cashierPin = FormatAndJson.normalizeDigits(it) },
                            label = { Text("رمز المحاسب") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = adminPin,
                            onValueChange = { adminPin = FormatAndJson.normalizeDigits(it) },
                            label = { Text("رمز الإدارة") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Button(
                        onClick = {
                            onSaveSettings(
                                settings.copy(
                                    restaurantName = name.trim().ifBlank { "مطاعم دريم سيتي" },
                                    tagline = tagline.trim(),
                                    whatsappNumber = whatsapp.trim(),
                                    deliveryOnly = deliveryOnly,
                                    themeMode = themeMode.key,
                                    cashierPin = cashierPin.trim().ifBlank { "2468" },
                                    adminPin = adminPin.trim().ifBlank { "1234" }
                                )
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("حفظ الإعدادات")
                    }
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(title = "حسابات السائقين (${drivers.size})")
                    drivers.forEach { d ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(d.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("الرقم السري: ${d.pin}${if (d.phone.isNotBlank()) " • ${d.phone}" else ""}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onDeleteDriver(d) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "حذف ${d.name}", tint = StatusDanger)
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    Text("إضافة سائق جديد", style = MaterialTheme.typography.labelLarge)
                    OutlinedTextField(value = newDrvName, onValueChange = { newDrvName = it }, label = { Text("الاسم") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newDrvPin,
                            onValueChange = { newDrvPin = FormatAndJson.normalizeDigits(it) },
                            label = { Text("الرقم السري") },
                            singleLine = true,
                            modifier = Modifier.weight(0.9f)
                        )
                        OutlinedTextField(
                            value = newDrvPhone,
                            onValueChange = { newDrvPhone = FormatAndJson.normalizeDigits(it) },
                            label = { Text("الجوال (اختياري)") },
                            singleLine = true,
                            modifier = Modifier.weight(1.1f)
                        )
                    }
                    Button(
                        onClick = {
                            if (newDrvName.isNotBlank() && newDrvPin.isNotBlank()) {
                                onAddDriver(newDrvName, newDrvPin, newDrvPhone)
                                newDrvName = ""; newDrvPin = ""; newDrvPhone = ""
                            }
                        },
                        enabled = newDrvName.isNotBlank() && newDrvPin.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("إضافة السائق")
                    }
                }
            }
        }
    }
}

@Composable
fun ReportsScreen(
    report: DailyReportSummary,
    orders: List<OrderEntity>,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val todayOrders = remember(orders, report.dateLabel) {
        orders.filter { FormatAndJson.dateKey(it.createdAt) == report.dateLabel }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع") }
                Column {
                    Text("تقرير اليوم", style = MaterialTheme.typography.titleLarge)
                    Text(report.dateLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KpiMiniCard("إجمالي الطلبات", "${report.totalOrders}", StatusInfo, Modifier.weight(1f))
                    KpiMiniCard("مبيعات اليوم (YR)", FormatAndJson.formatPrice(report.totalSales), StatusSuccess, Modifier.weight(1.3f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KpiMiniCard("طاولات (${report.tableOrdersCount})", FormatAndJson.formatPrice(report.tableSales), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                    KpiMiniCard("توصيل (${report.deliveryOrdersCount})", FormatAndJson.formatPrice(report.deliverySales), BrandOrange, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KpiMiniCard("محصل السائقين", FormatAndJson.formatPrice(report.totalDriverCollected), StatusSuccess, Modifier.weight(1f))
                    KpiMiniCard("المتبقي بعهدتهم", FormatAndJson.formatPrice(report.totalDueFromDrivers), StatusDanger, Modifier.weight(1f))
                }
            }
        }

        item { SectionHeader(title = "سجل طلبات اليوم (${todayOrders.size})") }
        if (todayOrders.isEmpty()) {
            item {
                Text(
                    text = "لا توجد طلبات مسجلة لهذا اليوم بعد.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 20.dp)
                )
            }
        } else {
            items(todayOrders, key = { it.id }) { o ->
                val stage = OrderStage.fromKey(o.status)
                Card(
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (o.type == "delivery") "توصيل #${o.orderNumber} • ${o.customerName}" else "طاولة ${o.tableNumber} • #${o.orderNumber}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${FormatAndJson.formatTime(o.createdAt)} • ${FormatAndJson.formatPriceYr(o.subtotal)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        StatusPill(stage = stage)
                    }
                }
            }
        }
    }
}
