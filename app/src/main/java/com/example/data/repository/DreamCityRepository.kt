package com.example.data.repository

import android.content.Context
import com.example.data.cloud.CloudDriver
import com.example.data.cloud.CloudMenuItem
import com.example.data.cloud.CloudOrder
import com.example.data.cloud.CloudOrderMessage
import com.example.data.cloud.CloudRestaurantConfig
import com.example.data.cloud.CloudTableMessage
import com.example.data.cloud.cloudStageToLocalKey
import com.example.data.cloud.stableCloudLongId
import com.example.data.local.AppSettingsEntity
import com.example.data.local.CartItemEntity
import com.example.data.local.DreamCityDatabase
import com.example.data.local.DriverEntity
import com.example.data.local.KitchenMessageEntity
import com.example.data.local.MenuItemEntity
import com.example.data.local.OrderEntity
import com.example.data.local.OrderMessageEntity
import com.example.data.local.StaffAccessRequestEntity
import com.example.data.model.DailyReportSummary
import com.example.data.model.OrderLineItem
import com.example.data.model.OrderStage
import com.example.util.FormatAndJson
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class DreamCityRepository(private val db: DreamCityDatabase) {

    val menuItems: Flow<List<MenuItemEntity>> = db.menuDao().observeAll()
    val cartItems: Flow<List<CartItemEntity>> = db.cartDao().observeAll()
    val orders: Flow<List<OrderEntity>> = db.orderDao().observeAll()
    val allOrderMessages: Flow<List<OrderMessageEntity>> = db.orderMessageDao().observeAll()
    val kitchenMessages: Flow<List<KitchenMessageEntity>> = db.kitchenMessageDao().observeAll()
    val drivers: Flow<List<DriverEntity>> = db.driverDao().observeAll()
    val settings: Flow<AppSettingsEntity?> = db.settingsDao().observeSettings()
    val staffAccessRequests: Flow<List<StaffAccessRequestEntity>> = db.staffAccessDao().observeAll()

    suspend fun seedIfNeeded(context: Context) {
        db.ensureSeeded(context)
    }

    fun observeOrder(id: String): Flow<OrderEntity?> = db.orderDao().observeById(id)

    fun observeOrderMessages(orderId: String): Flow<List<OrderMessageEntity>> =
        db.orderMessageDao().observeByOrder(orderId)

    fun observeKitchenMessagesForTable(tableNumber: String): Flow<List<KitchenMessageEntity>> =
        db.kitchenMessageDao().observeByTable(tableNumber)

    // Cart
    suspend fun addToCart(menuItemId: Int, delta: Int = 1) {
        val current = db.cartDao().getByItemId(menuItemId)?.quantity ?: 0
        val next = current + delta
        if (next <= 0) {
            db.cartDao().deleteItem(menuItemId)
        } else {
            db.cartDao().upsert(CartItemEntity(menuItemId, next.coerceAtMost(99)))
        }
    }

    suspend fun addBatchToCart(lines: List<Pair<Int, Int>>) {
        lines.forEach { (id, qty) ->
            if (qty > 0) addToCart(id, qty)
        }
    }

    suspend fun clearCart() {
        db.cartDao().clear()
    }

    // Menu CRUD (Admin)
    suspend fun addMenuItem(item: MenuItemEntity) = db.menuDao().insert(item)
    suspend fun updateMenuItem(item: MenuItemEntity) = db.menuDao().update(item)
    suspend fun deleteMenuItem(item: MenuItemEntity) = db.menuDao().delete(item)
    suspend fun renameCategory(oldName: String, newName: String) {
        if (oldName.isNotBlank() && newName.isNotBlank() && oldName != newName) {
            db.menuDao().renameCategory(oldName.trim(), newName.trim())
        }
    }
    suspend fun bulkAdjustPrices(percentDelta: Int) {
        val factor = 1.0 + (percentDelta / 100.0)
        if (factor > 0.1) {
            db.menuDao().bulkAdjustPrices(factor)
        }
    }
    suspend fun deleteOrder(orderId: String) {
        db.orderMessageDao().deleteByOrderId(orderId)
        db.orderDao().deleteById(orderId)
    }

    suspend fun upsertOrdersFromCloud(cloudOrders: List<CloudOrder>): Pair<Int, List<Pair<Int, OrderStage>>> {
        var newOrders = 0
        val stageUpdates = mutableListOf<Pair<Int, OrderStage>>()
        val now = System.currentTimeMillis()
        var maxNum = db.orderDao().getMaxOrderNumber() ?: 1000
        for (c in cloudOrders) {
            val orderId = c.orderCode.ifBlank { c.id }.trim()
            if (orderId.isEmpty()) continue
            val mappedStatus = cloudStageToLocalKey(c.stage)
            val existing = db.orderDao().getById(orderId)
            if (existing == null) {
                maxNum += 1
                val parsedItems = parseSummaryToLines(c.itemsSummary, c.subtotal.toInt())
                val createdMs = c.createdAt?.toDate()?.time ?: now
                val updatedMs = c.updatedAt?.toDate()?.time ?: createdMs
                db.orderDao().insert(
                    OrderEntity(
                        id = orderId,
                        orderNumber = maxNum,
                        type = if (c.type == "table") "table" else "delivery",
                        tableNumber = c.tableNumber,
                        customerName = c.customerName,
                        customerPhone = c.customerPhone,
                        address = c.address,
                        latitude = c.lat,
                        longitude = c.lng,
                        driverLat = c.driverLat,
                        driverLng = c.driverLng,
                        driverLocUpdatedAt = c.driverLocationUpdatedAt?.toDate()?.time ?: 0L,
                        itemsJson = FormatAndJson.serializeOrderItems(parsedItems),
                        subtotal = c.subtotal.toInt(),
                        deliveryFee = c.deliveryFee.toInt(),
                        status = mappedStatus,
                        driverName = c.assignedDriverName.orEmpty(),
                        transferred = !c.assignedDriverName.isNullOrBlank(),
                        createdAt = createdMs,
                        updatedAt = updatedMs
                    )
                )
                newOrders += 1
            } else {
                val nextDriver = c.assignedDriverName?.takeIf { it.isNotBlank() } ?: existing.driverName
                val nextDriverLat = c.driverLat ?: existing.driverLat
                val nextDriverLng = c.driverLng ?: existing.driverLng
                val nextLocAt = c.driverLocationUpdatedAt?.toDate()?.time ?: existing.driverLocUpdatedAt
                val nextFee = if (c.deliveryFee > 0L && c.deliveryFee.toInt() != existing.deliveryFee) c.deliveryFee.toInt() else existing.deliveryFee
                val changedStage = existing.status != mappedStatus
                val changedDriver = nextDriver != existing.driverName
                val changedLoc = nextDriverLat != existing.driverLat || nextDriverLng != existing.driverLng || nextLocAt != existing.driverLocUpdatedAt
                val changedFee = nextFee != existing.deliveryFee
                if (changedStage || changedDriver || changedLoc || changedFee) {
                    val updatedMs = c.updatedAt?.toDate()?.time ?: now
                    db.orderDao().update(
                        existing.copy(
                            status = mappedStatus,
                            driverName = nextDriver,
                            transferred = existing.transferred || nextDriver.isNotBlank(),
                            deliveryFee = nextFee,
                            driverLat = nextDriverLat,
                            driverLng = nextDriverLng,
                            driverLocUpdatedAt = nextLocAt,
                            updatedAt = updatedMs
                        )
                    )
                    if (changedStage) {
                        stageUpdates.add(existing.orderNumber to OrderStage.fromKey(mappedStatus))
                    }
                }
            }
        }
        return newOrders to stageUpdates
    }

    private fun parseSummaryToLines(summary: String, fallbackTotal: Int): List<OrderLineItem> {
        val rawLines = summary.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (rawLines.isEmpty()) {
            return listOf(OrderLineItem(name = "طلب", price = fallbackTotal.coerceAtLeast(0), quantity = 1))
        }
        val parsed = rawLines.map { line ->
            val parts = line.split("×")
            val name = parts.getOrNull(0)?.trim().orEmpty().ifBlank { line }
            val qty = parts.getOrNull(1)?.trim()?.toIntOrNull()?.coerceAtLeast(1) ?: 1
            OrderLineItem(name = name, price = 0, quantity = qty)
        }
        val totalQty = parsed.sumOf { it.quantity }.coerceAtLeast(1)
        val unitEstimate = (fallbackTotal.coerceAtLeast(0)) / totalQty
        return parsed.map { it.copy(price = unitEstimate) }
    }

    // Orders
    suspend fun placeOrder(
        type: String,
        tableNumber: String,
        customerName: String,
        customerPhone: String,
        address: String,
        latitude: Double?,
        longitude: Double?,
        accuracyMeters: Int,
        requestedDriver: String,
        lines: List<OrderLineItem>
    ): Pair<String, Boolean> {
        val now = System.currentTimeMillis()
        if (type == "table" && tableNumber.isNotBlank()) {
            val openOrder = db.orderDao().getOpenTableOrder(tableNumber.trim())
            if (openOrder != null) {
                val merged = FormatAndJson.parseOrderItems(openOrder.itemsJson).toMutableList()
                lines.forEach { newLine ->
                    val idx = merged.indexOfFirst { it.name == newLine.name && it.price == newLine.price }
                    if (idx >= 0) {
                        merged[idx] = merged[idx].copy(quantity = merged[idx].quantity + newLine.quantity)
                    } else {
                        merged.add(newLine)
                    }
                }
                val newSubtotal = merged.sumOf { it.price * it.quantity }
                db.orderDao().update(
                    openOrder.copy(
                        itemsJson = FormatAndJson.serializeOrderItems(merged),
                        subtotal = newSubtotal,
                        status = OrderStage.NEW.key,
                        addedMore = true,
                        updatedAt = now
                    )
                )
                db.orderMessageDao().insert(
                    OrderMessageEntity(
                        orderId = openOrder.id,
                        sender = "system",
                        channel = "cc",
                        text = "تمت إضافة أصناف جديدة على طلب الطاولة $tableNumber",
                        createdAt = now
                    )
                )
                db.cartDao().clear()
                return openOrder.id to true
            }
        }

        val nextNumber = (db.orderDao().getMaxOrderNumber() ?: 1000) + 1
        val orderId = "o_${UUID.randomUUID().toString().take(8)}"
        val subtotal = lines.sumOf { it.price * it.quantity }
        val defaultFee = if (type == "delivery") (db.settingsDao().getSettings()?.defaultDeliveryFee ?: 0) else 0
        val order = OrderEntity(
            id = orderId,
            orderNumber = nextNumber,
            type = type,
            tableNumber = if (type == "table") tableNumber.trim() else "",
            customerName = if (type == "delivery") customerName.trim() else "",
            customerPhone = if (type == "delivery") customerPhone.trim() else "",
            address = if (type == "delivery") address.trim() else "",
            latitude = if (type == "delivery") latitude else null,
            longitude = if (type == "delivery") longitude else null,
            accuracyMeters = if (type == "delivery") accuracyMeters else 0,
            itemsJson = FormatAndJson.serializeOrderItems(lines),
            subtotal = subtotal,
            deliveryFee = defaultFee,
            invoiceNumber = "",
            status = OrderStage.NEW.key,
            driverName = requestedDriver.trim(),
            transferred = false,
            driverAck = false,
            createdAt = now,
            updatedAt = now
        )
        db.orderDao().insert(order)
        db.orderMessageDao().insert(
            OrderMessageEntity(
                orderId = orderId,
                sender = "system",
                channel = "cc",
                text = if (type == "delivery") "تم استلام طلب التوصيل بنجاح" else "تم إرسال طلب الطاولة $tableNumber للمطبخ",
                createdAt = now
            )
        )
        db.cartDao().clear()
        return orderId to false
    }

    suspend fun updateOrderStage(orderId: String, newStage: OrderStage) {
        val order = db.orderDao().getById(orderId) ?: return
        val now = System.currentTimeMillis()
        db.orderDao().update(order.copy(status = newStage.key, updatedAt = now))
        val autoText = when (newStage) {
            OrderStage.NEW -> "تم إعادة الطلب للمطبخ"
            OrderStage.RECEIVED -> "تم استلام طلبك من المحاسب"
            OrderStage.PREPARING -> "طلبك يتجهز الآن"
            OrderStage.READY -> "طلبك جاهز للتقديم"
            OrderStage.OUT -> "الطلب خرج للتوصيل إليك"
            OrderStage.CLOSED -> "تم تسليم طلبك، شكراً لكم"
        }
        val channel = if (newStage == OrderStage.OUT || newStage == OrderStage.CLOSED) "cd" else "cc"
        db.orderMessageDao().insert(
            OrderMessageEntity(
                orderId = orderId,
                sender = "system",
                channel = "cc",
                text = autoText,
                createdAt = now
            )
        )
        if (channel == "cd" && order.driverName.isNotBlank()) {
            db.orderMessageDao().insert(
                OrderMessageEntity(
                    orderId = orderId,
                    sender = "system",
                    channel = "cd",
                    text = autoText,
                    createdAt = now
                )
            )
        }
    }

    suspend fun transferOrderToDriver(orderId: String, driverName: String, invoice: String, fee: Int): String? {
        val order = db.orderDao().getById(orderId) ?: return "الطلب غير موجود"
        if (driverName.isBlank() || invoice.isBlank()) {
            return "اختر السائق واكتب رقم الفاتورة ثم اضغط تحويل الطلب"
        }
        val now = System.currentTimeMillis()
        db.orderDao().update(
            order.copy(
                driverName = driverName.trim(),
                invoiceNumber = invoice.trim(),
                deliveryFee = fee.coerceAtLeast(0),
                transferred = true,
                driverAck = false,
                status = if (order.status == OrderStage.NEW.key) OrderStage.RECEIVED.key else order.status,
                updatedAt = now
            )
        )
        db.orderMessageDao().insert(
            OrderMessageEntity(
                orderId = orderId,
                sender = "system",
                channel = "cc",
                text = "تم تحويل الطلب للسائق $driverName (فاتورة: ${invoice.trim()})",
                createdAt = now
            )
        )
        return null
    }

    suspend fun driverAckOrder(orderId: String, driverName: String) {
        val order = db.orderDao().getById(orderId) ?: return
        val now = System.currentTimeMillis()
        db.orderDao().update(order.copy(driverAck = true, updatedAt = now))
        db.orderMessageDao().insert(
            OrderMessageEntity(
                orderId = orderId,
                sender = "system",
                channel = "cd",
                text = "استلم السائق $driverName الفاتورة",
                createdAt = now
            )
        )
    }

    suspend fun driverConfirmDelivery(orderId: String, collectedAmount: Int) {
        val order = db.orderDao().getById(orderId) ?: return
        val now = System.currentTimeMillis()
        val amount = collectedAmount.coerceAtLeast(0)
        db.orderDao().update(
            order.copy(
                status = OrderStage.CLOSED.key,
                driverCollected = amount,
                updatedAt = now
            )
        )
        db.orderMessageDao().insert(
            OrderMessageEntity(
                orderId = orderId,
                sender = "system",
                channel = "cd",
                text = "تم تسجيل التسليم، والمبلغ المحصل من الزبون ${FormatAndJson.formatPriceYr(amount)}",
                createdAt = now
            )
        )
        db.orderMessageDao().insert(
            OrderMessageEntity(
                orderId = orderId,
                sender = "system",
                channel = "cc",
                text = "تم تسليم الطلب للزبون وتحصيل ${FormatAndJson.formatPriceYr(amount)}",
                createdAt = now
            )
        )
    }

    suspend fun recordCashierReceipt(orderId: String, amountNow: Int): String? {
        val order = db.orderDao().getById(orderId) ?: return "الطلب غير موجود"
        val remaining = (order.driverCollected - order.cashierReceived).coerceAtLeast(0)
        if (amountNow <= 0 || amountNow > remaining) {
            return "المبلغ يجب أن يكون أكبر من صفر ولا يتجاوز المتبقي (${FormatAndJson.formatPriceYr(remaining)})"
        }
        val now = System.currentTimeMillis()
        db.orderDao().update(
            order.copy(
                cashierReceived = order.cashierReceived + amountNow,
                updatedAt = now
            )
        )
        db.orderMessageDao().insert(
            OrderMessageEntity(
                orderId = orderId,
                sender = "system",
                channel = "cc",
                text = "تم تسجيل استلام المحاسب مبلغ ${FormatAndJson.formatPriceYr(amountNow)} من عهدة السائق",
                createdAt = now
            )
        )
        return null
    }

    suspend fun updateDriverLocation(orderId: String, lat: Double, lng: Double) {
        val order = db.orderDao().getById(orderId) ?: return
        db.orderDao().update(
            order.copy(
                driverLat = lat,
                driverLng = lng,
                driverLocUpdatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun clearClosedOrders() {
        db.orderDao().deleteClosed()
    }

    // Order Chat
    suspend fun sendOrderMessage(
        orderId: String,
        sender: String,
        channel: String,
        text: String,
        explicitId: Long = 0L,
        senderName: String = ""
    ) {
        val trimmed = text.trim().take(1000)
        if (trimmed.isEmpty()) return
        db.orderMessageDao().insert(
            OrderMessageEntity(
                id = explicitId,
                orderId = orderId,
                sender = sender,
                senderName = senderName.trim().take(80),
                channel = channel,
                text = trimmed
            )
        )
    }

    suspend fun upsertOrderMessagesFromCloud(cloudMessages: List<CloudOrderMessage>): List<CloudOrderMessage> {
        val added = mutableListOf<CloudOrderMessage>()
        for (c in cloudMessages) {
            if (c.id.isBlank() || c.orderId.isBlank() || c.text.isBlank()) continue
            val localId = stableCloudLongId(c.id)
            val existing = db.orderMessageDao().getById(localId)
            if (existing == null) {
                db.orderMessageDao().insert(
                    OrderMessageEntity(
                        id = localId,
                        orderId = c.orderId,
                        sender = c.sender.ifBlank { "customer" },
                        senderName = c.senderName.trim(),
                        channel = c.channel.ifBlank { "cc" },
                        text = c.text,
                        createdAt = c.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                    )
                )
                added.add(c)
            } else if (c.senderName.isNotBlank() && existing.senderName.isBlank()) {
                db.orderMessageDao().insert(existing.copy(senderName = c.senderName.trim()))
            }
        }
        return added
    }

    // Table Kitchen Messages
    suspend fun sendKitchenMessage(tableNumber: String, text: String, explicitId: Long = 0L) {
        val t = tableNumber.trim().take(20)
        val m = text.trim().take(1000)
        if (t.isEmpty() || m.isEmpty()) return
        db.kitchenMessageDao().insert(KitchenMessageEntity(id = explicitId, tableNumber = t, text = m))
    }

    suspend fun replyKitchenMessage(message: KitchenMessageEntity, replyText: String, repliedBy: String = "") {
        val r = replyText.trim().take(1000)
        if (r.isEmpty()) return
        db.kitchenMessageDao().update(
            message.copy(
                reply = r,
                repliedBy = repliedBy.trim().take(80),
                repliedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun upsertTableMessagesFromCloud(
        cloudMessages: List<CloudTableMessage>
    ): Pair<List<CloudTableMessage>, List<CloudTableMessage>> {
        val newlyAdded = mutableListOf<CloudTableMessage>()
        val newlyReplied = mutableListOf<CloudTableMessage>()
        for (c in cloudMessages) {
            if (c.id.isBlank() || c.tableNumber.isBlank() || c.text.isBlank()) continue
            val localId = stableCloudLongId(c.id)
            val existing = db.kitchenMessageDao().getById(localId)
            val createdMs = c.createdAt?.toDate()?.time ?: System.currentTimeMillis()
            val updatedMs = c.updatedAt?.toDate()?.time ?: createdMs
            if (existing == null) {
                db.kitchenMessageDao().insert(
                    KitchenMessageEntity(
                        id = localId,
                        tableNumber = c.tableNumber,
                        text = c.text,
                        reply = c.reply,
                        repliedBy = c.repliedBy.trim(),
                        createdAt = createdMs,
                        repliedAt = if (c.reply.isNotBlank()) updatedMs else 0L
                    )
                )
                newlyAdded.add(c)
            } else if (c.reply.isNotBlank() && c.reply != existing.reply) {
                db.kitchenMessageDao().update(
                    existing.copy(
                        reply = c.reply,
                        repliedBy = c.repliedBy.trim().ifBlank { existing.repliedBy },
                        repliedAt = updatedMs
                    )
                )
                newlyReplied.add(c)
            }
        }
        return newlyAdded to newlyReplied
    }

    // Drivers & Settings
    suspend fun addDriver(name: String, pin: String, phone: String) {
        val cleanName = name.trim()
        if (cleanName.isBlank() || pin.isBlank()) return
        val existing = db.driverDao().getAll().firstOrNull { it.name.trim() == cleanName }
        if (existing != null) {
            db.driverDao().update(existing.copy(pin = pin.trim(), phone = phone.trim()))
        } else {
            db.driverDao().insert(DriverEntity(name = cleanName, pin = pin.trim(), phone = phone.trim()))
        }
    }

    suspend fun deleteDriver(driver: DriverEntity) = db.driverDao().delete(driver)

    suspend fun syncDriversFromCloud(cloudDrivers: List<CloudDriver>) {
        if (cloudDrivers.isEmpty()) return
        val local = db.driverDao().getAll()
        val localByName = local.associateBy { it.name.trim() }
        val cloudNames = cloudDrivers.map { it.name.trim() }.filter { it.isNotEmpty() }.toSet()

        for (cd in cloudDrivers) {
            val cleanName = cd.name.trim()
            if (cleanName.isEmpty()) continue
            val existing = localByName[cleanName]
            if (existing == null) {
                db.driverDao().insert(DriverEntity(name = cleanName, pin = "", phone = cd.phone.trim()))
            } else if (existing.phone != cd.phone.trim()) {
                db.driverDao().update(existing.copy(phone = cd.phone.trim()))
            }
        }

        // Remove stale drivers that were deleted by Admin (keep local-only PIN-protected entries only if cloud empty)
        for (l in local) {
            if (l.name.trim() !in cloudNames) {
                db.driverDao().delete(l)
            }
        }
    }

    suspend fun syncOffersFromCloud(offersJson: String, timeOffersJson: String) {
        val current = db.settingsDao().getSettings() ?: return
        val nextOffers = if (offersJson.isNotBlank()) offersJson else current.offersJson
        val nextTimeOffers = if (timeOffersJson.isNotBlank()) timeOffersJson else current.timeOffersJson
        if (nextOffers != current.offersJson || nextTimeOffers != current.timeOffersJson) {
            db.settingsDao().upsert(current.copy(offersJson = nextOffers, timeOffersJson = nextTimeOffers))
        }
    }

    suspend fun syncConfigFromCloud(cfg: CloudRestaurantConfig) {
        val current = db.settingsDao().getSettings() ?: AppSettingsEntity()
        val updated = current.copy(
            restaurantName = cfg.restaurantName.ifBlank { current.restaurantName },
            tagline = cfg.tagline.ifBlank { current.tagline },
            whatsappNumber = cfg.whatsappNumber.ifBlank { current.whatsappNumber },
            defaultDeliveryFee = cfg.deliveryFee.toInt().coerceAtLeast(0),
            deliveryOnly = cfg.deliveryOnly,
            deliveryEnabled = cfg.deliveryEnabled,
            customerAppEnabled = cfg.customerAppEnabled,
            customerClosedMessage = cfg.customerClosedMessage.ifBlank { current.customerClosedMessage },
            staffAppEnabled = cfg.staffAppEnabled,
            soundAlertsEnabled = cfg.soundAlertsEnabled,
            offersJson = if (cfg.offersJson.isNotBlank()) cfg.offersJson else current.offersJson,
            timeOffersJson = if (cfg.timeOffersJson.isNotBlank()) cfg.timeOffersJson else current.timeOffersJson
        )
        if (updated != current) {
            db.settingsDao().upsert(updated)
        }
    }

    suspend fun syncMenuItemsFromCloud(cloudItems: List<CloudMenuItem>) {
        if (cloudItems.isEmpty()) return
        val local = db.menuDao().getAll()
        val localByName = local.associateBy { it.name.trim() }
        for (c in cloudItems) {
            val cleanName = c.name.trim()
            if (cleanName.isEmpty()) continue
            val existing = localByName[cleanName]
            val cloudPrice = c.price.toInt().coerceAtLeast(0)
            if (existing == null) {
                db.menuDao().insert(
                    MenuItemEntity(
                        name = cleanName,
                        price = cloudPrice,
                        category = c.category.trim().ifBlank { "أخرى" },
                        description = "",
                        tagsCsv = "",
                        isPopular = c.featured,
                        imageUri = c.imageUrl.orEmpty(),
                        isAvailable = c.available
                    )
                )
            } else {
                val nextCategory = c.category.trim().ifBlank { existing.category }
                val nextImg = c.imageUrl?.takeIf { it.isNotBlank() } ?: existing.imageUri
                if (existing.price != cloudPrice ||
                    existing.category != nextCategory ||
                    existing.isAvailable != c.available ||
                    existing.isPopular != c.featured ||
                    existing.imageUri != nextImg
                ) {
                    db.menuDao().update(
                        existing.copy(
                            price = cloudPrice,
                            category = nextCategory,
                            isAvailable = c.available,
                            isPopular = c.featured,
                            imageUri = nextImg
                        )
                    )
                }
            }
        }
    }

    suspend fun updateSettings(settings: AppSettingsEntity) = db.settingsDao().upsert(settings)

    // Staff Access Requests (Admin Approval System)
    suspend fun submitAccessRequest(staffName: String, role: String, phone: String): Long {
        val now = System.currentTimeMillis()
        return db.staffAccessDao().insert(
            StaffAccessRequestEntity(
                staffName = staffName.trim(),
                role = role,
                phone = phone.trim(),
                status = "pending",
                assignedPin = "",
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun approveAccessRequest(request: StaffAccessRequestEntity, assignedPin: String) {
        val cleanPin = assignedPin.trim()
        val now = System.currentTimeMillis()
        db.staffAccessDao().update(
            request.copy(
                status = "approved",
                assignedPin = cleanPin,
                updatedAt = now
            )
        )
        // If approved as a driver, automatically register/update driver account so Cashier can assign them
        if (request.role == "driver" && cleanPin.isNotEmpty()) {
            db.driverDao().insert(
                DriverEntity(
                    name = request.staffName,
                    pin = cleanPin,
                    phone = request.phone
                )
            )
        }
    }

    suspend fun updateAccessStatus(request: StaffAccessRequestEntity, newStatus: String) {
        db.staffAccessDao().update(
            request.copy(
                status = newStatus,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteAccessRequest(request: StaffAccessRequestEntity) =
        db.staffAccessDao().delete(request)

    fun computeTodayReport(allOrders: List<OrderEntity>): DailyReportSummary {
        val today = FormatAndJson.todayKey()
        val todaysOrders = allOrders.filter { FormatAndJson.dateKey(it.createdAt) == today }
        val tableOrders = todaysOrders.filter { it.type == "table" }
        val deliveryOrders = todaysOrders.filter { it.type == "delivery" }
        val collected = todaysOrders.sumOf { it.driverCollected }
        val received = todaysOrders.sumOf { it.cashierReceived }
        return DailyReportSummary(
            dateLabel = today,
            totalOrders = todaysOrders.size,
            totalSales = todaysOrders.sumOf { it.subtotal },
            tableOrdersCount = tableOrders.size,
            tableSales = tableOrders.sumOf { it.subtotal },
            deliveryOrdersCount = deliveryOrders.size,
            deliverySales = deliveryOrders.sumOf { it.subtotal },
            deliveryFeesTotal = deliveryOrders.sumOf { it.deliveryFee },
            totalDriverCollected = collected,
            totalCashierReceived = received,
            totalDueFromDrivers = (collected - received).coerceAtLeast(0)
        )
    }
}
