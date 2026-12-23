package com.example.ui

import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import android.location.Location
import android.location.LocationManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppSettingsEntity
import com.example.data.local.DreamCityDatabase
import com.example.data.local.DriverEntity
import com.example.data.local.KitchenMessageEntity
import com.example.data.local.MenuItemEntity
import com.example.data.local.OrderEntity
import com.example.data.local.OrderMessageEntity
import com.example.data.model.AppDestination
import com.example.data.model.CustomerTab
import com.example.data.model.DailyReportSummary
import com.example.data.model.DreamCityCatalog
import com.example.data.model.OfferItem
import com.example.data.model.OrderLineItem
import com.example.data.model.OrderStage
import com.example.data.model.SmartMealResult
import com.example.data.model.StaffRole
import com.example.data.model.ThemeMode
import com.example.data.model.TimeOfferItem
import com.example.data.repository.DreamCityRepository
import com.example.domain.SmartCashierEngine
import com.example.util.FormatAndJson
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

data class CartDisplayLine(
    val menuItem: MenuItemEntity,
    val quantity: Int
) {
    val lineTotal: Int get() = menuItem.price * quantity
}

class DreamCityViewModel(application: Application) : AndroidViewModel(application) {
    private val db = DreamCityDatabase.getInstance(application)
    val repo = DreamCityRepository(db)

    private val _showSplash = MutableStateFlow(true)
    val showSplash: StateFlow<Boolean> = _showSplash.asStateFlow()

    private val _currentTab = MutableStateFlow(CustomerTab.HOME)
    val currentTab: StateFlow<CustomerTab> = _currentTab.asStateFlow()

    private val _destinationStack = MutableStateFlow<List<AppDestination>>(listOf(AppDestination.Main))
    val destinationStack: StateFlow<List<AppDestination>> = _destinationStack.asStateFlow()

