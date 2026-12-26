package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "menu_items")
data class MenuItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val price: Int,
    val category: String,
    val description: String = "",
    val tagsCsv: String = "",
    val isPopular: Boolean = false,
    val imageUri: String = "",
    val isAvailable: Boolean = true
) {
    val tags: List<String>
        get() = tagsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
}

@Entity(tableName = "cart_items")
data class CartItemEntity(
    @PrimaryKey val menuItemId: Int,
    val quantity: Int
)

@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey val id: String,
    val orderNumber: Int,
    val type: String, // "delivery" or "table"
    val tableNumber: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val address: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val accuracyMeters: Int = 0,
    val itemsJson: String,
    val subtotal: Int,
    val deliveryFee: Int = 0,
    val invoiceNumber: String = "",
    val status: String = "new", // new, received, preparing, ready, out, closed
    val driverName: String = "",
    val transferred: Boolean = false,
    val driverAck: Boolean = false,
    val driverCollected: Int = 0,
    val cashierReceived: Int = 0,
    val driverLat: Double? = null,
    val driverLng: Double? = null,
    val driverLocUpdatedAt: Long = 0L,
    val addedMore: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "order_messages")
data class OrderMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val orderId: String,
    val sender: String, // "customer", "cashier", "driver", "system"
    val senderName: String = "",
    val channel: String, // "cc", "cd", "dc"
    val text: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "kitchen_messages")
data class KitchenMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val tableNumber: String,
    val text: String,
    val reply: String = "",
    val repliedBy: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val repliedAt: Long = 0L
)

@Entity(tableName = "drivers")
data class DriverEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val pin: String,
    val phone: String = ""
)

@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val restaurantName: String = "مطاعم دريم سيتي",
    val tagline: String = "طعم أصيل .. جودة عالية",
    val themeMode: String = "night",
    val whatsappNumber: String = "",
    val deliveryOnly: Boolean = false,
    val storeLat: Double? = 15.3694,
    val storeLng: Double? = 44.1910,
    val cashierPin: String = "2468",
    val adminPin: String = "1234",
    val offersJson: String = "",
    val timeOffersJson: String = "",
    val recoveryEmail: String = "",
    val resetCode: String = "",
    val resetCodeExpiresAt: Long = 0L,
    val defaultDeliveryFee: Int = 0,
    val soundAlertsEnabled: Boolean = true,
    val customerAppEnabled: Boolean = true,
    val customerClosedMessage: String = "المطعم مغلق مؤقتاً، نعود لخدمتكم قريباً",
    val staffAppEnabled: Boolean = true,
    val deliveryEnabled: Boolean = true
)

@Entity(tableName = "staff_access_requests")
data class StaffAccessRequestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val staffName: String,
    val role: String, // "cashier", "driver", "kitchen"
    val phone: String = "",
    val status: String = "pending", // "pending", "approved", "rejected", "revoked"
    val assignedPin: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
