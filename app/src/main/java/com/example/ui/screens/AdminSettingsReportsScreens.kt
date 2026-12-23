package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.AppSettingsEntity
import com.example.data.local.DriverEntity
import com.example.data.local.MenuItemEntity
import com.example.data.local.OrderEntity
import com.example.data.model.DailyReportSummary
import com.example.data.model.DreamCityCatalog
import com.example.data.model.OfferItem
import com.example.data.model.OrderStage
import com.example.data.model.ThemeMode
import com.example.data.model.TimeOfferItem
import com.example.ui.components.DishImage
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.util.FormatAndJson
import com.example.util.ImageStorage
import kotlinx.coroutines.launch

@Composable
fun AdminMenuScreen(
    menuItems: List<MenuItemEntity>,
    categoriesWithCount: List<Pair<String, Int>>,
    offers: List<OfferItem>,
    timeOffers: List<TimeOfferItem>,
    orders: List<OrderEntity>,
    onBack: () -> Unit,
    onLogout: () -> Unit,
    onAddItem: (name: String, price: Int, cat: String, desc: String, tagsCsv: String, popular: Boolean, imageUri: String, available: Boolean) -> Unit,
    onUpdateItem: (MenuItemEntity) -> Unit,
    onDeleteItem: (MenuItemEntity) -> Unit,
    onRenameCategory: (oldName: String, newName: String) -> Unit,
    onBulkAdjustPrices: (percentDelta: Int) -> Unit,
    onSaveOffers: (List<OfferItem>) -> Unit,
    onSaveTimeOffers: (List<TimeOfferItem>) -> Unit,
    onDeleteOrder: (String) -> Unit,
    onClearClosedOrders: () -> Unit
) {
    BackHandler(onBack = onBack)
    var tab by remember { mutableStateOf("menu") } // menu, cats, offers
    var search by remember { mutableStateOf("") }
    var editingItem by remember { mutableStateOf<MenuItemEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val availableCategories = remember(menuItems) {
        (DreamCityCatalog.CATEGORY_ORDER + menuItems.map { it.category }).distinct()
    }
    val filtered = remember(menuItems, search) {
        val q = search.trim()
        if (q.isEmpty()) menuItems
        else menuItems.filter { it.name.contains(q, true) || it.category.contains(q, true) }
    }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            if (tab == "menu") {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "إضافة صنف")
                }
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
                        Column {
                            Text("مركز الإدارة الكامل", style = MaterialTheme.typography.titleLarge)
                            Text("الأصناف: ${menuItems.size} • الطلبات: ${orders.size}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    IconButton(onClick = onLogout) { Icon(Icons.Rounded.Logout, contentDescription = "خروج") }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = tab == "menu",
                            onClick = { tab = "menu" },
                            label = { Text("الأصناف والصور") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                    item {
                        FilterChip(
                            selected = tab == "cats",
                            onClick = { tab = "cats" },
                            label = { Text("الأقسام والأسعار") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                    item {
                        FilterChip(
                            selected = tab == "offers",
                            onClick = { tab = "offers" },
                            label = { Text("العروض والطلبات") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            when (tab) {
                "menu" -> {
                    item {
                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            placeholder = { Text("ابحث عن صنف لتعديله أو إضافة صورة…") },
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
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                DishImage(
                                    imagePath = item.imageUri,
                                    category = item.category,
                                    contentDescription = item.name,
                                    iconSize = 24.dp,
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${item.category} • ${FormatAndJson.formatPriceYr(item.price)}${if (!item.isAvailable) " • غير متوفر" else ""}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (item.isAvailable) MaterialTheme.colorScheme.primary else StatusDanger
                                    )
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

                "cats" -> {
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SectionHeader(title = "تعديل جماعي للأسعار")
                                Text(
                                    text = "تغيير جميع أسعار المنيو دفعة واحدة بنسبة مئوية (مقرّبة لأقرب 50 YR):",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(-10, -5, 5, 10).forEach { pct ->
                                        Button(
                                            onClick = { onBulkAdjustPrices(pct) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (pct > 0) StatusSuccess else BrandOrange
                                            ),
                                            contentPadding = PaddingValues(horizontal = 8.dp),
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) {
                                            Text(if (pct > 0) "+$pct%" else "$pct%")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item { SectionHeader(title = "إدارة الأقسام (${categoriesWithCount.size})") }
                    items(categoriesWithCount, key = { it.first }) { (catName, count) ->
                        var renameDraft by remember(catName) { mutableStateOf(catName) }
                        var editingCat by remember(catName) { mutableStateOf(false) }
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column {
                                        Text(catName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("$count صنف", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    OutlinedButton(onClick = { editingCat = !editingCat }, modifier = Modifier.heightIn(min = 48.dp)) {
                                        Text(if (editingCat) "إلغاء" else "إعادة تسمية")
                                    }
                                }
                                if (editingCat) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        OutlinedTextField(
                                            value = renameDraft,
                                            onValueChange = { renameDraft = it },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Button(
                                            onClick = {
                                                onRenameCategory(catName, renameDraft)
                                                editingCat = false
                                            },
                                            enabled = renameDraft.isNotBlank() && renameDraft != catName,
                                            modifier = Modifier.heightIn(min = 50.dp)
                                        ) { Text("حفظ") }
                                    }
                                }
                            }
                        }
                    }
                }

                "offers" -> {
                    item {
                        OffersEditorCard(
                            offers = offers,
                            onSaveOffers = onSaveOffers
                        )
                    }
                    item {
                        TimeOffersEditorCard(
                            timeOffers = timeOffers,
                            onSaveTimeOffers = onSaveTimeOffers
                        )
                    }
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            SectionHeader(title = "التحكم في الطلبات (${orders.size})")
                            if (orders.any { it.status == OrderStage.CLOSED.key }) {
                                TextButton(onClick = onClearClosedOrders, modifier = Modifier.heightIn(min = 48.dp)) {
                                    Text("مسح المغلقة")
                                }
                            }
                        }
                    }
                    items(orders, key = { "adm_${it.id}" }) { o ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (o.type == "delivery") "توصيل #${o.orderNumber} • ${o.customerName}" else "طاولة ${o.tableNumber} • #${o.orderNumber}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(FormatAndJson.formatPriceYr(o.subtotal + o.deliveryFee), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                }
                                StatusPill(stage = OrderStage.fromKey(o.status))
                                IconButton(onClick = { onDeleteOrder(o.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "حذف الطلب", tint = StatusDanger)
                                }
                            }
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
            availableCategories = availableCategories,
            onDismiss = { showAddDialog = false },
            onSave = { name, price, cat, desc, tags, popular, img, avail ->
                onAddItem(name, price, cat, desc, tags, popular, img, avail)
                showAddDialog = false
            }
        )
    }
    editingItem?.let { current ->
        MenuItemEditorDialog(
            title = "تعديل الصنف والصورة",
            initial = current,
            availableCategories = availableCategories,
            onDismiss = { editingItem = null },
            onSave = { name, price, cat, desc, tags, popular, img, avail ->
                onUpdateItem(
                    current.copy(
                        name = name,
                        price = price,
                        category = cat,
                        description = desc,
                        tagsCsv = tags,
                        isPopular = popular,
                        imageUri = img,
                        isAvailable = avail
                    )
                )
                editingItem = null
            }
        )
    }
}

@Composable
private fun OffersEditorCard(
    offers: List<OfferItem>,
    onSaveOffers: (List<OfferItem>) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var text by remember { mutableStateOf("") }
    Card(
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionHeader(title = "عروض المطعم (${offers.size})")
            offers.forEachIndexed { idx, o ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(o.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        Text(o.text, style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { onSaveOffers(offers.filterIndexed { i, _ -> i != idx }) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "حذف العرض", tint = StatusDanger)
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان العرض") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("تفاصيل العرض") }, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    onSaveOffers(offers + OfferItem(title.trim(), text.trim()))
                    title = ""; text = ""
                },
                enabled = title.isNotBlank() && text.isNotBlank(),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) { Text("إضافة العرض") }
        }
    }
}

@Composable
private fun TimeOffersEditorCard(
    timeOffers: List<TimeOfferItem>,
    onSaveTimeOffers: (List<TimeOfferItem>) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var text by remember { mutableStateOf("") }
    var fromH by remember { mutableStateOf("16") }
    var toH by remember { mutableStateOf("20") }
    Card(
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionHeader(title = "عروض حسب الوقت (${timeOffers.size})")
            timeOffers.forEachIndexed { idx, o ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${o.title} (${o.fromHour}:00 - ${o.toHour}:00)", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        Text(o.text, style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { onSaveTimeOffers(timeOffers.filterIndexed { i, _ -> i != idx }) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "حذف", tint = StatusDanger)
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("الاسم (مثال: سهرة)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("النص") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = fromH,
                    onValueChange = { fromH = FormatAndJson.normalizeDigits(it).filter(Char::isDigit) },
                    label = { Text("من ساعة (0-23)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = toH,
                    onValueChange = { toH = FormatAndJson.normalizeDigits(it).filter(Char::isDigit) },
                    label = { Text("إلى ساعة (1-24)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Button(
                onClick = {
                    onSaveTimeOffers(
                        timeOffers + TimeOfferItem(
                            fromHour = (fromH.toIntOrNull() ?: 0).coerceIn(0, 23),
                            toHour = (toH.toIntOrNull() ?: 24).coerceIn(1, 24),
                            title = title.trim(),
                            text = text.trim()
                        )
                    )
                    title = ""; text = ""
                },
                enabled = title.isNotBlank() && text.isNotBlank(),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) { Text("إضافة عرض الوقت") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MenuItemEditorDialog(
    title: String,
    initial: MenuItemEntity?,
    availableCategories: List<String>,
    onDismiss: () -> Unit,
    onSave: (name: String, price: Int, cat: String, desc: String, tags: String, popular: Boolean, imageUri: String, available: Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var priceText by remember { mutableStateOf(initial?.price?.toString().orEmpty()) }
    var category by remember { mutableStateOf(initial?.category ?: availableCategories.firstOrNull().orEmpty()) }
    var desc by remember { mutableStateOf(initial?.description.orEmpty()) }
    var tags by remember { mutableStateOf(initial?.tagsCsv.orEmpty()) }
    var popular by remember { mutableStateOf(initial?.isPopular ?: false) }
    var available by remember { mutableStateOf(initial?.isAvailable ?: true) }
    var imagePath by remember { mutableStateOf(initial?.imageUri.orEmpty()) }
    var catExpanded by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val savedPath = ImageStorage.copyPickedImageToInternal(context, uri)
                if (savedPath != null) {
                    imagePath = savedPath
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                // Live dish photo preview + Android zero-permission Photo Picker
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .clip(RoundedCornerShape(16.dp))
                ) {
                    DishImage(
                        imagePath = imagePath,
                        category = category.ifBlank { "أخرى" },
                        contentDescription = name,
                        iconSize = 42.dp,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (imagePath.isBlank()) "اختر صورة" else "تغيير الصورة")
                    }
                    if (imagePath.isNotBlank()) {
                        OutlinedButton(
                            onClick = { imagePath = "" },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("حذف") }
                    }
                }

                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم الصنف") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = FormatAndJson.normalizeDigits(it).filter(Char::isDigit) },
                    label = { Text("السعر (YR)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                ExposedDropdownMenuBox(expanded = catExpanded, onExpandedChange = { catExpanded = it }) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("القسم (اختر أو اكتب قسماً جديداً)") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                        availableCategories.forEach { cat ->
                            DropdownMenuItem(text = { Text(cat) }, onClick = { category = cat; catExpanded = false })
                        }
                    }
                }
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("وصف قصير (اختياري)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = tags, onValueChange = { tags = it }, label = { Text("وسوم: مميز,حار,عائلة") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = popular, onCheckedChange = { popular = it })
                    Text("إظهار في «الأكثر طلباً»")
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("متوفر للطلب حالياً")
                    Switch(checked = available, onCheckedChange = { available = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, priceText.toIntOrNull() ?: 0, category, desc, tags, popular, imagePath, available) },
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
    onTestSound: () -> Unit,
    onSaveSettings: (AppSettingsEntity) -> Unit,
    onAddDriver: (name: String, pin: String, phone: String) -> Unit,
    onDeleteDriver: (DriverEntity) -> Unit
) {
    BackHandler(onBack = onBack)

    var name by remember(settings) { mutableStateOf(settings.restaurantName) }
    var tagline by remember(settings) { mutableStateOf(settings.tagline) }
    var whatsapp by remember(settings) { mutableStateOf(settings.whatsappNumber) }
    var recoveryEmail by remember(settings) { mutableStateOf(settings.recoveryEmail) }
    var defaultFee by remember(settings) { mutableStateOf(if (settings.defaultDeliveryFee > 0) "${settings.defaultDeliveryFee}" else "0") }
    var deliveryOnly by remember(settings) { mutableStateOf(settings.deliveryOnly) }
    var soundEnabled by remember(settings) { mutableStateOf(settings.soundAlertsEnabled) }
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
                Text("الإعدادات وحساب الاستعادة", style = MaterialTheme.typography.titleLarge)
            }
        }

        item {
            Card(shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(title = "الهوية والتنبيهات")
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم المطعم") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = tagline, onValueChange = { tagline = it }, label = { Text("العبارة الترحيبية") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = whatsapp,
                        onValueChange = { whatsapp = FormatAndJson.normalizeDigits(it).filter(Char::isDigit) },
                        label = { Text("رقم واتساب (بالمفتاح الدولي)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = defaultFee,
                        onValueChange = { defaultFee = FormatAndJson.normalizeDigits(it).filter(Char::isDigit) },
                        label = { Text("رسوم التوصيل الافتراضية (YR)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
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
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("أصوات تنبيهات الطلبات والرسائل", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = soundEnabled, onCheckedChange = { soundEnabled = it })
                    }
                    OutlinedButton(onClick = onTestSound, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("اختبار صوت التنبيه الآن")
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    SectionHeader(title = "الأمان وحساب الاستعادة")
                    OutlinedTextField(
                        value = recoveryEmail,
                        onValueChange = { recoveryEmail = it },
                        label = { Text("البريد الإلكتروني لاستعادة الرمز عند نسيانه") },
                        leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = cashierPin,
                            onValueChange = { cashierPin = FormatAndJson.normalizeDigits(it) },
                            label = { Text("رمز المحاسب") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = adminPin,
                            onValueChange = { adminPin = FormatAndJson.normalizeDigits(it) },
                            label = { Text("رمز الإدارة") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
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
                                    recoveryEmail = recoveryEmail.trim(),
                                    defaultDeliveryFee = defaultFee.toIntOrNull() ?: 0,
                                    deliveryOnly = deliveryOnly,
                                    soundAlertsEnabled = soundEnabled,
                                    themeMode = themeMode.key,
                                    cashierPin = cashierPin.trim().ifBlank { settings.cashierPin },
                                    adminPin = adminPin.trim().ifBlank { settings.adminPin }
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
                                Text(if (d.phone.isNotBlank()) d.phone else "حساب سائق مفعّل", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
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
