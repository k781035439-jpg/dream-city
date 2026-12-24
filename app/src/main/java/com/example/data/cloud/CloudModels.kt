package com.example.data.cloud

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val DEFAULT_WEB_MENU_URL = "https://k781035439-jpg.github.io/dream-city/"

@Keep
@IgnoreExtraProperties
data class CloudRestaurantConfig(
    @DocumentId val id: String = "",
    val restaurantName: String = "مطاعم دريم سيتي",
    val tagline: String = "طعم أصيل .. جودة عالية",
    val whatsappNumber: String = "",
    val deliveryFee: Long = 500L,
    val deliveryOnly: Boolean = false,
    val deliveryEnabled: Boolean = true,
    val customerAppEnabled: Boolean = true,
    val customerClosedMessage: String = "المطعم مغلق حالياً مؤقتاً، نعود لكم قريباً.",
    val staffAppEnabled: Boolean = true,
    val soundAlertsEnabled: Boolean = true,
    val menuWebUrl: String = DEFAULT_WEB_MENU_URL,
    val offersJson: String = "",
    val timeOffersJson: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudDriver(
    @DocumentId val id: String = "",
    val name: String = "",
    val phone: String = "",
    val active: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudStaffRequest(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val staffName: String = "",
    val phone: String = "",
    val role: String = "driver",
    val status: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudOrder(
    @DocumentId val id: String = "",
    val customerUid: String = "",
    val orderCode: String = "",
    val type: String = "delivery",
    val tableNumber: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val address: String = "",
    val lat: Double? = null,
    val lng: Double? = null,
    val itemsSummary: String = "",
    val subtotal: Long = 0L,
    val deliveryFee: Long = 0L,
    val total: Long = 0L,
    val stage: String = "pending",
    val assignedDriverUid: String? = null,
    val assignedDriverName: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudMenuItem(
    @DocumentId val id: String = "",
    val name: String = "",
    val price: Long = 0L,
    val category: String = "",
    val available: Boolean = true,
    val featured: Boolean = false,
    val imageUrl: String? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun cloudStageToLocalKey(cloudStage: String): String = when (cloudStage) {
    "pending" -> "new"
    "assigned" -> "received"
    "preparing" -> "preparing"
    "ready" -> "ready"
    "on_the_way" -> "out"
    "delivered", "cancelled" -> "closed"
    else -> "new"
}

fun localStageKeyToCloud(localKey: String): String = when (localKey) {
    "new" -> "pending"
    "received" -> "assigned"
    "preparing" -> "preparing"
    "ready" -> "ready"
    "out" -> "on_the_way"
    "closed" -> "delivered"
    else -> "pending"
}

