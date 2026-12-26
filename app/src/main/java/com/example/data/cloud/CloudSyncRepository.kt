package com.example.data.cloud

import android.content.Context
import com.example.R
import com.example.data.local.MenuItemEntity
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.tasks.await
import java.util.UUID

/**
 * Real-time cloud sync repository connecting all three separate Dream City apps
 * (Customer, Staff Operations, and Admin) over Firebase Firestore.
 * Always targets the provisioned named database ID (`R.string.firestore_database_id`).
 */
class CloudSyncRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("يجب تسجيل الدخول بحساب Google أولاً.")
        }
        return uid
    }

    fun currentEmail(): String = auth.currentUser?.email.orEmpty()
    fun currentUid(): String? = auth.currentUser?.uid

    fun newMessageDocId(prefix: String = "m"): String =
        "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(16)}"

    // ---- 1. Restaurant Config (Master Switches & Shareable Web Menu Link) ----
    fun observeConfig(): Flow<CloudRestaurantConfig?> = flow {
        val uid = requireUserId()
        val path = "restaurantConfig/main"
        emitAll(
            db.collection("restaurantConfig").document("main")
                .snapshots()
                .map { snap ->
                    snap.toObject(
                        CloudRestaurantConfig::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = unwrapFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveConfig(config: CloudRestaurantConfig): Result<Unit> {
        val path = "restaurantConfig/main"
        return try {
            requireUserId()
            val payload = mapOf(
                "restaurantName" to config.restaurantName.trim().ifBlank { "مطاعم دريم سيتي" }.take(100),
                "tagline" to config.tagline.trim().take(200),
                "whatsappNumber" to config.whatsappNumber.trim().take(30),
                "deliveryFee" to config.deliveryFee.coerceIn(0L, 500000L),
                "deliveryOnly" to config.deliveryOnly,
                "deliveryEnabled" to config.deliveryEnabled,
                "customerAppEnabled" to config.customerAppEnabled,
                "customerClosedMessage" to config.customerClosedMessage.trim().take(300),
                "staffAppEnabled" to config.staffAppEnabled,
                "soundAlertsEnabled" to config.soundAlertsEnabled,
                "menuWebUrl" to config.menuWebUrl.trim().take(300),
                "offersJson" to config.offersJson.take(8000),
                "timeOffersJson" to config.timeOffersJson.take(8000),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("restaurantConfig").document("main").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun savePrivateRecoveryEmail(email: String): Result<Unit> {
        val path = "adminConfig/private"
        return try {
            requireUserId()
            val payload = mapOf(
                "recoveryEmail" to email.trim().take(160),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("adminConfig").document("private").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // ---- 2. Staff Access Requests (Keyed by verified Google UID) ----
    fun observeMyStaffRequest(): Flow<CloudStaffRequest?> = flow {
        val uid = requireUserId()
        val path = "staffRequests/$uid"
        emitAll(
            db.collection("staffRequests").document(uid)
                .snapshots()
                .map { snap ->
                    snap.toObject(
                        CloudStaffRequest::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = unwrapFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllStaffRequests(): Flow<List<CloudStaffRequest>> = flow {
        val uid = requireUserId()
        val path = "staffRequests"
        emitAll(
            db.collection("staffRequests")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        CloudStaffRequest::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsError = unwrapFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun submitOrResubmitStaffRequest(
        staffName: String,
        phone: String,
        role: String,
        isResubmitFromRejected: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يرجى تسجيل الدخول بحساب Google أولاً."))
        val path = "staffRequests/$uid"
        val cleanName = staffName.trim()
        val cleanPhone = phone.trim()
        if (cleanName.length < 2) return Result.failure(IllegalArgumentException("يرجى كتابة الاسم الكامل (حرفان على الأقل)."))
        if (cleanPhone.length < 6) return Result.failure(IllegalArgumentException("يرجى إدخال رقم جوال صحيح (6 أرقام على الأقل)."))
        val safeRole = if (role in listOf("cashier", "driver", "kitchen")) role else "driver"

        return try {
            val docRef = db.collection("staffRequests").document(uid)
            if (isResubmitFromRejected) {
                docRef.update(
                    mapOf(
                        "staffName" to cleanName.take(80),
                        "phone" to cleanPhone.take(30),
                        "role" to safeRole,
                        "status" to "pending",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = mapOf(
                    "uid" to uid,
                    "email" to (auth.currentUser?.email ?: "").take(160),
                    "staffName" to cleanName.take(80),
                    "phone" to cleanPhone.take(30),
                    "role" to safeRole,
                    "status" to "pending",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateStaffStatus(targetUid: String, newStatus: String, newRole: String? = null): Result<Unit> {
        val path = "staffRequests/$targetUid"
        return try {
            requireUserId()
            require(targetUid.isNotBlank())
            val safeStatus = if (newStatus in listOf("pending", "approved", "rejected", "revoked")) newStatus else "revoked"
            val updates = mutableMapOf<String, Any>(
                "status" to safeStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (newRole != null && newRole in listOf("cashier", "driver", "kitchen")) {
                updates["role"] = newRole
            }
            db.collection("staffRequests").document(targetUid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteStaffRequest(targetUid: String): Result<Unit> {
        val path = "staffRequests/$targetUid"
        return try {
            requireUserId()
            db.collection("staffRequests").document(targetUid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- 3. Cloud Orders (Real-time sync across Customer, Staff & Admin) ----
    fun observeCustomerOrders(): Flow<List<CloudOrder>> = flow {
        val uid = requireUserId()
        val path = "orders"
        emitAll(
            db.collection("orders")
                .whereEqualTo("customerUid", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        CloudOrder::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsError = unwrapFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllOrders(): Flow<List<CloudOrder>> = flow {
        val uid = requireUserId()
        val path = "orders"
        emitAll(
            db.collection("orders")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        CloudOrder::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsError = unwrapFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createCloudOrder(
        orderCode: String,
        type: String,
        tableNumber: String,
        customerName: String,
        customerPhone: String,
        address: String,
        lat: Double?,
        lng: Double?,
        itemsSummary: String,
        subtotal: Long,
        deliveryFee: Long
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً"))
        val safeDocId = orderDocId(orderCode)
        val docRef = db.collection("orders").document(safeDocId)
        val path = docRef.path
        return try {
            val payload = mutableMapOf<String, Any?>(
                "customerUid" to uid,
                "orderCode" to safeDocId.take(30),
                "type" to if (type == "table") "table" else "delivery",
                "tableNumber" to tableNumber.take(20),
                "customerName" to customerName.take(100),
                "customerPhone" to customerPhone.take(30),
                "address" to address.take(300),
                "lat" to lat,
                "lng" to lng,
                "itemsSummary" to itemsSummary.take(2000).ifBlank { "طلب" },
                "subtotal" to subtotal.coerceAtLeast(0L),
                "deliveryFee" to deliveryFee.coerceAtLeast(0L),
                "total" to (subtotal + deliveryFee).coerceAtLeast(0L),
                "stage" to "pending",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCloudOrderStage(
        orderId: String,
        newStage: String,
        driverUid: String? = null,
        driverName: String? = null,
        deliveryFee: Long? = null,
        total: Long? = null
    ): Result<Unit> {
        val safeId = orderDocId(orderId)
        val path = "orders/$safeId"
        return try {
            requireUserId()
            val safeStage = if (newStage in listOf("pending", "preparing", "ready", "assigned", "on_the_way", "delivered", "cancelled")) newStage else "pending"
            val updates = mutableMapOf<String, Any>(
                "stage" to safeStage,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (driverUid != null) updates["assignedDriverUid"] = driverUid.take(128)
            if (driverName != null) updates["assignedDriverName"] = driverName.take(80)
            if (deliveryFee != null && deliveryFee >= 0L) updates["deliveryFee"] = deliveryFee
            if (total != null && total >= 0L) updates["total"] = total
            db.collection("orders").document(safeId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCloudDriverLocation(
        orderId: String,
        driverName: String?,
        lat: Double,
        lng: Double
    ): Result<Unit> {
        val safeId = orderDocId(orderId)
        val path = "orders/$safeId"
        return try {
            requireUserId()
            val orderUpdates = mapOf(
                "driverLat" to lat,
                "driverLng" to lng,
                "driverLocationUpdatedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("orders").document(safeId).update(orderUpdates).await()
            if (!driverName.isNullOrBlank()) {
                updateCloudDriverCoordinates(driverName, lat, lng)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCloudDriverCoordinates(driverName: String, lat: Double, lng: Double): Result<Unit> {
        val cleanName = driverName.trim()
        if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("اسم السائق مطلوب"))
        val docId = driverDocId(cleanName)
        val path = "drivers/$docId"
        return try {
            requireUserId()
            db.collection("drivers").document(docId).update(
                mapOf(
                    "lat" to lat,
                    "lng" to lng,
                    "locationUpdatedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Driver doc may not exist yet in directory; non-fatal for order-level tracking
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCloudOrder(orderId: String): Result<Unit> {
        val safeId = orderDocId(orderId)
        val path = "orders/$safeId"
        return try {
            requireUserId()
            db.collection("orders").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- 3b. Real-Time Order Chat (Customer <-> Cashier, Customer <-> Driver, Driver <-> Cashier) ----
    fun observeOrderMessages(orderId: String): Flow<List<CloudOrderMessage>> = flow {
        val uid = requireUserId()
        val safeId = orderDocId(orderId)
        val path = "orders/$safeId/messages"
        emitAll(
            db.collection("orders").document(safeId).collection("messages")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        CloudOrderMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt?.toDate()?.time ?: 0L }
                }
                .retryWhen { error, attempt ->
                    val fsError = unwrapFirestoreError(error)
                    if (fsError == null && error is CancellationException) return@retryWhen false
                    if (auth.currentUser?.uid == uid && attempt < 6L) {
                        delay(1_500L)
                        true
                    } else {
                        false
                    }
                }
                .catch { error ->
                    val fsError = unwrapFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    fun observeOrderMessagesForOrders(orderIds: List<String>): Flow<List<CloudOrderMessage>> {
        val cleanIds = orderIds.map { orderDocId(it) }.filter { it.isNotBlank() }.distinct().take(25)
        if (cleanIds.isEmpty()) return flowOf(emptyList())
        val flows = cleanIds.map { id -> observeOrderMessages(id) }
        return combine(flows) { arrays ->
            arrays.flatMap { it }.sortedBy { it.createdAt?.toDate()?.time ?: 0L }
        }
    }

    suspend fun sendCloudOrderMessage(
        orderId: String,
        sender: String,
        channel: String,
        text: String,
        docId: String = newMessageDocId("m"),
        senderName: String = ""
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً"))
        val safeOrderId = orderDocId(orderId)
        val cleanText = text.trim().take(1000)
        if (safeOrderId.isBlank() || cleanText.isEmpty()) {
            return Result.failure(IllegalArgumentException("الرسالة فارغة"))
        }
        val safeChannel = if (channel in listOf("cc", "cd", "dc")) channel else "cc"
        val safeSender = if (sender in listOf("customer", "cashier", "driver", "system")) sender else "customer"
        val cleanSenderName = senderName.trim().take(80)
        val path = "orders/$safeOrderId/messages/$docId"
        return try {
            val payload = mutableMapOf<String, Any>(
                "orderId" to safeOrderId,
                "channel" to safeChannel,
                "sender" to safeSender,
                "senderUid" to uid,
                "text" to cleanText,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (cleanSenderName.isNotEmpty()) {
                payload["senderName"] = cleanSenderName
            }
            db.collection("orders").document(safeOrderId)
                .collection("messages").document(docId)
                .set(payload).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // ---- 3c. Real-Time Table / Kitchen Messages (Customer <-> Cashier & Kitchen) ----
    fun observeTableMessages(isStaffOrAdmin: Boolean): Flow<List<CloudTableMessage>> = flow {
        val uid = requireUserId()
        val path = "tableMessages"
        val query = if (isStaffOrAdmin) {
            db.collection("tableMessages")
        } else {
            db.collection("tableMessages").whereEqualTo("customerUid", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(
                        CloudTableMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val fsError = unwrapFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun sendCloudTableMessage(
        tableNumber: String,
        text: String,
        docId: String = newMessageDocId("t")
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً"))
        val cleanTable = tableNumber.trim().take(20)
        val cleanText = text.trim().take(1000)
        if (cleanTable.isEmpty() || cleanText.isEmpty()) {
            return Result.failure(IllegalArgumentException("يرجى كتابة رقم الطاولة والرسالة"))
        }
        val path = "tableMessages/$docId"
        return try {
            val payload = mapOf(
                "customerUid" to uid,
                "tableNumber" to cleanTable,
                "text" to cleanText,
                "reply" to "",
                "repliedBy" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("tableMessages").document(docId).set(payload).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun replyCloudTableMessage(
        msgDocId: String,
        reply: String,
        repliedBy: String = "الكاشير"
    ): Result<Unit> {
        val cleanReply = reply.trim().take(1000)
        if (msgDocId.isBlank() || cleanReply.isEmpty()) {
            return Result.failure(IllegalArgumentException("الرد فارغ"))
        }
        val path = "tableMessages/$msgDocId"
        return try {
            requireUserId()
            db.collection("tableMessages").document(msgDocId).update(
                mapOf(
                    "reply" to cleanReply,
                    "repliedBy" to repliedBy.trim().take(80),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---- 4. Public Drivers Directory + Live Fleet GPS (synced across Admin, Staff & Customer; no PINs) ----
    fun observeDrivers(): Flow<List<CloudDriver>> = flow {
        val uid = requireUserId()
        val path = "drivers"
        emitAll(
            db.collection("drivers")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        CloudDriver::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).filter { it.active && it.name.isNotBlank() }
                        .sortedBy { it.name }
                }
                .catch { error ->
                    val fsError = unwrapFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    private fun driverDocId(name: String): String {
        val normalized = name.trim().lowercase()
        val hash = normalized.hashCode().toUInt().toString(16)
        return "drv_$hash"
    }

    suspend fun upsertCloudDriver(name: String, phone: String): Result<Unit> {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("اسم السائق مطلوب"))
        val docId = driverDocId(cleanName)
        val path = "drivers/$docId"
        return try {
            requireUserId()
            val payload = mapOf(
                "name" to cleanName.take(80),
                "phone" to phone.trim().take(30),
                "active" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("drivers").document(docId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCloudDriver(name: String): Result<Unit> {
        val docId = driverDocId(name)
        val path = "drivers/$docId"
        return try {
            requireUserId()
            db.collection("drivers").document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- 5. Cloud Menu Catalog (Admin pushes live price/item/availability changes to Customer & Staff) ----
    private fun menuItemDocId(name: String): String {
        val normalized = name.trim().lowercase()
        val hash = normalized.hashCode().toUInt().toString(16)
        return "mi_$hash"
    }

    fun observeMenuItems(): Flow<List<CloudMenuItem>> = flow {
        val uid = requireUserId()
        val path = "menuItems"
        emitAll(
            db.collection("menuItems")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        CloudMenuItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).filter { it.name.isNotBlank() }
                }
                .catch { error ->
                    val fsError = unwrapFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertCloudMenuItem(
        item: MenuItemEntity,
        previousName: String? = null
    ): Result<Unit> {
        val cleanName = item.name.trim().take(120)
        if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("اسم الصنف مطلوب"))
        val docId = menuItemDocId(cleanName)
        val path = "menuItems/$docId"
        return try {
            requireUserId()
            if (!previousName.isNullOrBlank() && previousName.trim() != cleanName) {
                val oldId = menuItemDocId(previousName)
                if (oldId != docId) {
                    runCatching { db.collection("menuItems").document(oldId).delete().await() }
                }
            }
            val payload = mutableMapOf<String, Any>(
                "name" to cleanName,
                "price" to item.price.coerceIn(0, 5_000_000).toLong(),
                "category" to item.category.trim().ifBlank { "أخرى" }.take(80),
                "available" to item.isAvailable,
                "featured" to item.isPopular,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val remoteImg = item.imageUri.trim()
            if (remoteImg.startsWith("http://") || remoteImg.startsWith("https://")) {
                payload["imageUrl"] = remoteImg.take(500)
            }
            db.collection("menuItems").document(docId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCloudMenuItem(name: String): Result<Unit> {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return Result.success(Unit)
        val docId = menuItemDocId(cleanName)
        val path = "menuItems/$docId"
        return try {
            requireUserId()
            db.collection("menuItems").document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun batchUpsertCloudMenuItems(items: List<MenuItemEntity>): Result<Int> {
        val path = "menuItems"
        return try {
            requireUserId()
            val clean = items.filter { it.name.isNotBlank() }
            if (clean.isEmpty()) return Result.success(0)
            clean.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { item ->
                    val cleanName = item.name.trim().take(120)
                    val docRef = db.collection("menuItems").document(menuItemDocId(cleanName))
                    val payload = mutableMapOf<String, Any>(
                        "name" to cleanName,
                        "price" to item.price.coerceIn(0, 5_000_000).toLong(),
                        "category" to item.category.trim().ifBlank { "أخرى" }.take(80),
                        "available" to item.isAvailable,
                        "featured" to item.isPopular,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    val remoteImg = item.imageUri.trim()
                    if (remoteImg.startsWith("http://") || remoteImg.startsWith("https://")) {
                        payload["imageUrl"] = remoteImg.take(500)
                    }
                    batch.set(docRef, payload)
                }
                batch.commit().await()
            }
            Result.success(clean.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun isCurrentEmailVerified(): Boolean = auth.currentUser?.isEmailVerified == true

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? {
        return generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
    }
}
