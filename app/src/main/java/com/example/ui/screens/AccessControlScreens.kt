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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SoupKitchen
import androidx.compose.material.icons.rounded.Storefront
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.AppSettingsEntity
import com.example.data.local.StaffAccessRequestEntity
import com.example.ui.components.DreamCityLogoBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.util.FormatAndJson

fun roleLabelAr(role: String): String = when (role) {
    "cashier" -> "محاسب"
    "driver" -> "سائق"
    "kitchen" -> "مطبخ"
    else -> role
}

@Composable
fun StaffApprovalGateScreen(
    activeRequest: StaffAccessRequestEntity?,
    onSubmitRequest: (name: String, role: String, phone: String) -> Unit,
    onResetRequest: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("driver") } // "cashier", "driver", "kitchen"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        DreamCityLogoBadge(size = 90.dp)
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "عمليات دريم سيتي",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(16.dp))

        when (activeRequest?.status) {
            "pending" -> {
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
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(StatusWarning.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.HourglassTop, contentDescription = null, tint = StatusWarning, modifier = Modifier.size(34.dp))
                        }
                        Text("بانتظار موافقة الإدارة", style = MaterialTheme.typography.titleLarge, color = StatusWarning)
                        Text(
                            text = "تم إرسال طلب دخول باسم «${activeRequest.staffName}» بصفة (${roleLabelAr(activeRequest.role)}).\nسيفتح التطبيق تلقائياً فور موافقة المدير من تطبيق مدير دريم سيتي.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedButton(onClick = onResetRequest, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("إلغاء وتغيير البيانات")
                        }
                    }
                }
            }

            "rejected", "revoked" -> {
                val revoked = activeRequest.status == "revoked"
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
                        Text(
                            text = if (revoked) "تم إيقاف صلاحيتك من الإدارة" else "تم رفض طلب الدخول",
                            style = MaterialTheme.typography.titleLarge,
                            color = StatusDanger,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "تواصل مع مدير المطعم لإعادة تفعيل حسابك.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Button(onClick = onResetRequest, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("إرسال طلب جديد")
                        }
                    }
                }
            }

            else -> {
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
                            Text("طلب إذن دخول من الإدارة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "لأمان المطعم، لا يمكن الدخول إلا بعد موافقة المدير من تطبيق مدير دريم سيتي.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("الاسم الكامل") },
                            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("access_name_input")
                        )
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = FormatAndJson.normalizeDigits(it) },
                            label = { Text("رقم الجوال") },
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
                                    Text(label)
                                }
                            }
                        }

                        Button(
                            onClick = { onSubmitRequest(name, role, phone) },
                            enabled = name.isNotBlank(),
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
    accessRequests: List<StaffAccessRequestEntity>,
    onSaveSettings: (AppSettingsEntity) -> Unit,
    onApproveRequest: (StaffAccessRequestEntity, assignedPin: String) -> Unit,
    onUpdateStatus: (StaffAccessRequestEntity, newStatus: String) -> Unit,
    onDeleteRequest: (StaffAccessRequestEntity) -> Unit
) {
    var customerEnabled by remember(settings.customerAppEnabled) { mutableStateOf(settings.customerAppEnabled) }
    var closedMsg by remember(settings.customerClosedMessage) { mutableStateOf(settings.customerClosedMessage) }
    var staffEnabled by remember(settings.staffAppEnabled) { mutableStateOf(settings.staffAppEnabled) }
    var deliveryEnabled by remember(settings.deliveryEnabled) { mutableStateOf(settings.deliveryEnabled) }
    var deliveryOnly by remember(settings.deliveryOnly) { mutableStateOf(settings.deliveryOnly) }

    val pending = remember(accessRequests) { accessRequests.filter { it.status == "pending" } }
    val others = remember(accessRequests) { accessRequests.filter { it.status != "pending" } }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DreamCityLogoBadge(size = 48.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text("مركز التحكم بالثلاث تطبيقات", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    Text("تحكم كامل بالزبائن والعمليات وصلاحيات الموظفين", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // KPI Summary
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KpiMiniCard("طلبات إذن", "${pending.size}", StatusWarning, Modifier.weight(1f))
                KpiMiniCard("موظفون نشطون", "${accessRequests.count { it.status == "approved" }}", StatusSuccess, Modifier.weight(1f))
                KpiMiniCard("تطبيق الزبون", if (settings.customerAppEnabled) "مفتوح" else "مغلق", if (settings.customerAppEnabled) StatusSuccess else StatusDanger, Modifier.weight(1f))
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
                                )
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تطبيق التغييرات على كل التطبيقات")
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
                    text = "لا توجد طلبات إذن جديدة حالياً. عندما يفتح أي محاسب أو سائق تطبيق عمليات دريم سيتي سيظهر طلبه هنا للموافقة.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(pending, key = { "pend_${it.id}" }) { req ->
                var pinDraft by remember(req.id) { mutableStateOf("") }
                Card(
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.5.dp, StatusWarning),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(req.staffName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("${roleLabelAr(req.role)} • ${req.phone.ifBlank { "بدون رقم" }} • ${FormatAndJson.formatTime(req.createdAt)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Surface(color = StatusWarning.copy(alpha = 0.18f), shape = RoundedCornerShape(12.dp)) {
                                Text("بانتظار الموافقة", style = MaterialTheme.typography.labelSmall, color = StatusWarning, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }
                        if (req.role == "driver") {
                            OutlinedTextField(
                                value = pinDraft,
                                onValueChange = { pinDraft = FormatAndJson.normalizeDigits(it) },
                                label = { Text("تعيين رقم سري للسائق (اختياري)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onApproveRequest(req, pinDraft) },
                                colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("موافقة ومنح إذن")
                            }
                            OutlinedButton(
                                onClick = { onUpdateStatus(req, "rejected") },
                                modifier = Modifier.weight(0.7f).heightIn(min = 48.dp)
                            ) {
                                Text("رفض", color = StatusDanger)
                            }
                        }
                    }
                }
            }
        }

        // Approved / Revoked Staff List
        if (others.isNotEmpty()) {
            item { SectionHeader(title = "سجل صلاحيات الموظفين (${others.size})") }
            items(others, key = { "staff_${it.id}" }) { req ->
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
                                Text("${roleLabelAr(req.role)}${if (req.phone.isNotBlank()) " • ${req.phone}" else ""}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Surface(color = badgeColor.copy(alpha = 0.16f), shape = RoundedCornerShape(12.dp)) {
                                Text(badgeText, style = MaterialTheme.typography.labelSmall, color = badgeColor, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (isApproved) {
                                OutlinedButton(
                                    onClick = { onUpdateStatus(req, "revoked") },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) { Text("إيقاف فوري", color = BrandOrange) }
                            } else {
                                Button(
                                    onClick = { onUpdateStatus(req, "approved") },
                                    colors = ButtonDefaults.buttonColors(containerColor = StatusInfo),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) { Text("إعادة تفعيل") }
                            }
                            IconButton(onClick = { onDeleteRequest(req) }) {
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
