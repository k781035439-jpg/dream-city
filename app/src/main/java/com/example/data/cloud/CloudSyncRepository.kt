package com.example.data.cloud

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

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
        val docRef = db.collection("orders").document(orderCode.replace(Regex("[^a-zA-Z0-9_\\-]"), "_"))
        val path = docRef.path
        return try {
            val payload = mutableMapOf<String, Any?>(
                "customerUid" to uid,
                "orderCode" to orderCode.take(30),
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
        driverName: String? = null
    ): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            val safeStage = if (newStage in listOf("pending", "preparing", "ready", "assigned", "on_the_way", "delivered", "cancelled")) newStage else "pending"
            val updates = mutableMapOf<String, Any>(
                "stage" to safeStage,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (driverUid != null) updates["assignedDriverUid"] = driverUid.take(128)
            if (driverName != null) updates["assignedDriverName"] = driverName.take(80)
            db.collection("orders").document(orderId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCloudOrder(orderId: String): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            db.collection("orders").document(orderId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- 4. Public Drivers Directory (synced live across Admin, Staff & Customer; no PINs) ----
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

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? {
        return generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
    }
}
