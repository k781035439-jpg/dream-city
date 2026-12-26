package com.example.ui.screens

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SoupKitchen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.cloud.CloudStaffRequest
import com.example.data.cloud.DEFAULT_WEB_MENU_URL
import com.example.data.local.AppSettingsEntity
import com.example.ui.components.DreamCityLogoBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.util.ExternalIntents
import com.example.util.FormatAndJson

fun roleLabelAr(role: String): String = when (role) {
    "cashier" -> "محاسب"
    "driver" -> "سائق"
    "kitchen" -> "مطبخ"
    else -> role
}

@Composable
fun StaffApprovalGateScreen(
    verifiedEmail: String,
    activeRequest: CloudStaffRequest?,
    onSubmitRequest: (name: String, role: String, phone: String, isResubmitFromRejected: Boolean) -> Unit,
    onSignOut: () -> Unit
) {
    var name by remember(activeRequest?.staffName) { mutableStateOf(activeRequest?.staffName.orEmpty()) }
    var phone by remember(activeRequest?.phone) { mutableStateOf(activeRequest?.phone.orEmpty()) }
    var role by remember(activeRequest?.role) { mutableStateOf(activeRequest?.role?.ifBlank { "driver" } ?: "driver") }
    var showResubmitForm by remember { mutableStateOf(false) }

    val cleanPhoneDigits = remember(phone) { phone.filter { it.isDigit() } }
    val nameValid = name.trim().length >= 2
    val phoneValid = cleanPhoneDigits.length >= 6

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        DreamCityLogoBadge(size = 86.dp)
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "عمليات دريم سيتي",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        if (verifiedEmail.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = StatusSuccess, modifier = Modifier.size(16.dp))
                Text(
                    text = verifiedEmail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))

        when {
            activeRequest?.status == "pending" -> {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.5.dp, StatusWarning),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(66.dp)
                                .clip(CircleShape)
                                .background(StatusWarning.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.HourglassTop, contentDescription = null, tint = StatusWarning, modifier = Modifier.size(34.dp))
                        }
                        Text("بانتظار موافقة الإدارة أونلاين", style = MaterialTheme.typography.titleLarge, color = StatusWarning, textAlign = TextAlign.Center)
                        Text(
                            text = "تم إرسال طلب دخول باسم «${activeRequest.staffName}»\nالدور المطلوب: ${roleLabelAr(activeRequest.role)}\nالجوال: ${activeRequest.phone}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "متصل مباشرة بالإنترنت — سيفتح التطبيق تلقائياً فور موافقة المدير من تطبيق «مدير دريم سيتي».",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedButton(onClick = onSignOut, modifier = Modifier.heightIn(min = 48.dp)) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تغيير حساب Google")
                        }
                    }
                }
            }

            activeRequest?.status == "revoked" -> {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.5.dp, StatusDanger),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Block, contentDescription = null, tint = StatusDanger, modifier = Modifier.size(50.dp))
                        Text("تم إيقاف صلاحيتك من الإدارة", style = MaterialTheme.typography.titleLarge, color = StatusDanger, textAlign = TextAlign.Center)
                        Text(
                            text = "لا يمكن إعادة إرسال الطلب من نفس الحساب الموقوف. تواصل مع مدير المطعم لإعادة تفعيل حسابك.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        OutlinedButton(onClick = onSignOut, modifier = Modifier.heightIn(min = 48.dp)) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تسجيل الخروج")
                        }
                    }
                }
            }

            activeRequest?.status == "rejected" && !showResubmitForm -> {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.5.dp, StatusDanger),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Block, contentDescription = null, tint = StatusDanger, modifier = Modifier.size(48.dp))
                        Text("تم رفض طلب الدخول", style = MaterialTheme.typography.titleLarge, color = StatusDanger, textAlign = TextAlign.Center)
                        Text(
                            text = "يمكنك تصحيح بياناتك وإعادة إرسال الطلب للإدارة أو التواصل مع المدير.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Button(onClick = { showResubmitForm = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            Text("تعديل البيانات وإعادة الإرسال")
                        }
                        OutlinedButton(onClick = onSignOut, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("تغيير حساب Google")
                        }
                    }
                }
            }

            else -> {
                val isResubmit = activeRequest?.status == "rejected"
                Card(
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (isResubmit) "إعادة إرسال طلب إذن الدخول" else "طلب إذن دخول من الإدارة",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "لأمان المطعم، يُربط هذا الطلب بحساب Google الموثّق الخاص بك ولا يفتح التطبيق إلا بعد موافقة المدير أونلاين.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("الاسم الكامل") },
                            isError = name.isNotBlank() && !nameValid,
                            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("access_name_input")
                        )
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = FormatAndJson.normalizeDigits(it) },
                            label = { Text("رقم الجوال (6 أرقام على الأقل)") },
                            isError = phone.isNotBlank() && !phoneValid,
                            leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("access_phone_input")
                        )

                        Text("نوع الصلاحية المطلوبة", style = MaterialTheme.typography.labelLarge)
                        val roles = listOf(
                            Triple("cashier", "محاسب", Icons.Rounded.ReceiptLong),
                            Triple("driver", "سائق", Icons.Rounded.DeliveryDining),
                            Triple("kitchen", "مطبخ", Icons.Rounded.SoupKitchen)
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            roles.forEachIndexed { idx, (key, label, icon) ->
                                SegmentedButton(
                                    selected = role == key,
                                    onClick = { role = key },
                                    shape = SegmentedButtonDefaults.itemShape(idx, roles.size),
                                    icon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                ) {
                                    Text(label, maxLines = 1)
                                }
                            }
                        }

                        Button(
                            onClick = {
                                showResubmitForm = false
                                onSubmitRequest(name.trim(), role, cleanPhoneDigits, isResubmit)
                            },
                            enabled = nameValid && phoneValid,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("request_access_button")
                        ) {
                            Text("إرسال طلب إذن الدخول")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminControlHubScreen(
    settings: AppSettingsEntity,
    menuWebUrl: String,
    accessRequests: List<CloudStaffRequest>,
    onSaveSettings: (AppSettingsEntity, String) -> Unit,
    onUpdateStaffStatus: (uid: String, newStatus: String, newRole: String?) -> Unit,
    onDeleteStaffRequest: (uid: String) -> Unit,
    onSignOut: () -> Unit,
    adminEmail: String = "",
    cloudError: String? = null,
    menuItemsCount: Int = 0,
    onSyncAllMenuToCloud: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var customerEnabled by remember(settings.customerAppEnabled) { mutableStateOf(settings.customerAppEnabled) }
    var closedMsg by remember(settings.customerClosedMessage) { mutableStateOf(settings.customerClosedMessage) }
    var staffEnabled by remember(settings.staffAppEnabled) { mutableStateOf(settings.staffAppEnabled) }
    var deliveryEnabled by remember(settings.deliveryEnabled) { mutableStateOf(settings.deliveryEnabled) }
    var deliveryOnly by remember(settings.deliveryOnly) { mutableStateOf(settings.deliveryOnly) }
    var webUrlDraft by remember(menuWebUrl) { mutableStateOf(menuWebUrl.ifBlank { DEFAULT_WEB_MENU_URL }) }

    val pending = remember(accessRequests) { accessRequests.filter { it.status == "pending" } }
    val others = remember(accessRequests) { accessRequests.filter { it.status != "pending" } }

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
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    DreamCityLogoBadge(size = 48.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("مركز التحكم السحابي", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                        Text("مرتبط أونلاين بكل التطبيقات الثلاثة", style = MaterialTheme.typography.bodySmall, color = StatusSuccess)
                    }
                }
                IconButton(onClick = onSignOut) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "تسجيل خروج الإدارة", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Admin Cloud Account & Permission Status Banner
        if (adminEmail.isNotBlank() || cloudError != null) {
            item {
                val hasError = cloudError != null
                Card(
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.2.dp, if (hasError) StatusDanger else StatusSuccess.copy(alpha = 0.7f)),
                    colors = CardDefaults.cardColors(
                        containerColor = if (hasError) StatusDanger.copy(alpha = 0.12f) else StatusSuccess.copy(alpha = 0.10f)
                    )
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (hasError) "تنبيه: صلاحية التحكم السحابي غير مفعّلة" else "التحكم السحابي متصل ونشط",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (hasError) StatusDanger else StatusSuccess
                                )
                                if (adminEmail.isNotBlank()) {
                                    Text(
                                        text = "الحساب الحالي: $adminEmail",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (hasError) {
                                OutlinedButton(
                                    onClick = onSignOut,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("تبديل الحساب", color = StatusDanger)
                                }
                            }
                        }
                        if (!cloudError.isNullOrBlank()) {
                            Text(
                                text = cloudError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // KPI Summary
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KpiMiniCard("طلبات إذن", "${pending.size}", StatusWarning, Modifier.weight(1f))
                KpiMiniCard("تطبيق العمليات", if (staffEnabled) "مفتوح" else "مغلق", if (staffEnabled) StatusSuccess else StatusDanger, Modifier.weight(1f))
                KpiMiniCard("تطبيق الزبون", if (customerEnabled) "مفتوح" else "مغلق", if (customerEnabled) StatusSuccess else StatusDanger, Modifier.weight(1f))
            }
        }

        if (onSyncAllMenuToCloud != null && menuItemsCount > 0) {
            item {
                OutlinedButton(
                    onClick = onSyncAllMenuToCloud,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("sync_all_menu_cloud_button")
                ) {
                    Icon(Icons.Rounded.CloudDone, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("مزامنة كل أصناف المنيو ($menuItemsCount) إلى تطبيق الزبون")
                }
            }
        }

        // Shareable Online Web Menu Link Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, StatusInfo.copy(alpha = 0.65f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Link, contentDescription = null, tint = StatusInfo)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("رابط المنيو الإلكتروني (للزبائن بدون تطبيق)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    OutlinedTextField(
                        value = webUrlDraft,
                        onValueChange = { webUrlDraft = it },
                        label = { Text("رابط المنيو") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val waPart = if (settings.whatsappNumber.isNotBlank()) "?wa=${settings.whatsappNumber.filter { it.isDigit() }}" else ""
                                val finalLink = webUrlDraft.trim().ifBlank { DEFAULT_WEB_MENU_URL } + waPart
                                ExternalIntents.shareText(
                                    context,
                                    "مشاركة رابط منيو دريم سيتي",
                                    "تصفح منيو ${settings.restaurantName} واطلب مباشرة من الرابط:\n$finalLink"
                                )
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("مشاركة الرابط")
                        }
                        OutlinedButton(
                            onClick = { ExternalIntents.openUrl(context, webUrlDraft.trim().ifBlank { DEFAULT_WEB_MENU_URL }) },
                            modifier = Modifier.weight(0.7f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("فتح")
                        }
                    }
                }
            }
        }

        // Global App Control Switches
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(title = "التحكم في التطبيقات والخدمات")

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("تطبيق الزبون (دريم سيتي)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("إيقاف مؤقت يغلق المنيو أمام الزبائن فوراً", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = customerEnabled, onCheckedChange = { customerEnabled = it })
                    }

                    if (!customerEnabled) {
                        OutlinedTextField(
                            value = closedMsg,
                            onValueChange = { closedMsg = it },
                            label = { Text("رسالة الإغلاق المؤقت للزبون") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("تطبيق العمليات (المحاسب والسائق)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("تعطيل التطبيق مؤقتاً لجميع الموظفين", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = staffEnabled, onCheckedChange = { staffEnabled = it })
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("تفعيل خدمة التوصيل", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = deliveryEnabled, onCheckedChange = { deliveryEnabled = it })
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("إيقاف طلبات الطاولات (التوصيل فقط)", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = deliveryOnly, onCheckedChange = { deliveryOnly = it })
                    }

                    Button(
                        onClick = {
                            onSaveSettings(
                                settings.copy(
                                    customerAppEnabled = customerEnabled,
                                    customerClosedMessage = closedMsg.trim().ifBlank { "المطعم مغلق مؤقتاً، نعود لخدمتكم قريباً" },
                                    staffAppEnabled = staffEnabled,
                                    deliveryEnabled = deliveryEnabled,
                                    deliveryOnly = deliveryOnly
                                ),
                                webUrlDraft.trim().ifBlank { DEFAULT_WEB_MENU_URL }
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("حفظ ونشر التغييرات عبر الإنترنت")
                    }
                }
            }
        }

        // Pending Access Requests
        item {
            SectionHeader(title = "طلبات إذن الدخول المعلقة (${pending.size})")
        }
        if (pending.isEmpty()) {
            item {
                Text(
                    text = "لا توجد طلبات إذن جديدة حالياً. أي محاسب أو سائق أو موظف مطبخ يسجل دخوله في تطبيق «عمليات دريم سيتي» سيظهر طلبه هنا فوراً مع إيميله الموثّق.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(pending, key = { "pend_${it.uid}" }) { req ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.5.dp, StatusWarning),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(req.staffName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("${roleLabelAr(req.role)} • ${req.phone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                if (req.email.isNotBlank()) {
                                    Text(req.email, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Surface(color = StatusWarning.copy(alpha = 0.18f), shape = RoundedCornerShape(12.dp)) {
                                Text("معلّق", style = MaterialTheme.typography.labelSmall, color = StatusWarning, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onUpdateStaffStatus(req.uid, "approved", req.role) },
                                colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("موافقة ومنح إذن")
                            }
                            OutlinedButton(
                                onClick = { onUpdateStaffStatus(req.uid, "rejected", req.role) },
                                modifier = Modifier.weight(0.6f).heightIn(min = 48.dp)
                            ) {
                                Text("رفض", color = StatusDanger)
                            }
                        }
                    }
                }
            }
        }

        // Approved / Revoked Staff List with Live Role Switch
        if (others.isNotEmpty()) {
            item { SectionHeader(title = "سجل صلاحيات الموظفين (${others.size})") }
            items(others, key = { "staff_${it.uid}" }) { req ->
                val isApproved = req.status == "approved"
                val badgeColor = when (req.status) {
                    "approved" -> StatusSuccess
                    "revoked" -> BrandOrange
                    else -> StatusDanger
                }
                val badgeText = when (req.status) {
                    "approved" -> "مفعّل"
                    "revoked" -> "موقوف"
                    else -> "مرفوض"
                }
                Card(
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(req.staffName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("${roleLabelAr(req.role)} • ${req.phone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (req.email.isNotBlank()) {
                                    Text(req.email, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Surface(color = badgeColor.copy(alpha = 0.16f), shape = RoundedCornerShape(12.dp)) {
                                Text(badgeText, style = MaterialTheme.typography.labelSmall, color = badgeColor, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                            }
                        }
                        if (isApproved) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("cashier" to "محاسب", "driver" to "سائق", "kitchen" to "مطبخ").forEach { (rKey, rLabel) ->
                                    FilterChip(
                                        selected = req.role == rKey,
                                        onClick = { onUpdateStaffStatus(req.uid, "approved", rKey) },
                                        label = { Text(rLabel) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (isApproved) {
                                OutlinedButton(
                                    onClick = { onUpdateStaffStatus(req.uid, "revoked", req.role) },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) { Text("إيقاف فوري", color = BrandOrange) }
                            } else {
                                Button(
                                    onClick = { onUpdateStaffStatus(req.uid, "approved", req.role) },
                                    colors = ButtonDefaults.buttonColors(containerColor = StatusInfo),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) { Text("إعادة تفعيل") }
                            }
                            IconButton(onClick = { onDeleteStaffRequest(req.uid) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "حذف ${req.staffName}", tint = StatusDanger)
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