    val currentDestination: StateFlow<AppDestination> = _destinationStack
        .map { it.lastOrNull() ?: AppDestination.Main }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppDestination.Main)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedTag = MutableStateFlow("الكل")
    val selectedTag: StateFlow<String> = _selectedTag.asStateFlow()

    private val _selectedDish = MutableStateFlow<MenuItemEntity?>(null)
    val selectedDish: StateFlow<MenuItemEntity?> = _selectedDish.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastMessage = _toastMessage.asSharedFlow()

    // Staff auth state (mirrors PHP session)
    private val _cashierLoggedIn = MutableStateFlow(false)
    val cashierLoggedIn: StateFlow<Boolean> = _cashierLoggedIn.asStateFlow()

    private val _adminLoggedIn = MutableStateFlow(false)
    val adminLoggedIn: StateFlow<Boolean> = _adminLoggedIn.asStateFlow()

    private val _loggedInDriverName = MutableStateFlow<String?>(null)
    val loggedInDriverName: StateFlow<String?> = _loggedInDriverName.asStateFlow()

    // Smart picker state
    private val _smartResult = MutableStateFlow<SmartMealResult?>(null)
    val smartResult: StateFlow<SmartMealResult?> = _smartResult.asStateFlow()

    // Room streams
    val menuItems: StateFlow<List<MenuItemEntity>> = repo.menuItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val rawCart = repo.cartItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cartLines: StateFlow<List<CartDisplayLine>> = combine(menuItems, rawCart) { menu, cart ->
        val byId = menu.associateBy { it.id }
        cart.mapNotNull { c ->
            byId[c.menuItemId]?.let { CartDisplayLine(it, c.quantity) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cartCount: StateFlow<Int> = cartLines
        .map { lines -> lines.sumOf { it.quantity } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val cartSubtotal: StateFlow<Int> = cartLines
        .map { lines -> lines.sumOf { it.lineTotal } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val orders: StateFlow<List<OrderEntity>> = repo.orders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allOrderMessages: StateFlow<List<OrderMessageEntity>> = repo.allOrderMessages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val kitchenMessages: StateFlow<List<KitchenMessageEntity>> = repo.kitchenMessages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val drivers: StateFlow<List<DriverEntity>> = repo.drivers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<AppSettingsEntity> = repo.settings
        .map { it ?: AppSettingsEntity() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettingsEntity())

    val themeMode: StateFlow<ThemeMode> = settings
        .map { ThemeMode.fromKey(it.themeMode) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ThemeMode.NIGHT)

    val offers: StateFlow<List<OfferItem>> = settings
        .map { FormatAndJson.parseOffers(it.offersJson) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeTimeOffers: StateFlow<List<TimeOfferItem>> = settings
        .map { s ->
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            FormatAndJson.parseTimeOffers(s.timeOffersJson).filter { hour in it.fromHour until it.toHour }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categoriesWithCount: StateFlow<List<Pair<String, Int>>> = menuItems
        .map { items ->
            val grouped = items.groupBy { it.category }
            val ordered = DreamCityCatalog.CATEGORY_ORDER
                .filter { grouped.containsKey(it) }
                .map { it to (grouped[it]?.size ?: 0) }
            val extra = grouped.keys
                .filter { it !in DreamCityCatalog.CATEGORY_ORDER }
                .map { it to (grouped[it]?.size ?: 0) }
            ordered + extra
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val popularItems: StateFlow<List<MenuItemEntity>> = menuItems
        .map { items -> items.filter { it.isPopular }.take(12) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredSearchItems: StateFlow<List<MenuItemEntity>> = combine(
        menuItems, _searchQuery, _selectedTag
    ) { items, q, tag ->
        val query = q.trim()
        items.filter { item ->
            val matchesQ = query.isEmpty() ||
                item.name.contains(query, ignoreCase = true) ||
                item.category.contains(query, ignoreCase = true) ||
                item.description.contains(query, ignoreCase = true)
            val matchesTag = tag == "الكل" || tag in item.tags
            matchesQ && matchesTag
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dailyReport: StateFlow<DailyReportSummary> = orders
        .map { repo.computeTodayReport(it) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            DailyReportSummary(FormatAndJson.todayKey(), 0, 0, 0, 0, 0, 0, 0, 0, 0, 0)
        )

    init {
        viewModelScope.launch {
            repo.seedIfNeeded(application)
        }
    }

    fun dismissSplash() {
        _showSplash.value = false
    }

    fun selectTab(tab: CustomerTab) {
        _currentTab.value = tab
        if (currentDestination.value != AppDestination.Main) {
            _destinationStack.value = listOf(AppDestination.Main)
        }
    }

    fun navigateTo(destination: AppDestination) {
        _destinationStack.value = _destinationStack.value + destination
    }

    fun popBack() {
        val current = _destinationStack.value
        if (current.size > 1) {
            _destinationStack.value = current.dropLast(1)
        }
    }

    fun openStaffRole(role: StaffRole) {
        _destinationStack.value = _destinationStack.value + AppDestination.Staff(role)
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectTag(tag: String) {
        _selectedTag.value = tag
    }

    fun showDishDetail(item: MenuItemEntity?) {
        _selectedDish.value = item
    }

    fun suggestDrinkFor(item: MenuItemEntity): MenuItemEntity? =
        SmartCashierEngine.drinkFor(item, menuItems.value)

    fun cycleTheme() {
        viewModelScope.launch {
            val s = settings.value
            val next = ThemeMode.fromKey(s.themeMode).next()
            repo.updateSettings(s.copy(themeMode = next.key))
        }
    }

    // Cart
    fun addToCart(item: MenuItemEntity) {
        viewModelScope.launch {
            repo.addToCart(item.id, 1)
            _toastMessage.emit("تمت الإضافة: ${item.name}")
        }
    }

    fun updateCartQty(menuItemId: Int, delta: Int) {
        viewModelScope.launch { repo.addToCart(menuItemId, delta) }
    }

    fun addComboToCart(lines: List<Pair<Int, Int>>) {
        viewModelScope.launch {
            repo.addBatchToCart(lines)
            _toastMessage.emit("تمت إضافة الوجبة المقترحة إلى السلة")
        }
    }

    // Smart Picker
    fun runMoodSuggestion(mood: String) {
        _smartResult.value = SmartCashierEngine.buildCombo(mood, menuItems.value)
    }

    fun runSmartMeal(budget: Int, peopleCount: Int, preference: String) {
        _smartResult.value = SmartCashierEngine.buildMeal(budget, peopleCount, preference, menuItems.value)
    }

    // Orders
    fun submitOrder(
        type: String,
        tableNumber: String,
        customerName: String,
        customerPhone: String,
        address: String,
        latitude: Double?,
        longitude: Double?,
        accuracyMeters: Int,
        requestedDriver: String,
        onSuccess: (orderId: String, merged: Boolean) -> Unit,
        onError: (String) -> Unit
    ) {
        val lines = cartLines.value.map { OrderLineItem(it.menuItem.name, it.menuItem.price, it.quantity) }
        if (lines.isEmpty()) {
            onError("السلة فاضية، أضف وجبة أولاً")
            return
        }
        if (type == "delivery") {
            if (customerName.isBlank() || customerPhone.isBlank() || address.isBlank()) {
                onError("يرجى إدخال الاسم ورقم الجوال والعنوان")
                return
            }
        } else {
            if (tableNumber.isBlank()) {
                onError("يرجى إدخال رقم الطاولة")
                return
            }
        }
        viewModelScope.launch {
            val (orderId, merged) = repo.placeOrder(
                type = type,
                tableNumber = tableNumber,
                customerName = customerName,
                customerPhone = customerPhone,
                address = address,
                latitude = latitude,
                longitude = longitude,
                accuracyMeters = accuracyMeters,
                requestedDriver = requestedDriver,
                lines = lines
            )
            _toastMessage.emit(if (merged) "تمت إضافة طلبك على طاولتك" else "تم إرسال طلبك بنجاح! بالعافية")
            onSuccess(orderId, merged)
        }
    }

    fun sendOrderMessage(orderId: String, sender: String, channel: String, text: String) {
        viewModelScope.launch { repo.sendOrderMessage(orderId, sender, channel, text) }
    }

    fun sendKitchenMessage(tableNumber: String, text: String) {
        viewModelScope.launch {
            repo.sendKitchenMessage(tableNumber, text)
            _toastMessage.emit("تم إرسال رسالتك إلى الكاشير")
        }
    }

    fun replyKitchenMessage(message: KitchenMessageEntity, reply: String) {
        viewModelScope.launch { repo.replyKitchenMessage(message, reply) }
    }

    // Staff Authentication
    fun loginCashier(pin: String): Boolean {
        val ok = pin.trim() == settings.value.cashierPin
        if (ok) _cashierLoggedIn.value = true
        return ok
    }

    fun logoutCashier() {
        _cashierLoggedIn.value = false
    }

    fun loginAdmin(pin: String): Boolean {
        val ok = pin.trim() == settings.value.adminPin
        if (ok) _adminLoggedIn.value = true
        return ok
    }

    fun logoutAdmin() {
        _adminLoggedIn.value = false
    }

    fun loginDriver(name: String, pin: String): Boolean {
        val found = drivers.value.firstOrNull {
            it.name.trim() == name.trim() && it.pin.trim() == pin.trim()
        }
        if (found != null) {
            _loggedInDriverName.value = found.name
            return true
        }
        return false
    }

    fun logoutDriver() {
        _loggedInDriverName.value = null
    }

    // Cashier / Driver / Kitchen Actions
    fun updateOrderStage(orderId: String, stage: OrderStage) {
        viewModelScope.launch { repo.updateOrderStage(orderId, stage) }
    }

    fun transferOrderToDriver(orderId: String, driverName: String, invoice: String, fee: Int, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            val err = repo.transferOrderToDriver(orderId, driverName, invoice, fee)
            if (err == null) _toastMessage.emit("تم تحويل الطلب للسائق $driverName")
            onResult(err)
        }
    }

    fun driverAckOrder(orderId: String, driverName: String) {
        viewModelScope.launch {
            repo.driverAckOrder(orderId, driverName)
            _toastMessage.emit("تم تأكيد استلام الفاتورة")
        }
    }

    fun driverConfirmDelivery(orderId: String, collected: Int) {
        viewModelScope.launch {
            repo.driverConfirmDelivery(orderId, collected)
            _toastMessage.emit("تم تسجيل التسليم والمبلغ المحصل")
        }
    }

    fun recordCashierReceipt(orderId: String, amount: Int, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            val err = repo.recordCashierReceipt(orderId, amount)
            if (err == null) _toastMessage.emit("تم تسجيل استلام المبلغ بنجاح")
            onResult(err)
        }
    }

    fun updateDriverLocation(orderId: String, lat: Double, lng: Double) {
        viewModelScope.launch {
            repo.updateDriverLocation(orderId, lat, lng)
            _toastMessage.emit("تم تحديث موقع السائق للزبون")
        }
    }

    fun clearClosedOrders() {
        viewModelScope.launch {
            repo.clearClosedOrders()
            _toastMessage.emit("تم مسح الطلبات المغلقة")
        }
    }

    // Admin Menu CRUD
    fun addMenuItem(name: String, price: Int, category: String, description: String, tagsCsv: String, isPopular: Boolean) {
        viewModelScope.launch {
            repo.addMenuItem(
                MenuItemEntity(
                    name = name.trim(),
                    price = price.coerceAtLeast(0),
                    category = category.trim(),
                    description = description.trim(),
                    tagsCsv = tagsCsv.trim(),
                    isPopular = isPopular
                )
            )
            _toastMessage.emit("تمت إضافة الصنف بنجاح")
        }
    }

    fun updateMenuItem(item: MenuItemEntity) {
        viewModelScope.launch {
            repo.updateMenuItem(item)
            _toastMessage.emit("تم تحديث الصنف")
        }
    }

    fun deleteMenuItem(item: MenuItemEntity) {
        viewModelScope.launch {
            repo.deleteMenuItem(item)
            _toastMessage.emit("تم حذف الصنف")
        }
    }

    // Settings & Drivers
    fun addDriver(name: String, pin: String, phone: String) {
        viewModelScope.launch {
            repo.addDriver(name, pin, phone)
            _toastMessage.emit("تمت إضافة السائق")
        }
    }

    fun deleteDriver(driver: DriverEntity) {
        viewModelScope.launch {
            repo.deleteDriver(driver)
            _toastMessage.emit("تم حذف السائق")
        }
    }

    fun saveSettings(updated: AppSettingsEntity) {
        viewModelScope.launch {
            repo.updateSettings(updated)
            _toastMessage.emit("تم حفظ الإعدادات بنجاح")
        }
    }

    // Safe device last-known location helper (used only after runtime permission is granted)
    @SuppressLint("MissingPermission")
    fun readLastKnownLocation(context: Context): Location? {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        return providers.mapNotNull { provider ->
            runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
        }.maxByOrNull { it.time }
    }
}
