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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SoupKitchen
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.KitchenMessageEntity
import com.example.data.local.OrderEntity
import com.example.data.model.OrderStage
import com.example.data.model.StaffRole
import com.example.ui.components.DreamCityLogoBadge
import com.example.ui.components.EmptyStateView
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.util.ExternalIntents
import com.example.util.FormatAndJson

@Composable
fun StaffPortalScreen(
    openDeliveryCount: Int,
    openKitchenCount: Int,
    unansweredMsgCount: Int,
    showBackButton: Boolean = false,
    onSelectRole: (StaffRole) -> Unit,
    onTestSound: () -> Unit,
    onBack: () -> Unit
) {
    if (showBackButton) {
        BackHandler(onBack = onBack)
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (showBackButton) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("staff_back_button")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                        }
                    }
                    Text("إدارة دريم سيتي", style = MaterialTheme.typography.headlineSmall)
                }
                IconButton(
                    onClick = onTestSound,
                    modifier = Modifier.testTag("staff_test_sound_button")
                ) {
                    Icon(
                        Icons.Rounded.NotificationsActive,
                        contentDescription = "اختبار صوت التنبيه",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                DreamCityLogoBadge(size = 90.dp)
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "تطبيق الإدارة والموظفين",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "اختر القسم الخاص بك للدخول الآمن",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            StaffRoleTile(
                title = "المحاسب والتوصيل",
                subtitle = "الطلبات الجديدة، الفواتير، التحويل للسائق، العهدة",
                icon = Icons.Rounded.ReceiptLong,
                accent = StatusInfo,
                badge = if (openDeliveryCount > 0) "$openDeliveryCount" else null,
                onClick = { onSelectRole(StaffRole.CASHIER) },
                testTag = "role_cashier"
            )
        }
        item {
            StaffRoleTile(
                title = "السائق",
                subtitle = "طلباتك، الخريطة، مشاركة الموقع، تحصيل المبالغ",
                icon = Icons.Rounded.DeliveryDining,
                accent = BrandOrange,
                badge = null,
                onClick = { onSelectRole(StaffRole.DRIVER) },
                testTag = "role_driver"
            )
        }
        item {
            StaffRoleTile(
                title = "شاشة المطبخ",
                subtitle = "طلبات الطاولات المفتوحة ورسائل الزبائن",
                icon = Icons.Rounded.SoupKitchen,
                accent = StatusWarning,
                badge = if (openKitchenCount + unansweredMsgCount > 0) "${openKitchenCount + unansweredMsgCount}" else null,
                onClick = { onSelectRole(StaffRole.KITCHEN) },
                testTag = "role_kitchen"
            )
        }
        item {
            StaffRoleTile(
                title = "مركز الإدارة الكامل",
                subtitle = "الأصناف والصور، الأقسام، العروض، الأسعار، الطلبات",
                icon = Icons.Rounded.AdminPanelSettings,
                accent = StatusSuccess,
                badge = null,
                onClick = { onSelectRole(StaffRole.ADMIN) },
                testTag = "role_admin"
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StaffMiniTile(
                    title = "تقرير اليوم",
                    icon = Icons.Rounded.BarChart,
                    accent = Color(0xFF8E24AA),
                    onClick = { onSelectRole(StaffRole.REPORTS) },
                    modifier = Modifier.weight(1f)
                )
                StaffMiniTile(
                    title = "الإعدادات والحساب",
                    icon = Icons.Rounded.Settings,
                    accent = MaterialTheme.colorScheme.primary,
                    onClick = { onSelectRole(StaffRole.SETTINGS) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun StaffRoleTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    badge: String?,
    onClick: () -> Unit,
    testTag: String
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(30.dp))
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (badge != null) {
                Surface(color = StatusDanger, shape = RoundedCornerShape(16.dp)) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StaffMiniTile(
    title: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(26.dp))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun StaffPinGate(
    title: String,
    recoveryTarget: String = "admin", // "admin" or "cashier"
    registeredEmail: String = "",
    onRequestResetCode: (email: String, onResult: (code: String?, error: String?) -> Unit) -> Unit = { _, cb -> cb(null, null) },
    onResetPinWithCode: (code: String, newPin: String, target: String, onResult: (String?) -> Unit) -> Unit = { _, _, _, cb -> cb(null) },
    onBack: () -> Unit,
    onVerify: (String) -> Boolean
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var showRecovery by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
            }
            Text(title, style = MaterialTheme.typography.titleLarge)
        }
        Spacer(modifier = Modifier.weight(0.32f))
        Card(
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(44.dp))
                Text(title, style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "أدخل الرقم السري الخاص بك للمتابعة",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = FormatAndJson.normalizeDigits(it); error = null },
                    label = { Text("الرقم السري") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("staff_pin_input")
                )
                if (error != null) {
                    Text(error!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                Button(
                    onClick = {
                        if (!onVerify(pin)) {
                            error = "الرقم السري غير صحيح"
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("staff_pin_submit")
                ) {
                    Text("دخول")
                }
                TextButton(
                    onClick = { showRecovery = true },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("forgot_pin_button")
                ) {
                    Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("نسيت الرقم السري؟ استعادة بالبريد")
                }
            }
        }
        Spacer(modifier = Modifier.weight(0.68f))
    }

    if (showRecovery) {
        PinRecoveryDialog(
            registeredEmail = registeredEmail,
            targetRole = recoveryTarget,
            onRequestCode = onRequestResetCode,
            onOpenEmailDraft = { email, code ->
                ExternalIntents.sendEmailDraft(
                    context = context,
                    toEmail = email,
                    subject = "رمز استعادة دخول إدارة دريم سيتي",
                    body = "رمز التحقق المؤقت لإعادة تعيين الرقم السري هو: $code\nصالح لمدة 10 دقائق."
                )
            },
            onConfirmReset = { code, newPin, cb ->
                onResetPinWithCode(code, newPin, recoveryTarget) { err ->
                    cb(err)
                    if (err == null) showRecovery = false
                }
            },
            onDismiss = { showRecovery = false }
        )
    }
}

@Composable
private fun PinRecoveryDialog(
    registeredEmail: String,
    targetRole: String,
    onRequestCode: (email: String, onResult: (code: String?, error: String?) -> Unit) -> Unit,
    onOpenEmailDraft: (email: String, code: String) -> Unit,
    onConfirmReset: (code: String, newPin: String, onResult: (String?) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    var emailInput by remember { mutableStateOf("") }
    var generatedCode by remember { mutableStateOf<String?>(null) }
    var codeInput by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var statusError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (targetRole == "cashier") "استعادة رمز المحاسب" else "استعادة رمز الإدارة")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (registeredEmail.isBlank()) {
                    Text(
                        text = "لم يتم ربط حساب بريد إلكتروني للاستعادة بعد. بعد الدخول لإعدادات الإدارة أضف بريدك الإلكتروني لتفعيل الاستعادة.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else if (generatedCode == null) {
                    Text(
                        text = "أدخل البريد الإلكتروني المسجل في النظام لإصدار رمز تحقق مؤقت.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = { emailInput = it; statusError = null },
                        label = { Text("البريد الإلكتروني") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onRequestCode(emailInput) { code, err ->
                                if (err != null) {
                                    statusError = err
                                } else {
                                    generatedCode = code
                                    statusError = null
                                }
                            }
                        },
                        enabled = emailInput.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text("إصدار رمز التحقق")
                    }
                } else {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "تم إصدار رمز التحقق المؤقت بنجاح.",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "اضغط الزر بالأسفل لإرسال الرمز إلى بريدك المسجل أو حفظه في مسودة البريد.",
                                style = MaterialTheme.typography.bodySmall
                            )
                            OutlinedButton(
                                onClick = { onOpenEmailDraft(registeredEmail, generatedCode!!) },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("إرسال الرمز لبريدي الإلكتروني")
                            }
                        }
                    }
                    OutlinedTextField(
                        value = codeInput,
                        onValueChange = { codeInput = FormatAndJson.normalizeDigits(it); statusError = null },
                        label = { Text("أدخل رمز التحقق (6 أرقام)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = { newPin = FormatAndJson.normalizeDigits(it); statusError = null },
                        label = { Text("الرقم السري الجديد") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onConfirmReset(codeInput, newPin) { err ->
                                statusError = err
                            }
                        },
                        enabled = codeInput.length >= 6 && newPin.length >= 4,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text("تأكيد وتحديث الرمز")
                    }
                }
                if (statusError != null) {
                    Text(statusError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إغلاق") }
        }
    )
}

@Composable
fun KitchenScreen(
    orders: List<OrderEntity>,
    kitchenMessages: List<KitchenMessageEntity>,
    onBack: () -> Unit,
    onLogout: () -> Unit,
    onTestSound: () -> Unit,
    onUpdateStage: (String, OrderStage) -> Unit,
    onClearClosed: () -> Unit,
    onReplyMessage: (KitchenMessageEntity, String) -> Unit
) {
    BackHandler(onBack = onBack)

    val openTables = remember(orders) {
        orders.filter { it.type == "table" && it.status != OrderStage.CLOSED.key }
    }
    val closedCount = remember(orders) { orders.count { it.status == OrderStage.CLOSED.key } }
    val newCount = remember(openTables) { openTables.count { it.status == OrderStage.NEW.key } }
    val openTotal = remember(openTables) { openTables.sumOf { it.subtotal } }
    val now = System.currentTimeMillis()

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
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                    Text("شاشة المطبخ", style = MaterialTheme.typography.titleLarge)
                }
                Row {
                    IconButton(onClick = onTestSound) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = "اختبار التنبيه", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = onLogout) {
                        Icon(Icons.Rounded.Logout, contentDescription = "خروج")
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                KpiMiniCard("جديدة", "$newCount", StatusDanger, Modifier.weight(1f))
                KpiMiniCard("طاولات مفتوحة", "${openTables.size}", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                KpiMiniCard("إجمالي المفتوح", FormatAndJson.formatPrice(openTotal), StatusSuccess, Modifier.weight(1.2f))
            }
        }

        item { SectionHeader(title = "طلبات الطاولات") }

        if (openTables.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Rounded.SoupKitchen,
                    title = "لا توجد طلبات طاولات مفتوحة",
                    subtitle = "ستظهر هنا طلبات «داخل المطعم» فور إرسالها مع تنبيه صوتي"
                )
            }
        } else {
            items(openTables, key = { it.id }) { order ->
                val stage = OrderStage.fromKey(order.status)
                val waitMin = ((now - order.updatedAt).coerceAtLeast(0L) / 60_000L).toInt()
                val waitColor = when {
                    stage == OrderStage.READY -> StatusSuccess
                    waitMin >= 20 -> StatusDanger
                    waitMin >= 10 -> StatusWarning
                    else -> StatusSuccess
                }
                val lines = remember(order.itemsJson) { FormatAndJson.parseOrderItems(order.itemsJson) }

                Card(
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(
                        width = if (stage == OrderStage.NEW) 2.dp else 1.dp,
                        color = if (stage == OrderStage.NEW) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    ),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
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
                            Text("طاولة ${order.tableNumber}", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                            StatusPill(stage = stage)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(color = waitColor.copy(alpha = 0.16f), shape = RoundedCornerShape(12.dp)) {
                                Text(
                                    text = "انتظار $waitMin دقيقة",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = waitColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            if (order.addedMore) {
                                Surface(color = Color(0xFF7A1E33), shape = RoundedCornerShape(12.dp)) {
                                    Text(
                                        text = "إضافة على الطاولة",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                        lines.forEach {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("• ${it.name} × ${it.quantity}", style = MaterialTheme.typography.bodyMedium)
                                Text(FormatAndJson.formatPriceYr(it.price * it.quantity), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("المجموع", style = MaterialTheme.typography.titleSmall)
                            Text(FormatAndJson.formatPriceYr(order.subtotal), style = MaterialTheme.typography.titleMedium, color = StatusSuccess)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            if (stage != OrderStage.READY) {
                                Button(
                                    onClick = { onUpdateStage(order.id, OrderStage.READY) },
                                    colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("جاهز للتقديم")
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { onUpdateStage(order.id, OrderStage.NEW) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Text("رجّعه للمطبخ")
                                }
                            }
                            Button(
                                onClick = { onUpdateStage(order.id, OrderStage.CLOSED) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7A1E33), contentColor = Color.White),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Text("دفع وإغلاق")
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            SectionHeader(title = "رسائل الطاولات (${kitchenMessages.count { it.reply.isBlank() }} بدون رد)")
        }
        items(kitchenMessages, key = { "km_${it.id}" }) { msg ->
            var replyDraft by remember(msg.id) { mutableStateOf("") }
            Card(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, if (msg.reply.isBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("طاولة ${msg.tableNumber}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        Text(FormatAndJson.formatTime(msg.createdAt), style = MaterialTheme.typography.labelSmall)
                    }
                    Text(msg.text, style = MaterialTheme.typography.bodyLarge)
                    if (msg.reply.isNotBlank()) {
                        Text(
                            text = "تم الرد: ${msg.reply}",
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusSuccess
                        )
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = replyDraft,
                                onValueChange = { replyDraft = it },
                                placeholder = { Text("اكتب الرد…") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    if (replyDraft.isNotBlank()) {
                                        onReplyMessage(msg, replyDraft)
                                        replyDraft = ""
                                    }
                                },
                                enabled = replyDraft.isNotBlank(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.heightIn(min = 50.dp)
                            ) {
                                Icon(Icons.Rounded.Send, contentDescription = "رد")
                            }
                        }
                    }
                }
            }
        }

        if (closedCount > 0) {
            item {
                OutlinedButton(
                    onClick = onClearClosed,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text("امسح الحسابات المغلقة ($closedCount)")
                }
            }
        }
    }
}

@Composable
fun KpiMiniCard(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .width(24.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = color,
                maxLines = 1
            )
        }
    }
}
