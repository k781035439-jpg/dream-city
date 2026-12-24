package com.example.data.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Egg
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material.icons.rounded.LocalBar
import androidx.compose.material.icons.rounded.LocalPizza
import androidx.compose.material.icons.rounded.OutdoorGrill
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.RiceBowl
import androidx.compose.material.icons.rounded.SetMeal
import androidx.compose.material.icons.rounded.SoupKitchen
import androidx.compose.material.icons.rounded.Tapas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

enum class ThemeMode(val key: String, val labelAr: String) {
    NIGHT("night", "ليلي"),
    DAY("day", "نهاري"),
    PARTY("party", "احتفالي");

    fun next(): ThemeMode = when (this) {
        NIGHT -> DAY
        DAY -> PARTY
        PARTY -> NIGHT
    }

    companion object {
        fun fromKey(key: String): ThemeMode = entries.firstOrNull { it.key == key } ?: NIGHT
    }
}

enum class OrderStage(val key: String, val labelAr: String, val stepIndex: Int) {
    NEW("new", "جديد", 0),
    RECEIVED("received", "وصل للمحاسب", 1),
    PREPARING("preparing", "قيد التحضير", 2),
    READY("ready", "جاهز للتقديم", 2),
    OUT("out", "في الطريق", 3),
    CLOSED("closed", "تم التسليم", 4);

    companion object {
        fun fromKey(key: String): OrderStage = entries.firstOrNull { it.key == key } ?: NEW
    }
}

enum class CustomerTab {
    HOME, CATEGORIES, SMART_PICKER, CART, ORDERS
}

enum class StaffRole {
    PORTAL, CASHIER, DRIVER, KITCHEN, ADMIN, SETTINGS, REPORTS
}

sealed class AppDestination {
    data object Main : AppDestination()
    data class CategoryDetail(val categoryName: String) : AppDestination()
    data class OrderTracking(val orderId: String) : AppDestination()
    data class Staff(val role: StaffRole = StaffRole.PORTAL) : AppDestination()
}

data class OrderLineItem(
    val name: String,
    val price: Int,
    val quantity: Int
)

data class OfferItem(
    val title: String,
    val text: String
)

data class TimeOfferItem(
    val fromHour: Int,
    val toHour: Int,
    val title: String,
    val text: String
)

data class CategoryVisual(
    val name: String,
    val icon: ImageVector,
    val startColor: Color,
    val endColor: Color,
    val subtitle: String
)

object DreamCityCatalog {
    val CATEGORY_ORDER = listOf(
        "أكلات يمنية أصيلة",
        "مشروبات",
        "سلطات",
        "مقبلات",
        "فتة ومخبوزات",
        "أطباق عربية وشوربات",
        "أرز",
        "لحوم ودجاج ومشويات",
        "شاورما وبروست",
        "بحريات",
        "فطور وفول",
        "بيتزا وبرجر وسندوتشات",
        "حلويات ومثلجات",
        "كومبوهات",
        "أخرى"
    )

    val AVAILABLE_TAGS = listOf("مميز", "يمني أصيل", "حار", "نباتي", "عائلة", "أطفال")

    fun visualFor(category: String): CategoryVisual = when (category) {
        "أكلات يمنية أصيلة" -> CategoryVisual(category, Icons.Rounded.Restaurant, Color(0xFF7A4B16), Color(0xFF231508), "سلتة وفحسة وحنيذ وزربيان وبنت الصحن")
        "مشروبات" -> CategoryVisual(category, Icons.Rounded.LocalBar, Color(0xFF0E4B5A), Color(0xFF07232A), "عصائر طازجة وشاي عدني وقهوة قشر")
        "سلطات" -> CategoryVisual(category, Icons.Rounded.Eco, Color(0xFF1F5D3A), Color(0xFF0C2A1A), "سلطات موسمية طازجة")
        "مقبلات" -> CategoryVisual(category, Icons.Rounded.Tapas, Color(0xFF7A4B16), Color(0xFF331D08), "حمص ومتبل وسحاوق وشفوت")
        "فتة ومخبوزات" -> CategoryVisual(category, Icons.Rounded.BakeryDining, Color(0xFF8C5319), Color(0xFF3A1E08), "فتات أصيلة وملوح طازج")
        "أطباق عربية وشوربات" -> CategoryVisual(category, Icons.Rounded.SoupKitchen, Color(0xFF6B2D1F), Color(0xFF2B100B), "إدامات ومشكل وشوربات دافئة")
        "أرز" -> CategoryVisual(category, Icons.Rounded.RiceBowl, Color(0xFF8E6914), Color(0xFF382706), "مندي وبرياني ومدفون ومضغوط")
        "لحوم ودجاج ومشويات" -> CategoryVisual(category, Icons.Rounded.OutdoorGrill, Color(0xFF8E241C), Color(0xFF360B08), "مشويات فحم وحنيذ وبرمة")
        "شاورما وبروست" -> CategoryVisual(category, Icons.Rounded.Fastfood, Color(0xFFA0480E), Color(0xFF3E1904), "بروست مقرمش وشاورما عربية")
        "بحريات" -> CategoryVisual(category, Icons.Rounded.SetMeal, Color(0xFF144A6E), Color(0xFF082030), "أسماك طازجة وجمبري وديرك")
        "فطور وفول" -> CategoryVisual(category, Icons.Rounded.Egg, Color(0xFF7D5D1E), Color(0xFF332409), "فول وفاصوليا وبيض وتونة")
        "بيتزا وبرجر وسندوتشات" -> CategoryVisual(category, Icons.Rounded.LocalPizza, Color(0xFF9C3216), Color(0xFF3B1107), "بيتزا فرن وبرجر وسندوتشات")
        "حلويات ومثلجات" -> CategoryVisual(category, Icons.Rounded.Cake, Color(0xFF6E2142), Color(0xFF2B0B19), "كنافة وبقلاوة وآيسكريم صاج")
        else -> CategoryVisual(category, Icons.Rounded.Restaurant, Color(0xFF3A3528), Color(0xFF191610), "تشكيلة متنوعة من الأطباق")
    }
}

data class DailyReportSummary(
    val dateLabel: String,
    val totalOrders: Int,
    val totalSales: Int,
    val tableOrdersCount: Int,
    val tableSales: Int,
    val deliveryOrdersCount: Int,
    val deliverySales: Int,
    val deliveryFeesTotal: Int,
    val totalDriverCollected: Int,
    val totalCashierReceived: Int,
    val totalDueFromDrivers: Int
)

data class SmartComboLine(
    val menuItemId: Int,
    val name: String,
    val unitPrice: Int,
    val quantity: Int
) {
    val lineTotal: Int get() = unitPrice * quantity
}

data class SmartMealResult(
    val title: String,
    val lines: List<SmartComboLine>,
    val totalPrice: Int,
    val remainingBudget: Int?,
    val errorMessage: String? = null
)
